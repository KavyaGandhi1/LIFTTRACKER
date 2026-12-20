package com.kavya.lifttracker

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/** Draws the semicircle gauge to a Bitmap (Glance widgets can't use Canvas, so both widget and app share this). */
object GaugeRenderer {
    private val ORANGE = 0xFFFF4D2E.toInt()
    private val TRACK = 0xFF3A3A3C.toInt()
    private val DIM = 0xFF8E8E93.toInt()

    fun render(value: Float, target: Float, width: Int = 640, height: Int = 360): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = width / 2f
        val cy = height * 0.88f
        val r = width * 0.40f
        val maxV = max(target * 1.2f, 1f)
        val frac = (value / maxV).coerceIn(0f, 1f)

        fun pt(angle: Double, radius: Float): Pair<Float, Float> =
            Pair((cx + cos(angle) * radius).toFloat(), (cy + sin(angle) * radius).toFloat())

        val rect = RectF(cx - r, cy - r, cx + r, cy + r)
        val track = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 22f
            strokeCap = Paint.Cap.ROUND
            color = TRACK
        }
        c.drawArc(rect, 180f, 180f, false, track)
        if (frac > 0f) {
            val prog = Paint(track).apply { color = ORANGE }
            c.drawArc(rect, 180f, 180f * frac, false, prog)
        }

        // Ticks and labels
        val tick = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = DIM; strokeWidth = 3f }
        val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = DIM; textSize = 22f; textAlign = Paint.Align.CENTER
        }
        for (i in 0..6) {
            val a = Math.PI * (1 + i / 6.0)
            val p1 = pt(a, r - 30f)
            val p2 = pt(a, r - 20f)
            c.drawLine(p1.first, p1.second, p2.first, p2.second, tick)
            val lp = pt(a, r - 56f)
            c.drawText((maxV * i / 6f).roundToInt().toString(), lp.first, lp.second + 8f, label)
        }

        // Target marker
        val tA = Math.PI * (1 + (target / maxV).coerceIn(0f, 1f))
        val mark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt(); strokeWidth = 5f }
        val m1 = pt(tA, r - 18f)
        val m2 = pt(tA, r + 18f)
        c.drawLine(m1.first, m1.second, m2.first, m2.second, mark)

        // Needle
        val needle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt(); strokeWidth = 7f; strokeCap = Paint.Cap.ROUND
        }
        val nA = Math.PI * (1 + frac)
        val tip = pt(nA, r - 76f)
        c.drawLine(cx, cy, tip.first, tip.second, needle)
        c.drawCircle(cx, cy, 13f, needle)
        return bmp
    }
}
