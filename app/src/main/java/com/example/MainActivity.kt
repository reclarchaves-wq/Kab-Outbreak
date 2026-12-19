package com.example

import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.ChapterId
import com.example.model.DisplayLayoutMode
import com.example.model.GameScreen
import com.example.ui.components.OnlineRequiredOverlay
import com.example.ui.components.WeaponUpgradeAdOverlay
import com.example.ui.screens.CanalRunnerScreen
import com.example.ui.screens.ChapterClearedScreen
import com.example.ui.screens.CharacterSelectScreen
import com.example.ui.screens.DefeatScreen
import com.example.ui.screens.MunicipalDefenseScreen
import com.example.ui.screens.PrologueScreen
import com.example.ui.screens.TitleScreen
import com.example.ui.screens.VictoryGateScreen
import com.example.ui.theme.ComicInkBlack
import com.example.ui.theme.DeepJungleInk
import com.example.ui.theme.HazardGold
import com.example.ui.theme.KabacanOutbreakTheme
import com.example.ui.theme.ToxicLime
import com.example.viewmodel.GameViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KabacanOutbreakTheme {
                val viewModel: GameViewModel = viewModel()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val isNarrating by viewModel.isNarrating.collectAsStateWithLifecycle()
                val isEmulatorMode = uiState.layoutMode == DisplayLayoutMode.PC
                val context = LocalContext.current
                val activity = context as? Activity
                var forceLandscape by remember { mutableStateOf(false) }

                LaunchedEffect(uiState.activeUpgradeAd?.id) {
                    if (uiState.activeUpgradeAd != null) {
                        viewModel.presentWeaponUpgradeAd(activity)
                    }
                }

                LaunchedEffect(uiState.layoutMode, forceLandscape) {
                    activity?.requestedOrientation = when {
                        forceLandscape -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        uiState.layoutMode == DisplayLayoutMode.MOBILE -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                        else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    }
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = if (isEmulatorMode) Color(0xFF04070D) else DeepJungleInk,
                    contentWindowInsets = WindowInsets.safeDrawing
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .let { mod ->
                                if (isEmulatorMode) {
                                    mod
                                        .padding(horizontal = 4.dp, vertical = 3.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color(0xFF070B14))
                                        .border(
                                            width = 2.dp,
                                            brush = Brush.verticalGradient(
                                                colors = listOf(Color(0xFF475569), Color(0xFF1E293B), Color(0xFF334155))
                                            ),
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                } else {
                                    mod
                                }
                            }
                    ) {
                        if (isEmulatorMode) {
                            RealisticEmulatorBar(
                                activeMode = uiState.layoutMode,
                                soundEnabled = uiState.soundEnabled,
                                isLandscape = forceLandscape,
                                onToggleLandscape = { forceLandscape = !forceLandscape },
                                onSelectMode = viewModel::setLayoutMode,
                                onToggleSound = viewModel::toggleSound
                            )
                        }

                        AnimatedContent(
                            targetState = uiState.currentScreen,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            label = "kabacan_screen_nav"
                        ) { screen ->
                            when (screen) {
                                GameScreen.TITLE -> TitleScreen(
                                    uiState = uiState,
                                    onStartChapter = viewModel::startChapter,
                                    onOpenMunicipalDefense = viewModel::openMunicipalDefense,
                                    onSelectLayoutMode = viewModel::setLayoutMode,
                                    onToggleSound = viewModel::toggleSound
                                )
                                GameScreen.PROLOGUE -> PrologueScreen(
                                    selectedChapter = uiState.selectedChapter,
                                    panelIndex = uiState.prologueIndex,
                                    soundEnabled = uiState.soundEnabled,
                                    isNarrating = isNarrating,
                                    isPcMode = isEmulatorMode,
                                    onReplayVoice = viewModel::replayPrologueNarration,
                                    onToggleSound = viewModel::toggleSound,
                                    onNext = viewModel::nextProloguePanel,
                                    onBack = viewModel::previousProloguePanel,
                                    onSkip = viewModel::skipPrologue
                                )
                                GameScreen.CHARACTER_SELECT -> CharacterSelectScreen(
                                    selectedChapter = uiState.selectedChapter,
                                    selectedCharacter = uiState.selectedCharacter,
                                    isPcMode = isEmulatorMode,
                                    onSelectCharacter = viewModel::selectCharacter,
                                    onBeginRun = viewModel::startChapterRun,
                                    onBack = viewModel::backFromCharacterSelect
                                )
                                GameScreen.PLAYING -> CanalRunnerScreen(
                                    uiState = uiState,
                                    onMoveLeft = viewModel::moveLaneLeft,
                                    onMoveRight = viewModel::moveLaneRight,
                                    onMoveHorizontal = viewModel::movePlayerHorizontal,
                                    onHoldSteerDirection = viewModel::setHoldSteerDirection,
                                    onSetLane = viewModel::setLane,
                                    onSetSprinting = viewModel::setSprinting,
                                    onDodge = viewModel::triggerDodge,
                                    onStrikeOrFire = viewModel::triggerStrikeOrFire,
                                    onCycleLayoutMode = viewModel::cycleLayoutMode,
                                    onPause = viewModel::pauseGame,
                                    onResume = viewModel::resumeGame,
                                    onRestart = viewModel::startChapterRun,
                                    onReturnToTitle = viewModel::returnToTitle
                                )
                                GameScreen.MUNICIPAL_DEFENSE -> MunicipalDefenseScreen(
                                    initialCharacter = uiState.selectedCharacter,
                                    soundEnabled = uiState.soundEnabled,
                                    onToggleSound = viewModel::toggleSound,
                                    onPlaySoundCue = viewModel::playDefenseSound,
                                    onBack = viewModel::returnToTitle,
                                    isChapter2Mode = uiState.selectedChapter == ChapterId.CHAPTER_2,
                                    onSelectCharacter = viewModel::selectCharacter,
                                    onChapter2Victory = viewModel::completeChapter2Defense
                                )
                                GameScreen.VICTORY_GATE -> VictoryGateScreen(
                                    uiState = uiState,
                                    onContinueToCleared = viewModel::proceedToChapterCleared,
                                    onReturnToTitle = viewModel::returnToTitle
                                )
                                GameScreen.CHAPTER_CLEARED -> ChapterClearedScreen(
                                    uiState = uiState,
                                    onContinueToNextChapter = viewModel::continueToNextChapter,
                                    onPlayAgain = viewModel::startChapterRun,
                                    onReturnToTitle = viewModel::returnToTitle
                                )
                                GameScreen.DEFEAT -> DefeatScreen(
                                    uiState = uiState,
                                    onRetry = viewModel::startChapterRun,
                                    onReturnToTitle = viewModel::returnToTitle
                                )
                            }
                        }
                    }

                        uiState.activeUpgradeAd?.let { upgradeAd ->
                            WeaponUpgradeAdOverlay(
                                adState = upgradeAd,
                                isOnline = uiState.isOnline,
                                onClaimUpgrade = viewModel::completeWeaponUpgradeAd
                            )
                        }

                        if (uiState.showOnlineRequiredDialog) {
                            val isMidOnline = uiState.currentScreen == GameScreen.PLAYING &&
                                uiState.selectedChapter.requiresOnline
                            val targetBadge = uiState.pendingOnlineAction?.chapter?.badge
                                ?: uiState.selectedChapter.badge
                            OnlineRequiredOverlay(
                                chapterBadge = targetBadge,
                                isOnline = uiState.isOnline,
                                isMidOnlineRun = isMidOnline,
                                onRetryConnection = viewModel::retryConnectionForChapter,
                                onOpenInternetSettings = {
                                    val panelIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                        Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
                                    } else {
                                        Intent(Settings.ACTION_WIFI_SETTINGS)
                                    }
                                    runCatching { context.startActivity(panelIntent) }
                                        .onFailure {
                                            runCatching {
                                                context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS))
                                            }
                                        }
                                },
                                onPlayChapter1Offline = viewModel::playChapter1Offline,
                                onDismissOrReturnTitle = {
                                    if (isMidOnline) {
                                        viewModel.dismissOnlineRequiredDialog()
                                        viewModel.returnToTitle()
                                    } else {
                                        viewModel.dismissOnlineRequiredDialog()
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RealisticEmulatorBar(
    activeMode: DisplayLayoutMode,
    soundEnabled: Boolean,
    isLandscape: Boolean,
    onToggleLandscape: () -> Unit,
    onSelectMode: (DisplayLayoutMode) -> Unit,
    onToggleSound: () -> Unit
) {
    var clockText by remember {
        mutableStateOf(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()))
    }
    LaunchedEffect(Unit) {
        while (true) {
            clockText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            delay(15_000L)
        }
    }

    Surface(
        color = Color(0xFF0A0F1A),
        modifier = Modifier
            .fillMaxWidth()
            .border(width = 0.75.dp, color = Color.White.copy(alpha = 0.08f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color(0xFF070B14), Color(0xFF111A2C), Color(0xFF070B14))
                    )
                )
                .padding(horizontal = 6.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Realistic Emulator Engine & Live 60 FPS Indicator
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.SportsEsports,
                    contentDescription = null,
                    tint = ToxicLime,
                    modifier = Modifier.size(14.dp)
                )
                Surface(
                    color = Color(0xFF052E16),
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(0.8.dp, ToxicLime.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(ToxicLime)
                        )
                        Text(
                            text = "60 FPS",
                            style = MaterialTheme.typography.labelSmall,
                            color = ToxicLime,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "100%",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFCBD5E1),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.Filled.BatteryFull,
                        contentDescription = "Battery 100%",
                        tint = ToxicLime,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = clockText,
                        style = MaterialTheme.typography.labelSmall,
                        color = HazardGold,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            // Right: View Mode Switcher + Screen Rotate + Audio Toggle
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DisplayLayoutMode.entries.forEach { mode ->
                    val selected = activeMode == mode
                    val shortName = when (mode) {
                        DisplayLayoutMode.PC -> "EMU"
                        DisplayLayoutMode.TABLET -> "TAB"
                        DisplayLayoutMode.MOBILE -> "MOB"
                    }
                    Surface(
                        color = if (selected) ToxicLime else Color(0xFF1E293B),
                        shape = RoundedCornerShape(5.dp),
                        border = BorderStroke(
                            0.8.dp,
                            if (selected) Color.White.copy(alpha = 0.4f) else Color(0xFF334155)
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .clickable { onSelectMode(mode) }
                            .testTag("window_mode_chip_${mode.name.lowercase()}")
                    ) {
                        Text(
                            text = shortName,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) ComicInkBlack else Color(0xFFCBD5E1),
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onToggleLandscape,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(if (isLandscape) HazardGold.copy(alpha = 0.22f) else Color(0xFF1E293B))
                        .testTag("emulator_rotate_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ScreenRotation,
                        contentDescription = "Rotate emulator screen",
                        tint = if (isLandscape) HazardGold else Color(0xFFCBD5E1),
                        modifier = Modifier.size(13.dp)
                    )
                }

                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1E293B))
                        .testTag("pc_window_sound_toggle")
                ) {
                    Icon(
                        imageVector = if (soundEnabled) {
                            Icons.AutoMirrored.Filled.VolumeUp
                        } else {
                            Icons.AutoMirrored.Filled.VolumeOff
                        },
                        contentDescription = if (soundEnabled) "Mute sound" else "Enable sound",
                        tint = ToxicLime,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}
