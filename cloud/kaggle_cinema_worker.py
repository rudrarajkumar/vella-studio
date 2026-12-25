import os
import shutil
import subprocess

def run(cmd, timeout=None):
    print(">>>", " ".join(cmd))
    subprocess.check_call(cmd, timeout=timeout)

def main():
    repo = os.environ.get("VELLA_REPO", "__VELLA_REPO__")
    project_id = os.environ.get("VELLA_PROJECT_ID", "__VELLA_PROJECT_ID__")
    voice = os.environ.get("VELLA_VOICE", "__VELLA_VOICE__")
    visual_mode = os.environ.get("VELLA_VISUAL_MODE", "__VELLA_VISUAL_MODE__")
    quality = os.environ.get("VELLA_QUALITY", "__VELLA_QUALITY__")

    work = "/tmp/vella_cinema"
    out_dir = "/kaggle/working"
    os.makedirs(work, exist_ok=True)
    os.makedirs(out_dir, exist_ok=True)

    run(["git", "clone", "--depth", "1", f"https://github.com/{repo}.git", os.path.join(work, "repo")])
    os.chdir(os.path.join(work, "repo"))
    run(["pip", "install", "-q", "diffusers", "transformers", "accelerate", "safetensors", "pillow", "numpy", "soundfile", "edge-tts"])
    subprocess.call(["pip", "install", "-q", "kokoro-onnx"])

    script_path = f"projects/{project_id}/script.json"
    audio_mp3 = os.path.join(out_dir, "narration.mp3")
    timeline_json = os.path.join(out_dir, "audio_timeline.json")
    srt_path = os.path.join(out_dir, "subtitles.srt")

    # 1. Try Chatterbox-TTS inside an isolated venv with strict 180s install timeout (never breaks diffusers or stalls GPU)
    audio_done = False
    try:
        cb_venv = "/tmp/cb_venv"
        run(["python3", "-m", "venv", "--system-site-packages", cb_venv], timeout=60)
        run([os.path.join(cb_venv, "bin", "pip"), "install", "-q", "chatterbox-tts"], timeout=180)
        run([
            os.path.join(cb_venv, "bin", "python"), "cloud/chatterbox_subworker.py",
            "--script", script_path,
            "--out-mp3", audio_mp3,
            "--out-timeline", timeline_json,
            "--out-srt", srt_path,
        ], timeout=900)
        audio_done = os.path.isfile(audio_mp3) and os.path.isfile(timeline_json)
    except Exception as e:
        print(f"Chatterbox isolated worker skipped ({e}); running fast Kokoro-82M / Edge-TTS dual-voice...")

    if not audio_done:
        subprocess.call(["python3", "cloud/fetch_kokoro.py"])
        a_out = os.path.join(work, "audio")
        run(["python3", "cloud/audio_engine.py", "--script", script_path, "--out-dir", a_out, "--voice", voice])
        shutil.copyfile(os.path.join(a_out, "narration.mp3"), audio_mp3)
        shutil.copyfile(os.path.join(a_out, "audio_timeline.json"), timeline_json)
        if os.path.isfile(os.path.join(a_out, "subtitles.srt")):
            shutil.copyfile(os.path.join(a_out, "subtitles.srt"), srt_path)

    # 2. DreamShaper XL v2 Turbo (or SDXL-Turbo fallback) + Parallel 2.5D Motion + Overlays + SFX -> final_video.mp4
    run([
        "python3", "cloud/cinema_25d_engine.py",
        "--script", script_path,
        "--timeline", timeline_json,
        "--audio-mp3", audio_mp3,
        "--imgs-dir", os.path.join(work, "imgs"),
        "--work-dir", os.path.join(work, "clips"),
        "--out-dir", out_dir,
        "--gen-mode", "diffusion",
        "--visual-mode", visual_mode,
        "--quality", quality,
        "--backend-label", "kaggle_t4_dreamshaper_xl",
    ])

if __name__ == "__main__":
    main()
