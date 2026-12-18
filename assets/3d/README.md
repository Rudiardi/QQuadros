# QDC Master 3D — Biblioteca de Modelos

Biblioteca de modelos 3D **originais** para o aplicativo QDC Master (visualizacao de
quadros de distribuicao). Toda a geometria e construida do zero no Blender (bmesh),
inspirada apenas nas proporcoes funcionais dos dispositivos comerciais — nenhum
modelo simplificado, importado ou copiado de terceiros.

## Padroes de projeto

| Item | Valor |
| --- | --- |
| Unidade | metros (glTF) / mm (documentacao) |
| Modulo DIN | 17,5 mm por modulo (DIN 43880) |
| Largura | 2P = 35 mm · 3P = 52,5 mm · 4P = 70 mm |
| Recorte frontal | 45 mm |
| Limite de triangulos | 15.000 por modelo (renderizacao Android) |
| Atlas de serigrafia | 2048x2048 RGBA, 56 px/mm, decal alpha-blend |
| Origem | topo do trilho DIN, plano traseiro; +X largura, +Y profundidade, +Z altura |

## Estrutura

```
assets/3d/
  README.md            <- este arquivo
  library.json         <- indice maquina-legivel dos modelos
  breakers/
    breaker_1p/        <- disjuntor monopolar (1P)
      breaker_1p.md    <- especificacao do modelo
      breaker_1p.glb   <- runtime (glTF binario)
      breaker_1p.blend <- fonte Blender
      breaker_1p_atlas.png <- serigrafia (2048x2048)
      previews/        <- renders de aprovacao
      tools/           <- scripts parametricos de build/render
  tools/
    decode_b64.py      <- decodifica ativos .b64
```

## Ativos binarios (.b64)

Para garantir transferencia byte-exata pelo GitHub API, os binarios (.glb, .blend,
.png, .jpg) sao armazenados como texto base64 com sufixo `.b64`. Para restaura-los:

```bash
python3 tools/decode_b64.py breakers/breaker_1p/breaker_1p.glb.b64
# -> breakers/breaker_1p/breaker_1p.glb
```

## Pipeline de build

Cada modelo e gerado por scripts Blender headless (`--background --python`):

1. `tools/<modelo>_texture.py` — gera o atlas de serigrafia (PIL, DejaVu Sans).
2. `tools/<modelo>_build.py` — geometria bmesh, booleans aplicados, export GLB + BLEND.
3. `tools/<modelo>_render.py` — previews Cycles CPU (40 samples, Standard view transform).

## Status

| Modelo | Modulo | Triangulos | Status |
| --- | --- | --- | --- |
| breaker_1p | 17,5 mm (1P) | 2.024 | aguardando aprovacao |
| breaker_2p | 35 mm (2P) | — | planejado |
| breaker_3p | 52,5 mm (3P) | — | planejado |
| breaker_4p | 70 mm (4P) | — | planejado |
| dr_idr | — | — | planejado |
| dps | — | — | planejado |
| contatores | — | — | planejado |
| rele | — | — | planejado |
| medidor | — | — | planejado |
| barramento | — | — | planejado |
| trilho din | — | — | planejado |
