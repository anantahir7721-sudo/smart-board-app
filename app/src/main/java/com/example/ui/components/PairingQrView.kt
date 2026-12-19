package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.network.WifiSyncRole
import com.example.network.WifiSyncState

/**
 * Crisp deterministic visual pairing matrix badge encoding host IP:Port:PIN without external QR dependencies.
 * Gives the Smart Panel an authentic instant-pairing card look while keeping APK lean.
 */
@Composable
fun PairingMatrixBadge(
    payload: String,
    size: Dp = 144.dp,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        tonalElevation = 2.dp,
        modifier = modifier.size(size),
    ) {
        Canvas(
            modifier = Modifier
                .padding(10.dp)
                .background(Color.White),
        ) {
            val grid = 17
            val cell = this.size.minDimension / grid
            val hashBytes = payload.hashCode()

            fun isFinder(r: Int, c: Int): Boolean {
                val tl = r < 5 && c < 5
                val tr = r < 5 && c >= grid - 5
                val bl = r >= grid - 5 && c < 5
                return tl || tr || bl
            }

            fun drawFinder(row0: Int, col0: Int) {
                drawRect(
                    color = Color(0xFF0D2B4E),
                    topLeft = Offset(col0 * cell, row0 * cell),
                    size = Size(cell * 5, cell * 5),
                )
                drawRect(
                    color = Color.White,
                    topLeft = Offset((col0 + 1) * cell, (row0 + 1) * cell),
                    size = Size(cell * 3, cell * 3),
                )
                drawRect(
                    color = Color(0xFF0B63CE),
                    topLeft = Offset((col0 + 1.6f) * cell, (row0 + 1.6f) * cell),
                    size = Size(cell * 1.8f, cell * 1.8f),
                )
            }

            drawFinder(0, 0)
            drawFinder(0, grid - 5)
            drawFinder(grid - 5, 0)

            var seed = hashBytes.toLong() and 0xFFFFFFFFL
            for (r in 0 until grid) {
                for (c in 0 until grid) {
                    if (isFinder(r, c)) continue
                    seed = (seed * 1664525L + 1013904223L + r * 31L + c * 17L) and 0xFFFFFFFFL
                    val ch = payload.getOrNull((r * grid + c) % payload.length.coerceAtLeast(1))?.code ?: 0
                    val bit = ((seed shr 16) xor ch.toLong()) and 1L
                    if (bit == 1L) {
                        drawRect(
                            color = Color(0xFF0D2B4E),
                            topLeft = Offset(c * cell + 0.5f, r * cell + 0.5f),
                            size = Size(cell - 1f, cell - 1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WifiStatusPill(
    wifiState: WifiSyncState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor = when (wifiState.role) {
        WifiSyncRole.HOSTING_PANEL -> MaterialTheme.colorScheme.tertiaryContainer
        WifiSyncRole.CONNECTED_COMPANION -> MaterialTheme.colorScheme.primaryContainer
        WifiSyncRole.IDLE -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val fgColor = when (wifiState.role) {
        WifiSyncRole.HOSTING_PANEL -> MaterialTheme.colorScheme.onTertiaryContainer
        WifiSyncRole.CONNECTED_COMPANION -> MaterialTheme.colorScheme.onPrimaryContainer
        WifiSyncRole.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val icon = when (wifiState.role) {
        WifiSyncRole.HOSTING_PANEL -> Icons.Rounded.WifiTethering
        WifiSyncRole.CONNECTED_COMPANION -> Icons.Rounded.Wifi
        WifiSyncRole.IDLE -> Icons.Rounded.WifiOff
    }
    val label = when (wifiState.role) {
        WifiSyncRole.HOSTING_PANEL -> {
            if (wifiState.connectedPeers.isEmpty()) "PIN ${wifiState.pairingPin}"
            else "${wifiState.connectedPeers.size} Live"
        }
        WifiSyncRole.CONNECTED_COMPANION -> "${wifiState.latencyMs.coerceAtLeast(1)}ms"
        WifiSyncRole.IDLE -> "Wi-Fi"
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .clip(CircleShape)
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Icon(icon, contentDescription = "Wi-Fi Sync Status", tint = fgColor, modifier = Modifier.size(18.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = fgColor,
        )
    }
}
