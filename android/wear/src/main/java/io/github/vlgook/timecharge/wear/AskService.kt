package io.github.vlgook.timecharge.wear

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import java.util.concurrent.TimeUnit

/** Телефон запитав заряд – відповідаємо «рівень|заряджається». Іншої роботи у фоні немає. */
class AskService : WearableListenerService() {
    override fun onMessageReceived(e: MessageEvent) {
        if (e.path == ASK) try { send(this, e.sourceNodeId) } catch (x: Exception) {}
    }

    companion object {
        const val ASK = "/charge/ask"
        const val LEVEL = "/charge/level"

        fun read(ctx: Context): Pair<Int, Boolean>? {
            val i = ctx.applicationContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return null
            val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            if (level < 0 || scale <= 0) return null
            return Pair(level * 100 / scale, i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0)
        }

        fun message(level: Int, charging: Boolean): ByteArray = "$level|${if (charging) 1 else 0}".toByteArray(Charsets.UTF_8)

        /** Не викликати з головного потоку. */
        fun send(ctx: Context, node: String) {
            val (level, charging) = read(ctx) ?: return
            Tasks.await(Wearable.getMessageClient(ctx).sendMessage(node, LEVEL, message(level, charging)), 5, TimeUnit.SECONDS)
        }
    }
}
