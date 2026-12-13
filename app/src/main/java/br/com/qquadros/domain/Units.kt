package br.com.qquadros.domain

import br.com.qquadros.domain.geometry.BoardGeometry

/**
 * Conversões de unidades entre o domínio físico (mm/m), a grade modular DIN e o
 * espaço de pixels do canvas. A ponte entre pixels e milímetros é exclusivamente
 * [BoardGeometry.MODULE_PX] ↔ [DIN_MODULE_MM]: 1 módulo DIN = 17,5 mm = 40 px.
 */
object Units {
    const val DIN_MODULE_MM = 17.5f
    const val MM_PER_M = 1000f

    fun modulesToMm(modules: Float): Float = modules * DIN_MODULE_MM
    fun mmToModules(mm: Float): Float = mm / DIN_MODULE_MM
    fun pxToModules(px: Float): Float = px / BoardGeometry.MODULE_PX
    fun pxToMm(px: Float): Float = pxToModules(px) * DIN_MODULE_MM
    fun pxToMeters(px: Float): Float = pxToMm(px) / MM_PER_M
    fun modulesToMeters(modules: Float): Float = modules * DIN_MODULE_MM / MM_PER_M
    fun metersToModules(meters: Float): Float = meters * MM_PER_M / DIN_MODULE_MM
}
