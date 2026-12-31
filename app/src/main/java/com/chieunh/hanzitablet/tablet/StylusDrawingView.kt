package com.chieunh.hanzitablet.tablet

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import com.chieunh.hanzitablet.data.InkPoint
import com.chieunh.hanzitablet.data.InkStroke
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class StylusDrawingView(context: Context) : View(context) {

    var settings: TabletSettings = TabletSettings()
        set(value) {
            field = value
            invalidate()
        }

    var effectiveBrand: TabletBrand = TabletBrand.AUTO
    var hasHardwareTablet: Boolean = false

    var showGrid: Boolean = true
        set(value) {
            field = value
            invalidate()
        }

    var charBoxCount: Int = 1
        set(value) {
            field = value.coerceIn(1, 4)
            invalidate()
        }

    var ghostHintText: String = ""
        set(value) {
            field = value
            invalidate()
        }

    var onStrokesChanged: ((List<InkStroke>, Float, Float) -> Unit)? = null
    var onTelemetryChanged: ((StylusTelemetry) -> Unit)? = null
    var onStylusAction: ((StylusButtonAction) -> Unit)? = null

    private val completedStrokes = mutableListOf<InkStroke>()
    private var currentPoints = mutableListOf<InkPoint>()
    private var lastButtonState = 0

    // Hover state for screenless USB-C drawing tablets
    private var hoverX = -1f
    private var hoverY = -1f
    private var isHovering = false

    private val density = resources.displayMetrics.density

    private val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#18181B")
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val gridBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#CBD5E1")
        style = Paint.Style.STROKE
        strokeWidth = 1.5f * density
    }

    private val gridInnerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E2E8F0")
        style = Paint.Style.STROKE
        strokeWidth = 1f * density
        pathEffect = DashPathEffect(floatArrayOf(6f * density, 6f * density), 0f)
    }

    private val ghostTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(38, 185, 28, 28)
        textAlign = Paint.Align.CENTER
    }

    private val hoverOuterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#DC2626")
        style = Paint.Style.STROKE
        strokeWidth = 2f * density
    }

    private val hoverCenterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#DC2626")
        style = Paint.Style.FILL
    }

    private val boxRect = RectF()

    fun setExternalStrokes(strokes: List<InkStroke>) {
        if (strokes == completedStrokes && currentPoints.isEmpty()) return
        completedStrokes.clear()
        completedStrokes.addAll(strokes)
        currentPoints.clear()
        invalidate()
    }

    fun clearCanvas() {
        completedStrokes.clear()
        currentPoints.clear()
        invalidate()
        notifyStrokesChanged()
    }

    fun undoStroke() {
        if (completedStrokes.isNotEmpty()) {
            completedStrokes.removeAt(completedStrokes.lastIndex)
            invalidate()
            notifyStrokesChanged()
        }
    }

    override fun onHoverEvent(event: MotionEvent): Boolean {
        val toolType = event.getToolType(0)
        handleStylusButtons(event.buttonState)

        val mappedX = mapX(event.x)
        val mappedY = mapY(event.y)

        when (event.actionMasked) {
            MotionEvent.ACTION_HOVER_ENTER,
            MotionEvent.ACTION_HOVER_MOVE -> {
                isHovering = true
                hoverX = mappedX
                hoverY = mappedY
                onTelemetryChanged?.invoke(
                    StylusTelemetry(
                        x = mappedX,
                        y = mappedY,
                        pressure = 0f,
                        tilt = event.getAxisValue(MotionEvent.AXIS_TILT),
                        toolType = toolTypeLabel(toolType),
                        isHovering = true
                    )
                )
                if (settings.showHoverCursor) invalidate()
                return true
            }
            MotionEvent.ACTION_HOVER_EXIT -> {
                isHovering = false
                onTelemetryChanged?.invoke(
                    StylusTelemetry(
                        x = mappedX,
                        y = mappedY,
                        pressure = 0f,
                        tilt = 0f,
                        toolType = toolTypeLabel(toolType),
                        isHovering = false
                    )
                )
                if (settings.showHoverCursor) invalidate()
                return true
            }
        }
        return super.onHoverEvent(event)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val toolType = event.getToolType(0)
        handleStylusButtons(event.buttonState)

        // Check input filter / palm rejection
        if (!shouldAcceptInput(toolType)) {
            return false
        }

        // Support physical eraser end of Wacom / Huion / S-Pen
        if (toolType == MotionEvent.TOOL_TYPE_ERASER) {
            if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                undoStroke()
            }
            return true
        }

        // Prevent parent ScrollView/Pager from stealing stylus/touch drags
        parent?.requestDisallowInterceptTouchEvent(true)

        val mappedX = mapX(event.x)
        val mappedY = mapY(event.y)
        val rawPressure = event.getAxisValue(MotionEvent.AXIS_PRESSURE).coerceIn(0f, 1.5f)
        val tilt = event.getAxisValue(MotionEvent.AXIS_TILT)

        onTelemetryChanged?.invoke(
            StylusTelemetry(
                x = mappedX,
                y = mappedY,
                pressure = rawPressure,
                tilt = tilt,
                toolType = toolTypeLabel(toolType),
                isHovering = false
            )
        )

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                isHovering = false
                currentPoints = mutableListOf(
                    InkPoint(mappedX, mappedY, event.eventTime, rawPressure)
                )
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                // Capture all high-frequency historical samples from USB-C tablets (200Hz+)
                val historySize = event.historySize
                for (h in 0 until historySize) {
                    val hx = mapX(event.getHistoricalX(h))
                    val hy = mapY(event.getHistoricalY(h))
                    val hp = event.getHistoricalPressure(h).coerceIn(0f, 1.5f)
                    val ht = event.getHistoricalEventTime(h)
                    currentPoints.add(InkPoint(hx, hy, ht, hp))
                }
                currentPoints.add(InkPoint(mappedX, mappedY, event.eventTime, rawPressure))
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP -> {
                currentPoints.add(InkPoint(mappedX, mappedY, event.eventTime, rawPressure))
                if (currentPoints.isNotEmpty()) {
                    completedStrokes.add(InkStroke(currentPoints.toList()))
                    currentPoints = mutableListOf()
                    invalidate()
                    notifyStrokesChanged()
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                currentPoints.clear()
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun shouldAcceptInput(toolType: Int): Boolean {
        if (settings.selectedBrand == TabletBrand.TOUCH_ONLY) {
            return true
        }
        return when (settings.inputFilterMode) {
            InputFilterMode.STYLUS_ONLY -> {
                toolType == MotionEvent.TOOL_TYPE_STYLUS ||
                    toolType == MotionEvent.TOOL_TYPE_ERASER ||
                    toolType == MotionEvent.TOOL_TYPE_MOUSE
            }
            InputFilterMode.STYLUS_AND_TOUCH -> true
            InputFilterMode.AUTO -> {
                // If user has a hardware tablet connected and is currently hovering/drawing with stylus,
                // reject accidental finger touches; otherwise allow both!
                if (hasHardwareTablet && isHovering && toolType == MotionEvent.TOOL_TYPE_FINGER) {
                    false
                } else {
                    true
                }
            }
        }
    }

    private fun handleStylusButtons(buttonState: Int) {
        val newlyPressed = buttonState and lastButtonState.inv()
        lastButtonState = buttonState

        if ((newlyPressed and MotionEvent.BUTTON_STYLUS_PRIMARY) != 0) {
            triggerStylusAction(settings.primaryButtonAction)
        } else if ((newlyPressed and MotionEvent.BUTTON_STYLUS_SECONDARY) != 0) {
            triggerStylusAction(settings.secondaryButtonAction)
        }
    }

    private fun triggerStylusAction(action: StylusButtonAction) {
        when (action) {
            StylusButtonAction.UNDO -> undoStroke()
            StylusButtonAction.CLEAR -> clearCanvas()
            StylusButtonAction.RECOGNIZE -> onStylusAction?.invoke(action)
            StylusButtonAction.NONE -> Unit
        }
    }

    private fun mapX(rawX: Float): Float {
        return if (settings.leftHandedFlip && width > 0) width - rawX else rawX
    }

    private fun mapY(rawY: Float): Float {
        return if (settings.leftHandedFlip && height > 0) height - rawY else rawY
    }

    private fun notifyStrokesChanged() {
        onStrokesChanged?.invoke(completedStrokes.toList(), width.toFloat(), height.toFloat())
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        // 1. Draw Tianzige (田字格) guide boxes
        if (showGrid) {
            drawTianzigeGrid(canvas, w, h)
        }

        // 2. Draw faint ghost character hint if requested
        if (ghostHintText.isNotEmpty()) {
            drawGhostHint(canvas, w, h)
        }

        // 3. Draw completed strokes and active stroke with pressure-sensitive width
        for (stroke in completedStrokes) {
            drawInkStroke(canvas, stroke.points)
        }
        if (currentPoints.isNotEmpty()) {
            drawInkStroke(canvas, currentPoints)
        }

        // 4. Draw live pen hover cursor for screenless USB-C drawing tablets
        if (isHovering && settings.showHoverCursor && hoverX >= 0f && hoverY >= 0f) {
            canvas.drawCircle(hoverX, hoverY, 10f * density, hoverOuterPaint)
            canvas.drawCircle(hoverX, hoverY, 2.5f * density, hoverCenterPaint)
        }
    }

    private fun drawTianzigeGrid(canvas: Canvas, w: Float, h: Float) {
        val count = charBoxCount.coerceIn(1, 4)
        val margin = 12f * density
        val availW = (w - margin * 2f).coerceAtLeast(1f)
        val availH = (h - margin * 2f).coerceAtLeast(1f)
        val boxSize = min(availH, availW / count)
        val totalW = boxSize * count
        val startX = (w - totalW) / 2f
        val startY = (h - boxSize) / 2f

        for (i in 0 until count) {
            val left = startX + i * boxSize
            val top = startY
            val right = left + boxSize
            val bottom = top + boxSize
            val midX = (left + right) / 2f
            val midY = (top + bottom) / 2f

            boxRect.set(left, top, right, bottom)
            canvas.drawRect(boxRect, gridBorderPaint)
            // Crosshair + diagonal dashed guides (米字格)
            canvas.drawLine(midX, top, midX, bottom, gridInnerPaint)
            canvas.drawLine(left, midY, right, midY, gridInnerPaint)
            canvas.drawLine(left, top, right, bottom, gridInnerPaint)
            canvas.drawLine(right, top, left, bottom, gridInnerPaint)
        }
    }

    private fun drawGhostHint(canvas: Canvas, w: Float, h: Float) {
        val chars = ghostHintText.toList()
        if (chars.isEmpty()) return
        val count = chars.size.coerceIn(1, 4)
        val margin = 12f * density
        val availW = (w - margin * 2f).coerceAtLeast(1f)
        val availH = (h - margin * 2f).coerceAtLeast(1f)
        val boxSize = min(availH, availW / count)
        val totalW = boxSize * count
        val startX = (w - totalW) / 2f
        val centerY = h / 2f

        ghostTextPaint.textSize = boxSize * 0.72f
        val fm = ghostTextPaint.fontMetrics
        val textBaselineOffset = -(fm.ascent + fm.descent) / 2f

        chars.take(4).forEachIndexed { idx, ch ->
            val cx = startX + idx * boxSize + boxSize / 2f
            canvas.drawText(ch.toString(), cx, centerY + textBaselineOffset, ghostTextPaint)
        }
    }

    private fun drawInkStroke(canvas: Canvas, points: List<InkPoint>) {
        if (points.isEmpty()) return
        val basePx = settings.baseStrokeWidthDp * density

        if (points.size == 1) {
            inkPaint.strokeWidth = computeWidth(basePx, points[0].pressure)
            canvas.drawPoint(points[0].x, points[0].y, inkPaint)
            return
        }

        for (i in 1 until points.size) {
            val p0 = points[i - 1]
            val p1 = points[i]
            val avgPressure = (p0.pressure + p1.pressure) * 0.5f
            inkPaint.strokeWidth = computeWidth(basePx, avgPressure)
            canvas.drawLine(p0.x, p0.y, p1.x, p1.y, inkPaint)
        }
    }

    private fun computeWidth(basePx: Float, rawPressure: Float): Float {
        if (settings.pressureCurve == PressureCurve.OFF) return basePx
        val gain = effectiveBrand.defaultPressureGain
        val p = (rawPressure * gain).coerceIn(0.08f, 1.25f)
        val curved = p.pow(settings.pressureCurve.exponent)
        return max(basePx * 0.3f, min(basePx * 1.9f, basePx * (0.4f + curved * 1.1f)))
    }

    private fun toolTypeLabel(toolType: Int): String = when (toolType) {
        MotionEvent.TOOL_TYPE_STYLUS -> "Bút bảng vẽ (Stylus)"
        MotionEvent.TOOL_TYPE_ERASER -> "Đầu tẩy bút (Eraser)"
        MotionEvent.TOOL_TYPE_FINGER -> "Ngón tay (Touch)"
        MotionEvent.TOOL_TYPE_MOUSE -> "Chuột / Bảng vẽ HID"
        else -> "Thiết bị khác"
    }
}
