package com.shamil.goalgrid

import com.shamil.goalgrid.reminders.ReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderTimeTest {
    private val z = ZoneId.of("Asia/Dushanbe")
    private fun at(y: Int, mo: Int, d: Int, h: Int, mi: Int, zone: ZoneId = z) = ZonedDateTime.of(y, mo, d, h, mi, 0, 0, zone).toInstant().toEpochMilli()
    private fun show(ms: Long, zone: ZoneId = z) = Instant.ofEpochMilli(ms).atZone(zone).toLocalDateTime().toString()

    @Test fun laterToday() = assertEquals("2026-12-11T21:00", show(ReminderScheduler.nextTrigger(at(2026, 12, 11, 16, 40), 21, 0, z)))
    @Test fun alreadyPassedGoesTomorrow() = assertEquals("2026-12-12T09:30", show(ReminderScheduler.nextTrigger(at(2026, 12, 11, 16, 40), 9, 30, z)))
    @Test fun exactlyNowGoesTomorrow() = assertEquals("2026-12-12T21:00", show(ReminderScheduler.nextTrigger(at(2026, 12, 11, 21, 0), 21, 0, z)))
    @Test fun acrossYear() = assertEquals("2027-01-01T08:00", show(ReminderScheduler.nextTrigger(at(2026, 12, 31, 23, 59), 8, 0, z)))
    @Test fun dstGapShiftsForward() {
        val berlin = ZoneId.of("Europe/Berlin")
        // 29.03.2026 02:30 не существует в Берлине → 03:30
        assertEquals("2026-03-29T03:30", show(ReminderScheduler.nextTrigger(at(2026, 3, 28, 23, 0, berlin), 2, 30, berlin), berlin))
    }

    @Test fun texts() {
        assertEquals("Заполни сетку: начни с одной привычки.", ReminderScheduler.reminderText(0, 0))
        assertEquals("Отмечено 3 из 8. Посмотри, что ещё успеешь сегодня.", ReminderScheduler.reminderText(3, 8))
    }
}
