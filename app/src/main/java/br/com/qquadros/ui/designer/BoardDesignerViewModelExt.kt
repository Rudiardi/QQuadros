package br.com.qquadros.ui.designer

import br.com.qquadros.domain.model.BoardElement

/**
 * Hooks de edição para os novos campos da Etapa 2 (trilho em mm, faixa de cor,
 * ícone de marcação e vínculo de marcação). Usam o updateSelectedElement
 * existente, que já agrupa a alteração em um único passo de Undo (beginEdit/endEdit).
 */

/** Define o comprimento do trilho selecionado em milímetros (50–1000 mm). */
fun BoardDesignerViewModel.setRailLengthMm(mm: Int) {
    updateSelectedElement { it.lengthMm = mm.coerceIn(50, 1000) }
}

/** Define a cor da faixa superior (bandColor) do elemento selecionado. */
fun BoardDesignerViewModel.setBandColor(color: String) {
    updateSelectedElement { it.bandColor = color }
}

/** Define o ícone associado a uma marcação pronta. */
fun BoardDesignerViewModel.setMarkingIcon(iconName: String) {
    updateSelectedElement { it.iconName = iconName }
}

/** Vincula uma marcação a outro elemento do quadro (null para desvincular). */
fun BoardDesignerViewModel.linkMarkingTo(elementId: String?) {
    updateSelectedElement { it.linkedElementId = elementId }
}
