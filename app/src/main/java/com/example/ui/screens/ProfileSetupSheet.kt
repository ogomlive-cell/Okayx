package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.SonicSoundEngine
import com.example.data.NodeConfig
import com.example.ui.components.AmbientMeshParticlesBackground
import com.example.ui.components.CyberAvatar
import com.example.ui.components.CyberAvatarPresets
import com.example.ui.components.GlowColorSwatches
import com.example.ui.components.ScanlineGlowCard
import com.example.ui.components.StatusPill
import com.example.ui.components.parseHexColor
import com.example.ui.theme.DeepSlateSurface
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.GlassHighlight
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HyperCyan
import com.example.ui.theme.OnBrightAccent
import com.example.ui.theme.PlasmaCoral
import com.example.ui.theme.PulseMint
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidObsidian
import kotlinx.coroutines.delay
import java.io.File
import java.io.FileOutputStream

private enum class UsernameStatus { IDLE, CHECKING, AVAILABLE, INVALID }

@Composable
fun ProfileSetupScreen(
    config: NodeConfig,
    isFirstTimeFlow: Boolean,
    onDismiss: () -> Unit,
    onSaveProfile: (
        displayName: String,
        username: String,
        instanceTag: String,
        bio: String,
        avatarPreset: String,
        avatarLocalPath: String,
        glowColorHex: String,
    ) -> Unit,
) {
    val context = LocalContext.current

    var displayName by remember { mutableStateOf(config.displayName) }
    var username by remember { mutableStateOf(config.username) }
    var instanceTag by remember { mutableStateOf(config.instanceTag) }
    var bio by remember { mutableStateOf(config.bio) }
    var avatarPreset by remember { mutableStateOf(config.avatarPreset) }
    var avatarLocalPath by remember { mutableStateOf(config.avatarLocalPath) }
    var glowHex by remember { mutableStateOf(config.glowColorHex) }
    var usernameStatus by remember { mutableStateOf(UsernameStatus.AVAILABLE) }

    val animatedGlow by animateColorAsState(
        targetValue = parseHexColor(glowHex),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "glowAnim",
    )
    val previewScale by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "cardScale",
    )

    // Instant simulated local-mesh username availability validation
    LaunchedEffect(username) {
        val cleaned = username.trim().removePrefix("@")
        if (cleaned.length < 2 || !cleaned.matches(Regex("[a-zA-Z0-9._-]+"))) {
            usernameStatus = UsernameStatus.INVALID
            return@LaunchedEffect
        }
        usernameStatus = UsernameStatus.CHECKING
        delay(260)
        usernameStatus = UsernameStatus.AVAILABLE
    }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val dir = File(context.filesDir, "avatars").apply { mkdirs() }
                val dest = File(dir, "node_avatar.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { output -> input.copyTo(output) }
                }
                avatarLocalPath = dest.absolutePath
                avatarPreset = "CUSTOM_IMAGE"
                SonicSoundEngine.playCrystallinePop()
            }
        }
    }

    val federatedPreview = "@${username.trim().removePrefix("@").ifBlank { "node" }}@${instanceTag.trim().removePrefix("@").ifBlank { "my-node.local" }}"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF0A1424), VoidObsidian, VoidObsidian))
            ),
    ) {
        AmbientMeshParticlesBackground(
            accentColor = animatedGlow,
            reduceAnimations = config.reduceAnimations,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isFirstTimeFlow) "Initialize Identity" else "Customize Profile",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Sovereign self-hosted profile stored locally",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                    )
                }
                if (!isFirstTimeFlow) {
                    IconButton(
                        onClick = {
                            SonicSoundEngine.playDigitalClick()
                            onDismiss()
                        },
                        modifier = Modifier
                            .background(ElevatedCard, CircleShape)
                            .testTag("close_profile_setup_button"),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close profile setup", tint = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }

            // Live Holographic Preview Card
            ScanlineGlowCard(
                accentColor = animatedGlow,
                reduceAnimations = config.reduceAnimations,
                modifier = Modifier.scale(previewScale),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatusPill(text = "LIVE HOLOGRAPHIC ID", accent = animatedGlow, leadingDot = true)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Default.Fingerprint, contentDescription = null, tint = PulseMint, modifier = Modifier.size(14.dp))
                        Text(config.fingerprint.take(8).ifBlank { "ECDSA" }, style = MaterialTheme.typography.labelSmall, color = PulseMint)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    CyberAvatar(
                        preset = avatarPreset,
                        localPhotoPath = avatarLocalPath,
                        glowColorHex = glowHex,
                        size = 74.dp,
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = displayName.ifBlank { "Pulse Node" },
                            style = MaterialTheme.typography.headlineMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = federatedPreview,
                            style = MaterialTheme.typography.labelMedium,
                            color = animatedGlow,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = bio.ifBlank { "Running a sovereign zero-server mesh node." },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Avatar Preset Picker + Photo Upload
            Text("Avatar & Cyber Emblem", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = GlassHighlight,
                    border = BorderStroke(1.5.dp, if (avatarPreset == "CUSTOM_IMAGE") animatedGlow else HairlineBorder),
                    modifier = Modifier
                        .size(56.dp)
                        .clickable {
                            SonicSoundEngine.playDigitalClick()
                            avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        .testTag("upload_avatar_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.AddAPhoto, contentDescription = "Upload custom avatar", tint = animatedGlow)
                    }
                }

                CyberAvatarPresets.forEach { (key, label) ->
                    val selected = avatarPreset == key
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable {
                                SonicSoundEngine.playDigitalClick()
                                avatarPreset = key
                            }
                            .testTag("avatar_preset_$key"),
                    ) {
                        CyberAvatar(
                            preset = key,
                            glowColorHex = if (selected) glowHex else "#3A4E6E",
                            size = 54.dp,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) animatedGlow else TextMuted,
                        )
                    }
                }
            }

            // Glow Border Color Swatches
            Text("Glow Border Accent", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GlowColorSwatches.forEach { (hex, _) ->
                    val swatchColor = parseHexColor(hex)
                    val selected = glowHex.equals(hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(swatchColor.copy(alpha = 0.22f))
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) swatchColor else swatchColor.copy(alpha = 0.4f),
                                shape = CircleShape,
                            )
                            .clickable {
                                SonicSoundEngine.playDigitalClick()
                                glowHex = hex
                            }
                            .testTag("glow_swatch_$hex"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (selected) 24.dp else 18.dp)
                                .clip(CircleShape)
                                .background(swatchColor),
                        )
                    }
                }
            }

            // Profile Fields
            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it },
                label = { Text("Display Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_display_name_input"),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = animatedGlow, unfocusedBorderColor = HairlineBorder, unfocusedContainerColor = DeepSlateSurface),
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it.replace(" ", "") },
                    label = { Text("@Username") },
                    prefix = { Text("@", color = animatedGlow) },
                    singleLine = true,
                    trailingIcon = {
                        when (usernameStatus) {
                            UsernameStatus.CHECKING -> CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = animatedGlow)
                            UsernameStatus.AVAILABLE -> Icon(Icons.Default.CheckCircle, contentDescription = "Available", tint = PulseMint)
                            UsernameStatus.INVALID -> Icon(Icons.Default.ErrorOutline, contentDescription = "Invalid username", tint = PlasmaCoral)
                            UsernameStatus.IDLE -> {}
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_username_input"),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = animatedGlow, unfocusedBorderColor = HairlineBorder, unfocusedContainerColor = DeepSlateSurface),
                )
                Text(
                    text = when (usernameStatus) {
                        UsernameStatus.CHECKING -> "Verifying handle across local node registry..."
                        UsernameStatus.AVAILABLE -> "Available on local mesh • $federatedPreview"
                        UsernameStatus.INVALID -> "Use 2+ letters, numbers, '.', '_' or '-'"
                        UsernameStatus.IDLE -> ""
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = when (usernameStatus) {
                        UsernameStatus.AVAILABLE -> PulseMint
                        UsernameStatus.INVALID -> PlasmaCoral
                        else -> TextMuted
                    },
                )
            }

            OutlinedTextField(
                value = instanceTag,
                onValueChange = { instanceTag = it.replace(" ", "") },
                label = { Text("Self-Hosted Server / Instance Tag") },
                placeholder = { Text("my-node.local", color = TextMuted) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_instance_input"),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = animatedGlow, unfocusedBorderColor = HairlineBorder, unfocusedContainerColor = DeepSlateSurface),
            )

            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it },
                label = { Text("Bio / Node Status") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_bio_input"),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = animatedGlow, unfocusedBorderColor = HairlineBorder, unfocusedContainerColor = DeepSlateSurface),
            )

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!isFirstTimeFlow) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(0.4f)
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, HairlineBorder),
                    ) {
                        Text("Cancel", color = TextSecondary)
                    }
                }
                Button(
                    onClick = {
                        SonicSoundEngine.playPowerUpChord()
                        onSaveProfile(displayName, username, instanceTag, bio, avatarPreset, avatarLocalPath, glowHex)
                    },
                    enabled = usernameStatus != UsernameStatus.INVALID,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("save_profile_setup_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = animatedGlow, contentColor = OnBrightAccent),
                ) {
                    Icon(Icons.Default.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isFirstTimeFlow) "Launch Into oxyz" else "Save Profile",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
