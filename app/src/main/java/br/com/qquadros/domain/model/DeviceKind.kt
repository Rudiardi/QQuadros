package br.com.qquadros.domain.model

enum class DeviceKind(
    val title: String,
    val modules: Int,
    val category: DeviceCategory,
    val poles: Int = 1,
    val ratedCurrent: Int = 16
) {
    BREAKER_1P("Disjuntor 1P", 1, DeviceCategory.BREAKERS, 1),
    BREAKER_1PN("Disjuntor 1P+N", 2, DeviceCategory.BREAKERS, 2),
    BREAKER_2P("Disjuntor 2P", 2, DeviceCategory.BREAKERS, 2),
    BREAKER_3P("Disjuntor 3P", 3, DeviceCategory.BREAKERS, 3),
    BREAKER_4P("Disjuntor 4P", 4, DeviceCategory.BREAKERS, 4),

    SWITCH_DISC_1P("Seccionador reversível 1P", 2, DeviceCategory.BREAKERS, 1),
    SWITCH_DISC_3P("Seccionador reversível 3P", 3, DeviceCategory.BREAKERS, 3),
    SWITCH_DISC_4P("Seccionador reversível 4P", 4, DeviceCategory.BREAKERS, 4),

    RCD_2P("DR 2P", 2, DeviceCategory.RESIDUAL, 2, 40),
    RCD_4P("DR 4P", 4, DeviceCategory.RESIDUAL, 4, 40),
    RCBO_1PN("RCBO 1P+N", 2, DeviceCategory.RESIDUAL, 2),
    RCBO_2P("RCBO 2P", 2, DeviceCategory.RESIDUAL, 2),
    RCBO_4P("RCBO 4P", 4, DeviceCategory.RESIDUAL, 4),
    AFDD_1PN("AFDD 1P+N", 2, DeviceCategory.RESIDUAL, 2),

    DPS_1P("DPS 1P", 1, DeviceCategory.SURGE),
    DPS_1PN("DPS 1P+N", 2, DeviceCategory.SURGE, 2),
    DPS_2P("DPS 2P", 2, DeviceCategory.SURGE, 2),
    DPS_3P("DPS 3P", 3, DeviceCategory.SURGE, 3),
    DPS_4P("DPS 4P", 4, DeviceCategory.SURGE, 4),

    CONTACTOR_2NO("Contator 2NO", 2, DeviceCategory.CONTACTORS, 2),
    CONTACTOR_3NO("Contator 3NO", 3, DeviceCategory.CONTACTORS, 3),
    CONTACTOR_4NO("Contator 4NO", 4, DeviceCategory.CONTACTORS, 4),
    CONTACTOR_3NO_NC("Contator 3NO+1NC", 3, DeviceCategory.CONTACTORS, 3),

    IMPULSE_RELAY_1NO("Relé impulsos 1NO", 1, DeviceCategory.CONTACTORS, 1),
    IMPULSE_RELAY_2NO("Relé impulsos 2NO", 2, DeviceCategory.CONTACTORS, 2),
    IMPULSE_RELAY_1NO_NC("Relé impulsos 1NO+1NC", 2, DeviceCategory.CONTACTORS, 2),

    VOLTAGE_RELAY_1P("Relé de tensão mono", 2, DeviceCategory.METERS, 1),
    VOLTAGE_RELAY_3P("Relé de tensão tri", 3, DeviceCategory.METERS, 3),
    PHASE_RELAY("Relé falta de fase", 2, DeviceCategory.METERS, 3),
    GUARDMOTOR_1P("Relé motor (guardmotor) mono", 2, DeviceCategory.METERS, 1),
    GUARDMOTOR_3P("Relé motor tri", 3, DeviceCategory.METERS, 3),
    METER_1P("Medidor kWh mono", 4, DeviceCategory.METERS, 1),
    METER_3P("Medidor kWh tri", 7, DeviceCategory.METERS, 3),
    TIMER("Temporizador", 2, DeviceCategory.METERS, 1),

    INDICATOR_1("Indicador luminoso", 1, DeviceCategory.INDICATORS, 1),
    INDICATOR_BLUE("Indicador azul", 1, DeviceCategory.INDICATORS, 1),
    INDICATOR_RED("Indicador vermelho", 1, DeviceCategory.INDICATORS, 1),
    INDICATOR_GREEN("Indicador verde", 1, DeviceCategory.INDICATORS, 1),
    INDICATOR_WHITE("Indicador branco", 1, DeviceCategory.INDICATORS, 1),
    INDICATOR_YELLOW("Indicador amarelo", 1, DeviceCategory.INDICATORS, 1),
    INDICATOR_2("Indicador 2 lâmpadas", 2, DeviceCategory.INDICATORS, 2),
    INDICATOR_2_RG("Indicador 2 lâmpadas VD/VM", 2, DeviceCategory.INDICATORS, 2),
    INDICATOR_3("Indicador 3 lâmpadas", 3, DeviceCategory.INDICATORS, 3),
    INDICATOR_3PH("Indicador 3 fases", 3, DeviceCategory.INDICATORS, 3),
    VOLTMETER("Voltímetro", 2, DeviceCategory.INDICATORS, 1),
    AMMETER("Amperímetro", 2, DeviceCategory.INDICATORS, 1),

    RAIL("Trilho DIN", 12, DeviceCategory.RAILS),
    BUSBAR_COMB_1P("Barramento pente 1P", 1, DeviceCategory.BUSBARS),
    BUSBAR_COMB_2P("Barramento pente 2P", 2, DeviceCategory.BUSBARS, 2),
    BUSBAR_COMB_3P("Barramento pente 3P", 3, DeviceCategory.BUSBARS, 3),
    BUSBAR_COMB_4P("Barramento pente 4P", 4, DeviceCategory.BUSBARS, 4),
    BUSBAR_SCREW("Barramento parafuso", 2, DeviceCategory.BUSBARS, 2),
    BUSBAR_CLAMP("Barramento autoclampante", 3, DeviceCategory.BUSBARS, 3),
    BUSBAR_NEUTRAL("Barramento de neutro 6 vias (azul)", 4, DeviceCategory.BUSBARS, 6),
    BUSBAR_GROUND("Barramento de aterramento 6 vias (verde)", 4, DeviceCategory.BUSBARS, 6),

    CONTROL_SWITCH_NO("Interruptor de comando NA", 1, DeviceCategory.CONTROLS, 1),
    CONTROL_SWITCH_NC("Interruptor de comando NF", 1, DeviceCategory.CONTROLS, 1),
    CONTROL_PUSHBUTTON_NO("Botoeira NA", 1, DeviceCategory.CONTROLS, 1),
    CONTROL_PUSHBUTTON_NC("Botoeira NF", 1, DeviceCategory.CONTROLS, 1),
    CONTROL_RELAY_NO("Relé auxiliar NA", 2, DeviceCategory.CONTROLS, 2),
    CONTROL_RELAY_NC("Relé auxiliar NF", 2, DeviceCategory.CONTROLS, 2),
    CONTROL_TIMER("Temporizador de comando", 2, DeviceCategory.CONTROLS, 2),
    CONTROL_SELECTOR("Seletora 2 posições", 1, DeviceCategory.CONTROLS, 1),

    DISTRIBUTION_BLOCK("Bloco de distribuição", 2, DeviceCategory.BUSBARS),
    TERMINAL("Terminal de passagem", 2, DeviceCategory.BUSBARS, 2),

    MARKING("Marcação de circuito", 2, DeviceCategory.MARKINGS),
    TEXT_LABEL("Rótulo de texto", 3, DeviceCategory.LABELS)
}
