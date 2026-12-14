package com.app.di

import com.app.data.backup.LocalBackupExporter
import com.app.data.local.DatabaseDriverFactory
import com.app.data.local.DatabaseSeeder
import com.app.data.local.FocusFlowDatabase
import com.app.data.local.RandomIdGenerator
import com.app.data.repository.SqlDelightAppearanceRepository
import com.app.data.repository.SqlDelightAreaRepository
import com.app.data.repository.SqlDelightMetricsRepository
import com.app.data.repository.SqlDelightProjectRepository
import com.app.data.repository.SqlDelightTaskRepository
import com.app.data.repository.SqlDelightTimeSessionRepository
import com.app.data.sync.SupabaseSyncGateway
import com.app.data.updater.GitHubReleaseUpdateChecker
import com.app.domain.repository.AppearanceRepository
import com.app.domain.repository.AreaRepository
import com.app.domain.repository.BackupExporter
import com.app.domain.repository.IdGenerator
import com.app.domain.repository.MetricsRepository
import com.app.domain.repository.ProjectRepository
import com.app.domain.repository.SyncGateway
import com.app.domain.repository.TaskRepository
import com.app.domain.repository.TimeSessionRepository
import com.app.domain.repository.UpdateChecker
import com.app.domain.usecase.AddSubtaskUseCase
import com.app.domain.usecase.CaptureInboxTaskUseCase
import com.app.domain.usecase.ClarifyTaskUseCase
import com.app.domain.usecase.CreateAreaUseCase
import com.app.domain.usecase.CreateMilestoneUseCase
import com.app.domain.usecase.CreateProjectUseCase
import com.app.domain.usecase.EvaluateDueTasksUseCase
import com.app.domain.usecase.PostponeTaskToTomorrowUseCase
import com.app.domain.usecase.StartTimerUseCase
import com.app.domain.usecase.StopTimerUseCase
import com.app.domain.usecase.ToggleMitUseCase
import com.app.domain.usecase.UpdateEisenhowerFlagsUseCase
import com.app.domain.usecase.UpdateTaskStatusUseCase
import com.app.ui.state.MainAppViewModel
import kotlinx.datetime.Clock
import org.koin.core.module.Module
import org.koin.dsl.module

fun commonAppModule(preferredUpdateExt: String = ".msi"): Module = module {
    single<Clock> { Clock.System }
    single<IdGenerator> { RandomIdGenerator() }

    single {
        val factory: DatabaseDriverFactory = get()
        FocusFlowDatabase(factory.createDriver())
    }

    single<AreaRepository> { SqlDelightAreaRepository(get()) }
    single<ProjectRepository> { SqlDelightProjectRepository(get(), get()) }
    single<TaskRepository> { SqlDelightTaskRepository(get(), get()) }
    single<TimeSessionRepository> { SqlDelightTimeSessionRepository(get()) }
    single<MetricsRepository> { SqlDelightMetricsRepository(get()) }
    single<AppearanceRepository> { SqlDelightAppearanceRepository(get()) }

    single { SupabaseSyncGateway(get()) }
    single<SyncGateway> { get<SupabaseSyncGateway>() }
    single<BackupExporter> { LocalBackupExporter(get()) }
    single<UpdateChecker> {
        GitHubReleaseUpdateChecker(preferredAssetExtension = preferredUpdateExt)
    }
    single { DatabaseSeeder(get(), get(), get(), get(), get()) }

    // Domain UseCases
    factory { CaptureInboxTaskUseCase(get(), get(), get()) }
    factory { ClarifyTaskUseCase(get(), get()) }
    factory { ToggleMitUseCase(get(), get()) }
    factory { UpdateTaskStatusUseCase(get(), get()) }
    factory { UpdateEisenhowerFlagsUseCase(get(), get()) }
    factory { PostponeTaskToTomorrowUseCase(get(), get()) }
    factory { AddSubtaskUseCase(get(), get(), get()) }
    factory { CreateAreaUseCase(get(), get(), get()) }
    factory { CreateProjectUseCase(get(), get(), get()) }
    factory { CreateMilestoneUseCase(get(), get(), get()) }
    factory { EvaluateDueTasksUseCase() }
    factory { StopTimerUseCase(get(), get(), get(), get()) }
    factory { StartTimerUseCase(get(), get(), get(), get(), get(), get()) }

    single {
        MainAppViewModel(
            areaRepository = get(),
            projectRepository = get(),
            taskRepository = get(),
            timeSessionRepository = get(),
            metricsRepository = get(),
            appearanceRepository = get(),
            notificationDispatcher = get(),
            syncGateway = get(),
            backupExporter = get(),
            updateChecker = get(),
            databaseSeeder = get(),
            captureInboxTask = get(),
            clarifyTask = get(),
            toggleMit = get(),
            updateTaskStatus = get(),
            updateEisenhower = get(),
            postponeTask = get(),
            createArea = get(),
            createProject = get(),
            createMilestone = get(),
            evaluateDueTasks = get(),
            startTimer = get(),
            stopTimer = get(),
            clock = get(),
        )
    }
}
