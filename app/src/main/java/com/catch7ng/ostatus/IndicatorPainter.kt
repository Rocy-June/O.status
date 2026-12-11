package com.catch7ng.ostatus

import android.graphics.*
import kotlin.math.min

internal class IndicatorPainter {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    fun draw(c: Canvas, width: Int, height: Int, appearance: IndicatorAppearance) {
        val s = min(width, height) / 436f
        fun X(v: Float) = width / 2f + (v - 237f) * s
        fun Y(v: Float) = height / 2f + (v - 211f) * s

        val cx = X(237f); val cy = Y(211f); val r = 163f * s
        val rect = RectF(cx-r, cy-r, cx+r, cy+r)

        val batteryPercent = appearance.batteryPercent

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 26f * s
        paint.strokeCap = Paint.Cap.ROUND

        if (!appearance.showPercentage) {
            val start = 151.5f
            val sweep = 237f
            paint.color = appearance.track
            c.drawArc(rect, start, sweep, false, paint)
            paint.color = appearance.batteryColor
            c.drawArc(rect, start, sweep * (batteryPercent.coerceIn(0,100)/100f), false, paint)
        } else {
            // Percentage mode is derived from the ORIGINAL locked C-ring.
            // Same centre, radius, stroke and LOWER ENDPOINTS. Only the top
            // portion is opened to make room for the battery number.
            val originalStart = 151.5f
            val originalEnd = 151.5f + 237f

            // Top opening boundaries. These alter only the upper portion of the
            // original track; the lower endpoints remain exactly at 151.5°/388.5°.
            val isFullBattery = batteryPercent >= 100
            val leftTopEnd = if (isFullBattery) 231f else 236f
            val rightTopStart = if (isFullBattery) 309f else 304f
            val leftSweep = leftTopEnd - originalStart
            val rightSweep = originalEnd - rightTopStart

            paint.color = appearance.track
            c.drawArc(rect, originalStart, leftSweep, false, paint)
            c.drawArc(rect, rightTopStart, rightSweep, false, paint)

            // Preserve the original battery-progress direction and total 237°
            // scale. The hidden top gap simply clips the part that would pass
            // behind the number.
            val progressEnd = originalStart +
                237f * (batteryPercent.coerceIn(0,100) / 100f)
            paint.color = appearance.batteryColor

            val leftProgressEnd = minOf(progressEnd, leftTopEnd)
            if (leftProgressEnd > originalStart) {
                c.drawArc(rect, originalStart, leftProgressEnd-originalStart, false, paint)
            }
            if (progressEnd > rightTopStart) {
                val rightProgressEnd = minOf(progressEnd, originalEnd)
                c.drawArc(rect, rightTopStart, rightProgressEnd-rightTopStart, false, paint)
            }

            // Keep the user-approved number scale from the previous preview.
            paint.style = Paint.Style.FILL
            paint.color = appearance.number
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textSize = 92f * s
            val fmBattery = paint.fontMetrics
            val batteryTextY = Y(60f) - (fmBattery.ascent + fmBattery.descent)/2f
            c.drawText(batteryPercent.coerceIn(0,100).toString(), X(237f), batteryTextY, paint)
        }

        // Locked cellular-dot geometry.
        val dots = arrayOf(Pair(143f,342f), Pair(202f,372f), Pair(272f,372f), Pair(331f,342f))
        paint.style = Paint.Style.FILL
        dots.forEachIndexed { index, (dx,dy) ->
            paint.color = if (index < appearance.litCellularDots) appearance.signal else appearance.inactiveSignal
            c.drawCircle(X(dx), Y(dy), 18f*s, paint)
        }

        val center = appearance.center
        if (center is CenterIcon.Wifi) {
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 21f*s; paint.strokeCap = Paint.Cap.ROUND
            Path().also { path ->
                path.moveTo(X(171f),Y(194f)); path.cubicTo(X(205f),Y(160f),X(269f),Y(160f),X(304f),Y(194f))
                paint.color = if (center.litArcs >= 2) center.active else center.inactive; c.drawPath(path,paint)
            }
            Path().also { path ->
                path.moveTo(X(199f),Y(224f)); path.cubicTo(X(220f),Y(203f),X(256f),Y(203f),X(277f),Y(224f))
                paint.color = if (center.litArcs >= 1) center.active else center.inactive; c.drawPath(path,paint)
            }
            val terminal = Path().apply {
                moveTo(X(237f),Y(238f)); cubicTo(X(223f),Y(238f),X(215f),Y(247f),X(215f),Y(255f))
                cubicTo(X(215f),Y(262f),X(226f),Y(273f),X(233f),Y(279f)); cubicTo(X(236f),Y(282f),X(239f),Y(282f),X(242f),Y(279f))
                cubicTo(X(249f),Y(273f),X(260f),Y(262f),X(260f),Y(255f)); cubicTo(X(260f),Y(247f),X(251f),Y(238f),X(237f),Y(238f)); close()
            }
            paint.style = Paint.Style.FILL; paint.color = center.active; c.drawPath(terminal,paint)
        } else if (center is CenterIcon.Airplane) {
            drawAirplane(c, s, center.colour, ::X) { value -> Y(value - 18f) }
        } else if (center is CenterIcon.Mobile) {
            paint.style = Paint.Style.FILL; paint.color = center.colour
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); paint.textAlign = Paint.Align.CENTER; paint.textSize = 128f*s
            val fm = paint.fontMetrics; val textY = Y(214f) - (fm.ascent + fm.descent)/2f
            c.drawText(center.label, X(237f), textY, paint)
        }
    }

    private fun drawAirplane(c: Canvas, s: Float, color: Int, X: (Float)->Float, Y: (Float)->Float) {
        // Solid, rounded nose-up silhouette based on the supplied reference.
        val p = Path().apply {
            moveTo(X(237f), Y(143f))
            cubicTo(X(230f),Y(143f),X(226f),Y(151f),X(225f),Y(163f))
            lineTo(X(221f),Y(205f))
            lineTo(X(165f),Y(239f)); cubicTo(X(157f),Y(244f),X(154f),Y(251f),X(156f),Y(257f))
            cubicTo(X(158f),Y(263f),X(166f),Y(264f),X(174f),Y(261f)); lineTo(X(221f),Y(244f))
            lineTo(X(220f),Y(278f)); lineTo(X(196f),Y(297f)); cubicTo(X(191f),Y(301f),X(190f),Y(307f),X(193f),Y(311f))
            cubicTo(X(196f),Y(315f),X(202f),Y(314f),X(207f),Y(312f)); lineTo(X(237f),Y(300f))
            lineTo(X(267f),Y(312f)); cubicTo(X(272f),Y(314f),X(278f),Y(315f),X(281f),Y(311f))
            cubicTo(X(284f),Y(307f),X(283f),Y(301f),X(278f),Y(297f)); lineTo(X(254f),Y(278f))
            lineTo(X(253f),Y(244f)); lineTo(X(300f),Y(261f)); cubicTo(X(308f),Y(264f),X(316f),Y(263f),X(318f),Y(257f))
            cubicTo(X(320f),Y(251f),X(317f),Y(244f),X(309f),Y(239f)); lineTo(X(253f),Y(205f)); lineTo(X(249f),Y(163f))
            cubicTo(X(248f),Y(151f),X(244f),Y(143f),X(237f),Y(143f)); close()
        }
        paint.style = Paint.Style.FILL; paint.color = color
        c.drawPath(p, paint)
    }
}
