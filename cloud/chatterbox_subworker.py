import argparse
import json
import re
import subprocess
import torch
import torchaudio
from chatterbox.tts import ChatterboxTTS

def split_sentences(text: str, max_chars: int = 210):
    parts = [p.strip() for p in re.split(r"(?<=[.!?])\s+", text.strip()) if p.strip()]
    out, cur = [], ""
    for p in parts:
        if len(cur) + len(p) + 1 <= max_chars:
            cur = f"{cur} {p}".strip()
        else:
            if cur:
                out.append(cur)
            cur = p[:max_chars]
    if cur:
        out.append(cur)
    return out or [text.strip()[:max_chars]]

def fmt_srt(ms: int) -> str:
    h = ms // 3_600_000
    m = (ms % 3_600_000) // 60_000
    s = (ms % 60_000) // 1000
    rem = ms % 1000
    return f"{h:02d}:{m:02d}:{s:02d},{rem:03d}"

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--script", required=True)
    ap.add_argument("--out-mp3", required=True)
    ap.add_argument("--out-timeline", required=True)
    ap.add_argument("--out-srt", required=True)
    args = ap.parse_args()

    device = "cuda" if torch.cuda.is_available() else "cpu"
    model = ChatterboxTTS.from_pretrained(device=device)
    data = json.load(open(args.script, encoding="utf-8"))
    wavs, timings, cursor_ms = [], [], 0

    for sc in data.get("scenes") or []:
        snum = int(sc.get("sceneNumber", len(timings) + 1))
        txt = str(sc.get("narration", "")).strip()
        if not txt:
            continue
        is_char = str(sc.get("speaker", "narrator")).lower() == "character"
        parts = []
        for chunk in split_sentences(txt):
            w = model.generate(chunk, exaggeration=0.72 if is_char else 0.48, cfg_weight=0.35 if is_char else 0.5).cpu()
            parts.append(w)
            parts.append(torch.zeros((w.shape[0], int(model.sr * 0.12))))
        pause_samples = int(model.sr * max(0.0, int(sc.get("pauseAfterMs", 350)) / 1000.0))
        if pause_samples > 0:
            parts.append(torch.zeros((parts[0].shape[0], pause_samples)))
        sc_wav = torch.cat(parts, dim=-1)
        dur_ms = max(400, int(round((sc_wav.shape[-1] / float(model.sr)) * 1000.0)))
        timings.append({"sceneNumber": snum, "startMs": cursor_ms, "endMs": cursor_ms + dur_ms, "durationMs": dur_ms, "narration": txt})
        cursor_ms += dur_ms
        wavs.append(sc_wav)

    if not wavs:
        raise RuntimeError("No narration generated")

    tmp_wav = "/tmp/cb_full.wav"
    torchaudio.save(tmp_wav, torch.cat(wavs, dim=-1), model.sr)
    subprocess.check_call(["ffmpeg", "-y", "-v", "error", "-i", tmp_wav, "-af", "loudnorm=I=-16:TP=-1.5:LRA=11", "-b:a", "192k", args.out_mp3])
    json.dump({"engine": "chatterbox-gpu", "scenes": timings}, open(args.out_timeline, "w", encoding="utf-8"), indent=2)
    with open(args.out_srt, "w", encoding="utf-8") as f:
        for i, t in enumerate(timings, 1):
            f.write(f"{i}\n{fmt_srt(t['startMs'])} --> {fmt_srt(t['endMs'])}\n{t['narration']}\n\n")
    print("Chatterbox-TTS isolated GPU synthesis complete!")

if __name__ == "__main__":
    main()
