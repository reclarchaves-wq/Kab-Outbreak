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
import com.example.ui.theme.OsiasFemalePurple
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
            val isCh2 = uiState.selectedChapter == ChapterId.CHAPTER_2
            val progress = uiState.progressFraction
            val ch1Seg = if (isCh2) -1 else uiState.chapter1Segment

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

            // 6. Chapter 2 Lab Containment Valve Machine at Horizon when Active
            if (isCh2 && uiState.isValveEncounterActive) {
                drawLabValveAtHorizon(curve, horizonY, h, time, uiState.valveSealTaps)
            }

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

            // 10. Realistic 3D Post-Processing (Horizon Atmospheric Bloom + Subtle Optical Vignette)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        (if (isCh2) Color(0xFF14B8A6) else Color(0xFFF59E0B)).copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    startY = horizonY - 28f,
                    endY = horizonY + 54f
                ),
                topLeft = Offset(0f, (horizonY - 28f).coerceAtLeast(0f)),
                size = Size(w, 82f)
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Transparent,
                        Color(0xFF020617).copy(alpha = 0.36f)
                    ),
                    center = Offset(w * 0.5f, h * 0.52f),
                    radius = max(w, h) * 0.78f
                ),
                size = Size(w, h)
            )
        }

        // Floating Modern 3D HUD Callouts projected into curved elevated chase space
        if (canvasSize.width > 0 && canvasSize.height > 0) {
            val w = canvasSize.width.toFloat()
            val h = canvasSize.height.toFloat()
            val horizonY = h * 0.22f
            val isCh2 = uiState.selectedChapter == ChapterId.CHAPTER_2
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
    val heroScale = (h / 730f).coerceIn(0.65f, 1.38f)
    val isMale = uiState.selectedCharacter == CharacterChoice.OSIAS_MALE
    val uniformAccent = if (isMale) OsiasMaleBlue else OsiasFemalePurple

    if (uiState.equippedWeapon?.isTank == true) {
        val roadCenter = roadCenterX(z, curve)
        val roadHalfW = halfRoadWidth(z, w)
        val tankCenterX = roadCenter + uiState.playerXNorm * roadHalfW * 0.06f
        val tankHalfW = roadHalfW * 0.94f
        val tankScale = max(heroScale * 1.35f, (roadHalfW * 2f) / 185f)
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
        val hipY = y - 74f * heroScale
        val pantBase = if (isMale) Color(0xFF1E3A8A) else Color(0xFFD99B66)
        val pantDark = lerpColor(pantBase, Color(0xFF090D16), 0.36f)
        val hipSwayX = if (!isDodging && !isStriking) -stride * 6.0f * heroScale else 0f

        // 1. Articulated Running / Tucked / Landing / Combat Stance Legs
        val leftLegDrive = -stride // +1 when left leg drives forward
        val rightLegDrive = stride // +1 when right leg drives forward

        val leftKneeOffset: Offset
        val leftFootOffset: Offset
        val rightKneeOffset: Offset
        val rightFootOffset: Offset

        when {
            isDiveLaunch -> {
                // Swan-dive spring takeoff with legs trailing diagonally behind
                leftKneeOffset = Offset(drawPx - 20f * heroScale, hipY + 34f * heroScale)
                leftFootOffset = Offset(drawPx - 26f * heroScale, hipY + 66f * heroScale)
                rightKneeOffset = Offset(drawPx + 20f * heroScale, hipY + 38f * heroScale)
                rightFootOffset = Offset(drawPx + 24f * heroScale, hipY + 72f * heroScale)
            }
            isTumbleMid -> {
                // Tight Tomb Raider cannonball knee tuck pulled right up around torso
                val tuckPull = tuckFactor
                leftKneeOffset = Offset(drawPx - 28f * heroScale, hipY - 22f * heroScale * tuckPull + 12f * heroScale)
                leftFootOffset = Offset(drawPx - 16f * heroScale, hipY + 14f * heroScale * tuckPull + 12f * heroScale)
                rightKneeOffset = Offset(drawPx + 28f * heroScale, hipY - 22f * heroScale * tuckPull + 12f * heroScale)
                rightFootOffset = Offset(drawPx + 16f * heroScale, hipY + 14f * heroScale * tuckPull + 12f * heroScale)
            }
            isLandingCrouch -> {
                // Wide-legged Lara Croft 3-point superhero landing crouch
                leftKneeOffset = Offset(drawPx - 32f * heroScale, hipY + 24f * heroScale)
                leftFootOffset = Offset(drawPx - 38f * heroScale, y - 4f * heroScale)
                rightKneeOffset = Offset(drawPx + 32f * heroScale, hipY + 28f * heroScale)
                rightFootOffset = Offset(drawPx + 38f * heroScale, y - 4f * heroScale)
            }
            isMeleeStrike && comboMod == 2 -> {
                // Tornado spin strike with outstretched martial-arts kick leg!
                leftKneeOffset = Offset(drawPx - 18f * heroScale, hipY + 32f * heroScale)
                leftFootOffset = Offset(drawPx - 20f * heroScale, y - 4f * heroScale)
                rightKneeOffset = Offset(drawPx + 42f * heroScale * strikeEase + 18f * heroScale, hipY + 8f * heroScale)
                rightFootOffset = Offset(drawPx + 68f * heroScale * strikeEase + 22f * heroScale, hipY + 20f * heroScale)
            }
            isMeleeStrike -> {
                // Grounded Action-Star Combat Lunge Stance (wide athletic plant)
                val stanceSpread = (10f + 16f * strikeEase) * heroScale
                leftKneeOffset = Offset(drawPx - 24f * heroScale - stanceSpread * 0.45f, hipY + 28f * heroScale)
                leftFootOffset = Offset(drawPx - 28f * heroScale - stanceSpread, y - 4f * heroScale)
                rightKneeOffset = Offset(drawPx + 24f * heroScale + stanceSpread * 0.45f, hipY + 32f * heroScale)
                rightFootOffset = Offset(drawPx + 28f * heroScale + stanceSpread, y - 4f * heroScale)
            }
            else -> {
                // Real Running Biomechanics (runs continuously even while auto-shooting!): Forward knee drive + high rear heel kick-up!
                val lFwd = max(0f, leftLegDrive)
                val lBack = max(0f, -leftLegDrive)
                val rFwd = max(0f, rightLegDrive)
                val rBack = max(0f, -rightLegDrive)

                leftKneeOffset = Offset(
                    drawPx - 18f * heroScale + hipSwayX * 0.5f,
                    hipY + 32f * heroScale - lFwd * 18f * heroScale + lBack * 6f * heroScale
                )
                leftFootOffset = Offset(
                    drawPx - 21f * heroScale + hipSwayX * 0.3f,
                    y - 5f * heroScale - lFwd * 12f * heroScale - lBack * 32f * heroScale
                )
                rightKneeOffset = Offset(
                    drawPx + 18f * heroScale + hipSwayX * 0.5f,
                    hipY + 32f * heroScale - rFwd * 18f * heroScale + rBack * 6f * heroScale
                )
                rightFootOffset = Offset(
                    drawPx + 21f * heroScale + hipSwayX * 0.3f,
                    y - 5f * heroScale - rFwd * 12f * heroScale - rBack * 32f * heroScale
                )
            }
        }

        // Draw Left & Right Thighs + Shins
        drawLine(
            brush = Brush.horizontalGradient(listOf(pantDark, pantBase)),
            start = Offset(drawPx - 16f * heroScale + hipSwayX, hipY),
            end = leftKneeOffset,
            strokeWidth = 20f * heroScale,
            cap = StrokeCap.Round
        )
        drawLine(
            brush = Brush.horizontalGradient(listOf(pantDark, pantBase)),
            start = leftKneeOffset,
            end = leftFootOffset,
            strokeWidth = 16f * heroScale,
            cap = StrokeCap.Round
        )
        drawLine(
            brush = Brush.horizontalGradient(listOf(pantBase, pantDark)),
            start = Offset(drawPx + 16f * heroScale + hipSwayX, hipY),
            end = rightKneeOffset,
            strokeWidth = 20f * heroScale,
            cap = StrokeCap.Round
        )
        drawLine(
            brush = Brush.horizontalGradient(listOf(pantBase, pantDark)),
            start = rightKneeOffset,
            end = rightFootOffset,
            strokeWidth = 16f * heroScale,
            cap = StrokeCap.Round
        )

        // Tactical Knee Pads & Combat Boots
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF475569), Color(0xFF1E293B))),
            topLeft = Offset(leftKneeOffset.x - 10f * heroScale, leftKneeOffset.y - 8f * heroScale),
            size = Size(20f * heroScale, 16f * heroScale),
            cornerRadius = CornerRadius(6f * heroScale, 6f * heroScale)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF475569), Color(0xFF1E293B))),
            topLeft = Offset(rightKneeOffset.x - 10f * heroScale, rightKneeOffset.y - 8f * heroScale),
            size = Size(20f * heroScale, 16f * heroScale),
            cornerRadius = CornerRadius(6f * heroScale, 6f * heroScale)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF090D16))),
            topLeft = Offset(leftFootOffset.x - 12f * heroScale, leftFootOffset.y - 6f * heroScale),
            size = Size(24f * heroScale, 15f * heroScale),
            cornerRadius = CornerRadius(6f * heroScale, 6f * heroScale)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF090D16))),
            topLeft = Offset(rightFootOffset.x - 12f * heroScale, rightFootOffset.y - 6f * heroScale),
            size = Size(24f * heroScale, 15f * heroScale),
            cornerRadius = CornerRadius(6f * heroScale, 6f * heroScale)
        )

        // Female Pleated Skirt with dynamic sway
        if (!isMale) {
            val skirtPath = Path().apply {
                moveTo(drawPx - 28f * heroScale + hipSwayX, y - 82f * heroScale)
                lineTo(drawPx + 28f * heroScale + hipSwayX, y - 82f * heroScale)
                lineTo(drawPx + 42f * heroScale + hipSwayX * 1.25f, y - 44f * heroScale)
                lineTo(drawPx - 42f * heroScale + hipSwayX * 1.25f, y - 44f * heroScale)
                close()
            }
            drawPath(
                path = skirtPath,
                brush = Brush.verticalGradient(listOf(uniformAccent, lerpColor(uniformAccent, Color(0xFF1E1B4B), 0.45f)))
            )
            for (pleat in listOf(-18f, -6f, 6f, 18f)) {
                drawLine(
                    color = Color.Black.copy(alpha = 0.24f),
                    start = Offset(drawPx + pleat * 0.7f * heroScale + hipSwayX, y - 80f * heroScale),
                    end = Offset(drawPx + pleat * 1.15f * heroScale + hipSwayX * 1.25f, y - 45f * heroScale),
                    strokeWidth = 2.5f * heroScale
                )
            }
        }

        // 2. Tapered Anatomical Upper Torso & Strong Athletic Shoulder Counter-Rotation
        val shoulderY = y - 146f * heroScale
        val waistY = y - 76f * heroScale
        val shoulderTwistX = if (!isDodging && !isStriking) stride * 7.5f * heroScale else 0f
        val leftShoulderBob = if (!isDodging && !isStriking) -stride * 6.0f * heroScale else 0f
        val rightShoulderBob = if (!isDodging && !isStriking) stride * 6.0f * heroScale else 0f

        val torsoPath = Path().apply {
            moveTo(drawPx + leanX * 0.4f + shoulderTwistX - 42f * heroScale, shoulderY + 6f * heroScale + leftShoulderBob)
            quadraticTo(
                drawPx + leanX * 0.4f + shoulderTwistX,
                shoulderY - 8f * heroScale,
                drawPx + leanX * 0.4f + shoulderTwistX + 42f * heroScale,
                shoulderY + 6f * heroScale + rightShoulderBob
            )
            lineTo(drawPx + 29f * heroScale + hipSwayX, waistY)
            lineTo(drawPx - 29f * heroScale + hipSwayX, waistY)
            close()
        }
        drawPath(
            path = torsoPath,
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFFCBD5E1), Color(0xFFF8FAFC), Color(0xFF94A3B8)),
                startX = drawPx - 42f * heroScale,
                endX = drawPx + 42f * heroScale
            )
        )
        val collarPath = Path().apply {
            moveTo(drawPx + leanX * 0.4f + shoulderTwistX - 22f * heroScale, shoulderY - 1f * heroScale)
            lineTo(drawPx + leanX * 0.4f + shoulderTwistX + 22f * heroScale, shoulderY - 1f * heroScale)
            lineTo(drawPx + leanX * 0.4f + shoulderTwistX + 16f * heroScale, shoulderY + 12f * heroScale)
            lineTo(drawPx + leanX * 0.4f + shoulderTwistX - 16f * heroScale, shoulderY + 12f * heroScale)
            close()
        }
        drawPath(
            path = collarPath,
            brush = Brush.verticalGradient(listOf(lerpColor(uniformAccent, Color.White, 0.15f), uniformAccent))
        )

        // 3. Left Arm Kinematics (Exaggerated Running Swing Outside Silhouette / Tomb Raider Dive & Tuck / Action-Star Counterbalance)
        val leftShoulder = Offset(
            drawPx + leanX * 0.4f + shoulderTwistX - 38f * heroScale,
            shoulderY + 12f * heroScale + leftShoulderBob
        )
        val leftArmDrive = stride // Opposite to left leg! Pumps HIGH when right leg drives forward
        val leftElbow: Offset
        val leftHand: Offset

        when {
            isDiveLaunch -> {
                // Tomb Raider swan-dive arms flung wide
                leftElbow = Offset(leftShoulder.x - 28f * heroScale, leftShoulder.y - 12f * heroScale)
                leftHand = Offset(leftShoulder.x - 46f * heroScale, leftShoulder.y - 34f * heroScale)
            }
            isTumbleMid -> {
                // Arms wrapped tightly across shins during somersault
                leftElbow = Offset(drawPx - 38f * heroScale, shoulderY + 24f * heroScale)
                leftHand = Offset(drawPx - 14f * heroScale, shoulderY + 46f * heroScale)
            }
            isLandingCrouch -> {
                // Lara Croft 3-point superhero landing hand braced straight onto the pavement!
                leftElbow = Offset(drawPx - 48f * heroScale, y - 90f * heroScale)
                leftHand = Offset(drawPx - 44f * heroScale, y - 10f * heroScale)
            }
            isRangedStrike -> {
                when (comboMod) {
                    0 -> {
                        // Two-handed C-clamp tactical grip sweeping up under weapon
                        leftElbow = Offset(drawPx - 10f * heroScale, shoulderY + 24f * heroScale)
                        leftHand = Offset(drawPx + 38f * heroScale, shoulderY + 16f * heroScale - snapPulse * 18f * heroScale)
                    }
                    1 -> {
                        // Dramatic John Woo flared off-hand counterbalance
                        leftElbow = Offset(drawPx - 68f * heroScale, shoulderY + 6f * heroScale)
                        leftHand = Offset(drawPx - 88f * heroScale, shoulderY - 22f * heroScale)
                    }
                    else -> {
                        // 360° Gun-Fu Spin counterbalance whip
                        leftElbow = Offset(drawPx - 62f * heroScale, shoulderY + 14f * heroScale)
                        leftHand = Offset(drawPx - 80f * heroScale, shoulderY - 8f * heroScale)
                    }
                }
            }
            isMeleeStrike -> {
                // Martial-arts off-hand guard / whip counterbalance
                leftElbow = Offset(drawPx - 62f * heroScale, shoulderY + 12f * heroScale)
                leftHand = Offset(drawPx - 82f * heroScale, shoulderY - 18f * heroScale * strikeEase)
            }
            else -> {
                // Real Running Arm Swing! Kept clearly outside the backpack silhouette so every pump reads crisply from behind
                val lArmFwd = max(0f, leftArmDrive)
                val lArmBack = max(0f, -leftArmDrive)
                val pumpScale = if (uiState.isSprinting) 1.25f else 1.0f
                leftElbow = Offset(
                    leftShoulder.x - 16f * heroScale - lArmBack * 20f * heroScale * pumpScale,
                    leftShoulder.y + 24f * heroScale - lArmFwd * 6f * heroScale - lArmBack * 18f * heroScale * pumpScale
                )
                leftHand = Offset(
                    leftShoulder.x - 10f * heroScale - lArmBack * 18f * heroScale * pumpScale,
                    leftShoulder.y + 38f * heroScale - lArmFwd * 48f * heroScale * pumpScale - lArmBack * 22f * heroScale * pumpScale
                )
            }
        }

        drawLine(
            color = Color(0xFFE2E8F0),
            start = leftShoulder,
            end = Offset((leftShoulder.x + leftElbow.x) * 0.5f, (leftShoulder.y + leftElbow.y) * 0.5f),
            strokeWidth = 18f * heroScale,
            cap = StrokeCap.Round
        )
        drawLine(
            brush = Brush.linearGradient(listOf(Color(0xFFE0A978), Color(0xFFB87B48))),
            start = Offset((leftShoulder.x + leftElbow.x) * 0.5f, (leftShoulder.y + leftElbow.y) * 0.5f),
            end = leftElbow,
            strokeWidth = 14f * heroScale,
            cap = StrokeCap.Round
        )
        drawLine(
            brush = Brush.linearGradient(listOf(Color(0xFFE0A978), Color(0xFFB87B48))),
            start = leftElbow,
            end = leftHand,
            strokeWidth = 12.5f * heroScale,
            cap = StrokeCap.Round
        )

        // Handheld Flashlight & Warm Conical Beam (swings dynamically with left hand while running!)
        if (!isDodging) {
            val swingBeamX = if (isStriking) 0f else (leftHand.x - leftShoulder.x) * 1.1f
            val beamDirX = drawPx + (curve.turnDir * 42f - 32f) * heroScale + swingBeamX
            val beamFarY = y - 165f * heroScale
            val flashlightCone = Path().apply {
                moveTo(leftHand.x, leftHand.y - 4f * heroScale)
                lineTo(beamDirX - 52f * heroScale, beamFarY)
                lineTo(beamDirX + 34f * heroScale, beamFarY)
                close()
            }
            drawPath(
                path = flashlightCone,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFFFDE047).copy(alpha = 0.08f),
                        Color(0xFFFEF08A).copy(alpha = 0.24f)
                    ),
                    startY = beamFarY,
                    endY = leftHand.y
                )
            )
            drawRoundRect(
                color = Color(0xFF1E293B),
                topLeft = Offset(leftHand.x - 5f * heroScale, leftHand.y - 12f * heroScale),
                size = Size(11f * heroScale, 15f * heroScale),
                cornerRadius = CornerRadius(3f * heroScale, 3f * heroScale)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFFBEB), Color(0xFFFDE047).copy(alpha = 0.65f), Color.Transparent),
                    center = Offset(leftHand.x, leftHand.y - 12f * heroScale),
                    radius = 22f * heroScale
                ),
                radius = 22f * heroScale,
                center = Offset(leftHand.x, leftHand.y - 12f * heroScale)
            )
        }

        // 4. 3D Sculpted Tactical Backpack with Dynamic Stride Rock
        val bpCenterX = drawPx + leanX * 0.45f + shoulderTwistX * 0.65f
        for (side in listOf(-1f, 1f)) {
            drawLine(
                color = Color(0xFF1F2937),
                start = Offset(bpCenterX + side * 24f * heroScale, shoulderY + 4f * heroScale),
                end = Offset(bpCenterX + side * 32f * heroScale, y - 94f * heroScale),
                strokeWidth = 9f * heroScale,
                cap = StrokeCap.Round
            )
        }
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.28f),
            topLeft = Offset(bpCenterX - 30f * heroScale, shoulderY + 12f * heroScale),
            size = Size(60f * heroScale, 68f * heroScale),
            cornerRadius = CornerRadius(15f * heroScale, 15f * heroScale)
        )
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFF364132), Color(0xFF55634B), Color(0xFF283024)),
                startX = bpCenterX - 30f * heroScale,
                endX = bpCenterX + 30f * heroScale
            ),
            topLeft = Offset(bpCenterX - 30f * heroScale, shoulderY + 8f * heroScale),
            size = Size(60f * heroScale, 66f * heroScale),
            cornerRadius = CornerRadius(15f * heroScale, 15f * heroScale)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF6B7B5E), Color(0xFF434E3C))),
            topLeft = Offset(bpCenterX - 28f * heroScale, shoulderY + 8f * heroScale),
            size = Size(56f * heroScale, 24f * heroScale),
            cornerRadius = CornerRadius(12f * heroScale, 12f * heroScale)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF47553F), Color(0xFF252D21))),
            topLeft = Offset(bpCenterX - 22f * heroScale, shoulderY + 40f * heroScale),
            size = Size(44f * heroScale, 26f * heroScale),
            cornerRadius = CornerRadius(8f * heroScale, 8f * heroScale)
        )
        drawLine(
            color = ToxicLime,
            start = Offset(bpCenterX - 16f * heroScale, shoulderY + 36f * heroScale),
            end = Offset(bpCenterX + 16f * heroScale, shoulderY + 36f * heroScale),
            strokeWidth = 3.5f * heroScale,
            cap = StrokeCap.Round
        )

        // 5. Neck & 3D Head + Dynamic Hair / Ponytail Whip
        val headCenter = Offset(drawPx + leanX * 0.55f, y - 176f * heroScale)
        drawLine(
            brush = Brush.verticalGradient(listOf(Color(0xFFB87B48), Color(0xFFD99B66))),
            start = Offset(headCenter.x, headCenter.y + 18f * heroScale),
            end = Offset(drawPx + leanX * 0.4f + shoulderTwistX, shoulderY + 4f * heroScale),
            strokeWidth = 18f * heroScale,
            cap = StrokeCap.Round
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFECC094), Color(0xFFD59660), Color(0xFFA66B3B)),
                center = Offset(headCenter.x - 7f * heroScale, headCenter.y - 6f * heroScale),
                radius = 30f * heroScale
            ),
            radius = 27f * heroScale,
            center = headCenter
        )
        drawOval(
            color = Color(0xFFC48652),
            topLeft = Offset(headCenter.x - 30f * heroScale, headCenter.y - 6f * heroScale),
            size = Size(7f * heroScale, 13f * heroScale)
        )
        drawOval(
            color = Color(0xFFC48652),
            topLeft = Offset(headCenter.x + 23f * heroScale, headCenter.y - 6f * heroScale),
            size = Size(7f * heroScale, 13f * heroScale)
        )
        drawArc(
            brush = Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF0F172A), Color(0xFF060911))),
            startAngle = 148f,
            sweepAngle = 244f,
            useCenter = true,
            topLeft = Offset(headCenter.x - 28f * heroScale, headCenter.y - 30f * heroScale),
            size = Size(56f * heroScale, 52f * heroScale)
        )
        drawArc(
            color = Color(0xFF60A5FA).copy(alpha = 0.28f),
            startAngle = 200f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(headCenter.x - 24f * heroScale, headCenter.y - 26f * heroScale),
            size = Size(48f * heroScale, 42f * heroScale),
            style = Stroke(width = 3.2f * heroScale, cap = StrokeCap.Round)
        )
        if (!isMale) {
            val tailSway = (sin(gaitPhase) * 12f + (if (isStriking) 18f * strikeEase else 0f)) * heroScale
            val ponytailPath = Path().apply {
                moveTo(headCenter.x - 6f * heroScale, headCenter.y + 4f * heroScale)
                quadraticTo(headCenter.x + 12f * heroScale + tailSway, headCenter.y + 18f * heroScale, headCenter.x + 4f * heroScale + tailSway, headCenter.y + 42f * heroScale)
                quadraticTo(headCenter.x - 10f * heroScale + tailSway * 0.6f, headCenter.y + 24f * heroScale, headCenter.x - 6f * heroScale, headCenter.y + 4f * heroScale)
                close()
            }
            drawPath(
                path = ponytailPath,
                brush = Brush.verticalGradient(listOf(Color(0xFF1E293B), Color(0xFF060911)))
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(Color(0xFFE9D5FF), OsiasFemalePurple), Offset(headCenter.x, headCenter.y + 3f * heroScale), 8f * heroScale),
                radius = 6.5f * heroScale,
                center = Offset(headCenter.x + tailSway * 0.2f, headCenter.y + 4f * heroScale)
            )
        }

        // 6. Right Arm Kinematics (Exaggerated Running Swing Outside Silhouette / Tomb Raider Dive & Landing / Action-Star Strike & Gun Recoil)
        val rightShoulder = Offset(
            drawPx + leanX * 0.4f + shoulderTwistX + 38f * heroScale,
            shoulderY + 12f * heroScale + rightShoulderBob
        )
        val rightArmDrive = -stride // Opposite to right leg! Pumps HIGH when left leg drives forward
        val rightElbow: Offset
        val handEnd: Offset

        when {
            isDiveLaunch -> {
                rightElbow = Offset(rightShoulder.x + 28f * heroScale, rightShoulder.y - 12f * heroScale)
                handEnd = Offset(rightShoulder.x + 46f * heroScale, rightShoulder.y - 34f * heroScale)
            }
            isTumbleMid -> {
                rightElbow = Offset(drawPx + 38f * heroScale, shoulderY + 24f * heroScale)
                handEnd = Offset(drawPx + 14f * heroScale, shoulderY + 46f * heroScale)
            }
            isLandingCrouch -> {
                // Weapon arm cocked out aggressively on superhero landing
                rightElbow = Offset(drawPx + 58f * heroScale, shoulderY + 18f * heroScale)
                handEnd = Offset(drawPx + 76f * heroScale, shoulderY + 4f * heroScale)
            }
            isRangedStrike -> {
                // Action-Star Gun Aim + Crisp Muzzle Recoil Whip!
                val recoilKick = snapPulse * 22f * heroScale
                val aimX = if (comboMod == 0) drawPx + 42f * heroScale else drawPx + 66f * heroScale
                rightElbow = Offset(drawPx + 56f * heroScale, shoulderY + 16f * heroScale - recoilKick * 0.45f)
                handEnd = Offset(aimX, shoulderY + 16f * heroScale - recoilKick)
            }
            isMeleeStrike -> {
                // Dynamic 3-Combo Action-Star Slash Arm Arc
                val sweep = (strikeT * 2f - 1f) // -1..+1
                when (comboMod) {
                    0 -> {
                        // Flying Jump-Step Overhead-to-Lower-Left Power Cleave
                        rightElbow = Offset(drawPx + (60f - 34f * strikeT) * heroScale, shoulderY + (-18f + 42f * strikeT) * heroScale)
                        handEnd = Offset(drawPx + (74f - 104f * strikeT) * heroScale, shoulderY + (-46f + 88f * strikeT) * heroScale)
                    }
                    1 -> {
                        // Deep Horse-Stance Horizontal Cross-Sweep
                        rightElbow = Offset(drawPx + (8f + 58f * strikeT) * heroScale, shoulderY + 18f * heroScale)
                        handEnd = Offset(drawPx + (-44f + 128f * strikeT) * heroScale, shoulderY + (26f - 28f * sweep) * heroScale)
                    }
                    else -> {
                        // 360° Whirlwind Tornado Strike Outstretched Arm
                        rightElbow = Offset(drawPx + 60f * heroScale, shoulderY + 6f * heroScale)
                        handEnd = Offset(drawPx + 84f * heroScale, shoulderY + 2f * heroScale)
                    }
                }
            }
            else -> {
                // Real Running Arm Swing! Kept clearly outside torso/backpack silhouette so weapon & arm swing reads vividly
                val rArmFwd = max(0f, rightArmDrive)
                val rArmBack = max(0f, -rightArmDrive)
                val pumpScale = if (uiState.isSprinting) 1.25f else 1.0f
                rightElbow = Offset(
                    rightShoulder.x + 16f * heroScale + rArmBack * 20f * heroScale * pumpScale,
                    rightShoulder.y + 24f * heroScale - rArmFwd * 6f * heroScale - rArmBack * 18f * heroScale * pumpScale
                )
                handEnd = Offset(
                    rightShoulder.x + 10f * heroScale + rArmBack * 18f * heroScale * pumpScale,
                    rightShoulder.y + 38f * heroScale - rArmFwd * 48f * heroScale * pumpScale - rArmBack * 22f * heroScale * pumpScale
                )
            }
        }

        drawLine(
            color = Color(0xFFF1F5F9),
            start = rightShoulder,
            end = Offset((rightShoulder.x + rightElbow.x) * 0.5f, (rightShoulder.y + rightElbow.y) * 0.5f),
            strokeWidth = 18f * heroScale,
            cap = StrokeCap.Round
        )
        drawLine(
            brush = Brush.linearGradient(listOf(Color(0xFFE0A978), Color(0xFFB87B48))),
            start = Offset((rightShoulder.x + rightElbow.x) * 0.5f, (rightShoulder.y + rightElbow.y) * 0.5f),
            end = rightElbow,
            strokeWidth = 14f * heroScale,
            cap = StrokeCap.Round
        )
        drawLine(
            brush = Brush.linearGradient(listOf(Color(0xFFE0A978), Color(0xFFB87B48))),
            start = rightElbow,
            end = handEnd,
            strokeWidth = 13f * heroScale,
            cap = StrokeCap.Round
        )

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

    // Commander Hatch with Osias
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFFECC094), Color(0xFFB87B48)), Offset(px - 4f * tankScale, ty - 165f * tankScale), 22f * tankScale),
        radius = 19f * tankScale,
        center = Offset(px, ty - 162f * tankScale)
    )
    drawArc(
        color = if (isMale) Color(0xFF1E293B) else uniformAccent,
        startAngle = 150f,
        sweepAngle = 240f,
        useCenter = true,
        topLeft = Offset(px - 20f * tankScale, ty - 184f * tankScale),
        size = Size(40f * tankScale, 36f * tankScale)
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
    val scale = scaleAt(zombie.zPos) * (h / 560f).coerceIn(0.8f, 1.5f)
    val phase = time * 6.5f + zombie.id * 1.3f
    val lurch = sin(phase) * 5.5f * scale
    val headTilt = cos(phase * 0.7f) * 3.5f * scale
    val y = baseY - abs(lurch) * 0.35f

    val bodyColor = when {
        zombie.hitFlashTimer > 0f -> Color.White
        zombie.type == ZombieType.CONTAMINATED_FARMER -> Color(0xFF4D7C0F)
        zombie.type == ZombieType.BARANGAY_WORKER -> Color(0xFFEA580C)
        zombie.type == ZombieType.INFECTED_FISHERMAN -> Color(0xFF0F766E)
        zombie.type == ZombieType.TRICYCLE_INFECTED -> Color(0xFF1D4ED8)
        zombie.type == ZombieType.CANAL_MUTANT -> Color(0xFF15803D)
        else -> HazardAmber
    }
    val skinColor = if (zombie.hitFlashTimer > 0f) Color.White
    else if (zombie.type == ZombieType.HAZMAT_SCIENTIST) HazardGold
    else Color(0xFF6EE7B7)

    // Wet concrete reflection smear beneath zombie + soft contact shadow
    drawOval(
        brush = Brush.verticalGradient(
            colors = listOf(Color.Black.copy(alpha = 0.34f), Color(0xFF0F172A).copy(alpha = 0.14f), Color.Transparent),
            startY = baseY,
            endY = baseY + 42f * scale
        ),
        topLeft = Offset(cx - 18f * scale, baseY),
        size = Size(36f * scale, 42f * scale)
    )
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color.Black.copy(alpha = 0.52f), Color.Transparent),
            center = Offset(cx, baseY + 2f * scale),
            radius = 34f * scale
        ),
        topLeft = Offset(cx - 34f * scale, baseY - 6f * scale),
        size = Size(68f * scale, 16f * scale)
    )

    // Eerie cyan-teal mist halo behind shambling zombie
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF2DD4BF).copy(alpha = 0.22f), Color.Transparent),
            center = Offset(cx, y - 50f * scale),
            radius = 44f * scale
        ),
        radius = 44f * scale,
        center = Offset(cx, y - 50f * scale)
    )

    // Articulated 3D Shambling Legs
    val leftKnee = Offset(cx - 10f * scale + lurch * 0.25f, y - 16f * scale)
    val rightKnee = Offset(cx + 10f * scale - lurch * 0.25f, y - 16f * scale)
    drawLine(color = Color(0xFF1E293B), start = Offset(cx - 8f * scale, y - 30f * scale), end = leftKnee, strokeWidth = 10f * scale, cap = StrokeCap.Round)
    drawLine(color = Color(0xFF0F172A), start = leftKnee, end = Offset(cx - 12f * scale + lurch * 0.45f, y), strokeWidth = 8.5f * scale, cap = StrokeCap.Round)
    drawLine(color = Color(0xFF334155), start = Offset(cx + 8f * scale, y - 30f * scale), end = rightKnee, strokeWidth = 10f * scale, cap = StrokeCap.Round)
    drawLine(color = Color(0xFF1E293B), start = rightKnee, end = Offset(cx + 12f * scale - lurch * 0.45f, y), strokeWidth = 8.5f * scale, cap = StrokeCap.Round)

    // Hunched Tapered 3D Torso with Shoulder Rim Light
    val torsoPath = Path().apply {
        moveTo(cx - 22f * scale + headTilt * 0.4f, y - 64f * scale)
        lineTo(cx + 22f * scale + headTilt * 0.4f, y - 64f * scale)
        lineTo(cx + 15f * scale, y - 28f * scale)
        lineTo(cx - 15f * scale, y - 28f * scale)
        close()
    }
    drawPath(
        path = torsoPath,
        brush = Brush.horizontalGradient(
            colors = listOf(lerpColor(bodyColor, Color.Black, 0.32f), bodyColor, lerpColor(bodyColor, Color.Black, 0.45f)),
            startX = cx - 22f * scale,
            endX = cx + 22f * scale
        )
    )
    if (zombie.type == ZombieType.BARANGAY_WORKER) {
        drawLine(
            color = Color(0xFFFEF08A).copy(alpha = 0.85f),
            start = Offset(cx - 16f * scale, y - 46f * scale),
            end = Offset(cx + 16f * scale, y - 46f * scale),
            strokeWidth = 3.5f * scale
        )
    }

    // Articulated Outstretched Arms Reaching Toward Camera
    drawLine(
        color = lerpColor(bodyColor, Color.Black, 0.2f),
        start = Offset(cx - 20f * scale + headTilt * 0.4f, y - 60f * scale),
        end = Offset(cx - 28f * scale, y - 42f * scale + lurch * 0.5f),
        strokeWidth = 8f * scale,
        cap = StrokeCap.Round
    )
    drawLine(
        color = skinColor,
        start = Offset(cx - 28f * scale, y - 42f * scale + lurch * 0.5f),
        end = Offset(cx - 23f * scale, y - 34f * scale + lurch * 0.7f),
        strokeWidth = 6.5f * scale,
        cap = StrokeCap.Round
    )
    drawLine(
        color = lerpColor(bodyColor, Color.Black, 0.2f),
        start = Offset(cx + 20f * scale + headTilt * 0.4f, y - 60f * scale),
        end = Offset(cx + 28f * scale, y - 42f * scale - lurch * 0.5f),
        strokeWidth = 8f * scale,
        cap = StrokeCap.Round
    )
    drawLine(
        color = skinColor,
        start = Offset(cx + 28f * scale, y - 42f * scale - lurch * 0.5f),
        end = Offset(cx + 23f * scale, y - 34f * scale - lurch * 0.7f),
        strokeWidth = 6.5f * scale,
        cap = StrokeCap.Round
    )

    // 3D Sculpted Head with Glowing Eyes
    val zHeadCenter = Offset(cx + headTilt, y - 80f * scale)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(skinColor, lerpColor(skinColor, Color(0xFF064E3B), 0.52f)),
            center = Offset(zHeadCenter.x - 4f * scale, zHeadCenter.y - 4f * scale),
            radius = 19f * scale
        ),
        radius = 16.5f * scale,
        center = zHeadCenter
    )
    if (zombie.type == ZombieType.HAZMAT_SCIENTIST) {
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(ToxicLime.copy(alpha = 0.85f), Color(0xFF0F766E))),
            topLeft = Offset(zHeadCenter.x - 11f * scale, zHeadCenter.y - 8f * scale),
            size = Size(22f * scale, 11f * scale),
            cornerRadius = CornerRadius(4f * scale, 4f * scale)
        )
    } else {
        drawCircle(color = OutbreakRed, radius = 3.2f * scale, center = Offset(zHeadCenter.x - 5.5f * scale, zHeadCenter.y - 2f * scale))
        drawCircle(color = Color(0xFFFCA5A5), radius = 1.4f * scale, center = Offset(zHeadCenter.x - 5.5f * scale, zHeadCenter.y - 2f * scale))
        drawCircle(color = OutbreakRed, radius = 3.2f * scale, center = Offset(zHeadCenter.x + 5.5f * scale, zHeadCenter.y - 2f * scale))
        drawCircle(color = Color(0xFFFCA5A5), radius = 1.4f * scale, center = Offset(zHeadCenter.x + 5.5f * scale, zHeadCenter.y - 2f * scale))
    }

    if (zombie.type == ZombieType.CONTAMINATED_FARMER) {
        val hat = Path().apply {
            moveTo(zHeadCenter.x - 28f * scale, zHeadCenter.y - 8f * scale)
            lineTo(zHeadCenter.x, zHeadCenter.y - 26f * scale)
            lineTo(zHeadCenter.x + 28f * scale, zHeadCenter.y - 8f * scale)
            close()
        }
        drawPath(hat, brush = Brush.verticalGradient(listOf(Color(0xFFFEF08A), Color(0xFFA16207))))
    }

    if (zombie.maxHp > 1) {
        val barW = 44f * scale
        drawRoundRect(
            color = Color(0xCC0F172A),
            topLeft = Offset(cx - barW / 2f, y - 114f * scale),
            size = Size(barW, 7f * scale),
            cornerRadius = CornerRadius(4f, 4f)
        )
        drawRoundRect(
            color = OutbreakRed,
            topLeft = Offset(cx - barW / 2f + 1f, y - 113f * scale),
            size = Size((barW - 2f) * (zombie.hp.toFloat() / zombie.maxHp), 5f * scale),
            cornerRadius = CornerRadius(4f, 4f)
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
    val scale = scaleAt(pickup.zPos) * (h / 560f).coerceIn(0.8f, 1.5f)
    val bob = sin(time * 5f + pickup.id) * 7f * scale
    val y = baseY - 26f * scale + bob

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
