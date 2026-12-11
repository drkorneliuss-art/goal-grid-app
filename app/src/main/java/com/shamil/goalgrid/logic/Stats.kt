package com.shamil.goalgrid.logic

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Номер дня (LocalDate.toEpochDay) для момента времени в указанном часовом поясе. */
object DayClock {
    fun dayOf(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
        Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate().toEpochDay()

    fun today(zone: ZoneId = ZoneId.systemDefault(), nowMillis: Long = System.currentTimeMillis()): Long = dayOf(nowMillis, zone)
    fun date(day: Long): LocalDate = LocalDate.ofEpochDay(day)
}

/**
 * Правило засчитанного дня для серии.
 * ANY — день засчитан, если отмечена хотя бы minHabits привычек (по умолчанию 1).
 * PERCENT — день засчитан, если выполнено не меньше percent % отслеживаемых привычек.
 */
data class StreakRule(val mode: Mode = Mode.ANY, val minHabits: Int = 1, val percent: Int = 50) {
    enum class Mode { ANY, PERCENT }

    fun counts(done: Int, total: Int): Boolean = when (mode) {
        Mode.ANY -> done >= minHabits.coerceAtLeast(1)
        Mode.PERCENT -> total > 0 && done * 100 >= percent.coerceIn(1, 100) * total
    }

    fun describe(): String = when (mode) {
        Mode.ANY -> if (minHabits <= 1) "день засчитан, если отмечена хотя бы 1 привычка" else "день засчитан, если отмечено не меньше $minHabits привычек"
        Mode.PERCENT -> "день засчитан, если выполнено не меньше $percent% привычек"
    }
}

data class Streak(val current: Int, val best: Int)

/** Чистая логика процентов и серий. habitIds — отслеживаемые привычки; marks — пары (habitId, day). */
class StatsEngine(marks: Collection<Pair<Long, Long>>) {
    private val byDay: Map<Long, Set<Long>> = marks.groupBy({ it.second }, { it.first }).mapValues { it.value.toSet() }
    private val byHabit: Map<Long, Set<Long>> = marks.groupBy({ it.first }, { it.second }).mapValues { it.value.toSet() }

    fun doneOn(day: Long, habitIds: Collection<Long>): Int {
        val s = byDay[day] ?: return 0
        return habitIds.count { it in s }
    }

    fun isDone(habitId: Long, day: Long): Boolean = byHabit[habitId]?.contains(day) == true

    /** Процент выполнения 0..100 за день. Нет привычек → 0. */
    fun percentOn(day: Long, habitIds: Collection<Long>): Int = pct(doneOn(day, habitIds), habitIds.size)

    /** Процент за последние n дней, включая today: сумма отметок / (привычки × дни). */
    fun percentLastDays(today: Long, days: Int, habitIds: Collection<Long>): Int {
        if (days <= 0 || habitIds.isEmpty()) return 0
        var done = 0
        for (d in (today - days + 1)..today) done += doneOn(d, habitIds)
        return pct(done, habitIds.size * days)
    }

    /**
     * Серия по общему правилу. Сегодняшний день ещё не закончился: если он пока не засчитан,
     * текущая серия считается до вчера включительно и не обнуляется.
     */
    fun streak(today: Long, habitIds: Collection<Long>, rule: StreakRule): Streak {
        val counted: (Long) -> Boolean = { d -> rule.counts(doneOn(d, habitIds), habitIds.size) }
        return computeStreak(today, byDay.keys, counted)
    }

    /** Серия одной привычки: дни подряд, когда она отмечена. */
    fun habitStreak(today: Long, habitId: Long): Streak {
        val days = byHabit[habitId] ?: return Streak(0, 0)
        return computeStreak(today, days) { it in days }
    }

    private fun computeStreak(today: Long, candidateDays: Set<Long>, counted: (Long) -> Boolean): Streak {
        var cur = 0
        var d = if (counted(today)) today else today - 1
        while (counted(d)) { cur++; d-- }
        var best = 0
        var run = 0
        var prev = Long.MIN_VALUE
        for (day in candidateDays.filter { it <= today }.sorted()) {
            if (!counted(day)) { run = 0; prev = day; continue }
            run = if (prev == day - 1 && run > 0) run + 1 else 1
            prev = day
            if (run > best) best = run
        }
        return Streak(cur, maxOf(best, cur))
    }

    companion object {
        fun pct(done: Int, total: Int): Int = if (total <= 0) 0 else ((done * 100.0) / total + 0.5).toInt().coerceIn(0, 100)
    }
}
