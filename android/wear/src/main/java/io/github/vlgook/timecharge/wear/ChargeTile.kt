package io.github.vlgook.timecharge.wear

import android.os.Build
import android.text.format.DateFormat
import androidx.concurrent.futures.CallbackToFutureAdapter
import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.DimensionBuilders.degrees
import androidx.wear.protolayout.DimensionBuilders.dp
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.DimensionBuilders.sp
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.LayoutElementBuilders.Arc
import androidx.wear.protolayout.LayoutElementBuilders.ArcLine
import androidx.wear.protolayout.LayoutElementBuilders.Box
import androidx.wear.protolayout.LayoutElementBuilders.Column
import androidx.wear.protolayout.LayoutElementBuilders.FontStyle
import androidx.wear.protolayout.LayoutElementBuilders.Image
import androidx.wear.protolayout.LayoutElementBuilders.LayoutElement
import androidx.wear.protolayout.LayoutElementBuilders.Row
import androidx.wear.protolayout.LayoutElementBuilders.Spacer
import androidx.wear.protolayout.LayoutElementBuilders.Text
import androidx.wear.protolayout.ModifiersBuilders
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.tiles.EventBuilders
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import com.google.common.util.concurrent.ListenableFuture
import io.github.vlgook.timecharge.shared.Charge
import io.github.vlgook.timecharge.shared.Levels
import io.github.vlgook.timecharge.shared.Tone
import java.util.Date
import java.util.concurrent.Executors

/**
 * Плитка з двома кільцями. Кільце телефона – запитати заряд ще раз, кільце годинника – системний екран батареї.
 * У фоні плитка не оновлюється: питає телефон, лише коли на неї дивляться.
 */
class ChargeTile : TileService() {

    private companion object {
        const val RES_VER = "1"
        const val PHONE = "phone"
        const val WATCH = "watch"
        const val BOLT = "bolt"
        const val FRESH = 60_000L
        const val WHITE = 0xFFFFFFFF.toInt()
        const val INK = 0xFFE2E2E6.toInt()
        const val SOFT = 0xFFA9B0B8.toInt()
        const val WARN = 0xFFF5BF48.toInt()
        const val ALARM = 0xFFFFB4AB.toInt()
        val worker = Executors.newCachedThreadPool { r -> Thread(r, "charge-tile").apply { isDaemon = true } }
    }

    private fun old(): Boolean {
        val age = System.currentTimeMillis() - PhoneLink.at(this)
        return age < 0L || age > FRESH
    }

    @Deprecated("Deprecated in Java")
    override fun onTileEnterEvent(e: EventBuilders.TileEnterEvent) {
        if (old()) getUpdater(this).requestUpdate(ChargeTile::class.java)
    }

    override fun onTileRequest(req: RequestBuilders.TileRequest): ListenableFuture<TileBuilders.Tile> {
        val tapped = req.currentState.lastClickableId == PHONE
        val w = (req.deviceConfiguration.screenWidthDp.takeIf { it > 0 } ?: 233).toFloat()
        return CallbackToFutureAdapter.getFuture { completer ->
            worker.execute {
                try {
                    val result = if (tapped || old()) PhoneLink.fetch(applicationContext) else PhoneLink.Result.OK
                    completer.set(
                        TileBuilders.Tile.Builder()
                            .setResourcesVersion(RES_VER)
                            .setTileTimeline(TimelineBuilders.Timeline.fromLayoutElement(layout(w, result)))
                            .build()
                    )
                } catch (t: Throwable) {
                    completer.setException(t)
                }
            }
            "ChargeTile.onTileRequest"
        }
    }

    override fun onTileResourcesRequest(req: RequestBuilders.ResourcesRequest): ListenableFuture<ResourceBuilders.Resources> {
        val b = ResourceBuilders.Resources.Builder().setVersion(RES_VER)
        for ((id, res) in listOf(PHONE to R.drawable.ic_phone_s, WATCH to R.drawable.ic_watch_s, BOLT to R.drawable.ic_bolt))
            b.addIdToImageMapping(id, ResourceBuilders.ImageResource.Builder()
                .setAndroidResourceByResId(ResourceBuilders.AndroidImageResourceByResId.Builder().setResourceId(res).build())
                .build())
        val resources = b.build()
        return CallbackToFutureAdapter.getFuture { completer ->
            completer.set(resources)
            "ChargeTile.onTileResourcesRequest"
        }
    }

    private fun layout(w: Float, result: PhoneLink.Result): LayoutElement {
        val now = System.currentTimeMillis()
        val cached = PhoneLink.last(this)
        val stale = Levels.stale(now, PhoneLink.at(this))
        val phone = if (result == PhoneLink.Result.OK || !stale) cached else null
        val watch = AskService.read(this)
        val status = when (result) {
            PhoneLink.Result.OK -> getString(R.string.updated) + " " + DateFormat.getTimeFormat(this).format(Date(PhoneLink.at(this)))
            PhoneLink.Result.NO_PHONE -> getString(R.string.no_phone)
            PhoneLink.Result.NO_ANSWER -> getString(R.string.no_answer)
        }
        val recheck = ActionBuilders.LoadAction.Builder().build()
        val battery = ActionBuilders.LaunchAction.Builder()
            .setAndroidActivity(ActionBuilders.AndroidActivity.Builder()
                .setPackageName(packageName).setClassName(BatteryActivity::class.java.name).build())
            .build()
        return Box.Builder().setWidth(expand()).setHeight(expand())
            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
            .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)
            .addContent(Column.Builder().setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
                .addContent(Row.Builder().setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)
                    .addContent(ring(PHONE, getString(R.string.phone), phone, w, recheck))
                    .addContent(Spacer.Builder().setWidth(dp(w * 0.038f)).build())
                    .addContent(ring(WATCH, getString(R.string.watch), watch, w, battery))
                    .build())
                .addContent(Spacer.Builder().setHeight(dp(w * 0.06f)).build())
                .addContent(text(status, w * 0.06f, INK, false))
                .build())
            .build()
    }

    private fun ring(id: String, name: String, c: Charge?, w: Float, click: ActionBuilders.Action): LayoutElement {
        val accent = if (Build.VERSION.SDK_INT >= 31) getColor(android.R.color.system_accent1_200) else 0xFFA2C9FF.toInt()
        val color = when (Levels.tone(c?.level, c?.charging == true)) {
            Tone.NONE -> SOFT
            Tone.ALARM -> ALARM
            Tone.WARN -> WARN
            Tone.NORMAL -> accent
        }
        val label = if (c == null) "–" else "${c.level}%"
        val size = w * 0.382f
        val thick = w * 0.032f
        val icons = Row.Builder().setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)
            .addContent(image(id, w * 0.11f, w * 0.11f, WHITE))
        if (c?.charging == true) icons.addContent(image(BOLT, w * 0.055f, w * 0.066f, accent))

        val box = Box.Builder().setWidth(dp(size)).setHeight(dp(size))
            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
            .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)
            .setModifiers(ModifiersBuilders.Modifiers.Builder()
                .setClickable(ModifiersBuilders.Clickable.Builder().setId(id).setOnClick(click).build())
                .setSemantics(ModifiersBuilders.Semantics.Builder().setContentDescription("$name $label").build())
                .build())
            .addContent(arc(359.9f, (color and 0x00FFFFFF) or 0x40000000, thick))
        if (c != null && c.level > 0) box.addContent(arc((3.6f * c.level).coerceAtMost(359.9f), color, thick))
        return box.addContent(Column.Builder().setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
            .addContent(icons.build())
            .addContent(text(label, w * 0.08f, WHITE, true))
            .build()).build()
    }

    private fun image(id: String, w: Float, h: Float, color: Int): LayoutElement =
        Image.Builder().setResourceId(id).setWidth(dp(w)).setHeight(dp(h))
            .setColorFilter(LayoutElementBuilders.ColorFilter.Builder().setTint(argb(color)).build()).build()

    private fun text(s: String, size: Float, color: Int, bold: Boolean): LayoutElement =
        Text.Builder().setText(s).setMaxLines(1).setFontStyle(FontStyle.Builder().setSize(sp(size)).setColor(argb(color))
            .setWeight(if (bold) LayoutElementBuilders.FONT_WEIGHT_BOLD else LayoutElementBuilders.FONT_WEIGHT_NORMAL).build()).build()

    private fun arc(deg: Float, color: Int, thick: Float): LayoutElement =
        Arc.Builder().setAnchorAngle(degrees(0f)).setAnchorType(LayoutElementBuilders.ARC_ANCHOR_START)
            .addContent(ArcLine.Builder().setLength(degrees(deg)).setThickness(dp(thick)).setColor(argb(color)).build())
            .build()
}
