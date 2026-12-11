package com.shamil.goalgrid.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Главная цель в центре сетки. Всегда одна строка с id = 1. */
@Entity(tableName = "goal")
data class GoalEntity(
    @PrimaryKey val id: Int = 1,
    val title: String = "",
)

/** Сфера жизни: 8 штук, позиции 0..7 (слева направо, сверху вниз вокруг центра). */
@Entity(tableName = "sphere", indices = [Index(value = ["position"], unique = true)])
data class SphereEntity(
    @PrimaryKey val id: Long,
    val position: Int,
    val title: String = "",
    val colorIndex: Int = position,
)

/** Привычка: 8 на сферу, всего 64. Пустое название означает незаполненную клетку. */
@Entity(
    tableName = "habit",
    foreignKeys = [ForeignKey(entity = SphereEntity::class, parentColumns = ["id"], childColumns = ["sphereId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("sphereId"), Index(value = ["sphereId", "position"], unique = true)],
)
data class HabitEntity(
    @PrimaryKey val id: Long,
    val sphereId: Long,
    val position: Int,
    val title: String = "",
    /** Привычка выбрана «на сегодня» (режим «начни с одной»). */
    val focus: Boolean = false,
)

/** Отметка выполнения привычки за день. day = LocalDate.toEpochDay() в часовом поясе телефона. */
@Entity(
    tableName = "mark",
    primaryKeys = ["habitId", "day"],
    foreignKeys = [ForeignKey(entity = HabitEntity::class, parentColumns = ["id"], childColumns = ["habitId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("day")],
)
data class MarkEntity(
    val habitId: Long,
    val day: Long,
    val markedAt: Long = System.currentTimeMillis(),
)

/** Фиксированная раскладка id: сфера s → id s+1, привычка h сферы s → id 100 + s*8 + h. */
object Ids {
    fun sphere(pos: Int): Long = pos + 1L
    fun habit(spherePos: Int, habitPos: Int): Long = 100L + spherePos * 8 + habitPos
}
