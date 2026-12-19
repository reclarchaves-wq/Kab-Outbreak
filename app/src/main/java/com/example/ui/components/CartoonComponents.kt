package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.Chapter1Timeline
import com.example.model.PrologueArt
import com.example.ui.theme.ComicInkBlack
import com.example.ui.theme.ComicPaperCream
import com.example.ui.theme.HazardAmber
import com.example.ui.theme.HazardGold
import com.example.ui.theme.OutbreakRed
import com.example.ui.theme.SwampCard
import com.example.ui.theme.ToxicEmerald
import com.example.ui.theme.ToxicLime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ComicPanelCard(
    modifier: Modifier = Modifier,
    containerColor: Color = SwampCard,
    borderColor: Color = Color.White.copy(alpha = 0.14f),
    shadowColor: Color = Color.Black.copy(alpha = 0.45f),
    cornerRadius: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val resolvedBorder = if (borderColor == ComicInkBlack) {
        Color.White.copy(alpha = 0.14f)
    } else {
        borderColor.copy(alpha = 0.72f)
    }
    Surface(
        modifier = modifier
            .shadow(elevation = 10.dp, shape = shape, ambientColor = shadowColor, spotColor = shadowColor)
            .border(width = 1.25.dp, color = resolvedBorder, shape = shape),
        shape = shape,
        color = containerColor
    ) {
        Column(
            modifier = Modifier.background(
                Brush.verticalGradient(
                    colors = listOf(
                        containerColor.copy(alpha = 0.98f),
                        containerColor.copy(alpha = 0.86f)
                    )
                )
            ),
            content = content
        )
    }
}

@Composable
fun ComicActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String,
    containerColor: Color = ToxicLime,
    contentColor: Color = ComicInkBlack,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.96f
            isHovered -> 1.02f
            else -> 1f
        },
        animationSpec = spring(),
        label = "modern_btn_scale"
    )
    val shape = RoundedCornerShape(16.dp)
    val topHighlight = Color.White.copy(alpha = if (isHovered) 0.42f else 0.24f)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .shadow(
                elevation = if (isPressed) 3.dp else 8.dp,
                shape = shape,
                ambientColor = containerColor.copy(alpha = 0.45f),
                spotColor = containerColor.copy(alpha = 0.45f)
            )
            .hoverable(interactionSource)
            .clip(shape)
            .border(
                width = 1.25.dp,
                color = if (isHovered) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.25f),
                shape = shape
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
            .testTag(testTag),
        color = Color.Transparent,
        shape = shape
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = if (enabled) {
                            listOf(containerColor, containerColor.copy(alpha = 0.82f))
                        } else {
                            listOf(containerColor.copy(alpha = 0.40f), containerColor.copy(alpha = 0.28f))
                        }
                    )
                )
        ) {
            // Subtle glossy WePlay top rim sheen
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(topHighlight)
                    .align(Alignment.TopCenter)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 13.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ComicSpeechBubble(
    speaker: String,
    text: String,
    modifier: Modifier = Modifier,
    speakerColor: Color = HazardAmber,
    subNote: String = ""
) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = 8.dp, shape = shape)
            .border(1.25.dp, speakerColor.copy(alpha = 0.50f), shape),
        shape = shape,
        color = ComicPaperCream.copy(alpha = 0.94f)
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            speakerColor.copy(alpha = 0.14f),
                            Color(0xFF0E1626).copy(alpha = 0.96f)
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = speakerColor,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = speaker,
                        style = MaterialTheme.typography.labelSmall,
                        color = ComicInkBlack,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (subNote.isNotEmpty()) {
                    Text(
                        text = subNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF94A3B8),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFF1F5F9),
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun KabacanRouteProgressBar(
    progressFraction: Float,
    landmarkLabel: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Flag,
                    contentDescription = "Current location",
                    tint = ToxicLime,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = landmarkLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFF8FAFC),
                    fontWeight = FontWeight.SemiBold
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${(progressFraction * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = ToxicLime,
                    fontWeight = FontWeight.ExtraBold
                )
                Icon(
                    imageVector = Icons.Filled.School,
                    contentDescription = "Kabzat National High School Gate",
                    tint = HazardAmber,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape)
                .background(Color(0xFF0A101E))
                .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progressFraction.coerceIn(0.03f, 1f))
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(accentColor, ToxicEmerald, ToxicLime)
                        )
                    )
            )
            // Route checkpoint ticks at 15s (Osias Basketball Court -> Oz HS) & 55s (Mapanao)
            Box(
                modifier = Modifier
                    .fillMaxWidth(Chapter1Timeline.COURT_END_FRACTION)
                    .height(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(2.5.dp)
                        .height(10.dp)
                        .background(Color.White.copy(alpha = 0.85f))
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth(Chapter1Timeline.OZ_HS_END_FRACTION)
                    .height(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(2.5.dp)
                        .height(10.dp)
                        .background(HazardAmber.copy(alpha = 0.95f))
                )
            }
        }
    }
}

@Composable
fun MovingNarrationArtwork(
    artRes: Int,
    artType: PrologueArt,
    contentDescription: String,
    panelSeed: Int,
    isNarrating: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "narration_motion_$panelSeed")
    val cameraPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ken_burns_phase"
    )
    val particleLoop by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "particle_loop"
    )

    val dirX = if (panelSeed % 2 == 0) 1f else -1f
    val dirY = if (panelSeed % 3 == 0) -1f else 1f
    val zoom = 1.08f + cameraPhase * 0.14f + (if (isNarrating) 0.02f * sin(particleLoop * 4f * PI).toFloat() else 0f)
    val panX = (cameraPhase - 0.5f) * 34f * dirX
    val panY = (cameraPhase - 0.5f) * 18f * dirY
    val tiltDeg = (cameraPhase - 0.5f) * 1.4f * dirX

    Box(
        modifier = modifier.clipToBounds()
    ) {
        Image(
            painter = painterResource(id = artRes),
            contentDescription = contentDescription,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = zoom
                    scaleY = zoom
                    translationX = panX
                    translationY = panY
                    rotationZ = tiltDeg
                },
            contentScale = ContentScale.Crop
        )

        // Live cinematic atmospheric motion overlay over the scene
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val t = particleLoop * 2f * PI.toFloat()

            when (artType) {
                PrologueArt.LAB_EXPLOSION -> {
                    // Flickering orange blast glow + billowing toxic emerald smoke + rising embers + rain streaks
                    val pulse = 0.20f + 0.14f * sin(t * 3f)
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(HazardAmber.copy(alpha = pulse), Color.Transparent),
                            center = Offset(w * 0.48f, h * 0.62f),
                            radius = w * 0.55f
                        ),
                        size = size
                    )
                    for (s in 0..4) {
                        val drift = ((particleLoop + s * 0.2f) % 1f)
                        val sx = w * (0.28f + s * 0.11f) + sin(t + s) * 18f
                        val sy = h * (0.72f - drift * 0.78f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(ToxicLime.copy(alpha = (1f - drift) * 0.28f), Color.Transparent),
                                center = Offset(sx, sy),
                                radius = w * 0.18f
                            ),
                            radius = w * 0.18f,
                            center = Offset(sx, sy)
                        )
                    }
                    for (e in 0..18) {
                        val progress = (particleLoop * 1.4f + e * 0.13f) % 1f
                        val ex = w * (0.14f + ((e * 37) % 72) / 100f) + sin(t * 2f + e) * 14f
                        val ey = h * (0.95f - progress * 0.92f)
                        drawCircle(
                            color = (if (e % 3 == 0) ToxicLime else HazardGold).copy(alpha = (1f - progress) * 0.85f),
                            radius = 2.2f + (e % 3) * 1.4f,
                            center = Offset(ex, ey)
                        )
                    }
                    for (r in 0..16) {
                        val rx = ((r * 83f + particleLoop * w * 0.8f) % (w + 40f)) - 20f
                        val ry = ((r * 47f + particleLoop * h * 1.8f) % h)
                        drawLine(
                            color = Color(0xFFBAE6FD).copy(alpha = 0.22f),
                            start = Offset(rx, ry),
                            end = Offset(rx - 8f, ry + 20f),
                            strokeWidth = 1.6f,
                            cap = StrokeCap.Round
                        )
                    }
                }
                PrologueArt.DR_USAHIN, PrologueArt.LAB_EXTERIOR -> {
                    // Sweeping teal containment light beam + floating bio-formula motes
                    val sweepX = w * (0.22f + 0.52f * cameraPhase)
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(ToxicLime.copy(alpha = 0.20f), Color.Transparent),
                            center = Offset(sweepX, h * 0.45f),
                            radius = w * 0.38f
                        ),
                        topLeft = Offset(sweepX - w * 0.38f, h * 0.08f),
                        size = Size(w * 0.76f, h * 0.76f)
                    )
                    for (m in 0..14) {
                        val prog = (particleLoop + m * 0.17f) % 1f
                        val mx = w * (0.12f + ((m * 43) % 76) / 100f) + cos(t + m) * 12f
                        val my = h * (0.92f - prog * 0.86f)
                        drawCircle(
                            color = Color(0xFF67E8F9).copy(alpha = sin(prog * PI).toFloat() * 0.65f),
                            radius = 2f + (m % 3) * 1.1f,
                            center = Offset(mx, my)
                        )
                    }
                }
                PrologueArt.OUTBREAK_BEGINS -> {
                    // Drifting eerie mist clouds + swaying flashlight beam + falling spores
                    for (f in 0..3) {
                        val fx = ((particleLoop * w * 0.9f + f * w * 0.32f) % (w * 1.4f)) - w * 0.2f
                        val fy = h * (0.58f + f * 0.09f) + sin(t + f) * 8f
                        drawOval(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFF2DD4BF).copy(alpha = 0.22f), Color.Transparent),
                                center = Offset(fx, fy),
                                radius = w * 0.26f
                            ),
                            topLeft = Offset(fx - w * 0.26f, fy - h * 0.10f),
                            size = Size(w * 0.52f, h * 0.20f)
                        )
                    }
                    for (s in 0..12) {
                        val prog = (particleLoop + s * 0.23f) % 1f
                        val sx = w * (0.08f + ((s * 53) % 84) / 100f) + sin(t + s) * 10f
                        val sy = h * (0.12f + prog * 0.80f)
                        drawCircle(
                            color = ToxicEmerald.copy(alpha = sin(prog * PI).toFloat() * 0.55f),
                            radius = 2.1f + (s % 2),
                            center = Offset(sx, sy)
                        )
                    }
                }
                PrologueArt.SCHOOL_GATE -> {
                    // Gentle drifting sunlight/breeze dust motes + moving sky cloud glint
                    val glintX = w * (0.15f + cameraPhase * 0.70f)
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFEF08A).copy(alpha = 0.16f), Color.Transparent),
                            center = Offset(glintX, h * 0.28f),
                            radius = w * 0.34f
                        ),
                        topLeft = Offset(glintX - w * 0.34f, h * 0.02f),
                        size = Size(w * 0.68f, h * 0.52f)
                    )
                    for (d in 0..12) {
                        val prog = (particleLoop + d * 0.19f) % 1f
                        val dx = w * (0.06f + ((d * 61 + prog * 28f) % 88f) / 100f)
                        val dy = h * (0.20f + ((d * 37) % 66) / 100f) + sin(t + d) * 10f
                        drawCircle(
                            color = Color.White.copy(alpha = sin(prog * PI).toFloat() * 0.45f),
                            radius = 1.8f + (d % 2),
                            center = Offset(dx, dy)
                        )
                    }
                }
                PrologueArt.CH2_MARKET -> {
                    // Warm late-afternoon golden sunbeam drifting across Kabacan market + breeze dust
                    val sunX = w * (0.40f + cameraPhase * 0.25f)
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFDE68A).copy(alpha = 0.20f), Color.Transparent),
                            center = Offset(sunX, h * 0.22f),
                            radius = w * 0.42f
                        ),
                        topLeft = Offset(sunX - w * 0.42f, -h * 0.10f),
                        size = Size(w * 0.84f, h * 0.64f)
                    )
                    for (d in 0..10) {
                        val prog = (particleLoop + d * 0.21f) % 1f
                        val dx = w * (0.08f + ((d * 59 + prog * 18f) % 84f) / 100f)
                        val dy = h * (0.18f + ((d * 31) % 64) / 100f) + sin(t + d) * 6f
                        drawCircle(
                            color = Color(0xFFFEF3C7).copy(alpha = sin(prog * PI).toFloat() * 0.36f),
                            radius = 1.6f + (d % 2),
                            center = Offset(dx, dy)
                        )
                    }
                }
                PrologueArt.CH2_MARA_LITO -> {
                    // Soft warm window light shaft + gentle rising tea steam wisps near left nightstand
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFDE68A).copy(alpha = 0.16f), Color.Transparent),
                            center = Offset(w * 0.22f, h * 0.42f),
                            radius = w * 0.36f
                        ),
                        topLeft = Offset(-w * 0.06f, h * 0.08f),
                        size = Size(w * 0.68f, h * 0.68f)
                    )
                    for (s in 0..3) {
                        val drift = (particleLoop + s * 0.25f) % 1f
                        val sx = w * 0.19f + sin(t * 1.4f + s) * 10f
                        val sy = h * (0.72f - drift * 0.32f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White.copy(alpha = (1f - drift) * 0.18f), Color.Transparent),
                                center = Offset(sx, sy),
                                radius = w * 0.06f
                            ),
                            radius = w * 0.06f,
                            center = Offset(sx, sy)
                        )
                    }
                }
                PrologueArt.CH2_FIRST_WHISPERS -> {
                    // Quiet tense overcast mist drifting across the barangay street
                    for (f in 0..2) {
                        val fx = ((particleLoop * w * 0.7f + f * w * 0.42f) % (w * 1.4f)) - w * 0.2f
                        val fy = h * (0.36f + f * 0.18f) + sin(t + f) * 5f
                        drawOval(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFCBD5E1).copy(alpha = 0.14f), Color.Transparent),
                                center = Offset(fx, fy),
                                radius = w * 0.30f
                            ),
                            topLeft = Offset(fx - w * 0.30f, fy - h * 0.12f),
                            size = Size(w * 0.60f, h * 0.24f)
                        )
                    }
                }
            }

            // Subtle cinematic top/bottom vignette for depth
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.24f),
                        Color.Transparent,
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.34f)
                    )
                ),
                size = size
            )
        }
    }
}

