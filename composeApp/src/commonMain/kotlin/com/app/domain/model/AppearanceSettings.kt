package com.app.domain.model

enum class ThemeMode(val label: String) {
    SYSTEM("Sistema"),
    LIGHT("Modo Día"),
    DARK("Modo Noche"),
}

enum class AccentTheme(
    val label: String,
    val primaryHex: Long,
    val secondaryHex: Long,
) {
    BLUE("Azul", 0xFF3B82F6, 0xFF06B6D4),
    GREEN("Verde", 0xFF10B981, 0xFF34D399),
    RED("Rojo", 0xFFEF4444, 0xFFF97316),
    ORANGE("Anaranjado", 0xFFF97316, 0xFFF59E0B),
    YELLOW("Amarillo", 0xFFEAB308, 0xFFF59E0B),
    PURPLE("Violeta", 0xFF8B5CF6, 0xFFEC4899),
    CYAN("Cian", 0xFF06B6D4, 0xFF3B82F6),
}

data class AppearanceSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentTheme: AccentTheme = AccentTheme.BLUE,
)
