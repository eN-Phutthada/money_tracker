package com.phutthada.moneytracker.domain.model

enum class AppThemeMode(val wireName: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromWireName(value: String?): AppThemeMode =
            entries.firstOrNull { it.wireName == value } ?: SYSTEM
    }
}

enum class AppLanguage(val code: String) {
    SYSTEM("system"),
    THAI("th"),
    ENGLISH("en");

    companion object {
        fun fromCode(value: String?): AppLanguage =
            entries.firstOrNull { it.code == value } ?: SYSTEM
    }
}

data class UserSettings(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val userName: String = "",
    val slipAutoSave: Boolean = false,
)

data class SecurityState(
    val isPinEnabled: Boolean = false,
    val isBiometricsEnabled: Boolean = false,
    val isLocked: Boolean = false,
    val lastActiveEpochMillis: Long? = null,
)
