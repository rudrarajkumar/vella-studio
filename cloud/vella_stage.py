import argparse
import importlib.util
import json
import math
import os
import random
import sys
import traceback
import urllib.parse
import urllib.request
import zipfile
import bpy
from mathutils import Vector

POLYHAVEN_UA = "VellaStudio/4.0 (automated 3d blender studio)"

def get_script_argv():
    return sys.argv[sys.argv.index("--") + 1 :] if "--" in sys.argv else []

def fetch_json(url: str, headers=None):
    h = {"User-Agent": POLYHAVEN_UA, "Accept": "application/json"}
    if headers:
        h.update(headers)
    req = urllib.request.Request(url, headers=h)
    with urllib.request.urlopen(req, timeout=30) as r:
        return json.loads(r.read().decode("utf-8"))

def download_file(url: str, dest: str, headers=None):
    os.makedirs(os.path.dirname(dest) or ".", exist_ok=True)
    if os.path.isfile(dest) and os.path.getsize(dest) > 512:
        return dest
    h = {"User-Agent": POLYHAVEN_UA}
    if headers:
        h.update(headers)
    req = urllib.request.Request(url, headers=h)
    with urllib.request.urlopen(req, timeout=90) as r, open(dest, "wb") as f:
        while True:
            buf = r.read(1024 * 256)
            if not buf:
                break
            f.write(buf)
    return dest

class AssetCache:
    def __init__(self, manifest_path: str, cache_dir: str, sketchfab_token: str):
        self.cache_dir = cache_dir
        self.token = sketchfab_token.strip()
        self.manifest = json.load(open(manifest_path, encoding="utf-8")) if os.path.isfile(manifest_path) else {}
        self.local_models = {}
        self.local_hdris = {}
        self._hdri_catalog = None

    def prefetch_all_models(self):
        assets = self.manifest.get("assets") or {}
        for key, meta in assets.items():
            uid = meta.get("uid", "")
            if not uid or not self.token:
                continue
            try:
                p = self._download_sketchfab_uid(uid)
                if p:
                    self.local_models[key] = p
                    print(f"[GLB READY] {key} -> {p}")
            except Exception as e:
                print(f"[GLB SKIP] {key} ({uid}): {e}")
        if assets and not self.local_models:
            raise RuntimeError("0 Sketchfab GLB models downloaded! Check SKETCHFAB_TOKEN validity or rate limits.")

    def _download_sketchfab_uid(self, uid: str) -> str:
        mdir = os.path.join(self.cache_dir, "sf", uid)
        if os.path.isdir(mdir):
            for root, _, files in os.walk(mdir):
                for fn in files:
                    if fn.lower().endswith((".glb", ".gltf")):
                        return os.path.join(root, fn)
        info = fetch_json(
            f"https://api.sketchfab.com/v3/models/{uid}/download",
            headers={"Authorization": f"Token {self.token}"},
        )
        os.makedirs(mdir, exist_ok=True)
        if isinstance(info.get("glb"), dict) and info["glb"].get("url"):
            out = os.path.join(mdir, f"{uid}.glb")
            download_file(info["glb"]["url"], out)
            return out
        if isinstance(info.get("gltf"), dict) and info["gltf"].get("url"):
            zpath = os.path.join(mdir, f"{uid}.zip")
            download_file(info["gltf"]["url"], zpath)
            with zipfile.ZipFile(zpath, "r") as zf:
                zf.extractall(mdir)
            os.remove(zpath)
            for root, _, files in os.walk(mdir):
                for fn in files:
                    if fn.lower().endswith((".gltf", ".glb")):
                        return os.path.join(root, fn)
        return ""

    def get_hdri(self, query: str) -> str:
        q = query.strip().lower()
        if not q:
            return ""
        if q in self.local_hdris:
            return self.local_hdris[q]
        try:
            if self._hdri_catalog is None:
                self._hdri_catalog = fetch_json("https://api.polyhaven.com/assets?t=hdris")
            tokens = [t for t in q.split() if len(t) >= 2]
            best_id, best_score = None, 0
            for aid, meta in self._hdri_catalog.items():
                hay = (aid + " " + " ".join(meta.get("tags", [])) + " " + " ".join(meta.get("categories", []))).lower()
                sc = sum(2 if t in aid.lower() else (1 if t in hay else 0) for t in tokens)
                if sc > best_score:
                    best_score, best_id = sc, aid
            if best_id:
                files = fetch_json(f"https://api.polyhaven.com/files/{urllib.parse.quote(best_id)}")
                pick = (files.get("hdri") or {}).get("1k", {}).get("hdr")
                if pick and pick.get("url"):
                    dest = os.path.join(self.cache_dir, "hdris", f"{best_id}.hdr")
                    download_file(pick["url"], dest)
                    self.local_hdris[q] = dest
                    return dest
        except Exception as e:
            print(f"[HDRI SKIP] {q}: {e}")
        self.local_hdris[q] = ""
        return ""


class VellaStage:
    def __init__(self, cache: AssetCache, device: str, width: int, height: int, samples: int, fps: int):
        self.cache = cache
        self.device = device
        self.width = width
        self.height = height
        self.samples = samples
        self.fps = fps
        self._reset_scene()

    def _reset_scene(self):
        bpy.ops.wm.read_factory_settings(use_empty=False)
        for obj in list(bpy.data.objects):
            bpy.data.objects.remove(obj, do_unlink=True)
        for m in list(bpy.data.meshes):
            bpy.data.meshes.remove(m, do_unlink=True)
        self._configure_cycles_gpu()

    def _configure_cycles_gpu(self):
        scene = bpy.context.scene
        scene.render.engine = "CYCLES"
        scene.render.resolution_x = self.width
        scene.render.resolution_y = self.height
        scene.render.resolution_percentage = 100
        scene.render.fps = self.fps
        scene.render.image_settings.file_format = "PNG"
        valid_vt = [i.identifier for i in scene.view_settings.bl_rna.properties["view_transform"].enum_items]
        scene.view_settings.view_transform = "AgX" if "AgX" in valid_vt else valid_vt[0]
        scene.view_settings.exposure = 0.15

        scene.cycles.samples = self.samples
        scene.cycles.use_adaptive_sampling = True
        scene.cycles.adaptive_threshold = 0.04
        scene.cycles.max_bounces = 5
        scene.cycles.diffuse_bounces = 2
        scene.cycles.glossy_bounces = 2
        scene.cycles.transparent_max_bounces = 6
        try:
            scene.cycles.use_denoising = True
            scene.cycles.denoiser = "OPENIMAGEDENOISE"
        except Exception:
            pass

        gpu_ok = False
        if self.device == "gpu":
            try:
                prefs = bpy.context.preferences.addons["cycles"].preferences
                for dtype in ("CUDA", "OPTIX"):
                    try:
                        prefs.compute_device_type = dtype
                        if hasattr(prefs, "refresh_devices"):
                            prefs.refresh_devices()
                        else:
                            prefs.get_devices()
                        devs = [d for d in prefs.devices if d.type != "CPU"]
                        if devs:
                            for d in prefs.devices:
                                d.use = (d.type != "CPU")
                            scene.cycles.device = "GPU"
                            gpu_ok = True
                            print(f"[CYCLES GPU ACTIVE] {dtype}: {[d.name for d in devs]}")
                            break
                    except Exception:
                        continue
            except Exception as e:
                print(f"[CYCLES GPU WARN] {e}")
        if not gpu_ok:
            scene.cycles.device = "CPU"
            print("[CYCLES] Using CPU fallback")

    def _make_mat(self, name, rgba, metallic=0.0, roughness=0.45, emission=None, emission_strength=0.0):
        mat = bpy.data.materials.new(name=name)
        mat.use_nodes = True
        bsdf = mat.node_tree.nodes.get("Principled BSDF")
        if bsdf:
            bsdf.inputs["Base Color"].default_value = rgba
            bsdf.inputs["Metallic"].default_value = metallic
            bsdf.inputs["Roughness"].default_value = roughness
            if emission is not None and "Emission Color" in bsdf.inputs:
                bsdf.inputs["Emission Color"].default_value = emission
                bsdf.inputs["Emission Strength"].default_value = emission_strength
        return mat

    def set_environment(self, mood="golden_haze", hdri_query="sunset", ground="asphalt", haze=0.01):
        scene = bpy.context.scene
        world = bpy.data.worlds.new("VellaWorld")
        scene.world = world
        world.use_nodes = True
        nt = world.node_tree
        nt.nodes.clear()
        out = nt.nodes.new("ShaderNodeOutputWorld")
        bg = nt.nodes.new("ShaderNodeBackground")

        hdri_path = self.cache.get_hdri(hdri_query) if hdri_query else ""
        if hdri_path and os.path.isfile(hdri_path):
            env = nt.nodes.new("ShaderNodeTexEnvironment")
            env.image = bpy.data.images.load(hdri_path, check_existing=True)
            nt.links.new(env.outputs["Color"], bg.inputs["Color"])
            bg.inputs["Strength"].default_value = 0.85
        else:
            palettes = {
                "backlit_embers": (0.30, 0.12, 0.05, 1.0),
                "golden_haze": (0.38, 0.25, 0.14, 1.0),
                "storm_blue": (0.08, 0.15, 0.28, 1.0),
                "cosmic_void": (0.008, 0.012, 0.025, 1.0),
                "daylight_crisp": (0.36, 0.62, 0.94, 1.0),
                "crimson_apocalypse": (0.38, 0.05, 0.04, 1.0),
                "warm_interior": (0.28, 0.23, 0.18, 1.0),
            }
            bg.inputs["Color"].default_value = palettes.get(mood, (0.22, 0.26, 0.34, 1.0))
            bg.inputs["Strength"].default_value = 0.95
        nt.links.new(bg.outputs["Background"], out.inputs["Surface"])

        sun_d = bpy.data.lights.new("SunKey", type="SUN")
        sun_d.energy = 3.8
        sun_d.angle = math.radians(2.5)
        sun_d.color = (1.0, 0.85, 0.68) if mood in ("golden_haze", "backlit_embers", "warm_interior") else (0.94, 0.97, 1.0)
        sun_o = bpy.data.objects.new("SunKey", sun_d)
        bpy.context.collection.objects.link(sun_o)
        sun_o.rotation_euler = (math.radians(50), math.radians(18), math.radians(-38))

        rim_d = bpy.data.lights.new("CinemaRim", type="AREA")
        rim_d.energy = 850.0
        rim_d.size = 6.0
        rim_d.color = (1.0, 0.64, 0.34) if mood in ("backlit_embers", "crimson_apocalypse", "golden_haze") else (0.52, 0.84, 1.0)
        rim_o = bpy.data.objects.new("CinemaRim", rim_d)
        bpy.context.collection.objects.link(rim_o)
        rim_o.location = (0.0, 9.5, 4.2)
        rim_o.rotation_euler = (math.radians(-74), 0.0, 0.0)

        if ground and ground != "none":
            g_presets = {
                "asphalt": ((0.08, 0.085, 0.095, 1.0), 0.0, 0.55, None, 0.0),
                "grass": ((0.11, 0.24, 0.08, 1.0), 0.0, 0.82, None, 0.0),
                "desert": ((0.52, 0.38, 0.24, 1.0), 0.0, 0.85, None, 0.0),
                "ocean": ((0.02, 0.14, 0.26, 1.0), 0.12, 0.12, None, 0.0),
                "wood_floor": ((0.36, 0.22, 0.11, 1.0), 0.0, 0.38, None, 0.0),
                "lava": ((0.08, 0.05, 0.04, 1.0), 0.0, 0.75, (0.95, 0.24, 0.03, 1.0), 0.65),
            }
            rgba, met, rough, em, ems = g_presets.get(ground, g_presets["asphalt"])
            bpy.ops.mesh.primitive_plane_add(size=140.0, location=(0.0, 0.0, 0.0))
            gp = bpy.context.active_object
            gp.name = "GroundPlane"
            gp.data.materials.append(self._make_mat("GroundMat", rgba, met, rough, em, ems))

        if self.device == "gpu" and haze > 0.001 and mood != "cosmic_void":
            fmat = bpy.data.materials.new("VellaHazeBox")
            fmat.use_nodes = True
            fnt = fmat.node_tree
            fnt.nodes.clear()
            vol = fnt.nodes.new("ShaderNodeVolumeScatter")
            vol.inputs["Color"].default_value = (1.0, 0.86, 0.72, 1.0) if mood in ("backlit_embers", "golden_haze") else (0.82, 0.90, 1.0, 1.0)
            vol.inputs["Density"].default_value = min(0.014, float(haze))
            vol.inputs["Anisotropy"].default_value = 0.6
            fout = fnt.nodes.new("ShaderNodeOutputMaterial")
            fnt.links.new(vol.outputs["Volume"], fout.inputs["Volume"])
            bpy.ops.mesh.primitive_cube_add(size=1.0, location=(0.0, 10.0, 7.0))
            cb = bpy.context.active_object
            cb.name = "HazeVolume"
            cb.scale = (48.0, 48.0, 22.0)
            cb.data.materials.append(fmat)

    def spawn(self, asset_key: str, loc=(0.0, 0.0, 0.0), rot_deg=(0.0, 0.0, 0.0), height_m=1.75):
        path = self.cache.local_models.get(asset_key)
        if not path or not os.path.isfile(path):
            low = asset_key.lower()
            for k, v in self.cache.local_models.items():
                if low in k.lower() or k.lower() in low:
                    path = v
                    break
        if not path or not os.path.isfile(path):
            print(f"[SPAWN MISS] No Sketchfab GLB cached for '{asset_key}'")
            return None

        before = set(bpy.data.objects)
        try:
            bpy.ops.import_scene.gltf(filepath=path)
        except Exception as e:
            print(f"[GLB IMPORT ERR] {asset_key}: {e}")
            return None

        imported = [o for o in bpy.data.objects if o not in before]
        if not imported:
            return None

        root = bpy.data.objects.new(f"Asset_{asset_key}", None)
        bpy.context.collection.objects.link(root)
        for o in imported:
            if o.parent is None:
                o.parent = root

        bpy.context.view_layer.update()
        meshes = [o for o in imported if o.type == "MESH"]
        if meshes:
            min_v = Vector((1e9, 1e9, 1e9))
            max_v = Vector((-1e9, -1e9, -1e9))
            for m in meshes:
                for corner in m.bound_box:
                    wc = m.matrix_world @ Vector(corner)
                    min_v.x, min_v.y, min_v.z = min(min_v.x, wc.x), min(min_v.y, wc.y), min(min_v.z, wc.z)
                    max_v.x, max_v.y, max_v.z = max(max_v.x, wc.x), max(max_v.y, wc.y), max(max_v.z, wc.z)
            dx = max(max_v.x - min_v.x, 1e-4)
            dy = max(max_v.y - min_v.y, 1e-4)
            dz = max(max_v.z - min_v.z, 1e-4)
            max_dim = max(dx, dy, dz)
            ref_dim = dz if dz >= 0.25 * max_dim else max_dim
            sf = float(height_m) / ref_dim
            root.scale = (sf, sf, sf)
            bpy.context.view_layer.update()

            min_v = Vector((1e9, 1e9, 1e9))
            max_v = Vector((-1e9, -1e9, -1e9))
            for m in meshes:
                for corner in m.bound_box:
                    wc = m.matrix_world @ Vector(corner)
                    min_v.x, min_v.y, min_v.z = min(min_v.x, wc.x), min(min_v.y, wc.y), min(min_v.z, wc.z)
                    max_v.x, max_v.y, max_v.z = max(max_v.x, wc.x), max(max_v.y, wc.y), max(max_v.z, wc.z)
            cx = (min_v.x + max_v.x) * 0.5
            cy = (min_v.y + max_v.y) * 0.5
            pivot = bpy.data.objects.new(f"Pivot_{asset_key}", None)
            bpy.context.collection.objects.link(pivot)
            root.location = (-cx, -cy, -min_v.z)
            root.parent = pivot
            root = pivot

        root.location = (float(loc[0]), float(loc[1]), float(loc[2]))
        root.rotation_euler = (math.radians(rot_deg[0]), math.radians(rot_deg[1]), math.radians(rot_deg[2]))
        return root

    def animate_move(self, obj, end_loc, start_frame=1, end_frame=24):
        if obj is None or end_frame <= start_frame:
            return
        obj.keyframe_insert(data_path="location", frame=start_frame)
        obj.location = (float(end_loc[0]), float(end_loc[1]), float(end_loc[2]))
        obj.keyframe_insert(data_path="location", frame=int(end_frame))

    def animate_rotate(self, obj, end_rot_deg, start_frame=1, end_frame=24):
        if obj is None or end_frame <= start_frame:
            return
        obj.keyframe_insert(data_path="rotation_euler", frame=start_frame)
        obj.rotation_euler = (math.radians(end_rot_deg[0]), math.radians(end_rot_deg[1]), math.radians(end_rot_deg[2]))
        obj.keyframe_insert(data_path="rotation_euler", frame=int(end_frame))

    def animate_scale(self, obj, end_scale=1.5, start_frame=1, end_frame=24):
        if obj is None or end_frame <= start_frame:
            return
        obj.keyframe_insert(data_path="scale", frame=start_frame)
        obj.scale = (float(end_scale), float(end_scale), float(end_scale))
        obj.keyframe_insert(data_path="scale", frame=int(end_frame))

    def add_glow_aura(self, loc=(0.0, 0.0, 0.8), radius=0.8, color=(1.0, 0.35, 0.05), strength=10.0, expand_to=2.5, total_frames=24):
        bpy.ops.mesh.primitive_torus_add(major_radius=float(radius), minor_radius=float(radius) * 0.12, location=loc)
        o = bpy.context.active_object
        o.data.materials.append(self._make_mat("GlowAura", (*color, 1.0), emission=(*color, 1.0), emission_strength=float(strength)))
        if total_frames > 1:
            o.keyframe_insert(data_path="scale", frame=1)
            o.scale = (float(expand_to), float(expand_to), 1.2)
            o.keyframe_insert(data_path="scale", frame=int(total_frames))

    def add_melting_puddle(self, loc=(0.0, 0.0, 0.02), radius=1.8, color=(1.0, 0.32, 0.04), total_frames=24):
        bpy.ops.mesh.primitive_cylinder_add(vertices=32, radius=float(radius), depth=0.04, location=loc)
        o = bpy.context.active_object
        o.data.materials.append(self._make_mat("MoltenPuddle", (*color, 1.0), roughness=0.12, emission=(*color, 1.0), emission_strength=4.5))
        if total_frames > 1:
            o.scale = (0.35, 0.35, 1.0)
            o.keyframe_insert(data_path="scale", frame=1)
            o.scale = (1.0, 1.0, 1.0)
            o.keyframe_insert(data_path="scale", frame=int(total_frames))

    def add_embers(self, count=30, color=(1.0, 0.55, 0.14), total_frames=24):
        rng = random.Random(77)
        mat = self._make_mat("EmberGlow", (*color, 1.0), emission=(*color, 1.0), emission_strength=10.0)
        for _ in range(int(min(60, max(5, count)))):
            x, y, z = rng.uniform(-4.5, 4.5), rng.uniform(-2.0, 6.0), rng.uniform(0.2, 4.0)
            bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=1, radius=rng.uniform(0.012, 0.032), location=(x, y, z))
            e = bpy.context.active_object
            e.data.materials.append(mat)
            if total_frames > 1:
                e.keyframe_insert(data_path="location", frame=1)
                e.location = (x + rng.uniform(-0.7, 0.7), y, z + rng.uniform(0.5, 2.0))
                e.keyframe_insert(data_path="location", frame=int(total_frames))

    def add_hero_light(self, loc=(2.0, -3.0, 3.0), energy=800.0, color=(1.0, 0.82, 0.65), size=3.0):
        ld = bpy.data.lights.new("HeroLight", type="AREA")
        ld.energy = float(energy)
        ld.size = float(size)
        ld.color = color
        lo = bpy.data.objects.new("HeroLight", ld)
        bpy.context.collection.objects.link(lo)
        lo.location = loc
        tgt = bpy.data.objects.new("HeroLightTarget", None)
        bpy.context.collection.objects.link(tgt)
        tgt.location = (0.0, 0.0, 1.0)
        tr = lo.constraints.new(type="TRACK_TO")
        tr.target = tgt
        tr.track_axis = "TRACK_NEGATIVE_Z"
        tr.up_axis = "UP_Y"

    def set_camera(self, start_loc=(0.5, -5.0, 1.6), end_loc=(0.2, -3.6, 1.5), target=(0.0, 0.0, 1.0), lens=35.0, dof_fstop=2.8, total_frames=24):
        cd = bpy.data.cameras.new("VellaCam")
        cd.lens = float(lens)
        cd.dof.use_dof = True
        cd.dof.aperture_fstop = float(dof_fstop)
        co = bpy.data.objects.new("VellaCam", cd)
        bpy.context.collection.objects.link(co)
        bpy.context.scene.camera = co

        tgt = bpy.data.objects.new("CamTarget", None)
        bpy.context.collection.objects.link(tgt)
        tgt.location = (float(target[0]), float(target[1]), float(target[2]))
        cd.dof.focus_object = tgt

        tr = co.constraints.new(type="TRACK_TO")
        tr.target = tgt
        tr.track_axis = "TRACK_NEGATIVE_Z"
        tr.up_axis = "UP_Y"

        co.location = (float(start_loc[0]), float(start_loc[1]), float(start_loc[2]))
        if total_frames > 1:
            co.keyframe_insert(data_path="location", frame=1)
            co.location = (float(end_loc[0]), float(end_loc[1]), float(end_loc[2]))
            co.keyframe_insert(data_path="location", frame=int(total_frames))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--script", required=True)
    ap.add_argument("--manifest", required=True)
    ap.add_argument("--direct-py", required=True)
    ap.add_argument("--timeline", default="")
    ap.add_argument("--cache-dir", required=True)
    ap.add_argument("--out-dir", required=True)
    ap.add_argument("--stage", default="qa_sheet", choices=["qa_sheet", "render_mp4"])
    ap.add_argument("--device", default="gpu", choices=["gpu", "cpu"])
    ap.add_argument("--width", type=int, default=1280)
    ap.add_argument("--height", type=int, default=720)
    ap.add_argument("--samples", type=int, default=16)
    ap.add_argument("--motion-fps", type=int, default=4)
    ap.add_argument("--max-scenes", type=int, default=60)
    args = ap.parse_args(get_script_argv())

    sf_token = os.environ.get("SKETCHFAB_TOKEN", "").strip()
    cache = AssetCache(args.manifest, args.cache_dir, sf_token)
    cache.prefetch_all_models()

    spec = importlib.util.spec_from_file_location("direct_scenes", args.direct_py)
    mod = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mod)

    data = json.load(open(args.script, encoding="utf-8"))
    scenes = (data.get("scenes") or [])[: max(1, args.max_scenes)]
    dur_map = {}
    if args.timeline and os.path.isfile(args.timeline):
        for s in json.load(open(args.timeline, encoding="utf-8")).get("scenes", []):
            dur_map[int(s["sceneNumber"])] = max(1.2, float(s["durationMs"]) / 1000.0)

    os.makedirs(args.out_dir, exist_ok=True)
    fps = 24
    frame_step = max(1, int(round(fps / max(1, args.motion_fps))))

    for idx, sc in enumerate(scenes):
        snum = int(sc.get("sceneNumber", idx + 1))
        dur = dur_map.get(snum, max(2.5, len(str(sc.get("narration", "")).split()) / 2.6))
        total_frames = 1 if args.stage == "qa_sheet" else max(fps, int(round(dur * fps)))

        stage = VellaStage(cache, args.device, args.width, args.height, args.samples, fps)
        bpy.context.scene.frame_start = 1
        bpy.context.scene.frame_end = total_frames
        try:
            mod.build_scene(stage, snum, total_frames)
        except Exception as e:
            print(f"[DIRECT_SCENES ERR] Scene #{snum}: {e}")
            traceback.print_exc()
            stage.set_environment("golden_haze", "sunset", "asphalt", 0.01)
            first_key = next(iter(cache.local_models.keys()), "")
            if first_key:
                stage.spawn(first_key, (0, 0, 0), (0, 0, 0), 1.7)
            stage.set_camera((0.5, -5.0, 1.6), (0.2, -3.6, 1.5), (0, 0, 1.0), 35.0, 2.8, total_frames)

        if bpy.context.scene.camera is None:
            stage.set_camera((0.5, -5.0, 1.6), (0.2, -3.6, 1.5), (0, 0, 1.0), 35.0, 2.8, total_frames)

        sc_dir = os.path.join(args.out_dir, f"scene_{snum:03d}")
        os.makedirs(sc_dir, exist_ok=True)
        if args.stage == "qa_sheet":
            out_png = os.path.join(sc_dir, "qa_frame.png")
            bpy.context.scene.render.filepath = out_png
            bpy.context.scene.frame_set(1)
            bpy.ops.render.render(write_still=True)
            print(f"[GPU QA OK] Scene #{snum}")
        else:
            bpy.context.scene.frame_step = frame_step
            bpy.context.scene.render.filepath = os.path.join(sc_dir, "frame_")
            bpy.ops.render.render(animation=True)
            print(f"[GPU 3D OK] Scene #{snum} ({dur:.2f}s, step={frame_step})")

if __name__ == "__main__":
    main()
