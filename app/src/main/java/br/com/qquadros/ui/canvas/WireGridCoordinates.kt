package br.com.qquadros.ui.canvas

/** Gera as coordenadas de um eixo da grade sem depender de classes Android. */
internal fun buildAxisCoordinates(
    start: Float,
    end: Float,
    obstacleRanges: List<Pair<Float, Float>>,
    routeCoordinates: List<Float>,
    clearance: Float,
    parallelGap: Float,
    sideSlots: Int,
    extraCoordinates: List<Float> = emptyList()
): List<Float> = buildList {
    add(start)
    add(end)
    obstacleRanges.forEach { (near, far) ->
        add(near - clearance)
        add(far + clearance)
        add(near)
        add(far)
        for (slot in 1..sideSlots) {
            add(near - clearance - slot * 12f)
            add(far + clearance + slot * 12f)
        }
    }
    // Mantém a ordem original da grade v0.1.35: canais antes das rotas existentes.
    extraCoordinates.forEach(::add)
    routeCoordinates.forEach { coordinate ->
        add(coordinate)
        add(coordinate - parallelGap)
        add(coordinate + parallelGap)
    }
}.sorted().distinctBy { (it * 10f).toInt() }
