# Assinatura e Release

## Assinatura de Release

A assinatura do APK de release é configurada via variáveis de ambiente no CI:

| Variável | Descrição |
|---|---|
| `QQ_SIGNING_KEYSTORE_PATH` | Caminho do keystore (.jks/.keystore) |
| `QQ_SIGNING_STORE_PASSWORD` | Senha do keystore |
| `QQ_SIGNING_KEY_ALIAS` | Alias da chave |
| `QQ_SIGNING_KEY_PASSWORD` | Senha da chave |

Sem essas variáveis, o build cai no `signingConfigs.debug` (não quebra o CI local).

### Configuração local

```bash
export QQ_SIGNING_KEYSTORE_PATH=/path/to/keystore.jks
export QQ_SIGNING_STORE_PASSWORD=...
export QQ_SIGNING_KEY_ALIAS=...
export QQ_SIGNING_KEY_PASSWORD=...
gradle assembleRelease
```

### Gerar keystore

```bash
keytool -genkeypair -v \
  -keystore qquadros.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias qquadros
```

## versionCode / versionName

Definidos em `app/build.gradle.kts`:
```kotlin
versionCode = 29
versionName = "0.1.39"
```

O CI extrai `versionName` para nomear a Release. Não incrementar `versionCode` automaticamente.

## GitHub Actions

Workflow: `.github/workflows/android-release.yml`
- Trigger: push em `main` ou tag `v*`.
- Passos: checkout → Java 17 → Gradle 8.13 → testDebugUnitTest → assembleRelease → upload artifact → Release.
- Concurrency: cancela builds anteriores no mesmo branch.
- Permissões: `contents: write` (para criar Release).
