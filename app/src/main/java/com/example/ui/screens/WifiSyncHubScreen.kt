package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.PhonelinkSetup
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.network.WifiSyncRole
import com.example.network.WifiSyncState
import com.example.ui.components.PairingMatrixBadge
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.StickyNoteColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WifiSyncHubScreen(
    wifiState: WifiSyncState,
    activeBoardTitle: String,
    activePageIndex: Int,
    totalPages: Int,
    spotlightEnabled: Boolean,
    onBack: () -> Unit,
    onOpenBoardCanvas: () -> Unit,
    onStartHost: (String) -> Unit,
    onRefreshDiscovery: () -> Unit,
    onConnectToHost: (String, Int, String) -> Unit,
    onDisconnect: () -> Unit,
    onSendLaser: (Float, Float) -> Unit,
    onPrevPage: () -> Unit,
    onNextPage: () -> Unit,
    onToggleSpotlight: () -> Unit,
    onClearPage: () -> Unit,
    onPushStickyNote: (String, Long) -> Unit,
    onPushPhotoUri: (android.net.Uri) -> Unit,
) {
    BackHandler { onBack() }

    var manualIp by remember { mutableStateOf("") }
    var manualPort by remember { mutableStateOf("47890") }
    var manualPin by remember { mutableStateOf("") }
    var quickNoteText by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri -> if (uri != null) onPushPhotoUri(uri) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("Wi-Fi Board Ecosystem") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (wifiState.role == WifiSyncRole.IDLE) {
                        IconButton(onClick = onRefreshDiscovery) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Scan Wi-Fi")
                        }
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
                .widthIn(max = 820.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Live Status Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = when (wifiState.role) {
                    WifiSyncRole.HOSTING_PANEL -> MaterialTheme.colorScheme.tertiaryContainer
                    WifiSyncRole.CONNECTED_COMPANION -> MaterialTheme.colorScheme.primaryContainer
                    WifiSyncRole.IDLE -> MaterialTheme.colorScheme.surfaceContainerLow
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        when (wifiState.role) {
                            WifiSyncRole.HOSTING_PANEL -> Icons.Rounded.WifiTethering
                            WifiSyncRole.CONNECTED_COMPANION -> Icons.Rounded.Wifi
                            WifiSyncRole.IDLE -> Icons.Rounded.PhonelinkSetup
                        },
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (wifiState.role) {
                                WifiSyncRole.HOSTING_PANEL -> "Hosting Smart Panel"
                                WifiSyncRole.CONNECTED_COMPANION -> "Connected to ${wifiState.hostBoardTitle}"
                                WifiSyncRole.IDLE -> "Local Wi-Fi Ready"
                            },
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = wifiState.statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            text = "This device IP: ${wifiState.localIp}  •  Synced: ${wifiState.bytesTransferred / 1024} KB",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                        )
                    }
                    if (wifiState.role != WifiSyncRole.IDLE) {
                        OutlinedButton(onClick = onDisconnect) {
                            Icon(Icons.Rounded.LinkOff, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Stop")
                        }
                    }
                }
            }

            wifiState.errorMessage?.let { err ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }

            when (wifiState.role) {
                WifiSyncRole.HOSTING_PANEL -> {
                    // Show pairing QR badge + IP + PIN + Connected peers
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text("Pair Your Android Phone", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Open BoardSync on a smartphone on the same Wi-Fi network and select this board or enter the details below.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            PairingMatrixBadge(
                                payload = "BOARDSYNC|${wifiState.localIp}|${wifiState.port}|${wifiState.pairingPin}",
                                size = 154.dp,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                InfoBadge("IP", wifiState.localIp)
                                InfoBadge("PORT", wifiState.port.toString())
                                InfoBadge("PIN", wifiState.pairingPin, highlight = true)
                            }
                            if (wifiState.connectedPeers.isNotEmpty()) {
                                Text("Connected Devices", style = MaterialTheme.typography.titleSmall)
                                wifiState.connectedPeers.forEach { peer ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(0xFF16A34A)))
                                            Spacer(Modifier.width(10.dp))
                                            Text("${peer.name} (${peer.ip})", style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                            }
                            Button(onClick = onOpenBoardCanvas, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                                Icon(Icons.Rounded.Draw, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Return to Live Board")
                            }
                        }
                    }
                }

                WifiSyncRole.CONNECTED_COMPANION -> {
                    // Phone Remote Controller + Quick Push!
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Wireless Laser Trackpad", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                Text(
                                    "${wifiState.latencyMs.coerceAtLeast(1)} ms",
                                    fontFamily = JetBrainsMonoFamily,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            // Touchpad sends live normalized laser pointer coords over TCP!
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFF0F172A))
                                    .border(1.5.dp, Color(0xFF0B63CE), RoundedCornerShape(16.dp))
                                    .pointerInput(Unit) {
                                        detectDragGestures { change, _ ->
                                            change.consume()
                                            val nx = (change.position.x / size.width).coerceIn(0f, 1f) * 1080f
                                            val ny = (change.position.y / size.height).coerceIn(0f, 1f) * 720f
                                            onSendLaser(nx, ny)
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    for (i in 1..3) {
                                        drawLine(Color.White.copy(alpha = 0.08f), Offset(size.width * i / 4f, 0f), Offset(size.width * i / 4f, size.height), 1f)
                                        drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, size.height * i / 4f), Offset(size.width, size.height * i / 4f), 1f)
                                    }
                                }
                                Text(
                                    "Slide finger to move Laser Pointer on Smart Board",
                                    color = Color.White.copy(alpha = 0.7f),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }

                            // Slide Remote Buttons
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = onPrevPage, modifier = Modifier.weight(1f).height(48.dp)) {
                                    Icon(Icons.AutoMirrored.Rounded.NavigateBefore, contentDescription = null)
                                    Text("Prev")
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                        Text("${activePageIndex + 1}/$totalPages", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold)
                                    }
                                }
                                OutlinedButton(onClick = onNextPage, modifier = Modifier.weight(1f).height(48.dp)) {
                                    Text("Next")
                                    Icon(Icons.AutoMirrored.Rounded.NavigateNext, contentDescription = null)
                                }
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = onToggleSpotlight, modifier = Modifier.weight(1f).height(48.dp)) {
                                    Icon(Icons.Rounded.Highlight, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (spotlightEnabled) "Spot On" else "Spotlight")
                                }
                                OutlinedButton(
                                    onClick = onClearPage,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Clear")
                                }
                            }

                            Button(onClick = onOpenBoardCanvas, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                                Icon(Icons.Rounded.Draw, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Open Synced Mini-Canvas")
                            }
                        }
                    }

                    // Quick Push from Phone to Smart Board
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Push to Big Board", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(
                                value = quickNoteText,
                                onValueChange = { quickNoteText = it },
                                label = { Text("Send sticky note to panel") },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        if (quickNoteText.isNotBlank()) {
                                            onPushStickyNote(quickNoteText, StickyNoteColors.random())
                                            quickNoteText = ""
                                        }
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Icon(Icons.Rounded.NoteAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Send Note")
                                }
                                OutlinedButton(
                                    onClick = {
                                        photoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Send Photo")
                                }
                            }
                        }
                    }
                }

                WifiSyncRole.IDLE -> {
                    // Option 1: Host as Smart Panel
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Rounded.Tv, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(28.dp))
                                Column {
                                    Text("Start as Smart Panel (Host)", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Share \"$activeBoardTitle\" over Wi-Fi with phones in the room.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Button(
                                onClick = { onStartHost(activeBoardTitle) },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) {
                                Icon(Icons.Rounded.WifiTethering, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Host Wi-Fi Session")
                            }
                        }
                    }

                    // Option 2: Auto-Discovered Panels on Wi-Fi
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Nearby Boards on Wi-Fi", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            }
                            if (wifiState.discoveredBoards.isEmpty()) {
                                Text(
                                    "Listening for panels on ${wifiState.localIp} subnet. Start Host Mode on your Smart Board, or enter IP & PIN below.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                wifiState.discoveredBoards.forEach { b ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                manualIp = b.hostIp
                                                manualPort = b.port.toString()
                                            },
                                    ) {
                                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.Tv, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(b.name, style = MaterialTheme.typography.titleSmall)
                                                Text("${b.hostIp}:${b.port}", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp)
                                            }
                                            Text("Tap to fill", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Option 3: Manual Connect (works across VLANs/Hotspots!)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Join Panel with IP & PIN", style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = manualIp,
                                    onValueChange = { manualIp = it },
                                    label = { Text("Panel IP") },
                                    placeholder = { Text("192.168.1.24") },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    modifier = Modifier.weight(1.7f),
                                )
                                OutlinedTextField(
                                    value = manualPort,
                                    onValueChange = { manualPort = it },
                                    label = { Text("Port") },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            OutlinedTextField(
                                value = manualPin,
                                onValueChange = { if (it.length <= 4) manualPin = it.filter(Char::isDigit) },
                                label = { Text("4-Digit Pairing PIN") },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Button(
                                onClick = {
                                    onConnectToHost(manualIp, manualPort.toIntOrNull() ?: 47890, manualPin)
                                },
                                enabled = !wifiState.isConnecting && manualIp.isNotBlank() && manualPin.length == 4,
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) {
                                if (wifiState.isConnecting) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                } else {
                                    Icon(Icons.Rounded.Wifi, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(if (wifiState.isConnecting) "Connecting..." else "Pair Smartphone")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoBadge(label: String, value: String, highlight: Boolean = false) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (highlight) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                value,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
