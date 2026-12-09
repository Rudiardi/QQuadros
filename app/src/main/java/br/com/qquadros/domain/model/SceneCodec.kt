package br.com.qquadros.domain.model

import kotlinx.serialization.json.Json

val sceneJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    prettyPrint = false
    isLenient = true
}

object SceneCodec {
    fun encode(scene: BoardScene): String = sceneJson.encodeToString(BoardScene.serializer(), scene)

    /**
     * Decodifica a cena; retorna null quando o JSON está corrompido ou incompatível.
     * Preferir este método: mascarar falha de leitura com uma cena vazia permite que
     * o auto-save sobrescreva um projeto válido com conteúdo vazio (perda de dados).
     */
    fun decodeOrNull(raw: String): BoardScene? = runCatching {
        if (raw.isBlank()) BoardScene() else sceneJson.decodeFromString(BoardScene.serializer(), raw)
    }.getOrNull()

    /** Legado: cena vazia como fallback. Manter apenas em chamadas onde a origem é confiável. */
    fun decode(raw: String): BoardScene = decodeOrNull(raw) ?: BoardScene()
}
