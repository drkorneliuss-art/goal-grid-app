package com.shamil.goalgrid.data

import android.content.Context

class Repository(val dao: GridDao) {
    suspend fun init() = dao.ensureLayout()
    suspend fun setGoal(title: String) = dao.upsertGoal(GoalEntity(1, title.trim()))
    suspend fun renameSphere(id: Long, title: String) = dao.renameSphere(id, title.trim())
    suspend fun renameHabit(id: Long, title: String) = dao.renameHabit(id, title.trim())
    suspend fun toggle(habitId: Long, day: Long) = dao.toggleMark(habitId, day)
    suspend fun setFocus(id: Long, focus: Boolean) = dao.setFocus(id, focus)

    /** Заполняет пустые клетки примером из поста (не затирает уже введённое). */
    suspend fun fillExample() {
        dao.ensureLayout()
        if (dao.goalNow()?.title.isNullOrBlank()) setGoal(Presets.EXAMPLE_GOAL)
        val spheres = dao.spheresNow()
        val habits = dao.habitsNow()
        spheres.forEach { s ->
            val preset = Presets.example[s.position]
            val title = s.title.ifBlank { preset.title }
            if (s.title.isBlank()) dao.renameSphere(s.id, title)
            val sugg = Presets.suggestionsFor(title).ifEmpty { preset.habits }
            habits.filter { it.sphereId == s.id && it.title.isBlank() }.forEach { h -> dao.renameHabit(h.id, sugg.getOrElse(h.position) { "" }) }
        }
    }

    suspend fun snapshot() = Backup.Snapshot(dao.goalNow() ?: GoalEntity(), dao.spheresNow(), dao.habitsNow(), dao.allMarks())
    suspend fun restore(s: Backup.Snapshot) = dao.replaceAll(s.goal, s.spheres, s.habits, s.marks)

    companion object {
        fun get(context: Context) = Repository(AppDatabase.get(context).dao())
    }
}
