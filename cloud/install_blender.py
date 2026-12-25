import os
import re
import subprocess
import urllib.request

BASE_URL = "https://download.blender.org/release/Blender4.2/"
FALLBACK_TAR = "blender-4.2.0-linux-x64.tar.xz"
DEST_DIR = os.path.expanduser("~/blender-lts")

def find_latest_tarball() -> str:
    try:
        req = urllib.request.Request(BASE_URL, headers={"User-Agent": "VellaStudio/2.1"})
        with urllib.request.urlopen(req, timeout=20) as r:
            html = r.read().decode("utf-8", errors="ignore")
        matches = re.findall(r'href="(blender-4\.2\.\d+-linux-x64\.tar\.xz)"', html)
        if matches:
            matches.sort(key=lambda s: [int(x) for x in re.findall(r"\d+", s)])
            return matches[-1]
    except Exception as e:
        print(f"Blender 4.2 LTS directory listing fallback ({e}); using {FALLBACK_TAR}")
    return FALLBACK_TAR

def main():
    exe = os.path.join(DEST_DIR, "blender")
    if os.path.isfile(exe) and os.access(exe, os.X_OK):
        print(f"Blender 4.2 LTS cached at {exe}")
        return
    tar_name = find_latest_tarball()
    url = BASE_URL + tar_name
    tmp_tar = "/tmp/" + tar_name
    print(f"Downloading official Blender 4.2 LTS: {url}")
    subprocess.check_call(["curl", "-fL", "--retry", "3", "-o", tmp_tar, url])
    os.makedirs(DEST_DIR, exist_ok=True)
    subprocess.check_call(["tar", "-xf", tmp_tar, "-C", DEST_DIR, "--strip-components=1"])
    os.remove(tmp_tar)
    assert os.path.isfile(exe), "Blender executable missing after extraction"
    print(f"Blender 4.2 LTS installed at {exe}")

if __name__ == "__main__":
    main()
