package io.github.vlgook.timecharge

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.Switch
import android.widget.TextView

class MainActivity : Activity() {
    private val ui = Handler(Looper.getMainLooper())
    private val loop = object : Runnable {
        override fun run() { show(); ui.postDelayed(this, 1000) }
    }
    private var nodes = -1

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        setContentView(R.layout.activity_main)
        findViewById<Button>(R.id.add).setOnClickListener {
            val m = AppWidgetManager.getInstance(this)
            if (m.isRequestPinAppWidgetSupported)
                m.requestPinAppWidget(ComponentName(this, TimeChargeWidget::class.java), null, null)
        }
        findViewById<Switch>(R.id.clear).apply {
            isChecked = Store.clear(this@MainActivity)
            setOnCheckedChangeListener { _, on ->
                Store.setClear(this@MainActivity, on)
                TimeChargeWidget.render(this@MainActivity)
            }
        }
        findViewById<Button>(R.id.check).setOnClickListener { ask() }
        findViewById<TextView>(R.id.author).setOnClickListener {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.linkedin.com/in/vladimirguk/")))
        }
    }

    override fun onResume() { super.onResume(); ask(); ui.post(loop) }
    override fun onPause() { ui.removeCallbacks(loop); super.onPause() }

    private fun ask() {
        TimeChargeWidget.render(this)
        Thread { val n = WatchLink.ask(applicationContext); ui.post { nodes = n; show() } }.start()
    }

    private fun show() {
        val p = Charge.phone(this)
        findViewById<TextView>(R.id.phone_state).text =
            getString(R.string.phone) + ": " + (p?.let { "${it.level}%" } ?: "–")
        val w = Store.watch(this)
        val min = (System.currentTimeMillis() - Store.watchAt(this)) / 60_000
        val link = when (nodes) { -1 -> ""; 0 -> "\n" + getString(R.string.no_watch); else -> "" }
        findViewById<TextView>(R.id.watch_state).text = getString(R.string.watch) + ": " + when {
            w == null -> getString(R.string.no_answer)
            min < 1 -> "${w.level}%, " + getString(R.string.now)
            else -> "${w.level}%, " + getString(R.string.ago, min)
        } + link
    }
}
