package br.com.qquadros.domain.model

enum class DeviceCategory(val title: String) {
    ALL("Todos"),
    BREAKERS("Disjuntores"),
    RESIDUAL("Dispositivos residuais"),
    SURGE("DPS"),
    CONTACTORS("Contatores"),
    CONTROLS("Comandos e acionamentos"),
    METERS("Medidores"),
    INDICATORS("Indicadores"),
    RAILS("Trilhos"),
    BUSBARS("Barramentos e terminais"),
    MARKINGS("Marcações"),
    LABELS("Rótulos"),
    LOADS("Cargas"),
    CUSTOM("Dispositivos personalizados")
}

enum class TripCurve { NONE, A, B, C, D, K, Z }
enum class RcdType { AC, A, F, B }
enum class LabelStyle { SOLID, GRID, STRIPES, DASHED }
enum class SpdClass { TEST_CLASS_1, TEST_CLASS_2, TEST_CLASS_3, COMBINED }
enum class VoltageSystem { MONOPHASE, TRIPHASE }
enum class LoadPhase { AUTO, L1, L2, L3 }
enum class LoadKind(val title: String) {
    LIGHTING("Iluminação"),
    OUTLETS("Tomadas"),
    SHOWER("Chuveiro"),
    AIR_CONDITIONER("Ar-condicionado"),
    MOTOR("Motor"),
    OTHER("Outros")
}
enum class SupplyType(val title: String) {
    MONOPHASE("Monofásico"),
    THREE_PHASE("Trifásico")
}

enum class ElementType {
    DEVICE, RAIL, BUSBAR, MARKING, TEXT_LABEL, CUSTOM_DEVICE, DISTRIBUTION_BLOCK, LOAD, SOURCE
}

enum class CanvasTheme { LIGHT, DARK, BLUEPRINT, CUSTOM }
enum class WireBendStyle { ORTHOGONAL, DIRECT, CURVED }
enum class ProjectLockState { UNLOCKED, LOCKED }
