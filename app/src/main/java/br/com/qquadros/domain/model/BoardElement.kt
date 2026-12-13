package br.com.qquadros.domain.model

import br.com.qquadros.domain.geometry.BoardGeometry
import br.com.qquadros.domain.Units
import kotlinx.serialization.Serializable
import java.util.UUID
import kotlin.math.roundToInt

@Serializable
data class BoardElement(
    val id: String = UUID.randomUUID().toString(),
    val type: ElementType = ElementType.DEVICE,
    var x: Float = 0f,
    var y: Float = 0f,
    var rotation: Float = 0f,
    var label: String = "",
    var kind: DeviceKind? = null,
    var poles: Int = 1,
    var ratedCurrent: Int = 16,
    var tripCurve: TripCurve = TripCurve.C,
    var rcdType: RcdType = RcdType.AC,
    var sensitivityMa: Int = 30,
    var color: String = "#F3F5F8",
    var textSize: Float = 14f,
    var labelStyle: LabelStyle = LabelStyle.SOLID,
    var customDeviceId: String? = null,
    var contactCount: Int = 1,
    var moduleCount: Int = 1,
    var indicatorCount: Int = 1,
    var spdClass: SpdClass = SpdClass.TEST_CLASS_2,
    var upVoltage: Int = 1500,
    var inCurrent: Int = 20,
    var imaxCurrent: Int = 40,
    var voltageSystem: VoltageSystem = VoltageSystem.MONOPHASE,
    var note: String = "",
    var locked: Boolean = false,
    var loadPowerW: Int? = null,
    var cableLengthM: Double? = null,
    var demandFactor: Float = 1f,
    var cosPhi: Float = 1f,
    var phase: LoadPhase = LoadPhase.AUTO,
    var loadName: String = "",
    var loadKind: LoadKind = LoadKind.OTHER,
    var loadPhases: Int = 1,
    var sourceVoltage: Int = 220,
    var sourceSupplyType: SupplyType = SupplyType.MONOPHASE,
    var lengthMm: Int = 200,
    var iconName: String = "",
    var bandColor: String = "",
    var linkedElementId: String? = null
) {
    val modules: Int
        get() = when (type) {
            ElementType.DEVICE -> if (
                (kind == DeviceKind.BUSBAR_NEUTRAL || kind == DeviceKind.BUSBAR_GROUND) && poles > 6
            ) 8 else kind?.modules ?: 1
            ElementType.RAIL -> if (lengthMm > 0) railModuleCount else moduleCount.coerceAtLeast(1)
            ElementType.BUSBAR -> (kind?.modules ?: moduleCount).coerceAtLeast(1)
            ElementType.MARKING -> (kind?.modules ?: moduleCount).coerceAtLeast(1)
            ElementType.TEXT_LABEL -> moduleCount.coerceAtLeast(1)
            ElementType.CUSTOM_DEVICE -> moduleCount.coerceAtLeast(1)
            ElementType.DISTRIBUTION_BLOCK -> (kind?.modules ?: 2).coerceAtLeast(1)
            ElementType.LOAD -> 2
            ElementType.SOURCE -> 3
        }

    val railModuleCount: Int
        get() = (lengthMm.toFloat() / Units.DIN_MODULE_MM).roundToInt().coerceIn(1, 57)

    fun terminalLabel(contactIndex: Int): String {
        val pole = (contactIndex / 2).coerceIn(0, poles.coerceIn(1, 8) - 1)
        val isOutput = contactIndex % 2 != 0
        val hasNeutralPole = kind?.name?.contains("1PN") == true || poles == 4
        if (kind == DeviceKind.BUSBAR_NEUTRAL) return "N"
        if (kind == DeviceKind.BUSBAR_GROUND) return "PE"
        if (kind?.category == DeviceCategory.CONTROLS) {
            return when (kind) {
                DeviceKind.CONTROL_RELAY_NO, DeviceKind.CONTROL_RELAY_NC, DeviceKind.CONTROL_TIMER ->
                    when (contactIndex) { 0 -> "A1"; 1 -> "A2"; 2 -> "13"; 3 -> if (kind == DeviceKind.CONTROL_RELAY_NC) "12" else "14"; else -> "—" }
                else -> if (contactIndex % 2 == 0) "13" else if (kind == DeviceKind.CONTROL_SWITCH_NC || kind == DeviceKind.CONTROL_PUSHBUTTON_NC) "12" else "14"
            }
        }
        if (type == ElementType.LOAD) {
            return if (loadPhases >= 3) {
                when (contactIndex) { 0 -> "L1"; 2 -> "L2"; 1 -> "L3"; 3 -> "N"; else -> "—" }
            } else {
                when (contactIndex) { 0 -> "L"; 1 -> "N"; else -> "—" }
            }
        }
        if (type == ElementType.SOURCE) {
            if (sourceSupplyType == SupplyType.MONOPHASE) return if (pole == 0) "L" else "N"
            if (pole == 3) return "N"
            return "L" + (pole + 1)
        }
        if (hasNeutralPole && pole == poles.coerceIn(1, 8) - 1) return "N"
        return (if (isOutput) "T" else "L") + (pole + 1)
    }

    val terminalCount: Int
        get() = if (
            (kind == DeviceKind.BUSBAR_NEUTRAL || kind == DeviceKind.BUSBAR_GROUND) && poles <= 6
        ) 6 else poles.coerceIn(1, 8) * 2

    fun hasTerminal(contactIndex: Int): Boolean = contactIndex in 0 until terminalCount

    val category: DeviceCategory
        get() = when (type) {
            ElementType.DEVICE -> kind?.category ?: DeviceCategory.ALL
            ElementType.RAIL -> DeviceCategory.RAILS
            ElementType.BUSBAR -> DeviceCategory.BUSBARS
            ElementType.MARKING -> DeviceCategory.MARKINGS
            ElementType.TEXT_LABEL -> DeviceCategory.LABELS
            ElementType.CUSTOM_DEVICE -> DeviceCategory.CUSTOM
            ElementType.DISTRIBUTION_BLOCK -> DeviceCategory.BUSBARS
            ElementType.LOAD -> DeviceCategory.LOADS
            ElementType.SOURCE -> DeviceCategory.ALL
        }

    companion object {
        const val HEIGHT_PX = BoardGeometry.DEVICE_HEIGHT_PX
        const val MODULE_PX = BoardGeometry.MODULE_PX
    }
}

@Serializable
data class BoardWire(
    val id: String = UUID.randomUUID().toString(),
    val fromId: String,
    val toId: String,
    val color: String = "#2875C7",
    var section: String = "2,5",
    var bendX: Float? = null,
    var bendY: Float? = null,
    var bendStyle: WireBendStyle = WireBendStyle.ORTHOGONAL,
    var fromContactIndex: Int = 0,
    var toContactIndex: Int = 0,
    /** Pontos intermediários (via) para roteamento A* guiado. */
    var via: List<WirePoint> = emptyList(),
    /** Quando true, a polilinha (via + terminais) é desenhada exatamente sem A*. */
    var manualRoute: Boolean = false,
    /** Listra secundária (ex.: "#FFC107" para verde/amarelo). null = cor sólida. */
    var stripe: String? = null,
    /** Código da anilha (ex.: "01"). Vazio = sem anilha. */
    var tag: String = "",
    var tagEnabled: Boolean = false,
    /** Posição da anilha ao longo do fio [0..1]. */
    var tagOffset: Float = 0.5f
)
