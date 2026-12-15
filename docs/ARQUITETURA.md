# Arquitetura do QQuadros

## Visão geral

O QQuadros é um editor Android offline-first para desenho e documentação de quadros de distribuição elétrica. Arquitetura single-activity + Navigation Compose, com DI manual via `QQuadrosApp` (Application).

## Camadas

```
┌─────────────────────────────────────────────────┐
│  UI (Jetpack Compose + View customizada)         │
│  ui/canvas, ui/designer, ui/projects, ui/specs   │
├─────────────────────────────────────────────────┤
│  Domain (puro Kotlin, sem android.*)             │
│  domain/model, domain/geometry, domain/calc,     │
│  domain/bom, domain/verify, domain/docs,         │
│  domain/export, domain/share, domain/assist,     │
│  domain/wiring, domain/tables                   │
├─────────────────────────────────────────────────┤
│  Data (Room + DataStore + Repository)            │
│  data/local (entities/DAOs/DB), data/repo,       │
│  data/prefs                                       │
└─────────────────────────────────────────────────┘
```

## Modelo de dados

- `BoardScene` (serializada via kotlinx.serialization) contém `List<BoardElement>` e `List<BoardWire>`.
- `BoardElement` é polimórfico por `ElementType` (DEVICE, RAIL, LOAD, SOURCE, MARKING, etc.).
- `BoardWire` suporta rotas manuais (`via`, `manualRoute`), anilhas (`tag`, `tagEnabled`) e listras (`stripe`).
- `SceneCodec` + `SceneMigrations` (v1→v4) gerenciam versionamento e compatibilidade.
- Room v3: Project, Specification, Legend, Template, CustomDevice, Note, Photo, BomOverride, ProjectSummary.

## Geometria

Fonte única: `BoardGeometry` (MODULE_PX=40, DEVICE_HEIGHT_PX=184). Sem `android.*`.
- `Units`: mm↔px↔módulos (DIN_MODULE_MM=17.5).
- `WireGeometry`: estimativa de comprimento (Manhattan + leads).
- `RailLayout`: snap e detecção de sobreposição.
- `Polyline`: length, pointAt, segmentHitsBox, simplify.

## Canvas

- `BoardCanvasView` (View customizada): roteamento A* assíncrono, multiseleção marquee, snap-to-rail, temas.
- `DeviceVectorRenderer`: desenhos vetoriais por categoria (disjuntores, DR, DPS, contatores, etc.).
- `Board3DView`: projeção isométrica em Canvas puro.
- `WireRouter`: A* com grade de visibilidade não-uniforme e penalização de bends.

## Cálculo elétrico

- `ElectricalCalculator`: pré-dimensionamento (Ib, seção, queda, disjuntor sugerido).
- `CircuitCalculationEngineExt`: Iz′ com fatores, Ib≤In≤Iz′, curto-circuito.
- `AssemblyVerifier`: 11 regras de montagem.
- `TableRepository`: tabelas JSON com metadata (fonte, validated).

## Exportação

- `ExportUtils`: PNG, JSON, CSV (BOM), PDF (3 páginas: imagem + esquemático + circuitos/BOM).
- `DxfExport`: DXF ASCII R12 em mm.
- `SvgExport`: SVG vetorial em mm.
- `WireTagsCsv`: CSV de anilhas.
- `SceneShare`: pacote .qquadros + QR em partes.
- `CatalogPackage`: importação de catálogos com licença+fonte.

## Persistência

- Room v3 com MIGRATION_1_2 (project_summaries) e MIGRATION_2_3 (bom_overrides).
- DataStore para preferências (idioma, tema, snap, auto-save).
- Auto-save com debounce 800ms fora da main thread.
- Guard anti-sobrescrita: cenas TooNew não são sobrescritas.

## CI/CD

GitHub Actions: `testDebugUnitTest` → `assembleRelease` → upload artifact → GitHub Release.
Assinatura release via env vars (QQ_SIGNING_KEYSTORE_PATH, etc.).
