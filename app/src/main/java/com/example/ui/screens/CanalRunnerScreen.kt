package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TabletAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ChapterId
import com.example.model.CharacterChoice
import com.example.model.DisplayLayoutMode
import com.example.model.GameUiState
import com.example.model.WeaponType
import com.example.ui.components.CartoonWorldCanvas
import com.example.ui.components.ComicActionButton
import com.example.ui.components.ComicPanelCard
import com.example.ui.components.ComicSpeechBubble
import com.example.ui.components.KabacanRouteProgressBar
import com.example.ui.theme.ComicInkBlack
import com.example.ui.theme.DeepJungleInk
import com.example.ui.theme.HazardAmber
import com.example.ui.theme.HazardGold
import com.example.ui.theme.OsiasFemalePurple
import com.example.ui.theme.OsiasMaleBlue
import com.example.ui.theme.OutbreakRed
import com.example.ui.theme.SwampCard
import com.example.ui.theme.ToxicLime
import kotlin.math.abs
import kotlin.math.hypot

@Composable
fun CanalRunnerScreen(
    uiState: GameUiState,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onMoveHorizontal: (Float) -> Unit,
    onSetLane: (Int) -> Unit,
    onSetSprinting: (Boolean) -> Unit,
    onDodge: () -> Unit,
    onStrikeOrFire: () -> Unit,
    onSealValve: () -> Unit,
    onCycleLayoutMode: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onReturnToTitle: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        if (uiState.isPaused) {
            onResume()
        } else {
            onPause()
        }
    }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    val charAccent = if (uiState.selectedCharacter == CharacterChoice.OSIAS_MALE) {
        OsiasMaleBlue
    } else {
        OsiasFemalePurple
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(DeepJungleInk)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                when (event.type) {
                    KeyEventType.KeyDown -> {
                        when (event.key) {
                            Key.A, Key.DirectionLeft -> {
                                onMoveLeft(); true
                            }
                            Key.D, Key.DirectionRight -> {
                                onMoveRight(); true
                            }
                            Key.W, Key.DirectionUp, Key.ShiftLeft, Key.ShiftRight -> {
                                onSetSprinting(true); true
                            }
                            Key.Spacebar -> {
                                onDodge(); true
                            }
                            Key.F, Key.J, Key.Enter -> {
                                onStrikeOrFire(); true
                            }
                            Key.E -> {
                                onSealValve(); true
                            }
                            Key.Escape, Key.P -> {
                                if (uiState.isPaused) onResume() else onPause(); true
                            }
                            else -> false
                        }
                    }
                    KeyEventType.KeyUp -> {
                        when (event.key) {
                            Key.W, Key.DirectionUp, Key.ShiftLeft, Key.ShiftRight -> {
                                onSetSprinting(false); true
                            }
                            else -> false
                        }
                    }
                    else -> false
                }
            }
    ) {
        val isPcView = uiState.layoutMode == DisplayLayoutMode.PC
        val isTabletView = uiState.layoutMode == DisplayLayoutMode.TABLET
        val isWideScreen = maxWidth >= 640.dp

        // Full-Screen Elevated 3D Chase-Camera Viewport
        CartoonWorldCanvas(
            uiState = uiState,
            onMoveHorizontal = onMoveHorizontal,
            onSwipeUpDodge = onDodge,
            onTapLane = onSetLane,
            onTapFire = onStrikeOrFire,
            modifier = Modifier.fillMaxSize()
        )

        if (isPcView) {
            // Subtle PC tactical aiming reticle along upper road horizon
            Icon(
                imageVector = Icons.Filled.GpsFixed,
                contentDescription = null,
                tint = ToxicLime.copy(alpha = 0.34f),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 74.dp)
                    .size(22.dp)
            )
        }

        // Translucent Floating Top HUD Overlay (Options/Pause + Telemetry + Route Bar)
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Top-Left Translucent "Options" / Pause Pill + Wave Chip
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = onPause,
                        color = Color(0xFF0A101A).copy(alpha = 0.62f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("pause_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Pause,
                                contentDescription = stringResource(R.string.btn_pause),
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Options",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color(0xFFF8FAFC),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (isWideScreen) {
                        Surface(
                            color = Color(0xFF0A101A).copy(alpha = 0.56f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ToxicLime.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = "${uiState.selectedChapter.badge} • Wave #${uiState.nextWaveNumber} (${uiState.secondsToNextWave.toInt().coerceAtLeast(1)}s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = ToxicLime,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // Top-Center Route Bar on Wide Screens
                if (isWideScreen) {
                    Surface(
                        color = Color(0xFF0A101A).copy(alpha = 0.54f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 10.dp)
                    ) {
                        KabacanRouteProgressBar(
                            progressFraction = uiState.progressFraction,
                            landmarkLabel = uiState.currentLandmarkLabel,
                            accentColor = charAccent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                // Top-Right Translucent Timer, Hearts, & Weapon Telemetry Pill
                Surface(
                    color = Color(0xFF0A101A).copy(alpha = 0.62f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = if (uiState.remainingSeconds < 60f) {
                                OutbreakRed.copy(alpha = 0.88f)
                            } else {
                                Color(0xFF0F172A).copy(alpha = 0.80f)
                            },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(
                                1.dp,
                                if (uiState.remainingSeconds < 60f) Color.White.copy(alpha = 0.5f) else HazardAmber.copy(alpha = 0.65f)
                            )
                        ) {
                            Text(
                                text = uiState.formattedTimer,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (uiState.remainingSeconds < 60f) Color.White else HazardGold,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                                    .testTag("countdown_timer")
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (i in 1..uiState.maxHearts) {
                                Icon(
                                    imageVector = if (i <= uiState.hearts) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = "Health heart",
                                    tint = if (i <= uiState.hearts) OutbreakRed else Color(0xFF64748B),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Surface(
                            color = when {
                                uiState.equippedWeapon?.isTank == true -> ToxicLime
                                uiState.equippedWeapon != null -> HazardAmber
                                else -> Color(0xFF1E293B).copy(alpha = 0.88f)
                            },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                        ) {
                            val weaponText = uiState.equippedWeapon?.let {
                                "${it.shortLabel} (${uiState.weaponUsesLeft})"
                            } ?: "UNARMED"
                            Text(
                                text = weaponText,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (uiState.equippedWeapon != null) ComicInkBlack else Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Compact Floating Route & Wave Glass Strip on Portrait / Narrow Screens
            if (!isWideScreen) {
                Surface(
                    color = Color(0xFF0A101A).copy(alpha = 0.54f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${uiState.selectedChapter.badge} • Wave #${uiState.nextWaveNumber} (${uiState.secondsToNextWave.toInt().coerceAtLeast(1)}s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = ToxicLime,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (uiState.isSprinting) "SPRINTING" else "STAMINA ${(uiState.stamina * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (uiState.isSprinting) HazardGold else Color(0xFFCBD5E1),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        KabacanRouteProgressBar(
                            progressFraction = uiState.progressFraction,
                            landmarkLabel = uiState.currentLandmarkLabel,
                            accentColor = charAccent
                        )
                    }
                }
            }
        }

        // Floating Story & Combat Callout Speech Banner
        AnimatedVisibility(
            visible = uiState.activeBanner != null,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(
                    top = if (isWideScreen) 66.dp else 118.dp,
                    start = 16.dp,
                    end = 16.dp
                )
                .widthIn(max = 520.dp)
        ) {
            uiState.activeBanner?.let { banner ->
                ComicSpeechBubble(
                    speaker = banner.speaker,
                    text = banner.line,
                    speakerColor = if (banner.speaker == "OSIAS") charAccent else HazardAmber,
                    subNote = banner.subNote
                )
            }
        }

        // Chapter 2 Final Lab Containment Valve Climax Button
        if (uiState.isValveEncounterActive) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(
                        bottom = 156.dp,
                        start = 24.dp,
                        end = 24.dp
                    )
                    .widthIn(max = 340.dp)
            ) {
                ComicActionButton(
                    text = if (isPcView) {
                        "SEAL VALVE (${uiState.valveSealTaps}/5) [E]"
                    } else {
                        "SEAL VALVE (${uiState.valveSealTaps}/5)"
                    },
                    onClick = onSealValve,
                    testTag = "seal_valve_button",
                    icon = Icons.Filled.Build,
                    containerColor = OutbreakRed,
                    contentColor = Color.White
                )
            }
        }

        // Realistic Emulator & Touch Controls Overlay:
        // Bottom-Left Translucent 3D Virtual Joystick + Bottom-Right 3 Glossy Action Orbs
        val joystickSize = when {
            isPcView && isWideScreen -> 136.dp
            isTabletView && isWideScreen -> 138.dp
            else -> 122.dp
        }
        val orbSize = when {
            isPcView && isWideScreen -> 70.dp
            isTabletView && isWideScreen -> 70.dp
            else -> 64.dp
        }

        if (isPcView && isWideScreen) {
            val tiers = if (uiState.selectedChapter == ChapterId.CHAPTER_1) {
                listOf(WeaponType.IRON_BAR, WeaponType.PISTOL, WeaponType.RIFLE)
            } else {
                listOf(WeaponType.MERALS_CROSSBOW, WeaponType.BAZOOKA, WeaponType.TANK)
            }
            Surface(
                color = Color(0xFF0A101A).copy(alpha = 0.56f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tiers.forEachIndexed { idx, tier ->
                        val active = uiState.equippedWeapon == tier
                        Surface(
                            color = if (active) HazardAmber else Color(0xFF1E293B).copy(alpha = 0.72f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(
                                width = if (active) 1.2.dp else 0.8.dp,
                                color = if (active) Color.White else Color.White.copy(alpha = 0.14f)
                            )
                        ) {
                            Text(
                                text = "${idx + 1}. ${tier.shortLabel}" + if (active) " (${uiState.weaponUsesLeft})" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) ComicInkBlack else Color(0xFFCBD5E1),
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = null,
                        tint = ToxicLime,
                        modifier = Modifier.size(14.dp)
                    )
                    Box(
                        modifier = Modifier
                            .width(54.dp)
                            .height(7.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0F172A))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(uiState.stamina.coerceIn(0.02f, 1f))
                                .height(7.dp)
                                .clip(CircleShape)
                                .background(if (uiState.isSprinting) HazardGold else ToxicLime)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            // Bottom-Left: Translucent 3D Virtual Joystick + Compact Lane Nudge Chips
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(contentAlignment = Alignment.BottomCenter) {
                    VirtualThumbstickPad(
                        size = joystickSize,
                        isSprinting = uiState.isSprinting,
                        onMoveHorizontal = onMoveHorizontal,
                        onSetSprinting = onSetSprinting
                    )
                    if (isPcView) {
                        EmulatorKeymapTag(
                            text = "A / D",
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    TranslucentSteerChip(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Move left lane",
                        onClick = onMoveLeft,
                        testTag = "lane_left_button"
                    )
                    TranslucentSteerChip(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Move right lane",
                        onClick = onMoveRight,
                        testTag = "lane_right_button"
                    )
                }
            }

            // Bottom-Right: 3 Translucent Glowing Circular Action Orbs (Red Strike, Blue Dodge, Amber Sprint)
            val clusterWidth = orbSize * 2.52f
            val clusterHeight = orbSize * 2.26f
            Box(
                modifier = Modifier.size(width = clusterWidth, height = clusterHeight)
            ) {
                // Top-Right Red Orb: Strike / Fire
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 4.dp)
                ) {
                    GlowingActionOrb(
                        size = orbSize,
                        coreColor = Color(0xFFEF4444),
                        edgeColor = Color(0xFF991B1B),
                        icon = Icons.Filled.GpsFixed,
                        label = if (uiState.equippedWeapon?.isRanged == true) "FIRE" else "HIT",
                        contentDescription = "Fire weapon or strike",
                        onClick = onStrikeOrFire,
                        testTag = "strike_button"
                    )
                    if (isPcView) {
                        EmulatorKeymapTag(
                            text = "F",
                            modifier = Modifier.align(Alignment.TopEnd)
                        )
                    }
                }

                // Lower-Left Blue-Cyan Orb: Dodge (Upward Arrow / Tomb Raider Roll)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(bottom = 6.dp)
                ) {
                    GlowingActionOrb(
                        size = orbSize,
                        coreColor = Color(0xFF38BDF8),
                        edgeColor = Color(0xFF1D4ED8),
                        icon = Icons.Filled.ArrowUpward,
                        label = "DODGE",
                        contentDescription = "Dodge hazard or zombie",
                        onClick = onDodge,
                        testTag = "dodge_button"
                    )
                    if (isPcView) {
                        EmulatorKeymapTag(
                            text = "SPC",
                            modifier = Modifier.align(Alignment.TopStart)
                        )
                    }
                }

                // Lower-Right Amber-Gold Orb: Hold Sprint
                Box(modifier = Modifier.align(Alignment.BottomEnd)) {
                    GlowingHoldOrb(
                        size = orbSize,
                        coreColor = if (uiState.isSprinting) HazardGold else Color(0xFFF59E0B),
                        edgeColor = Color(0xFF92400E),
                        icon = Icons.Filled.DirectionsRun,
                        label = if (uiState.isSprinting) "MAX" else "RUN",
                        contentDescription = "Hold to sprint",
                        isActive = uiState.isSprinting,
                        onPressChanged = onSetSprinting,
                        testTag = "sprint_button"
                    )
                    if (isPcView) {
                        EmulatorKeymapTag(
                            text = "W",
                            modifier = Modifier.align(Alignment.TopEnd)
                        )
                    }
                }
            }
        }

        if (uiState.isPaused) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                ComicPanelCard(
                    modifier = Modifier.widthIn(max = 420.dp),
                    containerColor = SwampCard
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "RUN PAUSED",
                            style = MaterialTheme.typography.displaySmall,
                            color = HazardAmber
                        )
                        Text(
                            text = "${uiState.currentLandmarkLabel} • ${uiState.formattedTimer} left",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White
                        )
                        ComicActionButton(
                            text = stringResource(R.string.btn_resume),
                            onClick = onResume,
                            testTag = "resume_button",
                            icon = Icons.Filled.PlayArrow,
                            containerColor = ToxicLime
                        )
                        ComicActionButton(
                            text = "VIEW: ${uiState.layoutMode.label}",
                            onClick = onCycleLayoutMode,
                            testTag = "pause_layout_toggle",
                            icon = if (uiState.layoutMode == DisplayLayoutMode.PC) {
                                Icons.Filled.Computer
                            } else {
                                Icons.Filled.TabletAndroid
                            },
                            containerColor = Color(0xFF93C5FD)
                        )
                        ComicActionButton(
                            text = stringResource(R.string.btn_restart),
                            onClick = onRestart,
                            testTag = "restart_from_pause_button",
                            icon = Icons.Filled.Refresh,
                            containerColor = HazardAmber
                        )
                        ComicActionButton(
                            text = stringResource(R.string.btn_title_menu),
                            onClick = onReturnToTitle,
                            testTag = "title_from_pause_button",
                            containerColor = Color(0xFFCBD5E1)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VirtualThumbstickPad(
    size: Dp,
    isSprinting: Boolean,
    onMoveHorizontal: (Float) -> Unit,
    onSetSprinting: (Boolean) -> Unit
) {
    val density = LocalDensity.current
    val maxRadiusPx = remember(size, density) { with(density) { (size * 0.34f).toPx() } }
    var thumbOffset by remember { mutableStateOf(Offset.Zero) }
    var joystickSprintHeld by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .size(size)
            .pointerInput(maxRadiusPx) {
                detectDragGestures(
                    onDragStart = {
                        joystickSprintHeld = false
                    },
                    onDragEnd = {
                        thumbOffset = Offset.Zero
                        if (joystickSprintHeld) {
                            joystickSprintHeld = false
                            onSetSprinting(false)
                        }
                    },
                    onDragCancel = {
                        thumbOffset = Offset.Zero
                        if (joystickSprintHeld) {
                            joystickSprintHeld = false
                            onSetSprinting(false)
                        }
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val raw = thumbOffset + dragAmount
                        val dist = hypot(raw.x, raw.y)
                        val clamped = if (dist > maxRadiusPx && dist > 0.001f) {
                            Offset(raw.x * (maxRadiusPx / dist), raw.y * (maxRadiusPx / dist))
                        } else {
                            raw
                        }
                        thumbOffset = clamped

                        val steerDelta = dragAmount.x / (maxRadiusPx * 0.88f)
                        if (abs(steerDelta) > 0.004f) {
                            onMoveHorizontal(steerDelta)
                        }

                        val forwardPush = clamped.y < -maxRadiusPx * 0.45f
                        if (forwardPush && !joystickSprintHeld) {
                            joystickSprintHeld = true
                            onSetSprinting(true)
                        } else if (!forwardPush && joystickSprintHeld) {
                            joystickSprintHeld = false
                            onSetSprinting(false)
                        }
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val outerR = this.size.minDimension / 2f

            // Dark translucent outer joystick well
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF0B1018).copy(alpha = 0.72f),
                        Color(0xFF1E293B).copy(alpha = 0.46f),
                        Color(0xFF0F172A).copy(alpha = 0.30f)
                    ),
                    center = center,
                    radius = outerR
                ),
                radius = outerR,
                center = center
            )

            // Outer glowing ring & subtle inner guide ring
            drawCircle(
                color = if (isSprinting) HazardGold.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.22f),
                radius = outerR - 2f,
                center = center,
                style = Stroke(width = 2.2f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.10f),
                radius = outerR * 0.56f,
                center = center,
                style = Stroke(width = 1.5f)
            )

            // Inner glowing green 3D thumb puck
            val puckCenter = center + thumbOffset
            val puckR = outerR * 0.33f
            drawCircle(
                color = Color(0xFF65A30D).copy(alpha = 0.34f),
                radius = puckR * 1.28f,
                center = puckCenter
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFA3E635),
                        Color(0xFF4D7C0F),
                        Color(0xFF1A2E05)
                    ),
                    center = puckCenter - Offset(puckR * 0.26f, puckR * 0.28f),
                    radius = puckR * 1.15f
                ),
                radius = puckR,
                center = puckCenter
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.45f),
                radius = puckR,
                center = puckCenter,
                style = Stroke(width = 1.8f)
            )
        }
    }
}

@Composable
private fun TranslucentSteerChip(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        color = Color(0xFF0A101A).copy(alpha = 0.52f),
        shape = CircleShape,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color.White.copy(alpha = 0.90f),
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun GlowingActionOrb(
    size: Dp,
    coreColor: Color,
    edgeColor: Color,
    icon: ImageVector,
    label: String,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(size)
            .shadow(elevation = 8.dp, shape = CircleShape, ambientColor = coreColor, spotColor = coreColor)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = Color.White),
                onClick = onClick
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        OrbGlassCanvas(
            coreColor = coreColor,
            edgeColor = edgeColor,
            isActive = false
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(size * 0.44f)
            )
            Text(
                text = label,
                fontSize = 9.sp,
                lineHeight = 10.sp,
                color = Color.White.copy(alpha = 0.92f),
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun GlowingHoldOrb(
    size: Dp,
    coreColor: Color,
    edgeColor: Color,
    icon: ImageVector,
    label: String,
    contentDescription: String,
    isActive: Boolean,
    onPressChanged: (Boolean) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .shadow(elevation = 8.dp, shape = CircleShape, ambientColor = coreColor, spotColor = coreColor)
            .clip(CircleShape)
            .testTag(testTag)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onPressChanged(true)
                        tryAwaitRelease()
                        onPressChanged(false)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        OrbGlassCanvas(
            coreColor = coreColor,
            edgeColor = edgeColor,
            isActive = isActive
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(size * 0.44f)
            )
            Text(
                text = label,
                fontSize = 9.sp,
                lineHeight = 10.sp,
                color = Color.White.copy(alpha = 0.94f),
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun OrbGlassCanvas(
    coreColor: Color,
    edgeColor: Color,
    isActive: Boolean
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val r = this.size.minDimension / 2f

        // Outer luminous aura
        drawCircle(
            color = coreColor.copy(alpha = if (isActive) 0.45f else 0.25f),
            radius = r,
            center = center
        )

        // Translucent 3D glass sphere body
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    coreColor.copy(alpha = 0.90f),
                    edgeColor.copy(alpha = 0.80f),
                    edgeColor.copy(alpha = 0.65f)
                ),
                center = center - Offset(r * 0.22f, r * 0.24f),
                radius = r * 1.15f
            ),
            radius = r * 0.94f,
            center = center
        )

        // Top-left glossy specular crescent sheen
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.48f),
                    Color.White.copy(alpha = 0.0f)
                ),
                center = center - Offset(r * 0.28f, r * 0.34f),
                radius = r * 0.48f
            ),
            radius = r * 0.48f,
            center = center - Offset(r * 0.28f, r * 0.34f)
        )

        // Rim highlight
        drawCircle(
            color = Color.White.copy(alpha = if (isActive) 0.85f else 0.50f),
            radius = r * 0.94f,
            center = center,
            style = Stroke(width = if (isActive) 3.2f else 2.0f)
        )
    }
}

@Composable
private fun EmulatorKeymapTag(
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xD9050A14),
        shape = RoundedCornerShape(5.dp),
        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Text(
            text = text,
            fontSize = 8.sp,
            lineHeight = 9.sp,
            color = Color(0xFFE2E8F0),
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
        )
    }
}
