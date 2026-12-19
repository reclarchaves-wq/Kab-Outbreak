package com.example.model

enum class DisplayLayoutMode(val label: String) {
    PC("EMULATOR"),
    TABLET("TABLET"),
    MOBILE("MOBILE")
}

object Chapter1Timeline {
    const val BASKETBALL_COURT_SECONDS = 15f
    const val OZ_HIGH_SCHOOL_SECONDS = 40f
    const val MAPANAO_SECONDS = 15f
    const val TOTAL_SECONDS = BASKETBALL_COURT_SECONDS + OZ_HIGH_SCHOOL_SECONDS + MAPANAO_SECONDS // 70f

    const val COURT_END_FRACTION = BASKETBALL_COURT_SECONDS / TOTAL_SECONDS // 15s / 70s
    const val OZ_HS_END_FRACTION = (BASKETBALL_COURT_SECONDS + OZ_HIGH_SCHOOL_SECONDS) / TOTAL_SECONDS // 55s / 70s
}

enum class ChapterId(
    val number: Int,
    val badge: String,
    val title: String,
    val subtitle: String,
    val requiresOnline: Boolean,
    val totalRunSeconds: Float,
    val spawnIntervalSeconds: Float,
    val targetDistanceMeters: Float
) {
    CHAPTER_1(
        number = 1,
        badge = "CHAPTER 1",
        title = "THE ESCAPE TO KABZAT NATIONAL HIGH SCHOOL",
        subtitle = "Osias Basketball Court (15s) -> Oz HS (40s) -> Mapanao (15s)",
        requiresOnline = false,
        totalRunSeconds = Chapter1Timeline.TOTAL_SECONDS, // 01:10
        spawnIntervalSeconds = 1.8f,
        targetDistanceMeters = 217f // Matches 3.10 m/s jog over 70s
    ),
    CHAPTER_2(
        number = 2,
        badge = "CHAPTER 2",
        title = "THE FIRST WHISPERS",
        subtitle = "Kabacan Municipal Hall • 1-Min Heavy MG Defense",
        requiresOnline = true,
        totalRunSeconds = 60f, // 01:00 Static Defense
        spawnIntervalSeconds = 1.6f,
        targetDistanceMeters = 1050f
    ),
    CHAPTER_3(
        number = 3,
        badge = "CHAPTER 3",
        title = "THE SPREAD",
        subtitle = "Crowded Market -> Rural Health Unit -> Provincial Team",
        requiresOnline = true,
        totalRunSeconds = 270f, // 04:30
        spawnIntervalSeconds = 1.5f,
        targetDistanceMeters = 1100f
    ),
    CHAPTER_4(
        number = 4,
        badge = "CHAPTER 4",
        title = "THE LOCKDOWN",
        subtitle = "Main Checkpoints -> Relief Goods -> Hospital Front-Line",
        requiresOnline = true,
        totalRunSeconds = 300f, // 05:00
        spawnIntervalSeconds = 1.4f,
        targetDistanceMeters = 1150f
    ),
    CHAPTER_5(
        number = 5,
        badge = "CHAPTER 5",
        title = "HOPE AND HEALING (FINAL CHAPTER)",
        subtitle = "Quiet Health Unit -> Reopened Market -> Kabacan Hills",
        requiresOnline = true,
        totalRunSeconds = 240f, // 04:00
        spawnIntervalSeconds = 1.6f,
        targetDistanceMeters = 1050f
    );

    fun nextChapter(): ChapterId? = when (this) {
        CHAPTER_1 -> CHAPTER_2
        CHAPTER_2 -> CHAPTER_3
        CHAPTER_3 -> CHAPTER_4
        CHAPTER_4 -> CHAPTER_5
        CHAPTER_5 -> null
    }
}

enum class GameScreen {
    TITLE,
    PROLOGUE,
    CHARACTER_SELECT,
    PLAYING,
    MUNICIPAL_DEFENSE,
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
        description = "A student from Wizard of Oz High School, quick on his feet, knows every small road and canal in his barangay.",
        perkLabel = "+15% Sprint Speed & Fast Dodge",
        sprintSpeedMultiplier = 1.15f,
        strikeReachMultiplier = 1.0f,
        maxHearts = 4
    ),
    OSIAS_FEMALE(
        displayName = "OSIAS (FEMALE)",
        badgeTitle = "Farmland Shortcut Tactician",
        description = "Also from Wizard of Oz High School, sharp and careful, she knows the safest shortcuts through the farmlands.",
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
        fireIntervalSeconds = 0.15f
    ),
    LASER_RIFLE(
        label = "Laser Rifle",
        shortLabel = "LASER",
        uses = 999,
        damage = 4,
        fireIntervalSeconds = 0.12f,
        isLaser = true
    ),
    MISSILE_LAUNCHER(
        label = "Missile Launcher",
        shortLabel = "MISSILE",
        uses = 999,
        damage = 6,
        fireIntervalSeconds = 0.38f,
        isExplosive = true
    ),

    // Stage 2-5 Progression: Rifle -> Laser -> Tank
    RIFLE(
        label = "Combat Rifle",
        shortLabel = "RIFLE",
        uses = 999,
        damage = 3,
        fireIntervalSeconds = 0.14f
    ),
    TANK(
        label = "Armored Assault Tank",
        shortLabel = "TANK",
        uses = 999,
        damage = 8,
        fireIntervalSeconds = 0.32f,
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
        label = "Market Outbreak Runner",
        maxHp = 3,
        baseSpeed = 0.26f,
        spawnFlavor = "An infected runner lunges from behind a stalled tricycle near Kabacan Market!"
    ),
    CANAL_MUTANT(
        label = "Quarantine Zone Stalker",
        maxHp = 4,
        baseSpeed = 0.25f,
        spawnFlavor = "A glowing green stalker breaks past the dark barangay checkpoint!"
    ),
    HAZMAT_SCIENTIST(
        label = "Overrun Zone Carrier",
        maxHp = 5,
        baseSpeed = 0.23f,
        spawnFlavor = "A heavily infected hazard-suit carrier blocks the Kabacan road ahead!"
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

enum class OnlineChapterActionType {
    OPEN_PROLOGUE,
    BEGIN_RUN,
    RESUME_PLAYING
}

data class PendingOnlineChapterAction(
    val chapter: ChapterId,
    val actionType: OnlineChapterActionType
)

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
    SCHOOL_GATE,
    CH2_MARKET,
    CH2_MARA_LITO,
    CH2_FIRST_WHISPERS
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
            narration = "For many long years, an environmental scientist worked deep inside a hidden laboratory somewhere in Kabacan.",
            sceneTag = "Kabacan Outskirts",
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
            narration = "But on one fateful stormy night, something terrible went wrong. The unstable formula exploded inside the lab. Thick, strange smoke burst through the walls, seeping into the air, into the soil, and into the irrigation canals of Kabacan.",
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
            title = "THE QUIET RHYTHM",
            speaker = "NARRATOR",
            narration = "The quiet rhythm of daily life in Kabacan, a municipality in Cotabato, carried on as it always had. Vendors laid out fresh vegetables at the local market, children walked home from elementary school, and farmers returned from their fields as the afternoon sun softened over the rolling green hills. Hardly anyone paid much attention when Mara, a 38-year-old market vendor, began to feel strangely fatigued.",
            sceneTag = "Kabacan Public Market",
            art = PrologueArt.CH2_MARKET
        ),
        ProloguePanel(
            title = "FEVER AND EXHAUSTION",
            speaker = "NARRATOR",
            narration = "At first, she thought it was only exhaustion from waking before dawn each day to prepare her stall. She drank warm ginger tea, rested for an hour each midday, and told her family she would be fine after a few good nights' sleep. But by the third day, a high fever arrived, followed by a sharp, painful cough and severe muscle aches that made even sitting up difficult. Her husband, Lito, tried to reassure her, saying it was just a bad case of influenza.",
            sceneTag = "Mara & Lito",
            art = PrologueArt.CH2_MARA_LITO
        ),
        ProloguePanel(
            title = "THE FIRST WHISPERS",
            speaker = "NARRATOR",
            narration = "Yet as the days passed, more unusual reports began to spread through the barangay. A teenage student had been sent home from school with the same unexplained fever; an elderly farmer had become so weak he could no longer tend to his crops. Local health workers started receiving scattered, worried calls, though they still treated each case as an isolated sickness. The first quiet whispers began to travel between neighbors: \"There is something going around.\" No one knew then how quickly those whispers would grow into fear.",
            sceneTag = "Whispers in Kabacan",
            art = PrologueArt.CH2_FIRST_WHISPERS
        )
    )

    val chapter3Panels = listOf(
        ProloguePanel(
            title = "THE RURAL HEALTH UNIT",
            speaker = "NARRATOR",
            narration = "Within one week, the number of sick people rose sharply. Several families in the crowded market neighborhood now had at least one member confined to bed. Some developed difficulty breathing, while others suffered from intense headaches and loss of appetite. The small rural health unit in Kabacan quickly became overwhelmed. Nurses worked long hours, running out of basic medical supplies, and struggling to see every patient who arrived.",
            sceneTag = "Kabacan Health Unit",
            art = PrologueArt.LAB_EXTERIOR
        ),
        ProloguePanel(
            title = "RUMORS AND SILENT STREETS",
            speaker = "NARRATOR",
            narration = "Rumors began to race through the town. Some residents claimed the sickness came from imported goods; others blamed contaminated river water. Many people became afraid to leave their homes. The market grew quiet, schools suspended classes, and local gatherings such as fiestas and religious services were quietly canceled. Panic mixed with uncertainty, because no official announcement had yet explained what the mysterious illness actually was.",
            sceneTag = "The Quiet Market",
            art = PrologueArt.OUTBREAK_BEGINS
        ),
        ProloguePanel(
            title = "PROVINCIAL HEALTH TEAM",
            speaker = "NARRATOR",
            narration = "A team from the provincial health office finally traveled to Kabacan to collect blood and swab samples from the sick. They warned the community to practice simple safety measures: frequent handwashing, covering coughs, and keeping distance from anyone who showed symptoms. Still, many families did not fully understand how easily the disease could pass from one person to another. Some sick residents continued to receive visitors, unaware that they were putting their relatives and friends at serious risk.",
            sceneTag = "Safety Warnings",
            art = PrologueArt.SCHOOL_GATE
        )
    )

    val chapter4Panels = listOf(
        ProloguePanel(
            title = "PARTIAL LOCKDOWN DECLARED",
            speaker = "NARRATOR",
            narration = "When laboratory results confirmed that an infectious disease was indeed spreading through Kabacan, local government officials had to make a difficult decision. A partial lockdown was declared across the affected barangays. Checkpoints were set up along the main roads entering and leaving the town, and only essential workers and emergency vehicles were allowed to pass.",
            sceneTag = "Barangay Checkpoints",
            art = PrologueArt.SCHOOL_GATE
        ),
        ProloguePanel(
            title = "RELIEF AND HARDSHIP",
            speaker = "NARRATOR",
            narration = "The lockdown brought both relief and hardship. On one hand, many people hoped it would slow the outbreak and protect the most vulnerable, especially the elderly and children. On the other hand, daily-wage workers, vendors, and farmers suddenly found themselves without income. Families who depended on selling produce at the market worried about how they would afford rice, medicine, and other basic necessities. Local barangay officials worked quickly to organize relief goods, distributing sacks of rice, canned food, and hygiene kits to households under quarantine.",
            sceneTag = "Relief Distribution",
            art = PrologueArt.OUTBREAK_BEGINS
        ),
        ProloguePanel(
            title = "THE FRONT-LINERS",
            speaker = "NARRATOR",
            narration = "Health workers faced the greatest danger of all. They worked around the clock, transporting seriously ill patients to hospitals in nearby cities, tracing every person who had come into close contact with confirmed cases, and educating families about quarantine rules. Several nurses and barangay volunteers themselves became sick after caring for patients, which deepened the community's anxiety. Despite the fear, however, many ordinary citizens stepped forward to help, preparing hot meals for front-liners and delivering medicine to quarantined neighbors.",
            sceneTag = "Community Courage",
            art = PrologueArt.LAB_EXTERIOR
        )
    )

    val chapter5Panels = listOf(
        ProloguePanel(
            title = "TURNING THE TIDE",
            speaker = "NARRATOR",
            narration = "After several weeks of strict quarantine, the number of new cases slowly began to fall. More and more patients recovered and were able to return home to their families. The health unit, which had once been crowded beyond capacity, grew quieter. Local doctors and nurses took a deep breath, exhausted but grateful that the worst part of the emergency seemed to be passing.",
            sceneTag = "Hope & Healing",
            art = PrologueArt.SCHOOL_GATE
        ),
        ProloguePanel(
            title = "MARA ON HER PORCH",
            speaker = "NARRATOR",
            narration = "Mara, the market vendor who had been among the first to fall ill, sat on her small porch one morning, breathing in the fresh air. She was still weak, but she smiled as she watched her grandchildren run across the yard. She thought back to those terrible days when she could barely speak, and she silently thanked every nurse, volunteer, and neighbor who had prayed and helped her family.",
            sceneTag = "Morning Fresh Air",
            art = PrologueArt.SCHOOL_GATE
        ),
        ProloguePanel(
            title = "REBUILDING KABACAN",
            speaker = "NARRATOR",
            narration = "The people of Kabacan slowly began to rebuild their lives. The market reopened, though with new safety rules in place, and children prepared to return to their classrooms. Residents had learned many painful lessons: the importance of listening to health advice, of helping one another during crises, and of never taking simple, ordinary days for granted.",
            sceneTag = "Reopened Market",
            art = PrologueArt.SCHOOL_GATE
        ),
        ProloguePanel(
            title = "THE GREEN HILLS OF KABACAN",
            speaker = "NARRATOR",
            narration = "Even as life gradually returned to normal, the memory of the outbreak stayed with them. Community leaders promised to improve the local health center, store more emergency medical supplies, and create better plans for responding to any future health crisis. The hills of Kabacan looked just as green as they always had, but the people who lived there were changed — more careful, more united, and more aware of just how precious their health truly was.",
            sceneTag = "United & Prepared",
            art = PrologueArt.LAB_EXTERIOR
        ),
        ProloguePanel(
            title = "FACING HARDSHIP TOGETHER",
            speaker = "NARRATOR",
            narration = "In the quiet evening, as the sun set over the rolling land, neighbors could be seen greeting each other again. Their laughter was softer now, carrying with it the quiet promise that no matter what hardship might come, they would face it — together.\n\nTHE END 💚",
            sceneTag = "THE END 💚",
            art = PrologueArt.SCHOOL_GATE
        )
    )

    val chapter1Locations = listOf(
        "Osias Basketball Court (15s): Starting Stretch (Left)",
        "Wizard of Oz High School (40s): Rice Farms & Canal",
        "Mapanao Street (15s): Shophouses to Kabzat NHS Gate"
    )

    fun panelsFor(chapter: ChapterId): List<ProloguePanel> = when (chapter) {
        ChapterId.CHAPTER_1 -> prologuePanels
        ChapterId.CHAPTER_2 -> chapter2Panels
        ChapterId.CHAPTER_3 -> chapter3Panels
        ChapterId.CHAPTER_4 -> chapter4Panels
        ChapterId.CHAPTER_5 -> chapter5Panels
    }

    fun locationsFor(chapter: ChapterId): List<String> = when (chapter) {
        ChapterId.CHAPTER_1 -> chapter1Locations
        ChapterId.CHAPTER_2 -> listOf(
            "Kabacan Municipal Hall Entrance (Static Defense)",
            "Mounted Heavy Machine Gun • Touch-Aim 360° Arc",
            "5 Dynamic Camera Angles • Non-Stop Horde"
        )
        ChapterId.CHAPTER_3 -> listOf(
            "Crowded Market Neighborhood",
            "Kabacan Rural Health Unit (Supply Run)",
            "Provincial Health Blood & Swab Team"
        )
        ChapterId.CHAPTER_4 -> listOf(
            "Main Road Lockdown Checkpoints",
            "Barangay Rice, Food & Hygiene Relief",
            "Front-Liner Hospital Convoy Route"
        )
        ChapterId.CHAPTER_5 -> listOf(
            "Quiet Health Unit & Mara's Porch",
            "Reopened Kabacan Market & Classrooms",
            "Sunset Over the Rolling Green Hills"
        )
    }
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
    val chapterBestSeconds: Map<ChapterId, Int> = emptyMap(),
    val chapterClearedCounts: Map<ChapterId, Int> = emptyMap(),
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
    val defeatReason: String = "",
    val isOnline: Boolean = false,
    val showOnlineRequiredDialog: Boolean = false,
    val pendingOnlineAction: PendingOnlineChapterAction? = null,
    val activeUpgradeAd: WeaponUpgradeAdState? = null,
    val weaponUpgradeAdsWatched: Int = 0
) {
    val progressFraction: Float
        get() = (distanceMeters / selectedChapter.targetDistanceMeters).coerceIn(0f, 1f)

    val chapter1Segment: Int
        get() = when {
            progressFraction < Chapter1Timeline.COURT_END_FRACTION -> 0
            progressFraction < Chapter1Timeline.OZ_HS_END_FRACTION -> 1
            else -> 2
        }

    val formattedTimer: String
        get() {
            val totalSecs = remainingSeconds.toInt().coerceAtLeast(0)
            val mins = totalSecs / 60
            val secs = totalSecs % 60
            return "%02d:%02d".format(mins, secs)
        }

    val currentLandmarkLabel: String
        get() = when (selectedChapter) {
            ChapterId.CHAPTER_1 -> when {
                progressFraction < Chapter1Timeline.COURT_END_FRACTION -> "Osias Basketball Court (15s)"
                progressFraction < Chapter1Timeline.OZ_HS_END_FRACTION -> "Wizard of Oz High School (40s)"
                progressFraction < 0.95f -> "Mapanao Street (15s)"
                else -> "Kabzat National High School Gate!"
            }
            ChapterId.CHAPTER_2 -> "Kabacan Municipal Hall Entrance (Heavy MG Defense)"
            ChapterId.CHAPTER_3 -> when {
                progressFraction < 0.30f -> "Crowded Market Neighborhood"
                progressFraction < 0.65f -> "Silent Streets • Suspended Classes"
                progressFraction < 0.90f -> "Overwhelmed Kabacan Health Unit"
                else -> "Provincial Health Swab Team!"
            }
            ChapterId.CHAPTER_4 -> when {
                progressFraction < 0.30f -> "Main Road Lockdown Checkpoints"
                progressFraction < 0.65f -> "Barangay Rice & Hygiene Relief"
                progressFraction < 0.90f -> "Front-Liner Contact Tracing Route"
                else -> "City Hospital Emergency Convoy!"
            }
            ChapterId.CHAPTER_5 -> when {
                progressFraction < 0.30f -> "Recovering Health Unit"
                progressFraction < 0.65f -> "Mara's Porch & Reopened Market"
                progressFraction < 0.90f -> "Rebuilt Classrooms & Health Center"
                else -> "Sunset Over Green Kabacan Hills 💚"
            }
        }
}
