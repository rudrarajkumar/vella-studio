import json
import os
import subprocess
import sys
import time

def main():
    user = os.environ.get("KAGGLE_USERNAME", "").strip()
    key = os.environ.get("KAGGLE_KEY", "").strip()
    if not (user and key):
        print("KAGGLE_SKIP: KAGGLE_USERNAME / KAGGLE_KEY repo secrets not set; falling back to GitHub Actions.")
        sys.exit(2)

    repo = os.environ["GITHUB_REPOSITORY"]
    project_id = sys.argv[1]
    render_mode = sys.argv[2]
    max_scenes = sys.argv[3]
    out_dir = sys.argv[4]

    os.makedirs(os.path.expanduser("~/.kaggle"), exist_ok=True)
    with open(os.path.expanduser("~/.kaggle/kaggle.json"), "w", encoding="utf-8") as f:
        json.dump({"username": user, "key": key}, f)
    os.chmod(os.path.expanduser("~/.kaggle/kaggle.json"), 0o600)

    kdir = "/tmp/vella_kaggle_kernel"
    os.makedirs(kdir, exist_ok=True)
    worker_src = open("cloud/kaggle_gpu_worker.py", encoding="utf-8").read()
    worker_src = (
        worker_src.replace("__VELLA_REPO__", repo)
        .replace("__VELLA_PROJECT_ID__", project_id)
        .replace("__VELLA_RENDER_MODE__", render_mode)
        .replace("__VELLA_MAX_SCENES__", str(max_scenes))
    )
    with open(os.path.join(kdir, "vella_worker.py"), "w", encoding="utf-8") as f:
        f.write(worker_src)

    slug = "vella-studio-gpu-worker"
    meta = {
        "id": f"{user}/{slug}",
        "title": "Vella Studio GPU Worker",
        "code_file": "vella_worker.py",
        "language": "python",
        "kernel_type": "script",
        "is_private": True,
        "enable_gpu": True,
        "enable_internet": True,
        "docker_image_pinning_type": "latest",
        "dataset_sources": [],
        "competition_sources": [],
        "kernel_sources": [],
    }
    with open(os.path.join(kdir, "kernel-metadata.json"), "w", encoding="utf-8") as f:
        json.dump(meta, f, indent=2)

    subprocess.check_call(["kaggle", "kernels", "push", "-p", kdir])
    print(f"Pushed Kaggle GPU kernel {user}/{slug}; polling status...")
    for _ in range(90):
        time.sleep(20)
        st = subprocess.check_output(["kaggle", "kernels", "status", f"{user}/{slug}"], text=True)
        print(st.strip())
        low = st.lower()
        if "complete" in low:
            os.makedirs(out_dir, exist_ok=True)
            subprocess.check_call(["kaggle", "kernels", "output", f"{user}/{slug}", "-p", out_dir])
            if os.path.isfile(os.path.join(out_dir, "render_report.json")):
                sys.exit(0)
            print("Kaggle completed without render_report.json; falling back to GitHub Actions.")
            sys.exit(1)
        if "error" in low or "cancel" in low:
            sys.exit(1)
    sys.exit(1)

if __name__ == "__main__":
    main()
