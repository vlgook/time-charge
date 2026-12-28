package io.github.vlgook.timecharge.wear

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings

/** Невидимий місток: плитка вміє запускати лише конкретний екран, а системна «Батарея» в кожного годинника своя. */
class BatteryActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        open(this)
        finish()
    }

    companion object {
        fun open(ctx: Context) {
            for (a in listOf(Intent.ACTION_POWER_USAGE_SUMMARY, Settings.ACTION_BATTERY_SAVER_SETTINGS, Settings.ACTION_SETTINGS)) {
                try {
                    ctx.startActivity(Intent(a).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    return
                } catch (e: Exception) { /* немає такого екрана – пробуємо наступний */ }
            }
        }
    }
}
