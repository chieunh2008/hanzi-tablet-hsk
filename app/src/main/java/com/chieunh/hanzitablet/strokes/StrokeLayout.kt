package com.chieunh.hanzitablet.strokes

import kotlin.math.min

/** A square 田字格 cell in canvas pixels. */
data class GridBox(val left: Float, val top: Float, val size: Float) {
    val right: Float get() = left + size
    val bottom: Float get() = top + size
}

/**
 * Shared layout of the 田字格 boxes so the grid (drawn by StylusDrawingView)
 * and the stroke-order hint (drawn in Compose) line up exactly.
 */
object TianzigeLayout {
    const val MAX_BOXES = 4

    fun boxes(width: Float, height: Float, count: Int, marginPx: Float): List<GridBox> {
        if (width <= 0f || height <= 0f) return emptyList()
        val n = count.coerceIn(1, MAX_BOXES)
        val availW = (width - marginPx * 2f).coerceAtLeast(1f)
        val availH = (height - marginPx * 2f).coerceAtLeast(1f)
        val size = min(availH, availW / n)
        val startX = (width - size * n) / 2f
        val startY = (height - size) / 2f
        return List(n) { i -> GridBox(startX + i * size, startY, size) }
    }
}

enum class StrokeState { DONE, CURRENT, PENDING }

/**
 * Maps how many strokes the learner has drawn onto the stroke order of the whole word.
 * Strokes are counted across characters in order, so for 中国 the 5th user stroke
 * corresponds to the 1st stroke of 国.
 */
object StrokeProgress {
    fun stateOf(globalIndex: Int, completedStrokes: Int): StrokeState = when {
        globalIndex < completedStrokes -> StrokeState.DONE
        globalIndex == completedStrokes -> StrokeState.CURRENT
        else -> StrokeState.PENDING
    }

    /** Global stroke index where each character starts; characters without data contribute 0. */
    fun startOffsets(strokeCounts: List<Int>): List<Int> {
        var acc = 0
        return strokeCounts.map { c -> acc.also { acc += c } }
    }
}
