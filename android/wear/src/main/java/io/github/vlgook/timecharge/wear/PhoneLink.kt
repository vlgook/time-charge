package io.github.vlgook.timecharge.wear

import android.content.Context
import androidx.wear.tiles.TileService
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.MessageClient
import com.google.android.gms.wearable.Wearable
import io.github.vlgook.timecharge.shared.Charge
import io.github.vlgook.timecharge.shared.Protocol
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

/** Питає телефон про його заряд і пам'ятає останню відповідь. */
object PhoneLink {
    const val ASK_PHONE = Protocol.ASK_PHONE
    const val PHONE = Protocol.PHONE

    enum class Result { OK, NO_PHONE, NO_ANSWER }

    private class InFlight {
        val done = CountDownLatch(1)
        val result = AtomicReference(Result.NO_ANSWER)
    }

    private val lock = Any()
    private var activeFetch: InFlight? = null

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("timecharge", Context.MODE_PRIVATE)

    fun save(ctx: Context, c: Charge) = prefs(ctx).edit().putInt("level", c.level)
        .putBoolean("charging", c.charging).putLong("at", System.currentTimeMillis()).apply()

    fun last(ctx: Context): Charge? {
        val p = prefs(ctx)
        return if (p.contains("level")) Charge(p.getInt("level", 0), p.getBoolean("charging", false)) else null
    }

    fun at(ctx: Context): Long = prefs(ctx).getLong("at", 0)

    fun parse(data: ByteArray): Charge? = Charge.parse(data)

    /** Просить систему перемалювати плитку після оновлення даних із застосунку годинника. */
    fun notifyTile(ctx: Context) {
        try { TileService.getUpdater(ctx.applicationContext).requestUpdate(ChargeTile::class.java) } catch (_: Exception) {}
    }

    /**
     * Чекає на відповідь до 4 секунд і попутно надсилає телефону заряд годинника.
     * Одночасні виклики об'єднуються в один запит. Не викликати з головного потоку.
     */
    fun fetch(ctx: Context): Result {
        val existing: InFlight?
        val owned: InFlight?
        synchronized(lock) {
            if (activeFetch != null) {
                existing = activeFetch
                owned = null
            } else {
                existing = null
                owned = InFlight().also { activeFetch = it }
            }
        }
        if (existing != null) {
            return try {
                if (existing.done.await(6, TimeUnit.SECONDS)) existing.result.get() else Result.NO_ANSWER
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                Result.NO_ANSWER
            }
        }
        val res = doFetch(ctx.applicationContext)
        owned!!.result.set(res)
        synchronized(lock) {
            if (activeFetch === owned) activeFetch = null
        }
        owned.done.countDown()
        return res
    }

    private fun doFetch(ctx: Context): Result {
        val client = Wearable.getMessageClient(ctx)
        val got = CountDownLatch(1)
        val listener = MessageClient.OnMessageReceivedListener { e ->
            if (e.path == PHONE) parse(e.data)?.let { save(ctx, it); got.countDown() }
        }
        return try {
            Tasks.await(client.addListener(listener), 2, TimeUnit.SECONDS)
            val nodes = Tasks.await(Wearable.getNodeClient(ctx).connectedNodes, 2, TimeUnit.SECONDS)
            if (nodes.isEmpty()) return Result.NO_PHONE
            val sends = nodes.map { n ->
                AskService.sendAsync(ctx, n.id)
                client.sendMessage(n.id, ASK_PHONE, ByteArray(0))
            }
            try { Tasks.await(Tasks.whenAllComplete(sends), 2, TimeUnit.SECONDS) } catch (_: Exception) {}
            if (sends.none { it.isSuccessful }) return Result.NO_ANSWER
            if (got.await(4, TimeUnit.SECONDS)) Result.OK else Result.NO_ANSWER
        } catch (_: Exception) {
            Result.NO_ANSWER
        } finally {
            try { client.removeListener(listener) } catch (_: Exception) {}
        }
    }
}
