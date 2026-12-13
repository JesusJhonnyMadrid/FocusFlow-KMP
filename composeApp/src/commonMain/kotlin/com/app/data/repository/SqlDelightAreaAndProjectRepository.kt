package com.app.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.app.data.local.FocusFlowDatabase
import com.app.data.local.toDomain
import com.app.data.local.toSqlLong
import com.app.domain.model.Area
import com.app.domain.model.Milestone
import com.app.domain.model.Project
import com.app.domain.repository.AreaRepository
import com.app.domain.repository.ProjectRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock

class SqlDelightAreaRepository(
    private val database: FocusFlowDatabase,
) : AreaRepository {

    private val queries get() = database.focusFlowQueries

    override fun observeAreas(): Flow<List<Area>> =
        queries.selectAllAreas()
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { rows -> rows.map { it.toDomain() } }

    override suspend fun getAreaById(id: String): Area? = withContext(Dispatchers.IO) {
        queries.selectAreaById(id).executeAsOneOrNull()?.toDomain()
    }

    override suspend fun upsertArea(area: Area) = withContext(Dispatchers.IO) {
        queries.upsertArea(
            id = area.id,
            name = area.name,
            color_hex = area.colorHex,
            sort_order = area.sortOrder.toLong(),
            created_at_utc = area.createdAtUtc.toEpochMilliseconds(),
            updated_at_utc = area.updatedAtUtc.toEpochMilliseconds(),
            pending_sync = area.pendingSync.toSqlLong(),
        )
    }

    override suspend fun deleteArea(id: String) = withContext(Dispatchers.IO) {
        queries.deleteArea(id)
    }
}

class SqlDelightProjectRepository(
    private val database: FocusFlowDatabase,
    private val clock: Clock = Clock.System,
) : ProjectRepository {

    private val queries get() = database.focusFlowQueries

    override fun observeProjects(): Flow<List<Project>> =
        queries.selectAllProjects()
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { rows -> rows.map { it.toDomain() } }

    override fun observeProjectsByArea(areaId: String): Flow<List<Project>> =
        queries.selectProjectsByArea(areaId)
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { rows -> rows.map { it.toDomain() } }

    override suspend fun getProjectById(id: String): Project? = withContext(Dispatchers.IO) {
        queries.selectProjectById(id).executeAsOneOrNull()?.toDomain()
    }

    override suspend fun upsertProject(project: Project) = withContext(Dispatchers.IO) {
        queries.upsertProject(
            id = project.id,
            area_id = project.areaId,
            name = project.name,
            description = project.description,
            color_hex = project.colorHex,
            is_archived = project.isArchived.toSqlLong(),
            created_at_utc = project.createdAtUtc.toEpochMilliseconds(),
            updated_at_utc = project.updatedAtUtc.toEpochMilliseconds(),
            pending_sync = project.pendingSync.toSqlLong(),
        )
    }

    override suspend fun deleteProject(id: String) = withContext(Dispatchers.IO) {
        queries.deleteProject(id)
    }

    override fun observeMilestones(projectId: String): Flow<List<Milestone>> =
        queries.selectMilestonesByProject(projectId)
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { rows -> rows.map { it.toDomain() } }

    override suspend fun upsertMilestone(milestone: Milestone) = withContext(Dispatchers.IO) {
        queries.upsertMilestone(
            id = milestone.id,
            project_id = milestone.projectId,
            title = milestone.title,
            target_date_iso = milestone.targetDateIso,
            is_completed = milestone.isCompleted.toSqlLong(),
            updated_at_utc = milestone.updatedAtUtc.toEpochMilliseconds(),
            pending_sync = milestone.pendingSync.toSqlLong(),
        )
    }

    override suspend fun toggleMilestone(id: String, isCompleted: Boolean) = withContext(Dispatchers.IO) {
        queries.toggleMilestone(
            is_completed = isCompleted.toSqlLong(),
            updated_at_utc = clock.now().toEpochMilliseconds(),
            id = id,
        )
    }
}
