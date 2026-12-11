package com.shamil.goalgrid.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

@Composable
fun StatsScreen(state: UiState) {
    val primary = MaterialTheme.colorScheme.primary
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Статистика", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Card {
            Column(Modifier.padding(16.dp)) {
                Text(state.model.goal.ifBlank { "Главная цель" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf("Сегодня" to 1, "7 дней" to 7, "30 дней" to 30).forEach { (label, d) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            ProgressRing(state.goalPercent(d), 76.dp, 8.dp)
                            Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
            }
        }
        Card {
            Column(Modifier.padding(16.dp)) {
                Text("Серия дней", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    BigNumber("🔥 ${state.streak.current}", "текущая")
                    BigNumber("🏆 ${state.streak.best}", "лучшая")
                }
                Text("Правило: ${state.settings.streakRule.describe()}. Пока день не закончился, серия не обнуляется. Правило меняется в настройках.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Card {
            Column(Modifier.padding(16.dp)) {
                Text("Последние 14 дней", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                val days = (state.today - 13..state.today).toList()
                val vals = days.map { state.engine.percentOn(it, state.trackedIds) }
                val track = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                Canvas(Modifier.fillMaxWidth().height(110.dp)) {
                    val w = size.width / days.size
                    vals.forEachIndexed { i, v ->
                        val bw = w * 0.62f; val x = i * w + (w - bw) / 2
                        drawRoundRect(track, Offset(x, 0f), Size(bw, size.height), CornerRadius(6f))
                        val h = size.height * v / 100f
                        if (h > 0) drawRoundRect(primary, Offset(x, size.height - h), Size(bw, h), CornerRadius(6f))
                    }
                }
                Row(Modifier.fillMaxWidth()) {
                    days.forEach { d -> Text(LocalDate.ofEpochDay(d).dayOfMonth.toString(), fontSize = 9.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) }
                }
            }
        }
        Card {
            Column(Modifier.padding(16.dp)) {
                Text("Тепловая карта · 15 недель", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                HeatMap(state, weeks = 15)
            }
        }
        Card {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("По сферам: сегодня / 7 / 30 дней", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                for (pos in 0 until 8) {
                    val title = state.model.sphereTitle(pos).ifBlank { "Сфера ${pos + 1}" }
                    val c = Color(SpherePalette.strong(pos))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(10.dp).background(c, CircleShape)); Spacer(Modifier.width(6.dp))
                            Text(title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            val t = state.spherePercent(pos, 1); val w = state.spherePercent(pos, 7); val m = state.spherePercent(pos, 30)
                            Text(if (t == null) "нет привычек" else "$t% / $w% / $m%", style = MaterialTheme.typography.labelMedium)
                        }
                        Spacer(Modifier.height(3.dp))
                        Bar(state.spherePercent(pos, 7) ?: 0, c)
                    }
                }
            }
        }
        val habitStreaks = state.tracked.map { it to state.engine.habitStreak(state.today, it.id) }.filter { it.second.best > 0 }.sortedByDescending { it.second.current * 1000 + it.second.best }
        Card {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Серии привычек", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (habitStreaks.isEmpty()) Text("Отметь привычки — здесь появятся их серии.", style = MaterialTheme.typography.bodySmall)
                habitStreaks.take(12).forEach { (h, s) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).background(Color(SpherePalette.strong(state.model.spherePosOf(h))), CircleShape)); Spacer(Modifier.width(6.dp))
                        Text(h.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 1)
                        Text("🔥 ${s.current} · 🏆 ${s.best}", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable private fun BigNumber(v: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(v, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable private fun Bar(p: Int, c: Color) {
    Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(c.copy(alpha = 0.15f))) {
        Box(Modifier.fillMaxWidth(p / 100f).fillMaxHeight().background(c))
    }
}

@Composable
fun HeatMap(state: UiState, weeks: Int) {
    val primary = MaterialTheme.colorScheme.primary
    val empty = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    val todayDate = LocalDate.ofEpochDay(state.today)
    val lastMonday = state.today - (todayDate.dayOfWeek.value - 1)
    val start = lastMonday - (weeks - 1) * 7
    Row {
        Column(Modifier.padding(end = 4.dp)) {
            listOf("Пн", "", "Ср", "", "Пт", "", "Вс").forEach { Text(it, fontSize = 9.sp, modifier = Modifier.height(16.dp)) }
        }
        Canvas(Modifier.weight(1f).height(16.dp * 7)) {
            val cw = size.width / weeks; val ch = size.height / 7; val s = minOf(cw, ch) * 0.82f
            for (w in 0 until weeks) for (d in 0 until 7) {
                val day = start + w * 7 + d
                if (day > state.today) continue
                val p = state.engine.percentOn(day, state.trackedIds)
                val col = if (p == 0) empty else primary.copy(alpha = 0.25f + 0.75f * p / 100f)
                drawRoundRect(col, Offset(w * cw + (cw - s) / 2, d * ch + (ch - s) / 2), Size(s, s), CornerRadius(4f))
            }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
        Text("меньше", fontSize = 10.sp); Spacer(Modifier.width(4.dp))
        listOf(0, 25, 50, 75, 100).forEach { p ->
            Box(Modifier.padding(1.dp).size(12.dp).clip(RoundedCornerShape(3.dp)).background(if (p == 0) empty else primary.copy(alpha = 0.25f + 0.75f * p / 100f)))
        }
        Spacer(Modifier.width(4.dp)); Text("больше", fontSize = 10.sp)
    }
}
