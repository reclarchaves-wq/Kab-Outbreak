package com.example.ui.components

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.WeaponUpgradeAdState
import com.example.ui.theme.ComicInkBlack
import com.example.ui.theme.DeepJungleInk
import com.example.ui.theme.HazardAmber
import com.example.ui.theme.HazardGold
import com.example.ui.theme.OutbreakRed
import com.example.ui.theme.SwampCard
import com.example.ui.theme.ToxicEmerald
import com.example.ui.theme.ToxicLime
import kotlinx.coroutines.delay

@Composable
fun OnlineRequiredOverlay(
    chapterBadge: String,
    isOnline: Boolean,
    isMidOnlineRun: Boolean,
    onRetryConnection: () -> Unit,
    onOpenInternetSettings: () -> Unit,
    onPlayChapter1Offline: () -> Unit,
    onDismissOrReturnTitle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.82f))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        ComicPanelCard(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth(),
            containerColor = SwampCard,
            borderColor = if (isOnline) ToxicLime else HazardAmber
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = if (isOnline) ToxicLime else HazardAmber,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isOnline) Icons.Filled.Wifi else Icons.Filled.WifiOff,
                            contentDescription = null,
                            tint = ComicInkBlack,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isOnline) "CONNECTION RESTORED" else "ONLINE REQUIRED • $chapterBadge",
                            style = MaterialTheme.typography.labelLarge,
                            color = ComicInkBlack,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(
                            if (isOnline) ToxicLime.copy(alpha = 0.16f) else OutbreakRed.copy(alpha = 0.18f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isOnline) Icons.Filled.CheckCircle else Icons.Filled.CloudOff,
                        contentDescription = if (isOnline) "Online" else "Offline",
                        tint = if (isOnline) ToxicLime else HazardAmber,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Text(
                    text = if (isOnline) "READY TO CONTINUE $chapterBadge" else "CONNECT TO CONTINUE $chapterBadge",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Chapter 1 is 100% playable offline anytime. Continuing into Chapters 2–5 requires an active internet connection.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFD1FAE5),
                    textAlign = TextAlign.Center
                )

                Surface(
                    color = DeepJungleInk,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isOnline) ToxicLime.copy(alpha = 0.6f) else OutbreakRed.copy(alpha = 0.65f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(if (isOnline) ToxicLime else OutbreakRed)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = if (isOnline) "STATUS: ONLINE • READY" else "STATUS: OFFLINE • NO INTERNET",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isOnline) ToxicLime else HazardAmber,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                ComicActionButton(
                    text = if (isOnline) "CONTINUE $chapterBadge" else "RETRY CONNECTION",
                    onClick = onRetryConnection,
                    testTag = "retry_chapter2_connection_button",
                    icon = if (isOnline) Icons.Filled.PlayArrow else Icons.Filled.Refresh,
                    containerColor = if (isOnline) ToxicLime else HazardGold
                )

                ComicActionButton(
                    text = "INTERNET SETTINGS",
                    onClick = onOpenInternetSettings,
                    testTag = "open_internet_settings_button",
                    icon = Icons.Filled.Settings,
                    containerColor = Color(0xFF93C5FD)
                )

                if (!isMidOnlineRun) {
                    ComicActionButton(
                        text = "PLAY CHAPTER 1 (OFFLINE)",
                        onClick = onPlayChapter1Offline,
                        testTag = "play_chapter1_offline_button",
                        icon = Icons.Filled.DirectionsRun,
                        containerColor = ToxicEmerald,
                        contentColor = Color.White
                    )
                }

                TextButton(
                    onClick = onDismissOrReturnTitle,
                    modifier = Modifier.testTag("dismiss_online_dialog_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isMidOnlineRun) {
                            Icon(
                                imageVector = Icons.Filled.Home,
                                contentDescription = null,
                                tint = Color(0xFFCBD5E1),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = if (isMidOnlineRun) "RETURN TO TITLE" else "CLOSE",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WeaponUpgradeAdOverlay(
    adState: WeaponUpgradeAdState,
    isOnline: Boolean,
    onClaimUpgrade: () -> Unit,
    modifier: Modifier = Modifier
) {
    var secondsRemaining by remember(adState.id) { mutableIntStateOf(5) }

    LaunchedEffect(adState.id, adState.showInAppFallback) {
        if (adState.showInAppFallback) {
            secondsRemaining = 5
            while (secondsRemaining > 0) {
                delay(1000L)
                secondsRemaining--
            }
        }
    }

    val weapon = adState.weapon
    val accentColor = when {
        weapon.isTank -> ToxicLime
        weapon.isLaser -> Color(0xFF38BDF8)
        weapon.isExplosive -> HazardAmber
        else -> HazardGold
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.90f))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        if (!adState.showInAppFallback) {
            ComicPanelCard(
                modifier = Modifier.widthIn(max = 380.dp),
                containerColor = SwampCard,
                borderColor = accentColor
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "LOADING WEAPON UPGRADE AD...",
                        style = MaterialTheme.typography.titleMedium,
                        color = accentColor,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = accentColor,
                        trackColor = DeepJungleInk
                    )
                    Text(
                        text = "Unlocking ${weapon.label}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                }
            }
        } else {
            ComicPanelCard(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth(),
                containerColor = Color(0xFF0B1220),
                borderColor = accentColor
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = HazardGold,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (isOnline) "SPONSORED AD BREAK" else "OFFLINE PROMO AD",
                                style = MaterialTheme.typography.labelSmall,
                                color = ComicInkBlack,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }

                        Surface(
                            color = if (secondsRemaining > 0) Color(0xFF1E293B) else ToxicLime,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = if (secondsRemaining > 0) {
                                    "REWARD IN ${secondsRemaining}s"
                                } else {
                                    "REWARD READY"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (secondsRemaining > 0) Color.White else ComicInkBlack,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Sponsored Ad Card Showcase
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color(0xFF111C33), Color(0xFF0A1424))
                                    )
                                )
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(accentColor.copy(alpha = 0.20f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when {
                                        weapon.isTank -> Icons.Filled.Security
                                        weapon.isLaser -> Icons.Filled.Bolt
                                        weapon.isExplosive -> Icons.Filled.RocketLaunch
                                        else -> Icons.Filled.LocalFireDepartment
                                    },
                                    contentDescription = weapon.label,
                                    tint = accentColor,
                                    modifier = Modifier.size(36.dp)
                                )
                            }

                            Text(
                                text = "KABACAN ARMORY SUPPLY DROP",
                                style = MaterialTheme.typography.labelMedium,
                                color = accentColor,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = weapon.label.uppercase(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = when {
                                    weapon.isTank -> "Full-road armored hull crushes zombies on contact & fires explosive shells."
                                    weapon.isLaser -> "High-speed auto-firing plasma beam deals heavy piercing damage."
                                    weapon.isExplosive -> "Auto-launching high-explosive missiles clear entire infected packs."
                                    else -> "Rapid automatic combat rounds keep zombies back."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFCBD5E1),
                                textAlign = TextAlign.Center
                            )

                            LinearProgressIndicator(
                                progress = { (5 - secondsRemaining) / 5f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                color = accentColor,
                                trackColor = Color(0xFF1E293B)
                            )
                        }
                    }

                    ComicActionButton(
                        text = if (secondsRemaining > 0) {
                            "WAIT ${secondsRemaining}s TO CLAIM ${weapon.shortLabel}"
                        } else {
                            "CLAIM ${weapon.shortLabel} & CONTINUE"
                        },
                        onClick = {
                            if (secondsRemaining <= 0) {
                                onClaimUpgrade()
                            }
                        },
                        enabled = secondsRemaining <= 0,
                        testTag = "claim_upgrade_ad_button",
                        icon = Icons.Filled.PlayArrow,
                        containerColor = if (secondsRemaining <= 0) ToxicLime else Color(0xFF475569),
                        contentColor = if (secondsRemaining <= 0) ComicInkBlack else Color(0xFFCBD5E1)
                    )
                }
            }
        }
    }
}
