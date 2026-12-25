import json
import os
import urllib.request

def download_file(url: str, dest: str):
    req = urllib.request.Request(url, headers={"User-Agent": "VellaStudio/1.0"})
    with urllib.request.urlopen(req, timeout=120) as r, open(dest, "wb") as f:
        while True:
            buf = r.read(1024 * 256)
            if not buf:
                break
            f.write(buf)

def main():
    api_url = "https://api.github.com/repos/thewh1teagle/kokoro-onnx/releases?per_page=10"
    headers = {"User-Agent": "VellaStudio/1.0", "Accept": "application/vnd.github+json"}
    tok = os.environ.get("GH_TOKEN", "").strip()
    if tok:
        headers["Authorization"] = f"Bearer {tok}"
    try:
        req = urllib.request.Request(api_url, headers=headers)
        with urllib.request.urlopen(req, timeout=25) as r:
            releases = json.loads(r.read().decode("utf-8"))
    except Exception as e:
        print(f"Skipping Kokoro model download (API error: {e}); edge-tts fallback will run.")
        return

    model_url = ""
    voices_url = ""
    for rel in releases:
        assets = rel.get("assets") or []
        by_name = {a.get("name", ""): a.get("browser_download_url", "") for a in assets}
        cand_model = (
            by_name.get("kokoro-v1.0.onnx")
            or by_name.get("kokoro-v1.0.fp16.onnx")
            or next((u for n, u in by_name.items() if n.startswith("kokoro") and n.endswith(".onnx")), "")
        )
        cand_voices = (
            by_name.get("voices-v1.0.bin")
            or next((u for n, u in by_name.items() if n.startswith("voices") and n.endswith(".bin")), "")
        )
        if cand_model and cand_voices:
            model_url = cand_model
            voices_url = cand_voices
            break

    if not (model_url and voices_url):
        print("No matching Kokoro release assets found; edge-tts fallback will run.")
        return

    try:
        print(f"Downloading Kokoro model: {model_url}")
        download_file(model_url, "kokoro_model.onnx")
        print(f"Downloading Kokoro voices: {voices_url}")
        download_file(voices_url, "voices.bin")
        print("Kokoro model files ready!")
    except Exception as e:
        print(f"Kokoro download failed ({e}); edge-tts fallback will run.")

if __name__ == "__main__":
    main()
