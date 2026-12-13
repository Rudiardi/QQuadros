package br.com.qquadros

import android.app.Application
import androidx.room.Room
import br.com.qquadros.data.local.ProjectSummaryBackfill
import br.com.qquadros.data.local.QQuadrosDatabase
import br.com.qquadros.data.prefs.AppPreferences
import br.com.qquadros.data.repo.ProjectRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class QQuadrosApp : Application() {
    val database: QQuadrosDatabase by lazy {
        Room.databaseBuilder(this, QQuadrosDatabase::class.java, QQuadrosDatabase.NAME)
            .addMigrations(QQuadrosDatabase.MIGRATION_1_2)
            .build()
    }
    val repository: ProjectRepository by lazy { ProjectRepository(database) }
    val preferences: AppPreferences by lazy { AppPreferences(this) }

    companion object {
        lateinit var instance: QQuadrosApp
            private set
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        // Backfill único da lista leve de projetos (após migração Room 1→2).
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            ProjectSummaryBackfill.runOnce(this@QQuadrosApp, database)
        }
    }
}
