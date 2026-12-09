package br.com.qquadros.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProjectEntity::class,
        SpecificationEntity::class,
        LegendEntity::class,
        TemplateEntity::class,
        CustomDeviceEntity::class,
        ProjectNoteEntity::class,
        ProjectPhotoEntity::class
    ],
    version = 1,
    exportSchema = false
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
    }
}
