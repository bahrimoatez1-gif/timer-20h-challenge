package com.challenge20h.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.challenge20h.app.ui.screens.HistoryScreen
import com.challenge20h.app.ui.screens.SettingsSyncScreen
import com.challenge20h.app.ui.screens.TimerScreen
import com.challenge20h.app.ui.theme.Timer20hTheme
import com.challenge20h.app.ui.viewmodel.ChallengeViewModel

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Permission result handled gracefully; timer works regardless */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            Timer20hTheme {
                ChallengeAppRoot()
            }
        }
    }
}

@Composable
private fun ChallengeAppRoot(viewModel: ChallengeViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Timer, contentDescription = "Timer") },
                    label = { Text("Timer") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.History, contentDescription = "History") },
                    label = { Text("History") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Sync, contentDescription = "Sync") },
                    label = { Text("Sync") }
                )
            }
        }
    ) { innerPadding ->
        androidx.compose.foundation.layout.Box(modifier = Modifier.padding(innerPadding)) {
            when (selectedTab) {
                0 -> TimerScreen(
                    state = state,
                    onStartPause = viewModel::startOrPauseActive,
                    onReset = viewModel::resetActive,
                    onToggleMode = viewModel::toggleDisplayMode,
                    onCreateChallenge = viewModel::createChallenge
                )
                1 -> HistoryScreen(
                    state = state,
                    onSelectChallenge = {
                        viewModel.selectChallenge(it)
                        selectedTab = 0
                    },
                    onDeleteChallenge = viewModel::deleteChallenge
                )
                2 -> SettingsSyncScreen(
                    state = state,
                    onSaveUrl = viewModel::saveBackendUrl,
                    onSyncNow = viewModel::syncNow,
                    onExportBackup = viewModel::generateLocalBackup
                )
            }
        }
    }
}
