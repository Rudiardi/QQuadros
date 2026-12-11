package br.com.qquadros.domain.model

import kotlinx.serialization.Serializable
import java.util.UUID

/** Grandeza informada para a potência da carga. */
@Serializable
enum class CircuitPowerUnit { WATT, VOLT_AMPERE }

/** Fase de alimentação do circuito. MONOPHASE_* usa tensão fase-neutro. */
@Serializable
enum class CircuitPhase { MONOPHASE_R, MONOPHASE_S, MONOPHASE_T, THREE_PHASE }

/** Tipo de proteção associada; a corrente nominal real continua pertencendo ao elemento do canvas. */
@Serializable
enum class CircuitProtectionType { BREAKER, RCBO, RCD, FUSE, NONE, OTHER }

/**
 * Dados de entrada de um circuito independente do Canvas.
 *
 * protectedElementId é opcional para manter o domínio desacoplado da representação visual.
 * power é W ou VA conforme powerUnit; lengthM representa o comprimento de um condutor
 * no percurso de ida (o motor aplica o fator 2 no circuito monofásico).
 */
@Serializable
data class Circuit(
    val id: String = UUID.randomUUID().toString(),
    val description: String,
    val power: Double,
    val powerUnit: CircuitPowerUnit = CircuitPowerUnit.WATT,
    val demandFactor: Double = 1.0,
    val powerFactor: Double = 0.92,
    val phase: CircuitPhase = CircuitPhase.MONOPHASE_R,
    val cableLengthM: Double = 0.0,
    val protectionType: CircuitProtectionType = CircuitProtectionType.BREAKER,
    val protectedElementId: String? = null,
    val conductorMaterial: ConductorMaterial = ConductorMaterial.COPPER
)

/** Fase-fase e fase-neutro configuráveis para redes 127/220 V ou 220/380 V. */
@Serializable
data class VoltageConfiguration(
    val phaseVoltageV: Double = 127.0,
    val lineVoltageV: Double = 220.0
)

@Serializable
enum class ConductorMaterial { COPPER, ALUMINUM }
