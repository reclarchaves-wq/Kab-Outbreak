package com.example.model

enum class DisplayLayoutMode(val label: String) {
    PC("EMULATOR"),
    TABLET("TABLET"),
    MOBILE("MOBILE")
}

enum class ChapterId(
    val number: Int,
    val badge: String,
    val title: String,
    val subtitle: String,
    val totalRunSeconds: Float,
    val spawnIntervalSeconds: Float,
    val targetDistanceMeters: Float
) {
    CHAPTER_1(
        number = 1,
        badge = "CHAPTER 1",
        title = "THE ESCAPE TO KABACAN NATIONAL HIGH SCHOOL",
        subtitle = "Basketball Court (2m) -> Osias HS -> Canal (4m) -> Mapanao (2m)",
        totalRunSeconds = 480f, // 08:00
        spawnIntervalSeconds = 4f,
        targetDistanceMeters = 1000f
    ),
    CHAPTER_2(
        number = 2,
        badge = "CHAPTER 2",
        title = "THE SECRET OF DR. USAHIN'S LAB",
        subtitle = "Mapanao St. -> Poblacion Bridge -> Hidden Lab",
        totalRunSeconds = 360f, // 06:00
        spawnIntervalSeconds = 3.5f,
        targetDistanceMeters = 1150f
    )
}

enum class GameScreen {
    TITLE,
    PROLOGUE,
    CHARACTER_SELECT,
    PLAYING,
    VICTORY_GATE,
    CHAPTER_CLEARED,
    DEFEAT
}

enum class CharacterChoice(
    val displayName: String,
    val badgeTitle: String,
    val description: String,
    val perkLabel: String,
    val sprintSpeedMultiplier: Float,
    val strikeReachMultiplier: Float,
    val maxHearts: Int
) {
    OSIAS_MALE(
        displayName = "OSIAS (MALE)",
        badgeTitle = "Barangay Osias Runner",
        description = "A student from Osias High School, quick on his feet, knows every small road and canal in his barangay.",
        perkLabel = "+15% Sprint Speed & Fast Dodge",
        sprintSpeedMultiplier = 1.15f,
        strikeReachMultiplier = 1.0f,
        maxHearts = 4
    ),
    OSIAS_FEMALE(
        displayName = "OSIAS (FEMALE)",
        badgeTitle = "Farmland Shortcut Tactician",
        description = "Also from Osias High School, sharp and careful, she knows the safest shortcuts through the farmlands.",
        perkLabel = "+20% Weapon Range & +1 Max Heart",
        sprintSpeedMultiplier = 1.0f,
        strikeReachMultiplier = 1.20f,
        maxHearts = 5
    )
}

enum class WeaponType(
    val label: String,
    val shortLabel: String,
    val uses: Int,
    val damage: Int,
    val fireIntervalSeconds: Float,
    val isRanged: Boolean = true,
    val isExplosive: Boolean = false,
    val isLaser: Boolean = false,
    val isTank: Boolean = false
) {
    // Stage 1 Progression: Automatic Rifle -> Laser Rifle -> Missile Launcher
    AUTOMATIC_RIFLE(
        label = "Automatic Rifle",
        shortLabel = "AUTO RIFLE",
        uses = 999,
        damage = 2,
        fireIntervalSeconds = 0.22f
    ),
    LASER_RIFLE(
        label = "Laser Rifle",
        shortLabel = "LASER",
        uses = 999,
        damage = 4,
        fireIntervalSeconds = 0.18f,
        isLaser = true
    ),
    MISSILE_LAUNCHER(
        label = "Missile Launcher",
        shortLabel = "MISSILE",
        uses = 999,
        damage = 6,
        fireIntervalSeconds = 0.52f,
        isExplosive = true
    ),

    // Stage 2 Progression: Rifle -> Laser -> Tank
    RIFLE(
        label = "Combat Rifle",
        shortLabel = "RIFLE",
        uses = 999,
        damage = 3,
        fireIntervalSeconds = 0.20f
    ),
    TANK(
        label = "Armored Assault Tank",
        shortLabel = "TANK",
        uses = 999,
        damage = 8,
        fireIntervalSeconds = 0.45f,
        isExplosive = true,
        isTank = true
    )
}

enum class ZombieType(
    val label: String,
    val maxHp: Int,
    val baseSpeed: Float,
    val spawnFlavor: String
) {
    CONTAMINATED_FARMER(
        label = "Contaminated Farmer",
        maxHp = 2,
        baseSpeed = 0.18f,
        spawnFlavor = "A contaminated farmer staggers out from beside the canal's grassy embankment!"
    ),
    BARANGAY_WORKER(
        label = "Former Barangay Worker",
        maxHp = 3,
        baseSpeed = 0.21f,
        spawnFlavor = "A former barangay worker lurches from behind a rice field dike!"
    ),
    INFECTED_FISHERMAN(
        label = "Infected Fisherman",
        maxHp = 3,
        baseSpeed = 0.24f,
        spawnFlavor = "An infected fisherman crawls up from the shallow water of the irrigation canal!"
    ),
    TRICYCLE_INFECTED(
        label = "Infected Driver",
        maxHp = 3,
        baseSpeed = 0.26f,
        spawnFlavor = "An infected tricycle driver lunges out from behind a stalled trike on Mapanao Street!"
    ),
    CANAL_MUTANT(
        label = "Canal Sluice Stalker",
        maxHp = 4,
        baseSpeed = 0.25f,
        spawnFlavor = "A glowing green stalker climbs up the Poblacion canal bridge railing!"
    ),
    HAZMAT_SCIENTIST(
        label = "Lab Hazmat Infected",
        maxHp = 5,
        baseSpeed = 0.23f,
        spawnFlavor = "A former lab assistant in a torn yellow hazmat suit blocks the lab road!"
    )
}

/**
 * 2.5D forward depth:
 * zPos = 0.0f -> far horizon vanishing point
 * zPos = 0.86f -> player foreground position
 * zPos > 1.05f -> passed behind camera
 */
data class ZombieEntity(
    val id: Long,
    val type: ZombieType,
    val lane: Int, // 0 = Left, 1 = Center, 2 = Right
    val zPos: Float,
    val hp: Int,
    val maxHp: Int,
    val hitFlashTimer: Float = 0f,
    val knockbackVel: Float = 0f
)

data class PickupEntity(
    val id: Long,
    val weapon: WeaponType?,
    val isWaterSupply: Boolean = false,
    val lane: Int,
    val zPos: Float
)

data class HazardPuddleEntity(
    val id: Long,
    val lane: Int,
    val zPos: Float,
    val radiusScale: Float = 1f
)

data class ProjectileEntity(
    val id: Long,
    val weapon: WeaponType,
    val lane: Int,
    val xNorm: Float, // -0.68f, 0f, +0.68f
    val zPos: Float // starts at 0.82f -> travels toward 0.0f
)

data class FloatingCallout(
    val id: Long,
    val text: String,
    val xNorm: Float,
    val zPos: Float,
    val ttl: Float,
    val isPositive: Boolean
)

data class StoryBeatBanner(
    val speaker: String,
    val line: String,
    val subNote: String = ""
)

enum class PendingChapter2Action {
    OPEN_PROLOGUE,
    BEGIN_RUN,
    RESUME_PLAYING
}

data class WeaponUpgradeAdState(
    val id: Long,
    val weapon: WeaponType,
    val showInAppFallback: Boolean = false
)

enum class PrologueArt {
    LAB_EXTERIOR,
    DR_USAHIN,
    LAB_EXPLOSION,
    OUTBREAK_BEGINS,
    SCHOOL_GATE
}

data class ProloguePanel(
    val title: String,
    val speaker: String,
    val narration: String,
    val sceneTag: String,
    val art: PrologueArt = PrologueArt.LAB_EXTERIOR
)

object Chapter1Script {
    val prologuePanels = listOf(
        ProloguePanel(
            title = "THE HIDDEN LABORATORY",
            speaker = "NARRATOR",
            narration = "For many long years, environmental scientist Dr. Nathan Usahin worked deep inside his hidden laboratory somewhere in Kabacan.",
            sceneTag = "Dr. Nathan Usahin",
            art = PrologueArt.DR_USAHIN
        ),
        ProloguePanel(
            title = "A NOBLE DREAM",
            speaker = "NARRATOR",
            narration = "His life's mission was noble: to create a special formula that could extend the lifespan of every living animal for a thousand years. He dreamed of saving endangered creatures, of protecting nature forever.",
            sceneTag = "The Thousand-Year Formula",
            art = PrologueArt.DR_USAHIN
        ),
        ProloguePanel(
            title = "THE EXPLOSION IN THE LAB",
            speaker = "NARRATOR",
            narration = "But on one fateful stormy night, something terrible went wrong. The unstable formula exploded inside his lab. Thick, strange smoke burst through the walls, seeping into the air, into the soil, and into the irrigation canals of Kabacan.",
            sceneTag = "One Stormy Night",
            art = PrologueArt.LAB_EXPLOSION
        ),
        ProloguePanel(
            title = "THE OUTBREAK BEGINS",
            speaker = "NARRATOR",
            narration = "Anyone who breathed in the contaminated fumes slowly lost their mind… and became something else. The outbreak had begun.",
            sceneTag = "Kabacan Irrigation Canal",
            art = PrologueArt.OUTBREAK_BEGINS
        )
    )

    val chapter2Panels = listOf(
        ProloguePanel(
            title = "BEHIND THE SCHOOL GATES",
            speaker = "NARRATOR",
            narration = "Night falls over Kabacan National High School. Inside the campus courtyard, teachers barricade the iron gates as toxic green mist drifts above the Mapanao Street streetlights.",
            sceneTag = "Mapanao Street Campus",
            art = PrologueArt.SCHOOL_GATE
        ),
        ProloguePanel(
            title = "THE SLUICE GATE DISCOVERY",
            speaker = "TEACHER",
            narration = "\"We pulled Dr. Nathan Usahin's waterproof satchel from the canal culvert! His notes show the main formula tank is still leaking upstream. Grab a Combat Rifle, a Laser Rifle, and even our armored rescue tank if you have to!\"",
            sceneTag = "Urgent Discovery",
            art = PrologueArt.SCHOOL_GATE
        ),
        ProloguePanel(
            title = "RETURN TO THE SOURCE",
            speaker = "OSIAS",
            narration = "\"I know the shortcuts through Poblacion Market and the canal bridge—I'll blast straight through to Dr. Usahin's lab and seal the valve!\"",
            sceneTag = "Chapter 2: Into the Storm",
            art = PrologueArt.LAB_EXTERIOR
        )
    )

    val chapter1Locations = listOf(
        "Lower L (2m): Basketball Court & Osias High School (Left)",
        "Middle L (4m): Rice Farms (Left) & Irrigation Canal (Right)",
        "Right Turn (2m): Houses on Both Sides to KNHS Gate"
    )

    val chapter2Locations = listOf(
        "Kabacan National High School Back Gate",
        "Poblacion Streets & Canal Sluice Bridge",
        "Dr. Nathan Usahin's Hidden Laboratory"
    )
}

data class GameUiState(
    val currentScreen: GameScreen = GameScreen.TITLE,
    val layoutMode: DisplayLayoutMode = DisplayLayoutMode.PC,
    val selectedChapter: ChapterId = ChapterId.CHAPTER_1,
    val prologueIndex: Int = 0,
    val selectedCharacter: CharacterChoice = CharacterChoice.OSIAS_MALE,
    val soundEnabled: Boolean = true,
    val bestRemainingSeconds: Int? = null,
    val chaptersClearedCount: Int = 0,
    val bestChapter2RemainingSeconds: Int? = null,
    val chapter2ClearedCount: Int = 0,
    val isPaused: Boolean = false,
    // Live Gameplay State
    val remainingSeconds: Float = ChapterId.CHAPTER_1.totalRunSeconds,
    val elapsedSeconds: Float = 0f,
    val distanceMeters: Float = 0f,
    val playerLane: Int = 1, // 0 = Left, 1 = Center, 2 = Right
    val playerXNorm: Float = 0f, // Smooth horizontal offset -0.72f..0.72f
    val hearts: Int = 4,
    val maxHearts: Int = 4,
    val stamina: Float = 1f,
    val isSprinting: Boolean = false,
    val dodgeTimer: Float = 0f,
    val dodgeDir: Float = 0f,
    val invulnTimer: Float = 0f,
    val strikeAnimTimer: Float = 0f,
    val strikeCombo: Int = 0,
    val equippedWeapon: WeaponType? = null,
    val weaponUsesLeft: Int = 0,
    val zombies: List<ZombieEntity> = emptyList(),
    val pickups: List<PickupEntity> = emptyList(),
    val hazards: List<HazardPuddleEntity> = emptyList(),
    val projectiles: List<ProjectileEntity> = emptyList(),
    val callouts: List<FloatingCallout> = emptyList(),
    val activeBanner: StoryBeatBanner? = null,
    val bannerTimer: Float = 0f,
    val zombiesDefeated: Int = 0,
    val weaponsCollected: Int = 0,
    val hazardsDodged: Int = 0,
    val nextWaveNumber: Int = 1,
    val secondsToNextWave: Float = ChapterId.CHAPTER_1.spawnIntervalSeconds,
    val valveSealTaps: Int = 0,
    val isValveEncounterActive: Boolean = false,
    val defeatReason: String = "",
    val isOnline: Boolean = false,
    val showOnlineRequiredDialog: Boolean = false,
    val pendingChapter2Action: PendingChapter2Action? = null,
    val activeUpgradeAd: WeaponUpgradeAdState? = null,
    val weaponUpgradeAdsWatched: Int = 0
) {
    val progressFraction: Float
        get() = (distanceMeters / selectedChapter.targetDistanceMeters).coerceIn(0f, 1f)

    val chapter1Segment: Int
        get() = when {
            progressFraction < 0.25f -> 0 // First 2 mins: Basketball Court -> Osias HS on left
            progressFraction < 0.75f -> 1 // Next 4 mins: Farm on left, Canal on right
            else -> 2 // Final 2 mins: Turn right, Houses on both sides -> KNHS Gate
        }

    val formattedTimer: String
        get() {
            val totalSecs = remainingSeconds.toInt().coerceAtLeast(0)
            val mins = totalSecs / 60
            val secs = totalSecs % 60
            return "%02d:%02d".format(mins, secs)
        }

    val currentLandmarkLabel: String
        get() = if (selectedChapter == ChapterId.CHAPTER_1) {
            when {
                progressFraction < 0.20f -> "Basketball Court on Left (2m)"
                progressFraction < 0.28f -> "Osias High School (Lower L Edge)"
                progressFraction < 0.75f -> "Farm Left • Canal Right (4m)"
                progressFraction < 0.95f -> "Turn Right • Houses Both Sides (2m)"
                else -> "Kabacan National High School Gate!"
            }
        } else {
            when {
                progressFraction < 0.25f -> "Mapanao St. Back Alleys"
                progressFraction < 0.52f -> "Poblacion Market Road"
                progressFraction < 0.78f -> "Canal Sluice Bridge"
                progressFraction < 0.92f -> "Upstream Toxic Ridge"
                else -> "Dr. Usahin's Hidden Lab!"
            }
        }
}
