package com.shamil.goalgrid.ui

import com.shamil.goalgrid.data.AppSettings
import com.shamil.goalgrid.data.HabitEntity
import com.shamil.goalgrid.data.Ids
import com.shamil.goalgrid.data.SphereEntity
import com.shamil.goalgrid.logic.StatsEngine

/** Геометрия сетки 9×9: 9 квадратов 3×3, центр — цель, вокруг 8 сфер, во внешних квадратах — привычки. */
object GridLayout {
    sealed interface Cell {
        data object Goal : Cell
        /** Сфера: inner = клетка вокруг цели, иначе центр внешнего квадрата. */
        data class SphereCell(val spherePos: Int, val inner: Boolean) : Cell
        data class HabitCell(val spherePos: Int, val habitPos: Int) : Cell
    }

    /** Индекс 0..7 клетки (r, c) квадрата 3×3 без центра, слева направо и сверху вниз. */
    fun ring(r: Int, c: Int): Int { val i = r * 3 + c; require(i != 4) { "центр" }; return if (i > 4) i - 1 else i }
    /** Обратное к ring: позиция 0..7 → (строка, столбец) внутри 3×3. */
    fun ringPos(i: Int): Pair<Int, Int> { val k = if (i >= 4) i + 1 else i; return k / 3 to k % 3 }

    fun cell(row: Int, col: Int): Cell {
        val br = row / 3; val bc = col / 3; val ir = row % 3; val ic = col % 3
        return if (br == 1 && bc == 1) {
            if (ir == 1 && ic == 1) Cell.Goal else Cell.SphereCell(ring(ir, ic), inner = true)
        } else {
            val s = ring(br, bc)
            if (ir == 1 && ic == 1) Cell.SphereCell(s, inner = false) else Cell.HabitCell(s, ring(ir, ic))
        }
    }
}

/** Цвета сфер (ARGB), светлые для фона и насыщенные для выполненных клеток. */
object SpherePalette {
    private val strongColors = longArrayOf(0xFF5C6BC0, 0xFF26A69A, 0xFF66BB6A, 0xFFFFA726, 0xFFAB47BC, 0xFFEF5350, 0xFF8D6E63, 0xFF29B6F6)
    private val lightColors = longArrayOf(0xFFE8EAF6, 0xFFE0F2F1, 0xFFE8F5E9, 0xFFFFF3E0, 0xFFF3E5F5, 0xFFFFEBEE, 0xFFEFEBE9, 0xFFE1F5FE)
    private val darkColors = longArrayOf(0xFF2A2F4F, 0xFF173B37, 0xFF1F3A22, 0xFF4A3314, 0xFF3A2142, 0xFF4A2224, 0xFF3A2E29, 0xFF163947)
    fun strong(i: Int): Int = strongColors[Math.floorMod(i, 8)].toInt()
    fun light(i: Int): Int = lightColors[Math.floorMod(i, 8)].toInt()
    fun dark(i: Int): Int = darkColors[Math.floorMod(i, 8)].toInt()
}

data class GridModel(val goal: String = "", val spheres: List<SphereEntity> = emptyList(), val habits: List<HabitEntity> = emptyList()) {
    private val sphereByPos = spheres.associateBy { it.position }
    private val habitById = habits.associateBy { it.id }
    fun sphere(pos: Int): SphereEntity? = sphereByPos[pos]
    fun sphereTitle(pos: Int): String = sphereByPos[pos]?.title.orEmpty()
    fun habit(spherePos: Int, habitPos: Int): HabitEntity? = habitById[Ids.habit(spherePos, habitPos)]
    fun habitsOf(spherePos: Int): List<HabitEntity> = habits.filter { it.sphereId == Ids.sphere(spherePos) }.sortedBy { it.position }
    fun spherePosOf(h: HabitEntity): Int = (h.sphereId - 1).toInt()
    val filledHabits: List<HabitEntity> get() = habits.filter { it.title.isNotBlank() }
    val isEmpty: Boolean get() = goal.isBlank() && spheres.all { it.title.isBlank() } && habits.all { it.title.isBlank() }
}

/** Всё, что нужно экранам. Вычисляемые поля — чистые функции от данных. */
data class UiState(
    val loaded: Boolean = false,
    val model: GridModel = GridModel(),
    val marks: List<Pair<Long, Long>> = emptyList(),
    val today: Long = 0,
    val settings: AppSettings = AppSettings(),
    val exactAlarms: Boolean = true,
    val notificationsAllowed: Boolean = true,
    val batteryOptimized: Boolean = false,
) {
    val engine: StatsEngine by lazy { StatsEngine(marks) }
    val doneToday: Set<Long> by lazy { marks.filter { it.second == today }.map { it.first }.toSet() }
    private val focusActive: Boolean get() = settings.focusMode && model.filledHabits.any { it.focus }

    /** Привычки, по которым считаются проценты и серия. */
    val tracked: List<HabitEntity> by lazy { model.filledHabits.filter { !focusActive || it.focus } }
    val trackedIds: List<Long> by lazy { tracked.map { it.id } }
    fun trackedIn(spherePos: Int): List<Long> = tracked.filter { model.spherePosOf(it) == spherePos }.map { it.id }

    fun spherePercent(spherePos: Int, days: Int = 1): Int? {
        val ids = trackedIn(spherePos); if (ids.isEmpty()) return null
        return engine.percentLastDays(today, days, ids)
    }
    fun goalPercent(days: Int = 1): Int = engine.percentLastDays(today, days, trackedIds)
    val streak by lazy { engine.streak(today, trackedIds, settings.streakRule) }
}
