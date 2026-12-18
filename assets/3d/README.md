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
      tools/           <- scripts parametricos de build/render (fonte da verdade)
```

## Binarios gerados (nao versionados)

Os binarios (`.glb`, `.blend`, atlas PNG e previews) sao **saidas de build**:
reproduzidos byte a byte pelos scripts parametricos versionados em `tools/`.
Isso mantem o repositorio leve e auditavel (revisao por diff de codigo). Para
gerar localmente:

```bash
python3 tools/breaker_1p_texture.py                      # -> breaker_1p_atlas.png
blender --background --python tools/breaker_1p_build.py  # -> .glb + .blend
blender --background --python tools/breaker_1p_render.py -- hero  # previews
```

Se depois for desejavel versionar os binarios, use Git LFS (recomendado) ou
armazene-os como `.b64` com `tools/decode_b64.py`.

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
