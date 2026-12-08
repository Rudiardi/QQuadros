# QQuadros

Editor Android offline-first open-source para desenho e documentação de quadros de distribuição elétrica. Equivalente funcional (paridade 1:1 de features) ao Electrical Panel Designer, reimplementado do zero sob licença MIT.

## Arquitetura

- **Single-activity + Navigation Compose**: `MainActivity` hospeda `QQuadrosNavGraph` com rotas para todas as telas.
- **DI manual**: `QQuadrosApp` (Application) expõe `database`, `repository` e `preferences` via companion object.
- **Persistência Room**: entidades `Project`, `Specification`, `Legend`, `Template`, `CustomDeviceTemplate`, `ProjectNote`, `ProjectPhoto` com DAOs e `fallbackToDestructiveMigration`.
- **Serialização**: `kotlinx.serialization` para a cena (`BoardScene` → JSON na coluna `sceneJson`).
- **Preferences**: `DataStore` para configurações (idioma, tema do canvas, snap, auto-save, cor/seção de fio padrão).
- **Canvas**: `BoardCanvasView` (View customizada) com `ContactOverlayView` e `WirePreviewView` integrados.

## Estrutura de pacotes

```
br.com.qquadros
├── QQuadrosApp.kt              # Application + DI container
├── MainActivity.kt             # Host do NavHost + tema
├── domain/model/               # BoardElement, BoardWire, BoardScene, Project,
│                                # Specification, Legend, Template, ProjectNote,
│                                # ProjectPhoto, CustomDeviceTemplate, ContactPoint,
│                                # DeviceKind, Enums, SceneCodec
├── data/local/                 # Room: Entities, Daos, QQuadrosDatabase, EntityMapper
├── data/repo/                  # ProjectRepository
├── data/prefs/                 # AppPreferences (DataStore)
├── ui/canvas/                  # BoardCanvasView, ContactOverlayView, WirePreviewView, CanvasSnapshots
├── ui/nav/                     # Routes, QQuadrosNavGraph
├── ui/theme/                   # QQuadrosTheme (Material3 light/dark)
├── ui/common/                  # Components reutilizáveis (QQuadrosTopBar, dialogs)
├── ui/projects/                # ProjectsViewModel + ProjectsScreen
├── ui/designer/                # BoardDesignerViewModel + BoardDesignerScreen + DesignerComponents
├── ui/specifications/          # SpecificationsViewModel + List + Editor + IconPicker
├── ui/legend/                  # LegendsViewModel + List + Editor
├── ui/customdevice/            # AddCustomDeviceViewModel + Screen + ContactPointsEditorView + List
├── ui/scanner/                 # QRScannerScreen (CameraX + ZXing)
├── ui/settings/                # SettingsScreen (DataStore)
├── ui/templates/               # TemplatesViewModel + Screen (3 builtins seed)
├── ui/photo/                   # FullScreenPhotoScreen (Coil)
└── util/                       # ExportUtils (bitmap PNG, JSON, QR code)
```

## Recursos implementados (paridade 1:1)

- **Projetos**: CRUD completo, busca, fixar (pin), duplicar, bloquear/desbloquear, auto-save (800ms debounce).
- **Canvas**: grade modular DIN (1 módulo = 17,5 mm), inserção/seleção/movimentação com snap-to-grid e snap-to-rail, zoom por pinça (0.25x–5x), undo/redo (80 níveis), multiseleção por marquee, rotação 90°, duplicar, temas (light/dark/blueprint/custom), contatos visíveis, preview de fio ao vivo.
- **Catálogo**: 40+ tipos de dispositivos (disjuntores 1P–4P, DR 2P/4P, RCBO, AFDD, DPS 1P–4P, contatores, relés de tensão/fase, medidores kWh mono/tri, temporizador, indicadores, voltímetro/amperímetro, trilhos DIN, barramentos pente/parafuso/autoclampante, bloco de distribuição, terminais, marcações, rótulos de texto).
- **Propriedades por categoria**: curva de disparo (A/B/C/D/K/Z), tipo RCD (AC/A/F/B) + sensibilidade mA, classe DPS + Up/In/Imax, sistema de tensão mono/tri, contagem de indicadores, estilo de rótulo (sólido/grade/listras/tracejado), tamanho de texto, cor.
- **Especificações/BOM**: lista, editor completo (nome/código/fabricante/modelo/quantidade/unidade/referência/observações/categoria/ícone), sugestão derivada do quadro.
- **Legendas**: lista, editor (título/símbolo/descrição/ícone).
- **Dispositivos personalizados**: editor com foto, módulos, corrente, pontos de contato (IN/OUT) editáveis por toque.
- **Templates**: 3 builtins (residencial mono, residencial tri, comercial básico) + criação/exclusão de customizados.
- **QR Scanner**: CameraX + ZXing MultiFormatReader para backup/compartilhamento.
- **Exportação**: bitmap PNG (via `CanvasSnapshots`), JSON da cena, geração de QR code.
- **Configurações**: idioma (pt-BR/en/es), tema do canvas, snap grid/rail, auto-save, háptico, cor/seção de fio padrão.
- **i18n**: strings.xml em pt-BR (default), en, es.
- **Ícone adaptativo**: foreground/background vetorial.

## Recursos do app original intencionalmente ausentes (opensource)

- Google Play Billing / in-app purchases
- Play Licensing (PairIP)
- Firebase
- Dynalinks SDK
- Anúncios

## Construção

Requer JDK 17, Gradle 8.13 e Android SDK Platform 36:

```bash
gradle --no-daemon assembleRelease
```

O APK fica em `app/build/outputs/apk/release/`. O GitHub Actions publica o APK como artefato em cada build da branch principal e cria uma Release ao receber uma tag `v*`.

## Pendências conhecidas (ver Issues)

- Wire `onContactsChanged` + `PhotoEditorView` (crop de foto do dispositivo customizado) — stub atual.
- `NotesSheetContent` e `ProjectPhoto` list/exclusão — wiring pendente com o repository.
- Exportação de imagem/JSON — botões presentes, chamadas `ExportUtils` pendentes de ligar ao `BoardDesignerViewModel`.
- `deriveFromScene` usa `runBlocking` — migrar para suspending.
- KSP version `2.2.20-2.0.2` — confirmar compatibilidade exata com Kotlin 2.2.20.

## Princípios

Kotlin nativo, Jetpack Compose, View customizada para o canvas, operação local sem conta ou anúncios. Licença MIT.

Projeto independente; não contém código ou recursos proprietários do Electrical Panel Designer.
