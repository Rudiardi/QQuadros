# breaker_1p — Disjuntor Miniatura 1P

Disjuntor miniatura unipolar conforme DIN 43880 / IEC 60898-1. Geometria original
(bmesh no Blender 4.2), sem simplificacoes ou modelos genericos.

## Dimensoes

| Medida | Valor |
| --- | --- |
| Largura (modulo) | 17,5 mm + clipagem = 18,0 mm total |
| Profundidade | 90,3 mm |
| Altura | 71,9 mm |
| Recorte frontal | 45 mm |
| Triangulos (GLB) | 2.024 |

Bounding box exportado: **18.0 x 90.3 x 71.9 mm** (verificado por leitura dos
accessors do GLB).

## Geometria

- Corpo branco com recesso frontal de 45 mm e zona de dissipacao superior.
- Alavanca basculante com vincos de aderencia em **geometria 3D** (nao desenhados
  no atlas), pivotada em origem propria (`ON` / `OFF` reais, rotacao correta).
- Bornes de latao superior (1) e inferior (2) com terminais roscados.
- Janela indicadora de falta (verde), trava DIN em aco zincado.
- Rabicho frontal para encaixe de pentinho / barramento.

## Materiais (7)

| Material | Uso |
| --- | --- |
| `plastico_corpo_branco` | carcaca |
| `plastico_alavanca_cinza_escuro` | alavanca |
| `plastico_interno_preto` | internals / recessos |
| `serigrafia_baked` | decal do atlas (alpha-blend) |
| `latao_borne` | terminais |
| `indicador_verde` | janela de falta |
| `aco_zincado` | trava DIN |

## Serigrafia (atlas 2048x2048, 56 px/mm)

- Placa de caracteristicas: `C16`, `230/400V~`, `50Hz`, `6000` (caixa),
  `IEC/EN 60898-1`, `1P IP20`, `AC 50/60Hz`.
- Marcas da alavanca: `I` / `O` + `ON` / `OFF`.
- Numeracao de bornes: `1` / `2`.

## Assets

| Arquivo | Tamanho |
| --- | --- |
| `breaker_1p.glb` | 211.644 bytes |
| `breaker_1p.blend` | 866.668 bytes |
| `breaker_1p_atlas.png` | 87.369 bytes |
| `previews/*.jpg` | 5 renders (hero / front / rear / lever / pocket) |

## Rebuild

```bash
python3 tools/breaker_1p_texture.py                     # atlas
blender --background --python tools/breaker_1p_build.py # geometria + export
blender --background --python tools/breaker_1p_render.py -- hero
```

A base e parametrica: os proximos disjuntores (2P/3P/4P) reutilizam este script
alterando `MODULES` (35 / 52,5 / 70 mm).
