package com.vitta.app.data.local

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val label: String) {
    SYSTEM("Sistema"),
    LIGHT("Claro"),
    DARK("Escuro")
}

enum class WeightUnit(val label: String, val factorFromKg: Double) {
    KG("kg", 1.0),
    LB("lb", 2.2046226218)
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val weightUnit: WeightUnit = WeightUnit.KG,
    val weeklyGoal: Int = 4
)

class UserPreferencesStorage(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _preferences = MutableStateFlow(readFromPrefs())
    val preferences: StateFlow<UserPreferences> = _preferences.asStateFlow()

    private fun readFromPrefs(): UserPreferences {
        val themeRaw = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        val unitRaw = prefs.getString(KEY_WEIGHT_UNIT, WeightUnit.KG.name)
        val goal = prefs.getInt(KEY_WEEKLY_GOAL, DEFAULT_WEEKLY_GOAL).coerceIn(1, 7)

        val theme = runCatching { ThemeMode.valueOf(themeRaw ?: ThemeMode.SYSTEM.name) }
            .getOrDefault(ThemeMode.SYSTEM)
        val unit = runCatching { WeightUnit.valueOf(unitRaw ?: WeightUnit.KG.name) }
            .getOrDefault(WeightUnit.KG)

        return UserPreferences(
            themeMode = theme,
            weightUnit = unit,
            weeklyGoal = goal
        )
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _preferences.value = _preferences.value.copy(themeMode = mode)
    }

    fun setWeightUnit(unit: WeightUnit) {
        prefs.edit().putString(KEY_WEIGHT_UNIT, unit.name).apply()
        _preferences.value = _preferences.value.copy(weightUnit = unit)
    }

    fun setWeeklyGoal(goal: Int) {
        val clamped = goal.coerceIn(1, 7)
        prefs.edit().putInt(KEY_WEEKLY_GOAL, clamped).apply()
        _preferences.value = _preferences.value.copy(weeklyGoal = clamped)
    }

    private companion object {
        const val PREFS_NAME = "vitta_user_preferences"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_WEIGHT_UNIT = "weight_unit"
        const val KEY_WEEKLY_GOAL = "weekly_goal"
        const val DEFAULT_WEEKLY_GOAL = 4
    }
}
