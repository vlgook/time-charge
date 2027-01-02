package io.github.vlgook.timecharge

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.Settings
import android.view.View
import android.widget.RemoteViews
import io.github.vlgook.timecharge.shared.Charge
import io.github.vlgook.timecharge.shared.Levels
import io.github.vlgook.timecharge.shared.Tone

/** Час (іде сам, TextClock), заряд телефона і заряд годинника в одному рядку. */
class TimeChargeWidget : AppWidgetProvider() {

    override fun onReceive(ctx: Context, intent: Intent) {
        when (intent.action) {
            ACTION_TICK -> { background(ctx); ask(ctx) }
            ACTION_TAP -> { schedule(ctx); render(ctx); ask(ctx) }
            else -> super.onReceive(ctx, intent)
        }
    }

    // викликається також після перезавантаження телефона й оновлення застосунку
    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        background(ctx)
        ask(ctx)
    }

    override fun onAppWidgetOptionsChanged(ctx: Context, mgr: AppWidgetManager, id: Int, o: Bundle) = render(ctx)

    override fun onDisabled(ctx: Context) {
        ctx.getSystemService(AlarmManager::class.java).cancel(tick(ctx))
        RefreshJob.cancel(ctx)
    }

    private fun ask(ctx: Context) {
        val pending = goAsync()
        Thread {
            try { WatchLink.ask(ctx.applicationContext) } finally { pending.finish() }
        }.start()
    }

    companion object {
        private const val ACTION_TICK = "io.github.vlgook.timecharge.TICK"
        private const val ACTION_TAP = "io.github.vlgook.timecharge.TAP"
        private const val PERIOD = 5 * 60_000L

        private fun tick(ctx: Context): PendingIntent = PendingIntent.getBroadcast(
            ctx, 1, Intent(ctx, TimeChargeWidget::class.java).setAction(ACTION_TICK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        private fun tap(ctx: Context): PendingIntent = PendingIntent.getBroadcast(
            ctx, 4, Intent(ctx, TimeChargeWidget::class.java).setAction(ACTION_TAP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        /** Оновлення без участі людини: запам'ятовуємо час, щоб у застосунку було видно, чи прошивка не заважає. */
        fun background(ctx: Context) {
            Store.setBackgroundAt(ctx)
            schedule(ctx)
            render(ctx)
        }

        /** RTC без WAKEUP: сплячий телефон не будиться, а прострочене спрацьовує, щойно він прокинеться. */
        fun schedule(ctx: Context) {
            val ids = AppWidgetManager.getInstance(ctx).getAppWidgetIds(ComponentName(ctx, TimeChargeWidget::class.java))
            if (ids.isEmpty()) return
            RefreshJob.ensure(ctx)
            ctx.getSystemService(AlarmManager::class.java)
                .setInexactRepeating(AlarmManager.RTC, System.currentTimeMillis() + PERIOD, PERIOD, tick(ctx))
        }

        fun render(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, TimeChargeWidget::class.java))
            for (id in ids) mgr.updateAppWidget(id, build(ctx, isLow(mgr, id)))
        }

        /** У портретній орієнтації висота віджета – MAX_HEIGHT. Якщо лаунчер її не повідомив, беремо низький вигляд. */
        private fun isLow(mgr: AppWidgetManager, id: Int): Boolean =
            mgr.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0) < 85

        private fun build(ctx: Context, low: Boolean): RemoteViews {
            val clear = Store.clear(ctx)
            val v = RemoteViews(ctx.packageName, when {
                low -> if (clear) R.layout.widget_low_clear else R.layout.widget_low
                else -> if (clear) R.layout.widget_clear else R.layout.widget
            })

            val phone = Charge.phone(ctx)
            show(ctx, v, R.id.phone_ring, R.id.phone_pct, R.id.phone, R.string.phone, phone, false, if (low) R.id.phone_bolt else 0, clear)
            val watch = Store.watch(ctx)
            show(ctx, v, R.id.watch_ring, R.id.watch_pct, R.id.watch, R.string.watch, watch, Store.watchStale(ctx), if (low) R.id.watch_bolt else 0, clear)

            v.setOnClickPendingIntent(R.id.clock_area, PendingIntent.getActivity(
                ctx, 2, clockApp(ctx).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            v.setOnClickPendingIntent(R.id.phone, PendingIntent.getActivity(
                ctx, 3, batteryApp(ctx).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            v.setOnClickPendingIntent(R.id.watch, tap(ctx))
            return v
        }

        /** Системний застосунок «Годинник»; якщо його не знайдено – екран будильників. */
        private fun clockApp(ctx: Context): Intent {
            val alarms = Intent(AlarmClock.ACTION_SHOW_ALARMS)
            val pm = ctx.packageManager
            val found = pm.queryIntentActivities(alarms, 0).map { it.activityInfo }
            val app = found.firstOrNull { it.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0 } ?: found.firstOrNull()
            return app?.let { pm.getLaunchIntentForPackage(it.packageName) } ?: alarms
        }

        /** Екран батареї; якщо прошивка не підтримує ACTION_POWER_USAGE_SUMMARY – запасні екрани налаштувань. */
        private fun batteryApp(ctx: Context): Intent {
            val pm = ctx.packageManager
            for (action in listOf(Intent.ACTION_POWER_USAGE_SUMMARY, Settings.ACTION_BATTERY_SAVER_SETTINGS)) {
                val i = Intent(action)
                if (i.resolveActivity(pm) != null) return i
            }
            return Intent(Settings.ACTION_SETTINGS)
        }

        private fun show(ctx: Context, v: RemoteViews, ring: Int, text: Int, box: Int, name: Int, c: Charge?, stale: Boolean, bolt: Int, clear: Boolean) {
            val color = when (Levels.tone(c?.level, c?.charging == true, stale)) {
                Tone.NONE -> if (clear) R.color.clear_ink else R.color.ink_soft
                Tone.ALARM -> if (clear) R.color.clear_alarm else R.color.alarm
                Tone.WARN -> if (clear) R.color.clear_warn else R.color.warn
                Tone.NORMAL -> if (clear) R.color.clear_arc else R.color.arc
            }
            v.setImageViewBitmap(ring, ring(if (stale) 0 else c?.level ?: 0))
            // на Android 12+ колір обирає сам лаунчер, тож зміна теми чи шпалер діє одразу
            if (Build.VERSION.SDK_INT >= 31) v.setColor(ring, "setColorFilter", color)
            else v.setInt(ring, "setColorFilter", ctx.getColor(color))
            val label = if (c == null) "–" else "${c.level}%"
            v.setTextViewText(text, label)
            val charging = c?.charging == true && !stale
            if (bolt != 0) v.setViewVisibility(bolt, if (charging) View.VISIBLE else View.GONE)
            else {
                val boltDrawable = if (charging) (if (clear) R.drawable.ic_bolt_clear else R.drawable.ic_bolt) else 0
                v.setTextViewCompoundDrawablesRelative(text, boltDrawable, 0, 0, 0)
            }
            var say = ctx.getString(name) + " " + label
            if (stale) say += ", " + ctx.getString(R.string.stale)
            v.setContentDescription(box, say)
        }

        /** Білий малюнок: колір накладається фільтром, доріжка – той самий колір, але блідий. */
        private fun ring(level: Int): Bitmap {
            val s = 192
            val w = 16f
            val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = w; strokeCap = Paint.Cap.ROUND }
            val r = RectF(w / 2 + 1, w / 2 + 1, s - w / 2 - 1, s - w / 2 - 1)
            p.color = 0x40FFFFFF
            c.drawOval(r, p)
            if (level > 0) { p.color = Color.WHITE; c.drawArc(r, -90f, 360f * level / 100f, false, p) }
            return bmp
        }
    }
}
