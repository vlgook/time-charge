package io.github.vlgook.timecharge

import android.content.Context
import io.github.vlgook.timecharge.shared.Charge
import io.github.vlgook.timecharge.shared.Levels

/** Останній відомий заряд годинника і вигляд віджета. */
object Store {
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("timecharge", Context.MODE_PRIVATE)

    fun saveWatch(ctx: Context, c: Charge) {
        prefs(ctx).edit().putInt("level", c.level).putBoolean("charging", c.charging)
            .putLong("at", System.currentTimeMillis()).apply()
    }

    fun watch(ctx: Context): Charge? {
        val p = prefs(ctx)
        return if (p.contains("level")) Charge(p.getInt("level", 0), p.getBoolean("charging", false)) else null
    }

    fun watchAt(ctx: Context): Long = prefs(ctx).getLong("at", 0)
    fun watchStale(ctx: Context): Boolean = Levels.stale(System.currentTimeMillis(), watchAt(ctx))

    fun setBackgroundAt(ctx: Context) = prefs(ctx).edit().putLong("bg", System.currentTimeMillis()).apply()
    fun backgroundAt(ctx: Context): Long = prefs(ctx).getLong("bg", 0)

    fun clear(ctx: Context): Boolean = prefs(ctx).getBoolean("clear", false)
    fun setClear(ctx: Context, on: Boolean) = prefs(ctx).edit().putBoolean("clear", on).apply()
}
