package io.github.vlgook.timecharge

import android.content.Context
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import io.github.vlgook.timecharge.shared.Charge
import io.github.vlgook.timecharge.shared.Protocol
import java.util.concurrent.TimeUnit

/** Телефон питає – годинник відповідає. Сам годинник у фоні нічого не робить і батарею не витрачає. */
object WatchLink {
    const val ASK = Protocol.ASK
    const val LEVEL = Protocol.LEVEL
    const val ASK_PHONE = Protocol.ASK_PHONE
    const val PHONE = Protocol.PHONE

    /** Не викликати з головного потоку. Повертає кількість підключених годинників. */
    fun ask(ctx: Context): Int = try {
        val nodes = Tasks.await(Wearable.getNodeClient(ctx).connectedNodes, 4, TimeUnit.SECONDS)
        if (nodes.isNotEmpty()) {
            val client = Wearable.getMessageClient(ctx)
            val tasks = nodes.map { n -> client.sendMessage(n.id, ASK, ByteArray(0)) }
            try { Tasks.await(Tasks.whenAllComplete(tasks), 2, TimeUnit.SECONDS) } catch (_: Exception) {}
        }
        nodes.size
    } catch (_: Exception) {
        0 // годинник не поруч або немає Google Play Services
    }
}

class WatchListener : WearableListenerService() {
    override fun onMessageReceived(e: MessageEvent) {
        if (e.path == WatchLink.ASK_PHONE) return answer(e.sourceNodeId)
        if (e.path != WatchLink.LEVEL) return
        Store.saveWatch(this, Charge.parse(e.data) ?: return)
        TimeChargeWidget.render(this)
    }

    /** Годинник запитав заряд телефона. */
    private fun answer(node: String) {
        val c = Charge.phone(this) ?: return
        try {
            Tasks.await(Wearable.getMessageClient(this).sendMessage(node, WatchLink.PHONE, c.toBytes()), 5, TimeUnit.SECONDS)
        } catch (_: Exception) { /* годинник уже не на зв'язку */ }
    }
}
