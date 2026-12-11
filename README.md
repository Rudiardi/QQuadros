# QQuadros

Editor Android offline-first open-source para desenho e documentação de quadros de distribuição elétrica. Projeto independente, desenvolvido do zero sob licença MIT.

## Arquitetura

- **Single-activity + Navigation Compose**: `MainActivity` hospeda `QQuadrosNavGraph` com rotas para todas as telas.
- **DI manual**: `QQuadrosApp` (Application) expõe `database`, `repository` e `preferences` via companion object.
- **Persistência Room**: entidades `Project`, `Specification`, `Legend`, `Template`, `CustomDeviceTemplate`, `ProjectNote`, `ProjectPhoto` com DAOs. Migração destrutiva automática removida; alterações futuras de esquema exigem migrações explícitas.
- **Serialização**: `kotlinx.serialization` para a cena (`BoardScene` → JSON na coluna `sceneJson`).
- **Preferences**: `DataStore` para configurações (idioma, tema do canvas, snap, auto-save, cor/seção de fio padrão).
- **Canvas**: `BoardCanvasView` (View customizada).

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
├── ui/designer/                # BoardDesignerViewModel + BoardDesignerScreen + DesignerComponents + FloatingControls
├── ui/specifications/          # SpecificationsViewModel + List + Editor + IconPicker
├── ui/legend/                  # LegendsViewModel + List + Editor
├── ui/customdevice/            # AddCustomDeviceViewModel + Screen + ContactPointsEditorView + PhotoEditorView + ContactLoupeView + List
├── ui/scanner/                 # QRScannerScreen (CameraX + ZXing)
├── ui/settings/                # SettingsScreen (DataStore)
├── ui/templates/               # TemplatesViewModel + Screen (3 builtins seed)
├── ui/photo/                   # FullScreenPhotoScreen (Coil)
└── util/                       # ExportUtils (bitmap PNG, JSON, QR code)
```

## Matriz de recursos (estado conhecido no código)

### Editor imersivo (canvas em tela cheia)
- Canvas ocupa a tela inteira, sem TopAppBar.
- **Botões flutuantes circulares** (CircleIconButton): voltar + dot de auto-save + undo/redo no topo-esquerdo; menu de ações no topo-direito.
- **Painel de seleção contextual** (SelectionPanel) que aparece no topo ao selecionar: editar, duplicar, girar, bloquear, excluir, desselecionar.
- **Painel de multiseleção** (MultiSelectPanel) com contagem real + bloquear tudo + excluir.
- **Barra de fiação flutuante** (WireControlsBar) com seletor de cor e seção (mm²).
- **FABs**: fiação + adicionar componente na parte inferior-direita.
- **Dot de auto-save**: verde (salvo) / laranja (salvando).

### Canvas
- Grade modular DIN (1 módulo = 17,5 mm), snap-to-grid e snap-to-rail.
- Zoom por pinça (0.25x–5x) com foco sob os dedos e acompanhamento do deslocamento, undo/redo (80 níveis), multiseleção por marquee, rotação 90°, duplicar.
- Temas: light/dark/blueprint/custom, contatos visíveis, preview de fio ao vivo.

### Catálogo (55+ dispositivos)
- Disjuntores 1P–4P, 1P+N; **seccionadores reversíveis** 1P/3P/4P.
- DR 2P/4P, RCBO 1P+N/2P/4P, AFDD.
- DPS 1P–4P, 1P+N.
- Contatores 2NO/3NO/4NO/3NO+1NC; **relés de impulso** 1NO/2NO/1NO+1NC.
- Relé de tensão mono/tri, relé falta de fase, **guardmotor** (relé motor) mono/tri, medidores kWh mono/tri, temporizador.
- **Indicadores coloridos**: azul/vermelho/verde/branco/amarelo, 2 lâmpadas VD/VM, 3 lâmpadas, 3 fases, voltímetro, amperímetro.
- Trilhos DIN, barramentos pente 1P–4P/parafuso/autoclampante, bloco de distribuição, terminais.
- Marcações de circuito, rótulos de texto (4 estilos).

### Propriedades por categoria
- Curva de disparo (A/B/C/D/K/Z), tipo RCD (AC/A/F/B) + sensibilidade mA.
- Classe DPS + Up/In/Imax, sistema de tensão mono/tri.
- Contagem de indicadores/módulos, estilo de rótulo (sólido/grade/listras/tracejado), tamanho de texto, cor.

### Circuitos e dimensionamento preliminar
- Elemento **Carga** no canvas (iluminação, tomadas, chuveiro, ar-condicionado, motor e outros), com potência, comprimento de cabo, fator de demanda, cos φ e fase. Cargas e fonte usam pictogramas vetoriais com compensação de escala, círculos circulares e tipografia horizontal.
- Alimentação do quadro configurável (monofásica/trifásica e tensão nominal), persistida no JSON da cena.
- Rastreamento BFS por fios a partir das saídas dos dispositivos das categorias BREAKERS/RESIDUAL; cargas sem caminho protegido são destacadas.
- Botão Play com corrente de projeto, bitola por ampacidade, bitola por queda de tensão, seção final e disjuntor sugerido.
- Equilíbrio de potência por fase, comparação Ampacidade/Queda/Ambos e aplicação agrupada com Undo.
- **Limitação técnica:** ampacidades são aproximações de referência PVC/B1/30 °C, sem fatores de correção de agrupamento, temperatura, número de condutores carregados ou condições reais. Não é um verificador completo de conformidade NBR 5410; conferir tabelas e critérios aplicáveis ao projeto real.

### Especificações/BOM
- Lista e editor de especificações, sugestão derivada do quadro, seletor de ícones com abas Componentes e Cargas/Objetos.
- Abas de circuitos calculados e BOM agregado a partir dos dispositivos, cargas e metragem geométrica estimada dos condutores.

### Legendas
- Lista, editor (título/símbolo/descrição/ícone).

### Dispositivos personalizados
- **Stepper wizard de 4 passos** (Info → Foto → Contatos → Revisão) com indicador de progresso.
- PhotoEditorView (rotação por toque) + ContactLoupeView (zoom).
- Pontos de contato IN/OUT editáveis por toque.

### Templates
- 3 builtins (residencial mono, residencial tri, comercial básico).
- Criar template vazio (FAB) e **salvar projeto como template**.

### Notas e Fotos
- NotesSheet (CRUD com 6 cores) + PhotosSheet (galeria grid + GetContent) integrados ao designer.

### QR Scanner
- CameraX + ZXing MultiFormatReader; importação automática da cena ao escanear.

### Exportação
- Bitmap PNG (CanvasSnapshots), JSON da cena, **QR code do projeto** (dialog), compartilhamento via FileProvider.

### Configurações
- Idioma (pt-BR/en/es), tema do canvas, snap grid/rail, auto-save, háptico, cor/seção de fio padrão.

### Outros
- i18n: strings.xml pt-BR/en/es (cobertura parcial).
- Ícone adaptativo vetorial.
- Bloquear/desbloquear projeto + **bloquear/desbloquear todos os elementos**.

## Limitações conhecidas

- A interface de biblioteca ainda usa janela modal; gaveta inferior persistente e expansível pendente.
- Fiação guiada em etapas e rotas manuais com múltiplos waypoints ainda pendentes; o waypoint único existente é validado e os dois trechos são roteados por A*.
- Rotas automáticas usam cache por versão da cena em coordenadas de cena; zoom/pan não recalculam A*. O A* prioriza canais horizontais, linhas-guia quantizadas, afastamento de carcaças, evita S-bends próximos e tenta uma busca relaxada quando o desvio excede 1,4× a distância Manhattan. A suavização remove zigue-zagues curtos quando existe corredor livre. Slots rígidos por seção e agrupamento semântico por função ainda exigem validação/refinamento.
- PDF e CSV de circuitos/BOM implementados; PDF contém imagem do canvas e tabelas paginadas. A criação da View para captura do canvas ocorre na Main thread; geração do arquivo e renderização da prévia podem ocorrer em background. A metragem de cabos é uma estimativa geométrica e não inclui folgas, subidas/descidas, eletrodutos ou perdas.
- Inspetor contextual não modal e migrações Room versionadas ainda pendentes.
- Testes JVM cobrem penalidade anti-zigue-zague, limite de desvio Manhattan e compensação geométrica de pictogramas; ainda não há validação automatizada abrangente nem teste visual em dispositivos físicos.

## Proteções de dados (0.1.16)

- JSON corrompido não é mais mascarado como cena vazia: o auto-save bloqueia
  sobrescrever o projeto quando a cena original não pôde ser decodificada e o
  canvas segue vazio (`SceneCodec.decodeOrNull` + guarda no `BoardDesignerViewModel`).
- Exportação JSON usa `MediaStore.Downloads` na API 29+ (scoped storage); na API 28
  usa o caminho legado. O arquivo sempre fica disponível no cache para compartilhamento.
- Exclusão de projeto atômica via `RoomDatabase.withTransaction` (sem órfãos em falha parcial).
- Geração de QR usa `setPixels` em bloco e retorna null quando a cena não cabe
  em um QR único (antes podia derrubar o app com `WriterException`).
- Assinatura de release configurável por secrets (`QQ_SIGNING_*`); sem secrets,
  mantém assinatura debug para não quebrar o pipeline.

## Construção

Requer JDK 17, Gradle 8.13 e Android SDK Platform 36:

```bash
gradle --no-daemon testDebugUnitTest
gradle --no-daemon assembleRelease
```

O teste JVM deve passar antes da compilação Release. O APK fica em `app/build/outputs/apk/release/`. O GitHub Actions publica o APK como artefato e atualiza as Releases numeradas e `latest` a partir da branch principal.

## Princípios

Kotlin nativo, Jetpack Compose, View customizada para o canvas, operação local sem conta ou anúncios. Licença MIT.

Projeto independente; não contém código ou recursos proprietários do Electrical Panel Designer.


## Otimizações de desempenho do editor

- Durante o arraste, somente os cabos ligados aos elementos movimentados são marcados para recálculo; os demais caminhos permanecem no snapshot.
- O preview de novos cabos usa um traçado ortogonal simples. O roteamento A* completo continua sendo aplicado ao confirmar a ligação.
- O cálculo das rotas é executado em um worker serial e publica snapshots para o Canvas, sem bloquear o desenho.
- A grade de visibilidade reduz as faixas laterais em cenas densas; segmentos e cruzamentos existentes são pré-calculados para evitar alocações repetidas dentro da busca.
- A abertura de projetos e a serialização do autosave executam a decodificação/ codificação JSON fora da thread principal. O autosave mantém o debounce de 800 ms.
- O histórico mantém snapshots somente quando há alterações desde a captura anterior; a restauração do Undo/Redo decodifica em background.
