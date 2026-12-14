package com.example.ui

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ads.ActiveTestAdOverlay
import com.example.ads.UnityAdsManager
import com.example.audio.PuzzleAudioManager
import com.example.data.GamePreferencesRepository
import com.example.data.GameProgressStore
import com.example.data.PlayerProfile
import com.example.game.engine.BubbleGameEngine
import com.example.game.engine.GameEngineSnapshot
import com.example.game.engine.GameSoundEvents
import com.example.game.model.AchievementDef
import com.example.game.model.BoardMetrics
import com.example.game.model.BoosterPricing
import com.example.game.model.BoosterType
import com.example.game.model.BubbleSkin
import com.example.game.model.CannonSkin
import com.example.game.model.GameStatus
import com.example.game.model.GameTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppScreen {
    SPLASH,
    HOME,
    LEVELS,
    SHOP,
    AWARDS,
    GAMEPLAY
}

enum class ActivePopup {
    NONE,
    PAUSE,
    SETTINGS,
    DAILY_REWARD,
    SHOP,
    PROFILE,
    AD_UNAVAILABLE
}

enum class ScreenEffectKind {
    BIG_CLEAR,
    MEGA_DROP,
    UNSTOPPABLE,
    BOMB_SHOCKWAVE,
    EXTRA_BALLS_BOOST,
    VICTORY_BURST,
    OUT_OF_BALLS_ALERT
}

data class ScreenEffectEvent(
    val id: Long,
    val kind: ScreenEffectKind,
    val bannerTitle: String,
    val bannerSubtitle: String = ""
)

data class GameUiState(
    val screen: AppScreen = AppScreen.SPLASH,
    val activePopup: ActivePopup = ActivePopup.NONE,
    val profile: PlayerProfile = PlayerProfile(),
    val snapshot: GameEngineSnapshot,
    val metrics: BoardMetrics,
    val activeAd: ActiveTestAdOverlay? = null,
    val isSdkInitialized: Boolean = false,
    val isLoadingAd: Boolean = false,
    val doubleCoinsClaimedForLevel: Boolean = false,
    val extraBallRescuesUsed: Int = 0,
    val maxExtraBallRescues: Int = GameViewModel.EXTRA_BALL_RESCUE_SEQUENCE.size,
    val nextRescueBallCount: Int = GameViewModel.EXTRA_BALL_RESCUE_SEQUENCE.first(),
    val screenEffect: ScreenEffectEvent? = null,
    val toastMessage: String? = null
)

class GameViewModel(
    application: Application,
    private val progressStore: GameProgressStore,
    private val audioManager: PuzzleAudioManager,
    val adsManager: UnityAdsManager
) : AndroidViewModel(application) {

    companion object {
        // Automatic low-shot (<5) rescue schedule per level attempt:
        // 1st rescue: +5 balls, 2nd rescue: +5 balls, 3rd rescue: +3 balls, then fresh restart.
        val EXTRA_BALL_RESCUE_SEQUENCE: List<Int> = listOf(5, 5, 3)
        const val LOW_SHOT_AUTO_AD_THRESHOLD: Int = 5
    }

    constructor(application: Application) : this(
        application = application,
        progressStore = GamePreferencesRepository(application),
        audioManager = PuzzleAudioManager(),
        adsManager = UnityAdsManager()
    )

    private var levelCompletionRecordedForLevel: Int = -1
    private var extraBallRescuesUsed: Int = 0
    private var playedLowShotsChime: Boolean = false
    private var screenEffectSeq: Long = 1L

    private val soundBridge = object : GameSoundEvents {
        override fun onShoot() {
            audioManager.onShoot()
            vibrateLight(14L)
        }

        override fun onPop(comboCount: Int) {
            audioManager.onPop(comboCount)
            vibrateLight(20L)
        }

        override fun onBombBlast() {
            audioManager.playBombBlast()
            vibrateLight(46L)
            triggerScreenEffect(ScreenEffectKind.BOMB_SHOCKWAVE, "BOOM!", "Blast Shockwave")
        }

        override fun onBubblesCleared(poppedCount: Int, droppedCount: Int) {
            val total = poppedCount + droppedCount
            if (total > 0) {
                viewModelScope.launch {
                    progressStore.recordPopStats(poppedDelta = total, shotCombo = total)
                }
            }
            when {
                total >= 14 -> {
                    audioManager.playBigClear(total)
                    vibrateLight(52L)
                    triggerScreenEffect(
                        ScreenEffectKind.UNSTOPPABLE,
                        "UNSTOPPABLE!",
                        "$total Bubbles Crushed!"
                    )
                }
                total >= 9 -> {
                    audioManager.playBigClear(total)
                    vibrateLight(40L)
                    triggerScreenEffect(
                        ScreenEffectKind.MEGA_DROP,
                        "MEGA DROP!",
                        "$total Bubbles Cleared!"
                    )
                }
                total >= 6 -> {
                    audioManager.playBigClear(total)
                    vibrateLight(30L)
                    triggerScreenEffect(
                        ScreenEffectKind.BIG_CLEAR,
                        "AWESOME!",
                        "$total Bubble Combo!"
                    )
                }
            }
        }

        override fun onSwap() {
            audioManager.onSwap()
            vibrateLight(10L)
        }

        override fun onRowDescend() {
            audioManager.onRowDescend()
            vibrateLight(24L)
        }

        override fun onBooster() {
            audioManager.onBooster()
            vibrateLight(22L)
        }

        override fun onLevelComplete() {
            audioManager.onLevelComplete()
            vibrateLight(48L)
            triggerScreenEffect(ScreenEffectKind.VICTORY_BURST, "LEVEL CLEAR!", "Awesome Shot!")
        }

        override fun onGameOver() {
            audioManager.onGameOver()
            vibrateLight(55L)
            triggerScreenEffect(ScreenEffectKind.OUT_OF_BALLS_ALERT, "OUT OF BALLS!", "Time to Restart")
        }
    }

    val engine: BubbleGameEngine = BubbleGameEngine(soundEvents = soundBridge)

    private val _uiState = MutableStateFlow(
        GameUiState(
            screen = AppScreen.SPLASH,
            activePopup = ActivePopup.NONE,
            profile = PlayerProfile(),
            snapshot = engine.snapshot(),
            metrics = engine.metrics,
            activeAd = null
        )
    )
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var hasLoadedInitialLevel = false

    init {
        adsManager.initialize(application)

        viewModelScope.launch {
            progressStore.profileFlow.collect { profile ->
                audioManager.setSoundEnabled(profile.soundEnabled)
                audioManager.setMusicEnabled(profile.musicEnabled)
                audioManager.setMusicVolume(profile.musicVolume)
                audioManager.setSfxVolume(profile.sfxVolume)
                if (!hasLoadedInitialLevel) {
                    hasLoadedInitialLevel = true
                    engine.startLevel(profile.currentLevel.coerceAtLeast(1), animateSlideIn = true)
                    levelCompletionRecordedForLevel = -1
                    resetRescueStateForLevel()
                }
                _uiState.update { state ->
                    state.copy(
                        profile = profile,
                        snapshot = engine.snapshot(),
                        metrics = engine.metrics
                    )
                }
            }
        }
        viewModelScope.launch {
            adsManager.isSdkInitialized.collect { ready ->
                _uiState.update { it.copy(isSdkInitialized = ready) }
            }
        }
        viewModelScope.launch {
            adsManager.isLoadingAd.collect { loading ->
                _uiState.update { it.copy(isLoadingAd = loading) }
            }
        }
        viewModelScope.launch {
            adsManager.activeAd.collect { ad ->
                if (ad != null) {
                    audioManager.pauseBackgroundMusic()
                } else if (_uiState.value.profile.musicEnabled) {
                    audioManager.startBackgroundMusic()
                }
                _uiState.update { it.copy(activeAd = ad) }
            }
        }
    }

    fun attachActivity(activity: Activity?) {
        adsManager.attachActivity(activity)
    }

    fun onAppForeground() = audioManager.onForeground()
    fun onAppBackground() = audioManager.onBackground()

    override fun onCleared() {
        super.onCleared()
        adsManager.attachActivity(null)
        audioManager.release()
    }

    fun onSplashFinished() {
        if (_uiState.value.screen == AppScreen.SPLASH) {
            _uiState.update { it.copy(screen = AppScreen.HOME) }
        }
    }

    fun onBoardSized(width: Float, height: Float, topHudBottomPx: Float, bottomReservedPx: Float) {
        val newMetrics = BoardMetrics.calculate(
            width = width,
            height = height,
            topInsetPx = topHudBottomPx,
            bottomReservedPx = bottomReservedPx
        )
        engine.updateMetrics(newMetrics)
        syncSnapshot()
    }

    fun onTick(dtSeconds: Float) {
        if (_uiState.value.screen != AppScreen.GAMEPLAY) return
        if (_uiState.value.activePopup != ActivePopup.NONE) return
        if (_uiState.value.activeAd != null || _uiState.value.isLoadingAd) return

        val hudChanged = engine.step(dtSeconds)
        if (!hudChanged) return

        val snap = engine.snapshot()

        if (snap.status == GameStatus.LEVEL_COMPLETE &&
            levelCompletionRecordedForLevel != snap.levelConfig.levelNumber
        ) {
            levelCompletionRecordedForLevel = snap.levelConfig.levelNumber
            viewModelScope.launch {
                progressStore.recordLevelComplete(
                    level = snap.levelConfig.levelNumber,
                    stars = snap.starsEarned.coerceAtLeast(1),
                    coinsEarned = snap.coinsEarnedThisLevel
                )
            }
        }

        // Play subtle low-shots sound alert once when dropping below 5 balls (NO mid-game ad!)
        if (snap.shotsRemaining >= LOW_SHOT_AUTO_AD_THRESHOLD) {
            playedLowShotsChime = false
        } else if (snap.status == GameStatus.PLAYING &&
            snap.flyingBubble == null &&
            snap.shotsRemaining in 1 until LOW_SHOT_AUTO_AD_THRESHOLD &&
            !playedLowShotsChime
        ) {
            playedLowShotsChime = true
            audioManager.playLowShotsWarning()
        }

        _uiState.update { it.copy(snapshot = snap, metrics = engine.metrics) }
    }

    fun onAimStartOrMove(x: Float, y: Float) {
        if (_uiState.value.activePopup != ActivePopup.NONE || _uiState.value.activeAd != null) return
        val revBefore = engine.hudRevision
        engine.onAimStartOrMove(x, y)
        if (engine.hudRevision != revBefore) {
            syncSnapshot()
        }
    }

    fun onAimRelease() {
        if (_uiState.value.activePopup != ActivePopup.NONE || _uiState.value.activeAd != null) return
        val revBefore = engine.hudRevision
        engine.onAimRelease()
        if (engine.hudRevision != revBefore) {
            syncSnapshot()
        }
    }

    fun onAimCancel() {
        val revBefore = engine.hudRevision
        engine.onAimCancel()
        if (engine.hudRevision != revBefore) {
            syncSnapshot()
        }
    }

    fun onSwapLeftBubble() {
        if (_uiState.value.activePopup != ActivePopup.NONE) return
        engine.swapWithLeft()
        syncSnapshot()
    }

    fun onSwapRightBubble() {
        if (_uiState.value.activePopup != ActivePopup.NONE) return
        engine.swapWithRight()
        syncSnapshot()
    }

    fun onUseBooster(type: BoosterType) {
        if (_uiState.value.activePopup != ActivePopup.NONE) return
        if (type == BoosterType.EXTRA_SHOTS) return
        val currentProfile = _uiState.value.profile
        if (currentProfile.boosters.countOf(type) <= 0) {
            audioManager.playButtonClick()
            openPopup(ActivePopup.SHOP)
            return
        }
        val applied = engine.applyBooster(type, currentProfile.boosters)
        if (applied) {
            val updatedBoosters = currentProfile.boosters.decrement(type)
            _uiState.update { it.copy(profile = currentProfile.copy(boosters = updatedBoosters)) }
            viewModelScope.launch {
                progressStore.saveBoostersAndCoins(updatedBoosters, currentProfile.coins)
            }
            syncSnapshot()
        }
    }

    fun onContinueWithCoins(
        extraBalls: Int = nextRescueBallCountOrZero(),
        cost: Int = BoosterPricing.CONTINUE_EXTRA_BALLS_COST
    ) {
        // Extra balls are granted exclusively via Watch Ad rescue sequence (5 -> 5 -> 3) when out of balls.
    }

    fun onWatchAdForExtraBalls() {
        val rescueIndex = extraBallRescuesUsed
        val grantBalls = EXTRA_BALL_RESCUE_SEQUENCE.getOrNull(rescueIndex) ?: return
        adsManager.showRewardedAd(
            rewardTag = "+$grantBalls Balls",
            onRewardEarned = {
                extraBallRescuesUsed = rescueIndex + 1
                engine.grantExtraShots(grantBalls)
                audioManager.playExtraBallsGranted()
                vibrateLight(36L)
                if (engine.snapshot().shotsRemaining >= LOW_SHOT_AUTO_AD_THRESHOLD) {
                    playedLowShotsChime = false
                }
                val remaining = (EXTRA_BALL_RESCUE_SEQUENCE.size - extraBallRescuesUsed).coerceAtLeast(0)
                triggerScreenEffect(
                    ScreenEffectKind.EXTRA_BALLS_BOOST,
                    "+$grantBalls BALLS!",
                    if (remaining > 0) "$remaining Free Ad Rescue Left" else "Final Rescue Used!"
                )
                syncRescueUiState()
                showToast("+$grantBalls Extra Balls Added!")
            },
            onUnavailable = { openPopup(ActivePopup.AD_UNAVAILABLE) }
        )
    }

    fun onWatchAdDoubleLevelCoins() {
        if (_uiState.value.doubleCoinsClaimedForLevel) return
        val bonus = _uiState.value.snapshot.coinsEarnedThisLevel.coerceAtLeast(25)
        adsManager.showRewardedAd(
            rewardTag = "+$bonus Coins",
            onRewardEarned = {
                audioManager.playCoinReward()
                val profile = _uiState.value.profile
                val updatedCoins = profile.coins + bonus
                _uiState.update {
                    it.copy(
                        profile = profile.copy(coins = updatedCoins),
                        doubleCoinsClaimedForLevel = true
                    )
                }
                viewModelScope.launch {
                    progressStore.saveBoostersAndCoins(profile.boosters, updatedCoins)
                }
                showToast("+$bonus Bonus Coins Claimed!")
            },
            onUnavailable = { openPopup(ActivePopup.AD_UNAVAILABLE) }
        )
    }

    fun onFinishActiveAd(completed: Boolean) {
        adsManager.onAdFinished(completed)
    }

    fun onToggleQuickMute() {
        val profile = _uiState.value.profile
        val currentlyMuted = !profile.soundEnabled && !profile.musicEnabled
        val nextEnabled = currentlyMuted
        audioManager.setSoundEnabled(nextEnabled)
        audioManager.setMusicEnabled(nextEnabled)
        if (nextEnabled) audioManager.playButtonClick()
        _uiState.update {
            it.copy(profile = profile.copy(soundEnabled = nextEnabled, musicEnabled = nextEnabled))
        }
        viewModelScope.launch {
            progressStore.updateSettings(soundEnabled = nextEnabled, musicEnabled = nextEnabled)
        }
    }

    fun onToggleSoundQuick() {
        val next = !_uiState.value.profile.soundEnabled
        audioManager.setSoundEnabled(next)
        if (next) audioManager.playButtonClick()
        _uiState.update { it.copy(profile = it.profile.copy(soundEnabled = next)) }
        viewModelScope.launch {
            progressStore.updateSettings(soundEnabled = next)
        }
    }

    fun onToggleMusic(enabled: Boolean) {
        audioManager.setMusicEnabled(enabled)
        _uiState.update { it.copy(profile = it.profile.copy(musicEnabled = enabled)) }
        viewModelScope.launch {
            progressStore.updateSettings(musicEnabled = enabled)
        }
    }

    fun onChangeMusicVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        audioManager.setMusicVolume(clamped)
        _uiState.update { it.copy(profile = it.profile.copy(musicVolume = clamped)) }
        viewModelScope.launch {
            progressStore.updateSettings(musicVolume = clamped)
        }
    }

    fun onChangeSfxVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        audioManager.setSfxVolume(clamped)
        _uiState.update { it.copy(profile = it.profile.copy(sfxVolume = clamped)) }
        viewModelScope.launch {
            progressStore.updateSettings(sfxVolume = clamped)
        }
    }

    fun onToggleVibration(enabled: Boolean) {
        _uiState.update { it.copy(profile = it.profile.copy(vibrationEnabled = enabled)) }
        if (enabled) vibrateLight(20L)
        viewModelScope.launch {
            progressStore.updateSettings(vibrationEnabled = enabled)
        }
    }

    fun onToggleColorBlindSymbols(enabled: Boolean) {
        audioManager.playButtonClick()
        _uiState.update { it.copy(profile = it.profile.copy(colorBlindSymbols = enabled)) }
        viewModelScope.launch {
            progressStore.updateSettings(colorBlindSymbols = enabled)
        }
    }

    fun resetAllProgress() {
        audioManager.playButtonClick()
        levelCompletionRecordedForLevel = -1
        resetRescueStateForLevel()
        engine.startLevel(1, animateSlideIn = true)
        viewModelScope.launch {
            progressStore.resetAllProgress()
        }
        _uiState.update {
            it.copy(
                screen = AppScreen.HOME,
                activePopup = ActivePopup.NONE,
                extraBallRescuesUsed = 0,
                nextRescueBallCount = EXTRA_BALL_RESCUE_SEQUENCE.first(),
                screenEffect = null,
                snapshot = engine.snapshot()
            )
        }
        showToast("Progress Reset")
    }

    fun openPopup(popup: ActivePopup) {
        audioManager.playButtonClick()
        if (popup != ActivePopup.NONE && _uiState.value.screen == AppScreen.GAMEPLAY) {
            engine.setPaused(true)
        }
        _uiState.update { it.copy(activePopup = popup, snapshot = engine.snapshot()) }
    }

    fun closePopup() {
        audioManager.playButtonClick()
        if (_uiState.value.screen == AppScreen.GAMEPLAY) {
            engine.setPaused(false)
        }
        _uiState.update { it.copy(activePopup = ActivePopup.NONE, snapshot = engine.snapshot()) }
    }

    fun navigateTo(screen: AppScreen) {
        audioManager.playButtonClick()
        if (screen != AppScreen.GAMEPLAY) {
            engine.setPaused(true)
        } else {
            engine.setPaused(false)
        }
        _uiState.update {
            it.copy(
                screen = screen,
                activePopup = ActivePopup.NONE,
                snapshot = engine.snapshot()
            )
        }
    }

    fun startLevel(levelNumber: Int) {
        audioManager.playButtonClick()
        levelCompletionRecordedForLevel = -1
        resetRescueStateForLevel()
        engine.startLevel(levelNumber, animateSlideIn = true)
        viewModelScope.launch {
            progressStore.setCurrentLevel(levelNumber)
        }
        _uiState.update {
            it.copy(
                screen = AppScreen.GAMEPLAY,
                activePopup = ActivePopup.NONE,
                doubleCoinsClaimedForLevel = false,
                extraBallRescuesUsed = 0,
                nextRescueBallCount = EXTRA_BALL_RESCUE_SEQUENCE.first(),
                screenEffect = null,
                snapshot = engine.snapshot()
            )
        }
    }

    fun restartCurrentLevel() {
        startLevel(_uiState.value.snapshot.levelConfig.levelNumber)
    }

    fun nextLevel() {
        val targetLevel = _uiState.value.snapshot.levelConfig.levelNumber + 1
        val durationSec = engine.levelElapsedSeconds
        adsManager.onLevelCompleted(durationSec) {
            startLevel(targetLevel)
        }
    }

    fun buyBooster(type: BoosterType, coinCost: Int) {
        val profile = _uiState.value.profile
        if (profile.coins < coinCost) return
        audioManager.playCoinReward()
        val updatedBoosters = profile.boosters.increment(type, 1)
        val updatedCoins = profile.coins - coinCost
        _uiState.update {
            it.copy(profile = profile.copy(boosters = updatedBoosters, coins = updatedCoins))
        }
        viewModelScope.launch {
            progressStore.saveBoostersAndCoins(updatedBoosters, updatedCoins)
        }
        showToast("+1 Booster Added!")
    }

    fun watchAdForBooster(type: BoosterType) {
        adsManager.showRewardedAd(
            rewardTag = "+1 ${type.name}",
            onRewardEarned = {
                audioManager.playCoinReward()
                val profile = _uiState.value.profile
                val updatedBoosters = profile.boosters.increment(type, 1)
                _uiState.update { it.copy(profile = profile.copy(boosters = updatedBoosters)) }
                viewModelScope.launch {
                    progressStore.saveBoostersAndCoins(updatedBoosters, profile.coins)
                }
                showToast("Free Booster Unlocked!")
            },
            onUnavailable = { openPopup(ActivePopup.AD_UNAVAILABLE) }
        )
    }

    fun selectOrBuyBubbleSkin(skin: BubbleSkin) {
        val profile = _uiState.value.profile
        val unlocked = profile.unlockedBubbleSkins
        if (skin in unlocked) {
            audioManager.playButtonClick()
            val updated = profile.copy(selectedBubbleSkin = skin)
            _uiState.update { it.copy(profile = updated) }
            persistCustomization(updated)
            showToast("${skin.displayName} Equipped!")
        } else if (profile.coins >= skin.coinCost) {
            audioManager.playCoinReward()
            val updated = profile.copy(
                selectedBubbleSkin = skin,
                unlockedBubbleSkins = unlocked + skin,
                coins = profile.coins - skin.coinCost
            )
            _uiState.update { it.copy(profile = updated) }
            persistCustomization(updated)
            showToast("${skin.displayName} Unlocked!")
        }
    }

    fun watchAdForBubbleSkin(skin: BubbleSkin) {
        adsManager.showRewardedAd(
            rewardTag = skin.displayName,
            onRewardEarned = {
                audioManager.playCoinReward()
                val profile = _uiState.value.profile
                val updated = profile.copy(
                    selectedBubbleSkin = skin,
                    unlockedBubbleSkins = profile.unlockedBubbleSkins + skin
                )
                _uiState.update { it.copy(profile = updated) }
                persistCustomization(updated)
                showToast("${skin.displayName} Unlocked Free!")
            },
            onUnavailable = { openPopup(ActivePopup.AD_UNAVAILABLE) }
        )
    }

    fun selectOrBuyCannonSkin(skin: CannonSkin) {
        val profile = _uiState.value.profile
        val unlocked = profile.unlockedCannonSkins
        if (skin in unlocked) {
            audioManager.playButtonClick()
            val updated = profile.copy(selectedCannonSkin = skin)
            _uiState.update { it.copy(profile = updated) }
            persistCustomization(updated)
            showToast("${skin.displayName} Equipped!")
        } else if (profile.coins >= skin.coinCost) {
            audioManager.playCoinReward()
            val updated = profile.copy(
                selectedCannonSkin = skin,
                unlockedCannonSkins = unlocked + skin,
                coins = profile.coins - skin.coinCost
            )
            _uiState.update { it.copy(profile = updated) }
            persistCustomization(updated)
            showToast("${skin.displayName} Unlocked!")
        }
    }

    fun watchAdForCannonSkin(skin: CannonSkin) {
        adsManager.showRewardedAd(
            rewardTag = skin.displayName,
            onRewardEarned = {
                audioManager.playCoinReward()
                val profile = _uiState.value.profile
                val updated = profile.copy(
                    selectedCannonSkin = skin,
                    unlockedCannonSkins = profile.unlockedCannonSkins + skin
                )
                _uiState.update { it.copy(profile = updated) }
                persistCustomization(updated)
                showToast("${skin.displayName} Unlocked Free!")
            },
            onUnavailable = { openPopup(ActivePopup.AD_UNAVAILABLE) }
        )
    }

    fun selectOrBuyTheme(theme: GameTheme) {
        val profile = _uiState.value.profile
        val unlocked = profile.unlockedThemes
        if (theme in unlocked) {
            audioManager.playButtonClick()
            val updated = profile.copy(selectedTheme = theme)
            _uiState.update { it.copy(profile = updated) }
            persistCustomization(updated)
            showToast("${theme.displayName} Active!")
        } else if (profile.coins >= theme.coinCost) {
            audioManager.playCoinReward()
            val updated = profile.copy(
                selectedTheme = theme,
                unlockedThemes = unlocked + theme,
                coins = profile.coins - theme.coinCost
            )
            _uiState.update { it.copy(profile = updated) }
            persistCustomization(updated)
            showToast("${theme.displayName} Unlocked!")
        }
    }

    fun watchAdForTheme(theme: GameTheme) {
        adsManager.showRewardedAd(
            rewardTag = theme.displayName,
            onRewardEarned = {
                audioManager.playCoinReward()
                val profile = _uiState.value.profile
                val updated = profile.copy(
                    selectedTheme = theme,
                    unlockedThemes = profile.unlockedThemes + theme
                )
                _uiState.update { it.copy(profile = updated) }
                persistCustomization(updated)
                showToast("${theme.displayName} Unlocked Free!")
            },
            onUnavailable = { openPopup(ActivePopup.AD_UNAVAILABLE) }
        )
    }

    fun claimAchievement(achievement: AchievementDef) {
        val profile = _uiState.value.profile
        if (achievement.id in profile.claimedAchievements) return
        audioManager.playCoinReward()
        val updated = profile.copy(
            coins = profile.coins + achievement.rewardCoins,
            claimedAchievements = profile.claimedAchievements + achievement.id
        )
        _uiState.update { it.copy(profile = updated) }
        viewModelScope.launch {
            progressStore.claimAchievement(achievement.id, achievement.rewardCoins)
        }
        showToast("+${achievement.rewardCoins} Coins Claimed!")
    }

    fun claimDailyReward() {
        val profile = _uiState.value.profile
        val today = currentEpochDay()
        if (profile.lastDailyClaimDay == today) return
        val nextStreak = if (profile.lastDailyClaimDay == today - 1L) {
            (profile.dailyStreak % 7) + 1
        } else {
            1
        }

        var bonusCoins = 0
        var updatedBoosters = profile.boosters
        val toastText: String
        when (nextStreak) {
            1 -> { bonusCoins = 60; toastText = "Day 1: +60 Coins!" }
            2 -> { bonusCoins = 90; toastText = "Day 2: +90 Coins!" }
            3 -> { updatedBoosters = updatedBoosters.increment(BoosterType.RAINBOW, 1); toastText = "Day 3: +1 Wild Rainbow!" }
            4 -> { bonusCoins = 130; toastText = "Day 4: +130 Coins!" }
            5 -> { updatedBoosters = updatedBoosters.increment(BoosterType.BOMB, 1); toastText = "Day 5: +1 Bomb Blaster!" }
            6 -> { bonusCoins = 180; toastText = "Day 6: +180 Coins!" }
            else -> {
                bonusCoins = 300
                updatedBoosters = updatedBoosters.increment(BoosterType.RAINBOW, 2)
                toastText = "Day 7 Grand Bonus: +300 Coins & 2 Wild!"
            }
        }

        audioManager.playCoinReward()
        _uiState.update {
            it.copy(
                profile = profile.copy(
                    coins = profile.coins + bonusCoins,
                    boosters = updatedBoosters,
                    dailyStreak = nextStreak,
                    lastDailyClaimDay = today
                )
            )
        }
        viewModelScope.launch {
            progressStore.claimDailyReward(today, bonusCoins, nextStreak, updatedBoosters)
        }
        showToast(toastText)
    }

    fun canClaimDailyToday(): Boolean {
        return _uiState.value.profile.lastDailyClaimDay != currentEpochDay()
    }

    fun clearScreenEffect() {
        _uiState.update { it.copy(screenEffect = null) }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    private fun triggerScreenEffect(kind: ScreenEffectKind, title: String, subtitle: String = "") {
        val event = ScreenEffectEvent(
            id = screenEffectSeq++,
            kind = kind,
            bannerTitle = title,
            bannerSubtitle = subtitle
        )
        _uiState.update { it.copy(screenEffect = event) }
    }

    private fun resetRescueStateForLevel() {
        extraBallRescuesUsed = 0
        playedLowShotsChime = false
    }

    private fun nextRescueBallCountOrZero(): Int =
        EXTRA_BALL_RESCUE_SEQUENCE.getOrElse(extraBallRescuesUsed) { 0 }

    private fun syncRescueUiState() {
        _uiState.update {
            it.copy(
                extraBallRescuesUsed = extraBallRescuesUsed,
                nextRescueBallCount = nextRescueBallCountOrZero(),
                snapshot = engine.snapshot(),
                metrics = engine.metrics
            )
        }
    }

    private fun persistCustomization(profile: PlayerProfile) {
        viewModelScope.launch {
            progressStore.saveCustomization(
                selectedBubbleSkin = profile.selectedBubbleSkin,
                unlockedBubbleSkins = profile.unlockedBubbleSkins,
                selectedCannonSkin = profile.selectedCannonSkin,
                unlockedCannonSkins = profile.unlockedCannonSkins,
                selectedTheme = profile.selectedTheme,
                unlockedThemes = profile.unlockedThemes,
                coins = profile.coins
            )
        }
    }

    private fun currentEpochDay(): Long = System.currentTimeMillis() / 86_400_000L

    private fun syncSnapshot() {
        _uiState.update { it.copy(snapshot = engine.snapshot(), metrics = engine.metrics) }
    }

    private fun vibrateLight(durationMs: Long) {
        if (!_uiState.value.profile.vibrationEnabled) return
        runCatching {
            val ctx = getApplication<Application>()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator?.vibrate(
                    VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val vibrator = ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(
                        VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(durationMs)
                }
            }
        }
    }
}
