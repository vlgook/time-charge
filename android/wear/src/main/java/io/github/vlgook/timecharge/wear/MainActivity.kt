package io.github.vlgook.timecharge.wear

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.TextView
import com.google.android.gms.tasks.Tasks
import com.google.android.gms.wearable.Wearable
import java.util.concurrent.TimeUnit

/** Відкрити один раз після встановлення: до першого запуску Android не будить застосунок. */
class MainActivity : Activity() {
    private lateinit var text: TextView

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val pad = (32 * resources.displayMetrics.density).toInt()
        text = TextView(this).apply { gravity = Gravity.CENTER; textSize = 18f; setPadding(pad, pad, pad, pad) }
        setContentView(text)
    }

    override fun onResume() {
        super.onResume()
        val level = AskService.read(this)?.first
        val head = if (level == null) "–" else "$level%"
        text.text = head
        val app = applicationContext
        Thread {
            val ok = try {
                val nodes = Tasks.await(Wearable.getNodeClient(app).connectedNodes, 5, TimeUnit.SECONDS)
                for (n in nodes) AskService.send(app, n.id)
                nodes.isNotEmpty()
            } catch (e: Exception) { false }
            runOnUiThread { text.text = head + "\n" + getString(if (ok) R.string.sent else R.string.no_phone) }
        }.start()
    }
}
