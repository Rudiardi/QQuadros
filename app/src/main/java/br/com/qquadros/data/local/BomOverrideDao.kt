package br.com.qquadros.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BomOverrideDao {
    @Query("SELECT * FROM bom_overrides WHERE projectId = :pid ORDER BY createdAt ASC")
    fun observeForProject(pid: String): Flow<List<BomOverrideEntity>>

    @Query("SELECT * FROM bom_overrides WHERE projectId = :pid")
    suspend fun getForProject(pid: String): List<BomOverrideEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(override: BomOverrideEntity)

    @Query("DELETE FROM bom_overrides WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM bom_overrides WHERE projectId = :pid")
    suspend fun deleteForProject(pid: String)
}
