package br.com.qquadros.data.local

import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.model.ContactPoint
import br.com.qquadros.domain.model.DeviceCategory
import br.com.qquadros.domain.model.Project
import br.com.qquadros.domain.model.ProjectLockState
import br.com.qquadros.domain.model.ProjectNote
import br.com.qquadros.domain.model.ProjectPhoto
import br.com.qquadros.domain.model.VoltageSystem
import br.com.qquadros.domain.model.CustomDeviceTemplate
import br.com.qquadros.domain.model.Legend
import br.com.qquadros.domain.model.SceneCodec
import br.com.qquadros.domain.model.Specification
import br.com.qquadros.domain.model.Template
import br.com.qquadros.domain.model.sceneJson
import kotlinx.serialization.builtins.ListSerializer

object EntityMapper {

    fun Project.toEntity() = ProjectEntity(
        id, name, sceneJson, createdAt, updatedAt, photoPath, note, location, client,
        voltageSystem.name, lockState.name, templateId, pinned
    )

    fun ProjectEntity.toDomain() = Project(
        id, name, sceneJson, createdAt, updatedAt, photoPath, note, location, client,
        runCatching { VoltageSystem.valueOf(voltageSystem) }.getOrDefault(VoltageSystem.MONOPHASE),
        runCatching { ProjectLockState.valueOf(lockState) }.getOrDefault(ProjectLockState.UNLOCKED),
        templateId, pinned
    )

    fun Specification.toEntity() = SpecificationEntity(
        id, projectId, name, code, brand, model, quantity, unit, iconName, reference, notes, createdAt, category.name
    )

    fun SpecificationEntity.toDomain() = Specification(
        id, projectId, name, code, brand, model, quantity, unit, iconName, reference, notes, createdAt,
        runCatching { DeviceCategory.valueOf(category) }.getOrDefault(DeviceCategory.ALL)
    )

    fun Legend.toEntity() = LegendEntity(id, projectId, title, symbol, description, iconName, sortOrder, createdAt)
    fun LegendEntity.toDomain() = Legend(id, projectId, title, symbol, description, iconName, sortOrder, createdAt)

    fun Template.toEntity() = TemplateEntity(id, name, description, sceneJson, iconName, category, isBuiltin, createdAt)
    fun TemplateEntity.toDomain() = Template(id, name, description, sceneJson, iconName, category, isBuiltin, createdAt)

    fun CustomDeviceTemplate.toEntity() = CustomDeviceEntity(
        id, name, modules, photoPath,
        sceneJson.encodeToString(ListSerializer(ContactPoint.serializer()), contactPoints),
        brand, model, ratedCurrent, description, category.name, color, createdAt
    )

    fun CustomDeviceEntity.toDomain() = CustomDeviceTemplate(
        id, name, modules, photoPath,
        runCatching { sceneJson.decodeFromString(ListSerializer(ContactPoint.serializer()), contactPoints) }.getOrDefault(emptyList()),
        brand, model, ratedCurrent, description,
        runCatching { DeviceCategory.valueOf(category) }.getOrDefault(DeviceCategory.CUSTOM),
        color, createdAt
    )

    fun ProjectNote.toEntity() = ProjectNoteEntity(id, projectId, text, color, createdAt)
    fun ProjectNoteEntity.toDomain() = ProjectNote(id, projectId, text, color, createdAt)

    fun ProjectPhoto.toEntity() = ProjectPhotoEntity(id, projectId, path, caption, sortOrder, createdAt)
    fun ProjectPhotoEntity.toDomain() = ProjectPhoto(id, projectId, path, caption, sortOrder, createdAt)

    fun sceneOf(project: Project): BoardScene = SceneCodec.decode(project.sceneJson)
}
