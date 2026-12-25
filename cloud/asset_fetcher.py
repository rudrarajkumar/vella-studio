import argparse
import json
import os
import urllib.parse
import urllib.request

POLYHAVEN_UA = f"VellaStudio/2.1 (https://github.com/{os.environ.get('GITHUB_REPOSITORY', 'vella-studio')}; automated 3d video studio)"

def fetch_json(url: str):
    req = urllib.request.Request(url, headers={"User-Agent": POLYHAVEN_UA, "Accept": "application/json"})
    with urllib.request.urlopen(req, timeout=25) as r:
        return json.loads(r.read().decode("utf-8"))

def download_file(url: str, dest: str):
    os.makedirs(os.path.dirname(dest) or ".", exist_ok=True)
    if os.path.isfile(dest) and os.path.getsize(dest) > 512:
        return
    req = urllib.request.Request(url, headers={"User-Agent": POLYHAVEN_UA})
    with urllib.request.urlopen(req, timeout=45) as r, open(dest, "wb") as f:
        while True:
            buf = r.read(1024 * 128)
            if not buf:
                break
            f.write(buf)

def find_best_asset(catalog: dict, query: str):
    tokens = [t.lower() for t in query.replace("_", " ").split() if len(t) >= 2]
    if not tokens:
        return None
    best_id, best_score = None, 0
    for aid, meta in catalog.items():
        hay = (aid + " " + str(meta.get("name", "")) + " " + " ".join(meta.get("tags", [])) + " " + " ".join(meta.get("categories", []))).lower()
        score = sum(2 if t in aid.lower() else (1 if t in hay else 0) for t in tokens)
        if score > best_score:
            best_score = score
            best_id = aid
    return best_id if best_score > 0 else None

def download_hdri(asset_id: str, cache_dir: str):
    files = fetch_json(f"https://api.polyhaven.com/files/{urllib.parse.quote(asset_id)}")
    hdri = files.get("hdri", {})
    pick = hdri.get("1k", {}).get("hdr") or hdri.get("2k", {}).get("hdr")
    if not pick or not pick.get("url"):
        return ""
    dest = os.path.join(cache_dir, "hdris", f"{asset_id}.hdr")
    download_file(pick["url"], dest)
    return dest

def download_gltf_model(asset_id: str, cache_dir: str):
    files = fetch_json(f"https://api.polyhaven.com/files/{urllib.parse.quote(asset_id)}")
    gltf_root = files.get("gltf", {})
    pick = gltf_root.get("1k", {}).get("gltf") or gltf_root.get("2k", {}).get("gltf")
    if not pick or not pick.get("url"):
        return ""
    model_dir = os.path.join(cache_dir, "models", asset_id)
    main_gltf = os.path.join(model_dir, f"{asset_id}.gltf")
    download_file(pick["url"], main_gltf)
    for rel_path, info in (pick.get("include") or {}).items():
        if isinstance(info, dict) and info.get("url"):
            download_file(info["url"], os.path.join(model_dir, rel_path))
    return main_gltf

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--blueprint", required=True)
    ap.add_argument("--cache-dir", required=True)
    ap.add_argument("--out-manifest", required=True)
    args = ap.parse_args()

    os.makedirs(args.cache_dir, exist_ok=True)
    with open(args.blueprint, "r", encoding="utf-8") as f:
        bp = json.load(f)

    hdris_cat, models_cat = {}, {}
    try:
        hdris_cat = fetch_json("https://api.polyhaven.com/assets?t=hdris")
        models_cat = fetch_json("https://api.polyhaven.com/assets?t=models")
    except Exception as e:
        print(f"Poly Haven catalog fetch skipped ({e}); procedural Blender lighting/assets will run.")

    manifest = {"hdris": {}, "models": {}, "credits": []}
    for sc in bp.get("scenes", []):
        hq = str(sc.get("hdriQuery", "")).strip()
        if hq and hq not in manifest["hdris"] and hdris_cat:
            aid = find_best_asset(hdris_cat, hq)
            if aid:
                try:
                    path = download_hdri(aid, args.cache_dir)
                    if path:
                        manifest["hdris"][hq] = path
                        manifest["credits"].append(f"HDRI '{aid}' (Poly Haven, CC0)")
                except Exception as e:
                    print(f"HDRI download skip ({aid}): {e}")
        mq = str(sc.get("polyHavenPropQuery", "")).strip()
        if mq and mq not in manifest["models"] and models_cat:
            aid = find_best_asset(models_cat, mq)
            if aid:
                try:
                    path = download_gltf_model(aid, args.cache_dir)
                    if path:
                        manifest["models"][mq] = path
                        manifest["credits"].append(f"3D Model '{aid}' (Poly Haven, CC0)")
                except Exception as e:
                    print(f"Model download skip ({aid}): {e}")

    manifest["credits"] = sorted(set(manifest["credits"]))
    with open(args.out_manifest, "w", encoding="utf-8") as f:
        json.dump(manifest, f, indent=2)
    print(f"Asset manifest ready: {len(manifest['hdris'])} HDRIs, {len(manifest['models'])} models")

if __name__ == "__main__":
    main()
