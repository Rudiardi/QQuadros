# breaker_1p — Disjuntor Miniatura 1P (v2)

Disjuntor miniatura unipolar conforme DIN 43880 / IEC 60898-1. Geometria original
(bmesh no Blender 4.2), sem simplificacoes ou modelos genericos. **v2 = reconstrucao
completa do zero** apos rejeicao da v1: corpo com perfil lateral em escada (bornes
recuados + face central saliente + rampas 45 graus) e bevel forte que arredonda
todas as arestas, eliminando o aspecto de caixa retangular.

## Dimensoes

| Medida | Valor |
| --- | --- |
| Largura do corpo | 17,6 mm (modulo DIN 17,5 mm nominal) |
| Profundidade do corpo | 72,9 mm (y -36,5 a +36,4) |
| Altura do corpo | 80,2 mm (z -3,0 a +77,2 do topo do trilho) |
| Envelope total (GLB) | 17,6 x 73,5 x 92,7 mm (inclui clip DIN, que desce 15,5 mm atras do trilho) |
| Triangulos (GLB) | 872 (6% do limite Android de 15.000) |
| GLB | 225.600 bytes |
| Materiais | 6 |

## Perfil lateral (formato real)

O corpo e a EXTRUSAO do perfil lateral real (plano Y-Z), como nos MCB reais —
nao e uma caixa retangular:

- Face do borne superior recuada 9,6 mm (y = 26,8) entre z 69,8 e 77,2;
- Rampa de transicao superior a 45 graus (z 62,6 a 69,8);
- Face central saliente (y = 36,4) entre z 14,6 e 62,6 (alavanca, ON/OFF, etiqueta);
- Rampa de transicao inferior a 45 graus (z 7,4 a 14,6);
- Face do borne inferior recuada 6,6 mm (y = 29,8) entre z -3,0 e 7,4;
- Todas as arestas arredondadas por bevel 1,2 mm / 3 segmentos (cantos frontais,
  rampas e rebaixos ficam suaves, como no produto injetado real).

## Layout frontal (posicoes reais)

- Bolsao de borne superior: abertura 11,8 x 5,0 mm (z 71,0..76,0) na face recuada,
  com piso, tunel de cabo escuro visivel, grampo de latao e parafuso fenda cruzada
  em aco zincado (z 74,0);
- Texto `ON` acima da janela: z 57,2..60,0;
- Janela da alavanca: 13,8 x 18,0 mm, z 36,8..54,8, rebaixo 3,0 mm
  (alavanca pivotada -18 graus, vincos de aderencia em geometria 3D);
- Texto `OFF` abaixo da janela: z 33,8..36,6;
- Placa de caracteristicas (C16 / 230/400V / 50Hz / 6000 / IEC 60898-1 / 1P IP20):
  13,4 x 15,0 mm, centro z 21,0;
- Bolsao de borne inferior: abertura z -1,0..4,4 na face recuada (parafuso z 1,7);
- Marcas de terminal nas faces superior/inferior;
- Furos laterais de acessorio (2,5 mm, z 55,0).

## Geometria

- Corpo branco = prisma do perfil lateral escada + 4 booleans EXACT (2 bolsões de
  borne, janela da alavanca, ranhura do trilho) + bevel 1,2 mm.
- Alavanca cinza-escuro com vincos de aderencia em geometria 3D, pivotada em
  origem propria (serigrafia I/O acompanha a rotacao).
- Bornes: piso com abertura do tunel de cabo (visivel ao fundo, escuro),
  grampo de latao na base e parafuso fenda cruzada rebaixado em aco zincado.
- Clip DIN conectado ao corpo por pescoco moldado (barra + bico + nervuras).

## Materiais (6)

| Material | Uso |
| --- | --- |
| plastico_corpo_branco | corpo, clip DIN |
| plastico_alavanca_cinza_escuro | alavanca e vincos |
| plastico_interno_preto | fundos, tuneis de cabo, ranhuras |
| latao_borne | grampos dos bornes |
| aco_zincado | parafusos |
| serigrafia_baked | decalques (placa, ON/OFF, I/O, marcas) |

## Serigrafia

Atlas 2048x2048 RGBA (56 px/mm), decalques alpha-blend. Gerado por
`tools/breaker_1p_texture.py` (fonte DejaVu Sans).

## Parametrizacao (DIN 43880)

O build usa `PROF` (perfil lateral) e posicoes relativas; o mesmo script
parametrizado em `MODULES` dara origem aos modelos 2P (35 mm), 3P (52,5 mm) e
4P (70 mm).

## Arquivos

- `breaker_1p.glb` — produto final (Android/glTF)
- `breaker_1p.blend` — cena Blender (texturas empacotadas)
- `breaker_1p_atlas.png` — atlas de serigrafia
- `preview_hero/front/rear/lever/pocket.png` — vistas de aprovacao
- `tools/breaker_1p_build.py` — **fonte da verdade** (reproduz .blend e .glb)
