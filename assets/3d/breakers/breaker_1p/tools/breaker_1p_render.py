#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Renderiza previews de aprovação do breaker_1p (Cycles CPU).

Views: hero (1200px) | front (1200px) | side | rear | lever | pocket | quick.
"""
import bpy
import math
import sys

OUT = "/home/z/QQuadros3d"
BLEND = OUT + "/breaker_1p.blend"

view = sys.argv[-1]  # hero | front | rear | lever | pocket | side | quick
RES = 128 if view == "quick" else (1200 if view in ("hero", "front") else 880)
SAMPLES = 6 if view == "quick" else 40

bpy.ops.wm.open_mainfile(filepath=BLEND)
sc = bpy.context.scene

# ---- render engine / mundo ----
sc.render.engine = "CYCLES"
sc.cycles.samples = SAMPLES
sc.cycles.use_denoising = True if view != "quick" else False
try:
    sc.cycles.device = "CPU"
except Exception:
    pass
sc.render.resolution_x = RES
sc.render.resolution_y = RES
sc.render.film_transparent = True
sc.render.image_settings.color_mode = "RGBA"
sc.view_settings.view_transform = "Standard"
sc.view_settings.exposure = 0.0
world = bpy.data.worlds.new("studio")
sc.world = world
world.use_nodes = True
bg = world.node_tree.nodes["Background"]
bg.inputs[0].default_value = (0.92, 0.93, 0.95, 1.0)
bg.inputs[1].default_value = 0.03

# ---- alvo de câmera/luzes ----
target = bpy.data.objects.new("target", None)
bpy.context.collection.objects.link(target)
target.location = (0, 0, 0.01)

# ---- luzes (apontadas ao alvo por constraint) ----
def area(name, loc, size, pw, color=(1, 1, 1)):
    l = bpy.data.objects.new(name, bpy.data.lights.new(name, "AREA"))
    l.data.shape = "SQUARE"
    l.data.size = size
    l.data.energy = pw
    l.data.color = color
    l.location = loc
    bpy.context.collection.objects.link(l)
    con = l.constraints.new("TRACK_TO")
    con.track_axis = "TRACK_NEGATIVE_Z"
    con.up_axis = "UP_Y"
    con.target = target
    return l

key = area("key", (0.09, 0.10, 0.14), 0.06, 0.38, (1.0, 0.99, 0.96))
fill = area("fill", (-0.11, 0.07, 0.05), 0.10, 0.12, (0.9, 0.95, 1.0))
rim = area("rim", (0.0, -0.12, 0.08), 0.05, 0.20)
if view == "rear":
    key.data.energy = 0.14
    fill.data.energy = 0.10
    rim.data.energy = 0.30
    area("backfill", (-0.09, -0.11, 0.10), 0.06, 0.05)
if view == "side":
    key.data.energy = 0.30

# ---- câmera ----
cam = bpy.data.objects.new("cam", bpy.data.cameras.new("cam"))
cam.data.lens = 48 if view not in ("lever", "pocket") else 85
cam.data.clip_start = 0.001
cam.data.clip_end = 2.0
bpy.context.collection.objects.link(cam)
sc.camera = cam
con = cam.constraints.new("TRACK_TO")
con.track_axis = "TRACK_NEGATIVE_Z"
con.up_axis = "UP_Y"
con.target = target

views = {
    "hero": dict(cam=(0.075, 0.155, 0.068), tgt=(0, 0.020, 0.037)),
    "front": dict(cam=(0.0, 0.175, 0.037), tgt=(0, 0.0, 0.037)),
    "rear": dict(cam=(-0.08, -0.150, 0.075), tgt=(0, 0.0, 0.037)),
    "lever": dict(cam=(0.02, 0.100, 0.058), tgt=(0, 0.034, 0.046)),
    "pocket": dict(cam=(0.004, 0.110, 0.0765), tgt=(0.0, 0.024, 0.0735)),
    "side": dict(cam=(0.165, 0.030, 0.045), tgt=(0, 0.015, 0.037)),
    "quick": dict(cam=(0.075, 0.155, 0.068), tgt=(0, 0.020, 0.037)),
}
v = views.get(view, views["hero"])
cam.location = v["cam"]
target.location = v["tgt"]

# ---- sombra suave no chão (plano sombra-catcher) ----
if view in ("hero", "front", "rear"):
    fm = bpy.data.objects.new("floor", bpy.data.meshes.new("floor"))
    import bmesh
    bm = bmesh.new()
    vs = [bm.verts.new(p) for p in [(-0.3, -0.3, -0.0165), (0.3, -0.3, -0.0165), (0.3, 0.3, -0.0165), (-0.3, 0.3, -0.0165)]]
    bm.faces.new(vs)
    bm.to_mesh(fm.data)
    bm.free()
    mat = bpy.data.materials.new("floorMat")
    mat.use_nodes = True
    mat.node_tree.nodes["Principled BSDF"].inputs["Base Color"].default_value = (0.55, 0.57, 0.60, 1)
    mat.node_tree.nodes["Principled BSDF"].inputs["Roughness"].default_value = 0.95
    fm.data.materials.append(mat)
    bpy.context.collection.objects.link(fm)

sc.render.filepath = f"{OUT}/preview_{view}.png"
bpy.ops.render.render(write_still=True)
print("render ok:", view)
