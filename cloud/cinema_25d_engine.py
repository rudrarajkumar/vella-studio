import argparse
import concurrent.futures
import hashlib
import json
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

def make_transparent_overlay(sc: dict, w: int, h: int, out_png: str):
    im = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    draw = ImageDraw.Draw(im)

    hud = str(sc.get("hudCounter", "")).strip().upper()
    if hud:
        f_hud, tw, _ = fit_font(draw, hud, max(20, int(h * 0.044)), int(w * 0.86))
        draw.text(((w - tw) // 2, int(h * 0.04)), hud, font=f_hud, fill=(255, 255, 255, 255), stroke_width=4, stroke_fill=(0, 0, 0, 235))

    pop = str(sc.get("popCaption", "")).strip().upper()
    if pop:
        f_pop, tw, _ = fit_font(draw, pop, max(26, int(h * 0.068)), int(w * 0.84))
        draw.text(((w - tw) // 2, int(h * 0.79)), pop, font=f_pop, fill=(255, 255, 255, 255), stroke_width=6, stroke_fill=(0, 0, 0, 245))

    bubble = str(sc.get("thoughtBubble", "")).strip()
    if bubble:
        f_bub, tw, th = fit_font(draw, bubble, max(16, int(h * 0.034)), int(w * 0.44))
        bx2 = w - int(w * 0.04)
        bx1 = max(int(w * 0.46), bx2 - tw - 32)
        by1 = int(h * 0.14)
        by2 = by1 + th + 22
        draw.rounded_rectangle([bx1, by1, bx2, by2], radius=18, fill=(255, 255, 255, 238), outline=(15, 15, 20, 255), width=3)
        draw.text((bx1 + 16, by1 + 10), bubble, font=f_bub, fill=(15, 15, 20, 255))

    im.save(out_png, "PNG")

def make_fallback_card(out_png: str, w: int = 1024, h: int = 576):
    im = Image.new("RGB", (w, h), (16, 22, 32))
    im.save(out_png, "PNG")

def load_sdxl_pipeline(device: str, dtype):
    from diffusers import AutoencoderKL, DPMSolverSinglestepScheduler, StableDiffusionXLPipeline

    vae = None
    if device == "cuda":
        try:
            vae = AutoencoderKL.from_pretrained("madebyollin/sdxl-vae-fp16-fix", torch_dtype=dtype)
        except Exception as e:
            print(f"FP16 VAE fix fallback ({e}); using default VAE.")

    kwargs = {"torch_dtype": dtype}
    if vae is not None:
        kwargs["vae"] = vae

    try:
        print(f"Loading Lykon/dreamshaper-xl-v2-turbo on {device} ({dtype})...")
        pipe = StableDiffusionXLPipeline.from_pretrained("Lykon/dreamshaper-xl-v2-turbo", **kwargs)
        pipe.scheduler = DPMSolverSinglestepScheduler.from_config(pipe.scheduler.config, use_karras_sigmas=True)
        steps, guidance = 8, 2.0
    except Exception as e:
        print(f"DreamShaper XL fallback ({e}); loading stabilityai/sdxl-turbo...")
        pipe = StableDiffusionXLPipeline.from_pretrained("stabilityai/sdxl-turbo", **kwargs)
        steps, guidance = 4, 0.0

    pipe = pipe.to(device)
    if device == "cuda":
        for fn in ("enable_vae_slicing", "enable_attention_slicing"):
            try:
                getattr(pipe, fn)()
            except Exception:
                pass
    return pipe, steps, guidance

def generate_diffusion_images(data: dict, scenes: list, imgs_dir: str, visual_mode: str):
    import torch

    device = "cuda" if torch.cuda.is_available() else "cpu"
    dtype = torch.float16 if device == "cuda" else torch.float32
    pipe, steps, guidance = load_sdxl_pipeline(device, dtype)

    mascot = str(data.get("mascotAnchor", "")).strip()
    if visual_mode == "mode1_toon":
        prefix = "clean 3D cel-shaded toon diorama animation frame, crisp black ink outlines, expressive stylized characters, vibrant studio lighting, no text, no watermark, "
    else:
        prefix = "cinematic 3D Unreal Engine 5 film still, dramatic backlit volumetric mist, glowing warm rim light, shallow depth of field, photoreal physics impact, no text, no watermark, "
    neg = "text, watermark, logo, blurry, low quality, deformed hands, split screen borders, collage, subtitles"

    os.makedirs(imgs_dir, exist_ok=True)
    base_seed = int(hashlib.md5(str(data.get("title", "vella")).encode("utf-8")).hexdigest()[:8], 16) % 1_000_000

    for idx, sc in enumerate(scenes):
        snum = int(sc.get("sceneNumber", idx + 1))
        out_png = os.path.join(imgs_dir, f"scene_{snum:03d}.png")
        vis = str(sc.get("visualSummary", "")).strip() or str(sc.get("narration", "")).strip()
        if mascot and any(w in vis.lower() for w in mascot.lower().split()[:2] if len(w) > 2):
            vis = f"{vis}, featuring {mascot}"
        prompt = f"{prefix}{vis}"
        try:
            gen = torch.Generator(device=device).manual_seed(base_seed + snum)
            call_kw = {
                "prompt": prompt,
                "width": 1024,
                "height": 576,
                "num_inference_steps": steps,
                "guidance_scale": guidance,
                "generator": gen,
            }
            if guidance > 0.0:
                call_kw["negative_prompt"] = neg
            img = pipe(**call_kw).images[0]
            img.save(out_png, "PNG")
            print(f"[GPU ART OK] Scene #{snum}")
        except Exception as e:
            print(f"[GPU ART FALLBACK] Scene #{snum}: {e}")
            make_fallback_card(out_png)

    thumb_concept = str(data.get("thumbnailConcept", "")).strip() or str(scenes[0].get("visualSummary", ""))
    try:
        t_gen = torch.Generator(device=device).manual_seed(base_seed + 999)
        t_kw = {
            "prompt": f"{prefix}{thumb_concept}, dramatic wide shot with clean empty dark sky corner for typography",
            "width": 1024,
            "height": 576,
            "num_inference_steps": steps,
            "guidance_scale": guidance,
            "generator": t_gen,
        }
        if guidance > 0.0:
            t_kw["negative_prompt"] = neg
        pipe(**t_kw).images[0].save(os.path.join(imgs_dir, "thumb_raw.png"), "PNG")
        print("[GPU THUMB ART OK]")
    except Exception as e:
        print(f"[GPU THUMB SKIP] {e}")

def build_thumbnail(data: dict, imgs_dir: str, out_path: str):
    cand = os.path.join(imgs_dir, "thumb_raw.png")
    if not os.path.isfile(cand):
        first = int((data.get("scenes") or [{}])[0].get("sceneNumber", 1))
        cand = os.path.join(imgs_dir, f"scene_{first:03d}.png")
    if not os.path.isfile(cand):
        return False
    im = Image.open(cand).convert("RGB").resize((1280, 720), Image.Resampling.LANCZOS)
    draw = ImageDraw.Draw(im)
    text = str(data.get("thumbnailText", "")).strip().upper()
    if text:
        words = text.split()
        lines = [" ".join(words[:2]), " ".join(words[2:])] if len(words) >= 3 else [text]
        y = 46
        for ln in [l for l in lines if l]:
            f_big, _, th = fit_font(draw, ln, 96, 1140)
            draw.text((52, y), ln, font=f_big, fill=(255, 255, 255), stroke_width=9, stroke_fill=(0, 0, 0))
            y += th + 24
    im.save(out_path, "PNG")
    return True

def synth_sfx_bed(rendered_pairs: list, total_sec: float, out_wav: str):
    sr = 24000
    n_samples = max(sr, int(total_sec * sr))
    bed = np.zeros(n_samples, dtype=np.float32)
    t_full = np.linspace(0, total_sec, n_samples, endpoint=False)
    bed += 0.032 * np.sin(2 * np.pi * 52.0 * t_full).astype(np.float32)

    cursor = 0.0
    for sc, dur in rendered_pairs:
        cue = str(sc.get("sfxCue", "")).lower()
        idx0 = int(cursor * sr)
        if idx0 < n_samples:
            seg_len = min(int(1.4 * sr), n_samples - idx0)
            tt = np.linspace(0, seg_len / sr, seg_len, endpoint=False)
            if any(k in cue for k in ("boom", "crack", "impact", "crash", "slam", "explode")):
                freq = 125.0 * np.exp(-4.5 * tt) + 32.0
                bed[idx0 : idx0 + seg_len] += (0.28 * np.sin(2 * np.pi * freq * tt) * np.exp(-3.2 * tt)).astype(np.float32)
            elif any(k in cue for k in ("riser", "heartbeat", "whoosh", "tension")):
                freq = 45.0 + 185.0 * (tt / max(0.1, seg_len / sr))
                bed[idx0 : idx0 + seg_len] += (0.14 * np.sin(2 * np.pi * freq * tt) * (tt / max(0.1, seg_len / sr))).astype(np.float32)
        cursor += dur
    sf.write(out_wav, np.clip(bed, -0.95, 0.95), sr)

def render_single_clip(args_tuple):
    i, sc, imgs_dir, work_dir, dur, w, h, fps = args_tuple
    snum = int(sc.get("sceneNumber", i + 1))
    img_p = os.path.join(imgs_dir, f"scene_{snum:03d}.png")
    if not os.path.isfile(img_p):
        # Never drop a scene (dropping shifts all following audio timestamps out of sync)
        img_p = os.path.join(work_dir, f"fallback_{snum:03d}.png")
        make_fallback_card(img_p, w, h)

    n_frames = max(fps, int(round(dur * fps)))
    ov_p = os.path.join(work_dir, f"ov_{snum:03d}.png")
    make_transparent_overlay(sc, w, h, ov_p)

    ow = ((int(w * 1.18) + 15) // 16) * 16
    oh = ((int(h * 1.18) + 15) // 16) * 16

    motions = ("zoom_in", "pan_right", "zoom_out", "pan_left")
    cam = str(sc.get("cameraMove", "")).lower()
    mot = motions[i % len(motions)]
    if "push" in cam or "zoom" in cam:
        mot = "zoom_in"
    elif "pan" in cam or "orbit" in cam:
        mot = "pan_right" if i % 2 == 0 else "pan_left"

    if mot == "zoom_in":
        zp = f"zoompan=z='min(zoom+0.0007,1.16)':x='iw/2-(iw/zoom/2)':y='ih/2-(ih/zoom/2)':d={n_frames}:s={w}x{h}:fps={fps}"
    elif mot == "zoom_out":
        zp = f"zoompan=z='max(1.16-0.0007*on,1.0)':x='iw/2-(iw/zoom/2)':y='ih/2-(ih/zoom/2)':d={n_frames}:s={w}x{h}:fps={fps}"
    elif mot == "pan_right":
        zp = f"zoompan=z='1.12':x='min((iw-iw/zoom)*on/{n_frames},iw-iw/zoom)':y='ih/2-(ih/zoom/2)':d={n_frames}:s={w}x{h}:fps={fps}"
    else:
        zp = f"zoompan=z='1.12':x='max((iw-iw/zoom)*(1-on/{n_frames}),0)':y='ih/2-(ih/zoom/2)':d={n_frames}:s={w}x{h}:fps={fps}"

    clip_p = os.path.join(work_dir, f"clip_{snum:03d}.mp4")
    fcomplex = f"[0:v]scale={ow}:{oh}:force_original_aspect_ratio=increase,crop={ow}:{oh},{zp},setsar=1[bg];[1:v]format=yuva420p[ov];[bg][ov]overlay=0:0:shortest=1,format=yuv420p[vout]"
    subprocess.check_call([
        "ffmpeg", "-y", "-v", "error",
        "-threads", "1",
        "-i", img_p,
        "-framerate", str(fps), "-loop", "1", "-t", f"{dur:.3f}", "-i", ov_p,
        "-filter_complex", fcomplex,
        "-map", "[vout]",
        "-r", str(fps),
        "-t", f"{dur:.3f}",
        "-video_track_timescale", "24000",
        "-c:v", "libx264", "-preset", "veryfast", "-crf", "21",
        clip_p,
    ])
    return (i, clip_p, sc, dur)

def animate_25d_clips(scenes: list, imgs_dir: str, work_dir: str, dur_map: dict, audio_mp3: str, out_mp4: str, w: int, h: int, fps: int):
    tasks = [(i, sc, imgs_dir, work_dir, dur_map.get(int(sc.get("sceneNumber", i + 1)), 4.0), w, h, fps) for i, sc in enumerate(scenes)]
    workers = max(1, min(4, os.cpu_count() or 2))
    print(f"Encoding {len(tasks)} smooth 2.5D clips across {workers} workers (-threads 1 each)...")
    with concurrent.futures.ThreadPoolExecutor(max_workers=workers) as ex:
        results = sorted(ex.map(render_single_clip, tasks), key=lambda x: x[0])

    valid = [(cp, sc, dur) for _, cp, sc, dur in results if cp]
    if not valid:
        return False

    concat_txt = os.path.join(work_dir, "concat.txt")
    with open(concat_txt, "w", encoding="utf-8") as f:
        for cp, _, _ in valid:
            f.write(f"file '{os.path.abspath(cp)}'\n")

    silent_mp4 = os.path.join(work_dir, "silent.mp4")
    subprocess.check_call(["ffmpeg", "-y", "-v", "error", "-f", "concat", "-safe", "0", "-i", concat_txt, "-c", "copy", silent_mp4])

    total_sec = sum(dur for _, _, dur in valid)
    sfx_wav = os.path.join(work_dir, "sfx_bed.wav")
    synth_sfx_bed([(sc, dur) for _, sc, dur in valid], total_sec, sfx_wav)

    if audio_mp3 and os.path.isfile(audio_mp3):
        subprocess.check_call([
            "ffmpeg", "-y", "-v", "error",
            "-i", silent_mp4, "-i", audio_mp3, "-i", sfx_wav,
            "-filter_complex", "[1:a]volume=1.0[v];[2:a]volume=0.30[s];[v][s]amix=inputs=2:duration=shortest:normalize=0[aout]",
            "-map", "0:v:0", "-map", "[aout]",
            "-c:v", "copy", "-c:a", "aac", "-b:a", "192k", "-shortest",
            out_mp4,
        ])
    else:
        subprocess.check_call([
            "ffmpeg", "-y", "-v", "error",
            "-i", silent_mp4, "-i", sfx_wav,
            "-map", "0:v:0", "-map", "1:a:0",
            "-c:v", "copy", "-c:a", "aac", "-b:a", "192k", "-shortest",
            out_mp4,
        ])
    return True

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--script", required=True)
    ap.add_argument("--timeline", default="")
    ap.add_argument("--audio-mp3", default="")
    ap.add_argument("--imgs-dir", required=True)
    ap.add_argument("--work-dir", required=True)
    ap.add_argument("--out-dir", required=True)
    ap.add_argument("--gen-mode", default="existing_frames", choices=["diffusion", "existing_frames"])
    ap.add_argument("--visual-mode", default="hybrid_m2_m1")
    ap.add_argument("--quality", default="720p")
    ap.add_argument("--backend-label", default="github_25d")
    args = ap.parse_args()

    os.makedirs(args.work_dir, exist_ok=True)
    os.makedirs(args.out_dir, exist_ok=True)

    data = json.load(open(args.script, encoding="utf-8"))
    scenes = data.get("scenes") or []
    dur_map = {}
    if args.timeline and os.path.isfile(args.timeline):
        tl = json.load(open(args.timeline, encoding="utf-8"))
        for s in tl.get("scenes", []):
            dur_map[int(s["sceneNumber"])] = max(1.2, float(s["durationMs"]) / 1000.0)
    for sc in scenes:
        sn = int(sc.get("sceneNumber", 1))
        if sn not in dur_map:
            words = len(str(sc.get("narration", "")).split())
            dur_map[sn] = max(2.5, min(18.0, words / 2.6))

    if args.gen_mode == "diffusion":
        generate_diffusion_images(data, scenes, args.imgs_dir, args.visual_mode)

    w, h = (1920, 1080) if args.quality == "1080p" else (1280, 720)
    has_thumb = build_thumbnail(data, args.imgs_dir, os.path.join(args.out_dir, "thumbnail_preview.png"))
    has_vid = animate_25d_clips(scenes, args.imgs_dir, args.work_dir, dur_map, args.audio_mp3, os.path.join(args.out_dir, "final_video.mp4"), w, h, 24)
    has_audio = bool(args.audio_mp3 and os.path.isfile(args.audio_mp3))

    summary = f"Cinema 2.5D ({args.quality}) | Engine={args.backend_label} | Scenes={len(scenes)} | MP4={has_vid}"
    with open(os.path.join(args.out_dir, "render_report.json"), "w", encoding="utf-8") as f:
        json.dump({
            "hasVideo": has_vid,
            "hasThumbnail": has_thumb,
            "hasAudio": has_audio,
            "summary": summary,
        }, f, indent=2)
    print(summary)

if __name__ == "__main__":
    main()
