package com.chieunh.hanzitablet.strokes

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlin.math.floor

private const val DATA_SIZE = 1024f
private const val DATA_BASELINE = 900f
private const val REPLAY_MS_PER_STROKE = 550
private const val REPLAY_MAX_MS = 15_000

private val PendingColor = Color(0x2E18181B)
private val DoneColor = Color(0x7315803D)
private val CurrentFill = Color(0x8CB91C1C)
private val CurrentGuide = Color(0xE6991B1B)
private val ReplayDoneColor = Color(0x8C18181B)
private val ReplayInk = Color(0xD9B91C1C)

/** Outline + median paths of one character, parsed once. */
private class PreparedChar(
    val outlines: List<Path>,
    val medians: List<Path>,
    val starts: List<Offset?>
)

private fun prepare(data: CharStrokes): PreparedChar? = runCatching {
    val outlines = data.strokePaths.map { PathParser().parsePathString(it).toPath() }
    val medians = data.medians.map { pts ->
        Path().apply {
            pts.firstOrNull()?.let { moveTo(it.x, it.y) }
            pts.drop(1).forEach { lineTo(it.x, it.y) }
        }
    }
    val starts = data.medians.map { pts -> pts.firstOrNull()?.let { Offset(it.x, it.y) } }
    PreparedChar(outlines, medians, starts)
}.getOrNull()

/**
 * Stroke-order Ghost Trace drawn with Compose Canvas/Path from bundled
 * Make Me a Hanzi data. Completed strokes are shown as done, the next stroke
 * to write is highlighted with its start point and direction, and the rest
 * stay faint. Characters without stroke data fall back to the faded glyph.
 *
 * @param completedStrokes number of strokes the learner has already drawn
 * @param replayToken increment to replay the stroke-order animation
 * @param onStrokeDataAvailable reports whether any character has stroke data
 */
@Composable
fun StrokeOrderHint(
    text: String,
    completedStrokes: Int,
    replayToken: Int,
    modifier: Modifier = Modifier,
    onStrokeDataAvailable: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val repository = remember { StrokeDataRepository.get(context) }
    val chars = remember(text) {
        text.codePoints().toArray()
            .map { String(Character.toChars(it)) }
            .take(TianzigeLayout.MAX_BOXES)
    }

    val loaded by produceState<List<CharStrokes?>?>(initialValue = null, chars) {
        value = chars.map { repository.load(it) }
    }
    val prepared = remember(loaded) { loaded?.map { cs -> cs?.let(::prepare) } }
    val strokeCounts = prepared?.map { it?.outlines?.size ?: 0 }.orEmpty()
    val offsets = remember(strokeCounts) { StrokeProgress.startOffsets(strokeCounts) }
    val total = strokeCounts.sum()

    LaunchedEffect(prepared) {
        if (prepared != null) onStrokeDataAvailable(total > 0)
    }

    val replay = remember { Animatable(0f) }
    var replaying by remember { mutableStateOf(false) }
    var strokesAtReplayStart by remember { mutableIntStateOf(0) }

    LaunchedEffect(replayToken, total) {
        if (replayToken <= 0 || total <= 0) return@LaunchedEffect
        strokesAtReplayStart = completedStrokes
        replaying = true
        try {
            replay.snapTo(0f)
            replay.animateTo(
                targetValue = total.toFloat(),
                animationSpec = tween(
                    durationMillis = (total * REPLAY_MS_PER_STROKE).coerceAtMost(REPLAY_MAX_MS),
                    easing = LinearEasing
                )
            )
        } finally {
            replaying = false
        }
    }

    val glyphPaint = remember {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(38, 185, 28, 28)
            textAlign = android.graphics.Paint.Align.CENTER
        }
    }
    val measure = remember { PathMeasure() }

    Canvas(modifier = modifier) {
        if (chars.isEmpty()) return@Canvas
        val boxes = TianzigeLayout.boxes(size.width, size.height, chars.size, 12.dp.toPx())
        // Stop showing the replay as soon as the learner starts writing.
        val showReplay = replaying && completedStrokes == strokesAtReplayStart
        val replayProgress = replay.value

        boxes.forEachIndexed { i, box ->
            val char = prepared?.getOrNull(i)
            if (char == null) {
                // Still loading: draw nothing. Loaded but missing/broken: old faded glyph.
                if (prepared != null) drawFallbackGlyph(chars[i], box, glyphPaint)
                return@forEachIndexed
            }
            val s = box.size / DATA_SIZE
            withTransform({
                translate(box.left, box.top + s * DATA_BASELINE)
                scale(s, -s, pivot = Offset.Zero)
            }) {
                char.outlines.forEachIndexed { j, outline ->
                    val global = offsets[i] + j
                    if (showReplay) {
                        drawReplayStroke(char, j, outline, global, replayProgress, measure)
                    } else {
                        drawProgressStroke(char, j, outline, StrokeProgress.stateOf(global, completedStrokes))
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawProgressStroke(char: PreparedChar, j: Int, outline: Path, state: StrokeState) {
    when (state) {
        StrokeState.DONE -> drawPath(outline, DoneColor)
        StrokeState.PENDING -> drawPath(outline, PendingColor)
        StrokeState.CURRENT -> {
            drawPath(outline, CurrentFill)
            // Direction guide along the stroke's median + start dot.
            drawPath(
                char.medians[j],
                CurrentGuide,
                style = Stroke(width = 16f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            char.starts[j]?.let { drawCircle(CurrentGuide, radius = 34f, center = it) }
        }
    }
}

private fun DrawScope.drawReplayStroke(
    char: PreparedChar,
    j: Int,
    outline: Path,
    global: Int,
    progress: Float,
    measure: PathMeasure
) {
    val active = floor(progress).toInt()
    when {
        global < active -> drawPath(outline, ReplayDoneColor)
        global > active -> drawPath(outline, PendingColor)
        else -> {
            drawPath(outline, PendingColor)
            measure.setPath(char.medians[j], false)
            val partial = Path()
            measure.getSegment(0f, measure.length * (progress - active), partial, true)
            // Reveal the stroke in writing direction: thick brush along the median, clipped to the outline.
            clipPath(outline) {
                drawPath(
                    partial,
                    ReplayInk,
                    style = Stroke(width = 180f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
    }
}

private fun DrawScope.drawFallbackGlyph(char: String, box: GridBox, paint: android.graphics.Paint) {
    paint.textSize = box.size * 0.72f
    val fm = paint.fontMetrics
    val baselineOffset = -(fm.ascent + fm.descent) / 2f
    drawIntoCanvas {
        it.nativeCanvas.drawText(
            char,
            box.left + box.size / 2f,
            box.top + box.size / 2f + baselineOffset,
            paint
        )
    }
}
