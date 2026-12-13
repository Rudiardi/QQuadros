package br.com.qquadros.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ProjectEntity::class,
        ProjectSummaryEntity::class,
        SpecificationEntity::class,
        LegendEntity::class,
        TemplateEntity::class,
        CustomDeviceEntity::class,
        ProjectNoteEntity::class,
        ProjectPhotoEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class QQuadrosDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao
    abstract fun specificationDao(): SpecificationDao
    abstract fun legendDao(): LegendDao
    abstract fun templateDao(): TemplateDao
    abstract fun customDeviceDao(): CustomDeviceDao
    abstract fun noteDao(): NoteDao
    abstract fun photoDao(): PhotoDao

    companion object {
        const val NAME = "qquadros.db"

        /**
         * Cria a tabela leve de resumos (sem sceneJson) e semeia a partir dos
         * projetos existentes. A contagem de elementos é preenchida depois pelo
         * backfill assíncrono único (ProjectSummaryBackfill).
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS project_summaries (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        pinned INTEGER NOT NULL,
                        lockState TEXT NOT NULL,
                        elementCount INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                database.execSQL(
                    """
                    INSERT INTO project_summaries (id, name, createdAt, updatedAt, pinned, lockState, elementCount)
                    SELECT id, name, createdAt, updatedAt, pinned, lockState, 0 FROM projects
                    """.trimIndent()
                )
            }
        }
    }
}
