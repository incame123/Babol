package com.example.game.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BubbleBlueDark
import com.example.ui.theme.BubbleBlueLight
import com.example.ui.theme.BubbleBlueMid
import com.example.ui.theme.BubbleGreenDark
import com.example.ui.theme.BubbleGreenLight
import com.example.ui.theme.BubbleGreenMid
import com.example.ui.theme.BubbleOrangeDark
import com.example.ui.theme.BubbleOrangeLight
import com.example.ui.theme.BubbleOrangeMid
import com.example.ui.theme.BubblePurpleDark
import com.example.ui.theme.BubblePurpleLight
import com.example.ui.theme.BubblePurpleMid
import com.example.ui.theme.BubbleRedDark
import com.example.ui.theme.BubbleRedLight
import com.example.ui.theme.BubbleRedMid
import com.example.ui.theme.BubbleYellowDark
import com.example.ui.theme.BubbleYellowLight
import com.example.ui.theme.BubbleYellowMid

data class Vec2(val x: Float, val y: Float)

enum class BubbleColor(
    val light: Color,
    val mid: Color,
    val dark: Color,
    val symbol: String
) {
    RED(BubbleRedLight, BubbleRedMid, BubbleRedDark, "♥"),
    GREEN(BubbleGreenLight, BubbleGreenMid, BubbleGreenDark, "♣"),
    YELLOW(BubbleYellowLight, BubbleYellowMid, BubbleYellowDark, "★"),
    BLUE(BubbleBlueLight, BubbleBlueMid, BubbleBlueDark, "◆"),
    PURPLE(BubblePurpleLight, BubblePurpleMid, BubblePurpleDark, "●"),
    ORANGE(BubbleOrangeLight, BubbleOrangeMid, BubbleOrangeDark, "▲");

    companion object {
        fun forCount(count: Int): List<BubbleColor> = entries.take(count.coerceIn(3, entries.size))
    }
}

enum class BubbleKind {
    NORMAL,
    RAINBOW,
    BOMB,
    STAR,
    STONE
}

enum class BubbleSkin(
    val displayName: String,
    val description: String,
    val coinCost: Int
) {
    CLASSIC("Classic Gloss", "Signature glossy jewel bubbles", 0),
    CRYSTAL("Crystal Facets", "Cut-gem brilliance with crisp edges", 1800),
    NEON_PEARL("Pearl Drops", "Soft iridescent luminous sheen", 2800),
    ROYAL_CANDY("Starlight Orbs", "Royal gold-rimmed starlit glow", 4200)
}

enum class CannonSkin(
    val displayName: String,
    val description: String,
    val coinCost: Int,
    val primaryColor: Color,
    val secondaryColor: Color,
    val accentColor: Color
) {
    ROYAL_GOLD(
        "Royal Gold",
        "Sapphire pedestal with golden crest",
        0,
        Color(0xFFFACC15),
        Color(0xFF1D4ED8),
        Color(0xFFFEF08A)
    ),
    SAPPHIRE_FROST(
        "Sun Crown",
        "Polished sunburst gold & amber cradle",
        2200,
        Color(0xFFFDE047),
        Color(0xFFB45309),
        Color(0xFFFEF9C3)
    ),
    LAGOON_MINT(
        "Lagoon Mint",
        "Fresh emerald & seafoam royal trim",
        3400,
        Color(0xFF34D399),
        Color(0xFF047857),
        Color(0xFFD1FAE5)
    ),
    AMETHYST_CROWN(
        "Starlight Nova",
        "Twilight violet & rose chrome finish",
        4800,
        Color(0xFFC084FC),
        Color(0xFF6B21A8),
        Color(0xFFF5D0FE)
    )
}

enum class GameTheme(
    val displayName: String,
    val description: String,
    val coinCost: Int,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val tintAlpha: Float,
    val accentColor: Color
) {
    STARLIT_CASTLE(
        "Starlit Castle",
        "Royal sapphire fantasy sky & castle",
        0,
        Color(0xFF041242),
        Color(0xFF0D2E8A),
        Color(0xFF06164D),
        0.18f,
        Color(0xFF38BDF8)
    ),
    AURORA_BOREALIS(
        "Aurora Borealis",
        "Teal & indigo northern sky shimmer",
        2500,
        Color(0xFF052238),
        Color(0xFF0E4863),
        Color(0xFF061A2E),
        0.46f,
        Color(0xFF2DD4BF)
    ),
    TWILIGHT_KINGDOM(
        "Twilight Kingdom",
        "Deep violet & enchanted dusk glow",
        3800,
        Color(0xFF1D0F42),
        Color(0xFF371E72),
        Color(0xFF13092C),
        0.48f,
        Color(0xFFF472B6)
    ),
    EMERALD_GROVE(
        "Emerald Grove",
        "Starlit enchanted forest evening",
        5200,
        Color(0xFF062426),
        Color(0xFF0E4542),
        Color(0xFF041819),
        0.48f,
        Color(0xFF4ADE80)
    )
}

object BoosterPricing {
    const val SWAP_COST = 950
    const val AIM_ASSIST_COST = 1150
    const val EXTRA_SHOTS_COST = 1300
    const val RAINBOW_COST = 1500
    const val BOMB_COST = 1800
    const val CONTINUE_EXTRA_BALLS_COST = 1200

    fun costOf(type: BoosterType): Int = when (type) {
        BoosterType.SWAP -> SWAP_COST
        BoosterType.AIM_ASSIST -> AIM_ASSIST_COST
        BoosterType.RAINBOW -> RAINBOW_COST
        BoosterType.BOMB -> BOMB_COST
        BoosterType.EXTRA_SHOTS -> EXTRA_SHOTS_COST
    }
}

data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val target: Int,
    val rewardCoins: Int
)

object AchievementsCatalog {
    val all: List<AchievementDef> = listOf(
        AchievementDef("first_pop", "First Splash", "Pop your first 10 bubbles", 10, 40),
        AchievementDef("beginner_clear", "Rising Shooter", "Complete 3 classic levels", 3, 75),
        AchievementDef("combo_ace", "Chain Reaction", "Pop or drop 8+ bubbles in one shot", 8, 100),
        AchievementDef("ten_levels", "Puzzle Explorer", "Complete 10 classic levels", 10, 160),
        AchievementDef("bubble_master", "Bubble Master", "Pop 500 bubbles in total", 500, 250),
        AchievementDef("perfect_star", "Three-Star Ace", "Earn 3 stars on 5 different levels", 5, 180)
    )
}

data class GridCell(val row: Int, val col: Int)

data class GridBubble(
    val id: Long,
    val row: Int,
    val col: Int,
    val color: BubbleColor,
    val kind: BubbleKind = BubbleKind.NORMAL,
    val isFrozen: Boolean = false
)

data class LauncherBubble(
    val id: Long,
    val color: BubbleColor,
    val kind: BubbleKind = BubbleKind.NORMAL
)

data class ThreeBubbleQueue(
    val left: LauncherBubble,
    val center: LauncherBubble,
    val right: LauncherBubble
)

enum class SwapSide {
    LEFT,
    RIGHT
}

data class BubbleSwapAnim(
    val side: SwapSide,
    val formerCenter: LauncherBubble,
    val formerSide: LauncherBubble,
    val progress: Float = 0f
)

enum class BoosterType {
    SWAP,
    AIM_ASSIST,
    RAINBOW,
    BOMB,
    EXTRA_SHOTS
}

data class BoosterInventory(
    val swap: Int = 3,
    val aimAssist: Int = 3,
    val rainbow: Int = 2,
    val bomb: Int = 2,
    val extraShots: Int = 1
) {
    fun countOf(type: BoosterType): Int = when (type) {
        BoosterType.SWAP -> swap
        BoosterType.AIM_ASSIST -> aimAssist
        BoosterType.RAINBOW -> rainbow
        BoosterType.BOMB -> bomb
        BoosterType.EXTRA_SHOTS -> extraShots
    }

    fun decrement(type: BoosterType): BoosterInventory = when (type) {
        BoosterType.SWAP -> copy(swap = (swap - 1).coerceAtLeast(0))
        BoosterType.AIM_ASSIST -> copy(aimAssist = (aimAssist - 1).coerceAtLeast(0))
        BoosterType.RAINBOW -> copy(rainbow = (rainbow - 1).coerceAtLeast(0))
        BoosterType.BOMB -> copy(bomb = (bomb - 1).coerceAtLeast(0))
        BoosterType.EXTRA_SHOTS -> copy(extraShots = (extraShots - 1).coerceAtLeast(0))
    }

    fun increment(type: BoosterType, amount: Int = 1): BoosterInventory = when (type) {
        BoosterType.SWAP -> copy(swap = swap + amount)
        BoosterType.AIM_ASSIST -> copy(aimAssist = aimAssist + amount)
        BoosterType.RAINBOW -> copy(rainbow = rainbow + amount)
        BoosterType.BOMB -> copy(bomb = bomb + amount)
        BoosterType.EXTRA_SHOTS -> copy(extraShots = extraShots + amount)
    }
}

data class FlyingBubble(
    val bubble: LauncherBubble,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val trail: List<Vec2> = emptyList()
)

data class PoppingBubble(
    val id: Long,
    val x: Float,
    val y: Float,
    val color: BubbleColor,
    val kind: BubbleKind,
    val progress: Float = 0f
)

data class FallingBubble(
    val id: Long,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val color: BubbleColor,
    val kind: BubbleKind,
    val alpha: Float = 1f
)

data class BurstParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float,
    val color: Color,
    val progress: Float = 0f
)

data class FloatingScorePopup(
    val id: Long,
    val x: Float,
    val y: Float,
    val text: String,
    val color: Color,
    val progress: Float = 0f
)

data class TrajectoryPreview(
    val points: List<Vec2>,
    val impactPoint: Vec2,
    val snapCell: GridCell?
)

enum class GameStatus {
    PLAYING,
    PAUSED,
    LEVEL_COMPLETE,
    GAME_OVER_SHOTS,
    GAME_OVER_DANGER
}

data class LevelConfig(
    val levelNumber: Int,
    val initialRows: Int,
    val shotsLimit: Int,
    val baseCalculatedShots: Int,
    val extraBufferShots: Int,
    val colorCount: Int,
    val clusterBias: Float,
    val descentRowsPerSec: Float,
    val missesPerDrop: Int,
    val star1Score: Int,
    val star2Score: Int,
    val star3Score: Int,
    val hasStarBubbles: Boolean,
    val hasFrozenBubbles: Boolean,
    val hasStoneBubbles: Boolean = false
)

data class BoardMetrics(
    val width: Float,
    val height: Float,
    val topHudBottomY: Float,
    val launcherCenterY: Float,
    val bubbleRadius: Float,
    val rowHeight: Float,
    val horizontalMargin: Float,
    val boardTopY: Float,
    val dangerLineY: Float,
    val cancelZoneY: Float
) {
    val launcherCenterX: Float get() = width * 0.5f

    companion object {
        const val COLS_EVEN = 10
        const val COLS_ODD = 9
        private const val SQRT3 = 1.7320508f

        fun calculate(
            width: Float,
            height: Float,
            topInsetPx: Float,
            bottomReservedPx: Float
        ): BoardMetrics {
            val safeWidth = width.coerceAtLeast(320f)
            val safeHeight = height.coerceAtLeast(560f)
            val horizontalMargin = safeWidth * 0.018f
            val usableWidth = safeWidth - horizontalMargin * 2f
            val bubbleRadius = usableWidth / (COLS_EVEN * 2f)
            val rowHeight = bubbleRadius * SQRT3

            // Leave slim breathing room below top HUD so peek row sits gracefully
            val topHudBottomY = topInsetPx
            val boardTopY = topHudBottomY + bubbleRadius * 1.15f
            val launcherCenterY = (safeHeight - bottomReservedPx).coerceAtLeast(boardTopY + rowHeight * 6f)
            val dangerLineY = (launcherCenterY - bubbleRadius * 3.85f).coerceAtLeast(boardTopY + rowHeight * 5f)
            val cancelZoneY = launcherCenterY + bubbleRadius * 1.1f

            return BoardMetrics(
                width = safeWidth,
                height = safeHeight,
                topHudBottomY = topHudBottomY,
                launcherCenterY = launcherCenterY,
                bubbleRadius = bubbleRadius,
                rowHeight = rowHeight,
                horizontalMargin = horizontalMargin,
                boardTopY = boardTopY,
                dangerLineY = dangerLineY,
                cancelZoneY = cancelZoneY
            )
        }
    }
}
