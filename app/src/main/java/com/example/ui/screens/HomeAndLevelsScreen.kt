package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ads.UnityAdsManager
import com.example.data.PlayerProfile
import com.example.game.model.BubbleColor
import com.example.game.model.BubbleKind
import com.example.ui.ActivePopup
import com.example.ui.components.BubbleCanvasRenderer.drawGlossyBubble
import com.example.ui.components.DailyRewardPopup
import com.example.ui.components.FantasyBackdrop
import com.example.ui.components.GlossyCapsuleButton
import com.example.ui.components.GlossyHudCircleButton
import com.example.ui.components.ProfileStatsPopup
import com.example.ui.components.SettingsPopup
import com.example.ui.components.UnityHomeTopBannerSlot
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldPositive
import com.example.ui.theme.LuminousAqua
import com.example.ui.theme.MutedSkyText
import com.example.ui.theme.PanelBorderGlow
import com.example.ui.theme.SoftWhite
import com.example.ui.theme.WarmGold
import com.example.ui.theme.formatGameNumber

@Composable
fun HomeScreen(
    profile: PlayerProfile,
    activePopup: ActivePopup,
    adsManager: UnityAdsManager,
    isSdkInitialized: Boolean,
    canClaimDailyToday: Boolean,
    onPlayOpenLevels: () -> Unit,
    onOpenLevels: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenAwards: () -> Unit,
    onOpenPopup: (ActivePopup) -> Unit,
    onClosePopup: () -> Unit,
    onToggleQuickMute: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: (Boolean) -> Unit,
    onChangeMusicVolume: (Float) -> Unit,
    onChangeSfxVolume: (Float) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onToggleColorBlind: (Boolean) -> Unit,
    onResetProgress: () -> Unit,
    onClaimDaily: () -> Unit
) {
    val totalStars = profile.levelStars.values.sum()
    val hasSavedProgress = profile.highestUnlockedLevel > 1 || profile.totalPopped > 0
    val isMuted = !profile.musicEnabled && !profile.soundEnabled
    val awardsReady = hasClaimableAchievement(profile)

    val infiniteTransition = rememberInfiniteTransition(label = "homeBob")
    val bobY by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logoBobY"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen")
    ) {
        FantasyBackdrop(theme = profile.selectedTheme)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Area: Optional real Unity BannerView (0dp if not loaded, zero placeholder text) + Top Game Bar
            Column(modifier = Modifier.fillMaxWidth()) {
                UnityHomeTopBannerSlot(
                    adsManager = adsManager,
                    isSdkInitialized = isSdkInitialized
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: Profile / Classic Rank & Stars pill
                    Row(
                        modifier = Modifier
                            .height(46.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xCC0D1A47))
                            .border(1.2.dp, PanelBorderGlow.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                            .clickable(role = Role.Button) { onOpenPopup(ActivePopup.PROFILE) }
                            .padding(start = 6.dp, end = 12.dp)
                            .testTag("home_profile_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(LuminousAqua.copy(alpha = 0.22f))
                                .border(1.dp, CyanGlow.copy(alpha = 0.45f), RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = "Player Profile",
                                tint = CyanGlow,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.Center) {
                            Text(
                                text = "Classic Rank",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MutedSkyText,
                                    fontSize = 10.sp
                                ),
                                maxLines = 1
                            )
                            Text(
                                text = "${formatGameNumber(totalStars)} Stars",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = WarmGold,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1
                            )
                        }
                    }

                    // Right: Coin Counter (+) + Quick Mute + Settings
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CoinCounterPill(
                            coins = profile.coins,
                            showPlus = true,
                            onClick = onOpenShop
                        )

                        GlossyHudCircleButton(
                            icon = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = stringResource(R.string.cd_sound_toggle),
                            onClick = onToggleQuickMute,
                            modifier = Modifier.testTag("home_mute_button")
                        )

                        GlossyHudCircleButton(
                            icon = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.cd_settings),
                            onClick = { onOpenPopup(ActivePopup.SETTINGS) },
                            modifier = Modifier.testTag("home_settings_button")
                        )
                    }
                }
            }

            // Central Hero Area: Halo + Bobbing Logo + Decorative Bubbles + Current Level + Dominant PLAY CTA
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.offset(y = bobY.dp)
                ) {
                    Canvas(modifier = Modifier.size(230.dp, 130.dp)) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    CyanGlow.copy(alpha = 0.28f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width / 2f, size.height / 2f),
                                radius = size.width * 0.55f
                            ),
                            radius = size.width * 0.55f,
                            center = Offset(size.width / 2f, size.height / 2f)
                        )
                        val r = size.height * 0.27f
                        val skin = profile.selectedBubbleSkin
                        drawGlossyBubble(Offset(size.width * 0.20f, size.height * 0.60f), r * 0.88f, BubbleColor.RED, BubbleKind.NORMAL, skin = skin)
                        drawGlossyBubble(Offset(size.width * 0.80f, size.height * 0.60f), r * 0.88f, BubbleColor.GREEN, BubbleKind.NORMAL, skin = skin)
                        drawGlossyBubble(Offset(size.width * 0.36f, size.height * 0.36f), r * 0.94f, BubbleColor.PURPLE, BubbleKind.NORMAL, skin = skin)
                        drawGlossyBubble(Offset(size.width * 0.64f, size.height * 0.36f), r * 0.94f, BubbleColor.YELLOW, BubbleKind.NORMAL, skin = skin)
                        drawGlossyBubble(Offset(size.width * 0.50f, size.height * 0.54f), r * 1.08f, BubbleColor.BLUE, BubbleKind.NORMAL, skin = skin)
                    }
                }

                Text(
                    text = "BUBBLE POP",
                    style = MaterialTheme.typography.displayLarge.copy(
                        color = WarmGold,
                        fontSize = 38.sp,
                        letterSpacing = 1.6.sp,
                        shadow = Shadow(color = Color(0xEE040C2A), offset = Offset(0f, 5f), blurRadius = 10f)
                    ),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "KINGDOM",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        color = CyanGlow,
                        letterSpacing = 4.2.sp,
                        shadow = Shadow(color = Color(0xEE040C2A), offset = Offset(0f, 3f), blurRadius = 8f)
                    )
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Stitch-inspired tactile CONTINUE · LEVEL X > pill above PLAY CTA
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF0A1438))
                        .clickable(role = Role.Button, onClick = onPlayOpenLevels)
                        .padding(bottom = 3.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xEE182A66))
                            .border(1.2.dp, CyanGlow.copy(alpha = 0.5f), RoundedCornerShape(50))
                            .padding(horizontal = 16.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(EmeraldPositive)
                        )
                        Text(
                            text = if (hasSavedProgress) {
                                "CONTINUE · LEVEL ${formatGameNumber(profile.highestUnlockedLevel)}"
                            } else {
                                "LEVEL ${formatGameNumber(profile.highestUnlockedLevel)}"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = SoftWhite,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                                fontFeatureSettings = "tnum"
                            )
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = CyanGlow,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Dominant Green Tactile PLAY CTA -> Opens Levels Screen per user's flow!
                GlossyCapsuleButton(
                    text = stringResource(R.string.action_play),
                    icon = Icons.Rounded.PlayArrow,
                    topColor = Color(0xFF42E68A),
                    bottomColor = Color(0xFF139E4C),
                    onClick = onPlayOpenLevels,
                    modifier = Modifier
                        .fillMaxWidth(0.80f)
                        .height(62.dp)
                        .testTag("home_play_button")
                )
            }

            // Bottom 4-Column Action Dock (Levels, Daily, Shop, Awards) + Single-line Hint
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HomeDockTile(
                        icon = Icons.Rounded.GridView,
                        iconTint = CyanGlow,
                        label = stringResource(R.string.action_levels),
                        badgeDot = false,
                        onClick = onOpenLevels,
                        tag = "home_levels_button",
                        modifier = Modifier.weight(1f)
                    )
                    HomeDockTile(
                        icon = Icons.Rounded.CardGiftcard,
                        iconTint = WarmGold,
                        label = "Daily",
                        badgeDot = canClaimDailyToday,
                        onClick = { onOpenPopup(ActivePopup.DAILY_REWARD) },
                        tag = "home_daily_button",
                        modifier = Modifier.weight(1f)
                    )
                    HomeDockTile(
                        icon = Icons.Rounded.ShoppingBag,
                        iconTint = EmeraldPositive,
                        label = "Shop",
                        badgeDot = false,
                        onClick = onOpenShop,
                        tag = "home_shop_button",
                        modifier = Modifier.weight(1f)
                    )
                    HomeDockTile(
                        icon = Icons.Rounded.EmojiEvents,
                        iconTint = Color(0xFFD68BFF),
                        label = "Awards",
                        badgeDot = awardsReady,
                        onClick = onOpenAwards,
                        tag = "home_awards_button",
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Drag to Aim · Drag Down to Cancel · Tap Reserve to Swap",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MutedSkyText.copy(alpha = 0.8f),
                        fontSize = 11.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Home Popups (Settings, Daily Reward, Profile Stats)
        when (activePopup) {
            ActivePopup.SETTINGS -> SettingsPopup(
                profile = profile,
                onToggleSound = onToggleSound,
                onToggleMusic = onToggleMusic,
                onChangeMusicVolume = onChangeMusicVolume,
                onChangeSfxVolume = onChangeSfxVolume,
                onToggleVibration = onToggleVibration,
                onToggleColorBlind = onToggleColorBlind,
                onResetProgress = onResetProgress,
                onDismiss = onClosePopup
            )
            ActivePopup.DAILY_REWARD -> DailyRewardPopup(
                streak = profile.dailyStreak,
                canClaimToday = canClaimDailyToday,
                onClaim = onClaimDaily,
                onDismiss = onClosePopup
            )
            ActivePopup.PROFILE -> ProfileStatsPopup(
                profile = profile,
                onDismiss = onClosePopup
            )
            else -> Unit
        }
    }
}

@Composable
private fun HomeDockTile(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    badgeDot: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = tween(80),
        label = "dockScale"
    )
    val pressOffsetY by animateDpAsState(
        targetValue = if (isPressed) 2.dp else 0.dp,
        animationSpec = tween(80),
        label = "dockOffsetY"
    )

    Box(
        modifier = modifier
            .height(74.dp)
            .scale(scale)
            .offset(y = pressOffsetY)
            .shadow(if (isPressed) 2.dp else 6.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF071236))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(bottom = if (isPressed) 1.dp else 4.dp)
            .testTag(tag)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xEE1F3A82), Color(0xEE112258)))
                )
                .border(
                    1.2.dp,
                    Brush.verticalGradient(listOf(PanelBorderGlow.copy(alpha = 0.55f), Color.Transparent)),
                    RoundedCornerShape(20.dp)
                )
                .padding(vertical = 6.dp, horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Stitch-inspired colorful circular icon badge
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(iconTint.copy(alpha = 0.2f))
                        .border(1.2.dp, iconTint.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = iconTint,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = SoftWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    ),
                    maxLines = 1
                )
            }
            if (badgeDot) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 5.dp, end = 6.dp)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(CoralDanger)
                        .border(1.5.dp, Color(0xFF0D1E52), CircleShape)
                )
            }
        }
    }
}

@Composable
fun LevelsScreen(
    profile: PlayerProfile,
    onSelectLevel: (Int) -> Unit,
    onOpenShop: () -> Unit,
    onBack: () -> Unit
) {
    val visibleLevelCount = ((profile.highestUnlockedLevel + 39) / 10) * 10

    Box(modifier = Modifier.fillMaxSize()) {
        FantasyBackdrop(theme = profile.selectedTheme, extraScrimAlpha = 0.22f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GlossyHudCircleButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    onClick = onBack,
                    modifier = Modifier.testTag("levels_back_button")
                )
                Text(
                    text = stringResource(R.string.title_levels),
                    style = MaterialTheme.typography.headlineMedium.copy(color = WarmGold)
                )
                CoinCounterPill(coins = profile.coins, showPlus = false, onClick = onOpenShop)
            }

            // Stitch-inspired Star Progress + Quick Jump-to-Current Strip
            val totalStars = profile.levelStars.values.sum()
            val maxUnlockedStars = (profile.highestUnlockedLevel * 3).coerceAtLeast(3)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xBB0D1B4A))
                    .border(1.dp, PanelBorderGlow.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = WarmGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "${formatGameNumber(totalStars)} / ${formatGameNumber(maxUnlockedStars)} Stars",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = SoftWhite,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(LuminousAqua)
                        .clickable(role = Role.Button) { onSelectLevel(profile.highestUnlockedLevel) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("levels_jump_current"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = null,
                        tint = DeepNavy,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "LV. ${formatGameNumber(profile.highestUnlockedLevel)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = DeepNavy,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(visibleLevelCount, key = { it + 1 }) { index ->
                    val levelNum = index + 1
                    val unlocked = levelNum <= profile.highestUnlockedLevel
                    val isCurrent = levelNum == profile.highestUnlockedLevel
                    val stars = profile.levelStars[levelNum] ?: 0
                    LevelTile(
                        levelNumber = levelNum,
                        unlocked = unlocked,
                        isCurrent = isCurrent,
                        stars = stars,
                        onClick = { if (unlocked) onSelectLevel(levelNum) }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                GlossyCapsuleButton(
                    text = "Play Level ${formatGameNumber(profile.highestUnlockedLevel)}",
                    icon = Icons.Rounded.PlayArrow,
                    onClick = { onSelectLevel(profile.highestUnlockedLevel) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun LevelTile(
    levelNumber: Int,
    unlocked: Boolean,
    isCurrent: Boolean,
    stars: Int,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && unlocked) 0.94f else 1f,
        animationSpec = tween(80),
        label = "levelTileScale"
    )
    val lipColor = when {
        isCurrent -> Color(0xFFB36200)
        unlocked -> Color(0xFF0A1C54)
        else -> Color(0x8808112E)
    }
    val bgBrush = when {
        isCurrent -> Brush.verticalGradient(listOf(CyanGlow, LuminousAqua))
        unlocked -> Brush.verticalGradient(listOf(Color(0xFF26459E), Color(0xFF162C6E)))
        else -> Brush.verticalGradient(listOf(Color(0xAA16234D), Color(0xAA0E1838)))
    }

    Box(
        modifier = Modifier
            .height(78.dp)
            .scale(scale)
            .shadow(if (isCurrent) 10.dp else 4.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(lipColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = unlocked,
                role = Role.Button,
                onClick = onClick
            )
            .padding(bottom = if (isPressed && unlocked) 1.dp else 4.dp)
            .testTag("level_tile_$levelNumber")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(20.dp))
                .background(bgBrush)
                .border(
                    width = if (isCurrent) 2.4.dp else 1.2.dp,
                    color = when {
                        isCurrent -> WarmGold
                        unlocked -> CyanGlow.copy(alpha = 0.45f)
                        else -> Color(0x337B98CF)
                    },
                    shape = RoundedCornerShape(20.dp)
                )
                .padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (unlocked) {
                Text(
                    text = formatGameNumber(levelNumber),
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = if (isCurrent) DeepNavy else SoftWhite,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                if (isCurrent) {
                    Text(
                        text = "PLAY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = DeepNavy,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                        for (s in 1..3) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = if (stars >= s) WarmGold else Color(0x44FFFFFF),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = formatGameNumber(levelNumber),
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = MutedSkyText.copy(alpha = 0.55f),
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Locked",
                    tint = MutedSkyText.copy(alpha = 0.55f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun CoinCounterPill(
    coins: Int,
    showPlus: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .height(44.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xDD0D1A47))
            .border(1.2.dp, WarmGold.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 10.dp, end = if (showPlus) 6.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.MonetizationOn,
            contentDescription = null,
            tint = WarmGold,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = formatGameNumber(coins),
            style = MaterialTheme.typography.titleMedium.copy(
                color = WarmGold,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                fontFeatureSettings = "tnum"
            ),
            maxLines = 1
        )
        if (showPlus) {
            Spacer(modifier = Modifier.width(1.dp))
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(EmeraldPositive),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Open Shop",
                    tint = DeepNavy,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
