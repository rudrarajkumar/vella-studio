import hashlib
import json
import os
import re
import urllib.request
from datetime import datetime, timezone

UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

WEATHER_RE = re.compile(r"\b(storm|blizzard|hurricane|cyclone|typhoon|flood|flooding|snowstorm|heatwave|monsoon|tornado)\b", re.I)
SPACE_RE = re.compile(r"\b(eclipse|asteroid|comet|meteor|mars|nasa|isro|spacex|black hole|supermoon|solar flare|rocket launch)\b", re.I)
QUAKE_RE = re.compile(r"\b(earthquake|volcano|tsunami|eruption|ocean|shark|whale|titanic)\b", re.I)
WEALTH_RE = re.compile(r"\b(gold price|gold rate|billionaire|trillionaire|bitcoin|recession|bank crash)\b", re.I)
SCHOOL_RE = re.compile(r"\b(board exam|cbse|jee|neet|school holiday|japan travel|south korea|tokyo|seoul|shinkansen)\b", re.I)
TECH_RE = re.compile(r"\b(blackout|power outage|internet outage|cyberattack|humanoid robot|chatgpt|gemini|openai)\b", re.I)

def fetch_text(url: str) -> str:
    req = urllib.request.Request(url, headers={"User-Agent": UA, "Accept-Language": "en-US,en;q=0.9"})
    try:
        with urllib.request.urlopen(req, timeout=18) as r:
            return r.read().decode("utf-8", errors="ignore")
    except Exception:
        return ""

def extract_tag(block: str, tag: str) -> str:
    m = re.search(rf"<{tag}[^>]*>(?:<!\[CDATA\[)?(.*?)(?:\]\]>)?</{tag}>", block, re.S | re.I)
    if not m:
        return ""
    return (
        m.group(1)
        .replace("&amp;", "&")
        .replace("&quot;", '"')
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .strip()
    )

def calendar_signals():
    now = datetime.now(timezone.utc)
    m = now.month
    next_yr = now.year + 1
    if m == 12:
        return [
            {
                "id": "cal_ny_freeze",
                "keyword": f"New Year {next_yr} Countdown",
                "source": "30-Day Calendar Radar",
                "trafficLabel": "Peak: Dec 29 – Jan 3",
                "suggestedTitle": "What If Time Froze Worldwide at 11:59 PM on New Year's Eve?",
                "suggestedThumbText": "23:59:59 FOREVER",
                "suggestedMinutes": 13,
                "formatLabel": "Hybrid Mode 2+1 • Cinema Epic",
                "peakWindow": "Post 3-5 days before Jan 1",
            },
            {
                "id": "cal_winter_swap",
                "keyword": "Extreme Winter School Swap",
                "source": "30-Day Calendar Radar",
                "trafficLabel": "Peak: January Winter Wave",
                "suggestedTitle": "An Indian Kid and a Siberian Kid SWAP Winter School Days (-50°C vs 20°C)",
                "suggestedThumbText": "-50°C SCHOOL WALK",
                "suggestedMinutes": 10,
                "formatLabel": "Hybrid Mode 2+1 • Two-Worlds Swap",
                "peakWindow": "Peak throughout January",
            },
            {
                "id": "cal_perihelion",
                "keyword": "Earth Perihelion (Closest to Sun)",
                "source": "Astronomy Lookahead",
                "trafficLabel": "Peak: Early January",
                "suggestedTitle": "What If Earth Kept Getting 1% Closer to the Sun Every Morning?",
                "suggestedThumbText": "DAY 20: OCEANS BOIL",
                "suggestedMinutes": 14,
                "formatLabel": "Hybrid Mode 2+1 • Physics Escalation",
                "peakWindow": "Jan 2 – Jan 15",
            },
        ]
    return [
        {
            "id": "cal_evergreen_step",
            "keyword": "Universal Escalation Wave",
            "source": "Algorithm Lookahead",
            "trafficLabel": "Evergreen High-CTR",
            "suggestedTitle": "What If Every Step You Took Was Twice as Heavy?",
            "suggestedThumbText": "STEP 28: EARTH CRACKS",
            "suggestedMinutes": 14,
            "formatLabel": "Hybrid Mode 2+1 • Physics Escalation",
            "peakWindow": "Evergreen",
        },
        {
            "id": "cal_evergreen_swap",
            "keyword": "Global School Life Swap",
            "source": "30-Day Calendar Radar",
            "trafficLabel": "Dual-Audience Breakout",
            "suggestedTitle": "An Indian Student and a Finnish Student SWAP Exam Week (1 Rule)",
            "suggestedThumbText": "0 HOMEWORK VS 14 HRS",
            "suggestedMinutes": 10,
            "formatLabel": "Hybrid Mode 2+1 • Two-Worlds Swap",
            "peakWindow": "Next 14 days",
        },
    ]

def convert_kw(kw: str, geo: str, traffic: str):
    if WEATHER_RE.search(kw):
        title, thumb, mins = "What If One Single Mega-Storm Never Stopped Growing?", "DAY 10: BURIED", 13
    elif SPACE_RE.search(kw):
        title, thumb, mins = "What If You Sat in One Folding Chair While an Asteroid Approached Earth?", "10 SEC TO IMPACT", 14
    elif QUAKE_RE.search(kw):
        title, thumb, mins = "What If Every Ocean Wave Doubled in Height Every Hour?", "WAVE 14: OVER EVEREST", 13
    elif WEALTH_RE.search(kw):
        title, thumb, mins = "What If Everything You Touched Turned to Gold—Including the Air?", "1 BREATH = SOLID GOLD", 12
    elif SCHOOL_RE.search(kw):
        title, thumb, mins = "Two 12-Year-Olds From India & Japan SWAP Lives for 48 Hours (1 Rule)", "FIRST TO QUIT LOSES", 10
    elif TECH_RE.search(kw):
        title, thumb, mins = "What If Every Screen and Battery on Earth Died for 7 Days?", "HOUR 48: TOTAL SILENCE", 12
    else:
        return None
    stable_id = hashlib.md5(f"{geo}:{kw.lower()}".encode("utf-8")).hexdigest()[:8]
    return {
        "id": f"gt_{geo}_{stable_id}",
        "keyword": f"Trigger: {kw} ({geo})",
        "source": f"Google Trends {geo}",
        "trafficLabel": traffic or "Rising",
        "suggestedTitle": title,
        "suggestedThumbText": thumb,
        "suggestedMinutes": mins,
        "formatLabel": "Hybrid Mode 2+1 • 1-Rule Swap" if mins <= 11 else "Hybrid Mode 2+1 • Physics Epic",
        "peakWindow": "Live Rising Signal",
    }

def main():
    out = calendar_signals()
    seen = {x["suggestedTitle"].lower() for x in out}
    for geo in ("US", "IN"):
        xml = fetch_text(f"https://trends.google.com/trending/rss?geo={geo}")
        for m in list(re.finditer(r"<item>(.*?)</item>", xml, re.S))[:15]:
            blk = m.group(1)
            kw = extract_tag(blk, "title")
            traffic = extract_tag(blk, "ht:approx_traffic") or "Rising"
            if not (3 <= len(kw) <= 48):
                continue
            item = convert_kw(kw, geo, traffic)
            if item and item["suggestedTitle"].lower() not in seen:
                seen.add(item["suggestedTitle"].lower())
                out.append(item)
    os.makedirs("cloud/data", exist_ok=True)
    with open("cloud/data/daily_trends.json", "w", encoding="utf-8") as f:
        json.dump({
            "generatedAtUtc": datetime.now(timezone.utc).isoformat(),
            "count": len(out),
            "trends": out[:16],
        }, f, indent=2)
    print(f"Saved {min(16, len(out))} trend signals to cloud/data/daily_trends.json")

if __name__ == "__main__":
    main()
