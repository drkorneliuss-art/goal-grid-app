package com.shamil.goalgrid.data

import org.json.JSONArray
import org.json.JSONObject

/** Резервная копия в JSON (формат версии 1). */
object Backup {
    data class Snapshot(val goal: GoalEntity, val spheres: List<SphereEntity>, val habits: List<HabitEntity>, val marks: List<MarkEntity>)

    fun toJson(s: Snapshot): String {
        val root = JSONObject()
        root.put("format", "goal-grid-backup")
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("goal", s.goal.title)
        root.put("spheres", JSONArray().apply {
            s.spheres.sortedBy { it.position }.forEach { sp ->
                put(JSONObject().put("position", sp.position).put("title", sp.title).put("color", sp.colorIndex).put("habits", JSONArray().apply {
                    s.habits.filter { it.sphereId == sp.id }.sortedBy { it.position }.forEach { h ->
                        put(JSONObject().put("position", h.position).put("title", h.title).put("focus", h.focus).put("days", JSONArray().apply {
                            s.marks.filter { it.habitId == h.id }.sortedBy { it.day }.forEach { put(it.day) }
                        }))
                    }
                }))
            }
        })
        return root.toString(2)
    }

    /** Разбирает JSON. Бросает IllegalArgumentException, если файл не похож на резервную копию. */
    fun fromJson(text: String): Snapshot {
        val root = try { JSONObject(text) } catch (e: Exception) { throw IllegalArgumentException("Файл не является JSON") }
        require(root.optString("format") == "goal-grid-backup") { "Это не резервная копия «Сетки целей»" }
        val goal = GoalEntity(1, root.optString("goal"))
        val spheres = mutableListOf<SphereEntity>()
        val habits = mutableListOf<HabitEntity>()
        val marks = mutableListOf<MarkEntity>()
        val arr = root.getJSONArray("spheres")
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val pos = o.getInt("position")
            require(pos in 0..7) { "Неверная позиция сферы: $pos" }
            spheres += SphereEntity(Ids.sphere(pos), pos, o.optString("title"), o.optInt("color", pos))
            val ha = o.optJSONArray("habits") ?: JSONArray()
            for (j in 0 until ha.length()) {
                val h = ha.getJSONObject(j)
                val hp = h.getInt("position")
                require(hp in 0..7) { "Неверная позиция привычки: $hp" }
                val id = Ids.habit(pos, hp)
                habits += HabitEntity(id, Ids.sphere(pos), hp, h.optString("title"), h.optBoolean("focus"))
                val days = h.optJSONArray("days") ?: JSONArray()
                for (k in 0 until days.length()) marks += MarkEntity(id, days.getLong(k))
            }
        }
        // Недостающие клетки дополняем пустыми
        for (p in 0 until 8) if (spheres.none { it.position == p }) spheres += SphereEntity(Ids.sphere(p), p)
        for (p in 0 until 8) for (h in 0 until 8) if (habits.none { it.id == Ids.habit(p, h) }) habits += HabitEntity(Ids.habit(p, h), Ids.sphere(p), h)
        return Snapshot(goal, spheres.sortedBy { it.position }, habits.sortedBy { it.id }, marks)
    }
}
