package br.com.qquadros.domain.model

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * Migrações de cena em camada pura (sem android.*). A versão do esquema é lida
 * do campo `schemaVersion` no JSON; cenas antigas sem o campo são tratadas como
 * versão 1. Cenas com versão maior que [CURRENT] são recusadas (TooNew) para que
 * o app não sobrescreva um projeto criado por uma versão mais nova.
 */
object SceneMigrations {
    const val CURRENT = 2

    /** Retorna a versão declarada no JSON, 1 se ausente, ou null se ilegível. */
    fun detectVersion(raw: String): Int? {
        if (raw.isBlank()) return null
        val obj = runCatching { sceneJson.parseToJsonElement(raw) as? JsonObject }.getOrNull() ?: return null
        if (obj == null) return null
        return obj["schemaVersion"]?.jsonPrimitive?.intOrNull ?: 1
    }

    /**
     * Migra o JSON para a versão atual. Retorna o JSON normalizado ou null quando
     * o conteúdo é mais novo que o suportado ou irrecuperavelmente corrompido.
     * v1 → v2 apenas adiciona `schemaVersion` (campos novos têm defaults).
     */
    fun migrate(raw: String): String? {
        if (raw.isBlank()) return null
        val obj = runCatching { sceneJson.parseToJsonElement(raw) as? JsonObject }.getOrNull() ?: return null
        if (obj == null) return null
        val version = obj["schemaVersion"]?.jsonPrimitive?.intOrNull ?: 1
        if (version > CURRENT) return null
        return runCatching {
            val scene = sceneJson.decodeFromString(BoardScene.serializer(), raw)
            scene.schemaVersion = CURRENT
            sceneJson.encodeToString(BoardScene.serializer(), scene)
        }.getOrNull()
    }
}
