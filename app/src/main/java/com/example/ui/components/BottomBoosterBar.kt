package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.BoosterInventory
import com.example.game.model.BoosterType
import com.example.game.model.BubbleColor
import com.example.game.model.BubbleKind
import com.example.ui.components.BubbleCanvasRenderer.drawGlossyBubble
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.LuminousAqua
import com.example.ui.theme.SoftWhite
import com.example.ui.theme.VioletBadge
import com.example.ui.theme.VioletBadgeBorder
import com.example.ui.theme.WarmGold

/**
 * Slim floating row of 6 circular glossy icon controls matching the reference design:
 * 1. Swap (Smart Shuffle)
 * 2. Aim Assist
 * 3. Rainbow Wild Bubble
 * 4. Bomb Blast Bubble
 * 5. Extra Shots (+5)
 * 6. Settings
 */
@Composable
fun BottomBoosterBar(
    inventory: BoosterInventory,
    isAimAssistActive: Boolean,
    isRainbowEquipped: Boolean,
    isBombEquipped: Boolean,
    onUseBooster: (BoosterType) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1. Swap Booster
        CircularBoosterButton(
            badgeCount = inventory.swap,
            isActive = false,
            contentDesc = stringResource(R.string.cd_booster_swap),
            onClick = { onUseBooster(BoosterType.SWAP) },
            modifier = Modifier.testTag("booster_swap")
        ) {
            Icon(
                imageVector = Icons.Rounded.Autorenew,
                contentDescription = null,
                tint = SoftWhite,
                modifier = Modifier.size(27.dp)
            )
        }

        // 2. Aim Assist Booster
        CircularBoosterButton(
            badgeCount = inventory.aimAssist,
            isActive = isAimAssistActive,
            contentDesc = stringResource(R.string.cd_booster_aim),
            onClick = { onUseBooster(BoosterType.AIM_ASSIST) },
            modifier = Modifier.testTag("booster_aim")
        ) {
            Icon(
                imageVector = Icons.Rounded.MyLocation,
                contentDescription = null,
                tint = if (isAimAssistActive) WarmGold else CyanGlow,
                modifier = Modifier.size(26.dp)
            )
        }

        // 3. Rainbow Wild Booster
        CircularBoosterButton(
            badgeCount = inventory.rainbow,
            isActive = isRainbowEquipped,
            contentDesc = stringResource(R.string.cd_booster_rainbow),
            onClick = { onUseBooster(BoosterType.RAINBOW) },
            modifier = Modifier.testTag("booster_rainbow")
        ) {
            Canvas(modifier = Modifier.size(31.dp)) {
                drawGlossyBubble(
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = size.minDimension * 0.45f,
                    color = BubbleColor.BLUE,
                    kind = BubbleKind.RAINBOW,
                    timeSec = 1.2f
                )
            }
        }

        // 4. Bomb Blast Booster
        CircularBoosterButton(
            badgeCount = inventory.bomb,
            isActive = isBombEquipped,
            contentDesc = stringResource(R.string.cd_booster_bomb),
            onClick = { onUseBooster(BoosterType.BOMB) },
            modifier = Modifier.testTag("booster_bomb")
        ) {
            Canvas(modifier = Modifier.size(32.dp)) {
                drawGlossyBubble(
                    center = Offset(size.width * 0.46f, size.height * 0.56f),
                    radius = size.minDimension * 0.39f,
                    color = BubbleColor.RED,
                    kind = BubbleKind.BOMB,
                    timeSec = 0.6f
                )
            }
        }

        // 5. Settings
        CircularBoosterButton(
            badgeCount = null,
            isActive = false,
            contentDesc = stringResource(R.string.cd_settings),
            onClick = onOpenSettings,
            modifier = Modifier.testTag("settings_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = null,
                tint = SoftWhite,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun CircularBoosterButton(
    badgeCount: Int?,
    isActive: Boolean,
    contentDesc: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val isEmpty = badgeCount != null && badgeCount <= 0
    val scale by animateFloatAsState(targetValue = if (isActive) 1.09f else 1f, label = "boosterScale")

    val rimBrush = when {
        isActive -> Brush.verticalGradient(listOf(WarmGold, CyanGlow))
        isEmpty -> Brush.verticalGradient(listOf(Color(0x667898CC), Color(0x443B558A)))
        else -> Brush.verticalGradient(listOf(Color(0xEE8CE4FF), Color(0xAA2978F6)))
    }

    val fillBrush = when {
        isActive -> Brush.verticalGradient(listOf(Color(0xFF3E98FF), Color(0xFF155CE8), Color(0xFF0A2C96)))
        isEmpty -> Brush.verticalGradient(listOf(Color(0xAA22366E), Color(0xAA101E46)))
        else -> Brush.verticalGradient(listOf(Color(0xEE2B7CF2), Color(0xEE1143B8), Color(0xEE09236E)))
    }

    Box(
        modifier = modifier
            .size(54.dp)
            .scale(scale)
            .semantics { contentDescription = contentDesc },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .shadow(
                    elevation = if (isActive) 10.dp else 6.dp,
                    shape = CircleShape,
                    ambientColor = if (isActive) CyanGlow else Color(0xAA020922),
                    spotColor = if (isActive) CyanGlow else Color(0xAA020922)
                )
                .clip(CircleShape)
                .background(fillBrush)
                .border(
                    width = if (isActive) 2.8.dp else 2.dp,
                    brush = rimBrush,
                    shape = CircleShape
                )
                .clickable(role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            content()
        }

        // Purple circular quantity pill badge on bottom-right (matching reference)
        if (badgeCount != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 2.dp, y = 2.dp)
                    .size(21.dp)
                    .clip(CircleShape)
                    .background(if (isEmpty) Color(0xFF4F5E8C) else VioletBadge)
                    .border(1.2.dp, VioletBadgeBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isEmpty) "+" else badgeCount.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = SoftWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                )
            }
        }
    }
}
