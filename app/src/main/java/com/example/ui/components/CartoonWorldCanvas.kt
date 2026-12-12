package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.model.ChapterId
import com.example.model.CharacterChoice
import com.example.model.GameUiState
import com.example.model.HazardPuddleEntity
import com.example.model.PickupEntity
import com.example.model.ProjectileEntity
import com.example.model.WeaponType
import com.example.model.ZombieEntity
import com.example.model.ZombieType
import com.example.ui.theme.CanalContaminatedGreen
import com.example.ui.theme.CanalTeal
import com.example.ui.theme.ComicInkBlack
import com.example.ui.theme.HazardAmber
import com.example.ui.theme.HazardGold
import com.example.ui.theme.OsiasFemalePaldaBlue
import com.example.ui.theme.OsiasFemaleRed
import com.example.ui.theme.OsiasMaleBlue
import com.example.ui.theme.OutbreakRed
import com.example.ui.theme.ToxicEmerald
import com.example.ui.theme.ToxicLime
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun CartoonWorldCanvas(
    uiState: GameUiState,
    onMoveHorizontal: (Float) -> Unit,
    onHoldSteerDirection: (Float) -> Unit,
    onSwipeUpDodge: () -> Unit,
    onTapLane: (Int) -> Unit,
    onTapFire: () -> Unit,
    modifier: Modifier = Modifier
) {
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current

    Box(
        modifier = modifier
            .onSizeChanged { canvasSize = it }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    var prevX = down.position.x
                    var prevY = down.position.y
                    var verticalAccum = 0f
                    var totalDragX = 0f

                    onHoldSteerDirection(if (down.position.x < w * 0.5f) -1f else 1f)
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val active = event.changes.firstOrNull { it.pressed } ?: break
                            val dx = active.position.x - prevX
                            val dy = active.position.y - prevY
                            prevX = active.position.x
                            prevY = active.position.y
                            totalDragX += abs(dx)

                            verticalAccum += dy
                            if (verticalAccum < -65f) {
                                onSwipeUpDodge()
                                verticalAccum = 0f
                            }

                            if (abs(dx) > 1.5f && totalDragX > 12f) {
                                onHoldSteerDirection(0f)
                                onMoveHorizontal(dx / (w * 0.34f))
                            } else {
                                val holdDir = when {
                                    active.position.x < w * 0.48f -> -1f
                                    active.position.x > w * 0.52f -> 1f
                                    else -> 0f
                                }
                                onHoldSteerDirection(holdDir)
                            }
                            active.consume()
                        }
                    } finally {
                        onHoldSteerDirection(0f)
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val time = uiState.elapsedSeconds
            val isCh2 = uiState.selectedChapter in listOf(ChapterId.CHAPTER_2, ChapterId.CHAPTER_3, ChapterId.CHAPTER_4)
            val progress = uiState.progressFraction
            val ch1Seg = if (uiState.selectedChapter == ChapterId.CHAPTER_1) uiState.chapter1Segment else -1

            val cameraBob = if (uiState.isSprinting) sin(time * 16f) * 2.2f else sin(time * 9f) * 0.9f
            val horizonY = h * 0.22f + cameraBob
            val curve = computeRoadCurveState(
                distanceMeters = uiState.distanceMeters,
                progress = progress,
                isCh2 = isCh2,
                playerXNorm = uiState.playerXNorm,
                w = w
            )
            val scroll = uiState.distanceMeters * 0.09f

            // 1. Atmospheric Sky & Distant Canopy Haze
            drawRealisticSky(w, horizonY, isCh2, progress, time, curve)

            // 2. Layered Mountain Ridges, Depth Fog & Distant Landmarks
            drawHorizonAtmosphereAndLandmarks(w, horizonY, curve, isCh2, ch1Seg, progress, time)

            // 3. Curved Ground Planes + Basketball Court / Rice Farms / Canal / Sidewalks
            drawRealisticGroundPlanes(w, h, horizonY, curve, isCh2, ch1Seg, progress, time)

            // 4. Curved 3D Textured Asphalt Road, Concrete Curbs & Vegetated Embankments
            drawPerspectiveAsphaltRoad(
                w = w,
                h = h,
                horizonY = horizonY,
                curve = curve,
                isCh2 = isCh2,
                ch1Seg = ch1Seg,
                playerLane = uiState.playerLane,
                scroll = scroll
            )

            // 5. Scrolling Perspective Scenery, Curve Chevron Signs, Utility Wires & L-Road Landmarks
            drawCurvedRoadsideScenery(
                w = w,
                h = h,
                horizonY = horizonY,
                curve = curve,
                isCh2 = isCh2,
                ch1Seg = ch1Seg,
                progress = progress,
                scroll = scroll
            )

            // 5b. Low-lying volumetric cyan-teal mist drifting across midground road
            drawVolumetricRoadMist(
                w = w,
                h = h,
                horizonY = horizonY,
                curve = curve,
                isCh2 = isCh2,
                time = time
            )

            // 6. Horizon mist clears as survivors push forward

            // 7. Depth-Sorted Entities (far -> near) following curved road centerline
            for (hz in uiState.hazards.sortedBy { it.zPos }) {
                drawPerspectiveToxicPuddle(hz, curve, horizonY, w, h, time)
            }

            for (p in uiState.pickups.sortedBy { it.zPos }) {
                drawPerspectivePickup(p, curve, horizonY, w, h, time)
            }

            for (z in uiState.zombies.sortedBy { it.zPos }) {
                drawPerspectiveZombie(z, curve, horizonY, w, h, time)
            }

            for (proj in uiState.projectiles) {
                drawPerspectiveProjectile(proj, curve, horizonY, w, h)
            }

            // 8. LARGE SECOND-PERSON FOREGROUND CHARACTER (Osias or Armored Tank)
            drawSecondPersonForegroundOsias(uiState, curve, w, h, time)

            // 9. Atmospheric Finishing Layer (Sprint Speed Motion Lines + Ch2 Storm Rain & Vignette)
            if (uiState.isSprinting) {
                for (m in 0..7) {
                    val mx = if (m % 2 == 0) w * (0.04f + m * 0.018f) else w * (0.96f - m * 0.018f)
                    val my = h * 0.35f + ((time * 900f + m * 120f) % (h * 0.55f))
                    drawLine(
                        color = Color.White.copy(alpha = 0.14f),
                        start = Offset(mx, my),
                        end = Offset(mx, my + 42f),
                        strokeWidth = 2.5f,
                        cap = StrokeCap.Round
                    )
                }
            }

            if (isCh2) {
                for (r in 0..28) {
                    val rx = ((r * 97f + time * 440f) % (w + 40f)) - 20f
                    val ry = ((r * 61f + time * 740f) % h)
                    drawLine(
                        color = Color(0xFF93C5FD).copy(alpha = 0.22f),
                        start = Offset(rx, ry),
                        end = Offset(rx - 10f, ry + 26f),
                        strokeWidth = 1.8f
                    )
                }
            }

            // 10. Natural Overcast Daylight Atmospheric Depth (soft horizon haze + subtle optical edge vignette)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        (if (isCh2) Color(0xFF94A3B8) else Color(0xFFE2E8F0)).copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    startY = horizonY - 24f,
                    endY = horizonY + 48f
                ),
                topLeft = Offset(0f, (horizonY - 24f).coerceAtLeast(0f)),
                size = Size(w, 72f)
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Transparent,
                        Color(0xFF0F172A).copy(alpha = if (isCh2) 0.24f else 0.14f)
                    ),
                    center = Offset(w * 0.5f, h * 0.52f),
                    radius = max(w, h) * 0.82f
                ),
                size = Size(w, h)
            )
        }

        // Floating Modern 3D HUD Callouts projected into curved elevated chase space
        if (canvasSize.width > 0 && canvasSize.height > 0) {
            val w = canvasSize.width.toFloat()
            val h = canvasSize.height.toFloat()
            val horizonY = h * 0.22f
            val isCh2 = uiState.selectedChapter in listOf(ChapterId.CHAPTER_2, ChapterId.CHAPTER_3, ChapterId.CHAPTER_4)
            val curve = computeRoadCurveState(
                distanceMeters = uiState.distanceMeters,
                progress = uiState.progressFraction,
                isCh2 = isCh2,
                playerXNorm = uiState.playerXNorm,
                w = w
            )

            for (callout in uiState.callouts) {
                val py = projectY(callout.zPos, horizonY, h)
                val px = roadCenterX(callout.zPos, curve) +
                    callout.xNorm * halfRoadWidth(callout.zPos, w)
                val offX = px.roundToInt() - with(density) { 46.dp.roundToPx() }
                val offY = (py - with(density) { 54.dp.roundToPx() }).roundToInt()
                Surface(
                    modifier = Modifier.offset {
                        IntOffset(
                            offX.coerceIn(8, (w - 110).toInt().coerceAtLeast(8)),
                            offY.coerceAtLeast(8)
                        )
                    },
                    color = if (callout.isPositive) Color(0xEE0F172A) else OutbreakRed.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.2.dp,
                        if (callout.isPositive) ToxicLime.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.35f)
                    ),
                    shadowElevation = 6.dp
                ) {
                    Text(
                        text = callout.text,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (callout.isPositive) ToxicLime else Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawSecondPersonForegroundOsias(
    uiState: GameUiState,
    curve: RoadCurveState,
    w: Float,
    h: Float,
    time: Float
) {
    if (uiState.invulnTimer > 0f && ((uiState.invulnTimer * 16f).toInt() % 2 == 0)) {
        return
    }

    val z = 0.86f
    val px = roadCenterX(z, curve) + uiState.playerXNorm * halfRoadWidth(z, w)
    val baseY = h * 0.89f
    // Smaller, realistic human proportion relative to the Philippine concrete street
    val heroScale = (h / 1060f).coerceIn(0.44f, 0.86f)
    val isMale = uiState.selectedCharacter == CharacterChoice.OSIAS_MALE
    val uniformAccent = if (isMale) OsiasMaleBlue else OsiasFemaleRed

    if (uiState.equippedWeapon?.isTank == true) {
        val roadCenter = roadCenterX(z, curve)
        val roadHalfW = halfRoadWidth(z, w)
        val tankCenterX = roadCenter + uiState.playerXNorm * roadHalfW * 0.06f
        val tankHalfW = roadHalfW * 0.94f
        val tankBaseScale = (h / 730f).coerceIn(0.65f, 1.38f)
        val tankScale = max(tankBaseScale * 1.35f, (roadHalfW * 2f) / 185f)
        val bobTank = abs(sin(time * 12f)) * 4.5f * tankScale
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color.Black.copy(alpha = 0.62f), Color.Black.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(tankCenterX, baseY + 4f * tankScale),
                radius = tankHalfW * 1.15f
            ),
            topLeft = Offset(tankCenterX - tankHalfW * 1.08f, baseY - 14f * tankScale),
            size = Size(tankHalfW * 2.16f, 34f * tankScale)
        )
        drawForegroundRealisticTank(
            px = tankCenterX,
            y = baseY - bobTank,
            tankHalfW = tankHalfW,
            tankScale = tankScale,
            isMale = isMale,
            uniformAccent = uniformAccent,
            strikeAnimTimer = uiState.strikeAnimTimer,
            time = time
        )
        return
    }

    val weapon = uiState.equippedWeapon
    val isDodging = uiState.dodgeTimer > 0f
    val dodgeT = if (isDodging) (1f - (uiState.dodgeTimer / 0.64f)).coerceIn(0f, 1f) else 0f
    val isStriking = !isDodging && uiState.strikeAnimTimer > 0f
    val strikeMax = weapon?.fireIntervalSeconds?.coerceIn(0.16f, 0.42f) ?: 0.22f
    val strikeT = if (isStriking) (1f - (uiState.strikeAnimTimer / strikeMax)).coerceIn(0f, 1f) else 0f
    val comboMod = uiState.strikeCombo % 3
    val isRangedStrike = isStriking && (weapon?.isRanged != false)
    val isHeavyActionPose = isStriking && (weapon?.isExplosive == true)
    val isMeleeStrike = isStriking && !isRangedStrike

    // Real athletic running gait phase
    val sprintRate = if (uiState.isSprinting) 18.2f else 13.8f
    val gaitPhase = time * sprintRate
    val stride = sin(gaitPhase) // +1 = right leg forward & left arm forward; -1 = left leg forward & right arm forward
    val strideDouble = abs(stride)

    // Tomb Raider 3-Phase Dodge Parameters:
    // Phase 1 (0.00..0.16): Explosive swan-dive launch
    // Phase 2 (0.16..0.74): Cannonball tuck somersault / barrel-roll + afterimage
    // Phase 3 (0.74..1.00): Wide-legged 3-point superhero landing crouch
    val isDiveLaunch = isDodging && dodgeT < 0.16f
    val isTumbleMid = isDodging && dodgeT in 0.16f..0.74f
    val isLandingCrouch = isDodging && dodgeT > 0.74f
    val flipProgress = if (isDodging) ((dodgeT - 0.16f) / 0.58f).coerceIn(0f, 1f) else 0f
    val tuckFactor = if (isTumbleMid) sin(flipProgress * PI).toFloat() else 0f
    val landEase = if (isLandingCrouch) sin(((dodgeT - 0.74f) / 0.26f) * PI).toFloat() else 0f

    // Vertical height, Tomb Raider dive arc, and Running-while-Auto-Firing bounce
    val runBob = strideDouble * (if (uiState.isSprinting) 11.5f else 8.2f) * heroScale
    val airArcProgress = if (isDodging) (dodgeT / 0.78f).coerceIn(0f, 1f) else 0f
    val dodgeArc = if (isDodging && dodgeT <= 0.78f) sin(airArcProgress * PI).toFloat() * 94f * heroScale else 0f
    val landingCrouch = landEase * 26f * heroScale

    val strikeEase = if (isStriking) sin(strikeT * PI).toFloat() else 0f
    val snapPulse = if (isStriking) sin(min(strikeT * 2.5f, 1f) * PI).toFloat() else 0f
    val actionVerticalOffset = when {
        isHeavyActionPose && comboMod == 0 -> strikeEase * 14f * heroScale
        isRangedStrike -> 0f
        else -> 0f
    }

    val dodgeShiftX = if (isDodging) {
        val dir = uiState.dodgeDir
        sin(airArcProgress * PI).toFloat() * dir * 42f * heroScale
    } else 0f
    val drawPx = px + dodgeShiftX
    val y = baseY - (if (isDodging) dodgeArc - landingCrouch else runBob - actionVerticalOffset)
    val leanX = (uiState.playerXNorm * 8f + curve.turnDir * 6.5f - stride * (if (uiState.isSprinting) 5.5f else 3.2f)) * heroScale

    // Ground Contact Shadow (shrinks at mid-air Tomb Raider flip peak)
    val airborneScale = if (isDodging) (1f - 0.42f * sin(airArcProgress * PI).toFloat()) else 1f
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color.Black.copy(alpha = 0.54f * airborneScale), Color.Black.copy(alpha = 0.16f), Color.Transparent),
            center = Offset(drawPx, baseY + 2f * heroScale),
            radius = 74f * heroScale * airborneScale
        ),
        topLeft = Offset(drawPx - 74f * heroScale * airborneScale, baseY - 12f * heroScale),
        size = Size(148f * heroScale * airborneScale, 28f * heroScale)
    )

    // Rhythmic Running Footstep Dust Puffs (active while running & auto-shooting)
    if (!isDodging && strideDouble < 0.34f) {
        val stepAlpha = (1f - strideDouble / 0.34f) * (if (uiState.isSprinting) 0.36f else 0.22f)
        val plantSide = if (cos(gaitPhase) >= 0f) 1f else -1f
        drawOval(
            color = Color(0xFF94A3B8).copy(alpha = stepAlpha),
            topLeft = Offset(drawPx + plantSide * 14f * heroScale - 14f * heroScale, baseY - 6f * heroScale),
            size = Size(28f * heroScale, 10f * heroScale)
        )
    }

    // Tomb Raider Landing Dust Shockwave Burst
    if (isLandingCrouch) {
        val dustAlpha = (1f - ((dodgeT - 0.74f) / 0.26f)).coerceIn(0f, 1f) * 0.52f
        val dustSpread = ((dodgeT - 0.74f) / 0.26f) * 54f * heroScale
        drawOval(
            color = Color(0xFF94A3B8).copy(alpha = dustAlpha),
            topLeft = Offset(drawPx - 42f * heroScale - dustSpread, baseY - 9f * heroScale),
            size = Size(38f * heroScale, 13f * heroScale)
        )
        drawOval(
            color = Color(0xFF94A3B8).copy(alpha = dustAlpha),
            topLeft = Offset(drawPx + 4f * heroScale + dustSpread, baseY - 9f * heroScale),
            size = Size(38f * heroScale, 13f * heroScale)
        )
    }

    // Whole-body transform for Tomb Raider Dive-Tumble & Dynamic Combat Sway
    val rollRotationDeg = when {
        isDodging && uiState.dodgeDir != 0f -> {
            val rollEase = ((dodgeT - 0.08f) / 0.68f).coerceIn(0f, 1f)
            uiState.dodgeDir * 360f * rollEase
        }
        isDodging -> {
            val rollEase = ((dodgeT - 0.10f) / 0.66f).coerceIn(0f, 1f)
            sin(rollEase * 2f * PI).toFloat() * 18f
        }
        isHeavyActionPose && comboMod == 1 -> 14f * strikeEase
        isHeavyActionPose -> -10f * strikeEase
        isRangedStrike -> stride * 3.8f - snapPulse * 5.5f
        else -> stride * (if (uiState.isSprinting) 5.2f else 3.2f)
    }
    val verticalTuckScale = if (isTumbleMid && uiState.dodgeDir == 0f) {
        1f - 0.38f * tuckFactor // Tight forward cannonball somersault compression
    } else 1f

    val pivotCenter = Offset(drawPx, y - 92f * heroScale)

    // Tomb Raider Acrobatics Wind Ribbons & Mid-Flip Afterimage Ghost
    if (isDodging && tuckFactor > 0.08f) {
        val dir = if (uiState.dodgeDir != 0f) uiState.dodgeDir else 1f
        val spinAngle = if (uiState.dodgeDir != 0f) rollRotationDeg else (flipProgress * 360f)
        val startA = (spinAngle - 135f * dir)
        drawArc(
            color = Color(0xFF67E8F9).copy(alpha = 0.62f * tuckFactor),
            startAngle = startA,
            sweepAngle = 125f * dir,
            useCenter = false,
            topLeft = Offset(pivotCenter.x - 90f * heroScale, pivotCenter.y - 90f * heroScale),
            size = Size(180f * heroScale, 180f * heroScale),
            style = Stroke(width = 6.5f * heroScale, cap = StrokeCap.Round)
        )
        drawArc(
            color = Color.White.copy(alpha = 0.48f * tuckFactor),
            startAngle = startA + 175f,
            sweepAngle = 105f * dir,
            useCenter = false,
            topLeft = Offset(pivotCenter.x - 70f * heroScale, pivotCenter.y - 70f * heroScale),
            size = Size(140f * heroScale, 140f * heroScale),
            style = Stroke(width = 4.5f * heroScale, cap = StrokeCap.Round)
        )
        // Translucent mid-tumble afterimage silhouette trailing slightly behind
        drawOval(
            color = Color(0xFF67E8F9).copy(alpha = 0.22f * tuckFactor),
            topLeft = Offset(pivotCenter.x - uiState.dodgeDir * 22f * heroScale - 34f * heroScale, pivotCenter.y + 12f * heroScale - 34f * heroScale),
            size = Size(68f * heroScale, 68f * heroScale)
        )
    }

    // Gun-Fu / Tornado Spin Halo Ring on Combo 2
    if (isStriking && comboMod == 2 && strikeEase > 0.1f) {
        drawArc(
            color = (if (isRangedStrike) HazardGold else Color(0xFF67E8F9)).copy(alpha = 0.42f * strikeEase),
            startAngle = 360f * strikeT - 120f,
            sweepAngle = 220f,
            useCenter = false,
            topLeft = Offset(pivotCenter.x - 86f * heroScale, pivotCenter.y - 54f * heroScale),
            size = Size(172f * heroScale, 108f * heroScale),
            style = Stroke(width = 5f * heroScale, cap = StrokeCap.Round)
        )
    }

    withTransform({
        rotate(degrees = rollRotationDeg, pivot = pivotCenter)
        if (verticalTuckScale != 1f) {
            scale(scaleX = 1f + 0.14f * tuckFactor, scaleY = verticalTuckScale, pivot = pivotCenter)
        }
    }) {
        val hipY = y - 82f * heroScale
        val skinLight = Color(0xFFD99E6C)
        val skinMid = Color(0xFFC48350)
        val skinDark = Color(0xFF965A30)
        val pantBase = if (isMale) Color(0xFF1E3A8A) else skinMid
        val pantDark = if (isMale) Color(0xFF0F172A) else skinDark
        val hipSwayX = if (!isDodging && !isStriking) -stride * 5.0f * heroScale else 0f

        // 1. Realistic Articulated Human Legs (Anatomical thigh & calf tapering, white school socks, black school shoes)
        val leftLegDrive = -stride
        val rightLegDrive = stride

        val leftKneeOffset: Offset
        val leftFootOffset: Offset
        val rightKneeOffset: Offset
        val rightFootOffset: Offset

        when {
            isDiveLaunch -> {
                leftKneeOffset = Offset(drawPx - 16f * heroScale, hipY + 38f * heroScale)
                leftFootOffset = Offset(drawPx - 20f * heroScale, hipY + 74f * heroScale)
                rightKneeOffset = Offset(drawPx + 16f * heroScale, hipY + 42f * heroScale)
                rightFootOffset = Offset(drawPx + 18f * heroScale, hipY + 78f * heroScale)
            }
            isTumbleMid -> {
                val tuckPull = tuckFactor
                leftKneeOffset = Offset(drawPx - 22f * heroScale, hipY - 22f * heroScale * tuckPull + 12f * heroScale)
                leftFootOffset = Offset(drawPx - 12f * heroScale, hipY + 14f * heroScale * tuckPull + 12f * heroScale)
                rightKneeOffset = Offset(drawPx + 22f * heroScale, hipY - 22f * heroScale * tuckPull + 12f * heroScale)
                rightFootOffset = Offset(drawPx + 12f * heroScale, hipY + 14f * heroScale * tuckPull + 12f * heroScale)
            }
            isLandingCrouch -> {
                leftKneeOffset = Offset(drawPx - 26f * heroScale, hipY + 28f * heroScale)
                leftFootOffset = Offset(drawPx - 32f * heroScale, y - 4f * heroScale)
                rightKneeOffset = Offset(drawPx + 26f * heroScale, hipY + 32f * heroScale)
                rightFootOffset = Offset(drawPx + 32f * heroScale, y - 4f * heroScale)
            }
            isMeleeStrike && comboMod == 2 -> {
                leftKneeOffset = Offset(drawPx - 15f * heroScale, hipY + 36f * heroScale)
                leftFootOffset = Offset(drawPx - 17f * heroScale, y - 4f * heroScale)
                rightKneeOffset = Offset(drawPx + 38f * heroScale * strikeEase + 14f * heroScale, hipY + 10f * heroScale)
                rightFootOffset = Offset(drawPx + 62f * heroScale * strikeEase + 18f * heroScale, hipY + 22f * heroScale)
            }
            isMeleeStrike -> {
                val stanceSpread = (8f + 14f * strikeEase) * heroScale
                leftKneeOffset = Offset(drawPx - 19f * heroScale - stanceSpread * 0.45f, hipY + 32f * heroScale)
                leftFootOffset = Offset(drawPx - 22f * heroScale - stanceSpread, y - 4f * heroScale)
                rightKneeOffset = Offset(drawPx + 19f * heroScale + stanceSpread * 0.45f, hipY + 36f * heroScale)
                rightFootOffset = Offset(drawPx + 22f * heroScale + stanceSpread, y - 4f * heroScale)
            }
            else -> {
                val lFwd = max(0f, leftLegDrive)
                val lBack = max(0f, -leftLegDrive)
                val rFwd = max(0f, rightLegDrive)
                val rBack = max(0f, -rightLegDrive)

                leftKneeOffset = Offset(
                    drawPx - 14f * heroScale + hipSwayX * 0.5f,
                    hipY + 38f * heroScale - lFwd * 18f * heroScale + lBack * 6f * heroScale
                )
                leftFootOffset = Offset(
                    drawPx - 16f * heroScale + hipSwayX * 0.3f,
                    y - 6f * heroScale - lFwd * 12f * heroScale - lBack * 32f * heroScale
                )
                rightKneeOffset = Offset(
                    drawPx + 14f * heroScale + hipSwayX * 0.5f,
                    hipY + 38f * heroScale - rFwd * 18f * heroScale + rBack * 6f * heroScale
                )
                rightFootOffset = Offset(
                    drawPx + 16f * heroScale + hipSwayX * 0.3f,
                    y - 6f * heroScale - rFwd * 12f * heroScale - rBack * 32f * heroScale
                )
            }
        }

        // Tapered realistic thighs & calves
        drawLine(
            brush = Brush.horizontalGradient(listOf(pantDark, pantBase)),
            start = Offset(drawPx - 13f * heroScale + hipSwayX, hipY),
            end = leftKneeOffset,
            strokeWidth = 17f * heroScale,
            cap = StrokeCap.Round
        )
        drawLine(
            brush = Brush.horizontalGradient(listOf(pantDark, pantBase)),
            start = leftKneeOffset,
            end = leftFootOffset,
            strokeWidth = 12.5f * heroScale,
            cap = StrokeCap.Round
        )
        drawLine(
            brush = Brush.horizontalGradient(listOf(pantBase, pantDark)),
            start = Offset(drawPx + 13f * heroScale + hipSwayX, hipY),
            end = rightKneeOffset,
            strokeWidth = 17f * heroScale,
            cap = StrokeCap.Round
        )
        drawLine(
            brush = Brush.horizontalGradient(listOf(pantBase, pantDark)),
            start = rightKneeOffset,
            end = rightFootOffset,
            strokeWidth = 12.5f * heroScale,
            cap = StrokeCap.Round
        )

        // Subtle anatomical calf shadow & white school socks (female) + black school shoes
        if (!isMale) {
            for (foot in listOf(leftFootOffset, rightFootOffset)) {
                drawLine(
                    color = Color(0xFFF1F5F9),
                    start = Offset(foot.x, foot.y - 16f * heroScale),
                    end = Offset(foot.x, foot.y - 2f * heroScale),
                    strokeWidth = 11.5f * heroScale,
                    cap = StrokeCap.Round
                )
            }
        }
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF27272A), Color(0xFF09090B))),
            topLeft = Offset(leftFootOffset.x - 10f * heroScale, leftFootOffset.y - 5f * heroScale),
            size = Size(20f * heroScale, 12f * heroScale),
            cornerRadius = CornerRadius(5f * heroScale, 5f * heroScale)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF27272A), Color(0xFF09090B))),
            topLeft = Offset(rightFootOffset.x - 10f * heroScale, rightFootOffset.y - 5f * heroScale),
            size = Size(20f * heroScale, 12f * heroScale),
            cornerRadius = CornerRadius(5f * heroScale, 5f * heroScale)
        )

        // Female Uniform Bottom: Pleated Blue Palda School Skirt with realistic fabric pleats & waistband
        if (!isMale) {
            val skirtTopY = y - 92f * heroScale
            val skirtBotY = y - 46f * heroScale
            val skirtPath = Path().apply {
                moveTo(drawPx - 23f * heroScale + hipSwayX, skirtTopY)
                lineTo(drawPx + 23f * heroScale + hipSwayX, skirtTopY)
                lineTo(drawPx + 36f * heroScale + hipSwayX * 1.28f, skirtBotY)
                lineTo(drawPx - 36f * heroScale + hipSwayX * 1.28f, skirtBotY)
                close()
            }
            drawPath(
                path = skirtPath,
                brush = Brush.verticalGradient(
                    listOf(OsiasFemalePaldaBlue, Color(0xFF1E3A8A), Color(0xFF172554))
                )
            )
            // Crisp dark navy waistband
            drawLine(
                color = Color(0xFF0F172A),
                start = Offset(drawPx - 23f * heroScale + hipSwayX, skirtTopY + 2f * heroScale),
                end = Offset(drawPx + 23f * heroScale + hipSwayX, skirtTopY + 2f * heroScale),
                strokeWidth = 4.5f * heroScale
            )
            // Realistic vertical skirt pleats (alternating deep fold & subtle sunlit ridge)
            for (pleat in listOf(-17f, -10f, -3f, 4f, 11f, 18f)) {
                drawLine(
                    color = Color(0xFF0B132B).copy(alpha = 0.55f),
                    start = Offset(drawPx + pleat * 0.72f * heroScale + hipSwayX, skirtTopY + 4f * heroScale),
                    end = Offset(drawPx + pleat * 1.25f * heroScale + hipSwayX * 1.28f, skirtBotY - 1f * heroScale),
                    strokeWidth = 2.4f * heroScale
                )
                drawLine(
                    color = Color(0xFF60A5FA).copy(alpha = 0.16f),
                    start = Offset(drawPx + (pleat + 1.8f) * 0.72f * heroScale + hipSwayX, skirtTopY + 5f * heroScale),
                    end = Offset(drawPx + (pleat + 1.8f) * 1.25f * heroScale + hipSwayX * 1.28f, skirtBotY - 2f * heroScale),
                    strokeWidth = 1.2f * heroScale
                )
            }
        }

        // 2. Realistic Anatomical Human Torso (Female: Red School Blouse; Male: White Polo Uniform)
        val shoulderY = y - 156f * heroScale
        val waistY = y - 86f * heroScale
        val shoulderTwistX = if (!isDodging && !isStriking) stride * 6.5f * heroScale else 0f
        val leftShoulderBob = if (!isDodging && !isStriking) -stride * 5.0f * heroScale else 0f
        val rightShoulderBob = if (!isDodging && !isStriking) stride * 5.0f * heroScale else 0f

        val halfShoulderW = (if (isMale) 34f else 30f) * heroScale
        val halfWaistW = (if (isMale) 24f else 21f) * heroScale

        val torsoPath = Path().apply {
            moveTo(drawPx + leanX * 0.4f + shoulderTwistX - halfShoulderW, shoulderY + 6f * heroScale + leftShoulderBob)
            quadraticTo(
                drawPx + leanX * 0.4f + shoulderTwistX,
                shoulderY - 6f * heroScale,
                drawPx + leanX * 0.4f + shoulderTwistX + halfShoulderW,
                shoulderY + 6f * heroScale + rightShoulderBob
            )
            lineTo(drawPx + halfWaistW + hipSwayX, waistY)
            lineTo(drawPx - halfWaistW + hipSwayX, waistY)
            close()
        }
        val blouseColors = if (isMale) {
            listOf(Color(0xFFCBD5E1), Color(0xFFF8FAFC), Color(0xFF94A3B8))
        } else {
            // Female Uniform: Crisp Red Blouse with natural daylight fabric highlights & shadow folds
            listOf(Color(0xFF991B1B), OsiasFemaleRed, Color(0xFFEF4444), Color(0xFFB91C1C))
        }
        drawPath(
            path = torsoPath,
            brush = Brush.horizontalGradient(
                colors = blouseColors,
                startX = drawPx - halfShoulderW,
                endX = drawPx + halfShoulderW
            )
        )
        // Subtle cloth fold creases across the back/waist
        drawLine(
            color = Color.Black.copy(alpha = if (isMale) 0.12f else 0.20f),
            start = Offset(drawPx - 8f * heroScale + hipSwayX, waistY - 26f * heroScale),
            end = Offset(drawPx - 12f * heroScale + hipSwayX, waistY - 2f * heroScale),
            strokeWidth = 2f * heroScale
        )
        drawLine(
            color = Color.Black.copy(alpha = if (isMale) 0.12f else 0.20f),
            start = Offset(drawPx + 10f * heroScale + hipSwayX, waistY - 24f * heroScale),
            end = Offset(drawPx + 13f * heroScale + hipSwayX, waistY - 2f * heroScale),
            strokeWidth = 2f * heroScale
        )

        // Uniform Collar (Male: Navy Blue Trim; Female: Crisp White Collar over Red Blouse)
        val collarColorStart = if (isMale) OsiasMaleBlue else Color(0xFFF8FAFC)
        val collarColorEnd = if (isMale) Color(0xFF1E3A8A) else Color(0xFFCBD5E1)
        val collarPath = Path().apply {
            moveTo(drawPx + leanX * 0.4f + shoulderTwistX - 18f * heroScale, shoulderY)
            lineTo(drawPx + leanX * 0.4f + shoulderTwistX + 18f * heroScale, shoulderY)
            lineTo(drawPx + leanX * 0.4f + shoulderTwistX + 13f * heroScale, shoulderY + 11f * heroScale)
            lineTo(drawPx + leanX * 0.4f + shoulderTwistX - 13f * heroScale, shoulderY + 11f * heroScale)
            close()
        }
        drawPath(
            path = collarPath,
            brush = Brush.verticalGradient(listOf(collarColorStart, collarColorEnd))
        )

        // 3. Left Arm Kinematics (Natural anatomical upper arm, blouse sleeve + cuff, tapered skin forearm & hand)
        val leftShoulder = Offset(
            drawPx + leanX * 0.4f + shoulderTwistX - (halfShoulderW - 3f * heroScale),
            shoulderY + 11f * heroScale + leftShoulderBob
        )
        val leftArmDrive = stride
        val leftElbow: Offset
        val leftHand: Offset

        when {
            isDiveLaunch -> {
                leftElbow = Offset(leftShoulder.x - 24f * heroScale, leftShoulder.y - 10f * heroScale)
                leftHand = Offset(leftShoulder.x - 40f * heroScale, leftShoulder.y - 30f * heroScale)
            }
            isTumbleMid -> {
                leftElbow = Offset(drawPx - 32f * heroScale, shoulderY + 22f * heroScale)
                leftHand = Offset(drawPx - 12f * heroScale, shoulderY + 42f * heroScale)
            }
            isLandingCrouch -> {
                leftElbow = Offset(drawPx - 42f * heroScale, y - 92f * heroScale)
                leftHand = Offset(drawPx - 38f * heroScale, y - 10f * heroScale)
            }
            isRangedStrike -> {
                when (comboMod) {
                    0 -> {
                        leftElbow = Offset(drawPx - 8f * heroScale, shoulderY + 22f * heroScale)
                        leftHand = Offset(drawPx + 32f * heroScale, shoulderY + 14f * heroScale - snapPulse * 14f * heroScale)
                    }
                    1 -> {
                        leftElbow = Offset(drawPx - 56f * heroScale, shoulderY + 6f * heroScale)
                        leftHand = Offset(drawPx - 74f * heroScale, shoulderY - 18f * heroScale)
                    }
                    else -> {
                        leftElbow = Offset(drawPx - 52f * heroScale, shoulderY + 14f * heroScale)
                        leftHand = Offset(drawPx - 68f * heroScale, shoulderY - 6f * heroScale)
                    }
                }
            }
            isMeleeStrike -> {
                leftElbow = Offset(drawPx - 52f * heroScale, shoulderY + 12f * heroScale)
                leftHand = Offset(drawPx - 68f * heroScale, shoulderY - 14f * heroScale * strikeEase)
            }
            else -> {
                val lArmFwd = max(0f, leftArmDrive)
                val lArmBack = max(0f, -leftArmDrive)
                val pumpScale = if (uiState.isSprinting) 1.22f else 1.0f
                leftElbow = Offset(
                    leftShoulder.x - 14f * heroScale - lArmBack * 17f * heroScale * pumpScale,
                    leftShoulder.y + 22f * heroScale - lArmFwd * 5f * heroScale - lArmBack * 15f * heroScale * pumpScale
                )
                leftHand = Offset(
                    leftShoulder.x - 9f * heroScale - lArmBack * 15f * heroScale * pumpScale,
                    leftShoulder.y + 34f * heroScale - lArmFwd * 42f * heroScale * pumpScale - lArmBack * 18f * heroScale * pumpScale
                )
            }
        }

        val sleeveColor = if (isMale) Color(0xFFE2E8F0) else OsiasFemaleRed
        val leftMidArm = Offset((leftShoulder.x + leftElbow.x) * 0.5f, (leftShoulder.y + leftElbow.y) * 0.5f)
        drawLine(
            color = sleeveColor,
            start = leftShoulder,
            end = leftMidArm,
            strokeWidth = 15f * heroScale,
            cap = StrokeCap.Round
        )
        drawLine(
            brush = Brush.linearGradient(listOf(skinLight, skinDark)),
            start = leftMidArm,
            end = leftElbow,
            strokeWidth = 11.5f * heroScale,
            cap = StrokeCap.Round
        )
        drawLine(
            brush = Brush.linearGradient(listOf(skinLight, skinDark)),
            start = leftElbow,
            end = leftHand,
            strokeWidth = 10f * heroScale,
            cap = StrokeCap.Round
        )
        drawCircle(color = skinMid, radius = 5.5f * heroScale, center = leftHand)

        // Small realistic dark flashlight / utility baton in left hand (beam only in dark Ch2 storm, clean silhouette in daylight)
        if (!isDodging && (uiState.selectedChapter in listOf(ChapterId.CHAPTER_2, ChapterId.CHAPTER_3, ChapterId.CHAPTER_4))) {
            val swingBeamX = if (isStriking) 0f else (leftHand.x - leftShoulder.x) * 1.1f
            val beamDirX = drawPx + (curve.turnDir * 42f - 32f) * heroScale + swingBeamX
            val beamFarY = y - 155f * heroScale
            val flashlightCone = Path().apply {
                moveTo(leftHand.x, leftHand.y - 4f * heroScale)
                lineTo(beamDirX - 42f * heroScale, beamFarY)
                lineTo(beamDirX + 26f * heroScale, beamFarY)
                close()
            }
            drawPath(
                path = flashlightCone,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFFFEF08A).copy(alpha = 0.08f)
                    ),
                    startY = beamFarY,
                    endY = leftHand.y
                )
            )
        }

        // 4. Realistic Weathered School Backpack (natural canvas tones, stitched straps, no glowing stripes)
        val bpCenterX = drawPx + leanX * 0.45f + shoulderTwistX * 0.65f
        for (side in listOf(-1f, 1f)) {
            drawLine(
                color = Color(0xFF27272A),
                start = Offset(bpCenterX + side * 20f * heroScale, shoulderY + 4f * heroScale),
                end = Offset(bpCenterX + side * 26f * heroScale, y - 96f * heroScale),
                strokeWidth = 7f * heroScale,
                cap = StrokeCap.Round
            )
        }
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.24f),
            topLeft = Offset(bpCenterX - 24f * heroScale, shoulderY + 12f * heroScale),
            size = Size(48f * heroScale, 58f * heroScale),
            cornerRadius = CornerRadius(12f * heroScale, 12f * heroScale)
        )
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFF3F4636), Color(0xFF5A634C), Color(0xFF2F3528)),
                startX = bpCenterX - 24f * heroScale,
                endX = bpCenterX + 24f * heroScale
            ),
            topLeft = Offset(bpCenterX - 24f * heroScale, shoulderY + 8f * heroScale),
            size = Size(48f * heroScale, 56f * heroScale),
            cornerRadius = CornerRadius(12f * heroScale, 12f * heroScale)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF6B745B), Color(0xFF474E3C))),
            topLeft = Offset(bpCenterX - 22f * heroScale, shoulderY + 8f * heroScale),
            size = Size(44f * heroScale, 20f * heroScale),
            cornerRadius = CornerRadius(10f * heroScale, 10f * heroScale)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF474E3C), Color(0xFF2A2F24))),
            topLeft = Offset(bpCenterX - 18f * heroScale, shoulderY + 35f * heroScale),
            size = Size(36f * heroScale, 22f * heroScale),
            cornerRadius = CornerRadius(7f * heroScale, 7f * heroScale)
        )

        // 5. Realistic Human Neck, Anatomical Cranium/Jaw, Natural Ears & Flowing Hair
        val headCenter = Offset(drawPx + leanX * 0.55f, y - 182f * heroScale)
        drawLine(
            brush = Brush.verticalGradient(listOf(skinDark, skinMid)),
            start = Offset(headCenter.x, headCenter.y + 14f * heroScale),
            end = Offset(drawPx + leanX * 0.4f + shoulderTwistX, shoulderY + 4f * heroScale),
            strokeWidth = 13f * heroScale,
            cap = StrokeCap.Round
        )
        // Natural human head contour (slightly taller oval cranium + tapered jaw rather than cartoon sphere)
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(skinLight, skinMid, skinDark),
                center = Offset(headCenter.x - 5f * heroScale, headCenter.y - 4f * heroScale),
                radius = 23f * heroScale
            ),
            topLeft = Offset(headCenter.x - 19f * heroScale, headCenter.y - 22f * heroScale),
            size = Size(38f * heroScale, 43f * heroScale)
        )
        // Ears
        drawOval(
            color = skinDark,
            topLeft = Offset(headCenter.x - 21f * heroScale, headCenter.y - 4f * heroScale),
            size = Size(5f * heroScale, 10f * heroScale)
        )
        drawOval(
            color = skinDark,
            topLeft = Offset(headCenter.x + 16f * heroScale, headCenter.y - 4f * heroScale),
            size = Size(5f * heroScale, 10f * heroScale)
        )
        // Natural black Filipino hair cap with soft daylight crown sheen
        drawArc(
            brush = Brush.verticalGradient(listOf(Color(0xFF27272A), Color(0xFF111318), Color(0xFF09090B))),
            startAngle = 148f,
            sweepAngle = 244f,
            useCenter = true,
            topLeft = Offset(headCenter.x - 20f * heroScale, headCenter.y - 24f * heroScale),
            size = Size(40f * heroScale, 41f * heroScale)
        )
        drawArc(
            color = Color(0xFF94A3B8).copy(alpha = 0.24f),
            startAngle = 205f,
            sweepAngle = 105f,
            useCenter = false,
            topLeft = Offset(headCenter.x - 17f * heroScale, headCenter.y - 20f * heroScale),
            size = Size(34f * heroScale, 32f * heroScale),
            style = Stroke(width = 2.2f * heroScale, cap = StrokeCap.Round)
        )
        if (!isMale) {
            // Realistic flowing black ponytail with red school ribbon matching her red blouse
            val tailSway = (sin(gaitPhase) * 10f + (if (isStriking) 14f * strikeEase else 0f)) * heroScale
            val ponytailPath = Path().apply {
                moveTo(headCenter.x - 4f * heroScale, headCenter.y + 3f * heroScale)
                quadraticTo(headCenter.x + 10f * heroScale + tailSway, headCenter.y + 16f * heroScale, headCenter.x + 4f * heroScale + tailSway, headCenter.y + 38f * heroScale)
                quadraticTo(headCenter.x - 8f * heroScale + tailSway * 0.6f, headCenter.y + 22f * heroScale, headCenter.x - 4f * heroScale, headCenter.y + 3f * heroScale)
                close()
            }
            drawPath(
                path = ponytailPath,
                brush = Brush.verticalGradient(listOf(Color(0xFF18181B), Color(0xFF09090B)))
            )
            drawCircle(
                color = OsiasFemaleRed,
                radius = 4.8f * heroScale,
                center = Offset(headCenter.x + tailSway * 0.16f, headCenter.y + 3f * heroScale)
            )
        }

        // 6. Right Arm Kinematics (Anatomical shoulder, blouse sleeve, tapered skin forearm & realistic gripping hand)
        val rightShoulder = Offset(
            drawPx + leanX * 0.4f + shoulderTwistX + (halfShoulderW - 3f * heroScale),
            shoulderY + 11f * heroScale + rightShoulderBob
        )
        val rightArmDrive = -stride
        val rightElbow: Offset
        val handEnd: Offset

        when {
            isDiveLaunch -> {
                rightElbow = Offset(rightShoulder.x + 24f * heroScale, rightShoulder.y - 10f * heroScale)
                handEnd = Offset(rightShoulder.x + 40f * heroScale, rightShoulder.y - 30f * heroScale)
            }
            isTumbleMid -> {
                rightElbow = Offset(drawPx + 32f * heroScale, shoulderY + 22f * heroScale)
                handEnd = Offset(drawPx + 12f * heroScale, shoulderY + 42f * heroScale)
            }
            isLandingCrouch -> {
                rightElbow = Offset(drawPx + 46f * heroScale, shoulderY + 16f * heroScale)
                handEnd = Offset(drawPx + 62f * heroScale, shoulderY + 4f * heroScale)
            }
            isRangedStrike -> {
                val recoilKick = snapPulse * 18f * heroScale
                val aimX = if (comboMod == 0) drawPx + 34f * heroScale else drawPx + 54f * heroScale
                rightElbow = Offset(drawPx + 46f * heroScale, shoulderY + 14f * heroScale - recoilKick * 0.45f)
                handEnd = Offset(aimX, shoulderY + 14f * heroScale - recoilKick)
            }
            isMeleeStrike -> {
                val sweep = (strikeT * 2f - 1f)
                when (comboMod) {
                    0 -> {
                        rightElbow = Offset(drawPx + (50f - 28f * strikeT) * heroScale, shoulderY + (-14f + 36f * strikeT) * heroScale)
                        handEnd = Offset(drawPx + (62f - 86f * strikeT) * heroScale, shoulderY + (-38f + 74f * strikeT) * heroScale)
                    }
                    1 -> {
                        rightElbow = Offset(drawPx + (8f + 48f * strikeT) * heroScale, shoulderY + 16f * heroScale)
                        handEnd = Offset(drawPx + (-36f + 104f * strikeT) * heroScale, shoulderY + (22f - 24f * sweep) * heroScale)
                    }
                    else -> {
                        rightElbow = Offset(drawPx + 50f * heroScale, shoulderY + 6f * heroScale)
                        handEnd = Offset(drawPx + 70f * heroScale, shoulderY + 2f * heroScale)
                    }
                }
            }
            else -> {
                val rArmFwd = max(0f, rightArmDrive)
                val rArmBack = max(0f, -rightArmDrive)
                val pumpScale = if (uiState.isSprinting) 1.22f else 1.0f
                rightElbow = Offset(
                    rightShoulder.x + 14f * heroScale + rArmBack * 17f * heroScale * pumpScale,
                    rightShoulder.y + 22f * heroScale - rArmFwd * 5f * heroScale - rArmBack * 15f * heroScale * pumpScale
                )
                handEnd = Offset(
                    rightShoulder.x + 9f * heroScale + rArmBack * 15f * heroScale * pumpScale,
                    rightShoulder.y + 34f * heroScale - rArmFwd * 42f * heroScale * pumpScale - rArmBack * 18f * heroScale * pumpScale
                )
            }
        }

        val rightSleeveColor = if (isMale) Color(0xFFF1F5F9) else OsiasFemaleRed
        val rightMidArm = Offset((rightShoulder.x + rightElbow.x) * 0.5f, (rightShoulder.y + rightElbow.y) * 0.5f)
        drawLine(
            color = rightSleeveColor,
            start = rightShoulder,
            end = rightMidArm,
            strokeWidth = 15f * heroScale,
            cap = StrokeCap.Round
        )
        drawLine(
            brush = Brush.linearGradient(listOf(skinLight, skinDark)),
            start = rightMidArm,
            end = rightElbow,
            strokeWidth = 11.5f * heroScale,
            cap = StrokeCap.Round
        )
        drawLine(
            brush = Brush.linearGradient(listOf(skinLight, skinDark)),
            start = rightElbow,
            end = handEnd,
            strokeWidth = 10f * heroScale,
            cap = StrokeCap.Round
        )
        drawCircle(color = skinMid, radius = 5.5f * heroScale, center = handEnd)

        // 7. Held Weapon & Action-Star Weapon FX (with barrel-aligned muzzle flash inside transform)
        val weaponSwingTilt = when {
            isMeleeStrike && comboMod == 0 -> -66f * strikeT + 18f
            isMeleeStrike && comboMod == 1 -> 72f * strikeT - 32f
            isMeleeStrike -> 28f
            isRangedStrike -> -snapPulse * 28f
            else -> rightArmDrive * (if (uiState.isSprinting) 26f else 16f)
        }

        withTransform({
            rotate(degrees = weaponSwingTilt, pivot = handEnd)
        }) {
            var muzzleTip = Offset(handEnd.x + 8f * heroScale, handEnd.y - 38f * heroScale)
            when (weapon) {
                WeaponType.AUTOMATIC_RIFLE -> {
                    drawLine(
                        brush = Brush.linearGradient(listOf(Color(0xFF334155), Color(0xFF0F172A))),
                        start = Offset(handEnd.x - 22f * heroScale, handEnd.y + 12f * heroScale),
                        end = Offset(handEnd.x + 12f * heroScale, handEnd.y - 68f * heroScale),
                        strokeWidth = 13f * heroScale,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = HazardGold.copy(alpha = 0.85f),
                        start = Offset(handEnd.x - 2f * heroScale, handEnd.y - 26f * heroScale),
                        end = Offset(handEnd.x + 15f * heroScale, handEnd.y - 76f * heroScale),
                        strokeWidth = 5f * heroScale,
                        cap = StrokeCap.Round
                    )
                    muzzleTip = Offset(handEnd.x + 15f * heroScale, handEnd.y - 80f * heroScale)
                }
                WeaponType.LASER_RIFLE -> {
                    drawLine(
                        brush = Brush.linearGradient(listOf(Color(0xFFE2E8F0), Color(0xFF334155))),
                        start = Offset(handEnd.x - 24f * heroScale, handEnd.y + 12f * heroScale),
                        end = Offset(handEnd.x + 12f * heroScale, handEnd.y - 72f * heroScale),
                        strokeWidth = 14f * heroScale,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFF22D3EE),
                        start = Offset(handEnd.x - 8f * heroScale, handEnd.y - 16f * heroScale),
                        end = Offset(handEnd.x + 15f * heroScale, handEnd.y - 78f * heroScale),
                        strokeWidth = 6f * heroScale,
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = Color(0xFF67E8F9),
                        radius = 7f * heroScale,
                        center = Offset(handEnd.x + 15f * heroScale, handEnd.y - 78f * heroScale)
                    )
                    muzzleTip = Offset(handEnd.x + 15f * heroScale, handEnd.y - 82f * heroScale)
                }
                WeaponType.MISSILE_LAUNCHER -> {
                    drawLine(
                        brush = Brush.linearGradient(listOf(Color(0xFF65A30D), Color(0xFF365314))),
                        start = Offset(handEnd.x - 16f * heroScale, handEnd.y + 16f * heroScale),
                        end = Offset(handEnd.x + 10f * heroScale, handEnd.y - 92f * heroScale),
                        strokeWidth = 22f * heroScale,
                        cap = StrokeCap.Round
                    )
                    drawCircle(
                        color = OutbreakRed,
                        radius = 10f * heroScale,
                        center = Offset(handEnd.x + 10f * heroScale, handEnd.y - 92f * heroScale)
                    )
                    muzzleTip = Offset(handEnd.x + 10f * heroScale, handEnd.y - 98f * heroScale)
                }
                WeaponType.RIFLE -> {
                    drawLine(
                        brush = Brush.linearGradient(listOf(Color(0xFF334155), Color(0xFF0F172A))),
                        start = Offset(handEnd.x - 24f * heroScale, handEnd.y + 12f * heroScale),
                        end = Offset(handEnd.x + 12f * heroScale, handEnd.y - 68f * heroScale),
                        strokeWidth = 12f * heroScale,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFFCBD5E1),
                        start = Offset(handEnd.x - 4f * heroScale, handEnd.y - 26f * heroScale),
                        end = Offset(handEnd.x + 16f * heroScale, handEnd.y - 76f * heroScale),
                        strokeWidth = 5.5f * heroScale,
                        cap = StrokeCap.Round
                    )
                    muzzleTip = Offset(handEnd.x + 16f * heroScale, handEnd.y - 80f * heroScale)
                }
                WeaponType.TANK, null -> {}
            }

            if (isRangedStrike) {
                val flashAlpha = (1f - strikeT * 1.05f).coerceIn(0f, 1f)
                if (flashAlpha > 0.05f) {
                    val isLaser = weapon?.isLaser == true
                    val flashCore = if (isLaser) Color(0xFF67E8F9) else HazardGold
                    val flashR = 38f * heroScale * (0.75f + 0.55f * snapPulse)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = flashAlpha), flashCore.copy(alpha = flashAlpha * 0.9f), Color.Transparent),
                            center = muzzleTip,
                            radius = flashR
                        ),
                        radius = flashR,
                        center = muzzleTip
                    )
                    drawCircle(
                        color = (if (isLaser) Color(0xFF22D3EE) else Color(0xFFFFFBEB)).copy(alpha = flashAlpha * 0.55f),
                        radius = flashR * (0.65f + strikeT * 0.7f),
                        center = muzzleTip,
                        style = Stroke(width = 2.8f * heroScale)
                    )
                    for (ray in 0..5) {
                        val ang = (ray * 60f + uiState.strikeCombo * 22f) * (PI / 180.0)
                        val rLen = flashR * (if (ray % 2 == 0) 1.45f else 0.9f)
                        drawLine(
                            color = (if (isLaser) Color(0xFFE0F2FE) else Color(0xFFFFFBEB)).copy(alpha = flashAlpha),
                            start = muzzleTip,
                            end = Offset(muzzleTip.x + cos(ang).toFloat() * rLen, muzzleTip.y + sin(ang).toFloat() * rLen),
                            strokeWidth = 3.6f * heroScale,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }

        // Action-Star Ejected Shell & Multi-Band Melee Slash Trails
        if (isStriking) {
            if (isRangedStrike) {
                if (weapon == WeaponType.AUTOMATIC_RIFLE || weapon == WeaponType.RIFLE) {
                    val shellX = handEnd.x + (18f + strikeT * 74f) * heroScale
                    val shellY = handEnd.y - (26f + sin(strikeT * PI).toFloat() * 42f - strikeT * 22f) * heroScale
                    drawRoundRect(
                        color = HazardGold.copy(alpha = (1f - strikeT).coerceIn(0f, 1f)),
                        topLeft = Offset(shellX, shellY),
                        size = Size(9f * heroScale, 4.5f * heroScale),
                        cornerRadius = CornerRadius(1.5f, 1.5f)
                    )
                }
            } else {
                val slashAlpha = sin(strikeT * PI).toFloat().coerceIn(0f, 1f)
                when (comboMod) {
                    0 -> {
                        drawArc(
                            color = Color(0xFF67E8F9).copy(alpha = 0.90f * slashAlpha),
                            startAngle = -160f,
                            sweepAngle = 145f,
                            useCenter = false,
                            topLeft = Offset(drawPx - 88f * heroScale, y - 232f * heroScale),
                            size = Size(180f * heroScale, 128f * heroScale),
                            style = Stroke(width = 12f * heroScale, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = Color.White.copy(alpha = 0.94f * slashAlpha),
                            startAngle = -145f,
                            sweepAngle = 120f,
                            useCenter = false,
                            topLeft = Offset(drawPx - 80f * heroScale, y - 222f * heroScale),
                            size = Size(164f * heroScale, 112f * heroScale),
                            style = Stroke(width = 5.5f * heroScale, cap = StrokeCap.Round)
                        )
                    }
                    1 -> {
                        drawArc(
                            color = Color(0xFF38BDF8).copy(alpha = 0.90f * slashAlpha),
                            startAngle = -195f,
                            sweepAngle = 165f,
                            useCenter = false,
                            topLeft = Offset(drawPx - 96f * heroScale, y - 202f * heroScale),
                            size = Size(192f * heroScale, 92f * heroScale),
                            style = Stroke(width = 12f * heroScale, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = Color.White.copy(alpha = 0.92f * slashAlpha),
                            startAngle = -180f,
                            sweepAngle = 138f,
                            useCenter = false,
                            topLeft = Offset(drawPx - 88f * heroScale, y - 194f * heroScale),
                            size = Size(176f * heroScale, 80f * heroScale),
                            style = Stroke(width = 5f * heroScale, cap = StrokeCap.Round)
                        )
                    }
                    else -> {
                        drawArc(
                            color = Color(0xFF67E8F9).copy(alpha = 0.92f * slashAlpha),
                            startAngle = 0f,
                            sweepAngle = 305f,
                            useCenter = false,
                            topLeft = Offset(drawPx - 102f * heroScale, y - 182f * heroScale),
                            size = Size(204f * heroScale, 140f * heroScale),
                            style = Stroke(width = 11f * heroScale, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = Color.White.copy(alpha = 0.88f * slashAlpha),
                            startAngle = 35f,
                            sweepAngle = 235f,
                            useCenter = false,
                            topLeft = Offset(drawPx - 88f * heroScale, y - 170f * heroScale),
                            size = Size(176f * heroScale, 120f * heroScale),
                            style = Stroke(width = 5f * heroScale, cap = StrokeCap.Round)
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawForegroundRealisticTank(
    px: Float,
    y: Float,
    tankHalfW: Float,
    tankScale: Float,
    isMale: Boolean,
    uniformAccent: Color,
    strikeAnimTimer: Float,
    time: Float
) {
    val rumble = sin(time * 28f) * 2.5f * tankScale
    val ty = y + rumble

    // Giant Armored Treads Occupying Left & Right Road Edges!
    val treadW = (tankHalfW * 0.34f).coerceAtLeast(36f * tankScale)
    val treadH = 98f * tankScale
    for (side in listOf(-1f, 1f)) {
        val tx = if (side < 0f) px - tankHalfW else px + tankHalfW - treadW
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF475569), Color(0xFF1E293B), Color(0xFF090D16))),
            topLeft = Offset(tx, ty - treadH),
            size = Size(treadW, treadH),
            cornerRadius = CornerRadius(14f * tankScale, 14f * tankScale)
        )
        drawRoundRect(
            color = Color(0xFF94A3B8).copy(alpha = 0.25f),
            topLeft = Offset(tx + 3f * tankScale, ty - treadH + 3f * tankScale),
            size = Size(treadW - 6f * tankScale, treadH - 6f * tankScale),
            cornerRadius = CornerRadius(12f * tankScale, 12f * tankScale),
            style = Stroke(width = 2.2f * tankScale)
        )
        for (cleat in 0..5) {
            val cy = ty - treadH + 10f * tankScale + cleat * 15f * tankScale + ((time * 54f) % 15f) * tankScale
            if (cy < ty - 8f * tankScale) {
                drawLine(
                    color = Color(0xFFCBD5E1).copy(alpha = 0.48f),
                    start = Offset(tx + 5f * tankScale, cy),
                    end = Offset(tx + treadW - 5f * tankScale, cy),
                    strokeWidth = 3f * tankScale,
                    cap = StrokeCap.Round
                )
            }
        }
    }

    // Massive Full-Width Reactive-Armor Hull
    val hullHalfW = tankHalfW * 0.84f
    val hullH = 92f * tankScale
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF65A30D), Color(0xFF3F6212), Color(0xFF1A2E05))),
        topLeft = Offset(px - hullHalfW, ty - hullH - 10f * tankScale),
        size = Size(hullHalfW * 2f, hullH),
        cornerRadius = CornerRadius(18f * tankScale, 18f * tankScale)
    )
    // Rear Exhaust Ports & Twin Red Brake Lights
    for (side in listOf(-1f, 1f)) {
        drawRoundRect(
            color = Color(0xFF0F172A),
            topLeft = Offset(px + side * hullHalfW * 0.62f - 18f * tankScale, ty - 44f * tankScale),
            size = Size(36f * tankScale, 16f * tankScale),
            cornerRadius = CornerRadius(4f * tankScale, 4f * tankScale)
        )
        drawCircle(
            color = OutbreakRed,
            radius = 6f * tankScale,
            center = Offset(px + side * hullHalfW * 0.82f, ty - 68f * tankScale)
        )
    }

    // Wide Beveled Armored Turret & Heavy Cannon Barrel
    val turretHalfW = tankHalfW * 0.56f
    val turretH = 62f * tankScale
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF84CC16), Color(0xFF4D7C0F), Color(0xFF365314))),
        topLeft = Offset(px - turretHalfW, ty - 148f * tankScale),
        size = Size(turretHalfW * 2f, turretH),
        cornerRadius = CornerRadius(22f * tankScale, 22f * tankScale)
    )
    drawLine(
        color = Color.White.copy(alpha = 0.38f),
        start = Offset(px - turretHalfW * 0.82f, ty - 145f * tankScale),
        end = Offset(px + turretHalfW * 0.82f, ty - 145f * tankScale),
        strokeWidth = 3.2f * tankScale,
        cap = StrokeCap.Round
    )

    val recoil = if (strikeAnimTimer > 0f) 18f * tankScale else 0f
    val muzzleY = ty - 246f * tankScale + recoil
    drawLine(
        brush = Brush.horizontalGradient(listOf(Color(0xFF365314), Color(0xFFA3E635), Color(0xFF1A2E05))),
        start = Offset(px, ty - 138f * tankScale),
        end = Offset(px, muzzleY),
        strokeWidth = 24f * tankScale,
        cap = StrokeCap.Round
    )
    drawRoundRect(
        color = Color(0xFF1E293B),
        topLeft = Offset(px - 17f * tankScale, muzzleY - 8f * tankScale),
        size = Size(34f * tankScale, 16f * tankScale),
        cornerRadius = CornerRadius(4f * tankScale, 4f * tankScale)
    )

    // Commander Hatch with Realistic Osias (Female in Red Blouse, Male in White/Navy Polo)
    drawOval(
        brush = Brush.verticalGradient(listOf(Color(0xFFD99E6C), Color(0xFF965A30))),
        topLeft = Offset(px - 15f * tankScale, ty - 178f * tankScale),
        size = Size(30f * tankScale, 34f * tankScale)
    )
    drawArc(
        color = Color(0xFF18181B),
        startAngle = 150f,
        sweepAngle = 240f,
        useCenter = true,
        topLeft = Offset(px - 16f * tankScale, ty - 180f * tankScale),
        size = Size(32f * tankScale, 30f * tankScale)
    )
    drawRoundRect(
        color = if (isMale) Color(0xFFF8FAFC) else OsiasFemaleRed,
        topLeft = Offset(px - 22f * tankScale, ty - 150f * tankScale),
        size = Size(44f * tankScale, 14f * tankScale),
        cornerRadius = CornerRadius(6f * tankScale, 6f * tankScale)
    )

    if (strikeAnimTimer > 0f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, HazardGold, OutbreakRed.copy(alpha = 0.65f), Color.Transparent),
                center = Offset(px, muzzleY - 8f * tankScale),
                radius = 52f * tankScale
            ),
            radius = 52f * tankScale,
            center = Offset(px, muzzleY - 8f * tankScale)
        )
    }
}

private fun DrawScope.drawPerspectiveZombie(
    zombie: ZombieEntity,
    curve: RoadCurveState,
    horizonY: Float,
    w: Float,
    h: Float,
    time: Float
) {
    val baseY = projectY(zombie.zPos, horizonY, h)
    val cx = roadCenterX(zombie.zPos, curve) +
        laneNorm(zombie.lane) * halfRoadWidth(zombie.zPos, w)
    // Smaller, grounded realistic human street scale
    val scale = scaleAt(zombie.zPos) * (h / 790f).coerceIn(0.54f, 1.04f)
    val phase = time * 6.2f + zombie.id * 1.37f
    val lurch = sin(phase) * 4.5f * scale
    val limpBob = abs(sin(phase)) * 2.5f * scale
    val headTilt = cos(phase * 0.72f) * 3.8f * scale
    val y = baseY - limpBob

    // Realistic gritty street clothing palettes (faded, stained, muddy — no cartoon neon blocks)
    val shirtColor = when {
        zombie.hitFlashTimer > 0f -> Color(0xFFFEE2E2)
        zombie.type == ZombieType.CONTAMINATED_FARMER -> Color(0xFF5A5D45)
        zombie.type == ZombieType.BARANGAY_WORKER -> Color(0xFF8A4326)
        zombie.type == ZombieType.INFECTED_FISHERMAN -> Color(0xFF3E5052)
        zombie.type == ZombieType.TRICYCLE_INFECTED -> Color(0xFF334155)
        zombie.type == ZombieType.CANAL_MUTANT -> Color(0xFF3D3B38)
        else -> Color(0xFF8C7430)
    }
    val pantsColor = when {
        zombie.hitFlashTimer > 0f -> Color(0xFFFEE2E2)
        zombie.type == ZombieType.CANAL_MUTANT -> Color(0xFF27272A)
        else -> Color(0xFF374151)
    }
    // Realistic necrotic pale olive-ash flesh tones (not neon mint!)
    val skinLight = if (zombie.hitFlashTimer > 0f) Color.White else Color(0xFF98A08E)
    val skinShadow = if (zombie.hitFlashTimer > 0f) Color.White else Color(0xFF54594C)
    val bruiseTone = if (zombie.hitFlashTimer > 0f) Color.White else Color(0xFF5C3A3C)

    // Natural daylight concrete contact shadow beneath zombie feet
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color.Black.copy(alpha = 0.48f), Color.Black.copy(alpha = 0.16f), Color.Transparent),
            center = Offset(cx + 4f * scale, baseY + 2f * scale),
            radius = 28f * scale
        ),
        topLeft = Offset(cx - 24f * scale, baseY - 5f * scale),
        size = Size(52f * scale, 13f * scale)
    )

    // Articulated Realistic Shambling Human Legs (limping asymmetry)
    val leftKnee = Offset(cx - 8f * scale + lurch * 0.25f, y - 20f * scale)
    val rightKnee = Offset(cx + 9f * scale - lurch * 0.25f, y - 18f * scale)
    val leftFoot = Offset(cx - 10f * scale + lurch * 0.45f, y)
    val rightFoot = Offset(cx + 11f * scale - lurch * 0.45f, y)
    drawLine(color = lerpColor(pantsColor, Color.Black, 0.25f), start = Offset(cx - 7f * scale, y - 36f * scale), end = leftKnee, strokeWidth = 8.5f * scale, cap = StrokeCap.Round)
    drawLine(color = lerpColor(pantsColor, Color.Black, 0.42f), start = leftKnee, end = leftFoot, strokeWidth = 6.8f * scale, cap = StrokeCap.Round)
    drawLine(color = pantsColor, start = Offset(cx + 7f * scale, y - 36f * scale), end = rightKnee, strokeWidth = 8.5f * scale, cap = StrokeCap.Round)
    drawLine(color = lerpColor(pantsColor, Color.Black, 0.22f), start = rightKnee, end = rightFoot, strokeWidth = 6.8f * scale, cap = StrokeCap.Round)
    // Worn shoes / dark rubber slippers
    drawOval(color = Color(0xFF18181B), topLeft = Offset(leftFoot.x - 5f * scale, leftFoot.y - 3f * scale), size = Size(10f * scale, 5.5f * scale))
    drawOval(color = Color(0xFF18181B), topLeft = Offset(rightFoot.x - 5f * scale, rightFoot.y - 3f * scale), size = Size(10f * scale, 5.5f * scale))

    // Hunched Asymmetrical Human Torso (slumped shoulder + tattered clothing)
    val hunchOffset = headTilt * 0.45f
    val torsoPath = Path().apply {
        moveTo(cx - 17f * scale + hunchOffset, y - 70f * scale)
        lineTo(cx + 16f * scale + hunchOffset, y - 66f * scale)
        lineTo(cx + 12f * scale, y - 34f * scale)
        lineTo(cx - 12f * scale, y - 34f * scale)
        close()
    }
    drawPath(
        path = torsoPath,
        brush = Brush.horizontalGradient(
            colors = listOf(lerpColor(shirtColor, Color.Black, 0.34f), shirtColor, lerpColor(shirtColor, Color.Black, 0.48f)),
            startX = cx - 17f * scale,
            endX = cx + 17f * scale
        )
    )
    // Realistic dried bloodstains / torn shirt grime on chest
    if (zombie.hitFlashTimer <= 0f) {
        drawOval(
            color = Color(0xFF5F1414).copy(alpha = 0.65f),
            topLeft = Offset(cx - 6f * scale + hunchOffset * 0.5f, y - 60f * scale),
            size = Size(11f * scale, 15f * scale)
        )
    }
    if (zombie.type == ZombieType.BARANGAY_WORKER) {
        drawLine(
            color = Color(0xFFCA8A04).copy(alpha = 0.72f),
            start = Offset(cx - 13f * scale, y - 50f * scale),
            end = Offset(cx + 12f * scale, y - 49f * scale),
            strokeWidth = 2.8f * scale
        )
    }

    // Crooked Gaunt Arms Reaching Out (torn sleeves + pale clawed hands)
    val lShoulder = Offset(cx - 16f * scale + hunchOffset, y - 66f * scale)
    val lElbow = Offset(cx - 22f * scale, y - 48f * scale + lurch * 0.45f)
    val lHand = Offset(cx - 19f * scale, y - 36f * scale + lurch * 0.65f)
    drawLine(color = lerpColor(shirtColor, Color.Black, 0.2f), start = lShoulder, end = Offset((lShoulder.x + lElbow.x) * 0.5f, (lShoulder.y + lElbow.y) * 0.5f), strokeWidth = 7f * scale, cap = StrokeCap.Round)
    drawLine(color = skinShadow, start = Offset((lShoulder.x + lElbow.x) * 0.5f, (lShoulder.y + lElbow.y) * 0.5f), end = lElbow, strokeWidth = 5.5f * scale, cap = StrokeCap.Round)
    drawLine(color = skinLight, start = lElbow, end = lHand, strokeWidth = 4.8f * scale, cap = StrokeCap.Round)

    val rShoulder = Offset(cx + 15f * scale + hunchOffset, y - 63f * scale)
    val rElbow = Offset(cx + 22f * scale, y - 46f * scale - lurch * 0.45f)
    val rHand = Offset(cx + 19f * scale, y - 34f * scale - lurch * 0.65f)
    drawLine(color = lerpColor(shirtColor, Color.Black, 0.25f), start = rShoulder, end = Offset((rShoulder.x + rElbow.x) * 0.5f, (rShoulder.y + rElbow.y) * 0.5f), strokeWidth = 7f * scale, cap = StrokeCap.Round)
    drawLine(color = skinShadow, start = Offset((rShoulder.x + rElbow.x) * 0.5f, (rShoulder.y + rElbow.y) * 0.5f), end = rElbow, strokeWidth = 5.5f * scale, cap = StrokeCap.Round)
    drawLine(color = skinLight, start = rElbow, end = rHand, strokeWidth = 4.8f * scale, cap = StrokeCap.Round)

    // Crooked Neck & Gaunt Anatomical Zombie Skull/Face
    val zHeadCenter = Offset(cx + headTilt * 1.1f, y - 82f * scale)
    drawLine(
        color = skinShadow,
        start = Offset(cx + hunchOffset, y - 68f * scale),
        end = Offset(zHeadCenter.x, zHeadCenter.y + 8f * scale),
        strokeWidth = 6.5f * scale,
        cap = StrokeCap.Round
    )
    // Tapered human head oval
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(skinLight, skinShadow, bruiseTone),
            center = Offset(zHeadCenter.x - 3f * scale, zHeadCenter.y - 3f * scale),
            radius = 15f * scale
        ),
        topLeft = Offset(zHeadCenter.x - 10.5f * scale, zHeadCenter.y - 13f * scale),
        size = Size(21f * scale, 25f * scale)
    )

    if (zombie.type == ZombieType.HAZMAT_SCIENTIST) {
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF475569), Color(0xFF0F172A))),
            topLeft = Offset(zHeadCenter.x - 8.5f * scale, zHeadCenter.y - 6f * scale),
            size = Size(17f * scale, 9f * scale),
            cornerRadius = CornerRadius(3f * scale, 3f * scale)
        )
    } else {
        // Messy matted dark hair strands
        drawArc(
            color = Color(0xFF1C1917),
            startAngle = 175f,
            sweepAngle = 195f,
            useCenter = true,
            topLeft = Offset(zHeadCenter.x - 11f * scale, zHeadCenter.y - 14f * scale),
            size = Size(22f * scale, 16f * scale)
        )
        // Sunken dark eye sockets + small unsettling bloodshot pinprick pupils
        drawOval(color = Color(0xFF1F1617), topLeft = Offset(zHeadCenter.x - 6.8f * scale, zHeadCenter.y - 4f * scale), size = Size(5f * scale, 4.2f * scale))
        drawOval(color = Color(0xFF1F1617), topLeft = Offset(zHeadCenter.x + 1.8f * scale, zHeadCenter.y - 4f * scale), size = Size(5f * scale, 4.2f * scale))
        drawCircle(color = Color(0xFFDC2626), radius = 1.1f * scale, center = Offset(zHeadCenter.x - 4.3f * scale, zHeadCenter.y - 1.8f * scale))
        drawCircle(color = Color(0xFFDC2626), radius = 1.1f * scale, center = Offset(zHeadCenter.x + 4.3f * scale, zHeadCenter.y - 1.8f * scale))
        // Parted gaunt bloody jaw
        drawOval(color = Color(0xFF3B0D0D), topLeft = Offset(zHeadCenter.x - 3.5f * scale, zHeadCenter.y + 4.2f * scale), size = Size(7f * scale, 4.8f * scale))
    }

    if (zombie.type == ZombieType.CONTAMINATED_FARMER) {
        val hat = Path().apply {
            moveTo(zHeadCenter.x - 21f * scale, zHeadCenter.y - 7f * scale)
            lineTo(zHeadCenter.x, zHeadCenter.y - 20f * scale)
            lineTo(zHeadCenter.x + 21f * scale, zHeadCenter.y - 7f * scale)
            close()
        }
        drawPath(hat, brush = Brush.verticalGradient(listOf(Color(0xFFD6C28E), Color(0xFF786137))))
    }

    if (zombie.maxHp > 1) {
        val barW = 36f * scale
        drawRoundRect(
            color = Color(0xCC0F172A),
            topLeft = Offset(cx - barW / 2f, y - 104f * scale),
            size = Size(barW, 5.5f * scale),
            cornerRadius = CornerRadius(3f, 3f)
        )
        drawRoundRect(
            color = OutbreakRed,
            topLeft = Offset(cx - barW / 2f + 1f, y - 103f * scale),
            size = Size((barW - 2f) * (zombie.hp.toFloat() / zombie.maxHp), 3.5f * scale),
            cornerRadius = CornerRadius(3f, 3f)
        )
    }
}

private fun DrawScope.drawPerspectivePickup(
    pickup: PickupEntity,
    curve: RoadCurveState,
    horizonY: Float,
    w: Float,
    h: Float,
    time: Float
) {
    val baseY = projectY(pickup.zPos, horizonY, h)
    val cx = roadCenterX(pickup.zPos, curve) +
        laneNorm(pickup.lane) * halfRoadWidth(pickup.zPos, w)
    val scale = scaleAt(pickup.zPos) * (h / 740f).coerceIn(0.6f, 1.15f)
    val bob = sin(time * 5f + pickup.id) * 6f * scale
    val y = baseY - 22f * scale + bob

    val badgeColor = when {
        pickup.isWaterSupply -> Color(0xFF0EA5E9)
        pickup.weapon?.isTank == true -> Color(0xFF65A30D)
        pickup.weapon?.isLaser == true -> Color(0xFF06B6D4)
        pickup.weapon?.isExplosive == true -> OutbreakRed
        else -> HazardAmber
    }

    drawOval(
        color = Color.Black.copy(alpha = 0.25f),
        topLeft = Offset(cx - 20f * scale, baseY - 4f * scale),
        size = Size(40f * scale, 9f * scale)
    )

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(badgeColor.copy(alpha = 0.50f), Color.Transparent),
            center = Offset(cx, y),
            radius = 34f * scale
        ),
        radius = 34f * scale,
        center = Offset(cx, y)
    )
    drawCircle(
        brush = Brush.verticalGradient(listOf(lerpColor(badgeColor, Color.White, 0.22f), badgeColor)),
        radius = 21f * scale,
        center = Offset(cx, y)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.65f),
        radius = 21f * scale,
        center = Offset(cx, y),
        style = Stroke(1.8f * scale)
    )

    if (pickup.isWaterSupply) {
        drawRoundRect(
            color = Color(0xFFE0F2FE),
            topLeft = Offset(cx - 7f * scale, y - 12f * scale),
            size = Size(14f * scale, 24f * scale),
            cornerRadius = CornerRadius(4f * scale, 4f * scale)
        )
    } else {
        when (pickup.weapon) {
            WeaponType.AUTOMATIC_RIFLE, WeaponType.RIFLE -> {
                drawRoundRect(
                    color = Color(0xFF0F172A),
                    topLeft = Offset(cx - 13f * scale, y - 5f * scale),
                    size = Size(26f * scale, 10f * scale),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }
            WeaponType.LASER_RIFLE -> {
                drawLine(
                    color = Color(0xFFE0F2FE),
                    start = Offset(cx - 13f * scale, y + 7f * scale),
                    end = Offset(cx + 13f * scale, y - 7f * scale),
                    strokeWidth = 7.5f * scale,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = Color(0xFF67E8F9),
                    radius = 5f * scale,
                    center = Offset(cx + 11f * scale, y - 6f * scale)
                )
            }
            WeaponType.MISSILE_LAUNCHER -> {
                drawLine(
                    color = Color(0xFF1E293B),
                    start = Offset(cx - 14f * scale, y + 8f * scale),
                    end = Offset(cx + 14f * scale, y - 8f * scale),
                    strokeWidth = 10f * scale,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = HazardGold,
                    radius = 4.5f * scale,
                    center = Offset(cx + 13f * scale, y - 8f * scale)
                )
            }
            WeaponType.TANK -> {
                drawRoundRect(
                    color = Color(0xFF1A2E05),
                    topLeft = Offset(cx - 14f * scale, y - 8f * scale),
                    size = Size(28f * scale, 16f * scale),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawLine(
                    color = HazardGold,
                    start = Offset(cx, y - 8f * scale),
                    end = Offset(cx + 14f * scale, y - 14f * scale),
                    strokeWidth = 5f * scale,
                    cap = StrokeCap.Round
                )
            }
            null -> {}
        }
    }
}

private fun DrawScope.drawPerspectiveToxicPuddle(
    hazard: HazardPuddleEntity,
    curve: RoadCurveState,
    horizonY: Float,
    w: Float,
    h: Float,
    time: Float
) {
    val y = projectY(hazard.zPos, horizonY, h)
    val cx = roadCenterX(hazard.zPos, curve) +
        laneNorm(hazard.lane) * halfRoadWidth(hazard.zPos, w)
    val scale = scaleAt(hazard.zPos) * (h / 560f).coerceIn(0.8f, 1.5f) * hazard.radiusScale
    val pulse = 1f + sin(time * 5f + hazard.id) * 0.08f
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(ToxicLime.copy(alpha = 0.88f), ToxicEmerald.copy(alpha = 0.72f), Color.Transparent),
            center = Offset(cx, y),
            radius = 44f * scale * pulse
        ),
        topLeft = Offset(cx - 42f * scale * pulse, y - 11f * scale),
        size = Size(84f * scale * pulse, 24f * scale)
    )
}

private fun DrawScope.drawPerspectiveProjectile(
    proj: ProjectileEntity,
    curve: RoadCurveState,
    horizonY: Float,
    w: Float,
    h: Float
) {
    val y = projectY(proj.zPos, horizonY, h) - 36f * scaleAt(proj.zPos)
    val cx = roadCenterX(proj.zPos, curve) +
        proj.xNorm * halfRoadWidth(proj.zPos, w)
    val scale = scaleAt(proj.zPos) * (h / 560f).coerceIn(0.8f, 1.5f)

    when {
        proj.weapon.isTank -> {
            drawCircle(
                brush = Brush.radialGradient(listOf(Color.White, HazardGold, OutbreakRed), Offset(cx, y), 24f * scale),
                radius = 24f * scale,
                center = Offset(cx, y)
            )
        }
        proj.weapon.isExplosive -> {
            drawCircle(
                brush = Brush.radialGradient(listOf(Color.White, HazardGold, OutbreakRed, Color.Transparent), Offset(cx, y), 18f * scale),
                radius = 18f * scale,
                center = Offset(cx, y)
            )
            drawLine(
                color = HazardAmber.copy(alpha = 0.8f),
                start = Offset(cx, y + 6f * scale),
                end = Offset(cx, y + 28f * scale),
                strokeWidth = 7f * scale,
                cap = StrokeCap.Round
            )
        }
        proj.weapon.isLaser -> {
            drawLine(
                color = Color(0xFF22D3EE).copy(alpha = 0.55f),
                start = Offset(cx, y + 22f * scale),
                end = Offset(cx, y - 28f * scale),
                strokeWidth = 11f * scale,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White,
                start = Offset(cx, y + 18f * scale),
                end = Offset(cx, y - 24f * scale),
                strokeWidth = 4.5f * scale,
                cap = StrokeCap.Round
            )
        }
        else -> {
            drawLine(
                color = HazardGold,
                start = Offset(cx, y + 12f * scale),
                end = Offset(cx, y - 14f * scale),
                strokeWidth = 5f * scale,
                cap = StrokeCap.Round
            )
            drawCircle(color = Color.White, radius = 3.5f * scale, center = Offset(cx, y - 10f * scale))
        }
    }
}
