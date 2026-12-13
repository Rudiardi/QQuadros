package br.com.qquadros.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY pinned DESC, updatedAt DESC")
    fun observeAll(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects")
    suspend fun getAll(): List<ProjectEntity>

    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun getById(id: String): ProjectEntity?

    @Query("SELECT * FROM projects WHERE id = :id")
    fun observeById(id: String): Flow<ProjectEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(project: ProjectEntity)

    @Update
    suspend fun update(project: ProjectEntity)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE projects SET pinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: String, pinned: Boolean)

    @Query("UPDATE projects SET lockState = :state WHERE id = :id")
    suspend fun setLockState(id: String, state: String)

    @Query("UPDATE projects SET sceneJson = :json, updatedAt = :ts WHERE id = :id")
    suspend fun updateScene(id: String, json: String, ts: Long)

    // --- Summaries (lista leve sem sceneJson) ---
    @Query("SELECT * FROM project_summaries ORDER BY pinned DESC, updatedAt DESC")
    fun observeSummaries(): Flow<List<ProjectSummaryEntity>>

    @Query("SELECT * FROM project_summaries WHERE id = :id")
    suspend fun getSummary(id: String): ProjectSummaryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSummary(summary: ProjectSummaryEntity)

    @Query("DELETE FROM project_summaries WHERE id = :id")
    suspend fun deleteSummary(id: String)

    @Query("UPDATE project_summaries SET name = :name, updatedAt = :ts WHERE id = :id")
    suspend fun updateSummaryName(id: String, name: String, ts: Long)

    @Query("UPDATE project_summaries SET pinned = :pinned WHERE id = :id")
    suspend fun setSummaryPinned(id: String, pinned: Boolean)

    @Query("UPDATE project_summaries SET lockState = :state WHERE id = :id")
    suspend fun setSummaryLockState(id: String, state: String)

    @Query("UPDATE project_summaries SET elementCount = :count, updatedAt = :ts WHERE id = :id")
    suspend fun updateSummaryCount(id: String, count: Int, ts: Long)
}

@Dao
interface SpecificationDao {
    @Query("SELECT * FROM specifications WHERE projectId = :pid ORDER BY createdAt ASC")
    fun observeForProject(pid: String): Flow<List<SpecificationEntity>>

    @Query("SELECT * FROM specifications WHERE id = :id")
    suspend fun getById(id: String): SpecificationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: SpecificationEntity)

    @Query("DELETE FROM specifications WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM specifications WHERE projectId = :pid")
    suspend fun deleteForProject(pid: String)
}

@Dao
interface LegendDao {
    @Query("SELECT * FROM legends WHERE projectId = :pid ORDER BY sortOrder ASC")
    fun observeForProject(pid: String): Flow<List<LegendEntity>>

    @Query("SELECT * FROM legends WHERE id = :id")
    suspend fun getById(id: String): LegendEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: LegendEntity)

    @Query("DELETE FROM legends WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM legends WHERE projectId = :pid")
    suspend fun deleteForProject(pid: String)
}

@Dao
interface TemplateDao {
    @Query("SELECT * FROM templates ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<TemplateEntity>>

    @Query("SELECT * FROM templates WHERE id = :id")
    suspend fun getById(id: String): TemplateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: TemplateEntity)

    @Query("DELETE FROM templates WHERE id = :id AND isBuiltin = 0")
    suspend fun deleteById(id: String)
}

@Dao
interface CustomDeviceDao {
    @Query("SELECT * FROM custom_devices ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<CustomDeviceEntity>>

    @Query("SELECT * FROM custom_devices WHERE id = :id")
    suspend fun getById(id: String): CustomDeviceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: CustomDeviceEntity)

    @Query("DELETE FROM custom_devices WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM project_notes WHERE projectId = :pid ORDER BY createdAt DESC")
    fun observeForProject(pid: String): Flow<List<ProjectNoteEntity>>

    @Query("SELECT * FROM project_notes WHERE id = :id")
    suspend fun getById(id: String): ProjectNoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: ProjectNoteEntity)

    @Query("DELETE FROM project_notes WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM project_notes WHERE projectId = :pid")
    suspend fun deleteForProject(pid: String)
}

@Dao
interface PhotoDao {
    @Query("SELECT * FROM project_photos WHERE projectId = :pid ORDER BY sortOrder ASC")
    fun observeForProject(pid: String): Flow<List<ProjectPhotoEntity>>

    @Query("SELECT * FROM project_photos WHERE id = :id")
    suspend fun getById(id: String): ProjectPhotoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(photo: ProjectPhotoEntity)

    @Query("DELETE FROM project_photos WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM project_photos WHERE projectId = :pid")
    suspend fun deleteForProject(pid: String)
}
