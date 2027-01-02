package io.github.vlgook.timecharge

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import io.github.vlgook.timecharge.shared.Charge

/** Поточний стан батареї телефона (системний «липкий» broadcast, дозволів не потребує). */
fun Charge.Companion.phone(ctx: Context): Charge? {
    val i = ctx.applicationContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return null
    val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
    return fromBattery(level, scale, i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0))
}
