package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PlayerProfile
import com.example.game.model.AchievementDef
import com.example.game.model.AchievementsCatalog
import com.example.game.model.BoosterPricing
import com.example.game.model.BoosterType
import com.example.game.model.BubbleColor
import com.example.game.model.BubbleKind
import com.example.game.model.BubbleSkin
import com.example.game.model.CannonSkin
import com.example.game.model.GameTheme
import com.example.ui.components.BubbleCanvasRenderer.drawGlossyBubble
import com.example.ui.components.FantasyBackdrop
import com.example.ui.components.GlossyHudCircleButton
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldPositive
import com.example.ui.theme.LuminousAqua
import com.example.ui.theme.MutedSkyText
import com.example.ui.theme.PanelBorderGlow
import com.example.ui.theme.PanelNavy
import com.example.ui.theme.PanelNavyLight
import com.example.ui.theme.SoftWhite
import com.example.ui.theme.WarmGold
import com.example.ui.theme.formatGameNumber

@Composable
fun ShopScreen(
    profile: PlayerProfile,
    onSelectOrBuyBubbleSkin: (BubbleSkin) -> Unit,
    onWatchAdForBubbleSkin: (BubbleSkin) -> Unit,
    onSelectOrBuyCannonSkin: (CannonSkin) -> Unit,
    onWatchAdForCannonSkin: (CannonSkin) -> Unit,
    onSelectOrBuyTheme: (GameTheme) -> Unit,
    onWatchAdForTheme: (GameTheme) -> Unit,
    onBuyBooster: (BoosterType, Int) -> Unit,
    onWatchAdForBooster: (BoosterType) -> Unit,
    onBack: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Bubbles, 1=Cannons, 2=Themes, 3=Boosters
    val tabs = listOf("Bubbles", "Cannons", "Themes", "Boosters")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("shop_screen")
    ) {
        FantasyBackdrop(theme = profile.selectedTheme, extraScrimAlpha = 0.25f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GlossyHudCircleButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    onClick = onBack,
                    modifier = Modifier.testTag("shop_back_button")
                )
                Text(
                    text = "SHOP",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        color = SoftWhite,
                        fontWeight = FontWeight.Bold,
                        shadow = Shadow(color = DeepNavy, offset = Offset(0f, 3f), blurRadius = 6f)
                    )
                )
                ShopCoinPill(coins = profile.coins)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 4 Category Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xBB091742))
                    .border(1.dp, PanelBorderGlow.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                tabs.forEachIndexed { idx, label ->
                    val active = selectedTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (active) LuminousAqua else Color.Transparent)
                            .clickable(role = Role.Button) { selectedTab = idx }
                            .testTag("shop_tab_${label.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = if (active) DeepNavy else MutedSkyText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            ),
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Grid Content
            when (selectedTab) {
                0 -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(BubbleSkin.entries, key = { it.name }) { skin ->
                            val owned = skin in profile.unlockedBubbleSkins
                            val equipped = profile.selectedBubbleSkin == skin
                            ShopCollectibleCard(
                                title = skin.displayName,
                                description = skin.description,
                                price = skin.coinCost,
                                owned = owned,
                                equipped = equipped,
                                canAfford = profile.coins >= skin.coinCost,
                                onPrimaryClick = { onSelectOrBuyBubbleSkin(skin) },
                                onRewardClick = { onWatchAdForBubbleSkin(skin) },
                                tagPrefix = "bubble_skin_${skin.name.lowercase()}"
                            ) {
                                Canvas(modifier = Modifier.size(106.dp, 46.dp)) {
                                    val cy = size.height * 0.52f
                                    drawGlossyBubble(Offset(size.width * 0.22f, cy), 15.dp.toPx(), BubbleColor.RED, BubbleKind.NORMAL, skin = skin)
                                    drawGlossyBubble(Offset(size.width * 0.50f, cy), 17.dp.toPx(), BubbleColor.BLUE, BubbleKind.NORMAL, skin = skin)
                                    drawGlossyBubble(Offset(size.width * 0.78f, cy), 15.dp.toPx(), BubbleColor.YELLOW, BubbleKind.NORMAL, skin = skin)
                                }
                            }
                        }
                    }
                }
                1 -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(CannonSkin.entries, key = { it.name }) { skin ->
                            val owned = skin in profile.unlockedCannonSkins
                            val equipped = profile.selectedCannonSkin == skin
                            ShopCollectibleCard(
                                title = skin.displayName,
                                description = skin.description,
                                price = skin.coinCost,
                                owned = owned,
                                equipped = equipped,
                                canAfford = profile.coins >= skin.coinCost,
                                onPrimaryClick = { onSelectOrBuyCannonSkin(skin) },
                                onRewardClick = { onWatchAdForCannonSkin(skin) },
                                tagPrefix = "cannon_skin_${skin.name.lowercase()}"
                            ) {
                                Canvas(modifier = Modifier.size(54.dp)) {
                                    val center = Offset(size.width / 2f, size.height / 2f)
                                    val r = size.minDimension * 0.42f
                                    drawCircle(color = skin.secondaryColor, radius = r, center = center)
                                    drawCircle(color = skin.primaryColor, radius = r, center = center, style = Stroke(width = 6f))
                                    drawCircle(color = skin.accentColor.copy(alpha = 0.85f), radius = r * 0.44f, center = center)
                                }
                            }
                        }
                    }
                }
                2 -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(GameTheme.entries, key = { it.name }) { themeItem ->
                            val owned = themeItem in profile.unlockedThemes
                            val equipped = profile.selectedTheme == themeItem
                            ShopCollectibleCard(
                                title = themeItem.displayName,
                                description = themeItem.description,
                                price = themeItem.coinCost,
                                owned = owned,
                                equipped = equipped,
                                canAfford = profile.coins >= themeItem.coinCost,
                                onPrimaryClick = { onSelectOrBuyTheme(themeItem) },
                                onRewardClick = { onWatchAdForTheme(themeItem) },
                                tagPrefix = "theme_${themeItem.name.lowercase()}"
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(themeItem.bgTop, themeItem.bgMid, themeItem.bgBottom)
                                            )
                                        )
                                        .border(1.2.dp, themeItem.accentColor.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                                )
                            }
                        }
                    }
                }
                else -> {
                    val boosterItems = listOf(
                        Triple(BoosterType.SWAP, "Smart Swap", BoosterPricing.SWAP_COST),
                        Triple(BoosterType.AIM_ASSIST, "Aim Assist", BoosterPricing.AIM_ASSIST_COST),
                        Triple(BoosterType.RAINBOW, "Rainbow Orb", BoosterPricing.RAINBOW_COST),
                        Triple(BoosterType.BOMB, "Bomb Blast", BoosterPricing.BOMB_COST)
                    )
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(boosterItems, key = { it.first.name }) { (type, title, price) ->
                            val qty = profile.boosters.countOf(type)
                            val desc = when (type) {
                                BoosterType.SWAP -> "Refresh your 3-bubble queue"
                                BoosterType.AIM_ASSIST -> "Extended bounce guide"
                                BoosterType.RAINBOW -> "Matches every touching color"
                                BoosterType.BOMB -> "Blasts surrounding cluster"
                                BoosterType.EXTRA_SHOTS -> "Adds 5 extra shots anytime"
                            }
                            ShopCollectibleCard(
                                title = title,
                                description = "$desc (Owned: $qty)",
                                price = price,
                                owned = false,
                                equipped = false,
                                canAfford = profile.coins >= price,
                                onPrimaryClick = { onBuyBooster(type, price) },
                                onRewardClick = { onWatchAdForBooster(type) },
                                tagPrefix = "booster_${type.name.lowercase()}"
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x8815337A))
                                        .border(1.5.dp, CyanGlow.copy(alpha = 0.6f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    when (type) {
                                        BoosterType.SWAP -> Icon(Icons.Rounded.Autorenew, null, tint = SoftWhite, modifier = Modifier.size(28.dp))
                                        BoosterType.AIM_ASSIST -> Icon(Icons.Rounded.MyLocation, null, tint = CyanGlow, modifier = Modifier.size(28.dp))
                                        BoosterType.RAINBOW -> Canvas(Modifier.size(32.dp)) {
                                            drawGlossyBubble(Offset(size.width / 2f, size.height / 2f), size.minDimension * 0.46f, BubbleColor.BLUE, BubbleKind.RAINBOW, timeSec = 1f)
                                        }
                                        BoosterType.BOMB -> Canvas(Modifier.size(32.dp)) {
                                            drawGlossyBubble(Offset(size.width * 0.45f, size.height * 0.56f), size.minDimension * 0.40f, BubbleColor.RED, BubbleKind.BOMB, timeSec = 0.6f)
                                        }
                                        BoosterType.EXTRA_SHOTS -> Text("+5", style = MaterialTheme.typography.titleLarge.copy(color = WarmGold, fontWeight = FontWeight.Bold))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopCollectibleCard(
    title: String,
    description: String,
    price: Int,
    owned: Boolean,
    equipped: Boolean,
    canAfford: Boolean,
    onPrimaryClick: () -> Unit,
    onRewardClick: () -> Unit,
    tagPrefix: String,
    preview: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(listOf(PanelNavyLight.copy(alpha = 0.94f), PanelNavy.copy(alpha = 0.95f))))
            .border(
                width = if (equipped) 2.dp else 1.2.dp,
                color = if (equipped) CyanGlow else PanelBorderGlow.copy(alpha = 0.4f),
                shape = RoundedCornerShape(24.dp)
            )
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            contentAlignment = Alignment.Center
        ) {
            preview()
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                color = SoftWhite,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall.copy(
                color = MutedSkyText,
                fontSize = 11.sp,
                lineHeight = 14.sp
            ),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.height(30.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (owned) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (equipped) EmeraldPositive.copy(alpha = 0.25f)
                        else Color(0xFF2166E8)
                    )
                    .border(
                        width = 1.dp,
                        color = if (equipped) EmeraldPositive else CyanGlow.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable(role = Role.Button, onClick = onPrimaryClick)
                    .testTag("${tagPrefix}_select"),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (equipped) {
                    Icon(Icons.Rounded.Check, null, tint = EmeraldPositive, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = if (equipped) "Equipped" else "Equip",
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = if (equipped) EmeraldPositive else SoftWhite,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        } else {
            // Dual Option: Coin Buy OR Rewarded Ad Free Unlock
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (canAfford) Brush.verticalGradient(listOf(WarmGold, AmberGold))
                            else Brush.verticalGradient(listOf(Color(0xFF3A4972), Color(0xFF253152)))
                        )
                        .clickable(enabled = canAfford, role = Role.Button, onClick = onPrimaryClick)
                        .testTag("${tagPrefix}_buy_coins"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.MonetizationOn,
                        null,
                        tint = if (canAfford) DeepNavy else MutedSkyText,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = formatGameNumber(price),
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = if (canAfford) DeepNavy else MutedSkyText,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF42E68A), Color(0xFF139E4C))))
                        .clickable(role = Role.Button, onClick = onRewardClick)
                        .testTag("${tagPrefix}_reward"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.PlayCircle, null, tint = DeepNavy, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "Free",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = DeepNavy,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun AwardsScreen(
    profile: PlayerProfile,
    onClaimAchievement: (AchievementDef) -> Unit,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("awards_screen")
    ) {
        FantasyBackdrop(theme = profile.selectedTheme, extraScrimAlpha = 0.25f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GlossyHudCircleButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    onClick = onBack,
                    modifier = Modifier.testTag("awards_back_button")
                )
                Text(
                    text = "AWARDS",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        color = SoftWhite,
                        fontWeight = FontWeight.Bold,
                        shadow = Shadow(color = DeepNavy, offset = Offset(0f, 3f), blurRadius = 6f)
                    )
                )
                ShopCoinPill(coins = profile.coins)
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 20.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(AchievementsCatalog.all, key = { it.id }) { ach ->
                    val current = achievementMetricFor(ach.id, profile)
                    val completed = current >= ach.target
                    val claimed = ach.id in profile.claimedAchievements
                    val pct = (current.toFloat() / ach.target.coerceAtLeast(1)).coerceIn(0f, 1f)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Brush.verticalGradient(listOf(PanelNavyLight.copy(alpha = 0.94f), PanelNavy.copy(alpha = 0.95f))))
                            .border(
                                width = 1.2.dp,
                                color = if (completed && !claimed) WarmGold else PanelBorderGlow.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(22.dp)
                            )
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    when {
                                        claimed -> EmeraldPositive.copy(alpha = 0.22f)
                                        completed -> WarmGold.copy(alpha = 0.22f)
                                        else -> Color(0x660B1842)
                                    }
                                )
                                .border(
                                    1.2.dp,
                                    when {
                                        claimed -> EmeraldPositive
                                        completed -> WarmGold
                                        else -> Color(0x4478A4E8)
                                    },
                                    RoundedCornerShape(16.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = when {
                                    claimed -> EmeraldPositive
                                    completed -> WarmGold
                                    else -> MutedSkyText
                                },
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = ach.title,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = SoftWhite,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${formatGameNumber(minOf(current, ach.target))}/${formatGameNumber(ach.target)}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = CyanGlow,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                            }
                            Text(
                                text = ach.description,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = MutedSkyText,
                                    fontSize = 12.sp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0xCC091233))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(pct)
                                        .clip(RoundedCornerShape(50))
                                        .background(if (completed) EmeraldPositive else LuminousAqua)
                                )
                            }
                        }

                        when {
                            claimed -> {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(EmeraldPositive.copy(alpha = 0.2f))
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Rounded.Check, null, tint = EmeraldPositive, modifier = Modifier.size(14.dp))
                                    Text("Done", style = MaterialTheme.typography.labelMedium.copy(color = EmeraldPositive, fontWeight = FontWeight.Bold))
                                }
                            }
                            completed -> {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Brush.verticalGradient(listOf(WarmGold, AmberGold)))
                                        .clickable(role = Role.Button) { onClaimAchievement(ach) }
                                        .padding(horizontal = 10.dp, vertical = 9.dp)
                                        .testTag("claim_award_${ach.id}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Rounded.MonetizationOn, null, tint = DeepNavy, modifier = Modifier.size(15.dp))
                                    Text(
                                        "+${formatGameNumber(ach.rewardCoins)}",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = DeepNavy,
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
                                }
                            }
                            else -> {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0x880B153B))
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Rounded.MonetizationOn, null, tint = WarmGold.copy(alpha = 0.8f), modifier = Modifier.size(14.dp))
                                    Text(
                                        formatGameNumber(ach.rewardCoins),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = WarmGold.copy(alpha = 0.85f),
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

fun achievementMetricFor(id: String, profile: PlayerProfile): Int = when (id) {
    "first_pop", "bubble_master" -> profile.totalPopped
    "beginner_clear", "ten_levels" -> profile.totalLevelsWon
    "combo_ace" -> profile.bestCombo
    "perfect_star" -> profile.levelStars.values.count { it >= 3 }
    else -> 0
}

fun hasClaimableAchievement(profile: PlayerProfile): Boolean =
    AchievementsCatalog.all.any { ach ->
        ach.id !in profile.claimedAchievements && achievementMetricFor(ach.id, profile) >= ach.target
    }

@Composable
private fun ShopCoinPill(coins: Int) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xDD0D1A47))
            .border(1.2.dp, WarmGold.copy(alpha = 0.55f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = WarmGold, modifier = Modifier.size(18.dp))
        Text(
            text = formatGameNumber(coins),
            style = MaterialTheme.typography.titleMedium.copy(
                color = WarmGold,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            )
        )
    }
}
