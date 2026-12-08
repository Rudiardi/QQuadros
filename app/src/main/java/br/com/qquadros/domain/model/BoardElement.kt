package br.com.qquadros.domain.model

import kotlinx.serialization.Serializable
import java.util.UUID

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
    var locked: Boolean = false
) {
    val modules: Int
        get() = when (type) {
            ElementType.DEVICE -> kind?.modules ?: 1
            ElementType.RAIL -> moduleCount.coerceAtLeast(1)
            ElementType.BUSBAR -> (kind?.modules ?: moduleCount).coerceAtLeast(1)
            ElementType.MARKING -> (kind?.modules ?: moduleCount).coerceAtLeast(1)
            ElementType.TEXT_LABEL -> moduleCount.coerceAtLeast(1)
            ElementType.CUSTOM_DEVICE -> moduleCount.coerceAtLeast(1)
            ElementType.DISTRIBUTION_BLOCK -> (kind?.modules ?: 2).coerceAtLeast(1)
        }

    val category: DeviceCategory
        get() = when (type) {
            ElementType.DEVICE -> kind?.category ?: DeviceCategory.ALL
            ElementType.RAIL -> DeviceCategory.RAILS
            ElementType.BUSBAR -> DeviceCategory.BUSBARS
            ElementType.MARKING -> DeviceCategory.MARKINGS
            ElementType.TEXT_LABEL -> DeviceCategory.LABELS
            ElementType.CUSTOM_DEVICE -> DeviceCategory.CUSTOM
            ElementType.DISTRIBUTION_BLOCK -> DeviceCategory.BUSBARS
        }

    companion object {
        const val HEIGHT_PX = 82f
        const val MODULE_PX = 52f
    }
}

@Serializable
data class BoardWire(
    val id: String = UUID.randomUUID().toString(),
    val fromId: String,
    val toId: String,
    val color: String = "#2875C7",
    val section: String = "2,5",
    var bendX: Float? = null,
    var bendY: Float? = null,
    var bendStyle: WireBendStyle = WireBendStyle.ORTHOGONAL,
    var fromContactIndex: Int = 0,
    var toContactIndex: Int = 0
)
