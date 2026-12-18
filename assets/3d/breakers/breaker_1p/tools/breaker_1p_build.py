#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Constrói o modelo 3D autorrealístico do Disjuntor Monopolar (breaker_1p).

Convenções da biblioteca QDC Master / QQuadros:
  - Unidades: metros (SI). Modelagem numérica a partir de milímetros (M(mm)).
  - Eixos: +X largura (ao longo do trilho), +Y profundidade (frontal), +Z altura.
  - Origem: plano traseiro simétrico (y=0 no centro), nível do topo do trilho DIN
    35 mm (z=0), centrado em X.
  - Corpo: 17,6 x 72,8 x 80,2 mm (L x P x A), z -3,0..+77,2.
    Dimensões de referência extraídas dos modelos N3-1C/2C/3C (IGES) e folhas
    de cota Steck/Cetti: altura 80,2 (79 corpo), profundidade 72,8 (73),
    largura por módulo 17,7.
Executado headless: blender --background --python breaker_1p_build.py
"""
import bmesh
import bpy
import math
import mathutils

OUT = "/home/z/QQuadros3d"
ATLAS = OUT + "/breaker_1p_atlas.png"
BLEND = OUT + "/breaker_1p.blend"
GLB = OUT + "/breaker_1p.glb"

M = lambda v: v / 1000.0  # mm -> m
DEG = math.radians


def clean_scene():
    for o in list(bpy.data.objects):
        bpy.data.objects.remove(o, do_unlink=True)
    for b in list(bpy.data.brushes):
        bpy.data.brushes.remove(b)
    for m in list(bpy.data.meshes):
        bpy.data.meshes.remove(m, do_unlink=True)


def mkbox(name, mn, mx, mat, bevel=None):
    """Cria caixa por vértices min/max (metros). Retorna objeto."""
    mesh = bpy.data.meshes.new(name + "_m")
    bm = bmesh.new()
    x0, y0, z0 = mn
    x1, y1, z1 = mx
    vs = [(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0),
          (x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)]
    for v in vs:
        bm.verts.new(v)
    bm.verts.ensure_lookup_table()
    f = [
        (0, 3, 2, 1),  # z0 (normal -Z)
        (4, 5, 6, 7),  # z1 (normal +Z)
        (0, 1, 5, 4),  # y0 (normal -Y)
        (3, 7, 6, 2),  # y1 (normal +Y, frontal)
        (0, 4, 7, 3),  # x0 (normal -X)
        (1, 2, 6, 5),  # x1 (normal +X)
    ]
    for idx in f:
        bm.faces.new([bm.verts[i] for i in idx])
    # garante normais para fora (sólidos convexos)
    bm.normal_update()
    center = mathutils.Vector(tuple((mn[i] + mx[i]) / 2 for i in range(3)))
    for face in bm.faces:
        if (face.calc_center_median() - center).dot(face.normal) < 0:
            face.normal_flip()
    bm.normal_update()
    bm.to_mesh(mesh)
    bm.free()
    obj = bpy.data.objects.new(name, mesh)
    bpy.context.collection.objects.link(obj)
    mod_mat(obj, mat)
    if bevel:
        bv = obj.modifiers.new("bevel", "BEVEL")
        bv.width = M(bevel)
        bv.segments = 2
        bv.limit_method = "ANGLE"
        bv.angle_limit = DEG(38)
    return obj


def mkcyl(name, center, r, h, axis="Y", seg=24, mat=None, cap=True):
    mesh = bpy.data.meshes.new(name + "_m")
    bm = bmesh.new()
    cx, cy, cz = center
    for i in range(seg):
        a = 2 * math.pi * i / seg
        if axis == "Y":
            pts = [(cx + r * math.cos(a), cy - h / 2, cz + r * math.sin(a)),
                   (cx + r * math.cos(a), cy + h / 2, cz + r * math.sin(a))]
        elif axis == "X":
            pts = [(cx - h / 2, cy + r * math.cos(a), cz + r * math.sin(a)),
                   (cx + h / 2, cy + r * math.cos(a), cz + r * math.sin(a))]
        else:
            pts = [(cx + r * math.cos(a), cy + r * math.sin(a), cz - h / 2),
                   (cx + r * math.cos(a), cy + r * math.sin(a), cz + h / 2)]
        bm.verts.new(pts[0])
        bm.verts.new(pts[1])
    bm.verts.ensure_lookup_table()
    for i in range(seg):
        a, b = 2 * i, 2 * i + 1
        c, d = (2 * ((i + 1) % seg)), (2 * ((i + 1) % seg) + 1)
        if axis == "Y":
            bm.faces.new([bm.verts[a], bm.verts[b], bm.verts[d], bm.verts[c]])
        else:
            bm.faces.new([bm.verts[a], bm.verts[c], bm.verts[d], bm.verts[b]])
    if cap:
        ring = [bm.verts[2 * i] for i in range(seg)]
        ring2 = [bm.verts[2 * i + 1] for i in range(seg)]
        if axis == "Y":
            bm.faces.new(ring)
            bm.faces.new(list(reversed(ring2)))
        else:
            bm.faces.new(list(reversed(ring)))
            bm.faces.new(ring2)
        # corrige orientacao das tampas
        bm.normal_update()
        c2 = mathutils.Vector((cx, cy, cz))
        for face in bm.faces:
            if (face.calc_center_median() - c2).dot(face.normal) < 0:
                face.normal_flip()
        bm.normal_update()
    bm.to_mesh(mesh)
    bm.free()
    obj = bpy.data.objects.new(name, mesh)
    bpy.context.collection.objects.link(obj)
    if mat:
        mod_mat(obj, mat)
    return obj


def mod_mat(obj, mat):
    obj.data.materials.append(mat)


# ---------- materiais ----------
def new_mat(name, color, rough=0.5, metal=0.0, emission=None, strength=0.0):
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    bs = m.node_tree.nodes["Principled BSDF"]
    bs.inputs["Base Color"].default_value = (*color, 1.0)
    bs.inputs["Roughness"].default_value = rough
    bs.inputs["Metallic"].default_value = metal
    if emission:
        bs.inputs["Emission Color"].default_value = (*emission, 1.0)
        bs.inputs["Emission Strength"].default_value = strength
    m.diffuse_color = (*color, 1.0)
    return m


def decal_mat(name, img_path):
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    nt = m.node_tree
    bs = nt.nodes["Principled BSDF"]
    tex = nt.nodes.new("ShaderNodeTexImage")
    img = bpy.data.images.load(img_path)
    img.colorspace_settings.name = "sRGB"
    tex.image = img
    nt.links.new(tex.outputs["Color"], bs.inputs["Base Color"])
    nt.links.new(tex.outputs["Alpha"], bs.inputs["Alpha"])
    bs.inputs["Roughness"].default_value = 0.45
    return m


# UVs de decalque: mapeia plano para retângulo do atlas (px PIL topo-esq).
def mkdecal(name, axis, center, sx, sz_or_sy, uv_rect, mat, offset):
    """axis='front' (plano XZ voltado +Y), 'top' (XY voltado +Z), 'bottom' (XY voltado -Z).

    Vertices: v0 = (-x, -z) v1 = (+x, -z) v2 = (+x, +z) v3 = (-x, +z) no plano local.
    Winding escolhida para normal correta (visível de frente no glTF, sem backface cull).
    UVs atribuidas POR VERTICE (nao por loop) para independencia da ordem dos loops.
    """
    mesh = bpy.data.meshes.new(name + "_m")
    bm = bmesh.new()
    cx, cy, cz = center
    if axis == "front":
        y = cy + offset
        pts = [(cx - sx / 2, y, cz - sz_or_sy / 2), (cx + sx / 2, y, cz - sz_or_sy / 2),
               (cx + sx / 2, y, cz + sz_or_sy / 2), (cx - sx / 2, y, cz + sz_or_sy / 2)]
    else:
        z = cz + offset if axis == "top" else cz - offset
        sy = sz_or_sy
        pts = [(cx - sx / 2, cy - sy / 2, z), (cx + sx / 2, cy - sy / 2, z),
               (cx + sx / 2, cy + sy / 2, z), (cx - sx / 2, cy + sy / 2, z)]
    verts = [bm.verts.new(p) for p in pts]
    if axis == "front":
        order = [0, 3, 2, 1]  # normal +Y
    elif axis == "top":
        order = [0, 1, 2, 3]  # normal +Z
    else:
        order = [3, 2, 1, 0]  # normal -Z
    bm.faces.new([verts[i] for i in order])
    A = 2048.0
    u0, v0, u1, v1 = uv_rect  # pixels PIL
    if axis in ("front", "bottom"):
        u0, u1 = u1, u0  # visto de frente/baixo, +X aparece a esquerda: inverte U
    vlo, vhi = (A - v1) / A, (A - v0) / A
    uvmap = {0: (u0 / A, vlo), 1: (u1 / A, vlo), 2: (u1 / A, vhi), 3: (u0 / A, vhi)}
    uv = bm.loops.layers.uv.new("UVMap")
    bm.faces.ensure_lookup_table()
    face = bm.faces[0]
    for loop, vi in zip(face.loops, order):
        loop[uv].uv = uvmap[vi]
    bm.normal_update()
    bm.to_mesh(mesh)
    bm.free()
    obj = bpy.data.objects.new(name, mesh)
    bpy.context.collection.objects.link(obj)
    mod_mat(obj, mat)
    return obj


clean_scene()
sc = bpy.context.scene
sc.unit_settings.system = "METRIC"
sc.unit_settings.scale_length = 1.0

mat_body = new_mat("plastico_corpo_branco", (0.955, 0.955, 0.95), rough=0.5)
mat_lever = new_mat("plastico_alavanca_cinza_escuro", (0.19, 0.21, 0.23), rough=0.55)
mat_dark = new_mat("plastico_interno_preto", (0.075, 0.08, 0.09), rough=0.7)
mat_zinc = new_mat("aco_zincado", (0.62, 0.65, 0.68), rough=0.32, metal=1.0)
mat_brass = new_mat("latao_borne", (0.72, 0.56, 0.32), rough=0.4, metal=1.0)
mat_green = new_mat("indicador_verde", (0.03, 0.55, 0.10), rough=0.2,
                    emission=(0.05, 0.95, 0.16), strength=4.0)
mat_decal = decal_mat("serigrafia_baked", ATLAS)

root = bpy.data.objects.new("breaker_1p", None)
root.empty_display_size = M(20)
bpy.context.collection.objects.link(root)

# ---------- geometria principal (dimensoes reais N3-1C / Steck) ----------
W, D, H = 17.6, 72.8, 80.2
XR, YR, ZR = W / 2, D / 2, H / 2  # 8.8, 36.4, 40.1
ztop, zbot = 77.2, -3.0  # z: topo do trilho = 0
body = mkbox("corpo", (-M(XR), -M(YR), M(zbot)), (M(XR), M(YR), M(ztop)), mat_body)

tools = []
def tool(name, mn, mx):
    t = mkbox(name + "_t", mn, mx, mat_dark)
    t.hide_render = True
    t.hide_viewport = False
    tools.append(t)
    return t

# bolsões frontais dos bornes (recessos): 10 mm de altura cada
tool("topo", (-M(XR), M(32.5), M(62.7)), (M(XR), M(36.9), M(72.7)))
tool("base", (-M(XR), M(32.5), M(-1.6)), (M(XR), M(36.9), M(8.4)))
# janela da alavanca: 15 x 18,5 mm, rebaixo ~3 mm
tool("janela", (-M(7.5), M(33.4), M(30.7)), (M(7.5), M(36.9), M(49.2)))
# cavidades de entrada de cabo (face superior/inferior): 8,5 x 13 mm
tool("cav_sup", (-M(4.25), M(22.0), M(68.2)), (M(4.25), M(35.0), M(77.7)))
tool("cav_inf", (-M(4.25), M(-35.0), M(-3.7)), (M(4.25), M(-22.0), M(3.0)))
# ranhura traseira p/ aba do trilho (7,5 mm abaixo do topo do trilho)
tool("ranhura", (-M(XR), M(-36.4), M(-7.5)), (M(XR), M(-32.7), M(0.0)))
# poços circulares ao redor dos parafusos (como no modelo real de referência)
tools.append(mkcyl("poco_sup_t", (0, M(34.35), M(67.7)), M(5.6), M(5.1), axis="Y", seg=32, mat=mat_dark))
tools[-1].hide_render = True
tools.append(mkcyl("poco_inf_t", (0, M(34.35), M(3.4)), M(5.6), M(5.1), axis="Y", seg=32, mat=mat_dark))
tools[-1].hide_render = True

for i, t in enumerate(tools):
    bo = body.modifiers.new(f"bool_{i}", "BOOLEAN")
    bo.object = t
    bo.operation = "DIFFERENCE"
    bo.solver = "EXACT"

# aplica os booleans como malha real (determinístico p/ render e export) e remove as ferramentas
bpy.context.view_layer.objects.active = body
body.select_set(True)
for i in range(len(tools)):
    bpy.ops.object.modifier_apply(modifier=f"bool_{i}")
body.select_set(False)
for t in tools:
    bpy.data.objects.remove(t, do_unlink=True)
tools.clear()

bv = body.modifiers.new("bevel", "BEVEL")
bv.width = M(0.6)
bv.segments = 2
bv.limit_method = "ANGLE"
bv.angle_limit = DEG(38)

# ---------- interior da janela + cavidades ----------
mkbox("janela_fundo", (-M(7.6), M(33.45), M(31.1)), (M(7.6), M(34.25), M(48.8)), mat_dark)
mkbox("cav_sup_fundo", (-M(4.1), M(22.4), M(68.5)), (M(4.1), M(34.6), M(76.9)), mat_dark)
mkbox("cav_inf_fundo", (-M(4.1), M(-34.6), M(-2.9)), (M(4.1), M(-22.4), M(2.7)), mat_dark)
# fundo circular dos poços de parafuso
mkcyl("poco_sup_fundo", (0, M(32.0), M(67.7)), M(5.7), M(0.8), axis="Y", seg=32, mat=mat_dark)
mkcyl("poco_inf_fundo", (0, M(32.0), M(3.4)), M(5.7), M(0.8), axis="Y", seg=32, mat=mat_dark)

# gaiolas de latão (banda de 4 mm na borda do recesso + 0,4 mm saliente na face)
for sgn, zf, y0, y1 in [(1, 72.7, 21.9, 33.9), (-1, -1.6, -33.9, -21.9)]:
    lo, hi = sorted((zf - 4.0 * sgn, zf + 0.4 * sgn))
    mkbox("gaiola_a", (M(-4.2), M(y0), M(lo)), (M(4.2), M(y0 + 1.1), M(hi)), mat_brass)
    mkbox("gaiola_b", (M(-4.2), M(y1 - 1.1), M(lo)), (M(4.2), M(y1), M(hi)), mat_brass)
    mkbox("gaiola_c", (M(-4.2), M(y0 + 1.1), M(lo)), (M(-3.2), M(y1 - 1.1), M(hi if sgn > 0 else lo)), mat_brass)
    mkbox("gaiola_d", (M(3.2), M(y0 + 1.1), M(lo)), (M(4.2), M(y1 - 1.1), M(hi if sgn > 0 else lo)), mat_brass)
    nz_lo, nz_hi = (zf - sgn * 8.0, zf - sgn * 3.9) if sgn > 0 else (zf + sgn * -3.9, zf + sgn * -8.0)
    mkbox("nucleo_escuro", (M(-3.2), M(y0 + 1.1), M(min(nz_lo, nz_hi))), (M(3.2), M(y1 - 1.1), M(max(nz_lo, nz_hi))), mat_dark)

# ---------- alavanca ----------
# criada em coordenadas LOCAIS centradas na origem do objeto (pivô = centro da alavanca)
lever = mkbox("alavanca", (-M(6.5), -M(1.5), -M(8.4)), (M(6.5), M(1.5), M(8.4)), mat_lever, bevel=0.9)
lever.location = (0, M(35.9), M(39.95))  # centro da janela (rebaixo)
lever.rotation_euler.x = DEG(-18)
lever.parent = root

# ---------- parafusos ----------
for name, zc in [("parafuso_sup", 67.7), ("parafuso_inf", 3.4)]:
    g = bpy.data.objects.new(name + "_grp", None)
    bpy.context.collection.objects.link(g)
    g.parent = root
    s = mkcyl(name, (0, M(33.9), M(zc)), M(2.9), M(1.2), axis="Y", seg=32, mat=mat_zinc)
    s.parent = g
    mkbox(name + "_pz1", (-M(2.0), M(34.55), M(zc - 0.45)), (M(2.0), M(34.85), M(zc + 0.45)), mat_zinc).parent = g
    mkbox(name + "_pz2", (-M(0.45), M(34.55), M(zc - 2.0)), (M(0.45), M(34.85), M(zc + 2.0)), mat_zinc).parent = g

# ---------- grampo traseiro (clip DIN) ----------
gclip = bpy.data.objects.new("grampo_din", None)
bpy.context.collection.objects.link(gclip)
gclip.parent = root
mkbox("clip_barra", (-M(6.5), M(-37.0), M(-15.5)), (M(6.5), M(-34.5), M(-8.0)), mat_body, bevel=0.3).parent = gclip
mkbox("clip_bico", (-M(6.5), M(-37.0), M(-8.0)), (M(6.5), M(-33.8), M(-6.4)), mat_body, bevel=0.3).parent = gclip
mkbox("clip_slot_escuro", (-M(2.4), M(-37.25), M(-13.0)), (M(2.4), M(-36.85), M(-9.6)), mat_dark).parent = gclip
# nervuras do clip
mkbox("clip_nervo1", (-M(6.5), M(-36.6), M(-14.8)), (-M(5.9), M(-34.9), M(-8.4)), mat_dark).parent = gclip
mkbox("clip_nervo2", (M(5.9), M(-36.6), M(-14.8)), (M(6.5), M(-34.9), M(-8.4)), mat_dark).parent = gclip

# furos laterais de acessório (2,5 mm)
for sgn in (1, -1):
    furo = mkcyl(f"furo_lateral_{sgn}", (M(sgn * 8.8), M(22.0), M(55.0)), M(1.25), M(0.5), axis="X", mat=mat_dark)
    furo.parent = root

# ---------- indicador de contatos (verde = ligado) com moldura escura ----------
mkbox("indicador_moldura", (M(-1.8), M(36.20), M(26.4)), (M(1.8), M(36.34), M(29.5)), mat_dark).parent = root
ind = mkbox("indicador", (M(-1.3), M(36.34), M(26.9)), (M(1.3), M(36.58), M(29.0)), mat_green)
ind.parent = root

# vincos de aderencia da alavanca (geometria chanfrada, 3 relevos)
for k, zv in enumerate((-2.6, 0.0, 2.6)):
    v = mkbox(f"vinco_{k}", (-M(4.6), M(1.5), M(zv - 0.28)), (M(4.6), M(1.74), M(zv + 0.28)), mat_lever, bevel=0.12)
    v.parent = lever

# ---------- decalques de serigrafia ----------
mkdecal("ser_placa", "front", (0, M(36.4), M(17.9)), M(15), M(16), (60, 60, 900, 956), mat_decal, M(0.06)).parent = root
mkdecal("ser_on", "front", (0, M(36.4), M(52.0)), M(12), M(2.8), (1000, 1100, 1672, 1257), mat_decal, M(0.06)).parent = root
mkdecal("ser_marca1", "top", (M(6.75), M(13.5), M(77.2)), M(3), M(3), (1000, 1520, 1168, 1688), mat_decal, M(0.06)).parent = root
mkdecal("ser_marca2", "bottom", (M(6.75), M(-13.5), M(-3.0)), M(3), M(3), (1000, 1720, 1168, 1888), mat_decal, M(0.06)).parent = root
# decalque da alavanca: criado em espaço LOCAL da alavanca (plana +Y local), acompanha a rotação
ldec = mkdecal("ser_alavanca", "front", (0, M(1.80), 0), M(12.5), M(15.5), (1000, 60, 1784, 1012), mat_decal, 0.0)
ldec.parent = lever  # inverso de pai = identidade: decalque definido em coordenadas locais da alavanca

# corpo principal e inserções agrupados na raiz
body.parent = root
for o in bpy.data.objects:
    if o.parent is None and o != root and not o.name.endswith("_t"):
        o.parent = root

# suavização
for obj in bpy.data.objects:
    if obj.type == "MESH" and not obj.name.endswith("_t"):
        bpy.context.view_layer.objects.active = obj
        obj.select_set(True)
        try:
            bpy.ops.object.shade_auto_smooth(angle_limit=DEG(40))
        except Exception:
            pass
        obj.select_set(False)

# metadados da biblioteca no objeto raiz
root["qdc_modules"] = 1
root["qdc_dims_mm"] = "17.6 x 72.8 x 80.2"
root["qdc_kind"] = "BREAKER_1P"
root["qdc_author"] = "QDC Master 3D Library"

# ---------- salvar .blend ----------
bpy.ops.file.pack_all()
bpy.ops.wm.save_as_mainfile(filepath=BLEND)

# ---------- exportar .glb ----------
bpy.ops.export_scene.gltf(
    filepath=GLB,
    export_format="GLB",
    export_apply=True,
    use_selection=False,
    check_existing=False,
)

# estatísticas
import os
tri = 0
for obj in bpy.data.objects:
    if obj.type == "MESH" and not obj.name.endswith("_t"):
        for p in obj.data.polygons:
            tri += len(p.vertices) - 2
print(f"OBJETOS={len([o for o in bpy.data.objects if o.type == 'MESH' and not o.name.endswith('_t')])}")
print(f"TRIS={tri}")
print(f"GLB_BYTES={os.path.getsize(GLB)}")
print(f"BLEND_BYTES={os.path.getsize(BLEND)}")
print("OK breaker_1p construido")
