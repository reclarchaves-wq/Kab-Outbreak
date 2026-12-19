package com.example.ui.screens.defense

import android.graphics.Paint
import android.graphics.Typeface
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
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

internal data class ProjectedPoint(
    val x: Float,
    val y: Float,
    val depth: Float,
    val scale: Float
)

internal class Projector3D(
    val rig: CameraRig,
    val width: Float,
    val height: Float
) {
    private val cx = width * 0.5f
    private val cy = height * 0.5f
    private val focal = min(width, height) * 0.92f * rig.fovScale
    private val cosRoll = cos(rig.rollRad)
    private val sinRoll = sin(rig.rollRad)

    private val fx: Float
    private val fy: Float
    private val fz: Float
    private val rx: Float
    private val ry: Float
    private val rz: Float
    private val ux: Float
    private val uy: Float
    private val uz: Float

    init {
        val dfx = rig.lookX - rig.posX
        val dfy = rig.lookY - rig.posY
        val dfz = rig.lookZ - rig.posZ
        val fl = sqrt(dfx * dfx + dfy * dfy + dfz * dfz).coerceAtLeast(0.001f)
        fx = dfx / fl; fy = dfy / fl; fz = dfz / fl

        // r = normalize(up0 × f) so looking down +Z yields +X right
        val r0x = fz
        val r0y = 0f
        val r0z = -fx
        val rl = sqrt(r0x * r0x + r0y * r0y + r0z * r0z).coerceAtLeast(0.001f)
        rx = r0x / rl; ry = r0y / rl; rz = r0z / rl

        // u = f × r so +Y stays screen-up
        ux = fy * rz - fz * ry
        uy = fz * rx - fx * rz
        uz = fx * ry - fy * rx
    }

    fun project(wx: Float, wy: Float, wz: Float): ProjectedPoint? {
        val dx = wx - rig.posX
        val dy = wy - rig.posY
        val dz = wz - rig.posZ
        val camZ = dx * fx + dy * fy + dz * fz
        if (camZ <= 0.25f) return null
        val camX = dx * rx + dy * ry + dz * rz
        val camY = dx * ux + dy * uy + dz * uz
        val invZ = focal / camZ
        val px = camX * invZ
        val py = -camY * invZ
        val rrX = px * cosRoll - py * sinRoll
        val rrY = px * sinRoll + py * cosRoll
        return ProjectedPoint(x = cx + rrX, y = cy + rrY, depth = camZ, scale = invZ)
    }

    fun worldDepth(wx: Float, wy: Float, wz: Float): Float {
        return (wx - rig.posX) * fx + (wy - rig.posY) * fy + (wz - rig.posZ) * fz
    }
}

private fun DrawScope.drawQuad3D(
    proj: Projector3D,
    p0: Triple<Float, Float, Float>,
    p1: Triple<Float, Float, Float>,
    p2: Triple<Float, Float, Float>,
    p3: Triple<Float, Float, Float>,
    color: Color,
    strokeColor: Color? = null,
    strokeWidth: Float = 1f
) {
    val a = proj.project(p0.first, p0.second, p0.third) ?: return
    val b = proj.project(p1.first, p1.second, p1.third) ?: return
    val c = proj.project(p2.first, p2.second, p2.third) ?: return
    val d = proj.project(p3.first, p3.second, p3.third) ?: return
    val path = Path().apply {
        moveTo(a.x, a.y)
        lineTo(b.x, b.y)
        lineTo(c.x, c.y)
        lineTo(d.x, d.y)
        close()
    }
    drawPath(path, color = color)
    if (strokeColor != null) {
        drawPath(path, color = strokeColor, style = Stroke(width = strokeWidth))
    }
}

internal fun DrawScope.drawMunicipalDefenseScene(
    engine: MunicipalDefenseEngine,
    isMale: Boolean
) {
    val w = size.width
    val h = size.height
    val proj = Projector3D(engine.cameraRig, w, h)
    val flashGlow = (engine.muzzleFlashTimer / 0.048f).coerceIn(0f, 1f)

    // 1. Overcast Dramatic Philippine Sky + Distant Green Cotabato Hills
    drawDefenseSky(w, h, engine.simTime, flashGlow)

    // 2. Concrete Plaza, Steps, Yellow Highway Lines & Surrounding Street
    drawDefensePlazaAndStreets(proj, engine.simTime)

    // 3. Surrounding Kabacan Shophouse Awnings & Utility Poles on Flanks
    drawFlankingStreetStructures(proj, engine.simTime)

    // 4. Grand Kabacan Municipal Hall Facade (with dynamic muzzle-flash lighting & waving flag!)
    drawMunicipalHallFacade(proj, engine.simTime, flashGlow, engine.blastImpulse)

    // 5. Collect depth-sorted renderables (Barricade, Hero+MG, Zombies, Shells, Smoke)
    val drawItems = mutableListOf<Pair<Float, () -> Unit>>()

    // Hero + Mounted Machine Gun at (0, 0, 0)
    val heroDepth = proj.worldDepth(0f, 0.9f, -0.35f)
    drawItems.add(heroDepth to {
        drawHeroAndHeavyMG(proj, engine, isMale, flashGlow)
    })

    // Sandbag Barricade Arc blocking the entrance (radius ~1.85m)
    val bagCount = 7
    for (i in 0 until bagCount) {
        val angle = -1.25f + (i / (bagCount - 1f)) * 2.50f
        val bx = sin(angle) * 1.85f
        val bz = cos(angle) * 1.85f
        val d = proj.worldDepth(bx, 0.4f, bz)
        drawItems.add(d to {
            drawSandbagStack(proj, bx, bz, angle, engine.barricadeShake, flashGlow, engine.barricadeHp / 100f)
        })
    }

    // Ammo Crates behind/beside the hero
    drawItems.add(proj.worldDepth(-1.35f, 0.25f, -0.7f) to {
        drawAmmoCrate(proj, -1.35f, -0.7f, Color(0xFF3F6212))
    })
    drawItems.add(proj.worldDepth(1.45f, 0.25f, -0.8f) to {
        drawAmmoCrate(proj, 1.45f, -0.8f, Color(0xFF78350F))
    })

    // Swarming Realistic Zombies from ALL directions
    for (z in engine.zombies) {
        val d = proj.worldDepth(z.x, 0.85f, z.z)
        drawItems.add(d to {
            drawDefenseZombie(proj, z, engine.simTime, flashGlow)
        })
    }

    // Painter's algorithm: farthest first!
    drawItems.sortByDescending { it.first }
    for ((_, drawFn) in drawItems) {
        drawFn()
    }

    // 6. Glowing Heavy MG Tracers streaking across the plaza
    for (t in engine.tracers) {
        val a = proj.project(t.startX, t.startY, t.startZ) ?: continue
        val b = proj.project(t.endX, t.endY, t.endZ) ?: continue
        val alpha = (t.life / t.maxLife).coerceIn(0f, 1f)
        drawLine(
            color = Color(0xFFFB923C).copy(alpha = alpha * 0.45f),
            start = Offset(a.x, a.y),
            end = Offset(b.x, b.y),
            strokeWidth = (6.5f * alpha + 1.5f),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFFFEF08A).copy(alpha = alpha * 0.95f),
            start = Offset(a.x, a.y),
            end = Offset(b.x, b.y),
            strokeWidth = (2.8f * alpha + 0.8f),
            cap = StrokeCap.Round
        )
    }

    // 7. Spinning Ejected Brass Shell Casings bouncing across steps
    for (s in engine.shells) {
        val p = proj.project(s.x, s.y, s.z) ?: continue
        val len = (0.14f * p.scale).coerceIn(2f, 12f)
        val dx = cos(s.spin) * len
        val dy = sin(s.spin) * len
        drawLine(
            color = Color(0xFFFBBF24).copy(alpha = (s.life / 1.6f).coerceIn(0.2f, 0.95f)),
            start = Offset(p.x - dx, p.y - dy),
            end = Offset(p.x + dx, p.y + dy),
            strokeWidth = (len * 0.42f).coerceIn(1.5f, 4.5f),
            cap = StrokeCap.Round
        )
    }

    // 8. Volumetric Particles (Blood mist, concrete sparks, sandbag dust, barrel heat steam)
    for (pt in engine.particles) {
        val p = proj.project(pt.x, pt.y, pt.z) ?: continue
        val frac = (pt.life / pt.maxLife).coerceIn(0f, 1f)
        val radius = (pt.size * p.scale).coerceIn(1.5f, 64f)
        drawCircle(
            color = pt.color.copy(alpha = pt.color.alpha * frac),
            radius = radius,
            center = Offset(p.x, p.y)
        )
    }

    // 9. Target Reticle Ring projected onto the plaza when player drags/aims
    if (engine.phase == DefensePhase.ACTIVE && !engine.isAutoAim) {
        val ret = proj.project(engine.aimWorldX, 0.55f, engine.aimWorldZ)
        if (ret != null) {
            val r = (18f + sin(engine.simTime * 14f) * 3f).coerceAtLeast(10f)
            drawCircle(
                color = Color(0xFFEF4444).copy(alpha = 0.85f),
                radius = r,
                center = Offset(ret.x, ret.y),
                style = Stroke(width = 2.5f)
            )
            drawCircle(
                color = Color(0xFFFEF08A),
                radius = 4f,
                center = Offset(ret.x, ret.y)
            )
            drawLine(Color(0xFFEF4444), Offset(ret.x - r - 8f, ret.y), Offset(ret.x - r + 5f, ret.y), 2.2f)
            drawLine(Color(0xFFEF4444), Offset(ret.x + r - 5f, ret.y), Offset(ret.x + r + 8f, ret.y), 2.2f)
            drawLine(Color(0xFFEF4444), Offset(ret.x, ret.y - r - 8f), Offset(ret.x, ret.y - r + 5f), 2.2f)
            drawLine(Color(0xFFEF4444), Offset(ret.x, ret.y + r - 5f), Offset(ret.x, ret.y + r + 8f), 2.2f)
        }
    }

    // 10. Floating Streak Callouts projected in 3D space
    for (c in engine.callouts) {
        val p = proj.project(c.x, c.y, c.z) ?: continue
        val alpha = (c.life / c.maxLife).coerceIn(0f, 1f)
        drawContext.canvas.nativeCanvas.drawText(
            c.text,
            p.x,
            p.y,
            Paint().apply {
                color = c.color.copy(alpha = alpha).toArgb()
                textSize = (22f * (0.7f + alpha * 0.4f)).coerceIn(14f, 34f)
                textAlign = Paint.Align.CENTER
                typeface = Typeface.DEFAULT_BOLD
                setShadowLayer(6f, 0f, 2f, android.graphics.Color.BLACK)
            }
        )
    }

    // 11. Cinematic Post-Processing (Warm muzzle flash wash + moody edge vignette + cinema bars in AUTO)
    if (flashGlow > 0.1f) {
        drawRect(
            color = Color(0xFFF59E0B).copy(alpha = flashGlow * 0.09f),
            size = Size(w, h)
        )
    }
    if (engine.hitStopFlash > 0f) {
        drawRect(
            color = Color.White.copy(alpha = engine.hitStopFlash * 0.14f),
            size = Size(w, h)
        )
    }
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color.Transparent, Color.Transparent, Color(0xFF020617).copy(alpha = 0.48f)),
            center = Offset(w * 0.5f, h * 0.5f),
            radius = maxOf(w, h) * 0.72f
        ),
        size = Size(w, h)
    )
    if (engine.selectedAngle == DefenseCameraAngle.AUTO) {
        val barH = (h * 0.06f).coerceIn(14f, 44f)
        drawRect(color = Color.Black.copy(alpha = 0.88f), topLeft = Offset.Zero, size = Size(w, barH))
        drawRect(color = Color.Black.copy(alpha = 0.88f), topLeft = Offset(0f, h - barH), size = Size(w, barH))
    }
}

private fun DrawScope.drawDefenseSky(w: Float, h: Float, t: Float, flashGlow: Float) {
    val horizonY = h * 0.56f
    drawRect(
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0f to Color(0xFF334155),
                0.36f to Color(0xFF64748B),
                0.70f to Color(0xFF94A3B8),
                1f to Color(0xFFCBD5E1)
            ),
            startY = 0f,
            endY = horizonY + 80f
        ),
        size = Size(w, h)
    )
    // Subtle drifting overcast clouds
    for (i in 0..5) {
        val cx = ((i * w * 0.24f + t * (9f + i * 2f)) % (w + 260f)) - 130f
        val cy = h * (0.10f + (i % 3) * 0.08f)
        drawOval(
            color = Color(0xFFE2E8F0).copy(alpha = 0.26f),
            topLeft = Offset(cx - 120f, cy - 22f),
            size = Size(240f, 44f)
        )
    }
    // Distant green Cotabato hills silhouette
    val hillPath = Path().apply {
        moveTo(0f, h * 0.62f)
        quadraticTo(w * 0.22f, h * 0.42f, w * 0.48f, h * 0.50f)
        quadraticTo(w * 0.76f, h * 0.38f, w, h * 0.52f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(hillPath, color = Color(0xFF3F5B3C).copy(alpha = 0.78f))
    if (flashGlow > 0.2f) {
        drawRect(
            color = Color(0xFFFDE68A).copy(alpha = flashGlow * 0.07f),
            size = Size(w, horizonY)
        )
    }
}

private fun DrawScope.drawDefensePlazaAndStreets(proj: Projector3D, t: Float) {
    // Broad weathered concrete plaza & Kabacan road slab
    drawQuad3D(
        proj,
        Triple(-26f, 0f, -12f),
        Triple(26f, 0f, -12f),
        Triple(26f, 0f, 34f),
        Triple(-26f, 0f, 34f),
        color = Color(0xFF9C968D)
    )
    // Darker road corridor running straight toward the Municipal Hall entrance
    drawQuad3D(
        proj,
        Triple(-7.5f, 0.01f, 3f),
        Triple(7.5f, 0.01f, 3f),
        Triple(7.5f, 0.01f, 34f),
        Triple(-7.5f, 0.01f, 34f),
        color = Color(0xFF837D75)
    )
    // Concrete block expansion grid lines across the plaza
    for (gx in -18..18 step 4) {
        val a = proj.project(gx.toFloat(), 0.02f, -6f) ?: continue
        val b = proj.project(gx.toFloat(), 0.02f, 30f) ?: continue
        drawLine(Color(0xFF57534E).copy(alpha = 0.32f), Offset(a.x, a.y), Offset(b.x, b.y), 1.4f)
    }
    for (gz in 0..30 step 4) {
        val a = proj.project(-20f, 0.02f, gz.toFloat()) ?: continue
        val b = proj.project(20f, 0.02f, gz.toFloat()) ?: continue
        drawLine(Color(0xFF57534E).copy(alpha = 0.32f), Offset(a.x, a.y), Offset(b.x, b.y), 1.4f)
    }
    // Iconic dashed yellow Philippine highway center line leading into the plaza
    for (seg in 4..28 step 4) {
        drawQuad3D(
            proj,
            Triple(-0.18f, 0.03f, seg.toFloat()),
            Triple(0.18f, 0.03f, seg.toFloat()),
            Triple(0.18f, 0.03f, seg + 2.1f),
            Triple(-0.18f, 0.03f, seg + 2.1f),
            color = Color(0xFFEAB308).copy(alpha = 0.85f)
        )
    }
    // Elevated concrete apron right beneath the Municipal Hall steps
    drawQuad3D(
        proj,
        Triple(-12f, 0.08f, -10f),
        Triple(12f, 0.08f, -10f),
        Triple(12f, 0.08f, -1.6f),
        Triple(-12f, 0.08f, -1.6f),
        color = Color(0xFFCBD5E1)
    )
    // Two grand wide entrance steps leading up into the portico
    drawQuad3D(
        proj,
        Triple(-8.5f, 0.24f, -10f),
        Triple(8.5f, 0.24f, -10f),
        Triple(8.5f, 0.24f, -2.5f),
        Triple(-8.5f, 0.24f, -2.5f),
        color = Color(0xFFE2E8F0),
        strokeColor = Color(0xFF64748B)
    )
    // Glowing tactical perimeter ring around barricade defense radius
    for (i in 0..15) {
        val a0 = -1.32f + (i / 16f) * 2.64f
        val a1 = -1.32f + ((i + 1) / 16f) * 2.64f
        val p0 = proj.project(sin(a0) * 2.25f, 0.03f, cos(a0) * 2.25f) ?: continue
        val p1 = proj.project(sin(a1) * 2.25f, 0.03f, cos(a1) * 2.25f) ?: continue
        drawLine(
            color = Color(0xFFFBBF24).copy(alpha = 0.28f + 0.12f * sin(t * 4f)),
            start = Offset(p0.x, p0.y),
            end = Offset(p1.x, p1.y),
            strokeWidth = 2.4f
        )
    }
}

private fun DrawScope.drawFlankingStreetStructures(proj: Projector3D, t: Float) {
    // Left & right Filipino sari-sari shophouses flanking the plaza edges for authentic Kabacan feel
    for (side in listOf(-1f, 1f)) {
        val bx = side * 13.5f
        val innerX = side * 10.5f
        val awningColor = if (side < 0f) Color(0xFF1D4ED8) else Color(0xFFDC2626)
        // Concrete side building facade
        drawQuad3D(
            proj,
            Triple(bx, 0f, 5f),
            Triple(bx, 0f, 18f),
            Triple(bx, 6.2f, 18f),
            Triple(bx, 6.2f, 5f),
            color = Color(0xFFD6D3D1),
            strokeColor = Color(0xFF6B7280)
        )
        // Slanted bright trapal awning facing the road
        drawQuad3D(
            proj,
            Triple(bx, 3.2f, 5.5f),
            Triple(bx, 3.2f, 17.5f),
            Triple(innerX, 2.5f, 17.5f),
            Triple(innerX, 2.5f, 5.5f),
            color = awningColor
        )
        // Concrete utility poles flanking the road
        for (pz in listOf(4f, 14f, 24f)) {
            val base = proj.project(side * 8.6f, 0f, pz) ?: continue
            val top = proj.project(side * 8.6f, 7.6f, pz) ?: continue
            drawLine(Color(0xFF94A3B8), Offset(base.x, base.y), Offset(top.x, top.y), (5f * base.scale / 45f).coerceIn(2f, 8f))
        }
        // Orange traffic cones with fluttering yellow quarantine hazard tape flanking the plaza road!
        val c1 = proj.project(side * 4.8f, 0f, 2.8f)
        val c1Top = proj.project(side * 4.8f, 0.72f, 2.8f)
        val c2 = proj.project(side * 7.8f, 0f, 5.2f)
        val c2Top = proj.project(side * 7.8f, 0.72f, 5.2f)
        if (c1 != null && c1Top != null && c2 != null && c2Top != null) {
            for ((b, tp) in listOf(c1 to c1Top, c2 to c2Top)) {
                drawLine(Color(0xFFEA580C), Offset(b.x, b.y), Offset(tp.x, tp.y), (0.28f * b.scale).coerceIn(4f, 18f), StrokeCap.Round)
                drawLine(Color.White, Offset((b.x + tp.x) * 0.5f, (b.y + tp.y) * 0.5f), Offset(tp.x, tp.y), (0.14f * b.scale).coerceIn(2f, 9f), StrokeCap.Round)
            }
            val midTape = proj.project(side * 6.3f, 0.58f + sin(t * 7f + side) * 0.08f, 4.0f)
            if (midTape != null) {
                val tape = Path().apply {
                    moveTo(c1Top.x, c1Top.y)
                    quadraticTo(midTape.x, midTape.y, c2Top.x, c2Top.y)
                }
                drawPath(tape, color = Color(0xFFFACC15), style = Stroke(width = 3.2f, cap = StrokeCap.Round))
            }
        }
    }
}

private fun DrawScope.drawMunicipalHallFacade(
    proj: Projector3D,
    t: Float,
    flashGlow: Float,
    blastImpulse: Float
) {
    val wallTint = lerpColorDef(Color(0xFFF1F5F9), Color(0xFFFDE68A), flashGlow * 0.28f)
    val colTint = lerpColorDef(Color(0xFFE2E8F0), Color(0xFFFEF08A), flashGlow * 0.35f)
    val facadeZ = -6.8f
    val porticoZ = -3.8f

    // Main grand Municipal Hall back building wall
    drawQuad3D(
        proj,
        Triple(-12.5f, 0.24f, facadeZ),
        Triple(12.5f, 0.24f, facadeZ),
        Triple(12.5f, 8.2f, facadeZ),
        Triple(-12.5f, 8.2f, facadeZ),
        color = wallTint,
        strokeColor = Color(0xFF94A3B8)
    )
    // Royal blue lower wainscot band (classic Philippine LGU civic hall look)
    drawQuad3D(
        proj,
        Triple(-12.5f, 0.24f, facadeZ + 0.04f),
        Triple(12.5f, 0.24f, facadeZ + 0.04f),
        Triple(12.5f, 2.3f, facadeZ + 0.04f),
        Triple(-12.5f, 2.3f, facadeZ + 0.04f),
        color = Color(0xFF1E3A8A)
    )
    // Arched central mahogany doorway behind the hero
    drawQuad3D(
        proj,
        Triple(-1.8f, 0.24f, facadeZ + 0.08f),
        Triple(1.8f, 0.24f, facadeZ + 0.08f),
        Triple(1.8f, 4.1f, facadeZ + 0.08f),
        Triple(-1.8f, 4.1f, facadeZ + 0.08f),
        color = Color(0xFF1E293B),
        strokeColor = Color(0xFFD97706),
        strokeWidth = 2.4f
    )
    // Flanking tall civic glass windows
    for (wx in listOf(-8.5f, -5.2f, 5.2f, 8.5f)) {
        drawQuad3D(
            proj,
            Triple(wx - 0.9f, 2.8f, facadeZ + 0.08f),
            Triple(wx + 0.9f, 2.8f, facadeZ + 0.08f),
            Triple(wx + 0.9f, 5.8f, facadeZ + 0.08f),
            Triple(wx - 0.9f, 5.8f, facadeZ + 0.08f),
            color = Color(0xFF334155),
            strokeColor = Color(0xFFCBD5E1),
            strokeWidth = 1.6f
        )
    }

    // Grand Portico Roof Fascia & Triangular Pediment
    drawQuad3D(
        proj,
        Triple(-9.4f, 6.2f, porticoZ),
        Triple(9.4f, 6.2f, porticoZ),
        Triple(9.4f, 7.6f, porticoZ),
        Triple(-9.4f, 7.6f, porticoZ),
        color = Color(0xFF1D4ED8),
        strokeColor = Color.White,
        strokeWidth = 1.8f
    )
    // Portico ceiling soffit
    drawQuad3D(
        proj,
        Triple(-9.4f, 6.2f, porticoZ),
        Triple(9.4f, 6.2f, porticoZ),
        Triple(9.4f, 6.2f, facadeZ),
        Triple(-9.4f, 6.2f, facadeZ),
        color = Color(0xFFCBD5E1)
    )
    // Pediment triangle above entrance
    val pLeft = proj.project(-9.8f, 7.6f, porticoZ + 0.05f)
    val pRight = proj.project(9.8f, 7.6f, porticoZ + 0.05f)
    val pPeak = proj.project(0f, 10.1f, porticoZ + 0.05f)
    if (pLeft != null && pRight != null && pPeak != null) {
        val ped = Path().apply {
            moveTo(pLeft.x, pLeft.y)
            lineTo(pPeak.x, pPeak.y)
            lineTo(pRight.x, pRight.y)
            close()
        }
        drawPath(ped, color = colTint)
        drawPath(ped, color = Color(0xFF1E3A8A), style = Stroke(width = 3f))
    }

    // Official Signage on Fascia: "KABACAN MUNICIPAL HALL"
    val signCenter = proj.project(0f, 6.92f, porticoZ + 0.08f)
    if (signCenter != null && signCenter.depth > 1.2f) {
        val fontSize = (0.72f * signCenter.scale).coerceIn(8f, 34f)
        drawContext.canvas.nativeCanvas.drawText(
            "KABACAN MUNICIPAL HALL",
            signCenter.x,
            signCenter.y + fontSize * 0.34f,
            Paint().apply {
                color = android.graphics.Color.WHITE
                textSize = fontSize
                textAlign = Paint.Align.CENTER
                typeface = Typeface.DEFAULT_BOLD
                setShadowLayer(4f, 0f, 2f, android.graphics.Color.BLACK)
            }
        )
    }

    // Four Neoclassical Entrance Pillars catching muzzle-flash + alternating emergency strobe glow!
    val redPulse = ((sin(t * 9f) + 1f) * 0.5f)
    val bluePulse = 1f - redPulse
    for ((idx, cx) in listOf(-7.2f, -3.2f, 3.2f, 7.2f).withIndex()) {
        val bot = proj.project(cx, 0.24f, porticoZ) ?: continue
        val top = proj.project(cx, 6.2f, porticoZ) ?: continue
        val colW = (0.85f * bot.scale).coerceIn(6f, 64f)
        val strobe = if (idx < 2) Color(0xFFEF4444).copy(alpha = redPulse * 0.22f) else Color(0xFF3B82F6).copy(alpha = bluePulse * 0.22f)
        drawLine(colTint, Offset(bot.x, bot.y), Offset(top.x, top.y), strokeWidth = colW, cap = StrokeCap.Butt)
        drawLine(strobe, Offset(bot.x, bot.y), Offset(top.x, top.y), strokeWidth = colW, cap = StrokeCap.Butt)
        drawLine(Color(0xFF64748B).copy(alpha = 0.45f), Offset(bot.x + colW * 0.35f, bot.y), Offset(top.x + colW * 0.35f, top.y), strokeWidth = colW * 0.22f)
    }

    // Animated Waving Philippine Flag on Tall Flagpole!
    val poleBase = proj.project(-4.8f, 0.24f, -2.1f)
    val poleTop = proj.project(-4.8f, 9.8f, -2.1f)
    if (poleBase != null && poleTop != null) {
        drawLine(Color(0xFFE2E8F0), Offset(poleBase.x, poleBase.y), Offset(poleTop.x, poleTop.y), (0.11f * poleBase.scale).coerceIn(2f, 8f))
        val wave = sin(t * 7f) * (0.28f + blastImpulse * 0.16f)
        val fTopR = proj.project(-4.8f + 2.2f, 9.6f + wave * 0.4f, -2.1f + wave)
        val fMidR = proj.project(-4.8f + 2.2f, 8.95f + wave * 0.3f, -2.1f + wave * 1.15f)
        val fBotR = proj.project(-4.8f + 2.2f, 8.3f + wave * 0.4f, -2.1f + wave)
        val fTopL = proj.project(-4.8f, 9.6f, -2.1f)
        val fMidL = proj.project(-4.8f, 8.95f, -2.1f)
        val fBotL = proj.project(-4.8f, 8.3f, -2.1f)
        val fTri = proj.project(-4.8f + 0.9f, 8.95f, -2.1f + wave * 0.35f)
        if (fTopL != null && fMidL != null && fBotL != null && fTopR != null && fMidR != null && fBotR != null && fTri != null) {
            val bluePath = Path().apply {
                moveTo(fTopL.x, fTopL.y); lineTo(fTopR.x, fTopR.y); lineTo(fMidR.x, fMidR.y); lineTo(fMidL.x, fMidL.y); close()
            }
            val redPath = Path().apply {
                moveTo(fMidL.x, fMidL.y); lineTo(fMidR.x, fMidR.y); lineTo(fBotR.x, fBotR.y); lineTo(fBotL.x, fBotL.y); close()
            }
            val triPath = Path().apply {
                moveTo(fTopL.x, fTopL.y); lineTo(fTri.x, fTri.y); lineTo(fBotL.x, fBotL.y); close()
            }
            drawPath(bluePath, Color(0xFF0038A8))
            drawPath(redPath, Color(0xFFCE1126))
            drawPath(triPath, Color.White)
            val sun = proj.project(-4.8f + 0.34f, 8.95f, -2.1f + wave * 0.15f)
            if (sun != null) {
                drawCircle(Color(0xFFFCD116), (0.13f * sun.scale).coerceIn(1.5f, 6f), Offset(sun.x, sun.y))
            }
        }
    }
}

private fun DrawScope.drawSandbagStack(
    proj: Projector3D,
    bx: Float,
    bz: Float,
    angle: Float,
    shake: Float,
    flashGlow: Float,
    hpFrac: Float
) {
    val jitter = sin(angle * 15f + bz * 10f) * shake * 0.04f
    val p = proj.project(bx + jitter, 0.42f, bz) ?: return
    val w = (1.05f * p.scale).coerceIn(12f, 110f)
    val h = (0.76f * p.scale).coerceIn(8f, 78f)
    val bagColor = lerpColorDef(Color(0xFFA89878), Color(0xFFFDE68A), flashGlow * 0.22f)
    val bagDark = if (hpFrac < 0.35f) Color(0xFF574734) else Color(0xFF78684C)

    // Soft ground contact shadow
    drawOval(Color.Black.copy(alpha = 0.28f), Offset(p.x - w * 0.56f, p.y + h * 0.25f), Size(w * 1.12f, h * 0.45f))
    // Stacked burlap sandbags (2 rows)
    drawRoundRect(
        color = bagDark,
        topLeft = Offset(p.x - w * 0.5f, p.y - h * 0.05f),
        size = Size(w, h * 0.52f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(h * 0.22f)
    )
    drawRoundRect(
        color = bagColor,
        topLeft = Offset(p.x - w * 0.46f, p.y - h * 0.50f),
        size = Size(w * 0.92f, h * 0.52f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(h * 0.22f)
    )
    // Seam tie line across center
    drawLine(Color(0xFF44403C).copy(alpha = 0.45f), Offset(p.x - w * 0.42f, p.y - h * 0.24f), Offset(p.x + w * 0.42f, p.y - h * 0.24f), 1.4f)
}

private fun DrawScope.drawAmmoCrate(proj: Projector3D, cx: Float, cz: Float, color: Color) {
    val p = proj.project(cx, 0.28f, cz) ?: return
    val w = (0.76f * p.scale).coerceIn(8f, 64f)
    val h = (0.48f * p.scale).coerceIn(6f, 42f)
    drawOval(Color.Black.copy(alpha = 0.25f), Offset(p.x - w * 0.55f, p.y + h * 0.28f), Size(w * 1.1f, h * 0.35f))
    drawRect(color, Offset(p.x - w * 0.5f, p.y - h * 0.5f), Size(w, h))
    drawRect(Color(0xFFFBBF24).copy(alpha = 0.55f), Offset(p.x - w * 0.42f, p.y - h * 0.14f), Size(w * 0.84f, h * 0.16f))
}

private fun DrawScope.drawDefenseZombie(
    proj: Projector3D,
    z: DefenseZombie,
    t: Float,
    flashGlow: Float
) {
    val sMul = z.kind.scale
    val foot = proj.project(z.x, 0f, z.z) ?: return
    val fall = (z.fallProgress / 0.85f).coerceIn(0f, 1f)
    val headWorldY = 1.66f * sMul * (1f - fall * 0.82f)
    val bodyH = (headWorldY * foot.scale).coerceIn(6f, 220f)
    val bodyW = (0.50f * sMul * foot.scale).coerceIn(4f, 85f)
    val fadeAlpha = if (z.isDead) (1f - (z.fallProgress - 0.8f).coerceAtLeast(0f)).coerceIn(0f, 1f) else 1f
    if (fadeAlpha <= 0.04f) return

    val stride = if (z.isDead) 0f else sin(z.walkPhase)
    val lurchX = if (z.isDead) z.fallDirX * fall * bodyW * 0.8f else sin(z.walkPhase * 0.5f + z.id) * bodyW * 0.14f
    val hitColor = if (z.hitFlash > 0f) Color(0xFFFEF08A) else z.skinColor
    val skin = lerpColorDef(hitColor, Color(0xFFFDE68A), flashGlow * 0.18f).copy(alpha = fadeAlpha)
    val shirt = (if (z.hitFlash > 0f) Color(0xFFFCA5A5) else z.shirtColor).copy(alpha = fadeAlpha)
    val pants = z.pantsColor.copy(alpha = fadeAlpha)

    // Soft concrete ground contact shadow
    drawOval(
        Color.Black.copy(alpha = 0.28f * fadeAlpha),
        Offset(foot.x - bodyW * 0.65f, foot.y - bodyW * 0.16f),
        Size(bodyW * 1.3f, bodyW * 0.36f)
    )

    if (z.isDead && fall > 0.65f) {
        // Collapsed realistic ragdoll silhouette lying flat on the concrete plaza
        drawOval(shirt, Offset(foot.x - bodyW * 0.7f, foot.y - bodyW * 0.28f), Size(bodyW * 1.4f, bodyW * 0.42f))
        drawCircle(skin, bodyW * 0.26f, Offset(foot.x + z.fallDirX * bodyW * 0.6f, foot.y - bodyW * 0.14f))
        return
    }

    val hipY = foot.y - bodyH * 0.48f
    val shoulderY = foot.y - bodyH * 0.82f
    val cx = foot.x + lurchX

    // Legs
    drawLine(pants, Offset(cx - bodyW * 0.22f, hipY), Offset(foot.x - bodyW * 0.26f + stride * bodyW * 0.18f, foot.y), (bodyW * 0.28f).coerceAtLeast(1.8f), StrokeCap.Round)
    drawLine(pants, Offset(cx + bodyW * 0.22f, hipY), Offset(foot.x + bodyW * 0.26f - stride * bodyW * 0.18f, foot.y), (bodyW * 0.28f).coerceAtLeast(1.8f), StrokeCap.Round)

    // Torso (torn civilian shirt + dried chest bloodstain)
    drawRoundRect(
        color = shirt,
        topLeft = Offset(cx - bodyW * 0.42f, shoulderY),
        size = Size(bodyW * 0.84f, hipY - shoulderY + bodyW * 0.08f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(bodyW * 0.14f)
    )
    if (z.bloodSeed % 2 == 0) {
        drawOval(
            color = Color(0xFF7F1D1D).copy(alpha = 0.72f * fadeAlpha),
            topLeft = Offset(cx - bodyW * 0.22f, shoulderY + bodyH * 0.08f),
            size = Size(bodyW * 0.44f, bodyH * 0.16f)
        )
    }

    // Crooked reaching zombie arms lunging toward the barricade
    val armWave = sin(z.walkPhase + 1.2f) * bodyW * 0.16f
    drawLine(skin, Offset(cx - bodyW * 0.42f, shoulderY + bodyW * 0.10f), Offset(cx - bodyW * 0.72f, shoulderY + bodyW * 0.35f + armWave), (bodyW * 0.18f).coerceAtLeast(1.4f), StrokeCap.Round)
    drawLine(skin, Offset(cx + bodyW * 0.42f, shoulderY + bodyW * 0.10f), Offset(cx + bodyW * 0.72f, shoulderY + bodyW * 0.32f - armWave), (bodyW * 0.18f).coerceAtLeast(1.4f), StrokeCap.Round)

    // Realistic oval skull / messy hair / dark sunken eye sockets
    val headR = (bodyW * 0.28f).coerceAtLeast(2.2f)
    val headY = shoulderY - headR * 0.88f
    drawCircle(skin, headR, Offset(cx, headY))
    drawArc(
        color = z.hairColor.copy(alpha = fadeAlpha),
        startAngle = 175f,
        sweepAngle = 190f,
        useCenter = true,
        topLeft = Offset(cx - headR * 1.05f, headY - headR * 1.05f),
        size = Size(headR * 2.1f, headR * 1.7f)
    )
    if (headR > 4.5f) {
        drawCircle(Color(0xFF18181B).copy(alpha = 0.88f * fadeAlpha), headR * 0.22f, Offset(cx - headR * 0.32f, headY - headR * 0.05f))
        drawCircle(Color(0xFF18181B).copy(alpha = 0.88f * fadeAlpha), headR * 0.22f, Offset(cx + headR * 0.32f, headY - headR * 0.05f))
        drawCircle(Color(0xFFDC2626).copy(alpha = 0.85f * fadeAlpha), headR * 0.09f, Offset(cx - headR * 0.32f, headY - headR * 0.05f))
        drawCircle(Color(0xFFDC2626).copy(alpha = 0.85f * fadeAlpha), headR * 0.09f, Offset(cx + headR * 0.32f, headY - headR * 0.05f))
    }

    // Subtle red HP bar on damaged Brute zombies
    if (z.kind == DefenseZombieKind.BRUTE && z.hp < z.maxHp && bodyW > 10f) {
        val frac = (z.hp / z.maxHp.toFloat()).coerceIn(0f, 1f)
        drawRect(Color.Black.copy(alpha = 0.65f), Offset(cx - bodyW * 0.45f, headY - headR * 1.9f), Size(bodyW * 0.9f, 4f))
        drawRect(Color(0xFFEF4444), Offset(cx - bodyW * 0.45f, headY - headR * 1.9f), Size(bodyW * 0.9f * frac, 4f))
    }
}

internal fun lerpColorDef(a: Color, b: Color, t: Float): Color {
    val c = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * c,
        green = a.green + (b.green - a.green) * c,
        blue = a.blue + (b.blue - a.blue) * c,
        alpha = a.alpha + (b.alpha - a.alpha) * c
    )
}
