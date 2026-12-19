package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.update.AppUpdateInfo
import com.example.update.UpdateStatus
import com.example.update.UpdateUiState
import java.util.Locale

@Composable
fun UpdateBannerCard(
    updateState: UpdateUiState,
    onDownloadAndInstall: (AppUpdateInfo) -> Unit,
    onOpenInstallPermission: () -> Unit,
    onRetryInstall: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val status = updateState.status
    val showBanner = when (status) {
        is UpdateStatus.Available -> updateState.dismissedVersionCode != status.info.versionCode
        is UpdateStatus.Downloading,
        is UpdateStatus.NeedsInstallPermission,
        is UpdateStatus.ReadyToInstall -> true
        else -> false
    }
    if (!showBanner) return

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        tonalElevation = 4.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (status) {
                is UpdateStatus.Available -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Update Available: v${status.info.versionName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                text = status.info.releaseNotes.ifBlank { "Tap Update to download and install." },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                                maxLines = 2,
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Dismiss update banner",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Button(
                            onClick = { onDownloadAndInstall(status.info) },
                            modifier = Modifier.height(48.dp),
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Download & Install")
                        }
                    }
                }
                is UpdateStatus.Downloading -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.5.dp)
                        Text(
                            text = "Downloading v${status.info.versionName}…",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        val pct = (status.progress * 100f).toInt()
                        Text(
                            text = if (status.totalMb > 0f) {
                                String.format(Locale.US, "%d%% (%.1f/%.1f MB)", pct, status.downloadedMb, status.totalMb)
                            } else {
                                String.format(Locale.US, "%.1f MB", status.downloadedMb)
                            },
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                    if (status.totalMb > 0f) {
                        LinearProgressIndicator(progress = { status.progress }, modifier = Modifier.fillMaxWidth())
                    } else {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
                is UpdateStatus.NeedsInstallPermission -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(
                            Icons.Rounded.Security,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Text(
                            text = "Allow \"Install unknown apps\" for BoardSync to open the downloaded APK.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onOpenInstallPermission, modifier = Modifier.weight(1f).height(48.dp)) {
                            Text("Allow Access")
                        }
                        Button(onClick = onRetryInstall, modifier = Modifier.weight(1f).height(48.dp)) {
                            Text("Open APK")
                        }
                    }
                }
                is UpdateStatus.ReadyToInstall -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(
                            Icons.Rounded.InstallMobile,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Text(
                            text = "v${status.info.versionName} downloaded and ready to install.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        Button(onClick = onRetryInstall, modifier = Modifier.height(48.dp)) {
                            Text("Install")
                        }
                    }
                }
                else -> Unit
            }
        }
    }
}

@Composable
fun UpdateAvailableDialog(
    info: AppUpdateInfo,
    currentVersionName: String,
    onDownloadAndInstall: () -> Unit,
    onLater: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onLater,
        icon = { Icon(Icons.Rounded.SystemUpdate, contentDescription = null) },
        title = { Text("New Update Available") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "v$currentVersionName → v${info.versionName} (build ${info.versionCode})",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = info.releaseNotes.ifBlank { "A newer APK build is ready on GitHub Releases." },
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = "The APK will download inside the app and open automatically when finished.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(onClick = onDownloadAndInstall) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Download & Open")
            }
        },
        dismissButton = {
            TextButton(onClick = onLater) { Text("Later") }
        },
    )
}

@Composable
fun AppUpdatesSettingsCard(
    updateState: UpdateUiState,
    onSaveRepo: (String) -> Boolean,
    onSaveToken: (String) -> Unit = {},
    onCheckNow: () -> Unit,
    onDownloadAndInstall: (AppUpdateInfo) -> Unit,
    onOpenInstallPermission: () -> Unit,
    onRetryInstall: () -> Unit,
) {
    var repoInput by remember(updateState.configuredRepo) { mutableStateOf(updateState.configuredRepo) }
    var showTokenField by remember { mutableStateOf(false) }
    var tokenInput by remember { mutableStateOf("") }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text("App Updates (GitHub Latest)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Installed: v${updateState.currentVersionName} (build ${updateState.currentVersionCode})",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            OutlinedTextField(
                value = repoInput,
                onValueChange = { repoInput = it },
                label = { Text("GitHub Repository (owner/repo)") },
                placeholder = { Text("yourname/boardsync") },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { onSaveRepo(repoInput) },
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Text("Save Repo", maxLines = 1, softWrap = false)
                }
                Button(
                    onClick = {
                        if (repoInput.trim() != updateState.configuredRepo && repoInput.isNotBlank()) {
                            if (onSaveRepo(repoInput)) onCheckNow()
                        } else {
                            onCheckNow()
                        }
                    },
                    enabled = updateState.status !is UpdateStatus.Checking && updateState.status !is UpdateStatus.Downloading,
                    modifier = Modifier.weight(1.15f).height(48.dp),
                ) {
                    if (updateState.status is UpdateStatus.Checking) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("Check Now", maxLines = 1, softWrap = false)
                }
            }

            // Optional Private Repo Token section
            TextButton(
                onClick = { showTokenField = !showTokenField },
                modifier = Modifier.height(48.dp),
            ) {
                Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    if (updateState.hasToken) "Private repo token saved (tap to change)"
                    else "Using a Private repo? Add token (optional)",
                    fontSize = 12.sp,
                )
            }
            if (showTokenField) {
                OutlinedTextField(
                    value = tokenInput,
                    onValueChange = { tokenInput = it },
                    label = { Text("GitHub Token (Contents: Read)") },
                    placeholder = { Text("github_pat_...") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (updateState.hasToken) {
                        OutlinedButton(
                            onClick = {
                                tokenInput = ""
                                onSaveToken("")
                                showTokenField = false
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) { Text("Clear Token", maxLines = 1) }
                    }
                    Button(
                        onClick = {
                            onSaveToken(tokenInput)
                            tokenInput = ""
                            showTokenField = false
                        },
                        enabled = tokenInput.isNotBlank(),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) { Text("Save Token", maxLines = 1) }
                }
            }

            when (val status = updateState.status) {
                UpdateStatus.UpToDate -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                        Text("You are on the latest version.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                    }
                }
                is UpdateStatus.Error -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        Text(status.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
                is UpdateStatus.Available,
                is UpdateStatus.Downloading,
                is UpdateStatus.NeedsInstallPermission,
                is UpdateStatus.ReadyToInstall -> {
                    UpdateBannerCard(
                        updateState = updateState.copy(dismissedVersionCode = null),
                        onDownloadAndInstall = onDownloadAndInstall,
                        onOpenInstallPermission = onOpenInstallPermission,
                        onRetryInstall = onRetryInstall,
                        onDismiss = {},
                    )
                }
                else -> Unit
            }

            Text(
                text = "Every push to main builds BoardSync-latest.apk in the 'latest' GitHub Release. New builds auto-prompt here, download inside the app, and open the installer automatically.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
