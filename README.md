# QQuadros

Editor Android offline-first para desenho e documentação de quadros de distribuição elétrica.

## Recursos em desenvolvimento ativo
- Projetos locais com criação, abertura, duplicação, renomeação, exclusão e salvamento automático.
- Canvas com grade modular DIN (1 módulo = 17,5 mm), inserção, seleção, movimentação com encaixe, zoom por pinça e histórico desfazer/refazer.
- Catálogo vetorial de disjuntores, DR/RCBO/AFDD, DPS, contatores, relés, medidores, indicadores, trilhos, barramentos e terminais.
- Edição básica de fiação entre componentes, legenda derivada do quadro e sugestão inicial de materiais.
- Exportação, templates, fotos, dispositivos personalizados, QR/backup e persistência estruturada são entregas seguintes.

## Construção
Requer JDK 17, Gradle 8.13 e Android SDK Platform 36:
```bash
gradle --no-daemon assembleRelease
```
O APK fica em `app/build/outputs/apk/release/`. O GitHub Actions publica o APK como artefato em cada build da branch principal e cria uma Release ao receber uma tag `v*`.

## Princípios
Kotlin nativo, Jetpack Compose, View customizada para o canvas, operação local sem conta ou anúncios. Licença MIT.

Projeto independente; não contém código ou recursos proprietários do Electrical Panel Designer.
