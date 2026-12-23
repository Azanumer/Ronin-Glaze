package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppTab
import com.example.ui.screens.ControlsScreen
import com.example.ui.screens.DeviceScreen
import com.example.ui.screens.SoundScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.theme.GlazeMateTheme
import com.example.viewmodel.GlazeViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: GlazeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            GlazeMateTheme(themeMode = uiState.themeMode) {
                GlazeMateApp(viewModel = viewModel)
            }
        }
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean): ImageVector {
    return when (tab) {
        AppTab.DEVICE -> if (selected) Icons.Rounded.Headphones else Icons.Outlined.Headphones
        AppTab.SOUND -> if (selected) Icons.Rounded.GraphicEq else Icons.Outlined.GraphicEq
        AppTab.TOOLS -> if (selected) Icons.Rounded.Radar else Icons.Outlined.Radar
        AppTab.CONTROLS -> if (selected) Icons.Rounded.MenuBook else Icons.Outlined.MenuBook
    }
}

@Composable
fun GlazeMateApp(viewModel: GlazeViewModel) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var currentTab by rememberSaveable { mutableStateOf(AppTab.DEVICE) }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshBluetoothAndVolume()
    }

    val requestBluetoothPermissions: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            btPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_SCAN
                )
            )
        } else {
            viewModel.refreshBluetoothAndVolume()
        }
    }

    val openBluetoothSettings: () -> Unit = {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshBluetoothAndVolume()
    }

    BackHandler(enabled = currentTab != AppTab.DEVICE) {
        currentTab = AppTab.DEVICE
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_tab_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("rail_tab_${tab.route}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .widthIn(max = 680.dp)
                    ) {
                        Crossfade(targetState = currentTab, label = "tab_crossfade") { tab ->
                            when (tab) {
                                AppTab.DEVICE -> DeviceScreen(
                                    uiState = uiState,
                                    onRequestBtPermission = requestBluetoothPermissions,
                                    onOpenBtSettings = openBluetoothSettings,
                                    onRefresh = { viewModel.refreshBluetoothAndVolume() },
                                    onSelectDevice = { viewModel.selectPreferredDevice(it) },
                                    onVolumeChange = { viewModel.setSystemVolume(it) },
                                    onNavigateTab = { currentTab = it },
                                    onStartQuickChargeTimer = {
                                        viewModel.startChargeTimer(90, "Earbuds Full Charge (1.5h)")
                                        currentTab = AppTab.TOOLS
                                    }
                                )
                                AppTab.SOUND -> SoundScreen(
                                    uiState = uiState,
                                    onToggleEq = { viewModel.setEqEnabled(it) },
                                    onSelectPreset = { viewModel.applyPreset(it) },
                                    onUpdateBand = { idx, gain -> viewModel.updateBandGain(idx, gain) },
                                    onUpdateBass = { viewModel.updateBassBoost(it) },
                                    onUpdateVirtualizer = { viewModel.updateVirtualizer(it) },
                                    onSaveCustomPreset = { viewModel.saveCustomPreset(it) },
                                    onDeleteCustomPreset = { viewModel.deleteCustomPreset(it) },
                                    onVolumeChange = { viewModel.setSystemVolume(it) }
                                )
                                AppTab.TOOLS -> ToolsScreen(
                                    uiState = uiState,
                                    onToggleLoudMode = { viewModel.setFinderLoudMode(it) },
                                    onTogglePing = { viewModel.toggleFinderPing(it) },
                                    onPlayStereoTest = { viewModel.playStereoTest(it) },
                                    onStopAudio = { viewModel.stopStereoAudio() },
                                    onStartChargeTimer = { mins, label -> viewModel.startChargeTimer(mins, label) },
                                    onCancelChargeTimer = { viewModel.cancelChargeTimer() }
                                )
                                AppTab.CONTROLS -> ControlsScreen(
                                    uiState = uiState,
                                    onSelectThemeMode = { viewModel.setThemeMode(it) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
