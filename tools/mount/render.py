# /// script
# requires-python = "==3.13.*"
# dependencies = ["bpy==5.3.1"]
# ///
"""Render the shared offline views with uv run tools/mount/render.py (FFmpeg on PATH)."""

import argparse
import json
import math
from pathlib import Path
import subprocess
import tempfile

import bpy
from bpy_extras.object_utils import world_to_camera_view
from mathutils import Vector

import architecture
import courts
import interior
import landscape

MAIN = Path(__file__).resolve().parents[2] / "android/app/src/main"
CATALOG = MAIN / "assets/har_habayit.json"
ART = MAIN / "res/drawable-nodpi"

# Camera at the start of a short approach, at rest, subject and focal length (mm).
VIEWS = {
    "town": ((1911, -184, -35), (1907, -141, -36), (1900, -60, -27), 26),
    "jerusalem": ((166, -636, 92), (128, -574, 77), (0, -318, 12), 24),
    "hall": ((-105, -0.4, 3.2), (-115.5, 0, 3.1), (-126, 0, 23.7), 19),
    "stone": ((-142, 2, 3.1), (-148, 1, 3.1), (-154, 0, 22.84), 22),
    "mount": ((264, -14, 5), (247, -15, 5), (140, -4, 17), 30),
    "chel": ((154.5, -19, 3.4), (154.5, -6, 3.4), (145, 0, 6.35), 15),
    "women": ((70, 5, 4), (53, 2, 4), (4, 0, 19), 21),
    "israel": ((2, 1, 3.2), (-3, 2, 3.2), (-53, 5, 26), 14),
    "priests": ((-15, -45, 4), (-15, -34, 4), (-42, -14, 24), 15),
    "laver": ((-56, -36, 3.2), (-56, -28, 3.5), (-68, -10, 20.5), 19),
}

# Orthographic framing and pin at the physical point of interest in model units.
PLANS = {
    "town": ((1900, -4, -32), 270),
    "jerusalem": ((0, -261, -18), 1360),
    "courts": ((108, 0, 5), 240),
    "court": ((-33, 0, 15), 122),
    "house": ((-128, 0, 22), 76),
}
PINS = {
    "town": (1900, -13, -42),
    "jerusalem": (-22, -496, -42),
    "mount": (178, 12, 0),
    "chel": (151, 0, 2),
    "women": (68, 0, 6),
    "israel": (-5.5, 0, 13.5),
    "priests": (-17.5, 0, 16),
    "laver": (-57, -12, 16),
    "hall": (-119, 0, 22),
    "stone": (-154, 0, 22),
}


def light(name, kind, location, energy, color, size, target):
    data = bpy.data.lights.new(name, kind)
    data.energy, data.color = energy, color
    if kind == "SUN":
        data.angle = size
    else:
        data.shape, data.size = "DISK", size
    lamp = bpy.data.objects.new(name, data)
    bpy.context.collection.objects.link(lamp)
    lamp.location = location
    lamp.rotation_euler = (Vector(target) - Vector(location)).to_track_quat("-Z", "Y").to_euler()


def setup(gpu):
    bpy.ops.wm.read_factory_settings(use_empty=True)
    scene = bpy.context.scene
    scene.render.engine = "CYCLES"
    if gpu:
        devices = bpy.context.preferences.addons["cycles"].preferences
        devices.compute_device_type = "OPTIX"
        devices.refresh_devices()
        for device in devices.devices:
            device.use = device.type == "OPTIX"
        scene.cycles.device = "GPU"
    scene.cycles.max_bounces = 4
    scene.cycles.use_denoising = True
    scene.cycles.sample_clamp_indirect = 5
    scene.render.use_persistent_data = True
    scene.render.resolution_percentage = 100
    scene.render.image_settings.file_format = "WEBP"
    scene.render.image_settings.quality = 89
    scene.view_settings.look = "AgX - Medium High Contrast"
    scene.view_settings.exposure = -1.52
    scene.world = bpy.data.worlds.new("Judea")
    scene.world.use_nodes = True
    tree = scene.world.node_tree
    background = tree.nodes.get("Background")
    background.inputs[1].default_value = 0.54
    coords = tree.nodes.new("ShaderNodeTexCoord")
    altitude = tree.nodes.new("ShaderNodeSeparateXYZ")
    tree.links.new(coords.outputs["Generated"], altitude.inputs[0])
    sky = tree.nodes.new("ShaderNodeValToRGB")
    sky.color_ramp.elements[0].color = (1.9, 2.2, 2.55, 1)
    sky.color_ramp.elements[1].position = 0.38
    sky.color_ramp.elements[1].color = (0.055, 0.4, 1.3, 1)
    sky.color_ramp.elements.new(0.16).color = (0.45, 1.55, 3.25, 1)
    tree.links.new(altitude.outputs[2], sky.inputs[0])
    tree.links.new(sky.outputs[0], background.inputs[0])
    light("Morning", "SUN", (68, -125, 78), 12.5, (1, 0.82, 0.59), 0.035, (0, 0, 0))
    scene.camera = bpy.data.objects.new("View", bpy.data.cameras.new("View"))
    bpy.context.collection.objects.link(scene.camera)
    scene.camera.data.clip_end = 4000
    return scene


def render(args):
    scene = setup(not args.cpu)
    m = architecture.Mason()
    courts.platform(m)
    courts.women(m)
    courts.azara(m)
    courts.facade(m)
    interior.build(m)
    for x, y, h, power in [(-150, 1, 8, 1800), (-119, -1, 9, 2100), (-130, 4, 7, 1200)]:
        light("Display", "AREA", (x, y, 22 + h), power, (1, 0.77, 0.47), 4, (x - 4, 0, 22))
    landscape.build(m)
    m.build()
    camera = scene.camera
    output = args.output
    output.mkdir(parents=True, exist_ok=True)
    catalog = json.loads(CATALOG.read_text(encoding="utf-8"))

    def draw(eye, target, file, width, samples):
        camera.location = eye
        camera.rotation_euler = (Vector(target) - Vector(eye)).to_track_quat("-Z", "Y").to_euler()
        scene.render.resolution_x, scene.render.resolution_y = width, width * 9 // 16
        scene.cycles.samples = samples
        scene.render.filepath = str(file.resolve())
        bpy.ops.render.render(write_still=True)

    width = 640 if args.draft else 1536
    for place in catalog:
        name = place["id"]
        if name not in VIEWS or (args.only and name not in args.only):
            continue
        start, end, target, lens = VIEWS[name]
        base = {"women": 6, "israel": 13.5, "priests": 16, "laver": 16, "hall": 22, "stone": 22}.get(name, 0)
        camera.data.lens = lens
        start, end = [Vector(p) + Vector((0, 0, base)) for p in (start, end)]
        if not args.walk_only:
            draw(end, target, output / (place["scene"] + ".webp"), width, 4 if args.draft else 24)
        if args.draft or args.stills_only:
            continue
        with tempfile.TemporaryDirectory() as temp:
            for frame in range(16):
                u = frame / 16
                eye = start.lerp(end, u * (2 - u))
                eye.z += 0.07 * math.sin(4 * math.pi * u)
                draw(eye, target, Path(temp) / f"{frame:02d}.webp", 384, 6)
            subprocess.run(
                [
                    "ffmpeg",
                    "-loglevel",
                    "error",
                    "-y",
                    "-i",
                    str(Path(temp) / "%02d.webp"),
                    "-vf",
                    "tile=4x4",
                    "-frames:v",
                    "1",
                    "-quality",
                    "78",
                    str(output / (place["walk"] + ".webp")),
                ],
                check=True,
            )
    if args.walk_only:
        return
    camera.data.type = "ORTHO"
    for plan, (target, scale) in PLANS.items():
        if args.only and plan + "_plan" not in args.only:
            continue
        for obj in m.sections["shell"]:
            obj.hide_render = plan == "house"
        camera.data.ortho_scale = scale
        eye = Vector(target) + Vector((0, -90 if plan != "house" else -12, 300))
        key = "har_" + plan + "_plan"
        draw(eye, target, output / (key + ".webp"), width, 4 if args.draft else 16)
        for place in catalog:
            if place["plan"] == key:
                p = world_to_camera_view(scene, camera, Vector(PINS[place["id"]]))
                place.update(x=round(p.x, 4), y=round(1 - p.y, 4))
    if output == ART:
        CATALOG.write_text(json.dumps(catalog, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--only", nargs="+", choices=[*VIEWS, *(name + "_plan" for name in PLANS)])
    parser.add_argument("--output", type=Path)
    parser.add_argument("--draft", action="store_true")
    parser.add_argument("--cpu", action="store_true")
    modes = parser.add_mutually_exclusive_group()
    modes.add_argument("--walk-only", action="store_true")
    modes.add_argument("--stills-only", action="store_true")
    args = parser.parse_args()
    if args.draft and args.walk_only:
        parser.error("Draft renders include stills only")
    if args.output is None:
        args.output = Path("preview") if args.draft else ART
    render(args)
