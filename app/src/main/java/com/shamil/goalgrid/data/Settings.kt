package com.shamil.goalgrid.data

import android.content.Context
import android.content.SharedPreferences
import com.shamil.goalgrid.logic.StreakRule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class AppSettings(
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 21,
    val reminderMinute: Int = 0,
    val streakRule: StreakRule = StreakRule(),
    /** Режим «начни с одной»: проценты и список «Сегодня» только по выбранным привычкам. */
    val focusMode: Boolean = false,
    /** 0 — как в системе, 1 — светлая, 2 — тёмная. */
    val theme: Int = 0,
    val wizardDone: Boolean = false,
    val wizardStep: Int = 0,
)

class SettingsStore(context: Context) {
    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(read())
    val state: StateFlow<AppSettings> = _state
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> _state.value = read() }

    init { prefs.registerOnSharedPreferenceChangeListener(listener) }

    fun read(): AppSettings = AppSettings(
        reminderEnabled = prefs.getBoolean("reminderEnabled", false),
        reminderHour = prefs.getInt("reminderHour", 21),
        reminderMinute = prefs.getInt("reminderMinute", 0),
        streakRule = StreakRule(
            mode = if (prefs.getString("streakMode", "ANY") == "PERCENT") StreakRule.Mode.PERCENT else StreakRule.Mode.ANY,
            minHabits = prefs.getInt("streakMin", 1),
            percent = prefs.getInt("streakPercent", 50),
        ),
        focusMode = prefs.getBoolean("focusMode", false),
        theme = prefs.getInt("theme", 0),
        wizardDone = prefs.getBoolean("wizardDone", false),
        wizardStep = prefs.getInt("wizardStep", 0),
    )

    fun update(block: (AppSettings) -> AppSettings) {
        val n = block(read())
        prefs.edit()
            .putBoolean("reminderEnabled", n.reminderEnabled)
            .putInt("reminderHour", n.reminderHour)
            .putInt("reminderMinute", n.reminderMinute)
            .putString("streakMode", n.streakRule.mode.name)
            .putInt("streakMin", n.streakRule.minHabits)
            .putInt("streakPercent", n.streakRule.percent)
            .putBoolean("focusMode", n.focusMode)
            .putInt("theme", n.theme)
            .putBoolean("wizardDone", n.wizardDone)
            .putInt("wizardStep", n.wizardStep)
            .commit()
        _state.value = n
    }
}
