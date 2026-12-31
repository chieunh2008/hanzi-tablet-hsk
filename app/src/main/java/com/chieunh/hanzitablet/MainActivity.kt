package com.chieunh.hanzitablet

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.TabletAndroid
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chieunh.hanzitablet.recognition.ModelDownloadState
import com.chieunh.hanzitablet.ui.AppTab
import com.chieunh.hanzitablet.ui.MainViewModel
import com.chieunh.hanzitablet.ui.screens.ClozeWriteScreen
import com.chieunh.hanzitablet.ui.screens.DictionaryScreen
import com.chieunh.hanzitablet.ui.screens.TabletSettingsScreen
import com.chieunh.hanzitablet.ui.screens.VocabWriteScreen
import com.chieunh.hanzitablet.ui.theme.AmberHint
import com.chieunh.hanzitablet.ui.theme.AmberSoft
import com.chieunh.hanzitablet.ui.theme.CrimsonPrimary
import com.chieunh.hanzitablet.ui.theme.CrimsonSoft
import com.chieunh.hanzitablet.ui.theme.HanziTabletTheme
import com.chieunh.hanzitablet.ui.theme.JadeGreen
import com.chieunh.hanzitablet.ui.theme.JadeSoft

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            HanziTabletTheme {
                HanziTabletApp(viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.tabletManager.refreshDevices()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HanziTabletApp(viewModel: MainViewModel) {
    val selectedTab by viewModel.selectedTab.collectAsState()
    val modelState by viewModel.modelState.collectAsState()
    val detectedTablet by viewModel.detectedTablet.collectAsState()
    val tabletSettings by viewModel.tabletSettings.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Hanzi Tablet HSK",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                actions = {
                    val isHardware = detectedTablet.hasHardwareTabletOrStylus
                    val chipText = if (tabletSettings.selectedBrand.name != "AUTO") {
                        tabletSettings.selectedBrand.displayName
                    } else if (isHardware) {
                        detectedTablet.detectedBrand.displayName
                    } else {
                        "Cảm ứng"
                    }
                    Surface(
                        color = if (isHardware) JadeSoft else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .padding(end = 10.dp)
                            .clickable { viewModel.selectTab(AppTab.TABLET) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Usb,
                                contentDescription = null,
                                tint = if (isHardware) JadeGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = chipText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isHardware) JadeGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                AppTab.entries.forEach { tab ->
                    val icon = when (tab) {
                        AppTab.VOCAB_WRITE -> Icons.Default.Draw
                        AppTab.CLOZE_WRITE -> Icons.Default.EditNote
                        AppTab.DICTIONARY -> Icons.Default.Book
                        AppTab.TABLET -> Icons.Default.TabletAndroid
                    }
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        icon = { Icon(icon, contentDescription = tab.label) },
                        label = { Text(tab.label, fontSize = 11.sp) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // ML Kit zh-Hani-CN handwriting model status banner
            when (val ms = modelState) {
                is ModelDownloadState.Checking,
                is ModelDownloadState.Downloading -> {
                    Surface(
                        color = AmberSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = AmberHint
                            )
                            Text(
                                text = if (ms is ModelDownloadState.Downloading) {
                                    "Đang tải mô hình nhận diện chữ Hán (zh-Hani-CN ~20MB)..."
                                } else {
                                    "Đang khởi tạo bộ nhận diện chữ viết tay tiếng Trung..."
                                },
                                fontSize = 12.sp,
                                color = AmberHint
                            )
                        }
                    }
                }
                is ModelDownloadState.Error -> {
                    Surface(
                        color = CrimsonSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = ms.message,
                                fontSize = 12.sp,
                                color = CrimsonPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { viewModel.retryModelDownload() }) {
                                Text("Thử lại", color = CrimsonPrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                is ModelDownloadState.Ready -> Unit
            }

            Box(modifier = Modifier.weight(1f)) {
                when (selectedTab) {
                    AppTab.VOCAB_WRITE -> VocabWriteScreen(viewModel)
                    AppTab.CLOZE_WRITE -> ClozeWriteScreen(viewModel)
                    AppTab.DICTIONARY -> DictionaryScreen(viewModel)
                    AppTab.TABLET -> TabletSettingsScreen(viewModel)
                }
            }
        }
    }
}
