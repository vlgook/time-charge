package io.github.vlgook.timecharge.wear

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import io.github.vlgook.timecharge.shared.Charge
import io.github.vlgook.timecharge.shared.Protocol
import java.util.concurrent.TimeUnit

/** Телефон запитав заряд – відповідаємо «рівень|заряджається». Іншої роботи у фоні немає. */
class AskService : WearableListenerService() {
    override fun onMessageReceived(e: MessageEvent) {
        if (e.path == ASK) try { send(this, e.sourceNodeId) } catch (_: Exception) {}
    }

    companion object {
        const val ASK = Protocol.ASK
        const val LEVEL = Protocol.LEVEL

        fun read(ctx: Context): Charge? {
            val i = ctx.applicationContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return null
            val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            return Charge.fromBattery(level, scale, i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0))
        }

        fun message(level: Int, charging: Boolean): ByteArray = Charge(level, charging).toBytes()

        /** Не викликати з головного потоку. */
        fun send(ctx: Context, node: String) {
            val c = read(ctx) ?: return
            Tasks.await(Wearable.getMessageClient(ctx).sendMessage(node, LEVEL, c.toBytes()), 5, TimeUnit.SECONDS)
        }

        /** Попутна асинхронна відправка заряду годинника без блокування викликача. */
        fun sendAsync(ctx: Context, node: String) {
            val c = read(ctx) ?: return
            try { Wearable.getMessageClient(ctx).sendMessage(node, LEVEL, c.toBytes()) } catch (_: Exception) {}
        }
    }
}
