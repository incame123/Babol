package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.model.BubbleColor
import com.example.game.model.BubbleKind
import com.example.game.model.BubbleSkin
import com.example.game.model.GameTheme
import com.example.ui.components.BubbleCanvasRenderer.drawGlossyBubble
import com.example.ui.components.FantasyBackdrop
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.LuminousAqua
import com.example.ui.theme.MutedSkyText
import com.example.ui.theme.WarmGold
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    theme: GameTheme,
    bubbleSkin: BubbleSkin,
    onComplete: () -> Unit
) {
    var progress by remember { mutableFloatStateOf(0.14f) }

    val infiniteTransition = rememberInfiniteTransition(label = "splashBob")
    val bobOffsetY by infiniteTransition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bobY"
    )

    LaunchedEffect(Unit) {
        val steps = 28
        for (i in 1..steps) {
            delay(28L)
            progress = (0.14f + (i.toFloat() / steps) * 0.86f).coerceIn(0f, 1f)
        }
        delay(120L)
        onComplete()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        FantasyBackdrop(theme = theme)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.offset(y = bobOffsetY.dp)
            ) {
                Canvas(modifier = Modifier.size(196.dp, 102.dp)) {
                    val r = size.height * 0.35f
                    drawGlossyBubble(Offset(size.width * 0.20f, size.height * 0.58f), r * 0.88f, BubbleColor.RED, BubbleKind.NORMAL, skin = bubbleSkin)
                    drawGlossyBubble(Offset(size.width * 0.80f, size.height * 0.58f), r * 0.88f, BubbleColor.GREEN, BubbleKind.NORMAL, skin = bubbleSkin)
                    drawGlossyBubble(Offset(size.width * 0.37f, size.height * 0.38f), r * 0.95f, BubbleColor.PURPLE, BubbleKind.NORMAL, skin = bubbleSkin)
                    drawGlossyBubble(Offset(size.width * 0.63f, size.height * 0.38f), r * 0.95f, BubbleColor.YELLOW, BubbleKind.NORMAL, skin = bubbleSkin)
                    drawGlossyBubble(Offset(size.width * 0.50f, size.height * 0.54f), r * 1.08f, BubbleColor.BLUE, BubbleKind.NORMAL, skin = bubbleSkin)
                }

                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xAA172863))
                        .border(1.dp, CyanGlow.copy(alpha = 0.45f), RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "CLASSIC ARCADE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = CyanGlow,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.6.sp
                        )
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "BUBBLE POP",
                    style = MaterialTheme.typography.displayLarge.copy(
                        color = WarmGold,
                        fontSize = 40.sp,
                        letterSpacing = 1.6.sp,
                        shadow = Shadow(color = Color(0xEE030920), offset = Offset(0f, 5f), blurRadius = 12f)
                    ),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "KINGDOM",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        color = CyanGlow,
                        letterSpacing = 4.5.sp,
                        shadow = Shadow(color = Color(0xEE030920), offset = Offset(0f, 3f), blurRadius = 8f)
                    )
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Glowing capsule progress bar
            Box(
                modifier = Modifier
                    .width(248.dp)
                    .height(16.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xDD091233))
                    .border(1.2.dp, CyanGlow.copy(alpha = 0.4f), RoundedCornerShape(50))
                    .padding(3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progress)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(LuminousAqua, CyanGlow, WarmGold)
                            )
                        )
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            androidx.compose.foundation.layout.Row(
                modifier = Modifier.width(248.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Getting bubbles ready...",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MutedSkyText,
                        fontWeight = FontWeight.Medium
                    )
                )
                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = CyanGlow,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
        }
    }
}
