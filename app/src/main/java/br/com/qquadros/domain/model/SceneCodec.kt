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
    fun decode(raw: String): BoardScene = runCatching {
        if (raw.isBlank()) BoardScene() else sceneJson.decodeFromString(BoardScene.serializer(), raw)
    }.getOrDefault(BoardScene())
}
