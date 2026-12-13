package br.com.qquadros.domain.model

import br.com.qquadros.domain.geometry.RailLayout
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * Migrações de cena em camada pura (sem android.*). A versão do esquema é lida
 * do campo `schemaVersion` no JSON; cenas antigas sem o campo são tratadas como
 * versão 1. Cenas com versão maior que [CURRENT] são recusadas (TooNew).
 *
 * v1 → v2: adiciona schemaVersion.
 * v2 → v3: adiciona lengthMm/iconName/bandColor/linkedElementId; trilhos antigos
 *          sem lengthMm recebem comprimento derivado de moduleCount (preserva largura).
 */
object SceneMigrations {
    const val CURRENT = 3

    fun detectVersion(raw: String): Int? {
        if (raw.isBlank()) return null
        val parsed = runCatching { sceneJson.parseToJsonElement(raw) }.getOrNull() ?: return null
        if (parsed !is JsonObject) return null
        return parsed["schemaVersion"]?.jsonPrimitive?.intOrNull ?: 1
    }

    fun migrate(raw: String): String? {
        if (raw.isBlank()) return null
        val parsed = runCatching { sceneJson.parseToJsonElement(raw) }.getOrNull() ?: return null
        if (parsed !is JsonObject) return null
        val version = parsed["schemaVersion"]?.jsonPrimitive?.intOrNull ?: 1
        if (version > CURRENT) return null
        return runCatching {
            val scene = sceneJson.decodeFromString(BoardScene.serializer(), raw)
            // v2 → v3: trilhos antigos sem lengthMm explícito derivam de moduleCount.
            if (version < 3) {
                scene.elements.filter { it.type == br.com.qquadros.domain.model.ElementType.RAIL }.forEach { rail ->
                    rail.lengthMm = RailLayout.modulesToMm(rail.moduleCount)
                }
            }
            scene.schemaVersion = CURRENT
            sceneJson.encodeToString(BoardScene.serializer(), scene)
        }.getOrNull()
    }
}
