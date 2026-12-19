package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Shield
import androidx.compose.foundation.focusable
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ChapterId
import com.example.model.CharacterChoice
import com.example.ui.components.ComicActionButton
import com.example.ui.components.ComicPanelCard
import com.example.ui.components.ComicSpeechBubble
import com.example.ui.theme.ComicInkBlack
import com.example.ui.theme.DeepJungleInk
import com.example.ui.theme.HazardAmber
import com.example.ui.theme.OsiasFemaleRed
import com.example.ui.theme.OsiasMaleBlue
import com.example.ui.theme.SwampCard
import com.example.ui.theme.SwampCardElevated
import com.example.ui.theme.ToxicLime

@Composable
fun CharacterSelectScreen(
    selectedChapter: ChapterId,
    selectedCharacter: CharacterChoice,
    isPcMode: Boolean,
    onSelectCharacter: (CharacterChoice) -> Unit,
    onBeginRun: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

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
                        Key.One, Key.A, Key.DirectionLeft -> {
                            onSelectCharacter(CharacterChoice.OSIAS_MALE); true
                        }
                        Key.Two, Key.D, Key.DirectionRight -> {
                            onSelectCharacter(CharacterChoice.OSIAS_FEMALE); true
                        }
                        Key.Enter, Key.Spacebar -> {
                            onBeginRun(); true
                        }
                        Key.Escape -> {
                            onBack(); true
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
                .widthIn(max = if (isPcMode) 1040.dp else 760.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.select_title),
                style = if (isWideLandscape) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.displayMedium,
                color = ToxicLime
            )
            Text(
                text = "${selectedChapter.badge} • ${selectedChapter.subtitle}",
                style = MaterialTheme.typography.labelLarge,
                color = HazardAmber
            )

            Spacer(modifier = Modifier.height(if (isWideLandscape) 8.dp else 14.dp))

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val sideBySide = maxWidth >= 560.dp
                if (sideBySide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CharacterChoiceCard(
                            choice = CharacterChoice.OSIAS_MALE,
                            imageRes = R.drawable.img_osias_male_realistic_1797051199636,
                            accentColor = OsiasMaleBlue,
                            isSelected = selectedCharacter == CharacterChoice.OSIAS_MALE,
                            onClick = { onSelectCharacter(CharacterChoice.OSIAS_MALE) },
                            modifier = Modifier.weight(1f)
                        )
                        CharacterChoiceCard(
                            choice = CharacterChoice.OSIAS_FEMALE,
                            imageRes = R.drawable.osias_female_plain_palda_1797075406972,
                            accentColor = OsiasFemaleRed,
                            isSelected = selectedCharacter == CharacterChoice.OSIAS_FEMALE,
                            onClick = { onSelectCharacter(CharacterChoice.OSIAS_FEMALE) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CharacterChoiceCard(
                            choice = CharacterChoice.OSIAS_MALE,
                            imageRes = R.drawable.img_osias_male_realistic_1797051199636,
                            accentColor = OsiasMaleBlue,
                            isSelected = selectedCharacter == CharacterChoice.OSIAS_MALE,
                            onClick = { onSelectCharacter(CharacterChoice.OSIAS_MALE) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        CharacterChoiceCard(
                            choice = CharacterChoice.OSIAS_FEMALE,
                            imageRes = R.drawable.osias_female_plain_palda_1797075406972,
                            accentColor = OsiasFemaleRed,
                            isSelected = selectedCharacter == CharacterChoice.OSIAS_FEMALE,
                            onClick = { onSelectCharacter(CharacterChoice.OSIAS_FEMALE) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (isWideLandscape) 10.dp else 16.dp))

            val speakerColor = if (selectedCharacter == CharacterChoice.OSIAS_MALE) {
                OsiasMaleBlue
            } else {
                OsiasFemaleRed
            }

            val quote = when (selectedChapter) {
                ChapterId.CHAPTER_1 -> stringResource(R.string.osias_quote)
                ChapterId.CHAPTER_2 -> stringResource(R.string.osias_quote_ch2)
                ChapterId.CHAPTER_3 -> stringResource(R.string.osias_quote_ch3)
                ChapterId.CHAPTER_4 -> stringResource(R.string.osias_quote_ch4)
                ChapterId.CHAPTER_5 -> stringResource(R.string.osias_quote_ch5)
            }
            val runButtonLabel = when (selectedChapter) {
                ChapterId.CHAPTER_1 -> stringResource(R.string.btn_begin_run)
                ChapterId.CHAPTER_2 -> "BEGIN 1-MIN DEFENSE"
                else -> "BEGIN ${selectedChapter.badge} RUN"
            }
            val runButtonIcon = if (selectedChapter == ChapterId.CHAPTER_2) {
                Icons.Filled.Shield
            } else {
                Icons.Filled.DirectionsRun
            }

            if (isWideLandscape) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(0.60f)) {
                        ComicSpeechBubble(
                            speaker = "OSIAS (PLAYER)",
                            text = quote,
                            speakerColor = speakerColor,
                            subNote = selectedCharacter.displayName
                        )
                    }
                    Column(
                        modifier = Modifier.weight(0.40f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ComicActionButton(
                            text = runButtonLabel,
                            onClick = onBeginRun,
                            testTag = "begin_run_button",
                            icon = runButtonIcon,
                            containerColor = if (selectedChapter == ChapterId.CHAPTER_1) ToxicLime else HazardAmber
                        )
                        if (isPcMode) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "[1/A] Male • [2/D] Female • [ENTER] Go",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF94A3B8)
                            )
                        }
                    }
                }
            } else {
                ComicSpeechBubble(
                    speaker = "OSIAS (PLAYER)",
                    text = quote,
                    speakerColor = speakerColor,
                    subNote = selectedCharacter.displayName
                )

                Spacer(modifier = Modifier.height(18.dp))

                ComicActionButton(
                    text = runButtonLabel,
                    onClick = onBeginRun,
                    testTag = "begin_run_button",
                    icon = runButtonIcon,
                    containerColor = if (selectedChapter == ChapterId.CHAPTER_1) ToxicLime else HazardAmber
                )

                if (isPcMode) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "PC KEYS: [1 / A] Osias (Male)  •  [2 / D] Osias (Female)  •  [ENTER] Begin",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF94A3B8)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun CharacterChoiceCard(
    choice: CharacterChoice,
    imageRes: Int,
    accentColor: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tag = if (choice == CharacterChoice.OSIAS_MALE) "select_osias_male" else "select_osias_female"

    ComicPanelCard(
        modifier = modifier
            .testTag(tag)
            .clickable(onClick = onClick),
        containerColor = if (isSelected) SwampCardElevated else SwampCard,
        borderColor = if (isSelected) accentColor else Color.White.copy(alpha = 0.16f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                Image(
                    painter = painterResource(id = imageRes),
                    contentDescription = choice.displayName,
                    modifier = Modifier
                        .size(width = 96.dp, height = 128.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(2.dp, accentColor, RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.Center
                )
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Selected",
                        tint = ToxicLime,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(ComicInkBlack)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Surface(
                    color = accentColor,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                ) {
                    Text(
                        text = choice.displayName,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = choice.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = choice.perkLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = HazardAmber,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}
