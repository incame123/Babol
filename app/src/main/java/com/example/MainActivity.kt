package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.model.GameStatus
import com.example.ui.ActivePopup
import com.example.ui.AppScreen
import com.example.ui.GameViewModel
import com.example.ui.components.AdLoadingOverlay
import com.example.ui.components.AdUnavailablePopup
import com.example.ui.components.UnityTestAdOverlayModal
import com.example.ui.screens.AwardsScreen
import com.example.ui.screens.GameplayScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LevelsScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.BubblePopTheme
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.SoftWhite
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel.attachActivity(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            BubblePopTheme {
                BubblePopAppRoot(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.attachActivity(this)
        viewModel.onAppForeground()
    }

    override fun onPause() {
        super.onPause()
        viewModel.onAppBackground()
    }

    override fun onDestroy() {
        viewModel.attachActivity(null)
        super.onDestroy()
    }
}

@Composable
fun BubblePopAppRoot(viewModel: GameViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.toastMessage) {
        if (uiState.toastMessage != null) {
            delay(2200L)
            viewModel.clearToast()
        }
    }

    BackHandler(
        enabled = uiState.activeAd != null ||
            uiState.isLoadingAd ||
            uiState.activePopup != ActivePopup.NONE ||
            uiState.screen == AppScreen.LEVELS ||
            uiState.screen == AppScreen.SHOP ||
            uiState.screen == AppScreen.AWARDS ||
            (uiState.screen == AppScreen.GAMEPLAY && uiState.snapshot.status == GameStatus.PLAYING)
    ) {
        when {
            uiState.activeAd != null || uiState.isLoadingAd -> Unit
            uiState.activePopup != ActivePopup.NONE -> viewModel.closePopup()
            uiState.screen == AppScreen.LEVELS ||
                uiState.screen == AppScreen.SHOP ||
                uiState.screen == AppScreen.AWARDS -> viewModel.navigateTo(AppScreen.HOME)
            uiState.screen == AppScreen.GAMEPLAY -> viewModel.openPopup(ActivePopup.PAUSE)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (uiState.screen) {
            AppScreen.SPLASH -> {
                SplashScreen(
                    theme = uiState.profile.selectedTheme,
                    bubbleSkin = uiState.profile.selectedBubbleSkin,
                    onComplete = viewModel::onSplashFinished
                )
            }
            AppScreen.HOME -> {
                HomeScreen(
                    profile = uiState.profile,
                    activePopup = uiState.activePopup,
                    adsManager = viewModel.adsManager,
                    isSdkInitialized = uiState.isSdkInitialized,
                    canClaimDailyToday = viewModel.canClaimDailyToday(),
                    onPlayOpenLevels = { viewModel.navigateTo(AppScreen.LEVELS) },
                    onOpenLevels = { viewModel.navigateTo(AppScreen.LEVELS) },
                    onOpenShop = { viewModel.navigateTo(AppScreen.SHOP) },
                    onOpenAwards = { viewModel.navigateTo(AppScreen.AWARDS) },
                    onOpenPopup = viewModel::openPopup,
                    onClosePopup = viewModel::closePopup,
                    onToggleQuickMute = viewModel::onToggleQuickMute,
                    onToggleSound = viewModel::onToggleSoundQuick,
                    onToggleMusic = viewModel::onToggleMusic,
                    onChangeMusicVolume = viewModel::onChangeMusicVolume,
                    onChangeSfxVolume = viewModel::onChangeSfxVolume,
                    onToggleVibration = viewModel::onToggleVibration,
                    onToggleColorBlind = viewModel::onToggleColorBlindSymbols,
                    onResetProgress = viewModel::resetAllProgress,
                    onClaimDaily = viewModel::claimDailyReward
                )
            }
            AppScreen.LEVELS -> {
                LevelsScreen(
                    profile = uiState.profile,
                    onSelectLevel = viewModel::startLevel,
                    onOpenShop = { viewModel.navigateTo(AppScreen.SHOP) },
                    onBack = { viewModel.navigateTo(AppScreen.HOME) }
                )
            }
            AppScreen.SHOP -> {
                ShopScreen(
                    profile = uiState.profile,
                    onSelectOrBuyBubbleSkin = viewModel::selectOrBuyBubbleSkin,
                    onWatchAdForBubbleSkin = viewModel::watchAdForBubbleSkin,
                    onSelectOrBuyCannonSkin = viewModel::selectOrBuyCannonSkin,
                    onWatchAdForCannonSkin = viewModel::watchAdForCannonSkin,
                    onSelectOrBuyTheme = viewModel::selectOrBuyTheme,
                    onWatchAdForTheme = viewModel::watchAdForTheme,
                    onBuyBooster = viewModel::buyBooster,
                    onWatchAdForBooster = viewModel::watchAdForBooster,
                    onBack = { viewModel.navigateTo(AppScreen.HOME) }
                )
                if (uiState.activePopup == ActivePopup.AD_UNAVAILABLE) {
                    AdUnavailablePopup(onDismiss = viewModel::closePopup)
                }
            }
            AppScreen.AWARDS -> {
                AwardsScreen(
                    profile = uiState.profile,
                    onClaimAchievement = viewModel::claimAchievement,
                    onBack = { viewModel.navigateTo(AppScreen.HOME) }
                )
            }
            AppScreen.GAMEPLAY -> {
                GameplayScreen(
                    uiState = uiState,
                    boardView = viewModel.engine,
                    canClaimDailyToday = viewModel.canClaimDailyToday(),
                    onBoardSized = viewModel::onBoardSized,
                    onTick = viewModel::onTick,
                    onAimStartOrMove = viewModel::onAimStartOrMove,
                    onAimRelease = viewModel::onAimRelease,
                    onAimCancel = viewModel::onAimCancel,
                    onSwapLeft = viewModel::onSwapLeftBubble,
                    onSwapRight = viewModel::onSwapRightBubble,
                    onUseBooster = viewModel::onUseBooster,
                    onContinueWithCoins = viewModel::onContinueWithCoins,
                    onWatchAdForExtraBalls = viewModel::onWatchAdForExtraBalls,
                    onWatchAdDoubleLevelCoins = viewModel::onWatchAdDoubleLevelCoins,
                    onToggleSoundQuick = viewModel::onToggleSoundQuick,
                    onToggleMusic = viewModel::onToggleMusic,
                    onChangeMusicVolume = viewModel::onChangeMusicVolume,
                    onChangeSfxVolume = viewModel::onChangeSfxVolume,
                    onToggleVibration = viewModel::onToggleVibration,
                    onToggleColorBlind = viewModel::onToggleColorBlindSymbols,
                    onResetProgress = viewModel::resetAllProgress,
                    onOpenPopup = viewModel::openPopup,
                    onClosePopup = viewModel::closePopup,
                    onRestart = viewModel::restartCurrentLevel,
                    onNextLevel = viewModel::nextLevel,
                    onNavigate = viewModel::navigateTo,
                    onBuyBooster = viewModel::buyBooster,
                    onWatchAdForBooster = viewModel::watchAdForBooster,
                    onSelectOrBuyBubbleSkin = viewModel::selectOrBuyBubbleSkin,
                    onWatchAdForBubbleSkin = viewModel::watchAdForBubbleSkin,
                    onSelectOrBuyCannonSkin = viewModel::selectOrBuyCannonSkin,
                    onWatchAdForCannonSkin = viewModel::watchAdForCannonSkin,
                    onSelectOrBuyTheme = viewModel::selectOrBuyTheme,
                    onWatchAdForTheme = viewModel::watchAdForTheme,
                    onClaimDaily = viewModel::claimDailyReward,
                    onClearScreenEffect = viewModel::clearScreenEffect
                )
            }
        }

        // Loading indicator when fetching an on-demand Rewarded Ad from Unity SDK
        if (uiState.isLoadingAd) {
            AdLoadingOverlay()
        }

        // Non-blocking floating toast notification
        AnimatedVisibility(
            visible = uiState.toastMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp, start = 24.dp, end = 24.dp)
        ) {
            uiState.toastMessage?.let { msg ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xEE0B1F54))
                        .border(1.2.dp, CyanGlow.copy(alpha = 0.7f), RoundedCornerShape(50))
                        .padding(horizontal = 18.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = SoftWhite,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }

        // Deterministic modal used only when UnityAdsManager runs with useNativeSdk = false in tests
        uiState.activeAd?.let { ad ->
            UnityTestAdOverlayModal(
                ad = ad,
                onFinish = viewModel::onFinishActiveAd
            )
        }
    }
}
