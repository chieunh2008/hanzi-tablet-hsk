package com.chieunh.hanzitablet.tablet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.chieunh.hanzitablet.data.InkStroke
import com.chieunh.hanzitablet.strokes.StrokeOrderHint

@Composable
fun TabletCanvas(
    strokes: List<InkStroke>,
    settings: TabletSettings,
    effectiveBrand: TabletBrand,
    hasHardwareTablet: Boolean,
    showGrid: Boolean,
    charBoxCount: Int,
    ghostHintText: String,
    borderColor: Color,
    onStrokesChanged: (List<InkStroke>, Float, Float) -> Unit,
    onTelemetryChanged: ((StylusTelemetry) -> Unit)? = null,
    onStylusAction: ((StylusButtonAction) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    // Auto-play the stroke order once each time the hint is shown; the replay button bumps it.
    var replayToken by remember(ghostHintText) { mutableIntStateOf(1) }
    var hasStrokeData by remember(ghostHintText) { mutableStateOf(false) }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFFFFFBF5),
        border = BorderStroke(2.dp, borderColor),
        shadowElevation = 2.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Ghost Trace: stroke-order hint underneath the transparent ink view.
            if (ghostHintText.isNotEmpty()) {
                StrokeOrderHint(
                    text = ghostHintText,
                    completedStrokes = strokes.size,
                    replayToken = replayToken,
                    onStrokeDataAvailable = { hasStrokeData = it },
                    modifier = Modifier.fillMaxSize()
                )
            }

            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    StylusDrawingView(context).apply {
                        this.settings = settings
                        this.effectiveBrand = effectiveBrand
                        this.hasHardwareTablet = hasHardwareTablet
                        this.showGrid = showGrid
                        this.charBoxCount = charBoxCount
                        this.onStrokesChanged = onStrokesChanged
                        this.onTelemetryChanged = onTelemetryChanged
                        this.onStylusAction = onStylusAction
                    }
                },
                update = { view ->
                    view.settings = settings
                    view.effectiveBrand = effectiveBrand
                    view.hasHardwareTablet = hasHardwareTablet
                    view.showGrid = showGrid
                    view.charBoxCount = charBoxCount
                    view.onStrokesChanged = onStrokesChanged
                    view.onTelemetryChanged = onTelemetryChanged
                    view.onStylusAction = onStylusAction
                    view.setExternalStrokes(strokes)
                }
            )

            if (ghostHintText.isNotEmpty() && hasStrokeData) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.9f),
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(36.dp)
                ) {
                    IconButton(onClick = { replayToken++ }) {
                        Icon(
                            Icons.Default.Replay,
                            contentDescription = "Xem lại thứ tự nét",
                            tint = Color(0xFFB91C1C)
                        )
                    }
                }
            }
        }
    }
}
