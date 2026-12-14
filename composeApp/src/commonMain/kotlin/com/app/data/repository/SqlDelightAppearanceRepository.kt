package com.app.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.app.data.local.FocusFlowDatabase
import com.app.domain.model.AccentTheme
import com.app.domain.model.AppearanceSettings
import com.app.domain.model.ThemeMode
import com.app.domain.repository.AppearanceRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class SqlDelightAppearanceRepository(
    private val database: FocusFlowDatabase,
) : AppearanceRepository {

    private companion object {
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_ACCENT_THEME = "accent_theme"
    }

    private val queries get() = database.focusFlowQueries

    override fun observeAppearance(): Flow<AppearanceSettings> =
        queries.selectAllSettings()
            .asFlow()
            .mapToList(Dispatchers.IO)
            .map { rows ->
                val map = rows.associate { it.key to it.value_ }
                val mode = map[KEY_THEME_MODE]
                    ?.let { name -> runCatching { ThemeMode.valueOf(name) }.getOrNull() }
                    ?: ThemeMode.DARK
                val accent = map[KEY_ACCENT_THEME]
                    ?.let { name -> runCatching { AccentTheme.valueOf(name) }.getOrNull() }
                    ?: AccentTheme.BLUE
                AppearanceSettings(themeMode = mode, accentTheme = accent)
            }

    override suspend fun updateThemeMode(mode: ThemeMode) = withContext(Dispatchers.IO) {
        queries.upsertSetting(KEY_THEME_MODE, mode.name)
    }

    override suspend fun updateAccentTheme(accent: AccentTheme) = withContext(Dispatchers.IO) {
        queries.upsertSetting(KEY_ACCENT_THEME, accent.name)
    }
}
