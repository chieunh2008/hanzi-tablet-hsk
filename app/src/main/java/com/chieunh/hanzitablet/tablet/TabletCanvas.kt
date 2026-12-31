package com.chieunh.hanzitablet.tablet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.chieunh.hanzitablet.data.InkStroke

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
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFFFFFBF5),
        border = BorderStroke(2.dp, borderColor),
        shadowElevation = 2.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    StylusDrawingView(context).apply {
                        this.settings = settings
                        this.effectiveBrand = effectiveBrand
                        this.hasHardwareTablet = hasHardwareTablet
                        this.showGrid = showGrid
                        this.charBoxCount = charBoxCount
                        this.ghostHintText = ghostHintText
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
                    view.ghostHintText = ghostHintText
                    view.onStrokesChanged = onStrokesChanged
                    view.onTelemetryChanged = onTelemetryChanged
                    view.onStylusAction = onStylusAction
                    view.setExternalStrokes(strokes)
                }
            )
        }
    }
}
