package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppScreen
import com.example.ui.components.UpdateAvailableDialog
import com.example.ui.screens.CanvasWorkspaceScreen
import com.example.ui.screens.HomeLibraryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WifiSyncHubScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.BoardSyncTheme
import com.example.update.UpdateStatus
import com.example.viewmodel.BoardSyncViewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: BoardSyncViewModel = viewModel()
            val uiState by vm.uiState.collectAsStateWithLifecycle()
            val wifiState by vm.wifiState.collectAsStateWithLifecycle()
            val updateState by vm.updateState.collectAsStateWithLifecycle()
            val boards by vm.allBoards.collectAsStateWithLifecycle()

            BoardSyncTheme(themeMode = uiState.themeMode) {
                Box(modifier = Modifier.fillMaxSize()) {
                    when (uiState.currentScreen) {
                        AppScreen.HOME -> {
                            HomeLibraryScreen(
                                boards = boards,
                                wifiState = wifiState,
                                updateState = updateState,
                                memoryStats = uiState.memoryStats,
                                themeMode = uiState.themeMode,
                                ecoRamMode = uiState.ecoRamMode,
                                onOpenBoard = { vm.openBoard(it) },
                                onCreateBoard = { title, tpl -> vm.createAndOpenBoard(title, tpl) },
                                onRenameBoard = { id, name -> vm.renameBoard(id, name) },
                                onDuplicateBoard = { vm.duplicateBoard(it) },
                                onDeleteBoard = { vm.deleteBoard(it) },
                                onOpenWifiHub = { vm.navigate(AppScreen.WIFI_HUB) },
                                onOpenSettings = { vm.navigate(AppScreen.SETTINGS) },
                                onCycleTheme = {
                                    val next = when (uiState.themeMode) {
                                        AppThemeMode.SYSTEM -> AppThemeMode.DARK
                                        AppThemeMode.DARK -> AppThemeMode.LIGHT
                                        AppThemeMode.LIGHT -> AppThemeMode.SYSTEM
                                    }
                                    vm.setThemeMode(next)
                                },
                                onDownloadUpdate = { vm.downloadAndOpenUpdate(it) },
                                onOpenInstallPermission = { vm.openInstallPermissionSettings() },
                                onRetryInstall = { vm.retryInstallAfterPermission() },
                                onDismissUpdate = { vm.dismissUpdateBanner() },
                            )
                        }
                        AppScreen.CANVAS -> {
                            CanvasWorkspaceScreen(
                                uiState = uiState,
                                wifiState = wifiState,
                                viewModel = vm,
                                onBackHome = { vm.navigate(AppScreen.HOME) },
                                onOpenWifiHub = { vm.navigate(AppScreen.WIFI_HUB) },
                            )
                        }
                        AppScreen.WIFI_HUB -> {
                            WifiSyncHubScreen(
                                wifiState = wifiState,
                                activeBoardTitle = uiState.activeBoard?.title ?: "BoardSync Panel",
                                activePageIndex = uiState.activePageIndex,
                                totalPages = uiState.pages.size,
                                spotlightEnabled = uiState.spotlightEnabled,
                                onBack = {
                                    vm.navigate(if (uiState.activeBoard != null) AppScreen.CANVAS else AppScreen.HOME)
                                },
                                onOpenBoardCanvas = { vm.navigate(AppScreen.CANVAS) },
                                onStartHost = { vm.wifiEngine.startHosting(it) },
                                onRefreshDiscovery = { vm.wifiEngine.startDiscovery() },
                                onConnectToHost = { ip, port, pin -> vm.wifiEngine.connectToHost(ip, port, pin) },
                                onDisconnect = { vm.wifiEngine.stopAll() },
                                onSendLaser = { x, y -> vm.appendLaserPoint(x, y) },
                                onPrevPage = { vm.switchPage(uiState.activePageIndex - 1) },
                                onNextPage = { vm.switchPage(uiState.activePageIndex + 1) },
                                onToggleSpotlight = { vm.toggleSpotlight() },
                                onClearPage = { vm.clearActivePage() },
                                onPushStickyNote = { text, color -> vm.addStickyNote(text, color) },
                                onPushPhotoUri = { uri -> vm.importAndInsertImage(uri, pushToWifi = true) },
                            )
                        }
                        AppScreen.SETTINGS -> {
                            SettingsScreen(
                                themeMode = uiState.themeMode,
                                ecoRamMode = uiState.ecoRamMode,
                                palmEraseEnabled = uiState.palmEraseEnabled,
                                palmSensitivity = uiState.palmSensitivity,
                                stylusOnlyMode = uiState.stylusOnlyMode,
                                memoryStats = uiState.memoryStats,
                                updateState = updateState,
                                onSetThemeMode = { vm.setThemeMode(it) },
                                onSetEcoRamMode = { vm.setEcoRamMode(it) },
                                onTogglePalmErase = { vm.togglePalmErase() },
                                onSetPalmSensitivity = { vm.setPalmSensitivity(it) },
                                onToggleStylusOnly = { vm.toggleStylusOnlyMode() },
                                onSaveUpdateRepo = { vm.setUpdateRepository(it) },
                                onSaveUpdateToken = { vm.setUpdateToken(it) },
                                onCheckUpdates = { vm.checkForUpdates(silentIfUnconfigured = false) },
                                onDownloadUpdate = { vm.downloadAndOpenUpdate(it) },
                                onOpenInstallPermission = { vm.openInstallPermissionSettings() },
                                onRetryInstall = { vm.retryInstallAfterPermission() },
                                onBack = { vm.navigate(AppScreen.HOME) },
                            )
                        }
                    }

                    // Auto-popup dialog when a newer GitHub APK is discovered on launch
                    val avail = updateState.status as? UpdateStatus.Available
                    if (avail != null &&
                        updateState.dismissedVersionCode != avail.info.versionCode &&
                        uiState.currentScreen == AppScreen.HOME
                    ) {
                        UpdateAvailableDialog(
                            info = avail.info,
                            currentVersionName = updateState.currentVersionName,
                            onDownloadAndInstall = { vm.downloadAndOpenUpdate(avail.info) },
                            onLater = { vm.dismissUpdateBanner() },
                        )
                    }

                    // Transient Toast Pill
                    ToastOverlay(
                        message = uiState.toastMessage,
                        onDismiss = { vm.clearToast() },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(top = 74.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ToastOverlay(
    message: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(message) {
        if (message != null) {
            delay(2100L)
            onDismiss()
        }
    }
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.inverseSurface,
            tonalElevation = 6.dp,
        ) {
            Text(
                text = message.orEmpty(),
                color = MaterialTheme.colorScheme.inverseOnSurface,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
    }
}
