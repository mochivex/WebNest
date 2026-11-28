package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM web_projects WHERE isTemporary = 0 ORDER BY isFavorite DESC, COALESCE(lastOpenedAt, updatedAt) DESC")
    fun observeAllProjects(): Flow<List<WebProjectEntity>>

    @Query("SELECT * FROM web_projects WHERE isTemporary = 0")
    suspend fun getAllProjectsOnce(): List<WebProjectEntity>

    @Query("SELECT * FROM web_projects WHERE id = :id LIMIT 1")
    suspend fun getProjectById(id: String): WebProjectEntity?

    @Query("SELECT id FROM web_projects WHERE isTemporary = 1")
    suspend fun getTemporaryProjectIds(): List<String>

    @Query("DELETE FROM web_projects WHERE isTemporary = 1")
    suspend fun deleteTemporaryProjects()

    @Query("SELECT COUNT(*) FROM web_projects WHERE isTemporary = 0")
    suspend fun getProjectCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: WebProjectEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(projects: List<WebProjectEntity>)

    @Update
    suspend fun updateProject(project: WebProjectEntity)

    @Query("DELETE FROM web_projects WHERE id = :id")
    suspend fun deleteProjectById(id: String)

    @Query("DELETE FROM web_projects")
    suspend fun deleteAllProjects()
}
