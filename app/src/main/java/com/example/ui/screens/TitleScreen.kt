package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.focusable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.TabletAndroid
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Chapter1Script
import com.example.model.ChapterId
import com.example.model.DisplayLayoutMode
import com.example.model.GameUiState
import com.example.ui.components.ComicActionButton
import com.example.ui.components.ComicPanelCard
import com.example.ui.theme.ComicInkBlack
import com.example.ui.theme.DeepJungleInk
import com.example.ui.theme.HazardAmber
import com.example.ui.theme.HazardGold
import com.example.ui.theme.SwampCard
import com.example.ui.theme.ToxicLime

@Composable
fun TitleScreen(
    uiState: GameUiState,
    onStartChapter: (ChapterId) -> Unit,
    onSelectLayoutMode: (DisplayLayoutMode) -> Unit,
    onToggleSound: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF060A14), Color(0xFF0E1729), Color(0xFF091B24))
                )
            )
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when (event.key) {
                        Key.One, Key.Enter -> {
                            onStartChapter(ChapterId.CHAPTER_1); true
                        }
                        Key.Two -> {
                            onStartChapter(ChapterId.CHAPTER_2); true
                        }
                        else -> false
                    }
                } else false
            }
    ) {
        val isPcView = uiState.layoutMode == DisplayLayoutMode.PC
        val isWide = maxWidth >= 600.dp
        val isLandscapeCompact = isWide && maxHeight < 520.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = if (isLandscapeCompact) 8.dp else 12.dp)
                .widthIn(max = if (isWide || isPcView) 1140.dp else 600.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (!isPcView) {
                // Tablet / Mobile Mode Selector Header Bar (PC Mode uses the desktop window bar)
                Surface(
                    color = SwampCard,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = when (uiState.layoutMode) {
                                    DisplayLayoutMode.PC -> Icons.Filled.Computer
                                    DisplayLayoutMode.TABLET -> Icons.Filled.TabletAndroid
                                    DisplayLayoutMode.MOBILE -> Icons.Filled.Smartphone
                                },
                                contentDescription = null,
                                tint = ToxicLime,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "KABACAN",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DisplayLayoutMode.entries.forEach { mode ->
                                val selected = uiState.layoutMode == mode
                                val shortLabel = when (mode) {
                                    DisplayLayoutMode.PC -> "EMU"
                                    DisplayLayoutMode.TABLET -> "TAB"
                                    DisplayLayoutMode.MOBILE -> "MOB"
                                }
                                Surface(
                                    color = if (selected) ToxicLime else DeepJungleInk,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, if (selected) Color.White.copy(alpha = 0.35f) else Color(0xFF334155)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectLayoutMode(mode) }
                                        .testTag("mode_chip_${mode.name.lowercase()}")
                                ) {
                                    Text(
                                        text = shortLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) ComicInkBlack else Color(0xFFCBD5E1),
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            IconButton(
                                onClick = onToggleSound,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(DeepJungleInk)
                                    .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                                    .testTag("sound_toggle_button")
                            ) {
                                Icon(
                                    imageVector = if (uiState.soundEnabled) {
                                        Icons.AutoMirrored.Filled.VolumeUp
                                    } else {
                                        Icons.AutoMirrored.Filled.VolumeOff
                                    },
                                    contentDescription = if (uiState.soundEnabled) "Mute sound effects" else "Enable sound effects",
                                    tint = ToxicLime,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (isLandscapeCompact) {
                // Widescreen Desktop / Landscape PC Launcher: Hero Left + Chapters Right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(0.36f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "KABACAN OUTBREAK",
                            style = MaterialTheme.typography.headlineLarge,
                            color = ToxicLime,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(R.string.setting_location),
                            style = MaterialTheme.typography.labelMedium,
                            color = HazardAmber,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        ComicPanelCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = SwampCard,
                            borderColor = if (isPcView) Color(0xFF475569) else ComicInkBlack
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_outbreak_begins_3d_1796553546400),
                                    contentDescription = "Kabacan Outbreak 3D hero scene",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f),
                                    contentScale = ContentScale.Crop
                                )
                                Surface(
                                    color = ComicInkBlack.copy(alpha = 0.88f),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(6.dp)
                                ) {
                                    Text(
                                        text = "3D Emulator • Touch & Keymap Ready",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ToxicLime,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        if (isPcView) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                color = ComicInkBlack.copy(alpha = 0.90f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, HazardGold),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "[1] Ch.1 • [2] Ch.2 • Hold Left/Right Steer\nAuto-Fire Active • [SPC] Dodge",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HazardGold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.weight(0.64f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        ChapterSelectCard(
                            chapter = ChapterId.CHAPTER_1,
                            locations = Chapter1Script.chapter1Locations,
                            arsenalSummary = "Auto Rifle -> Laser Rifle -> Missile (Ads on Upgrade)",
                            modeTagText = "OFFLINE PLAY",
                            modeTagOnline = true,
                            isOnline = uiState.isOnline,
                            bestRemainingSeconds = uiState.bestRemainingSeconds,
                            clearedCount = uiState.chaptersClearedCount,
                            badgeColor = ToxicLime,
                            buttonText = stringResource(R.string.btn_start_chapter),
                            testTag = "start_chapter_button",
                            icon = Icons.Filled.DirectionsRun,
                            compact = true,
                            onStart = { onStartChapter(ChapterId.CHAPTER_1) },
                            modifier = Modifier.weight(1f)
                        )
                        ChapterSelectCard(
                            chapter = ChapterId.CHAPTER_2,
                            locations = Chapter1Script.chapter2Locations,
                            arsenalSummary = "Rifle -> Laser -> Giant Tank (Ads on Upgrade)",
                            modeTagText = if (uiState.isOnline) "ONLINE READY" else "ONLINE ONLY",
                            modeTagOnline = uiState.isOnline,
                            isOnline = uiState.isOnline,
                            bestRemainingSeconds = uiState.bestChapter2RemainingSeconds,
                            clearedCount = uiState.chapter2ClearedCount,
                            badgeColor = HazardAmber,
                            buttonText = if (uiState.isOnline) stringResource(R.string.btn_start_chapter2) else "CONNECT FOR CH.2",
                            testTag = "start_chapter2_button",
                            icon = if (uiState.isOnline) Icons.Filled.Science else Icons.Filled.Lock,
                            compact = true,
                            onStart = { onStartChapter(ChapterId.CHAPTER_2) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Text(
                    text = "KABACAN OUTBREAK",
                    style = MaterialTheme.typography.displayLarge,
                    color = ToxicLime,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.setting_location),
                    style = MaterialTheme.typography.titleMedium,
                    color = HazardAmber,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(10.dp))

                ComicPanelCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = SwampCard,
                    borderColor = if (isPcView) Color(0xFF475569) else ComicInkBlack
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_outbreak_begins_3d_1796553546400),
                            contentDescription = "Kabacan Outbreak 3D hero scene",
                            modifier = if (isPcView) {
                                Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                            } else {
                                Modifier
                                    .fillMaxWidth()
                                    .height(if (isWide) 210.dp else 165.dp)
                            },
                            contentScale = ContentScale.Crop
                        )
                        Surface(
                            color = ComicInkBlack.copy(alpha = 0.88f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Place,
                                    contentDescription = null,
                                    tint = ToxicLime,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "3D Emulator View • Virtual Stick & Keymap Ready",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                if (isPcView) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = ComicInkBlack.copy(alpha = 0.90f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.5.dp, HazardGold),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Keyboard,
                                contentDescription = null,
                                tint = HazardGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = "[1] Ch.1 • [2] Ch.2 • Hold Left/Right to Steer • Auto-Fire Active",
                                style = MaterialTheme.typography.labelSmall,
                                color = HazardGold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        ChapterSelectCard(
                            chapter = ChapterId.CHAPTER_1,
                            locations = Chapter1Script.chapter1Locations,
                            arsenalSummary = "Arsenal: Auto Rifle -> Laser Rifle -> Missile Launcher",
                            modeTagText = "OFFLINE PLAY",
                            modeTagOnline = true,
                            isOnline = uiState.isOnline,
                            bestRemainingSeconds = uiState.bestRemainingSeconds,
                            clearedCount = uiState.chaptersClearedCount,
                            badgeColor = ToxicLime,
                            buttonText = stringResource(R.string.btn_start_chapter),
                            testTag = "start_chapter_button",
                            icon = Icons.Filled.DirectionsRun,
                            compact = false,
                            onStart = { onStartChapter(ChapterId.CHAPTER_1) },
                            modifier = Modifier.weight(1f)
                        )
                        ChapterSelectCard(
                            chapter = ChapterId.CHAPTER_2,
                            locations = Chapter1Script.chapter2Locations,
                            arsenalSummary = "Arsenal: Rifle -> Laser -> Giant Tank",
                            modeTagText = if (uiState.isOnline) "ONLINE READY" else "ONLINE REQUIRED",
                            modeTagOnline = uiState.isOnline,
                            isOnline = uiState.isOnline,
                            bestRemainingSeconds = uiState.bestChapter2RemainingSeconds,
                            clearedCount = uiState.chapter2ClearedCount,
                            badgeColor = HazardAmber,
                            buttonText = if (uiState.isOnline) stringResource(R.string.btn_start_chapter2) else "ONLINE REQUIRED • CH.2",
                            testTag = "start_chapter2_button",
                            icon = if (uiState.isOnline) Icons.Filled.Science else Icons.Filled.Lock,
                            compact = false,
                            onStart = { onStartChapter(ChapterId.CHAPTER_2) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    ChapterSelectCard(
                        chapter = ChapterId.CHAPTER_1,
                        locations = Chapter1Script.chapter1Locations,
                        arsenalSummary = "Arsenal: Auto Rifle -> Laser Rifle -> Missile Launcher",
                        modeTagText = "OFFLINE PLAY",
                        modeTagOnline = true,
                        isOnline = uiState.isOnline,
                        bestRemainingSeconds = uiState.bestRemainingSeconds,
                        clearedCount = uiState.chaptersClearedCount,
                        badgeColor = ToxicLime,
                        buttonText = stringResource(R.string.btn_start_chapter),
                        testTag = "start_chapter_button",
                        icon = Icons.Filled.DirectionsRun,
                        compact = false,
                        onStart = { onStartChapter(ChapterId.CHAPTER_1) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    ChapterSelectCard(
                        chapter = ChapterId.CHAPTER_2,
                        locations = Chapter1Script.chapter2Locations,
                        arsenalSummary = "Arsenal: Rifle -> Laser -> Giant Tank",
                        modeTagText = if (uiState.isOnline) "ONLINE READY" else "ONLINE REQUIRED",
                        modeTagOnline = uiState.isOnline,
                        isOnline = uiState.isOnline,
                        bestRemainingSeconds = uiState.bestChapter2RemainingSeconds,
                        clearedCount = uiState.chapter2ClearedCount,
                        badgeColor = HazardAmber,
                        buttonText = if (uiState.isOnline) stringResource(R.string.btn_start_chapter2) else "ONLINE REQUIRED • CH.2",
                        testTag = "start_chapter2_button",
                        icon = if (uiState.isOnline) Icons.Filled.Science else Icons.Filled.Lock,
                        compact = false,
                        onStart = { onStartChapter(ChapterId.CHAPTER_2) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ChapterSelectCard(
    chapter: ChapterId,
    locations: List<String>,
    arsenalSummary: String,
    modeTagText: String,
    modeTagOnline: Boolean,
    isOnline: Boolean,
    bestRemainingSeconds: Int?,
    clearedCount: Int,
    badgeColor: Color,
    buttonText: String,
    testTag: String,
    icon: ImageVector,
    compact: Boolean,
    onStart: () -> Unit,
    modifier: Modifier = Modifier
) {
    ComicPanelCard(
        modifier = modifier,
        containerColor = SwampCard,
        borderColor = badgeColor.copy(alpha = 0.45f)
    ) {
        Column(modifier = Modifier.padding(if (compact) 10.dp else 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = badgeColor,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f))
                    ) {
                        Text(
                            text = chapter.badge,
                            style = MaterialTheme.typography.labelLarge,
                            color = ComicInkBlack,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        color = if (chapter == ChapterId.CHAPTER_1) {
                            Color(0xFF052E16)
                        } else if (isOnline) {
                            Color(0xFF082F49)
                        } else {
                            Color(0xFF3B1219)
                        },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            1.dp,
                            if (chapter == ChapterId.CHAPTER_1 || modeTagOnline) {
                                ToxicLime.copy(alpha = 0.55f)
                            } else {
                                HazardAmber.copy(alpha = 0.65f)
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = when {
                                    chapter == ChapterId.CHAPTER_1 -> Icons.Filled.OfflinePin
                                    isOnline -> Icons.Filled.Wifi
                                    else -> Icons.Filled.WifiOff
                                },
                                contentDescription = modeTagText,
                                tint = if (chapter == ChapterId.CHAPTER_1 || isOnline) ToxicLime else HazardAmber,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = modeTagText,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (chapter == ChapterId.CHAPTER_1 || isOnline) ToxicLime else HazardAmber,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Timer,
                        contentDescription = null,
                        tint = HazardGold,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "%02d:00".format((chapter.totalRunSeconds / 60).toInt()),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = chapter.title,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(6.dp))

            locations.forEach { loc ->
                Row(
                    modifier = Modifier.padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(badgeColor)
                    )
                    Text(
                        text = loc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD1FAE5)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = arsenalSummary,
                style = MaterialTheme.typography.labelSmall,
                color = HazardGold,
                fontWeight = FontWeight.Bold
            )

            if (bestRemainingSeconds != null || clearedCount > 0) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = HazardGold,
                        modifier = Modifier.size(16.dp)
                    )
                    val recordLabel = bestRemainingSeconds?.let { sec ->
                        "Best Left: %02d:%02d • Cleared ${clearedCount}x".format(sec / 60, sec % 60)
                    } ?: "Cleared ${clearedCount}x"
                    Text(
                        text = recordLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = HazardGold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            ComicActionButton(
                text = buttonText,
                onClick = onStart,
                testTag = testTag,
                icon = icon,
                containerColor = badgeColor
            )
        }
    }
}
