package br.com.qquadros.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class BoardScene(
    val elements: List<BoardElement> = emptyList(),
    val wires: List<BoardWire> = emptyList(),
    var theme: CanvasTheme = CanvasTheme.LIGHT,
    var customBgColor: String = "#FFFFFF",
    var gridStep: Int = 1,
    var showGrid: Boolean = true,
    var railCount: Int = 3,
    var width: Float = 0f,
    var height: Float = 0f
) {
    fun toMutable(): BoardScene = copy(
        elements = elements.map { it.copy() },
        wires = wires.map { it.copy() }
    )
}
