package com.infinix.camhelper

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.View
import java.util.Locale
import kotlin.math.abs

class GridOverlayView(context: Context) : View(context) {

    private val density = context.resources.displayMetrics.density
    private fun dpf(v: Float): Float = v * density

    var gridType: GridType = GridType.THIRDS
        set(value) {
            field = value
            invalidate()
        }

    var gridAlpha: Float = 0.72f
        set(value) {
            field = value.coerceIn(0.15f, 1.0f)
            invalidate()
        }

    var showLevel: Boolean = true
        set(value) {
            field = value
            invalidate()
        }

    private var levelAngleDeg: Float = 0f
    private var isLevel: Boolean = false
    private var isFlat: Boolean = false

    private var timerProgress: Float = 0f
    private var timerText: String = ""

    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        style = Paint.Style.STROKE
        strokeWidth = dpf(2.2f)
    }

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = dpf(1.0f)
    }

    private val accentLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#F59E0B")
        style = Paint.Style.STROKE
        strokeWidth = dpf(1.25f)
    }

    private val dashedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = dpf(1.0f)
        pathEffect = DashPathEffect(floatArrayOf(dpf(8f), dpf(6f)), 0f)
    }

    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#F59E0B")
        style = Paint.Style.FILL
    }

    private val levelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = dpf(2.0f)
        strokeCap = Paint.Cap.ROUND
    }

    private val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(180, 13, 17, 23)
        style = Paint.Style.FILL
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = dpf(12f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }

    private val timerBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#F59E0B")
        style = Paint.Style.FILL
    }

    private val tempRect = RectF()

    fun updateLevel(angleDeg: Float, level: Boolean, flat: Boolean) {
        levelAngleDeg = angleDeg
        isLevel = level
        isFlat = flat
        if (showLevel) invalidate()
    }

    fun updateTimer(progress: Float, label: String) {
        timerProgress = progress.coerceIn(0f, 1f)
        timerText = label
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val mainAlpha = (gridAlpha * 215).toInt().coerceIn(25, 235)
        val shadAlpha = (gridAlpha * 110).toInt().coerceIn(15, 130)

        linePaint.alpha = mainAlpha
        accentLinePaint.alpha = mainAlpha
        dashedPaint.alpha = mainAlpha
        shadowPaint.alpha = shadAlpha
        dotPaint.alpha = mainAlpha

        when (gridType) {
            GridType.NONE -> Unit
            GridType.THIRDS -> drawRuleOfThirds(canvas, w, h)
            GridType.GOLDEN_TRIANGLES -> drawGoldenTriangles(canvas, w, h)
            GridType.PRODUCT_BOX -> drawProductBox(canvas, w, h)
            GridType.CINEMA_BARS -> drawCinemaFrame(canvas, w, h)
        }

        if (showLevel) {
            drawHorizonLevel(canvas, w, h)
        }

        if (timerProgress > 0f) {
            drawTimerBar(canvas, w)
        }
    }

    private fun drawDualLine(canvas: Canvas, x1: Float, y1: Float, x2: Float, y2: Float, paint: Paint = linePaint) {
        canvas.drawLine(x1, y1, x2, y2, shadowPaint)
        canvas.drawLine(x1, y1, x2, y2, paint)
    }

    private fun drawRuleOfThirds(canvas: Canvas, w: Float, h: Float) {
        val x1 = w / 3f
        val x2 = 2f * w / 3f
        val y1 = h / 3f
        val y2 = 2f * h / 3f

        drawDualLine(canvas, x1, 0f, x1, h)
        drawDualLine(canvas, x2, 0f, x2, h)
        drawDualLine(canvas, 0f, y1, w, y1)
        drawDualLine(canvas, 0f, y2, w, y2)

        val r = dpf(3.2f)
        canvas.drawCircle(x1, y1, r, dotPaint)
        canvas.drawCircle(x2, y1, r, dotPaint)
        canvas.drawCircle(x1, y2, r, dotPaint)
        canvas.drawCircle(x2, y2, r, dotPaint)

        val cx = w / 2f
        val cy = h / 2f
        val arm = dpf(10f)
        drawDualLine(canvas, cx - arm, cy, cx + arm, cy, accentLinePaint)
        drawDualLine(canvas, cx, cy - arm, cx, cy + arm, accentLinePaint)
    }

    private fun drawGoldenTriangles(canvas: Canvas, w: Float, h: Float) {
        drawDualLine(canvas, 0f, 0f, w, h)

        val denom = w * w + h * h
        val t1 = (h * h) / denom
        val px1 = t1 * w
        val py1 = t1 * h
        drawDualLine(canvas, 0f, h, px1, py1)
        canvas.drawCircle(px1, py1, dpf(3.8f), dotPaint)

        val t2 = (w * w) / denom
        val px2 = t2 * w
        val py2 = t2 * h
        drawDualLine(canvas, w, 0f, px2, py2)
        canvas.drawCircle(px2, py2, dpf(3.8f), dotPaint)
    }

    private fun drawProductBox(canvas: Canvas, w: Float, h: Float) {
        val cx = w / 2f
        val cy = h / 2f

        drawDualLine(canvas, cx, 0f, cx, h, dashedPaint)
        drawDualLine(canvas, 0f, cy, w, cy, dashedPaint)

        val sqSize = minOf(w, h) * 0.78f
        val left = cx - sqSize / 2f
        val top = cy - sqSize / 2f
        val right = cx + sqSize / 2f
        val bottom = cy + sqSize / 2f

        canvas.drawRect(left, top, right, bottom, shadowPaint)
        canvas.drawRect(left, top, right, bottom, accentLinePaint)

        val h45 = sqSize * 1.15f
        if (h45 < h * 0.88f) {
            val top45 = cy - h45 / 2f
            val bottom45 = cy + h45 / 2f
            canvas.drawRect(left, top45, right, bottom45, dashedPaint)
        }

        canvas.drawCircle(cx, cy, dpf(6f), accentLinePaint)
    }

    private fun drawCinemaFrame(canvas: Canvas, w: Float, h: Float) {
        val boxW = w * 0.92f
        val boxH = (boxW / 2.39f).coerceAtMost(h * 0.6f)
        val left = (w - boxW) / 2f
        val top = (h - boxH) / 2f
        val right = left + boxW
        val bottom = top + boxH

        drawDualLine(canvas, left, top, right, top, accentLinePaint)
        drawDualLine(canvas, left, bottom, right, bottom, accentLinePaint)
        drawDualLine(canvas, left, top, left, bottom, dashedPaint)
        drawDualLine(canvas, right, top, right, bottom, dashedPaint)

        val cx = w / 2f
        val cy = h / 2f
        val arm = dpf(10f)
        drawDualLine(canvas, cx - arm, cy, cx + arm, cy)
        drawDualLine(canvas, cx, cy - arm, cx, cy + arm)
    }

    private fun drawHorizonLevel(canvas: Canvas, w: Float, h: Float) {
        val cx = w / 2f
        val cy = h * 0.56f

        if (isFlat) {
            val bw = dpf(48f)
            val bh = dpf(13f)
            tempRect.set(cx - bw, cy - bh, cx + bw, cy + bh)
            canvas.drawRoundRect(tempRect, dpf(10f), dpf(10f), badgeBgPaint)
            textPaint.color = Color.parseColor("#60A5FA")
            textPaint.textSize = dpf(11.5f)
            canvas.drawText("وضع مسطّح", cx, cy + dpf(4f), textPaint)
            return
        }

        val activeColor = if (isLevel) {
            Color.parseColor("#10B981")
        } else if (abs(levelAngleDeg) <= 5f) {
            Color.parseColor("#F59E0B")
        } else {
            Color.WHITE
        }

        val span = w * 0.28f
        val tickLen = dpf(12f)
        canvas.drawLine(cx - span, cy, cx - span + tickLen, cy, shadowPaint)
        canvas.drawLine(cx + span - tickLen, cy, cx + span, cy, shadowPaint)

        // Keep rotating bar aligned with the real-world horizon
        canvas.save()
        canvas.rotate(levelAngleDeg, cx, cy)
        levelPaint.color = activeColor
        levelPaint.alpha = (gridAlpha * 235).toInt().coerceIn(80, 255)
        val innerGap = dpf(24f)
        canvas.drawLine(cx - span + dpf(16f), cy, cx - innerGap, cy, levelPaint)
        canvas.drawLine(cx + innerGap, cy, cx + span - dpf(16f), cy, levelPaint)
        canvas.restore()

        val degStr = String.format(Locale.US, "%.1f°", abs(levelAngleDeg))
        val bw = dpf(22f)
        val bh = dpf(11f)
        tempRect.set(cx - bw, cy - bh, cx + bw, cy + bh)
        canvas.drawRoundRect(tempRect, dpf(9f), dpf(9f), badgeBgPaint)
        textPaint.color = activeColor
        textPaint.textSize = dpf(10.5f)
        canvas.drawText(degStr, cx, cy + dpf(3.8f), textPaint)
    }

    private fun drawTimerBar(canvas: Canvas, w: Float) {
        val pad = dpf(16f)
        val barTop = dpf(46f)
        val barH = dpf(6f)
        val totalW = w - pad * 2f

        tempRect.set(pad, barTop, pad + totalW, barTop + barH)
        canvas.drawRoundRect(tempRect, dpf(4f), dpf(4f), badgeBgPaint)

        timerBarPaint.color = if (timerProgress >= 0.99f) {
            Color.parseColor("#10B981")
        } else {
            Color.parseColor("#F59E0B")
        }
        tempRect.set(pad, barTop, pad + totalW * timerProgress, barTop + barH)
        canvas.drawRoundRect(tempRect, dpf(4f), dpf(4f), timerBarPaint)

        if (timerText.isNotEmpty()) {
            val bw = dpf(52f)
            tempRect.set(w / 2f - bw, barTop + dpf(11f), w / 2f + bw, barTop + dpf(33f))
            canvas.drawRoundRect(tempRect, dpf(10f), dpf(10f), badgeBgPaint)
            textPaint.color = Color.WHITE
            textPaint.textSize = dpf(11.5f)
            canvas.drawText(timerText, w / 2f, barTop + dpf(26f), textPaint)
        }
    }
}
