package br.com.qquadros.ui.canvas

import br.com.qquadros.domain.model.BoardWire

/** Identifica apenas os cabos que possuem ao menos uma extremidade no grupo alterado. */
internal fun wireIdsConnectedTo(wires: List<BoardWire>, elementIds: Set<String>): Set<String> {
    if (elementIds.isEmpty()) return emptySet()
    return wires.asSequence()
        .filter { it.fromId in elementIds || it.toId in elementIds }
        .map { it.id }
        .toSet()
}

/** Preserva rotas limpas e substitui exclusivamente as entradas marcadas como sujas. */
internal fun <T> mergeDirtyEntries(
    existing: Map<String, T>,
    recalculated: Map<String, T>,
    dirtyIds: Set<String>,
    validIds: Set<String>
): Map<String, T> {
    val merged = linkedMapOf<String, T>()
    existing.forEach { (id, value) ->
        if (id !in dirtyIds && id in validIds) merged[id] = value
    }
    recalculated.forEach { (id, value) ->
        if (id in validIds) merged[id] = value
    }
    return merged
}
