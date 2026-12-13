package br.com.qquadros.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val sceneJson: String,
    val createdAt: Long,
    val updatedAt: Long,
    val photoPath: String? = null,
    val note: String = "",
    val location: String = "",
    val client: String = "",
    val voltageSystem: String = "MONOPHASE",
    val lockState: String = "UNLOCKED",
    val templateId: String? = null,
    val pinned: Boolean = false
)

/**
 * Projeção leve da lista de projetos sem carregar [ProjectEntity.sceneJson].
 * Mantida em sincronia pelo repositório em cada escrita de projeto/cena.
 */
@Entity(tableName = "project_summaries")
data class ProjectSummaryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long,
    val pinned: Boolean = false,
    val lockState: String = "UNLOCKED",
    val elementCount: Int = 0
)

@Entity(tableName = "specifications")
data class SpecificationEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val name: String,
    val code: String,
    val brand: String,
    val model: String,
    val quantity: Int,
    val unit: String,
    val iconName: String,
    val reference: String,
    val notes: String,
    val createdAt: Long,
    val category: String
)

@Entity(tableName = "legends")
data class LegendEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val title: String,
    val symbol: String,
    val description: String,
    val iconName: String,
    val sortOrder: Int,
    val createdAt: Long
)

@Entity(tableName = "templates")
data class TemplateEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val sceneJson: String,
    val iconName: String,
    val category: String,
    val isBuiltin: Boolean,
    val createdAt: Long
)

@Entity(tableName = "custom_devices")
data class CustomDeviceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val modules: Int,
    val photoPath: String?,
    val contactPointsJson: String,
    val brand: String,
    val model: String,
    val ratedCurrent: Int,
    val description: String,
    val category: String,
    val color: String,
    val createdAt: Long
)

@Entity(tableName = "project_notes")
data class ProjectNoteEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val text: String,
    val color: String,
    val createdAt: Long
)

@Entity(tableName = "project_photos")
data class ProjectPhotoEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val path: String,
    val caption: String,
    val sortOrder: Int,
    val createdAt: Long
)
