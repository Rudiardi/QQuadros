#!/usr/bin/env python3
"""Gera o atlas de serigrafia do disjuntor monopolar (breaker_1p).

Atlas 2048x2048 RGBA (fundo transparente), marcas em cinza-escuro #1c1c1c.
Regioes (coordenadas PIL, origem topo-esquerda):
  - rating_plate : x  60..900 , y   60..956   (15 x 16 mm -> 840x896 px)
  - lever_marks  : x 1000..1784, y  60..1012  (14 x 17 mm -> 784x952 px)
  - on           : x 1000..1672, y 1100..1257  (12 x 2.8 mm -> 672x157 px)
  - off          : x 1000..1672, y 1300..1457  (12 x 2.8 mm -> 672x157 px, reserva)
  - mark_1       : x 1000..1168, y 1520..1688  (3 x 3 mm)
  - mark_2       : x 1000..1168, y 1720..1888  (3 x 3 mm)
Escala base 56 px/mm. Fonte: DejaVuSans / DejaVuSans-Bold.
"""
from PIL import Image, ImageDraw, ImageFont

ATLAS = 2048
PXMM = 56
DARK = (28, 28, 28, 255)
FDIR = "/usr/share/fonts/truetype/dejavu/"


def F(size, bold=False):
    return ImageFont.truetype(FDIR + ("DejaVuSans-Bold.ttf" if bold else "DejaVuSans.ttf"), size)


img = Image.new("RGBA", (ATLAS, ATLAS), (0, 0, 0, 0))
d = ImageDraw.Draw(img)

# ---------- rating plate (15 x 16 mm) ----------
x0, y0 = 60, 60
w = 840
PH = 896  # 16 mm
# rows: (texto, topo_mm, base_mm, fonte[, modo])
rows = [
    ("C16", 0.4, 3.8, F(200, True)),
    ("230/400V~", 4.6, 6.4, F(88)),
    ("50Hz", 6.9, 8.2, F(72)),
    ("6000", 9.0, 11.0, F(125, True), "box"),
    ("IEC/EN 60898-1", 11.8, 13.0, F(66)),
    ("1P  IP20", 13.6, 15.0, F(78)),
]
for row in rows:
    text, a, b, font = row[0], row[1], row[2], row[3]
    mode = row[4] if len(row) > 4 else None
    py = y0 + int(a * PXMM)
    ph = int((b - a) * PXMM)
    if mode == "box":
        tw = d.textlength(text, font=font)
        bx = x0 + (w - tw) / 2
        d.rectangle([bx - 16, py - 12, bx + tw + 16, py + ph + 8], outline=DARK, width=8)
        d.text((bx, py - 6), text, font=font, fill=DARK)
    else:
        tw = d.textlength(text, font=font)
        d.text((x0 + (w - tw) / 2, py), text, font=font, fill=DARK)

# filete lateral estilo guia tecnica
d.line([(x0 - 20, y0 + 10), (x0 - 20, y0 + PH - 10)], fill=DARK, width=6)

# ---------- lever marks (14 x 17 mm): I topo / O base ----------
lx, ly, lw, lh = 1000, 60, 784, 952
f_big = F(240, True)
for text, fy in [("I", int(0.06 * lh)), ("O", int(0.70 * lh))]:
    tw = d.textlength(text, font=f_big)
    d.text((lx + (lw - tw) / 2, ly + fy), text, font=f_big, fill=DARK)
# vincos de aderencia sao GEOMETRIA 3D no modelo (nao desenhar no atlas)

# ---------- ON / OFF ----------
for text, yy in [("ON", 1100), ("OFF", 1300)]:
    f = F(150, True)
    tw = d.textlength(text, font=f)
    d.text((1000 + (672 - tw) / 2, yy + 12), text, font=f, fill=DARK)

# ---------- marcas de terminal 1 / 2 ----------
f_t = F(165, True)
for text, yy in [("1", 1520), ("2", 1720)]:
    tw = d.textlength(text, font=f_t)
    d.text((1000 + (168 - tw) / 2, yy + 6), text, font=f_t, fill=DARK)

img.save("/home/z/QQuadros3d/breaker_1p_atlas.png")
print("atlas salvo:", img.size)
