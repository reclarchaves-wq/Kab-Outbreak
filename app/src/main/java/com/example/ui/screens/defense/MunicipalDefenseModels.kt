package com.example.ui.screens.defense

import androidx.compose.ui.graphics.Color
import com.example.audio.SoundCue
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * World coordinate system (meters):
 * - (0, 0, 0) is center of the sandbag barricade / heavy machine gun mount.
 * - +Z points outward into the concrete plaza and Kabacan street (where zombies swarm from).
 * - -Z points backward into the grand Kabacan Municipal Hall steps & entrance columns.
 * - +X points to the right flank; -X points to the left flank.
 * - +Y points upward.
 */
enum class DefenseCameraAngle(val shortLabel: String, val fullLabel: String) {
    AUTO("AUTO", "AI Director Cam"),
    OVER_SHOULDER("SHOULDER", "Over-the-Shoulder"),
    HERO_LOW("HERO", "Low-Angle Hero"),
    DRONE_TOP("DRONE", "Tactical Drone"),
    SIDE_SWEEP("SIDE", "Barricade Side Cam"),
    CLOSE_UP("CLOSE", "Recoil Action Cam")
}

enum class DefensePhase {
    ACTIVE,
    VICTORY,
    DEFEAT
}

enum class DefenseZombieKind(
    val maxHp: Int,
    val baseSpeed: Float,
    val scale: Float
) {
    RUNNER(maxHp = 2, baseSpeed = 4.6f, scale = 0.96f),
    SHAMBLER(maxHp = 3, baseSpeed = 2.8f, scale = 1.0f),
    BRUTE(maxHp = 6, baseSpeed = 2.2f, scale = 1.18f)
}

data class DefenseZombie(
    val id: Long,
    val kind: DefenseZombieKind,
    var x: Float,
    var z: Float,
    var y: Float = 0f,
    var hp: Int,
    val maxHp: Int,
    var speed: Float,
    var hitFlash: Float = 0f,
    var walkPhase: Float,
    var isDead: Boolean = false,
    var fallProgress: Float = 0f,
    var fallDirX: Float = 0f,
    var fallDirZ: Float = 1f,
    var lungeCooldown: Float = 0.4f,
    var shirtColor: Color,
    var pantsColor: Color,
    var skinColor: Color,
    var hairColor: Color,
    var bloodSeed: Int
)

data class DefenseTracer(
    val startX: Float,
    val startY: Float,
    val startZ: Float,
    val endX: Float,
    val endY: Float,
    val endZ: Float,
    var life: Float,
    val maxLife: Float = 0.085f
)

data class DefenseShellCasing(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var spin: Float,
    var spinVel: Float,
    var life: Float,
    var bounced: Boolean = false
)

data class DefenseParticle(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    var size: Float,
    val color: Color,
    var life: Float,
    val maxLife: Float,
    val isSmoke: Boolean = false
)

data class DefenseCallout(
    val text: String,
    var x: Float,
    var y: Float,
    var z: Float,
    val color: Color,
    var life: Float,
    val maxLife: Float = 0.72f
)

data class CameraRig(
    val posX: Float,
    val posY: Float,
    val posZ: Float,
    val lookX: Float,
    val lookY: Float,
    val lookZ: Float,
    val fovScale: Float,
    val rollRad: Float = 0f
)

data class DefenseHudSnapshot(
    val remainingSeconds: Float,
    val elapsedSeconds: Float,
    val barricadeHp: Float,
    val maxBarricadeHp: Float,
    val kills: Int,
    val streak: Int,
    val bestStreak: Int,
    val shotsFired: Int,
    val activeZombies: Int,
    val barrelHeat: Float,
    val waveLabel: String,
    val activeAngle: DefenseCameraAngle,
    val phase: DefensePhase,
    val isAutoAim: Boolean,
    val isCinemaAutoCam: Boolean
)

class MunicipalDefenseEngine(
    private val onSoundCue: (SoundCue) -> Unit
) {
    companion object {
        const val TOTAL_DURATION_SECONDS = 60f
        const val BARRICADE_MAX_HP = 100f
        const val GUN_PIVOT_Y = 1.24f
        const val GUN_BARREL_LENGTH = 1.55f
        const val MAX_AIM_YAW_RAD = 1.32f // ~75.6 deg left and right wide sweep
        const val BARRICADE_RADIUS = 2.0f
    }

    var phase: DefensePhase = DefensePhase.ACTIVE
        private set
    var elapsedSeconds: Float = 0f
        private set
    var simTime: Float = 0f
        private set
    var barricadeHp: Float = BARRICADE_MAX_HP
        private set
    var barricadeShake: Float = 0f
        private set

    // Gun & Hero Aim Kinematics
    var targetAimYaw: Float = 0f
    var currentAimYaw: Float = 0f
        private set
    var targetAimPitch: Float = -0.04f
    var currentAimPitch: Float = -0.04f
        private set
    var aimAngularVel: Float = 0f
        private set
    var aimWorldX: Float = 0f
        private set
    var aimWorldZ: Float = 11f
        private set

    // Secondary physics for creative character animations
    var recoilKick: Float = 0f
        private set
    var muzzleFlashTimer: Float = 0f
        private set
    var muzzleFlashSeed: Int = 0
        private set
    var barrelHeat: Float = 0f
        private set
    var beltPhase: Float = 0f
        private set
    var heroStepPhase: Float = 0f
        private set
    var ponytailLagX: Float = 0f
        private set
    var ponytailLagVel: Float = 0f
        private set
    var blastImpulse: Float = 0f
        private set
    var hitStopFlash: Float = 0f
        private set
    var screenShake: Float = 0f
        private set
    var slowMoTimer: Float = 0f
        private set

    // Camera Director
    var selectedAngle: DefenseCameraAngle = DefenseCameraAngle.AUTO
    var activeResolvedAngle: DefenseCameraAngle = DefenseCameraAngle.OVER_SHOULDER
        private set
    var cameraRig: CameraRig = targetRigFor(DefenseCameraAngle.OVER_SHOULDER, 0f, 0f, 0f)
        private set
    private var autoCutTimer: Float = 0f
    private var autoCycleIdx: Int = 0
    private val cinemaOrder = listOf(
        DefenseCameraAngle.OVER_SHOULDER,
        DefenseCameraAngle.HERO_LOW,
        DefenseCameraAngle.SIDE_SWEEP,
        DefenseCameraAngle.DRONE_TOP,
        DefenseCameraAngle.CLOSE_UP
    )

    // Modes & Stats
    var isAutoAim: Boolean = true
    var kills: Int = 0
        private set
    var streak: Int = 0
        private set
    var bestStreak: Int = 0
        private set
    var shotsFired: Int = 0
        private set
    private var streakDecayTimer: Float = 0f
    private var fireCooldown: Float = 0f
    private var spawnCooldown: Float = 0f
    private var soundThrottleTimer: Float = 0f
    private var smokeEmitTimer: Float = 0f
    private var nextId: Long = 1L

    // World Entities
    val zombies = mutableListOf<DefenseZombie>()
    val tracers = mutableListOf<DefenseTracer>()
    val shells = mutableListOf<DefenseShellCasing>()
    val particles = mutableListOf<DefenseParticle>()
    val callouts = mutableListOf<DefenseCallout>()

    private val shirtPalette = listOf(
        Color(0xFF4B5563), Color(0xFF6B7280), Color(0xFF78716C),
        Color(0xFF334155), Color(0xFF7F1D1D), Color(0xFF1E3A8A),
        Color(0xFF3F6212), Color(0xFF92400E), Color(0xFFD6D3D1)
    )
    private val pantsPalette = listOf(
        Color(0xFF1F2937), Color(0xFF374151), Color(0xFF27272A),
        Color(0xFF1E293B), Color(0xFF44403C)
    )
    private val skinPalette = listOf(
        Color(0xFF8C9482), Color(0xFF7B8270), Color(0xFF9AA18D),
        Color(0xFF6E7565)
    )
    private val hairPalette = listOf(
        Color(0xFF111827), Color(0xFF1F2937), Color(0xFF292524), Color(0xFF09090B)
    )

    init {
        reset()
    }

    fun reset() {
        phase = DefensePhase.ACTIVE
        elapsedSeconds = 0f
        simTime = 0f
        barricadeHp = BARRICADE_MAX_HP
        barricadeShake = 0f
        currentAimYaw = 0f
        targetAimYaw = 0f
        currentAimPitch = -0.04f
        targetAimPitch = -0.04f
        aimAngularVel = 0f
        aimWorldX = 0f
        aimWorldZ = 11f
        recoilKick = 0f
        muzzleFlashTimer = 0f
        barrelHeat = 0f
        beltPhase = 0f
        heroStepPhase = 0f
        ponytailLagX = 0f
        ponytailLagVel = 0f
        blastImpulse = 0f
        hitStopFlash = 0f
        screenShake = 0f
        slowMoTimer = 0f
        autoCutTimer = 0f
        autoCycleIdx = 0
        kills = 0
        streak = 0
        bestStreak = 0
        shotsFired = 0
        streakDecayTimer = 0f
        fireCooldown = 0f
        spawnCooldown = 0f
        soundThrottleTimer = 0f
        smokeEmitTimer = 0f
        zombies.clear()
        tracers.clear()
        shells.clear()
        particles.clear()
        callouts.clear()
        activeResolvedAngle = if (selectedAngle == DefenseCameraAngle.AUTO) {
            DefenseCameraAngle.OVER_SHOULDER
        } else {
            selectedAngle
        }
        cameraRig = targetRigFor(activeResolvedAngle, 0f, 0f, 0f)

        // Pre-populate the entire plaza immediately so there is ZERO dull opening second!
        for (i in 0 until 26) {
            spawnZombie(initialSpread = true)
        }
    }

    fun setCameraAngle(angle: DefenseCameraAngle) {
        selectedAngle = angle
        if (angle == DefenseCameraAngle.AUTO) {
            autoCutTimer = 0f
            activeResolvedAngle = cinemaOrder[autoCycleIdx % cinemaOrder.size]
        } else {
            activeResolvedAngle = angle
        }
    }

    /**
     * Touch-drag aim steering from screen normalized coordinates (-1f..+1f left/right, 0f..1f depth).
     */
    fun steerAimFromTouch(normX: Float, normY: Float) {
        isAutoAim = false
        val desiredYaw = (normX.coerceIn(-1f, 1f)) * MAX_AIM_YAW_RAD
        // Invert yaw when camera is HERO_LOW looking back at the player so dragging left always fires viewer-left
        targetAimYaw = if (activeResolvedAngle == DefenseCameraAngle.HERO_LOW) {
            -desiredYaw
        } else {
            desiredYaw
        }
        targetAimPitch = (-0.16f + (1f - normY.coerceIn(0f, 1f)) * 0.22f).coerceIn(-0.18f, 0.08f)
    }

    fun waveLabel(): String = when {
        phase == DefensePhase.VICTORY -> "MUNICIPAL HALL SECURED!"
        phase == DefensePhase.DEFEAT -> "BARRICADE BREACHED"
        elapsedSeconds < 15f -> "WAVE 1 • FIRST BREACH"
        elapsedSeconds < 35f -> "WAVE 2 • FULL ENCIRCLEMENT"
        elapsedSeconds < 50f -> "WAVE 3 • OVERDRIVE HORDE"
        else -> "FINAL STAND • HOLD THE LINE!"
    }

    fun snapshot(): DefenseHudSnapshot = DefenseHudSnapshot(
        remainingSeconds = (TOTAL_DURATION_SECONDS - elapsedSeconds).coerceAtLeast(0f),
        elapsedSeconds = elapsedSeconds,
        barricadeHp = barricadeHp,
        maxBarricadeHp = BARRICADE_MAX_HP,
        kills = kills,
        streak = streak,
        bestStreak = bestStreak,
        shotsFired = shotsFired,
        activeZombies = zombies.count { !it.isDead },
        barrelHeat = barrelHeat,
        waveLabel = waveLabel(),
        activeAngle = activeResolvedAngle,
        phase = phase,
        isAutoAim = isAutoAim,
        isCinemaAutoCam = selectedAngle == DefenseCameraAngle.AUTO
    )

    fun step(rawDt: Float) {
        val clampedDt = rawDt.coerceIn(0.001f, 0.05f)
        if (phase != DefensePhase.ACTIVE) {
            // Keep gentle cinematic motion and smoke after ending
            simTime += clampedDt
            updateParticlesAndShells(clampedDt * 0.65f)
            updateCamera(clampedDt)
            recoilKick = (recoilKick - clampedDt * 5f).coerceAtLeast(0f)
            muzzleFlashTimer = (muzzleFlashTimer - clampedDt).coerceAtLeast(0f)
            barrelHeat = (barrelHeat - clampedDt * 0.25f).coerceAtLeast(0f)
            return
        }

        // Dramatic micro slow-motion pulse on huge multi-kills or final climax beat
        val timeScale = if (slowMoTimer > 0f) {
            slowMoTimer = (slowMoTimer - clampedDt).coerceAtLeast(0f)
            0.48f
        } else {
            1f
        }
        val dt = clampedDt * timeScale
        simTime += dt
        elapsedSeconds += clampedDt

        if (elapsedSeconds >= TOTAL_DURATION_SECONDS) {
            elapsedSeconds = TOTAL_DURATION_SECONDS
            phase = DefensePhase.VICTORY
            onSoundCue(SoundCue.VICTORY)
            // Celebratory extraction flare burst across the plaza!
            for (i in 0 until 24) {
                spawnParticle(
                    x = (Random.nextFloat() - 0.5f) * 14f,
                    y = 0.6f + Random.nextFloat() * 3.5f,
                    z = 4f + Random.nextFloat() * 14f,
                    vx = (Random.nextFloat() - 0.5f) * 4f,
                    vy = 2f + Random.nextFloat() * 4f,
                    vz = (Random.nextFloat() - 0.5f) * 4f,
                    size = 0.18f + Random.nextFloat() * 0.16f,
                    color = if (i % 2 == 0) Color(0xFF22D3EE) else Color(0xFFFBBF24),
                    life = 1.4f,
                    isSmoke = false
                )
            }
            return
        }

        // 1. Auto-Aim sweeps intelligently across the closest swarming threats
        if (isAutoAim) {
            updateAiAutoAim(dt)
        }

        // Smooth turret & character yaw pivot tracking
        val prevYaw = currentAimYaw
        val turnResponse = if (isAutoAim) 7.5f else 13.5f
        currentAimYaw += (targetAimYaw - currentAimYaw) * (1f - kotlin.math.exp(-turnResponse * dt))
        currentAimPitch += (targetAimPitch - currentAimPitch) * (1f - kotlin.math.exp(-turnResponse * dt))
        aimAngularVel = (currentAimYaw - prevYaw) / dt.coerceAtLeast(0.001f)

        // Hero footwork shuffle phase reacts dynamically to turret sweep speed!
        heroStepPhase += abs(aimAngularVel) * dt * 3.8f + dt * 1.1f
        if (abs(aimAngularVel) > 0.85f && Random.nextFloat() < 0.35f) {
            val footX = -sin(currentAimYaw) * 0.78f + (Random.nextFloat() - 0.5f) * 0.35f
            val footZ = -cos(currentAimYaw) * 0.78f + (Random.nextFloat() - 0.5f) * 0.35f
            spawnParticle(
                x = footX,
                y = 0.08f,
                z = footZ,
                vx = (Random.nextFloat() - 0.5f) * 0.8f,
                vy = 0.45f + Random.nextFloat() * 0.45f,
                vz = (Random.nextFloat() - 0.5f) * 0.8f,
                size = 0.16f + Random.nextFloat() * 0.10f,
                color = Color(0xFFD6D3D1).copy(alpha = 0.52f),
                life = 0.38f,
                isSmoke = true
            )
        }

        // Spring-damper physics for female ponytail whip (reacts to rapid aim swings & muzzle blast!)
        val targetLag = (-aimAngularVel * 0.42f).coerceIn(-1.25f, 1.25f)
        val springForce = (targetLag - ponytailLagX) * 58f - ponytailLagVel * 7.5f
        ponytailLagVel += springForce * dt
        ponytailLagX = (ponytailLagX + ponytailLagVel * dt).coerceIn(-1.4f, 1.4f)

        // Project aim ray out into plaza
        val reachDist = 11.5f + currentAimPitch * 22f
        aimWorldX = sin(currentAimYaw) * reachDist
        aimWorldZ = cos(currentAimYaw) * reachDist

        // 2. Relentless Non-Stop Horde Spawning ("zombies everywhere without a dull moment")
        val targetActiveCap = when {
            elapsedSeconds < 15f -> 30
            elapsedSeconds < 35f -> 42
            elapsedSeconds < 50f -> 52
            else -> 60
        }
        val spawnRate = when {
            elapsedSeconds < 15f -> 0.44f
            elapsedSeconds < 35f -> 0.28f
            elapsedSeconds < 50f -> 0.20f
            else -> 0.15f
        }
        spawnCooldown -= dt
        val aliveCount = zombies.count { !it.isDead }
        if (spawnCooldown <= 0f && aliveCount < targetActiveCap) {
            val burst = if (elapsedSeconds > 35f) 2 else 1
            repeat(burst) { spawnZombie(initialSpread = false) }
            spawnCooldown = spawnRate * (0.75f + Random.nextFloat() * 0.5f)
        }

        // 3. Continuous Heavy Machine Gun Automatic Fire!
        fireCooldown -= dt
        soundThrottleTimer -= clampedDt
        if (fireCooldown <= 0f) {
            fireHeavyMachineGunRound()
            val fireRate = when {
                elapsedSeconds > 48f -> 0.062f // frantic overdrive climax
                elapsedSeconds > 25f -> 0.068f
                else -> 0.075f
            }
            fireCooldown = fireRate
        }

        // Emit curling barrel heat smoke when hot
        smokeEmitTimer -= dt
        if (barrelHeat > 0.35f && smokeEmitTimer <= 0f) {
            val muzzleX = sin(currentAimYaw) * GUN_BARREL_LENGTH
            val muzzleZ = cos(currentAimYaw) * GUN_BARREL_LENGTH
            spawnParticle(
                x = muzzleX * (0.65f + Random.nextFloat() * 0.35f),
                y = GUN_PIVOT_Y + 0.08f,
                z = muzzleZ * (0.65f + Random.nextFloat() * 0.35f),
                vx = (Random.nextFloat() - 0.5f) * 0.5f,
                vy = 1.4f + Random.nextFloat() * 0.8f,
                vz = (Random.nextFloat() - 0.5f) * 0.5f,
                size = 0.22f + barrelHeat * 0.24f,
                color = Color(0xFFCBD5E1).copy(alpha = 0.42f),
                life = 0.68f,
                isSmoke = true
            )
            smokeEmitTimer = 0.09f - barrelHeat * 0.04f
        }

        // 4. Decay FX timers
        recoilKick = (recoilKick - dt * 11f).coerceAtLeast(0f)
        muzzleFlashTimer = (muzzleFlashTimer - dt).coerceAtLeast(0f)
        blastImpulse = (blastImpulse - dt * 6f).coerceAtLeast(0f)
        barrelHeat = (barrelHeat - dt * 0.14f).coerceIn(0f, 1f)
        screenShake = (screenShake - clampedDt * 2.8f).coerceAtLeast(0f)
        barricadeShake = (barricadeShake - clampedDt * 4.5f).coerceAtLeast(0f)
        hitStopFlash = (hitStopFlash - clampedDt * 3.5f).coerceAtLeast(0f)
        if (streakDecayTimer > 0f) {
            streakDecayTimer -= dt
            if (streakDecayTimer <= 0f) streak = 0
        }

        // 5. Update Zombies (rush barricade from every street angle, pound sandbags!)
        updateZombies(dt)

        // 6. Update Tracers, Shells, Particles & Floating Callouts
        updateParticlesAndShells(dt)

        // 7. Update Dynamic Multi-Angle AI Camera Director
        updateCamera(clampedDt)
    }

    private fun updateAiAutoAim(dt: Float) {
        var bestTarget: DefenseZombie? = null
        var bestScore = Float.NEGATIVE_INFINITY
        for (z in zombies) {
            if (z.isDead) continue
            val dist = hypot(z.x, z.z).coerceAtLeast(0.5f)
            val yawToZ = atan2(z.x, z.z)
            if (abs(yawToZ) > MAX_AIM_YAW_RAD + 0.1f) continue
            // Prioritize closest threats with slight preference for current sweep cone so fire looks natural & decisive
            val yawDiff = abs(yawToZ - currentAimYaw)
            val urgency = 18f / dist
            val sweepBonus = (1.5f - yawDiff) * 2.4f
            val score = urgency + sweepBonus + if (z.kind == DefenseZombieKind.RUNNER) 1.1f else 0f
            if (score > bestScore) {
                bestScore = score
                bestTarget = z
            }
        }
        bestTarget?.let { t ->
            val leadX = t.x * 0.96f
            val leadZ = t.z * 0.96f
            val yaw = atan2(leadX, leadZ.coerceAtLeast(0.8f)).coerceIn(-MAX_AIM_YAW_RAD, MAX_AIM_YAW_RAD)
            targetAimYaw = yaw + sin(simTime * 11f) * 0.03f
            targetAimPitch = (-0.06f + (1f - (hypot(t.x, t.z) / 22f).coerceIn(0f, 1f)) * -0.05f)
        }
    }

    private fun fireHeavyMachineGunRound() {
        shotsFired++
        beltPhase += 0.45f
        recoilKick = 1.0f
        muzzleFlashTimer = 0.048f
        muzzleFlashSeed = shotsFired
        blastImpulse = 1f
        barrelHeat = (barrelHeat + 0.024f).coerceAtMost(1f)
        screenShake = max(screenShake, 0.28f + barrelHeat * 0.12f)

        if (soundThrottleTimer <= 0f) {
            onSoundCue(SoundCue.MG_BURST)
            soundThrottleTimer = 0.072f
        }

        // Slight heavy MG dispersion spread
        val spreadYaw = currentAimYaw + (Random.nextFloat() - 0.5f) * 0.075f
        val dirX = sin(spreadYaw)
        val dirZ = cos(spreadYaw)
        val muzzleX = sin(currentAimYaw) * GUN_BARREL_LENGTH
        val muzzleY = GUN_PIVOT_Y + currentAimPitch * GUN_BARREL_LENGTH * 0.35f
        val muzzleZ = cos(currentAimYaw) * GUN_BARREL_LENGTH

        // Ray-cast against closest zombie in the firing corridor
        var hitZombie: DefenseZombie? = null
        var hitDist = 26f
        for (z in zombies) {
            if (z.isDead) continue
            val proj = z.x * dirX + z.z * dirZ
            if (proj <= 0.6f || proj >= hitDist) continue
            val perp = abs(z.x * dirZ - z.z * dirX)
            val hitRadius = 0.68f * z.kind.scale
            if (perp <= hitRadius) {
                hitDist = proj
                hitZombie = z
            }
        }

        val endX = dirX * hitDist
        val endZ = dirZ * hitDist
        val endY = if (hitZombie != null) {
            (0.95f + Random.nextFloat() * 0.55f) * hitZombie.kind.scale
        } else {
            0.08f
        }

        tracers.add(
            DefenseTracer(
                startX = muzzleX,
                startY = muzzleY,
                startZ = muzzleZ,
                endX = endX,
                endY = endY,
                endZ = endZ,
                life = 0.085f
            )
        )

        // Eject glowing brass shell casing perpendicular to the gun right side!
        val rightX = cos(currentAimYaw)
        val rightZ = -sin(currentAimYaw)
        val ejSpeed = 2.6f + Random.nextFloat() * 1.4f
        shells.add(
            DefenseShellCasing(
                x = sin(currentAimYaw) * 0.45f + rightX * 0.16f,
                y = GUN_PIVOT_Y + 0.06f,
                z = cos(currentAimYaw) * 0.45f + rightZ * 0.16f,
                vx = rightX * ejSpeed + (Random.nextFloat() - 0.5f) * 0.6f,
                vy = 2.4f + Random.nextFloat() * 1.2f,
                vz = rightZ * ejSpeed + (Random.nextFloat() - 0.5f) * 0.6f,
                spin = Random.nextFloat() * 6.28f,
                spinVel = 18f + Random.nextFloat() * 12f,
                life = 1.6f
            )
        )
        if (shells.size > 48) shells.removeAt(0)

        // Muzzle blast smoke puff
        if (shotsFired % 2 == 0) {
            spawnParticle(
                x = muzzleX + dirX * 0.25f,
                y = muzzleY,
                z = muzzleZ + dirZ * 0.25f,
                vx = dirX * 2.2f + (Random.nextFloat() - 0.5f) * 0.8f,
                vy = 0.45f + Random.nextFloat() * 0.4f,
                vz = dirZ * 2.2f + (Random.nextFloat() - 0.5f) * 0.8f,
                size = 0.24f,
                color = Color(0xFFE2E8F0).copy(alpha = 0.38f),
                life = 0.32f,
                isSmoke = true
            )
        }

        if (hitZombie != null) {
            // Heavy MG impact: knockback, flash, mist & spark burst!
            hitZombie.hp -= 1
            hitZombie.hitFlash = 0.13f
            hitZombie.x += dirX * 0.26f
            hitZombie.z += dirZ * 0.26f
            for (p in 0 until 4) {
                spawnParticle(
                    x = endX,
                    y = endY,
                    z = endZ,
                    vx = dirX * (2.5f + Random.nextFloat() * 3f) + (Random.nextFloat() - 0.5f) * 2.2f,
                    vy = 1.2f + Random.nextFloat() * 2.0f,
                    vz = dirZ * (2.5f + Random.nextFloat() * 3f) + (Random.nextFloat() - 0.5f) * 2.2f,
                    size = 0.11f + Random.nextFloat() * 0.08f,
                    color = if (p == 0) Color(0xFFFBBF24) else Color(0xFF7F1D1D),
                    life = 0.34f,
                    isSmoke = false
                )
            }
            if (hitZombie.hp <= 0) {
                hitZombie.isDead = true
                hitZombie.fallDirX = dirX
                hitZombie.fallDirZ = dirZ
                kills++
                streak++
                if (streak > bestStreak) bestStreak = streak
                streakDecayTimer = 2.6f
                hitStopFlash = 0.22f
                // Extra dust cloud & dramatic callouts on multi-kill streaks
                for (p in 0 until 6) {
                    spawnParticle(
                        x = hitZombie.x,
                        y = 0.55f + Random.nextFloat() * 0.6f,
                        z = hitZombie.z,
                        vx = dirX * (1.8f + Random.nextFloat() * 2.5f) + (Random.nextFloat() - 0.5f) * 2.0f,
                        vy = 0.8f + Random.nextFloat() * 1.8f,
                        vz = dirZ * (1.8f + Random.nextFloat() * 2.5f) + (Random.nextFloat() - 0.5f) * 2.0f,
                        size = 0.20f + Random.nextFloat() * 0.16f,
                        color = if (p < 3) Color(0xFF991B1B) else Color(0xFFD6D3D1).copy(alpha = 0.55f),
                        life = 0.55f,
                        isSmoke = p >= 3
                    )
                }
                if (streak == 5 || streak == 10 || streak == 20 || streak == 35 || streak % 25 == 0) {
                    val label = when {
                        streak >= 35 -> "UNSTOPPABLE ×$streak!"
                        streak >= 20 -> "RAMPAGE ×$streak!"
                        streak >= 10 -> "OVERKILL ×$streak!"
                        else -> "STREAK ×$streak"
                    }
                    callouts.add(
                        DefenseCallout(
                            text = label,
                            x = hitZombie.x,
                            y = 2.1f,
                            z = hitZombie.z,
                            color = if (streak >= 10) Color(0xFFFBBF24) else Color(0xFF22D3EE),
                            life = 0.85f
                        )
                    )
                    if (streak >= 10) {
                        slowMoTimer = 0.18f
                        screenShake = 0.65f
                    }
                }
            }
        } else {
            // Concrete impact spark/dust puff on the street!
            spawnParticle(
                x = endX,
                y = 0.12f,
                z = endZ,
                vx = (Random.nextFloat() - 0.5f) * 1.6f,
                vy = 1.1f + Random.nextFloat() * 1.4f,
                vz = (Random.nextFloat() - 0.5f) * 1.6f,
                size = 0.16f,
                color = Color(0xFFD6D3D1).copy(alpha = 0.65f),
                life = 0.30f,
                isSmoke = true
            )
        }
    }

    private fun updateZombies(dt: Float) {
        val iterator = zombies.iterator()
        while (iterator.hasNext()) {
            val z = iterator.next()
            if (z.hitFlash > 0f) z.hitFlash = (z.hitFlash - dt).coerceAtLeast(0f)

            if (z.isDead) {
                z.fallProgress = (z.fallProgress + dt * 3.4f).coerceAtMost(1.8f)
                if (z.fallProgress < 0.45f) {
                    z.x += z.fallDirX * dt * 2.4f
                    z.z += z.fallDirZ * dt * 2.4f
                }
                if (z.fallProgress >= 1.8f) iterator.remove()
                continue
            }

            val dist = hypot(z.x, z.z).coerceAtLeast(0.01f)
            if (dist > BARRICADE_RADIUS + 0.15f) {
                val nx = -z.x / dist
                val nz = -z.z / dist
                z.x += nx * z.speed * dt
                z.z += nz * z.speed * dt
                z.walkPhase += z.speed * dt * 3.2f
            } else {
                // Slamming the sandbag barricade!
                z.walkPhase += dt * 7.5f
                z.lungeCooldown -= dt
                if (z.lungeCooldown <= 0f) {
                    val dmg = if (z.kind == DefenseZombieKind.BRUTE) 2.2f else 1.1f
                    barricadeHp = (barricadeHp - dmg).coerceAtLeast(0f)
                    barricadeShake = 1f
                    screenShake = max(screenShake, 0.42f)
                    onSoundCue(SoundCue.BARRICADE_HIT)
                    // Sandbag dust burst
                    for (p in 0 until 3) {
                        spawnParticle(
                            x = z.x * 0.78f,
                            y = 0.85f,
                            z = z.z * 0.78f,
                            vx = (Random.nextFloat() - 0.5f) * 1.4f,
                            vy = 1.2f + Random.nextFloat() * 1.1f,
                            vz = (Random.nextFloat() - 0.5f) * 1.4f,
                            size = 0.22f,
                            color = Color(0xFFD6C7A1).copy(alpha = 0.65f),
                            life = 0.45f,
                            isSmoke = true
                        )
                    }
                    z.lungeCooldown = 1.15f + Random.nextFloat() * 0.4f
                    if (barricadeHp <= 0f) {
                        phase = DefensePhase.DEFEAT
                        onSoundCue(SoundCue.DEFEAT)
                    }
                }
            }
        }
    }

    private fun updateParticlesAndShells(dt: Float) {
        val tIt = tracers.iterator()
        while (tIt.hasNext()) {
            val t = tIt.next()
            t.life -= dt
            if (t.life <= 0f) tIt.remove()
        }

        val sIt = shells.iterator()
        while (sIt.hasNext()) {
            val s = sIt.next()
            s.life -= dt
            s.vy -= 9.8f * dt
            s.x += s.vx * dt
            s.y += s.vy * dt
            s.z += s.vz * dt
            s.spin += s.spinVel * dt
            if (s.y <= 0.04f) {
                s.y = 0.04f
                s.vy = abs(s.vy) * 0.42f
                s.vx *= 0.62f
                s.vz *= 0.62f
                s.spinVel *= 0.6f
                s.bounced = true
            }
            if (s.life <= 0f) sIt.remove()
        }

        val pIt = particles.iterator()
        while (pIt.hasNext()) {
            val p = pIt.next()
            p.life -= dt
            if (p.isSmoke) {
                p.vy += 0.6f * dt
                p.size += dt * 0.35f
            } else {
                p.vy -= 6.8f * dt
            }
            p.x += p.vx * dt
            p.y = max(0.05f, p.y + p.vy * dt)
            p.z += p.vz * dt
            if (p.life <= 0f) pIt.remove()
        }

        val cIt = callouts.iterator()
        while (cIt.hasNext()) {
            val c = cIt.next()
            c.life -= dt
            c.y += dt * 1.15f
            if (c.life <= 0f) cIt.remove()
        }
    }

    private fun spawnZombie(initialSpread: Boolean) {
        val roll = Random.nextFloat()
        val kind = when {
            elapsedSeconds > 25f && roll > 0.84f -> DefenseZombieKind.BRUTE
            roll > 0.56f -> DefenseZombieKind.RUNNER
            else -> DefenseZombieKind.SHAMBLER
        }
        // Spawn across full wide semicircular street & plaza (-74° .. +74°)
        val angle = (Random.nextFloat() - 0.5f) * 2f * 1.28f
        val dist = if (initialSpread) {
            5.5f + Random.nextFloat() * 14.5f
        } else {
            16.5f + Random.nextFloat() * 6.5f
        }
        val speedBoost = 1f + (elapsedSeconds / TOTAL_DURATION_SECONDS) * 0.38f
        zombies.add(
            DefenseZombie(
                id = nextId++,
                kind = kind,
                x = sin(angle) * dist,
                z = cos(angle) * dist,
                hp = kind.maxHp,
                maxHp = kind.maxHp,
                speed = kind.baseSpeed * speedBoost * (0.85f + Random.nextFloat() * 0.32f),
                walkPhase = Random.nextFloat() * 6.28f,
                shirtColor = shirtPalette.random(),
                pantsColor = pantsPalette.random(),
                skinColor = skinPalette.random(),
                hairColor = hairPalette.random(),
                bloodSeed = Random.nextInt(1000)
            )
        )
    }

    private fun spawnParticle(
        x: Float, y: Float, z: Float,
        vx: Float, vy: Float, vz: Float,
        size: Float, color: Color, life: Float, isSmoke: Boolean
    ) {
        if (particles.size > 120) particles.removeAt(0)
        particles.add(
            DefenseParticle(
                x = x, y = y, z = z,
                vx = vx, vy = vy, vz = vz,
                size = size, color = color, life = life, maxLife = life,
                isSmoke = isSmoke
            )
        )
    }

    private fun updateCamera(dt: Float) {
        if (selectedAngle == DefenseCameraAngle.AUTO) {
            autoCutTimer += dt
            val cutInterval = if (elapsedSeconds > 45f) 4.2f else 5.8f
            if (autoCutTimer >= cutInterval) {
                autoCutTimer = 0f
                autoCycleIdx = (autoCycleIdx + 1) % cinemaOrder.size
                activeResolvedAngle = cinemaOrder[autoCycleIdx]
            }
        }
        val goal = targetRigFor(activeResolvedAngle, currentAimYaw, simTime, recoilKick)
        val lerpRate = (1f - kotlin.math.exp(-4.2f * dt))
        val shakeX = (sin(simTime * 57f) * 0.10f + cos(simTime * 89f) * 0.05f) * screenShake
        val shakeY = (cos(simTime * 63f) * 0.09f) * screenShake
        cameraRig = CameraRig(
            posX = cameraRig.posX + (goal.posX - cameraRig.posX) * lerpRate + shakeX,
            posY = cameraRig.posY + (goal.posY - cameraRig.posY) * lerpRate + shakeY,
            posZ = cameraRig.posZ + (goal.posZ - cameraRig.posZ) * lerpRate,
            lookX = cameraRig.lookX + (goal.lookX - cameraRig.lookX) * lerpRate,
            lookY = cameraRig.lookY + (goal.lookY - cameraRig.lookY) * lerpRate,
            lookZ = cameraRig.lookZ + (goal.lookZ - cameraRig.lookZ) * lerpRate,
            fovScale = cameraRig.fovScale + (goal.fovScale - cameraRig.fovScale) * lerpRate,
            rollRad = cameraRig.rollRad + (goal.rollRad - cameraRig.rollRad) * lerpRate
        )
    }

    private fun targetRigFor(
        angle: DefenseCameraAngle,
        aimYaw: Float,
        t: Float,
        recoil: Float
    ): CameraRig {
        val drift = sin(t * 0.65f)
        return when (angle) {
            DefenseCameraAngle.OVER_SHOULDER, DefenseCameraAngle.AUTO -> CameraRig(
                posX = -sin(aimYaw) * 1.9f + 0.95f * cos(aimYaw) + drift * 0.35f,
                posY = 2.65f + sin(t * 0.9f) * 0.12f,
                posZ = -cos(aimYaw) * 3.1f - 1.35f,
                lookX = sin(aimYaw) * 7.5f,
                lookY = 1.15f,
                lookZ = cos(aimYaw) * 7.5f + 2.0f,
                fovScale = 1.05f
            )
            DefenseCameraAngle.HERO_LOW -> CameraRig(
                posX = sin(aimYaw) * 2.8f + drift * 2.6f,
                posY = 1.05f + cos(t * 0.7f) * 0.15f,
                posZ = 6.2f + cos(t * 0.5f) * 0.6f,
                lookX = 0f,
                lookY = 1.85f,
                lookZ = -2.2f,
                fovScale = 1.08f,
                rollRad = drift * 0.03f
            )
            DefenseCameraAngle.DRONE_TOP -> CameraRig(
                posX = drift * 3.8f,
                posY = 14.5f + sin(t * 0.5f) * 0.8f,
                posZ = 7.4f + cos(t * 0.45f) * 1.1f,
                lookX = sin(aimYaw) * 2.2f,
                lookY = 0.4f,
                lookZ = 5.2f,
                fovScale = 0.98f
            )
            DefenseCameraAngle.SIDE_SWEEP -> {
                val sideSign = if (aimYaw >= -0.05f) 1f else -1f
                CameraRig(
                    posX = sideSign * (7.2f + drift * 1.0f),
                    posY = 2.35f + sin(t * 0.8f) * 0.25f,
                    posZ = 2.2f + cos(t * 0.6f) * 1.6f,
                    lookX = sin(aimYaw) * 2.6f,
                    lookY = 1.15f,
                    lookZ = 2.4f + cos(aimYaw) * 1.6f,
                    fovScale = 1.06f
                )
            }
            DefenseCameraAngle.CLOSE_UP -> CameraRig(
                posX = -sin(aimYaw) * 1.5f + 0.55f * cos(aimYaw),
                posY = 1.68f - recoil * 0.04f,
                posZ = -cos(aimYaw) * 1.5f - 0.55f * sin(aimYaw),
                lookX = sin(aimYaw) * 4.5f,
                lookY = 1.24f,
                lookZ = cos(aimYaw) * 4.5f,
                fovScale = 1.32f + recoil * 0.05f,
                rollRad = sin(t * 2.5f) * 0.015f
            )
        }
    }
}
