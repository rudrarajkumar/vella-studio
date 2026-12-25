import argparse
import glob
import json
import math
import os
import subprocess
import numpy as np
import soundfile as sf
from PIL import Image, ImageDraw, ImageFont

def load_font(size: int):
    for path in (
        "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
        "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf",
    ):
        if os.path.isfile(path):
            return ImageFont.truetype(path, max(12, size))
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

def draw_outlined_text(draw, xy, text, font, fill=(255, 255, 255), stroke=(0, 0, 0), stroke_w=4):
    draw.text(xy, text, font=font, fill=fill, stroke_width=stroke_w, stroke_fill=stroke)

def apply_hybrid_overlays(img: Image.Image, sc: dict) -> Image.Image:
    im = img.convert("RGBA")
    w, h = im.size
    draw = ImageDraw.Draw(im)

    hud = str(sc.get("hudCounter", "")).strip().upper()
    if hud:
        f_hud, tw, _ = fit_font(draw, hud, max(18, int(h * 0.042)), int(w * 0.88))
        draw_outlined_text(draw, ((w - tw) // 2, int(h * 0.04)), hud, f_hud, (255, 255, 255), (0, 0, 0), 3)

    pop = str(sc.get("popCaption", "")).strip().upper()
    if pop:
        f_pop, tw, _ = fit_font(draw, pop, max(22, int(h * 0.062)), int(w * 0.86))
        draw_outlined_text(draw, ((w - tw) // 2, int(h * 0.80)), pop, f_pop, (255, 255, 255), (0, 0, 0), 5)

    bubble = str(sc.get("thoughtBubble", "")).strip()
    if bubble:
        f_bub, tw, th = fit_font(draw, bubble, max(14, int(h * 0.032)), int(w * 0.44))
        bx2 = w - int(w * 0.04)
        bx1 = max(int(w * 0.48), bx2 - tw - 28)
        by1 = int(h * 0.14)
        by2 = by1 + th + 20
        draw.rounded_rectangle([bx1, by1, bx2, by2], radius=16, fill=(255, 255, 255, 235), outline=(15, 15, 20, 255), width=3)
        draw.text((bx1 + 14, by1 + 9), bubble, font=f_bub, fill=(15, 15, 20, 255))

    return im.convert("RGB")

def build_qa_sheet(bp: dict, frames_dir: str, out_path: str, max_scenes: int):
    scenes = (bp.get("scenes") or [])[:max_scenes]
    tiles = []
    for sc in scenes:
        snum = int(sc.get("sceneNumber", 1))
        sc_dir = os.path.join(frames_dir, f"scene_{snum:03d}")
        cand = os.path.join(sc_dir, "qa_frame.png")
        if not os.path.isfile(cand):
            pngs = sorted(glob.glob(os.path.join(sc_dir, "frame_*.png")))
            cand = pngs[0] if pngs else ""
        if cand and os.path.isfile(cand):
            im = apply_hybrid_overlays(Image.open(cand), sc).resize((480, 270))
            d = ImageDraw.Draw(im)
            f = load_font(16)
            d.rectangle([0, 0, 150, 26], fill=(10, 14, 20))
            d.text((8, 4), f"SCENE #{snum}", font=f, fill=(52, 211, 153))
            tiles.append(im)
    if not tiles:
        return False
    cols = min(4, len(tiles))
    rows = int(math.ceil(len(tiles) / float(cols)))
    sheet = Image.new("RGB", (cols * 480, rows * 270), (10, 13, 18))
    for i, im in enumerate(tiles):
        r, c = divmod(i, cols)
        sheet.paste(im, (c * 480, r * 270))
    sheet.save(out_path, "PNG")
    print(f"Built QA Contact Sheet ({len(tiles)} tiles) -> {out_path}")
    return True

def build_thumbnail_preview(bp: dict, frames_dir: str, out_path: str):
    t_sc = int(bp.get("thumbnailScene", 1))
    sc_dir = os.path.join(frames_dir, f"scene_{t_sc:03d}")
    cand = os.path.join(sc_dir, "qa_frame.png")
    if not os.path.isfile(cand):
        pngs = sorted(glob.glob(os.path.join(sc_dir, "frame_*.png")))
        cand = pngs[len(pngs) // 2] if pngs else ""
    if not cand or not os.path.isfile(cand):
        return False
    im = Image.open(cand).convert("RGB").resize((1280, 720))
    draw = ImageDraw.Draw(im)
    text = str(bp.get("thumbnailText", "")).strip().upper()
    if text:
        words = text.split()
        lines = [" ".join(words[:2]), " ".join(words[2:])] if len(words) >= 3 else [text]
        y = 48
        for ln in [l for l in lines if l]:
            f_big, _, th = fit_font(draw, ln, 94, 1140)
            draw_outlined_text(draw, (52, y), ln, f_big, (255, 255, 255), (0, 0, 0), 8)
            y += th + 24
    im.save(out_path, "PNG")
    return True

def synth_sfx_bed(scenes: list, exact_dur_map: dict, total_sec: float, out_wav: str):
    sr = 24000
    n_samples = max(sr, int(total_sec * sr))
    bed = np.zeros(n_samples, dtype=np.float32)
    t_full = np.linspace(0, total_sec, n_samples, endpoint=False)
    bed += 0.035 * np.sin(2 * np.pi * 55.0 * t_full).astype(np.float32)

    cursor = 0.0
    for sc in scenes:
        snum = int(sc.get("sceneNumber", 1))
        dur = exact_dur_map.get(snum, max(1.5, float(sc.get("durationSec", 4.0))))
        cue = str(sc.get("sfxCue", "")).lower()
        idx0 = int(cursor * sr)
        if idx0 < n_samples:
            seg_len = min(int(1.4 * sr), n_samples - idx0)
            tt = np.linspace(0, seg_len / sr, seg_len, endpoint=False)
            if "boom" in cue or "crack" in cue or "impact" in cue:
                freq = 120.0 * np.exp(-4.5 * tt) + 32.0
                hit = 0.28 * np.sin(2 * np.pi * freq * tt) * np.exp(-3.2 * tt)
                bed[idx0 : idx0 + seg_len] += hit.astype(np.float32)
            elif "riser" in cue or "heartbeat" in cue:
                freq = 45.0 + 180.0 * (tt / max(0.1, seg_len / sr))
                rise = 0.14 * np.sin(2 * np.pi * freq * tt) * (tt / max(0.1, seg_len / sr))
                bed[idx0 : idx0 + seg_len] += rise.astype(np.float32)
        cursor += dur
    bed = np.clip(bed, -0.95, 0.95)
    sf.write(out_wav, bed, sr)

def load_audio_durations(timeline_path: str) -> dict:
    if not timeline_path or not os.path.isfile(timeline_path):
        return {}
    try:
        data = json.load(open(timeline_path, encoding="utf-8"))
        return {int(s["sceneNumber"]): max(1.0, float(s["durationMs"]) / 1000.0) for s in data.get("scenes", []) if "sceneNumber" in s and "durationMs" in s}
    except Exception:
        return {}

def assemble_video(bp: dict, frames_dir: str, exact_dur_map: dict, audio_mp3: str, out_mp4: str, max_scenes: int, fps: int):
    scenes = (bp.get("scenes") or [])[:max_scenes]
    clip_list = []
    total_sec = 0.0

    for sc in scenes:
        snum = int(sc.get("sceneNumber", 1))
        dur = exact_dur_map.get(snum, max(1.5, float(sc.get("durationSec", 4.0))))
        sc_dir = os.path.join(frames_dir, f"scene_{snum:03d}")
        pngs = sorted(glob.glob(os.path.join(sc_dir, "frame_*.png")))
        if not pngs:
            continue
        comp_dir = os.path.join(sc_dir, "comp")
        os.makedirs(comp_dir, exist_ok=True)
        for i, p in enumerate(pngs, 1):
            im = apply_hybrid_overlays(Image.open(p), sc)
            im.save(os.path.join(comp_dir, f"c_{i:04d}.png"), "PNG")
        in_fps = max(1.0, len(pngs) / dur)
        clip_mp4 = os.path.join(sc_dir, "clip.mp4")
        subprocess.check_call([
            "ffmpeg", "-y", "-v", "error",
            "-framerate", f"{in_fps:.3f}",
            "-i", os.path.join(comp_dir, "c_%04d.png"),
            "-r", str(fps), "-c:v", "libx264", "-pix_fmt", "yuv420p", "-preset", "veryfast", "-crf", "20",
            clip_mp4
        ])
        clip_list.append(clip_mp4)
        total_sec += dur

    if not clip_list:
        return False

    concat_txt = os.path.join(frames_dir, "clips_concat.txt")
    with open(concat_txt, "w", encoding="utf-8") as f:
        for cp in clip_list:
            f.write(f"file '{os.path.abspath(cp)}'\n")

    raw_vid = os.path.join(frames_dir, "video_silent.mp4")
    subprocess.check_call(["ffmpeg", "-y", "-v", "error", "-f", "concat", "-safe", "0", "-i", concat_txt, "-c", "copy", raw_vid])

    sfx_wav = os.path.join(frames_dir, "sfx_bed.wav")
    synth_sfx_bed(scenes, exact_dur_map, total_sec, sfx_wav)

    if audio_mp3 and os.path.isfile(audio_mp3):
        subprocess.check_call([
            "ffmpeg", "-y", "-v", "error",
            "-i", raw_vid, "-i", audio_mp3, "-i", sfx_wav,
            "-filter_complex", "[1:a]volume=1.0[v];[2:a]volume=0.32[s];[v][s]amix=inputs=2:duration=shortest:normalize=0[aout]",
            "-map", "0:v:0", "-map", "[aout]",
            "-c:v", "copy", "-c:a", "aac", "-b:a", "192k", "-shortest",
            out_mp4
        ])
    else:
        subprocess.check_call([
            "ffmpeg", "-y", "-v", "error",
            "-i", raw_vid, "-i", sfx_wav,
            "-map", "0:v:0", "-map", "1:a:0",
            "-c:v", "copy", "-c:a", "aac", "-b:a", "192k", "-shortest",
            out_mp4
        ])
    print(f"Assembled finished MP4 -> {out_mp4}")
    return True

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--blueprint", required=True)
    ap.add_argument("--frames-dir", required=True)
    ap.add_argument("--out-dir", required=True)
    ap.add_argument("--timeline", default="")
    ap.add_argument("--audio-mp3", default="")
    ap.add_argument("--job-mode", default="qa_sheet")
    ap.add_argument("--max-scenes", type=int, default=8)
    ap.add_argument("--backend-used", default="github_blender4.2")
    args = ap.parse_args()

    os.makedirs(args.out_dir, exist_ok=True)
    with open(args.blueprint, "r", encoding="utf-8") as f:
        bp = json.load(f)
    exact_dur_map = load_audio_durations(args.timeline)

    has_qa = build_qa_sheet(bp, args.frames_dir, os.path.join(args.out_dir, "qa_contact_sheet.png"), args.max_scenes)
    has_thumb = build_thumbnail_preview(bp, args.frames_dir, os.path.join(args.out_dir, "thumbnail_preview.png"))
    has_vid = False
    if args.job_mode == "render_video":
        has_vid = assemble_video(bp, args.frames_dir, exact_dur_map, args.audio_mp3, os.path.join(args.out_dir, "final_video.mp4"), args.max_scenes, int(bp.get("fps", 24)))

    summary = f"Mode={args.job_mode} | Backend={args.backend_used} | Scenes={min(args.max_scenes, len(bp.get('scenes', [])))} | QA={has_qa} | MP4={has_vid}"
    with open(os.path.join(args.out_dir, "render_report.json"), "w", encoding="utf-8") as f:
        json.dump({
            "projectId": bp.get("projectId", ""),
            "hasQaSheet": has_qa,
            "hasVideo": has_vid,
            "hasThumbnail": has_thumb,
            "summary": summary,
        }, f, indent=2)
    print(summary)

if __name__ == "__main__":
    main()
