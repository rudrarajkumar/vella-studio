import json
import os
import re
import time
import urllib.parse
import urllib.request
from datetime import datetime, timezone

UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

NICHES = {
    "Physics Escalation": [
        "what if every twice as strong 3d animation",
        "what if you kept speeding up couldnt stop 3d",
        "what if you dropped mount everest from space",
    ],
    "Cosmic & Dimensions": [
        "what if you were a fifth dimensional being",
        "what if you absorbed 1 percent of the sun",
        "what if you fell into a black hole 3d simulation",
    ],
    "Meme & Hero Battles": [
        "what if coughing baby fought hydrogen bomb 3d",
        "what if nobody could say no to you animation",
        "what if you had 1 hp in real life 3d",
    ],
    "Survival What-If": [
        "what if all humans disappeared 3d animation",
        "what if gravity stopped for 5 seconds 3d",
        "what if earth stopped spinning for 1 second",
    ],
}

def fetch_text(url: str) -> str:
    req = urllib.request.Request(
        url,
        headers={
            "User-Agent": UA,
            "Accept-Language": "en-US,en;q=0.9",
            "Cookie": "CONSENT=YES+cb; SOCS=CAI",
        },
    )
    try:
        with urllib.request.urlopen(req, timeout=18) as resp:
            return resp.read().decode("utf-8", errors="ignore")
    except Exception:
        return ""

def extract_initial_data(html: str):
    marker = "var ytInitialData = "
    idx = html.find(marker)
    if idx < 0:
        return None
    s = html.find("{", idx + len(marker))
    if s < 0:
        return None
    depth = 0
    in_str = False
    esc = False
    for i in range(s, len(html)):
        ch = html[i]
        if in_str:
            if esc:
                esc = False
            elif ch == "\\":
                esc = True
            elif ch == '"':
                in_str = False
        else:
            if ch == '"':
                in_str = True
            elif ch == "{":
                depth += 1
            elif ch == "}":
                depth -= 1
                if depth == 0:
                    try:
                        return json.loads(html[s : i + 1])
                    except Exception:
                        return None
    return None

def read_text(obj) -> str:
    if not isinstance(obj, dict):
        return ""
    if obj.get("simpleText"):
        return str(obj["simpleText"]).strip()
    runs = obj.get("runs") or []
    return "".join(str(r.get("text", "")) for r in runs if isinstance(r, dict)).strip()

def parse_compact(raw: str) -> int:
    clean = raw.upper().replace(",", "").replace("VIEWS", "").strip()
    m = re.search(r"([0-9]+(?:\.[0-9]+)?)\s*([KMB])?", clean)
    if not m:
        return 0
    val = float(m.group(1))
    mult = {"K": 1_000, "M": 1_000_000, "B": 1_000_000_000}.get(m.group(2) or "", 1)
    return int(val * mult)

def parse_dur(raw: str) -> int:
    parts = [int(p) for p in raw.strip().split(":") if p.isdigit()]
    if len(parts) == 2:
        return parts[0] * 60 + parts[1]
    if len(parts) == 3:
        return parts[0] * 3600 + parts[1] * 60 + parts[2]
    return 0

def collect_videos(node, niche, out):
    if isinstance(node, dict):
        if "videoRenderer" in node and isinstance(node["videoRenderer"], dict):
            vr = node["videoRenderer"]
            vid = str(vr.get("videoId", "")).strip()
            title = read_text(vr.get("title"))
            views = parse_compact(read_text(vr.get("viewCountText")))
            dur = parse_dur(read_text(vr.get("lengthText")))
            pub = read_text(vr.get("publishedTimeText"))
            runs = (vr.get("ownerText") or {}).get("runs") or []
            ch_name = runs[0].get("text", "Unknown") if runs else "Unknown"
            nav = (runs[0].get("navigationEndpoint") or {}) if runs else {}
            ch_path = (nav.get("browseEndpoint") or {}).get("canonicalBaseUrl") or \
                      ((nav.get("commandMetadata") or {}).get("webCommandMetadata") or {}).get("url") or ""
            ch_url = f"https://www.youtube.com{ch_path}" if ch_path.startswith("/") else ch_path
            if len(vid) == 11 and title and 300 <= dur <= 2400 and views >= 10_000:
                out.append({
                    "videoId": vid,
                    "title": title,
                    "channelName": ch_name,
                    "channelUrl": ch_url,
                    "views": views,
                    "subscribers": 0,
                    "durationSec": dur,
                    "publishedLabel": pub,
                    "outlierScore": 0.0,
                    "niche": niche,
                })
        else:
            for k, v in node.items():
                if k not in ("thumbnails", "trackingParams"):
                    collect_videos(v, niche, out)
    elif isinstance(node, list):
        for item in node:
            collect_videos(item, niche, out)

def main():
    seen = {}
    for niche, queries in NICHES.items():
        for q in queries:
            enc = urllib.parse.quote(q)
            html = fetch_text(f"https://www.youtube.com/results?search_query={enc}&sp=EgIYAw%3D%3D")
            data = extract_initial_data(html)
            batch = []
            if data:
                collect_videos(data, niche, batch)
            if len(batch) < 3:
                html2 = fetch_text(f"https://www.youtube.com/results?search_query={enc}")
                data2 = extract_initial_data(html2)
                if data2:
                    collect_videos(data2, niche, batch)
            for item in batch:
                if item["videoId"] not in seen:
                    seen[item["videoId"]] = item
            time.sleep(0.4)

    sub_cache = {}
    results = list(seen.values())
    results.sort(key=lambda x: x["views"], reverse=True)
    top = results[:40]
    if not top:
        print("Warning: 0 outliers returned this run; preserving existing daily_outliers.json.")
        return

    for item in top:
        cu = item["channelUrl"]
        if cu not in sub_cache:
            html = fetch_text(cu) if cu else ""
            m = re.search(r'(?:content|simpleText)"\s*:\s*"([0-9]+(?:\.[0-9]+)?\s*[KMB]?)\s+subscribers?', html, re.I)
            if not m:
                m = re.search(r"([0-9]+(?:\.[0-9]+)?\s*[KMB]?)\s+subscribers?", html, re.I)
            sub_cache[cu] = parse_compact(m.group(1)) if m else 0
            time.sleep(0.25)
        subs = sub_cache[cu]
        item["subscribers"] = subs
        item["outlierScore"] = round(item["views"] / max(subs, 1500), 1)

    top.sort(key=lambda x: (x["outlierScore"], x["views"]), reverse=True)
    os.makedirs("cloud/data", exist_ok=True)
    payload = {
        "generatedAtUtc": datetime.now(timezone.utc).isoformat(),
        "count": len(top),
        "outliers": top,
    }
    with open("cloud/data/daily_outliers.json", "w", encoding="utf-8") as f:
        json.dump(payload, f, indent=2)
    print(f"Saved {len(top)} viral outliers to cloud/data/daily_outliers.json")

if __name__ == "__main__":
    main()
