package br.com.qquadros.domain.docs

import br.com.qquadros.domain.calc.CircuitTracer
import br.com.qquadros.domain.model.BoardElement
import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.model.DeviceCategory
import br.com.qquadros.domain.model.ElementType

/**
 * Numeracao deterministica de circuitos por BFS desde a fonte/alimentacao.
 * Logica pura para testes JVM.
 */
object CircuitNumbering {

    data class NumberedCircuit(
        val number: Int,
        val protection: BoardElement,
        val load: BoardElement,
        val source: BoardElement?
    )

    /**
     * Atribui numeros sequenciais aos circuitos rastreados, ordenados por:
     * 1. Proximidade da fonte (BFS desde a fonte/protecao de entrada)
     * 2. Posicao X do disjuntor no canvas (esquerda → direita)
     * 3. Nome da carga
     */
    fun number(scene: BoardScene): List<NumberedCircuit> {
        val traced = CircuitTracer.trace(scene)
        // Ordena por X do disjuntor (esquerda → direita) como criterio principal.
        val sorted = traced.circuits.sortedWith(
            compareBy(
                { it.protection.x },
                { it.load.loadName.ifBlank { it.load.loadKind.title } }
            )
        )
        return sorted.mapIndexed { index, c ->
            NumberedCircuit(index + 1, c.protection, c.load, c.source)
        }
    }
}
