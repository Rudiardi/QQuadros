package br.com.qquadros.domain.wiring

import br.com.qquadros.domain.model.WirePoint

/**
 * Máquina de estados pura do fluxo guiado de fiação em 4 passos.
 * Sem android.* para testes JVM.
 *
 * Passo 1: selecionar borne inicial (anel pulsante no canvas).
 * Passo 2: configurar cor, listra e bitola.
 * Passo 3: rotear com cursor direcional, via points, imã em bornes, alerta de
 *          interseção e botão "Auto" (A*).
 * Passo 4: anilha (código) e posição ao longo do fio.
 */
sealed interface WireFlowStep {
    data object Idle : WireFlowStep

    /** Passo 1: borne inicial escolhido. */
    data class StartPicked(
        val elementId: String,
        val contactIndex: Int
    ) : WireFlowStep

    /** Passo 2: cor/listra/bitola configuradas. */
    data class Configured(
        val elementId: String,
        val contactIndex: Int,
        val color: String,
        val stripe: String?,
        val section: String
    ) : WireFlowStep

    /** Passo 3: roteando — via points acumulados + cursor atual. */
    data class Routing(
        val elementId: String,
        val contactIndex: Int,
        val color: String,
        val stripe: String?,
        val section: String,
        val via: List<WirePoint>,
        val cursorX: Float,
        val cursorY: Float
    ) : WireFlowStep

    /** Passo 4: anilha — fio pronto, definindo código e posição. */
    data class Tagging(
        val elementId: String,
        val contactIndex: Int,
        val color: String,
        val stripe: String?,
        val section: String,
        val via: List<WirePoint>,
        val toElementId: String,
        val toContactIndex: Int,
        val tag: String,
        val tagEnabled: Boolean,
        val tagOffset: Float
    ) : WireFlowStep
}

object WireFlow {
    fun start(): WireFlowStep = WireFlowStep.Idle

    fun pickStart(elementId: String, contactIndex: Int): WireFlowStep =
        WireFlowStep.StartPicked(elementId, contactIndex)

    fun configure(
        state: WireFlowStep.StartPicked,
        color: String,
        stripe: String?,
        section: String
    ): WireFlowStep = WireFlowStep.Configured(state.elementId, state.contactIndex, color, stripe, section)

    fun beginRouting(state: WireFlowStep.Configured): WireFlowStep =
        WireFlowStep.Routing(state.elementId, state.contactIndex, state.color, state.stripe, state.section, emptyList(), 0f, 0f)

    fun addVia(state: WireFlowStep.Routing, point: WirePoint): WireFlowStep =
        state.copy(via = state.via + point)

    fun moveCursor(state: WireFlowStep.Routing, x: Float, y: Float): WireFlowStep =
        state.copy(cursorX = x, cursorY = y)

    fun finishRouting(
        state: WireFlowStep.Routing,
        toElementId: String,
        toContactIndex: Int
    ): WireFlowStep = WireFlowStep.Tagging(
        state.elementId, state.contactIndex, state.color, state.stripe, state.section,
        state.via, toElementId, toContactIndex, tag = "", tagEnabled = false, tagOffset = 0.5f
    )

    fun setTag(state: WireFlowStep.Tagging, tag: String, enabled: Boolean, offset: Float): WireFlowStep =
        state.copy(tag = tag, tagEnabled = enabled, tagOffset = offset.coerceIn(0f, 1f))

    /** Retrocede um passo. Idle não retrocede. */
    fun back(state: WireFlowStep): WireFlowStep = when (state) {
        is WireFlowStep.Tagging -> WireFlowStep.Routing(
            state.elementId, state.contactIndex, state.color, state.stripe, state.section,
            state.via, 0f, 0f
        )
        is WireFlowStep.Routing -> WireFlowStep.Configured(
            state.elementId, state.contactIndex, state.color, state.stripe, state.section
        )
        is WireFlowStep.Configured -> WireFlowStep.StartPicked(state.elementId, state.contactIndex)
        is WireFlowStep.StartPicked -> WireFlowStep.Idle
        WireFlowStep.Idle -> WireFlowStep.Idle
    }

    /** Número do passo atual (1–4) ou 0 se idle. */
    fun stepNumber(state: WireFlowStep): Int = when (state) {
        WireFlowStep.Idle -> 0
        is WireFlowStep.StartPicked -> 1
        is WireFlowStep.Configured -> 2
        is WireFlowStep.Routing -> 3
        is WireFlowStep.Tagging -> 4
    }
}
