package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TabletAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CharacterChoice
import com.example.model.DisplayLayoutMode
import com.example.model.GameUiState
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

@Composable
fun CanalRunnerScreen(
    uiState: GameUiState,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onMoveHorizontal: (Float) -> Unit,
    onHoldSteerDirection: (Float) -> Unit,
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
        if (uiState.activeUpgradeAd != null || uiState.showOnlineRequiredDialog) return@BackHandler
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
                                onHoldSteerDirection(-1f); true
                            }
                            Key.D, Key.DirectionRight -> {
                                onHoldSteerDirection(1f); true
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
                                if (uiState.activeUpgradeAd == null && !uiState.showOnlineRequiredDialog) {
                                    if (uiState.isPaused) onResume() else onPause()
                                }
                                true
                            }
                            else -> false
                        }
                    }
                    KeyEventType.KeyUp -> {
                        when (event.key) {
                            Key.A, Key.DirectionLeft, Key.D, Key.DirectionRight -> {
                                onHoldSteerDirection(0f); true
                            }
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
        val isWideScreen = maxWidth >= 640.dp

        // Full-Screen Elevated 3D Chase-Camera Viewport (Long-Press Left/Right Navigation & Auto-Fire)
        CartoonWorldCanvas(
            uiState = uiState,
            onMoveHorizontal = onMoveHorizontal,
            onHoldSteerDirection = onHoldSteerDirection,
            onSwipeUpDodge = onDodge,
            onTapLane = onSetLane,
            onTapFire = onStrikeOrFire,
            modifier = Modifier.fillMaxSize()
        )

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
                        color = Color(0x99060911),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.22f)),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("pause_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Pause,
                                contentDescription = stringResource(R.string.btn_pause),
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Options",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color(0xFFF8FAFC),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }

                    if (isWideScreen) {
                        Surface(
                            color = Color(0x99060911),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.9.dp, ToxicLime.copy(alpha = 0.50f))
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
                        color = Color(0x99060911),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.14f)),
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

                // Top-Right Translucent Timer, Hearts, & (on wide screens) Auto-Fire Weapon Pill
                Surface(
                    color = Color(0x99060911),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.18f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = if (uiState.remainingSeconds < 60f) {
                                OutbreakRed.copy(alpha = 0.88f)
                            } else {
                                Color(0xFF0F172A).copy(alpha = 0.82f)
                            },
                            shape = RoundedCornerShape(7.dp),
                            border = BorderStroke(
                                0.9.dp,
                                if (uiState.remainingSeconds < 60f) Color.White.copy(alpha = 0.5f) else HazardAmber.copy(alpha = 0.65f)
                            )
                        ) {
                            Text(
                                text = uiState.formattedTimer,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (uiState.remainingSeconds < 60f) Color.White else HazardGold,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                modifier = Modifier
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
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
                                    modifier = Modifier.size(if (isWideScreen) 16.dp else 14.dp)
                                )
                            }
                        }

                        if (isWideScreen) {
                            Surface(
                                color = when {
                                    uiState.equippedWeapon?.isTank == true -> ToxicLime
                                    uiState.equippedWeapon?.isLaser == true -> Color(0xFF38BDF8)
                                    uiState.equippedWeapon != null -> HazardAmber
                                    else -> Color(0xFF1E293B).copy(alpha = 0.88f)
                                },
                                shape = RoundedCornerShape(7.dp),
                                border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.22f))
                            ) {
                                val weaponText = uiState.equippedWeapon?.let {
                                    "${it.shortLabel} • AUTO"
                                } ?: "AUTO"
                                Text(
                                    text = weaponText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (uiState.equippedWeapon != null) ComicInkBlack else Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Compact Floating Route, Wave & Auto-Weapon Glass Strip on Portrait / Narrow Screens
            if (!isWideScreen) {
                Surface(
                    color = Color(0x99060911),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Wave #${uiState.nextWaveNumber} (${uiState.secondsToNextWave.toInt().coerceAtLeast(1)}s) • Hold L/R Steer",
                                style = MaterialTheme.typography.labelSmall,
                                color = ToxicLime,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                color = when {
                                    uiState.equippedWeapon?.isTank == true -> ToxicLime
                                    uiState.equippedWeapon?.isLaser == true -> Color(0xFF38BDF8)
                                    uiState.equippedWeapon != null -> HazardAmber
                                    else -> Color(0xFF1E293B).copy(alpha = 0.88f)
                                },
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f))
                            ) {
                                val weaponText = uiState.equippedWeapon?.let {
                                    "${it.shortLabel} • AUTO"
                                } ?: "AUTO"
                                Text(
                                    text = weaponText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (uiState.equippedWeapon != null) ComicInkBlack else Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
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
                        bottom = 36.dp,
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

        if (uiState.isPaused && uiState.activeUpgradeAd == null && !uiState.showOnlineRequiredDialog) {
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
