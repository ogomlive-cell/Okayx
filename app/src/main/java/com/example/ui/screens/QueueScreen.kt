package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PostEntity
import com.example.data.SyncStatus
import com.example.data.TransferLogEntity
import com.example.mesh.NetworkUtils
import com.example.ui.OxyzUiState
import com.example.ui.components.SonicCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.DeepSlateSurface
import com.example.ui.theme.GlassHighlight
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HyperCyan
import com.example.ui.theme.IonAmber
import com.example.ui.theme.OnBrightAccent
import com.example.ui.theme.PlasmaCoral
import com.example.ui.theme.PulseMint
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UltravioletRelay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun QueueScreen(
    state: OxyzUiState,
    onSpeedLimitChanged: (Int) -> Unit,
    onWifiOnlyChanged: (Boolean) -> Unit,
    onAutoSyncChanged: (Boolean) -> Unit,
    onSyncNow: () -> Unit,
    onClearTempCache: () -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val presets = listOf(32, 64, 128, 256, 512, 1024, 0)
    val pendingPosts = state.posts.filter {
        it.syncStatus != SyncStatus.MESH_SHARED.name && it.syncStatus != SyncStatus.RELAY_SYNCED.name
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("queue_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Bandwidth Throttler Card
        item(key = "throttle_card") {
            SonicCard(borderColor = HyperCyan.copy(alpha = 0.5f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Default.Speed, contentDescription = null, tint = HyperCyan)
                        Text("Bandwidth Limiter", style = MaterialTheme.typography.headlineMedium)
                    }
                    StatusPill(
                        text = if (state.config.speedLimitKbps == 0) "UNLIMITED" else "${state.config.speedLimitKbps} KB/s",
                        accent = if (state.isQueueSyncing) PulseMint else HyperCyan,
                        leadingDot = state.isQueueSyncing,
                    )
                }

                Spacer(Modifier.height(6.dp))
                Text(
                    "Auto-upload offline posts & videos using a token-bucket rate limiter so your mobile data stays safe.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    presets.forEach { kbps ->
                        val selected = state.config.speedLimitKbps == kbps
                        FilterChip(
                            selected = selected,
                            onClick = { onSpeedLimitChanged(kbps) },
                            label = {
                                Text(
                                    if (kbps == 0) "∞" else if (kbps == 1024) "1 MB/s" else "$kbps KB/s",
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = HyperCyan.copy(alpha = 0.2f),
                                selectedLabelColor = HyperCyan,
                                containerColor = DeepSlateSurface,
                                labelColor = TextSecondary,
                            ),
                            modifier = Modifier.testTag("speed_chip_$kbps"),
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                val sliderVal = if (state.config.speedLimitKbps == 0) 2048f else state.config.speedLimitKbps.toFloat().coerceIn(16f, 2048f)
                Slider(
                    value = sliderVal,
                    onValueChange = { raw ->
                        val rounded = (raw / 16f).roundToInt() * 16
                        onSpeedLimitChanged(if (rounded >= 2048) 0 else rounded.coerceAtLeast(16))
                    },
                    valueRange = 16f..2048f,
                    colors = SliderDefaults.colors(
                        thumbColor = HyperCyan,
                        activeTrackColor = HyperCyan,
                        inactiveTrackColor = GlassHighlight,
                    ),
                    modifier = Modifier.testTag("speed_slider"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Live throughput", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text(
                        if (state.isQueueSyncing) "%.1f KB/s active".format(state.activeThroughputKbps) else "Idle • Ready",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (state.isQueueSyncing) PulseMint else TextSecondary,
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-Sync When Online", style = MaterialTheme.typography.titleMedium)
                        Text("Automatically drain encrypted outbox", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                    Switch(
                        checked = state.config.autoSyncEnabled,
                        onCheckedChange = onAutoSyncChanged,
                        colors = SwitchDefaults.colors(checkedThumbColor = OnBrightAccent, checkedTrackColor = PulseMint),
                        modifier = Modifier.testTag("auto_sync_switch"),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Wi-Fi / Hotspot Only", style = MaterialTheme.typography.titleMedium)
                        Text("Pause internet relay sync on cellular data", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                    Switch(
                        checked = state.config.wifiOnlySync,
                        onCheckedChange = onWifiOnlyChanged,
                        modifier = Modifier.testTag("wifi_only_switch"),
                    )
                }

                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onSyncNow,
                    enabled = !state.isQueueSyncing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sync_now_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PulseMint, contentColor = OnBrightAccent),
                ) {
                    Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (state.isQueueSyncing) "Syncing Queue..." else "Run Throttled Sync Now")
                }
            }
        }

        // Local Cache Storage Card
        item(key = "storage_card") {
            SonicCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Default.Storage, contentDescription = null, tint = UltravioletRelay)
                        Column {
                            Text("Local Mesh Vault", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "${NetworkUtils.formatBytes(state.cacheBytes)} cached • ${state.posts.size} encrypted items",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onClearTempCache,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.testTag("clear_temp_cache_button"),
                    ) {
                        Icon(Icons.Default.CleaningServices, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Trim", color = TextSecondary)
                    }
                }
            }
        }

        // Outbox Queue
        item(key = "outbox_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Outbox Queue (${pendingPosts.size})", style = MaterialTheme.typography.titleLarge)
                if (state.config.relayUrl.isBlank()) {
                    StatusPill(text = "LAN-ONLY", accent = IonAmber)
                } else {
                    StatusPill(text = "RELAY ON", accent = UltravioletRelay)
                }
            }
        }

        if (pendingPosts.isEmpty()) {
            item(key = "outbox_empty") {
                SonicCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Default.Bolt, contentDescription = null, tint = PulseMint)
                        Text(
                            "All encrypted posts are processed & distributed to your local node cache.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                }
            }
        } else {
            items(pendingPosts, key = { it.cid }) { post ->
                OutboxItemCard(post = post)
            }
        }

        // Live Telemetry Stream
        item(key = "logs_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Live Node Telemetry", style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onClearLogs, modifier = Modifier.testTag("clear_logs_button")) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = "Clear logs", tint = TextMuted)
                }
            }
        }

        items(state.logs.take(25), key = { it.id }) { log ->
            TelemetryLogRow(log = log)
        }
    }
}

@Composable
private fun OutboxItemCard(post: PostEntity) {
    val progress = (post.bytesTransferred.toFloat() / post.sizeBytes.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
    val accent = when (post.syncStatus) {
        SyncStatus.SYNCING.name -> HyperCyan
        SyncStatus.FAILED.name -> PlasmaCoral
        else -> IonAmber
    }
    SonicCard(borderColor = accent.copy(alpha = 0.45f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = post.caption.ifBlank { "${post.mediaKind} payload" },
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            StatusPill(text = post.syncStatus, accent = accent)
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { progress },
            color = accent,
            trackColor = GlassHighlight,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(99.dp)),
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                "${NetworkUtils.formatBytes(post.bytesTransferred)} / ${NetworkUtils.formatBytes(post.sizeBytes)}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
            Text(
                post.lastError ?: "%.1f KB/s".format(post.measuredSpeedKbps),
                style = MaterialTheme.typography.labelSmall,
                color = if (post.lastError != null) PlasmaCoral else PulseMint,
            )
        }
    }
}

@Composable
private fun TelemetryLogRow(log: TransferLogEntity) {
    val catColor = when (log.category) {
        "CRYPTO" -> PulseMint
        "MESH" -> HyperCyan
        "SYNC" -> IonAmber
        "RELAY" -> UltravioletRelay
        "SERVER" -> HyperCyan
        else -> TextSecondary
    }
    val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(log.timestamp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(DeepSlateSurface)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(time, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Text(
            log.category,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = catColor,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(log.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            if (log.detail.isNotBlank()) {
                Text(log.detail, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }
        }
    }
}
