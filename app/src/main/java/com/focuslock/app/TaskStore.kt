package com.focuslock.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Saves tasks and the active session in SharedPreferences (small, fast, offline). */
object TaskStore {
    private const val PREFS = "focuslock"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun loadTasks(ctx: Context): MutableList<Task> {
        val raw = prefs(ctx).getString("tasks", "[]") ?: "[]"
        val arr = JSONArray(raw)
        val out = mutableListOf<Task>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val apps = o.getJSONArray("apps")
            val set = (0 until apps.length()).map { apps.getString(it) }.toSet()
            out += Task(o.getInt("id"), o.getString("name"), o.getInt("hour"),
                o.getInt("minute"), o.getInt("minutes"), set)
        }
        return out
    }

    fun saveTasks(ctx: Context, tasks: List<Task>) {
        val arr = JSONArray()
        tasks.forEach { t ->
            arr.put(JSONObject()
                .put("id", t.id)
                .put("name", t.name)
                .put("hour", t.hour)
                .put("minute", t.minute)
                .put("minutes", t.minutes)
                .put("apps", JSONArray(t.apps.toList())))
        }
        prefs(ctx).edit().putString("tasks", arr.toString()).apply()
    }

    fun getTask(ctx: Context, id: Int): Task? = loadTasks(ctx).firstOrNull { it.id == id }

    fun setActive(ctx: Context, taskId: Int, endMs: Long) {
        prefs(ctx).edit().putInt("active_id", taskId).putLong("active_end", endMs).apply()
    }

    fun clearActive(ctx: Context) {
        prefs(ctx).edit().remove("active_id").putLong("active_end", 0L).apply()
    }

    fun activeEnd(ctx: Context): Long = prefs(ctx).getLong("active_end", 0L)

    fun isActive(ctx: Context): Boolean = System.currentTimeMillis() < activeEnd(ctx)

    fun activeApps(ctx: Context): Set<String> {
        val id = prefs(ctx).getInt("active_id", -1)
        return getTask(ctx, id)?.apps ?: emptySet()
    }

    fun activeName(ctx: Context): String {
        val id = prefs(ctx).getInt("active_id", -1)
        return getTask(ctx, id)?.name ?: "Focus session"
    }

    fun fmt(ms: Long): String {
        val s = (ms / 1000).coerceAtLeast(0)
        return "%02d:%02d".format(s / 60, s % 60)
    }
}
