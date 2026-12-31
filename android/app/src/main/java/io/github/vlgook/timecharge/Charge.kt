package io.github.vlgook.timecharge

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager

data class Charge(val level: Int, val charging: Boolean) {
    /** Повідомлення для годинника: «рівень|заряджається». Формат спільний з уже встановленими версіями. */
    fun toBytes(): ByteArray = "$level|${if (charging) 1 else 0}".toByteArray(Charsets.UTF_8)

    companion object {
        /** Відповідь годинника або null, якщо вона зіпсована. */
        fun parse(data: ByteArray): Charge? {
            val parts = String(data, Charsets.UTF_8).split("|")
            val level = parts[0].toIntOrNull() ?: return null
            return if (level in 0..100) Charge(level, parts.getOrNull(1) == "1") else null
        }

        /** Поточний стан батареї телефона (системний «липкий» broadcast, дозволів не потребує). */
        fun phone(ctx: Context): Charge? {
            val i = ctx.applicationContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return null
            val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            if (level < 0 || scale <= 0) return null
            return Charge(level * 100 / scale, i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0)
        }
    }
}
