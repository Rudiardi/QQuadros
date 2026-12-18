# breaker_1p — Disjuntor Miniatura 1P

Disjuntor miniatura unipolar conforme DIN 43880 / IEC 60898-1. Geometria original
(bmesh no Blender 4.2), sem simplificacoes ou modelos genericos. Proporcoes
calibradas contra modelos reais de referencia (IGES N3-1C e folhas de cota
Steck/Cetti): corpo 17,6 x 72,8 x 80,2 mm, pocoes circulares de borne.

## Dimensoes

| Medida | Valor |
| --- | --- |
| Largura do corpo | 17,6 mm (modulo DIN 17,5 mm nominal) |
| Profundidade do corpo | 72,8 mm |
| Altura do corpo | 80,2 mm (face frontal: -3,0 a +77,2 mm do topo do trilho) |
| Envelope total (GLB) | 18,1 x 73,8 x 92,8 mm (inclui clip DIN, que desce 15,5 mm atras do trilho) |
| Recorte frontal | 45 mm |
| Triangulos (GLB) | 3.314 |

Bounding box exportado: **18.1 x 73.8 x 92.8 mm** (verificado por leitura dos
accessors do GLB). Limite Android: <= 15.000 tris (3.314 = 22% do limite).

## Layout frontal (posicoes reais)

- Bolsao de borne superior: z 62,7..72,7 com poco circular 11,2 mm (parafuso fenda cruzada z 67,7)
- Texto `ON` acima da janela: z 52,0
- Janela da alavanca: 15 x 18,5 mm, z 30,7..49,2 (alavanca pivotada -18 graus)
- Indicador de falta verde com moldura: z 26,4..29,5
- Placa de caracteristicas 15 x 16 mm: centro z 17,9
- Bolsao de borne inferior: z -1,6..8,4 com poco circular 11,2 mm (parafuso z 3,4)

## Geometria

- Corpo branco com recessos frontais de borne e zona superior.
- Alavanca basculante com vincos de aderencia em **geometria 3D** (nao desenhados
  no atlas), pivotada em origem propria (`I` / `O` reais, rotacao correta).
- Bornes de latao superior (1) e inferior (2) com terminais roscados.
- Janela indicadora de falta (verde), trava DIN em aco zincado.
- Cavidades de entrada de cabo nas faces superior/inferior (8,5 x 13 mm).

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

- Placa de caracteristicas (15 x 16 mm): `C16`, `230/400V~`, `50Hz`, `6000`
  (caixa), `IEC/EN 60898-1`, `1P IP20`.
- Marcas da alavanca: `I` / `O`.
- Marcacao `ON` acima da janela. Numeracao de bornes: `1` / `2`.

## Assets

| Arquivo | Tamanho |
| --- | --- |
| `breaker_1p.glb` | 255.244 bytes |
| `breaker_1p.blend` | 866.964 bytes |
| `breaker_1p_atlas.png` | atlas 2048x2048 |
| `previews/*.png` | 5 renders (hero / front / rear / lever / pocket) |

## Rebuild

```bash
python3 tools/breaker_1p_texture.py                     # atlas
blender --background --python tools/breaker_1p_build.py # geometria + export
blender --background --python tools/breaker_1p_render.py -- hero
```

A base e parametrica: os proximos disjuntores (2P/3P/4P) reutilizam este script
alterando `MODULES` (35,4 / 53,1 / 70,8 mm de largura conforme folhas de cota).
