package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.AppUpdatesSettingsCard
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.update.AppUpdateInfo
import com.example.update.UpdateUiState
import com.example.viewmodel.BoardMemoryStats
import com.example.viewmodel.PalmSensitivity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    themeMode: AppThemeMode,
    ecoRamMode: Boolean,
    palmEraseEnabled: Boolean,
    palmSensitivity: PalmSensitivity,
    stylusOnlyMode: Boolean = false,
    memoryStats: BoardMemoryStats,
    updateState: UpdateUiState,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onSetEcoRamMode: (Boolean) -> Unit,
    onTogglePalmErase: () -> Unit,
    onSetPalmSensitivity: (PalmSensitivity) -> Unit,
    onToggleStylusOnly: () -> Unit = {},
    onSaveUpdateRepo: (String) -> Boolean,
    onSaveUpdateToken: (String) -> Unit,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: (AppUpdateInfo) -> Unit,
    onOpenInstallPermission: () -> Unit,
    onRetryInstall: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("Settings & Performance") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .widthIn(max = 720.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Appearance Theme Mode
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("App Appearance", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "Switch UI chrome cleanly between Light, Dark, or System default. Board surface colors remain independent.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                label = { Text(mode.label) },
                            )
                        }
                    }
                }
            }

            // Eco-RAM Performance Mode for Old Smart Interactive Panels
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Eco-RAM Panel Mode", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Simplifies stroke points, trims undo history, and disables dual-pass chalk/brush effects for silky smooth drawing on older Android panels (1–2 GB RAM).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(checked = ecoRamMode, onCheckedChange = onSetEcoRamMode)
                    }
                }
            }

            // Palm Erase Gesture Settings
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.PanTool, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Palm Erase", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Rest your palm or flat hand (or stylus eraser end) on the panel to erase strokes & shapes naturally.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(checked = palmEraseEnabled, onCheckedChange = { onTogglePalmErase() })
                    }
                    if (palmEraseEnabled) {
                        Text("Palm Detection Sensitivity", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PalmSensitivity.entries.forEach { level ->
                                FilterChip(
                                    selected = palmSensitivity == level,
                                    onClick = { onSetPalmSensitivity(level) },
                                    label = { Text(level.label) },
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("S Pen / Stylus Only Mode", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Auto-rejects resting palms while S Pen is active or hovering. Turn on to block all finger drawing too. Hold the S Pen side button to erase anytime.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(checked = stylusOnlyMode, onCheckedChange = { onToggleStylusOnly() })
                    }
                }
            }

            // Live Heap Telemetry
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Memory, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Text("Live Memory Footprint", style = MaterialTheme.typography.titleMedium)
                    }
                    val ratio = (memoryStats.usedMb.toFloat() / memoryStats.maxMb.toFloat()).coerceIn(0f, 1f)
                    LinearProgressIndicator(progress = { ratio }, modifier = Modifier.fillMaxWidth())
                    Text(
                        text = "${memoryStats.usedMb} MB used of ${memoryStats.maxMb} MB heap  •  ${memoryStats.strokeCountOnPage} strokes on active page",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "BoardSync uses vector paths and RGB_565 downsampled photos instead of full-resolution bitmaps to keep memory usage ultra-low.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // In-App GitHub Latest APK Updates
            AppUpdatesSettingsCard(
                updateState = updateState,
                onSaveRepo = onSaveUpdateRepo,
                onSaveToken = onSaveUpdateToken,
                onCheckNow = onCheckUpdates,
                onDownloadAndInstall = onDownloadUpdate,
                onOpenInstallPermission = onOpenInstallPermission,
                onRetryInstall = onRetryInstall,
            )
        }
    }
}
