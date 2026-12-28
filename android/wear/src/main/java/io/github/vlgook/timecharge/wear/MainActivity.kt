package io.github.vlgook.timecharge.wear

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.format.DateFormat
import android.view.HapticFeedbackConstants
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.MessageClient
import com.google.android.gms.wearable.Wearable
import java.util.Date
import java.util.concurrent.TimeUnit

/**
 * Заряд телефона й годинника. Питає телефон при відкритті та за дотиком і заодно передає йому свій заряд.
 * Після встановлення відкрити один раз: до першого запуску Android не будить застосунок.
 */
class MainActivity : Activity() {
    private lateinit var view: RingsView
    private val ui = Handler(Looper.getMainLooper())
    private val silent = Runnable { fail(R.string.no_answer) }

    private val listener = MessageClient.OnMessageReceivedListener { e ->
        if (e.path != PhoneLink.PHONE) return@OnMessageReceivedListener
        val level = PhoneLink.parse(e.data) ?: return@OnMessageReceivedListener
        PhoneLink.save(this, level)
        ui.post {
            ui.removeCallbacks(silent)
            view.phone = level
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
        Wearable.getMessageClient(this).addListener(listener)
        ask()
    }

    override fun onPause() {
        ui.removeCallbacks(silent)
        Wearable.getMessageClient(this).removeListener(listener)
        super.onPause()
    }

    private fun fail(why: Int) {
        view.phone = null
        view.status = getString(why)
        view.show()
    }

    private fun ask() {
        view.watch = AskService.read(this)?.let { RingsView.Level(it.first, it.second) }
        view.status = getString(R.string.asking)
        view.show()
        ui.removeCallbacks(silent)
        ui.postDelayed(silent, 8000)
        val app = applicationContext
        Thread {
            val found = try {
                val nodes = Tasks.await(Wearable.getNodeClient(app).connectedNodes, 5, TimeUnit.SECONDS)
                for (n in nodes) {
                    Tasks.await(Wearable.getMessageClient(app).sendMessage(n.id, PhoneLink.ASK_PHONE, ByteArray(0)), 5, TimeUnit.SECONDS)
                    AskService.send(app, n.id)
                }
                nodes.isNotEmpty()
            } catch (e: Exception) { true } // про мовчання повідомить таймер
            if (!found) ui.post { ui.removeCallbacks(silent); fail(R.string.no_phone) }
        }.start()
    }
}
