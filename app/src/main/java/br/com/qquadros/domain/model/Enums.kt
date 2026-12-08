package br.com.qquadros.domain.model

enum class DeviceCategory(val title: String) {
    ALL("Todos"),
    BREAKERS("Disjuntores"),
    RESIDUAL("Dispositivos residuais"),
    SURGE("DPS"),
    CONTACTORS("Contatores"),
    METERS("Medidores"),
    INDICATORS("Indicadores"),
    RAILS("Trilhos"),
    BUSBARS("Barramentos e terminais"),
    MARKINGS("Marcações"),
    LABELS("Rótulos"),
    CUSTOM("Dispositivos personalizados")
}

enum class TripCurve { NONE, A, B, C, D, K, Z }
enum class RcdType { AC, A, F, B }
enum class LabelStyle { SOLID, GRID, STRIPES, DASHED }
enum class SpdClass { TEST_CLASS_1, TEST_CLASS_2, TEST_CLASS_3, COMBINED }
enum class VoltageSystem { MONOPHASE, TRIPHASE }

enum class ElementType {
    DEVICE, RAIL, BUSBAR, MARKING, TEXT_LABEL, CUSTOM_DEVICE, DISTRIBUTION_BLOCK
}

enum class CanvasTheme { LIGHT, DARK, BLUEPRINT, CUSTOM }
enum class WireBendStyle { ORTHOGONAL, DIRECT, CURVED }
enum class ProjectLockState { UNLOCKED, LOCKED }
