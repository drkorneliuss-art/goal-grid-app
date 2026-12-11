package com.shamil.goalgrid

import com.shamil.goalgrid.data.Presets
import com.shamil.goalgrid.ui.GridLayout
import com.shamil.goalgrid.ui.GridLayout.Cell
import com.shamil.goalgrid.ui.daysWord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GridLayoutTest {
    @Test fun centerIsGoal() = assertEquals(Cell.Goal, GridLayout.cell(4, 4))

    @Test fun innerRingMatchesPost() {
        // Как в посте: Сон слева сверху, Мышление справа, Цифровые привычки справа снизу
        assertEquals(Cell.SphereCell(0, true), GridLayout.cell(3, 3))
        assertEquals(Cell.SphereCell(4, true), GridLayout.cell(4, 5))
        assertEquals(Cell.SphereCell(7, true), GridLayout.cell(5, 5))
    }

    @Test fun outerCentersAreSpheres() {
        assertEquals(Cell.SphereCell(0, false), GridLayout.cell(1, 1))
        assertEquals(Cell.SphereCell(2, false), GridLayout.cell(1, 7))
        assertEquals(Cell.SphereCell(5, false), GridLayout.cell(7, 1))
        assertEquals(Cell.SphereCell(7, false), GridLayout.cell(7, 7))
    }

    @Test fun exactly64UniqueHabits() {
        val habits = (0 until 9).flatMap { r -> (0 until 9).map { c -> GridLayout.cell(r, c) } }.filterIsInstance<Cell.HabitCell>()
        assertEquals(64, habits.size)
        assertEquals(64, habits.toSet().size)
        assertEquals(Cell.HabitCell(0, 0), GridLayout.cell(0, 0))
        assertEquals(Cell.HabitCell(7, 7), GridLayout.cell(8, 8))
    }

    @Test fun ringRoundTrip() { for (i in 0 until 8) { val (r, c) = GridLayout.ringPos(i); assertEquals(i, GridLayout.ring(r, c)) } }

    @Test fun presetsComplete() {
        assertEquals(8, Presets.example.size)
        Presets.all.forEach { assertEquals(it.title, 8, it.habits.size); assertEquals(8, it.habits.toSet().size) }
        assertTrue(Presets.suggestionsFor("сон").contains("Читать перед сном"))
        assertTrue(Presets.suggestionsFor("").isEmpty())
    }

    @Test fun russianPlural() {
        assertEquals("день", daysWord(1)); assertEquals("дня", daysWord(3)); assertEquals("дней", daysWord(5))
        assertEquals("дней", daysWord(11)); assertEquals("день", daysWord(21)); assertEquals("дней", daysWord(14))
    }
}
