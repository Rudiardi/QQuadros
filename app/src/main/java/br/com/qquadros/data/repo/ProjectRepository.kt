package br.com.qquadros.data.repo

import androidx.room.withTransaction
import br.com.qquadros.data.local.EntityMapper.toDomain
import br.com.qquadros.data.local.EntityMapper.toEntity
import br.com.qquadros.data.local.ProjectSummaryEntity
import br.com.qquadros.data.local.QQuadrosDatabase
import br.com.qquadros.domain.model.BoardScene
import br.com.qquadros.domain.model.CustomDeviceTemplate
import br.com.qquadros.domain.model.DecodeResult
import br.com.qquadros.domain.model.Legend
import br.com.qquadros.domain.model.Project
import br.com.qquadros.domain.model.ProjectLockState
import br.com.qquadros.domain.model.ProjectNote
import br.com.qquadros.domain.model.ProjectPhoto
import br.com.qquadros.domain.model.SceneCodec
import br.com.qquadros.domain.model.Specification
import br.com.qquadros.domain.model.Template
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class ProjectRepository(private val db: QQuadrosDatabase) {
    private val projectDao = db.projectDao()
    private val specDao = db.specificationDao()
    private val legendDao = db.legendDao()
    private val templateDao = db.templateDao()
    private val customDeviceDao = db.customDeviceDao()
    private val noteDao = db.noteDao()
    private val photoDao = db.photoDao()

    fun observeProjects(): Flow<List<Project>> = projectDao.observeAll().map { list -> list.map { it.toDomain() } }
    fun observeProject(id: String): Flow<Project?> = projectDao.observeById(id).map { it?.toDomain() }

    /** Lista leve sem carregar sceneJson para a tela de projetos. */
    fun observeSummaries(): Flow<List<ProjectSummaryEntity>> = projectDao.observeSummaries()

    suspend fun getProject(id: String): Project? = projectDao.getById(id)?.toDomain()

    suspend fun createProject(name: String, template: Template? = null): Project {
        val project = Project(
            name = name,
            sceneJson = template?.sceneJson ?: SceneCodec.encode(BoardScene()),
        )
        val now = System.currentTimeMillis()
        db.withTransaction {
            projectDao.upsert(project.toEntity())
            projectDao.upsertSummary(
                ProjectSummaryEntity(project.id, project.name, project.createdAt, project.updatedAt)
            )
        }
        return project
    }

    suspend fun renameProject(id: String, name: String) {
        val p = projectDao.getById(id) ?: return
        val now = System.currentTimeMillis()
        db.withTransaction {
            projectDao.upsert(p.copy(name = name, updatedAt = now))
            projectDao.updateSummaryName(id, name, now)
        }
    }

    suspend fun duplicateProject(id: String): Project? {
        val original = projectDao.getById(id) ?: return null
        val copy = original.copy(
            id = java.util.UUID.randomUUID().toString(),
            name = original.name + " (copia)",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis(),
            pinned = false
        )
        db.withTransaction {
            projectDao.upsert(copy)
            projectDao.upsertSummary(
                ProjectSummaryEntity(copy.id, copy.name, copy.createdAt, copy.updatedAt)
            )
        }
        return copy.toDomain()
    }

    suspend fun deleteProject(id: String) {
        db.withTransaction {
            specDao.deleteForProject(id)
            legendDao.deleteForProject(id)
            noteDao.deleteForProject(id)
            photoDao.deleteForProject(id)
            projectDao.deleteSummary(id)
            projectDao.deleteById(id)
        }
    }

    /**
     * Persiste a cena com guard anti-sobrescrita: se a cena armazenada for mais
     * nova que a versão suportada pelo app (TooNew), a escrita é bloqueada para
     * evitar perda de dados de uma versão futura. Retorna true quando salvou.
     */
    suspend fun saveScene(id: String, scene: BoardScene): Boolean {
        val existing = projectDao.getById(id)
        if (existing != null && existing.sceneJson.isNotBlank()) {
            when (SceneCodec.decodeResult(existing.sceneJson)) {
                is DecodeResult.TooNew -> return false
                else -> { /* Ok ou Corrupt: pode sobrescrever */ }
            }
        }
        val encodedScene = withContext(Dispatchers.Default) { SceneCodec.encode(scene) }
        val now = System.currentTimeMillis()
        db.withTransaction {
            projectDao.updateScene(id, encodedScene, now)
            projectDao.updateSummaryCount(id, scene.elements.size, now)
        }
        return true
    }

    suspend fun updateProjectMeta(project: Project) {
        db.withTransaction {
            projectDao.upsert(project.toEntity())
            projectDao.upsertSummary(
                ProjectSummaryEntity(
                    project.id, project.name, project.createdAt, project.updatedAt,
                    project.pinned, project.lockState.name
                )
            )
        }
    }

    suspend fun togglePinned(id: String) {
        val p = projectDao.getById(id) ?: return
        val now = System.currentTimeMillis()
        db.withTransaction {
            projectDao.upsert(p.copy(pinned = !p.pinned, updatedAt = now))
            projectDao.setSummaryPinned(id, !p.pinned)
        }
    }

    suspend fun setLockState(id: String, state: ProjectLockState) {
        db.withTransaction {
            projectDao.setLockState(id, state.name)
            projectDao.setSummaryLockState(id, state.name)
        }
    }

    // Specifications
    fun observeSpecifications(projectId: String): Flow<List<Specification>> =
        specDao.observeForProject(projectId).map { list -> list.map { it.toDomain() } }
    suspend fun upsertSpecification(spec: Specification) = specDao.upsert(spec.toEntity())
    suspend fun deleteSpecification(id: String) = specDao.deleteById(id)
    suspend fun getSpecification(id: String): Specification? = specDao.getById(id)?.toDomain()

    // Legends
    fun observeLegends(projectId: String): Flow<List<Legend>> =
        legendDao.observeForProject(projectId).map { list -> list.map { it.toDomain() } }
    suspend fun upsertLegend(legend: Legend) = legendDao.upsert(legend.toEntity())
    suspend fun deleteLegend(id: String) = legendDao.deleteById(id)
    suspend fun getLegend(id: String): Legend? = legendDao.getById(id)?.toDomain()

    // Templates
    fun observeTemplates(): Flow<List<Template>> = templateDao.observeAll().map { list -> list.map { it.toDomain() } }
    suspend fun upsertTemplate(template: Template) = templateDao.upsert(template.toEntity())
    suspend fun deleteTemplate(id: String) = templateDao.deleteById(id)
    suspend fun getTemplate(id: String): Template? = templateDao.getById(id)?.toDomain()

    // Custom devices
    fun observeCustomDevices(): Flow<List<CustomDeviceTemplate>> =
        customDeviceDao.observeAll().map { list -> list.map { it.toDomain() } }
    suspend fun upsertCustomDevice(device: CustomDeviceTemplate) = customDeviceDao.upsert(device.toEntity())
    suspend fun deleteCustomDevice(id: String) = customDeviceDao.deleteById(id)
    suspend fun getCustomDevice(id: String): CustomDeviceTemplate? = customDeviceDao.getById(id)?.toDomain()

    // Notes
    fun observeNotes(projectId: String): Flow<List<ProjectNote>> =
        noteDao.observeForProject(projectId).map { list -> list.map { it.toDomain() } }
    suspend fun upsertNote(note: ProjectNote) = noteDao.upsert(note.toEntity())
    suspend fun deleteNote(id: String) = noteDao.deleteById(id)

    // Photos
    fun observePhotos(projectId: String): Flow<List<ProjectPhoto>> =
        photoDao.observeForProject(projectId).map { list -> list.map { it.toDomain() } }
    suspend fun upsertPhoto(photo: ProjectPhoto) = photoDao.upsert(photo.toEntity())
    suspend fun deletePhoto(id: String) = photoDao.deleteById(id)
}
