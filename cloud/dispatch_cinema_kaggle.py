import json
import os
import subprocess
import sys
import time

def main():
    user = os.environ.get("KAGGLE_USERNAME", "").strip()
    key = os.environ.get("KAGGLE_KEY", "").strip()
    if not (user and key):
        sys.exit(2)

    repo = os.environ["GITHUB_REPOSITORY"]
    project_id, voice, visual_mode, quality, out_dir = sys.argv[1:6]

    os.makedirs(os.path.expanduser("~/.kaggle"), exist_ok=True)
    with open(os.path.expanduser("~/.kaggle/kaggle.json"), "w", encoding="utf-8") as f:
        json.dump({"username": user, "key": key}, f)
    os.chmod(os.path.expanduser("~/.kaggle/kaggle.json"), 0o600)

    kdir = "/tmp/vella_kaggle_cinema"
    os.makedirs(kdir, exist_ok=True)
    src = open("cloud/kaggle_cinema_worker.py", encoding="utf-8").read()
    src = (
        src.replace("__VELLA_REPO__", repo)
        .replace("__VELLA_PROJECT_ID__", project_id)
        .replace("__VELLA_VOICE__", voice)
        .replace("__VELLA_VISUAL_MODE__", visual_mode)
        .replace("__VELLA_QUALITY__", quality)
    )
    open(os.path.join(kdir, "vella_cinema.py"), "w", encoding="utf-8").write(src)

    slug = "vella-studio-cinema-gpu"
    json.dump({
        "id": f"{user}/{slug}",
        "title": "Vella Studio Cinema GPU",
        "code_file": "vella_cinema.py",
        "language": "python",
        "kernel_type": "script",
        "is_private": True,
        "enable_gpu": True,
        "enable_internet": True,
        "docker_image_pinning_type": "latest",
        "dataset_sources": [],
        "competition_sources": [],
        "kernel_sources": [],
    }, open(os.path.join(kdir, "kernel-metadata.json"), "w", encoding="utf-8"), indent=2)

    subprocess.check_call(["kaggle", "kernels", "push", "-p", kdir])
    for _ in range(150):
        time.sleep(20)
        st = subprocess.check_output(["kaggle", "kernels", "status", f"{user}/{slug}"], text=True)
        print(st.strip())
        low = st.lower()
        if "error" in low or "cancel" in low:
            sys.exit(1)
        if "complete" in low:
            os.makedirs(out_dir, exist_ok=True)
            subprocess.check_call(["kaggle", "kernels", "output", f"{user}/{slug}", "-p", out_dir])
            sys.exit(0 if os.path.isfile(os.path.join(out_dir, "render_report.json")) else 1)
    sys.exit(1)

if __name__ == "__main__":
    main()
