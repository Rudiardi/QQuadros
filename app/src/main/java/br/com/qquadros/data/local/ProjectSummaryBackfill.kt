package br.com.qquadros.data.local

import android.content.Context
import androidx.room.withTransaction
import br.com.qquadros.domain.model.SceneCodec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Backfill único da contagem de elementos de cada resumo de projeto.
 *
 * Após a migração 1→2 os resumos existem mas com elementCount = 0. Esta rotina
 * decodifica cada cena uma única vez (guardada por flag em SharedPreferences) e
 * preenche a contagem, rodando fora da thread principal.
 */
object ProjectSummaryBackfill {
    private const val PREFS = "qquadros_backfill"
    private const val KEY_V2 = "summary_v2_done"

    suspend fun runOnce(context: Context, db: QQuadrosDatabase) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_V2, false)) return
        withContext(Dispatchers.Default) {
            db.withTransaction {
                db.projectDao().getAll().forEach { project ->
                    val count = SceneCodec.decodeOrNull(project.sceneJson)?.elements?.size ?: 0
                    db.projectDao().updateSummaryCount(project.id, count, project.updatedAt)
                }
            }
        }
        prefs.edit().putBoolean(KEY_V2, true).apply()
    }
}
