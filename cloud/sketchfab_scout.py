import argparse
import json
import os
import re
import time
import urllib.parse
import urllib.request

SKETCHFAB_SEARCH = "https://api.sketchfab.com/v3/search"

VFX_SKIP_TOKENS = (
    "particle", "particles", "mist", "wisp", "wisps", "smoke", "steam",
    "sunbeam", "sunbeams", "glow", "aura", "shockwave", "spark", "sparks",
    "fog", "haze", "light", "beam", "flash", "ripple", "heatwave"
)

STOP_WORDS = {"the", "and", "with", "low", "poly", "3d", "model", "pack", "old", "new", "big", "small", "blue", "red", "white", "black"}

OVERRIDES = {
    "human_character": ("man standing human", {"man", "human", "person", "character", "male", "guy", "people"}, {"chicken", "bird", "dog", "cat", "monster", "zombie", "skeleton"}),
    "dachshund_biscuit": ("dachshund dog", {"dachshund", "dog", "puppy", "hound"}, {"cookie", "cookies", "biscuit", "cake", "bread"}),
    "blue_collar": ("dog collar", {"collar", "leash", "dog", "pet"}, {"train", "railway", "shirt", "jacket", "locomotive"}),
    "apartment_stoop": ("apartment building entrance stairs", {"apartment", "building", "entrance", "stairs", "stoop", "house", "porch", "door"}, {"kitchen", "fridge", "table"}),
    "refrigerator_handle": ("refrigerator", {"fridge", "refrigerator"}, set()),
}

def prepare_query(asset_key: str):
    low = asset_key.lower().strip()
    parts = [p for p in re.split(r"[_\-\s]+", low) if p]
    if any(tok in parts for tok in VFX_SKIP_TOKENS):
        return None, set(), set()
    if low in OVERRIDES:
        return OVERRIDES[low]
    if "dachshund" in parts or "dog" in parts:
        return "dachshund dog" if "dachshund" in parts else "dog", {"dachshund", "dog", "puppy"}, {"cookie", "cookies", "biscuit"}
    if any(p in parts for p in ("human", "character", "person", "protagonist")):
        return "man standing human", {"man", "human", "person", "character", "male", "people"}, {"chicken", "bird", "animal", "zombie"}
    q = " ".join(parts)
    req = {p for p in parts if len(p) >= 3 and p not in STOP_WORDS}
    return q, req, set()

def search_model(token: str, query: str, req_tokens: set, banned_tokens: set):
    # Use Sketchfab default RELEVANCE sort (never -likeCount, which surfaces viral memes/Pokemon/chickens)
    params = urllib.parse.urlencode({
        "type": "models",
        "q": query,
        "downloadable": "true",
        "count": "20",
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
    for rank, m in enumerate(results):
        if not m.get("isDownloadable") or m.get("isAgeRestricted"):
            continue
        faces = int(m.get("faceCount") or 0)
        if faces > 180_000:
            continue
        arch = (m.get("archives") or {}).get("gltf") or (m.get("archives") or {}).get("glb") or {}
        size_mb = float(arch.get("size") or 0) / (1024 * 1024)
        if size_mb > 45.0:
            continue

        name_low = str(m.get("name", "")).lower()
        tag_str = " ".join(str(t.get("name", "")).lower() for t in (m.get("tags") or []) if isinstance(t, dict))
        hay = f"{name_low} {tag_str}"
        hay_words = set(re.findall(r"[a-z0-9]+", hay))

        if banned_tokens and (hay_words & banned_tokens):
            continue
        name_hits = sum(1 for t in req_tokens if t in name_low)
        tag_hits = sum(1 for t in req_tokens if t in hay_words)
        if req_tokens and (name_hits + tag_hits) == 0:
            continue

        lic = ((m.get("license") or {}).get("slug") or "").lower()
        score = max(0, 40 - rank * 2) * 10 + name_hits * 350 + tag_hits * 150
        if "by" in lic or "cc0" in lic:
            score += 180
        if "nc" not in lic and "nd" not in lic:
            score += 120
        score += min(120, int(m.get("likeCount") or 0))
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
    ordered_keys = ordered_keys[:20]

    assets = {}
    credits = []
    for k in ordered_keys:
        q, req_tokens, banned = prepare_query(k)
        if q is None:
            print(f"[VFX PROCEDURAL SKIP] {k} (handled natively in Blender)")
            continue
        try:
            m = search_model(token, q, req_tokens, banned)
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
    print(f"Saved {len(assets)} verified Sketchfab 3D assets -> {args.out_manifest}")

if __name__ == "__main__":
    main()
