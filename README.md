# QQuadros

Editor Android offline-first open-source para desenho e documentação de quadros de distribuição elétrica. Equivalente funcional ao Electrical Panel Designer, reimplementado do zero sob licença MIT.

## Matriz de status (honesta)

| Área | Status | Observação |
|---|---|---|
| **Projetos** | ✅ Estável | CRUD, busca, pin, lock, auto-save, lista leve (Room summary) |
| **Canvas 2D** | ✅ Estável | Roteamento A* assíncrono, multiseleção, snap, temas, alças, Smart Guides |
| **Catálogo** | ✅ Estável | 55+ DeviceKinds, vetores próprios (IEC/NBR), CONTROLS, LOAD, SOURCE |
| **Fiação** | ✅ Estável | WirePoint/via/manualRoute/stripe/tag/tagOffset, WireFlow (4 passos), WireTags |
| **Cálculo** | ✅ Estável | Ib, seção, Iz, queda, disjuntor, Iz′, Ib≤In≤Iz′, curto-circuito, equilíbrio |
| **BOM** | ✅ Estável | BomBuilder v2 (agrupamento detalhado), bom_overrides (Room), CSV UTF-8 BOM |
| **Verificação** | ✅ Estável | AssemblyVerifier (11 regras), ignoredRules, severidade ERROR/WARNING/INFO |
| **Exportação** | ✅ Estável | PNG, JSON, CSV, PDF (3 págs), DXF R12, SVG, WireTagsCsv |
| **Compartilhamento** | ✅ Estável | .qquadros, QR em partes (QQ1\|...), CatalogPackage (licença+fonte) |
| **3D** | ✅ Funcional | Board3DView isométrico, toque para girar, pinça zoom |
| **Documentação** | ✅ Estável | LoadSchedule, CircuitNumbering, CalcMemorial, AssemblyVerifier |
| **Assistência** | ✅ Funcional | BoardAnalysis, BudgetEstimator (sem inventar preços), ReviewHistory |
| **i18n** | ✅ Estável | strings.xml pt-BR/en/es |
| **Room** | ✅ Estável | v3, MIGRATION_1_2 + MIGRATION_2_3, schema export, fallback não-destrutivo |
| **CI/CD** | ✅ Estável | GitHub Actions: test + assemble + artifact + Release |
| **Templates** | ✅ Estável | 3 builtins + criar do projeto |
| **Custom devices** | ✅ Estável | Stepper wizard, ContactPointsEditor, PhotoEditorView, ContactLoupeView |
| **Notas/Fotos** | ✅ Estável | CRUD persistido, galeria grid |
| **Tabelas externas** | ✅ Estável | TableRepository JSON, usesUnvalidatedTables, assets/nbr5410/ |
| **Gabinete 3D** | 🔄 Parcial | EnclosureSettings definido, porta/canaletas pendentes de wiring |
| **IA opcional** | 🔄 Interface | Interface desacoplada definida, sem provedor ativo |
| **Lint/baseline** | 🔄 Pendente | Configuração a ser adicionada ao CI |

## Construção

```bash
gradle --no-daemon assembleRelease
```

Requer JDK 17, Gradle 8.13, Android SDK Platform 36.

## Documentação

- [Arquitetura](docs/ARQUITETURA.md)
- [Assinatura e Release](docs/ASSINATURA.md)
- [Decisões de Engenharia](docs/DECISOES.md)
