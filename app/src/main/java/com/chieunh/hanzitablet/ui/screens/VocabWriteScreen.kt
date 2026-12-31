package com.chieunh.hanzitablet.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chieunh.hanzitablet.data.StudyOrder
import com.chieunh.hanzitablet.tablet.StylusButtonAction
import com.chieunh.hanzitablet.tablet.TabletCanvas
import com.chieunh.hanzitablet.ui.AnswerStatus
import com.chieunh.hanzitablet.ui.MainViewModel
import com.chieunh.hanzitablet.ui.theme.AmberHint
import com.chieunh.hanzitablet.ui.theme.AmberSoft
import com.chieunh.hanzitablet.ui.theme.CrimsonPrimary
import com.chieunh.hanzitablet.ui.theme.CrimsonSoft
import com.chieunh.hanzitablet.ui.theme.JadeGreen
import com.chieunh.hanzitablet.ui.theme.JadeSoft

@Composable
fun VocabWriteScreen(viewModel: MainViewModel) {
    val state by viewModel.vocabState.collectAsState()
    val tabletSettings by viewModel.tabletSettings.collectAsState()
    val detectedTablet by viewModel.detectedTablet.collectAsState()
    var showOptionsDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Level selector + Options button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                (1..6).forEach { lvl ->
                    val selected = lvl in state.options.selectedLevels
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.toggleVocabLevel(lvl) },
                        label = { Text("HSK $lvl", fontSize = 12.sp) }
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            IconButton(onClick = { showOptionsDialog = true }) {
                Icon(Icons.Default.Tune, contentDescription = "Tùy chọn chế độ viết từ")
            }
        }

        // Stats row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Từ ${if (state.pool.isEmpty()) 0 else state.currentIndex + 1}/${state.pool.size}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Đúng: ${state.correctCount}", color = JadeGreen, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                Text("Sai: ${state.wrongCount}", color = CrimsonPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                Text("Chuỗi: ${state.streak}🔥", color = AmberHint, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            }
        }

        val word = state.currentWord
        if (state.isLoading || word == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return
        }

        // Prompt Card (Meaning + Pinyin + Hán-Việt + Answer reveal)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = CrimsonSoft,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "HSK ${word.level} • ${word.simplified.length} chữ",
                                color = CrimsonPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (state.options.showPinyin) {
                            Text(
                                text = word.pinyin,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = CrimsonPrimary
                            )
                        }
                    }

                    Row {
                        IconButton(
                            onClick = { viewModel.speakChinese(word.simplified) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Nghe phát âm", tint = CrimsonPrimary)
                        }
                        IconButton(
                            onClick = { viewModel.toggleVocabGhostHint() },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Default.Lightbulb,
                                contentDescription = "Hiện nét mờ gợi ý",
                                tint = if (state.showGhostHint) AmberHint else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { viewModel.revealVocabAnswer() },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Default.Visibility,
                                contentDescription = "Xem đáp án",
                                tint = if (state.revealAnswer) CrimsonPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (state.options.showMeaning) {
                    Text(
                        text = word.meaning,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (state.options.showHanViet && word.hanViet.isNotBlank()) {
                    Text(
                        text = "Hán Việt: ${word.hanViet}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (state.revealAnswer || state.status == AnswerStatus.CORRECT) {
                    Surface(
                        color = if (state.status == AnswerStatus.CORRECT) JadeSoft else AmberSoft,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Đáp án: ${word.simplified}",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (state.status == AnswerStatus.CORRECT) JadeGreen else AmberHint
                            )
                            if (state.status == AnswerStatus.CORRECT) {
                                Text(
                                    text = "✓ Chính xác!",
                                    fontWeight = FontWeight.Bold,
                                    color = JadeGreen
                                )
                            }
                        }
                    }
                } else if (state.status == AnswerStatus.WRONG) {
                    Surface(
                        color = CrimsonSoft,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "✗ Chưa đúng (nhận diện: ${state.selectedCandidate}). Hãy viết lại hoặc bấm Đáp án.",
                            fontSize = 13.sp,
                            color = CrimsonPrimary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Drawing Canvas (takes all remaining vertical space for comfortable USB-C tablet writing)
        val borderColor = when (state.status) {
            AnswerStatus.CORRECT -> JadeGreen
            AnswerStatus.WRONG -> CrimsonPrimary
            AnswerStatus.IDLE -> MaterialTheme.colorScheme.outline
        }
        TabletCanvas(
            strokes = state.strokes,
            settings = tabletSettings,
            effectiveBrand = viewModel.effectiveTabletBrand(),
            hasHardwareTablet = detectedTablet.hasHardwareTabletOrStylus,
            showGrid = state.options.showGrid,
            charBoxCount = word.simplified.length.coerceIn(1, 4),
            ghostHintText = if (state.showGhostHint) word.simplified else "",
            borderColor = borderColor,
            onStrokesChanged = { strokes, w, h -> viewModel.onVocabStrokesChanged(strokes, w, h) },
            onTelemetryChanged = { viewModel.updateTelemetry(it) },
            onStylusAction = { action ->
                if (action == StylusButtonAction.RECOGNIZE) viewModel.checkVocabAnswer()
            },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )

        // Recognized candidates strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = if (state.isRecognizing) "Đang nhận diện..." else "Nhận diện:",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (state.candidates.isEmpty() && !state.isRecognizing) {
                Text(
                    text = "Viết chữ giản thể lên bảng vẽ",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                state.candidates.forEach { cand ->
                    val isSelected = cand == state.selectedCandidate
                    AssistChip(
                        onClick = { viewModel.pickVocabCandidate(cand) },
                        label = {
                            Text(
                                text = cand,
                                fontSize = 17.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        border = if (isSelected) BorderStroke(1.5.dp, CrimsonPrimary) else null
                    )
                }
            }
        }

        // Bottom Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { viewModel.undoVocabStroke() },
                enabled = state.strokes.isNotEmpty(),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            OutlinedButton(
                onClick = { viewModel.clearVocabCanvas() },
                enabled = state.strokes.isNotEmpty(),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Button(
                onClick = { viewModel.checkVocabAnswer() },
                enabled = state.strokes.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                modifier = Modifier.weight(1.7f)
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Kiểm tra", maxLines = 1)
            }
            Button(
                onClick = { viewModel.nextVocabWord() },
                colors = ButtonDefaults.buttonColors(containerColor = JadeGreen),
                modifier = Modifier.weight(1.5f)
            ) {
                Text("Next", maxLines = 1)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }

    if (showOptionsDialog) {
        AlertDialog(
            onDismissRequest = { showOptionsDialog = false },
            title = { Text("Tùy chọn chế độ Viết từ") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OptionSwitchRow("Hiện Pinyin", state.options.showPinyin) { v ->
                        viewModel.updateVocabOptions { it.copy(showPinyin = v) }
                    }
                    OptionSwitchRow("Hiện nghĩa tiếng Việt", state.options.showMeaning) { v ->
                        viewModel.updateVocabOptions { it.copy(showMeaning = v) }
                    }
                    OptionSwitchRow("Hiện âm Hán-Việt", state.options.showHanViet) { v ->
                        viewModel.updateVocabOptions { it.copy(showHanViet = v) }
                    }
                    OptionSwitchRow("Hiện ô kẻ chữ điền (田字格)", state.options.showGrid) { v ->
                        viewModel.updateVocabOptions { it.copy(showGrid = v) }
                    }
                    OptionSwitchRow("Tự động chuyển từ khi đúng", state.options.autoNextOnCorrect) { v ->
                        viewModel.updateVocabOptions { it.copy(autoNextOnCorrect = v) }
                    }
                    OptionSwitchRow("Tự đọc phát âm khi đúng", state.options.autoSpeakOnCorrect) { v ->
                        viewModel.updateVocabOptions { it.copy(autoSpeakOnCorrect = v) }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("Thứ tự học:", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StudyOrder.entries.forEach { order ->
                            FilterChip(
                                selected = state.options.order == order,
                                onClick = { viewModel.updateVocabOptions { it.copy(order = order) } },
                                label = { Text(order.label, fontSize = 11.sp) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showOptionsDialog = false }) { Text("Đóng") }
            }
        )
    }
}

@Composable
internal fun OptionSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
