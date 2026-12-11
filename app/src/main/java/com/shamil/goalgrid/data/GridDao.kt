package com.shamil.goalgrid.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface GridDao {
    @Query("SELECT * FROM goal WHERE id = 1") fun goal(): Flow<GoalEntity?>
    @Query("SELECT * FROM sphere ORDER BY position") fun spheres(): Flow<List<SphereEntity>>
    @Query("SELECT * FROM habit ORDER BY sphereId, position") fun habits(): Flow<List<HabitEntity>>
    @Query("SELECT * FROM mark ORDER BY day") fun marks(): Flow<List<MarkEntity>>

    @Query("SELECT * FROM goal WHERE id = 1") suspend fun goalNow(): GoalEntity?
    @Query("SELECT * FROM sphere ORDER BY position") suspend fun spheresNow(): List<SphereEntity>
    @Query("SELECT * FROM habit ORDER BY sphereId, position") suspend fun habitsNow(): List<HabitEntity>
    @Query("SELECT * FROM mark ORDER BY day") suspend fun allMarks(): List<MarkEntity>
    @Query("SELECT * FROM mark WHERE day = :day") suspend fun marksOn(day: Long): List<MarkEntity>
    @Query("SELECT COUNT(*) FROM sphere") suspend fun sphereCount(): Int
    @Query("SELECT COUNT(*) FROM habit") suspend fun habitCount(): Int

    @Upsert suspend fun upsertGoal(g: GoalEntity)
    @Upsert suspend fun upsertSpheres(s: List<SphereEntity>)
    @Upsert suspend fun upsertHabits(h: List<HabitEntity>)
    @Query("UPDATE sphere SET title = :title WHERE id = :id") suspend fun renameSphere(id: Long, title: String)
    @Query("UPDATE habit SET title = :title WHERE id = :id") suspend fun renameHabit(id: Long, title: String)
    @Query("UPDATE habit SET focus = :focus WHERE id = :id") suspend fun setFocus(id: Long, focus: Boolean)
    @Query("UPDATE habit SET focus = 0") suspend fun clearFocus()

    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertMark(m: MarkEntity): Long
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertMarks(m: List<MarkEntity>)
    @Query("DELETE FROM mark WHERE habitId = :habitId AND day = :day") suspend fun deleteMark(habitId: Long, day: Long): Int
    @Query("DELETE FROM mark") suspend fun deleteAllMarks()

    /** Переключает отметку и возвращает новое состояние (true = отмечено). */
    @Transaction
    suspend fun toggleMark(habitId: Long, day: Long): Boolean {
        if (deleteMark(habitId, day) > 0) return false
        insertMark(MarkEntity(habitId, day))
        return true
    }

    /** Создаёт пустую раскладку 1 цель + 8 сфер + 64 привычки, если её ещё нет. */
    @Transaction
    suspend fun ensureLayout() {
        if (goalNow() == null) upsertGoal(GoalEntity())
        if (sphereCount() < 8) {
            val existing = spheresNow().map { it.position }.toSet()
            upsertSpheres((0 until 8).filter { it !in existing }.map { SphereEntity(Ids.sphere(it), it) })
        }
        if (habitCount() < 64) {
            val have = habitsNow().map { it.id }.toSet()
            upsertHabits((0 until 8).flatMap { s -> (0 until 8).map { h -> HabitEntity(Ids.habit(s, h), Ids.sphere(s), h) } }.filter { it.id !in have })
        }
    }

    /** Полная замена данных (импорт резервной копии). */
    @Transaction
    suspend fun replaceAll(goal: GoalEntity, spheres: List<SphereEntity>, habits: List<HabitEntity>, marks: List<MarkEntity>) {
        deleteAllMarks()
        upsertGoal(goal)
        upsertSpheres(spheres)
        upsertHabits(habits)
        insertMarks(marks)
    }
}
