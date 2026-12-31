package com.chieunh.hanzitablet.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chieunh.hanzitablet.data.InkStroke
import com.chieunh.hanzitablet.tablet.InputFilterMode
import com.chieunh.hanzitablet.tablet.PressureCurve
import com.chieunh.hanzitablet.tablet.StylusButtonAction
import com.chieunh.hanzitablet.tablet.TabletBrand
import com.chieunh.hanzitablet.tablet.TabletCanvas
import com.chieunh.hanzitablet.ui.MainViewModel
import com.chieunh.hanzitablet.ui.theme.CrimsonPrimary
import com.chieunh.hanzitablet.ui.theme.JadeGreen
import com.chieunh.hanzitablet.ui.theme.JadeSoft
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TabletSettingsScreen(viewModel: MainViewModel) {
    val detected by viewModel.detectedTablet.collectAsState()
    val settings by viewModel.tabletSettings.collectAsState()
    val telemetry by viewModel.telemetry.collectAsState()
    var testStrokes by remember { mutableStateOf<List<InkStroke>>(emptyList()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Live USB-C Connection Status Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = if (detected.hasHardwareTabletOrStylus) JadeSoft else MaterialTheme.colorScheme.surface
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Usb,
                            contentDescription = null,
                            tint = if (detected.hasHardwareTabletOrStylus) JadeGreen else CrimsonPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (detected.isUsbTabletConnected) {
                                "Đã kết nối bảng vẽ USB-C"
                            } else if (detected.isStylusInputAvailable) {
                                "Đã phát hiện bút Stylus"
                            } else {
                                "Chưa phát hiện bảng vẽ USB-C"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                    IconButton(onClick = { viewModel.tabletManager.refreshDevices() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Quét lại USB-C")
                    }
                }

                Text(
                    text = "Thiết bị: ${detected.deviceName} (${detected.detectedBrand.displayName})",
                    fontSize = 13.sp
                )
                if (detected.vendorIdHex.isNotBlank()) {
                    Text(
                        text = "USB VID/PID: ${detected.vendorIdHex} / ${detected.productIdHex}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "Mẹo: Cắm bảng vẽ (Wacom, Huion, XP-Pen, Gaomon, Veikk...) qua cáp OTG / USB-C trực tiếp vào điện thoại. App sẽ tự động nhận diện.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 2. Brand Selection (Auto-detect or Manual Options)
        SectionCard(title = "Loại bảng vẽ (Tự phát hiện hoặc chọn thủ công)") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TabletBrand.entries.forEach { brand ->
                    FilterChip(
                        selected = settings.selectedBrand == brand,
                        onClick = {
                            viewModel.tabletManager.updateSettings { it.copy(selectedBrand = brand) }
                        },
                        label = { Text(brand.displayName, fontSize = 12.sp) }
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = settings.selectedBrand.description,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 3. Palm Rejection / Input Filter
        SectionCard(title = "Chế độ nhận nét & Chống chạm lòng bàn tay") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                InputFilterMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.inputFilterMode == mode,
                        onClick = {
                            viewModel.tabletManager.updateSettings { it.copy(inputFilterMode = mode) }
                        },
                        label = { Text(mode.displayName, fontSize = 12.sp) }
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = settings.inputFilterMode.subtitle,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 4. Pressure, Brush Width, Hover Cursor, Left-handed Flip
        SectionCard(title = "Cảm giác viết & Lực nhấn bút") {
            Text("Độ cong lực nhấn:", fontSize = 13.sp, fontWeight = FontWeight.Medium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PressureCurve.entries.forEach { curve ->
                    FilterChip(
                        selected = settings.pressureCurve == curve,
                        onClick = {
                            viewModel.tabletManager.updateSettings { it.copy(pressureCurve = curve) }
                        },
                        label = { Text(curve.displayName, fontSize = 12.sp) }
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = "Độ dày nét bút cơ bản: ${settings.baseStrokeWidthDp.roundToInt()} dp",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Slider(
                value = settings.baseStrokeWidthDp,
                onValueChange = { w ->
                    viewModel.tabletManager.updateSettings { it.copy(baseStrokeWidthDp = w) }
                },
                valueRange = 3f..16f
            )

            OptionSwitchRow(
                label = "Hiện con trỏ lơ lửng (Hover Cursor) khi di bút",
                checked = settings.showHoverCursor
            ) { v ->
                viewModel.tabletManager.updateSettings { it.copy(showHoverCursor = v) }
            }

            OptionSwitchRow(
                label = "Chế độ tay trái (xoay bảng vẽ 180°)",
                checked = settings.leftHandedFlip
            ) { v ->
                viewModel.tabletManager.updateSettings { it.copy(leftHandedFlip = v) }
            }
        }

        // 5. Stylus Side Buttons
        SectionCard(title = "Gán chức năng nút bấm trên bút") {
            Text("Nút 1 (Primary):", fontSize = 13.sp, fontWeight = FontWeight.Medium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StylusButtonAction.entries.forEach { act ->
                    FilterChip(
                        selected = settings.primaryButtonAction == act,
                        onClick = {
                            viewModel.tabletManager.updateSettings { it.copy(primaryButtonAction = act) }
                        },
                        label = { Text(act.displayName, fontSize = 11.sp) }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text("Nút 2 (Secondary):", fontSize = 13.sp, fontWeight = FontWeight.Medium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StylusButtonAction.entries.forEach { act ->
                    FilterChip(
                        selected = settings.secondaryButtonAction == act,
                        onClick = {
                            viewModel.tabletManager.updateSettings { it.copy(secondaryButtonAction = act) }
                        },
                        label = { Text(act.displayName, fontSize = 11.sp) }
                    )
                }
            }
        }

        // 6. Live Tablet Test Pad
        SectionCard(title = "Khu vực thử bảng vẽ USB-C (Live Test)") {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Loại: ${telemetry.toolType} • Lực nhấn: ${(telemetry.pressure * 100).roundToInt()}% • " +
                        "Tọa độ: (${telemetry.x.roundToInt()}, ${telemetry.y.roundToInt()})" +
                        if (telemetry.isHovering) " • Đang Hover" else "",
                    fontSize = 12.sp,
                    modifier = Modifier.padding(8.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            TabletCanvas(
                strokes = testStrokes,
                settings = settings,
                effectiveBrand = viewModel.effectiveTabletBrand(),
                hasHardwareTablet = detected.hasHardwareTabletOrStylus,
                showGrid = true,
                charBoxCount = 2,
                ghostHintText = "你好",
                borderColor = MaterialTheme.colorScheme.outline,
                onStrokesChanged = { strokes, _, _ -> testStrokes = strokes },
                onTelemetryChanged = { viewModel.updateTelemetry(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
            )
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = { testStrokes = emptyList() },
                modifier = Modifier.align(Alignment.End)
            ) {
                Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Xóa bảng thử")
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(text = title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            content()
        }
    }
}
