package br.com.qquadros.domain.assist

import br.com.qquadros.domain.verify.AssemblyRule
import br.com.qquadros.domain.verify.VerificationResult
import kotlinx.serialization.Serializable
import java.util.UUID

/**
 * Histórico de revisões — snapshots imutáveis do estado do quadro.
 * Logica pura para testes JVM.
 */
@Serializable
data class ReviewSnapshot(
    val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val timestamp: Long = System.currentTimeMillis(),
    val errorsCount: Int,
    val warningsCount: Int,
    val infosCount: Int,
    val ignoredRules: Set<String>,
    val notes: String = "",
    val reviewer: String = ""
)

object ReviewHistory {

    fun snapshot(
        projectId: String,
        verification: VerificationResult,
        notes: String = "",
        reviewer: String = ""
    ): ReviewSnapshot = ReviewSnapshot(
        projectId = projectId,
        errorsCount = verification.errors.size,
        warningsCount = verification.warnings.size,
        infosCount = verification.infos.size,
        ignoredRules = verification.ignoredRules,
        notes = notes,
        reviewer = reviewer
    )

    fun summarize(history: List<ReviewSnapshot>): String {
        if (history.isEmpty()) return "Sem revisões registradas."
        val latest = history.last()
        val first = history.first()
        val trend = if (latest.errorsCount < first.errorsCount) "melhoria" 
            else if (latest.errorsCount > first.errorsCount) "regresso" 
            else "estável"
        return "${history.size} revisões. Última: ${latest.errorsCount} erros, ${latest.warningsCount} avisos. Tendência: $trend."
    }
}
