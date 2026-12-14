package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.Gravity
import android.widget.FrameLayout
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.ads.UnityAdsManager
import com.example.game.model.GameTheme
import com.unity3d.services.banners.BannerView

/**
 * Full-bleed twilight fantasy sky backdrop tinted dynamically by the equipped GameTheme.
 */
@Composable
fun FantasyBackdrop(
    theme: GameTheme,
    extraScrimAlpha: Float = 0f,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(theme.bgTop)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_sky_castle_bg_1797261585185),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            theme.bgTop.copy(alpha = (theme.tintAlpha + extraScrimAlpha).coerceIn(0f, 0.85f)),
                            theme.bgMid.copy(alpha = (theme.tintAlpha * 0.72f + extraScrimAlpha * 0.6f).coerceIn(0f, 0.80f)),
                            theme.bgBottom.copy(alpha = (theme.tintAlpha + extraScrimAlpha).coerceIn(0f, 0.85f))
                        )
                    )
                )
        )
    }
}

/**
 * Real Unity Ads SDK BannerView hosted cleanly at the top of the Home Screen.
 * Collapses cleanly to 0.dp with ZERO visible text unless Unity SDK delivers a live/test banner.
 */
@Composable
fun UnityHomeTopBannerSlot(
    adsManager: UnityAdsManager,
    isSdkInitialized: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var isBannerLoaded by remember { mutableStateOf(false) }
    var bannerViewRef by remember { mutableStateOf<BannerView?>(null) }

    DisposableEffect(activity, isSdkInitialized) {
        if (activity != null && isSdkInitialized) {
            val view = runCatching {
                adsManager.createHomeBannerView(
                    activity = activity,
                    onLoaded = { isBannerLoaded = true },
                    onFailed = { isBannerLoaded = false }
                )
            }.getOrNull()
            bannerViewRef = view
        }
        onDispose {
            runCatching { bannerViewRef?.destroy() }
            bannerViewRef = null
            isBannerLoaded = false
        }
    }

    val liveBanner = bannerViewRef
    if (liveBanner != null) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(if (isBannerLoaded) 52.dp else 0.dp)
                .testTag("home_top_banner_slot"),
            contentAlignment = Alignment.Center
        ) {
            AndroidView(
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        val lp = FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.WRAP_CONTENT,
                            FrameLayout.LayoutParams.WRAP_CONTENT,
                            Gravity.CENTER
                        )
                        (liveBanner.parent as? android.view.ViewGroup)?.removeView(liveBanner)
                        addView(liveBanner, lp)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
