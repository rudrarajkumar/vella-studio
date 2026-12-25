# Standalone GPU Worker for Kaggle (Dual-T4 / P100 GPU)
# Keeps ALL temp files in /tmp/vella_work so ONLY final 4 artifacts are exported to /kaggle/working
import json
import os
import subprocess

def run(cmd):
    print(">>>", " ".join(cmd))
    subprocess.check_call(cmd)

def main():
    repo = os.environ.get("VELLA_REPO", "__VELLA_REPO__")
    project_id = os.environ.get("VELLA_PROJECT_ID", "__VELLA_PROJECT_ID__")
    render_mode = os.environ.get("VELLA_RENDER_MODE", "__VELLA_RENDER_MODE__")
    max_scenes = int(os.environ.get("VELLA_MAX_SCENES", "__VELLA_MAX_SCENES__"))

    work = "/tmp/vella_work"
    out_dir = "/kaggle/working"
    os.makedirs(work, exist_ok=True)
    os.makedirs(out_dir, exist_ok=True)

    run(["git", "clone", "--depth", "1", f"https://github.com/{repo}.git", os.path.join(work, "repo")])
    os.chdir(os.path.join(work, "repo"))
    run(["pip", "install", "-q", "pillow", "numpy", "soundfile"])

    audio_mp3 = os.path.join(work, "narration.mp3")
    timeline_json = os.path.join(work, "audio_timeline.json")

    # Optional: Chatterbox-TTS realistic dual-voice on GPU (with exact scene timing export)
    script_path = f"projects/{project_id}/script.json"
    if os.path.isfile(script_path):
        try:
            run(["pip", "install", "-q", "chatterbox-tts"])
            import torch, torchaudio
            from chatterbox.tts import ChatterboxTTS
            device = "cuda" if torch.cuda.is_available() else "cpu"
            model = ChatterboxTTS.from_pretrained(device=device)
            data = json.load(open(script_path, encoding="utf-8"))
            wavs, timings, cursor_ms = [], [], 0
            for sc in data.get("scenes", [])[:max_scenes]:
                snum = int(sc.get("sceneNumber", len(timings) + 1))
                txt = str(sc.get("narration", "")).strip()
                if not txt:
                    continue
                is_char = str(sc.get("speaker", "narrator")).lower() == "character"
                w = model.generate(txt, exaggeration=0.75 if is_char else 0.5, cfg_weight=0.35 if is_char else 0.5).cpu()
                pause_samples = int(model.sr * max(0.0, int(sc.get("pauseAfterMs", 350)) / 1000.0))
                if pause_samples > 0:
                    w = torch.cat([w, torch.zeros((w.shape[0], pause_samples))], dim=-1)
                dur_ms = max(400, int(round((w.shape[-1] / float(model.sr)) * 1000.0)))
                timings.append({"sceneNumber": snum, "startMs": cursor_ms, "endMs": cursor_ms + dur_ms, "durationMs": dur_ms})
                cursor_ms += dur_ms
                wavs.append(w)
            if wavs:
                full = torch.cat(wavs, dim=-1)
                wav_p = os.path.join(work, "chatterbox.wav")
                torchaudio.save(wav_p, full, model.sr)
                run(["ffmpeg", "-y", "-i", wav_p, "-af", "loudnorm=I=-16:TP=-1.5:LRA=11", "-b:a", "192k", audio_mp3])
                with open(timeline_json, "w", encoding="utf-8") as f:
                    json.dump({"engine": "chatterbox-gpu", "scenes": timings}, f, indent=2)
                print("Chatterbox-TTS GPU dual-voice + timeline complete!")
        except Exception as e:
            print(f"Chatterbox-TTS skipped ({e}); falling back to existing GitHub Release audio.")

    # Fallback: pull narration.mp3 + audio_timeline.json from Phase 1/2A audio release
    if not os.path.isfile(audio_mp3):
        subprocess.call(["curl", "-fL", "-o", audio_mp3, f"https://github.com/{repo}/releases/download/audio-{project_id}/narration.mp3"])
    if not os.path.isfile(timeline_json):
        subprocess.call(["curl", "-fL", "-o", timeline_json, f"https://github.com/{repo}/releases/download/audio-{project_id}/audio_timeline.json"])

    run(["python3", "cloud/install_blender.py"])
    bp_path = f"projects/{project_id}/scene_blueprint.json"
    manifest = os.path.join(work, "asset_manifest.json")
    run(["python3", "cloud/asset_fetcher.py", "--blueprint", bp_path, "--cache-dir", os.path.join(work, "assets"), "--out-manifest", manifest])

    width, height, samples, jmode = ("1280", "720", "32", "render_video")
    if render_mode == "qa_sheet":
        width, height, samples, jmode = ("640", "360", "20", "qa_sheet")
    elif render_mode == "cinema_1080p":
        width, height, samples, jmode = ("1920", "1080", "48", "render_video")

    frames_dir = os.path.join(work, "frames")
    blender_bin = os.path.expanduser("~/blender-lts/blender")
    run([
        blender_bin, "--background", "--factory-startup", "--python-exit-code", "1",
        "--python", "cloud/blender_hybrid_engine.py", "--",
        "--blueprint", bp_path, "--manifest", manifest,
        "--timeline", timeline_json if os.path.isfile(timeline_json) else "",
        "--out-dir", frames_dir,
        "--job-mode", jmode, "--render-device", "gpu",
        "--width", width, "--height", height, "--samples", samples, "--max-scenes", str(max_scenes)
    ])

    run([
        "python3", "cloud/post_compositor.py",
        "--blueprint", bp_path, "--frames-dir", frames_dir, "--out-dir", out_dir,
        "--timeline", timeline_json if os.path.isfile(timeline_json) else "",
        "--audio-mp3", audio_mp3 if os.path.isfile(audio_mp3) else "",
        "--job-mode", jmode, "--max-scenes", str(max_scenes), "--backend-used", "kaggle_gpu"
    ])

if __name__ == "__main__":
    main()
