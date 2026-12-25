import argparse
import json
import os
import time
import urllib.parse
import urllib.request

SKETCHFAB_SEARCH = "https://api.sketchfab.com/v3/search"

def clean_query(asset_key: str) -> str:
    q = asset_key.replace("_", " ").replace("-", " ").strip()
    low = q.lower()
    if "pip" in low and "cube" in low:
        return "metal cube"
    if "human" in low or "character" in low or "person" in low:
        return "man standing low poly"
    return q

def search_model(token: str, query: str):
    params = urllib.parse.urlencode({
        "type": "models",
        "q": query,
        "downloadable": "true",
        "count": "12",
        "sort_by": "-likeCount",
    })
    url = f"{SKETCHFAB_SEARCH}?{params}"
    headers = {"User-Agent": "VellaStudio/4.0", "Accept": "application/json"}
    if token:
        headers["Authorization"] = f"Token {token}"
    req = urllib.request.Request(url, headers=headers)
    with urllib.request.urlopen(req, timeout=25) as r:
        data = json.loads(r.read().decode("utf-8"))

    results = data.get("results") or []
    best = None
    best_score = -1
    for m in results:
        if not m.get("isDownloadable"):
            continue
        if m.get("isAgeRestricted"):
            continue
        faces = int(m.get("faceCount") or 0)
        if faces > 180_000:
            continue
        arch = (m.get("archives") or {}).get("gltf") or (m.get("archives") or {}).get("glb") or {}
        size_mb = float(arch.get("size") or 0) / (1024 * 1024)
        if size_mb > 45.0:
            continue
        lic = ((m.get("license") or {}).get("slug") or "").lower()
        score = min(500, int(m.get("likeCount") or 0))
        if "by" in lic or "cc0" in lic:
            score += 300
        if "nc" not in lic and "nd" not in lic:
            score += 200
        if 0 < faces <= 60_000:
            score += 100
        if score > best_score:
            best_score = score
            best = m
    return best

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--script", required=True)
    ap.add_argument("--out-manifest", required=True)
    args = ap.parse_args()

    token = os.environ.get("SKETCHFAB_TOKEN", "").strip()
    data = json.load(open(args.script, encoding="utf-8"))

    ordered_keys = []
    seen = set()
    for sc in data.get("scenes") or []:
        for a in sc.get("assetsNeeded") or []:
            k = str(a).strip()
            if k and k not in seen:
                seen.add(k)
                ordered_keys.append(k)
    ordered_keys = ordered_keys[:18]

    assets = {}
    credits = []
    for k in ordered_keys:
        q = clean_query(k)
        try:
            m = search_model(token, q)
            if m is None and " " in q:
                m = search_model(token, q.split()[-1])
            if m is not None:
                uid = m["uid"]
                name = str(m.get("name", k)).strip()
                author = str(((m.get("user") or {}).get("displayName") or (m.get("user") or {}).get("username") or "Sketchfab")).strip()
                lic = str(((m.get("license") or {}).get("label") or "CC BY 4.0")).strip()
                assets[k] = {
                    "uid": uid,
                    "name": name,
                    "author": author,
                    "license": lic,
                    "viewerUrl": m.get("viewerUrl", ""),
                    "faceCount": int(m.get("faceCount") or 0),
                }
                credits.append(f"{name} by {author}")
                print(f"[SKETCHFAB OK] {k} -> {name} ({uid}) by {author}")
            else:
                print(f"[SKETCHFAB MISS] {k} (query='{q}')")
        except Exception as e:
            print(f"[SKETCHFAB ERR] {k}: {e}")
        time.sleep(0.35)

    os.makedirs(os.path.dirname(args.out_manifest) or ".", exist_ok=True)
    manifest = {
        "title": data.get("title", ""),
        "count": len(assets),
        "assets": assets,
        "credits": list(dict.fromkeys(credits)),
    }
    json.dump(manifest, open(args.out_manifest, "w", encoding="utf-8"), indent=2)
    print(f"Saved {len(assets)} real Sketchfab 3D assets -> {args.out_manifest}")

if __name__ == "__main__":
    main()
