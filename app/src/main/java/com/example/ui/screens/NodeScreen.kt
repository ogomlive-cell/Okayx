package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.SonicSoundEngine
import com.example.crypto.CryptoEngine
import com.example.ui.OxyzUiState
import com.example.ui.components.CyberAvatar
import com.example.ui.components.ScanlineGlowCard
import com.example.ui.components.SonicCard
import com.example.ui.components.StatusPill
import com.example.ui.components.parseHexColor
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
import com.example.ui.theme.UltravioletRelay
import com.example.ui.theme.VoidObsidian

@Composable
fun NodeScreen(
    state: OxyzUiState,
    onEditProfile: () -> Unit,
    onReplayIntro: () -> Unit,
    onToggleSoundFx: (Boolean) -> Unit,
    onToggleReduceAnimations: (Boolean) -> Unit,
    onSaveRelayUrl: (String) -> Unit,
    onTestRelay: (String) -> Unit,
    onRotateKey: () -> Unit,
    onImportKey: (String) -> Unit,
    onExportSnapshot: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val glowColor = parseHexColor(state.config.glowColorHex)

    var relayInput by remember(state.config.relayUrl) { mutableStateOf(state.config.relayUrl) }
    var showImportKeyDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("node_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Upgraded Holographic Profile Hero Banner
        item(key = "identity_banner") {
            ScanlineGlowCard(
                accentColor = glowColor,
                reduceAnimations = state.config.reduceAnimations,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ElevatedCard),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_crypto_banner),
                        contentDescription = stringResource(R.string.cd_crypto_banner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(126.dp),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(126.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(VoidObsidian.copy(alpha = 0.90f), VoidObsidian.copy(alpha = 0.42f))
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(126.dp)
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        CyberAvatar(
                            preset = state.config.avatarPreset,
                            localPhotoPath = state.config.avatarLocalPath,
                            glowColorHex = state.config.glowColorHex,
                            size = 76.dp,
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                state.config.displayName,
                                style = MaterialTheme.typography.headlineMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                state.config.fullFederatedHandle,
                                style = MaterialTheme.typography.labelMedium,
                                color = glowColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                state.config.bio,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            SonicSoundEngine.playTabWhoosh()
                            onEditProfile()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("customize_profile_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = glowColor, contentColor = OnBrightAccent),
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Customize ID")
                    }
                    OutlinedButton(
                        onClick = {
                            SonicSoundEngine.playTabWhoosh()
                            onReplayIntro()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("replay_intro_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, glowColor.copy(alpha = 0.55f)),
                    ) {
                        Icon(Icons.Default.PlayCircleOutline, contentDescription = null, tint = glowColor, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Replay Intro", color = glowColor)
                    }
                }
            }
        }

        // Experience & Accessibility Card (Sound FX + Reduce Animations)
        item(key = "experience_card") {
            SonicCard {
                Text("Motion & Audio FX", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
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
                        Icon(Icons.Default.VolumeUp, contentDescription = null, tint = HyperCyan)
                        Column {
                            Text("Procedural Sci-Fi Sound FX", style = MaterialTheme.typography.titleMedium)
                            Text("Synthesized ticks, chimes & boot swell", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                    Switch(
                        checked = state.config.soundFxEnabled,
                        onCheckedChange = onToggleSoundFx,
                        colors = SwitchDefaults.colors(checkedThumbColor = OnBrightAccent, checkedTrackColor = HyperCyan),
                        modifier = Modifier.testTag("settings_sound_fx_switch"),
                    )
                }
                Spacer(Modifier.height(10.dp))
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
                        Icon(Icons.Default.Animation, contentDescription = null, tint = PulseMint)
                        Column {
                            Text("Reduce Animations", style = MaterialTheme.typography.titleMedium)
                            Text("Disable particle drift, bursts & scanlines", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                    Switch(
                        checked = state.config.reduceAnimations,
                        onCheckedChange = onToggleReduceAnimations,
                        colors = SwitchDefaults.colors(checkedThumbColor = OnBrightAccent, checkedTrackColor = PulseMint),
                        modifier = Modifier.testTag("reduce_animations_switch"),
                    )
                }
            }
        }

        // E2EE Shared Mesh Channel Key Card
        item(key = "e2ee_key_card") {
            SonicCard(borderColor = PulseMint.copy(alpha = 0.5f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = PulseMint)
                        Text("AES-256-GCM Key", style = MaterialTheme.typography.titleLarge)
                    }
                    StatusPill(
                        text = CryptoEngine.keyFingerprint(state.config.channelKeyBase64),
                        accent = PulseMint,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Share this offline channel key with hotspot friends so only trusted devices can decrypt your posts & videos.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(DeepSlateSurface)
                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = state.config.channelKeyBase64.take(28) + "…",
                        style = MaterialTheme.typography.labelMedium,
                        color = PulseMint,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    IconButton(
                        onClick = {
                            SonicSoundEngine.playDigitalClick()
                            clipboard.setText(AnnotatedString(state.config.channelKeyBase64))
                            onNotify("E2EE channel key copied")
                        },
                        modifier = Modifier.testTag("copy_channel_key_button"),
                    ) {
                        Icon(
                            Icons.Default.ContentCopy,
                            contentDescription = stringResource(R.string.cd_copy_key),
                            tint = PulseMint,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            SonicSoundEngine.playDigitalClick()
                            showImportKeyDialog = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("import_key_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, PulseMint.copy(alpha = 0.55f)),
                    ) {
                        Icon(Icons.Default.Key, contentDescription = null, tint = PulseMint, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pair Key", color = PulseMint)
                    }
                    OutlinedButton(
                        onClick = {
                            SonicSoundEngine.playPowerUpChord()
                            onRotateKey()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("rotate_key_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, IonAmber.copy(alpha = 0.55f)),
                    ) {
                        Icon(Icons.Default.Autorenew, contentDescription = null, tint = IonAmber, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Rotate", color = IonAmber)
                    }
                }
            }
        }

        // Long-Distance Self-Hosted Relay Card
        item(key = "relay_card") {
            SonicCard(borderColor = UltravioletRelay.copy(alpha = 0.55f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Public, contentDescription = null, tint = UltravioletRelay)
                    Text("Long-Distance Self-Hosted Relay", style = MaterialTheme.typography.titleLarge)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Connect your own free home PC, Raspberry Pi, or tunnel URL (no paid cloud servers needed) to sync encrypted posts across the internet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = relayInput,
                    onValueChange = { relayInput = it },
                    placeholder = { Text("https://my-node.example.com", color = TextMuted) },
                    label = { Text("Relay Endpoint URL") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("relay_url_input"),
                )
                if (state.relayTestResult != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = state.relayTestResult,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (state.relayTestResult.startsWith("Connected")) PulseMint else PlasmaCoral,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            SonicSoundEngine.playCrystallinePop()
                            onSaveRelayUrl(relayInput)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("save_relay_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = UltravioletRelay),
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save")
                    }
                    OutlinedButton(
                        onClick = {
                            SonicSoundEngine.playDigitalClick()
                            onTestRelay(relayInput)
                        },
                        enabled = !state.relayTesting,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("test_relay_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, UltravioletRelay.copy(alpha = 0.6f)),
                    ) {
                        if (state.relayTesting) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = UltravioletRelay)
                        } else {
                            Icon(
                                Icons.Default.NetworkCheck,
                                contentDescription = stringResource(R.string.cd_relay_test),
                                tint = UltravioletRelay,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text("Ping", color = UltravioletRelay)
                    }
                }
            }
        }

        // Export Decentralized Snapshot
        item(key = "export_card") {
            SonicCard {
                Text("Open-Protocol Snapshot Export", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Export your signed encrypted feed envelopes as portable JSON so you always own your social graph.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        SonicSoundEngine.playCrystallinePop()
                        onExportSnapshot()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("export_snapshot_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, HairlineBorder),
                ) {
                    Icon(Icons.Default.FileDownload, contentDescription = null, tint = HyperCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Export Feed JSON", color = HyperCyan)
                }
            }
        }
    }

    if (showImportKeyDialog) {
        var keyDraft by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportKeyDialog = false },
            containerColor = ElevatedCard,
            title = { Text("Pair Channel Key") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Paste the 256-bit Base64 channel key copied from another oxyz device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                    OutlinedTextField(
                        value = keyDraft,
                        onValueChange = { keyDraft = it },
                        label = { Text("Base64 Key") },
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("import_key_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        SonicSoundEngine.playPowerUpChord()
                        onImportKey(keyDraft)
                        showImportKeyDialog = false
                    },
                    modifier = Modifier.testTag("confirm_import_key_button"),
                ) {
                    Text("Pair")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportKeyDialog = false }) { Text("Cancel") }
            },
        )
    }
}
