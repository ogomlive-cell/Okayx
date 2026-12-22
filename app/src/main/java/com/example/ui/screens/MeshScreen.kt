package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PeerEntity
import com.example.ui.OxyzUiState
import com.example.ui.components.SonicCard
import com.example.ui.components.SonicRadarCanvas
import com.example.ui.components.StatusPill
import com.example.ui.theme.DeepSlateSurface
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HyperCyan
import com.example.ui.theme.IonAmber
import com.example.ui.theme.OnBrightAccent
import com.example.ui.theme.PlasmaCoral
import com.example.ui.theme.PulseMint
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

@Composable
fun MeshScreen(
    state: OxyzUiState,
    onToggleServer: (Boolean) -> Unit,
    onScanPeers: () -> Unit,
    onAddPeer: (String) -> Unit,
    onPullPeer: (PeerEntity) -> Unit,
    onRemovePeer: (PeerEntity) -> Unit,
    onCopyUrl: (String) -> Unit,
    onToggleLanPreview: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    var showAddDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("mesh_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Radar Card
        item(key = "radar_card") {
            SonicCard(borderColor = if (state.serverStatus.running) HyperCyan.copy(alpha = 0.55f) else HairlineBorder) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Hotspot P2P Radar", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "mDNS _oxyz._tcp • ${state.onlinePeerCount} online / ${state.peers.size} known",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                        )
                    }
                    StatusPill(
                        text = if (state.isScanning) "SCANNING" else if (state.serverStatus.running) "LIVE" else "OFF",
                        accent = if (state.serverStatus.running) PulseMint else IonAmber,
                        leadingDot = state.serverStatus.running,
                    )
                }

                Spacer(Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    SonicRadarCanvas(
                        peers = state.peers,
                        isScanning = state.isScanning,
                        serverOnline = state.serverStatus.running,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onScanPeers,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("scan_peers_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = HyperCyan, contentColor = OnBrightAccent),
                    ) {
                        Icon(Icons.Default.Radar, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Scan LAN")
                    }
                    OutlinedButton(
                        onClick = { showAddDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("add_peer_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, HyperCyan.copy(alpha = 0.55f)),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = HyperCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add IP", color = HyperCyan)
                    }
                }
            }
        }

        // Embedded Hotspot HTTP Server Control Card
        item(key = "server_card") {
            SonicCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.WifiTethering, contentDescription = null, tint = PulseMint, modifier = Modifier.size(24.dp))
                        Column {
                            Text("Embedded Hotspot Server", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Friends on your hotspot open this URL in any browser",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                        }
                    }
                    Switch(
                        checked = state.serverStatus.running,
                        onCheckedChange = onToggleServer,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = OnBrightAccent,
                            checkedTrackColor = PulseMint,
                        ),
                        modifier = Modifier.testTag("lan_server_switch"),
                    )
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(DeepSlateSurface)
                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.hotspotUrl,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = HyperCyan,
                        )
                        Text(
                            text = "Served ${state.serverStatus.servedRequests} P2P requests",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                        )
                    }
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(state.hotspotUrl))
                            onCopyUrl(state.hotspotUrl)
                        },
                        modifier = Modifier.testTag("copy_server_url_button"),
                    ) {
                        Icon(
                            Icons.Default.ContentCopy,
                            contentDescription = stringResource(R.string.cd_copy_url),
                            tint = HyperCyan,
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Browser Readable Preview", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Allow hotspot web visitors to read captions without pairing key",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                    Switch(
                        checked = state.config.lanPublicPreview,
                        onCheckedChange = onToggleLanPreview,
                        modifier = Modifier.testTag("lan_preview_switch"),
                    )
                }

                if (state.connectivity.localInterfaces.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text("Active Interfaces", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                    Spacer(Modifier.height(4.dp))
                    state.connectivity.localInterfaces.forEach { (iface, ip) ->
                        Text(
                            text = "$iface  →  http://$ip:${state.serverStatus.port}",
                            style = MaterialTheme.typography.labelSmall,
                            color = PulseMint,
                        )
                    }
                }
            }
        }

        // Known Peers Header
        item(key = "peers_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Connected & Discovered Peers", style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onScanPeers) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.cd_refresh_peers),
                        tint = HyperCyan,
                    )
                }
            }
        }

        if (state.peers.isEmpty()) {
            item(key = "no_peers") {
                SonicCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Default.Router, contentDescription = null, tint = TextMuted, modifier = Modifier.size(34.dp))
                        Text("No peers found yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Open oxyz on another phone on the same Wi-Fi/hotspot, or tap Add IP (e.g. 192.168.43.1:8787).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                }
            }
        } else {
            items(state.peers, key = { it.peerId }) { peer ->
                PeerCard(
                    peer = peer,
                    onPull = { onPullPeer(peer) },
                    onRemove = { onRemovePeer(peer) },
                )
            }
        }
    }

    if (showAddDialog) {
        var ipInput by remember { mutableStateOf("192.168.43.1:8787") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = ElevatedCard,
            title = { Text("Add Hotspot / LAN Peer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Enter the IP:Port shown on your friend's oxyz Mesh tab.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                    OutlinedTextField(
                        value = ipInput,
                        onValueChange = { ipInput = it },
                        singleLine = true,
                        label = { Text("Peer Address") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_peer_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddPeer(ipInput)
                        showAddDialog = false
                    },
                    modifier = Modifier.testTag("confirm_add_peer_button"),
                ) {
                    Text("Connect")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun PeerCard(
    peer: PeerEntity,
    onPull: () -> Unit,
    onRemove: () -> Unit,
) {
    SonicCard(borderColor = if (peer.online) PulseMint.copy(alpha = 0.5f) else HairlineBorder) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(peer.displayName, style = MaterialTheme.typography.titleMedium)
                    StatusPill(
                        text = if (peer.online) {
                            if (peer.latencyMs >= 0) "${peer.latencyMs}ms" else "ONLINE"
                        } else "OFFLINE",
                        accent = if (peer.online) PulseMint else IonAmber,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    "${peer.host}:${peer.port} • ${peer.source} • ${peer.sharedPostsCount} posts",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
            }
            Row {
                IconButton(onClick = onPull, modifier = Modifier.testTag("pull_peer_${peer.host}")) {
                    Icon(Icons.Default.Sync, contentDescription = "Pull feed from peer", tint = HyperCyan)
                }
                IconButton(onClick = onRemove, modifier = Modifier.testTag("remove_peer_${peer.host}")) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Remove peer", tint = PlasmaCoral.copy(alpha = 0.85f))
                }
            }
        }
    }
}
