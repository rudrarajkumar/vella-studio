import argparse
import glob
import json
import math
import os
import shutil
import subprocess
import numpy as np
import soundfile as sf
from PIL import Image, ImageDraw, ImageFont

def load_font(size: int):
    for p in (
        "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
        "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf",
    ):
        if os.path.isfile(p):
            return ImageFont.truetype(p, max(12, size))
    return ImageFont.load_default()

def fit_font(draw, text: str, start_size: int, max_width: int):
    sz = start_size
    while sz > 12:
        f = load_font(sz)
        bb = draw.textbbox((0, 0), text, font=f)
        if (bb[2] - bb[0]) <= max_width:
            return f, (bb[2] - bb[0]), (bb[3] - bb[1])
        sz -= 2
    f = load_font(12)
    bb = draw.textbbox((0, 0), text, font=f)
    return f, (bb[2] - bb[0]), (bb[3] - bb[1])

def make_overlay_png(sc: dict, w: int, h: int, out_png: str):
    im = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    draw = ImageDraw.Draw(im)
    hud = str(sc.get("hudCounter", "")).strip().upper()
    if hud:
        f, tw, _ = fit_font(draw, hud, max(20, int(h * 0.044)), int(w * 0.86))
        draw.text(((w - tw) // 2, int(h * 0.04)), hud, font=f, fill=(255, 255, 255, 255), stroke_width=4, stroke_fill=(0, 0, 0, 235))
    pop = str(sc.get("popCaption", "")).strip().upper()
    if pop:
        f, tw, _ = fit_font(draw, pop, max(26, int(h * 0.068)), int(w * 0.84))
        draw.text(((w - tw) // 2, int(h * 0.79)), pop, font=f, fill=(255, 255, 255, 255), stroke_width=6, stroke_fill=(0, 0, 0, 245))
    bubble = str(sc.get("thoughtBubble", "")).strip()
    if bubble:
        f, tw, th = fit_font(draw, bubble, max(16, int(h * 0.034)), int(w * 0.44))
        bx2 = w - int(w * 0.04)
        bx1 = max(int(w * 0.46), bx2 - tw - 32)
        by1 = int(h * 0.14)
        by2 = by1 + th + 22
        draw.rounded_rectangle([bx1, by1, bx2, by2], radius=18, fill=(255, 255, 255, 238), outline=(15, 15, 20, 255), width=3)
        draw.text((bx1 + 16, by1 + 10), bubble, font=f, fill=(15, 15, 20, 255))
    im.save(out_png, "PNG")

def build_qa_sheet(scenes: list, frames_dir: str, out_path: str):
    tw, th = 400, 225
    tiles = []
    for idx, sc in enumerate(scenes):
        snum = int(sc.get("sceneNumber", idx + 1))
        sc_dir = os.path.join(frames_dir, f"scene_{snum:03d}")
        cand = os.path.join(sc_dir, "qa_frame.png")
        if not os.path.isfile(cand):
            pngs = sorted(glob.glob(os.path.join(sc_dir, "frame_*.png")))
            cand = pngs[0] if pngs else ""
        if cand and os.path.isfile(cand):
            im = Image.open(cand).convert("RGBA").resize((tw, th), Image.Resampling.LANCZOS)
            ov_p = os.path.join(sc_dir, "qa_ov.png")
            make_overlay_png(sc, tw, th, ov_p)
            im = Image.alpha_composite(im, Image.open(ov_p)).convert("RGB")
            d = ImageDraw.Draw(im)
            d.rectangle([0, 0, 118, 24], fill=(10, 14, 20))
            d.text((6, 3), f"SCENE #{snum}", font=load_font(15), fill=(52, 211, 153))
            tiles.append(im)
    if not tiles:
        return False
    cols = min(4, len(tiles))
    rows = int(math.ceil(len(tiles) / float(cols)))
    sheet = Image.new("RGB", (cols * tw, rows * th), (10, 13, 18))
    for i, im in enumerate(tiles):
        r, c = divmod(i, cols)
        sheet.paste(im, (c * tw, r * th))
    sheet.save(out_path, "PNG")
    return True

def build_thumbnail(data: dict, frames_dir: str, out_path: str):
    first = int((data.get("scenes") or [{}])[0].get("sceneNumber", 1))
    sc_dir = os.path.join(frames_dir, f"scene_{first:03d}")
    cand = os.path.join(sc_dir, "qa_frame.png")
    if not os.path.isfile(cand):
        pngs = sorted(glob.glob(os.path.join(sc_dir, "frame_*.png")))
        cand = pngs[len(pngs) // 2] if pngs else ""
    if not cand or not os.path.isfile(cand):
        return False
    im = Image.open(cand).convert("RGB").resize((1280, 720), Image.Resampling.LANCZOS)
    draw = ImageDraw.Draw(im)
    text = str(data.get("thumbnailText", "")).strip().upper()
    if text:
        words = text.split()
        lines = [" ".join(words[:2]), " ".join(words[2:])] if len(words) >= 3 else [text]
        y = 46
        for ln in [l for l in lines if l]:
            f, _, th = fit_font(draw, ln, 96, 1140)
            draw.text((52, y), ln, font=f, fill=(255, 255, 255), stroke_width=9, stroke_fill=(0, 0, 0))
            y += th + 24
    im.save(out_path, "PNG")
    return True

def synth_sfx(rendered_pairs: list, total_sec: float, out_wav: str):
    sr = 24000
    n = max(sr, int(total_sec * sr))
    bed = (0.03 * np.sin(2 * np.pi * 52.0 * np.linspace(0, total_sec, n, endpoint=False))).astype(np.float32)
    cursor = 0.0
    for sc, dur in rendered_pairs:
        cue = str(sc.get("sfxCue", "")).lower()
        i0 = int(cursor * sr)
        if i0 < n:
            seg = min(int(1.4 * sr), n - i0)
            tt = np.linspace(0, seg / sr, seg, endpoint=False)
            if any(k in cue for k in ("boom", "crack", "impact", "crash", "slam", "explode")):
                freq = 125.0 * np.exp(-4.5 * tt) + 32.0
                bed[i0 : i0 + seg] += (0.28 * np.sin(2 * np.pi * freq * tt) * np.exp(-3.2 * tt)).astype(np.float32)
            elif any(k in cue for k in ("riser", "heartbeat", "whoosh", "tension")):
                freq = 45.0 + 185.0 * (tt / max(0.1, seg / sr))
                bed[i0 : i0 + seg] += (0.14 * np.sin(2 * np.pi * freq * tt) * (tt / max(0.1, seg / sr))).astype(np.float32)
        cursor += dur
    sf.write(out_wav, np.clip(bed, -0.95, 0.95), sr)

def assemble_3d_mp4(scenes: list, frames_dir: str, work_dir: str, dur_map: dict, audio_mp3: str, out_mp4: str, w: int, h: int, fps: int):
    clips = []
    rendered_pairs = []
    for idx, sc in enumerate(scenes):
        snum = int(sc.get("sceneNumber", idx + 1))
        dur = dur_map.get(snum, max(2.5, len(str(sc.get("narration", "")).split()) / 2.6))
        sc_dir = os.path.join(frames_dir, f"scene_{snum:03d}")
        pngs = sorted(glob.glob(os.path.join(sc_dir, "frame_*.png")))
        if not pngs:
            qa_fb = os.path.join(sc_dir, "qa_frame.png")
            if os.path.isfile(qa_fb):
                pngs = [qa_fb]
            else:
                fb = os.path.join(work_dir, f"fb_{snum:03d}.png")
                Image.new("RGB", (w, h), (16, 20, 28)).save(fb, "PNG")
                pngs = [fb]

        seq_dir = os.path.join(work_dir, f"seq_{snum:03d}")
        shutil.rmtree(seq_dir, ignore_errors=True)
        os.makedirs(seq_dir, exist_ok=True)
        for j, p in enumerate(pngs, 1):
            os.symlink(os.path.abspath(p), os.path.join(seq_dir, f"f_{j:04d}.png"))

        ov_p = os.path.join(work_dir, f"ov_{snum:03d}.png")
        make_overlay_png(sc, w, h, ov_p)
        in_fps = max(0.5, len(pngs) / dur)
        clip_p = os.path.join(work_dir, f"clip_{snum:03d}.mp4")

        subprocess.check_call([
            "ffmpeg", "-y", "-v", "error",
            "-framerate", f"{in_fps:.4f}", "-i", os.path.join(seq_dir, "f_%04d.png"),
            "-framerate", str(fps), "-loop", "1", "-t", f"{dur:.3f}", "-i", ov_p,
            "-filter_complex", f"[0:v]scale={w}:{h},setsar=1,fps={fps},tpad=stop_mode=clone:stop_duration=3[bg];[1:v]format=yuva420p[ov];[bg][ov]overlay=0:0:shortest=1,format=yuv420p[vout]",
            "-map", "[vout]", "-r", str(fps), "-t", f"{dur:.3f}", "-video_track_timescale", "24000",
            "-c:v", "libx264", "-preset", "veryfast", "-crf", "19",
            clip_p,
        ])
        clips.append(clip_p)
        rendered_pairs.append((sc, dur))

    if not clips:
        return False

    concat_txt = os.path.join(work_dir, "concat.txt")
    with open(concat_txt, "w", encoding="utf-8") as f:
        for cp in clips:
            f.write(f"file '{os.path.abspath(cp)}'\n")

    silent = os.path.join(work_dir, "silent.mp4")
    subprocess.check_call(["ffmpeg", "-y", "-v", "error", "-f", "concat", "-safe", "0", "-i", concat_txt, "-c", "copy", silent])

    total_sec = sum(d for _, d in rendered_pairs)
    sfx_wav = os.path.join(work_dir, "sfx.wav")
    synth_sfx(rendered_pairs, total_sec, sfx_wav)

    if audio_mp3 and os.path.isfile(audio_mp3):
        subprocess.check_call([
            "ffmpeg", "-y", "-v", "error",
            "-i", silent, "-i", audio_mp3, "-i", sfx_wav,
            "-filter_complex", "[1:a]volume=1.0[v];[2:a]volume=0.30[s];[v][s]amix=inputs=2:duration=shortest:normalize=0[aout]",
            "-map", "0:v:0", "-map", "[aout]",
            "-c:v", "copy", "-c:a", "aac", "-b:a", "192k", "-shortest",
            out_mp4,
        ])
    else:
        subprocess.check_call([
            "ffmpeg", "-y", "-v", "error",
            "-i", silent, "-i", sfx_wav,
            "-map", "0:v:0", "-map", "1:a:0",
            "-c:v", "copy", "-c:a", "aac", "-b:a", "192k", "-shortest",
            out_mp4,
        ])
    return True

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--script", required=True)
    ap.add_argument("--frames-dir", required=True)
    ap.add_argument("--work-dir", required=True)
    ap.add_argument("--out-dir", required=True)
    ap.add_argument("--timeline", default="")
    ap.add_argument("--audio-mp3", default="")
    ap.add_argument("--stage", default="qa_sheet")
    ap.add_argument("--quality", default="720p")
    ap.add_argument("--max-scenes", type=int, default=60)
    args = ap.parse_args()

    os.makedirs(args.work_dir, exist_ok=True)
    os.makedirs(args.out_dir, exist_ok=True)
    data = json.load(open(args.script, encoding="utf-8"))
    scenes = (data.get("scenes") or [])[: max(1, args.max_scenes)]
    dur_map = {}
    if args.timeline and os.path.isfile(args.timeline):
        for s in json.load(open(args.timeline, encoding="utf-8")).get("scenes", []):
            dur_map[int(s["sceneNumber"])] = max(1.2, float(s["durationMs"]) / 1000.0)

    has_qa = build_qa_sheet(scenes, args.frames_dir, os.path.join(args.out_dir, "qa_contact_sheet.png"))
    has_thumb = build_thumbnail(data, args.frames_dir, os.path.join(args.out_dir, "thumbnail_preview.png"))
    has_vid = False
    if args.stage == "render_mp4":
        w, h = (1920, 1080) if args.quality == "1080p" else (1280, 720)
        has_vid = assemble_3d_mp4(scenes, args.frames_dir, args.work_dir, dur_map, args.audio_mp3, os.path.join(args.out_dir, "final_video.mp4"), w, h, 24)
    has_audio = bool(args.audio_mp3 and os.path.isfile(args.audio_mp3))

    summary = f"Real 3D GPU ({args.stage} • {args.quality}) | Scenes={len(scenes)} | QA={has_qa} | MP4={has_vid}"
    json.dump({
        "hasQaSheet": has_qa,
        "hasVideo": has_vid,
        "hasThumbnail": has_thumb,
        "hasAudio": has_audio,
        "summary": summary,
    }, open(os.path.join(args.out_dir, "render_report.json"), "w", encoding="utf-8"), indent=2)
    print(summary)

if __name__ == "__main__":
    main()
