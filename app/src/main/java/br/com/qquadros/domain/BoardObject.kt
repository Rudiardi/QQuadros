package br.com.qquadros.domain

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class DeviceKind(val title: String, val modules: Int) {
    BREAKER_1P("Disjuntor 1P", 1), BREAKER_2P("Disjuntor 2P", 2),
    BREAKER_3P("Disjuntor 3P", 3), RCD_2P("DR 2P", 2), DPS_1P("DPS 1P", 1),
    CONTACTOR_2P("Contator 2P", 2), RAIL("Trilho DIN", 12), TERMINAL("Terminal", 2)
}

data class BoardObject(
    val id: String = UUID.randomUUID().toString(),
    val kind: DeviceKind,
    var x: Float,
    var y: Float,
    var label: String = ""
) {
    fun toJson() = JSONObject().put("id", id).put("kind", kind.name)
        .put("x", x.toDouble()).put("y", y.toDouble()).put("label", label)

    companion object {
        fun fromJson(json: JSONObject) = BoardObject(
            id = json.optString("id", UUID.randomUUID().toString()),
            kind = runCatching { DeviceKind.valueOf(json.getString("kind")) }.getOrDefault(DeviceKind.BREAKER_1P),
            x = json.optDouble("x").toFloat(), y = json.optDouble("y").toFloat(),
            label = json.optString("label")
        )
    }
}

fun encodeScene(objects: List<BoardObject>): String =
    JSONArray().apply { objects.forEach { put(it.toJson()) } }.toString()

fun decodeScene(raw: String): List<BoardObject> = runCatching {
    val array = JSONArray(raw)
    (0 until array.length()).map { BoardObject.fromJson(array.getJSONObject(it)) }
}.getOrDefault(emptyList())
