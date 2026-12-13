package br.com.qquadros.domain.model

import br.com.qquadros.domain.model.ElementType
import br.com.qquadros.domain.model.DeviceCategory

/**
 * Rótulos técnicos compactos para exibição imediata no inspetor não modal.
 * Ex.: disjuntor → "C50A"; DR → "40A·30mA·A"; DPS → "DPS 1.5kV".
 * Lógica pura (sem android.*) para testes JVM.
 */
object DeviceLabels {

    /** Rótulo curto de identificação do dispositivo. */
    fun shortLabel(e: BoardElement): String = when {
        e.type == ElementType.SOURCE -> "${e.sourceVoltage}V"
        e.type == ElementType.LOAD -> e.loadName.ifBlank { e.loadKind.title }
        e.category == DeviceCategory.BREAKERS && e.kind?.name?.startsWith("SWITCH_DISC") == true ->
            "${e.ratedCurrent}A"
        e.category == DeviceCategory.BREAKERS ->
            "${e.tripCurve.name}${e.ratedCurrent}A"
        e.category == DeviceCategory.RESIDUAL ->
            "${e.ratedCurrent}A·${e.sensitivityMa}mA·${e.rcdType.name}"
        e.category == DeviceCategory.SURGE ->
            "DPS Up${e.upVoltage}V"
        e.category == DeviceCategory.CONTACTORS ->
            e.kind?.title ?: "CONTATOR"
        e.category == DeviceCategory.METERS ->
            if (e.voltageSystem.name == "TRIPHASE") "3~" else "1~"
        e.category == DeviceCategory.INDICATORS ->
            e.indicatorCount.toString() + "x"
        e.category == DeviceCategory.CONTROLS ->
            e.kind?.title ?: "COMANDO"
        e.type == ElementType.RAIL -> "${e.lengthMm}mm"
        else -> e.label.ifBlank { e.kind?.title ?: e.category.title }
    }

    /** Rótulo detalhado com informações elétricas secundárias. */
    fun detailLabel(e: BoardElement): String = when {
        e.type == ElementType.SOURCE -> if (e.sourceSupplyType.name == "THREE_PHASE") "3F+N" else "F+N"
        e.type == ElementType.LOAD -> e.loadPowerW?.let { "$it W" } ?: "Potência pendente"
        e.category == DeviceCategory.BREAKERS -> "${e.poles}P · ${e.tripCurve.name}"
        e.category == DeviceCategory.RESIDUAL -> "${e.poles}P · ${e.rcdType.name}"
        e.category == DeviceCategory.SURGE -> "${e.spdClass.name.removePrefix("TEST_CLASS_").replace("_","")} · In ${e.inCurrent}kA"
        e.category == DeviceCategory.CONTACTORS -> "${e.poles}P"
        e.category == DeviceCategory.METERS -> "${e.ratedCurrent}A"
        e.type == ElementType.RAIL -> "${(e.lengthMm / 17.5f).let { "%.1f".format(it) }} módulos"
        else -> "${e.poles}P"
    }
}
