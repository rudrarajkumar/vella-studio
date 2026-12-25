import argparse
import json
import math
import os
import random
import sys
import bpy

def get_script_argv():
    if "--" in sys.argv:
        return sys.argv[sys.argv.index("--") + 1 :]
    return []

def clear_scene():
    bpy.ops.wm.read_factory_settings(use_empty=True)

def make_mat(name, rgba, metallic=0.0, roughness=0.5, emission=None, emission_strength=0.0):
    mat = bpy.data.materials.new(name=name)
    mat.use_nodes = True
    nt = mat.node_tree
    bsdf = nt.nodes.get("Principled BSDF")
    if bsdf:
        bsdf.inputs["Base Color"].default_value = rgba
        bsdf.inputs["Metallic"].default_value = metallic
        bsdf.inputs["Roughness"].default_value = roughness
        if emission is not None and "Emission Color" in bsdf.inputs:
            bsdf.inputs["Emission Color"].default_value = emission
            bsdf.inputs["Emission Strength"].default_value = emission_strength
    return mat

def get_cycles_ink_material():
    if "VellaInkMat" in bpy.data.materials:
        return bpy.data.materials["VellaInkMat"]
    ink = bpy.data.materials.new("VellaInkMat")
    ink.use_nodes = True
    nt = ink.node_tree
    nt.nodes.clear()

    # True Cycles inverted-hull outline:
    # - Near side of flipped hull has Backfacing == 1 -> Transparent (reveals shaded object inside)
    # - Far silhouette side has Backfacing == 0 -> Crisp black ink
    # - Non-camera rays (shadows/bounces) -> Transparent (never darkens object inside)
    geom = nt.nodes.new("ShaderNodeNewGeometry")
    lp = nt.nodes.new("ShaderNodeLightPath")
    em = nt.nodes.new("ShaderNodeEmission")
    em.inputs["Color"].default_value = (0.01, 0.01, 0.015, 1.0)
    em.inputs["Strength"].default_value = 1.0
    trans = nt.nodes.new("ShaderNodeBsdfTransparent")

    mix_bf = nt.nodes.new("ShaderNodeMixShader")
    nt.links.new(geom.outputs["Backfacing"], mix_bf.inputs["Fac"])
    nt.links.new(em.outputs["Emission"], mix_bf.inputs[1])
    nt.links.new(trans.outputs["BSDF"], mix_bf.inputs[2])

    mix_cam = nt.nodes.new("ShaderNodeMixShader")
    nt.links.new(lp.outputs["Is Camera Ray"], mix_cam.inputs["Fac"])
    nt.links.new(trans.outputs["BSDF"], mix_cam.inputs[1])
    nt.links.new(mix_bf.outputs["Shader"], mix_cam.inputs[2])

    out = nt.nodes.new("ShaderNodeOutputMaterial")
    nt.links.new(mix_cam.outputs["Shader"], out.inputs["Surface"])
    ink.use_backface_culling = True
    return ink

def add_toon_outline(obj, thickness=0.025):
    if obj.type != "MESH":
        return
    bpy.ops.object.select_all(action="DESELECT")
    obj.select_set(True)
    bpy.context.view_layer.objects.active = obj
    bpy.ops.object.transform_apply(location=False, rotation=False, scale=True)
    ink = get_cycles_ink_material()
    obj.data.materials.append(ink)
    mod = obj.modifiers.new(name="ToonOutline", type="SOLIDIFY")
    mod.thickness = thickness
    mod.offset = 1.0
    mod.use_flip_normals = True
    mod.material_offset = len(obj.data.materials) - 1

def add_box(name, loc, scale, mat, outline=False):
    bpy.ops.mesh.primitive_cube_add(size=1.0, location=loc)
    o = bpy.context.active_object
    o.name = name
    o.scale = scale
    o.data.materials.append(mat)
    if outline:
        add_toon_outline(o)
    return o

def add_sphere(name, loc, radius, mat, segs=24, outline=False):
    bpy.ops.mesh.primitive_uv_sphere_add(segments=segs, ring_count=16, radius=radius, location=loc)
    o = bpy.context.active_object
    o.name = name
    o.data.materials.append(mat)
    if outline:
        add_toon_outline(o)
    return o

def add_cyl(name, loc, radius, depth, mat, rot=(0, 0, 0), outline=False):
    bpy.ops.mesh.primitive_cylinder_add(vertices=20, radius=radius, depth=depth, location=loc, rotation=rot)
    o = bpy.context.active_object
    o.name = name
    o.data.materials.append(mat)
    if outline:
        add_toon_outline(o)
    return o

def build_world_and_lights(mood: str, hdri_path: str, haze_density: float, enable_volumetrics: bool = True):
    scene = bpy.context.scene
    world = bpy.data.worlds.new("VellaWorld")
    scene.world = world
    world.use_nodes = True
    nt = world.node_tree
    nt.nodes.clear()

    out = nt.nodes.new("ShaderNodeOutputWorld")
    bg = nt.nodes.new("ShaderNodeBackground")
    if hdri_path and os.path.isfile(hdri_path):
        env = nt.nodes.new("ShaderNodeTexEnvironment")
        env.image = bpy.data.images.load(hdri_path, check_existing=True)
        nt.links.new(env.outputs["Color"], bg.inputs["Color"])
        bg.inputs["Strength"].default_value = 0.9
    else:
        bg_colors = {
            "backlit_embers": (0.34, 0.15, 0.07, 1.0),
            "golden_haze": (0.42, 0.28, 0.16, 1.0),
            "storm_blue": (0.10, 0.18, 0.30, 1.0),
            "cosmic_void": (0.01, 0.015, 0.03, 1.0),
            "daylight_crisp": (0.38, 0.64, 0.94, 1.0),
            "crimson_apocalypse": (0.40, 0.07, 0.05, 1.0),
        }
        bg.inputs["Color"].default_value = bg_colors.get(mood, (0.22, 0.28, 0.36, 1.0))
        bg.inputs["Strength"].default_value = 1.0
    nt.links.new(bg.outputs["Background"], out.inputs["Surface"])

    # Mode 2 Cinema Sun + Warm Backlight Rim
    key_data = bpy.data.lights.new("KeySun", type="SUN")
    key_data.energy = 4.0 if mood != "cosmic_void" else 5.0
    key_data.color = (1.0, 0.86, 0.68) if mood in ("backlit_embers", "golden_haze") else (0.94, 0.97, 1.0)
    key_obj = bpy.data.objects.new("KeySun", key_data)
    bpy.context.collection.objects.link(key_obj)
    key_obj.rotation_euler = (math.radians(52), math.radians(15), math.radians(-35))

    rim_data = bpy.data.lights.new("RimBacklight", type="AREA")
    rim_data.energy = 750.0
    rim_data.size = 5.5
    rim_data.color = (1.0, 0.65, 0.35) if mood in ("backlit_embers", "crimson_apocalypse") else (0.5, 0.85, 1.0)
    rim_obj = bpy.data.objects.new("RimBacklight", rim_data)
    bpy.context.collection.objects.link(rim_obj)
    rim_obj.location = (0.0, 11.0, 4.5)
    rim_obj.rotation_euler = (math.radians(-76), 0.0, 0.0)

    # Bounded atmospheric mist cube (NEVER on infinite World so Sun & HDRI never extinguish!)
    if enable_volumetrics and haze_density > 0.05 and mood != "cosmic_void":
        fog_mat = bpy.data.materials.new("VellaMistCubeMat")
        fog_mat.use_nodes = True
        fnt = fog_mat.node_tree
        fnt.nodes.clear()
        vol = fnt.nodes.new("ShaderNodeVolumeScatter")
        vol.inputs["Color"].default_value = (1.0, 0.88, 0.74, 1.0) if mood in ("backlit_embers", "golden_haze") else (0.8, 0.88, 1.0, 1.0)
        vol.inputs["Density"].default_value = min(0.015, haze_density * 0.012)
        vol.inputs["Anisotropy"].default_value = 0.62
        fout = fnt.nodes.new("ShaderNodeOutputMaterial")
        fnt.links.new(vol.outputs["Volume"], fout.inputs["Volume"])
        bpy.ops.mesh.primitive_cube_add(size=1.0, location=(0.0, 12.0, 8.0))
        cube = bpy.context.active_object
        cube.name = "AtmosphereMistBox"
        cube.scale = (55.0, 55.0, 26.0)
        cube.data.materials.append(fog_mat)

def build_environment(env: str, outline: bool):
    rng = random.Random(42)
    if env == "deep_space":
        star_mat = make_mat("StarGlow", (1, 1, 1, 1), emission=(0.95, 0.97, 1.0, 1.0), emission_strength=6.0)
        for i in range(45):
            add_sphere(f"Star_{i}", (rng.uniform(-30, 30), rng.uniform(18, 45), rng.uniform(-12, 18)), rng.uniform(0.04, 0.11), star_mat, segs=8)
        return

    if env == "desert_lava":
        ground_mat = make_mat("LavaCrust", (0.11, 0.07, 0.06, 1.0), roughness=0.85, emission=(0.95, 0.25, 0.04, 1.0), emission_strength=0.55)
        add_box("Ground", (0, 0, -0.5), (80, 80, 1.0), ground_mat)
        rock_mat = make_mat("Basalt", (0.16, 0.12, 0.11, 1.0), roughness=0.9)
        for i in range(10):
            add_box(f"Rock_{i}", (rng.uniform(-14, 14), rng.uniform(4, 22), rng.uniform(0.3, 1.2)), (rng.uniform(1.5, 4.0), rng.uniform(1.5, 3.5), rng.uniform(0.8, 2.5)), rock_mat, outline)
        return

    if env == "ocean_storm":
        sea_mat = make_mat("OceanMat", (0.04, 0.20, 0.34, 1.0), metallic=0.1, roughness=0.18)
        add_box("Ocean", (0, 0, -0.5), (120, 120, 1.0), sea_mat)
        foam_mat = make_mat("WaveCrest", (0.75, 0.88, 0.97, 1.0), roughness=0.4)
        for i in range(6):
            add_box(f"Wave_{i}", (0, 4 + i * 4.5, 0.25 + i * 0.18), (40, 1.6, 0.7 + i * 0.25), foam_mat, outline)
        return

    if env == "mountain_peak":
        snow_mat = make_mat("SnowMat", (0.88, 0.92, 0.97, 1.0), roughness=0.55)
        rock_mat = make_mat("PeakRock", (0.26, 0.28, 0.33, 1.0), roughness=0.85)
        add_box("Ground", (0, 0, -0.5), (90, 90, 1.0), snow_mat)
        for i, (px, py, h) in enumerate([(-8, 14, 11), (0, 18, 15), (9, 15, 10), (-14, 22, 13)]):
            bpy.ops.mesh.primitive_cone_add(vertices=6, radius1=h * 0.65, depth=h, location=(px, py, h * 0.45))
            o = bpy.context.active_object
            o.name = f"Peak_{i}"
            o.data.materials.append(rock_mat if i % 2 == 0 else snow_mat)
            if outline:
                add_toon_outline(o, thickness=0.06)
        return

    if env == "classroom_swap":
        floor_mat = make_mat("WoodFloor", (0.48, 0.34, 0.20, 1.0), roughness=0.6)
        wall_mat = make_mat("CreamWall", (0.88, 0.86, 0.78, 1.0), roughness=0.75)
        board_mat = make_mat("Chalkboard", (0.09, 0.26, 0.15, 1.0), roughness=0.7)
        add_box("Floor", (0, 0, -0.25), (16, 16, 0.5), floor_mat)
        add_box("BackWall", (0, 6.5, 3.0), (16, 0.4, 6.5), wall_mat)
        add_box("Board", (0, 6.2, 2.5), (6.5, 0.12, 2.4), board_mat, outline)
        return

    # Default: city_street / rooftop_skyline
    road_mat = make_mat("Asphalt", (0.12, 0.13, 0.15, 1.0), roughness=0.75)
    stripe_mat = make_mat("RoadStripe", (0.94, 0.90, 0.75, 1.0), roughness=0.6)
    bldg_mat = make_mat("ConcreteTower", (0.22, 0.26, 0.33, 1.0), roughness=0.6)
    win_mat = make_mat("WindowGlow", (0.95, 0.82, 0.55, 1.0), emission=(0.95, 0.78, 0.45, 1.0), emission_strength=1.6)
    add_box("Road", (0, 0, -0.25), (90, 90, 0.5), road_mat)
    for i in range(-3, 4):
        add_box(f"Stripe_{i}", (i * 1.4, 0.0, 0.02), (0.65, 2.8, 0.04), stripe_mat)
    for i in range(12):
        side = -1 if i % 2 == 0 else 1
        bx = side * rng.uniform(5.5, 16.0)
        by = rng.uniform(3.0, 26.0)
        bh = rng.uniform(7.0, 22.0)
        bw = rng.uniform(2.8, 5.2)
        add_box(f"Skyscraper_{i}", (bx, by, bh / 2.0), (bw, bw, bh), bldg_mat, outline)
        add_box(f"WinStrip_{i}", (bx - side * (bw * 0.48), by, bh * 0.65), (0.15, bw * 0.7, bh * 0.4), win_mat)

def spawn_hero_object(spec: dict, outline: bool, total_frames: int):
    otype = str(spec.get("type", "human_standing")).lower()
    pos = spec.get("pos", [0.0, 0.0, 0.0])
    px, py, pz = float(pos[0]), float(pos[1]), float(pos[2])
    sc = float(spec.get("scale", 1.0))
    anim = str(spec.get("anim", "idle_bob")).lower()

    parent = bpy.data.objects.new(f"Root_{otype}", None)
    bpy.context.collection.objects.link(parent)
    parent.location = (px, py, pz)
    parent.scale = (sc, sc, sc)

    def attach(o):
        o.parent = parent
        return o

    skin = make_mat("Skin", (0.86, 0.69, 0.55, 1.0), roughness=0.55)
    coat = make_mat("Jacket", (0.28, 0.25, 0.21, 1.0), roughness=0.75)
    pants = make_mat("Pants", (0.14, 0.18, 0.26, 1.0), roughness=0.8)
    metal = make_mat("Steel", (0.68, 0.71, 0.76, 1.0), metallic=0.85, roughness=0.28)
    wood = make_mat("Wood", (0.52, 0.34, 0.18, 1.0), roughness=0.6)

    if otype in ("human_standing", "human_running", "human_chair"):
        lean = math.radians(16) if otype == "human_running" else 0.0
        attach(add_cyl("Torso", (0, 0, 1.15), 0.22, 0.68, coat, rot=(lean, 0, 0), outline=outline))
        attach(add_sphere("Head", (0, 0.06 if lean else 0.0, 1.68), 0.18, skin, outline=outline))
        attach(add_cyl("ArmL", (-0.30, 0, 1.12), 0.06, 0.56, coat, rot=(math.radians(-25) if lean else 0, 0, 0), outline=outline))
        attach(add_cyl("ArmR", (0.30, 0, 1.12), 0.06, 0.56, coat, rot=(math.radians(25) if lean else 0, 0, 0), outline=outline))
        attach(add_cyl("LegL", (-0.1, 0, 0.42), 0.08, 0.82, pants, rot=(math.radians(22) if lean else 0, 0, 0), outline=outline))
        attach(add_cyl("LegR", (0.1, 0, 0.42), 0.08, 0.82, pants, rot=(math.radians(-22) if lean else 0, 0, 0), outline=outline))
        if otype == "human_chair":
            attach(add_box("ChairSeat", (0, -0.05, 0.52), (0.64, 0.58, 0.06), metal, outline=outline))
            attach(add_box("ChairBack", (0, 0.22, 0.95), (0.64, 0.06, 0.78), metal, outline=outline))
    elif otype == "folding_chair":
        attach(add_box("Seat", (0, 0, 0.5), (0.65, 0.6, 0.06), metal, outline=outline))
        attach(add_box("Back", (0, 0.25, 0.95), (0.65, 0.06, 0.8), metal, outline=outline))
        attach(add_cyl("LegFL", (-0.28, -0.24, 0.25), 0.025, 0.52, metal))
        attach(add_cyl("LegFR", (0.28, -0.24, 0.25), 0.025, 0.52, metal))
    elif otype in ("yellow_taxi", "city_bus"):
        wheel_mat = make_mat("Tire", (0.05, 0.05, 0.06, 1.0), roughness=0.85)
        if otype == "city_bus":
            attach(add_box("BusBody", (0, 0, 1.4), (2.4, 7.5, 2.4), make_mat("BusBlue", (0.14, 0.38, 0.68, 1.0), roughness=0.35), outline=outline))
        else:
            body_mat = make_mat("TaxiYellow", (0.95, 0.72, 0.06, 1.0), metallic=0.35, roughness=0.28)
            attach(add_box("CarLower", (0, 0, 0.55), (1.8, 4.1, 0.75), body_mat, outline=outline))
            attach(add_box("CarCabin", (0, -0.1, 1.18), (1.55, 2.1, 0.65), body_mat, outline=outline))
        for wx in (-0.95, 0.95):
            for wy in (-1.3, 1.3):
                attach(add_cyl(f"Wheel_{wx}_{wy}", (wx, wy, 0.32), 0.32, 0.24, wheel_mat, rot=(0, math.radians(90), 0)))
    elif otype == "skyscraper_cluster":
        bmat = make_mat("ClusterTower", (0.24, 0.28, 0.35, 1.0), roughness=0.55)
        for i, (ox, oy, h) in enumerate([(-2.2, 0.0, 9.0), (0.0, 1.2, 14.0), (2.4, -0.4, 11.0)]):
            attach(add_box(f"Tower_{i}", (ox, oy, h / 2.0), (1.8, 1.8, h), bmat, outline=outline))
    elif otype == "shockwave_ring":
        ring_mat = make_mat("ShockGlow", (0.88, 0.96, 1.0, 1.0), emission=(0.75, 0.92, 1.0, 1.0), emission_strength=6.0)
        bpy.ops.mesh.primitive_torus_add(major_radius=1.2, minor_radius=0.14, location=(0, 0, 0))
        attach(bpy.context.active_object).data.materials.append(ring_mat)
    elif otype == "giant_raindrop":
        drop_mat = make_mat("WaterDrop", (0.55, 0.85, 1.0, 1.0), roughness=0.05, emission=(0.15, 0.45, 0.7, 1.0), emission_strength=0.7)
        attach(add_sphere("DropBase", (0, 0, 0), 1.0, drop_mat, outline=outline))
        bpy.ops.mesh.primitive_cone_add(vertices=20, radius1=0.92, depth=1.6, location=(0, 0, 1.1))
        cone = bpy.context.active_object
        cone.data.materials.append(drop_mat)
        attach(cone)
    elif otype == "giant_ant":
        ant_mat = make_mat("Chitin", (0.09, 0.06, 0.05, 1.0), metallic=0.25, roughness=0.25)
        attach(add_sphere("AntHead", (0, -1.2, 0.75), 0.48, ant_mat, outline=outline))
        attach(add_sphere("AntThorax", (0, 0.0, 0.8), 0.56, ant_mat, outline=outline))
        attach(add_sphere("AntAbdomen", (0, 1.45, 0.95), 0.85, ant_mat, outline=outline))
        for side in (-1, 1):
            for ly in (-0.5, 0.1, 0.7):
                attach(add_cyl(f"AntLeg_{side}_{ly}", (side * 0.95, ly, 0.42), 0.08, 1.3, ant_mat, rot=(0, side * math.radians(48), 0)))
    elif otype == "dinosaur_silhouette":
        dino_mat = make_mat("DinoScale", (0.20, 0.25, 0.16, 1.0), roughness=0.7)
        jaw_mat = make_mat("DinoMouth", (0.55, 0.12, 0.12, 1.0), roughness=0.5)
        attach(add_box("DinoBody", (0.8, 1.8, 1.9), (1.3, 2.6, 1.4), dino_mat, outline=outline))
        attach(add_cyl("DinoNeck", (0.3, 0.7, 2.3), 0.46, 1.4, dino_mat, rot=(math.radians(38), 0, 0), outline=outline))
        attach(add_box("DinoUpperJaw", (0, -0.25, 2.75), (0.95, 1.5, 0.55), dino_mat, outline=outline))
        attach(add_box("DinoLowerJaw", (0, -0.15, 2.2), (0.85, 1.3, 0.32), jaw_mat, outline=outline))
        attach(add_cyl("DinoLegL", (0.4, 1.6, 0.85), 0.28, 1.7, dino_mat, outline=outline))
        attach(add_cyl("DinoLegR", (1.2, 1.6, 0.85), 0.28, 1.7, dino_mat, outline=outline))
    elif otype == "school_desk":
        attach(add_box("DeskTop", (0, 0, 0.75), (1.15, 0.72, 0.06), wood, outline=outline))
        for lx in (-0.5, 0.5):
            for ly in (-0.3, 0.3):
                attach(add_cyl(f"DeskLeg_{lx}_{ly}", (lx, ly, 0.36), 0.03, 0.72, metal))
    elif otype == "tiffin_box":
        attach(add_cyl("TiffinTier1", (0, 0, 0.12), 0.14, 0.12, metal, outline=outline))
        attach(add_cyl("TiffinTier2", (0, 0, 0.25), 0.14, 0.12, metal, outline=outline))
        attach(add_cyl("TiffinTier3", (0, 0, 0.38), 0.14, 0.12, metal, outline=outline))
    elif otype in ("planet_earth", "glowing_moon", "asteroid_fireball"):
        if otype == "planet_earth":
            pmat = make_mat("EarthMat", (0.09, 0.38, 0.82, 1.0), roughness=0.42)
        elif otype == "asteroid_fireball":
            pmat = make_mat("FireRock", (0.95, 0.35, 0.06, 1.0), emission=(1.0, 0.42, 0.08, 1.0), emission_strength=4.5)
        else:
            pmat = make_mat("MoonMat", (0.78, 0.78, 0.82, 1.0), roughness=0.85)
        attach(add_sphere("Planet", (0, 0, 0), 1.4, pmat, segs=32, outline=outline))
    else:
        attach(add_box("PropGeneric", (0, 0, 0.5), (1.0, 1.0, 1.0), metal, outline=outline))

    parent.keyframe_insert(data_path="location", frame=1)
    parent.keyframe_insert(data_path="scale", frame=1)
    parent.keyframe_insert(data_path="rotation_euler", frame=1)

    if anim == "expand_blast":
        parent.scale = (sc * 5.2, sc * 5.2, sc * 1.4)
        parent.keyframe_insert(data_path="scale", frame=total_frames)
    elif anim == "drop_slam":
        parent.location = (px, py, max(0.3, pz - 3.8))
        parent.keyframe_insert(data_path="location", frame=total_frames)
    elif anim == "drive_past":
        parent.location = (px, py - 8.0, pz)
        parent.keyframe_insert(data_path="location", frame=total_frames)
    elif anim == "slow_spin":
        parent.rotation_euler = (0.0, 0.0, math.radians(45))
        parent.keyframe_insert(data_path="rotation_euler", frame=total_frames)
    else:
        parent.location = (px, py, pz + 0.12)
        parent.keyframe_insert(data_path="location", frame=max(2, total_frames // 2))
        parent.location = (px, py, pz)
        parent.keyframe_insert(data_path="location", frame=total_frames)

def spawn_embers(intensity: float, total_frames: int):
    if intensity <= 0.05:
        return
    rng = random.Random(99)
    ember_mat = make_mat("Ember", (1.0, 0.65, 0.25, 1.0), emission=(1.0, 0.55, 0.15, 1.0), emission_strength=8.0)
    count = int(max(8, min(36, intensity * 35)))
    for i in range(count):
        x, y, z = rng.uniform(-5.0, 5.0), rng.uniform(-1.5, 7.0), rng.uniform(0.3, 4.5)
        e = add_sphere(f"Ember_{i}", (x, y, z), rng.uniform(0.015, 0.04), ember_mat, segs=6)
        e.keyframe_insert(data_path="location", frame=1)
        e.location = (x + rng.uniform(-0.8, 0.8), y, z - rng.uniform(0.6, 2.2))
        e.keyframe_insert(data_path="location", frame=total_frames)

def setup_camera(preset: str, total_frames: int):
    cam_data = bpy.data.cameras.new("VellaCam")
    cam_data.lens = 35.0
    cam_obj = bpy.data.objects.new("VellaCam", cam_data)
    bpy.context.collection.objects.link(cam_obj)
    bpy.context.scene.camera = cam_obj

    target = bpy.data.objects.new("CamTarget", None)
    bpy.context.collection.objects.link(target)
    target.location = (0.0, 0.0, 1.2)
    track = cam_obj.constraints.new(type="TRACK_TO")
    track.target = target
    track.track_axis = "TRACK_NEGATIVE_Z"
    track.up_axis = "UP_Y"

    start_end = {
        "slow_push_in": ((0.6, -7.2, 1.8), (0.3, -4.8, 1.65)),
        "low_angle_crane": ((-1.8, -6.5, 0.65), (-0.8, -5.0, 3.2)),
        "orbital_pan": ((-4.2, -5.8, 2.0), (4.2, -5.8, 2.0)),
        "whip_zoom": ((0.0, -9.5, 2.2), (0.0, -3.8, 1.5)),
        "dolly_right": ((-3.0, -6.5, 1.7), (3.0, -6.5, 1.7)),
    }
    p0, p1 = start_end.get(preset, ((0.5, -7.0, 1.8), (0.2, -5.0, 1.7)))
    cam_obj.location = p0
    cam_obj.keyframe_insert(data_path="location", frame=1)
    cam_obj.location = p1
    cam_obj.keyframe_insert(data_path="location", frame=total_frames)

def configure_renderer(device: str, width: int, height: int, samples: int, fps: int):
    scene = bpy.context.scene
    valid_engines = [e.identifier for e in scene.render.bl_rna.properties["engine"].enum_items]
    scene.render.engine = "CYCLES" if "CYCLES" in valid_engines else valid_engines[0]
    scene.render.resolution_x = width
    scene.render.resolution_y = height
    scene.render.resolution_percentage = 100
    scene.render.fps = fps
    scene.render.image_settings.file_format = "PNG"

    if scene.render.engine == "CYCLES":
        scene.cycles.samples = samples
        scene.cycles.use_adaptive_sampling = True
        try:
            scene.cycles.use_denoising = True
        except Exception:
            pass
        scene.cycles.max_bounces = 4
        scene.cycles.diffuse_bounces = 2
        scene.cycles.glossy_bounces = 2
        scene.cycles.transparent_max_bounces = 8
        use_gpu = False
        if device == "gpu":
            try:
                prefs = bpy.context.preferences.addons["cycles"].preferences
                for dtype in ("OPTIX", "CUDA"):
                    try:
                        prefs.compute_device_type = dtype
                        prefs.get_devices()
                        gpu_devs = [d for d in prefs.devices if d.type != "CPU"]
                        if gpu_devs:
                            for d in prefs.devices:
                                d.use = (d.type != "CPU")
                            scene.cycles.device = "GPU"
                            use_gpu = True
                            print(f"Cycles GPU enabled via {dtype}: {[d.name for d in gpu_devs]}")
                            break
                    except Exception:
                        continue
            except Exception as e:
                print(f"GPU init note ({e}); using CPU")
        if not use_gpu:
            scene.cycles.device = "CPU"

def load_audio_durations(timeline_path: str) -> dict:
    if not timeline_path or not os.path.isfile(timeline_path):
        return {}
    try:
        data = json.load(open(timeline_path, encoding="utf-8"))
        return {int(s["sceneNumber"]): max(1.0, float(s["durationMs"]) / 1000.0) for s in data.get("scenes", []) if "sceneNumber" in s and "durationMs" in s}
    except Exception:
        return {}

def render_scene(sc: dict, manifest: dict, exact_dur_map: dict, out_dir: str, job_mode: str, device: str, width: int, height: int, samples: int, fps: int, cpu_step: int):
    clear_scene()
    snum = int(sc.get("sceneNumber", 1))
    dur = exact_dur_map.get(snum, max(1.5, float(sc.get("durationSec", 4.0))))
    total_frames = 1 if job_mode == "qa_sheet" else max(24, int(round(dur * fps)))

    bpy.context.scene.frame_start = 1
    bpy.context.scene.frame_end = total_frames
    configure_renderer(device, width, height, samples, fps)

    hq = str(sc.get("hdriQuery", "")).strip()
    hdri_path = (manifest.get("hdris") or {}).get(hq, "")
    outline = bool(sc.get("toonOutlines", True))
    build_world_and_lights(str(sc.get("mood", "golden_haze")), hdri_path, float(sc.get("hazeDensity", 0.4)), enable_volumetrics=(device == "gpu"))
    build_environment(str(sc.get("environment", "city_street")), outline)

    for obj_spec in sc.get("objects") or [{"type": "human_standing", "pos": [0, 0, 0], "scale": 1.0}]:
        spawn_hero_object(obj_spec, outline, total_frames)

    mq = str(sc.get("polyHavenPropQuery", "")).strip()
    model_path = (manifest.get("models") or {}).get(mq, "")
    if model_path and os.path.isfile(model_path):
        try:
            bpy.ops.import_scene.gltf(filepath=model_path)
        except Exception as e:
            print(f"Optional glTF import skipped ({model_path}): {e}")

    spawn_embers(float(sc.get("embersIntensity", 0.35)), total_frames)
    setup_camera(str(sc.get("cameraPreset", "slow_push_in")), total_frames)

    sc_dir = os.path.join(out_dir, f"scene_{snum:03d}")
    os.makedirs(sc_dir, exist_ok=True)
    if job_mode == "qa_sheet":
        out_png = os.path.join(sc_dir, "qa_frame.png")
        bpy.context.scene.render.filepath = out_png
        bpy.context.scene.frame_set(1)
        bpy.ops.render.render(write_still=True)
        print(f"[QA OK] Scene #{snum} -> {out_png}")
    else:
        step = 1 if device == "gpu" else max(1, cpu_step)
        bpy.context.scene.frame_step = step
        bpy.context.scene.render.filepath = os.path.join(sc_dir, "frame_")
        bpy.ops.render.render(animation=True)
        print(f"[RENDER OK] Scene #{snum} ({dur:.2f}s, {total_frames}f, step={step})")

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--blueprint", required=True)
    ap.add_argument("--manifest", required=True)
    ap.add_argument("--timeline", default="")
    ap.add_argument("--out-dir", required=True)
    ap.add_argument("--job-mode", default="qa_sheet", choices=["qa_sheet", "render_video"])
    ap.add_argument("--render-device", default="cpu", choices=["cpu", "gpu"])
    ap.add_argument("--width", type=int, default=640)
    ap.add_argument("--height", type=int, default=360)
    ap.add_argument("--samples", type=int, default=12)
    ap.add_argument("--cpu-step", type=int, default=2)
    ap.add_argument("--max-scenes", type=int, default=8)
    args = ap.parse_args(get_script_argv())

    with open(args.blueprint, "r", encoding="utf-8") as f:
        bp = json.load(f)
    manifest = json.load(open(args.manifest, encoding="utf-8")) if os.path.isfile(args.manifest) else {}
    exact_dur_map = load_audio_durations(args.timeline)

    fps = int(bp.get("fps", 24))
    scenes = (bp.get("scenes") or [])[: max(1, args.max_scenes)]
    os.makedirs(args.out_dir, exist_ok=True)
    for sc in scenes:
        render_scene(sc, manifest, exact_dur_map, args.out_dir, args.job_mode, args.render_device, args.width, args.height, args.samples, fps, args.cpu_step)

if __name__ == "__main__":
    main()
