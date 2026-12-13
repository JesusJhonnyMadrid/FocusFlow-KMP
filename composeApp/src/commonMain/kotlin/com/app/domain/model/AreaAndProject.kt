package com.app.domain.model

import kotlinx.datetime.Instant

data class Area(
    val id: String,
    val name: String,
    val colorHex: Long,
    val sortOrder: Int = 0,
    val createdAtUtc: Instant,
    val updatedAtUtc: Instant,
    val pendingSync: Boolean = true,
)

data class Project(
    val id: String,
    val areaId: String,
    val name: String,
    val description: String = "",
    val colorHex: Long,
    val isArchived: Boolean = false,
    val createdAtUtc: Instant,
    val updatedAtUtc: Instant,
    val pendingSync: Boolean = true,
)

data class Milestone(
    val id: String,
    val projectId: String,
    val title: String,
    val targetDateIso: String? = null,
    val isCompleted: Boolean = false,
    val updatedAtUtc: Instant,
    val pendingSync: Boolean = true,
)
