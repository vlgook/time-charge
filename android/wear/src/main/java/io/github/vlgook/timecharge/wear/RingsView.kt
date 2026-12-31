package io.github.vlgook.timecharge.wear

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot

/** Два кільця: заряд телефона й годинника. Розміри – частки екрана, тож пасує будь-якому круглому годиннику. */
class RingsView(ctx: Context) : View(ctx) {
    class Level(val level: Int, val charging: Boolean)

    var phone: Level? = null
    var watch: Level? = null
    var status = ""
    private val hint = ctx.getString(R.string.hint)

    private val accent = if (Build.VERSION.SDK_INT >= 31) ctx.getColor(android.R.color.system_accent1_200) else 0xFFA2C9FF.toInt()
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; color = Color.WHITE }
    private val bold = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    private val icons = intArrayOf(R.drawable.ic_phone_s, R.drawable.ic_watch_s).map { ctx.getDrawable(it)!!.mutate() }
    private val bolt = ctx.getDrawable(R.drawable.ic_bolt)!!.mutate()

    /** Чи припав останній дотик на кільце годинника. */
    var onWatchRing = false
        private set

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked == MotionEvent.ACTION_DOWN)
            onWatchRing = hypot(e.x - width * 0.71f, e.y - height * 0.44f) < width * 0.2f
        return super.onTouchEvent(e)
    }

    fun show() {
        contentDescription = context.getString(R.string.phone) + " " + label(phone) + ", " +
            context.getString(R.string.watch) + " " + label(watch) + ". " + status
        invalidate()
    }

    private fun label(l: Level?) = if (l == null) "–" else "${l.level}%"

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        c.drawColor(Color.BLACK)
        val w = width.toFloat()
        val h = height.toFloat()
        ring(c, w * 0.29f, h * 0.44f, w, phone, 0)
        ring(c, w * 0.71f, h * 0.44f, w, watch, 1)
        text.typeface = Typeface.DEFAULT
        line(c, status, w, h * 0.745f, 0.064f, 0.80f, 0xFFE2E2E6.toInt())
        line(c, hint, w, h * 0.825f, 0.054f, 0.66f, 0xFFA9B0B8.toInt())
    }

    private fun line(c: Canvas, s: String, w: Float, y: Float, size: Float, room: Float, color: Int) {
        text.color = color
        text.textSize = w * size
        val need = text.measureText(s)
        if (need > w * room) text.textSize *= w * room / need
        c.drawText(s, w / 2, y, text)
    }

    private fun ring(c: Canvas, x: Float, y: Float, w: Float, l: Level?, icon: Int) {
        val r = w * 0.175f
        val color = when (Levels.tone(l?.level, l?.charging == true)) {
            Tone.NONE -> 0xFFA9B0B8.toInt()
            Tone.ALARM -> 0xFFFFB4AB.toInt()
            Tone.WARN -> 0xFFF5BF48.toInt()
            Tone.NORMAL -> accent
        }
        stroke.strokeWidth = w * 0.032f
        stroke.color = color
        stroke.alpha = 64
        c.drawCircle(x, y, r, stroke)
        stroke.alpha = 255
        if (l != null && l.level > 0) c.drawArc(x - r, y - r, x + r, y + r, -90f, 3.6f * l.level, false, stroke)

        val s = w * 0.11f
        val charging = l?.charging == true
        val left = x - s / 2 - if (charging) w * 0.025f else 0f
        val top = y - w * 0.105f
        icons[icon].apply { setTint(Color.WHITE); setBounds(left.toInt(), top.toInt(), (left + s).toInt(), (top + s).toInt()) }.draw(c)
        if (charging) bolt.apply {
            setTint(accent)
            val bl = left + s
            setBounds(bl.toInt(), (top + s * 0.2f).toInt(), (bl + s * 0.5f).toInt(), (top + s * 0.8f).toInt())
        }.draw(c)
        text.typeface = bold
        text.color = Color.WHITE
        text.textSize = w * 0.082f
        c.drawText(label(l), x, y + w * 0.085f, text)
    }
}
