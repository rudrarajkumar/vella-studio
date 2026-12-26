import os
import shutil
import subprocess

def run(cmd):
    print(">>>", " ".join(cmd), flush=True)
    subprocess.check_call(cmd)

def ensure_blender_and_ffmpeg_libs(blender_bin: str):
    missing_ffmpeg = shutil.which("ffmpeg") is None
    ldd_out = subprocess.run(["ldd", blender_bin], capture_output=True, text=True).stdout
    missing_so = "not found" in ldd_out
    if missing_ffmpeg or missing_so:
        print(f"Installing missing runtime libs (ffmpeg={missing_ffmpeg}, missing_so={missing_so})...", flush=True)
        run(["apt-get", "update", "-qq"])
        run([
            "apt-get", "install", "-y", "-qq", "--no-install-recommends",
            "ffmpeg", "libx11-6", "libxi6", "libxxf86vm1", "libxfixes3",
            "libxrender1", "libgl1", "libxkbcommon0", "libsm6", "libice6", "fonts-dejavu-core"
        ])

def main():
    repo = "__VELLA_REPO__"
    project_id = "__VELLA_PROJECT_ID__"
    stage = "__VELLA_STAGE__"
    quality = "__VELLA_QUALITY__"
    motion_fps = "__VELLA_MOTION_FPS__"
    max_scenes = "__VELLA_MAX_SCENES__"
    os.environ["SKETCHFAB_TOKEN"] = "__VELLA_SF_TOKEN__"

    work = "/tmp/vella_real3d"
    repo_dir = os.path.join(work, "repo")
    out_dir = "/kaggle/working"
    os.makedirs(work, exist_ok=True)
    os.makedirs(out_dir, exist_ok=True)

    subprocess.call(["nvidia-smi"])
    run(["git", "clone", "--depth", "1", f"https://github.com/{repo}.git", repo_dir])
    os.chdir(repo_dir)
    os.environ["PWD"] = repo_dir
    run(["pip", "install", "-q", "pillow", "numpy", "soundfile"])

    run(["python3", os.path.join(repo_dir, "cloud/install_blender.py")])
    blender_bin = os.path.expanduser("~/blender-lts/blender")
    ensure_blender_and_ffmpeg_libs(blender_bin)

    script_p = os.path.join(repo_dir, f"projects/{project_id}/script.json")
    manifest_p = os.path.join(repo_dir, f"projects/{project_id}/assets_manifest.json")
    direct_p = os.path.join(repo_dir, f"projects/{project_id}/direct_scenes.py")

    if not os.path.isfile(manifest_p):
        manifest_p = os.path.join(work, "assets_manifest.json")
        run(["python3", os.path.join(repo_dir, "cloud/sketchfab_scout.py"), "--script", script_p, "--out-manifest", manifest_p])
        shutil.copyfile(manifest_p, os.path.join(out_dir, "assets_manifest.json"))

    audio_mp3 = os.path.join(work, "narration.mp3")
    timeline_p = os.path.join(work, "audio_timeline.json")
    subprocess.call(["curl", "-fL", "-o", audio_mp3, f"https://github.com/{repo}/releases/download/real3d-{project_id}/narration.mp3"])
    subprocess.call(["curl", "-fL", "-o", timeline_p, f"https://github.com/{repo}/releases/download/real3d-{project_id}/audio_timeline.json"])

    if stage == "qa_sheet":
        w, h, samples = ("640", "360", "16")
    elif quality == "1080p":
        w, h, samples = ("1920", "1080", "20")
    else:
        w, h, samples = ("1280", "720", "16")

    frames_dir = os.path.join(work, "frames")
    run([
        blender_bin, "--background", "--python-exit-code", "1",
        "--python", os.path.join(repo_dir, "cloud/vella_stage.py"), "--",
        "--script", script_p,
        "--manifest", manifest_p,
        "--direct-py", direct_p,
        "--timeline", timeline_p if os.path.isfile(timeline_p) else "",
        "--cache-dir", os.path.join(work, "assets_cache"),
        "--out-dir", frames_dir,
        "--stage", stage,
        "--device", "gpu",
        "--width", w, "--height", h, "--samples", samples,
        "--motion-fps", str(motion_fps),
        "--max-scenes", str(max_scenes),
    ])

    run([
        "python3", os.path.join(repo_dir, "cloud/real3d_compositor.py"),
        "--script", script_p,
        "--frames-dir", frames_dir,
        "--work-dir", os.path.join(work, "comp"),
        "--out-dir", out_dir,
        "--timeline", timeline_p if os.path.isfile(timeline_p) else "",
        "--audio-mp3", audio_mp3 if os.path.isfile(audio_mp3) else "",
        "--stage", stage,
        "--quality", quality,
        "--max-scenes", str(max_scenes),
    ])
    print("Outputs in /kaggle/working:", os.listdir(out_dir), flush=True)

if __name__ == "__main__":
    main()
