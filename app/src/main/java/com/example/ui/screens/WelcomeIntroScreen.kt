package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SonicSoundEngine
import com.example.ui.components.AmbientMeshParticlesBackground
import com.example.ui.components.EnergyCoreCanvas
import com.example.ui.components.ScanlineGlowCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.HyperCyan
import com.example.ui.theme.IonAmber
import com.example.ui.theme.OnBrightAccent
import com.example.ui.theme.PulseMint
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UltravioletRelay
import com.example.ui.theme.VoidObsidian

private data class IntroPillar(
    val tag: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val accent: Color,
)

private val IntroPillars = listOf(
    IntroPillar(
        tag = "PILLAR 01",
        title = "100% Open Source",
        description = "Inspect every line of code, fork the protocol, and audit the encryption powering your social mesh.",
        icon = Icons.Default.Code,
        accent = HyperCyan,
    ),
    IntroPillar(
        tag = "PILLAR 02",
        title = "Self-Hosted & Sovereign Data",
        description = "Zero paid cloud servers. Your posts and videos live inside your device vault and sync directly over your hotspot.",
        icon = Icons.Default.Dns,
        accent = PulseMint,
    ),
    IntroPillar(
        tag = "PILLAR 03",
        title = "Zero Tracking / Encrypted Privacy",
        description = "Real AES-256-GCM end-to-end encryption and ECDSA node identity keys. No ads, no trackers, no silent uploads.",
        icon = Icons.Default.Shield,
        accent = UltravioletRelay,
    ),
    IntroPillar(
        tag = "PILLAR 04",
        title = "Federated / Community Driven",
        description = "Connect nearby peers via mDNS hotspot radar and bridge long-distance communities using your own relay node.",
        icon = Icons.Default.Groups,
        accent = IonAmber,
    ),
)

@Composable
fun WelcomeIntroScreen(
    reduceAnimations: Boolean,
    onSkip: () -> Unit,
    onInitializeIdentity: () -> Unit,
) {
    var step by remember { mutableIntStateOf(0) }
    val active = IntroPillars[step]

    LaunchedEffect(Unit) {
        SonicSoundEngine.playBootSwell()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A1424), VoidObsidian, VoidObsidian)
                )
            ),
    ) {
        AmbientMeshParticlesBackground(
            accentColor = active.accent,
            reduceAnimations = reduceAnimations,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 22.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top Brand & Skip Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "oxyz",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-1.2).sp,
                        ),
                        color = HyperCyan,
                    )
                    StatusPill(text = "MESH v1", accent = PulseMint, leadingDot = true)
                }
                TextButton(
                    onClick = {
                        SonicSoundEngine.playDigitalClick()
                        onSkip()
                    },
                    modifier = Modifier.testTag("skip_intro_button"),
                ) {
                    Text("Skip Intro", color = TextSecondary, style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(Modifier.height(8.dp))

            // Animated Decentralized Geometric Energy Core
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                EnergyCoreCanvas(
                    activePillarIndex = step,
                    reduceAnimations = reduceAnimations,
                    modifier = Modifier.size(250.dp),
                )
            }

            // Kinetic Motion Pillar Card
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val forward = targetState >= initialState
                    if (reduceAnimations) {
                        fadeIn() togetherWith fadeOut()
                    } else {
                        (slideInHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { w -> if (forward) w / 2 else -w / 2 } + fadeIn())
                            .togetherWith(
                                slideOutHorizontally(spring(stiffness = Spring.StiffnessMediumLow)) { w -> if (forward) -w / 2 else w / 2 } + fadeOut()
                            )
                    }
                },
                label = "introPillar",
                modifier = Modifier.fillMaxWidth(),
            ) { idx ->
                val pillar = IntroPillars[idx]
                ScanlineGlowCard(
                    accentColor = pillar.accent,
                    reduceAnimations = reduceAnimations,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = pillar.accent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, pillar.accent.copy(alpha = 0.45f)),
                            modifier = Modifier.size(48.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = pillar.icon,
                                    contentDescription = null,
                                    tint = pillar.accent,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }
                        Column {
                            Text(
                                text = pillar.tag,
                                style = MaterialTheme.typography.labelMedium,
                                color = pillar.accent,
                            )
                            Text(
                                text = pillar.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = pillar.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // Step Indicators
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IntroPillars.forEachIndexed { idx, pillar ->
                    val isCurrent = idx == step
                    Box(
                        modifier = Modifier
                            .height(7.dp)
                            .width(if (isCurrent) 28.dp else 10.dp)
                            .clip(CircleShape)
                            .background(if (isCurrent) pillar.accent else TextMuted.copy(alpha = 0.35f)),
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // Bottom Navigation / Final CTA
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (step > 0) {
                    IconButton(
                        onClick = {
                            SonicSoundEngine.playTabWhoosh()
                            step--
                        },
                        modifier = Modifier
                            .size(52.dp)
                            .background(Color(0xFF111A29), RoundedCornerShape(16.dp))
                            .testTag("intro_back_button"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Previous pillar",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                if (step < IntroPillars.lastIndex) {
                    Button(
                        onClick = {
                            SonicSoundEngine.playTabWhoosh()
                            step++
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("intro_next_button"),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = active.accent, contentColor = OnBrightAccent),
                    ) {
                        Text(
                            "Next Signal",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                } else {
                    Button(
                        onClick = {
                            SonicSoundEngine.playPowerUpChord()
                            onInitializeIdentity()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("initialize_identity_button"),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = HyperCyan, contentColor = OnBrightAccent),
                    ) {
                        Icon(Icons.Default.RocketLaunch, contentDescription = null, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Initialize Identity",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}
