package com.shamil.goalgrid.ui

import android.app.Application
import android.content.Context
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shamil.goalgrid.data.AppSettings
import com.shamil.goalgrid.data.Backup
import com.shamil.goalgrid.data.Repository
import com.shamil.goalgrid.data.SettingsStore
import com.shamil.goalgrid.logic.DayClock
import com.shamil.goalgrid.reminders.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = Repository.get(app)
    val settingsStore = SettingsStore(app)
    private val system = MutableStateFlow(SystemFlags())
    private data class SystemFlags(val exact: Boolean = true, val notif: Boolean = true, val battery: Boolean = false)

    /** Номер текущего дня; проверяется раз в 30 секунд, чтобы после полуночи отметки начались с чистого листа. */
    private val todayFlow = flow { while (true) { emit(DayClock.today()); delay(30_000) } }

    val state: StateFlow<UiState> = combine(
        combine(repo.dao.goal(), repo.dao.spheres(), repo.dao.habits()) { g, s, h -> GridModel(g?.title.orEmpty(), s, h) },
        repo.dao.marks(), todayFlow, settingsStore.state, system,
    ) { model, marks, today, settings, sys ->
        UiState(true, model, marks.map { it.habitId to it.day }, today, settings, sys.exact, sys.notif, sys.battery)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, UiState())

    init {
        viewModelScope.launch { repo.init() }
        refreshSystem()
    }

    fun refreshSystem() {
        val ctx: Context = getApplication()
        val pm = ctx.getSystemService(PowerManager::class.java)
        system.value = SystemFlags(
            exact = ReminderScheduler.canExact(ctx),
            notif = NotificationManagerCompat.from(ctx).areNotificationsEnabled(),
            battery = pm?.isIgnoringBatteryOptimizations(ctx.packageName) == false,
        )
    }

    private fun io(block: suspend () -> Unit) = viewModelScope.launch(Dispatchers.IO) { block() }

    fun toggle(habitId: Long) { val day = state.value.today.takeIf { it > 0 } ?: DayClock.today(); io { repo.toggle(habitId, day) } }
    fun setGoal(t: String) = io { repo.setGoal(t) }
    fun renameSphere(id: Long, t: String) = io { repo.renameSphere(id, t) }
    fun renameHabit(id: Long, t: String) = io { repo.renameHabit(id, t) }
    fun setFocus(id: Long, f: Boolean) = io { repo.setFocus(id, f) }
    fun fillExample() = io { repo.fillExample() }

    fun updateSettings(block: (AppSettings) -> AppSettings) {
        settingsStore.update(block)
        ReminderScheduler.reschedule(getApplication())
        refreshSystem()
    }

    suspend fun exportJson(): String = withContext(Dispatchers.IO) { Backup.toJson(repo.snapshot()) }
    suspend fun importJson(text: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching { repo.restore(Backup.fromJson(text)) }
    }
}
