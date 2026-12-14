package com.app.domain.repository

import com.app.domain.model.AccentTheme
import com.app.domain.model.AppearanceSettings
import com.app.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

interface AppearanceRepository {
    fun observeAppearance(): Flow<AppearanceSettings>
    suspend fun updateThemeMode(mode: ThemeMode)
    suspend fun updateAccentTheme(accent: AccentTheme)
}
