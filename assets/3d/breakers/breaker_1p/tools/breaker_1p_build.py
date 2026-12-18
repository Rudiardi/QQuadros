#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Constrói o modelo 3D autorrealístico do Disjuntor Monopolar (breaker_1p) — v2.

Reconstrução completa do zero. Diferenças da v1:
  - Corpo = prisma do PERFIL LATERAL ESCADA (bornes recuados, face central
    saliente, rampas 45 graus) com bevel forte (1,2 mm / 3 seg) que arredonda
    todas as arestas — elimina o aspecto de caixa retangular.
  - Bolsões dos bornes com piso, túnel de cabo escuro visível, grampos de latão
    e parafusos zincados rebaixados.
  - Janela da alavanca rebaixada 3 mm na face frontal saliente.
  - Clip DIN conectado ao corpo por pescoço moldado.
  - Sem indicador verde (derrubado: modelos tipo WEG/Siemens 5SL não têm).
  - Malhas de prismas são trianguladas antes dos booleans (capas ngon grandes
    quebram o solver EXACT).

Convenções da biblioteca QDC Master / QQuadros:
  - Unidades: metros (SI). Modelagem numérica a partir de milímetros (M(mm)).
  - Eixos: +X largura (ao longo do trilho), +Y profundidade (frontal), +Z altura.
  - Origem: topo do trilho DIN 35 mm (z=0), corpo centrado em X.
  - Corpo: 17,6 x 72,9 x 80,2 mm (L x P x A), z -3,0..+77,2, y -36,5..+36,4.
Executado headless: blender --background --python breaker_1p_build.py
"""
import bmesh
import bpy
import math
import os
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
        bpy.data.meshes.remove(m)


def mod_mat(obj, mat):
    obj.data.materials.append(mat)


def mkbox(name, mn, mx, mat, bevel=None):
    mesh = bpy.data.meshes.new(name + "_m")
    bm = bmesh.new()
    x0, y0, z0 = mn
    x1, y1, z1 = mx
    vs = [(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0),
          (x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)]
    for v in vs:
        bm.verts.new(v)
    bm.verts.ensure_lookup_table()
    f = [(0, 3, 2, 1), (4, 5, 6, 7), (0, 1, 5, 4),
         (3, 7, 6, 2), (0, 4, 7, 3), (1, 2, 6, 5)]
    for idx in f:
        bm.faces.new([bm.verts[i] for i in idx])
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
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


def mkcyl(name, center, r, h, axis="Y", seg=24, mat=None):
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
    ring = [bm.verts[2 * i] for i in range(seg)]
    ring2 = [bm.verts[2 * i + 1] for i in range(seg)]
    if axis == "Y":
        bm.faces.new(ring)
        bm.faces.new(list(reversed(ring2)))
    else:
        bm.faces.new(list(reversed(ring)))
        bm.faces.new(ring2)
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    bm.to_mesh(mesh)
    bm.free()
    obj = bpy.data.objects.new(name, mesh)
    bpy.context.collection.objects.link(obj)
    if mat:
        mod_mat(obj, mat)
    return obj


def mkprism(name, pts, c0, c1, plane, mat):
    """Extruda um perfil 2D fechado. plane='YZ': pts=(y,z), extrusao em X.
    plane='XZ': pts=(x,z), extrusao em Y."""
    mesh = bpy.data.meshes.new(name + "_m")
    bm = bmesh.new()
    n = len(pts)
    for c in (c0, c1):
        for p in pts:
            if plane == "YZ":
                bm.verts.new((c, p[0], p[1]))
            else:
                bm.verts.new((p[0], c, p[1]))
    bm.verts.ensure_lookup_table()
    for i in range(n):
        j = (i + 1) % n
        bm.faces.new([bm.verts[i], bm.verts[j], bm.verts[n + j], bm.verts[n + i]])
    bm.faces.new([bm.verts[i] for i in range(n)])
    bm.faces.new([bm.verts[n + i] for i in reversed(range(n))])
    # triangula capas ngon: ngons grandes quebram o solver boolean EXACT
    bmesh.ops.triangulate(bm, faces=bm.faces)
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    bm.to_mesh(mesh)
    bm.free()
    obj = bpy.data.objects.new(name, mesh)
    bpy.context.collection.objects.link(obj)
    mod_mat(obj, mat)
    return obj


# ---------- materiais ----------
def new_mat(name, color, rough=0.5, metal=0.0):
    m = bpy.data.materials.new(name)
    m.use_nodes = True
    bs = m.node_tree.nodes["Principled BSDF"]
    bs.inputs["Base Color"].default_value = (*color, 1.0)
    bs.inputs["Roughness"].default_value = rough
    bs.inputs["Metallic"].default_value = metal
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


def mkdecal(name, axis, center, sx, sz_or_sy, uv_rect, mat, offset):
    """Plano de decalque com UV no atlas. axis='front'|'top'|'bottom'."""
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
        order = [0, 3, 2, 1]
    elif axis == "top":
        order = [0, 1, 2, 3]
    else:
        order = [3, 2, 1, 0]
    bm.faces.new([verts[i] for i in order])
    A = 2048.0
    u0, v0, u1, v1 = uv_rect
    if axis in ("front", "bottom"):
        u0, u1 = u1, u0
    vlo, vhi = (A - v1) / A, (A - v0) / A
    uvmap = {0: (u0 / A, vlo), 1: (u1 / A, vlo), 2: (u1 / A, vhi), 3: (u0 / A, vhi)}
    uv = bm.loops.layers.uv.new("UVMap")
    bm.faces.ensure_lookup_table()
    for loop, vi in zip(bm.faces[0].loops, order):
        loop[uv].uv = uvmap[vi]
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
mat_zinc = new_mat("aco_zincado", (0.72, 0.74, 0.78), rough=0.45, metal=0.85)
mat_brass = new_mat("latao_borne", (0.78, 0.58, 0.28), rough=0.35, metal=1.0)
mat_decal = decal_mat("serigrafia_baked", ATLAS)

root = bpy.data.objects.new("breaker_1p", None)
root.empty_display_size = M(20)
bpy.context.collection.objects.link(root)

# ---------- corpo: prisma de perfil lateral escada (perfil real dos MCBs) ----------
# perfil (y, z) em mm: bornes recuados, face central saliente, rampas 45 graus
PROF = [
    (-36.5, -3.0),
    (29.8, -3.0),    # face do borne inferior (recuada 6,6 mm)
    (29.8, 7.4),
    (36.4, 14.6),    # rampa inferior 45 graus
    (36.4, 62.6),    # face central saliente (alavanca, etiqueta)
    (26.8, 69.8),    # rampa superior 45 graus
    (26.8, 77.2),    # face do borne superior (recuada 9,6 mm)
    (-36.5, 77.2),
]
body = mkprism("corpo", [(M(y), M(z)) for y, z in PROF], M(-8.8), M(8.8), "YZ", mat_body)

# ---------- ferramentas booleanas ----------
tools = []


def tool_obj(o):
    o.hide_render = True
    tools.append(o)
    return o


def tool_box(name, mn, mx):
    return tool_obj(mkbox(name + "_t", mn, mx, mat_dark))


# bolsão do borne superior (abertura na face recuada y=26,8)
tool_box("bolsao_sup", (-M(5.9), M(25.9), M(71.0)), (M(5.9), M(27.9), M(76.0)))
# bolsão do borne inferior (face recuada y=29,8)
tool_box("bolsao_inf", (-M(5.9), M(28.9), M(-1.0)), (M(5.9), M(30.9), M(4.4)))

# janela da alavanca (rebaixo 3 mm na face frontal saliente y=36,4)
tool_box("janela", (-M(6.9), M(33.4), M(36.8)), (M(6.9), M(37.2), M(54.8)))

# ranhura traseira p/ lábio do trilho DIN
tool_box("ranhura", (-M(9.0), M(-36.7), M(-7.5)), (M(9.0), M(-32.7), M(0.0)))

for i, t in enumerate(tools):
    bo = body.modifiers.new(f"bool_{i}", "BOOLEAN")
    bo.object = t
    bo.operation = "DIFFERENCE"
    bo.solver = "EXACT"

bpy.context.view_layer.objects.active = body
body.select_set(True)
for i in range(len(tools)):
    bpy.ops.object.modifier_apply(modifier=f"bool_{i}")
body.select_set(False)
for t in tools:
    bpy.data.objects.remove(t, do_unlink=True)
tools.clear()

# bevel forte: arredonda TODAS as arestas (cantos frontais, rampas, rebaixos)
bv = body.modifiers.new("bevel", "BEVEL")
bv.width = M(1.2)
bv.segments = 3
bv.limit_method = "ANGLE"
bv.angle_limit = DEG(38)

# ---------- interior dos bolsões dos bornes ----------
# superior: face y=26,8 | piso y 25,5..26,5 com abertura do túnel | túnel escuro atrás
for sgn, xa, xb in [(-1, -5.9, -3.5), (1, 3.5, 5.9)]:
    mkbox(f"piso_sup_{sgn}", (M(xa), M(25.5), M(70.6)), (M(xb), M(26.5), M(76.3)), mat_dark)
mkbox("piso_sup_topo", (M(-3.5), M(25.5), M(75.0)), (M(3.5), M(26.5), M(76.3)), mat_dark)
mkbox("piso_sup_base", (M(-3.5), M(25.5), M(70.6)), (M(3.5), M(26.5), M(72.0)), mat_dark)
mkbox("tunel_sup", (M(-3.5), M(20.0), M(72.0)), (M(3.5), M(25.5), M(75.0)), mat_dark)
# grampo de latão na base da abertura
mkbox("grampo_latao_sup", (M(-3.4), M(24.6), M(71.0)), (M(3.4), M(25.5), M(72.6)), mat_brass)

# inferior: face y=29,8
for sgn, xa, xb in [(-1, -5.9, -3.5), (1, 3.5, 5.9)]:
    mkbox(f"piso_inf_{sgn}", (M(xa), M(28.5), M(-1.3)), (M(xb), M(29.5), M(4.7)), mat_dark)
mkbox("piso_inf_topo", (M(-3.5), M(28.5), M(3.4)), (M(3.5), M(29.5), M(4.7)), mat_dark)
mkbox("piso_inf_base", (M(-3.5), M(28.5), M(-1.3)), (M(3.5), M(29.5), M(0.0)), mat_dark)
mkbox("tunel_inf", (M(-3.5), M(23.0), M(0.4)), (M(3.5), M(28.5), M(3.4)), mat_dark)
mkbox("grampo_latao_inf", (M(-3.4), M(27.6), M(-1.0)), (M(3.4), M(28.5), M(0.6)), mat_brass)

# ---------- fundo da janela da alavanca ----------
mkbox("janela_fundo", (-M(7.0), M(33.3), M(37.0)), (M(7.0), M(34.2), M(54.6)), mat_dark)

# ---------- parafusos zincados (rebaixados nas faces dos bolsões) ----------
for name, yc, zc in [("parafuso_sup", 26.0, 74.0), ("parafuso_inf", 29.0, 1.7)]:
    g = bpy.data.objects.new(name + "_grp", None)
    bpy.context.collection.objects.link(g)
    g.parent = root
    s = mkcyl(name, (0, M(yc), M(zc)), M(2.9), M(1.2), axis="Y", seg=32, mat=mat_zinc)
    s.parent = g
    mkbox(name + "_pz1", (-M(2.0), M(yc + 0.3), M(zc - 0.45)), (M(2.0), M(yc + 0.6), M(zc + 0.45)), mat_zinc).parent = g
    mkbox(name + "_pz2", (-M(0.45), M(yc + 0.3), M(zc - 2.0)), (M(0.45), M(yc + 0.6), M(zc + 2.0)), mat_zinc).parent = g

# ---------- grampo traseiro (clip DIN) ----------
gclip = bpy.data.objects.new("grampo_din", None)
bpy.context.collection.objects.link(gclip)
gclip.parent = root
mkbox("clip_pescoco", (-M(6.5), M(-36.4), M(-6.4)), (M(6.5), M(-33.6), M(-2.6)), mat_body, bevel=0.3).parent = gclip
mkbox("clip_barra", (-M(6.5), M(-37.0), M(-15.5)), (M(6.5), M(-34.5), M(-8.0)), mat_body, bevel=0.3).parent = gclip
mkbox("clip_bico", (-M(6.5), M(-37.0), M(-8.0)), (M(6.5), M(-33.8), M(-6.4)), mat_body, bevel=0.3).parent = gclip
mkbox("clip_slot_escuro", (-M(2.4), M(-37.25), M(-13.0)), (M(2.4), M(-36.85), M(-9.6)), mat_dark).parent = gclip
mkbox("clip_nervo1", (-M(6.5), M(-36.6), M(-14.8)), (-M(5.9), M(-34.9), M(-8.4)), mat_dark).parent = gclip
mkbox("clip_nervo2", (M(5.9), M(-36.6), M(-14.8)), (M(6.5), M(-34.9), M(-8.4)), mat_dark).parent = gclip

# furos laterais de acessório (2,5 mm)
for sgn in (1, -1):
    furo = mkcyl(f"furo_lateral_{sgn}", (M(sgn * 8.7), M(22.0), M(55.0)), M(1.25), M(0.5), axis="X", mat=mat_dark)
    furo.parent = root

# ---------- alavanca ----------
lever = mkbox("alavanca", (-M(6.3), -M(1.6), -M(8.0)), (M(6.3), M(1.6), M(8.0)), mat_lever, bevel=1.0)
lever.location = (0, M(35.7), M(45.8))
lever.rotation_euler.x = DEG(-18)
lever.parent = root

# vincos de aderência da alavanca (3 relevos)
for k, zv in enumerate((-2.8, 0.0, 2.8)):
    v = mkbox(f"vinco_{k}", (-M(4.3), M(1.6), M(zv - 0.30)), (M(4.3), M(1.86), M(zv + 0.30)), mat_lever, bevel=0.12)
    v.parent = lever

# ---------- decalques de serigrafia ----------
# face frontal saliente (y=36,4): zona plana |x|<7,0
mkdecal("ser_placa", "front", (0, M(36.4), M(21.0)), M(13.4), M(15.0), (60, 60, 900, 956), mat_decal, M(0.06)).parent = root
mkdecal("ser_on", "front", (0, M(36.4), M(58.6)), M(12), M(2.8), (1000, 1100, 1672, 1257), mat_decal, M(0.06)).parent = root
mkdecal("ser_off", "front", (0, M(36.4), M(35.2)), M(12), M(2.8), (1000, 1300, 1672, 1457), mat_decal, M(0.06)).parent = root
mkdecal("ser_marca1", "top", (M(2.0), M(13.5), M(77.2)), M(3), M(3), (1000, 1520, 1168, 1688), mat_decal, M(0.06)).parent = root
mkdecal("ser_marca2", "bottom", (M(2.0), M(-13.5), M(-3.0)), M(3), M(3), (1000, 1720, 1168, 1888), mat_decal, M(0.06)).parent = root
# decalque da alavanca em espaço LOCAL (acompanha a rotação)
ldec = mkdecal("ser_alavanca", "front", (0, M(1.92), 0), M(11.8), M(15.0), (1000, 60, 1784, 1012), mat_decal, 0.0)
ldec.parent = lever

# vincula hierarquia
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

# metadados
root["qdc_modules"] = 1
root["qdc_dims_mm"] = "17.6 x 73.5 x 92.7"
root["qdc_kind"] = "BREAKER_1P"
root["qdc_author"] = "QDC Master 3D Library"

bpy.ops.file.pack_all()
bpy.ops.wm.save_as_mainfile(filepath=BLEND)

bpy.ops.export_scene.gltf(
    filepath=GLB,
    export_format="GLB",
    export_apply=True,
    use_selection=False,
    check_existing=False,
)

tri = 0
for obj in bpy.data.objects:
    if obj.type == "MESH" and not obj.name.endswith("_t"):
        for p in obj.data.polygons:
            tri += len(p.vertices) - 2
print(f"OBJETOS={len([o for o in bpy.data.objects if o.type == 'MESH' and not o.name.endswith('_t')])}")
print(f"TRIS={tri}")
print(f"GLB_BYTES={os.path.getsize(GLB)}")
print(f"BLEND_BYTES={os.path.getsize(BLEND)}")
print("OK breaker_1p v2 construido")
