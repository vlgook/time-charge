package io.github.vlgook.timecharge.wear

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.format.DateFormat
import android.view.HapticFeedbackConstants
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.MessageClient
import com.google.android.gms.wearable.Wearable
import java.util.Date
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * Заряд телефона й годинника. Питає телефон при відкритті та за дотиком і заодно передає йому свій заряд.
 * Після встановлення відкрити один раз: до першого запуску Android не будить застосунок.
 */
class MainActivity : Activity() {
    private lateinit var view: RingsView
    private val ui = Handler(Looper.getMainLooper())
    private val silent = Runnable { if (active) fail(R.string.no_answer) }
    private val askGen = AtomicInteger(0)
    @Volatile private var active = false
    @Volatile private var listenerTask: Task<Void>? = null

    private val listener = MessageClient.OnMessageReceivedListener { e ->
        if (e.path != PhoneLink.PHONE) return@OnMessageReceivedListener
        val charge = PhoneLink.parse(e.data) ?: return@OnMessageReceivedListener
        PhoneLink.save(applicationContext, charge)
        PhoneLink.notifyTile(applicationContext)
        ui.post {
            if (!active) return@post
            ui.removeCallbacks(silent)
            view.phone = charge
            view.status = getString(R.string.updated) + " " + DateFormat.getTimeFormat(this).format(Date())
            view.show()
        }
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        view = RingsView(this)
        view.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            if (view.onWatchRing) BatteryActivity.open(this) else ask()
        }
        setContentView(view)
    }

    override fun onResume() {
        super.onResume()
        active = true
        listenerTask = Wearable.getMessageClient(this).addListener(listener)
        ask()
    }

    override fun onPause() {
        active = false
        askGen.incrementAndGet()
        ui.removeCallbacksAndMessages(null)
        listenerTask = null
        Wearable.getMessageClient(this).removeListener(listener)
        super.onPause()
    }

    private fun fail(why: Int) {
        view.phone = null
        view.status = getString(why)
        view.show()
    }

    private fun ask() {
        val gen = askGen.incrementAndGet()
        view.watch = AskService.read(this)
        view.status = getString(R.string.asking)
        view.show()
        ui.removeCallbacks(silent)
        ui.postDelayed(silent, 8000)
        val app = applicationContext
        val regTask = listenerTask
        Thread {
            val found = try {
                regTask?.let { try { Tasks.await(it, 2, TimeUnit.SECONDS) } catch (_: Exception) {} }
                val nodes = Tasks.await(Wearable.getNodeClient(app).connectedNodes, 5, TimeUnit.SECONDS)
                for (n in nodes) {
                    try {
                        Tasks.await(Wearable.getMessageClient(app).sendMessage(n.id, PhoneLink.ASK_PHONE, ByteArray(0)), 5, TimeUnit.SECONDS)
                    } catch (_: Exception) {}
                    try { AskService.send(app, n.id) } catch (_: Exception) {}
                }
                nodes.isNotEmpty()
            } catch (_: Exception) { true } // про мовчання повідомить таймер
            if (!found) ui.post {
                if (!active || askGen.get() != gen) return@post
                ui.removeCallbacks(silent)
                fail(R.string.no_phone)
            }
        }.start()
    }
}
