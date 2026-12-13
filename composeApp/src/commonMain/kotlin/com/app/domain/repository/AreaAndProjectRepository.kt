package com.app.domain.repository

import com.app.domain.model.Area
import com.app.domain.model.Milestone
import com.app.domain.model.Project
import kotlinx.coroutines.flow.Flow

interface AreaRepository {
    fun observeAreas(): Flow<List<Area>>
    suspend fun getAreaById(id: String): Area?
    suspend fun upsertArea(area: Area)
    suspend fun deleteArea(id: String)
}

interface ProjectRepository {
    fun observeProjects(): Flow<List<Project>>
    fun observeProjectsByArea(areaId: String): Flow<List<Project>>
    suspend fun getProjectById(id: String): Project?
    suspend fun upsertProject(project: Project)
    suspend fun deleteProject(id: String)
    fun observeMilestones(projectId: String): Flow<List<Milestone>>
    suspend fun upsertMilestone(milestone: Milestone)
    suspend fun toggleMilestone(id: String, isCompleted: Boolean)
}
