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
        "what if every twice as 3d",
        "what if you kept speeding up 3d",
        "what if every step punch jump twice",
        "what if you dropped from space 3d simulation",
    ],
    "Cosmic & Dimensions": [
        "what if you were dimensional being 3d",
        "what if you absorbed percent of the sun 3d",
        "what if you shrunk every second 3d",
        "what if gravity pulled sideways 3d",
    ],
    "Rule-Breaking Powers": [
        "what if nobody could say no to you",
        "what if everything you touched 3d",
        "what if you had 1 hp in real life",
        "what if one second lasted twice as long",
    ],
    "Impossible Scale": [
        "what if one ant grew twice as big",
        "what if every raindrop weighed",
        "what if you never stopped growing 3d",
        "what if you threw a coin never slowed down",
    ],
}

BLOCKED_CHANNELS = (
    "peekaboo", "binocs", "infographics", "kurzgesagt", "bright side",
    "ridddle", "watchmojo", "mrbeast", "cocomelon", "pinkfong", "t-series",
    "ted-ed", "veritasium", "vsauce", "reallifelore", "be amazed",
    "brainy dose", "dhar mann", "film theory", "game theory", "kyle hill",
    "meet arnold", "zack d", "corridor crew", "minutephysics", "pbs space", "boxoffice", "cole's ants", "antscanada", "hafu go",
)
BLOCKED_EXACT_CHANNELS = {"what if", "what if show", "in a nutshell", "science insider", "insider"}
BLOCKED_TITLES = (
    "roblox", "minecraft", "fortnite", "gta ", "gameplay", "playthrough",
    "reaction", "reacts to", "official trailer", "teaser trailer", "full movie",
    "kids song", "nursery", "for kids", "dr. binocs", "peekaboo kidz",
    "compilation", "top 100", "podcast", "interview", "live stream", "#shorts", "paw patrol", "movie clip", "| clip", "cardboard craft", "i caught", "ant colony", "ant farm",
)
UNIVERSAL_TOKENS = (
    "what if", "every", "twice", "double", "1%", "never", "without", "always",
    "step", "jump", "punch", "sneeze", "blink", "drop", "rain", "coin", "ant",
    "gold", "gravity", "speed", "light", "earth", "sun", "moon", "ocean",
    "second", "minute", "hour", "shrink", "grow", "heavy", "dimension",
    "black hole", "freeze", "invisible", "say no", "touch", "weight", "fall",
)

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

def find_first(node, target_key: str):
    if isinstance(node, dict):
        if target_key in node and isinstance(node[target_key], dict):
            return node[target_key]
        for k, v in node.items():
            if k in ("thumbnails", "trackingParams"):
                continue
            res = find_first(v, target_key)
            if res is not None:
                return res
    elif isinstance(node, list):
        for item in node:
            res = find_first(item, target_key)
            if res is not None:
                return res
    return None

def read_text(obj) -> str:
    if not isinstance(obj, dict):
        return ""
    if obj.get("simpleText"):
        return str(obj["simpleText"]).strip()
    runs = obj.get("runs") or []
    return "".join(str(r.get("text", "")) for r in runs if isinstance(r, dict)).strip()

def parse_compact(raw: str) -> int:
    clean = raw.upper().replace(",", "").replace("VIEWS", "").replace("SUBSCRIBERS", "").replace("VIDEOS", "").strip()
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

def parse_age_days(joined: str) -> int:
    clean = re.sub(r"(?i)^joined\s+", "", joined.strip()).strip()
    if not clean:
        return -1
    for fmt in ("%b %d, %Y", "%d %b %Y", "%B %d, %Y"):
        try:
            dt = datetime.strptime(clean, fmt).replace(tzinfo=timezone.utc)
            return max(0, (datetime.now(timezone.utc) - dt).days)
        except Exception:
            continue
    return -1

def is_blocked(channel: str, title: str) -> bool:
    c_low = channel.lower().strip()
    t_low = title.lower().strip()
    if c_low in BLOCKED_EXACT_CHANNELS:
        return True
    if any(b in c_low for b in BLOCKED_CHANNELS):
        return True
    if any(b in t_low for b in BLOCKED_TITLES):
        return True
    return False

def compute_all_iq(title: str, dur: int) -> int:
    low = title.lower()
    score = 45
    if low.startswith("what if"):
        score += 20
    hits = sum(1 for tok in UNIVERSAL_TOKENS if tok in low)
    score += min(28, hits * 7)
    if re.search(r"\b\d+", low):
        score += 8
    if 540 <= dur <= 1320:
        score += 8
    if 24 <= len(title) <= 68:
        score += 6
    return max(10, min(99, score))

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
            if len(vid) == 11 and title and 300 <= dur <= 2100 and views >= 15_000 and not is_blocked(ch_name, title):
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

def fetch_channel_stats(ch_url: str):
    if not ch_url:
        return 0, 0, "", -1
    base = ch_url.rstrip("/")
    html = fetch_text(f"{base}/about") or fetch_text(base)
    if not html:
        return 0, 0, "", -1

    subs, vids, joined = 0, 0, ""
    data = extract_initial_data(html)
    if data:
        about_vm = find_first(data, "aboutChannelViewModel")
        if about_vm:
            if about_vm.get("subscriberCountText"):
                subs = parse_compact(str(about_vm["subscriberCountText"]))
            if about_vm.get("videoCountText"):
                vids = parse_compact(str(about_vm["videoCountText"]))
            jt = about_vm.get("joinedDateText")
            if isinstance(jt, dict):
                joined = str(jt.get("content") or read_text(jt) or "")
            elif isinstance(jt, str):
                joined = jt

        meta_vm = find_first(data, "contentMetadataViewModel")
        if meta_vm:
            for row in meta_vm.get("metadataRows") or []:
                for part in row.get("metadataParts") or []:
                    cands = [
                        str((part.get("text") or {}).get("content", "")),
                        str(part.get("accessibilityLabel", "")),
                    ]
                    for txt in cands:
                        low = txt.lower()
                        if subs <= 0 and "subscriber" in low:
                            m = re.search(r"([0-9,]+(?:\.[0-9]+)?[\s\u00a0]*[KMB]?)\s+subscriber", txt, re.I)
                            if m:
                                subs = parse_compact(m.group(1))
                        if vids <= 0 and "video" in low:
                            m = re.search(r"([0-9,]+(?:\.[0-9]+)?\s*[KMB]?)\s+video", txt, re.I)
                            if m:
                                vids = parse_compact(m.group(1))

    # Strictly structured subscriber metadata only (no loose HTML fallback)
    if vids <= 0:
        m = re.search(r'(?:videoCountText|accessibilityLabel|content|simpleText)"\s*:\s*"[^"]*?([0-9,]+(?:\.[0-9]+)?\s*[KMB]?)\s+videos?', html, re.I)
        if m:
            vids = parse_compact(m.group(1))
    if not joined:
        m = re.search(r"Joined\s+([A-Z][a-z]{2}\s+\d{1,2},\s+\d{4}|\d{1,2}\s+[A-Z][a-z]{2}\s+\d{4})", html)
        if m:
            joined = m.group(0)

    age_days = parse_age_days(joined)
    return subs, vids, re.sub(r"(?i)^joined\s+", "", joined).strip(), age_days

def breakout_rank(x) -> float:
    ratio = min(x["outlierScore"], 200.0) * 1.4
    age = x["channelAgeDays"]
    age_b = 55.0 if 0 <= age <= 120 else (35.0 if 121 <= age <= 365 else (12.0 if 366 <= age <= 730 else 0.0))
    vc = x["videoCount"]
    vid_b = 35.0 if 1 <= vc <= 15 else (18.0 if 16 <= vc <= 35 else 0.0)
    sub_b = 30.0 if 1 <= x["subscribers"] <= 10_000 else (18.0 if 10_001 <= x["subscribers"] <= 30_000 else 0.0)
    return ratio + age_b + vid_b + sub_b + (x["allIqScore"] * 0.6)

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
            if len(batch) < 4:
                html2 = fetch_text(f"https://www.youtube.com/results?search_query={enc}")
                data2 = extract_initial_data(html2)
                if data2:
                    collect_videos(data2, niche, batch)
            for item in batch:
                if item["videoId"] not in seen:
                    seen[item["videoId"]] = item
            time.sleep(0.35)

    cands = sorted(seen.values(), key=lambda x: x["views"], reverse=True)[:55]
    sub_cache = {}
    verified = []
    for item in cands:
        cu = item["channelUrl"]
        if cu not in sub_cache:
            sub_cache[cu] = fetch_channel_stats(cu)
            time.sleep(0.25)
        subs, vids, joined, age_days = sub_cache[cu]
        if subs <= 0 or subs > 120_000:
            continue
        if vids > 180:
            continue
        ratio = round(item["views"] / float(subs), 1)
        if ratio < 2.5 or (subs < 200 and ratio > 2500):
            continue
        is_new = (0 <= age_days <= 365) or (1 <= vids <= 25)
        item["subscribers"] = subs
        item["videoCount"] = vids
        item["joinedDate"] = joined
        item["channelAgeDays"] = age_days
        item["isNewChannel"] = is_new
        item["outlierScore"] = ratio
        item["allIqScore"] = compute_all_iq(item["title"], item["durationSec"])
        verified.append(item)

    if not verified:
        print("Warning: 0 verified small-channel breakouts found this run; preserving existing daily_outliers.json.")
        return

    verified.sort(key=breakout_rank, reverse=True)
    os.makedirs("cloud/data", exist_ok=True)
    payload = {
        "generatedAtUtc": datetime.now(timezone.utc).isoformat(),
        "count": len(verified),
        "outliers": verified[:35],
    }
    with open("cloud/data/daily_outliers.json", "w", encoding="utf-8") as f:
        json.dump(payload, f, indent=2)
    print(f"Saved {min(35, len(verified))} verified small-channel breakouts to cloud/data/daily_outliers.json")

if __name__ == "__main__":
    main()
