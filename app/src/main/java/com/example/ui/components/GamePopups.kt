package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ads.ActiveTestAdOverlay
import com.example.ads.AdPlacementType
import com.example.ads.UnityAdsConfig
import com.example.data.PlayerProfile
import com.example.game.model.BoosterPricing
import com.example.game.model.BoosterType
import com.example.game.model.BubbleSkin
import com.example.game.model.CannonSkin
import com.example.game.model.GameTheme
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldPositive
import com.example.ui.theme.LuminousAqua
import com.example.ui.theme.MutedSkyText
import com.example.ui.theme.PanelBorderGlow
import com.example.ui.theme.PanelNavy
import com.example.ui.theme.PanelNavyLight
import com.example.ui.theme.SoftWhite
import com.example.ui.theme.WarmGold
import com.example.ui.theme.formatGameNumber
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.roundToInt

@Composable
fun GamePopupContainer(
    title: String,
    onDismiss: (() -> Unit)? = null,
    accentBrush: Brush = Brush.horizontalGradient(listOf(LuminousAqua, Color(0xFF4F88FF))),
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xAA030A24))
            .clickable(enabled = onDismiss != null, onClick = { onDismiss?.invoke() }),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 28.dp)
                .widthIn(max = 376.dp)
                .fillMaxWidth()
                .shadow(18.dp, RoundedCornerShape(28.dp), ambientColor = Color(0xCC010618))
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.verticalGradient(listOf(PanelNavyLight, PanelNavy, Color(0xFF0A1A48)))
                )
                .border(
                    width = 2.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(PanelBorderGlow.copy(alpha = 0.9f), Color(0x552256B8))
                    ),
                    shape = RoundedCornerShape(28.dp)
                )
                .clickable(enabled = false) {}
                .padding(18.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .clip(RoundedCornerShape(50))
                            .background(accentBrush)
                            .padding(horizontal = 20.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = DeepNavy,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            )
                        )
                    }
                    if (onDismiss != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(0x55203E8C))
                                .border(1.2.dp, Color(0x8884C4FF), CircleShape)
                                .clickable(role = Role.Button, onClick = onDismiss)
                                .testTag("popup_close_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_close),
                                tint = SoftWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                content()
            }
        }
    }
}

@Composable
fun GlossyCapsuleButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    topColor: Color = Color(0xFF42E68A),
    bottomColor: Color = Color(0xFF139E4C),
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.96f else 1f,
        animationSpec = tween(80),
        label = "capsuleScale"
    )
    val pressOffsetY by animateDpAsState(
        targetValue = if (isPressed && enabled) 2.dp else 0.dp,
        animationSpec = tween(80),
        label = "capsuleOffsetY"
    )
    val lipHeight = if (isPressed && enabled) 2.dp else 4.dp
    val lipColor = if (enabled) lerp(bottomColor, Color.Black, 0.36f) else Color(0xFF151C30)
    val brush = if (enabled) {
        Brush.verticalGradient(listOf(topColor, bottomColor))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF3E4D74), Color(0xFF232E4D)))
    }

    Box(
        modifier = modifier
            .height(52.dp)
            .scale(scale)
            .offset(y = pressOffsetY)
            .shadow(if (enabled && !isPressed) 8.dp else 2.dp, RoundedCornerShape(50))
            .clip(RoundedCornerShape(50))
            .background(lipColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(bottom = lipHeight)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(50))
                .background(brush)
                .border(
                    width = 1.4.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (enabled) 0.45f else 0.14f),
                            Color.Transparent
                        )
                    ),
                    shape = RoundedCornerShape(50)
                )
                .padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = SoftWhite,
                    modifier = Modifier.size(21.dp)
                )
                Spacer(modifier = Modifier.width(7.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(
                    color = SoftWhite,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    letterSpacing = 0.25.sp
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
fun PausePopup(
    soundEnabled: Boolean,
    musicEnabled: Boolean,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onOpenLevels: () -> Unit,
    onGoHome: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: (Boolean) -> Unit
) {
    GamePopupContainer(
        title = stringResource(R.string.title_paused),
        onDismiss = onResume
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickAudioChip(
                icon = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                label = if (soundEnabled) "Sound: ON" else "Sound: OFF",
                active = soundEnabled,
                onClick = onToggleSound,
                modifier = Modifier
                    .weight(1f)
                    .testTag("pause_sfx_toggle")
            )
            QuickAudioChip(
                icon = if (musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                label = if (musicEnabled) "Music: ON" else "Music: OFF",
                active = musicEnabled,
                onClick = { onToggleMusic(!musicEnabled) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("pause_music_toggle")
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        GlossyCapsuleButton(
            text = stringResource(R.string.action_resume),
            icon = Icons.Rounded.PlayArrow,
            onClick = onResume,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("resume_button")
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GlossyCapsuleButton(
                text = stringResource(R.string.action_restart),
                icon = Icons.Rounded.Refresh,
                topColor = Color(0xFF40A8FF),
                bottomColor = Color(0xFF1656D6),
                onClick = onRestart,
                modifier = Modifier
                    .weight(1f)
                    .testTag("restart_button")
            )
            GlossyCapsuleButton(
                text = stringResource(R.string.action_levels),
                icon = Icons.Rounded.GridView,
                topColor = Color(0xFF9F66FF),
                bottomColor = Color(0xFF5D2AD4),
                onClick = onOpenLevels,
                modifier = Modifier
                    .weight(1f)
                    .testTag("levels_button")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        GlossyCapsuleButton(
            text = stringResource(R.string.action_home),
            icon = Icons.Rounded.Home,
            topColor = Color(0xFF3E5998),
            bottomColor = Color(0xFF1F3268),
            onClick = onGoHome,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_button")
        )
    }
}

@Composable
private fun QuickAudioChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF0A1438))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(bottom = 3.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(18.dp))
                .background(if (active) Color(0xFF1F3E8F) else Color(0xFF17254E))
                .border(1.4.dp, if (active) EmeraldPositive.copy(alpha = 0.7f) else Color(0x447594C8), RoundedCornerShape(18.dp))
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (active) EmeraldPositive else MutedSkyText,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = if (active) SoftWhite else MutedSkyText,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
fun SettingsPopup(
    profile: PlayerProfile,
    onToggleSound: () -> Unit,
    onToggleMusic: (Boolean) -> Unit,
    onChangeMusicVolume: (Float) -> Unit,
    onChangeSfxVolume: (Float) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onToggleColorBlind: (Boolean) -> Unit,
    onResetProgress: () -> Unit,
    onDismiss: () -> Unit
) {
    var confirmReset by remember { mutableStateOf(false) }

    GamePopupContainer(
        title = stringResource(R.string.title_settings),
        onDismiss = onDismiss
    ) {
        // Sound Effects Toggle + Volume Slider
        SettingToggleWithVolume(
            label = stringResource(R.string.setting_sound),
            checked = profile.soundEnabled,
            volume = profile.sfxVolume,
            onCheckedChange = { onToggleSound() },
            onVolumeChange = onChangeSfxVolume,
            tag = "setting_sound_switch"
        )

        // Music Toggle + Volume Slider
        SettingToggleWithVolume(
            label = stringResource(R.string.setting_music),
            checked = profile.musicEnabled,
            volume = profile.musicVolume,
            onCheckedChange = onToggleMusic,
            onVolumeChange = onChangeMusicVolume,
            tag = "setting_music_switch"
        )

        SettingToggleRow(
            label = stringResource(R.string.setting_vibration),
            checked = profile.vibrationEnabled,
            onCheckedChange = onToggleVibration,
            tag = "setting_vibration_switch"
        )

        SettingToggleRow(
            label = stringResource(R.string.setting_colorblind),
            checked = profile.colorBlindSymbols,
            onCheckedChange = onToggleColorBlind,
            tag = "setting_colorblind_switch"
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Unity Ads SDK status readout
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0x44102352))
                .border(1.dp, CyanGlow.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Unity Ads SDK",
                style = MaterialTheme.typography.labelLarge.copy(color = MutedSkyText)
            )
            Text(
                text = if (UnityAdsConfig.TEST_MODE) {
                    "Test Mode · ID ${UnityAdsConfig.ANDROID_GAME_ID}"
                } else {
                    "Live · ID ${UnityAdsConfig.ANDROID_GAME_ID}"
                },
                style = MaterialTheme.typography.labelMedium.copy(
                    color = if (UnityAdsConfig.TEST_MODE) WarmGold else EmeraldPositive,
                    fontWeight = FontWeight.Bold
                )
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Safe 2-step Reset Progress
        if (!confirmReset) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(CoralDanger.copy(alpha = 0.16f))
                    .border(1.dp, CoralDanger.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    .clickable(role = Role.Button) { confirmReset = true }
                    .testTag("setting_reset_request"),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = CoralDanger, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Reset Game Progress",
                    style = MaterialTheme.typography.labelLarge.copy(color = CoralDanger, fontWeight = FontWeight.Bold)
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CoralDanger.copy(alpha = 0.18f))
                    .border(1.2.dp, CoralDanger, RoundedCornerShape(16.dp))
                    .padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Reset all levels, coins, and skins?",
                    style = MaterialTheme.typography.labelLarge.copy(color = SoftWhite, fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlossyCapsuleButton(
                        text = "Cancel",
                        topColor = Color(0xFF3E5998),
                        bottomColor = Color(0xFF1F3268),
                        onClick = { confirmReset = false },
                        modifier = Modifier.weight(1f)
                    )
                    GlossyCapsuleButton(
                        text = "Reset",
                        topColor = CoralDanger,
                        bottomColor = Color(0xFFB51B42),
                        onClick = {
                            confirmReset = false
                            onResetProgress()
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("setting_reset_confirm")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        GlossyCapsuleButton(
            text = stringResource(R.string.action_resume),
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SettingToggleWithVolume(
    label: String,
    checked: Boolean,
    volume: Float,
    onCheckedChange: (Boolean) -> Unit,
    onVolumeChange: (Float) -> Unit,
    tag: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x5518357D))
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge.copy(
                    color = SoftWhite,
                    fontWeight = FontWeight.SemiBold
                )
            )
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(tag),
                colors = SwitchDefaults.colors(
                    checkedThumbColor = SoftWhite,
                    checkedTrackColor = LuminousAqua,
                    uncheckedThumbColor = MutedSkyText,
                    uncheckedTrackColor = Color(0xFF1B2B57)
                )
            )
        }
        if (checked) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Slider(
                    value = volume,
                    onValueChange = onVolumeChange,
                    valueRange = 0f..1f,
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(
                        thumbColor = CyanGlow,
                        activeTrackColor = LuminousAqua,
                        inactiveTrackColor = Color(0xFF1A2D60)
                    )
                )
                Text(
                    text = "${(volume * 100f).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = CyanGlow,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.width(36.dp),
                    textAlign = TextAlign.End
                )
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x5518357D))
            .padding(horizontal = 14.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(
                color = SoftWhite,
                fontWeight = FontWeight.SemiBold
            )
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = SoftWhite,
                checkedTrackColor = LuminousAqua,
                uncheckedThumbColor = MutedSkyText,
                uncheckedTrackColor = Color(0xFF1B2B57)
            )
        )
    }
}

@Composable
fun ProfileStatsPopup(
    profile: PlayerProfile,
    onDismiss: () -> Unit
) {
    val totalStars = profile.levelStars.values.sum()
    val rankLabel = when {
        totalStars >= 120 -> "Royal Grandmaster"
        totalStars >= 60 -> "Starlight Champion"
        totalStars >= 25 -> "Bubble Knight"
        else -> "Kingdom Explorer"
    }

    GamePopupContainer(
        title = "PLAYER PROFILE",
        onDismiss = onDismiss,
        accentBrush = Brush.horizontalGradient(listOf(CyanGlow, LuminousAqua))
    ) {
        Text(
            text = rankLabel,
            style = MaterialTheme.typography.titleMedium.copy(
                color = WarmGold,
                fontWeight = FontWeight.Bold
            )
        )
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatTile("Highest Level", "Lv. ${formatGameNumber(profile.highestUnlockedLevel)}", CyanGlow, Modifier.weight(1f))
            StatTile("Total Stars", "${formatGameNumber(totalStars)} ★", WarmGold, Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatTile("Bubbles Popped", formatGameNumber(profile.totalPopped), EmeraldPositive, Modifier.weight(1f))
            StatTile("Best Combo", "${profile.bestCombo}x", Color(0xFFD68BFF), Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatTile("Levels Cleared", formatGameNumber(profile.totalLevelsWon), SoftWhite, Modifier.weight(1f))
            StatTile("Coins Balance", formatGameNumber(profile.coins), WarmGold, Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(16.dp))
        GlossyCapsuleButton(
            text = "Close",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x66122966))
            .border(1.dp, PanelBorderGlow.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .padding(vertical = 10.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                color = valueColor,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            )
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(color = MutedSkyText),
            maxLines = 1
        )
    }
}

@Composable
fun LevelCompletePopup(
    levelNumber: Int,
    score: Int,
    starsEarned: Int,
    shotsBonus: Int,
    coinsEarned: Int,
    doubleCoinsClaimed: Boolean,
    onWatchAdDoubleCoins: () -> Unit,
    onNextLevel: () -> Unit,
    onReplay: () -> Unit,
    onHome: () -> Unit
) {
    GamePopupContainer(
        title = stringResource(R.string.title_level_complete),
        accentBrush = Brush.horizontalGradient(listOf(WarmGold, AmberGold))
    ) {
        // Stitch-inspired arched 3-star trophy showcase
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Color(0x881B2C66))
                .border(1.dp, CyanGlow.copy(alpha = 0.45f), RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 4.dp)
        ) {
            Text(
                text = "LEVEL ${formatGameNumber(levelNumber)}",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = CyanGlow,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                )
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            for (i in 1..3) {
                val earned = starsEarned >= i
                val starSize = if (i == 2) 56.dp else 44.dp
                val rotation = when (i) {
                    1 -> -12f
                    3 -> 12f
                    else -> 0f
                }
                Icon(
                    imageVector = if (earned) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                    contentDescription = null,
                    tint = if (earned) WarmGold else Color(0x667C9CD6),
                    modifier = Modifier
                        .offset(y = if (i == 2) (-6).dp else 0.dp)
                        .rotate(rotation)
                        .size(starSize)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Stitch-inspired 2-column Score & Coins summary tiles
        val totalCoins = if (doubleCoinsClaimed) coinsEarned * 2 else coinsEarned
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0x99182964))
                    .border(1.dp, PanelBorderGlow.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                    .padding(vertical = 10.dp, horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "SCORE",
                    style = MaterialTheme.typography.labelSmall.copy(color = MutedSkyText)
                )
                Text(
                    text = formatGameNumber(score),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        color = SoftWhite,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1
                )
                if (shotsBonus > 0) {
                    Text(
                        text = "+${formatGameNumber(shotsBonus)} Bonus",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = EmeraldPositive,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0x99182964))
                    .border(1.dp, WarmGold.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                    .padding(vertical = 10.dp, horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "COINS EARNED",
                    style = MaterialTheme.typography.labelSmall.copy(color = MutedSkyText)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = WarmGold, modifier = Modifier.size(20.dp))
                    Text(
                        text = "+${formatGameNumber(totalCoins)}",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            color = WarmGold,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1
                    )
                }
                Text(
                    text = if (doubleCoinsClaimed) "2x Boosted!" else "Added to bank",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (doubleCoinsClaimed) EmeraldPositive else MutedSkyText
                    ),
                    maxLines = 1
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (!doubleCoinsClaimed) {
            GlossyCapsuleButton(
                text = "Watch Ad: 2x Coins (+${formatGameNumber(coinsEarned * 2)})",
                icon = Icons.Rounded.PlayCircle,
                topColor = WarmGold,
                bottomColor = AmberGold,
                onClick = onWatchAdDoubleCoins,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("double_coins_ad_button")
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        GlossyCapsuleButton(
            text = stringResource(R.string.action_next_level),
            icon = Icons.Rounded.PlayArrow,
            onClick = onNextLevel,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("next_level_button")
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GlossyCapsuleButton(
                text = stringResource(R.string.action_restart),
                icon = Icons.Rounded.Refresh,
                topColor = Color(0xFF3EA4FF),
                bottomColor = Color(0xFF1554D4),
                onClick = onReplay,
                modifier = Modifier.weight(1f)
            )
            GlossyCapsuleButton(
                text = stringResource(R.string.action_home),
                icon = Icons.Rounded.Home,
                topColor = Color(0xFF3E5998),
                bottomColor = Color(0xFF1F3268),
                onClick = onHome,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun GameOverPopup(
    reachedDangerLine: Boolean,
    score: Int,
    coins: Int,
    extraShotsBoosterOwned: Int,
    extraBallRescuesUsed: Int,
    maxExtraBallRescues: Int,
    nextRescueBallCount: Int,
    onUseFreeExtraShotsBooster: () -> Unit,
    onWatchAdForExtraBalls: () -> Unit,
    onBuyExtraBalls: (Int, Int) -> Unit,
    onRetry: () -> Unit,
    onHome: () -> Unit
) {
    val canRescueMore = !reachedDangerLine &&
        extraBallRescuesUsed < maxExtraBallRescues &&
        nextRescueBallCount > 0

    GamePopupContainer(
        title = if (canRescueMore) "OUT OF BALLS" else stringResource(R.string.title_game_over),
        accentBrush = Brush.horizontalGradient(listOf(CoralDanger, AmberGold))
    ) {
        Text(
            text = when {
                reachedDangerLine -> stringResource(R.string.msg_danger_line)
                !canRescueMore -> "All 3 free rescues used! Start fresh from the beginning."
                extraBallRescuesUsed == 2 -> "Final chance! Watch an ad to get +$nextRescueBallCount Free Balls."
                else -> "So close! Watch an ad to get +$nextRescueBallCount Free Balls."
            },
            style = MaterialTheme.typography.bodyLarge.copy(color = SoftWhite),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Score: ${formatGameNumber(score)}  •  Coins: ${formatGameNumber(coins)}",
            style = MaterialTheme.typography.titleMedium.copy(
                color = WarmGold,
                fontFeatureSettings = "tnum"
            )
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (canRescueMore) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0x9916275E))
                    .border(1.2.dp, CyanGlow.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Free Rescue ${extraBallRescuesUsed + 1} of $maxExtraBallRescues",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = CyanGlow,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                GlossyCapsuleButton(
                    text = "Watch Ad: +$nextRescueBallCount Balls (Free)",
                    icon = Icons.Rounded.PlayCircle,
                    topColor = Color(0xFF42E68A),
                    bottomColor = Color(0xFF139E4C),
                    onClick = onWatchAdForExtraBalls,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reward_extra_balls_button")
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GlossyCapsuleButton(
                text = if (!canRescueMore && !reachedDangerLine) "Start Fresh" else stringResource(R.string.action_retry),
                icon = Icons.Rounded.Refresh,
                topColor = Color(0xFF3EA4FF),
                bottomColor = Color(0xFF1554D4),
                onClick = onRetry,
                modifier = Modifier
                    .weight(1f)
                    .testTag("retry_button")
            )
            GlossyCapsuleButton(
                text = stringResource(R.string.action_home),
                icon = Icons.Rounded.Home,
                topColor = Color(0xFF3E5998),
                bottomColor = Color(0xFF1F3268),
                onClick = onHome,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * In-Gameplay quick Shop Popup (all items support Coins OR Rewarded Video).
 */
@Composable
fun BoosterShopPopup(
    profile: PlayerProfile,
    onBuyBooster: (BoosterType, Int) -> Unit,
    onWatchAdForBooster: (BoosterType) -> Unit,
    onSelectOrBuyBubbleSkin: (BubbleSkin) -> Unit,
    onWatchAdForBubbleSkin: (BubbleSkin) -> Unit,
    onSelectOrBuyCannonSkin: (CannonSkin) -> Unit,
    onWatchAdForCannonSkin: (CannonSkin) -> Unit,
    onSelectOrBuyTheme: (GameTheme) -> Unit,
    onWatchAdForTheme: (GameTheme) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Boosters, 1=Bubbles, 2=Cannon, 3=Themes

    GamePopupContainer(
        title = "SHOP & SKINS",
        onDismiss = onDismiss,
        accentBrush = Brush.horizontalGradient(listOf(WarmGold, AmberGold))
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Color(0x66193A8A))
                .padding(horizontal = 16.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = WarmGold, modifier = Modifier.size(18.dp))
            Text(
                text = "${formatGameNumber(profile.coins)} Coins",
                style = MaterialTheme.typography.titleMedium.copy(
                    color = WarmGold,
                    fontFeatureSettings = "tnum"
                )
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("Boost", "Bubbles", "Cannon", "Themes").forEachIndexed { idx, label ->
                val active = selectedTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(if (active) LuminousAqua else Color(0x5518357D))
                        .clickable(role = Role.Button) { selectedTab = idx }
                        .padding(vertical = 8.dp)
                        .testTag("shop_popup_tab_${label.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = if (active) DeepNavy else SoftWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        ),
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (selectedTab) {
            0 -> {
                val items = listOf(
                    Triple(BoosterType.SWAP, "Smart Swap", BoosterPricing.SWAP_COST),
                    Triple(BoosterType.AIM_ASSIST, "Aim Assist", BoosterPricing.AIM_ASSIST_COST),
                    Triple(BoosterType.RAINBOW, "Rainbow Orb", BoosterPricing.RAINBOW_COST),
                    Triple(BoosterType.BOMB, "Bomb Blast", BoosterPricing.BOMB_COST)
                )
                for ((type, name, cost) in items) {
                    val owned = profile.boosters.countOf(type)
                    DualOptionShopRow(
                        title = name,
                        subtitle = "Owned: $owned",
                        coinCost = cost,
                        canAfford = profile.coins >= cost,
                        isOwned = false,
                        isSelected = false,
                        onCoinClick = { onBuyBooster(type, cost) },
                        onRewardClick = { onWatchAdForBooster(type) },
                        tagPrefix = "booster_${type.name.lowercase()}"
                    )
                }
            }
            1 -> {
                for (skin in BubbleSkin.entries) {
                    val owned = skin in profile.unlockedBubbleSkins
                    val selected = profile.selectedBubbleSkin == skin
                    DualOptionShopRow(
                        title = skin.displayName,
                        subtitle = if (selected) "Equipped" else if (owned) "Unlocked" else skin.description,
                        coinCost = skin.coinCost,
                        canAfford = profile.coins >= skin.coinCost,
                        isOwned = owned,
                        isSelected = selected,
                        onCoinClick = { onSelectOrBuyBubbleSkin(skin) },
                        onRewardClick = { onWatchAdForBubbleSkin(skin) },
                        tagPrefix = "bubble_skin_${skin.name.lowercase()}"
                    )
                }
            }
            2 -> {
                for (skin in CannonSkin.entries) {
                    val owned = skin in profile.unlockedCannonSkins
                    val selected = profile.selectedCannonSkin == skin
                    DualOptionShopRow(
                        title = skin.displayName,
                        subtitle = if (selected) "Equipped" else if (owned) "Unlocked" else skin.description,
                        coinCost = skin.coinCost,
                        canAfford = profile.coins >= skin.coinCost,
                        isOwned = owned,
                        isSelected = selected,
                        onCoinClick = { onSelectOrBuyCannonSkin(skin) },
                        onRewardClick = { onWatchAdForCannonSkin(skin) },
                        tagPrefix = "cannon_skin_${skin.name.lowercase()}"
                    )
                }
            }
            else -> {
                for (theme in GameTheme.entries) {
                    val owned = theme in profile.unlockedThemes
                    val selected = profile.selectedTheme == theme
                    DualOptionShopRow(
                        title = theme.displayName,
                        subtitle = if (selected) "Equipped" else if (owned) "Unlocked" else theme.description,
                        coinCost = theme.coinCost,
                        canAfford = profile.coins >= theme.coinCost,
                        isOwned = owned,
                        isSelected = selected,
                        onCoinClick = { onSelectOrBuyTheme(theme) },
                        onRewardClick = { onWatchAdForTheme(theme) },
                        tagPrefix = "theme_${theme.name.lowercase()}"
                    )
                }
            }
        }
    }
}

@Composable
private fun DualOptionShopRow(
    title: String,
    subtitle: String,
    coinCost: Int,
    canAfford: Boolean,
    isOwned: Boolean,
    isSelected: Boolean,
    onCoinClick: () -> Unit,
    onRewardClick: () -> Unit,
    tagPrefix: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) Color(0x882454B8) else Color(0x5518357D))
            .border(
                width = if (isSelected) 1.5.dp else 0.dp,
                color = if (isSelected) WarmGold else Color.Transparent,
                shape = RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    color = SoftWhite,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                ),
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = if (isSelected) WarmGold else MutedSkyText,
                    fontSize = 11.sp
                ),
                maxLines = 1
            )
        }

        if (isOwned) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (isSelected) EmeraldPositive else Color(0xFF2874F0))
                    .clickable(role = Role.Button, onClick = onCoinClick)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
                    .testTag("${tagPrefix}_select"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (isSelected) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = DeepNavy, modifier = Modifier.size(15.dp))
                }
                Text(
                    text = if (isSelected) "Active" else "Equip",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = if (isSelected) DeepNavy else SoftWhite,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (canAfford) WarmGold else Color(0xFF394A75))
                        .clickable(enabled = canAfford, role = Role.Button, onClick = onCoinClick)
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .testTag("${tagPrefix}_buy_coins"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        Icons.Rounded.MonetizationOn,
                        contentDescription = null,
                        tint = if (canAfford) DeepNavy else MutedSkyText,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = formatGameNumber(coinCost),
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = if (canAfford) DeepNavy else MutedSkyText,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(EmeraldPositive)
                        .clickable(role = Role.Button, onClick = onRewardClick)
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .testTag("${tagPrefix}_reward"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        Icons.Rounded.PlayCircle,
                        contentDescription = null,
                        tint = DeepNavy,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Free",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = DeepNavy,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

private data class DailyDaySpec(
    val day: Int,
    val label: String,
    val sub: String
)

private val DAILY_REWARD_SCHEDULE = listOf(
    DailyDaySpec(1, "+60", "Coins"),
    DailyDaySpec(2, "+90", "Coins"),
    DailyDaySpec(3, "+1 Wild", "Rainbow"),
    DailyDaySpec(4, "+130", "Coins"),
    DailyDaySpec(5, "+1 Bomb", "Blaster"),
    DailyDaySpec(6, "+180", "Coins"),
    DailyDaySpec(7, "+300 & 2 Wild", "Grand Bonus")
)

@Composable
fun DailyRewardPopup(
    streak: Int,
    canClaimToday: Boolean,
    onClaim: () -> Unit,
    onDismiss: () -> Unit
) {
    val activeDay = if (canClaimToday) (streak % 7) + 1 else streak.coerceIn(1, 7)

    GamePopupContainer(
        title = stringResource(R.string.title_daily_reward),
        onDismiss = onDismiss,
        accentBrush = Brush.horizontalGradient(listOf(WarmGold, AmberGold))
    ) {
        // Row 1: Days 1–3
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (spec in DAILY_REWARD_SCHEDULE.take(3)) {
                DailyRewardCard(
                    spec = spec,
                    claimed = spec.day < activeDay || (spec.day == activeDay && !canClaimToday),
                    isToday = spec.day == activeDay && canClaimToday,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        // Row 2: Days 4–6
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (spec in DAILY_REWARD_SCHEDULE.subList(3, 6)) {
                DailyRewardCard(
                    spec = spec,
                    claimed = spec.day < activeDay || (spec.day == activeDay && !canClaimToday),
                    isToday = spec.day == activeDay && canClaimToday,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        // Row 3: Day 7 Grand Bonus full-width
        val day7 = DAILY_REWARD_SCHEDULE.last()
        DailyRewardCard(
            spec = day7,
            claimed = day7.day < activeDay || (day7.day == activeDay && !canClaimToday),
            isToday = day7.day == activeDay && canClaimToday,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (!canClaimToday) {
            val remainingText = remember { computeCountdownToNextDay() }
            Text(
                text = "Next reward available in $remainingText",
                style = MaterialTheme.typography.labelMedium.copy(color = CyanGlow),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        GlossyCapsuleButton(
            text = if (canClaimToday) stringResource(R.string.action_claim) else stringResource(R.string.label_claimed),
            enabled = canClaimToday,
            topColor = WarmGold,
            bottomColor = AmberGold,
            onClick = onClaim,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("claim_daily_button")
        )
    }
}

@Composable
private fun DailyRewardCard(
    spec: DailyDaySpec,
    claimed: Boolean,
    isToday: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .heightIn(min = 66.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                when {
                    isToday -> Color(0xFF2865E6)
                    claimed -> Color(0x5522488A)
                    else -> Color(0x44102352)
                }
            )
            .border(
                width = if (isToday) 2.dp else 1.dp,
                color = when {
                    isToday -> WarmGold
                    claimed -> EmeraldPositive.copy(alpha = 0.6f)
                    else -> Color(0x4480B8FF)
                },
                shape = RoundedCornerShape(16.dp)
            )
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "DAY ${spec.day}",
            style = MaterialTheme.typography.labelSmall.copy(
                color = if (isToday) WarmGold else MutedSkyText,
                fontWeight = FontWeight.Bold
            )
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = spec.label,
            style = MaterialTheme.typography.labelLarge.copy(
                color = if (claimed) EmeraldPositive else SoftWhite,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            ),
            textAlign = TextAlign.Center,
            maxLines = 1
        )
        Text(
            text = if (claimed) "Claimed" else spec.sub,
            style = MaterialTheme.typography.labelSmall.copy(
                color = if (claimed) EmeraldPositive else MutedSkyText,
                fontSize = 10.sp
            ),
            maxLines = 1
        )
    }
}

private fun computeCountdownToNextDay(): String {
    val now = Calendar.getInstance()
    val tomorrow = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val diffSec = ((tomorrow.timeInMillis - now.timeInMillis) / 1000L).coerceAtLeast(60L)
    val hrs = diffSec / 3600L
    val mins = (diffSec % 3600L) / 60L
    return "${hrs}h ${mins}m"
}

@Composable
fun AdUnavailablePopup(
    onDismiss: () -> Unit
) {
    GamePopupContainer(
        title = "REWARD AD",
        onDismiss = onDismiss,
        accentBrush = Brush.horizontalGradient(listOf(CyanGlow, LuminousAqua))
    ) {
        Icon(
            imageVector = Icons.Rounded.Info,
            contentDescription = null,
            tint = CyanGlow,
            modifier = Modifier.size(44.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "No rewarded ad is ready right now. Please check your connection and try again in a moment, or unlock with Coins.",
            style = MaterialTheme.typography.bodyMedium.copy(color = SoftWhite),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        GlossyCapsuleButton(
            text = "OK",
            onClick = onDismiss,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ad_unavailable_ok_button")
        )
    }
}

@Composable
fun AdLoadingOverlay() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xBB030920))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.verticalGradient(listOf(PanelNavyLight, PanelNavy)))
                .border(1.5.dp, CyanGlow.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
                .padding(horizontal = 28.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator(
                color = CyanGlow,
                strokeWidth = 3.dp,
                modifier = Modifier.size(38.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Loading Reward...",
                style = MaterialTheme.typography.titleMedium.copy(color = SoftWhite)
            )
        }
    }
}

/**
 * Deterministic test overlay used only when running JVM tests with `useNativeSdk = false`.
 */
@Composable
fun UnityTestAdOverlayModal(
    ad: ActiveTestAdOverlay,
    onFinish: (Boolean) -> Unit
) {
    var secondsLeft by remember(ad) { mutableIntStateOf(ad.durationSeconds) }

    LaunchedEffect(ad) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        }
        if (ad.placementType == AdPlacementType.INTERSTITIAL) {
            delay(350L)
            onFinish(true)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF2040B22))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(28.dp)
                .widthIn(max = 330.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(Brush.verticalGradient(listOf(PanelNavyLight, PanelNavy)))
                .border(1.5.dp, CyanGlow.copy(alpha = 0.6f), RoundedCornerShape(26.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayCircle,
                contentDescription = null,
                tint = WarmGold,
                modifier = Modifier.size(52.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (ad.placementType == AdPlacementType.REWARDED) {
                    "Unlocking ${ad.rewardTag}"
                } else {
                    "Preparing Next Level"
                },
                style = MaterialTheme.typography.titleLarge.copy(color = SoftWhite),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(14.dp))
            LinearProgressIndicator(
                progress = { ((ad.durationSeconds - secondsLeft).toFloat() / ad.durationSeconds.coerceAtLeast(1)).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50)),
                color = LuminousAqua,
                trackColor = Color(0x5518357D)
            )
            Spacer(modifier = Modifier.height(16.dp))
            if (secondsLeft <= 0) {
                GlossyCapsuleButton(
                    text = if (ad.placementType == AdPlacementType.REWARDED) "Claim Reward" else "Continue",
                    onClick = { onFinish(true) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("test_ad_claim_button")
                )
            } else {
                Text(
                    text = "${secondsLeft}s",
                    style = MaterialTheme.typography.titleMedium.copy(color = CyanGlow)
                )
            }
        }
    }
}
