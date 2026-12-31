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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
fun ClozeWriteScreen(viewModel: MainViewModel) {
    val state by viewModel.clozeState.collectAsState()
    val tabletSettings by viewModel.tabletSettings.collectAsState()
    val detectedTablet by viewModel.detectedTablet.collectAsState()
    var showOptionsDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Difficulty HSK 1-6 selector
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
                    FilterChip(
                        selected = lvl in state.options.selectedLevels,
                        onClick = { viewModel.toggleClozeLevel(lvl) },
                        label = { Text("HSK $lvl", fontSize = 12.sp) }
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            IconButton(onClick = { showOptionsDialog = true }) {
                Icon(Icons.Default.Tune, contentDescription = "Tùy chọn điền câu")
            }
        }

        // Stats row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Câu ${if (state.pool.isEmpty()) 0 else state.currentIndex + 1}/${state.pool.size}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Đúng: ${state.correctCount}", color = JadeGreen, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                Text("Sai: ${state.wrongCount}", color = CrimsonPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                Text("Chuỗi: ${state.streak}🔥", color = AmberHint, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            }
        }

        val q = state.currentQuestion
        if (state.isLoading || q == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return
        }

        // Cloze Sentence Card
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
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(color = CrimsonSoft, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = "Điền từ • HSK ${q.level} (${q.answer.length} chữ)",
                            color = CrimsonPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Row {
                        IconButton(
                            onClick = { viewModel.speakChinese(q.fullSentence.ifBlank { q.answer }) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Nghe cả câu", tint = CrimsonPrimary)
                        }
                        IconButton(
                            onClick = { viewModel.toggleClozeGhostHint() },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Default.Lightbulb,
                                contentDescription = "Hiện nét mờ gợi ý",
                                tint = if (state.showGhostHint) AmberHint else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { viewModel.revealClozeAnswer() },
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

                // Sentence with blank or filled answer
                val before = q.sentenceBlank.substringBefore("____")
                val after = q.sentenceBlank.substringAfter("____", "")
                val blankDisplay = if (state.revealAnswer || state.status == AnswerStatus.CORRECT) {
                    q.answer
                } else {
                    "＿".repeat(q.answer.length.coerceIn(1, 4))
                }
                val annotatedSentence = buildAnnotatedString {
                    append(before)
                    withStyle(
                        SpanStyle(
                            color = if (state.status == AnswerStatus.CORRECT) JadeGreen else CrimsonPrimary,
                            fontWeight = FontWeight.Bold,
                            textDecoration = TextDecoration.Underline
                        )
                    ) {
                        append(" $blankDisplay ")
                    }
                    append(after)
                }
                Text(
                    text = annotatedSentence,
                    fontSize = 20.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.Medium
                )

                if (state.options.showSentenceTranslation) {
                    val translation = q.viTranslation.ifBlank { q.enTranslation }
                    if (translation.isNotBlank()) {
                        Text(
                            text = translation,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                val hintParts = buildList {
                    if (state.options.showTargetPinyin && q.pinyin.isNotBlank()) add("Pinyin: ${q.pinyin}")
                    if (state.options.showTargetMeaning && q.meaning.isNotBlank()) add("Nghĩa từ: ${q.meaning}")
                }
                if (hintParts.isNotEmpty()) {
                    Text(
                        text = hintParts.joinToString(" • "),
                        fontSize = 13.sp,
                        color = AmberHint,
                        fontWeight = FontWeight.Medium
                    )
                }

                if (state.status == AnswerStatus.CORRECT) {
                    Surface(
                        color = JadeSoft,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "✓ Chính xác! ${q.answer} (${q.pinyin})",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = JadeGreen,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                } else if (state.status == AnswerStatus.WRONG) {
                    Surface(
                        color = CrimsonSoft,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "✗ Chưa đúng (nhận diện: ${state.selectedCandidate}). Hãy viết lại hoặc xem gợi ý.",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = CrimsonPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                } else if (state.revealAnswer) {
                    Surface(
                        color = AmberSoft,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Đáp án: ${q.answer} (${q.pinyin}) — ${q.meaning}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AmberHint,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Drawing Canvas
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
            charBoxCount = q.answer.length.coerceIn(1, 4),
            ghostHintText = if (state.showGhostHint) q.answer else "",
            borderColor = borderColor,
            onStrokesChanged = { strokes, w, h -> viewModel.onClozeStrokesChanged(strokes, w, h) },
            onTelemetryChanged = { viewModel.updateTelemetry(it) },
            onStylusAction = { action ->
                if (action == StylusButtonAction.RECOGNIZE) viewModel.checkClozeAnswer()
            },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        )

        // Candidates bar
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
                    text = "Viết từ còn thiếu lên bảng vẽ",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                state.candidates.forEach { cand ->
                    val isSelected = cand == state.selectedCandidate
                    AssistChip(
                        onClick = { viewModel.pickClozeCandidate(cand) },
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

        // Bottom Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { viewModel.undoClozeStroke() },
                enabled = state.strokes.isNotEmpty(),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            OutlinedButton(
                onClick = { viewModel.clearClozeCanvas() },
                enabled = state.strokes.isNotEmpty(),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Button(
                onClick = { viewModel.checkClozeAnswer() },
                enabled = state.strokes.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
                modifier = Modifier.weight(1.7f)
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Kiểm tra", maxLines = 1)
            }
            Button(
                onClick = { viewModel.nextClozeQuestion() },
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
            title = { Text("Tùy chọn Điền từ vào chỗ trống") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OptionSwitchRow("Hiện bản dịch của câu", state.options.showSentenceTranslation) { v ->
                        viewModel.updateClozeOptions { it.copy(showSentenceTranslation = v) }
                    }
                    OptionSwitchRow("Hiện nghĩa gợi ý của từ cần điền", state.options.showTargetMeaning) { v ->
                        viewModel.updateClozeOptions { it.copy(showTargetMeaning = v) }
                    }
                    OptionSwitchRow("Hiện Pinyin của từ cần điền", state.options.showTargetPinyin) { v ->
                        viewModel.updateClozeOptions { it.copy(showTargetPinyin = v) }
                    }
                    OptionSwitchRow("Hiện ô kẻ chữ điền (田字格)", state.options.showGrid) { v ->
                        viewModel.updateClozeOptions { it.copy(showGrid = v) }
                    }
                    OptionSwitchRow("Tự động chuyển câu khi đúng", state.options.autoNextOnCorrect) { v ->
                        viewModel.updateClozeOptions { it.copy(autoNextOnCorrect = v) }
                    }
                    OptionSwitchRow("Tự đọc cả câu khi đúng", state.options.autoSpeakOnCorrect) { v ->
                        viewModel.updateClozeOptions { it.copy(autoSpeakOnCorrect = v) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showOptionsDialog = false }) { Text("Đóng") }
            }
        )
    }
}
