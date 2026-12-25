import glob
import json
import os
import subprocess
import sys
import time

def dump_failure_logs(fail_dir: str):
    for lp in sorted(glob.glob(os.path.join(fail_dir, "*.log"))):
        print(f"=== KAGGLE FAILURE LOG ({os.path.basename(lp)}) ===")
        lines = open(lp, encoding="utf-8", errors="ignore").read().splitlines()
        print("\n".join(lines[-100:]))

def main():
    user = os.environ.get("KAGGLE_USERNAME", "").strip()
    api_token = os.environ.get("KAGGLE_API_TOKEN", "").strip()
    sf_token = os.environ.get("SKETCHFAB_TOKEN", "").strip()
    if not (user and api_token):
        raise RuntimeError("Missing KAGGLE_USERNAME or KAGGLE_API_TOKEN secret!")

    repo = os.environ["GITHUB_REPOSITORY"]
    project_id, stage, quality, motion_fps, max_scenes, out_dir = sys.argv[1:7]

    os.environ["KAGGLE_API_TOKEN"] = api_token
    os.makedirs(os.path.expanduser("~/.kaggle"), exist_ok=True)
    tok_file = os.path.expanduser("~/.kaggle/access_token")
    with open(tok_file, "w", encoding="utf-8") as f:
        f.write(api_token)
    os.chmod(tok_file, 0o600)

    kdir = "/tmp/vella_kaggle_real3d"
    os.makedirs(kdir, exist_ok=True)
    src = open("cloud/kaggle_real3d_worker.py", encoding="utf-8").read()
    src = (
        src.replace("__VELLA_REPO__", repo)
        .replace("__VELLA_PROJECT_ID__", project_id)
        .replace("__VELLA_STAGE__", stage)
        .replace("__VELLA_QUALITY__", quality)
        .replace("__VELLA_MOTION_FPS__", str(motion_fps))
        .replace("__VELLA_MAX_SCENES__", str(max_scenes))
        .replace("__VELLA_SF_TOKEN__", sf_token)
    )
    open(os.path.join(kdir, "vella_real3d_worker.py"), "w", encoding="utf-8").write(src)

    slug = "vella-studio-real3d-gpu"
    meta = {
        "id": f"{user}/{slug}",
        "title": "Vella Studio Real3D GPU",
        "code_file": "vella_real3d_worker.py",
        "language": "python",
        "kernel_type": "script",
        "is_private": True,
        "enable_gpu": True,
        "enable_tpu": False,
        "enable_internet": True,
        "dataset_sources": [],
        "competition_sources": [],
        "kernel_sources": [],
        "model_sources": [],
    }
    json.dump(meta, open(os.path.join(kdir, "kernel-metadata.json"), "w", encoding="utf-8"), indent=2)

    subprocess.check_call(["kaggle", "kernels", "push", "-p", kdir])
    print(f"Dispatched private Kaggle Cloud GPU kernel: {user}/{slug} (stage={stage}, max_scenes={max_scenes})")

    for tick in range(1, 601):
        time.sleep(30)
        st = subprocess.check_output(["kaggle", "kernels", "status", f"{user}/{slug}"], text=True).strip()
        print(f"[{tick}] {st}")
        low = st.lower()
        if "error" in low or "cancel" in low:
            os.makedirs("/tmp/kfail", exist_ok=True)
            subprocess.call(["kaggle", "kernels", "output", f"{user}/{slug}", "-p", "/tmp/kfail"])
            dump_failure_logs("/tmp/kfail")
            sys.exit(1)
        if "complete" in low:
            os.makedirs(out_dir, exist_ok=True)
            subprocess.check_call(["kaggle", "kernels", "output", f"{user}/{slug}", "-p", out_dir])
            if os.path.isfile(os.path.join(out_dir, "render_report.json")):
                print("Kaggle Cloud GPU outputs downloaded cleanly!")
                sys.exit(0)
            dump_failure_logs(out_dir)
            raise RuntimeError("Kaggle completed but render_report.json missing!")
    raise RuntimeError("Kaggle polling exceeded 300 minutes.")

if __name__ == "__main__":
    main()
