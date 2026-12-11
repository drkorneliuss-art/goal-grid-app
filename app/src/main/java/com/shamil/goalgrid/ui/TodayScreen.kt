package com.shamil.goalgrid.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.shamil.goalgrid.data.HabitEntity

@Composable
fun TodayScreen(state: UiState, actions: Actions, dark: Boolean) {
    val filled = state.model.filledHabits
    var showOthers by remember { mutableStateOf(false) }
    val focusActive = state.settings.focusMode && filled.any { it.focus }
    val main = if (focusActive) filled.filter { it.focus } else filled
    val others = if (focusActive) filled.filterNot { it.focus } else emptyList()

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Text(formatDay(state.today), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Card {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    ProgressRing(state.goalPercent(), 72.dp, 8.dp)
                    Spacer(Modifier.width(16.dp))
                    Column {
                        val done = state.doneToday.count { it in state.trackedIds }
                        Text("Выполнено $done из ${state.trackedIds.size}", style = MaterialTheme.typography.titleMedium)
                        Text("🔥 Серия: ${state.streak.current} ${daysWord(state.streak.current)} · рекорд ${state.streak.best}", style = MaterialTheme.typography.bodyMedium)
                        Text("7 дней: ${state.goalPercent(7)}% · 30 дней: ${state.goalPercent(30)}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text("Начни с одной", style = MaterialTheme.typography.titleSmall)
                    Text(if (state.settings.focusMode) "Считаются только привычки со звёздочкой ★" else "Отметь звёздочкой одну привычку и включи режим фокуса",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(state.settings.focusMode, { on -> actions.updateSettings { it.copy(focusMode = on) } })
            }
        }
        if (filled.isEmpty()) item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(16.dp)) {
                    Text("Сетка пока пустая", style = MaterialTheme.typography.titleMedium)
                    Text("Заполни цель, сферы и привычки в мастере или возьми пример из поста.")
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = actions.openWizard) { Text("Открыть мастер") }
                        OutlinedButton(onClick = actions.fillExample) { Text("Взять пример") }
                    }
                }
            }
        }
        if (state.settings.focusMode && !focusActive && filled.isNotEmpty()) item {
            Text("Ни одна привычка не выбрана — пока считаются все. Нажми ☆ у привычки.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        habitGroups(main, state, actions, dark)
        if (others.isNotEmpty()) {
            item {
                TextButton(onClick = { showOthers = !showOthers }) { Text(if (showOthers) "Скрыть остальные привычки" else "Остальные привычки (${others.size})") }
            }
            if (showOthers) habitGroups(others, state, actions, dark)
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.habitGroups(list: List<HabitEntity>, state: UiState, actions: Actions, dark: Boolean) {
    list.groupBy { state.model.spherePosOf(it) }.toSortedMap().forEach { (pos, habits) ->
        item(key = "h$pos${habits.first().id}${habits.size}") {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                Box(Modifier.size(12.dp).background(Color(SpherePalette.strong(pos)), CircleShape))
                Spacer(Modifier.width(8.dp))
                Text(state.model.sphereTitle(pos).ifBlank { "Сфера ${pos + 1}" }, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                state.spherePercent(pos)?.let { Text("$it%", style = MaterialTheme.typography.labelLarge, color = Color(SpherePalette.strong(pos))) }
            }
        }
        items(habits, key = { it.id }) { h -> HabitRow(h, state, actions, pos, dark) }
    }
}

@Composable
private fun HabitRow(h: HabitEntity, state: UiState, actions: Actions, pos: Int, dark: Boolean) {
    val done = h.id in state.doneToday
    val streak = state.engine.habitStreak(state.today, h.id)
    val (bg, strong) = cellColors(pos, dark)
    Surface(shape = MaterialTheme.shapes.medium, color = if (done) bg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth().clickable { actions.toggle(h.id) }) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(done, { actions.toggle(h.id) }, colors = CheckboxDefaults.colors(checkedColor = strong))
            Column(Modifier.weight(1f)) {
                Text(h.title, style = MaterialTheme.typography.bodyLarge, textDecoration = if (done) TextDecoration.LineThrough else null)
                if (streak.current > 0 || streak.best > 0)
                    Text("🔥 ${streak.current} ${daysWord(streak.current)} подряд · рекорд ${streak.best}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { actions.setFocus(h.id, !h.focus) }) {
                Icon(if (h.focus) Icons.Filled.Star else Icons.Outlined.StarOutline, contentDescription = if (h.focus) "Убрать из фокуса" else "В фокус на сегодня",
                    tint = if (h.focus) Color(0xFFFFB300) else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
