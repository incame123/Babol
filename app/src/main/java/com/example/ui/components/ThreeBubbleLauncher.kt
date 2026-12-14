package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.BubbleSkin
import com.example.game.model.BubbleSwapAnim
import com.example.game.model.CannonSkin
import com.example.game.model.LauncherBubble
import com.example.game.model.SwapSide
import com.example.game.model.ThreeBubbleQueue
import com.example.ui.components.BubbleCanvasRenderer.drawGlossyBubble
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.GoldRimDark
import com.example.ui.theme.LuminousAqua
import com.example.ui.theme.SoftWhite
import com.example.ui.theme.VioletBadge
import com.example.ui.theme.WarmGold
import kotlin.math.PI
import kotlin.math.sin

/**
 * Three-Bubble Launcher System with live CannonSkin, BubbleSkin, and Remaining Balls Countdown badge:
 * LEFT: First reserve bubble (tappable to swap with center)
 * CENTER: Active shooting bubble resting inside ornate pedestal cannon + live shot countdown pill
 * RIGHT: Second reserve / next bubble (tappable to swap with center)
 */
@Composable
fun ThreeBubbleLauncher(
    queue: ThreeBubbleQueue,
    shotsRemaining: Int,
    swapAnim: BubbleSwapAnim?,
    aimAngleRad: Float,
    isAimCancelled: Boolean,
    isShotInFlight: Boolean,
    showColorBlindSymbols: Boolean,
    bubbleSkin: BubbleSkin = BubbleSkin.CLASSIC,
    cannonSkin: CannonSkin = CannonSkin.ROYAL_GOLD,
    timeSec: Float = 1f,
    onSwapLeft: () -> Unit,
    onSwapRight: () -> Unit,
    modifier: Modifier = Modifier
) {
    val swapT = swapAnim?.progress?.coerceIn(0f, 1f) ?: 1f
    val smoothT = swapT * swapT * (3f - 2f * swapT)
    val arcLift = sin(smoothT * PI.toFloat()) * 14f

    val leftOffsetX = if (swapAnim?.side == SwapSide.LEFT) (1f - smoothT) * 78f else 0f
    val leftOffsetY = if (swapAnim?.side == SwapSide.LEFT) -arcLift else 0f

    val rightOffsetX = if (swapAnim?.side == SwapSide.RIGHT) -(1f - smoothT) * 78f else 0f
    val rightOffsetY = if (swapAnim?.side == SwapSide.RIGHT) -arcLift else 0f

    val centerOffsetX = when (swapAnim?.side) {
        SwapSide.LEFT -> -(1f - smoothT) * 78f
        SwapSide.RIGHT -> (1f - smoothT) * 78f
        null -> 0f
    }
    val centerOffsetY = if (swapAnim != null) arcLift * 0.6f else 0f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(106.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ReserveBubbleCradle(
                bubble = queue.left,
                contentDesc = stringResource(R.string.cd_swap_left_bubble),
                enabled = !isShotInFlight,
                showSymbol = showColorBlindSymbols,
                bubbleSkin = bubbleSkin,
                timeSec = timeSec,
                onClick = onSwapLeft,
                modifier = Modifier
                    .offset(x = leftOffsetX.dp, y = (10f + leftOffsetY).dp)
                    .testTag("left_reserve_bubble")
            )

            SwapArrowIndicator(
                contentDesc = stringResource(R.string.cd_swap_left_bubble),
                enabled = !isShotInFlight,
                onClick = onSwapLeft,
                modifier = Modifier
                    .offset(y = 10.dp)
                    .testTag("swap_left_indicator")
            )

            CenterCannonPedestal(
                activeBubble = if (isShotInFlight) null else queue.center,
                shotsRemaining = shotsRemaining,
                aimAngleRad = aimAngleRad,
                isAimCancelled = isAimCancelled,
                showSymbol = showColorBlindSymbols,
                bubbleSkin = bubbleSkin,
                cannonSkin = cannonSkin,
                timeSec = timeSec,
                bubbleOffsetX = centerOffsetX,
                bubbleOffsetY = centerOffsetY,
                modifier = Modifier.testTag("center_launcher_bubble")
            )

            SwapArrowIndicator(
                contentDesc = stringResource(R.string.cd_swap_right_bubble),
                enabled = !isShotInFlight,
                onClick = onSwapRight,
                modifier = Modifier
                    .offset(y = 10.dp)
                    .testTag("swap_right_indicator")
            )

            ReserveBubbleCradle(
                bubble = queue.right,
                contentDesc = stringResource(R.string.cd_swap_right_bubble),
                enabled = !isShotInFlight,
                showSymbol = showColorBlindSymbols,
                bubbleSkin = bubbleSkin,
                timeSec = timeSec,
                onClick = onSwapRight,
                modifier = Modifier
                    .offset(x = rightOffsetX.dp, y = (10f + rightOffsetY).dp)
                    .testTag("right_reserve_bubble")
            )
        }
    }
}

@Composable
private fun ReserveBubbleCradle(
    bubble: LauncherBubble,
    contentDesc: String,
    enabled: Boolean,
    showSymbol: Boolean,
    bubbleSkin: BubbleSkin,
    timeSec: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(56.dp)
            .clip(CircleShape)
            .semantics { contentDescription = contentDesc }
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension * 0.46f

            drawCircle(
                color = LuminousAqua.copy(alpha = 0.16f),
                radius = outerR * 1.18f,
                center = center
            )
            drawCircle(
                color = Color(0x990A1D54),
                radius = outerR,
                center = center
            )
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(CyanGlow, LuminousAqua, Color(0xFF2874F0))
                ),
                radius = outerR,
                center = center,
                style = Stroke(width = 3.2f)
            )
            drawGlossyBubble(
                center = center,
                radius = outerR * 0.74f,
                color = bubble.color,
                kind = bubble.kind,
                isFrozen = false,
                alpha = if (enabled) 1f else 0.65f,
                timeSec = timeSec,
                showSymbol = showSymbol,
                skin = bubbleSkin
            )
        }
    }
}

@Composable
private fun SwapArrowIndicator(
    contentDesc: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(32.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.SwapHoriz,
            contentDescription = contentDesc,
            tint = if (enabled) SoftWhite.copy(alpha = 0.92f) else SoftWhite.copy(alpha = 0.4f),
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun CenterCannonPedestal(
    activeBubble: LauncherBubble?,
    shotsRemaining: Int,
    aimAngleRad: Float,
    isAimCancelled: Boolean,
    showSymbol: Boolean,
    bubbleSkin: BubbleSkin,
    cannonSkin: CannonSkin,
    timeSec: Float,
    bubbleOffsetX: Float,
    bubbleOffsetY: Float,
    modifier: Modifier = Modifier
) {
    val activeDesc = stringResource(R.string.cd_active_bubble)
    val rimColors = when (cannonSkin) {
        CannonSkin.ROYAL_GOLD -> listOf(Color(0xFFFFF5B8), WarmGold, AmberGold, GoldRimDark)
        CannonSkin.SAPPHIRE_FROST -> listOf(Color(0xFFFEF9C3), Color(0xFFFDE047), Color(0xFFD97706), Color(0xFF92400E))
        CannonSkin.LAGOON_MINT -> listOf(Color(0xFFD1FAE5), Color(0xFF34D399), Color(0xFF10B981), Color(0xFF065F46))
        CannonSkin.AMETHYST_CROWN -> listOf(Color(0xFFF6D4FF), Color(0xFFD66BFF), VioletBadge, Color(0xFF4B148C))
    }
    val pedestalColors = when (cannonSkin) {
        CannonSkin.ROYAL_GOLD -> listOf(Color(0xFF288CFF), Color(0xFF0E45C2), Color(0xFF061E6B))
        CannonSkin.SAPPHIRE_FROST -> listOf(Color(0xFFF59E0B), Color(0xFFB45309), Color(0xFF78350F))
        CannonSkin.LAGOON_MINT -> listOf(Color(0xFF10B981), Color(0xFF047857), Color(0xFF064E3B))
        CannonSkin.AMETHYST_CROWN -> listOf(Color(0xFFA95CFF), Color(0xFF5D21B8), Color(0xFF280B5C))
    }
    val studColor = when (cannonSkin) {
        CannonSkin.ROYAL_GOLD -> WarmGold
        CannonSkin.SAPPHIRE_FROST -> Color(0xFFFEF08A)
        CannonSkin.LAGOON_MINT -> Color(0xFF6EE7B7)
        CannonSkin.AMETHYST_CROWN -> Color(0xFFF5D0FE)
    }

    Box(
        modifier = modifier
            .size(width = 104.dp, height = 104.dp)
            .semantics { contentDescription = activeDesc },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val bubbleCy = size.height * 0.44f
            val ringRadius = size.width * 0.31f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        CyanGlow.copy(alpha = 0.42f),
                        LuminousAqua.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(cx, bubbleCy),
                    radius = size.width * 0.60f
                ),
                radius = size.width * 0.60f,
                center = Offset(cx, bubbleCy)
            )

            if (!isAimCancelled) {
                val degFromUp = (aimAngleRad * 180f / PI.toFloat()) + 90f
                rotate(degrees = degFromUp, pivot = Offset(cx, bubbleCy)) {
                    val arrowTipY = bubbleCy - ringRadius - 11f
                    val path = Path().apply {
                        moveTo(cx, arrowTipY)
                        lineTo(cx - 7f, arrowTipY + 9f)
                        lineTo(cx + 7f, arrowTipY + 9f)
                        close()
                    }
                    drawPath(path, color = CyanGlow.copy(alpha = 0.85f))
                }
            }

            val baseTopY = bubbleCy + ringRadius * 0.72f
            val baseHeight = size.height * 0.25f

            val lowerPath = Path().apply {
                moveTo(cx - size.width * 0.34f, baseTopY + baseHeight * 0.32f)
                lineTo(cx + size.width * 0.34f, baseTopY + baseHeight * 0.32f)
                lineTo(cx + size.width * 0.43f, baseTopY + baseHeight)
                lineTo(cx - size.width * 0.43f, baseTopY + baseHeight)
                close()
            }
            drawPath(
                path = lowerPath,
                brush = Brush.verticalGradient(
                    colors = pedestalColors,
                    startY = baseTopY,
                    endY = baseTopY + baseHeight
                )
            )

            drawRoundRect(
                brush = Brush.horizontalGradient(colors = rimColors),
                topLeft = Offset(cx - size.width * 0.34f, baseTopY),
                size = Size(size.width * 0.68f, baseHeight * 0.42f),
                cornerRadius = CornerRadius(10f, 10f)
            )

            drawRoundRect(
                color = studColor,
                topLeft = Offset(cx - size.width * 0.40f, baseTopY + baseHeight * 0.40f),
                size = Size(size.width * 0.13f, baseHeight * 0.45f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawRoundRect(
                color = studColor,
                topLeft = Offset(cx + size.width * 0.27f, baseTopY + baseHeight * 0.40f),
                size = Size(size.width * 0.13f, baseHeight * 0.45f),
                cornerRadius = CornerRadius(6f, 6f)
            )

            drawCircle(
                color = Color(0xCC061645),
                radius = ringRadius,
                center = Offset(cx, bubbleCy)
            )
            drawCircle(
                brush = Brush.verticalGradient(colors = rimColors),
                radius = ringRadius,
                center = Offset(cx, bubbleCy),
                style = Stroke(width = 7.5f)
            )
            drawCircle(
                color = CyanGlow.copy(alpha = 0.62f),
                radius = ringRadius + 4.5f,
                center = Offset(cx, bubbleCy),
                style = Stroke(width = 2.0f)
            )

            if (activeBubble != null) {
                drawGlossyBubble(
                    center = Offset(cx + bubbleOffsetX.dp.toPx(), bubbleCy + bubbleOffsetY.dp.toPx()),
                    radius = ringRadius * 0.84f,
                    color = activeBubble.color,
                    kind = activeBubble.kind,
                    isFrozen = false,
                    alpha = if (isAimCancelled) 0.65f else 1f,
                    timeSec = timeSec,
                    showSymbol = showSymbol,
                    skin = bubbleSkin
                )
            }
        }

        // Sleek Remaining Bubbles Countdown Pill right on pedestal base
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = (-1).dp)
                .clip(RoundedCornerShape(50))
                .background(if (shotsRemaining <= 5) Color(0xEE8B1230) else Color(0xEE081B54))
                .border(
                    width = 1.2.dp,
                    color = if (shotsRemaining <= 5) CoralDanger else WarmGold,
                    shape = RoundedCornerShape(50)
                )
                .padding(horizontal = 10.dp, vertical = 1.dp)
                .testTag("launcher_shots_countdown"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = shotsRemaining.toString(),
                style = MaterialTheme.typography.labelMedium.copy(
                    color = if (shotsRemaining <= 5) SoftWhite else WarmGold,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            )
        }
    }
}
