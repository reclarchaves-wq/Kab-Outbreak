package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Chapter1Script
import com.example.model.ChapterId
import com.example.model.PrologueArt
import com.example.ui.components.ComicActionButton
import com.example.ui.components.ComicPanelCard
import com.example.ui.components.ComicSpeechBubble
import com.example.ui.components.MovingNarrationArtwork
import com.example.ui.theme.ComicInkBlack
import com.example.ui.theme.DeepJungleInk
import com.example.ui.theme.HazardAmber
import com.example.ui.theme.OsiasMaleBlue
import com.example.ui.theme.OutbreakRed
import com.example.ui.theme.SwampCard
import com.example.ui.theme.ToxicLime

@Composable
fun PrologueScreen(
    selectedChapter: ChapterId,
    panelIndex: Int,
    soundEnabled: Boolean,
    isNarrating: Boolean,
    isPcMode: Boolean,
    onReplayVoice: () -> Unit,
    onToggleSound: () -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    val panels = Chapter1Script.panelsFor(selectedChapter)
    val panel = panels[panelIndex.coerceIn(0, panels.lastIndex)]
    val isLast = panelIndex >= panels.lastIndex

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
                        Key.Enter, Key.Spacebar, Key.DirectionRight, Key.D -> {
                            onNext(); true
                        }
                        Key.DirectionLeft, Key.A -> {
                            onBack(); true
                        }
                        Key.R -> {
                            onReplayVoice(); true
                        }
                        Key.Escape -> {
                            onSkip(); true
                        }
                        else -> false
                    }
                } else false
            }
    ) {
        val isWideLandscape = maxWidth >= 600.dp && maxHeight < 520.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = if (isWideLandscape) 8.dp else 14.dp)
                .widthIn(max = if (isPcMode) 1040.dp else 780.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = SwampCard,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(2.dp, ToxicLime)
                ) {
                    Text(
                        text = "${selectedChapter.badge} STORY • ${panelIndex + 1}/${panels.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = ToxicLime,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onReplayVoice,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(SwampCard)
                            .border(1.5.dp, ToxicLime, CircleShape)
                            .testTag("replay_narration_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Replay,
                            contentDescription = "Replay voice narration",
                            tint = ToxicLime
                        )
                    }

                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(SwampCard)
                            .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                            .testTag("prologue_sound_toggle")
                    ) {
                        Icon(
                            imageVector = if (soundEnabled) {
                                Icons.AutoMirrored.Filled.VolumeUp
                            } else {
                                Icons.AutoMirrored.Filled.VolumeOff
                            },
                            contentDescription = "Toggle narration voice",
                            tint = if (soundEnabled) HazardAmber else Color(0xFF94A3B8)
                        )
                    }

                    TextButton(
                        onClick = onSkip,
                        modifier = Modifier.testTag("skip_prologue_button")
                    ) {
                        Text(
                            text = stringResource(R.string.btn_skip_prologue),
                            style = MaterialTheme.typography.labelLarge,
                            color = HazardAmber
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (isWideLandscape) 6.dp else 12.dp))

            AnimatedContent(
                targetState = panel,
                label = "prologue_panel_anim"
            ) { currentPanel ->
                val artRes = when (currentPanel.art) {
                    PrologueArt.DR_USAHIN -> R.drawable.img_dr_usahin_3d_1796553532162
                    PrologueArt.LAB_EXPLOSION -> R.drawable.img_lab_explosion_3d_1796553546094
                    PrologueArt.OUTBREAK_BEGINS -> R.drawable.img_outbreak_begins_3d_1796553546400
                    PrologueArt.SCHOOL_GATE -> R.drawable.img_outbreak_begins_3d_1796553546400
                    PrologueArt.LAB_EXTERIOR -> R.drawable.img_dr_usahin_3d_1796553532162
                    PrologueArt.CH2_MARKET -> R.drawable.ch2_kabacan_market_1797696376666
                    PrologueArt.CH2_MARA_LITO -> R.drawable.ch2_mara_lito_fever_1797696374923
                    PrologueArt.CH2_FIRST_WHISPERS -> R.drawable.ch2_first_whispers_1797696376540
                }
                val speakerColor = when (currentPanel.speaker) {
                    "OSIAS" -> OsiasMaleBlue
                    "TEACHER" -> ToxicLime
                    else -> OutbreakRed
                }

                if (isWideLandscape) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(0.50f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = currentPanel.title,
                                style = MaterialTheme.typography.headlineLarge,
                                color = HazardAmber
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            ComicPanelCard(
                                modifier = Modifier.fillMaxWidth(),
                                containerColor = SwampCard
                            ) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    MovingNarrationArtwork(
                                        artRes = artRes,
                                        artType = currentPanel.art,
                                        contentDescription = currentPanel.sceneTag,
                                        panelSeed = panelIndex,
                                        isNarrating = isNarrating,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(16f / 9f)
                                    )
                                    Surface(
                                        color = ToxicLime,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(8.dp)
                                    ) {
                                        Text(
                                            text = currentPanel.sceneTag,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ComicInkBlack,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    if (isNarrating) {
                                        Surface(
                                            color = OutbreakRed.copy(alpha = 0.92f),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)),
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.GraphicEq,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = "SCARY VOICE NARRATING...",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(0.50f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ComicSpeechBubble(
                                speaker = currentPanel.speaker,
                                text = currentPanel.narration,
                                speakerColor = speakerColor,
                                subNote = "${selectedChapter.badge}: ${selectedChapter.title}"
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                panels.indices.forEach { idx ->
                                    Box(
                                        modifier = Modifier
                                            .height(10.dp)
                                            .padding(horizontal = 2.dp)
                                            .clip(CircleShape)
                                            .background(if (idx == panelIndex) ToxicLime else Color(0xFF335240))
                                            .let {
                                                if (idx == panelIndex) it.padding(horizontal = 14.dp) else it.padding(horizontal = 5.dp)
                                            }
                                    )
                                }
                            }

                            ComicActionButton(
                                text = if (isLast) stringResource(R.string.btn_continue_select) else stringResource(R.string.btn_next_panel),
                                onClick = onNext,
                                testTag = "prologue_next_button",
                                icon = Icons.AutoMirrored.Filled.ArrowForward,
                                containerColor = if (isLast) ToxicLime else HazardAmber
                            )

                            if (isPcMode) {
                                Text(
                                    text = "PC KEYS: [SPACE / ENTER] Next  •  [R] Replay Voice  •  [ESC] Skip",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                        }
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = currentPanel.title,
                            style = MaterialTheme.typography.displayMedium,
                            color = HazardAmber
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        ComicPanelCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = SwampCard
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                MovingNarrationArtwork(
                                    artRes = artRes,
                                    artType = currentPanel.art,
                                    contentDescription = currentPanel.sceneTag,
                                    panelSeed = panelIndex,
                                    isNarrating = isNarrating,
                                    modifier = if (isPcMode) {
                                        Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(16f / 9f)
                                    } else {
                                        Modifier
                                            .fillMaxWidth()
                                            .height(250.dp)
                                    }
                                )
                                Surface(
                                    color = ToxicLime,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = currentPanel.sceneTag,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ComicInkBlack,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }

                                if (isNarrating) {
                                    Surface(
                                        color = OutbreakRed.copy(alpha = 0.92f),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)),
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.GraphicEq,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "SCARY VOICE NARRATING...",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        ComicSpeechBubble(
                            speaker = currentPanel.speaker,
                            text = currentPanel.narration,
                            speakerColor = speakerColor,
                            subNote = "${selectedChapter.badge}: ${selectedChapter.title}"
                        )
                    }
                }
            }

            if (!isWideLandscape) {
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    panels.indices.forEach { idx ->
                        Box(
                            modifier = Modifier
                                .height(10.dp)
                                .padding(horizontal = 2.dp)
                                .clip(CircleShape)
                                .background(if (idx == panelIndex) ToxicLime else Color(0xFF335240))
                                .let {
                                    if (idx == panelIndex) it.padding(horizontal = 14.dp) else it.padding(horizontal = 5.dp)
                                }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                ComicActionButton(
                    text = if (isLast) stringResource(R.string.btn_continue_select) else stringResource(R.string.btn_next_panel),
                    onClick = onNext,
                    testTag = "prologue_next_button",
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    containerColor = if (isLast) ToxicLime else HazardAmber
                )

                if (isPcMode) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "PC KEYS: [SPACE / ENTER] Next  •  [R] Replay Voice  •  [ESC] Skip",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF94A3B8)
                    )
                }
            }
        }
    }
}
