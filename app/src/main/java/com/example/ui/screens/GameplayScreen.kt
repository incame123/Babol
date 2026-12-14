package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.engine.BoardRenderView
import com.example.game.model.BoosterType
import com.example.game.model.BubbleKind
import com.example.game.model.BubbleSkin
import com.example.game.model.CannonSkin
import com.example.game.model.GameStatus
import com.example.game.model.GameTheme
import com.example.ui.ActivePopup
import com.example.ui.AppScreen
import com.example.ui.GameUiState
import com.example.ui.ScreenEffectKind
import com.example.ui.components.AdUnavailablePopup
import com.example.ui.components.BoosterShopPopup
import com.example.ui.components.BottomBoosterBar
import com.example.ui.components.BubbleCanvasRenderer.drawAmbientSkyParticles
import com.example.ui.components.BubbleCanvasRenderer.drawGameBoard
import com.example.ui.components.DailyRewardPopup
import com.example.ui.components.FantasyBackdrop
import com.example.ui.components.FloatingTopHud
import com.example.ui.components.GameOverPopup
import com.example.ui.components.LevelCompletePopup
import com.example.ui.components.PausePopup
import com.example.ui.components.SettingsPopup
import com.example.ui.components.ThreeBubbleLauncher
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldPositive
import com.example.ui.theme.LuminousAqua
import com.example.ui.theme.SoftWhite
import com.example.ui.theme.WarmGold
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun GameplayScreen(
    uiState: GameUiState,
    boardView: BoardRenderView,
    canClaimDailyToday: Boolean,
    onBoardSized: (Float, Float, Float, Float) -> Unit,
    onTick: (Float) -> Unit,
    onAimStartOrMove: (Float, Float) -> Unit,
    onAimRelease: () -> Unit,
    onAimCancel: () -> Unit,
    onSwapLeft: () -> Unit,
    onSwapRight: () -> Unit,
    onUseBooster: (BoosterType) -> Unit,
    onContinueWithCoins: (Int, Int) -> Unit,
    onWatchAdForExtraBalls: () -> Unit,
    onWatchAdDoubleLevelCoins: () -> Unit,
    onToggleSoundQuick: () -> Unit,
    onToggleMusic: (Boolean) -> Unit,
    onChangeMusicVolume: (Float) -> Unit,
    onChangeSfxVolume: (Float) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onToggleColorBlind: (Boolean) -> Unit,
    onResetProgress: () -> Unit,
    onOpenPopup: (ActivePopup) -> Unit,
    onClosePopup: () -> Unit,
    onRestart: () -> Unit,
    onNextLevel: () -> Unit,
    onNavigate: (AppScreen) -> Unit,
    onBuyBooster: (BoosterType, Int) -> Unit,
    onWatchAdForBooster: (BoosterType) -> Unit,
    onSelectOrBuyBubbleSkin: (BubbleSkin) -> Unit,
    onWatchAdForBubbleSkin: (BubbleSkin) -> Unit,
    onSelectOrBuyCannonSkin: (CannonSkin) -> Unit,
    onWatchAdForCannonSkin: (CannonSkin) -> Unit,
    onSelectOrBuyTheme: (GameTheme) -> Unit,
    onWatchAdForTheme: (GameTheme) -> Unit,
    onClaimDaily: () -> Unit,
    onClearScreenEffect: () -> Unit
) {
    val density = LocalDensity.current
    val frameTimeSec = remember { mutableFloatStateOf(0f) }
    var topHudHeightPx by remember { mutableFloatStateOf(with(density) { 104.dp.toPx() }) }
    var bottomBarHeightPx by remember { mutableFloatStateOf(with(density) { 78.dp.toPx() }) }
    var canvasWidthPx by remember { mutableFloatStateOf(0f) }
    var canvasHeightPx by remember { mutableFloatStateOf(0f) }

    // Crisp camera shake & flash overlay driven by exciting ScreenEffectEvents
    val shakeX = remember { Animatable(0f) }
    val flashAlpha = remember { Animatable(0f) }

    val screenEffect = uiState.screenEffect
    LaunchedEffect(screenEffect?.id) {
        if (screenEffect != null) {
            val intensity = when (screenEffect.kind) {
                ScreenEffectKind.UNSTOPPABLE, ScreenEffectKind.BOMB_SHOCKWAVE -> 16f
                ScreenEffectKind.MEGA_DROP, ScreenEffectKind.OUT_OF_BALLS_ALERT -> 11f
                ScreenEffectKind.BIG_CLEAR -> 6f
                else -> 0f
            }
            flashAlpha.snapTo(0.42f)
            if (intensity > 0f) {
                shakeX.snapTo(intensity)
                shakeX.animateTo(-intensity * 0.7f, tween(45))
                shakeX.animateTo(intensity * 0.45f, tween(45))
                shakeX.animateTo(-intensity * 0.25f, tween(40))
                shakeX.animateTo(0f, tween(50))
            }
            flashAlpha.animateTo(0f, tween(420))
            delay(850L)
            onClearScreenEffect()
        }
    }

    val lowShotPulse = rememberInfiniteTransition(label = "lowShotPulse")
    val lowBallBorderAlpha by lowShotPulse.animateFloat(
        initialValue = 0.14f,
        targetValue = 0.42f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "lowBallAlpha"
    )

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                    onTick(dt)
                    frameTimeSec.floatValue += dt
                }
                lastNanos = frameNanos
            }
        }
    }

    val launcherBubbleOffsetFromBottomBarPx = with(density) { 60.dp.toPx() }
    LaunchedEffect(canvasWidthPx, canvasHeightPx, topHudHeightPx, bottomBarHeightPx) {
        if (canvasWidthPx > 0f && canvasHeightPx > 0f) {
            onBoardSized(
                canvasWidthPx,
                canvasHeightPx,
                topHudHeightPx,
                bottomBarHeightPx + launcherBubbleOffsetFromBottomBarPx
            )
        }
    }

    val snapshot = uiState.snapshot
    val isLowOnShots = snapshot.status == GameStatus.PLAYING && snapshot.shotsRemaining in 1..4

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepNavy)
            .onSizeChanged { sz ->
                canvasWidthPx = sz.width.toFloat()
                canvasHeightPx = sz.height.toFloat()
            }
    ) {
        // 1. Theme-reactive Open-Sky Fantasy Castle Background (zero banner ads during gameplay!)
        FantasyBackdrop(theme = uiState.profile.selectedTheme)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xD8040D2B),
                            Color(0x88071640),
                            Color.Transparent
                        )
                    )
                )
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0x99051238),
                            Color(0xD8040C28)
                        )
                    )
                )
        )

        // 2. Open Gameplay Canvas (ONLY draw phase runs at 60fps!)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .offset { IntOffset(shakeX.value.roundToInt(), 0) }
                .testTag("gameplay_canvas")
                .pointerInput(uiState.activePopup, snapshot.status, uiState.activeAd, uiState.isLoadingAd) {
                    if (uiState.activePopup != ActivePopup.NONE ||
                        uiState.activeAd != null ||
                        uiState.isLoadingAd ||
                        snapshot.status != GameStatus.PLAYING
                    ) {
                        return@pointerInput
                    }
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = true)
                        if (down.position.y < topHudHeightPx * 0.9f ||
                            down.position.y > size.height - bottomBarHeightPx
                        ) {
                            return@awaitEachGesture
                        }
                        onAimStartOrMove(down.position.x, down.position.y)

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break
                            if (!change.pressed) {
                                onAimRelease()
                                break
                            }
                            onAimStartOrMove(change.position.x, change.position.y)
                        }
                    }
                }
        ) {
            val t = frameTimeSec.floatValue
            drawAmbientSkyParticles(t)
            drawGameBoard(
                board = boardView,
                timeSec = t,
                showColorBlindSymbols = uiState.profile.colorBlindSymbols,
                bubbleSkin = uiState.profile.selectedBubbleSkin
            )
        }

        // Low-shots dramatic pulsing edge glow so player feels urgent low-ball tension visually!
        if (isLowOnShots) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(
                        width = 6.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                CoralDanger.copy(alpha = lowBallBorderAlpha),
                                Color.Transparent,
                                AmberGold.copy(alpha = lowBallBorderAlpha)
                            )
                        ),
                        shape = RoundedCornerShape(0.dp)
                    )
            )
        }

        // Celebratory / Dramatic Screen Flash Overlay on Big Clears, Bombs, Victory, or Out-of-Balls
        if (screenEffect != null && flashAlpha.value > 0.01f) {
            val flashColor = when (screenEffect.kind) {
                ScreenEffectKind.OUT_OF_BALLS_ALERT -> CoralDanger
                ScreenEffectKind.BOMB_SHOCKWAVE -> AmberGold
                ScreenEffectKind.EXTRA_BALLS_BOOST -> EmeraldPositive
                ScreenEffectKind.VICTORY_BURST, ScreenEffectKind.UNSTOPPABLE -> WarmGold
                else -> CyanGlow
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                flashColor.copy(alpha = flashAlpha.value * 0.65f),
                                flashColor.copy(alpha = flashAlpha.value * 0.15f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        // 3. Compact Floating Top HUD
        FloatingTopHud(
            levelConfig = snapshot.levelConfig,
            score = snapshot.score,
            shotsRemaining = snapshot.shotsRemaining,
            starsEarned = snapshot.starsEarned,
            missesSinceLastDrop = snapshot.missesSinceLastDrop,
            soundEnabled = uiState.profile.soundEnabled,
            onPauseClick = { onOpenPopup(ActivePopup.PAUSE) },
            onSoundToggle = onToggleSoundQuick,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .onSizeChanged { topHudHeightPx = it.height.toFloat() }
        )

        // Exciting Arcade Callout Banner (AWESOME / MEGA DROP / UNSTOPPABLE / BOOM / +5 BALLS / OUT OF BALLS)
        AnimatedVisibility(
            visible = screenEffect != null,
            enter = scaleIn(
                initialScale = 0.65f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
            ) + fadeIn(),
            exit = scaleOut(targetScale = 1.15f) + fadeOut(),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 88.dp)
        ) {
            screenEffect?.let { fx ->
                val accent = when (fx.kind) {
                    ScreenEffectKind.OUT_OF_BALLS_ALERT -> CoralDanger
                    ScreenEffectKind.BOMB_SHOCKWAVE -> AmberGold
                    ScreenEffectKind.EXTRA_BALLS_BOOST -> EmeraldPositive
                    ScreenEffectKind.UNSTOPPABLE, ScreenEffectKind.VICTORY_BURST -> WarmGold
                    ScreenEffectKind.MEGA_DROP -> Color(0xFFFF6BF8)
                    ScreenEffectKind.BIG_CLEAR -> CyanGlow
                }
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xD608143B))
                        .border(2.dp, accent, RoundedCornerShape(24.dp))
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = fx.bannerTitle,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            color = accent,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.4.sp,
                            shadow = Shadow(color = DeepNavy, offset = Offset(0f, 3f), blurRadius = 8f)
                        ),
                        textAlign = TextAlign.Center
                    )
                    if (fx.bannerSubtitle.isNotBlank()) {
                        Text(
                            text = fx.bannerSubtitle,
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = SoftWhite,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            ),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = snapshot.dangerProximity > 0.45f && snapshot.status == GameStatus.PLAYING,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = 80.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xCC4A0E24))
                    .border(1.2.dp, CoralDanger, RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text(
                    text = stringResource(R.string.danger_warning),
                    style = MaterialTheme.typography.labelLarge.copy(color = WarmGold)
                )
            }
        }

        AnimatedVisibility(
            visible = snapshot.isAimCancelled,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = with(density) { bottomBarHeightPx.toDp() } + 114.dp)
                .testTag("cancel_shot_hint")
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xCC0D245C))
                    .border(1.2.dp, Color(0xAA78D2FF), RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text(
                    text = stringResource(R.string.hint_drag_to_cancel),
                    style = MaterialTheme.typography.labelLarge.copy(color = SoftWhite)
                )
            }
        }

        // 4. Bottom Stack: Three-Bubble Launcher (with live countdown & skins) + Slim Booster Bar
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ThreeBubbleLauncher(
                queue = snapshot.queue,
                shotsRemaining = snapshot.shotsRemaining,
                swapAnim = snapshot.swapAnim,
                aimAngleRad = snapshot.aimAngleRad,
                isAimCancelled = snapshot.isAimCancelled,
                isShotInFlight = snapshot.flyingBubble != null,
                showColorBlindSymbols = uiState.profile.colorBlindSymbols,
                bubbleSkin = uiState.profile.selectedBubbleSkin,
                cannonSkin = uiState.profile.selectedCannonSkin,
                timeSec = 1.0f,
                onSwapLeft = onSwapLeft,
                onSwapRight = onSwapRight
            )

            BottomBoosterBar(
                inventory = uiState.profile.boosters,
                isAimAssistActive = snapshot.aimAssistActive,
                isRainbowEquipped = snapshot.queue.center.kind == BubbleKind.RAINBOW,
                isBombEquipped = snapshot.queue.center.kind == BubbleKind.BOMB,
                onUseBooster = onUseBooster,
                onOpenSettings = { onOpenPopup(ActivePopup.SETTINGS) },
                modifier = Modifier.onSizeChanged { bottomBarHeightPx = it.height.toFloat() }
            )
        }

        // 5. Floating Game Popups
        when {
            uiState.activePopup == ActivePopup.PAUSE -> {
                PausePopup(
                    soundEnabled = uiState.profile.soundEnabled,
                    musicEnabled = uiState.profile.musicEnabled,
                    onResume = onClosePopup,
                    onRestart = onRestart,
                    onOpenLevels = { onNavigate(AppScreen.LEVELS) },
                    onGoHome = { onNavigate(AppScreen.HOME) },
                    onToggleSound = onToggleSoundQuick,
                    onToggleMusic = onToggleMusic
                )
            }
            uiState.activePopup == ActivePopup.SETTINGS -> {
                SettingsPopup(
                    profile = uiState.profile,
                    onToggleSound = onToggleSoundQuick,
                    onToggleMusic = onToggleMusic,
                    onChangeMusicVolume = onChangeMusicVolume,
                    onChangeSfxVolume = onChangeSfxVolume,
                    onToggleVibration = onToggleVibration,
                    onToggleColorBlind = onToggleColorBlind,
                    onResetProgress = onResetProgress,
                    onDismiss = onClosePopup
                )
            }
            uiState.activePopup == ActivePopup.SHOP -> {
                BoosterShopPopup(
                    profile = uiState.profile,
                    onBuyBooster = onBuyBooster,
                    onWatchAdForBooster = onWatchAdForBooster,
                    onSelectOrBuyBubbleSkin = onSelectOrBuyBubbleSkin,
                    onWatchAdForBubbleSkin = onWatchAdForBubbleSkin,
                    onSelectOrBuyCannonSkin = onSelectOrBuyCannonSkin,
                    onWatchAdForCannonSkin = onWatchAdForCannonSkin,
                    onSelectOrBuyTheme = onSelectOrBuyTheme,
                    onWatchAdForTheme = onWatchAdForTheme,
                    onDismiss = onClosePopup
                )
            }
            uiState.activePopup == ActivePopup.DAILY_REWARD -> {
                DailyRewardPopup(
                    streak = uiState.profile.dailyStreak,
                    canClaimToday = canClaimDailyToday,
                    onClaim = onClaimDaily,
                    onDismiss = onClosePopup
                )
            }
            uiState.activePopup == ActivePopup.AD_UNAVAILABLE -> {
                AdUnavailablePopup(onDismiss = onClosePopup)
            }
            snapshot.status == GameStatus.LEVEL_COMPLETE -> {
                LevelCompletePopup(
                    levelNumber = snapshot.levelConfig.levelNumber,
                    score = snapshot.score,
                    starsEarned = snapshot.starsEarned.coerceAtLeast(1),
                    shotsBonus = snapshot.shotsBonusThisLevel,
                    coinsEarned = snapshot.coinsEarnedThisLevel,
                    doubleCoinsClaimed = uiState.doubleCoinsClaimedForLevel,
                    onWatchAdDoubleCoins = onWatchAdDoubleLevelCoins,
                    onNextLevel = onNextLevel,
                    onReplay = onRestart,
                    onHome = { onNavigate(AppScreen.HOME) }
                )
            }
            snapshot.status == GameStatus.GAME_OVER_SHOTS || snapshot.status == GameStatus.GAME_OVER_DANGER -> {
                GameOverPopup(
                    reachedDangerLine = snapshot.status == GameStatus.GAME_OVER_DANGER,
                    score = snapshot.score,
                    coins = uiState.profile.coins,
                    extraShotsBoosterOwned = uiState.profile.boosters.extraShots,
                    extraBallRescuesUsed = uiState.extraBallRescuesUsed,
                    maxExtraBallRescues = uiState.maxExtraBallRescues,
                    nextRescueBallCount = uiState.nextRescueBallCount,
                    onUseFreeExtraShotsBooster = { onUseBooster(BoosterType.EXTRA_SHOTS) },
                    onWatchAdForExtraBalls = onWatchAdForExtraBalls,
                    onBuyExtraBalls = onContinueWithCoins,
                    onRetry = onRestart,
                    onHome = { onNavigate(AppScreen.HOME) }
                )
            }
        }
    }
}
