package com.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.app.domain.model.AccentTheme
import com.app.domain.model.AppearanceSettings
import com.app.domain.model.ThemeMode

object FocusColors {
    val Primary = Color(0xFF3B82F6)
    val Secondary = Color(0xFF10B981)
    val Warning = Color(0xFFF59E0B)
    val Danger = Color(0xFFEF4444)
    val Purple = Color(0xFF8B5CF6)
    val Muted = Color(0xFF64748B)

    val DarkBg = Color(0xFF0F172A)
    val DarkSurface = Color(0xFF1E293B)
    val DarkSurfaceVariant = Color(0xFF334155)

    val LightBg = Color(0xFFF8FAFC)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceVariant = Color(0xFFE2E8F0)
}

@Composable
fun FocusFlowTheme(
    appearance: AppearanceSettings = AppearanceSettings(),
    content: @Composable () -> Unit,
) {
    val useDark = when (appearance.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val accentPrimary = Color(appearance.accentTheme.primaryHex)
    val accentSecondary = Color(appearance.accentTheme.secondaryHex)
    val onPrimaryColor = if (appearance.accentTheme == AccentTheme.YELLOW) Color(0xFF0F172A) else Color.White

    val colorScheme = if (useDark) {
        darkColorScheme(
            primary = accentPrimary,
            onPrimary = onPrimaryColor,
            secondary = accentSecondary,
            tertiary = FocusColors.Purple,
            error = FocusColors.Danger,
            background = FocusColors.DarkBg,
            surface = FocusColors.DarkSurface,
            surfaceVariant = FocusColors.DarkSurfaceVariant,
            outline = accentPrimary.copy(alpha = 0.45f),
            onBackground = Color(0xFFF1F5F9),
            onSurface = Color(0xFFF1F5F9),
            onSurfaceVariant = Color(0xFF94A3B8),
        )
    } else {
        lightColorScheme(
            primary = accentPrimary,
            onPrimary = onPrimaryColor,
            secondary = accentSecondary,
            tertiary = FocusColors.Purple,
            error = FocusColors.Danger,
            background = FocusColors.LightBg,
            surface = FocusColors.LightSurface,
            surfaceVariant = FocusColors.LightSurfaceVariant,
            outline = accentPrimary.copy(alpha = 0.45f),
            onBackground = Color(0xFF0F172A),
            onSurface = Color(0xFF0F172A),
            onSurfaceVariant = Color(0xFF475569),
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content,
    )
}
