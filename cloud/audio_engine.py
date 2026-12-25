import argparse
import asyncio
import json
import os
import re
import subprocess
import numpy as np
import soundfile as sf

EDGE_VOICE_MAP = {
    "bm_george": "en-GB-RyanNeural",
    "am_michael": "en-US-AndrewNeural",
    "am_adam": "en-US-ChristopherNeural",
    "af_heart": "en-US-AriaNeural",
}

def split_sentences(text: str, max_chars: int = 220):
    text = text.strip()
    if not text:
        return []
    raw_parts = re.split(r"(?<=[.!?])\s+", text)
    atomic = []
    for p in raw_parts:
        p = p.strip()
        if not p:
            continue
        if len(p) <= max_chars:
            atomic.append(p)
        else:
            words = p.split()
            buf = ""
            for w in words:
                if len(buf) + len(w) + 1 <= max_chars:
                    buf = f"{buf} {w}".strip()
                else:
                    if buf:
                        atomic.append(buf)
                    buf = w
            if buf:
                atomic.append(buf)

    chunks = []
    cur = ""
    for p in atomic:
        if len(cur) + len(p) + 1 <= max_chars:
            cur = f"{cur} {p}".strip()
        else:
            if cur:
                chunks.append(cur)
            cur = p
    if cur:
        chunks.append(cur)
    return chunks

def fmt_srt_time(ms: int) -> str:
    h = ms // 3_600_000
    m = (ms % 3_600_000) // 60_000
    s = (ms % 60_000) // 1000
    rem = ms % 1000
    return f"{h:02d}:{m:02d}:{s:02d},{rem:03d}"

def synth_kokoro(scenes, voice: str, speed: float, model_path: str, voices_path: str):
    if not (os.path.isfile(model_path) and os.path.getsize(model_path) > 1_000_000):
        raise FileNotFoundError("Kokoro ONNX model not downloaded")
    if not (os.path.isfile(voices_path) and os.path.getsize(voices_path) > 100_000):
        raise FileNotFoundError("Kokoro voices.bin not downloaded")
    from kokoro_onnx import Kokoro
    kokoro = Kokoro(model_path, voices_path)
    sr = 24000
    all_pcm = []
    timings = []
    cursor_ms = 0

    for sc in scenes:
        num = int(sc.get("sceneNumber", len(timings) + 1))
        text = str(sc.get("narration", "")).strip()
        pause_ms = max(0, int(sc.get("pauseAfterMs", 350)))
        scene_chunks = []
        for chunk in split_sentences(text):
            samples, sample_rate = kokoro.create(chunk, voice=voice, speed=speed, lang="en-us")
            sr = sample_rate
            scene_chunks.append(samples.astype(np.float32))
            scene_chunks.append(np.zeros(int(sr * 0.12), dtype=np.float32))
        if pause_ms > 0:
            scene_chunks.append(np.zeros(int(sr * (pause_ms / 1000.0)), dtype=np.float32))
        scene_pcm = np.concatenate(scene_chunks) if scene_chunks else np.zeros(int(sr * 0.8), dtype=np.float32)
        dur_ms = max(400, int(round((len(scene_pcm) / float(sr)) * 1000.0)))
        timings.append({
            "sceneNumber": num,
            "chapter": sc.get("chapter", ""),
            "startMs": cursor_ms,
            "endMs": cursor_ms + dur_ms,
            "durationMs": dur_ms,
            "narration": text,
        })
        cursor_ms += dur_ms
        all_pcm.append(scene_pcm)

    full_audio = np.concatenate(all_pcm) if all_pcm else np.zeros(sr, dtype=np.float32)
    return full_audio, sr, timings

async def synth_edge_fallback(scenes, voice_id: str, out_dir: str):
    import edge_tts
    edge_voice = EDGE_VOICE_MAP.get(voice_id, "en-GB-RyanNeural")
    sr = 24000
    all_pcm = []
    timings = []
    cursor_ms = 0

    for i, sc in enumerate(scenes):
        num = int(sc.get("sceneNumber", i + 1))
        text = str(sc.get("narration", "")).strip()
        pause_ms = max(0, int(sc.get("pauseAfterMs", 350)))
        if text:
            p_mp3 = os.path.join(out_dir, f"sc_{num:03d}.mp3")
            p_wav = os.path.join(out_dir, f"sc_{num:03d}.wav")
            for attempt in range(2):
                try:
                    comm = edge_tts.Communicate(text, voice=edge_voice)
                    await comm.save(p_mp3)
                    break
                except Exception:
                    if attempt == 1:
                        raise
                    await asyncio.sleep(1.5)
            subprocess.check_call(
                ["ffmpeg", "-y", "-v", "error", "-i", p_mp3, "-ar", str(sr), "-ac", "1", p_wav]
            )
            pcm, _ = sf.read(p_wav, dtype="float32")
            if pcm.ndim > 1:
                pcm = pcm.mean(axis=1)
        else:
            pcm = np.zeros(int(sr * 0.5), dtype=np.float32)

        if pause_ms > 0:
            pcm = np.concatenate([pcm, np.zeros(int(sr * (pause_ms / 1000.0)), dtype=np.float32)])
        dur_ms = max(400, int(round((len(pcm) / float(sr)) * 1000.0)))
        timings.append({
            "sceneNumber": num,
            "chapter": sc.get("chapter", ""),
            "startMs": cursor_ms,
            "endMs": cursor_ms + dur_ms,
            "durationMs": dur_ms,
            "narration": text,
        })
        cursor_ms += dur_ms
        all_pcm.append(pcm)

    full_audio = np.concatenate(all_pcm) if all_pcm else np.zeros(sr, dtype=np.float32)
    return full_audio, sr, timings, edge_voice

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--script", required=True)
    ap.add_argument("--out-dir", required=True)
    ap.add_argument("--voice", default="bm_george")
    ap.add_argument("--speed", type=float, default=1.0)
    ap.add_argument("--model", default="kokoro_model.onnx")
    ap.add_argument("--voices", default="voices.bin")
    args = ap.parse_args()

    os.makedirs(args.out_dir, exist_ok=True)
    with open(args.script, "r", encoding="utf-8") as f:
        data = json.load(f)
    scenes = data.get("scenes") or []
    if not scenes:
        raise RuntimeError("script.json contains no scenes")

    voice = args.voice or data.get("voiceId") or "bm_george"
    speed = float(args.speed or data.get("voiceSpeed") or 1.0)
    out_mp3 = os.path.join(args.out_dir, "narration.mp3")

    try:
        pcm, sr, timings = synth_kokoro(scenes, voice, speed, args.model, args.voices)
        engine_used = f"kokoro-onnx ({voice})"
    except Exception as e:
        print(f"Kokoro-ONNX fallback triggered ({e}); using edge-tts...")
        pcm, sr, timings, edge_v = asyncio.run(synth_edge_fallback(scenes, voice, args.out_dir))
        engine_used = f"edge-tts ({edge_v})"

    wav_path = os.path.join(args.out_dir, "narration.wav")
    sf.write(wav_path, pcm, sr)
    subprocess.check_call(
        ["ffmpeg", "-y", "-v", "error", "-i", wav_path, "-af", "loudnorm=I=-16:TP=-1.5:LRA=11", "-b:a", "192k", out_mp3]
    )

    srt_path = os.path.join(args.out_dir, "subtitles.srt")
    with open(srt_path, "w", encoding="utf-8") as f:
        for idx, t in enumerate(timings, 1):
            f.write(f"{idx}\n{fmt_srt_time(t['startMs'])} --> {fmt_srt_time(t['endMs'])}\n{t['narration']}\n\n")

    total_ms = timings[-1]["endMs"] if timings else 0
    timeline_path = os.path.join(args.out_dir, "audio_timeline.json")
    with open(timeline_path, "w", encoding="utf-8") as f:
        json.dump({
            "title": data.get("title", ""),
            "engine": engine_used,
            "totalDurationMs": total_ms,
            "scenes": timings,
        }, f, indent=2)
    print(f"Done! Engine={engine_used}, scenes={len(timings)}, totalMs={total_ms}")

if __name__ == "__main__":
    main()
