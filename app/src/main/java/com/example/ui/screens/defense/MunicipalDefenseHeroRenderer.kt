package com.example.ui.screens.defense

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.ui.theme.OsiasFemalePaldaBlue
import com.example.ui.theme.OsiasFemaleRed
import kotlin.math.cos
import kotlin.math.sin

/**
 * Draws the fully articulated hero (Male: white/navy polo & navy slacks;
 * Female: plain solid red blouse & plain smooth unpleated blue palda skirt)
 * dynamically repositioning their feet, counter-twisting torso, bracing knees,
 * whipping ponytail physics, gripping the vibrating spade handles of the
 * tripod-mounted heavy machine gun as it sweeps across the Kabacan Municipal Hall plaza!
 */
internal fun DrawScope.drawHeroAndHeavyMG(
    proj: Projector3D,
    engine: MunicipalDefenseEngine,
    isMale: Boolean,
    flashGlow: Float
) {
    val yaw = engine.currentAimYaw
    val pitch = engine.currentAimPitch
    val recoil = engine.recoilKick
    val dirX = sin(yaw)
    val dirZ = cos(yaw)
    val rightX = cos(yaw)
    val rightZ = -sin(yaw)

    // Hero orbits behind the swivel pivot opposite the gun direction!
    // Feet shuffle laterally along a realistic tactical brace arc as the gun rotates left/right.
    val stepSwing = sin(engine.heroStepPhase) * (0.04f + kotlin.math.abs(engine.aimAngularVel) * 0.03f)
    val bodyDist = 0.72f + recoil * 0.045f
    val heroCenterX = -dirX * bodyDist
    val heroCenterZ = -dirZ * bodyDist

    val hipY = 0.86f - recoil * 0.045f
    val shoulderY = 1.38f - recoil * 0.060f
    val headY = 1.63f - recoil * 0.055f

    // Braced wide leg stance (lead foot planted toward recoil side, rear brace foot angled behind)
    val lFootX = heroCenterX - rightX * 0.24f - dirX * (0.14f - stepSwing)
    val lFootZ = heroCenterZ - rightZ * 0.24f - dirZ * (0.14f - stepSwing)
    val rFootX = heroCenterX + rightX * 0.24f + dirX * (0.12f - stepSwing)
    val rFootZ = heroCenterZ + rightZ * 0.24f + dirZ * (0.12f - stepSwing)

    val lKneeX = (lFootX + heroCenterX - rightX * 0.14f) * 0.5f + dirX * 0.08f
    val lKneeZ = (lFootZ + heroCenterZ - rightZ * 0.14f) * 0.5f + dirZ * 0.08f
    val rKneeX = (rFootX + heroCenterX + rightX * 0.14f) * 0.5f + dirX * 0.08f
    val rKneeZ = (rFootZ + heroCenterZ + rightZ * 0.14f) * 0.5f + dirZ * 0.08f

    // Spade grip hand targets directly on the vibrating heavy machine gun receiver back!
    val gripDist = -0.08f - recoil * 0.085f
    val gripY = MunicipalDefenseEngine.GUN_PIVOT_Y + pitch * 0.12f - recoil * 0.02f
    val lHandX = dirX * gripDist - rightX * 0.12f
    val lHandZ = dirZ * gripDist - rightZ * 0.12f
    val rHandX = dirX * gripDist + rightX * 0.12f
    val rHandZ = dirZ * gripDist + rightZ * 0.12f

    // Project all key anatomical joints into current camera view
    val pCenterFoot = proj.project(heroCenterX, 0.02f, heroCenterZ) ?: return
    val pHip = proj.project(heroCenterX, hipY, heroCenterZ) ?: return
    val pShL = proj.project(heroCenterX - rightX * 0.22f, shoulderY, heroCenterZ - rightZ * 0.22f) ?: return
    val pShR = proj.project(heroCenterX + rightX * 0.22f, shoulderY, heroCenterZ + rightZ * 0.22f) ?: return
    val pHead = proj.project(heroCenterX + dirX * 0.08f, headY, heroCenterZ + dirZ * 0.08f) ?: return
    val pLFoot = proj.project(lFootX, 0.04f, lFootZ) ?: return
    val pRFoot = proj.project(rFootX, 0.04f, rFootZ) ?: return
    val pLKnee = proj.project(lKneeX, 0.48f, lKneeZ) ?: return
    val pRKnee = proj.project(rKneeX, 0.48f, rKneeZ) ?: return
    val pLHand = proj.project(lHandX, gripY, lHandZ) ?: return
    val pRHand = proj.project(rHandX, gripY, rHandZ) ?: return

    val pxScale = pHip.scale.coerceIn(18f, 180f)
    val skinLight = lerpColorDef(Color(0xFFD99E6C), Color(0xFFFEF08A), flashGlow * 0.22f)
    val skinDark = Color(0xFF965A30)

    // Ground contact shadow beneath braced feet
    drawOval(
        Color.Black.copy(alpha = 0.34f),
        Offset(pCenterFoot.x - 0.56f * pxScale, pCenterFoot.y - 0.18f * pxScale),
        Size(1.12f * pxScale, 0.34f * pxScale)
    )

    // Draw Tripod Heavy Machine Gun FIRST if camera is in HERO_LOW looking back so hero stands behind it naturally,
    // otherwise draw Hero body first then overlay gun receiver/barrel on top.
    val drawGunFirst = engine.cameraRig.posZ > 0.6f
    if (drawGunFirst) {
        drawTripodHeavyMachineGun(proj, engine, flashGlow)
    }

    // 1. Braced Articulated Human Legs
    val legColor = if (isMale) Color(0xFF1E3A8A) else skinLight
    val legShadow = if (isMale) Color(0xFF0F172A) else skinDark
    val legW = (0.135f * pxScale).coerceIn(3f, 22f)
    drawLine(legShadow, Offset(pHip.x - 0.08f * pxScale, pHip.y), Offset(pLKnee.x, pLKnee.y), legW * 1.15f, StrokeCap.Round)
    drawLine(legColor, Offset(pLKnee.x, pLKnee.y), Offset(pLFoot.x, pLFoot.y), legW * 0.92f, StrokeCap.Round)
    drawLine(legShadow, Offset(pHip.x + 0.08f * pxScale, pHip.y), Offset(pRKnee.x, pRKnee.y), legW * 1.15f, StrokeCap.Round)
    drawLine(legColor, Offset(pRKnee.x, pRKnee.y), Offset(pRFoot.x, pRFoot.y), legW * 0.92f, StrokeCap.Round)

    // White school socks (female) + dark leather school shoes
    if (!isMale) {
        for ((fk, ff) in listOf(pLKnee to pLFoot, pRKnee to pRFoot)) {
            val sx = ff.x + (fk.x - ff.x) * 0.28f
            val sy = ff.y + (fk.y - ff.y) * 0.28f
            drawLine(Color(0xFFF8FAFC), Offset(sx, sy), Offset(ff.x, ff.y), legW * 0.88f, StrokeCap.Round)
        }
    }
    for (pf in listOf(pLFoot, pRFoot)) {
        drawRoundRect(
            color = Color(0xFF18181B),
            topLeft = Offset(pf.x - 0.09f * pxScale, pf.y - 0.04f * pxScale),
            size = Size(0.18f * pxScale, 0.10f * pxScale),
            cornerRadius = CornerRadius(4f, 4f)
        )
    }

    // Female Uniform Bottom: PLAIN SOLID BLUE UNPLEATED PALDA (smooth flat A-line skirt with subtle blast flutter!)
    if (!isMale) {
        val flutter = sin(engine.simTime * 22f) * engine.blastImpulse * 0.03f
        val skTopL = proj.project(heroCenterX - rightX * 0.19f, hipY + 0.06f, heroCenterZ - rightZ * 0.19f)
        val skTopR = proj.project(heroCenterX + rightX * 0.19f, hipY + 0.06f, heroCenterZ + rightZ * 0.19f)
        val skBotL = proj.project(heroCenterX - rightX * (0.29f + flutter) - dirX * 0.05f, hipY - 0.36f, heroCenterZ - rightZ * (0.29f + flutter) - dirZ * 0.05f)
        val skBotR = proj.project(heroCenterX + rightX * (0.29f - flutter) - dirX * 0.05f, hipY - 0.36f, heroCenterZ + rightZ * (0.29f - flutter) - dirZ * 0.05f)
        if (skTopL != null && skTopR != null && skBotL != null && skBotR != null) {
            val skirtPath = Path().apply {
                moveTo(skTopL.x, skTopL.y)
                lineTo(skTopR.x, skTopR.y)
                lineTo(skBotR.x, skBotR.y)
                lineTo(skBotL.x, skBotL.y)
                close()
            }
            drawPath(
                path = skirtPath,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFF1E3A8A), OsiasFemalePaldaBlue, Color(0xFF172554)),
                    startX = minOf(skBotL.x, skBotR.x),
                    endX = maxOf(skBotL.x, skBotR.x)
                )
            )
        }
    }

    // 2. Counter-Twisted Human Torso (Female: PLAIN SOLID RED BLOUSE; Male: White Polo with Navy Collar)
    val waistL = proj.project(heroCenterX - rightX * 0.17f, hipY + 0.04f, heroCenterZ - rightZ * 0.17f)
    val waistR = proj.project(heroCenterX + rightX * 0.17f, hipY + 0.04f, heroCenterZ + rightZ * 0.17f)
    if (waistL != null && waistR != null) {
        val torso = Path().apply {
            moveTo(pShL.x, pShL.y)
            lineTo(pShR.x, pShR.y)
            lineTo(waistR.x, waistR.y)
            lineTo(waistL.x, waistL.y)
            close()
        }
        val blouseBrush = if (isMale) {
            Brush.linearGradient(listOf(Color(0xFFF8FAFC), Color(0xFFCBD5E1)))
        } else {
            // Plain solid red blouse catching subtle warm muzzle flash glow
            Brush.linearGradient(
                listOf(
                    lerpColorDef(OsiasFemaleRed, Color(0xFFFCA5A5), flashGlow * 0.25f),
                    Color(0xFFB91C1C)
                )
            )
        }
        drawPath(torso, brush = blouseBrush)
        // Collar band (Male: navy trim; Female: plain solid red matching blouse)
        val collarColor = if (isMale) Color(0xFF1D4ED8) else OsiasFemaleRed
        drawLine(collarColor, Offset(pShL.x + (pShR.x - pShL.x) * 0.25f, pShL.y + 0.03f * pxScale), Offset(pShR.x - (pShR.x - pShL.x) * 0.25f, pShR.y + 0.03f * pxScale), (0.06f * pxScale).coerceIn(2f, 10f), StrokeCap.Round)
    }

    // Olive Backpack (visible behind torso in over-the-shoulder & side cameras)
    val bpPos = proj.project(heroCenterX - dirX * 0.20f, shoulderY - 0.22f, heroCenterZ - dirZ * 0.20f)
    if (bpPos != null && bpPos.depth < pShL.depth + 0.45f) {
        val bw = (0.30f * pxScale).coerceIn(6f, 44f)
        val bh = (0.38f * pxScale).coerceIn(8f, 56f)
        drawRoundRect(
            color = Color(0xFF556B2F),
            topLeft = Offset(bpPos.x - bw * 0.5f, bpPos.y - bh * 0.5f),
            size = Size(bw, bh),
            cornerRadius = CornerRadius(bw * 0.2f)
        )
    }

    // 3. Arms & Hands locked onto vibrating Spade Grips!
    val sleeveColor = if (isMale) Color(0xFFE2E8F0) else OsiasFemaleRed
    val armW = (0.105f * pxScale).coerceIn(2.5f, 16f)
    for ((sh, hand) in listOf(pShL to pLHand, pShR to pRHand)) {
        val mid = Offset((sh.x + hand.x) * 0.45f + (if (sh == pShL) -0.06f else 0.06f) * pxScale, (sh.y + hand.y) * 0.52f + 0.06f * pxScale)
        drawLine(sleeveColor, Offset(sh.x, sh.y), mid, armW * 1.18f, StrokeCap.Round)
        drawLine(skinLight, mid, Offset(hand.x, hand.y), armW * 0.90f, StrokeCap.Round)
        drawCircle(skinLight, armW * 0.58f, Offset(hand.x, hand.y))
    }

    // 4. Realistic Head, Hair & Spring-Physics Whipping Ponytail (Female)!
    val headR = (0.165f * pxScale).coerceIn(4f, 34f)
    drawCircle(skinLight, headR, Offset(pHead.x, pHead.y))
    drawArc(
        color = Color(0xFF18181B),
        startAngle = 155f,
        sweepAngle = 230f,
        useCenter = true,
        topLeft = Offset(pHead.x - headR * 1.05f, pHead.y - headR * 1.08f),
        size = Size(headR * 2.1f, headR * 1.85f)
    )
    if (!isMale) {
        // Dynamic ponytail trailing behind head with inertia + muzzle-blast flutter!
        val whipX = engine.ponytailLagX * 0.34f + sin(engine.simTime * 20f) * engine.blastImpulse * 0.04f
        val tailTip = proj.project(
            heroCenterX - dirX * (0.28f + engine.blastImpulse * 0.06f) + rightX * whipX,
            headY - 0.32f,
            heroCenterZ - dirZ * (0.28f + engine.blastImpulse * 0.06f) + rightZ * whipX
        )
        if (tailTip != null) {
            val tailPath = Path().apply {
                moveTo(pHead.x, pHead.y - headR * 0.1f)
                quadraticTo(
                    (pHead.x + tailTip.x) * 0.5f,
                    (pHead.y + tailTip.y) * 0.45f,
                    tailTip.x,
                    tailTip.y
                )
            }
            drawPath(tailPath, Color(0xFF18181B), style = Stroke(width = (headR * 0.72f).coerceIn(3f, 20f), cap = StrokeCap.Round))
            // Red hair tie matching plain red blouse
            drawCircle(OsiasFemaleRed, headR * 0.25f, Offset(pHead.x + (tailTip.x - pHead.x) * 0.18f, pHead.y + (tailTip.y - pHead.y) * 0.18f))
        }
    }

    // Draw Tripod Heavy Machine Gun ON TOP if camera is behind/beside hero
    if (!drawGunFirst) {
        drawTripodHeavyMachineGun(proj, engine, flashGlow)
    }
}

private fun DrawScope.drawTripodHeavyMachineGun(
    proj: Projector3D,
    engine: MunicipalDefenseEngine,
    flashGlow: Float
) {
    val yaw = engine.currentAimYaw
    val pitch = engine.currentAimPitch
    val recoil = engine.recoilKick
    val dirX = sin(yaw)
    val dirZ = cos(yaw)
    val rightX = cos(yaw)
    val rightZ = -sin(yaw)

    val pivotY = MunicipalDefenseEngine.GUN_PIVOT_Y
    val backDist = -0.18f - recoil * 0.09f
    val frontDist = MunicipalDefenseEngine.GUN_BARREL_LENGTH - recoil * 0.08f
    val tipY = pivotY + pitch * 0.35f

    // Tripod Steel Legs planted firmly on the concrete entrance platform
    val pPivot = proj.project(0f, pivotY - 0.10f, 0f) ?: return
    val legs = listOf(
        Triple(0f, 0f, -0.58f),
        Triple(-0.56f, 0f, 0.42f),
        Triple(0.56f, 0f, 0.42f)
    )
    for ((lx, ly, lz) in legs) {
        val lp = proj.project(lx, ly, lz) ?: continue
        drawLine(Color(0xFF1E293B), Offset(pPivot.x, pPivot.y), Offset(lp.x, lp.y), (0.075f * pPivot.scale).coerceIn(2f, 10f), StrokeCap.Round)
    }

    // Gun Receiver & Glowing Overheated Heavy Barrel!
    val pBack = proj.project(dirX * backDist, pivotY, dirZ * backDist) ?: return
    val pMid = proj.project(dirX * 0.62f, (pivotY + tipY) * 0.5f, dirZ * 0.62f) ?: return
    val pMuzzle = proj.project(dirX * frontDist, tipY, dirZ * frontDist) ?: return
    val pxScale = pPivot.scale.coerceIn(18f, 190f)

    // Side-mounted olive ammo drum box + Animated brass ammo belt feeding into receiver!
    val pBox = proj.project(dirX * 0.25f - rightX * 0.24f, pivotY - 0.14f, dirZ * 0.25f - rightZ * 0.24f)
    if (pBox != null) {
        val bw = (0.24f * pxScale).coerceIn(6f, 34f)
        drawRect(Color(0xFF3F6212), Offset(pBox.x - bw * 0.5f, pBox.y - bw * 0.45f), Size(bw, bw * 0.9f))
        val linkOffset = sin(engine.beltPhase * 3.14f) * 0.03f
        val pBeltStart = proj.project(dirX * 0.25f - rightX * 0.16f, pivotY + linkOffset, dirZ * 0.25f - rightZ * 0.16f)
        if (pBeltStart != null) {
            drawLine(
                color = Color(0xFFFBBF24),
                start = Offset(pBox.x, pBox.y - bw * 0.35f),
                end = Offset(pBeltStart.x, pBeltStart.y),
                strokeWidth = (0.065f * pxScale).coerceIn(2f, 9f),
                cap = StrokeCap.Round
            )
        }
    }

    // Heavy rectangular receiver body
    drawLine(
        color = Color(0xFF1E293B),
        start = Offset(pBack.x, pBack.y),
        end = Offset(pMid.x, pMid.y),
        strokeWidth = (0.19f * pxScale).coerceIn(5f, 30f),
        cap = StrokeCap.Butt
    )
    drawLine(
        color = Color(0xFF64748B),
        start = Offset(pBack.x, pBack.y - 2f),
        end = Offset(pMid.x, pMid.y - 2f),
        strokeWidth = (0.05f * pxScale).coerceIn(1.5f, 7f)
    )

    // Cooling barrel shroud transitioning from gunmetal steel -> orange -> glowing cherry red as barrel heats!
    val barrelColor = when {
        engine.barrelHeat > 0.7f -> lerpColorDef(Color(0xFFEA580C), Color(0xFFEF4444), (engine.barrelHeat - 0.7f) / 0.3f)
        engine.barrelHeat > 0.35f -> lerpColorDef(Color(0xFF334155), Color(0xFFEA580C), (engine.barrelHeat - 0.35f) / 0.35f)
        else -> Color(0xFF334155)
    }
    drawLine(
        color = barrelColor,
        start = Offset(pMid.x, pMid.y),
        end = Offset(pMuzzle.x, pMuzzle.y),
        strokeWidth = (0.10f * pxScale).coerceIn(3f, 18f),
        cap = StrokeCap.Round
    )
    if (engine.barrelHeat > 0.45f) {
        drawLine(
            color = Color(0xFFF97316).copy(alpha = (engine.barrelHeat - 0.45f) * 0.7f),
            start = Offset(pMid.x, pMid.y),
            end = Offset(pMuzzle.x, pMuzzle.y),
            strokeWidth = (0.20f * pxScale).coerceIn(5f, 32f),
            cap = StrokeCap.Round
        )
        // Rising translucent heat-shimmer waves above the cherry-hot barrel
        val shimmerOffset = sin(engine.simTime * 18f) * 4f
        for (hRing in 0..2) {
            val frac = (hRing * 0.33f + (engine.simTime * 1.8f) % 0.33f)
            val rx = (pMid.x + pMuzzle.x) * 0.5f + shimmerOffset * frac
            val ry = (pMid.y + pMuzzle.y) * 0.5f - frac * (0.55f * pxScale).coerceIn(10f, 52f)
            drawOval(
                color = Color(0xFFFED7AA).copy(alpha = (1f - frac) * (engine.barrelHeat - 0.40f) * 0.55f),
                topLeft = Offset(rx - 0.16f * pxScale, ry - 0.05f * pxScale),
                size = Size(0.32f * pxScale, 0.10f * pxScale),
                style = Stroke(width = 2f)
            )
        }
    }

    // Dynamic Multi-Layer Star Muzzle Flash + Side-Blast Compensator Gas Jets + Shockwave Ring!
    if (flashGlow > 0.05f) {
        val mRadius = (0.60f * pxScale * (0.75f + flashGlow * 0.55f)).coerceIn(12f, 134f)
        // Horizontal compensator gas jets shooting left & right off the barrel tip
        val jetL = proj.project(dirX * (frontDist - 0.08f) - rightX * 0.72f, tipY, dirZ * (frontDist - 0.08f) - rightZ * 0.72f)
        val jetR = proj.project(dirX * (frontDist - 0.08f) + rightX * 0.72f, tipY, dirZ * (frontDist - 0.08f) + rightZ * 0.72f)
        if (jetL != null && jetR != null) {
            drawLine(
                color = Color(0xFFFEF08A).copy(alpha = flashGlow * 0.75f),
                start = Offset(pMuzzle.x, pMuzzle.y),
                end = Offset(jetL.x, jetL.y),
                strokeWidth = (6f * flashGlow + 2f),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFFEF08A).copy(alpha = flashGlow * 0.75f),
                start = Offset(pMuzzle.x, pMuzzle.y),
                end = Offset(jetR.x, jetR.y),
                strokeWidth = (6f * flashGlow + 2f),
                cap = StrokeCap.Round
            )
        }
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, Color(0xFFFEF08A), Color(0xFFFB923C).copy(alpha = 0.65f), Color.Transparent),
                center = Offset(pMuzzle.x, pMuzzle.y),
                radius = mRadius
            ),
            radius = mRadius,
            center = Offset(pMuzzle.x, pMuzzle.y)
        )
        // Rotating star spikes for kinetic action-movie gunfire punch
        val rotBase = (engine.muzzleFlashSeed * 1.13f)
        for (sp in 0..4) {
            val ang = rotBase + sp * 1.2566f
            val spikeLen = mRadius * (if (sp % 2 == 0) 1.35f else 0.90f)
            drawLine(
                color = Color(0xFFFEF9C3).copy(alpha = flashGlow),
                start = Offset(pMuzzle.x, pMuzzle.y),
                end = Offset(pMuzzle.x + cos(ang) * spikeLen, pMuzzle.y + sin(ang) * spikeLen),
                strokeWidth = (4.5f * flashGlow + 1.5f),
                cap = StrokeCap.Round
            )
        }
        // Subtle blue-white pressure shockwave ring
        drawCircle(
            color = Color(0xFFE0F2FE).copy(alpha = flashGlow * 0.40f),
            radius = mRadius * 0.9f,
            center = Offset(pMuzzle.x, pMuzzle.y),
            style = Stroke(width = 2.5f)
        )
    }
}
