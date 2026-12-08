package br.com.qquadros.domain

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class DeviceCategory(val title: String) {
    ALL("Todos"), BREAKERS("Disjuntores"), RESIDUAL("Dispositivos residuais"), SURGE("DPS"),
    CONTACTORS("Contatores"), METERS("Medidores"), INDICATORS("Indicadores"), RAILS("Trilhos"),
    BUSBARS("Barramentos e terminais"), MARKINGS("Marcações"), LABELS("Rótulos")
}

enum class TripCurve { NONE, A, B, C, D, K, Z }
enum class RCDType { AC, A, F, B }
enum class LabelStyle { SOLID, GRID, STRIPES }

enum class DeviceKind(
    val title: String,
    val modules: Int,
    val category: DeviceCategory,
    val poles: Int = 1,
    val ratedCurrent: Int = 16
) {
    BREAKER_1P("Disjuntor 1P",1,DeviceCategory.BREAKERS,1),
    BREAKER_1PN("Disjuntor 1P+N",2,DeviceCategory.BREAKERS,2),
    BREAKER_2P("Disjuntor 2P",2,DeviceCategory.BREAKERS,2),
    BREAKER_3P("Disjuntor 3P",3,DeviceCategory.BREAKERS,3),
    BREAKER_4P("Disjuntor 4P",4,DeviceCategory.BREAKERS,4),
    RCD_2P("DR 2P",2,DeviceCategory.RESIDUAL,2,40),
    RCD_4P("DR 4P",4,DeviceCategory.RESIDUAL,4,40),
    RCBO_1PN("RCBO 1P+N",2,DeviceCategory.RESIDUAL,2),
    AFDD_1PN("AFDD 1P+N",2,DeviceCategory.RESIDUAL,2),
    DPS_1P("DPS 1P",1,DeviceCategory.SURGE),
    DPS_1PN("DPS 1P+N",2,DeviceCategory.SURGE,2),
    DPS_2P("DPS 2P",2,DeviceCategory.SURGE,2),
    DPS_3P("DPS 3P",3,DeviceCategory.SURGE,3),
    DPS_4P("DPS 4P",4,DeviceCategory.SURGE,4),
    CONTACTOR_2NO("Contator 2NO",2,DeviceCategory.CONTACTORS,2),
    CONTACTOR_4NO("Contator 4NO",4,DeviceCategory.CONTACTORS,4),
    VOLTAGE_RELAY_1P("Relé de tensão mono",2,DeviceCategory.METERS),
    VOLTAGE_RELAY_3P("Relé de tensão tri",3,DeviceCategory.METERS,3),
    METER_1P("Medidor kWh mono",4,DeviceCategory.METERS),
    METER_3P("Medidor kWh tri",7,DeviceCategory.METERS,3),
    INDICATOR_1("Indicador luminoso",1,DeviceCategory.INDICATORS),
    INDICATOR_2("Indicador 2 lâmpadas",2,DeviceCategory.INDICATORS),
    INDICATOR_3("Indicador 3 lâmpadas",3,DeviceCategory.INDICATORS),
    RAIL("Trilho DIN",12,DeviceCategory.RAILS),
    BUSBAR_COMB_1P("Barramento pente 1P",1,DeviceCategory.BUSBARS),
    BUSBAR_COMB_2P("Barramento pente 2P",2,DeviceCategory.BUSBARS,2),
    BUSBAR_SCREW("Barramento parafuso",2,DeviceCategory.BUSBARS),
    BUSBAR_CLAMP("Barramento autoclampante",3,DeviceCategory.BUSBARS),
    DISTRIBUTION_BLOCK("Bloco de distribuição",2,DeviceCategory.BUSBARS),
    TERMINAL("Terminal de passagem",2,DeviceCategory.BUSBARS),
    MARKING("Marcação de circuito",2,DeviceCategory.MARKINGS),
    TEXT_LABEL("Rótulo de texto",3,DeviceCategory.LABELS)
}

data class BoardObject(
    val id: String = UUID.randomUUID().toString(),
    val kind: DeviceKind,
    var x: Float,
    var y: Float,
    var label: String = "",
    var poles: Int = kind.poles,
    var ratedCurrent: Int = kind.ratedCurrent,
    var tripCurve: TripCurve = TripCurve.C,
    var rcdType: RCDType = RCDType.AC,
    var sensitivityMa: Int = 30,
    var color: String = "#F3F5F8",
    var textSize: Float = 14f,
    var labelStyle: LabelStyle = LabelStyle.SOLID
) {
    fun toJson() = JSONObject().put("id",id).put("kind",kind.name).put("x",x.toDouble()).put("y",y.toDouble())
        .put("label",label).put("poles",poles).put("ratedCurrent",ratedCurrent).put("tripCurve",tripCurve.name)
        .put("rcdType",rcdType.name).put("sensitivityMa",sensitivityMa).put("color",color)
        .put("textSize",textSize.toDouble()).put("labelStyle",labelStyle.name)

    companion object {
        fun fromJson(j: JSONObject) = BoardObject(
            id=j.optString("id",UUID.randomUUID().toString()),
            kind=enumValueOr(j.optString("kind"),DeviceKind.BREAKER_1P),
            x=j.optDouble("x").toFloat(), y=j.optDouble("y").toFloat(), label=j.optString("label"),
            poles=j.optInt("poles",1), ratedCurrent=j.optInt("ratedCurrent",16),
            tripCurve=enumValueOr(j.optString("tripCurve"),TripCurve.C),
            rcdType=enumValueOr(j.optString("rcdType"),RCDType.AC),
            sensitivityMa=j.optInt("sensitivityMa",30), color=j.optString("color","#F3F5F8"),
            textSize=j.optDouble("textSize",14.0).toFloat(),
            labelStyle=enumValueOr(j.optString("labelStyle"),LabelStyle.SOLID)
        )
    }
}

data class BoardWire(
    val id: String = UUID.randomUUID().toString(),
    val fromId: String,
    val toId: String,
    val color: String = "#2875C7",
    val section: String = "2,5",
    var bendX: Float? = null,
    var bendY: Float? = null
) {
    fun toJson() = JSONObject().put("id",id).put("fromId",fromId).put("toId",toId)
        .put("color",color).put("section",section).put("bendX",bendX).put("bendY",bendY)
    companion object {
        fun fromJson(j: JSONObject) = BoardWire(j.optString("id",UUID.randomUUID().toString()),
            j.optString("fromId"),j.optString("toId"),j.optString("color","#2875C7"),
            j.optString("section","2,5"),if(j.isNull("bendX")) null else j.optDouble("bendX").toFloat(),
            if(j.isNull("bendY")) null else j.optDouble("bendY").toFloat())
    }
}

data class BoardScene(
    val objects: MutableList<BoardObject> = mutableListOf(),
    val wires: MutableList<BoardWire> = mutableListOf(),
    var background: String = "LIGHT",
    var gridStep: Int = 1,
    var showGrid: Boolean = true
)

fun encodeScene(objects: List<BoardObject>, wires: List<BoardWire> = emptyList()): String =
    JSONObject().put("version",2)
        .put("objects",JSONArray().apply { objects.forEach { put(it.toJson()) } })
        .put("wires",JSONArray().apply { wires.forEach { put(it.toJson()) } }).toString()

fun decodeObjects(raw: String): List<BoardObject> = runCatching {
    val root=JSONObject(raw); val a=if(root.has("objects")) root.getJSONArray("objects") else JSONArray(raw)
    (0 until a.length()).map { BoardObject.fromJson(a.getJSONObject(it)) }
}.getOrDefault(emptyList())

fun decodeWires(raw: String): List<BoardWire> = runCatching {
    val a=JSONObject(raw).optJSONArray("wires") ?: JSONArray()
    (0 until a.length()).map { BoardWire.fromJson(a.getJSONObject(it)) }
}.getOrDefault(emptyList())

private inline fun <reified T: Enum<T>> enumValueOr(value:String, fallback:T):T =
    runCatching { enumValueOf<T>(value) }.getOrDefault(fallback)
