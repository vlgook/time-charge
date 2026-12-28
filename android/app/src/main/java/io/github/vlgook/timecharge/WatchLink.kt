package io.github.vlgook.timecharge

import android.content.Context
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import java.util.concurrent.TimeUnit

/** Телефон питає – годинник відповідає. Сам годинник у фоні нічого не робить і батарею не витрачає. */
object WatchLink {
    const val ASK = "/charge/ask"
    const val LEVEL = "/charge/level"

    /** Не викликати з головного потоку. Повертає кількість підключених годинників. */
    fun ask(ctx: Context): Int = try {
        val nodes = Tasks.await(Wearable.getNodeClient(ctx).connectedNodes, 4, TimeUnit.SECONDS)
        for (n in nodes) Tasks.await(Wearable.getMessageClient(ctx).sendMessage(n.id, ASK, ByteArray(0)), 2, TimeUnit.SECONDS)
        nodes.size
    } catch (e: Exception) {
        0 // годинник не поруч або немає Google Play Services
    }
}

class WatchListener : WearableListenerService() {
    override fun onMessageReceived(e: MessageEvent) {
        if (e.path != WatchLink.LEVEL) return
        val parts = String(e.data, Charsets.UTF_8).split("|")
        val level = parts[0].toIntOrNull() ?: return
        if (level !in 0..100) return
        Store.saveWatch(this, Charge(level, parts.getOrNull(1) == "1"))
        TimeChargeWidget.render(this)
    }
}
