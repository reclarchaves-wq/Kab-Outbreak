package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.example.ui.theme.ComicInkBlack
import com.example.ui.theme.HazardAmber
import com.example.ui.theme.HazardGold
import com.example.ui.theme.OsiasMaleBlue
import com.example.ui.theme.OutbreakRed
import com.example.ui.theme.ToxicEmerald
import com.example.ui.theme.ToxicLime
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal data class RoadCurveState(
    val centerX: Float,
    val horizonX: Float,
    val curveOffset: Float,
    val sBendOffset: Float,
    val turnDir: Float
)

internal fun computeRoadCurveState(
    distanceMeters: Float,
    progress: Float,
    isCh2: Boolean,
    playerXNorm: Float,
    w: Float
): RoadCurveState {
    val centerX = w * 0.50f
    val d = distanceMeters

    val currentWave = sin(d * 0.025f) * 0.52f + cos(d * 0.014f + 0.6f) * 0.26f
    val aheadWave = sin((d + 85f) * 0.025f) * 0.52f + cos((d + 85f) * 0.014f + 0.6f) * 0.26f

    val cornerTurn = if (!isCh2) {
        when {
            progress in 0.15f..0.28f -> {
                val t = sin(((progress - 0.15f) / 0.13f) * PI).toFloat()
                -1.15f * t // Turn LEFT at Wizard of Oz High School (15s mark)
            }
            progress in 0.72f..0.85f -> {
                val t = sin(((progress - 0.72f) / 0.13f) * PI).toFloat()
                +1.25f * t // Turn RIGHT onto Mapanao Street (55s mark)
            }
            else -> 0f
        }
    } else {
        when {
            progress in 0.24f..0.42f -> {
                val t = sin(((progress - 0.24f) / 0.18f) * PI).toFloat()
                -0.88f * t
            }
            progress in 0.52f..0.74f -> {
                val t = sin(((progress - 0.52f) / 0.22f) * PI).toFloat()
                +1.05f * t
            }
            else -> 0f
        }
    }

    val endDamp = if (progress > 0.92f) {
        ((1f - progress) / 0.08f).coerceIn(0.10f, 1f)
    } else {
        1f
    }

    val turnDir = ((currentWave + cornerTurn) * endDamp).coerceIn(-1.55f, 1.55f)
    val sBendDir = ((aheadWave - currentWave) * endDamp).coerceIn(-1.1f, 1.1f)

    val horizonX = centerX - playerXNorm * w * 0.055f
    val curveOffset = turnDir * w * 0.16f
    val sBendOffset = sBendDir * w * 0.065f

    return RoadCurveState(
        centerX = centerX,
        horizonX = horizonX,
        curveOffset = curveOffset,
        sBendOffset = sBendOffset,
        turnDir = turnDir
    )
}

internal fun depthCurve(z: Float): Float {
    val c = z.coerceIn(0f, 1.15f)
    return c * c * 0.42f + c * 0.58f
}

internal fun projectY(z: Float, horizonY: Float, h: Float): Float {
    return horizonY + (h - horizonY) * depthCurve(z)
}

internal fun roadCenterX(z: Float, curve: RoadCurveState): Float {
    val d = depthCurve(z).coerceIn(0f, 1.15f)
    val far = (1f - d).coerceAtLeast(0f)
    val cameraShift = (curve.horizonX - curve.centerX) * far
    val quadCurve = curve.curveOffset * (far * far)
    val sCurve = curve.sBendOffset * (far * far * (1f - far).coerceAtLeast(0f) * 6.75f)
    return curve.centerX + cameraShift + quadCurve + sCurve
}

internal fun horizonTipX(curve: RoadCurveState): Float = roadCenterX(0f, curve)

internal fun halfRoadWidth(z: Float, w: Float): Float {
    return w * (0.062f + 0.246f * depthCurve(z))
}

internal fun scaleAt(z: Float): Float {
    return 0.24f + 0.92f * depthCurve(z)
}

internal fun laneNorm(lane: Int): Float = when (lane) {
    0 -> -0.66f
    2 -> 0.66f
    else -> 0f
}

internal fun lerpColor(start: Color, end: Color, t: Float): Color {
    val clamped = t.coerceIn(0f, 1f)
    return Color(
        red = start.red + (end.red - start.red) * clamped,
        green = start.green + (end.green - start.green) * clamped,
        blue = start.blue + (end.blue - start.blue) * clamped,
        alpha = start.alpha + (end.alpha - start.alpha) * clamped
    )
}

// =========================================================================
// 1. REALISTIC OVERCAST TROPICAL DAYTIME SKY (MATCHING UPLOADED PHOTO)
// =========================================================================
internal fun DrawScope.drawRealisticSky(
    w: Float,
    horizonY: Float,
    isCh2: Boolean,
    progress: Float,
    time: Float,
    curve: RoadCurveState
) {
    val tipShift = (horizonTipX(curve) - curve.centerX) * 0.18f
    val skyColors = if (!isCh2) {
        // Bright overcast Philippine daytime sky from uploaded street photo
        arrayOf(
            0.0f to Color(0xFFD6E0EA),
            0.40f to Color(0xFFE2E8F0),
            0.78f to Color(0xFFEBF0F5),
            1.0f to Color(0xFFF1F5F9)
        )
    } else {
        // Stormy overcast quarantine rain sky for Chapters 2-4
        arrayOf(
            0.0f to Color(0xFF64748B),
            0.42f to Color(0xFF8395A7),
            0.80f to Color(0xFFA3B1C0),
            1.0f to Color(0xFFCBD5E1)
        )
    }
    drawRect(
        brush = Brush.verticalGradient(
            colorStops = skyColors,
            startY = 0f,
            endY = horizonY + 14f
        ),
        size = Size(w, horizonY + 14f)
    )

    // Soft multi-layered overcast tropical clouds
    for (c in 0..6) {
        val cx = ((c * w * 0.22f + time * (3.2f + (c % 3) * 1.1f) + tipShift * 0.45f) % (w + 260f)) - 130f
        val cy = horizonY * (0.18f + (c % 4) * 0.16f)
        val cloudW = w * (0.28f + (c % 3) * 0.10f)
        val cloudH = horizonY * (0.18f + (c % 2) * 0.08f)
        val cloudColor = if (isCh2) Color(0xFF475569) else Color(0xFFCBD5E1)
        val highlightColor = if (isCh2) Color(0xFF94A3B8) else Color.White
        drawOval(
            color = cloudColor.copy(alpha = if (isCh2) 0.34f else 0.42f),
            topLeft = Offset(cx - cloudW * 0.5f, cy - cloudH * 0.5f),
            size = Size(cloudW, cloudH)
        )
        drawOval(
            color = highlightColor.copy(alpha = if (isCh2) 0.20f else 0.48f),
            topLeft = Offset(cx - cloudW * 0.38f, cy - cloudH * 0.62f),
            size = Size(cloudW * 0.76f, cloudH * 0.58f)
        )
    }
}

// =========================================================================
// 2. GREEN COTABATO HILLS, COCONUT PALMS & DAYLIGHT GATE LANDMARKS
// =========================================================================
internal fun DrawScope.drawHorizonAtmosphereAndLandmarks(
    w: Float,
    horizonY: Float,
    curve: RoadCurveState,
    isCh2: Boolean,
    ch1Seg: Int,
    progress: Float,
    time: Float
) {
    val tipX = horizonTipX(curve)
    val parallax = (tipX - curve.centerX) * 0.32f

    // Distant lush green Cotabato mountain ridge (visible behind the road vanishing point)
    val farHill = Path().apply {
        moveTo(0f, horizonY)
        lineTo(0f, horizonY * 0.70f)
        quadraticTo(w * 0.18f + parallax, horizonY * 0.50f, w * 0.36f + parallax, horizonY * 0.64f)
        quadraticTo(w * 0.52f + parallax, horizonY * 0.46f, w * 0.72f + parallax, horizonY * 0.62f)
        quadraticTo(w * 0.88f + parallax, horizonY * 0.52f, w, horizonY * 0.66f)
        lineTo(w, horizonY)
        close()
    }
    drawPath(
        path = farHill,
        brush = Brush.verticalGradient(
            colors = if (isCh2) {
                listOf(Color(0xFF3F5B3C), Color(0xFF4C6E42))
            } else {
                listOf(Color(0xFF5D7E4E), Color(0xFF6B8E4E))
            },
            startY = horizonY * 0.46f,
            endY = horizonY
        )
    )

    // Near lush green hills & tree line flanking the horizon
    val nearHill = Path().apply {
        moveTo(0f, horizonY)
        lineTo(0f, horizonY * 0.80f)
        quadraticTo(w * 0.24f + parallax * 1.1f, horizonY * 0.68f, w * 0.48f + parallax * 1.1f, horizonY * 0.82f)
        quadraticTo(w * 0.74f + parallax * 1.1f, horizonY * 0.64f, w, horizonY * 0.78f)
        lineTo(w, horizonY)
        close()
    }
    drawPath(
        path = nearHill,
        color = if (isCh2) Color(0xFF2E4924) else Color(0xFF3F6628)
    )

    // Distant coconut palms behind the town rooftops (exact match to photo skyline)
    val palmOffsets = listOf(-0.34f, -0.22f, 0.16f, 0.26f, 0.38f)
    for ((idx, off) in palmOffsets.withIndex()) {
        val px = tipX + w * off + parallax * 0.8f
        val py = horizonY * (0.86f - (idx % 2) * 0.04f)
        val ps = 0.22f + (idx % 2) * 0.05f
        drawHorizonPalmSilhouette(px, py, ps, isCh2)
    }

    // Soft daylight haze hugging the far horizon
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFF1F5F9).copy(alpha = if (isCh2) 0.28f else 0.44f),
                Color(0xFFCBD5E1).copy(alpha = 0.18f),
                Color.Transparent
            ),
            center = Offset(tipX, horizonY),
            radius = w * 0.30f
        ),
        topLeft = Offset(tipX - w * 0.30f, horizonY - 26f),
        size = Size(w * 0.60f, 50f)
    )

    // Horizon Landmarks aligned with the curved road vanishing point
    when {
        isCh2 -> {
            val gw = w * (0.12f + progress * 0.08f)
            val gh = horizonY * (0.28f + progress * 0.18f)
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF64748B), Color(0xFF334155))),
                topLeft = Offset(tipX - gw * 0.5f, horizonY - gh),
                size = Size(gw, gh)
            )
            drawRect(
                color = OutbreakRed.copy(alpha = 0.80f),
                topLeft = Offset(tipX - gw * 0.52f, horizonY - gh * 0.18f),
                size = Size(gw * 1.04f, gh * 0.18f)
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(ToxicLime.copy(alpha = 0.60f + 0.15f * sin(time * 4f)), ToxicEmerald.copy(alpha = 0.20f)),
                    center = Offset(tipX, horizonY - gh * 0.45f),
                    radius = gw * 0.5f
                ),
                topLeft = Offset(tipX - gw * 0.20f, horizonY - gh * 0.68f),
                size = Size(gw * 0.40f, gh * 0.50f)
            )
        }
        ch1Seg == 0 -> {
            // Approaching daylight Wizard of Oz High School roof & facade on LEFT horizon
            val sx = tipX - w * 0.17f
            val sw = w * 0.14f
            val sh = horizonY * (0.16f + (progress / 0.25f) * 0.14f)
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFFEF3C7), Color(0xFFCBD5E1))),
                topLeft = Offset(sx - sw * 0.5f, horizonY - sh),
                size = Size(sw, sh)
            )
            drawRect(
                color = OsiasMaleBlue,
                topLeft = Offset(sx - sw * 0.55f, horizonY - sh * 1.18f),
                size = Size(sw * 1.10f, sh * 0.22f)
            )
        }
        ch1Seg == 2 || ch1Seg == 1 -> {
            // Daylight Brick-Pillar & Arched Steel Gate for Kabzat National High School
            val factor = if (ch1Seg == 2) ((progress - 0.75f) / 0.25f).coerceIn(0.25f, 1f) else 0.18f
            val gw = w * (0.14f + 0.20f * factor)
            val gh = horizonY * (0.24f + 0.36f * factor)
            val postW = gw * 0.13f

            val fenceY = horizonY - gh * 0.42f
            drawLine(
                color = Color(0xFF475569),
                start = Offset((tipX - gw * 1.15f).coerceAtLeast(0f), fenceY),
                end = Offset((tipX + gw * 1.15f).coerceAtMost(w), fenceY),
                strokeWidth = 2.4f + factor * 1.4f
            )
            for (p in -6..6) {
                val fx = tipX + p * gw * 0.18f
                if (abs(fx - tipX) > gw * 0.52f) {
                    drawLine(
                        color = Color(0xFF334155),
                        start = Offset(fx, fenceY),
                        end = Offset(fx, horizonY),
                        strokeWidth = 1.5f + factor
                    )
                }
            }

            // Left & right warm terracotta brick gate pillars
            for (side in listOf(-1f, 1f)) {
                val px = if (side < 0f) tipX - gw * 0.5f else tipX + gw * 0.5f - postW
                drawRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFF9A3412), Color(0xFFC2410C), Color(0xFF7C2D12))),
                    topLeft = Offset(px, horizonY - gh),
                    size = Size(postW, gh)
                )
                drawRect(
                    color = Color(0xFFE2E8F0),
                    topLeft = Offset(px - postW * 0.15f, horizonY - gh - 4f),
                    size = Size(postW * 1.3f, 5f)
                )
            }
            // Arched Steel Overhead Gate Beam
            val archPath = Path().apply {
                moveTo(tipX - gw * 0.50f, horizonY - gh * 0.82f)
                quadraticTo(tipX, horizonY - gh * 1.18f, tipX + gw * 0.50f, horizonY - gh * 0.82f)
                lineTo(tipX + gw * 0.50f, horizonY - gh * 0.68f)
                quadraticTo(tipX, horizonY - gh * 1.00f, tipX - gw * 0.50f, horizonY - gh * 0.68f)
                close()
            }
            drawPath(archPath, color = Color(0xFF1D4ED8))
            drawPath(
                archPath,
                color = Color.White.copy(alpha = 0.72f),
                style = Stroke(width = 1.4f + factor)
            )
            if (ch1Seg == 2) {
                val barAreaW = gw - postW * 2f
                for (b in 1..4) {
                    val bx = (tipX - gw * 0.5f + postW) + barAreaW * (b / 5f)
                    drawLine(
                        color = Color(0xFF64748B),
                        start = Offset(bx, horizonY - gh * 0.72f),
                        end = Offset(bx, horizonY),
                        strokeWidth = (1.6f + factor * 1.2f)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawHorizonPalmSilhouette(x: Float, y: Float, s: Float, isCh2: Boolean) {
    val trunkTop = Offset(x - 4f * s, y - 82f * s)
    drawLine(
        color = if (isCh2) Color(0xFF283A21) else Color(0xFF3F5328),
        start = Offset(x, y),
        end = trunkTop,
        strokeWidth = (4.2f * s).coerceAtLeast(1.4f),
        cap = StrokeCap.Round
    )
    val leafColor = if (isCh2) Color(0xFF2D4C22) else Color(0xFF365314)
    for (ang in listOf(-36f, -18f, 0f, 18f, 36f)) {
        val end = Offset(trunkTop.x + ang * s, trunkTop.y + abs(ang) * 0.42f * s + 6f * s)
        val ctrl = Offset(trunkTop.x + ang * 0.5f * s, trunkTop.y - 10f * s)
        val p = Path().apply {
            moveTo(trunkTop.x, trunkTop.y)
            quadraticTo(ctrl.x, ctrl.y, end.x, end.y)
        }
        drawPath(p, color = leafColor, style = Stroke(width = (3.4f * s).coerceAtLeast(1.2f), cap = StrokeCap.Round))
    }
}

private fun buildCurvedSideBandPath(
    w: Float,
    h: Float,
    horizonY: Float,
    curve: RoadCurveState,
    isLeft: Boolean,
    innerMul: Float,
    outerMul: Float?,
    steps: Int = 10
): Path {
    return Path().apply {
        for (i in 0..steps) {
            val z = i / steps.toFloat()
            val y = projectY(z, horizonY, h)
            val cx = roadCenterX(z, curve)
            val hw = halfRoadWidth(z, w)
            val innerX = if (isLeft) cx - hw * innerMul else cx + hw * innerMul
            if (i == 0) moveTo(innerX, y) else lineTo(innerX, y)
        }
        for (i in steps downTo 0) {
            val z = i / steps.toFloat()
            val y = projectY(z, horizonY, h)
            val cx = roadCenterX(z, curve)
            val hw = halfRoadWidth(z, w)
            val outerX = if (outerMul == null) {
                if (isLeft) 0f else w
            } else {
                if (isLeft) cx - hw * outerMul else cx + hw * outerMul
            }
            lineTo(outerX, y)
        }
        close()
    }
}

// =========================================================================
// 3. DAYLIGHT SIDEWALKS, GUTTERS & TROPICAL VERGES (MATCHING PHOTO)
// =========================================================================
internal fun DrawScope.drawRealisticGroundPlanes(
    w: Float,
    h: Float,
    horizonY: Float,
    curve: RoadCurveState,
    isCh2: Boolean,
    ch1Seg: Int,
    progress: Float,
    time: Float
) {
    when {
        isCh2 -> {
            val isBridge = progress in 0.48f..0.78f
            // Wet overcast street shoulders & left concrete sidewalk + right drainage canal
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF475569), Color(0xFF334155))),
                topLeft = Offset(0f, horizonY),
                size = Size(w, h - horizonY)
            )
            val leftSidewalk = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = true, innerMul = 1.03f, outerMul = 1.48f)
            drawPath(leftSidewalk, brush = Brush.verticalGradient(listOf(Color(0xFF94A3B8), Color(0xFF78716C))))

            val rightVerge = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = false, innerMul = 1.03f, outerMul = 1.24f)
            drawPath(rightVerge, brush = Brush.verticalGradient(listOf(Color(0xFF94A3B8), Color(0xFF64748B))))

            val leftWall = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = false, innerMul = 1.22f, outerMul = 1.34f)
            drawPath(leftWall, brush = Brush.verticalGradient(listOf(Color(0xFF64748B), Color(0xFF475569))))

            val canalWater = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = false, innerMul = 1.32f, outerMul = 1.72f)
            drawPath(
                path = canalWater,
                brush = Brush.verticalGradient(listOf(Color(0xFF115E59), Color(0xFF0F766E), Color(0xFF134E4A)))
            )

            val rightWall = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = false, innerMul = 1.70f, outerMul = 1.86f)
            drawPath(rightWall, brush = Brush.verticalGradient(listOf(Color(0xFF64748B), Color(0xFF334155))))

            if (isBridge) {
                val leftWater = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = true, innerMul = 1.14f, outerMul = null)
                drawPath(leftWater, brush = Brush.verticalGradient(listOf(Color(0xFF0F766E), Color(0xFF115E59))))
            }
        }
        ch1Seg == 0 -> {
            // Sunlit Barangay Basketball Court on LEFT + Concrete Sidewalk & Shophouse Strip on RIGHT
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF4D7C0F), Color(0xFF3F6212))),
                topLeft = Offset(0f, horizonY),
                size = Size(w, h - horizonY)
            )
            val courtApron = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = true, innerMul = 1.12f, outerMul = null)
            drawPath(
                path = courtApron,
                brush = Brush.verticalGradient(listOf(Color(0xFF1D4ED8), Color(0xFF1E40AF)))
            )
            val courtPlay = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = true, innerMul = 1.40f, outerMul = 3.2f)
            drawPath(
                path = courtPlay,
                brush = Brush.verticalGradient(listOf(Color(0xFFEA580C), Color(0xFFC2410C)))
            )
            // Raised concrete sidewalks flanking both edges
            val leftWalk = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = true, innerMul = 1.02f, outerMul = 1.16f)
            drawPath(leftWalk, brush = Brush.verticalGradient(listOf(Color(0xFFB8B3AB), Color(0xFFA39E96))))
            val rightWalk = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = false, innerMul = 1.02f, outerMul = 1.50f)
            drawPath(rightWalk, brush = Brush.verticalGradient(listOf(Color(0xFFB8B3AB), Color(0xFF9C968D))))
        }
        ch1Seg == 1 -> {
            // Daylight Tropical Kabacan Rice Fields / Shophouse Verge on LEFT + Concrete Irrigation Canal on RIGHT
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF4D7C0F), Color(0xFF3F6212), Color(0xFF365314))),
                topLeft = Offset(0f, horizonY),
                size = Size(w, h - horizonY)
            )
            val leftWalk = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = true, innerMul = 1.02f, outerMul = 1.32f)
            drawPath(leftWalk, brush = Brush.verticalGradient(listOf(Color(0xFFB5B0A8), Color(0xFF9B958D))))

            // Grassy road-to-canal shoulder
            val roadCanalVerge = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = false, innerMul = 1.03f, outerMul = 1.20f)
            drawPath(roadCanalVerge, brush = Brush.verticalGradient(listOf(Color(0xFF65A30D), Color(0xFF4D7C0F))))

            // Concrete U-Canal Walls (natural weathered concrete in overcast daylight)
            val leftCanalRim = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = false, innerMul = 1.18f, outerMul = 1.24f)
            drawPath(leftCanalRim, brush = Brush.verticalGradient(listOf(Color(0xFFCBD5E1), Color(0xFF94A3B8))))
            val leftInnerWall = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = false, innerMul = 1.23f, outerMul = 1.33f)
            drawPath(leftInnerWall, brush = Brush.verticalGradient(listOf(Color(0xFF64748B), Color(0xFF475569))))

            // Realistic murky tropical irrigation canal water (daylight teal-olive)
            val canalWater = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = false, innerMul = 1.32f, outerMul = 1.72f)
            drawPath(
                path = canalWater,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF0F766E), Color(0xFF14B8A6), Color(0xFF0D9488), Color(0xFF115E59))
                )
            )
            val waterShimmer = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = false, innerMul = 1.40f, outerMul = 1.62f)
            drawPath(waterShimmer, color = Color(0xFF99F6E4).copy(alpha = 0.25f + 0.08f * sin(time * 2.8f)))

            val rightInnerWall = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = false, innerMul = 1.70f, outerMul = 1.82f)
            drawPath(rightInnerWall, brush = Brush.verticalGradient(listOf(Color(0xFF64748B), Color(0xFF475569))))
            val rightCanalRim = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = false, innerMul = 1.80f, outerMul = 1.87f)
            drawPath(rightCanalRim, brush = Brush.verticalGradient(listOf(Color(0xFFCBD5E1), Color(0xFF94A3B8))))

            val farBank = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = false, innerMul = 1.86f, outerMul = null)
            drawPath(farBank, brush = Brush.verticalGradient(listOf(Color(0xFF4D7C0F), Color(0xFF365314))))
        }
        else -> {
            // Mapanao Street & Town Center: Concrete Sidewalks + Shophouse Verandas on BOTH Sides!
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF78716C), Color(0xFF57534E))),
                topLeft = Offset(0f, horizonY),
                size = Size(w, h - horizonY)
            )
            val leftWalk = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = true, innerMul = 1.02f, outerMul = 1.56f)
            val rightWalk = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = false, innerMul = 1.02f, outerMul = 1.56f)
            drawPath(leftWalk, brush = Brush.verticalGradient(listOf(Color(0xFFBEB9B1), Color(0xFFA19B92))))
            drawPath(rightWalk, brush = Brush.verticalGradient(listOf(Color(0xFFBEB9B1), Color(0xFFA19B92))))
        }
    }
}

// =========================================================================
// 4. REALISTIC CONCRETE SLAB ROAD + DASHED YELLOW CENTER LINE + WHITE EDGES
// =========================================================================
internal fun DrawScope.drawPerspectiveAsphaltRoad(
    w: Float,
    h: Float,
    horizonY: Float,
    curve: RoadCurveState,
    isCh2: Boolean,
    ch1Seg: Int,
    playerLane: Int,
    scroll: Float
) {
    val steps = 22
    val isSharpTurn = abs(curve.turnDir) > 0.65f
    for (sIdx in 0 until steps) {
        val z0 = sIdx / steps.toFloat()
        val z1 = (sIdx + 1) / steps.toFloat()
        val y0 = projectY(z0, horizonY, h)
        val y1 = projectY(z1, horizonY, h) + 1f
        val cx0 = roadCenterX(z0, curve)
        val cx1 = roadCenterX(z1, curve)
        val hw0 = halfRoadWidth(z0, w)
        val hw1 = halfRoadWidth(z1, w)
        val zMid = (z0 + z1) * 0.5f

        val roadSlice = Path().apply {
            moveTo(cx0 - hw0, y0)
            lineTo(cx0 + hw0, y0)
            lineTo(cx1 + hw1, y1)
            lineTo(cx1 - hw1, y1)
            close()
        }

        // Weathered warm grey poured concrete blocks (exact match to uploaded photo)
        val baseSlab = if (isCh2) Color(0xFF8C929A) else Color(0xFFC2BAB0)
        val farFog = if (isCh2) Color(0xFF9EA9B4) else Color(0xFFC7CCD1)
        val sliceColor = lerpColor(farFog, baseSlab, depthCurve(zMid))
        drawPath(path = roadSlice, color = sliceColor)

        // Subtle tire-track wear along both lanes
        for (rut in listOf(-0.46f, 0.46f)) {
            drawLine(
                color = Color(0xFF6B655E).copy(alpha = 0.14f * z1),
                start = Offset(cx0 + hw0 * rut, y0),
                end = Offset(cx1 + hw1 * rut, y1),
                strokeWidth = (14f * z1).coerceAtLeast(1.5f)
            )
        }

        // Subtle center concrete longitudinal joint seam
        drawLine(
            color = Color(0xFF57534E).copy(alpha = 0.42f * z1.coerceIn(0.25f, 1f)),
            start = Offset(cx0, y0),
            end = Offset(cx1, y1),
            strokeWidth = (2.0f * z1).coerceAtLeast(0.8f)
        )

        // Crisp Painted White Shoulder Edge Lines (matching uploaded photo)
        val edgeLineColor = if (isSharpTurn) HazardGold else Color(0xFFF8FAFC)
        drawLine(
            color = edgeLineColor.copy(alpha = 0.86f * z1.coerceIn(0.30f, 1f)),
            start = Offset(cx0 - hw0 * 0.90f, y0),
            end = Offset(cx1 - hw1 * 0.90f, y1),
            strokeWidth = (4.2f * z1).coerceAtLeast(1.2f)
        )
        drawLine(
            color = edgeLineColor.copy(alpha = 0.86f * z1.coerceIn(0.30f, 1f)),
            start = Offset(cx0 + hw0 * 0.90f, y0),
            end = Offset(cx1 + hw1 * 0.90f, y1),
            strokeWidth = (4.2f * z1).coerceAtLeast(1.2f)
        )

        // Very subtle active lane guidance
        val activeNorm = laneNorm(playerLane)
        val lOff = activeNorm - 0.33f
        val rOff = activeNorm + 0.33f
        val laneSlice = Path().apply {
            moveTo(cx0 + hw0 * lOff, y0)
            lineTo(cx0 + hw0 * rOff, y0)
            lineTo(cx1 + hw1 * rOff, y1)
            lineTo(cx1 + hw1 * lOff, y1)
            close()
        }
        drawPath(laneSlice, color = Color.White.copy(alpha = 0.04f * z1))

        // Concrete Drainage Gutter + Raised Light-Grey Concrete Sidewalk Curb on both edges
        val gutterW0 = hw0 * 0.045f
        val gutterW1 = hw1 * 0.045f
        val curbW0 = hw0 * 0.085f
        val curbW1 = hw1 * 0.085f
        for (side in listOf(-1f, 1f)) {
            val edge0 = cx0 + side * hw0
            val edge1 = cx1 + side * hw1
            // Dark concrete gutter depression
            val gutter = Path().apply {
                moveTo(edge0 - side * gutterW0, y0)
                lineTo(edge0, y0)
                lineTo(edge1, y1)
                lineTo(edge1 - side * gutterW1, y1)
                close()
            }
            drawPath(gutter, color = Color(0xFF78716C).copy(alpha = 0.45f * z1.coerceIn(0.35f, 1f)))

            // Raised concrete curb bevel
            val curbTop = Path().apply {
                moveTo(edge0, y0)
                lineTo(edge0 + side * curbW0, y0)
                lineTo(edge1 + side * curbW1, y1)
                lineTo(edge1, y1)
                close()
            }
            drawPath(
                curbTop,
                color = lerpColor(Color(0xFF9CA3AF), Color(0xFFD6D3D1), depthCurve(zMid) * 0.85f)
            )
            // Vertical curb shadow drop
            drawLine(
                color = Color(0xFF44403C).copy(alpha = 0.52f * z1.coerceIn(0.35f, 1f)),
                start = Offset(edge0, y0),
                end = Offset(edge1, y1),
                strokeWidth = (2.6f * z1).coerceAtLeast(0.8f)
            )
        }
    }

    // Scrolling Concrete Slab Transverse Expansion Joints, Dashed Yellow Center Stripes & Aggregate Speckles
    val jointStep = 1f / 9f
    val baseJoint = (scroll / jointStep).toInt()
    val fracJoint = scroll - baseJoint * jointStep
    for (row in 0..9) {
        val rz = (row * jointStep + fracJoint).coerceIn(0.03f, 1.0f)
        val rzEnd = (rz + jointStep * 0.48f).coerceIn(0.05f, 1.04f)
        val worldRow = ((row - baseJoint) % 64 + 64) % 64
        val ry = projectY(rz, horizonY, h)
        val ryEnd = projectY(rzEnd, horizonY, h)
        val rCx = roadCenterX(rz, curve)
        val rCxEnd = roadCenterX(rzEnd, curve)
        val rHw = halfRoadWidth(rz, w)
        val rs = scaleAt(rz)

        // Concrete slab transverse expansion joint line
        drawLine(
            color = Color(0xFF57534E).copy(alpha = 0.55f * rz.coerceIn(0.28f, 1f)),
            start = Offset(rCx - rHw * 0.94f, ry),
            end = Offset(rCx + rHw * 0.94f, ry),
            strokeWidth = (2.4f * rs).coerceAtLeast(0.9f)
        )
        drawLine(
            color = Color(0xFFE7E5E4).copy(alpha = 0.34f * rz),
            start = Offset(rCx - rHw * 0.90f, ry + 1.6f * rs),
            end = Offset(rCx + rHw * 0.90f, ry + 1.6f * rs),
            strokeWidth = (1.2f * rs).coerceAtLeast(0.5f)
        )

        // ICONIC DASHED YELLOW HIGHWAY CENTER LINE (exact match to uploaded photo!)
        val halfYellow0 = (5.2f * rs).coerceAtLeast(1.4f)
        val halfYellow1 = (5.2f * scaleAt(rzEnd)).coerceAtLeast(1.6f)
        val yellowDash = Path().apply {
            moveTo(rCx - halfYellow0, ry)
            lineTo(rCx + halfYellow0, ry)
            lineTo(rCxEnd + halfYellow1, ryEnd)
            lineTo(rCxEnd - halfYellow1, ryEnd)
            close()
        }
        drawPath(
            path = yellowDash,
            color = Color(0xFFEAB308).copy(alpha = (0.88f * rz.coerceIn(0.32f, 1f)))
        )

        // Rough poured concrete aggregate texture speckles near foreground
        if (row >= 1) {
            for (g in 0..6) {
                val laneJitter = (((worldRow * 31 + g * 17) % 19) - 9) / 10f
                val gx = rCx + laneJitter * rHw * 0.84f
                val gy = ry - (g % 3) * 7f * rs
                drawCircle(
                    color = if ((worldRow + g) % 2 == 0) {
                        Color(0xFFE7E5E4).copy(alpha = 0.24f * rz)
                    } else {
                        Color(0xFF57534E).copy(alpha = 0.22f * rz)
                    },
                    radius = (1.7f + (g % 2) * 0.9f) * rs,
                    center = Offset(gx, gy)
                )
            }
        }
    }
}

// =========================================================================
// 5. FILIPINO TOWN STREET SCENERY: SHOPHOUSES, AWNINGS, TRICYCLES & WIRES
// =========================================================================
internal fun DrawScope.drawCurvedRoadsideScenery(
    w: Float,
    h: Float,
    horizonY: Float,
    curve: RoadCurveState,
    isCh2: Boolean,
    ch1Seg: Int,
    progress: Float,
    scroll: Float
) {
    val isBridge = isCh2 && progress in 0.48f..0.78f
    val slotStep = 1f / 9f
    val baseStep = (scroll / slotStep).toInt()
    val frac = scroll - baseStep * slotStep
    var prevPoleRight: Offset? = null
    var prevPoleLeft: Offset? = null

    for (i in 0..8) {
        val z = (i * slotStep + frac).coerceIn(0f, 1.0f)
        val worldId = ((i - baseStep) % 120 + 120) % 120
        val y = projectY(z, horizonY, h)
        val roadCx = roadCenterX(z, curve)
        val halfW = halfRoadWidth(z, w)
        val s = scaleAt(z)

        val leftEdge = roadCx - halfW
        val rightEdge = roadCx + halfW
        val leftPropX = roadCx - halfW * 1.42f
        val rightPropX = roadCx + halfW * 1.42f

        if (abs(curve.turnDir) > 0.68f && worldId % 2 == 1) {
            val isLeftCurve = curve.turnDir < 0f
            val signX = if (isLeftCurve) rightEdge + 18f * s else leftEdge - 18f * s
            drawCurveChevronSign(signX, y, s, pointLeft = isLeftCurve)
        }

        when {
            isCh2 -> {
                if (isBridge) {
                    drawBridgeGuardrailPost(leftEdge - 12f * s, y, s)
                    drawBridgeGuardrailPost(rightEdge + 12f * s, y, s)
                } else {
                    drawFilipinoSariSariShophouse(
                        innerEdgeX = leftEdge - halfW * 0.16f,
                        baseY = y,
                        s = s,
                        isLeft = true,
                        seed = worldId,
                        isRainy = true
                    )
                    drawCanalCurrentDetails(
                        canalStartX = rightEdge + halfW * 0.34f,
                        canalSpan = halfW * 0.34f,
                        y = y,
                        s = s,
                        seed = worldId
                    )
                    if (worldId % 3 == 0 && z > 0.12f) {
                        drawFilipinoTricycle(
                            x = leftEdge + halfW * 0.12f,
                            baseY = y,
                            s = s * 0.92f,
                            seed = worldId
                        )
                    }
                }
                val poleTop = drawConcreteUtilityPole(
                    baseX = rightEdge + halfW * 0.22f,
                    baseY = y,
                    s = s
                )
                prevPoleRight?.let { prev ->
                    if (z > 0.10f) drawMultiSaggingWires(prev, poleTop, s)
                }
                prevPoleRight = poleTop
            }
            ch1Seg == 0 -> {
                // Left: Barangay Basketball Court + trees
                drawLine(
                    color = Color.White.copy(alpha = 0.72f),
                    start = Offset((leftPropX - 66f * s).coerceAtLeast(0f), y),
                    end = Offset(leftEdge - 16f * s, y),
                    strokeWidth = (2.8f * s).coerceAtLeast(1f)
                )
                drawLine(
                    color = Color(0xFF94A3B8),
                    start = Offset(leftEdge - 16f * s, y),
                    end = Offset(leftEdge - 16f * s, y - 34f * s),
                    strokeWidth = (3.0f * s).coerceAtLeast(1.2f)
                )
                if (worldId % 3 == 0) {
                    drawRealisticBasketballHoop(leftPropX - 24f * s, y, s)
                } else if (worldId % 3 == 1) {
                    drawRealisticBleachers(leftPropX - 48f * s, y, s)
                }

                // Right: Authentic Filipino Sari-Sari Shophouses, parked motorcycles/tricycles & utility poles!
                drawFilipinoSariSariShophouse(
                    innerEdgeX = rightEdge + halfW * 0.18f,
                    baseY = y,
                    s = s,
                    isLeft = false,
                    seed = worldId + 2,
                    isRainy = false
                )
                if (worldId % 3 == 1 && z > 0.14f) {
                    drawFilipinoTricycle(
                        x = rightEdge - halfW * 0.12f,
                        baseY = y,
                        s = s * 0.90f,
                        seed = worldId
                    )
                } else if (worldId % 2 == 0 && z > 0.18f) {
                    drawParkedMotorcycle(rightEdge + halfW * 0.08f, y, s, facingLeft = true)
                }
                if (worldId % 2 == 0) {
                    val poleTop = drawConcreteUtilityPole(rightEdge + halfW * 0.12f, y, s)
                    prevPoleRight?.let { prev ->
                        if (z > 0.10f) drawMultiSaggingWires(prev, poleTop, s)
                    }
                    prevPoleRight = poleTop
                }
            }
            ch1Seg == 1 -> {
                // Right: Concrete U-Canal water ripples + far-bank trees & utility poles
                drawEmbankmentFoliageTuft(rightEdge + halfW * 0.10f, y, s, isLeft = false, isCh2 = false)
                drawCanalCurrentDetails(
                    canalStartX = rightEdge + halfW * 0.34f,
                    canalSpan = halfW * 0.34f,
                    y = y,
                    s = s,
                    seed = worldId
                )
                drawEmbankmentFoliageTuft(rightEdge + halfW * 1.94f, y, s, isLeft = false, isCh2 = false)

                if (worldId % 2 == 0) {
                    val poleTop = drawConcreteUtilityPole(rightEdge + halfW * 1.92f, y, s)
                    prevPoleRight?.let { prev ->
                        if (z > 0.10f) drawMultiSaggingWires(prev, poleTop, s)
                    }
                    prevPoleRight = poleTop
                }

                // Left: Rural Sari-Sari Stalls, Tropical Palms, & Philippine Tricycles along the road
                if (worldId % 2 == 0) {
                    drawFilipinoSariSariShophouse(
                        innerEdgeX = leftEdge - halfW * 0.22f,
                        baseY = y,
                        s = s,
                        isLeft = true,
                        seed = worldId + 5,
                        isRainy = false
                    )
                } else {
                    drawRealisticNipaHut(leftEdge - halfW * 0.72f, y, s)
                }
                if (worldId % 3 == 2 && z > 0.15f) {
                    drawFilipinoTricycle(
                        x = leftEdge + halfW * 0.14f,
                        baseY = y,
                        s = s * 0.90f,
                        seed = worldId
                    )
                }
                if (worldId % 2 == 1) {
                    drawRealisticCoconutPalm(leftPropX - 20f * s, y, s, worldId)
                }
            }
            else -> {
                // Mapanao Street & Main Town Corridor: Dense Filipino Shophouses on BOTH Sides matching the uploaded photo!
                drawFilipinoSariSariShophouse(
                    innerEdgeX = leftEdge - halfW * 0.16f,
                    baseY = y,
                    s = s,
                    isLeft = true,
                    seed = worldId,
                    isRainy = false
                )
                drawFilipinoSariSariShophouse(
                    innerEdgeX = rightEdge + halfW * 0.16f,
                    baseY = y,
                    s = s,
                    isLeft = false,
                    seed = worldId + 1,
                    isRainy = false
                )

                // Parked Tricycles & Commuter Motorcycles along the curb & shoulder (just like photo)
                if (worldId % 3 == 0 && z > 0.12f) {
                    drawFilipinoTricycle(
                        x = rightEdge - halfW * 0.18f,
                        baseY = y,
                        s = s * 0.90f,
                        seed = worldId
                    )
                } else if (worldId % 3 == 1 && z > 0.12f) {
                    drawFilipinoTricycle(
                        x = leftEdge + halfW * 0.20f,
                        baseY = y,
                        s = s * 0.88f,
                        seed = worldId + 2
                    )
                }
                if (worldId % 2 == 0 && z > 0.16f) {
                    drawParkedMotorcycle(leftEdge - halfW * 0.08f, y, s, facingLeft = false)
                } else if (z > 0.16f) {
                    drawParkedMotorcycle(rightEdge + halfW * 0.08f, y, s, facingLeft = true)
                }

                // Concrete Utility Poles on BOTH sidewalks with sagging & cross-street overhead cables
                if (worldId % 2 == 0) {
                    val poleLeft = drawConcreteUtilityPole(leftEdge - halfW * 0.12f, y, s)
                    val poleRight = drawConcreteUtilityPole(rightEdge + halfW * 0.12f, y, s)
                    prevPoleLeft?.let { prev ->
                        if (z > 0.10f) drawMultiSaggingWires(prev, poleLeft, s)
                    }
                    prevPoleRight?.let { prev ->
                        if (z > 0.10f) drawMultiSaggingWires(prev, poleRight, s)
                    }
                    if (z > 0.16f) {
                        // Cross-street cable span
                        drawMultiSaggingWires(poleLeft, poleRight, s * 0.85f)
                    }
                    prevPoleLeft = poleLeft
                    prevPoleRight = poleRight
                }
            }
        }
    }

    // Wizard of Oz High School DepEd Building on LEFT (around 15s / 21.4%)
    if (!isCh2 && progress in 0.14f..0.30f) {
        val cornerZ = ((progress - 0.14f) / 0.16f).coerceIn(0.06f, 0.72f)
        val cornerY = projectY(cornerZ, horizonY, h)
        val cornerRoadCx = roadCenterX(cornerZ, curve)
        val cornerHalfW = halfRoadWidth(cornerZ, w)
        val cornerScale = scaleAt(cornerZ) * 1.45f
        drawRealisticWizardOfOzHighSchool(
            innerEdgeX = cornerRoadCx - cornerHalfW * 1.28f,
            baseY = cornerY,
            s = cornerScale
        )
    }

    // Right Turn Junction Sign onto Mapanao Street (around 55s / 78.6%)
    if (!isCh2 && progress in 0.71f..0.83f) {
        val turnZ = ((progress - 0.71f) / 0.12f).coerceIn(0.08f, 0.68f)
        val turnY = projectY(turnZ, horizonY, h)
        val turnRoadCx = roadCenterX(turnZ, curve)
        val turnHalfW = halfRoadWidth(turnZ, w)
        val turnScale = scaleAt(turnZ)
        drawRealisticTurnSign(
            baseX = turnRoadCx + turnHalfW * 1.20f,
            baseY = turnY,
            s = turnScale
        )
    }
}

// Soft natural overcast road horizon mist (replaces neon cyan glow)
internal fun DrawScope.drawVolumetricRoadMist(
    w: Float,
    h: Float,
    horizonY: Float,
    curve: RoadCurveState,
    isCh2: Boolean,
    time: Float
) {
    val layers = if (isCh2) 3 else 2
    for (layer in 0 until layers) {
        val z = 0.05f + layer * 0.09f
        val y = projectY(z, horizonY, h)
        val cx = roadCenterX(z, curve)
        val hw = halfRoadWidth(z, w)
        val sway = sin(time * (0.65f + layer * 0.15f) + layer * 1.2f) * hw * 0.22f
        val fogW = hw * (3.2f - layer * 0.25f)
        val fogH = (20f + layer * 9f) * scaleAt(z)
        val mistCenter = Offset(cx + sway, y - fogH * 0.35f)
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    (if (isCh2) Color(0xFF94A3B8) else Color(0xFFE2E8F0)).copy(alpha = if (isCh2) 0.18f else 0.14f),
                    Color.Transparent
                ),
                center = mistCenter,
                radius = fogW * 0.55f
            ),
            topLeft = Offset(mistCenter.x - fogW * 0.55f, mistCenter.y - fogH * 0.65f),
            size = Size(fogW * 1.1f, fogH * 1.3f)
        )
    }
}

// =========================================================================
// AUTHENTIC FILIPINO SARI-SARI / PANADERIA SHOPHOUSE (MATCHING UPLOADED PHOTO)
// =========================================================================
private fun DrawScope.drawFilipinoSariSariShophouse(
    innerEdgeX: Float,
    baseY: Float,
    s: Float,
    isLeft: Boolean,
    seed: Int,
    isRainy: Boolean
) {
    // Palette directly sampled from the uploaded Philippine provincial street photo:
    // weathered grey cement, mint green, warm cream, off-white, muted beige
    val wallPalettes = listOf(
        Color(0xFF9CA3AF), // weathered grey raw concrete
        Color(0xFF4ADE80), // mint green concrete storefront
        Color(0xFFFEF3C7), // warm cream plaster
        Color(0xFFE5E7EB), // off-white concrete
        Color(0xFFCBD5E1)  // cool pale concrete
    )
    val baseWall = wallPalettes[seed % wallPalettes.size]
    val wallColor = if (isRainy) lerpColor(baseWall, Color(0xFF475569), 0.25f) else baseWall
    val sideWallColor = lerpColor(wallColor, Color(0xFF334155), 0.22f)

    val isTwoStory = seed % 3 != 1
    val shopW = (if (isTwoStory) 164f else 148f) * s
    val shopH = (if (isTwoStory) 152f else 96f) * s
    val depthX = 48f * s
    val depthRise = (if (isTwoStory) 24f else 18f) * s

    val inward = if (isLeft) 1f else -1f
    val outerX = if (isLeft) innerEdgeX - shopW else innerEdgeX + shopW
    val top = baseY - shopH
    val farInnerX = innerEdgeX + inward * depthX
    val farBaseY = baseY - depthRise
    val farTop = farBaseY - shopH * 0.86f
    val frontLeft = minOf(outerX, innerEdgeX)

    // 1. Soft daylight building shadow on concrete sidewalk
    drawOval(
        color = Color.Black.copy(alpha = 0.20f),
        topLeft = Offset(minOf(outerX, farInnerX) - 6f * s, farBaseY - 6f * s),
        size = Size(shopW + depthX + 12f * s, depthRise + 14f * s)
    )

    // 2. 3D Road-Facing Side Facade (visible receding along the street)
    val sideWall = Path().apply {
        moveTo(innerEdgeX, baseY)
        lineTo(farInnerX, farBaseY)
        lineTo(farInnerX, farTop)
        lineTo(innerEdgeX, top)
        close()
    }
    drawPath(
        path = sideWall,
        brush = Brush.verticalGradient(listOf(sideWallColor, lerpColor(sideWallColor, Color(0xFF1F2937), 0.22f)))
    )

    // 3. Front Wall facing camera
    drawRect(
        brush = Brush.verticalGradient(listOf(wallColor, lerpColor(wallColor, Color(0xFF6B7280), 0.16f))),
        topLeft = Offset(frontLeft, top),
        size = Size(shopW, shopH)
    )

    // Tropical rain-stain weathering streaks under upper concrete ledges
    for (st in 0..3) {
        val sx = frontLeft + shopW * (0.14f + st * 0.24f)
        drawRect(
            color = Color(0xFF374151).copy(alpha = 0.14f),
            topLeft = Offset(sx, top + 6f * s),
            size = Size(9f * s, shopH * 0.36f)
        )
    }

    // 4. Slanted Corrugated Galvanized Iron (Yero) Roof on Top
    val yeroBase = if (seed % 2 == 0) Color(0xFF78716C) else Color(0xFF9A3412)
    val roofH = 26f * s
    val frontRoof = Path().apply {
        moveTo(frontLeft - 6f * s, top + 2f * s)
        lineTo(frontLeft + shopW * 0.15f, top - roofH)
        lineTo(frontLeft + shopW + 6f * s, top - roofH * 0.4f)
        lineTo(frontLeft + shopW + 8f * s, top + 2f * s)
        close()
    }
    drawPath(frontRoof, brush = Brush.verticalGradient(listOf(lerpColor(yeroBase, Color.White, 0.22f), yeroBase)))

    // 5. Second-story wooden/capiz windows & hanging laundry/railings (if 2-story)
    if (isTwoStory) {
        val winY = top + 18f * s
        for (wx in listOf(0.16f, 0.58f)) {
            drawRect(
                color = Color(0xFF3F2312),
                topLeft = Offset(frontLeft + shopW * wx, winY),
                size = Size(shopW * 0.24f, 28f * s)
            )
            drawRect(
                color = Color(0xFF94A3B8).copy(alpha = 0.45f),
                topLeft = Offset(frontLeft + shopW * wx + 2f * s, winY + 2f * s),
                size = Size(shopW * 0.24f - 4f * s, 24f * s),
                style = Stroke((1.2f * s).coerceAtLeast(0.7f))
            )
        }
        // Horizontal concrete balcony ledge
        drawRect(
            color = Color(0xFF6B7280),
            topLeft = Offset(frontLeft - 2f * s, top + shopH * 0.46f),
            size = Size(shopW + 4f * s, 6f * s)
        )
    }

    // 6. Storefront Signage Banner (SARI-SARI STORE / PANADERIA / LOAD • GCASH / BAKERY)
    val signTop = baseY - 82f * s
    val signType = seed % 4
    when (signType) {
        0 -> { // Black banner with yellow text: "SARI-SARI STORE"
            drawRect(
                color = Color(0xFF18181B),
                topLeft = Offset(innerEdgeX - (if (isLeft) shopW * 0.85f else -2f * s), signTop),
                size = Size(shopW * 0.82f, 16f * s)
            )
            if (s > 0.45f) {
                drawContext.canvas.nativeCanvas.drawText(
                    "SARI-SARI STORE",
                    (innerEdgeX - (if (isLeft) shopW * 0.44f else -shopW * 0.43f)),
                    signTop + 12f * s,
                    Paint().apply {
                        color = Color(0xFFFACC15).toArgb()
                        textSize = (10.5f * s).coerceAtLeast(6f)
                        textAlign = Paint.Align.CENTER
                        typeface = Typeface.DEFAULT_BOLD
                    }
                )
            }
        }
        1 -> { // Blue banner: "LOAD • GCASH"
            drawRect(
                color = Color(0xFF1D4ED8),
                topLeft = Offset(innerEdgeX - (if (isLeft) shopW * 0.85f else -2f * s), signTop),
                size = Size(shopW * 0.82f, 16f * s)
            )
            if (s > 0.45f) {
                drawContext.canvas.nativeCanvas.drawText(
                    "LOAD • GCASH",
                    (innerEdgeX - (if (isLeft) shopW * 0.44f else -shopW * 0.43f)),
                    signTop + 12f * s,
                    Paint().apply {
                        color = Color.White.toArgb()
                        textSize = (10f * s).coerceAtLeast(6f)
                        textAlign = Paint.Align.CENTER
                        typeface = Typeface.DEFAULT_BOLD
                    }
                )
            }
        }
        2 -> { // White signboard: "PANADERIA - BAKERY"
            drawRect(
                color = Color.White,
                topLeft = Offset(innerEdgeX - (if (isLeft) shopW * 0.85f else -2f * s), signTop),
                size = Size(shopW * 0.82f, 17f * s)
            )
            drawRect(
                color = Color(0xFF7F1D1D),
                topLeft = Offset(innerEdgeX - (if (isLeft) shopW * 0.85f else -2f * s), signTop),
                size = Size(shopW * 0.82f, 17f * s),
                style = Stroke((1.4f * s).coerceAtLeast(0.8f))
            )
            if (s > 0.45f) {
                drawContext.canvas.nativeCanvas.drawText(
                    "PANADERIA BAKERY",
                    (innerEdgeX - (if (isLeft) shopW * 0.44f else -shopW * 0.43f)),
                    signTop + 12.5f * s,
                    Paint().apply {
                        color = Color(0xFF7F1D1D).toArgb()
                        textSize = (9.2f * s).coerceAtLeast(6f)
                        textAlign = Paint.Align.CENTER
                        typeface = Typeface.DEFAULT_BOLD
                    }
                )
            }
        }
        else -> { // White fascia sign: "BAKERY • CAKE & BREAD"
            drawRect(
                color = Color(0xFFF8FAFC),
                topLeft = Offset(innerEdgeX - (if (isLeft) shopW * 0.85f else -2f * s), signTop),
                size = Size(shopW * 0.82f, 16f * s)
            )
            if (s > 0.45f) {
                drawContext.canvas.nativeCanvas.drawText(
                    "CAKE & BREAD",
                    (innerEdgeX - (if (isLeft) shopW * 0.44f else -shopW * 0.43f)),
                    signTop + 12f * s,
                    Paint().apply {
                        color = Color(0xFF1E293B).toArgb()
                        textSize = (9.8f * s).coerceAtLeast(6f)
                        textAlign = Paint.Align.CENTER
                        typeface = Typeface.DEFAULT_BOLD
                    }
                )
            }
        }
    }

    // 7. Storefront Awning jutting toward sidewalk: alternating Yero tin OR Blue / Red-Orange Trapal Tarpaulin!
    val awningTopY = baseY - 62f * s
    val awningBotY = baseY - 46f * s
    val awningExtend = 26f * s
    val awningPath = Path().apply {
        moveTo(innerEdgeX, awningTopY)
        lineTo(farInnerX, awningTopY - depthRise * 0.45f)
        lineTo(farInnerX + inward * awningExtend * 0.85f, awningBotY - depthRise * 0.45f)
        lineTo(innerEdgeX + inward * awningExtend, awningBotY)
        close()
    }
    val awningColor = when (seed % 4) {
        0 -> Color(0xFF1D4ED8) // Bright Philippine blue trapal tarp
        1 -> Color(0xFFDC2626) // Bright red-orange trapal tarp
        2 -> Color(0xFF78716C) // Corrugated yero tin awning
        else -> Color(0xFFEA580C) // Orange tarpaulin awning
    }
    drawPath(awningPath, color = awningColor)
    drawPath(
        awningPath,
        color = Color.Black.copy(alpha = 0.22f),
        style = Stroke((1.2f * s).coerceAtLeast(0.7f))
    )

    // 8. Hanging Colorful Snack Sachets under the Awning (Sari-Sari signature!)
    if (seed % 2 == 0) {
        val sachetColors = listOf(Color(0xFFEF4444), Color(0xFFFACC15), Color(0xFF3B82F6), Color(0xFF22C55E), Color(0xFFF97316))
        for (strip in 0..4) {
            val sx = innerEdgeX + inward * (6f + strip * 4.5f) * s
            val sy = awningBotY + 2f * s
            for (pkt in 0..2) {
                drawRect(
                    color = sachetColors[(strip + pkt + seed) % sachetColors.size],
                    topLeft = Offset(sx - 2f * s, sy + pkt * 5f * s),
                    size = Size(4f * s, 4.2f * s)
                )
            }
        }
    }

    // 9. Sidewalk Merch Props (Bakery Bread Case OR Fruit/Vegetable Basket Stand + Potted Plants)
    if (signType == 2 || signType == 3) {
        // Illuminated warm glass bakery bread case on sidewalk
        val caseX = if (isLeft) innerEdgeX - 24f * s else innerEdgeX + 4f * s
        drawRect(
            color = Color(0xFFFEF9C3),
            topLeft = Offset(caseX, baseY - 34f * s),
            size = Size(20f * s, 30f * s)
        )
        drawRect(
            color = Color(0xFF94A3B8),
            topLeft = Offset(caseX, baseY - 34f * s),
            size = Size(20f * s, 30f * s),
            style = Stroke((1.4f * s).coerceAtLeast(0.8f))
        )
        for (shelf in 0..2) {
            drawRect(
                color = Color(0xFFD97706),
                topLeft = Offset(caseX + 2.5f * s, baseY - 30f * s + shelf * 9f * s),
                size = Size(15f * s, 5f * s)
            )
        }
    } else {
        // Wooden sari-sari fruit & produce stand (yellow bananas, red tomatoes, green veggies)
        val standX = if (isLeft) innerEdgeX - 28f * s else innerEdgeX + 4f * s
        drawRect(
            color = Color(0xFF78350F),
            topLeft = Offset(standX, baseY - 18f * s),
            size = Size(24f * s, 18f * s)
        )
        drawOval(
            color = Color(0xFFFACC15), // bananas
            topLeft = Offset(standX + 2f * s, baseY - 22f * s),
            size = Size(9f * s, 6f * s)
        )
        drawOval(
            color = Color(0xFFEF4444), // tomatoes / apples
            topLeft = Offset(standX + 12f * s, baseY - 22f * s),
            size = Size(9f * s, 6f * s)
        )
    }

    // Potted green sidewalk plant near doorway
    val potX = innerEdgeX + inward * 6f * s
    drawRect(
        color = Color(0xFF78350F),
        topLeft = Offset(potX - 4f * s, baseY - 9f * s),
        size = Size(8f * s, 9f * s)
    )
    drawCircle(
        color = Color(0xFF15803D),
        radius = 7f * s,
        center = Offset(potX, baseY - 14f * s)
    )
}

// =========================================================================
// AUTHENTIC PHILIPPINE TRICYCLE & COMMUTER MOTORCYCLE (MATCHING PHOTO)
// =========================================================================
private fun DrawScope.drawFilipinoTricycle(
    x: Float,
    baseY: Float,
    s: Float,
    seed: Int
) {
    val cabColor = when (seed % 3) {
        0 -> Color(0xFFEAB308) // Yellow cab
        1 -> Color(0xFF22C55E) // Green cab
        else -> Color(0xFF2563EB) // Blue cab
    }
    // Ground contact shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.28f),
        topLeft = Offset(x - 24f * s, baseY - 4f * s),
        size = Size(48f * s, 9f * s)
    )
    // Left motorcycle rear wheel + frame
    drawRoundRect(
        color = Color(0xFF18181B),
        topLeft = Offset(x - 18f * s, baseY - 15f * s),
        size = Size(6.5f * s, 15f * s),
        cornerRadius = CornerRadius(2.5f * s, 2.5f * s)
    )
    drawRect(
        color = Color(0xFF334155),
        topLeft = Offset(x - 19f * s, baseY - 27f * s),
        size = Size(9f * s, 12f * s)
    )
    // Right passenger sidecar cab
    drawRoundRect(
        color = cabColor,
        topLeft = Offset(x - 6f * s, baseY - 30f * s),
        size = Size(24f * s, 24f * s),
        cornerRadius = CornerRadius(3f * s, 3f * s)
    )
    // Black waterproof canopy top
    drawRoundRect(
        color = Color(0xFF1F2937),
        topLeft = Offset(x - 7f * s, baseY - 34f * s),
        size = Size(26f * s, 10f * s),
        cornerRadius = CornerRadius(3f * s, 3f * s)
    )
    // Rear sidecar window + tail lights
    drawRect(
        color = Color(0xFFBAE6FD),
        topLeft = Offset(x - 1f * s, baseY - 29f * s),
        size = Size(14f * s, 6f * s)
    )
    drawCircle(
        color = Color(0xFFDC2626),
        radius = 2.2f * s,
        center = Offset(x - 2f * s, baseY - 11f * s)
    )
    drawCircle(
        color = Color(0xFFDC2626),
        radius = 2.2f * s,
        center = Offset(x + 14f * s, baseY - 11f * s)
    )
    // Sidecar wheel
    drawRoundRect(
        color = Color(0xFF18181B),
        topLeft = Offset(x + 11f * s, baseY - 12f * s),
        size = Size(5.5f * s, 12f * s),
        cornerRadius = CornerRadius(2f * s, 2f * s)
    )
}

private fun DrawScope.drawParkedMotorcycle(x: Float, baseY: Float, s: Float, facingLeft: Boolean) {
    val dir = if (facingLeft) -1f else 1f
    drawOval(
        color = Color.Black.copy(alpha = 0.25f),
        topLeft = Offset(x - 11f * s, baseY - 3f * s),
        size = Size(22f * s, 6f * s)
    )
    drawRoundRect(
        color = Color(0xFF111827),
        topLeft = Offset(x - 3f * s, baseY - 14f * s),
        size = Size(6f * s, 14f * s),
        cornerRadius = CornerRadius(2f * s, 2f * s)
    )
    drawRoundRect(
        color = Color(0xFF334155),
        topLeft = Offset(x - 5f * s, baseY - 24f * s),
        size = Size(10f * s, 12f * s),
        cornerRadius = CornerRadius(3f * s, 3f * s)
    )
    // Handlebars
    drawLine(
        color = Color(0xFF94A3B8),
        start = Offset(x - 6f * s, baseY - 26f * s),
        end = Offset(x + 6f * s, baseY - 26f * s),
        strokeWidth = (2.2f * s).coerceAtLeast(1f)
    )
    // Side mirror
    drawCircle(
        color = Color(0xFFE2E8F0),
        radius = 1.6f * s,
        center = Offset(x + dir * 6f * s, baseY - 28f * s)
    )
}

// =========================================================================
// CONCRETE UTILITY POLES & MULTI-STRAND OVERHEAD BLACK POWER CABLES
// =========================================================================
private fun DrawScope.drawConcreteUtilityPole(baseX: Float, baseY: Float, s: Float): Offset {
    val top = Offset(baseX, baseY - 134f * s)
    // Light grey concrete utility pole (exact match to photo)
    drawLine(
        color = Color(0xFF9CA3AF),
        start = Offset(baseX, baseY),
        end = top,
        strokeWidth = (5.8f * s).coerceAtLeast(1.8f),
        cap = StrokeCap.Butt
    )
    drawLine(
        color = Color(0xFF6B7280),
        start = Offset(baseX + 1.4f * s, baseY),
        end = Offset(top.x + 1.4f * s, top.y),
        strokeWidth = (2.0f * s).coerceAtLeast(0.8f)
    )
    // Crossarms with ceramic insulators
    drawLine(
        color = Color(0xFF64748B),
        start = Offset(top.x - 18f * s, top.y + 8f * s),
        end = Offset(top.x + 18f * s, top.y + 8f * s),
        strokeWidth = (3.4f * s).coerceAtLeast(1.2f),
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0xFF64748B),
        start = Offset(top.x - 12f * s, top.y + 22f * s),
        end = Offset(top.x + 12f * s, top.y + 22f * s),
        strokeWidth = (2.6f * s).coerceAtLeast(1f),
        cap = StrokeCap.Round
    )
    return top
}

private fun DrawScope.drawMultiSaggingWires(p1: Offset, p2: Offset, s: Float) {
    for (strand in 0..2) {
        val yOff = strand * 7.5f * s
        val sag = (14f + strand * 5f) * s
        val midX = (p1.x + p2.x) * 0.5f
        val midY = (p1.y + p2.y) * 0.5f + yOff + sag
        val wire = Path().apply {
            moveTo(p1.x, p1.y + yOff)
            quadraticTo(midX, midY, p2.x, p2.y + yOff)
        }
        drawPath(
            wire,
            color = Color(0xFF1E293B).copy(alpha = 0.65f - strand * 0.10f),
            style = Stroke(width = (1.5f * s).coerceAtLeast(0.7f))
        )
    }
}

private fun DrawScope.drawCurveChevronSign(baseX: Float, baseY: Float, s: Float, pointLeft: Boolean) {
    val postTop = baseY - 46f * s
    drawLine(
        color = Color(0xFF64748B),
        start = Offset(baseX, baseY),
        end = Offset(baseX, postTop),
        strokeWidth = (3.8f * s).coerceAtLeast(1.4f)
    )
    val signW = 24f * s
    val signH = 22f * s
    drawRoundRect(
        color = HazardGold,
        topLeft = Offset(baseX - signW * 0.5f, postTop - signH * 0.5f),
        size = Size(signW, signH),
        cornerRadius = CornerRadius(3f * s, 3f * s)
    )
    val dir = if (pointLeft) -1f else 1f
    val chev = Path().apply {
        moveTo(baseX - dir * 4f * s, postTop - 6f * s)
        lineTo(baseX + dir * 5f * s, postTop)
        lineTo(baseX - dir * 4f * s, postTop + 6f * s)
    }
    drawPath(chev, color = ComicInkBlack, style = Stroke(width = (3f * s).coerceAtLeast(1.2f), cap = StrokeCap.Round))
}

private fun DrawScope.drawBridgeGuardrailPost(baseX: Float, baseY: Float, s: Float) {
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFCBD5E1), Color(0xFF64748B))),
        topLeft = Offset(baseX - 5f * s, baseY - 34f * s),
        size = Size(10f * s, 34f * s),
        cornerRadius = CornerRadius(2f * s, 2f * s)
    )
    drawLine(
        color = HazardAmber.copy(alpha = 0.90f),
        start = Offset(baseX - 18f * s, baseY - 26f * s),
        end = Offset(baseX + 18f * s, baseY - 26f * s),
        strokeWidth = (4.5f * s).coerceAtLeast(1.4f)
    )
}

private fun DrawScope.drawEmbankmentFoliageTuft(x: Float, y: Float, s: Float, isLeft: Boolean, isCh2: Boolean) {
    val dir = if (isLeft) -1f else 1f
    val c1 = if (isCh2) Color(0xFF166534) else Color(0xFF228B22)
    val c2 = if (isCh2) Color(0xFF15803D) else Color(0xFF4ADE80)
    drawOval(
        color = c1.copy(alpha = 0.92f),
        topLeft = Offset(x + dir * 6f * s - 14f * s, y - 9f * s),
        size = Size(28f * s, 13f * s)
    )
    drawOval(
        color = c2.copy(alpha = 0.80f),
        topLeft = Offset(x + dir * 13f * s - 10f * s, y - 14f * s),
        size = Size(20f * s, 10f * s)
    )
}

private fun DrawScope.drawRealisticCoconutPalm(propX: Float, y: Float, s: Float, seed: Int) {
    val sway = (seed % 3 - 1) * 5f * s
    val trunkTop = Offset(propX - 8f * s + sway, y - 98f * s)
    drawOval(
        color = Color.Black.copy(alpha = 0.24f),
        topLeft = Offset(propX - 20f * s, y - 4f * s),
        size = Size(44f * s, 10f * s)
    )
    val trunkPath = Path().apply {
        moveTo(propX - 4.5f * s, y)
        quadraticTo(propX - 6f * s, y - 48f * s, trunkTop.x - 2.5f * s, trunkTop.y)
        lineTo(trunkTop.x + 2.5f * s, trunkTop.y)
        quadraticTo(propX + 1f * s, y - 48f * s, propX + 4.5f * s, y)
        close()
    }
    drawPath(
        path = trunkPath,
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFF92400E), Color(0xFF78350F), Color(0xFF451A03)),
            startX = propX - 6f * s,
            endX = propX + 6f * s
        )
    )
    for (ang in listOf(-44f, -24f, -4f, 18f, 40f)) {
        val frondEnd = Offset(trunkTop.x + ang * s, trunkTop.y + abs(ang) * 0.44f * s + 8f * s)
        val frondCtrl = Offset(trunkTop.x + ang * 0.52f * s, trunkTop.y - 12f * s)
        val frondPath = Path().apply {
            moveTo(trunkTop.x, trunkTop.y)
            quadraticTo(frondCtrl.x, frondCtrl.y, frondEnd.x, frondEnd.y)
        }
        drawPath(
            path = frondPath,
            color = if (ang < 0f) Color(0xFF16A34A) else Color(0xFF15803D),
            style = Stroke(width = (5.4f * s).coerceAtLeast(1.8f), cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawCanalCurrentDetails(
    canalStartX: Float,
    canalSpan: Float,
    y: Float,
    s: Float,
    seed: Int
) {
    val span = canalSpan.coerceAtLeast(20f * s)
    val x1 = canalStartX + span * (0.18f + (seed % 2) * 0.14f)
    val x2 = x1 + span * 0.56f
    drawLine(
        color = Color(0xFFCCFBF1).copy(alpha = 0.58f),
        start = Offset(x1, y + 1f * s),
        end = Offset(x2, y + 3f * s),
        strokeWidth = (3.2f * s).coerceAtLeast(1.1f),
        cap = StrokeCap.Round
    )
    val x3 = canalStartX + span * (0.28f + (seed % 3) * 0.10f)
    val x4 = x3 + span * 0.42f
    drawLine(
        color = Color(0xFF5EEAD4).copy(alpha = 0.46f),
        start = Offset(x3, y + 7f * s),
        end = Offset(x4, y + 8f * s),
        strokeWidth = (2.4f * s).coerceAtLeast(1.0f),
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawRealisticNipaHut(baseX: Float, baseY: Float, s: Float) {
    val frontW = 104f * s
    val hutH = 62f * s
    val depthX = 32f * s
    val depthRise = 16f * s
    val innerX = baseX + frontW * 0.45f
    val outerX = innerX - frontW
    val top = baseY - hutH - 14f * s
    val farX = innerX + depthX
    val farBaseY = baseY - depthRise
    val farTop = farBaseY - hutH * 0.85f - 12f * s

    drawOval(
        color = Color.Black.copy(alpha = 0.24f),
        topLeft = Offset(outerX - 8f * s, baseY - 6f * s),
        size = Size(frontW + depthX + 16f * s, 14f * s)
    )
    for (sx in listOf(outerX + 10f * s, innerX - 10f * s, farX - 8f * s)) {
        val sy = if (sx > innerX) farBaseY else baseY
        drawLine(
            color = Color(0xFF78350F),
            start = Offset(sx, sy),
            end = Offset(sx, sy - 20f * s),
            strokeWidth = (6f * s).coerceAtLeast(1.8f)
        )
    }
    val sideWall = Path().apply {
        moveTo(innerX, baseY - 14f * s)
        lineTo(farX, farBaseY - 12f * s)
        lineTo(farX, farTop)
        lineTo(innerX, top)
        close()
    }
    drawPath(sideWall, brush = Brush.verticalGradient(listOf(Color(0xFFB45309), Color(0xFF78350F))))

    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFF59E0B), Color(0xFFD97706))),
        topLeft = Offset(outerX, top),
        size = Size(frontW, hutH),
        cornerRadius = CornerRadius(4f * s, 4f * s)
    )
    drawRect(
        color = Color(0xFF451A03),
        topLeft = Offset(outerX + frontW * 0.25f, top + 16f * s),
        size = Size(28f * s, 22f * s)
    )
    val peakX = (outerX + innerX) * 0.5f
    val peakY = top - 38f * s
    val farPeakX = peakX + depthX
    val farPeakY = farTop - 32f * s
    val sideRoof = Path().apply {
        moveTo(peakX, peakY)
        lineTo(farPeakX, farPeakY)
        lineTo(farX + 12f * s, farTop + 4f * s)
        lineTo(innerX + 12f * s, top + 4f * s)
        close()
    }
    drawPath(sideRoof, brush = Brush.verticalGradient(listOf(Color(0xFF854D0E), Color(0xFF422006))))
    val frontGable = Path().apply {
        moveTo(outerX - 12f * s, top + 4f * s)
        lineTo(peakX, peakY)
        lineTo(innerX + 12f * s, top + 4f * s)
        close()
    }
    drawPath(frontGable, brush = Brush.verticalGradient(listOf(Color(0xFFCA8A04), Color(0xFF713F12))))
}

private fun DrawScope.drawRealisticBasketballHoop(baseX: Float, baseY: Float, s: Float) {
    val poleTop = Offset(baseX, baseY - 104f * s)
    drawOval(
        color = Color.Black.copy(alpha = 0.20f),
        topLeft = Offset(baseX - 14f * s, baseY - 4f * s),
        size = Size(28f * s, 8f * s)
    )
    drawLine(
        color = Color(0xFF475569),
        start = Offset(baseX, baseY),
        end = poleTop,
        strokeWidth = (7.5f * s).coerceAtLeast(2f),
        cap = StrokeCap.Round
    )
    val boardW = 38f * s
    val boardH = 24f * s
    val boardLeft = baseX - 5f * s
    val boardTop = poleTop.y - 12f * s
    drawRoundRect(
        color = Color(0xFFE0F2FE).copy(alpha = 0.90f),
        topLeft = Offset(boardLeft, boardTop),
        size = Size(boardW, boardH),
        cornerRadius = CornerRadius(3f * s, 3f * s)
    )
    drawRoundRect(
        color = Color.White,
        topLeft = Offset(boardLeft, boardTop),
        size = Size(boardW, boardH),
        cornerRadius = CornerRadius(3f * s, 3f * s),
        style = Stroke((2f * s).coerceAtLeast(1f))
    )
    drawRect(
        color = OutbreakRed,
        topLeft = Offset(boardLeft + boardW * 0.25f, boardTop + boardH * 0.28f),
        size = Size(boardW * 0.50f, boardH * 0.42f),
        style = Stroke((1.8f * s).coerceAtLeast(1f))
    )
    drawLine(
        color = Color(0xFFEA580C),
        start = Offset(boardLeft + boardW * 0.35f, boardTop + boardH * 0.78f),
        end = Offset(boardLeft + boardW * 1.15f, boardTop + boardH * 0.78f),
        strokeWidth = (4f * s).coerceAtLeast(1.4f),
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawRealisticBleachers(baseX: Float, baseY: Float, s: Float) {
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8))),
        topLeft = Offset(baseX.coerceAtLeast(0f), baseY - 22f * s),
        size = Size(52f * s, 10f * s),
        cornerRadius = CornerRadius(3f * s, 3f * s)
    )
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF2563EB), Color(0xFF1E3A8A))),
        topLeft = Offset(baseX.coerceAtLeast(0f), baseY - 12f * s),
        size = Size(52f * s, 10f * s),
        cornerRadius = CornerRadius(3f * s, 3f * s)
    )
}

private fun DrawScope.drawRealisticWizardOfOzHighSchool(innerEdgeX: Float, baseY: Float, s: Float) {
    val bW = 195f * s
    val bH = 114f * s
    val depthX = 58f * s
    val depthRise = 26f * s
    val left = innerEdgeX - bW
    val top = baseY - bH
    val farX = innerEdgeX + depthX
    val farBaseY = baseY - depthRise
    val farTop = farBaseY - bH * 0.85f

    drawOval(
        color = Color.Black.copy(alpha = 0.24f),
        topLeft = Offset(left - 10f * s, baseY - 10f * s),
        size = Size(bW + depthX + 20f * s, 20f * s)
    )

    val sideWall = Path().apply {
        moveTo(innerEdgeX, baseY)
        lineTo(farX, farBaseY)
        lineTo(farX, farTop)
        lineTo(innerEdgeX, top)
        close()
    }
    drawPath(sideWall, brush = Brush.verticalGradient(listOf(Color(0xFFE2E8F0), Color(0xFF94A3B8))))

    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFFEF3C7), Color(0xFFE2E8F0))),
        topLeft = Offset(left, top),
        size = Size(bW, bH),
        cornerRadius = CornerRadius(4f * s, 4f * s)
    )
    drawRect(
        color = Color(0xFF94A3B8).copy(alpha = 0.50f),
        topLeft = Offset(left, top + bH * 0.44f),
        size = Size(bW, 8f * s)
    )

    val peakX = left + bW * 0.5f
    val peakY = top - 42f * s
    val farPeakX = peakX + depthX
    val farPeakY = farTop - 36f * s
    val sideRoof = Path().apply {
        moveTo(peakX, peakY)
        lineTo(farPeakX, farPeakY)
        lineTo(farX + 10f * s, farTop + 2f * s)
        lineTo(innerEdgeX + 12f * s, top + 2f * s)
        close()
    }
    drawPath(sideRoof, brush = Brush.verticalGradient(listOf(Color(0xFF1D4ED8), Color(0xFF1E3A8A))))

    val roof = Path().apply {
        moveTo(left - 12f * s, top)
        lineTo(peakX, peakY)
        lineTo(innerEdgeX + 12f * s, top)
        close()
    }
    drawPath(roof, brush = Brush.verticalGradient(listOf(Color(0xFF3B82F6), OsiasMaleBlue)))

    for (winIdx in 0..3) {
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFBAE6FD), Color(0xFF0284C7))),
            topLeft = Offset(left + 16f * s + winIdx * 44f * s, top + 16f * s),
            size = Size(28f * s, 22f * s),
            cornerRadius = CornerRadius(3f * s, 3f * s)
        )
    }
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(HazardGold, Color(0xFFD97706))),
        topLeft = Offset(peakX - 28f * s, baseY - 46f * s),
        size = Size(56f * s, 46f * s),
        cornerRadius = CornerRadius(4f * s, 4f * s)
    )
    drawLine(
        color = Color(0xFFE2E8F0),
        start = Offset(innerEdgeX + 14f * s, baseY),
        end = Offset(innerEdgeX + 14f * s, top - 36f * s),
        strokeWidth = (4f * s).coerceAtLeast(1.4f)
    )
    drawRect(
        color = OsiasMaleBlue,
        topLeft = Offset(innerEdgeX + 16f * s, top - 34f * s),
        size = Size(28f * s, 15f * s)
    )
}

private fun DrawScope.drawRealisticTurnSign(baseX: Float, baseY: Float, s: Float) {
    val postTop = baseY - 72f * s
    drawLine(
        color = Color(0xFF64748B),
        start = Offset(baseX, baseY),
        end = Offset(baseX, postTop),
        strokeWidth = (5f * s).coerceAtLeast(1.8f)
    )
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(HazardGold, HazardAmber)),
        topLeft = Offset(baseX - 24f * s, postTop - 28f * s),
        size = Size(48f * s, 32f * s),
        cornerRadius = CornerRadius(6f * s, 6f * s)
    )
    drawLine(
        color = ComicInkBlack,
        start = Offset(baseX - 10f * s, postTop - 8f * s),
        end = Offset(baseX + 12f * s, postTop - 16f * s),
        strokeWidth = (4f * s).coerceAtLeast(1.4f),
        cap = StrokeCap.Round
    )
}

internal fun DrawScope.drawLabValveAtHorizon(
    curve: RoadCurveState,
    horizonY: Float,
    h: Float,
    time: Float,
    sealTaps: Int
) {
    val z = 0.28f
    val y = projectY(z, horizonY, h)
    val cx = roadCenterX(z, curve)
    val s = scaleAt(z) * 1.45f
    val tankW = 126f * s
    val tankH = 114f * s

    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF64748B), Color(0xFF334155))),
        topLeft = Offset(cx - tankW * 0.5f, y - tankH),
        size = Size(tankW, tankH),
        cornerRadius = CornerRadius(12f * s, 12f * s)
    )
    val glowAlpha = 0.55f + abs(sin(time * 6f)) * 0.35f
    drawRoundRect(
        brush = Brush.radialGradient(
            colors = listOf(ToxicLime.copy(alpha = glowAlpha), ToxicEmerald.copy(alpha = glowAlpha * 0.45f)),
            center = Offset(cx, y - tankH * 0.52f),
            radius = tankW * 0.45f
        ),
        topLeft = Offset(cx - tankW * 0.35f, y - tankH * 0.8f),
        size = Size(tankW * 0.70f, tankH * 0.55f),
        cornerRadius = CornerRadius(8f * s, 8f * s)
    )
    val wheelCenter = Offset(cx, y - tankH * 0.45f)
    drawCircle(
        color = OutbreakRed,
        radius = 22f * s,
        center = wheelCenter,
        style = Stroke(width = 7f * s)
    )
    if (sealTaps > 0) {
        drawArc(
            color = ToxicLime,
            startAngle = -90f,
            sweepAngle = (sealTaps / 5f) * 360f,
            useCenter = false,
            topLeft = Offset(wheelCenter.x - 30f * s, wheelCenter.y - 30f * s),
            size = Size(60f * s, 60f * s),
            style = Stroke(width = 6f * s, cap = StrokeCap.Round)
        )
    }
}
