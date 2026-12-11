package com.shamil.goalgrid.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.shamil.goalgrid.data.Ids
import com.shamil.goalgrid.data.Presets

sealed interface EditTarget {
    data object Goal : EditTarget
    data class Sphere(val pos: Int) : EditTarget
    data class Habit(val spherePos: Int, val habitPos: Int) : EditTarget
}

/** Что открыто в увеличенном виде: квадрат сферы или центральный квадрат с целью. */
sealed interface BlockTarget {
    data object Center : BlockTarget
    data class Sphere(val pos: Int) : BlockTarget
}

@Composable
fun cellColors(spherePos: Int, dark: Boolean): Pair<Color, Color> =
    Color(if (dark) SpherePalette.dark(spherePos) else SpherePalette.light(spherePos)) to Color(SpherePalette.strong(spherePos))

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GridScreen(state: UiState, actions: Actions, dark: Boolean, initialBlock: BlockTarget? = null, initialEdit: EditTarget? = null) {
    var block by remember { mutableStateOf(initialBlock) }
    var edit by remember { mutableStateOf(initialEdit) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    val ts = rememberTransformableState { zoom, pan, _ ->
        scale = (scale * zoom).coerceIn(1f, 4f)
        offset = if (scale == 1f) androidx.compose.ui.geometry.Offset.Zero else offset + pan * scale
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
            ProgressRing(state.goalPercent(), 52.dp, 6.dp, fontSize = 12.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(state.model.goal.ifBlank { "Главная цель не задана" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("Сегодня ${state.doneToday.count { it in state.trackedIds }} из ${state.trackedIds.size} · серия ${state.streak.current} ${daysWord(state.streak.current)} · рекорд ${state.streak.best}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(8.dp))
        BoxWithConstraints(
            Modifier.fillMaxWidth().aspectRatio(1f).clipToBounds().clip(RoundedCornerShape(8.dp))
                .border(2.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(8.dp))
                .transformable(ts, lockRotationOnZoomPan = true, canPan = { scale > 1f })
        ) {
            val cell = maxWidth / 9
            Column(Modifier.fillMaxSize().graphicsLayer { scaleX = scale; scaleY = scale; translationX = offset.x; translationY = offset.y }) {
                for (r in 0 until 9) Row(Modifier.fillMaxWidth().weight(1f)) {
                    for (c in 0 until 9) {
                        val info = GridLayout.cell(r, c)
                        val thickR = c % 3 == 2 && c != 8; val thickB = r % 3 == 2 && r != 8
                        Box(Modifier.weight(1f).fillMaxHeight()
                            .padding(end = if (thickR) 2.dp else 0.dp, bottom = if (thickB) 2.dp else 0.dp)) {
                            GridCellFor(info, state, dark, fontSize = if (cell < 48.dp) 7.sp else 9.sp, small = true,
                                onClick = {
                                    when (info) {
                                        is GridLayout.Cell.HabitCell -> {
                                            val h = state.model.habit(info.spherePos, info.habitPos)
                                            if (h == null || h.title.isBlank()) edit = EditTarget.Habit(info.spherePos, info.habitPos) else actions.toggle(h.id)
                                        }
                                        is GridLayout.Cell.SphereCell -> block = BlockTarget.Sphere(info.spherePos)
                                        GridLayout.Cell.Goal -> block = BlockTarget.Center
                                    }
                                },
                                onLongClick = { edit = info.toEdit() })
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text("Тап по привычке — отметить за сегодня. Тап по сфере или цели — открыть квадрат крупно. Долгое нажатие — изменить текст. Два пальца — масштаб.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp))
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = actions.openWizard, Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 8.dp)) {
                Icon(Icons.Outlined.AutoFixHigh, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("Мастер", maxLines = 1)
            }
            OutlinedButton(onClick = actions.shareGrid, Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 8.dp)) {
                Icon(Icons.Filled.Share, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("PNG", maxLines = 1)
            }
            OutlinedButton(onClick = { scale = 1f; offset = androidx.compose.ui.geometry.Offset.Zero }, Modifier.weight(1f), enabled = scale > 1f, contentPadding = PaddingValues(horizontal = 8.dp)) {
                Icon(Icons.Filled.ZoomOutMap, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("1:1", maxLines = 1)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("«${Presets.MOTTO}»", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(8.dp))
    }

    block?.let { b -> BlockDialog(b, state, dark, onDismiss = { block = null }, onToggle = actions.toggle, onEdit = { edit = it }, onOpen = { block = it }) }
    edit?.let { e -> EditDialog(e, state, onDismiss = { edit = null }, actions = actions) }
}

private fun GridLayout.Cell.toEdit(): EditTarget = when (this) {
    GridLayout.Cell.Goal -> EditTarget.Goal
    is GridLayout.Cell.SphereCell -> EditTarget.Sphere(spherePos)
    is GridLayout.Cell.HabitCell -> EditTarget.Habit(spherePos, habitPos)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GridCellFor(info: GridLayout.Cell, state: UiState, dark: Boolean, fontSize: TextUnit, small: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val base = Modifier.fillMaxSize().border(0.5.dp, onSurface.copy(alpha = 0.25f)).combinedClickable(onClick = onClick, onLongClick = onLongClick)
    when (info) {
        GridLayout.Cell.Goal -> {
            val p = state.goalPercent()
            Box(base.background(MaterialTheme.colorScheme.primaryContainer).padding(2.dp), contentAlignment = Alignment.Center) {
                ProgressRing(p, if (small) 40.dp else 96.dp, if (small) 3.dp else 8.dp, label = false, modifier = Modifier.fillMaxSize(0.98f))
                Text(state.model.goal.ifBlank { "Цель" }, fontSize = if (small) fontSize * 0.85f else fontSize, lineHeight = fontSize * 0.95f, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.primary, maxLines = 5, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(if (small) 3.dp else 14.dp))
            }
        }
        is GridLayout.Cell.SphereCell -> {
            val (bg, strong) = cellColors(info.spherePos, dark)
            val p = state.spherePercent(info.spherePos)
            Box(base.background(bg)) {
                if (p != null && p > 0) Box(Modifier.fillMaxWidth().fillMaxHeight(p / 100f).align(Alignment.BottomCenter).background(strong.copy(alpha = 0.45f)))
                Column(Modifier.fillMaxSize().padding(2.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    val st = state.model.sphereTitle(info.spherePos).ifBlank { "Сфера ${info.spherePos + 1}" }
                    val longestWord = st.split(' ').maxOf { it.length }
                    val fs = if (small && longestWord > 10) fontSize * 0.6f else if (small && longestWord > 9) fontSize * 0.72f else if (small && longestWord > 7) fontSize * 0.85f else fontSize
                    Text(st, fontSize = fs, lineHeight = fs * 1.1f,
                        fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis,
                        color = if (state.model.sphereTitle(info.spherePos).isBlank()) onSurface.copy(alpha = 0.4f) else onSurface)
                    if (p != null) Text("$p%", fontSize = fontSize * 0.95f, color = onSurface.copy(alpha = 0.75f))
                }
            }
        }
        is GridLayout.Cell.HabitCell -> {
            val (bg, strong) = cellColors(info.spherePos, dark)
            val h = state.model.habit(info.spherePos, info.habitPos)
            val title = h?.title.orEmpty()
            val done = h != null && title.isNotBlank() && h.id in state.doneToday
            val surface = MaterialTheme.colorScheme.surface
            Box(base.background(if (done) strong else surface), contentAlignment = Alignment.Center) {
                if (title.isBlank()) Text("+", fontSize = fontSize * 1.6f, color = onSurface.copy(alpha = 0.25f))
                else Text(title, fontSize = fontSize, lineHeight = fontSize * 1.1f, textAlign = TextAlign.Center, maxLines = if (small) 4 else 5,
                    overflow = TextOverflow.Ellipsis, color = if (done) Color.White else onSurface, modifier = Modifier.padding(2.dp))
                if (done) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.align(Alignment.TopEnd).size(if (small) 8.dp else 18.dp))
                if (h?.focus == true && state.settings.focusMode) Text("★", fontSize = fontSize, color = if (done) Color.White else bg.let { strong },
                    modifier = Modifier.align(Alignment.TopStart).padding(1.dp))
            }
        }
    }
}

@Composable
fun BlockDialog(target: BlockTarget, state: UiState, dark: Boolean, onDismiss: () -> Unit, onToggle: (Long) -> Unit, onEdit: (EditTarget) -> Unit, onOpen: (BlockTarget) -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(shape = RoundedCornerShape(20.dp), tonalElevation = 6.dp, modifier = Modifier.fillMaxWidth(0.95f)) {
            BlockContent(target, state, dark, onToggle, onEdit, onOpen, onDismiss)
        }
    }
}

@Composable
fun BlockContent(target: BlockTarget, state: UiState, dark: Boolean, onToggle: (Long) -> Unit, onEdit: (EditTarget) -> Unit, onOpen: (BlockTarget) -> Unit, onDismiss: () -> Unit) {
    Column(Modifier.padding(16.dp)) {
        val title = when (target) { BlockTarget.Center -> state.model.goal.ifBlank { "Главная цель" }; is BlockTarget.Sphere -> state.model.sphereTitle(target.pos).ifBlank { "Сфера ${target.pos + 1}" } }
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        val pcts = when (target) {
            BlockTarget.Center -> Triple(state.goalPercent(1), state.goalPercent(7), state.goalPercent(30))
            is BlockTarget.Sphere -> Triple(state.spherePercent(target.pos, 1) ?: 0, state.spherePercent(target.pos, 7) ?: 0, state.spherePercent(target.pos, 30) ?: 0)
        }
        Text("Сегодня ${pcts.first}% · 7 дней ${pcts.second}% · 30 дней ${pcts.third}%", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth().aspectRatio(1f).border(2.dp, MaterialTheme.colorScheme.onSurface)) {
            for (r in 0 until 3) Row(Modifier.weight(1f)) {
                for (c in 0 until 3) Box(Modifier.weight(1f).fillMaxHeight()) {
                    val info: GridLayout.Cell = when (target) {
                        BlockTarget.Center -> if (r == 1 && c == 1) GridLayout.Cell.Goal else GridLayout.Cell.SphereCell(GridLayout.ring(r, c), true)
                        is BlockTarget.Sphere -> if (r == 1 && c == 1) GridLayout.Cell.SphereCell(target.pos, false) else GridLayout.Cell.HabitCell(target.pos, GridLayout.ring(r, c))
                    }
                    GridCellFor(info, state, dark, fontSize = 13.sp, small = false,
                        onClick = {
                            when (info) {
                                is GridLayout.Cell.HabitCell -> {
                                    val h = state.model.habit(info.spherePos, info.habitPos)
                                    if (h == null || h.title.isBlank()) onEdit(EditTarget.Habit(info.spherePos, info.habitPos)) else onToggle(h.id)
                                }
                                is GridLayout.Cell.SphereCell -> if (info.inner) onOpen(BlockTarget.Sphere(info.spherePos)) else onEdit(EditTarget.Sphere(info.spherePos))
                                GridLayout.Cell.Goal -> onEdit(EditTarget.Goal)
                            }
                        },
                        onLongClick = {
                            onEdit(when (info) { GridLayout.Cell.Goal -> EditTarget.Goal; is GridLayout.Cell.SphereCell -> EditTarget.Sphere(info.spherePos); is GridLayout.Cell.HabitCell -> EditTarget.Habit(info.spherePos, info.habitPos) })
                        })
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(if (target is BlockTarget.Center) "Тап по сфере — открыть её квадрат, тап по цели — изменить." else "Тап — отметить за сегодня, долгое нажатие — изменить. Тап по центру — переименовать сферу.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            if (target is BlockTarget.Sphere) TextButton(onClick = { onOpen(BlockTarget.Center) }) { Text("К цели") }
            TextButton(onClick = onDismiss) { Text("Закрыть") }
        }
    }
}

@Composable
fun EditDialog(target: EditTarget, state: UiState, onDismiss: () -> Unit, actions: Actions) {
    val initial = when (target) {
        EditTarget.Goal -> state.model.goal
        is EditTarget.Sphere -> state.model.sphereTitle(target.pos)
        is EditTarget.Habit -> state.model.habit(target.spherePos, target.habitPos)?.title.orEmpty()
    }
    var text by remember(target) { mutableStateOf(initial) }
    val title = when (target) { EditTarget.Goal -> "Главная цель"; is EditTarget.Sphere -> "Сфера ${target.pos + 1}"; is EditTarget.Habit -> "Привычка · ${state.model.sphereTitle(target.spherePos).ifBlank { "сфера ${target.spherePos + 1}" }}" }
    val suggestions: List<String> = when (target) {
        EditTarget.Goal -> listOf(Presets.EXAMPLE_GOAL, "Здоровое тело и ясная голова", "Доход 300 000 в месяц", "Сильная семья")
        is EditTarget.Sphere -> Presets.all.map { it.title }
        is EditTarget.Habit -> Presets.suggestionsFor(state.model.sphereTitle(target.spherePos)).filter { s -> state.model.habitsOf(target.spherePos).none { it.title == s } }
    }
    fun save(v: String) {
        when (target) {
            EditTarget.Goal -> actions.setGoal(v)
            is EditTarget.Sphere -> actions.renameSphere(Ids.sphere(target.pos), v)
            is EditTarget.Habit -> actions.renameHabit(Ids.habit(target.spherePos, target.habitPos), v)
        }
        onDismiss()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(text, { text = it.take(80) }, singleLine = false, maxLines = 3, modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(when (target) { EditTarget.Goal -> "Например: ${Presets.EXAMPLE_GOAL}"; is EditTarget.Sphere -> "Например: Сон"; is EditTarget.Habit -> "Простое действие на каждый день" }) })
                if (suggestions.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("Подсказки", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(suggestions) { s -> SuggestionChip(onClick = { text = s }, label = { Text(s) }) }
                    }
                }
                if (target is EditTarget.Habit) Text("Если очистить привычку, её прошлые отметки перестанут учитываться в процентах.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
            }
        },
        confirmButton = { TextButton(onClick = { save(text) }) { Text("Сохранить") } },
        dismissButton = {
            Row {
                if (initial.isNotBlank()) TextButton(onClick = { save("") }) { Text("Очистить") }
                TextButton(onClick = onDismiss) { Text("Отмена") }
            }
        },
    )
}
