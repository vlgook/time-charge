package io.github.vlgook.timecharge.wear

import android.content.Context
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.MessageClient
import com.google.android.gms.wearable.Wearable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Питає телефон про його заряд і пам'ятає останню відповідь. */
object PhoneLink {
    const val ASK_PHONE = "/charge/phone-ask"
    const val PHONE = "/charge/phone-level"

    enum class Result { OK, NO_PHONE, NO_ANSWER }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("timecharge", Context.MODE_PRIVATE)

    fun save(ctx: Context, l: RingsView.Level) = prefs(ctx).edit().putInt("level", l.level)
        .putBoolean("charging", l.charging).putLong("at", System.currentTimeMillis()).apply()

    fun last(ctx: Context): RingsView.Level? {
        val p = prefs(ctx)
        return if (p.contains("level")) RingsView.Level(p.getInt("level", 0), p.getBoolean("charging", false)) else null
    }

    fun at(ctx: Context): Long = prefs(ctx).getLong("at", 0)

    fun parse(data: ByteArray): RingsView.Level? {
        val parts = String(data, Charsets.UTF_8).split("|")
        val level = parts[0].toIntOrNull() ?: return null
        return if (level in 0..100) RingsView.Level(level, parts.getOrNull(1) == "1") else null
    }

    /** Чекає на відповідь до 5 секунд. Не викликати з головного потоку. */
    fun fetch(ctx: Context): Result {
        val client = Wearable.getMessageClient(ctx)
        val got = CountDownLatch(1)
        val listener = MessageClient.OnMessageReceivedListener { e ->
            if (e.path == PHONE) parse(e.data)?.let { save(ctx, it); got.countDown() }
        }
        return try {
            Tasks.await(client.addListener(listener), 2, TimeUnit.SECONDS)
            val nodes = Tasks.await(Wearable.getNodeClient(ctx).connectedNodes, 2, TimeUnit.SECONDS)
            if (nodes.isEmpty()) return Result.NO_PHONE
            for (n in nodes) client.sendMessage(n.id, ASK_PHONE, ByteArray(0))
            if (got.await(5, TimeUnit.SECONDS)) Result.OK else Result.NO_ANSWER
        } catch (e: Exception) {
            Result.NO_ANSWER
        } finally {
            client.removeListener(listener)
        }
    }
}
