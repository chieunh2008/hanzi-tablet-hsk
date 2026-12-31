package com.chieunh.hanzitablet.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chieunh.hanzitablet.data.HskWord
import com.chieunh.hanzitablet.ui.MainViewModel
import com.chieunh.hanzitablet.ui.theme.CrimsonPrimary
import com.chieunh.hanzitablet.ui.theme.JadeGreen

@Composable
fun DictionaryScreen(viewModel: MainViewModel) {
    var selectedLevel by remember { mutableIntStateOf(1) }
    var searchQuery by remember { mutableStateOf("") }
    var words by remember { mutableStateOf<List<HskWord>>(emptyList()) }
    val levelCounts by viewModel.levelCounts.collectAsState()
    val mastered by viewModel.masteredWords.collectAsState()

    LaunchedEffect(selectedLevel) {
        words = viewModel.loadAllWordsForLevel(selectedLevel)
    }

    val filtered = remember(words, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) words else words.filter {
            it.simplified.contains(q) ||
                it.pinyin.lowercase().contains(q) ||
                it.meaning.lowercase().contains(q) ||
                it.hanViet.lowercase().contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            (1..6).forEach { lvl ->
                val count = levelCounts[lvl]?.first ?: 0
                FilterChip(
                    selected = selectedLevel == lvl,
                    onClick = { selectedLevel = lvl },
                    label = { Text("HSK $lvl ($count)", fontSize = 12.sp) }
                )
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Tìm chữ Hán, Pinyin, nghĩa tiếng Việt...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        val masteredInLevel = remember(words, mastered) { words.count { it.simplified in mastered } }
        Text(
            text = "Hiển thị ${filtered.size}/${words.size} từ HSK $selectedLevel • Đã thuộc: $masteredInLevel",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(filtered, key = { "${it.level}_${it.simplified}_${it.pinyin}" }) { item ->
                val isMastered = item.simplified in mastered
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = item.simplified,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = item.pinyin,
                                    fontSize = 14.sp,
                                    color = CrimsonPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (isMastered) {
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = "Đã thuộc",
                                        tint = JadeGreen,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            if (item.hanViet.isNotBlank()) {
                                Text(
                                    text = "Hán Việt: ${item.hanViet}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = item.meaning,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = { viewModel.speakChinese(item.simplified) }) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Nghe", tint = CrimsonPrimary)
                        }
                        IconButton(onClick = { viewModel.practiceSpecificWord(item) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Tập viết", tint = JadeGreen)
                        }
                    }
                }
            }
        }
    }
}
