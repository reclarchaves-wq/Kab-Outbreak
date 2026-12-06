package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ComicInkBlack
import com.example.ui.theme.ComicPaperCream
import com.example.ui.theme.HazardAmber
import com.example.ui.theme.SwampCard
import com.example.ui.theme.ToxicEmerald
import com.example.ui.theme.ToxicLime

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
                    contentDescription = "Kabacan National High School Gate",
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
            // L-Road checkpoint ticks at 25% (Osias HS) & 75% (Right Turn Houses)
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.25f)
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
                    .fillMaxWidth(0.75f)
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
