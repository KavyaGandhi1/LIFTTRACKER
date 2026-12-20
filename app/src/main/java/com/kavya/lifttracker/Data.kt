package com.kavya.lifttracker

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

enum class Lift(val title: String, val short: String, val defaultTarget: Float, val prefix: String) {
    PULLUPS("Weighted Pull-Ups", "PULL-UPS", 30f, "+"),
    DIPS("Weighted Dips", "DIPS", 40f, "+"),
    TRAP("Trap Bar Deadlift", "TRAP BAR", 120f, "")
}

data class SetLog(val id: Long, val lift: Lift, val weight: Float, val reps: Int, val time: Long)

/** One lift's best set plus its target. Shared by the widget and the app. */
data class LiftSnap(val lift: Lift, val best: SetLog?, val target: Float) {
    val frac: Float
        get() {
            val b = best ?: return 0f
            return if (target <= 0f) 0f else (b.weight / target).coerceIn(0f, 1f)
        }
}

fun fmt(v: Float): String =
    if (v % 1f == 0f) v.toInt().toString() else String.format(Locale.US, "%.1f", v)

fun SetLog.label(): String = "${lift.prefix}${fmt(weight)} kg × $reps"

class LiftStore(context: Context) {
    private val prefs =
        context.applicationContext.getSharedPreferences("lift_store", Context.MODE_PRIVATE)

    fun allLogs(): List<SetLog> {
        val arr = JSONArray(prefs.getString("logs", "[]") ?: "[]")
        val out = ArrayList<SetLog>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val lift = runCatching { Lift.valueOf(o.getString("lift")) }.getOrNull() ?: continue
            out.add(
                SetLog(
                    o.getLong("id"), lift,
                    o.getDouble("weight").toFloat(), o.getInt("reps"), o.getLong("time")
                )
            )
        }
        return out
    }

    private fun save(list: List<SetLog>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject()
                    .put("id", it.id)
                    .put("lift", it.lift.name)
                    .put("weight", it.weight.toDouble())
                    .put("reps", it.reps)
                    .put("time", it.time)
            )
        }
        prefs.edit().putString("logs", arr.toString()).apply()
    }

    fun logs(lift: Lift): List<SetLog> =
        allLogs().filter { it.lift == lift }.sortedBy { it.time }

    fun addSet(lift: Lift, weight: Float, reps: Int) {
        val now = System.currentTimeMillis()
        save(allLogs() + SetLog(now, lift, weight, reps, now))
    }

    fun deleteSet(id: Long) {
        save(allLogs().filter { it.id != id })
    }

    fun target(lift: Lift): Float = prefs.getFloat("target_${lift.name}", lift.defaultTarget)

    fun setTarget(lift: Lift, value: Float) {
        prefs.edit().putFloat("target_${lift.name}", value).apply()
    }

    fun bestSet(lift: Lift): SetLog? =
        logs(lift).maxWithOrNull(compareBy<SetLog>({ it.weight }, { it.time }))

    fun snap(lift: Lift) = LiftSnap(lift, bestSet(lift), target(lift))

    fun lastLoggedLift(): Lift = allLogs().maxByOrNull { it.time }?.lift ?: Lift.TRAP
}
