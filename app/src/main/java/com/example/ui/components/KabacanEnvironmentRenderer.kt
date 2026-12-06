package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.ui.theme.CanalContaminatedGreen
import com.example.ui.theme.CanalTeal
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

    // Continuous realistic barangay road curves swaying left & right
    val currentWave = sin(d * 0.028f) * 0.62f + cos(d * 0.015f + 0.6f) * 0.32f
    val aheadWave = sin((d + 85f) * 0.028f) * 0.62f + cos((d + 85f) * 0.015f + 0.6f) * 0.32f

    // Explicit L-Road corner turns (Ch1: Left around Osias HS, Right onto Mapanao St.; Ch2: Sluice Bridge S-curve)
    val cornerTurn = if (!isCh2) {
        when {
            progress in 0.18f..0.32f -> {
                val t = sin(((progress - 0.18f) / 0.14f) * PI).toFloat()
                -1.25f * t // Turn LEFT at Osias High School
            }
            progress in 0.68f..0.82f -> {
                val t = sin(((progress - 0.68f) / 0.14f) * PI).toFloat()
                +1.38f * t // Turn RIGHT onto Mapanao Street
            }
            else -> 0f
        }
    } else {
        when {
            progress in 0.24f..0.42f -> {
                val t = sin(((progress - 0.24f) / 0.18f) * PI).toFloat()
                -0.95f * t
            }
            progress in 0.52f..0.74f -> {
                val t = sin(((progress - 0.52f) / 0.22f) * PI).toFloat()
                +1.15f * t // Sweeping Poblacion Canal Sluice Bridge curve
            }
            else -> 0f
        }
    }

    // Gently straighten in the final 7% so the School Gate or Lab frames dead-ahead
    val endDamp = if (progress > 0.92f) {
        ((1f - progress) / 0.08f).coerceIn(0.10f, 1f)
    } else {
        1f
    }

    val turnDir = ((currentWave + cornerTurn) * endDamp).coerceIn(-1.65f, 1.65f)
    val sBendDir = ((aheadWave - currentWave) * endDamp).coerceIn(-1.2f, 1.2f)

    val horizonX = centerX - playerXNorm * w * 0.055f
    val curveOffset = turnDir * w * 0.18f
    val sBendOffset = sBendDir * w * 0.075f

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

internal fun DrawScope.drawRealisticSky(
    w: Float,
    horizonY: Float,
    isCh2: Boolean,
    progress: Float,
    time: Float,
    curve: RoadCurveState
) {
    val tipShift = (horizonTipX(curve) - curve.centerX) * 0.22f
    if (!isCh2) {
        // Dramatic Kabacan Outbreak Twilight Dusk Sky matching the opening screen
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFF050814),
                    0.38f to Color(0xFF101633),
                    0.72f to Color(0xFF28193D),
                    1.0f to Color(0xFF422147)
                ),
                startY = 0f,
                endY = horizonY + 14f
            ),
            size = Size(w, horizonY + 14f)
        )

        // Subtle starry night sky upper-right
        for (st in 0..16) {
            val sx = ((st * 137f + w * 0.42f) % w)
            val sy = horizonY * (0.08f + ((st * 29) % 45) / 100f)
            val twinkle = 0.25f + 0.35f * sin(time * 2.2f + st)
            drawCircle(
                color = Color(0xFFE0F2FE).copy(alpha = twinkle.coerceIn(0.1f, 0.65f)),
                radius = if (st % 4 == 0) 1.8f else 1.1f,
                center = Offset(sx, sy)
            )
        }

        // Fiery amber-orange sunset glow hugging the LEFT horizon (like opening screen)
        val sunsetCenter = Offset(w * 0.16f + tipShift * 0.45f, horizonY * 0.92f)
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFDE047).copy(alpha = 0.58f),
                    Color(0xFFEA580C).copy(alpha = 0.42f),
                    Color(0xFF831843).copy(alpha = 0.22f),
                    Color.Transparent
                ),
                center = sunsetCenter,
                radius = w * 0.42f
            ),
            topLeft = Offset(sunsetCenter.x - w * 0.42f, horizonY * 0.26f),
            size = Size(w * 0.84f, horizonY * 0.85f)
        )
        // Thin bright sunset streak along left ridge
        drawOval(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0xFFF59E0B).copy(alpha = 0.62f),
                    Color(0xFFFEF08A).copy(alpha = 0.72f),
                    Color(0xFFEA580C).copy(alpha = 0.38f),
                    Color.Transparent
                ),
                startX = 0f,
                endX = w * 0.52f
            ),
            topLeft = Offset(w * 0.02f, horizonY * 0.76f),
            size = Size(w * 0.46f, horizonY * 0.18f)
        )

        // Moody dusk cloud ribbons streaked with violet & warm crimson
        for (c in 0..4) {
            val cx = ((c * w * 0.26f + time * (4f + c * 1.4f) + tipShift * 0.5f) % (w + 220f)) - 110f
            val cy = horizonY * (0.34f + (c % 3) * 0.17f)
            val cloudTint = if (cx < w * 0.48f) Color(0xFF9D174D) else Color(0xFF312E81)
            drawOval(
                color = cloudTint.copy(alpha = 0.24f),
                topLeft = Offset(cx - 105f, cy - 11f),
                size = Size(210f, 22f)
            )
            drawOval(
                color = Color(0xFFFB923C).copy(alpha = if (cx < w * 0.45f) 0.16f else 0.05f),
                topLeft = Offset(cx - 70f, cy + 2f),
                size = Size(140f, 10f)
            )
        }
    } else {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF03060E), Color(0xFF0B1424), Color(0xFF0F262B))
            ),
            size = Size(w, horizonY + 14f)
        )
        val moonCenter = Offset(w * 0.78f + tipShift, horizonY * 0.34f)
        val moonR = w.coerceAtMost(horizonY * 3f) * 0.044f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFE2E8F0).copy(alpha = 0.45f), Color(0xFF38BDF8).copy(alpha = 0.14f), Color.Transparent),
                center = moonCenter,
                radius = moonR * 3.8f
            ),
            radius = moonR * 3.8f,
            center = moonCenter
        )
        drawCircle(
            color = Color(0xFFF1F5F9),
            radius = moonR,
            center = moonCenter
        )
    }
}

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
    val parallax = (tipX - curve.centerX) * 0.35f

    // Distant Cotabato twilight tree-line silhouette
    val farRidge = Path().apply {
        moveTo(0f, horizonY)
        lineTo(0f, horizonY * 0.74f)
        quadraticTo(w * 0.16f + parallax, horizonY * 0.56f, w * 0.34f + parallax, horizonY * 0.72f)
        quadraticTo(w * 0.46f + parallax, horizonY * 0.46f, w * 0.62f + parallax, horizonY * 0.72f)
        quadraticTo(w * 0.80f + parallax, horizonY * 0.58f, w, horizonY * 0.70f)
        lineTo(w, horizonY)
        close()
    }
    drawPath(
        path = farRidge,
        brush = Brush.verticalGradient(
            colors = if (isCh2) {
                listOf(Color(0xFF09111E), Color(0xFF031F18))
            } else {
                listOf(Color(0xFF0B1320), Color(0xFF071312))
            },
            startY = horizonY * 0.46f,
            endY = horizonY
        )
    )

    // Near dense barangay foliage silhouette along horizon
    val nearRidge = Path().apply {
        moveTo(0f, horizonY)
        lineTo(0f, horizonY * 0.84f)
        quadraticTo(w * 0.22f + parallax * 1.2f, horizonY * 0.74f, w * 0.48f + parallax * 1.2f, horizonY * 0.86f)
        quadraticTo(w * 0.76f + parallax * 1.2f, horizonY * 0.72f, w, horizonY * 0.82f)
        lineTo(w, horizonY)
        close()
    }
    drawPath(
        path = nearRidge,
        color = if (isCh2) Color(0xFF041A12) else Color(0xFF071710)
    )

    // Atmospheric cyan-teal mist glow hugging the distant road horizon
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF67E8F9).copy(alpha = if (isCh2) 0.24f else 0.30f),
                Color(0xFF14B8A6).copy(alpha = 0.14f),
                Color.Transparent
            ),
            center = Offset(tipX, horizonY),
            radius = w * 0.34f
        ),
        topLeft = Offset(tipX - w * 0.34f, horizonY - 36f),
        size = Size(w * 0.68f, 64f)
    )

    // Horizon Landmarks aligned with the curved road tip
    when {
        isCh2 -> {
            val gw = w * (0.12f + progress * 0.08f)
            val gh = horizonY * (0.28f + progress * 0.18f)
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF0F172A))),
                topLeft = Offset(tipX - gw * 0.5f, horizonY - gh),
                size = Size(gw, gh)
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(ToxicLime.copy(alpha = 0.75f + 0.2f * sin(time * 4f)), ToxicEmerald.copy(alpha = 0.25f)),
                    center = Offset(tipX, horizonY - gh * 0.35f),
                    radius = gw * 0.6f
                ),
                topLeft = Offset(tipX - gw * 0.22f, horizonY - gh * 0.60f),
                size = Size(gw * 0.44f, gh * 0.60f)
            )
        }
        ch1Seg == 0 -> {
            // Approaching twilight-lit Osias High School roof & facade on the LEFT horizon
            val sx = tipX - w * 0.17f
            val sw = w * 0.14f
            val sh = horizonY * (0.16f + (progress / 0.25f) * 0.14f)
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF64748B), Color(0xFF1E293B))),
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
            // Distant Brick-Pillar + Warm-Lit Sconces & Arched "HIGH SCHOOL" Steel Gate (like opening screen!)
            val factor = if (ch1Seg == 2) ((progress - 0.75f) / 0.25f).coerceIn(0.25f, 1f) else 0.18f
            val gw = w * (0.14f + 0.20f * factor)
            val gh = horizonY * (0.24f + 0.38f * factor)
            val postW = gw * 0.12f

            // Flanking perimeter iron fence silhouette
            val fenceY = horizonY - gh * 0.42f
            drawLine(
                color = Color(0xFF1E293B),
                start = Offset((tipX - gw * 1.15f).coerceAtLeast(0f), fenceY),
                end = Offset((tipX + gw * 1.15f).coerceAtMost(w), fenceY),
                strokeWidth = 2.5f + factor * 1.5f
            )
            for (p in -6..6) {
                val fx = tipX + p * gw * 0.18f
                if (abs(fx - tipX) > gw * 0.52f) {
                    drawLine(
                        color = Color(0xFF0F172A),
                        start = Offset(fx, fenceY),
                        end = Offset(fx, horizonY),
                        strokeWidth = 1.6f + factor
                    )
                }
            }

            // Warm gate archway interior glow
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF99F6E4).copy(alpha = 0.22f + factor * 0.25f), Color.Transparent)
                ),
                topLeft = Offset(tipX - gw * 0.38f, horizonY - gh * 0.85f),
                size = Size(gw * 0.76f, gh * 0.85f)
            )
            // Left & right brick pillars with warm amber wall sconces
            for (side in listOf(-1f, 1f)) {
                val px = if (side < 0f) tipX - gw * 0.5f else tipX + gw * 0.5f - postW
                val cxPillar = px + postW * 0.5f
                drawRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFF7C2D12), Color(0xFFB45309), Color(0xFF451A03))),
                    topLeft = Offset(px, horizonY - gh),
                    size = Size(postW, gh)
                )
                // Pillar stone cap
                drawRect(
                    color = Color(0xFF94A3B8),
                    topLeft = Offset(px - postW * 0.15f, horizonY - gh - 4f),
                    size = Size(postW * 1.3f, 5f)
                )
                // Glowing warm sconce lanterns on each pillar
                for (ly in listOf(horizonY - gh * 0.76f, horizonY - gh * 0.44f)) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFEF08A), HazardAmber.copy(alpha = 0.55f), Color.Transparent),
                            center = Offset(cxPillar, ly),
                            radius = postW * (1.8f + factor)
                        ),
                        radius = postW * (1.8f + factor),
                        center = Offset(cxPillar, ly)
                    )
                }
            }
            // Arched Steel Overhead Gate Beam
            val archPath = Path().apply {
                moveTo(tipX - gw * 0.50f, horizonY - gh * 0.82f)
                quadraticTo(tipX, horizonY - gh * 1.18f, tipX + gw * 0.50f, horizonY - gh * 0.82f)
                lineTo(tipX + gw * 0.50f, horizonY - gh * 0.68f)
                quadraticTo(tipX, horizonY - gh * 1.00f, tipX - gw * 0.50f, horizonY - gh * 0.68f)
                close()
            }
            drawPath(archPath, color = Color(0xFF334155))
            drawPath(
                archPath,
                color = Color(0xFF94A3B8).copy(alpha = 0.6f),
                style = Stroke(width = 1.4f + factor)
            )
            // Gate open iron bars
            if (ch1Seg == 2) {
                val barAreaW = gw - postW * 2f
                for (b in 1..4) {
                    val bx = (tipX - gw * 0.5f + postW) + barAreaW * (b / 5f)
                    drawLine(
                        color = Color(0xFF94A3B8).copy(alpha = 0.55f),
                        start = Offset(bx, horizonY - gh * 0.72f),
                        end = Offset(bx, horizonY),
                        strokeWidth = (1.6f + factor * 1.2f)
                    )
                }
            }
        }
    }
}

private fun buildCurvedSideBandPath(
    w: Float,
    h: Float,
    horizonY: Float,
    curve: RoadCurveState,
    isLeft: Boolean,
    innerMul: Float,
    outerMul: Float?, // null = extend to screen edge (0f or w)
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
            // Night Poblacion left + deep reflective storm-lit concrete U-canal right
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF041410), Color(0xFF071F17))),
                topLeft = Offset(0f, horizonY),
                size = Size(w, h - horizonY)
            )
            // Concrete U-channel trench on right
            val rightVerge = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = false, innerMul = 1.04f, outerMul = 1.20f)
            drawPath(rightVerge, brush = Brush.verticalGradient(listOf(Color(0xFF0D2818), Color(0xFF06160D))))

            val leftWall = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = false, innerMul = 1.18f, outerMul = 1.32f)
            drawPath(leftWall, brush = Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF1E293B))))

            val canalWater = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = false, innerMul = 1.30f, outerMul = 1.72f)
            drawPath(
                path = canalWater,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF0D9488), Color(0xFF14B8A6), Color(0xFF2DD4BF), Color(0xFF0F766E))
                )
            )
            val waterCore = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = false, innerMul = 1.38f, outerMul = 1.62f)
            drawPath(waterCore, color = Color(0xFF67E8F9).copy(alpha = 0.42f + 0.12f * sin(time * 3.4f)))

            val rightWall = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = false, innerMul = 1.70f, outerMul = 1.86f)
            drawPath(rightWall, brush = Brush.verticalGradient(listOf(Color(0xFF475569), Color(0xFF0F172A))))

            if (isBridge) {
                val leftWater = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = true, innerMul = 1.14f, outerMul = null)
                drawPath(
                    path = leftWater,
                    brush = Brush.verticalGradient(listOf(Color(0xFF0F766E), Color(0xFF042F2E)))
                )
            }
        }
        ch1Seg == 0 -> {
            // Moody twilight grassy base + Floodlit Barangay Basketball Court on LEFT
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF061810), Color(0xFF0F291A))),
                topLeft = Offset(0f, horizonY),
                size = Size(w, h - horizonY)
            )
            val courtApron = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = true, innerMul = 1.16f, outerMul = null)
            drawPath(
                path = courtApron,
                brush = Brush.verticalGradient(listOf(Color(0xFF172554), Color(0xFF1E3A8A)))
            )
            val courtPlay = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = true, innerMul = 1.42f, outerMul = 3.2f)
            drawPath(
                path = courtPlay,
                brush = Brush.verticalGradient(listOf(Color(0xFFC2410C), Color(0xFF9A3412)))
            )
        }
        ch1Seg == 1 -> {
            // Twilight Dusk Rice Paddies on LEFT (catching golden sunset rim light) & Concrete U-Channel Glowing Cyan Canal on RIGHT (exact match to opening screen!)
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF04110B), Color(0xFF091E12), Color(0xFF06150D))),
                topLeft = Offset(0f, horizonY),
                size = Size(w, h - horizonY)
            )
            // Warm golden-amber sunset rim sheen across left rice grass
            val sunsetGrass = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = true, innerMul = 1.14f, outerMul = null)
            drawPath(
                path = sunsetGrass,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFFCA8A04).copy(alpha = 0.24f),
                        Color(0xFF65A30D).copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    startX = 0f,
                    endX = w * 0.42f
                )
            )

            // Narrow overgrown weedy grass berm separating white road line and concrete canal rim
            val roadCanalVerge = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = false, innerMul = 1.03f, outerMul = 1.20f)
            drawPath(
                path = roadCanalVerge,
                brush = Brush.verticalGradient(listOf(Color(0xFF0B2415), Color(0xFF14351F)))
            )

            // Left Concrete Canal Top Rim + Shaded Inner Concrete Wall
            val leftCanalRim = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = false, innerMul = 1.18f, outerMul = 1.23f)
            drawPath(leftCanalRim, brush = Brush.verticalGradient(listOf(Color(0xFF64748B), Color(0xFF475569))))
            val leftInnerWall = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = false, innerMul = 1.22f, outerMul = 1.33f)
            drawPath(
                path = leftInnerWall,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFF1E293B), Color(0xFF0F766E).copy(alpha = 0.65f)),
                    startX = w * 0.50f,
                    endX = w * 0.90f
                )
            )

            // Luminous Glowing Cyan-Turquoise Canal Water Trench (centerpiece of opening screen!)
            val canalWater = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = false, innerMul = 1.31f, outerMul = 1.72f)
            drawPath(
                path = canalWater,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0D9488),
                        Color(0xFF14B8A6),
                        Color(0xFF2DD4BF),
                        Color(0xFF0F766E)
                    )
                )
            )
            // Intense glowing turquoise water core + cyan glow reflection on inner walls
            val waterCoreGlow = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = false, innerMul = 1.38f, outerMul = 1.64f)
            drawPath(
                path = waterCoreGlow,
                color = Color(0xFF67E8F9).copy(alpha = 0.56f + 0.14f * sin(time * 3.0f))
            )
            val wallCyanAura = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = false, innerMul = 1.24f, outerMul = 1.78f)
            drawPath(
                path = wallCyanAura,
                color = Color(0xFF22D3EE).copy(alpha = 0.14f + 0.05f * sin(time * 2.4f))
            )

            // Right Concrete Canal Inner Wall + Outer Top Rim
            val rightInnerWall = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = false, innerMul = 1.70f, outerMul = 1.82f)
            drawPath(
                path = rightInnerWall,
                brush = Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF1E293B)))
            )
            val rightCanalRim = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = false, innerMul = 1.80f, outerMul = 1.86f)
            drawPath(rightCanalRim, brush = Brush.verticalGradient(listOf(Color(0xFF64748B), Color(0xFF334155))))

            // Far Right Bank Tall Grass & Dirt Berm
            val farBank = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = false, innerMul = 1.85f, outerMul = null)
            drawPath(
                path = farBank,
                brush = Brush.verticalGradient(listOf(Color(0xFF071B10), Color(0xFF0D2E19)))
            )
        }
        else -> {
            // Mapanao Street: Twilight Lush Yards + Wet Concrete Sidewalks Both Sides
            drawRect(
                brush = Brush.verticalGradient(listOf(Color(0xFF071A10), Color(0xFF0C2716))),
                topLeft = Offset(0f, horizonY),
                size = Size(w, h - horizonY)
            )
            val leftWalk = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = true, innerMul = 1.03f, outerMul = 1.40f)
            val rightWalk = buildCurvedSideBandPath(w, h, horizonY, curve, isLeft = false, innerMul = 1.03f, outerMul = 1.40f)
            drawPath(leftWalk, brush = Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF475569))))
            drawPath(rightWalk, brush = Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF475569))))
        }
    }
}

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

        // Damp Twilight Concrete Slab Highway (cool slate-grey in foreground grading into misty teal fog at horizon)
        val baseSlab = if (isCh2) Color(0xFF1F2B38) else Color(0xFF3B4756)
        val farFog = if (isCh2) Color(0xFF0E292E) else Color(0xFF284F56)
        val sliceColor = lerpColor(farFog, baseSlab, depthCurve(zMid))
        drawPath(path = roadSlice, color = sliceColor)

        // Wet specular reflection sheen on the concrete road (subtle amber sunset left + cyan streetlight reflection right-center)
        if (!isCh2) {
            val leftSunsetReflection = Path().apply {
                moveTo(cx0 - hw0 * 0.85f, y0)
                lineTo(cx0 - hw0 * 0.10f, y0)
                lineTo(cx1 - hw1 * 0.10f, y1)
                lineTo(cx1 - hw1 * 0.85f, y1)
                close()
            }
            drawPath(leftSunsetReflection, color = Color(0xFFF59E0B).copy(alpha = 0.055f * (1f - zMid * 0.45f)))
        }
        val wetCenterSheen = Path().apply {
            moveTo(cx0 - hw0 * 0.15f, y0)
            lineTo(cx0 + hw0 * 0.72f, y0)
            lineTo(cx1 + hw1 * 0.72f, y1)
            lineTo(cx1 - hw1 * 0.15f, y1)
            close()
        }
        drawPath(wetCenterSheen, color = Color(0xFF67E8F9).copy(alpha = 0.11f * z1.coerceIn(0.25f, 1f)))

        // Subtle damp tire-track darkening
        for (rut in listOf(-0.46f, 0.46f)) {
            drawLine(
                color = Color(0xFF0F172A).copy(alpha = 0.16f * z1),
                start = Offset(cx0 + hw0 * rut, y0),
                end = Offset(cx1 + hw1 * rut, y1),
                strokeWidth = (12f * z1).coerceAtLeast(1.5f)
            )
        }

        // Dark longitudinal center concrete slab expansion tar seam (matching opening screen concrete road!)
        drawLine(
            color = Color(0xFF0F172A).copy(alpha = 0.72f * z1.coerceIn(0.30f, 1f)),
            start = Offset(cx0, y0),
            end = Offset(cx1, y1),
            strokeWidth = (3.4f * z1).coerceAtLeast(1.1f)
        )

        // Crisp Painted White Outer Edge Lines (matching opening screen)
        val lineColor = if (isSharpTurn) HazardGold else Color(0xFFE2E8F0)
        drawLine(
            color = lineColor.copy(alpha = 0.78f * z1.coerceIn(0.30f, 1f)),
            start = Offset(cx0 - hw0 * 0.91f, y0),
            end = Offset(cx1 - hw1 * 0.91f, y1),
            strokeWidth = (4.6f * z1).coerceAtLeast(1.3f)
        )
        drawLine(
            color = lineColor.copy(alpha = 0.78f * z1.coerceIn(0.30f, 1f)),
            start = Offset(cx0 + hw0 * 0.91f, y0),
            end = Offset(cx1 + hw1 * 0.91f, y1),
            strokeWidth = (4.6f * z1).coerceAtLeast(1.3f)
        )

        // Active-lane subtle track highlight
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
        drawPath(laneSlice, color = Color(0xFF67E8F9).copy(alpha = 0.045f * z1))

        for (div in listOf(-0.33f, 0.33f)) {
            drawLine(
                color = Color.White.copy(alpha = 0.12f * z1.coerceIn(0.25f, 1f)),
                start = Offset(cx0 + hw0 * div, y0),
                end = Offset(cx1 + hw1 * div, y1),
                strokeWidth = (1.6f * z1).coerceAtLeast(0.7f)
            )
        }

        // Raised 3D Concrete Side Curbs (top sunlit bevel + outer shadow drop)
        val curbW0 = hw0 * 0.045f
        val curbW1 = hw1 * 0.045f
        for (side in listOf(-1f, 1f)) {
            val edge0 = cx0 + side * hw0
            val edge1 = cx1 + side * hw1
            val curbTop = Path().apply {
                moveTo(edge0, y0)
                lineTo(edge0 + side * curbW0, y0)
                lineTo(edge1 + side * curbW1, y1)
                lineTo(edge1, y1)
                close()
            }
            drawPath(
                curbTop,
                color = lerpColor(Color(0xFF334155), Color(0xFF94A3B8), depthCurve(zMid) * 0.85f)
            )
            drawLine(
                color = Color.White.copy(alpha = 0.18f * z1),
                start = Offset(edge0, y0),
                end = Offset(edge1, y1),
                strokeWidth = (1.4f * z1).coerceAtLeast(0.6f)
            )
        }
    }

    // Scrolling Transverse Concrete Slab Expansion Joints, Aggregate Grain & Wet Pavement Glints
    val jointStep = 1f / 9f
    val baseJoint = (scroll / jointStep).toInt()
    val fracJoint = scroll - baseJoint * jointStep
    for (row in 0..8) {
        val rz = (row * jointStep + fracJoint).coerceIn(0.04f, 1.0f)
        val worldRow = ((row - baseJoint) % 64 + 64) % 64
        val ry = projectY(rz, horizonY, h)
        val rCx = roadCenterX(rz, curve)
        val rHw = halfRoadWidth(rz, w)
        val rs = scaleAt(rz)

        // Concrete slab transverse expansion joint line
        drawLine(
            color = Color(0xFF0F172A).copy(alpha = 0.56f * rz.coerceIn(0.25f, 1f)),
            start = Offset(rCx - rHw * 0.94f, ry),
            end = Offset(rCx + rHw * 0.94f, ry),
            strokeWidth = (2.6f * rs).coerceAtLeast(0.9f)
        )
        // Subtle bevel highlight just below joint seam
        drawLine(
            color = Color(0xFF94A3B8).copy(alpha = 0.22f * rz),
            start = Offset(rCx - rHw * 0.90f, ry + 1.8f * rs),
            end = Offset(rCx + rHw * 0.90f, ry + 1.8f * rs),
            strokeWidth = (1.3f * rs).coerceAtLeast(0.6f)
        )

        // Tactile asphalt / concrete surface grain & stone speckles
        if (row >= 1) {
            for (g in 0..5) {
                val laneJitter = (((worldRow * 31 + g * 17) % 19) - 9) / 10f
                val gx = rCx + laneJitter * rHw * 0.82f
                val gy = ry - (g % 3) * 6f * rs
                drawCircle(
                    color = if ((worldRow + g) % 2 == 0) {
                        Color(0xFFCBD5E1).copy(alpha = 0.14f * rz)
                    } else {
                        Color(0xFF090D16).copy(alpha = 0.20f * rz)
                    },
                    radius = (1.6f + (g % 2) * 0.9f) * rs,
                    center = Offset(gx, gy)
                )
            }
        }

        // Wet specular reflection streaks on damp concrete slabs
        if (row >= 2) {
            drawOval(
                color = Color(0xFFBAE6FD).copy(alpha = 0.12f * rz),
                topLeft = Offset(rCx + rHw * 0.12f, ry - 4f * rs),
                size = Size(rHw * 0.42f, 5f * rs)
            )
            drawOval(
                color = Color(0xFFFDE047).copy(alpha = 0.07f * rz),
                topLeft = Offset(rCx - rHw * 0.58f, ry - 3f * rs),
                size = Size(rHw * 0.34f, 4f * rs)
            )
        }
    }
}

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

        // Weedy grass tufts along the concrete highway outer edges (matching opening screen)
        drawEmbankmentFoliageTuft(leftEdge - 6f * s, y, s, isLeft = true, isCh2 = isCh2)
        if (!isCh2 && ch1Seg != 1) {
            drawEmbankmentFoliageTuft(rightEdge + 6f * s, y, s, isLeft = false, isCh2 = isCh2)
        }

        // Reflective highway chevron signs on outer edge of sharp left/right curves!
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
                    if (worldId % 2 == 0) {
                        drawRealisticFilipinoHouse(
                            innerEdgeX = leftEdge - halfW * 0.24f,
                            baseY = y,
                            s = s,
                            isLeft = true,
                            paletteIndex = worldId / 2,
                            isNightLit = true
                        )
                    }
                    drawCanalCurrentDetails(
                        canalStartX = rightEdge + halfW * 0.32f,
                        canalSpan = halfW * 0.36f,
                        y = y,
                        s = s,
                        seed = worldId
                    )
                }
                val lampTop = drawRealisticStreetLamp(
                    baseX = rightEdge + halfW * 1.92f,
                    baseY = y,
                    s = s,
                    armLeft = true,
                    roadTargetX = rightEdge,
                    isGlowLit = true
                )
                prevPoleRight?.let { prev ->
                    if (z > 0.12f) drawSaggingPowerWire(prev, lampTop, s)
                }
                prevPoleRight = lampTop
            }
            ch1Seg == 0 -> {
                // Left: Barangay Basketball Court lines, net fence & hoops
                drawLine(
                    color = Color.White.copy(alpha = 0.68f),
                    start = Offset((leftPropX - 66f * s).coerceAtLeast(0f), y),
                    end = Offset(leftEdge - 16f * s, y),
                    strokeWidth = (2.8f * s).coerceAtLeast(1f)
                )
                drawLine(
                    color = Color(0xFF94A3B8),
                    start = Offset(leftEdge - 16f * s, y),
                    end = Offset(leftEdge - 16f * s, y - 36f * s),
                    strokeWidth = (3.2f * s).coerceAtLeast(1.2f)
                )
                if (worldId % 3 == 0) {
                    drawRealisticBasketballHoop(leftPropX - 24f * s, y, s)
                } else if (worldId % 3 == 1) {
                    drawRealisticBleachers(leftPropX - 48f * s, y, s)
                }
                // Right: Streetlights & trees in dusk lighting
                drawRealisticCanopyTree(rightPropX + 24f * s, y, s, worldId)
                if (worldId % 2 == 0) {
                    val lampTop = drawRealisticStreetLamp(
                        baseX = rightEdge + 26f * s,
                        baseY = y,
                        s = s,
                        armLeft = true,
                        roadTargetX = roadCx + halfW * 0.25f,
                        isGlowLit = true
                    )
                    prevPoleRight?.let { prev ->
                        if (z > 0.12f) drawSaggingPowerWire(prev, lampTop, s)
                    }
                    prevPoleRight = lampTop
                }
            }
            ch1Seg == 1 -> {
                // Right: Grassy road-to-canal verge + Concrete U-Canal water ripples + Far-bank grass & tall Streetlamps!
                drawRimLitGrassCluster(rightEdge + halfW * 0.11f, y, s, goldenSunset = false, seed = worldId)
                drawCanalCurrentDetails(
                    canalStartX = rightEdge + halfW * 0.34f,
                    canalSpan = halfW * 0.34f,
                    y = y,
                    s = s,
                    seed = worldId
                )
                drawRimLitGrassCluster(rightEdge + halfW * 1.98f, y, s, goldenSunset = false, seed = worldId + 3)

                if (worldId % 2 == 0) {
                    val lampTop = drawRealisticStreetLamp(
                        baseX = rightEdge + halfW * 1.92f,
                        baseY = y,
                        s = s,
                        armLeft = true,
                        roadTargetX = roadCx + halfW * 0.35f,
                        isGlowLit = true
                    )
                    prevPoleRight?.let { prev ->
                        if (z > 0.12f) drawSaggingPowerWire(prev, lampTop, s)
                    }
                    prevPoleRight = lampTop
                }

                // Left: Golden-sunset rim-lit tall rice grass clusters, nipa huts & dark silhouette palms
                drawRimLitGrassCluster(leftEdge - halfW * 0.20f, y, s, goldenSunset = true, seed = worldId)
                drawRimLitGrassCluster(leftEdge - halfW * 0.56f, y, s, goldenSunset = true, seed = worldId + 5)
                if (worldId % 4 == 2) {
                    drawRealisticNipaHut(leftEdge - halfW * 0.78f, y, s)
                }
                if (worldId % 3 == 1) {
                    drawRealisticCoconutPalm(leftPropX - 18f * s, y, s, worldId)
                }
            }
            else -> {
                // Mapanao Street: Twilight Streetlights + BIG 3D Lit Houses on BOTH sides!
                if (worldId % 2 == 0) {
                    val lampTop = drawRealisticStreetLamp(
                        baseX = leftEdge - 14f * s,
                        baseY = y,
                        s = s,
                        armLeft = false,
                        roadTargetX = roadCx - halfW * 0.25f,
                        isGlowLit = true
                    )
                    prevPoleLeft?.let { prev ->
                        if (z > 0.12f) drawSaggingPowerWire(prev, lampTop, s)
                    }
                    prevPoleLeft = lampTop
                }
                if (worldId % 2 == 0) {
                    drawRealisticFilipinoHouse(
                        innerEdgeX = leftEdge - halfW * 0.26f,
                        baseY = y,
                        s = s,
                        isLeft = true,
                        paletteIndex = worldId / 2,
                        isNightLit = true
                    )
                    drawRealisticFilipinoHouse(
                        innerEdgeX = rightEdge + halfW * 0.26f,
                        baseY = y,
                        s = s,
                        isLeft = false,
                        paletteIndex = (worldId / 2) + 1,
                        isNightLit = true
                    )
                }
            }
        }
    }

    // Special L-Road Corner Landmarks:
    // Lower L Edge (Osias High School DepEd Building on the LEFT around 16%..34%)
    if (!isCh2 && progress in 0.16f..0.34f) {
        val cornerZ = ((progress - 0.16f) / 0.18f).coerceIn(0.06f, 0.72f)
        val cornerY = projectY(cornerZ, horizonY, h)
        val cornerRoadCx = roadCenterX(cornerZ, curve)
        val cornerHalfW = halfRoadWidth(cornerZ, w)
        val cornerScale = scaleAt(cornerZ) * 1.45f
        drawRealisticOsiasHighSchool(
            innerEdgeX = cornerRoadCx - cornerHalfW * 1.28f,
            baseY = cornerY,
            s = cornerScale
        )
    }

    // Right Turn Junction Sign onto Mapanao Street (68%..79%)
    if (!isCh2 && progress in 0.68f..0.79f) {
        val turnZ = ((progress - 0.68f) / 0.11f).coerceIn(0.08f, 0.68f)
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

internal fun DrawScope.drawVolumetricRoadMist(
    w: Float,
    h: Float,
    horizonY: Float,
    curve: RoadCurveState,
    isCh2: Boolean,
    time: Float
) {
    // Low-lying volumetric teal/cyan ground fog drifting across midground road (z = 0.05..0.48)
    for (layer in 0..4) {
        val z = 0.07f + layer * 0.095f
        val y = projectY(z, horizonY, h)
        val cx = roadCenterX(z, curve)
        val hw = halfRoadWidth(z, w)
        val sway = sin(time * (0.85f + layer * 0.18f) + layer * 1.4f) * hw * 0.28f
        val fogW = hw * (3.6f - layer * 0.22f)
        val fogH = (26f + layer * 11f) * scaleAt(z)
        val mistCenter = Offset(cx + sway, y - fogH * 0.35f)
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    (if (isCh2) Color(0xFF5EEAD4) else Color(0xFF67E8F9)).copy(alpha = 0.22f - layer * 0.025f),
                    Color(0xFF14B8A6).copy(alpha = 0.13f - layer * 0.015f),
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

private fun DrawScope.drawRimLitGrassCluster(
    x: Float,
    y: Float,
    s: Float,
    goldenSunset: Boolean,
    seed: Int
) {
    val tipColor = if (goldenSunset) Color(0xFFA3E635) else Color(0xFF22C55E)
    val baseColor = Color(0xFF052E16)
    for (b in -2..2) {
        val bx = x + b * 7.5f * s
        val lean = ((seed + b) % 3 - 1) * 6f * s
        val bladeH = (22f + ((seed + abs(b)) % 3) * 8f) * s
        drawLine(
            brush = Brush.verticalGradient(listOf(tipColor.copy(alpha = if (goldenSunset) 0.90f else 0.72f), baseColor)),
            start = Offset(bx, y + 2f * s),
            end = Offset(bx + lean, y - bladeH),
            strokeWidth = (3.4f * s).coerceAtLeast(1.1f),
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawCurveChevronSign(baseX: Float, baseY: Float, s: Float, pointLeft: Boolean) {
    val postTop = baseY - 46f * s
    drawLine(
        color = Color(0xFF94A3B8),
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
        brush = Brush.verticalGradient(listOf(Color(0xFF94A3B8), Color(0xFF475569))),
        topLeft = Offset(baseX - 5f * s, baseY - 34f * s),
        size = Size(10f * s, 34f * s),
        cornerRadius = CornerRadius(2f * s, 2f * s)
    )
    drawLine(
        color = HazardAmber.copy(alpha = 0.85f),
        start = Offset(baseX - 18f * s, baseY - 26f * s),
        end = Offset(baseX + 18f * s, baseY - 26f * s),
        strokeWidth = (4.5f * s).coerceAtLeast(1.4f)
    )
}

private fun DrawScope.drawUtilityPole(baseX: Float, baseY: Float, s: Float): Offset {
    val top = Offset(baseX, baseY - 112f * s)
    drawLine(
        color = Color(0xFF1F2937),
        start = Offset(baseX, baseY),
        end = top,
        strokeWidth = (5.5f * s).coerceAtLeast(1.8f),
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0xFF475569),
        start = Offset(top.x - 16f * s, top.y + 8f * s),
        end = Offset(top.x + 16f * s, top.y + 8f * s),
        strokeWidth = (3.5f * s).coerceAtLeast(1.2f),
        cap = StrokeCap.Round
    )
    return top
}

private fun DrawScope.drawSaggingPowerWire(p1: Offset, p2: Offset, s: Float) {
    val midX = (p1.x + p2.x) * 0.5f
    val midY = (p1.y + p2.y) * 0.5f + 18f * s
    val wire = Path().apply {
        moveTo(p1.x, p1.y)
        quadraticTo(midX, midY, p2.x, p2.y)
    }
    drawPath(wire, color = Color(0xFF090D16).copy(alpha = 0.65f), style = Stroke(width = (1.6f * s).coerceAtLeast(0.8f)))
}

private fun DrawScope.drawEmbankmentFoliageTuft(x: Float, y: Float, s: Float, isLeft: Boolean, isCh2: Boolean) {
    val dir = if (isLeft) -1f else 1f
    val c1 = if (isCh2) Color(0xFF06291A) else Color(0xFF0D2E16)
    val c2 = if (isCh2) Color(0xFF0F3D26) else Color(0xFF1A431B)
    drawOval(
        color = c1.copy(alpha = 0.92f),
        topLeft = Offset(x + dir * 6f * s - 14f * s, y - 9f * s),
        size = Size(28f * s, 13f * s)
    )
    drawOval(
        color = c2.copy(alpha = 0.85f),
        topLeft = Offset(x + dir * 13f * s - 10f * s, y - 14f * s),
        size = Size(20f * s, 10f * s)
    )
}

private fun DrawScope.drawRealisticCanopyTree(baseX: Float, baseY: Float, s: Float, seed: Int) {
    // Diagonal ambient ground cast shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.34f),
        topLeft = Offset(baseX - 24f * s, baseY - 5f * s),
        size = Size(54f * s, 12f * s)
    )
    val trunkTop = Offset(baseX, baseY - 86f * s)
    drawLine(
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFF5C341A), Color(0xFF3F2312), Color(0xFF140B04)),
            startX = baseX - 5f * s,
            endX = baseX + 5f * s
        ),
        start = Offset(baseX, baseY),
        end = trunkTop,
        strokeWidth = (9.5f * s).coerceAtLeast(2.2f),
        cap = StrokeCap.Round
    )
    val canopyR = 34f * s
    val shift = ((seed % 3) - 1) * 4f * s
    val cCenter = Offset(trunkTop.x + shift, trunkTop.y - 6f * s)

    // Back dark shadow foliage cluster
    drawCircle(
        color = Color(0xFF022C22),
        radius = canopyR * 0.92f,
        center = Offset(cCenter.x + 10f * s, cCenter.y + 8f * s)
    )
    // Mid-depth lush canopy volume
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF16A34A), Color(0xFF065F46), Color(0xFF022C22)),
            center = Offset(cCenter.x - 8f * s, cCenter.y - 12f * s),
            radius = canopyR * 1.25f
        ),
        radius = canopyR,
        center = cCenter
    )
    // Upper sunlit rim leaf cluster
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF4ADE80).copy(alpha = 0.52f), Color(0xFF15803D).copy(alpha = 0.2f), Color.Transparent),
            center = Offset(cCenter.x - 10f * s, cCenter.y - 16f * s),
            radius = canopyR * 0.72f
        ),
        radius = canopyR * 0.72f,
        center = Offset(cCenter.x - 10f * s, cCenter.y - 16f * s)
    )
}

private fun DrawScope.drawRealisticStreetLamp(
    baseX: Float,
    baseY: Float,
    s: Float,
    armLeft: Boolean = false,
    roadTargetX: Float = baseX,
    isGlowLit: Boolean = true
): Offset {
    val poleTop = Offset(baseX, baseY - 126f * s)
    // Concrete base plinth + dark steel pole
    drawRoundRect(
        color = Color(0xFF475569),
        topLeft = Offset(baseX - 6f * s, baseY - 14f * s),
        size = Size(12f * s, 14f * s),
        cornerRadius = CornerRadius(2f * s, 2f * s)
    )
    drawLine(
        color = Color(0xFF334155),
        start = Offset(baseX, baseY - 10f * s),
        end = poleTop,
        strokeWidth = (4.8f * s).coerceAtLeast(1.6f),
        cap = StrokeCap.Round
    )
    val armDir = if (armLeft) -1f else 1f
    val head = Offset(poleTop.x + armDir * 24f * s, poleTop.y + 4f * s)
    drawLine(
        color = Color(0xFF475569),
        start = poleTop,
        end = head,
        strokeWidth = (3.4f * s).coerceAtLeast(1.2f),
        cap = StrokeCap.Round
    )
    if (isGlowLit) {
        // Volumetric diagonal light cone streaming onto road & canal (like opening screen!)
        val conePath = Path().apply {
            moveTo(head.x, head.y)
            lineTo(roadTargetX - 46f * s, baseY + 6f * s)
            lineTo(roadTargetX + 58f * s, baseY + 6f * s)
            close()
        }
        drawPath(
            path = conePath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFE0F2FE).copy(alpha = 0.24f),
                    Color(0xFF67E8F9).copy(alpha = 0.12f),
                    Color.Transparent
                ),
                startY = head.y,
                endY = baseY + 6f * s
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFEF08A).copy(alpha = 0.65f), Color(0xFF67E8F9).copy(alpha = 0.22f), Color.Transparent),
                center = head,
                radius = 36f * s
            ),
            radius = 36f * s,
            center = head
        )
    }
    drawCircle(
        color = Color(0xFFFEF9C3),
        radius = 4.6f * s,
        center = head
    )
    return poleTop
}

private fun DrawScope.drawRealisticCoconutPalm(propX: Float, y: Float, s: Float, seed: Int) {
    val sway = (seed % 3 - 1) * 5f * s
    val trunkTop = Offset(propX - 8f * s + sway, y - 98f * s)
    drawOval(
        color = Color.Black.copy(alpha = 0.34f),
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
            colors = listOf(Color(0xFF78350F), Color(0xFF451A03), Color(0xFF1A0D05)),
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
            color = if (ang < 0f) Color(0xFF15803D) else Color(0xFF064E3B),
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
    // Bright cyan-white water surface ripple glint
    val x1 = canalStartX + span * (0.18f + (seed % 2) * 0.14f)
    val x2 = x1 + span * 0.56f
    drawLine(
        color = Color(0xFFCFFAFE).copy(alpha = 0.72f),
        start = Offset(x1, y + 1f * s),
        end = Offset(x2, y + 3f * s),
        strokeWidth = (3.4f * s).coerceAtLeast(1.2f),
        cap = StrokeCap.Round
    )
    // Secondary turquoise current shimmer
    val x3 = canalStartX + span * (0.28f + (seed % 3) * 0.10f)
    val x4 = x3 + span * 0.42f
    drawLine(
        color = Color(0xFF2DD4BF).copy(alpha = 0.60f),
        start = Offset(x3, y + 7f * s),
        end = Offset(x4, y + 8f * s),
        strokeWidth = (2.6f * s).coerceAtLeast(1.0f),
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawRealisticNipaHut(baseX: Float, baseY: Float, s: Float) {
    // Big 3D Bahay Kubo on stilts with visible side wall and sloped nipa roof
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

    // Ground shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.30f),
        topLeft = Offset(outerX - 8f * s, baseY - 6f * s),
        size = Size(frontW + depthX + 16f * s, 14f * s)
    )
    // Bamboo stilts
    for (sx in listOf(outerX + 10f * s, innerX - 10f * s, farX - 8f * s)) {
        val sy = if (sx > innerX) farBaseY else baseY
        drawLine(
            color = Color(0xFF78350F),
            start = Offset(sx, sy),
            end = Offset(sx, sy - 20f * s),
            strokeWidth = (6f * s).coerceAtLeast(1.8f)
        )
    }
    // Side bamboo wall (3D depth face toward road)
    val sideWall = Path().apply {
        moveTo(innerX, baseY - 14f * s)
        lineTo(farX, farBaseY - 12f * s)
        lineTo(farX, farTop)
        lineTo(innerX, top)
        close()
    }
    drawPath(sideWall, brush = Brush.verticalGradient(listOf(Color(0xFF92400E), Color(0xFF451A03))))

    // Front sawali bamboo wall
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFF59E0B), Color(0xFFB45309))),
        topLeft = Offset(outerX, top),
        size = Size(frontW, hutH),
        cornerRadius = CornerRadius(4f * s, 4f * s)
    )
    // Window
    drawRect(
        color = Color(0xFF451A03),
        topLeft = Offset(outerX + frontW * 0.25f, top + 16f * s),
        size = Size(28f * s, 22f * s)
    )
    // 3D Pitched Thatch Roof (Front gable + Sloped side plane)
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
        color = Color.Black.copy(alpha = 0.24f),
        topLeft = Offset(baseX - 14f * s, baseY - 4f * s),
        size = Size(28f * s, 8f * s)
    )
    drawLine(
        color = Color(0xFF334155),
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
        color = Color(0xFFE0F2FE).copy(alpha = 0.85f),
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

private fun DrawScope.drawRealisticOsiasHighSchool(innerEdgeX: Float, baseY: Float, s: Float) {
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
        color = Color.Black.copy(alpha = 0.32f),
        topLeft = Offset(left - 10f * s, baseY - 10f * s),
        size = Size(bW + depthX + 20f * s, 20f * s)
    )

    // 3D Road-Facing Side Wing receding toward horizon
    val sideWall = Path().apply {
        moveTo(innerEdgeX, baseY)
        lineTo(farX, farBaseY)
        lineTo(farX, farTop)
        lineTo(innerEdgeX, top)
        close()
    }
    drawPath(sideWall, brush = Brush.verticalGradient(listOf(Color(0xFFCBD5E1), Color(0xFF64748B))))

    // Concrete DepEd building front facade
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

    // 3D Royal Blue Roof Slope + Front Gable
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
            brush = Brush.verticalGradient(listOf(Color(0xFF7DD3FC), Color(0xFF0284C7))),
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
        color = Color(0xFF94A3B8),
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

private fun DrawScope.drawRealisticFilipinoHouse(
    innerEdgeX: Float,
    baseY: Float,
    s: Float,
    isLeft: Boolean,
    paletteIndex: Int,
    isNightLit: Boolean
) {
    val wallColors = listOf(Color(0xFFF8FAFC), Color(0xFFE0F2FE), Color(0xFFFEF3C7), Color(0xFFF1F5F9))
    val roofColors = listOf(Color(0xFF991B1B), Color(0xFF1E40AF), Color(0xFF9A3412), Color(0xFF0F766E))
    val baseWall = wallColors[paletteIndex % wallColors.size]
    val wallColor = if (isNightLit) lerpColor(baseWall, Color(0xFF0F172A), 0.45f) else baseWall
    val sideWallColor = lerpColor(wallColor, Color(0xFF0F172A), 0.40f)
    val roofColor = roofColors[paletteIndex % roofColors.size]
    val sideRoofColor = lerpColor(roofColor, Color(0xFF090D16), 0.38f)

    // Large, commanding 3D house dimensions (alternating 2-story & wide bungalow)
    val isTwoStory = paletteIndex % 2 == 0
    val houseW = (if (isTwoStory) 168f else 156f) * s
    val houseH = (if (isTwoStory) 142f else 98f) * s
    val depthX = 48f * s
    val depthRise = (if (isTwoStory) 26f else 20f) * s
    val roofH = 44f * s

    // Left-side house recedes rightward toward road center; Right-side house recedes leftward toward road center
    val inward = if (isLeft) 1f else -1f
    val outerX = if (isLeft) innerEdgeX - houseW else innerEdgeX + houseW
    val top = baseY - houseH
    val farInnerX = innerEdgeX + inward * depthX
    val farBaseY = baseY - depthRise
    val farTop = farBaseY - houseH * 0.85f

    // 1. Soft 3D Ground Contact Shadow extending onto sidewalk
    drawOval(
        color = Color.Black.copy(alpha = 0.34f),
        topLeft = Offset(minOf(outerX, farInnerX) - 10f * s, farBaseY - 8f * s),
        size = Size(houseW + depthX + 20f * s, depthRise + 18f * s)
    )

    // 2. Concrete Courtyard Fence / Gate along the sidewalk
    val fenceH = 26f * s
    val fencePath = Path().apply {
        moveTo(innerEdgeX, baseY)
        lineTo(farInnerX, farBaseY)
        lineTo(farInnerX, farBaseY - fenceH * 0.85f)
        lineTo(innerEdgeX, baseY - fenceH)
        close()
    }
    drawPath(fencePath, color = lerpColor(Color(0xFF94A3B8), Color(0xFF334155), if (isNightLit) 0.5f else 0.15f))

    // 3. 3D Road-Facing Side Wall (receding into depth toward road horizon)
    val sideWall = Path().apply {
        moveTo(innerEdgeX, baseY)
        lineTo(farInnerX, farBaseY)
        lineTo(farInnerX, farTop)
        lineTo(innerEdgeX, top)
        close()
    }
    drawPath(
        path = sideWall,
        brush = Brush.verticalGradient(listOf(sideWallColor, lerpColor(sideWallColor, Color.Black, 0.28f)))
    )

    // Warm lit windows on the 3D side wall
    val sideMidX = (innerEdgeX + farInnerX) * 0.5f
    val sideWinW = depthX * 0.48f
    val sideWinTop = top + houseH * 0.22f
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFFEF08A), HazardAmber)),
        topLeft = Offset(sideMidX - sideWinW * 0.5f, sideWinTop),
        size = Size(sideWinW, 20f * s),
        cornerRadius = CornerRadius(2f * s, 2f * s)
    )
    if (isTwoStory) {
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFFEF08A), HazardAmber)),
            topLeft = Offset(sideMidX - sideWinW * 0.5f, sideWinTop + 40f * s),
            size = Size(sideWinW, 20f * s),
            cornerRadius = CornerRadius(2f * s, 2f * s)
        )
    }

    // 4. Front Wall facing the camera
    val frontLeft = minOf(outerX, innerEdgeX)
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(wallColor, lerpColor(wallColor, Color(0xFF64748B), 0.24f))),
        topLeft = Offset(frontLeft, top),
        size = Size(houseW, houseH),
        cornerRadius = CornerRadius(4f * s, 4f * s)
    )
    // Edge corner highlight separating front & side 3D planes
    drawLine(
        color = Color.White.copy(alpha = 0.28f),
        start = Offset(innerEdgeX, top),
        end = Offset(innerEdgeX, baseY),
        strokeWidth = (2.5f * s).coerceAtLeast(1f)
    )

    // 5. Roof Eaves Shadow under front overhang
    drawRect(
        color = Color.Black.copy(alpha = 0.24f),
        topLeft = Offset(frontLeft, top),
        size = Size(houseW, 10f * s)
    )

    // 6. Front Windows, 2nd-Story Balcony Band, & Recessed Door/Porch
    val winRows = if (isTwoStory) listOf(top + 18f * s, top + 68f * s) else listOf(top + 20f * s)
    for (wy in winRows) {
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFFEF08A), HazardAmber)),
            topLeft = Offset(frontLeft + houseW * 0.14f, wy),
            size = Size(houseW * 0.24f, 24f * s),
            cornerRadius = CornerRadius(3f * s, 3f * s)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFFFEF08A), HazardAmber)),
            topLeft = Offset(frontLeft + houseW * 0.62f, wy),
            size = Size(houseW * 0.24f, 24f * s),
            cornerRadius = CornerRadius(3f * s, 3f * s)
        )
    }
    if (isTwoStory) {
        // Horizontal concrete balcony slab
        drawRect(
            color = Color(0xFF475569),
            topLeft = Offset(frontLeft - 4f * s, top + houseH * 0.44f),
            size = Size(houseW + 8f * s, 8f * s)
        )
    }
    // Front door + corrugated porch awning
    drawRect(
        color = Color(0xFF451A03),
        topLeft = Offset(frontLeft + houseW * 0.41f, baseY - 40f * s),
        size = Size(houseW * 0.18f, 40f * s)
    )

    // 7. 3D Pitched Roof (Sloped Side Roof Plane + Front Gable)
    val overhang = 12f * s
    val peakX = frontLeft + houseW * 0.5f
    val peakY = top - roofH
    val farPeakX = peakX + inward * depthX
    val farPeakY = farTop - roofH * 0.85f
    val sideEaveX = innerEdgeX + inward * overhang
    val farSideEaveX = farInnerX + inward * (overhang * 0.75f)

    // Visible 3D roof slope receding above the road-facing side wall
    val sideRoof = Path().apply {
        moveTo(peakX, peakY)
        lineTo(farPeakX, farPeakY)
        lineTo(farSideEaveX, farTop + 3f * s)
        lineTo(sideEaveX, top + 3f * s)
        close()
    }
    drawPath(
        path = sideRoof,
        brush = Brush.verticalGradient(listOf(lerpColor(sideRoofColor, Color.White, 0.14f), sideRoofColor))
    )
    // Corrugated roof rib lines along the 3D roof slope
    for (r in 1..3) {
        val t = r / 4f
        val rx0 = peakX + (farPeakX - peakX) * t
        val ry0 = peakY + (farPeakY - peakY) * t
        val rx1 = sideEaveX + (farSideEaveX - sideEaveX) * t
        val ry1 = (top + 3f * s) + (farTop - top) * t
        drawLine(
            color = Color.Black.copy(alpha = 0.22f),
            start = Offset(rx0, ry0),
            end = Offset(rx1, ry1),
            strokeWidth = (2f * s).coerceAtLeast(1f)
        )
    }

    // Front gable triangle
    val frontRoof = Path().apply {
        moveTo(frontLeft - overhang, top + 3f * s)
        lineTo(peakX, peakY)
        lineTo(frontLeft + houseW + overhang, top + 3f * s)
        close()
    }
    drawPath(
        path = frontRoof,
        brush = Brush.verticalGradient(listOf(lerpColor(roofColor, Color.White, 0.22f), roofColor))
    )
    // Ridge beam highlight
    drawLine(
        color = Color.White.copy(alpha = 0.35f),
        start = Offset(peakX, peakY),
        end = Offset(farPeakX, farPeakY),
        strokeWidth = (3f * s).coerceAtLeast(1.2f),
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
        brush = Brush.verticalGradient(listOf(Color(0xFF475569), Color(0xFF1E293B))),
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
