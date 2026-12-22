package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.HyperCyan
import com.example.ui.theme.IonAmber
import com.example.ui.theme.PlasmaCoral
import com.example.ui.theme.PulseMint
import com.example.ui.theme.UltravioletRelay
import com.example.ui.theme.VoidObsidian
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

val GlowColorSwatches = listOf(
    "#00F0FF" to "Cyan",
    "#00FF9D" to "Mint",
    "#8B5CF6" to "Violet",
    "#FF3B6B" to "Coral",
    "#FFB020" to "Amber",
    "#7CF6FF" to "Ice",
)

val CyberAvatarPresets = listOf(
    "NODE_SPHERE" to "Sphere",
    "ORBIT" to "Orbit",
    "PRISM" to "Prism",
    "HEX" to "Hex",
    "DELTA" to "Delta",
    "PULSE" to "Pulse",
    "WAVE" to "Wave",
)

fun parseHexColor(hex: String, fallback: Color = HyperCyan): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(fallback)
}

private data class AmbientNode(
    val baseX: Float,
    val baseY: Float,
    val phase: Float,
    val radiusDp: Float,
    val speed: Float,
)

/**
 * Subtle high-FPS ambient floating network particle constellation inspired by tsparticles.
 * Automatically pauses drift when reduceAnimations is enabled.
 */
@Composable
fun AmbientMeshParticlesBackground(
    accentColor: Color = HyperCyan,
    reduceAnimations: Boolean = false,
    scrollParallax: Float = 0f,
    modifier: Modifier = Modifier,
) {
    val nodes = remember {
        listOf(
            AmbientNode(0.12f, 0.14f, 0.2f, 2.4f, 1.0f),
            AmbientNode(0.84f, 0.11f, 1.1f, 2.1f, 0.9f),
            AmbientNode(0.38f, 0.22f, 2.3f, 2.8f, 0.7f),
            AmbientNode(0.71f, 0.31f, 3.0f, 1.9f, 1.1f),
            AmbientNode(0.18f, 0.44f, 0.8f, 2.2f, 0.8f),
            AmbientNode(0.91f, 0.49f, 4.2f, 2.6f, 0.95f),
            AmbientNode(0.52f, 0.56f, 1.9f, 2.0f, 1.15f),
            AmbientNode(0.15f, 0.71f, 2.7f, 2.5f, 0.85f),
            AmbientNode(0.79f, 0.74f, 3.8f, 2.3f, 1.05f),
            AmbientNode(0.41f, 0.86f, 0.5f, 2.1f, 0.75f),
            AmbientNode(0.64f, 0.92f, 5.1f, 2.4f, 0.9f),
            AmbientNode(0.28f, 0.62f, 4.6f, 1.8f, 1.2f),
        )
    }

    val progress by if (reduceAnimations) {
        remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    } else {
        val infinite = rememberInfiniteTransition(label = "particles")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(14_000, easing = LinearEasing), RepeatMode.Restart),
            label = "particlePhase",
        )
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val positions = nodes.map { n ->
            val dx = if (reduceAnimations) 0f else sin(progress * n.speed + n.phase) * 18.dp.toPx()
            val dy = if (reduceAnimations) 0f else cos(progress * n.speed + n.phase) * 14.dp.toPx()
            val py = ((n.baseY * h + dy - (scrollParallax * 0.08f)) % h + h) % h
            Offset(n.baseX * w + dx, py)
        }

        val maxLinkDist = size.minDimension * 0.42f
        for (i in positions.indices) {
            for (j in i + 1 until positions.size) {
                val a = positions[i]
                val b = positions[j]
                val dist = hypot(a.x - b.x, a.y - b.y)
                if (dist < maxLinkDist) {
                    val alpha = (1f - dist / maxLinkDist) * 0.14f
                    drawLine(
                        color = accentColor.copy(alpha = alpha),
                        start = a,
                        end = b,
                        strokeWidth = 0.9.dp.toPx(),
                    )
                }
            }
        }
        positions.forEachIndexed { i, p ->
            val nodeColor = if (i % 3 == 0) PulseMint else if (i % 3 == 1) accentColor else UltravioletRelay
            drawCircle(
                color = nodeColor.copy(alpha = 0.25f),
                radius = (nodes[i].radiusDp * 2.2f).dp.toPx(),
                center = p,
            )
            drawCircle(
                color = nodeColor.copy(alpha = 0.6f),
                radius = nodes[i].radiusDp.dp.toPx(),
                center = p,
            )
        }
    }
}

/**
 * Animated geometric energy core & decentralized node lattice for the Welcome Intro screen.
 */
@Composable
fun EnergyCoreCanvas(
    activePillarIndex: Int,
    reduceAnimations: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val accent = when (activePillarIndex % 4) {
        0 -> HyperCyan
        1 -> PulseMint
        2 -> UltravioletRelay
        else -> IonAmber
    }

    val angle by if (reduceAnimations) {
        remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    } else {
        val inf = rememberInfiniteTransition(label = "core")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(12_000, easing = LinearEasing), RepeatMode.Restart),
            label = "coreAngle",
        )
    }

    val pulse by if (reduceAnimations) {
        remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
    } else {
        val inf = rememberInfiniteTransition(label = "corePulse")
        inf.animateFloat(
            initialValue = 0.88f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Reverse),
            label = "pulseScale",
        )
    }

    Canvas(modifier = modifier) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.44f

        // Outer cosmic glow
        drawCircle(
            brush = Brush.radialGradient(
                listOf(accent.copy(alpha = 0.30f), UltravioletRelay.copy(alpha = 0.12f), Color.Transparent),
                center = c,
                radius = r * 1.15f * pulse,
            ),
            radius = r * 1.15f * pulse,
            center = c,
        )

        // Concentric orbital rings
        drawCircle(
            color = accent.copy(alpha = 0.35f),
            radius = r * 0.96f,
            center = c,
            style = Stroke(width = 1.4.dp.toPx()),
        )
        drawCircle(
            color = PulseMint.copy(alpha = 0.25f),
            radius = r * 0.68f,
            center = c,
            style = Stroke(width = 1.1.dp.toPx()),
        )

        // Rotating hex lattice
        rotate(degrees = angle, pivot = c) {
            val hexPath = Path()
            for (k in 0 until 6) {
                val theta = (k * 60.0) * PI / 180.0
                val x = c.x + (cos(theta) * r * 0.72f).toFloat()
                val y = c.y + (sin(theta) * r * 0.72f).toFloat()
                if (k == 0) hexPath.moveTo(x, y) else hexPath.lineTo(x, y)
            }
            hexPath.close()
            drawPath(hexPath, color = accent.copy(alpha = 0.5f), style = Stroke(width = 1.6.dp.toPx()))
        }

        // Counter-rotating satellite mesh nodes connected to center
        val count = 8
        val satellites = (0 until count).map { i ->
            val deg = (i * (360f / count)) - angle * 0.65f
            val rad = deg * PI / 180.0
            val ringFactor = if (i % 2 == 0) 0.94f else 0.66f
            Offset(
                c.x + (cos(rad) * r * ringFactor).toFloat(),
                c.y + (sin(rad) * r * ringFactor).toFloat(),
            )
        }
        satellites.forEachIndexed { idx, p ->
            val lit = idx <= activePillarIndex * 2 + 1
            val lineColor = if (lit) accent.copy(alpha = 0.65f) else HairlineBorder.copy(alpha = 0.45f)
            drawLine(color = lineColor, start = c, end = p, strokeWidth = if (lit) 1.6.dp.toPx() else 1.dp.toPx())
            val next = satellites[(idx + 1) % satellites.size]
            drawLine(color = accent.copy(alpha = 0.18f), start = p, end = next, strokeWidth = 1.dp.toPx())
            drawCircle(color = if (lit) PulseMint.copy(alpha = 0.35f) else Color.Transparent, radius = 11.dp.toPx(), center = p)
            drawCircle(color = if (lit) PulseMint else accent.copy(alpha = 0.55f), radius = if (lit) 4.8.dp.toPx() else 3.2.dp.toPx(), center = p)
        }

        // Inner energy core
        drawCircle(
            brush = Brush.radialGradient(listOf(Color.White, accent, accent.copy(alpha = 0.15f)), center = c, radius = r * 0.28f * pulse),
            radius = r * 0.28f * pulse,
            center = c,
        )
        drawCircle(color = Color.White, radius = 6.dp.toPx() * pulse, center = c)
    }
}

/**
 * Renders the user's custom uploaded photo, default sphere artwork, OR one of 6 crisp geometric cyber presets
 * framed by a custom glowing border ring.
 */
@Composable
fun CyberAvatar(
    preset: String,
    localPhotoPath: String = "",
    glowColorHex: String = "#00F0FF",
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val glow = parseHexColor(glowColorHex)
    val hasPhoto = preset == "CUSTOM_IMAGE" && localPhotoPath.isNotBlank() && File(localPhotoPath).exists()

    Box(
        modifier = modifier
            .size(size)
            .border(
                width = if (size >= 56.dp) 2.5.dp else 1.5.dp,
                brush = Brush.linearGradient(listOf(glow, glow.copy(alpha = 0.4f), PulseMint)),
                shape = CircleShape,
            )
            .padding(if (size >= 56.dp) 3.dp else 2.dp)
            .clip(CircleShape)
            .background(VoidObsidian),
        contentAlignment = Alignment.Center,
    ) {
        when {
            hasPhoto -> {
                AsyncImage(
                    model = File(localPhotoPath),
                    contentDescription = "User profile avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            preset == "NODE_SPHERE" -> {
                Image(
                    painter = painterResource(id = R.drawable.img_node_avatar),
                    contentDescription = "Node avatar preset",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            else -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(this.size.width / 2f, this.size.height / 2f)
                    val r = this.size.minDimension * 0.36f
                    drawCircle(
                        brush = Brush.radialGradient(listOf(glow.copy(alpha = 0.34f), VoidObsidian)),
                        radius = this.size.minDimension / 2f,
                        center = c,
                    )
                    when (preset) {
                        "ORBIT" -> {
                            drawCircle(color = glow, radius = r * 0.42f, center = c)
                            rotate(35f, c) {
                                drawOval(
                                    color = glow,
                                    topLeft = Offset(c.x - r * 1.05f, c.y - r * 0.4f),
                                    size = Size(r * 2.1f, r * 0.8f),
                                    style = Stroke(width = 2.dp.toPx()),
                                )
                            }
                        }
                        "PRISM" -> {
                            val path = Path().apply {
                                moveTo(c.x, c.y - r)
                                lineTo(c.x + r, c.y + r * 0.72f)
                                lineTo(c.x - r, c.y + r * 0.72f)
                                close()
                            }
                            drawPath(path, brush = Brush.linearGradient(listOf(glow, PulseMint)), style = Stroke(width = 2.2.dp.toPx()))
                            drawCircle(color = glow, radius = r * 0.22f, center = Offset(c.x, c.y + r * 0.16f))
                        }
                        "HEX" -> {
                            val path = Path()
                            for (k in 0 until 6) {
                                val a = (k * 60.0 - 30.0) * PI / 180.0
                                val x = c.x + (cos(a) * r).toFloat()
                                val y = c.y + (sin(a) * r).toFloat()
                                if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }
                            path.close()
                            drawPath(path, color = glow, style = Stroke(width = 2.dp.toPx()))
                            drawCircle(color = glow, radius = r * 0.34f, center = c)
                        }
                        "DELTA" -> {
                            val p1 = Path().apply {
                                moveTo(c.x, c.y - r)
                                lineTo(c.x + r * 0.85f, c.y + r * 0.5f)
                                lineTo(c.x - r * 0.85f, c.y + r * 0.5f)
                                close()
                            }
                            val p2 = Path().apply {
                                moveTo(c.x, c.y + r)
                                lineTo(c.x + r * 0.85f, c.y - r * 0.5f)
                                lineTo(c.x - r * 0.85f, c.y - r * 0.5f)
                                close()
                            }
                            drawPath(p1, color = glow, style = Stroke(width = 1.8.dp.toPx()))
                            drawPath(p2, color = PulseMint.copy(alpha = 0.8f), style = Stroke(width = 1.6.dp.toPx()))
                        }
                        "PULSE" -> {
                            drawCircle(color = glow.copy(alpha = 0.45f), radius = r, center = c, style = Stroke(width = 1.8.dp.toPx()))
                            drawCircle(color = glow.copy(alpha = 0.78f), radius = r * 0.62f, center = c, style = Stroke(width = 2.dp.toPx()))
                            drawCircle(color = Color.White, radius = r * 0.25f, center = c)
                        }
                        else -> { // WAVE
                            val p = Path().apply {
                                moveTo(c.x - r, c.y)
                                lineTo(c.x - r * 0.45f, c.y - r * 0.65f)
                                lineTo(c.x, c.y + r * 0.65f)
                                lineTo(c.x + r * 0.45f, c.y - r * 0.5f)
                                lineTo(c.x + r, c.y)
                            }
                            drawPath(p, brush = Brush.horizontalGradient(listOf(glow, PlasmaCoral, PulseMint)), style = Stroke(width = 2.4.dp.toPx()))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Kinetic radial spark burst played when liking / upvoting a post.
 */
@Composable
fun KineticLikeBurst(
    triggerKey: Int,
    color: Color = PlasmaCoral,
    modifier: Modifier = Modifier,
) {
    val anim = remember { Animatable(1f) }
    LaunchedEffect(triggerKey) {
        if (triggerKey > 0) {
            anim.snapTo(0f)
            anim.animateTo(1f, animationSpec = tween(480))
        }
    }
    if (anim.value < 1f) {
        Canvas(modifier = modifier.size(48.dp)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val progress = anim.value
            val maxR = size.minDimension * 0.55f
            val alpha = (1f - progress).coerceIn(0f, 1f)
            drawCircle(
                color = color.copy(alpha = alpha * 0.6f),
                radius = maxR * progress,
                center = c,
                style = Stroke(width = 2.dp.toPx()),
            )
            for (i in 0 until 8) {
                val theta = (i * 45.0) * PI / 180.0
                val dist = maxR * (0.35f + progress * 0.72f)
                val x = c.x + (cos(theta) * dist).toFloat()
                val y = c.y + (sin(theta) * dist).toFloat()
                drawCircle(
                    color = (if (i % 2 == 0) color else HyperCyan).copy(alpha = alpha),
                    radius = (3.2f * (1f - progress * 0.5f)).dp.toPx(),
                    center = Offset(x, y),
                )
            }
        }
    }
}

/**
 * Futuristic holographic card with subtle animated scanline glow border.
 */
@Composable
fun ScanlineGlowCard(
    accentColor: Color = HyperCyan,
    reduceAnimations: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shift by if (reduceAnimations) {
        remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    } else {
        val inf = rememberInfiniteTransition(label = "scanline")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Restart),
            label = "scanShift",
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .drawWithContent {
                drawContent()
                if (!reduceAnimations) {
                    val x = size.width * (shift * 1.4f - 0.2f)
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, accentColor.copy(alpha = 0.65f), PulseMint.copy(alpha = 0.5f), Color.Transparent),
                            start = Offset(x - 160f, 0f),
                            end = Offset(x + 160f, size.height),
                        ),
                        cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx()),
                        style = Stroke(width = 1.4.dp.toPx()),
                    )
                }
            },
        shape = RoundedCornerShape(22.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.38f)),
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}
