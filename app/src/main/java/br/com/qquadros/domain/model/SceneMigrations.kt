package br.com.qquadros.domain.model

import br.com.qquadros.domain.geometry.RailLayout
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * Migrações de cena em camada pura (sem android.*).
 * v1 → v2: adiciona schemaVersion.
 * v2 → v3: lengthMm/iconName/bandColor/linkedElementId; trilhos derivam lengthMm.
 * v3 → v4: BoardWire ganha via/manualRoute/stripe/tag/tagEnabled/tagOffset (defaults).
 */
object SceneMigrations {
    const val CURRENT = 4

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
            if (version < 3) {
                scene.elements.filter { it.type == ElementType.RAIL }.forEach { rail ->
                    rail.lengthMm = RailLayout.modulesToMm(rail.moduleCount)
                }
            }
            // v3 → v4: novos campos de BoardWire têm defaults seguros; basta re-codificar.
            scene.schemaVersion = CURRENT
            sceneJson.encodeToString(BoardScene.serializer(), scene)
        }.getOrNull()
    }
}
