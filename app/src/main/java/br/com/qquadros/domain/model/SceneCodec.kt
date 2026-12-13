package br.com.qquadros.domain.model

import kotlinx.serialization.json.Json

val sceneJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    prettyPrint = false
    isLenient = true
}

/** Resultado de decodificação de cena; distingue falha de incompatibilidade. */
sealed interface DecodeResult {
    data class Ok(val scene: BoardScene) : DecodeResult
    data object Corrupt : DecodeResult
    data class TooNew(val foundVersion: Int) : DecodeResult
}

object SceneCodec {
    fun encode(scene: BoardScene): String = sceneJson.encodeToString(BoardScene.serializer(), scene)

    /**
     * Decodifica com classificação explícita do resultado. Preferir este método:
     * mascarar falha com cena vazia permite que o auto-save sobrescreva um
     * projeto válido ou mais novo com conteúdo vazio (perda de dados).
     */
    fun decodeResult(raw: String): DecodeResult {
        if (raw.isBlank()) return DecodeResult.Corrupt
        val version = SceneMigrations.detectVersion(raw) ?: return DecodeResult.Corrupt
        if (version > SceneMigrations.CURRENT) return DecodeResult.TooNew(version)
        val migrated = SceneMigrations.migrate(raw) ?: return DecodeResult.Corrupt
        val scene = runCatching {
            sceneJson.decodeFromString(BoardScene.serializer(), migrated)
        }.getOrNull() ?: return DecodeResult.Corrupt
        return DecodeResult.Ok(scene)
    }

    /** Decodifica migrando cenas antigas; null em corrupto/mais novo. */
    fun decodeOrNull(raw: String): BoardScene? = (decodeResult(raw) as? DecodeResult.Ok)?.scene

    /** Legado: cena vazia como fallback. Manter apenas em chamadas confiáveis. */
    fun decode(raw: String): BoardScene = decodeOrNull(raw) ?: BoardScene()
}
