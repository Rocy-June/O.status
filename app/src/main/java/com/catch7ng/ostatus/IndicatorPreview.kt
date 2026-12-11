package com.catch7ng.ostatus

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Path
import android.graphics.Rect
import android.graphics.Paint
import android.graphics.drawable.Drawable
import android.graphics.ColorFilter
import android.graphics.PixelFormat
import kotlin.math.min
import kotlin.math.roundToInt

internal enum class PreviewGround(val label: Int) {
    DARK(R.string.colour_black), LIGHT(R.string.colour_white), CHECKS(R.string.checkerboard)
}

internal enum class PreviewScene(val label: Int) {
    WIFI(R.string.wifi), MOBILE(R.string.mobile), AIRPLANE(R.string.flight_mode);

    fun sample(style: AppearanceSettings, percentage: Boolean, night: Boolean): IndicatorAppearance =
        IndicatorInputs(style, percentage, night).apply {
            batteryPercent = 68
            cellularLevel = 2
            wifiConnected = this@PreviewScene == WIFI
            wifiLevel = 1
            airplaneMode = this@PreviewScene == AIRPLANE
            mobileDataConnected = this@PreviewScene == MOBILE
            cellularNetworkLabel = "5G"
        }.appearance()
}

internal class IndicatorSample(
    private val ground: PreviewGround,
    private val checkSize: Int,
    private val radius: Float
) : Drawable() {
    private val outline = Path()

    override fun onBoundsChange(bounds: Rect) {
        outline.reset()
        outline.addRoundRect(0f, 0f, bounds.width().toFloat(), bounds.height().toFloat(), radius, radius, Path.Direction.CW)
    }

    private val painter = IndicatorPainter()
    private val paint = Paint()
    var appearance: IndicatorAppearance? = null
        set(value) { if (field != value) { field = value; invalidateSelf() } }
    var indicatorSize: Int = Int.MAX_VALUE
        set(value) { if (field != value) { field = value; invalidateSelf() } }

    override fun draw(canvas: Canvas) {
        val b = bounds
        canvas.save()
        canvas.translate(b.left.toFloat(), b.top.toFloat())
        canvas.clipPath(outline)
        canvas.drawColor(when (ground) {
            PreviewGround.DARK -> Color.BLACK
            PreviewGround.LIGHT -> Color.WHITE
            PreviewGround.CHECKS -> 0xFFBBBBBB.toInt()
        })
        if (ground == PreviewGround.CHECKS) {
            paint.color = 0xFF606060.toInt()
            for (y in 0 until b.height() step checkSize) {
                for (x in (y / checkSize % 2) * checkSize until b.width() step 2 * checkSize) {
                    canvas.drawRect(x.toFloat(), y.toFloat(), (x + checkSize).toFloat(), (y + checkSize).toFloat(), paint)
                }
            }
        }
        val size = min(indicatorSize, min(b.width(), b.height()))
        canvas.translate((b.width() - size) / 2f, (b.height() - size) / 2f)
        appearance?.let { painter.draw(canvas, size, size, it) }
        canvas.restore()
    }

    override fun setAlpha(alpha: Int) {}
    override fun setColorFilter(colorFilter: ColorFilter?) {}
    @Deprecated("Deprecated in Android") override fun getOpacity() = PixelFormat.TRANSLUCENT
}

internal fun Context.sampleDrawable(ground: PreviewGround, radiusDp: Int = 0): IndicatorSample {
    val density = resources.displayMetrics.density
    return IndicatorSample(ground, (6 * density).roundToInt().coerceAtLeast(1), radiusDp * density)
}
