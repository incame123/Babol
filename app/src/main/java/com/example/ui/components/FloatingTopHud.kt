package com.example.ui.components

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.LevelConfig
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.HudDividerColor
import com.example.ui.theme.LuminousAqua
import com.example.ui.theme.SoftWhite
import com.example.ui.theme.WarmGold
import com.example.ui.theme.formatGameNumber

@Composable
fun FloatingTopHud(
    levelConfig: LevelConfig,
    score: Int,
    shotsRemaining: Int,
    starsEarned: Int,
    missesSinceLastDrop: Int,
    soundEnabled: Boolean,
    onPauseClick: () -> Unit,
    onSoundToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progressRatio by animateFloatAsState(
        targetValue = (score.toFloat() / levelConfig.star3Score.coerceAtLeast(1)).coerceIn(0f, 1f),
        animationSpec = tween(260),
        label = "scoreStarProgress"
    )
    val shotsColor by animateColorAsState(
        targetValue = if (shotsRemaining <= 5) CoralDanger else WarmGold,
        label = "shotsColor"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            GlossyHudCircleButton(
                icon = Icons.Rounded.Pause,
                contentDescription = stringResource(R.string.cd_pause),
                onClick = onPauseClick,
                modifier = Modifier.testTag("pause_button")
            )

            HudVerticalDivider()

            HudStatColumn(
                label = stringResource(R.string.hud_level),
                value = formatGameNumber(levelConfig.levelNumber),
                valueColor = WarmGold,
                modifier = Modifier
                    .weight(0.85f)
                    .testTag("hud_level_value")
            )

            HudVerticalDivider()

            HudStatColumn(
                label = stringResource(R.string.hud_score),
                value = formatGameNumber(score),
                valueColor = WarmGold,
                modifier = Modifier
                    .weight(1.25f)
                    .testTag("hud_score_value")
            )

            HudVerticalDivider()

            HudStatColumn(
                label = stringResource(R.string.hud_shots),
                value = shotsRemaining.toString(),
                valueColor = shotsColor,
                modifier = Modifier
                    .weight(0.85f)
                    .testTag("hud_shots_value")
            )

            HudVerticalDivider()

            GlossyHudCircleButton(
                icon = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                contentDescription = stringResource(R.string.cd_sound_toggle),
                onClick = onSoundToggle,
                isMuted = !soundEnabled,
                modifier = Modifier.testTag("sound_toggle_button")
            )
        }

        // Slim floating 3-star progress meter + subtle descending-row pressure pips
        Spacer(modifier = Modifier.height(3.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .width(136.dp)
                    .height(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x88061438))
                        .border(0.8.dp, Color(0x6658A6FF), RoundedCornerShape(50))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressRatio)
                            .height(5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(LuminousAqua, WarmGold)
                                )
                            )
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (starIdx in 1..3) {
                        val earned = starsEarned >= starIdx
                        Icon(
                            imageVector = if (earned) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = null,
                            tint = if (earned) WarmGold else Color(0xAA6A88C4),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            // Tiny pressure pips showing remaining misses before next row descends
            val remainingBeforeDrop = (levelConfig.missesPerDrop - missesSinceLastDrop).coerceAtLeast(1)
            Spacer(modifier = Modifier.width(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0 until levelConfig.missesPerDrop) {
                    val filled = i < remainingBeforeDrop
                    val pipColor = when {
                        !filled -> Color(0x33FFFFFF)
                        remainingBeforeDrop == 1 -> CoralDanger
                        else -> CyanGlow
                    }
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(pipColor)
                    )
                }
            }
        }
    }
}

@Composable
private fun HudStatColumn(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                color = SoftWhite.copy(alpha = 0.92f),
                fontSize = 12.sp,
                shadow = Shadow(color = DeepNavy, offset = Offset(0f, 2f), blurRadius = 4f)
            ),
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.copy(
                color = valueColor,
                fontWeight = FontWeight.Bold,
                fontSize = 23.sp,
                lineHeight = 25.sp,
                fontFeatureSettings = "tnum",
                shadow = Shadow(color = Color(0xCC040D2A), offset = Offset(0f, 3f), blurRadius = 6f)
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun HudVerticalDivider() {
    Box(
        modifier = Modifier
            .width(1.2.dp)
            .height(30.dp)
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.Transparent, HudDividerColor, Color.Transparent)
                )
            )
    )
}

@Composable
fun GlossyHudCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isMuted: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = tween(80),
        label = "hudCircleScale"
    )
    val pressOffsetY by animateDpAsState(
        targetValue = if (isPressed) 2.dp else 0.dp,
        animationSpec = tween(80),
        label = "hudCircleOffsetY"
    )
    val lipColor = if (isMuted) Color(0xFF0D1633) else Color(0xFF071B5E)
    val bgBrush = if (isMuted) {
        Brush.verticalGradient(listOf(Color(0xFF3E5285), Color(0xFF1A2954)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFF3AA6FF), Color(0xFF1456E8), Color(0xFF0A2E9C)))
    }

    Box(
        modifier = modifier
            .size(48.dp)
            .scale(scale)
            .offset(y = pressOffsetY)
            .shadow(if (isPressed) 2.dp else 6.dp, CircleShape, ambientColor = Color(0x99020922), spotColor = Color(0x99020922))
            .clip(CircleShape)
            .background(lipColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(bottom = if (isPressed) 1.dp else 3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(bgBrush)
                .border(
                    width = 1.8.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xCC9BE6FF), Color(0x552768E8))
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (isMuted) Color(0xCCBFD4FF) else SoftWhite,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
