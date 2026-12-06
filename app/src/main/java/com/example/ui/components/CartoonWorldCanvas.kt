package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
                var verticalAccum = 0f
                detectDragGestures(
                    onDragStart = { verticalAccum = 0f },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val deltaNorm = (dragAmount.x / (w * 0.38f))
                        if (abs(deltaNorm) > 0.002f) {
                            onMoveHorizontal(deltaNorm)
                        }
                        verticalAccum += dragAmount.y
                        if (verticalAccum < -55f) {
                            onSwipeUpDodge()
                            verticalAccum = 0f
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { offset ->
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        if (offset.y < h * 0.42f) {
                            onTapFire()
                        } else {
                            val relX = offset.x / w
                            val lane = when {
                                relX < 0.36f -> 0
                                relX > 0.64f -> 2
                                else -> 1
                            }
                            onTapLane(lane)
                        }
                    }
                )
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
        val bobTank = abs(sin(time * 12f)) * 4f * heroScale
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color.Black.copy(alpha = 0.52f), Color.Black.copy(alpha = 0.18f), Color.Transparent),
                center = Offset(px, baseY + 2f * heroScale),
                radius = 72f * heroScale
            ),
            topLeft = Offset(px - 72f * heroScale, baseY - 12f * heroScale),
            size = Size(144f * heroScale, 28f * heroScale)
        )
        drawForegroundRealisticTank(px, baseY - bobTank, heroScale, isMale, uniformAccent, uiState.strikeAnimTimer, time)
        return
    }

    val weapon = uiState.equippedWeapon
    val isDodging = uiState.dodgeTimer > 0f
    val dodgeT = if (isDodging) (1f - (uiState.dodgeTimer / 0.54f)).coerceIn(0f, 1f) else 0f
    val isStriking = !isDodging && uiState.strikeAnimTimer > 0f
    val strikeMax = if (weapon?.isRanged == true || weapon == null) 0.34f else 0.36f
    val strikeT = if (isStriking) (1f - (uiState.strikeAnimTimer / strikeMax)).coerceIn(0f, 1f) else 0f
    val comboMod = uiState.strikeCombo % 3
    val isRangedStrike = isStriking && (weapon?.isRanged == true)
    val isMeleeStrike = isStriking && !isRangedStrike

    // Real athletic running gait phase
    val sprintRate = if (uiState.isSprinting) 18.5f else 12.0f
    val gaitPhase = time * sprintRate
    val stride = sin(gaitPhase) // +1 = right leg forward & left arm forward; -1 = left leg forward & right arm forward
    val strideDouble = abs(stride)

    // Vertical height, Tomb Raider dive arc, and Action-Star combat crouch
    val runBob = strideDouble * (if (uiState.isSprinting) 9.5f else 5.5f) * heroScale
    val dodgeArc = if (isDodging) sin(dodgeT * PI).toFloat() * 74f * heroScale else 0f
    val strikeEase = if (isStriking) sin(strikeT * PI).toFloat() else 0f
    val snapPulse = if (isStriking) sin(min(strikeT * 2.5f, 1f) * PI).toFloat() else 0f
    val actionCrouch = if (isStriking) strikeEase * 15f * heroScale else 0f
    val landingCrouch = if (isDodging && dodgeT > 0.78f) {
        sin(((dodgeT - 0.78f) / 0.22f) * PI).toFloat() * 22f * heroScale
    } else 0f

    val dodgeShiftX = if (isDodging) sin(dodgeT * PI).toFloat() * uiState.dodgeDir * 28f * heroScale else 0f
    val drawPx = px + dodgeShiftX
    val y = baseY - (if (isDodging) dodgeArc - landingCrouch else runBob - actionCrouch)
    val leanX = (uiState.playerXNorm * 8f + curve.turnDir * 6.5f - stride * (if (uiState.isSprinting) 4.2f else 2.2f)) * heroScale

    // Ground Contact Shadow (shrinks slightly at mid-air Tomb Raider flip peak)
    val shadowScale = if (isDodging) (1f - 0.34f * sin(dodgeT * PI).toFloat()) else 1f
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color.Black.copy(alpha = 0.54f * shadowScale), Color.Black.copy(alpha = 0.16f), Color.Transparent),
            center = Offset(drawPx, baseY + 2f * heroScale),
            radius = 74f * heroScale * shadowScale
        ),
        topLeft = Offset(drawPx - 74f * heroScale * shadowScale, baseY - 12f * heroScale),
        size = Size(148f * heroScale * shadowScale, 28f * heroScale)
    )

    // Tomb Raider Landing Dust Shockwave Burst (on roll touchdown)
    if (isDodging && dodgeT > 0.78f) {
        val dustAlpha = (1f - ((dodgeT - 0.78f) / 0.22f)).coerceIn(0f, 1f) * 0.45f
        val dustSpread = ((dodgeT - 0.78f) / 0.22f) * 44f * heroScale
        drawOval(
            color = Color(0xFF94A3B8).copy(alpha = dustAlpha),
            topLeft = Offset(drawPx - 36f * heroScale - dustSpread, baseY - 8f * heroScale),
            size = Size(32f * heroScale, 12f * heroScale)
        )
        drawOval(
            color = Color(0xFF94A3B8).copy(alpha = dustAlpha),
            topLeft = Offset(drawPx + 4f * heroScale + dustSpread, baseY - 8f * heroScale),
            size = Size(32f * heroScale, 12f * heroScale)
        )
    }

    // Whole-body transform for Tomb Raider 360° Somersault & Action-Star Stance Rotations
    val tuckFactor = if (isDodging) {
        sin(((dodgeT - 0.08f) / 0.76f).coerceIn(0f, 1f) * PI).toFloat()
    } else 0f
    val rollRotationDeg = when {
        isDodging -> {
            val rollEase = ((dodgeT - 0.06f) / 0.78f).coerceIn(0f, 1f)
            val dir = if (uiState.dodgeDir != 0f) uiState.dodgeDir else 1f
            dir * 360f * rollEase
        }
        isMeleeStrike && comboMod == 2 -> 360f * strikeT // 360° Action-Star Whirlwind Spin Strike!
        isMeleeStrike && comboMod == 0 -> -22f * strikeEase
        isMeleeStrike && comboMod == 1 -> 22f * strikeEase
        isRangedStrike && comboMod == 2 && (weapon == WeaponType.PISTOL || weapon == WeaponType.MERALS_CROSSBOW) -> {
            360f * strikeT // 360° Gun-Kata Spin Quickdraw!
        }
        isRangedStrike && comboMod == 1 -> 15f * strikeEase // John Woo side-lean
        isRangedStrike -> -12f * strikeEase // Tactical C-clamp combat twist
        else -> stride * (if (uiState.isSprinting) 3.4f else 1.8f) // Subtle energetic running sway
    }
    val verticalTuckScale = if (isDodging && uiState.dodgeDir == 0f) {
        1f - 0.24f * tuckFactor // Forward parkour somersault compression
    } else 1f

    val pivotCenter = Offset(drawPx, y - 92f * heroScale)

    // Tomb Raider Acrobatics Wind-Spin Ribbons behind/around the roll
    if (isDodging && tuckFactor > 0.12f) {
        val dir = if (uiState.dodgeDir != 0f) uiState.dodgeDir else 1f
        val startA = (rollRotationDeg - 130f * dir)
        drawArc(
            color = Color(0xFF67E8F9).copy(alpha = 0.55f * tuckFactor),
            startAngle = startA,
            sweepAngle = 115f * dir,
            useCenter = false,
            topLeft = Offset(pivotCenter.x - 86f * heroScale, pivotCenter.y - 86f * heroScale),
            size = Size(172f * heroScale, 172f * heroScale),
            style = Stroke(width = 6f * heroScale, cap = StrokeCap.Round)
        )
        drawArc(
            color = Color.White.copy(alpha = 0.42f * tuckFactor),
            startAngle = startA + 180f,
            sweepAngle = 95f * dir,
            useCenter = false,
            topLeft = Offset(pivotCenter.x - 68f * heroScale, pivotCenter.y - 68f * heroScale),
            size = Size(136f * heroScale, 136f * heroScale),
            style = Stroke(width = 4.5f * heroScale, cap = StrokeCap.Round)
        )
    }

    withTransform({
        rotate(degrees = rollRotationDeg, pivot = pivotCenter)
        if (verticalTuckScale != 1f) {
            scale(scaleX = 1f + 0.08f * tuckFactor, scaleY = verticalTuckScale, pivot = pivotCenter)
        }
    }) {
        val hipY = y - 74f * heroScale
        val pantBase = if (isMale) Color(0xFF1E3A8A) else Color(0xFFD99B66)
        val pantDark = lerpColor(pantBase, Color(0xFF090D16), 0.36f)
        val hipSwayX = if (!isDodging && !isStriking) -stride * 4.2f * heroScale else 0f

        // 1. Articulated Running / Tucked / Stance Legs
        val leftLegDrive = -stride // +1 when left leg drives forward
        val rightLegDrive = stride // +1 when right leg drives forward

        val leftKneeOffset: Offset
        val leftFootOffset: Offset
        val rightKneeOffset: Offset
        val rightFootOffset: Offset

        if (isDodging && tuckFactor > 0.25f) {
            // Tight Tomb Raider cannonball knee tuck
            val tuckY = hipY - 8f * heroScale * tuckFactor
            leftKneeOffset = Offset(drawPx - 24f * heroScale, tuckY - 6f * heroScale)
            leftFootOffset = Offset(drawPx - 16f * heroScale, tuckY + 26f * heroScale)
            rightKneeOffset = Offset(drawPx + 24f * heroScale, tuckY - 6f * heroScale)
            rightFootOffset = Offset(drawPx + 16f * heroScale, tuckY + 26f * heroScale)
        } else if (isDodging && dodgeT > 0.74f) {
            // Lara Croft wide athletic 3-point landing crouch
            leftKneeOffset = Offset(drawPx - 26f * heroScale, hipY + 26f * heroScale)
            leftFootOffset = Offset(drawPx - 32f * heroScale, y - 4f * heroScale)
            rightKneeOffset = Offset(drawPx + 26f * heroScale, hipY + 30f * heroScale)
            rightFootOffset = Offset(drawPx + 30f * heroScale, y - 4f * heroScale)
        } else if (isStriking) {
            // Grounded Action-Star Combat Lunge Stance (wide athletic plant)
            val stanceSpread = (6f + 12f * strikeEase) * heroScale
            leftKneeOffset = Offset(drawPx - 22f * heroScale - stanceSpread * 0.4f, hipY + 30f * heroScale)
            leftFootOffset = Offset(drawPx - 26f * heroScale - stanceSpread, y - 4f * heroScale)
            rightKneeOffset = Offset(drawPx + 22f * heroScale + stanceSpread * 0.4f, hipY + 34f * heroScale)
            rightFootOffset = Offset(drawPx + 26f * heroScale + stanceSpread, y - 4f * heroScale)
        } else {
            // Real Running Biomechanics: Forward knee lift + rear heel kick-up!
            val lFwd = max(0f, leftLegDrive)
            val lBack = max(0f, -leftLegDrive)
            val rFwd = max(0f, rightLegDrive)
            val rBack = max(0f, -rightLegDrive)

            leftKneeOffset = Offset(
                drawPx - 18f * heroScale + hipSwayX * 0.5f,
                hipY + 33f * heroScale - lFwd * 15f * heroScale + lBack * 5f * heroScale
            )
            leftFootOffset = Offset(
                drawPx - 21f * heroScale + hipSwayX * 0.3f,
                y - 6f * heroScale - lFwd * 11f * heroScale - lBack * 23f * heroScale
            )
            rightKneeOffset = Offset(
                drawPx + 18f * heroScale + hipSwayX * 0.5f,
                hipY + 33f * heroScale - rFwd * 15f * heroScale + rBack * 5f * heroScale
            )
            rightFootOffset = Offset(
                drawPx + 21f * heroScale + hipSwayX * 0.3f,
                y - 6f * heroScale - rFwd * 11f * heroScale - rBack * 23f * heroScale
            )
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
                lineTo(drawPx + 42f * heroScale + hipSwayX * 1.2f, y - 44f * heroScale)
                lineTo(drawPx - 42f * heroScale + hipSwayX * 1.2f, y - 44f * heroScale)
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
                    end = Offset(drawPx + pleat * 1.15f * heroScale + hipSwayX * 1.2f, y - 45f * heroScale),
                    strokeWidth = 2.5f * heroScale
                )
            }
        }

        // 2. Tapered Anatomical Upper Torso & Shoulder Counter-Rotation
        val shoulderY = y - 146f * heroScale
        val waistY = y - 76f * heroScale
        val shoulderTwistX = if (!isDodging && !isStriking) stride * 4.5f * heroScale else 0f
        val leftShoulderBob = if (!isDodging && !isStriking) -stride * 4.5f * heroScale else 0f
        val rightShoulderBob = if (!isDodging && !isStriking) stride * 4.5f * heroScale else 0f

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

        // 3. Left Arm Kinematics (Real Running Swing / Tomb Raider Tuck / Action-Star Brace & Balance)
        val leftShoulder = Offset(
            drawPx + leanX * 0.4f + shoulderTwistX - 38f * heroScale,
            shoulderY + 12f * heroScale + leftShoulderBob
        )
        val leftArmDrive = stride // Opposite to left leg! Swings UP/FORWARD when right leg drives forward
        val leftElbow: Offset
        val leftHand: Offset

        when {
            isDodging && tuckFactor > 0.25f -> {
                // Arms tucked tightly across shins/chest during Tomb Raider somersault
                leftElbow = Offset(drawPx - 36f * heroScale, shoulderY + 26f * heroScale)
                leftHand = Offset(drawPx - 14f * heroScale, shoulderY + 46f * heroScale)
            }
            isDodging && dodgeT > 0.74f -> {
                // Lara Croft 3-point superhero landing hand brace!
                leftElbow = Offset(drawPx - 46f * heroScale, y - 92f * heroScale)
                leftHand = Offset(drawPx - 42f * heroScale, y - 18f * heroScale)
            }
            isRangedStrike -> {
                if (comboMod == 0) {
                    // Two-handed C-clamp tactical grip sweeping under weapon
                    leftElbow = Offset(drawPx - 12f * heroScale, shoulderY + 26f * heroScale)
                    leftHand = Offset(drawPx + 38f * heroScale, shoulderY + 24f * heroScale - snapPulse * 14f * heroScale)
                } else {
                    // Dramatic John Woo / Lara Croft flared off-hand counterbalance
                    leftElbow = Offset(drawPx - 64f * heroScale, shoulderY + 14f * heroScale)
                    leftHand = Offset(drawPx - 78f * heroScale, shoulderY - 8f * heroScale)
                }
            }
            isMeleeStrike -> {
                // Martial-arts off-hand guard / counterbalance whip
                leftElbow = Offset(drawPx - 58f * heroScale, shoulderY + 18f * heroScale)
                leftHand = Offset(drawPx - 72f * heroScale, shoulderY - 10f * heroScale * strikeEase)
            }
            else -> {
                // Real Running Arm Swing!
                val lArmFwd = max(0f, leftArmDrive)
                val lArmBack = max(0f, -leftArmDrive)
                val pumpScale = if (uiState.isSprinting) 1.24f else 0.92f
                leftElbow = Offset(
                    leftShoulder.x - 10f * heroScale + lArmFwd * 10f * heroScale - lArmBack * 16f * heroScale * pumpScale,
                    leftShoulder.y + 30f * heroScale - lArmFwd * 7f * heroScale - lArmBack * 13f * heroScale * pumpScale
                )
                leftHand = Offset(
                    leftShoulder.x + 2f * heroScale + lArmFwd * 20f * heroScale * pumpScale - lArmBack * 14f * heroScale * pumpScale,
                    leftShoulder.y + 44f * heroScale - lArmFwd * 34f * heroScale * pumpScale - lArmBack * 20f * heroScale * pumpScale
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
            val swingBeamX = if (isStriking) 0f else (leftHand.x - leftShoulder.x) * 1.15f
            val beamDirX = drawPx + (curve.turnDir * 42f - 28f) * heroScale + swingBeamX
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
            val tailSway = (sin(gaitPhase) * 9f + (if (isStriking) 14f * strikeEase else 0f)) * heroScale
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

        // 6. Right Arm Kinematics (Real Running Swing / Tomb Raider Tuck / Action-Star Strike & Gun Recoil)
        val rightShoulder = Offset(
            drawPx + leanX * 0.4f + shoulderTwistX + 38f * heroScale,
            shoulderY + 12f * heroScale + rightShoulderBob
        )
        val rightArmDrive = -stride // Opposite to right leg! Swings UP/FORWARD when left leg drives forward
        val rightElbow: Offset
        val handEnd: Offset

        when {
            isDodging && tuckFactor > 0.25f -> {
                rightElbow = Offset(drawPx + 36f * heroScale, shoulderY + 26f * heroScale)
                handEnd = Offset(drawPx + 14f * heroScale, shoulderY + 46f * heroScale)
            }
            isRangedStrike -> {
                // Action-Star Gun Aim + Crisp Muzzle Recoil Whip!
                val recoilKick = snapPulse * 18f * heroScale
                val aimX = if (comboMod == 0) drawPx + 42f * heroScale else drawPx + 58f * heroScale
                rightElbow = Offset(drawPx + 52f * heroScale, shoulderY + 18f * heroScale - recoilKick * 0.4f)
                handEnd = Offset(aimX, shoulderY + 22f * heroScale - recoilKick)
            }
            isMeleeStrike -> {
                // Dynamic 3-Combo Melee Slash Arm Arc
                val sweep = (strikeT * 2f - 1f) // -1..+1
                when (comboMod) {
                    0 -> {
                        // Diagonal Power Overhead-to-Lower-Left Cleave
                        rightElbow = Offset(drawPx + (54f - 28f * strikeT) * heroScale, shoulderY + (-4f + 26f * strikeT) * heroScale)
                        handEnd = Offset(drawPx + (64f - 88f * strikeT) * heroScale, shoulderY + (-26f + 62f * strikeT) * heroScale)
                    }
                    1 -> {
                        // Reverse Backhand Horizontal Cross-Sweep
                        rightElbow = Offset(drawPx + (10f + 50f * strikeT) * heroScale, shoulderY + 20f * heroScale)
                        handEnd = Offset(drawPx + (-36f + 114f * strikeT) * heroScale, shoulderY + (28f - 22f * sweep) * heroScale)
                    }
                    else -> {
                        // 360° Whirlwind Strike Outstretched Arm
                        rightElbow = Offset(drawPx + 56f * heroScale, shoulderY + 10f * heroScale)
                        handEnd = Offset(drawPx + 76f * heroScale, shoulderY + 6f * heroScale)
                    }
                }
            }
            else -> {
                // Real Running Arm Swing!
                val rArmFwd = max(0f, rightArmDrive)
                val rArmBack = max(0f, -rightArmDrive)
                val pumpScale = if (uiState.isSprinting) 1.24f else 0.92f
                rightElbow = Offset(
                    rightShoulder.x + 10f * heroScale - rArmFwd * 10f * heroScale + rArmBack * 16f * heroScale * pumpScale,
                    rightShoulder.y + 30f * heroScale - rArmFwd * 7f * heroScale - rArmBack * 13f * heroScale * pumpScale
                )
                handEnd = Offset(
                    rightShoulder.x - 2f * heroScale - rArmFwd * 20f * heroScale * pumpScale + rArmBack * 14f * heroScale * pumpScale,
                    rightShoulder.y + 44f * heroScale - rArmFwd * 34f * heroScale * pumpScale - rArmBack * 20f * heroScale * pumpScale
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
            isMeleeStrike && comboMod == 0 -> -58f * strikeT + 14f
            isMeleeStrike && comboMod == 1 -> 64f * strikeT - 28f
            isMeleeStrike -> 26f
            isRangedStrike -> -snapPulse * 24f
            else -> rightArmDrive * (if (uiState.isSprinting) 20f else 13f)
        }

        withTransform({
            rotate(degrees = weaponSwingTilt, pivot = handEnd)
        }) {
            var muzzleTip = Offset(handEnd.x + 8f * heroScale, handEnd.y - 38f * heroScale)
            when (weapon) {
                WeaponType.IRON_BAR -> {
                    val tip = Offset(handEnd.x + 26f * heroScale, handEnd.y - 72f * heroScale)
                    drawLine(
                        brush = Brush.linearGradient(listOf(Color(0xFF64748B), Color(0xFFF8FAFC), Color(0xFF475569))),
                        start = handEnd,
                        end = tip,
                        strokeWidth = 10f * heroScale,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = OutbreakRed,
                        start = tip,
                        end = Offset(tip.x + 15f * heroScale, tip.y + 9f * heroScale),
                        strokeWidth = 9f * heroScale,
                        cap = StrokeCap.Round
                    )
                }
                WeaponType.PISTOL -> {
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFF64748B), Color(0xFF0F172A))),
                        topLeft = Offset(handEnd.x - 5f * heroScale, handEnd.y - 32f * heroScale),
                        size = Size(16f * heroScale, 32f * heroScale),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    drawLine(
                        color = ToxicLime.copy(alpha = 0.75f),
                        start = Offset(handEnd.x + 3f * heroScale, handEnd.y - 30f * heroScale),
                        end = Offset(handEnd.x + 3f * heroScale, handEnd.y - 16f * heroScale),
                        strokeWidth = 2.5f * heroScale
                    )
                    muzzleTip = Offset(handEnd.x + 3f * heroScale, handEnd.y - 36f * heroScale)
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
                WeaponType.MERALS_CROSSBOW -> {
                    drawLine(
                        color = Color(0xFF78350F),
                        start = handEnd,
                        end = Offset(handEnd.x + 6f * heroScale, handEnd.y - 48f * heroScale),
                        strokeWidth = 9f * heroScale,
                        cap = StrokeCap.Round
                    )
                    drawArc(
                        color = ToxicLime,
                        startAngle = 200f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(handEnd.x - 24f * heroScale, handEnd.y - 58f * heroScale),
                        size = Size(60f * heroScale, 32f * heroScale),
                        style = Stroke(width = 6f * heroScale, cap = StrokeCap.Round)
                    )
                    muzzleTip = Offset(handEnd.x + 6f * heroScale, handEnd.y - 54f * heroScale)
                }
                WeaponType.BAZOOKA -> {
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
                WeaponType.TANK, null -> {}
            }

            if (isRangedStrike) {
                val flashAlpha = (1f - strikeT * 1.15f).coerceIn(0f, 1f)
                if (flashAlpha > 0.05f) {
                    val flashR = 34f * heroScale * (0.7f + 0.5f * snapPulse)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = flashAlpha), HazardGold.copy(alpha = flashAlpha * 0.85f), Color.Transparent),
                            center = muzzleTip,
                            radius = flashR
                        ),
                        radius = flashR,
                        center = muzzleTip
                    )
                    for (ray in 0..5) {
                        val ang = (ray * 60f + uiState.strikeCombo * 22f) * (PI / 180.0)
                        val rLen = flashR * (if (ray % 2 == 0) 1.35f else 0.85f)
                        drawLine(
                            color = Color(0xFFFFFBEB).copy(alpha = flashAlpha),
                            start = muzzleTip,
                            end = Offset(muzzleTip.x + cos(ang).toFloat() * rLen, muzzleTip.y + sin(ang).toFloat() * rLen),
                            strokeWidth = 3.2f * heroScale,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }

        // Action-Star Ejected Shell & Multi-Band Melee Slash Trails
        if (isStriking) {
            if (isRangedStrike) {
                if (weapon == WeaponType.PISTOL || weapon == WeaponType.RIFLE) {
                    val shellX = handEnd.x + (18f + strikeT * 62f) * heroScale
                    val shellY = handEnd.y - (26f + sin(strikeT * PI).toFloat() * 32f - strikeT * 18f) * heroScale
                    drawRoundRect(
                        color = HazardGold.copy(alpha = (1f - strikeT).coerceIn(0f, 1f)),
                        topLeft = Offset(shellX, shellY),
                        size = Size(8f * heroScale, 4f * heroScale),
                        cornerRadius = CornerRadius(1.5f, 1.5f)
                    )
                }
            } else {
                val slashAlpha = sin(strikeT * PI).toFloat().coerceIn(0f, 1f)
                when (comboMod) {
                    0 -> {
                        drawArc(
                            color = Color(0xFF67E8F9).copy(alpha = 0.88f * slashAlpha),
                            startAngle = -155f,
                            sweepAngle = 135f,
                            useCenter = false,
                            topLeft = Offset(drawPx - 82f * heroScale, y - 224f * heroScale),
                            size = Size(168f * heroScale, 118f * heroScale),
                            style = Stroke(width = 11f * heroScale, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = Color.White.copy(alpha = 0.92f * slashAlpha),
                            startAngle = -140f,
                            sweepAngle = 110f,
                            useCenter = false,
                            topLeft = Offset(drawPx - 76f * heroScale, y - 216f * heroScale),
                            size = Size(156f * heroScale, 104f * heroScale),
                            style = Stroke(width = 5f * heroScale, cap = StrokeCap.Round)
                        )
                    }
                    1 -> {
                        drawArc(
                            color = Color(0xFF38BDF8).copy(alpha = 0.88f * slashAlpha),
                            startAngle = -195f,
                            sweepAngle = 155f,
                            useCenter = false,
                            topLeft = Offset(drawPx - 90f * heroScale, y - 196f * heroScale),
                            size = Size(180f * heroScale, 86f * heroScale),
                            style = Stroke(width = 11f * heroScale, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = Color.White.copy(alpha = 0.90f * slashAlpha),
                            startAngle = -180f,
                            sweepAngle = 130f,
                            useCenter = false,
                            topLeft = Offset(drawPx - 82f * heroScale, y - 190f * heroScale),
                            size = Size(164f * heroScale, 76f * heroScale),
                            style = Stroke(width = 4.5f * heroScale, cap = StrokeCap.Round)
                        )
                    }
                    else -> {
                        drawArc(
                            color = Color(0xFF67E8F9).copy(alpha = 0.90f * slashAlpha),
                            startAngle = 0f,
                            sweepAngle = 290f,
                            useCenter = false,
                            topLeft = Offset(drawPx - 96f * heroScale, y - 178f * heroScale),
                            size = Size(192f * heroScale, 132f * heroScale),
                            style = Stroke(width = 10f * heroScale, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = Color.White.copy(alpha = 0.85f * slashAlpha),
                            startAngle = 35f,
                            sweepAngle = 220f,
                            useCenter = false,
                            topLeft = Offset(drawPx - 84f * heroScale, y - 168f * heroScale),
                            size = Size(168f * heroScale, 114f * heroScale),
                            style = Stroke(width = 4.5f * heroScale, cap = StrokeCap.Round)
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
    heroScale: Float,
    isMale: Boolean,
    uniformAccent: Color,
    strikeAnimTimer: Float,
    time: Float
) {
    val rumble = sin(time * 28f) * 2.2f * heroScale
    val ty = y + rumble

    // Articulated Armored Treads with Cleats
    for (side in listOf(-1f, 1f)) {
        val tx = px + side * 48f * heroScale - 20f * heroScale
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF475569), Color(0xFF0F172A))),
            topLeft = Offset(tx, ty - 76f * heroScale),
            size = Size(40f * heroScale, 74f * heroScale),
            cornerRadius = CornerRadius(12f * heroScale, 12f * heroScale)
        )
        for (cleat in 0..4) {
            val cy = ty - 68f * heroScale + cleat * 14f * heroScale + ((time * 40f) % 14f) * heroScale
            if (cy < ty - 8f * heroScale) {
                drawLine(
                    color = Color(0xFF94A3B8).copy(alpha = 0.4f),
                    start = Offset(tx + 4f * heroScale, cy),
                    end = Offset(tx + 36f * heroScale, cy),
                    strokeWidth = 2.5f * heroScale
                )
            }
        }
    }

    // Sloped Reactive-Armor Hull & Beveled Turret
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF65A30D), Color(0xFF365314), Color(0xFF1A2E05))),
        topLeft = Offset(px - 56f * heroScale, ty - 92f * heroScale),
        size = Size(112f * heroScale, 78f * heroScale),
        cornerRadius = CornerRadius(16f * heroScale, 16f * heroScale)
    )
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF84CC16), Color(0xFF4D7C0F))),
        topLeft = Offset(px - 38f * heroScale, ty - 134f * heroScale),
        size = Size(76f * heroScale, 52f * heroScale),
        cornerRadius = CornerRadius(18f * heroScale, 18f * heroScale)
    )
    drawLine(
        color = Color.White.copy(alpha = 0.35f),
        start = Offset(px - 30f * heroScale, ty - 132f * heroScale),
        end = Offset(px + 30f * heroScale, ty - 132f * heroScale),
        strokeWidth = 2.5f * heroScale,
        cap = StrokeCap.Round
    )

    val recoil = if (strikeAnimTimer > 0f) 14f * heroScale else 0f
    drawLine(
        brush = Brush.horizontalGradient(listOf(Color(0xFF365314), Color(0xFF84CC16), Color(0xFF1A2E05))),
        start = Offset(px, ty - 126f * heroScale),
        end = Offset(px, ty - 208f * heroScale + recoil),
        strokeWidth = 18f * heroScale,
        cap = StrokeCap.Round
    )

    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFFECC094), Color(0xFFB87B48)), Offset(px - 4f * heroScale, ty - 155f * heroScale), 22f * heroScale),
        radius = 20f * heroScale,
        center = Offset(px, ty - 152f * heroScale)
    )
    drawArc(
        color = if (isMale) Color(0xFF1E293B) else uniformAccent,
        startAngle = 150f,
        sweepAngle = 240f,
        useCenter = true,
        topLeft = Offset(px - 21f * heroScale, ty - 174f * heroScale),
        size = Size(42f * heroScale, 36f * heroScale)
    )

    if (strikeAnimTimer > 0f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, HazardGold, Color.Transparent),
                center = Offset(px, ty - 214f * heroScale),
                radius = 38f * heroScale
            ),
            radius = 38f * heroScale,
            center = Offset(px, ty - 214f * heroScale)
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
            WeaponType.IRON_BAR -> {
                drawLine(
                    color = Color(0xFFF1F5F9),
                    start = Offset(cx - 12f * scale, y + 10f * scale),
                    end = Offset(cx + 12f * scale, y - 10f * scale),
                    strokeWidth = 7f * scale,
                    cap = StrokeCap.Round
                )
            }
            WeaponType.PISTOL, WeaponType.RIFLE -> {
                drawRoundRect(
                    color = Color(0xFF0F172A),
                    topLeft = Offset(cx - 13f * scale, y - 5f * scale),
                    size = Size(26f * scale, 10f * scale),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }
            WeaponType.MERALS_CROSSBOW -> {
                drawArc(
                    color = Color.White,
                    startAngle = 200f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(cx - 13f * scale, y - 10f * scale),
                    size = Size(26f * scale, 20f * scale),
                    style = Stroke(width = 5f * scale, cap = StrokeCap.Round)
                )
            }
            WeaponType.BAZOOKA -> {
                drawLine(
                    color = Color(0xFF1E293B),
                    start = Offset(cx - 14f * scale, y + 8f * scale),
                    end = Offset(cx + 14f * scale, y - 8f * scale),
                    strokeWidth = 10f * scale,
                    cap = StrokeCap.Round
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
        laneNorm(proj.lane) * halfRoadWidth(proj.zPos, w)
    val scale = scaleAt(proj.zPos) * (h / 560f).coerceIn(0.8f, 1.5f)

    when {
        proj.weapon.isTank -> {
            drawCircle(
                brush = Brush.radialGradient(listOf(Color.White, HazardGold, OutbreakRed), Offset(cx, y), 18f * scale),
                radius = 18f * scale,
                center = Offset(cx, y)
            )
        }
        proj.weapon.isExplosive -> {
            drawCircle(
                brush = Brush.radialGradient(listOf(HazardGold, OutbreakRed, Color.Transparent), Offset(cx, y), 16f * scale),
                radius = 16f * scale,
                center = Offset(cx, y)
            )
        }
        proj.weapon == WeaponType.MERALS_CROSSBOW -> {
            drawLine(
                color = ToxicLime,
                start = Offset(cx, y + 14f * scale),
                end = Offset(cx, y - 18f * scale),
                strokeWidth = 5.5f * scale,
                cap = StrokeCap.Round
            )
        }
        else -> {
            drawCircle(color = HazardGold, radius = 7f * scale, center = Offset(cx, y))
            drawCircle(color = Color.White, radius = 3.5f * scale, center = Offset(cx, y))
        }
    }
}
