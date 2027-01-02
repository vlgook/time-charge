package io.github.vlgook.timecharge

import android.annotation.SuppressLint
import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.text.format.DateFormat
import android.view.View
import android.view.WindowInsetsController
import android.widget.Button
import android.widget.Switch
import android.widget.TextView
import io.github.vlgook.timecharge.shared.Charge
import java.util.Date
import java.util.concurrent.atomic.AtomicBoolean

class MainActivity : Activity() {
    private val ui = Handler(Looper.getMainLooper())
    private val loop = object : Runnable {
        override fun run() { if (active) { show(); ui.postDelayed(this, 1000) } }
    }
    private val asking = AtomicBoolean(false)
    @Volatile private var active = false
    private var nodes = -1

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        setContentView(R.layout.activity_main)
        // темні значки рядка стану на світлій темі
        val night = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        if (Build.VERSION.SDK_INT >= 30 && !night) {
            val bars = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
            window.insetsController?.setSystemBarsAppearance(bars, bars)
        }
        val addBtn = findViewById<Button>(R.id.add)
        val mgr = AppWidgetManager.getInstance(this)
        if (!mgr.isRequestPinAppWidgetSupported) {
            addBtn.visibility = View.GONE
        } else {
            addBtn.setOnClickListener {
                mgr.requestPinAppWidget(ComponentName(this, TimeChargeWidget::class.java), null, null)
            }
        }
        findViewById<Switch>(R.id.clear).apply {
            isChecked = Store.clear(this@MainActivity)
            setOnCheckedChangeListener { _, on ->
                Store.setClear(this@MainActivity, on)
                TimeChargeWidget.render(this@MainActivity)
            }
        }
        findViewById<Button>(R.id.check).setOnClickListener { ask() }
        findViewById<Button>(R.id.battery).setOnClickListener { askBattery() }
        findViewById<Button>(R.id.autostart).setOnClickListener { openAutostart() }
        findViewById<TextView>(R.id.author).setOnClickListener {
            open(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.linkedin.com/in/vladimirguk/")))
        }
    }

    override fun onResume() {
        super.onResume()
        active = true
        ask()
        ui.post(loop)
    }

    override fun onPause() {
        active = false
        ui.removeCallbacksAndMessages(null)
        super.onPause()
    }

    private fun open(vararg intents: Intent) {
        for (i in intents) try { startActivity(i); return } catch (_: Exception) { /* пробуємо наступний екран */ }
    }

    private fun appInfo() = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))

    @SuppressLint("BatteryLife")
    private fun askBattery() = open(
        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")), appInfo())

    /** Список автозапуску HyperOS / MIUI; на інших телефонах відкриваються відомості про застосунок. */
    private fun openAutostart() = open(
        Intent().setComponent(ComponentName("com.miui.securitycenter",
            "com.miui.permcenter.autostart.AutoStartManagementActivity")), appInfo())

    private fun ask() {
        TimeChargeWidget.schedule(this)
        TimeChargeWidget.render(this)
        if (!asking.compareAndSet(false, true)) return
        val app = applicationContext
        Thread {
            val n = try { WatchLink.ask(app) } finally { asking.set(false) }
            ui.post {
                if (!active) return@post
                nodes = n
                show()
            }
        }.start()
    }

    private fun show() {
        val at = Store.backgroundAt(this)
        findViewById<TextView>(R.id.background_state).text = getString(R.string.background) + ": " +
            if (at == 0L) "–" else DateFormat.getTimeFormat(this).format(Date(at))
        val free = getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)
        findViewById<View>(R.id.battery).visibility = if (free) View.GONE else View.VISIBLE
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
