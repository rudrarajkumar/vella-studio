import argparse
import json

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--script", required=True)
    ap.add_argument("--out-blueprint", required=True)
    ap.add_argument("--visual-mode", default="hybrid_m2_m1")
    args = ap.parse_args()

    data = json.load(open(args.script, encoding="utf-8"))
    bp_scenes = []
    for sc in data.get("scenes") or []:
        low = (str(sc.get("visualSummary", "")) + " " + str(sc.get("narration", "")) + " " + " ".join(sc.get("assetsNeeded") or [])).lower()
        if any(k in low for k in ("space", "moon", "sun", "galaxy", "planet", "star", "universe")):
            env, mood = "deep_space", "cosmic_void"
        elif any(k in low for k in ("ocean", "sea", "wave", "water", "atlantic")):
            env, mood = "ocean_storm", "storm_blue"
        elif any(k in low for k in ("mountain", "everest", "snow", "peak")):
            env, mood = "mountain_peak", "golden_haze"
        elif any(k in low for k in ("lava", "volcano", "fire", "melt", "heat", "hot", "boiling", "desert")):
            env, mood = "desert_lava", "backlit_embers"
        elif any(k in low for k in ("school", "class", "desk", "tiffin", "japan", "india", "kitchen")):
            env, mood = "classroom_swap", "daylight_crisp"
        else:
            env, mood = "city_street", "golden_haze"

        objs = []
        if env == "deep_space":
            objs = [
                {"type": "planet_earth", "pos": [0.0, 6.0, 0.0], "scale": 2.2, "anim": "slow_spin"},
                {"type": "glowing_moon", "pos": [-4.5, 9.0, 2.0], "scale": 0.9, "anim": "slow_spin"},
            ]
        elif env == "classroom_swap":
            objs = [
                {"type": "human_standing", "pos": [-1.1, 0.2, 0.0], "scale": 0.85, "anim": "idle_bob"},
                {"type": "school_desk", "pos": [0.8, 0.6, 0.0], "scale": 1.0, "anim": "idle_bob"},
                {"type": "tiffin_box", "pos": [0.8, 0.6, 0.82], "scale": 1.0, "anim": "idle_bob"},
            ]
        else:
            hero = "human_chair" if "chair" in low else ("human_running" if ("run" in low or "sprint" in low) else "human_standing")
            objs.append({"type": hero, "pos": [0.0, 0.0, 0.0], "scale": 1.0, "anim": "idle_bob"})
            if "ant" in low:
                objs.append({"type": "giant_ant", "pos": [2.2, 1.8, 0.0], "scale": 1.4, "anim": "idle_bob"})
            elif "rain" in low or "drop" in low:
                objs.append({"type": "giant_raindrop", "pos": [0.0, 1.5, 3.2], "scale": 1.3, "anim": "drop_slam"})
            elif env == "city_street":
                objs.append({"type": "yellow_taxi", "pos": [2.6, 2.2, 0.0], "scale": 1.0, "anim": "drive_past"})
            if any(k in low for k in ("boom", "shock", "crack", "melt", "steam", "blast")):
                objs.append({"type": "shockwave_ring", "pos": [0.0, 0.0, 0.25], "scale": 1.6, "anim": "expand_blast"})

        bp_scenes.append({
            "sceneNumber": int(sc.get("sceneNumber", len(bp_scenes) + 1)),
            "durationSec": 4.0,
            "environment": env,
            "mood": mood,
            "hdriQuery": "" if env == "deep_space" else "sunset",
            "polyHavenPropQuery": "",
            "cameraPreset": "slow_push_in",
            "toonOutlines": args.visual_mode != "mode2_cinema",
            "embersIntensity": 0.75 if mood == "backlit_embers" else 0.35,
            "hazeDensity": 0.4,
            "objects": objs,
        })

    with open(args.out_blueprint, "w", encoding="utf-8") as f:
        json.dump({"projectId": "auto", "fps": 24, "scenes": bp_scenes}, f, indent=2)
    print(f"Generated {len(bp_scenes)}-scene keyframe blueprint -> {args.out_blueprint}")

if __name__ == "__main__":
    main()
