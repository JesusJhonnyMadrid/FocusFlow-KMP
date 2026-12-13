package com.app.domain.usecase

import com.app.domain.model.Area
import com.app.domain.model.Milestone
import com.app.domain.model.Project
import com.app.domain.repository.AreaRepository
import com.app.domain.repository.IdGenerator
import com.app.domain.repository.ProjectRepository
import kotlinx.datetime.Clock

class CreateAreaUseCase(
    private val areaRepository: AreaRepository,
    private val idGenerator: IdGenerator,
    private val clock: Clock = Clock.System,
) {
    suspend operator fun invoke(name: String, colorHex: Long): Result<Area> {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("El nombre del área es obligatorio"))
        }
        val now = clock.now()
        val area = Area(
            id = idGenerator.nextId(),
            name = cleanName,
            colorHex = colorHex,
            createdAtUtc = now,
            updatedAtUtc = now,
            pendingSync = true,
        )
        areaRepository.upsertArea(area)
        return Result.success(area)
    }
}

class CreateProjectUseCase(
    private val projectRepository: ProjectRepository,
    private val idGenerator: IdGenerator,
    private val clock: Clock = Clock.System,
) {
    suspend operator fun invoke(
        areaId: String,
        name: String,
        description: String = "",
        colorHex: Long,
    ): Result<Project> {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("El nombre del proyecto es obligatorio"))
        }
        val now = clock.now()
        val project = Project(
            id = idGenerator.nextId(),
            areaId = areaId,
            name = cleanName,
            description = description.trim(),
            colorHex = colorHex,
            createdAtUtc = now,
            updatedAtUtc = now,
            pendingSync = true,
        )
        projectRepository.upsertProject(project)
        return Result.success(project)
    }
}

class CreateMilestoneUseCase(
    private val projectRepository: ProjectRepository,
    private val idGenerator: IdGenerator,
    private val clock: Clock = Clock.System,
) {
    suspend operator fun invoke(
        projectId: String,
        title: String,
        targetDateIso: String? = null,
    ): Result<Milestone> {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("El título del hito es obligatorio"))
        }
        val milestone = Milestone(
            id = idGenerator.nextId(),
            projectId = projectId,
            title = cleanTitle,
            targetDateIso = targetDateIso,
            updatedAtUtc = clock.now(),
            pendingSync = true,
        )
        projectRepository.upsertMilestone(milestone)
        return Result.success(milestone)
    }
}
