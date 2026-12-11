package com.shamil.goalgrid.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shamil.goalgrid.BuildConfig
import com.shamil.goalgrid.logic.StreakRule

@Composable
fun SettingsScreen(state: UiState, actions: Actions) {
    val s = state.settings
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Настройки", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        Section("Напоминание") {
            SwitchRow("Ежедневное напоминание", "Уведомление «отметь привычки». Тап по нему открывает «Сегодня».", s.reminderEnabled) { on ->
                if (on) actions.requestNotifications()
                actions.updateSettings { it.copy(reminderEnabled = on) }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Время: %02d:%02d".format(s.reminderHour, s.reminderMinute), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                OutlinedButton(onClick = actions.pickTime, enabled = s.reminderEnabled) { Text("Изменить") }
            }
            if (s.reminderEnabled && !state.notificationsAllowed) Warn("Уведомления запрещены.", "Разрешить", actions.openAppSettings)
            if (s.reminderEnabled && !state.exactAlarms) Warn("Нет разрешения на точные будильники — напоминание может прийти с опозданием до 10 минут.", "Разрешить", actions.openExactAlarmSettings)
            if (s.reminderEnabled && state.batteryOptimized) Warn("Оптимизация батареи OnePlus может задерживать напоминания. Отключите её для приложения.", "Отключить", actions.openBatterySettings)
        }

        Section("Серия дней") {
            Text("Какой день считать засчитанным:", style = MaterialTheme.typography.bodyMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(s.streakRule.mode == StreakRule.Mode.ANY, { actions.updateSettings { it.copy(streakRule = it.streakRule.copy(mode = StreakRule.Mode.ANY)) } })
                Text("Отмечено не меньше ${s.streakRule.minHabits} привычек", Modifier.weight(1f))
            }
            if (s.streakRule.mode == StreakRule.Mode.ANY) {
                Slider(s.streakRule.minHabits.toFloat(), { v -> actions.updateSettings { it.copy(streakRule = it.streakRule.copy(minHabits = v.toInt())) } }, valueRange = 1f..10f, steps = 8)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(s.streakRule.mode == StreakRule.Mode.PERCENT, { actions.updateSettings { it.copy(streakRule = it.streakRule.copy(mode = StreakRule.Mode.PERCENT)) } })
                Text("Выполнено не меньше ${s.streakRule.percent}% привычек", Modifier.weight(1f))
            }
            if (s.streakRule.mode == StreakRule.Mode.PERCENT) {
                Slider(s.streakRule.percent.toFloat(), { v -> actions.updateSettings { it.copy(streakRule = it.streakRule.copy(percent = (v / 10).toInt() * 10)) } }, valueRange = 10f..100f, steps = 8)
            }
            Text("Сейчас: ${s.streakRule.describe()}.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Section("Фокус") {
            SwitchRow("Начни с одной", "Проценты, серия и «Сегодня» — только по привычкам со звёздочкой ★.", s.focusMode) { on -> actions.updateSettings { it.copy(focusMode = on) } }
        }

        Section("Оформление") {
            listOf("Как в системе", "Светлая", "Тёмная").forEachIndexed { i, label ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(s.theme == i, { actions.updateSettings { it.copy(theme = i) } }); Text(label)
                }
            }
        }

        Section("Данные") {
            Text("Всё хранится только на телефоне, без сервера.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = actions.exportJson, Modifier.weight(1f)) { Text("Экспорт JSON") }
                OutlinedButton(onClick = actions.importJson, Modifier.weight(1f)) { Text("Импорт JSON") }
            }
            OutlinedButton(onClick = actions.shareGrid, Modifier.fillMaxWidth()) { Text("Поделиться сеткой (PNG)") }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = actions.openWizard, Modifier.weight(1f)) { Text("Мастер заполнения") }
                OutlinedButton(onClick = actions.fillExample, Modifier.weight(1f)) { Text("Дополнить примером") }
            }
        }
        Text("Сетка целей ${BuildConfig.VERSION_NAME} · метод мандала-чарта (метод Отани)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card { Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold); content()
    } }
}

@Composable private fun SwitchRow(title: String, sub: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(value, onChange)
    }
}

@Composable private fun Warn(text: String, button: String, onClick: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.small) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onErrorContainer)
            TextButton(onClick = onClick) { Text(button) }
        }
    }
}
