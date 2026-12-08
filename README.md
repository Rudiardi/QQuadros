# QQuadros

Alternativa livre e offline-first para desenho e documentação de quadros de distribuição elétrica.

## Estado atual
Primeira base Android: editor visual com grade modular, catálogo inicial de componentes DIN, posicionamento por toque, movimentação com encaixe na grade e salvamento local do projeto.

## Construção
Requer JDK 17 e Android SDK Platform 36.

```bash
gradle assembleRelease
```

O APK é gerado em `app/build/outputs/apk/release/`. O workflow **Android Release** também publica o APK como artefato do GitHub Actions; ao publicar uma tag `v*`, cria uma GitHub Release com o APK.

## Próximas etapas
Canvas avançado, catálogo completo, fiação, legendas, lista de materiais, templates, fotos, QR/backup e exportação PDF/PNG.

## Princípios
- Kotlin nativo, Jetpack Compose e View customizada para o canvas.
- Sem anúncios, contas, telemetria ou dependência de rede.
- Licença MIT.

Projeto independente; não contém código ou recursos proprietários do Electrical Panel Designer.
