package com.app.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.app.data.local.DatabaseSeeder
import com.app.data.local.FocusFlowDatabase
import com.app.data.repository.SqlDelightAppearanceRepository
import com.app.data.repository.SqlDelightAreaRepository
import com.app.data.repository.SqlDelightMetricsRepository
import com.app.data.repository.SqlDelightProjectRepository
import com.app.data.repository.SqlDelightTaskRepository
import com.app.data.repository.SqlDelightTimeSessionRepository
import com.app.domain.model.AccentTheme
import com.app.domain.model.ThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.days

class SqlDelightIntegrationTest {

    @Test
    fun seededDatabaseComputesAggregatedDashboardMetricsInSqlite() = runTest {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        FocusFlowDatabase.Schema.create(driver)
        val db = FocusFlowDatabase(driver)

        val areaRepo = SqlDelightAreaRepository(db)
        val projectRepo = SqlDelightProjectRepository(db)
        val taskRepo = SqlDelightTaskRepository(db)
        val sessionRepo = SqlDelightTimeSessionRepository(db)
        val metricsRepo = SqlDelightMetricsRepository(db)

        val seeder = DatabaseSeeder(areaRepo, projectRepo, taskRepo, sessionRepo)
        seeder.seedIfEmpty()

        val areas = areaRepo.observeAreas().first()
        val tasks = taskRepo.observeAllTasks().first()
        assertEquals(3, areas.size)
        assertEquals(4, tasks.size)

        val now = Clock.System.now()
        val todayIso = now.toLocalDateTime(TimeZone.currentSystemDefault()).date.toString()
        val metrics = metricsRepo.observeDashboardMetrics(todayIso, now - 7.days).first()

        // Seeded sessions total: 45m + 25m + 50m = 120 minutes
        assertEquals(120L, metrics.calibration.totalActualMinutes)
        assertEquals(135L, metrics.calibration.totalEstimatedMinutes)
        assertTrue(metrics.focusByArea.isNotEmpty())
        assertTrue(metrics.eisenhowerBalance.strategicRatioPercent > 70.0)
        assertTrue(metrics.totalFocusMinutesWeek >= 120L)

        // Verify ThemeMode and AccentTheme persistence in SQLite
        val appearanceRepo = SqlDelightAppearanceRepository(db)
        appearanceRepo.updateThemeMode(ThemeMode.LIGHT)
        appearanceRepo.updateAccentTheme(AccentTheme.ORANGE)
        val savedAppearance = appearanceRepo.observeAppearance().first()
        assertEquals(ThemeMode.LIGHT, savedAppearance.themeMode)
        assertEquals(AccentTheme.ORANGE, savedAppearance.accentTheme)
    }
}
