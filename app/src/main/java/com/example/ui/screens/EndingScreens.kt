package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ChapterId
import com.example.model.GameUiState
import com.example.model.PrologueArt
import com.example.ui.components.ComicActionButton
import com.example.ui.components.ComicPanelCard
import com.example.ui.components.ComicSpeechBubble
import com.example.ui.components.MovingNarrationArtwork
import com.example.ui.theme.ComicInkBlack
import com.example.ui.theme.DeepJungleInk
import com.example.ui.theme.HazardAmber
import com.example.ui.theme.HazardGold
import com.example.ui.theme.OutbreakRed
import com.example.ui.theme.SwampCard
import com.example.ui.theme.ToxicEmerald
import com.example.ui.theme.ToxicLime

@Composable
fun VictoryGateScreen(
    uiState: GameUiState,
    onContinueToCleared: () -> Unit,
    onReturnToTitle: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onReturnToTitle)
    val chapter = uiState.selectedChapter
    val sceneSubtitle = when (chapter) {
        ChapterId.CHAPTER_1 -> "FINAL SCENE • MAPANAO STREET"
        ChapterId.CHAPTER_2 -> "CHAPTER 2 • THE FIRST WHISPERS"
        ChapterId.CHAPTER_3 -> "CHAPTER 3 • THE SPREAD"
        ChapterId.CHAPTER_4 -> "CHAPTER 4 • THE LOCKDOWN"
        ChapterId.CHAPTER_5 -> "FINAL CHAPTER • HOPE AND HEALING"
    }
    val sceneHeadline = when (chapter) {
        ChapterId.CHAPTER_1 -> "THE SCHOOL GATE"
        ChapterId.CHAPTER_2 -> "WHISPERS IN KABACAN"
        ChapterId.CHAPTER_3 -> "SAMPLES COLLECTED"
        ChapterId.CHAPTER_4 -> "UNITED IN LOCKDOWN"
        ChapterId.CHAPTER_5 -> "HOPE & HEALING 💚"
    }
    val sceneNarrative = when (chapter) {
        ChapterId.CHAPTER_1 -> "You turn onto Mapanao Street. The big metal gate of Kabzat National High School creaks open just enough for you to slip inside. Surviving teachers pull you in and lock the gate behind you."
        ChapterId.CHAPTER_2 -> "You alert the barangay health workers as unusual fevers spread from Kabacan Market to nearby farms and schools. Quiet whispers are traveling fast between neighbors."
        ChapterId.CHAPTER_3 -> "Despite empty streets and overwhelmed supplies at the rural health unit, the provincial health team secures blood and swab samples and urges every family to stay safe."
        ChapterId.CHAPTER_4 -> "Past the lockdown checkpoints, barangay officials deliver rice and hygiene kits while front-liners and neighbors rally together with hot meals and medicine."
        ChapterId.CHAPTER_5 -> "After weeks of quarantine, cases fall and Kabacan reopens safely. Mara smiles on her porch watching her grandchildren play as the sun sets over the green hills of Kabacan."
    }
    val quoteSpeaker = if (chapter == ChapterId.CHAPTER_1) "TEACHER" else "NARRATOR"
    val quoteText = when (chapter) {
        ChapterId.CHAPTER_1 -> stringResource(R.string.teacher_quote)
        ChapterId.CHAPTER_2 -> "\"There is something going around.\" No one knew then how quickly those whispers would grow into fear."
        ChapterId.CHAPTER_3 -> "Provincial health officers urged frequent handwashing, covering coughs, and keeping safe distance."
        ChapterId.CHAPTER_4 -> "Despite the fear, ordinary citizens stepped forward to deliver hot meals and medicine to neighbors."
        ChapterId.CHAPTER_5 -> "No matter what hardship might come, the people of Kabacan would face it — together. THE END 💚"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF060A14), Color(0xFF0F192D), Color(0xFF1A1E2E))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp)
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                color = HazardGold,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
            ) {
                Text(
                    text = sceneSubtitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = ComicInkBlack,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = sceneHeadline,
                style = MaterialTheme.typography.displayMedium,
                color = ToxicLime,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(14.dp))

            ComicPanelCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = SwampCard
            ) {
                MovingNarrationArtwork(
                    artRes = if (chapter == ChapterId.CHAPTER_1 || chapter == ChapterId.CHAPTER_5) {
                        R.drawable.img_kabzat_school_gate_realistic_1797051200965
                    } else {
                        R.drawable.img_outbreak_begins_3d_1796553546400
                    },
                    artType = if (chapter == ChapterId.CHAPTER_1 || chapter == ChapterId.CHAPTER_5) {
                        PrologueArt.SCHOOL_GATE
                    } else {
                        PrologueArt.OUTBREAK_BEGINS
                    },
                    contentDescription = sceneHeadline,
                    panelSeed = chapter.number,
                    isNarrating = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(225.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = sceneNarrative,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(14.dp))

            ComicSpeechBubble(
                speaker = quoteSpeaker,
                text = quoteText,
                speakerColor = if (chapter == ChapterId.CHAPTER_1 || chapter == ChapterId.CHAPTER_5) ToxicLime else HazardAmber,
                subNote = "Time Left: ${uiState.formattedTimer}"
            )

            Spacer(modifier = Modifier.height(22.dp))

            ComicActionButton(
                text = "${chapter.badge} COMPLETE",
                onClick = onContinueToCleared,
                testTag = "continue_cleared_button",
                icon = Icons.AutoMirrored.Filled.ArrowForward,
                containerColor = HazardAmber
            )
        }
    }
}

@Composable
fun ChapterClearedScreen(
    uiState: GameUiState,
    onContinueToNextChapter: () -> Unit,
    onPlayAgain: () -> Unit,
    onReturnToTitle: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onReturnToTitle)
    val chapter = uiState.selectedChapter
    val isCh1 = chapter == ChapterId.CHAPTER_1
    val nextChapter = chapter.nextChapter()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF060A14), Color(0xFF0E1729), Color(0xFF091B24))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp)
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "Chapter Cleared",
                tint = ToxicLime,
                modifier = Modifier.size(64.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "${chapter.badge} CLEARED",
                style = MaterialTheme.typography.displayLarge,
                color = ToxicLime,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(14.dp))

            ComicPanelCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = SwampCard
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "${chapter.badge} REPORT — ${uiState.selectedCharacter.displayName}",
                        style = MaterialTheme.typography.labelLarge,
                        color = HazardAmber
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatBadge(
                            label = "TIME LEFT",
                            value = uiState.formattedTimer,
                            modifier = Modifier.weight(1f)
                        )
                        StatBadge(
                            label = "INFECTED HIT",
                            value = "${uiState.zombiesDefeated}",
                            modifier = Modifier.weight(1f)
                        )
                        StatBadge(
                            label = if (isCh1) "SUPPLIES" else "DODGED",
                            value = "${if (isCh1) uiState.weaponsCollected else uiState.hazardsDodged}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val epilogueText = when (chapter) {
                ChapterId.CHAPTER_1 -> stringResource(R.string.chapter_cleared_epilogue)
                ChapterId.CHAPTER_2 -> stringResource(R.string.chapter2_cleared_epilogue)
                ChapterId.CHAPTER_3 -> stringResource(R.string.chapter3_cleared_epilogue)
                ChapterId.CHAPTER_4 -> stringResource(R.string.chapter4_cleared_epilogue)
                ChapterId.CHAPTER_5 -> stringResource(R.string.chapter5_cleared_epilogue)
            }

            ComicSpeechBubble(
                speaker = "EPILOGUE",
                text = epilogueText,
                speakerColor = if (chapter == ChapterId.CHAPTER_5) ToxicLime else HazardAmber,
                subNote = chapter.title
            )

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                color = Color(0xFF0A111F),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, ToxicLime.copy(alpha = 0.65f))
            ) {
                Text(
                    text = if (nextChapter != null) {
                        "NEXT: ${nextChapter.badge} — ${nextChapter.title}"
                    } else {
                        stringResource(R.string.the_end_badge)
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = HazardGold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            if (nextChapter != null) {
                ComicActionButton(
                    text = if (uiState.isOnline) {
                        "CONTINUE TO ${nextChapter.badge}"
                    } else {
                        "CONNECT ONLINE FOR ${nextChapter.badge}"
                    },
                    onClick = onContinueToNextChapter,
                    testTag = "continue_next_chapter_button",
                    icon = if (uiState.isOnline) Icons.Filled.Science else Icons.Filled.Lock,
                    containerColor = HazardAmber
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            ComicActionButton(
                text = "REPLAY ${uiState.selectedChapter.badge}",
                onClick = onPlayAgain,
                testTag = "play_again_button",
                icon = Icons.Filled.Refresh,
                containerColor = ToxicLime
            )

            Spacer(modifier = Modifier.height(12.dp))

            ComicActionButton(
                text = stringResource(R.string.btn_title_menu),
                onClick = onReturnToTitle,
                testTag = "cleared_home_button",
                icon = Icons.Filled.Home,
                containerColor = Color(0xFFE2E8F0)
            )
        }
    }
}

@Composable
fun DefeatScreen(
    uiState: GameUiState,
    onRetry: () -> Unit,
    onReturnToTitle: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onReturnToTitle)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF060807), Color(0xFF1A0909), Color(0xFF0A0D0B))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 28.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = "Outbreak Defeat",
                tint = OutbreakRed,
                modifier = Modifier.size(68.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.defeat_title),
                style = MaterialTheme.typography.displayMedium,
                color = OutbreakRed,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            ComicSpeechBubble(
                speaker = "NARRATOR",
                text = stringResource(R.string.defeat_narrator),
                speakerColor = OutbreakRed,
                subNote = "${(uiState.progressFraction * 100).toInt()}% of ${uiState.selectedChapter.badge}"
            )

            if (uiState.defeatReason.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = uiState.defeatReason,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFCBD5E1),
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            ComicActionButton(
                text = "RETRY ${uiState.selectedChapter.badge}",
                onClick = onRetry,
                testTag = "retry_run_button",
                icon = Icons.Filled.Refresh,
                containerColor = HazardAmber
            )

            Spacer(modifier = Modifier.height(12.dp))

            ComicActionButton(
                text = stringResource(R.string.btn_title_menu),
                onClick = onReturnToTitle,
                testTag = "defeat_home_button",
                icon = Icons.Filled.Home,
                containerColor = Color(0xFFE2E8F0)
            )
        }
    }
}

@Composable
private fun StatBadge(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = DeepJungleInk,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.5.dp, ToxicEmerald)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = ToxicLime
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFCBD5E1),
                fontWeight = FontWeight.Bold
            )
        }
    }
}
