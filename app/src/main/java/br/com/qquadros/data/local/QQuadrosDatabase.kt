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
        ProjectPhotoEntity::class,
        BomOverrideEntity::class
    ],
    version = 3,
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
    abstract fun bomOverrideDao(): BomOverrideDao

    companion object {
        const val NAME = "qquadros.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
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
                db.execSQL(
                    """
                    INSERT INTO project_summaries (id, name, createdAt, updatedAt, pinned, lockState, elementCount)
                    SELECT id, name, createdAt, updatedAt, pinned, lockState, 0 FROM projects
                    """.trimIndent()
                )
            }
        }

        /** Adiciona a tabela de sobrescritas de BOM. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS bom_overrides (
                        id TEXT NOT NULL PRIMARY KEY,
                        projectId TEXT NOT NULL,
                        lineKey TEXT NOT NULL,
                        overrideQuantity REAL,
                        overrideDescription TEXT,
                        notes TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }
    }
}
