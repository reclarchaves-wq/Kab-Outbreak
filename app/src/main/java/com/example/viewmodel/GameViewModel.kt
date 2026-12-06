package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.CartoonSoundEffects
import com.example.audio.ScaryVoiceNarrator
import com.example.audio.SoundCue
import com.example.data.GamePreferencesRepository
import com.example.model.ChapterId
import com.example.model.CharacterChoice
import com.example.model.DisplayLayoutMode
import com.example.model.FloatingCallout
import com.example.model.GameScreen
import com.example.model.GameUiState
import com.example.model.HazardPuddleEntity
import com.example.model.PickupEntity
import com.example.model.ProjectileEntity
import com.example.model.StoryBeatBanner
import com.example.model.WeaponType
import com.example.model.ZombieEntity
import com.example.model.ZombieType
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.random.Random

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val prefsRepo = GamePreferencesRepository(application.applicationContext)
    private val sfx = CartoonSoundEffects()
    private val narrator = ScaryVoiceNarrator(application.applicationContext)

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()
    val isNarrating: StateFlow<Boolean> = narrator.isSpeaking

    private var gameLoopJob: Job? = null
    private var nextEntityId = 1L
    private var lastWeaponSpawnWave = 0
    private var lastZombieSpawnWave = 0
    private var lastHazardSpawnTick = 0
    private var showedMidLandmarkBeat = false
    private var showedOsiasCornerBeat = false
    private var showedRightTurnBeat = false
    private var showedLabBeat = false
    private var dodgeCooldown = 0f
    private var lastSteerDir = 0f
    private var steerDirTimer = 0f

    init {
        viewModelScope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                sfx.enabled = prefs.soundEnabled
                narrator.enabled = prefs.soundEnabled
                _uiState.update { state ->
                    state.copy(
                        soundEnabled = prefs.soundEnabled,
                        layoutMode = prefs.layoutMode,
                        bestRemainingSeconds = prefs.bestRemainingSeconds,
                        chaptersClearedCount = prefs.chaptersClearedCount,
                        bestChapter2RemainingSeconds = prefs.bestChapter2RemainingSeconds,
                        chapter2ClearedCount = prefs.chapter2ClearedCount,
                        selectedCharacter = if (state.currentScreen == GameScreen.TITLE) {
                            prefs.lastCharacter
                        } else {
                            state.selectedCharacter
                        }
                    )
                }
            }
        }
    }

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        sfx.enabled = next
        narrator.enabled = next
        if (!next) narrator.stop()
        if (next) {
            sfx.play(SoundCue.CLICK)
            if (_uiState.value.currentScreen == GameScreen.PROLOGUE) {
                speakCurrentProloguePanel()
            }
        }
        viewModelScope.launch {
            prefsRepo.setSoundEnabled(next)
        }
    }

    fun setLayoutMode(mode: DisplayLayoutMode) {
        sfx.play(SoundCue.CLICK)
        _uiState.update { it.copy(layoutMode = mode) }
        viewModelScope.launch {
            prefsRepo.setLayoutMode(mode)
        }
    }

    fun cycleLayoutMode() {
        val entries = DisplayLayoutMode.entries
        val next = entries[(_uiState.value.layoutMode.ordinal + 1) % entries.size]
        setLayoutMode(next)
    }

    fun startChapter(chapter: ChapterId) {
        sfx.play(SoundCue.CLICK)
        _uiState.update {
            it.copy(
                selectedChapter = chapter,
                currentScreen = GameScreen.PROLOGUE,
                prologueIndex = 0
            )
        }
        speakCurrentProloguePanel()
    }

    fun continueToChapter2() {
        startChapter(ChapterId.CHAPTER_2)
    }

    fun replayPrologueNarration() {
        speakCurrentProloguePanel()
    }

    private fun speakCurrentProloguePanel() {
        val state = _uiState.value
        val panels = if (state.selectedChapter == ChapterId.CHAPTER_1) {
            com.example.model.Chapter1Script.prologuePanels
        } else {
            com.example.model.Chapter1Script.chapter2Panels
        }
        val panel = panels.getOrNull(state.prologueIndex) ?: return
        narrator.speak(panel.narration, scaryTone = panel.speaker == "NARRATOR")
    }

    fun nextProloguePanel() {
        sfx.play(SoundCue.CLICK)
        val state = _uiState.value
        val panels = if (state.selectedChapter == ChapterId.CHAPTER_1) {
            com.example.model.Chapter1Script.prologuePanels
        } else {
            com.example.model.Chapter1Script.chapter2Panels
        }
        if (state.prologueIndex < panels.lastIndex) {
            _uiState.update { it.copy(prologueIndex = state.prologueIndex + 1) }
            speakCurrentProloguePanel()
        } else {
            narrator.stop()
            _uiState.update { it.copy(currentScreen = GameScreen.CHARACTER_SELECT) }
        }
    }

    fun previousProloguePanel() {
        sfx.play(SoundCue.CLICK)
        val current = _uiState.value.prologueIndex
        if (current > 0) {
            _uiState.update { it.copy(prologueIndex = current - 1) }
            speakCurrentProloguePanel()
        } else {
            narrator.stop()
            _uiState.update { it.copy(currentScreen = GameScreen.TITLE) }
        }
    }

    fun skipPrologue() {
        sfx.play(SoundCue.CLICK)
        narrator.stop()
        _uiState.update { it.copy(currentScreen = GameScreen.CHARACTER_SELECT) }
    }

    fun selectCharacter(choice: CharacterChoice) {
        sfx.play(SoundCue.CLICK)
        _uiState.update { it.copy(selectedCharacter = choice) }
        viewModelScope.launch {
            prefsRepo.setLastCharacter(choice)
        }
    }

    fun backFromCharacterSelect() {
        sfx.play(SoundCue.CLICK)
        _uiState.update { it.copy(currentScreen = GameScreen.PROLOGUE) }
    }

    fun startChapterRun() {
        sfx.play(SoundCue.PICKUP)
        stopGameLoop()
        val char = _uiState.value.selectedCharacter
        val chapter = _uiState.value.selectedChapter
        lastWeaponSpawnWave = 0
        lastZombieSpawnWave = 0
        lastHazardSpawnTick = 0
        showedMidLandmarkBeat = false
        showedOsiasCornerBeat = false
        showedRightTurnBeat = false
        showedLabBeat = false
        dodgeCooldown = 0f
        lastSteerDir = 0f
        steerDirTimer = 0f

        val startWeapon = if (chapter == ChapterId.CHAPTER_1) {
            WeaponType.IRON_BAR
        } else {
            WeaponType.MERALS_CROSSBOW
        }

        val startBanner = if (chapter == ChapterId.CHAPTER_1) {
            StoryBeatBanner(
                speaker = "NARRATOR",
                line = "Run the lower L road with the Basketball Court on your left! Reach Osias High School at the 2-minute corner!",
                subNote = "08:00 Timer • Lower L (2 mins)"
            )
        } else {
            StoryBeatBanner(
                speaker = "NARRATOR",
                line = "Armed with Meral's Crossbow, push through Poblacion! Heavy Bazookas and an Armored Tank await on the canal bridge!",
                subNote = "06:00 Timer Started"
            )
        }

        _uiState.update {
            it.copy(
                currentScreen = GameScreen.PLAYING,
                isPaused = false,
                remainingSeconds = chapter.totalRunSeconds,
                elapsedSeconds = 0f,
                distanceMeters = 0f,
                playerLane = 1,
                playerXNorm = 0f,
                hearts = char.maxHearts,
                maxHearts = char.maxHearts,
                stamina = 1f,
                isSprinting = false,
                dodgeTimer = 0f,
                dodgeDir = 0f,
                invulnTimer = 0f,
                strikeAnimTimer = 0f,
                strikeCombo = 0,
                equippedWeapon = startWeapon,
                weaponUsesLeft = startWeapon.uses,
                zombies = emptyList(),
                pickups = emptyList(),
                hazards = emptyList(),
                projectiles = emptyList(),
                callouts = emptyList(),
                activeBanner = startBanner,
                bannerTimer = 5.5f,
                zombiesDefeated = 0,
                weaponsCollected = 1,
                hazardsDodged = 0,
                nextWaveNumber = 1,
                secondsToNextWave = chapter.spawnIntervalSeconds,
                valveSealTaps = 0,
                isValveEncounterActive = false,
                defeatReason = ""
            )
        }
        startGameLoop()
    }

    fun pauseGame() {
        if (_uiState.value.currentScreen == GameScreen.PLAYING) {
            sfx.play(SoundCue.CLICK)
            _uiState.update { it.copy(isPaused = true, isSprinting = false) }
        }
    }

    fun resumeGame() {
        sfx.play(SoundCue.CLICK)
        _uiState.update { it.copy(isPaused = false) }
    }

    fun returnToTitle() {
        sfx.play(SoundCue.CLICK)
        narrator.stop()
        stopGameLoop()
        _uiState.update { it.copy(currentScreen = GameScreen.TITLE, isPaused = false) }
    }

    fun proceedToChapterCleared() {
        sfx.play(SoundCue.VICTORY)
        _uiState.update { it.copy(currentScreen = GameScreen.CHAPTER_CLEARED) }
    }

    fun moveLaneLeft() {
        val state = _uiState.value
        if (state.currentScreen != GameScreen.PLAYING || state.isPaused) return
        if (state.playerLane > 0) {
            setLane(state.playerLane - 1)
        }
    }

    fun moveLaneRight() {
        val state = _uiState.value
        if (state.currentScreen != GameScreen.PLAYING || state.isPaused) return
        if (state.playerLane < 2) {
            setLane(state.playerLane + 1)
        }
    }

    fun setLane(lane: Int) {
        val state = _uiState.value
        if (state.currentScreen != GameScreen.PLAYING || state.isPaused) return
        val clamped = lane.coerceIn(0, 2)
        if (clamped != state.playerLane) {
            lastSteerDir = if (clamped < state.playerLane) -1f else 1f
            steerDirTimer = 0.65f
            _uiState.update { it.copy(playerLane = clamped) }
        }
    }

    /**
     * Smooth touch-screen drag steering directly across the road (-0.72f..+0.72f)
     */
    fun movePlayerHorizontal(deltaNorm: Float) {
        val state = _uiState.value
        if (state.currentScreen != GameScreen.PLAYING || state.isPaused) return
        if (abs(deltaNorm) > 0.004f) {
            lastSteerDir = if (deltaNorm < 0f) -1f else 1f
            steerDirTimer = 0.65f
        }
        val nextX = (state.playerXNorm + deltaNorm).coerceIn(-0.75f, 0.75f)
        val nearestLane = when {
            nextX < -0.26f -> 0
            nextX > 0.26f -> 2
            else -> 1
        }
        _uiState.update {
            it.copy(
                playerXNorm = nextX,
                playerLane = nearestLane
            )
        }
    }

    fun setSprinting(sprinting: Boolean) {
        val state = _uiState.value
        if (state.currentScreen != GameScreen.PLAYING || state.isPaused) return
        _uiState.update { it.copy(isSprinting = sprinting && it.stamina > 0.08f) }
    }

    fun triggerDodge() {
        val state = _uiState.value
        if (state.currentScreen != GameScreen.PLAYING || state.isPaused) return
        if (dodgeCooldown > 0f || state.dodgeTimer > 0f) return

        sfx.play(SoundCue.DODGE)
        val fastPerk = state.selectedCharacter == CharacterChoice.OSIAS_MALE
        dodgeCooldown = if (fastPerk) 0.55f else 0.80f
        val dir = if (steerDirTimer > 0f && lastSteerDir != 0f) lastSteerDir else 0f
        _uiState.update {
            it.copy(
                dodgeTimer = 0.54f,
                dodgeDir = dir,
                callouts = it.callouts + FloatingCallout(
                    id = nextEntityId++,
                    text = "ROLL DODGE!",
                    xNorm = it.playerXNorm,
                    zPos = 0.84f,
                    ttl = 0.6f,
                    isPositive = true
                )
            )
        }
    }

    fun sealValveTap() {
        val state = _uiState.value
        if (state.currentScreen != GameScreen.PLAYING || state.isPaused || !state.isValveEncounterActive) return
        val nextTaps = state.valveSealTaps + 1
        sfx.play(SoundCue.HIT)
        if (nextTaps >= 5) {
            sfx.play(SoundCue.VICTORY)
            viewModelScope.launch {
                prefsRepo.recordChapterCleared(ChapterId.CHAPTER_2, state.remainingSeconds.toInt())
            }
            stopGameLoop()
            _uiState.update {
                it.copy(
                    valveSealTaps = 5,
                    distanceMeters = ChapterId.CHAPTER_2.targetDistanceMeters,
                    currentScreen = GameScreen.VICTORY_GATE,
                    isSprinting = false
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    valveSealTaps = nextTaps,
                    callouts = it.callouts + FloatingCallout(
                        id = nextEntityId++,
                        text = "SEAL $nextTaps/5!",
                        xNorm = 0f,
                        zPos = 0.40f,
                        ttl = 0.7f,
                        isPositive = true
                    )
                )
            }
        }
    }

    fun triggerStrikeOrFire() {
        val state = _uiState.value
        if (state.currentScreen != GameScreen.PLAYING || state.isPaused) return

        // Grab nearby pickup first if within reach
        val nearbyPickup = state.pickups.firstOrNull {
            it.zPos in 0.65f..0.98f && abs(it.lane - state.playerLane) <= 1
        }
        if (nearbyPickup != null) {
            collectPickup(nearbyPickup)
            return
        }

        val weapon = state.equippedWeapon
        if (weapon == null || state.weaponUsesLeft <= 0) {
            // Unarmed action shove
            sfx.play(SoundCue.SWING)
            _uiState.update { it.copy(strikeAnimTimer = 0.34f, strikeCombo = it.strikeCombo + 1) }
            val shoved = state.zombies
                .filter { it.lane == state.playerLane && it.zPos in 0.58f..0.92f }
                .maxByOrNull { it.zPos }
            if (shoved != null) {
                sfx.play(SoundCue.HIT)
                _uiState.update { curr ->
                    curr.copy(
                        zombies = curr.zombies.map { z ->
                            if (z.id == shoved.id) z.copy(knockbackVel = 0.65f, hitFlashTimer = 0.2f) else z
                        },
                        callouts = curr.callouts + FloatingCallout(
                            id = nextEntityId++,
                            text = "SHOVE!",
                            xNorm = laneToNorm(shoved.lane),
                            zPos = shoved.zPos,
                            ttl = 0.65f,
                            isPositive = true
                        )
                    )
                }
            }
            return
        }

        val remainingUses = state.weaponUsesLeft - 1
        val nextWeapon = if (remainingUses > 0) weapon else null

        if (weapon.isRanged) {
            // Spawn forward projectile down the perspective road!
            sfx.play(if (weapon.isExplosive) SoundCue.HIT else SoundCue.SWING)
            val newProjectile = ProjectileEntity(
                id = nextEntityId++,
                weapon = weapon,
                lane = state.playerLane,
                xNorm = state.playerXNorm,
                zPos = 0.80f
            )
            _uiState.update {
                it.copy(
                    strikeAnimTimer = 0.34f,
                    strikeCombo = it.strikeCombo + 1,
                    equippedWeapon = nextWeapon,
                    weaponUsesLeft = remainingUses.coerceAtLeast(0),
                    projectiles = it.projectiles + newProjectile
                )
            }
        } else {
            // Melee strike (Metal Iron Bar)
            sfx.play(SoundCue.SWING)
            val reachMin = 0.56f - (state.selectedCharacter.strikeReachMultiplier - 1f) * 0.25f
            val target = state.zombies
                .filter { it.lane == state.playerLane && it.zPos in reachMin..0.94f }
                .maxByOrNull { it.zPos }

            if (target != null) {
                val newHp = target.hp - weapon.damage
                val defeated = newHp <= 0
                sfx.play(if (defeated) SoundCue.ZOMBIE_DOWN else SoundCue.HIT)
                _uiState.update { curr ->
                    curr.copy(
                        strikeAnimTimer = 0.36f,
                        strikeCombo = curr.strikeCombo + 1,
                        equippedWeapon = nextWeapon,
                        weaponUsesLeft = remainingUses.coerceAtLeast(0),
                        zombiesDefeated = if (defeated) curr.zombiesDefeated + 1 else curr.zombiesDefeated,
                        zombies = if (defeated) {
                            curr.zombies.filterNot { it.id == target.id }
                        } else {
                            curr.zombies.map { z ->
                                if (z.id == target.id) {
                                    z.copy(hp = newHp, hitFlashTimer = 0.25f, knockbackVel = 0.55f)
                                } else z
                            }
                        },
                        callouts = curr.callouts + FloatingCallout(
                            id = nextEntityId++,
                            text = if (defeated) "CLANG!" else "SMASH!",
                            xNorm = laneToNorm(target.lane),
                            zPos = target.zPos,
                            ttl = 0.75f,
                            isPositive = true
                        )
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        strikeAnimTimer = 0.36f,
                        strikeCombo = it.strikeCombo + 1,
                        equippedWeapon = nextWeapon,
                        weaponUsesLeft = remainingUses.coerceAtLeast(0)
                    )
                }
            }
        }
    }

    private fun collectPickup(pickup: PickupEntity) {
        sfx.play(SoundCue.PICKUP)
        _uiState.update { curr ->
            if (pickup.isWaterSupply) {
                val healed = (curr.hearts + 1).coerceAtMost(curr.maxHearts)
                curr.copy(
                    hearts = healed,
                    stamina = (curr.stamina + 0.40f).coerceAtMost(1f),
                    pickups = curr.pickups.filterNot { it.id == pickup.id },
                    callouts = curr.callouts + FloatingCallout(
                        id = nextEntityId++,
                        text = if (curr.selectedChapter == ChapterId.CHAPTER_2) "ANTIDOTE +1!" else "+1 HEART!",
                        xNorm = curr.playerXNorm,
                        zPos = 0.80f,
                        ttl = 0.9f,
                        isPositive = true
                    )
                )
            } else {
                val w = pickup.weapon ?: WeaponType.IRON_BAR
                val banner = if (w.isTank) {
                    StoryBeatBanner(
                        speaker = "OSIAS",
                        line = "\"An abandoned Armored Tank?! Climb in—let's blast straight to Dr. Usahin's lab!\"",
                        subNote = "TANK EQUIPPED!"
                    )
                } else null
                curr.copy(
                    equippedWeapon = w,
                    weaponUsesLeft = w.uses,
                    weaponsCollected = curr.weaponsCollected + 1,
                    pickups = curr.pickups.filterNot { it.id == pickup.id },
                    activeBanner = banner ?: curr.activeBanner,
                    bannerTimer = if (banner != null) 4.5f else curr.bannerTimer,
                    callouts = curr.callouts + FloatingCallout(
                        id = nextEntityId++,
                        text = "GOT ${w.shortLabel}!",
                        xNorm = curr.playerXNorm,
                        zPos = 0.80f,
                        ttl = 1.0f,
                        isPositive = true
                    )
                )
            }
        }
    }

    private fun startGameLoop() {
        gameLoopJob = viewModelScope.launch {
            var lastTimeNs = System.nanoTime()
            while (isActive) {
                delay(16L)
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastTimeNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastTimeNs = nowNs

                val state = _uiState.value
                if (state.currentScreen != GameScreen.PLAYING) break
                if (!state.isPaused) {
                    stepSimulation(dt)
                }
            }
        }
    }

    private fun stopGameLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = null
    }

    private fun stepSimulation(dt: Float) {
        dodgeCooldown = (dodgeCooldown - dt).coerceAtLeast(0f)
        steerDirTimer = (steerDirTimer - dt).coerceAtLeast(0f)

        _uiState.update { curr ->
            val chapter = curr.selectedChapter
            val nextRemaining = (curr.remainingSeconds - dt).coerceAtLeast(0f)
            val nextElapsed = curr.elapsedSeconds + dt

            // Smooth horizontal glide toward selected lane center if not dragging
            val targetLaneNorm = laneToNorm(curr.playerLane)
            val nextXNorm = curr.playerXNorm + (targetLaneNorm - curr.playerXNorm) * (dt * 10f).coerceAtMost(1f)

            val activeSprint = curr.isSprinting && curr.stamina > 0.02f
            val nextStamina = if (activeSprint) {
                (curr.stamina - dt * 0.26f).coerceAtLeast(0f)
            } else {
                (curr.stamina + dt * 0.22f).coerceAtMost(1f)
            }
            val stillSprinting = activeSprint && nextStamina > 0.02f

            val tankSpeedBonus = if (curr.equippedWeapon?.isTank == true) 1.30f else 1f
            val jogSpeed = if (chapter == ChapterId.CHAPTER_1) 2.12f else 2.80f
            val sprintBase = if (chapter == ChapterId.CHAPTER_1) 4.6f else 6.0f
            val baseMetersPerSec = if (curr.isValveEncounterActive) {
                0f
            } else if (stillSprinting) {
                sprintBase * curr.selectedCharacter.sprintSpeedMultiplier * tankSpeedBonus
            } else {
                jogSpeed * tankSpeedBonus
            }
            val dodgeBoost = if (curr.dodgeTimer > 0f && !curr.isValveEncounterActive) 1.35f else 1f
            val worldDepthSpeed = if (curr.isValveEncounterActive) {
                0.18f
            } else {
                (baseMetersPerSec / 11f) * dodgeBoost
            }
            val nextDistance = (curr.distanceMeters + baseMetersPerSec * dodgeBoost * dt)
                .coerceAtMost(chapter.targetDistanceMeters)

            if (chapter == ChapterId.CHAPTER_1 && nextDistance >= chapter.targetDistanceMeters) {
                sfx.play(SoundCue.VICTORY)
                viewModelScope.launch {
                    prefsRepo.recordChapterCleared(ChapterId.CHAPTER_1, nextRemaining.toInt())
                }
                stopGameLoop()
                return@update curr.copy(
                    currentScreen = GameScreen.VICTORY_GATE,
                    remainingSeconds = nextRemaining,
                    elapsedSeconds = nextElapsed,
                    distanceMeters = chapter.targetDistanceMeters,
                    isSprinting = false
                )
            }

            if (nextRemaining <= 0f) {
                sfx.play(SoundCue.DEFEAT)
                stopGameLoop()
                return@update curr.copy(
                    currentScreen = GameScreen.DEFEAT,
                    remainingSeconds = 0f,
                    elapsedSeconds = nextElapsed,
                    isSprinting = false,
                    defeatReason = if (chapter == ChapterId.CHAPTER_1) {
                        "Time ran out before reaching Kabacan National High School."
                    } else {
                        "Time ran out before sealing Dr. Usahin's leaking containment valve."
                    }
                )
            }

            var updatedBanner = curr.activeBanner
            var updatedBannerTimer = (curr.bannerTimer - dt).coerceAtLeast(0f)
            if (updatedBannerTimer <= 0f) {
                updatedBanner = null
            }

            val progress = nextDistance / chapter.targetDistanceMeters

            if (chapter == ChapterId.CHAPTER_1) {
                if (!showedOsiasCornerBeat && progress >= 0.25f) {
                    showedOsiasCornerBeat = true
                    updatedBanner = StoryBeatBanner(
                        speaker = "OSIAS",
                        line = "\"Osias High School on our left! Starting the 4-minute stretch—rice farms on the left, irrigation canal on the right!\"",
                        subNote = "25% • Lower L Edge (4-Min Stretch)"
                    )
                    updatedBannerTimer = 5.5f
                } else if (!showedRightTurnBeat && progress >= 0.75f) {
                    showedRightTurnBeat = true
                    showedMidLandmarkBeat = true
                    updatedBanner = StoryBeatBanner(
                        speaker = "OSIAS",
                        line = "\"Turn right onto Mapanao Street! Houses on both sides—2 minutes to Kabacan National High School Gate!\"",
                        subNote = "75% • Final Right Turn (2 mins)"
                    )
                    updatedBannerTimer = 5.5f
                }
            } else {
                if (!showedMidLandmarkBeat && progress >= 0.55f) {
                    showedMidLandmarkBeat = true
                    updatedBanner = StoryBeatBanner(
                        speaker = "OSIAS",
                        line = "\"That's the Poblacion Canal Bridge! Watch out for toxic spills—and grab that Tank ahead!\"",
                        subNote = "55% — Sluice Bridge"
                    )
                    updatedBannerTimer = 5.0f
                }
            }

            var valveActive = curr.isValveEncounterActive
            if (chapter == ChapterId.CHAPTER_2 && !showedLabBeat && progress >= 0.94f) {
                showedLabBeat = true
                valveActive = true
                updatedBanner = StoryBeatBanner(
                    speaker = "DR. USAHIN",
                    line = "\"Osias! Over here—tap SEAL VALVE to shut off the main formula tank before the canal overflows!\"",
                    subNote = "Final Containment Climax"
                )
                updatedBannerTimer = 6.5f
            }

            // Weapon progression spawning before each wave
            val pickupsList = curr.pickups.toMutableList()
            val interval = chapter.spawnIntervalSeconds
            val upcomingWaveIndex = ((nextElapsed + 4.0f) / interval).toInt()
            if (upcomingWaveIndex > lastWeaponSpawnWave && nextElapsed >= 3.5f) {
                lastWeaponSpawnWave = upcomingWaveIndex
                val weaponToSpawn = if (chapter == ChapterId.CHAPTER_1) {
                    // Chapter 1: Metal Iron Bar -> Pistol -> Rifle
                    when {
                        upcomingWaveIndex <= 1 -> WeaponType.IRON_BAR
                        upcomingWaveIndex in 2..3 -> WeaponType.PISTOL
                        else -> if (upcomingWaveIndex % 4 == 0) WeaponType.PISTOL else WeaponType.RIFLE
                    }
                } else {
                    // Chapter 2: Meral's Crossbow -> Bazooka -> Tank
                    when {
                        upcomingWaveIndex <= 1 -> WeaponType.MERALS_CROSSBOW
                        upcomingWaveIndex in 2..3 -> WeaponType.BAZOOKA
                        else -> if (progress >= 0.50f || upcomingWaveIndex >= 4) {
                            WeaponType.TANK
                        } else {
                            WeaponType.BAZOOKA
                        }
                    }
                }
                val lane = if (upcomingWaveIndex == 1) curr.playerLane else Random.nextInt(0, 3)
                pickupsList += PickupEntity(
                    id = nextEntityId++,
                    weapon = weaponToSpawn,
                    isWaterSupply = false,
                    lane = lane,
                    zPos = 0.04f
                )
                if (upcomingWaveIndex % 3 == 0) {
                    val altLane = (lane + 1) % 3
                    pickupsList += PickupEntity(
                        id = nextEntityId++,
                        weapon = null,
                        isWaterSupply = true,
                        lane = altLane,
                        zPos = 0.02f
                    )
                }
            }

            // Chapter 2 Toxic Puddle Hazards
            val hazardsList = curr.hazards.toMutableList()
            if (chapter == ChapterId.CHAPTER_2 && !valveActive) {
                val hazardTick = (nextElapsed / 7.0f).toInt()
                if (hazardTick > lastHazardSpawnTick && hazardTick >= 1) {
                    lastHazardSpawnTick = hazardTick
                    hazardsList += HazardPuddleEntity(
                        id = nextEntityId++,
                        lane = Random.nextInt(0, 3),
                        zPos = 0.03f
                    )
                }
            }

            // Zombie spawns every interval
            val zombiesList = curr.zombies.toMutableList()
            val currentWaveIndex = (nextElapsed / interval).toInt()
            var nextWaveNum = curr.nextWaveNumber
            if (currentWaveIndex > lastZombieSpawnWave && currentWaveIndex >= 1) {
                lastZombieSpawnWave = currentWaveIndex
                nextWaveNum = currentWaveIndex + 1

                val zType = if (chapter == ChapterId.CHAPTER_1) {
                    when (currentWaveIndex) {
                        1 -> ZombieType.CONTAMINATED_FARMER
                        2 -> ZombieType.BARANGAY_WORKER
                        3 -> ZombieType.INFECTED_FISHERMAN
                        else -> listOf(
                            ZombieType.CONTAMINATED_FARMER,
                            ZombieType.BARANGAY_WORKER,
                            ZombieType.INFECTED_FISHERMAN
                        ).random()
                    }
                } else {
                    when (currentWaveIndex) {
                        1 -> ZombieType.TRICYCLE_INFECTED
                        2 -> ZombieType.CANAL_MUTANT
                        3 -> ZombieType.HAZMAT_SCIENTIST
                        else -> listOf(
                            ZombieType.TRICYCLE_INFECTED,
                            ZombieType.CANAL_MUTANT,
                            ZombieType.HAZMAT_SCIENTIST
                        ).random()
                    }
                }

                val spawnLane = when (zType) {
                    ZombieType.INFECTED_FISHERMAN, ZombieType.CANAL_MUTANT -> 2
                    ZombieType.CONTAMINATED_FARMER, ZombieType.TRICYCLE_INFECTED -> {
                        if (currentWaveIndex == 1) curr.playerLane else Random.nextInt(0, 3)
                    }
                    else -> Random.nextInt(0, 2)
                }

                zombiesList += ZombieEntity(
                    id = nextEntityId++,
                    type = zType,
                    lane = spawnLane,
                    zPos = 0.03f,
                    hp = zType.maxHp,
                    maxHp = zType.maxHp
                )

                if ((chapter == ChapterId.CHAPTER_2 && currentWaveIndex >= 3) ||
                    (chapter == ChapterId.CHAPTER_1 && currentWaveIndex >= 5 && currentWaveIndex % 2 == 1)
                ) {
                    val secondLane = (spawnLane + 1 + Random.nextInt(2)) % 3
                    val extraType = if (chapter == ChapterId.CHAPTER_1) {
                        ZombieType.BARANGAY_WORKER
                    } else {
                        ZombieType.CANAL_MUTANT
                    }
                    zombiesList += ZombieEntity(
                        id = nextEntityId++,
                        type = extraType,
                        lane = secondLane,
                        zPos = 0.01f,
                        hp = extraType.maxHp,
                        maxHp = extraType.maxHp
                    )
                }

                if (chapter == ChapterId.CHAPTER_1) {
                    when (currentWaveIndex) {
                        1 -> {
                            updatedBanner = StoryBeatBanner(
                                speaker = "OSIAS",
                                line = "\"There's one! Swing the Metal Iron Bar or grab the Pistol ahead!\"",
                                subNote = "1st Encounter — Contaminated Farmer"
                            )
                            updatedBannerTimer = 4.8f
                        }
                        2 -> {
                            updatedBanner = StoryBeatBanner(
                                speaker = "NARRATOR",
                                line = zType.spawnFlavor,
                                subNote = "2nd Encounter — 0:24"
                            )
                            updatedBannerTimer = 4.5f
                        }
                        3 -> {
                            updatedBanner = StoryBeatBanner(
                                speaker = "NARRATOR",
                                line = zType.spawnFlavor,
                                subNote = "3rd Encounter — 0:36"
                            )
                            updatedBannerTimer = 4.5f
                        }
                    }
                } else if (currentWaveIndex in 1..3) {
                    updatedBanner = StoryBeatBanner(
                        speaker = if (currentWaveIndex == 1) "OSIAS" else "NARRATOR",
                        line = zType.spawnFlavor,
                        subNote = "Wave #$currentWaveIndex"
                    )
                    updatedBannerTimer = 4.5f
                }
            }

            // Advance Pickups toward camera (zPos: 0 -> 1.05)
            var newWeapon = curr.equippedWeapon
            var newUses = curr.weaponUsesLeft
            var newWeaponsCollected = curr.weaponsCollected
            var newHearts = curr.hearts
            var bonusStamina = nextStamina
            var newHazardsDodged = curr.hazardsDodged
            var zombiesDefeatedCount = curr.zombiesDefeated
            val calloutsList = curr.callouts.mapNotNull { c ->
                val ttl = c.ttl - dt
                if (ttl > 0f) c.copy(ttl = ttl) else null
            }.toMutableList()

            val remainingPickups = mutableListOf<PickupEntity>()
            for (p in pickupsList) {
                val movedZ = p.zPos + worldDepthSpeed * dt
                if (movedZ > 1.02f) continue
                if (p.lane == curr.playerLane && movedZ in 0.78f..0.96f) {
                    sfx.play(SoundCue.PICKUP)
                    if (p.isWaterSupply) {
                        newHearts = (newHearts + 1).coerceAtMost(curr.maxHearts)
                        bonusStamina = (bonusStamina + 0.40f).coerceAtMost(1f)
                        calloutsList += FloatingCallout(
                            id = nextEntityId++,
                            text = if (chapter == ChapterId.CHAPTER_2) "ANTIDOTE +1!" else "+1 HEART!",
                            xNorm = nextXNorm,
                            zPos = 0.80f,
                            ttl = 0.9f,
                            isPositive = true
                        )
                    } else if (p.weapon != null) {
                        newWeapon = p.weapon
                        newUses = p.weapon.uses
                        newWeaponsCollected++
                        if (p.weapon.isTank) {
                            updatedBanner = StoryBeatBanner(
                                speaker = "OSIAS",
                                line = "\"Armored Tank ready! Crush the infected and blast through to the lab!\"",
                                subNote = "TANK ACQUIRED"
                            )
                            updatedBannerTimer = 4.5f
                        }
                        calloutsList += FloatingCallout(
                            id = nextEntityId++,
                            text = "GOT ${p.weapon.shortLabel}!",
                            xNorm = nextXNorm,
                            zPos = 0.80f,
                            ttl = 0.95f,
                            isPositive = true
                        )
                    }
                } else {
                    remainingPickups += p.copy(zPos = movedZ)
                }
            }

            // Advance Projectiles forward toward horizon (zPos: 0.80 -> 0.0) & Check Zombie Hits
            val mutableZombies = zombiesList.toMutableList()
            val remainingProjectiles = mutableListOf<ProjectileEntity>()
            for (proj in curr.projectiles) {
                val nextProjZ = proj.zPos - dt * 1.45f
                if (nextProjZ < 0.02f) continue

                val directHit = mutableZombies
                    .filter { it.lane == proj.lane && abs(it.zPos - nextProjZ) < 0.09f }
                    .maxByOrNull { it.zPos }

                if (directHit != null) {
                    if (proj.weapon.isExplosive) {
                        sfx.play(SoundCue.ZOMBIE_DOWN)
                        val splashTargets = mutableZombies.filter { abs(it.zPos - directHit.zPos) < 0.18f }
                        val splashIds = splashTargets.map { it.id }.toSet()
                        val surviving = mutableListOf<ZombieEntity>()
                        for (z in mutableZombies) {
                            if (z.id in splashIds) {
                                val remHp = z.hp - proj.weapon.damage
                                if (remHp <= 0) {
                                    zombiesDefeatedCount++
                                } else {
                                    surviving += z.copy(hp = remHp, hitFlashTimer = 0.25f, knockbackVel = 0.45f)
                                }
                            } else {
                                surviving += z
                            }
                        }
                        mutableZombies.clear()
                        mutableZombies.addAll(surviving)
                        calloutsList += FloatingCallout(
                            id = nextEntityId++,
                            text = if (proj.weapon.isTank) "TANK BOOM!" else "KABOOM!",
                            xNorm = laneToNorm(directHit.lane),
                            zPos = directHit.zPos,
                            ttl = 0.95f,
                            isPositive = true
                        )
                    } else {
                        val remHp = directHit.hp - proj.weapon.damage
                        val killed = remHp <= 0
                        sfx.play(if (killed) SoundCue.ZOMBIE_DOWN else SoundCue.HIT)
                        if (killed) {
                            zombiesDefeatedCount++
                            mutableZombies.removeAll { it.id == directHit.id }
                        } else {
                            val idx = mutableZombies.indexOfFirst { it.id == directHit.id }
                            if (idx >= 0) {
                                mutableZombies[idx] = directHit.copy(
                                    hp = remHp,
                                    hitFlashTimer = 0.22f,
                                    knockbackVel = 0.30f
                                )
                            }
                        }
                        calloutsList += FloatingCallout(
                            id = nextEntityId++,
                            text = when (proj.weapon) {
                                WeaponType.MERALS_CROSSBOW -> if (killed) "BULLSEYE!" else "THWACK!"
                                WeaponType.RIFLE -> if (killed) "BURST KO!" else "RATATAT!"
                                else -> if (killed) "HEADSHOT!" else "BANG!"
                            },
                            xNorm = laneToNorm(directHit.lane),
                            zPos = directHit.zPos,
                            ttl = 0.75f,
                            isPositive = true
                        )
                    }
                } else {
                    remainingProjectiles += proj.copy(zPos = nextProjZ)
                }
            }

            val nextDodge = (curr.dodgeTimer - dt).coerceAtLeast(0f)
            var nextInvuln = (curr.invulnTimer - dt).coerceAtLeast(0f)
            val nextStrikeAnim = (curr.strikeAnimTimer - dt).coerceAtLeast(0f)
            val ridingTank = newWeapon?.isTank == true

            // Advance Toxic Puddles
            val remainingHazards = mutableListOf<HazardPuddleEntity>()
            for (hz in hazardsList) {
                val movedZ = hz.zPos + worldDepthSpeed * dt
                if (movedZ > 1.02f) {
                    newHazardsDodged++
                    continue
                }
                val touched = hz.lane == curr.playerLane && movedZ in 0.80f..0.93f
                if (touched && !ridingTank && nextDodge <= 0f && nextInvuln <= 0f) {
                    sfx.play(SoundCue.HURT)
                    newHearts -= 1
                    nextInvuln = 1.25f
                    calloutsList += FloatingCallout(
                        id = nextEntityId++,
                        text = "TOXIC SPILL!",
                        xNorm = nextXNorm,
                        zPos = 0.82f,
                        ttl = 0.9f,
                        isPositive = false
                    )
                    if (newHearts <= 0) {
                        sfx.play(SoundCue.DEFEAT)
                        stopGameLoop()
                        return@update curr.copy(
                            currentScreen = GameScreen.DEFEAT,
                            hearts = 0,
                            remainingSeconds = nextRemaining,
                            elapsedSeconds = nextElapsed,
                            distanceMeters = nextDistance,
                            isSprinting = false,
                            defeatReason = "Overwhelmed by Dr. Usahin's toxic formula spills in Poblacion."
                        )
                    }
                } else {
                    remainingHazards += hz.copy(zPos = movedZ)
                }
            }

            // Advance Zombies toward camera & Check Foreground Collisions
            val remainingZombies = mutableListOf<ZombieEntity>()
            for (z in mutableZombies) {
                val knock = (z.knockbackVel - dt * 1.5f).coerceAtLeast(0f)
                val movedZ = (z.zPos + (worldDepthSpeed * 0.65f + z.type.baseSpeed - knock) * dt)
                    .coerceAtLeast(0.02f)
                if (movedZ > 1.04f) continue

                val hitFlash = (z.hitFlashTimer - dt).coerceAtLeast(0f)
                val collided = z.lane == curr.playerLane && movedZ in 0.80f..0.94f
                if (collided) {
                    if (ridingTank) {
                        sfx.play(SoundCue.ZOMBIE_DOWN)
                        zombiesDefeatedCount++
                        calloutsList += FloatingCallout(
                            id = nextEntityId++,
                            text = "CRUSHED!",
                            xNorm = nextXNorm,
                            zPos = 0.82f,
                            ttl = 0.8f,
                            isPositive = true
                        )
                        continue
                    } else if (nextDodge <= 0f && nextInvuln <= 0f) {
                        sfx.play(SoundCue.HURT)
                        newHearts -= 1
                        nextInvuln = 1.25f
                        calloutsList += FloatingCallout(
                            id = nextEntityId++,
                            text = "-1 HEART!",
                            xNorm = nextXNorm,
                            zPos = 0.82f,
                            ttl = 0.9f,
                            isPositive = false
                        )
                        if (newHearts <= 0) {
                            sfx.play(SoundCue.DEFEAT)
                            stopGameLoop()
                            return@update curr.copy(
                                currentScreen = GameScreen.DEFEAT,
                                hearts = 0,
                                remainingSeconds = nextRemaining,
                                elapsedSeconds = nextElapsed,
                                distanceMeters = nextDistance,
                                isSprinting = false,
                                defeatReason = if (chapter == ChapterId.CHAPTER_1) {
                                    "Surrounded by the infected along the irrigation canal road."
                                } else {
                                    "Overrun near Dr. Usahin's hidden laboratory."
                                }
                            )
                        }
                        remainingZombies += z.copy(
                            zPos = movedZ - 0.16f,
                            hitFlashTimer = hitFlash,
                            knockbackVel = 0.25f
                        )
                        continue
                    }
                }
                remainingZombies += z.copy(
                    zPos = movedZ,
                    hitFlashTimer = hitFlash,
                    knockbackVel = knock
                )
            }

            val timeInCycle = nextElapsed % interval
            val nextWaveCountdown = (interval - timeInCycle).coerceIn(0f, interval)

            curr.copy(
                remainingSeconds = nextRemaining,
                elapsedSeconds = nextElapsed,
                distanceMeters = nextDistance,
                playerXNorm = nextXNorm,
                hearts = newHearts,
                stamina = bonusStamina,
                isSprinting = stillSprinting,
                dodgeTimer = nextDodge,
                invulnTimer = nextInvuln,
                strikeAnimTimer = nextStrikeAnim,
                equippedWeapon = newWeapon,
                weaponUsesLeft = newUses,
                weaponsCollected = newWeaponsCollected,
                zombiesDefeated = zombiesDefeatedCount,
                hazardsDodged = newHazardsDodged,
                zombies = remainingZombies,
                pickups = remainingPickups,
                hazards = remainingHazards,
                projectiles = remainingProjectiles,
                callouts = calloutsList,
                activeBanner = updatedBanner,
                bannerTimer = updatedBannerTimer,
                nextWaveNumber = nextWaveNum,
                secondsToNextWave = nextWaveCountdown,
                isValveEncounterActive = valveActive
            )
        }
    }

    private fun laneToNorm(lane: Int): Float = when (lane) {
        0 -> -0.66f
        2 -> 0.66f
        else -> 0f
    }

    override fun onCleared() {
        super.onCleared()
        stopGameLoop()
        narrator.shutdown()
    }
}
