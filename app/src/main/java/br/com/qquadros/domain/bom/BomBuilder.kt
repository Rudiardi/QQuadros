package br.com.qquadros.domain.bom

import br.com.qquadros.domain.calc.CalculationReport
import br.com.qquadros.domain.geometry.WireGeometry
import br.com.qquadros.domain.model.BoardElement
import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.model.DeviceCategory
import br.com.qquadros.domain.model.ElementType
import br.com.qquadros.domain.model.TripCurve

/**
 * Linha de BOM gerada pelo BomBuilder.
 */
data class BomLine(
    val category: String,
    val description: String,
    val quantity: Double,
    val unit: String,
    val detail: String = "",
    val lineKey: String = ""
)

/**
 * Opções de geração da BOM.
 * @param cableMarginPercent margem adicionada ao comprimento de cabos (ex.: 10.0 = +10%).
 */
data class BomOptions(val cableMarginPercent: Double = 10.0)

/**
 * Construtor determinístico e puro (sem android.*) da lista de materiais.
 *
 * Agrupa por características elétricas distintas:
 * - Disjuntores por curva/corrente/polos
 * - DR/RCBO por sensibilidade/tipo/corrente
 * - DPS por classe/Up
 * - Trilhos por comprimento em mm
 * - Barramentos por tipo/tamanho
 * - Cabos por cor/listra/seção/metros (com margem configurável)
 */
object BomBuilder {

    fun build(
        scene: BoardScene,
        report: CalculationReport? = null,
        options: BomOptions = BomOptions()
    ): List<BomLine> {
        val result = mutableListOf<BomLine>()
        val elements = scene.elements

        // Disjuntores separados por curva/corrente/polos
        elements
            .filter { it.type == ElementType.DEVICE && it.category == DeviceCategory.BREAKERS }
            .groupBy { Triple(it.tripCurve, it.ratedCurrent, it.poles) }
            .forEach { (curve, current, poles), list ->
                result += BomLine(
                    category = "Disjuntores",
                    description = "Disjuntor ${curve.name}${current}A ${poles}P",
                    quantity = list.size.toDouble(),
                    unit = "un",
                    detail = "Curva ${curve.name} • ${current} A • ${poles} polo(s)",
                    lineKey = "breaker_${curve}_${current}_${poles}"
                )
            }

        // DR/RCBO por sensibilidade/tipo/corrente
        elements
            .filter { it.type == ElementType.DEVICE && it.category == DeviceCategory.RESIDUAL }
            .groupBy { Triple(it.sensitivityMa, it.rcdType, it.ratedCurrent) }
            .forEach { (sens, rcdType, current), list ->
                result += BomLine(
                    category = "Dispositivos residuais",
                    description = "DR ${current}A ${sens}mA ${rcdType.name}",
                    quantity = list.size.toDouble(),
                    unit = "un",
                    detail = "${current} A • ${sens} mA • Tipo ${rcdType.name}",
                    lineKey = "rcd_${current}_${sens}_${rcdType}"
                )
            }

        // DPS por classe/Up
        elements
            .filter { it.type == ElementType.DEVICE && it.category == DeviceCategory.SURGE }
            .groupBy { Pair(it.spdClass, it.upVoltage) }
            .forEach { (spdClass, upV), list ->
                result += BomLine(
                    category = "DPS",
                    description = "DPS ${spdClass.name.removePrefix("TEST_CLASS_")} Up${upV}V",
                    quantity = list.size.toDouble(),
                    unit = "un",
                    detail = "Classe ${spdClass.name.removePrefix("TEST_CLASS_")} • Up ${upV} V",
                    lineKey = "dps_${spdClass}_${upV}"
                )
            }

        // Contatores por tipo
        elements
            .filter { it.type == ElementType.DEVICE && it.category == DeviceCategory.CONTACTORS }
            .groupBy { it.kind }
            .forEach { kind, list ->
                result += BomLine(
                    category = "Contatores",
                    description = kind?.title ?: "Contator",
                    quantity = list.size.toDouble(),
                    unit = "un",
                    detail = "${list.first().poles}P",
                    lineKey = "contactor_${kind?.name}"
                )
            }

        // Trilhos por comprimento em mm
        elements
            .filter { it.type == ElementType.RAIL }
            .groupBy { it.lengthMm }
            .forEach { lengthMm, list ->
                result += BomLine(
                    category = "Trilhos DIN",
                    description = "Trilho DIN ${lengthMm} mm",
                    quantity = list.size.toDouble(),
                    unit = "un",
                    detail = "${lengthMm} mm • ${(lengthMm / 17.5f).toInt()} módulos",
                    lineKey = "rail_${lengthMm}"
                )
            }

        // Barramentos por tipo/tamanho
        elements
            .filter { it.type == ElementType.DEVICE && it.category == DeviceCategory.BUSBARS }
            .groupBy { it.kind?.name ?: it.type.name }
            .forEach { kindName, list ->
                result += BomLine(
                    category = "Barramentos e terminais",
                    description = list.first().kind?.title ?: "Barramento",
                    quantity = list.size.toDouble(),
                    unit = "un",
                    detail = kindName,
                    lineKey = "busbar_${kindName}"
                )
            }

        // Cargas
        elements
            .filter { it.type == ElementType.LOAD }
            .groupBy { it.loadName.ifBlank { it.loadKind.title } }
            .forEach { name, list ->
                result += BomLine(
                    category = "Cargas",
                    description = name,
                    quantity = list.size.toDouble(),
                    unit = "un",
                    detail = list.first().loadPowerW?.let { "$it W" } ?: "Potência pendente",
                    lineKey = "load_${name}"
                )
            }

        // Condutores por cor/listra/seção/metros
        val elementsById = elements.associateBy { it.id }
        val wireMeters = mutableMapOf<Triple<String, String?, String>, Double>()
        scene.wires.forEach { wire ->
            val from = elementsById[wire.fromId] ?: return@forEach
            val to = elementsById[wire.toId] ?: return@forEach
            val meters = WireGeometry.estimateLengthMeters(wire, from, to).toDouble()
            val key = Triple(wire.color, wire.stripe, wire.section)
            wireMeters[key] = (wireMeters[key] ?: 0.0) + meters
        }
        // Cabos informados manualmente (cableLengthM da carga)
        val calcByLoad = report?.circuits?.associateBy { it.load.id } ?: emptyMap()
        elements.filter { it.type == ElementType.LOAD }.forEach { load ->
            val length = load.cableLengthM ?: 0.0
            if (length > 0.0) {
                val section = calcByLoad[load.id]?.finalSectionMm2?.toString()?.replace('.', ',') ?: "2,5"
                val key = Triple("#2875C7", null, section)
                wireMeters[key] = (wireMeters[key] ?: 0.0) + length
            }
        }
        val margin = 1.0 + options.cableMarginPercent / 100.0
        wireMeters.forEach { (color, stripe, section), meters ->
            val adjusted = meters * margin
            val stripeDesc = stripe?.let { " listrado" } ?: ""
            result += BomLine(
                category = "Condutores",
                description = "Condutor ${section} mm²${stripeDesc}",
                quantity = adjusted,
                unit = "m",
                detail = "Cor $color${stripe?.let { " / listra $it" } ?: ""} • ${section} mm² • ${String.format("%.2f", adjusted)} m (margem ${options.cableMarginPercent}%%)",
                lineKey = "cable_${color}_${stripe}_${section}"
            )
        }

        return result.sortedWith(compareBy({ it.category }, { it.description }))
    }
}
