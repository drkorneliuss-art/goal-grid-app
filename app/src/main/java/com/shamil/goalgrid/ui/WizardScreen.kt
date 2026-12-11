package com.shamil.goalgrid.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shamil.goalgrid.data.Ids
import com.shamil.goalgrid.data.Presets

/** Шаги мастера: 0 — вступление, 1 — цель, 2 — сферы, 3..10 — привычки сфер 1..8, 11 — «начни с одной». */
object WizardSteps {
    const val INTRO = 0; const val GOAL = 1; const val SPHERES = 2; const val FOCUS = 11; const val COUNT = 12
    fun habitsStep(spherePos: Int) = 3 + spherePos
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WizardScreen(state: UiState, step: Int, actions: Actions, onStep: (Int) -> Unit, onFinish: () -> Unit) {
    val m = state.model
    // Черновики текущего шага; сохраняются в базу при переходе
    val goalDraft = remember(step) { mutableStateOf(m.goal) }
    val sphereDrafts = remember(step) { (0 until 8).map { mutableStateOf(m.sphereTitle(it)) } }
    val habitPos = step - 3
    val habitDrafts = remember(step) { (0 until 8).map { i -> mutableStateOf(if (habitPos in 0..7) m.habit(habitPos, i)?.title.orEmpty() else "") } }

    fun saveStep() {
        when (step) {
            WizardSteps.GOAL -> if (goalDraft.value != m.goal) actions.setGoal(goalDraft.value)
            WizardSteps.SPHERES -> sphereDrafts.forEachIndexed { i, d -> if (d.value != m.sphereTitle(i)) actions.renameSphere(Ids.sphere(i), d.value) }
            in 3..10 -> habitDrafts.forEachIndexed { i, d -> if (d.value != m.habit(habitPos, i)?.title.orEmpty()) actions.renameHabit(Ids.habit(habitPos, i), d.value) }
        }
    }
    fun go(to: Int) { saveStep(); if (to >= WizardSteps.COUNT) onFinish() else onStep(to.coerceAtLeast(0)) }

    Column(Modifier.fillMaxSize()) {
        LinearProgressIndicator(progress = { (step + 1f) / WizardSteps.COUNT }, Modifier.fillMaxWidth())
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Шаг ${step + 1} из ${WizardSteps.COUNT}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            when (step) {
                WizardSteps.INTRO -> {
                    Text("Японская сетка целей 9 × 9", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Метод, которым школьник Сёхэй Отани расписал свою мечту. Одна большая цель превращается в 64 простых действия.")
                    Text("1. В центр — главная цель.\n2. Вокруг — 8 сфер, от которых она зависит.\n3. Для каждой сферы — 8 простых привычек, которые зависят только от тебя.\n4. Каждый день отмечай, что сделал. Начни с одной привычки.")
                    Text("«${Presets.MOTTO}»", fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
                    OutlinedButton(onClick = { actions.fillExample(); onFinish() }, Modifier.fillMaxWidth()) { Text("Заполнить примером из поста и закончить") }
                }
                WizardSteps.GOAL -> {
                    Text("Главная цель", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Чего ты хочешь достичь? Например, к концу 2027 года.")
                    OutlinedTextField(goalDraft.value, { goalDraft.value = it.take(80) }, Modifier.fillMaxWidth(), label = { Text("Цель") }, placeholder = { Text(Presets.EXAMPLE_GOAL) })
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(Presets.EXAMPLE_GOAL, "Здоровое тело и ясная голова", "Доход 300 000 в месяц", "Сильная семья").forEach { s ->
                            SuggestionChip(onClick = { goalDraft.value = s }, label = { Text(s) })
                        }
                    }
                }
                WizardSteps.SPHERES -> {
                    Text("8 сфер жизни", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Что нужно улучшить, чтобы достичь цели? Нажми на готовую сферу — она встанет в первую пустую клетку.")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Presets.all.forEach { p ->
                            val used = sphereDrafts.any { it.value.equals(p.title, true) }
                            FilterChip(selected = used, onClick = {
                                if (used) sphereDrafts.firstOrNull { it.value.equals(p.title, true) }?.value = ""
                                else sphereDrafts.firstOrNull { it.value.isBlank() }?.value = p.title
                            }, label = { Text(p.title) })
                        }
                    }
                    TextButton(onClick = { sphereDrafts.forEachIndexed { i, d -> if (d.value.isBlank()) d.value = Presets.example[i].title } }) { Text("Взять 8 сфер из поста") }
                    sphereDrafts.forEachIndexed { i, d ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(14.dp).background(Color(SpherePalette.strong(i)), CircleShape)); Spacer(Modifier.width(8.dp))
                            OutlinedTextField(d.value, { d.value = it.take(40) }, Modifier.weight(1f), singleLine = true, label = { Text("Сфера ${i + 1}") })
                        }
                    }
                }
                in 3..10 -> {
                    val sphereTitle = m.sphereTitle(habitPos).ifBlank { "Сфера ${habitPos + 1}" }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(16.dp).background(Color(SpherePalette.strong(habitPos)), CircleShape)); Spacer(Modifier.width(8.dp))
                        Text("$sphereTitle: 8 привычек", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    }
                    Text("Простые действия, которые зависят от тебя и которые можно делать каждый день.")
                    val sugg = Presets.suggestionsFor(m.sphereTitle(habitPos))
                    if (sugg.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            sugg.forEach { s ->
                                val used = habitDrafts.any { it.value == s }
                                FilterChip(selected = used, onClick = {
                                    if (used) habitDrafts.first { it.value == s }.value = ""
                                    else habitDrafts.firstOrNull { it.value.isBlank() }?.value = s
                                }, label = { Text(s) })
                            }
                        }
                        TextButton(onClick = { var k = 0; habitDrafts.forEach { d -> if (d.value.isBlank()) { while (k < sugg.size && habitDrafts.any { it.value == sugg[k] }) k++; if (k < sugg.size) d.value = sugg[k] } } }) {
                            Text("Заполнить подсказками")
                        }
                    } else Text("Для этой сферы нет готовых подсказок — впиши свои.", style = MaterialTheme.typography.bodySmall)
                    habitDrafts.forEachIndexed { i, d ->
                        OutlinedTextField(d.value, { d.value = it.take(60) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Привычка ${i + 1}") })
                    }
                }
                WizardSteps.FOCUS -> {
                    Text("Начни с одной", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Выбери одну привычку, которую готов повторять уже завтра. Можно выбрать несколько — они будут отмечены ★. Режим фокуса включается на экране «Сегодня».")
                    val filled = m.filledHabits
                    if (filled.isEmpty()) Text("Привычки пока не заполнены — можно вернуться позже.", color = MaterialTheme.colorScheme.error)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        filled.forEach { h ->
                            FilterChip(selected = h.focus, onClick = { actions.setFocus(h.id, !h.focus) }, label = { Text(h.title) },
                                leadingIcon = { Box(Modifier.size(10.dp).background(Color(SpherePalette.strong(m.spherePosOf(h))), CircleShape)) })
                        }
                    }
                }
            }
        }
        HorizontalDivider()
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { go(step - 1) }, enabled = step > 0) { Text("Назад") }
            Spacer(Modifier.weight(1f))
            if (step in 1..10) TextButton(onClick = { onStep(step + 1) }) { Text("Пропустить") }
            Spacer(Modifier.width(4.dp))
            Button(onClick = { go(step + 1) }) { Text(if (step == WizardSteps.FOCUS) "Готово" else "Далее") }
        }
        TextButton(onClick = { saveStep(); onFinish() }, Modifier.align(Alignment.CenterHorizontally).padding(bottom = 4.dp)) { Text("Закончить позже — продолжить можно из «Сетки»") }
    }
}
