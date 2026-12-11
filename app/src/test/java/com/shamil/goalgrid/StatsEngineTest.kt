package com.shamil.goalgrid

import com.shamil.goalgrid.logic.DayClock
import com.shamil.goalgrid.logic.StatsEngine
import com.shamil.goalgrid.logic.StreakRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class StatsEngineTest {
    private val T = LocalDate.of(2026, 12, 11).toEpochDay()
    private val habits = listOf(1L, 2L, 3L, 4L)

    @Test fun percentToday() {
        val e = StatsEngine(listOf(1L to T, 2L to T, 3L to T - 1))
        assertEquals(50, e.percentOn(T, habits))
        assertEquals(25, e.percentOn(T - 1, habits))
        assertEquals(0, e.percentOn(T - 2, habits))
        assertEquals(0, e.percentOn(T, emptyList()))
    }

    @Test fun percentIgnoresUntrackedHabits() {
        val e = StatsEngine(listOf(1L to T, 99L to T))
        assertEquals(25, e.percentOn(T, habits))
        assertEquals(100, e.percentOn(T, listOf(1L)))
    }

    @Test fun percentOverSevenAndThirtyDays() {
        // 7 дней × 4 привычки = 28; отмечено 7 (одна привычка каждый день)
        val e = StatsEngine((0 until 7).map { 1L to T - it })
        assertEquals(25, e.percentLastDays(T, 7, habits))
        // 30 дней: 7 / 120 = 5.8% → 6
        assertEquals(6, e.percentLastDays(T, 30, habits))
        assertEquals(0, e.percentLastDays(T, 0, habits))
    }

    @Test fun roundingAndBounds() {
        assertEquals(33, StatsEngine.pct(1, 3))
        assertEquals(67, StatsEngine.pct(2, 3))
        assertEquals(100, StatsEngine.pct(5, 5))
        assertEquals(0, StatsEngine.pct(1, 0))
    }

    @Test fun streakAnyHabit() {
        val e = StatsEngine(listOf(1L to T, 2L to T - 1, 3L to T - 2, 1L to T - 4, 1L to T - 5, 1L to T - 6, 1L to T - 7))
        val s = e.streak(T, habits, StreakRule())
        assertEquals(3, s.current)
        assertEquals(4, s.best)
    }

    @Test fun todayNotYetMarkedDoesNotBreakStreak() {
        val e = StatsEngine(listOf(1L to T - 1, 1L to T - 2))
        assertEquals(2, e.streak(T, habits, StreakRule()).current)
        // а если пропущен вчерашний день — серия 0
        val e2 = StatsEngine(listOf(1L to T - 2, 1L to T - 3))
        assertEquals(0, e2.streak(T, habits, StreakRule()).current)
        assertEquals(2, e2.streak(T, habits, StreakRule()).best)
    }

    @Test fun streakPercentThreshold() {
        // сегодня 2/4 = 50%, вчера 1/4 = 25%
        val e = StatsEngine(listOf(1L to T, 2L to T, 1L to T - 1))
        assertEquals(1, e.streak(T, habits, StreakRule(StreakRule.Mode.PERCENT, percent = 50)).current)
        assertEquals(2, e.streak(T, habits, StreakRule(StreakRule.Mode.PERCENT, percent = 25)).current)
        assertEquals(0, e.streak(T, habits, StreakRule(StreakRule.Mode.PERCENT, percent = 75)).current)
        assertEquals(1, e.streak(T, habits, StreakRule(StreakRule.Mode.ANY, minHabits = 2)).current)
    }

    @Test fun ruleCounts() {
        assertTrue(StreakRule().counts(1, 64))
        assertFalse(StreakRule().counts(0, 64))
        assertTrue(StreakRule(StreakRule.Mode.PERCENT, percent = 50).counts(32, 64))
        assertFalse(StreakRule(StreakRule.Mode.PERCENT, percent = 50).counts(31, 64))
        assertFalse(StreakRule(StreakRule.Mode.PERCENT, percent = 10).counts(0, 0))
    }

    @Test fun habitStreak() {
        val e = StatsEngine(listOf(5L to T, 5L to T - 1, 5L to T - 2, 5L to T - 5, 6L to T - 1))
        assertEquals(3, e.habitStreak(T, 5L).current)
        assertEquals(3, e.habitStreak(T, 5L).best)
        assertEquals(1, e.habitStreak(T, 6L).current) // сегодня ещё не отмечена, вчера — да
        assertEquals(0, e.habitStreak(T, 7L).current)
    }

    @Test fun futureMarksIgnoredForBest() {
        val e = StatsEngine(listOf(1L to T + 1, 1L to T + 2, 1L to T + 3))
        assertEquals(0, e.streak(T, habits, StreakRule()).best)
    }

    @Test fun dayBoundaryDushanbe() {
        val z = ZoneId.of("Asia/Dushanbe") // UTC+5
        val before = ZonedDateTime.of(2026, 12, 11, 23, 59, 59, 0, z).toInstant().toEpochMilli()
        val after = ZonedDateTime.of(2026, 12, 12, 0, 0, 1, 0, z).toInstant().toEpochMilli()
        assertEquals(T, DayClock.dayOf(before, z))
        assertEquals(T + 1, DayClock.dayOf(after, z))
        // В UTC 23:59 по Душанбе — это ещё 18:59 того же дня, а 00:00:01 — 19:00:01 предыдущего дня
        assertEquals(T, DayClock.dayOf(after, ZoneId.of("UTC")))
    }

    @Test fun sameInstantDifferentZones() {
        val instant = ZonedDateTime.of(2026, 12, 11, 2, 0, 0, 0, ZoneId.of("Asia/Dushanbe")).toInstant().toEpochMilli()
        assertEquals(T, DayClock.dayOf(instant, ZoneId.of("Asia/Dushanbe")))
        assertEquals(T - 1, DayClock.dayOf(instant, ZoneId.of("America/New_York")))
    }

    @Test fun dstDayStillOneDay() {
        val z = ZoneId.of("Europe/Berlin")
        val d1 = ZonedDateTime.of(2026, 3, 28, 12, 0, 0, 0, z).toInstant().toEpochMilli()
        val d2 = ZonedDateTime.of(2026, 3, 29, 23, 30, 0, 0, z).toInstant().toEpochMilli() // день перехода (23 часа)
        assertEquals(1, DayClock.dayOf(d2, z) - DayClock.dayOf(d1, z) - 0)
    }
}
