"""direct_scenes.py

Vella Studio — Blender 4.2 LTS (Cycles CUDA) 3D Scene Director
Project: "What If You Got Hotter Every Heartbeat?"
Mascot Anchor: Biscuit, a scruffy stray dachshund with one floppy ear and a crooked blue collar.

Uses exclusively verified downloaded Sketchfab GLB assets via `stage.spawn(...)`
and the 100% Blender 4.2 LTS CUDA-safe `stage` API.
"""


def _safe_move(stage, obj, end_loc, start_frame, end_frame):
    if obj is not None:
        stage.animate_move(
            obj,
            end_loc=end_loc,
            start_frame=start_frame,
            end_frame=end_frame,
        )


def _safe_rotate(stage, obj, end_rot_deg, start_frame, end_frame):
    if obj is not None:
        stage.animate_rotate(
            obj,
            end_rot_deg=end_rot_deg,
            start_frame=start_frame,
            end_frame=end_frame,
        )


def _safe_scale(stage, obj, end_scale, start_frame, end_frame):
    if obj is not None:
        stage.animate_scale(
            obj,
            end_scale=end_scale,
            start_frame=start_frame,
            end_frame=end_frame,
        )


def build_scene(stage, scene_num, total_frames):
    """Build and direct a single Mode-2 cinema-diorama scene (Scenes 1–36)."""
    tf = max(int(total_frames), 2)
    mid_f = max(tf // 2, 1)

    if scene_num == 1:
        # Scene #1 | BEAT 1 • 41°C | ONE RULE
        # Misty morning kitchen diorama: ceramic mug fractures in character's palm
        stage.set_environment(
            mood="warm_interior",
            hdri_query="misty morning kitchen sunlight",
            ground="wood_floor",
            haze=0.018,
        )
        stage.spawn(
            "kitchen_counter",
            loc=(0.0, 1.45, 0.0),
            rot_deg=(0.0, 0.0, 0.0),
            height_m=0.95,
        )
        hero = stage.spawn(
            "human_character",
            loc=(0.0, 0.25, 0.0),
            rot_deg=(0.0, 0.0, 180.0),
            height_m=1.75,
        )
        mug = stage.spawn(
            "ceramic_mug",
            loc=(0.20, -0.08, 1.06),
            rot_deg=(0.0, 0.0, 22.0),
            height_m=0.12,
        )
        _safe_rotate(stage, mug, end_rot_deg=(8.0, -6.0, 34.0), start_frame=mid_f, end_frame=tf)
        _safe_scale(stage, mug, end_scale=1.06, start_frame=mid_f, end_frame=tf)
        _safe_rotate(stage, hero, end_rot_deg=(0.0, 0.0, 176.0), start_frame=1, end_frame=tf)

        stage.add_glow_aura(
            loc=(0.20, -0.08, 1.10),
            radius=0.18,
            color=(1.0, 0.68, 0.28),
            strength=7.0,
            expand_to=0.52,
            total_frames=tf,
        )
        stage.add_embers(count=18, color=(1.0, 0.88, 0.68), total_frames=tf)
        stage.add_hero_light(
            loc=(2.2, 3.0, 2.4),
            energy=1100.0,
            color=(1.0, 0.78, 0.48),
            size=2.6,
        )
        stage.add_hero_light(
            loc=(-1.8, -1.6, 1.9),
            energy=220.0,
            color=(0.75, 0.86, 1.0),
            size=3.2,
        )
        stage.set_camera(
            start_loc=(-1.45, -2.55, 1.44),
            end_loc=(-0.85, -2.25, 1.36),
            target=(0.10, 0.10, 1.16),
            lens=50.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 2:
        # Scene #2 | BEAT 3 • 49°C
        # Close-up backlit shot bracing hands on counter, wristwatch glowing, pale fingertip smoke
        stage.set_environment(
            mood="storm_blue",
            hdri_query="cool blue morning interior mist",
            ground="wood_floor",
            haze=0.022,
        )
        stage.spawn(
            "kitchen_counter",
            loc=(0.0, 1.05, 0.0),
            rot_deg=(0.0, 0.0, 0.0),
            height_m=0.95,
        )
        hero = stage.spawn(
            "human_character",
            loc=(-0.10, -0.05, 0.0),
            rot_deg=(0.0, 0.0, 18.0),
            height_m=1.75,
        )
        watch = stage.spawn(
            "wristwatch",
            loc=(0.24, 0.42, 0.98),
            rot_deg=(12.0, 0.0, -35.0),
            height_m=0.08,
        )
        _safe_rotate(stage, hero, end_rot_deg=(0.0, 0.0, 12.0), start_frame=1, end_frame=tf)
        _safe_scale(stage, watch, end_scale=1.04, start_frame=1, end_frame=tf)

        stage.add_glow_aura(
            loc=(0.24, 0.42, 1.02),
            radius=0.22,
            color=(0.82, 0.90, 1.0),
            strength=5.5,
            expand_to=0.72,
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(-0.22, 0.45, 1.02),
            radius=0.20,
            color=(0.86, 0.92, 1.0),
            strength=4.5,
            expand_to=0.68,
            total_frames=tf,
        )
        stage.add_embers(count=24, color=(0.85, 0.92, 1.0), total_frames=tf)
        stage.add_hero_light(
            loc=(-1.8, 2.8, 2.2),
            energy=1050.0,
            color=(0.55, 0.78, 1.0),
            size=2.8,
        )
        stage.add_hero_light(
            loc=(1.4, 1.8, 1.5),
            energy=420.0,
            color=(1.0, 0.68, 0.36),
            size=1.8,
        )
        stage.set_camera(
            start_loc=(2.25, -1.35, 1.38),
            end_loc=(2.05, -0.95, 1.26),
            target=(0.12, 0.28, 1.12),
            lens=62.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 3:
        # Scene #3 | BEAT 6 • 66°C
        # Side-angle diorama of open glowing fridge: cold blue fog erupts into steam, milk jug warps
        stage.set_environment(
            mood="storm_blue",
            hdri_query="dim kitchen twilight interior",
            ground="wood_floor",
            haze=0.030,
        )
        stage.spawn(
            "refrigerator",
            loc=(1.40, 0.85, 0.0),
            rot_deg=(0.0, 0.0, -90.0),
            height_m=2.05,
        )
        stage.spawn(
            "kitchen_counter",
            loc=(-1.75, 1.65, 0.0),
            rot_deg=(0.0, 0.0, 0.0),
            height_m=0.95,
        )
        hero = stage.spawn(
            "human_character",
            loc=(-0.05, 0.10, 0.0),
            rot_deg=(0.0, 0.0, 78.0),
            height_m=1.75,
        )
        jug = stage.spawn(
            "milk_jug",
            loc=(0.55, 0.38, 1.05),
            rot_deg=(0.0, 0.0, 15.0),
            height_m=0.26,
        )
        _safe_rotate(stage, jug, end_rot_deg=(18.0, -14.0, 28.0), start_frame=1, end_frame=tf)
        _safe_scale(stage, jug, end_scale=1.22, start_frame=1, end_frame=tf)
        _safe_move(stage, hero, end_loc=(-0.15, 0.05, 0.0), start_frame=1, end_frame=tf)

        stage.add_glow_aura(
            loc=(1.05, 0.65, 1.30),
            radius=0.45,
            color=(0.35, 0.76, 1.0),
            strength=14.0,
            expand_to=1.35,
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(0.0, 0.12, 1.58),
            radius=0.35,
            color=(0.92, 0.96, 1.0),
            strength=9.0,
            expand_to=1.55,
            total_frames=tf,
        )
        stage.add_embers(count=42, color=(0.88, 0.95, 1.0), total_frames=tf)
        stage.add_hero_light(
            loc=(1.15, 0.60, 1.45),
            energy=1200.0,
            color=(0.38, 0.78, 1.0),
            size=1.4,
        )
        stage.add_hero_light(
            loc=(-1.4, 2.2, 2.2),
            energy=680.0,
            color=(1.0, 0.65, 0.32),
            size=2.5,
        )
        stage.set_camera(
            start_loc=(-1.55, -2.75, 1.42),
            end_loc=(-0.85, -2.50, 1.34),
            target=(0.35, 0.38, 1.24),
            lens=42.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 4:
        # Scene #4 | BEAT 8 • 79°C | MELT POINT
        # Tight comedic close-up pulling hand back from melting fridge handle
        stage.set_environment(
            mood="warm_interior",
            hdri_query="dim moody kitchen interior",
            ground="wood_floor",
            haze=0.025,
        )
        stage.spawn(
            "refrigerator_handle",
            loc=(1.05, 0.85, 0.0),
            rot_deg=(0.0, 0.0, -108.0),
            height_m=2.05,
        )
        hero = stage.spawn(
            "human_character",
            loc=(-0.12, 0.15, 0.0),
            rot_deg=(0.0, 0.0, 74.0),
            height_m=1.75,
        )
        _safe_move(stage, hero, end_loc=(-0.52, -0.05, 0.0), start_frame=1, end_frame=tf)

        stage.add_glow_aura(
            loc=(0.40, 0.46, 1.18),
            radius=0.18,
            color=(1.0, 0.56, 0.20),
            strength=10.0,
            expand_to=0.58,
            total_frames=tf,
        )
        stage.add_melting_puddle(
            loc=(0.42, 0.46, 0.02),
            radius=0.35,
            color=(0.55, 0.45, 0.40),
            total_frames=tf,
        )
        stage.add_embers(count=30, color=(0.95, 0.78, 0.55), total_frames=tf)
        stage.add_hero_light(
            loc=(0.6, 2.4, 2.1),
            energy=1100.0,
            color=(1.0, 0.76, 0.48),
            size=2.0,
        )
        stage.set_camera(
            start_loc=(-0.95, -2.25, 1.28),
            end_loc=(-1.15, -2.38, 1.24),
            target=(0.22, 0.42, 1.18),
            lens=72.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 5:
        # Scene #5 | BEAT 11 • 106°C | BOILING POINT
        # Backlit doorway stoop diorama: Biscuit looks up with crooked blue collar, thick steam billows
        stage.set_environment(
            mood="golden_haze",
            hdri_query="golden morning city fog",
            ground="asphalt",
            haze=0.028,
        )
        stage.spawn(
            "apartment_stoop",
            loc=(0.0, 1.85, 0.0),
            rot_deg=(0.0, 0.0, 180.0),
            height_m=2.60,
        )
        hero = stage.spawn(
            "human_character",
            loc=(-0.22, 0.35, 0.32),
            rot_deg=(0.0, 0.0, 168.0),
            height_m=1.75,
        )
        biscuit = stage.spawn(
            "dachshund_biscuit",
            loc=(0.68, -0.58, 0.0),
            rot_deg=(0.0, 0.0, -34.0),
            height_m=0.34,
        )
        collar = stage.spawn(
            "blue_collar",
            loc=(0.64, -0.48, 0.20),
            rot_deg=(15.0, -10.0, -34.0),
            height_m=0.11,
        )
        _safe_move(stage, biscuit, end_loc=(0.56, -0.42, 0.0), start_frame=1, end_frame=tf)
        _safe_move(stage, collar, end_loc=(0.52, -0.32, 0.20), start_frame=1, end_frame=tf)
        _safe_rotate(stage, hero, end_rot_deg=(0.0, 0.0, 160.0), start_frame=1, end_frame=tf)

        stage.add_glow_aura(
            loc=(-0.22, 0.35, 1.72),
            radius=0.50,
            color=(0.98, 0.96, 0.92),
            strength=11.0,
            expand_to=2.15,
            total_frames=tf,
        )
        stage.add_embers(count=52, color=(1.0, 0.94, 0.84), total_frames=tf)
        stage.add_hero_light(
            loc=(-1.5, 3.4, 2.8),
            energy=1450.0,
            color=(1.0, 0.78, 0.42),
            size=3.2,
        )
        stage.add_hero_light(
            loc=(1.8, -1.6, 1.2),
            energy=360.0,
            color=(0.72, 0.88, 1.0),
            size=2.4,
        )
        stage.set_camera(
            start_loc=(-1.45, -3.55, 1.15),
            end_loc=(-0.75, -3.10, 1.05),
            target=(0.15, 0.0, 0.95),
            lens=40.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 6:
        # Scene #6 | BEAT 14 • 141°C
        # Wide street diorama in amber sunrise: charred toast arcs toward bakery awning where Biscuit pounces
        stage.set_environment(
            mood="golden_haze",
            hdri_query="amber sunrise urban street",
            ground="asphalt",
            haze=0.024,
        )
        stage.spawn(
            "neighborhood_street",
            loc=(0.0, 3.6, 0.0),
            rot_deg=(0.0, 0.0, 0.0),
            height_m=4.8,
        )
        stage.spawn(
            "bakery_awning",
            loc=(2.45, 2.15, 0.0),
            rot_deg=(0.0, 0.0, -24.0),
            height_m=3.4,
        )
        hero = stage.spawn(
            "human_character",
            loc=(-1.60, 0.40, 0.0),
            rot_deg=(0.0, 0.0, 112.0),
            height_m=1.75,
        )
        toast = stage.spawn(
            "burnt_toast",
            loc=(-0.85, 0.45, 1.48),
            rot_deg=(15.0, 0.0, 20.0),
            height_m=0.14,
        )
        biscuit = stage.spawn(
            "dachshund_biscuit",
            loc=(1.95, 0.85, 0.0),
            rot_deg=(0.0, 0.0, -108.0),
            height_m=0.34,
        )
        collar = stage.spawn(
            "blue_collar",
            loc=(1.86, 0.82, 0.20),
            rot_deg=(16.0, 8.0, -108.0),
            height_m=0.11,
        )
        _safe_move(stage, toast, end_loc=(1.38, 0.62, 0.10), start_frame=1, end_frame=tf)
        _safe_rotate(stage, toast, end_rot_deg=(390.0, 140.0, 210.0), start_frame=1, end_frame=tf)
        _safe_move(stage, biscuit, end_loc=(1.46, 0.65, 0.0), start_frame=1, end_frame=tf)
        _safe_move(stage, collar, end_loc=(1.38, 0.62, 0.20), start_frame=1, end_frame=tf)
        _safe_rotate(stage, hero, end_rot_deg=(0.0, 0.0, 96.0), start_frame=1, end_frame=tf)

        stage.add_glow_aura(
            loc=(-1.60, 0.40, 1.52),
            radius=0.36,
            color=(1.0, 0.62, 0.24),
            strength=10.0,
            expand_to=1.25,
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(2.25, 1.65, 1.45),
            radius=0.75,
            color=(1.0, 0.74, 0.36),
            strength=9.0,
            expand_to=1.20,
            total_frames=tf,
        )
        stage.add_embers(count=48, color=(1.0, 0.64, 0.22), total_frames=tf)
        stage.add_hero_light(
            loc=(-3.0, 4.5, 3.2),
            energy=1600.0,
            color=(1.0, 0.70, 0.34),
            size=3.5,
        )
        stage.set_camera(
            start_loc=(-0.65, -5.10, 1.62),
            end_loc=(0.75, -4.55, 1.44),
            target=(0.20, 0.65, 0.92),
            lens=32.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 7:
        # Scene #7 | BEAT 18 • 206°C | PANIC LOOP
        # Dynamic side-tracking backlit shot sprinting down foggy sidewalk past brick storefronts
        stage.set_environment(
            mood="golden_haze",
            hdri_query="foggy morning city street",
            ground="asphalt",
            haze=0.026,
        )
        stage.spawn(
            "city_sidewalk",
            loc=(0.0, 0.85, 0.0),
            rot_deg=(0.0, 0.0, 0.0),
            height_m=0.35,
        )
        stage.spawn(
            "brick_storefronts",
            loc=(-2.6, 3.9, 0.0),
            rot_deg=(0.0, 0.0, 0.0),
            height_m=5.5,
        )
        stage.spawn(
            "brick_storefronts",
            loc=(3.2, 3.9, 0.0),
            rot_deg=(0.0, 0.0, 0.0),
            height_m=5.5,
        )
        stage.spawn(
            "heat_distortion",
            loc=(4.2, -0.35, 0.0),
            rot_deg=(0.0, 0.0, 90.0),
            height_m=1.32,
        )
        hero = stage.spawn(
            "human_character",
            loc=(-2.35, 0.30, 0.0),
            rot_deg=(0.0, 0.0, 90.0),
            height_m=1.75,
        )
        _safe_move(stage, hero, end_loc=(2.35, 0.30, 0.0), start_frame=1, end_frame=tf)

        stage.add_glow_aura(
            loc=(-0.40, 0.35, 1.25),
            radius=0.55,
            color=(1.0, 0.72, 0.35),
            strength=14.0,
            expand_to=2.40,
            total_frames=tf,
        )
        stage.add_embers(count=60, color=(1.0, 0.82, 0.56), total_frames=tf)
        stage.add_hero_light(
            loc=(0.0, 3.2, 3.2),
            energy=1650.0,
            color=(1.0, 0.76, 0.42),
            size=3.6,
        )
        stage.set_camera(
            start_loc=(-2.55, -3.60, 1.35),
            end_loc=(2.20, -3.45, 1.30),
            target=(0.0, 0.30, 1.15),
            lens=38.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 8:
        # Scene #8 | BEAT 20 • 249°C
        # Low ground-level shot: lifted foot stretches melted black rubber off pavement with orange sparks
        stage.set_environment(
            mood="backlit_embers",
            hdri_query="hazy morning urban asphalt",
            ground="asphalt",
            haze=0.020,
        )
        stage.spawn(
            "city_sidewalk",
            loc=(0.0, 0.65, 0.0),
            rot_deg=(0.0, 0.0, 0.0),
            height_m=0.32,
        )
        stage.spawn(
            "human_character",
            loc=(0.0, 0.40, 0.06),
            rot_deg=(0.0, 0.0, 112.0),
            height_m=1.75,
        )
        sneaker = stage.spawn(
            "melted_sneaker",
            loc=(-0.18, 0.12, 0.10),
            rot_deg=(-18.0, 6.0, 105.0),
            height_m=0.28,
        )
        _safe_move(stage, sneaker, end_loc=(-0.18, 0.12, 0.36), start_frame=1, end_frame=tf)
        _safe_rotate(stage, sneaker, end_rot_deg=(-32.0, 10.0, 105.0), start_frame=1, end_frame=tf)

        stage.add_melting_puddle(
            loc=(-0.18, 0.12, 0.02),
            radius=0.58,
            color=(1.0, 0.34, 0.05),
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(-0.18, 0.12, 0.12),
            radius=0.20,
            color=(1.0, 0.42, 0.08),
            strength=13.0,
            expand_to=0.55,
            total_frames=tf,
        )
        stage.add_embers(count=55, color=(1.0, 0.48, 0.10), total_frames=tf)
        stage.add_hero_light(
            loc=(0.6, 2.6, 1.2),
            energy=1350.0,
            color=(1.0, 0.65, 0.30),
            size=2.2,
        )
        stage.set_camera(
            start_loc=(-1.55, -2.25, 0.36),
            end_loc=(-1.15, -2.05, 0.42),
            target=(-0.10, 0.16, 0.24),
            lens=55.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 9:
        # Scene #9 | BEAT 20 • 249°C | FLASH POINT
        # Backlit crosswalk: flash ignition erupts against leg while rim-lit pedestrians step back
        stage.set_environment(
            mood="backlit_embers",
            hdri_query="misty urban crosswalk morning",
            ground="asphalt",
            haze=0.026,
        )
        stage.spawn(
            "city_sidewalk",
            loc=(0.0, 1.85, 0.0),
            rot_deg=(0.0, 0.0, 0.0),
            height_m=0.35,
        )
        stage.spawn(
            "brick_storefronts",
            loc=(0.0, 5.20, 0.0),
            rot_deg=(0.0, 0.0, 0.0),
            height_m=6.0,
        )
        stage.spawn(
            "human_character",
            loc=(0.0, 0.0, 0.0),
            rot_deg=(0.0, 0.0, 175.0),
            height_m=1.75,
        )
        ped_left = stage.spawn(
            "human_character",
            loc=(-2.05, 1.10, 0.0),
            rot_deg=(0.0, 0.0, 145.0),
            height_m=1.72,
        )
        ped_right = stage.spawn(
            "human_character",
            loc=(2.15, 1.25, 0.0),
            rot_deg=(0.0, 0.0, -140.0),
            height_m=1.78,
        )
        scrap = stage.spawn(
            "burnt_toast",
            loc=(0.24, -0.14, 0.42),
            rot_deg=(24.0, 12.0, 45.0),
            height_m=0.16,
        )
        _safe_move(stage, ped_left, end_loc=(-2.80, 1.75, 0.0), start_frame=1, end_frame=tf)
        _safe_move(stage, ped_right, end_loc=(2.90, 1.90, 0.0), start_frame=1, end_frame=tf)
        _safe_move(stage, scrap, end_loc=(0.65, -0.25, 1.45), start_frame=1, end_frame=tf)
        _safe_rotate(stage, scrap, end_rot_deg=(280.0, 160.0, 320.0), start_frame=1, end_frame=tf)

        stage.add_glow_aura(
            loc=(0.24, -0.10, 0.56),
            radius=0.35,
            color=(1.0, 0.46, 0.08),
            strength=22.0,
            expand_to=1.95,
            total_frames=tf,
        )
        stage.add_embers(count=90, color=(1.0, 0.48, 0.10), total_frames=tf)
        stage.add_hero_light(
            loc=(0.0, 3.2, 2.8),
            energy=1650.0,
            color=(1.0, 0.62, 0.25),
            size=3.2,
        )
        stage.set_camera(
            start_loc=(-0.95, -4.40, 1.15),
            end_loc=(0.55, -3.80, 1.25),
            target=(0.0, 0.20, 0.95),
            lens=38.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 10:
        # Scene #10 | BEAT 24 • 364°C
        # Misty intersection: intense heat shimmer ripples outward, softening nearby car front bumper
        stage.set_environment(
            mood="backlit_embers",
            hdri_query="foggy city intersection morning",
            ground="asphalt",
            haze=0.030,
        )
        stage.spawn(
            "neighborhood_street",
            loc=(0.0, 4.10, 0.0),
            rot_deg=(0.0, 0.0, 0.0),
            height_m=5.2,
        )
        stage.spawn(
            "human_character",
            loc=(-0.90, 0.10, 0.0),
            rot_deg=(0.0, 0.0, 160.0),
            height_m=1.75,
        )
        car = stage.spawn(
            "heat_distortion",
            loc=(1.85, 0.65, 0.0),
            rot_deg=(0.0, 0.0, -115.0),
            height_m=1.38,
        )
        _safe_scale(stage, car, end_scale=0.95, start_frame=1, end_frame=tf)
        _safe_rotate(stage, car, end_rot_deg=(4.0, -3.0, -115.0), start_frame=1, end_frame=tf)

        stage.add_glow_aura(
            loc=(-0.90, 0.10, 1.08),
            radius=0.75,
            color=(1.0, 0.45, 0.08),
            strength=20.0,
            expand_to=3.60,
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(0.78, 0.45, 0.56),
            radius=0.35,
            color=(1.0, 0.68, 0.20),
            strength=12.0,
            expand_to=1.10,
            total_frames=tf,
        )
        stage.add_melting_puddle(
            loc=(0.95, 0.45, 0.02),
            radius=0.95,
            color=(1.0, 0.32, 0.05),
            total_frames=tf,
        )
        stage.add_embers(count=70, color=(1.0, 0.52, 0.12), total_frames=tf)
        stage.add_hero_light(
            loc=(-1.2, 3.0, 2.6),
            energy=1600.0,
            color=(1.0, 0.60, 0.22),
            size=3.2,
        )
        stage.set_camera(
            start_loc=(-1.45, -4.80, 1.35),
            end_loc=(-0.20, -4.20, 1.25),
            target=(0.30, 0.35, 1.05),
            lens=35.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 11:
        # Scene #11 | BEAT 28 • 534°C | HUMAN EMBER
        # Dramatic close-up backlit shot against dark blue fog: cherry-red Draper glow illuminates dust/ash
        stage.set_environment(
            mood="storm_blue",
            hdri_query="dark blue morning fog street",
            ground="asphalt",
            haze=0.032,
        )
        stage.spawn(
            "brick_storefronts",
            loc=(0.0, 6.20, 0.0),
            rot_deg=(0.0, 0.0, 0.0),
            height_m=6.0,
        )
        hero = stage.spawn(
            "human_character",
            loc=(0.0, 0.20, 0.0),
            rot_deg=(0.0, 0.0, 180.0),
            height_m=1.75,
        )
        _safe_rotate(stage, hero, end_rot_deg=(0.0, 0.0, 174.0), start_frame=1, end_frame=tf)

        stage.add_glow_aura(
            loc=(0.0, 0.0, 1.28),
            radius=0.45,
            color=(1.0, 0.10, 0.04),
            strength=22.0,
            expand_to=2.25,
            total_frames=tf,
        )
        stage.add_embers(count=95, color=(1.0, 0.20, 0.06), total_frames=tf)
        stage.add_hero_light(
            loc=(0.0, -0.35, 1.32),
            energy=1200.0,
            color=(1.0, 0.14, 0.05),
            size=1.2,
        )
        stage.add_hero_light(
            loc=(0.0, 3.2, 2.4),
            energy=1150.0,
            color=(0.32, 0.56, 1.0),
            size=3.0,
        )
        stage.set_camera(
            start_loc=(-0.62, -2.55, 1.42),
            end_loc=(0.45, -2.45, 1.38),
            target=(0.0, 0.15, 1.35),
            lens=64.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 12:
        # Scene #12 | BEAT 30 • 646°C
        # Over-the-shoulder backlit shot shaking glowing red hands frantically as sparks flick into air
        stage.set_environment(
            mood="backlit_embers",
            hdri_query="hazy urban boulevard dusk",
            ground="asphalt",
            haze=0.028,
        )
        stage.spawn(
            "neighborhood_street",
            loc=(0.0, 5.50, 0.0),
            rot_deg=(0.0, 0.0, 0.0),
            height_m=5.5,
        )
        hero = stage.spawn(
            "human_character",
            loc=(0.0, 0.20, 0.0),
            rot_deg=(0.0, 0.0, 18.0),
            height_m=1.75,
        )
        _safe_rotate(stage, hero, end_rot_deg=(0.0, 0.0, -14.0), start_frame=1, end_frame=tf)

        stage.add_glow_aura(
            loc=(0.24, 0.55, 1.18),
            radius=0.38,
            color=(1.0, 0.20, 0.04),
            strength=24.0,
            expand_to=1.55,
            total_frames=tf,
        )
        stage.add_embers(count=115, color=(1.0, 0.34, 0.06), total_frames=tf)
        stage.add_hero_light(
            loc=(0.4, 3.4, 2.2),
            energy=1650.0,
            color=(1.0, 0.42, 0.12),
            size=3.0,
        )
        stage.set_camera(
            start_loc=(-1.35, -2.35, 1.56),
            end_loc=(-1.05, -2.15, 1.52),
            target=(0.15, 0.45, 1.28),
            lens=50.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 13:
        # Scene #13 | BEAT 33 • 859°C | TIRE BLOWOUT
        # High-angle city boulevard diorama: molten footprints sink into asphalt, parked cars dip onto blown tires
        stage.set_environment(
            mood="crimson_apocalypse",
            hdri_query="smoky city boulevard orange haze",
            ground="asphalt",
            haze=0.032,
        )
        stage.spawn(
            "neighborhood_street",
            loc=(0.0, 4.60, 0.0),
            rot_deg=(0.0, 0.0, 0.0),
            height_m=5.6,
        )
        hero = stage.spawn(
            "human_character",
            loc=(-1.20, 0.20, 0.0),
            rot_deg=(0.0, 0.0, 90.0),
            height_m=1.75,
        )
        car_left = stage.spawn(
            "heat_distortion",
            loc=(-1.85, 2.10, 0.0),
            rot_deg=(0.0, 0.0, 90.0),
            height_m=1.35,
        )
        car_right = stage.spawn(
            "heat_distortion",
            loc=(2.35, 2.10, 0.0),
            rot_deg=(0.0, 0.0, 90.0),
            height_m=1.35,
        )
        _safe_move(stage, hero, end_loc=(0.65, 0.20, 0.0), start_frame=1, end_frame=tf)
        _safe_move(stage, car_left, end_loc=(-1.85, 2.10, -0.08), start_frame=mid_f, end_frame=tf)
        _safe_rotate(stage, car_left, end_rot_deg=(6.0, -5.0, 90.0), start_frame=mid_f, end_frame=tf)
        _safe_move(stage, car_right, end_loc=(2.35, 2.10, -0.08), start_frame=mid_f, end_frame=tf)
        _safe_rotate(stage, car_right, end_rot_deg=(-6.0, 5.0, 90.0), start_frame=mid_f, end_frame=tf)

        stage.add_melting_puddle(loc=(-1.15, 0.20, 0.02), radius=0.85, color=(1.0, 0.28, 0.03), total_frames=tf)
        stage.add_melting_puddle(loc=(-0.25, 0.20, 0.02), radius=0.95, color=(1.0, 0.34, 0.04), total_frames=tf)
        stage.add_melting_puddle(loc=(0.65, 0.20, 0.02), radius=1.05, color=(1.0, 0.38, 0.05), total_frames=tf)
        stage.add_glow_aura(
            loc=(-0.20, 0.20, 1.15),
            radius=0.85,
            color=(1.0, 0.32, 0.04),
            strength=28.0,
            expand_to=2.80,
            total_frames=tf,
        )
        stage.add_embers(count=130, color=(1.0, 0.44, 0.08), total_frames=tf)
        stage.add_hero_light(loc=(-1.6, 1.6, 1.1), energy=900.0, color=(1.0, 0.55, 0.05), size=1.5)
        stage.add_hero_light(loc=(2.2, 1.6, 1.1), energy=900.0, color=(1.0, 0.55, 0.05), size=1.5)
        stage.add_hero_light(loc=(0.0, 3.8, 4.2), energy=1800.0, color=(1.0, 0.48, 0.14), size=4.0)
        stage.set_camera(
            start_loc=(-2.35, -4.75, 3.55),
            end_loc=(1.15, -4.35, 3.15),
            target=(0.0, 0.75, 0.75),
            lens=35.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 14:
        # Scene #14 | BEAT 36 • 1,144°C | LAVA HEAT
        # Emotional split-depth diorama from inside warm bakery: Biscuit at glass watching blazing figure far down street
        stage.set_environment(
            mood="backlit_embers",
            hdri_query="fiery dusk urban fog",
            ground="wood_floor",
            haze=0.028,
        )
        stage.spawn(
            "bakery_awning",
            loc=(0.0, 2.55, 0.0),
            rot_deg=(0.0, 0.0, 180.0),
            height_m=3.4,
        )
        biscuit = stage.spawn(
            "dachshund_biscuit",
            loc=(-0.45, -0.25, 0.0),
            rot_deg=(0.0, 0.0, 18.0),
            height_m=0.36,
        )
        collar = stage.spawn(
            "blue_collar",
            loc=(-0.41, -0.12, 0.22),
            rot_deg=(16.0, -12.0, 18.0),
            height_m=0.11,
        )
        stage.spawn(
            "human_character",
            loc=(1.40, 4.35, 0.0),
            rot_deg=(0.0, 0.0, 180.0),
            height_m=1.75,
        )
        _safe_rotate(stage, biscuit, end_rot_deg=(0.0, 0.0, 24.0), start_frame=1, end_frame=tf)
        _safe_rotate(stage, collar, end_rot_deg=(16.0, -12.0, 24.0), start_frame=1, end_frame=tf)

        stage.add_glow_aura(
            loc=(1.40, 4.35, 1.15),
            radius=0.85,
            color=(1.0, 0.42, 0.04),
            strength=32.0,
            expand_to=3.20,
            total_frames=tf,
        )
        stage.add_melting_puddle(
            loc=(1.40, 4.35, 0.02),
            radius=1.80,
            color=(1.0, 0.36, 0.04),
            total_frames=tf,
        )
        stage.add_embers(count=95, color=(1.0, 0.52, 0.10), total_frames=tf)
        stage.add_hero_light(
            loc=(1.40, 3.80, 1.60),
            energy=2200.0,
            color=(1.0, 0.48, 0.08),
            size=2.6,
        )
        stage.add_hero_light(
            loc=(-1.60, -0.80, 1.50),
            energy=420.0,
            color=(1.0, 0.78, 0.48),
            size=2.2,
        )
        stage.set_camera(
            start_loc=(-1.35, -2.55, 0.55),
            end_loc=(-0.95, -2.35, 0.50),
            target=(0.12, 0.85, 0.48),
            lens=45.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 15:
        # Scene #15 | BEAT 40 • 1,675°C | STEEL MELTS
        # Epic downtown action frame: volumetric steam wall explodes around blazing yellow-white character
        stage.set_environment(
            mood="crimson_apocalypse",
            hdri_query="apocalyptic fiery downtown smoke",
            ground="lava",
            haze=0.036,
        )
        stage.spawn("brick_storefronts", loc=(-3.80, 5.00, 0.0), rot_deg=(0.0, 0.0, 0.0), height_m=6.2)
        stage.spawn("brick_storefronts", loc=(3.80, 5.00, 0.0), rot_deg=(0.0, 0.0, 0.0), height_m=6.2)
        stage.spawn("city_sidewalk", loc=(0.0, 1.85, 0.0), rot_deg=(0.0, 0.0, 0.0), height_m=0.35)
        car = stage.spawn(
            "heat_distortion",
            loc=(2.85, 1.40, 0.0),
            rot_deg=(6.0, -8.0, -135.0),
            height_m=1.35,
        )
        stage.spawn(
            "human_character",
            loc=(0.0, 0.20, 0.0),
            rot_deg=(0.0, 0.0, 180.0),
            height_m=1.75,
        )
        _safe_scale(stage, car, end_scale=0.90, start_frame=1, end_frame=tf)

        stage.add_glow_aura(
            loc=(0.0, 0.20, 1.15),
            radius=0.80,
            color=(1.0, 0.88, 0.42),
            strength=40.0,
            expand_to=2.60,
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(0.0, 0.20, 1.40),
            radius=1.55,
            color=(0.94, 0.96, 1.0),
            strength=16.0,
            expand_to=4.40,
            total_frames=tf,
        )
        stage.add_melting_puddle(
            loc=(0.0, 0.20, 0.02),
            radius=2.60,
            color=(1.0, 0.56, 0.08),
            total_frames=tf,
        )
        stage.add_embers(count=155, color=(1.0, 0.78, 0.30), total_frames=tf)
        stage.add_hero_light(loc=(0.0, 0.20, 1.60), energy=2600.0, color=(1.0, 0.90, 0.55), size=2.4)
        stage.add_hero_light(loc=(0.0, 4.20, 3.40), energy=1500.0, color=(0.75, 0.90, 1.0), size=4.0)
        stage.set_camera(
            start_loc=(-1.60, -5.00, 1.35),
            end_loc=(1.20, -4.50, 1.55),
            target=(0.0, 0.20, 1.15),
            lens=30.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 16:
        # Scene #16 | BEAT 43 • 2,229°C
        # Witty side-angle shot glancing sideways at molten orange beads dripping onto glassed sidewalk
        stage.set_environment(
            mood="backlit_embers",
            hdri_query="intense orange heat haze city",
            ground="lava",
            haze=0.028,
        )
        stage.spawn("city_sidewalk", loc=(0.0, 0.55, 0.0), rot_deg=(0.0, 0.0, 0.0), height_m=0.35)
        stage.spawn("brick_storefronts", loc=(2.40, 4.80, 0.0), rot_deg=(0.0, 0.0, 0.0), height_m=5.8)
        hero = stage.spawn(
            "human_character",
            loc=(-0.65, 0.15, 0.0),
            rot_deg=(0.0, 0.0, 125.0),
            height_m=1.75,
        )
        _safe_rotate(stage, hero, end_rot_deg=(0.0, 0.0, 92.0), start_frame=1, end_frame=tf)

        stage.add_glow_aura(
            loc=(-0.65, 0.15, 1.15),
            radius=0.65,
            color=(1.0, 0.92, 0.56),
            strength=44.0,
            expand_to=1.95,
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(1.15, 0.40, 1.60),
            radius=0.28,
            color=(1.0, 0.48, 0.06),
            strength=26.0,
            expand_to=0.75,
            total_frames=tf,
        )
        stage.add_melting_puddle(
            loc=(1.15, 0.40, 0.02),
            radius=1.15,
            color=(1.0, 0.54, 0.08),
            total_frames=tf,
        )
        stage.add_embers(count=115, color=(1.0, 0.62, 0.14), total_frames=tf)
        stage.add_hero_light(loc=(0.2, 2.8, 2.4), energy=2200.0, color=(1.0, 0.82, 0.40), size=2.6)
        stage.set_camera(
            start_loc=(-2.00, -3.10, 1.35),
            end_loc=(-1.45, -2.85, 1.32),
            target=(0.15, 0.25, 1.15),
            lens=48.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 17:
        # Scene #17 | BEAT 48 • 3,590°C | NO METAL SURVIVES
        # Wide backlit coastal highway panorama: vitrified tracks trail behind blazing runner, metal sparks
        stage.set_environment(
            mood="crimson_apocalypse",
            hdri_query="dramatic fiery coastal twilight",
            ground="asphalt",
            haze=0.032,
        )
        stage.spawn("city_sidewalk", loc=(0.0, 1.25, 0.0), rot_deg=(0.0, 0.0, 0.0), height_m=0.35)
        car = stage.spawn(
            "heat_distortion",
            loc=(3.20, 1.60, 0.0),
            rot_deg=(4.0, 12.0, -110.0),
            height_m=1.35,
        )
        hero = stage.spawn(
            "human_character",
            loc=(-2.45, 0.20, 0.0),
            rot_deg=(0.0, 0.0, 90.0),
            height_m=1.75,
        )
        _safe_move(stage, hero, end_loc=(1.85, 0.20, 0.0), start_frame=1, end_frame=tf)
        _safe_scale(stage, car, end_scale=0.88, start_frame=1, end_frame=tf)

        stage.add_melting_puddle(loc=(-2.45, 0.20, 0.02), radius=1.25, color=(1.0, 0.68, 0.20), total_frames=tf)
        stage.add_melting_puddle(loc=(-0.75, 0.20, 0.02), radius=1.35, color=(1.0, 0.74, 0.26), total_frames=tf)
        stage.add_melting_puddle(loc=(0.95, 0.20, 0.02), radius=1.45, color=(1.0, 0.82, 0.34), total_frames=tf)
        stage.add_glow_aura(
            loc=(-0.20, 0.20, 1.15),
            radius=0.85,
            color=(1.0, 0.94, 0.68),
            strength=52.0,
            expand_to=3.10,
            total_frames=tf,
        )
        stage.add_embers(count=165, color=(1.0, 0.80, 0.38), total_frames=tf)
        stage.add_hero_light(loc=(0.0, 0.20, 1.80), energy=2800.0, color=(1.0, 0.92, 0.65), size=2.8)
        stage.add_hero_light(loc=(0.0, 4.80, 3.00), energy=1200.0, color=(0.38, 0.62, 0.95), size=4.5)
        stage.set_camera(
            start_loc=(-2.60, -5.20, 1.75),
            end_loc=(1.60, -4.80, 1.65),
            target=(-0.20, 0.30, 1.10),
            lens=28.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 18:
        # Scene #18 | BEAT 51 • 4,778°C
        # Twilight beach diorama: glowing glass trails across sand, spiraling vortex funnel above sprinting hero
        stage.set_environment(
            mood="backlit_embers",
            hdri_query="twilight stormy beach ocean",
            ground="desert",
            haze=0.035,
        )
        hero = stage.spawn(
            "human_character",
            loc=(-2.15, 0.10, 0.0),
            rot_deg=(0.0, 0.0, 82.0),
            height_m=1.75,
        )
        _safe_move(stage, hero, end_loc=(1.95, 0.55, 0.0), start_frame=1, end_frame=tf)

        stage.add_melting_puddle(loc=(-2.00, 0.12, 0.02), radius=1.20, color=(1.0, 0.78, 0.36), total_frames=tf)
        stage.add_melting_puddle(loc=(-0.35, 0.28, 0.02), radius=1.35, color=(1.0, 0.84, 0.46), total_frames=tf)
        stage.add_melting_puddle(loc=(1.25, 0.48, 0.02), radius=1.50, color=(1.0, 0.90, 0.58), total_frames=tf)
        stage.add_glow_aura(
            loc=(0.15, 0.35, 1.25),
            radius=0.80,
            color=(1.0, 0.95, 0.78),
            strength=56.0,
            expand_to=2.60,
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(0.15, 0.35, 2.85),
            radius=1.10,
            color=(1.0, 0.72, 0.30),
            strength=28.0,
            expand_to=3.80,
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(0.15, 0.35, 4.55),
            radius=1.55,
            color=(1.0, 0.56, 0.18),
            strength=18.0,
            expand_to=5.10,
            total_frames=tf,
        )
        stage.add_embers(count=185, color=(1.0, 0.84, 0.48), total_frames=tf)
        stage.add_hero_light(loc=(0.2, 0.4, 2.2), energy=3000.0, color=(1.0, 0.94, 0.76), size=3.0)
        stage.add_hero_light(loc=(2.5, 4.2, 2.8), energy=1100.0, color=(0.30, 0.58, 0.95), size=4.2)
        stage.set_camera(
            start_loc=(-2.00, -5.40, 1.45),
            end_loc=(1.40, -5.00, 1.85),
            target=(0.0, 0.35, 1.35),
            lens=30.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 19:
        # Scene #19 | BEAT 53 • 5,781°C | SUN SURFACE
        # Wide overlooking shot: hero blazes pure incandescent white like a fallen miniature sun
        stage.set_environment(
            mood="daylight_crisp",
            hdri_query="dramatic stormy ocean cliffs sunset",
            ground="ocean",
            haze=0.030,
        )
        stage.spawn(
            "human_character",
            loc=(0.0, 0.40, 0.0),
            rot_deg=(0.0, 0.0, 180.0),
            height_m=1.75,
        )
        stage.add_glow_aura(
            loc=(0.0, 0.40, 1.15),
            radius=0.95,
            color=(1.0, 0.99, 0.94),
            strength=68.0,
            expand_to=3.40,
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(0.0, 0.40, 1.65),
            radius=2.10,
            color=(1.0, 0.92, 0.78),
            strength=24.0,
            expand_to=6.20,
            total_frames=tf,
        )
        stage.add_melting_puddle(
            loc=(0.0, 0.40, 0.02),
            radius=3.20,
            color=(1.0, 0.95, 0.80),
            total_frames=tf,
        )
        stage.add_embers(count=165, color=(1.0, 0.98, 0.90), total_frames=tf)
        stage.add_hero_light(loc=(0.0, 0.40, 1.65), energy=3600.0, color=(1.0, 0.98, 0.92), size=3.2)
        stage.add_hero_light(loc=(0.0, 4.60, 4.00), energy=1400.0, color=(0.65, 0.82, 1.0), size=4.8)
        stage.set_camera(
            start_loc=(-2.75, -5.35, 2.85),
            end_loc=(1.75, -5.15, 2.45),
            target=(0.0, 0.40, 1.15),
            lens=28.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 20:
        # Scene #20 | BEAT 54 • 6,359°C
        # Dynamic slow-motion mid-air leap as blinding white-hot figure dives toward dark Pacific waves
        stage.set_environment(
            mood="storm_blue",
            hdri_query="dark stormy pacific ocean night",
            ground="ocean",
            haze=0.026,
        )
        hero = stage.spawn(
            "human_character",
            loc=(-1.55, 0.20, 2.35),
            rot_deg=(58.0, 12.0, 85.0),
            height_m=1.75,
        )
        _safe_move(stage, hero, end_loc=(1.40, 0.30, 0.55), start_frame=1, end_frame=tf)
        _safe_rotate(stage, hero, end_rot_deg=(82.0, 18.0, 85.0), start_frame=1, end_frame=tf)

        stage.add_glow_aura(
            loc=(0.0, 0.25, 1.55),
            radius=0.85,
            color=(0.96, 0.98, 1.0),
            strength=62.0,
            expand_to=2.85,
            total_frames=tf,
        )
        stage.add_embers(count=155, color=(0.94, 0.98, 1.0), total_frames=tf)
        stage.add_hero_light(loc=(0.0, 0.25, 1.65), energy=3200.0, color=(0.96, 0.99, 1.0), size=2.4)
        stage.add_hero_light(loc=(1.2, 3.2, 0.8), energy=1100.0, color=(0.14, 0.58, 0.88), size=3.8)
        stage.set_camera(
            start_loc=(-1.50, -4.40, 1.85),
            end_loc=(1.20, -4.00, 1.05),
            target=(0.0, 0.25, 1.45),
            lens=35.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 21:
        # Scene #21 | BEAT 55 • 6,995°C | STEAM SHIELD
        # Cross-section diorama of ocean impact: turbulent Leidenfrost steam sphere pushes back turquoise walls
        stage.set_environment(
            mood="storm_blue",
            hdri_query="underwater turquoise ocean light",
            ground="ocean",
            haze=0.042,
        )
        hero = stage.spawn(
            "human_character",
            loc=(0.0, 0.20, 0.65),
            rot_deg=(8.0, 0.0, 180.0),
            height_m=1.75,
        )
        _safe_move(stage, hero, end_loc=(0.0, 0.20, 0.35), start_frame=1, end_frame=tf)

        stage.add_glow_aura(
            loc=(0.0, 0.20, 1.35),
            radius=0.75,
            color=(1.0, 1.0, 1.0),
            strength=72.0,
            expand_to=2.20,
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(0.0, 0.20, 1.35),
            radius=1.65,
            color=(0.86, 0.97, 1.0),
            strength=26.0,
            expand_to=3.85,
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(-3.20, 0.60, 1.50),
            radius=1.50,
            color=(0.06, 0.68, 0.88),
            strength=16.0,
            expand_to=2.60,
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(3.20, 0.60, 1.50),
            radius=1.50,
            color=(0.06, 0.68, 0.88),
            strength=16.0,
            expand_to=2.60,
            total_frames=tf,
        )
        stage.add_embers(count=185, color=(0.88, 0.98, 1.0), total_frames=tf)
        stage.add_hero_light(loc=(0.0, 0.20, 1.45), energy=3400.0, color=(1.0, 1.0, 1.0), size=2.4)
        stage.add_hero_light(loc=(-3.4, 2.2, 2.2), energy=1500.0, color=(0.08, 0.72, 0.92), size=3.5)
        stage.add_hero_light(loc=(3.4, 2.2, 2.2), energy=1500.0, color=(0.08, 0.72, 0.92), size=3.5)
        stage.set_camera(
            start_loc=(-0.80, -5.20, 1.45),
            end_loc=(0.80, -4.80, 1.35),
            target=(0.0, 0.20, 1.35),
            lens=32.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 22:
        # Scene #22 | BEAT 62 • 13,632°C
        # High-altitude diorama: colossal backlit steam mushroom column erupts with concentric shockwave rings
        stage.set_environment(
            mood="storm_blue",
            hdri_query="stormy twilight ocean horizon",
            ground="ocean",
            haze=0.040,
        )
        stage.spawn(
            "human_character",
            loc=(0.0, 0.20, 0.0),
            rot_deg=(0.0, 0.0, 180.0),
            height_m=1.75,
        )
        stage.add_melting_puddle(
            loc=(0.0, 0.20, 0.02),
            radius=3.80,
            color=(0.72, 0.92, 1.0),
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(0.0, 0.20, 0.65),
            radius=1.40,
            color=(0.88, 0.96, 1.0),
            strength=34.0,
            expand_to=5.80,
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(0.0, 0.20, 2.45),
            radius=1.05,
            color=(0.94, 0.98, 1.0),
            strength=26.0,
            expand_to=3.40,
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(0.0, 0.20, 4.35),
            radius=1.65,
            color=(0.92, 0.97, 1.0),
            strength=24.0,
            expand_to=5.40,
            total_frames=tf,
        )
        stage.add_embers(count=205, color=(0.88, 0.96, 1.0), total_frames=tf)
        stage.add_hero_light(loc=(0.0, 0.20, 1.80), energy=3800.0, color=(0.84, 0.95, 1.0), size=3.4)
        stage.add_hero_light(loc=(0.0, 4.80, 4.50), energy=1400.0, color=(0.45, 0.72, 1.0), size=5.0)
        stage.set_camera(
            start_loc=(-2.20, -5.55, 3.20),
            end_loc=(1.60, -5.75, 3.80),
            target=(0.0, 0.20, 1.80),
            lens=26.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 23:
        # Scene #23 | BEAT 71 • 32,143°C | BEYOND LIGHTNING
        # Seabed crater: crackling blue-violet plasma arcs dance off hero on boiling dry ocean floor
        stage.set_environment(
            mood="storm_blue",
            hdri_query="electric lightning storm night",
            ground="lava",
            haze=0.036,
        )
        stage.spawn(
            "human_character",
            loc=(0.0, 0.20, 0.0),
            rot_deg=(0.0, 0.0, 180.0),
            height_m=1.75,
        )
        stage.add_melting_puddle(
            loc=(0.0, 0.20, 0.02),
            radius=3.40,
            color=(1.0, 0.42, 0.08),
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(0.0, 0.20, 1.15),
            radius=0.85,
            color=(0.48, 0.58, 1.0),
            strength=78.0,
            expand_to=3.20,
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(-1.45, 0.10, 1.40),
            radius=0.38,
            color=(0.64, 0.34, 1.0),
            strength=42.0,
            expand_to=1.65,
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(1.45, 0.10, 1.10),
            radius=0.38,
            color=(0.45, 0.72, 1.0),
            strength=42.0,
            expand_to=1.65,
            total_frames=tf,
        )
        stage.add_embers(count=210, color=(0.56, 0.68, 1.0), total_frames=tf)
        stage.add_hero_light(loc=(0.0, 2.80, 2.60), energy=3200.0, color=(0.56, 0.48, 1.0), size=3.2)
        stage.add_hero_light(loc=(0.0, -0.50, 0.35), energy=1500.0, color=(1.0, 0.40, 0.08), size=2.8)
        stage.set_camera(
            start_loc=(-1.80, -4.60, 1.15),
            end_loc=(1.40, -4.20, 1.35),
            target=(0.0, 0.20, 1.10),
            lens=32.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 24:
        # Scene #24 | BEAT 75 • 47,060°C
        # Brief witty mid-shot inside glowing plasma sphere: hero shrugs hopelessly as molten rock bubbles at ankles
        stage.set_environment(
            mood="crimson_apocalypse",
            hdri_query="volcanic plasma storm dark",
            ground="lava",
            haze=0.028,
        )
        hero = stage.spawn(
            "human_character",
            loc=(0.0, 0.20, 0.0),
            rot_deg=(0.0, 0.0, 180.0),
            height_m=1.75,
        )
        _safe_rotate(stage, hero, end_rot_deg=(0.0, 6.0, 172.0), start_frame=1, end_frame=tf)

        stage.add_melting_puddle(
            loc=(0.0, 0.20, 0.02),
            radius=1.85,
            color=(1.0, 0.46, 0.06),
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(0.0, 0.20, 1.15),
            radius=0.95,
            color=(0.52, 0.64, 1.0),
            strength=56.0,
            expand_to=2.45,
            total_frames=tf,
        )
        stage.add_embers(count=145, color=(0.68, 0.72, 1.0), total_frames=tf)
        stage.add_hero_light(loc=(0.0, 2.40, 2.00), energy=2600.0, color=(0.58, 0.72, 1.0), size=2.4)
        stage.add_hero_light(loc=(0.0, -0.40, 0.25), energy=1200.0, color=(1.0, 0.44, 0.08), size=2.0)
        stage.set_camera(
            start_loc=(-0.90, -3.10, 1.15),
            end_loc=(0.50, -2.90, 1.18),
            target=(0.0, 0.20, 1.05),
            lens=45.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 25:
        # Scene #25 | BEAT 85 • 122,062°C | SINKING IN ROCK
        # Geological cutaway diorama: dazzling blue-white streak sinks vertically through magma, pulsing shockwaves
        stage.set_environment(
            mood="crimson_apocalypse",
            hdri_query="deep volcanic magma chamber",
            ground="lava",
            haze=0.038,
        )
        hero = stage.spawn(
            "human_character",
            loc=(0.0, 0.20, 2.35),
            rot_deg=(0.0, 0.0, 180.0),
            height_m=1.75,
        )
        _safe_move(stage, hero, end_loc=(0.0, 0.20, -0.35), start_frame=1, end_frame=tf)

        stage.add_glow_aura(
            loc=(0.0, 0.20, 1.45),
            radius=0.75,
            color=(0.66, 0.88, 1.0),
            strength=92.0,
            expand_to=2.85,
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(0.0, 0.20, 0.65),
            radius=1.50,
            color=(1.0, 0.56, 0.08),
            strength=44.0,
            expand_to=5.60,
            total_frames=tf,
        )
        stage.add_melting_puddle(
            loc=(0.0, 0.20, 0.02),
            radius=3.80,
            color=(1.0, 0.44, 0.05),
            total_frames=tf,
        )
        stage.add_embers(count=215, color=(1.0, 0.66, 0.18), total_frames=tf)
        stage.add_hero_light(loc=(0.0, 0.20, 1.80), energy=3600.0, color=(0.72, 0.90, 1.0), size=2.6)
        stage.add_hero_light(loc=(0.0, 3.80, 1.20), energy=1800.0, color=(1.0, 0.32, 0.05), size=4.2)
        stage.set_camera(
            start_loc=(-1.60, -5.20, 2.20),
            end_loc=(1.20, -5.00, 1.05),
            target=(0.0, 0.20, 1.10),
            lens=30.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 26:
        # Scene #26 | BEAT 100 • 509,883°C | HALF A MILLION
        # Orbital Mode-2 view: piercing blue-white fissure strips luminous atmosphere into starfield
        stage.set_environment(
            mood="cosmic_void",
            hdri_query="deep space starfield earth orbit",
            ground="none",
            haze=0.022,
        )
        stage.spawn(
            "human_character",
            loc=(0.0, 0.60, 0.20),
            rot_deg=(0.0, 0.0, 180.0),
            height_m=1.75,
        )
        stage.add_glow_aura(
            loc=(0.0, 0.60, 1.10),
            radius=0.85,
            color=(0.60, 0.90, 1.0),
            strength=115.0,
            expand_to=3.80,
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(0.0, 0.60, 1.10),
            radius=2.10,
            color=(0.24, 0.64, 1.0),
            strength=36.0,
            expand_to=6.50,
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(0.0, 2.20, -2.10),
            radius=2.80,
            color=(0.16, 0.46, 0.96),
            strength=22.0,
            expand_to=3.40,
            total_frames=tf,
        )
        stage.add_embers(count=225, color=(0.56, 0.86, 1.0), total_frames=tf)
        stage.add_hero_light(loc=(0.0, 0.60, 1.25), energy=4200.0, color=(0.64, 0.90, 1.0), size=3.0)
        stage.set_camera(
            start_loc=(-2.55, -5.35, 2.10),
            end_loc=(2.15, -5.15, 1.70),
            target=(0.0, 0.60, 1.10),
            lens=28.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 27:
        # Scene #27 | BEAT 115 • 2,130,000°C
        # Poignant contrast shot: inside electric-blue plasma storm, golden memory flashes of Biscuit on stoop
        stage.set_environment(
            mood="cosmic_void",
            hdri_query="electric blue plasma storm",
            ground="none",
            haze=0.034,
        )
        hero = stage.spawn(
            "human_character",
            loc=(-1.40, -0.30, 0.0),
            rot_deg=(0.0, 0.0, 135.0),
            height_m=1.75,
        )
        stage.spawn(
            "apartment_stoop",
            loc=(1.25, 2.05, 0.0),
            rot_deg=(0.0, 0.0, -155.0),
            height_m=2.30,
        )
        biscuit = stage.spawn(
            "dachshund_biscuit",
            loc=(0.85, 0.85, 0.24),
            rot_deg=(0.0, 0.0, -140.0),
            height_m=0.35,
        )
        collar = stage.spawn(
            "blue_collar",
            loc=(0.80, 0.78, 0.44),
            rot_deg=(15.0, -10.0, -140.0),
            height_m=0.11,
        )
        _safe_rotate(stage, hero, end_rot_deg=(0.0, 0.0, 128.0), start_frame=1, end_frame=tf)
        _safe_rotate(stage, biscuit, end_rot_deg=(0.0, 0.0, -132.0), start_frame=1, end_frame=tf)
        _safe_rotate(stage, collar, end_rot_deg=(15.0, -10.0, -132.0), start_frame=1, end_frame=tf)

        stage.add_glow_aura(
            loc=(-1.40, -0.30, 1.15),
            radius=0.85,
            color=(0.28, 0.64, 1.0),
            strength=68.0,
            expand_to=3.20,
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(0.85, 0.85, 0.65),
            radius=0.75,
            color=(1.0, 0.78, 0.32),
            strength=24.0,
            expand_to=2.25,
            total_frames=tf,
        )
        stage.add_embers(count=155, color=(1.0, 0.82, 0.42), total_frames=tf)
        stage.add_hero_light(loc=(-1.8, 1.6, 2.2), energy=2600.0, color=(0.30, 0.66, 1.0), size=3.0)
        stage.add_hero_light(loc=(1.6, 2.4, 2.2), energy=1500.0, color=(1.0, 0.78, 0.36), size=2.6)
        stage.set_camera(
            start_loc=(-1.20, -4.40, 1.25),
            end_loc=(-0.20, -3.50, 1.10),
            target=(0.10, 0.45, 0.85),
            lens=42.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 28:
        # Scene #28 | BEAT 124 • 5,022,000°C | CAN'T STOP
        # Intense close-up silhouette inside blinding electric-white energy bracing against chest shockwave
        stage.set_environment(
            mood="cosmic_void",
            hdri_query="blinding electric white energy storm",
            ground="none",
            haze=0.030,
        )
        hero = stage.spawn(
            "human_character",
            loc=(0.0, 0.20, 0.0),
            rot_deg=(0.0, 0.0, 180.0),
            height_m=1.75,
        )
        _safe_move(stage, hero, end_loc=(0.0, 0.34, 0.0), start_frame=1, end_frame=tf)

        stage.add_glow_aura(
            loc=(0.0, 0.15, 1.25),
            radius=0.55,
            color=(0.94, 0.97, 1.0),
            strength=135.0,
            expand_to=4.60,
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(0.0, 0.15, 1.25),
            radius=0.35,
            color=(0.56, 0.78, 1.0),
            strength=85.0,
            expand_to=2.55,
            total_frames=tf,
        )
        stage.add_embers(count=185, color=(0.88, 0.94, 1.0), total_frames=tf)
        stage.add_hero_light(loc=(0.0, 1.60, 1.45), energy=4500.0, color=(0.92, 0.96, 1.0), size=2.4)
        stage.set_camera(
            start_loc=(-0.55, -2.55, 1.38),
            end_loc=(0.45, -2.35, 1.32),
            target=(0.0, 0.20, 1.28),
            lens=60.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 29:
        # Scene #29 | BEAT 136 • 15,762,000°C | SUN CORE
        # Deep-planet view: blinding miniature sun ignites in Earth's interior, blasting golden fusion flares
        stage.set_environment(
            mood="crimson_apocalypse",
            hdri_query="solar core plasma fusion space",
            ground="lava",
            haze=0.036,
        )
        stage.spawn(
            "human_character",
            loc=(0.0, 0.40, 0.40),
            rot_deg=(0.0, 0.0, 180.0),
            height_m=1.75,
        )
        stage.add_glow_aura(
            loc=(0.0, 0.40, 1.25),
            radius=1.05,
            color=(1.0, 0.96, 0.82),
            strength=165.0,
            expand_to=4.30,
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(0.0, 0.40, 1.25),
            radius=2.00,
            color=(1.0, 0.58, 0.10),
            strength=68.0,
            expand_to=6.60,
            total_frames=tf,
        )
        stage.add_melting_puddle(
            loc=(0.0, 0.40, 0.02),
            radius=4.50,
            color=(1.0, 0.62, 0.10),
            total_frames=tf,
        )
        stage.add_embers(count=240, color=(1.0, 0.78, 0.28), total_frames=tf)
        stage.add_hero_light(loc=(0.0, 0.40, 1.40), energy=5000.0, color=(1.0, 0.94, 0.76), size=3.4)
        stage.add_hero_light(loc=(0.0, 4.20, 2.20), energy=2200.0, color=(1.0, 0.36, 0.06), size=4.6)
        stage.set_camera(
            start_loc=(-2.00, -5.40, 1.60),
            end_loc=(1.80, -5.00, 2.00),
            target=(0.0, 0.40, 1.25),
            lens=28.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 30:
        # Scene #30 | BEAT 160 • 155,250,000°C | PLANET VAPORIZED
        # Deep-space diorama: Earth blossoms silently into radiant expanding nebula of molten embers & dust rings
        stage.set_environment(
            mood="cosmic_void",
            hdri_query="deep space nebula starfield",
            ground="none",
            haze=0.024,
        )
        hero = stage.spawn(
            "human_character",
            loc=(0.0, 0.50, 0.40),
            rot_deg=(0.0, 0.0, 180.0),
            height_m=1.75,
        )
        _safe_rotate(stage, hero, end_rot_deg=(6.0, -8.0, 188.0), start_frame=1, end_frame=tf)

        stage.add_glow_aura(
            loc=(0.0, 0.50, 1.25),
            radius=0.85,
            color=(0.95, 0.98, 1.0),
            strength=185.0,
            expand_to=3.30,
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(0.0, 0.50, 1.25),
            radius=1.95,
            color=(1.0, 0.48, 0.14),
            strength=54.0,
            expand_to=7.20,
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(0.0, 0.50, 1.25),
            radius=2.90,
            color=(0.75, 0.25, 0.56),
            strength=30.0,
            expand_to=9.00,
            total_frames=tf,
        )
        stage.add_embers(count=260, color=(1.0, 0.62, 0.24), total_frames=tf)
        stage.add_hero_light(loc=(0.0, 0.50, 1.35), energy=5200.0, color=(1.0, 0.94, 0.85), size=3.4)
        stage.add_hero_light(loc=(-3.5, 4.2, 2.8), energy=1200.0, color=(0.75, 0.84, 1.0), size=3.8)
        stage.set_camera(
            start_loc=(-1.80, -4.80, 1.65),
            end_loc=(2.20, -5.75, 2.15),
            target=(0.0, 0.50, 1.25),
            lens=26.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 31:
        # Scene #31 | BEAT 200 • 7,026,000,000°C | SUPERNOVA HEAT
        # Vast cosmic shot: razor-bright blue-white beacon flares brighter than distant Sun
        stage.set_environment(
            mood="cosmic_void",
            hdri_query="supernova galaxy deep space",
            ground="none",
            haze=0.020,
        )
        stage.spawn(
            "human_character",
            loc=(0.0, 0.50, 0.40),
            rot_deg=(0.0, 0.0, 180.0),
            height_m=1.75,
        )
        stage.add_glow_aura(
            loc=(0.0, 0.50, 1.25),
            radius=1.10,
            color=(0.78, 0.93, 1.0),
            strength=220.0,
            expand_to=5.50,
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(3.60, 4.20, 2.40),
            radius=0.80,
            color=(1.0, 0.72, 0.35),
            strength=36.0,
            expand_to=2.20,
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(-3.80, 3.80, 0.85),
            radius=1.40,
            color=(0.88, 0.62, 0.42),
            strength=24.0,
            expand_to=3.20,
            total_frames=tf,
        )
        stage.add_embers(count=255, color=(0.80, 0.94, 1.0), total_frames=tf)
        stage.add_hero_light(loc=(0.0, 0.50, 1.35), energy=5800.0, color=(0.80, 0.94, 1.0), size=3.6)
        stage.set_camera(
            start_loc=(-2.40, -5.50, 1.90),
            end_loc=(2.00, -5.40, 1.50),
            target=(0.0, 0.50, 1.25),
            lens=26.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 32:
        # Scene #32 | BEAT 230 • 122,600,000,000°C
        # Surreal minimalist backlit silhouette floating calmly inside immense violet-white cosmic halo
        stage.set_environment(
            mood="cosmic_void",
            hdri_query="violet cosmic nebula space",
            ground="none",
            haze=0.025,
        )
        hero = stage.spawn(
            "human_character",
            loc=(0.0, 0.40, 0.60),
            rot_deg=(12.0, -5.0, 180.0),
            height_m=1.75,
        )
        _safe_move(stage, hero, end_loc=(0.0, 0.40, 0.85), start_frame=1, end_frame=tf)
        _safe_rotate(stage, hero, end_rot_deg=(6.0, 4.0, 185.0), start_frame=1, end_frame=tf)

        stage.add_glow_aura(
            loc=(0.0, 0.90, 1.45),
            radius=1.60,
            color=(0.76, 0.52, 1.0),
            strength=96.0,
            expand_to=5.40,
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(0.0, 0.80, 1.45),
            radius=0.80,
            color=(0.96, 0.92, 1.0),
            strength=66.0,
            expand_to=2.65,
            total_frames=tf,
        )
        stage.add_embers(count=195, color=(0.86, 0.74, 1.0), total_frames=tf)
        stage.add_hero_light(loc=(0.0, 2.20, 1.55), energy=4200.0, color=(0.82, 0.66, 1.0), size=3.2)
        stage.set_camera(
            start_loc=(0.0, -4.40, 1.45),
            end_loc=(0.0, -3.70, 1.50),
            target=(0.0, 0.40, 1.45),
            lens=45.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 33:
        # Scene #33 | BEAT 270 • 5.55 TRILLION °C | MATTER MELTS
        # Hypnotic cosmic visualization: white energy fractures into golden-violet subatomic fluid ripples
        stage.set_environment(
            mood="cosmic_void",
            hdri_query="deep black space quantum energy",
            ground="none",
            haze=0.026,
        )
        hero = stage.spawn(
            "human_character",
            loc=(0.0, 0.50, 0.40),
            rot_deg=(0.0, 0.0, 180.0),
            height_m=1.75,
        )
        _safe_scale(stage, hero, end_scale=1.12, start_frame=1, end_frame=tf)

        stage.add_glow_aura(
            loc=(0.0, 0.50, 1.25),
            radius=0.95,
            color=(1.0, 1.0, 1.0),
            strength=240.0,
            expand_to=3.40,
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(0.0, 0.50, 1.25),
            radius=1.80,
            color=(1.0, 0.76, 0.25),
            strength=76.0,
            expand_to=6.20,
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(0.0, 0.50, 1.25),
            radius=2.70,
            color=(0.68, 0.28, 1.0),
            strength=56.0,
            expand_to=8.50,
            total_frames=tf,
        )
        stage.add_embers(count=280, color=(0.96, 0.78, 0.52), total_frames=tf)
        stage.add_hero_light(loc=(0.0, 0.50, 1.40), energy=6000.0, color=(1.0, 0.92, 0.80), size=3.6)
        stage.add_hero_light(loc=(0.0, 3.80, 2.20), energy=2800.0, color=(0.72, 0.36, 1.0), size=4.4)
        stage.set_camera(
            start_loc=(-2.20, -5.20, 1.65),
            end_loc=(2.20, -5.20, 1.65),
            target=(0.0, 0.50, 1.25),
            lens=30.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 34:
        # Scene #34 | BEAT 270 • RESET | THE COMPOUND TRAP
        # Luminous whiteout slowly cooling into soft slate-blue morning mist, embers dissolving into dewdrops
        stage.set_environment(
            mood="storm_blue",
            hdri_query="soft slate blue morning mist",
            ground="none",
            haze=0.045,
        )
        stage.spawn(
            "human_character",
            loc=(0.0, 0.50, 0.0),
            rot_deg=(0.0, 0.0, 180.0),
            height_m=1.75,
        )
        stage.add_glow_aura(
            loc=(0.0, 0.80, 1.35),
            radius=2.40,
            color=(0.86, 0.93, 1.0),
            strength=42.0,
            expand_to=6.00,
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(0.0, 0.50, 1.15),
            radius=1.20,
            color=(0.52, 0.72, 0.95),
            strength=16.0,
            expand_to=3.80,
            total_frames=tf,
        )
        stage.add_embers(count=65, color=(0.80, 0.92, 1.0), total_frames=tf)
        stage.add_hero_light(loc=(0.0, 3.40, 3.00), energy=2200.0, color=(0.76, 0.88, 1.0), size=4.6)
        stage.set_camera(
            start_loc=(-0.90, -4.40, 1.35),
            end_loc=(0.50, -3.90, 1.30),
            target=(0.0, 0.50, 1.25),
            lens=42.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 35:
        # Scene #35 | BEAT 0 • 37°C
        # Warm morning close-up on stoop: blinking into crisp cool mist, intact warm coffee mug in hand
        stage.set_environment(
            mood="daylight_crisp",
            hdri_query="crisp cool morning neighborhood mist",
            ground="asphalt",
            haze=0.022,
        )
        stage.spawn(
            "apartment_stoop",
            loc=(0.0, 1.75, 0.0),
            rot_deg=(0.0, 0.0, 180.0),
            height_m=2.60,
        )
        hero = stage.spawn(
            "human_character",
            loc=(0.0, 0.25, 0.32),
            rot_deg=(0.0, 0.0, 180.0),
            height_m=1.75,
        )
        stage.spawn(
            "ceramic_mug",
            loc=(0.22, -0.02, 1.36),
            rot_deg=(0.0, 0.0, 15.0),
            height_m=0.12,
        )
        _safe_rotate(stage, hero, end_rot_deg=(0.0, 0.0, 175.0), start_frame=1, end_frame=tf)

        stage.add_glow_aura(
            loc=(0.0, -0.15, 1.82),
            radius=0.16,
            color=(0.90, 0.95, 1.0),
            strength=3.5,
            expand_to=0.65,
            total_frames=tf,
        )
        stage.add_glow_aura(
            loc=(0.22, -0.02, 1.46),
            radius=0.10,
            color=(1.0, 0.94, 0.84),
            strength=2.5,
            expand_to=0.35,
            total_frames=tf,
        )
        stage.add_embers(count=15, color=(0.92, 0.96, 1.0), total_frames=tf)
        stage.add_hero_light(loc=(1.8, 3.0, 2.8), energy=1250.0, color=(1.0, 0.82, 0.56), size=3.0)
        stage.add_hero_light(loc=(-1.6, -1.5, 2.0), energy=360.0, color=(0.74, 0.88, 1.0), size=2.8)
        stage.set_camera(
            start_loc=(-0.85, -2.55, 1.62),
            end_loc=(-0.55, -2.35, 1.58),
            target=(0.05, 0.15, 1.52),
            lens=58.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    elif scene_num == 36:
        # Scene #36 | 60 BPM • 37°C | STAY COOL
        # Heartwarming golden-hour diorama: hero sits on stoop sharing crisp toast with Biscuit in sunrise rays
        stage.set_environment(
            mood="golden_haze",
            hdri_query="golden hour sunrise neighborhood street",
            ground="asphalt",
            haze=0.020,
        )
        stage.spawn(
            "neighborhood_street",
            loc=(0.0, 5.20, 0.0),
            rot_deg=(0.0, 0.0, 0.0),
            height_m=5.0,
        )
        stage.spawn(
            "apartment_stoop",
            loc=(0.0, 1.65, 0.0),
            rot_deg=(0.0, 0.0, 180.0),
            height_m=2.60,
        )
        stage.spawn(
            "human_character",
            loc=(-0.35, 0.35, 0.18),
            rot_deg=(0.0, 0.0, 165.0),
            height_m=1.75,
        )
        stage.spawn(
            "ceramic_mug",
            loc=(-0.78, 0.18, 0.35),
            rot_deg=(0.0, 0.0, 20.0),
            height_m=0.12,
        )
        stage.spawn(
            "burnt_toast",
            loc=(0.12, -0.02, 0.42),
            rot_deg=(12.0, 5.0, 35.0),
            height_m=0.12,
        )
        biscuit = stage.spawn(
            "dachshund_biscuit",
            loc=(0.58, -0.18, 0.0),
            rot_deg=(0.0, 0.0, -145.0),
            height_m=0.34,
        )
        collar = stage.spawn(
            "blue_collar",
            loc=(0.54, -0.10, 0.20),
            rot_deg=(15.0, -10.0, -145.0),
            height_m=0.11,
        )
        _safe_rotate(stage, biscuit, end_rot_deg=(0.0, 0.0, -134.0), start_frame=1, end_frame=tf)
        _safe_rotate(stage, collar, end_rot_deg=(15.0, -10.0, -134.0), start_frame=1, end_frame=tf)

        stage.add_glow_aura(
            loc=(1.60, 2.80, 2.60),
            radius=1.10,
            color=(1.0, 0.80, 0.42),
            strength=14.0,
            expand_to=3.20,
            total_frames=tf,
        )
        stage.add_embers(count=28, color=(1.0, 0.86, 0.50), total_frames=tf)
        stage.add_hero_light(loc=(2.2, 3.6, 3.0), energy=1750.0, color=(1.0, 0.76, 0.38), size=3.6)
        stage.add_hero_light(loc=(-1.8, -1.8, 1.5), energy=420.0, color=(1.0, 0.88, 0.68), size=2.8)
        stage.set_camera(
            start_loc=(-1.50, -3.90, 1.15),
            end_loc=(0.60, -3.50, 1.05),
            target=(0.10, 0.15, 0.78),
            lens=42.0,
            dof_fstop=2.8,
            total_frames=tf,
        )

    else:
        # Fallback Mode-2 hero framing with Biscuit on the golden morning stoop
        stage.set_environment(
            mood="golden_haze",
            hdri_query="golden hour urban street",
            ground="asphalt",
            haze=0.020,
        )
        stage.spawn(
            "apartment_stoop",
            loc=(0.0, 1.75, 0.0),
            rot_deg=(0.0, 0.0, 180.0),
            height_m=2.60,
        )
        stage.spawn(
            "human_character",
            loc=(-0.25, 0.30, 0.25),
            rot_deg=(0.0, 0.0, 172.0),
            height_m=1.75,
        )
        stage.spawn(
            "dachshund_biscuit",
            loc=(0.60, -0.30, 0.0),
            rot_deg=(0.0, 0.0, -140.0),
            height_m=0.34,
        )
        stage.spawn(
            "blue_collar",
            loc=(0.56, -0.22, 0.20),
            rot_deg=(15.0, -10.0, -140.0),
            height_m=0.11,
        )
        stage.add_embers(count=25, color=(1.0, 0.80, 0.44), total_frames=tf)
        stage.add_hero_light(loc=(1.8, 3.2, 2.8), energy=1400.0, color=(1.0, 0.76, 0.40), size=3.2)
        stage.set_camera(
            start_loc=(-1.20, -3.60, 1.20),
            end_loc=(0.40, -3.40, 1.15),
            target=(0.10, 0.10, 0.90),
            lens=40.0,
            dof_fstop=2.8,
            total_frames=tf,
        )