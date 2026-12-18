# breaker_1p — Disjuntor Miniatura 1P

Disjuntor miniatura unipolar conforme DIN 43880 / IEC 60898-1. Geometria original
(bmesh no Blender 4.2), sem simplificacoes ou modelos genericos. Proporcoes
calibradas contra modelos reais de referencia (IGES N3-1C, folha de cota SSJ1
e Steck/Cetti): corpo 17,6 x 72,8 x 80,2 mm com PERFIL LATERAL REAL em
escadinhas — nao e uma caixa retangular.

## Dimensoes

| Medida | Valor |
| --- | --- |
| Largura do corpo | 17,6 mm (modulo DIN 17,5 mm nominal) |
| Profundidade do corpo | 72,8 mm |
| Altura do corpo | 80,2 mm (face frontal: -3,0 a +77,2 mm do topo do trilho) |
| Envelope total (GLB) | 18,1 x 73,8 x 92,8 mm (inclui clip DIN, que desce 15,5 mm atras do trilho) |
| Recorte frontal | 45 mm |
| Triangulos (GLB) | 2.586 |

Bounding box exportado: **18.1 x 73.8 x 92.8 mm** (verificado por leitura dos
accessors do GLB). Limite Android: <= 15.000 tris (2.586 = 17% do limite).

## Perfil lateral (formato real)

O corpo e a EXTRUSAO do perfil lateral (plano Y-Z), como nos MCB reais:

- Face do borne superior recuada 9,9 mm (y = 26,5) entre z 70,0 e 77,2;
- Rampa de transicao superior ~45 graus (z 62,0 a 70,0);
- Face central saliente (y = 36,4) entre z 15,0 e 62,0 (alavanca, etiqueta, ON);
- Rampa de transicao inferior (z 8,0 a 15,0);
- Face do borne inferior recuada 6,9 mm (y = 29,5) entre z -3,0 e 8,0;
- Cantos superiores chanfrados ~5 mm no visto frontal (cunhas booleanas);
- Cantos inferiores chanfrados ~3 mm.

## Layout frontal (posicoes reais)

- Bolsao de borne superior: z 70,4..76,6 na face recuada (moldura de latao 8 mm,
  parafuso fenda cruzada z 73,5, bloco terminal de latao no fundo)
- Texto `ON` acima da janela: z 58,5
- Janela da alavanca: 15 x 18,5 mm, z 36,5..55,0 (alavanca pivotada -18 graus)
- Indicador de falta verde com moldura: z 31,0..34,1
- Placa de caracteristicas 15 x 15 mm: centro z 23,0
- Bolsao de borne inferior: z -1,6..7,6 na face recuada (parafuso z 3,0)
- Cavidades de entrada de cabo nas faces superior/inferior (6,8 x 10,5 mm)

## Geometria

- Corpo branco = extrusao do perfil lateral real (escadinhas dos bornes),
  com chanfros de canto e recessos frontais de borne.
- Alavanca basculante com vincos de aderencia em **geometria 3D** (nao desenhados
  no atlas), pivotada em origem propria (`I` / `O` reais, rotacao correta).
- Bornes de latao superior (1) e inferior (2): moldura no plano da face recuada,
  bloco terminal e parafuso fenda cruzada em aco zincado.
- Janela indicadora de falta (verde), trava DIN em aco zincado.
- Cavidades de entrada de cabo nas faces superior/inferior (6,8 x 10,5 mm).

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

- Placa de caracteristicas (15 x 15 mm): `C16`, `230/400V~`, `50Hz`, `6000`
  (caixa), `IEC/EN 60898-1`, `1P IP20`.
- Marcas da alavanca: `I` / `O`.
- Marcacao `ON` acima da janela. Numeracao de bornes: `1` / `2`.

## Assets

| Arquivo | Tamanho |
| --- | --- |
| `breaker_1p.glb` | 223.104 bytes |
| `breaker_1p.blend` | 849.408 bytes |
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
