package com.shamil.goalgrid.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shamil.goalgrid.data.AppSettings
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Все действия экранов. По умолчанию пустые — удобно для снимков экранов. */
data class Actions(
    val toggle: (Long) -> Unit = {},
    val setGoal: (String) -> Unit = {},
    val renameSphere: (Long, String) -> Unit = { _, _ -> },
    val renameHabit: (Long, String) -> Unit = { _, _ -> },
    val setFocus: (Long, Boolean) -> Unit = { _, _ -> },
    val fillExample: () -> Unit = {},
    val openWizard: () -> Unit = {},
    val shareGrid: () -> Unit = {},
    val updateSettings: ((AppSettings) -> AppSettings) -> Unit = {},
    val exportJson: () -> Unit = {},
    val importJson: () -> Unit = {},
    val requestNotifications: () -> Unit = {},
    val openExactAlarmSettings: () -> Unit = {},
    val openBatterySettings: () -> Unit = {},
    val openAppSettings: () -> Unit = {},
    val pickTime: () -> Unit = {},
)

val RU: Locale = Locale("ru")
fun formatDay(day: Long, pattern: String = "EEEE, d MMMM"): String =
    LocalDate.ofEpochDay(day).format(DateTimeFormatter.ofPattern(pattern, RU)).replaceFirstChar { it.uppercase(RU) }

fun daysWord(n: Int): String {
    val m10 = n % 10; val m100 = n % 100
    return when {
        m10 == 1 && m100 != 11 -> "день"
        m10 in 2..4 && m100 !in 12..14 -> "дня"
        else -> "дней"
    }
}

@Composable
fun ProgressRing(percent: Int, size: Dp, stroke: Dp = 6.dp, color: Color = MaterialTheme.colorScheme.primary, label: Boolean = true, fontSize: TextUnit = 14.sp, modifier: Modifier = Modifier) {
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val st = Stroke(width = stroke.toPx(), cap = StrokeCap.Round)
            val inset = stroke.toPx() / 2
            val arcSize = androidx.compose.ui.geometry.Size(this.size.width - inset * 2, this.size.height - inset * 2)
            val tl = androidx.compose.ui.geometry.Offset(inset, inset)
            drawArc(track, 0f, 360f, false, topLeft = tl, size = arcSize, style = st)
            if (percent > 0) drawArc(color, -90f, 360f * percent / 100f, false, topLeft = tl, size = arcSize, style = st)
        }
        if (label) Text("$percent%", fontSize = fontSize, fontWeight = FontWeight.Bold)
    }
}
