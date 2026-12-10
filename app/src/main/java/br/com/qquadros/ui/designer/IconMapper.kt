package br.com.qquadros.ui.designer

import br.com.qquadros.R
import br.com.qquadros.domain.model.DeviceCategory
import br.com.qquadros.domain.model.DeviceKind
import br.com.qquadros.domain.model.ElementType

object IconMapper {

    fun forDeviceKind(kind: DeviceKind): Int = when (kind) {
        DeviceKind.BREAKER_1P, DeviceKind.BREAKER_1PN, DeviceKind.BREAKER_2P, DeviceKind.BREAKER_3P, DeviceKind.BREAKER_4P -> R.drawable.ic_breaker
        DeviceKind.SWITCH_DISC_1P, DeviceKind.SWITCH_DISC_3P, DeviceKind.SWITCH_DISC_4P -> R.drawable.ic_switch_disconnector
        DeviceKind.RCD_2P, DeviceKind.RCD_4P -> R.drawable.ic_rcd
        DeviceKind.RCBO_1PN, DeviceKind.RCBO_2P, DeviceKind.RCBO_4P -> R.drawable.ic_rcbo
        DeviceKind.AFDD_1PN -> R.drawable.ic_afdd
        DeviceKind.DPS_1P, DeviceKind.DPS_1PN, DeviceKind.DPS_2P, DeviceKind.DPS_3P, DeviceKind.DPS_4P -> R.drawable.ic_spd
        DeviceKind.CONTACTOR_2NO, DeviceKind.CONTACTOR_3NO, DeviceKind.CONTACTOR_4NO, DeviceKind.CONTACTOR_3NO_NC -> R.drawable.ic_contactor
        DeviceKind.IMPULSE_RELAY_1NO, DeviceKind.IMPULSE_RELAY_2NO, DeviceKind.IMPULSE_RELAY_1NO_NC -> R.drawable.ic_impulse_relay
        DeviceKind.VOLTAGE_RELAY_1P, DeviceKind.VOLTAGE_RELAY_3P -> R.drawable.ic_voltage_relay
        DeviceKind.PHASE_RELAY -> R.drawable.ic_phase_relay
        DeviceKind.GUARDMOTOR_1P, DeviceKind.GUARDMOTOR_3P -> R.drawable.ic_guardmotor
        DeviceKind.METER_1P, DeviceKind.METER_3P -> R.drawable.ic_meter
        DeviceKind.TIMER -> R.drawable.ic_timer
        DeviceKind.INDICATOR_1 -> R.drawable.ic_indicator
        DeviceKind.INDICATOR_BLUE -> R.drawable.ic_indicator_blue
        DeviceKind.INDICATOR_RED -> R.drawable.ic_indicator_red
        DeviceKind.INDICATOR_GREEN -> R.drawable.ic_indicator_green
        DeviceKind.INDICATOR_WHITE -> R.drawable.ic_indicator_white
        DeviceKind.INDICATOR_YELLOW -> R.drawable.ic_indicator_yellow
        DeviceKind.INDICATOR_2, DeviceKind.INDICATOR_2_RG -> R.drawable.ic_indicator
        DeviceKind.INDICATOR_3, DeviceKind.INDICATOR_3PH -> R.drawable.ic_indicator
        DeviceKind.VOLTMETER -> R.drawable.ic_voltmeter
        DeviceKind.AMMETER -> R.drawable.ic_ammeter
        DeviceKind.RAIL -> R.drawable.ic_rail
        DeviceKind.BUSBAR_COMB_1P, DeviceKind.BUSBAR_COMB_2P, DeviceKind.BUSBAR_COMB_3P, DeviceKind.BUSBAR_COMB_4P,
        DeviceKind.BUSBAR_SCREW, DeviceKind.BUSBAR_CLAMP,
        DeviceKind.BUSBAR_NEUTRAL, DeviceKind.BUSBAR_GROUND -> R.drawable.ic_busbar
        DeviceKind.CONTROL_SWITCH_NO, DeviceKind.CONTROL_SWITCH_NC,
        DeviceKind.CONTROL_PUSHBUTTON_NO, DeviceKind.CONTROL_PUSHBUTTON_NC,
        DeviceKind.CONTROL_SELECTOR -> R.drawable.ic_obj_switch
        DeviceKind.CONTROL_RELAY_NO, DeviceKind.CONTROL_RELAY_NC -> R.drawable.ic_impulse_relay
        DeviceKind.CONTROL_TIMER -> R.drawable.ic_timer
        DeviceKind.DISTRIBUTION_BLOCK -> R.drawable.ic_distribution
        DeviceKind.TERMINAL -> R.drawable.ic_terminal
        DeviceKind.MARKING -> R.drawable.ic_obj_switch
        DeviceKind.TEXT_LABEL -> R.drawable.ic_obj_switch
    }

    fun forElementType(type: ElementType): Int = when (type) {
        ElementType.RAIL -> R.drawable.ic_rail
        ElementType.TEXT_LABEL -> R.drawable.ic_obj_switch
        ElementType.MARKING -> R.drawable.ic_obj_switch
        ElementType.BUSBAR -> R.drawable.ic_busbar
        ElementType.DISTRIBUTION_BLOCK -> R.drawable.ic_distribution
        ElementType.SOURCE -> R.drawable.ic_indicator
        else -> R.drawable.ic_breaker
    }

    fun forCategory(category: DeviceCategory): Int = when (category) {
        DeviceCategory.BREAKERS -> R.drawable.ic_breaker
        DeviceCategory.RESIDUAL -> R.drawable.ic_rcd
        DeviceCategory.SURGE -> R.drawable.ic_spd
        DeviceCategory.CONTACTORS -> R.drawable.ic_contactor
        DeviceCategory.CONTROLS -> R.drawable.ic_timer
        DeviceCategory.METERS -> R.drawable.ic_meter
        DeviceCategory.INDICATORS -> R.drawable.ic_indicator
        DeviceCategory.RAILS -> R.drawable.ic_rail
        DeviceCategory.BUSBARS -> R.drawable.ic_busbar
        DeviceCategory.LOADS -> R.drawable.ic_indicator
        DeviceCategory.MARKINGS -> R.drawable.ic_obj_switch
        DeviceCategory.LABELS -> R.drawable.ic_obj_switch
        DeviceCategory.CUSTOM -> R.drawable.ic_obj_switch
        DeviceCategory.ALL -> R.drawable.ic_breaker
    }
}
