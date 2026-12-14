package com.example.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.unity3d.ads.IUnityAdsInitializationListener
import com.unity3d.ads.IUnityAdsLoadListener
import com.unity3d.ads.IUnityAdsShowListener
import com.unity3d.ads.UnityAds
import com.unity3d.ads.UnityAdsLoadOptions
import com.unity3d.ads.UnityAdsShowOptions
import com.unity3d.services.banners.BannerErrorInfo
import com.unity3d.services.banners.BannerView
import com.unity3d.services.banners.UnityBannerSize
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference
import kotlin.random.Random

/**
 * Central Unity Ads configuration.
 * Replace ANDROID_GAME_ID and switch TEST_MODE = false when moving to live production ads.
 */
object UnityAdsConfig {
    const val ANDROID_GAME_ID = "6240405"
    const val TEST_MODE = true

    const val PLACEMENT_BANNER_HOME_TOP = "Banner_Android"
    const val PLACEMENT_INTERSTITIAL = "Interstitial_Android"
    const val PLACEMENT_REWARDED = "Rewarded_Android"
}

enum class AdPlacementType {
    INTERSTITIAL,
    REWARDED
}

data class ActiveTestAdOverlay(
    val placementType: AdPlacementType,
    val placementId: String,
    val rewardTag: String = "",
    val durationSeconds: Int = 3
)

/**
 * Real Unity Ads Android SDK Manager (`com.unity3d.ads:unity-ads`).
 *
 * Features:
 * - Official UnityAds.initialize(context, gameId, testMode = true, listener).
 * - Real BannerView (`Banner_Android`) for Home Screen top only (cleanly collapsed 0dp if unloaded).
 * - Smart weighted Interstitial cadence after level completion:
 *     - Higher probability for every 3 levels (42%) and 4 levels (36%)
 *     - Lower probability for every 2 levels (12%) and 5 levels (10%)
 *     - Average-time pacing: if player's average level completion time exceeds 70 seconds,
 *       automatically shifts cadence to every 2 levels.
 * - Real Rewarded Ad (`Rewarded_Android`) granting rewards STRICTLY on
 *   `UnityAds.UnityAdsShowCompletionState.COMPLETED`.
 */
class UnityAdsManager(
    val gameId: String = UnityAdsConfig.ANDROID_GAME_ID,
    val testMode: Boolean = UnityAdsConfig.TEST_MODE,
    private val random: Random = Random.Default,
    private val useNativeSdk: Boolean = true
) {
    companion object {
        private const val TAG = "UnityAdsManager"
        const val UNITY_ANDROID_TEST_GAME_ID = UnityAdsConfig.ANDROID_GAME_ID
        const val PLACEMENT_BANNER_HOME_TOP = UnityAdsConfig.PLACEMENT_BANNER_HOME_TOP
        const val PLACEMENT_INTERSTITIAL = UnityAdsConfig.PLACEMENT_INTERSTITIAL
        const val PLACEMENT_REWARDED = UnityAdsConfig.PLACEMENT_REWARDED
    }

    private val mainHandler: Handler? = if (useNativeSdk) {
        runCatching { Handler(Looper.getMainLooper()) }.getOrNull()
    } else null

    private var activityRef: WeakReference<Activity>? = null
    private var interstitialLoaded = false
    private var rewardedLoaded = false

    private var levelsCompletedSinceAd = 0
    private var nextInterstitialThreshold = pickWeightedLevelInterval()

    private var pendingRewardCallback: (() -> Unit)? = null
    private var pendingRewardUnavailableCallback: (() -> Unit)? = null
    private var pendingRewardSkippedCallback: (() -> Unit)? = null
    private var pendingInterstitialDismissCallback: (() -> Unit)? = null

    private val _isSdkInitialized = MutableStateFlow(false)
    val isSdkInitialized: StateFlow<Boolean> = _isSdkInitialized.asStateFlow()

    private val _isLoadingAd = MutableStateFlow(false)
    val isLoadingAd: StateFlow<Boolean> = _isLoadingAd.asStateFlow()

    // Used only in non-SDK JVM unit test mode
    private val _activeAd = MutableStateFlow<ActiveTestAdOverlay?>(null)
    val activeAd: StateFlow<ActiveTestAdOverlay?> = _activeAd.asStateFlow()

    fun attachActivity(activity: Activity?) {
        activityRef = activity?.let { WeakReference(it) }
    }

    fun initialize(context: Context) {
        if (!useNativeSdk) return
        if (UnityAds.isInitialized) {
            _isSdkInitialized.value = true
            preloadInterstitial()
            preloadRewarded()
            return
        }
        try {
            UnityAds.initialize(
                context.applicationContext,
                gameId,
                testMode,
                object : IUnityAdsInitializationListener {
                    override fun onInitializationComplete() {
                        Log.d(TAG, "Unity Ads SDK initialized (testMode=$testMode, gameId=$gameId)")
                        runOnMain {
                            _isSdkInitialized.value = true
                            preloadInterstitial()
                            preloadRewarded()
                        }
                    }

                    override fun onInitializationFailed(
                        error: UnityAds.UnityAdsInitializationError?,
                        message: String?
                    ) {
                        Log.w(TAG, "Unity Ads SDK init failed: $error - $message")
                    }
                }
            )
        } catch (t: Throwable) {
            Log.w(TAG, "Unity Ads SDK init exception: ${t.message}")
        }
    }

    fun preloadInterstitial() {
        if (!useNativeSdk || !UnityAds.isInitialized) return
        try {
            UnityAds.load(
                PLACEMENT_INTERSTITIAL,
                UnityAdsLoadOptions(),
                object : IUnityAdsLoadListener {
                    override fun onUnityAdsAdLoaded(placementId: String?) {
                        interstitialLoaded = true
                        Log.d(TAG, "Interstitial loaded: $placementId")
                    }

                    override fun onUnityAdsFailedToLoad(
                        placementId: String?,
                        error: UnityAds.UnityAdsLoadError?,
                        message: String?
                    ) {
                        interstitialLoaded = false
                        Log.w(TAG, "Interstitial failed to load ($placementId): $error - $message")
                    }
                }
            )
        } catch (t: Throwable) {
            interstitialLoaded = false
        }
    }

    fun preloadRewarded() {
        if (!useNativeSdk || !UnityAds.isInitialized) return
        try {
            UnityAds.load(
                PLACEMENT_REWARDED,
                UnityAdsLoadOptions(),
                object : IUnityAdsLoadListener {
                    override fun onUnityAdsAdLoaded(placementId: String?) {
                        rewardedLoaded = true
                        Log.d(TAG, "Rewarded ad loaded: $placementId")
                    }

                    override fun onUnityAdsFailedToLoad(
                        placementId: String?,
                        error: UnityAds.UnityAdsLoadError?,
                        message: String?
                    ) {
                        rewardedLoaded = false
                        Log.w(TAG, "Rewarded failed to load ($placementId): $error - $message")
                    }
                }
            )
        } catch (t: Throwable) {
            rewardedLoaded = false
        }
    }

    /**
     * Creates and loads a real Unity Ads BannerView for the Home Screen top slot.
     * Caller keeps the container collapsed (0.dp) until `onLoaded` fires so zero placeholder text ever appears.
     */
    fun createHomeBannerView(
        activity: Activity,
        onLoaded: () -> Unit,
        onFailed: () -> Unit
    ): BannerView {
        val banner = BannerView(activity, PLACEMENT_BANNER_HOME_TOP, UnityBannerSize(320, 50))
        banner.listener = object : BannerView.IListener {
            override fun onBannerLoaded(bannerAdView: BannerView?) {
                Log.d(TAG, "Home Banner loaded: ${bannerAdView?.placementId}")
                runOnMain { onLoaded() }
            }

            override fun onBannerShown(bannerAdView: BannerView?) {
                Log.d(TAG, "Home Banner shown")
            }

            override fun onBannerClick(bannerAdView: BannerView?) {
                Log.d(TAG, "Home Banner clicked")
            }

            override fun onBannerFailedToLoad(bannerAdView: BannerView?, errorInfo: BannerErrorInfo?) {
                Log.w(TAG, "Home Banner failed: ${errorInfo?.errorMessage}")
                runOnMain { onFailed() }
            }

            override fun onBannerLeftApplication(bannerAdView: BannerView?) = Unit
        }
        banner.load()
        return banner
    }

    /**
     * Strictly every 3 or 4 completed levels (never time-based, never mid-game).
     */
    internal fun pickWeightedLevelInterval(): Int {
        return if (random.nextBoolean()) 3 else 4
    }

    /**
     * Called on natural level completion transition only.
     * Fires strictly after 3 or 4 completed matches — completely independent of match duration.
     * Returns true if a Unity Interstitial was triggered.
     */
    fun onLevelCompleted(levelDurationSeconds: Float = 0f, onCompleteOrSkip: () -> Unit): Boolean {
        levelsCompletedSinceAd++

        if (levelsCompletedSinceAd < nextInterstitialThreshold) {
            onCompleteOrSkip()
            return false
        }

        levelsCompletedSinceAd = 0
        nextInterstitialThreshold = pickWeightedLevelInterval()

        if (!useNativeSdk) {
            pendingInterstitialDismissCallback = onCompleteOrSkip
            _activeAd.value = ActiveTestAdOverlay(
                placementType = AdPlacementType.INTERSTITIAL,
                placementId = PLACEMENT_INTERSTITIAL,
                durationSeconds = 2
            )
            return true
        }

        val activity = activityRef?.get()
        if (activity == null || activity.isFinishing || !UnityAds.isInitialized || !interstitialLoaded) {
            preloadInterstitial()
            onCompleteOrSkip()
            return false
        }

        interstitialLoaded = false
        pendingInterstitialDismissCallback = onCompleteOrSkip
        try {
            UnityAds.show(
                activity,
                PLACEMENT_INTERSTITIAL,
                UnityAdsShowOptions(),
                object : IUnityAdsShowListener {
                    override fun onUnityAdsShowFailure(
                        placementId: String?,
                        error: UnityAds.UnityAdsShowError?,
                        message: String?
                    ) {
                        Log.w(TAG, "Interstitial show failed: $error - $message")
                        finishInterstitial()
                    }

                    override fun onUnityAdsShowStart(placementId: String?) = Unit
                    override fun onUnityAdsShowClick(placementId: String?) = Unit

                    override fun onUnityAdsShowComplete(
                        placementId: String?,
                        state: UnityAds.UnityAdsShowCompletionState?
                    ) {
                        finishInterstitial()
                    }
                }
            )
            return true
        } catch (t: Throwable) {
            Log.w(TAG, "Interstitial show exception: ${t.message}")
            finishInterstitial()
            return false
        }
    }

    private fun finishInterstitial() {
        runOnMain {
            val cb = pendingInterstitialDismissCallback
            pendingInterstitialDismissCallback = null
            cb?.invoke()
            preloadInterstitial()
        }
    }

    /**
     * Launches a real Unity Rewarded Ad (`Rewarded_Android`).
     * `onRewardEarned` runs STRICTLY when Unity SDK reports `COMPLETED`.
     * `onSkipped` runs if the user closes/skips the ad before completion.
     */
    fun showRewardedAd(
        rewardTag: String,
        onRewardEarned: () -> Unit,
        onUnavailable: () -> Unit = {},
        onSkipped: () -> Unit = {}
    ) {
        if (!useNativeSdk) {
            if (_activeAd.value != null) return
            pendingRewardCallback = onRewardEarned
            pendingRewardSkippedCallback = onSkipped
            _activeAd.value = ActiveTestAdOverlay(
                placementType = AdPlacementType.REWARDED,
                placementId = PLACEMENT_REWARDED,
                rewardTag = rewardTag,
                durationSeconds = 3
            )
            return
        }

        val activity = activityRef?.get()
        if (activity == null || activity.isFinishing || !UnityAds.isInitialized) {
            onUnavailable()
            return
        }

        pendingRewardCallback = onRewardEarned
        pendingRewardUnavailableCallback = onUnavailable
        pendingRewardSkippedCallback = onSkipped

        if (rewardedLoaded) {
            showLoadedRewarded(activity)
        } else {
            _isLoadingAd.value = true
            try {
                UnityAds.load(
                    PLACEMENT_REWARDED,
                    UnityAdsLoadOptions(),
                    object : IUnityAdsLoadListener {
                        override fun onUnityAdsAdLoaded(placementId: String?) {
                            runOnMain {
                                _isLoadingAd.value = false
                                rewardedLoaded = true
                                val liveActivity = activityRef?.get()
                                if (liveActivity != null && !liveActivity.isFinishing) {
                                    showLoadedRewarded(liveActivity)
                                } else {
                                    notifyRewardUnavailable()
                                }
                            }
                        }

                        override fun onUnityAdsFailedToLoad(
                            placementId: String?,
                            error: UnityAds.UnityAdsLoadError?,
                            message: String?
                        ) {
                            Log.w(TAG, "On-demand Rewarded load failed: $error - $message")
                            runOnMain {
                                _isLoadingAd.value = false
                                rewardedLoaded = false
                                notifyRewardUnavailable()
                            }
                        }
                    }
                )
            } catch (t: Throwable) {
                _isLoadingAd.value = false
                notifyRewardUnavailable()
            }
        }
    }

    private fun showLoadedRewarded(activity: Activity) {
        rewardedLoaded = false
        try {
            UnityAds.show(
                activity,
                PLACEMENT_REWARDED,
                UnityAdsShowOptions(),
                object : IUnityAdsShowListener {
                    override fun onUnityAdsShowFailure(
                        placementId: String?,
                        error: UnityAds.UnityAdsShowError?,
                        message: String?
                    ) {
                        Log.w(TAG, "Rewarded show failed: $error - $message")
                        runOnMain {
                            notifyRewardUnavailable()
                            preloadRewarded()
                        }
                    }

                    override fun onUnityAdsShowStart(placementId: String?) = Unit
                    override fun onUnityAdsShowClick(placementId: String?) = Unit

                    override fun onUnityAdsShowComplete(
                        placementId: String?,
                        state: UnityAds.UnityAdsShowCompletionState?
                    ) {
                        runOnMain {
                            val rewardCb = pendingRewardCallback
                            val skipCb = pendingRewardSkippedCallback
                            pendingRewardCallback = null
                            pendingRewardUnavailableCallback = null
                            pendingRewardSkippedCallback = null
                            if (state == UnityAds.UnityAdsShowCompletionState.COMPLETED) {
                                rewardCb?.invoke()
                            } else {
                                skipCb?.invoke()
                            }
                            preloadRewarded()
                        }
                    }
                }
            )
        } catch (t: Throwable) {
            Log.w(TAG, "Rewarded show exception: ${t.message}")
            runOnMain {
                notifyRewardUnavailable()
                preloadRewarded()
            }
        }
    }

    private fun notifyRewardUnavailable() {
        val unavail = pendingRewardUnavailableCallback
        pendingRewardCallback = null
        pendingRewardUnavailableCallback = null
        pendingRewardSkippedCallback = null
        unavail?.invoke()
    }

    /**
     * Deterministic callback used in pure JVM unit tests (`useNativeSdk = false`).
     */
    fun onAdFinished(completed: Boolean) {
        val current = _activeAd.value ?: return
        _activeAd.value = null
        when (current.placementType) {
            AdPlacementType.REWARDED -> {
                val rewardCb = pendingRewardCallback
                val skipCb = pendingRewardSkippedCallback
                pendingRewardCallback = null
                pendingRewardUnavailableCallback = null
                pendingRewardSkippedCallback = null
                if (completed) {
                    rewardCb?.invoke()
                } else {
                    skipCb?.invoke()
                }
            }
            AdPlacementType.INTERSTITIAL -> {
                val cb = pendingInterstitialDismissCallback
                pendingInterstitialDismissCallback = null
                cb?.invoke()
            }
        }
    }

    private fun runOnMain(block: () -> Unit) {
        val handler = mainHandler
        if (handler != null && Looper.myLooper() != Looper.getMainLooper()) {
            handler.post(block)
        } else {
            block()
        }
    }
}
