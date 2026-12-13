# Decisões de Engenharia — Etapa 1

## Auditoria (estado real inspecionado)

### Geometria — divergência crítica corrigida
- `BoardCanvasView.companion` usava `MODULE_PX = 40f`, `DEVICE_HEIGHT_PX = 184f` (corretos) e alturas específicas (`COMB_BUSBAR_HEIGHT_PX = 26f`, `NODE_BUSBAR_HEIGHT_PX = 38f`, `SOURCE_HEIGHT_PX = 184f`, `NON_DEVICE_HEIGHT_PX = 82f`, `GRID_STEP_PX = 10f`).
- `BoardElement.companion` exportava **stale** `MODULE_PX = 52f` / `HEIGHT_PX = 82f` (valores antigos do scaffold inicial).
- `ExportUtils` (página 2 do PDF) e `BomCalculator` consumiam `BoardElement.MODULE_PX/HEIGHT_PX` → **metragem de cabos da BOM errada por fator 52/40 = 1,3×** e **escala do esquema vetorial errada por 184/82 = 2,24×**.
- `BomCalculator.terminalPoint` e `ExportUtils.terminalXY` usavam margens de borne `8.0`/`74.0` (altura 82) — **posição dos bornes incorreta** para a altura real 184.
- `Board3DView` dividia por literal `40f` em vez de referenciar a fonte única.

### Versionamento de cena — ausente
- `BoardScene` não tinha `schemaVersion`; `SceneCodec.decodeOrNull` retornava null em qualquer falha sem distinguir corrupto de “mais novo que o app”.
- Risco: auto-save poderia sobrescrever uma cena criada por versão futura do app com cena vazia (perda de dados).

### Room — v1 sem migrações
- `@Database(version = 1, exportSchema = true)`; `ksp { arg("room.schemaLocation", ...) }` já configurado; `QQuadrosApp` builder sem `fallbackToDestructiveMigration` (bom) mas **sem migrações definidas** → upgrade de versão não tinha caminho.
- Lista de projetos carregava `sceneJson` completo e decodificava a cena só para contar elementos — pesado para a lista.

### Testes e CI
- Testes JVM existentes só cobriam cálculos elétricos (`domain/calc`). Sem cobertura de geometria, BOM ou migrações.
- CI (`android-release.yml`) já roda `testDebugUnitTest` + `assembleRelease` e publica APK — adequado.

## Decisões

1. **Fonte única de geometria** em `domain/geometry/BoardGeometry.kt` (puro, sem `android.*`): `MODULE_PX = 40f`, `DEVICE_HEIGHT_PX = 184f` e demais alturas fiéis ao canvas. `BoardElement.companion` agora **aliasa** `BoardGeometry` (corrige o stale 52/82). `BomCalculator`, `ExportUtils` (terminalXY + página 2), `Board3DView` e `BoardCanvasView` passam a consumir a fonte única.
2. **Unidades** em `domain/Units.kt`: `DIN_MODULE_MM = 17.5f` com conversões mm↔px↔módulos↔m. A ponte px↔mm é exclusivamente `MODULE_PX ↔ DIN_MODULE_MM`.
3. **WireGeometry** em `domain/geometry/WireGeometry.kt`: `estimateLengthPx` (Manhattan + folga de borne + dobra manual) com documentação explícita de que é **estimativa** para BOM (o roteador A* pode produzir caminhos mais longos por desvio de obstáculos).
4. **Versionamento de cena**: `BoardScene.schemaVersion`; `SceneMigrations` (puro) lê/migra; `SceneCodec.decodeResult` retorna `Ok`/`Corrupt`/`TooNew`. `ProjectRepository.saveScene` **bloqueia sobrescrita** quando a cena armazenada é `TooNew`.
5. **Room v2**: `MIGRATION_1_2` não-destrutiva cria `project_summaries` e semeia a partir de `projects` (elementCount = 0). `ProjectSummaryBackfill` roda **uma vez** (flag em SharedPreferences) fora da main thread para preencher contagens. `ProjectDao.observeSummaries()` expõe a lista leve **sem `sceneJson`**. Repositório sincroniza resumos em todas as escritas (create/rename/duplicate/delete/pin/lock/saveScene).
6. **Testes**: `GeometryParityTest`, `WireGeometryTest`, `BomCalculatorTest`, `SceneMigrationsTest`, `MigrationCoverageTest` (versão DB, MIGRATION_1_2, entidade de resumo via reflexão).

## Riscos residuais e próximos passos
- `BoardCanvasView` (82 KB) mantém seu `companion` com os valores corretos; `BoardGeometry` espelha esses valores e é a referência canônica para todos os consumidores derivados. Um refactor futuro pode substituir o `companion` do canvas por aliases diretos sem tocar o resto do arquivo.
- `MigrationCoverageTest` valida metadados da migração em JVM; a validação completa de execução da migração exige `androidTest` (instrumentação) com `MigrationTestHelper`.
- A estimativa de cabo da BOM é piso típico de trajeto livre; para orçamento fiscal, considerar persistir o comprimento real informado pelo usuário como prioritário.
