package com.example.game.engine

import androidx.compose.ui.graphics.Color
import com.example.game.model.BoardMetrics
import com.example.game.model.BoosterInventory
import com.example.game.model.BoosterType
import com.example.game.model.BubbleColor
import com.example.game.model.BubbleKind
import com.example.game.model.BubbleSwapAnim
import com.example.game.model.BurstParticle
import com.example.game.model.FallingBubble
import com.example.game.model.FloatingScorePopup
import com.example.game.model.FlyingBubble
import com.example.game.model.GameStatus
import com.example.game.model.GridBubble
import com.example.game.model.GridCell
import com.example.game.model.LauncherBubble
import com.example.game.model.LevelConfig
import com.example.game.model.PoppingBubble
import com.example.game.model.SwapSide
import com.example.game.model.ThreeBubbleQueue
import com.example.game.model.TrajectoryPreview
import com.example.game.model.Vec2
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.EmeraldPositive
import com.example.ui.theme.WarmGold
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

interface GameSoundEvents {
    fun onShoot()
    fun onPop(comboCount: Int)
    fun onSwap()
    fun onRowDescend()
    fun onBooster()
    fun onLevelComplete()
    fun onGameOver()
    fun onBombBlast() {}
    fun onBubblesCleared(poppedCount: Int, droppedCount: Int) {}
}

object NoOpSoundEvents : GameSoundEvents {
    override fun onShoot() {}
    override fun onPop(comboCount: Int) {}
    override fun onSwap() {}
    override fun onRowDescend() {}
    override fun onBooster() {}
    override fun onLevelComplete() {}
    override fun onGameOver() {}
}

data class GameEngineSnapshot(
    val levelConfig: LevelConfig,
    val status: GameStatus,
    val score: Int,
    val shotsRemaining: Int,
    val comboStreak: Int,
    val grid: Map<GridCell, GridBubble>,
    val previewTopRow: List<GridBubble>,
    val rowParityOffset: Int,
    val rowSlideOffsetY: Float,
    val continuousDropFraction: Float,
    val missesSinceLastDrop: Int,
    val queue: ThreeBubbleQueue,
    val swapAnim: BubbleSwapAnim?,
    val aimAngleRad: Float,
    val isAiming: Boolean,
    val isAimCancelled: Boolean,
    val trajectory: TrajectoryPreview?,
    val flyingBubble: FlyingBubble?,
    val aimAssistActive: Boolean,
    val poppingBubbles: List<PoppingBubble>,
    val fallingBubbles: List<FallingBubble>,
    val particles: List<BurstParticle>,
    val scorePopups: List<FloatingScorePopup>,
    val dangerProximity: Float,
    val rowJustDescendedPulse: Float,
    val coinsEarnedThisLevel: Int,
    val shotsBonusThisLevel: Int,
    val starsEarned: Int
)

/**
 * Lightweight zero-copy view read directly by the 60fps Canvas draw loop
 * so aiming and projectile flight cause ZERO Compose recompositions or Map clones.
 */
interface BoardRenderView {
    val metrics: BoardMetrics
    val gridValues: Collection<GridBubble>
    val previewTopRow: List<GridBubble>
    val rowParityOffset: Int
    val effectiveRowOffsetY: Float
    val continuousDropFraction: Float
    val trajectory: TrajectoryPreview?
    val aimAssistActive: Boolean
    val flyingBubble: FlyingBubble?
    val poppingBubbles: List<PoppingBubble>
    val fallingBubbles: List<FallingBubble>
    val particles: List<BurstParticle>
    val scorePopups: List<FloatingScorePopup>
    val dangerProximity: Float
}

/**
 * Pure, deterministic Bubble Shooter gameplay engine supporting:
 * - Smooth initial slide-in & continuous level-scaled descending bubble rows
 * - Mathematical per-level shot par calculation (+5..+11 extra buffer)
 * - Three-bubble launcher system (left reserve, center shooter, right next/reserve)
 * - Ultra-responsive aiming, wall bounces, Aim Assist, and drag-down cancel zone
 * - Rainbow, Bomb, Star, and Frozen bubbles
 * - Decoupled hudRevision tracking for buttery 60fps rendering with zero GC stutter
 */
class BubbleGameEngine(
    private val random: Random = Random.Default,
    private val soundEvents: GameSoundEvents = NoOpSoundEvents
) : BoardRenderView {
    private var idCounter = 1L
    private fun nextId(): Long = idCounter++

    override var metrics: BoardMetrics = BoardMetrics.calculate(1080f, 1920f, 180f, 340f)
        private set

    var hudRevision: Long = 0L
        private set

    private var gridVersion: Long = 0L

    private var levelConfig: LevelConfig = LevelGenerator.configForLevel(1)
    private var status: GameStatus = GameStatus.PLAYING
    private var score: Int = 0
    private var shotsRemaining: Int = levelConfig.shotsLimit
    private var comboStreak: Int = 0

    private val grid = HashMap<GridCell, GridBubble>(96)
    override val gridValues: Collection<GridBubble> get() = grid.values
    override var previewTopRow: List<GridBubble> = emptyList()
        private set
    override var rowParityOffset: Int = 0
        private set

    // Discrete slide-in offset (negative -> 0f on level start or forced drop)
    private var rowSlideOffsetY: Float = 0f
    private var rowSlideStartOffsetY: Float = 0f
    private var rowSlideElapsed: Float = 1f
    private var rowSlideDuration: Float = 0.55f

    // Continuous smooth downward glide (0f -> 1f of one rowHeight)
    override var continuousDropFraction: Float = 0f
        private set
    private var descentPauseTimer: Float = 0f

    override val effectiveRowOffsetY: Float
        get() = rowSlideOffsetY + continuousDropFraction * metrics.rowHeight

    private var missesSinceLastDrop: Int = 0
    private var rowJustDescendedPulse: Float = 0f

    private var queue: ThreeBubbleQueue = ThreeBubbleQueue(
        left = LauncherBubble(nextId(), BubbleColor.RED),
        center = LauncherBubble(nextId(), BubbleColor.BLUE),
        right = LauncherBubble(nextId(), BubbleColor.GREEN)
    )
    private var swapAnim: BubbleSwapAnim? = null

    private var aimAngleRad: Float = (-PI / 2.0).toFloat()
    private var isAiming: Boolean = false
    private var isAimCancelled: Boolean = false
    override var aimAssistActive: Boolean = false
        private set

    // Cached trajectory so 60fps drawing doesn't raycast redundantly
    private var cachedTrajectory: TrajectoryPreview? = null
    private var cachedTrajAngle: Float = Float.NaN
    private var cachedTrajGridVersion: Long = -1L
    private var cachedTrajOffsetY: Float = Float.NaN
    private var cachedTrajAimAssist: Boolean = false

    override val trajectory: TrajectoryPreview?
        get() {
            val show = status == GameStatus.PLAYING &&
                flyingBubble == null &&
                ((isAiming && !isAimCancelled) || aimAssistActive)
            if (!show) return null

            val currOffset = effectiveRowOffsetY
            val needsRecompute = cachedTrajectory == null ||
                abs(aimAngleRad - cachedTrajAngle) > 0.002f ||
                gridVersion != cachedTrajGridVersion ||
                abs(currOffset - cachedTrajOffsetY) > 1.5f ||
                aimAssistActive != cachedTrajAimAssist

            if (needsRecompute) {
                cachedTrajectory = HexGridMath.computeTrajectory(
                    angleRad = aimAngleRad,
                    maxBounces = if (aimAssistActive) 2 else 1,
                    metrics = metrics,
                    occupied = grid,
                    rowParityOffset = rowParityOffset,
                    rowSlideOffsetY = currOffset
                )
                cachedTrajAngle = aimAngleRad
                cachedTrajGridVersion = gridVersion
                cachedTrajOffsetY = currOffset
                cachedTrajAimAssist = aimAssistActive
            }
            return cachedTrajectory
        }

    override var flyingBubble: FlyingBubble? = null
        private set
    override val poppingBubbles = ArrayList<PoppingBubble>(16)
    override val fallingBubbles = ArrayList<FallingBubble>(16)
    override val particles = ArrayList<BurstParticle>(64)
    override val scorePopups = ArrayList<FloatingScorePopup>(8)

    private var coinsEarnedThisLevel: Int = 0
    private var shotsBonusThisLevel: Int = 0
    private var lastDangerBucket: Int = 0
    var levelElapsedSeconds: Float = 0f
        private set

    override val dangerProximity: Float
        get() = computeDangerProximity()

    init {
        startLevel(1)
    }

    private fun markHudDirty() {
        hudRevision++
    }

    private fun markGridDirty() {
        gridVersion++
        cachedTrajectory = null
    }

    fun updateMetrics(newMetrics: BoardMetrics) {
        if (newMetrics.width <= 0f || newMetrics.height <= 0f) return
        val oldRowHeight = metrics.rowHeight
        metrics = newMetrics
        if (rowSlideOffsetY < 0f && oldRowHeight > 0f) {
            val ratio = newMetrics.rowHeight / oldRowHeight
            rowSlideOffsetY *= ratio
            rowSlideStartOffsetY *= ratio
        }
        cachedTrajectory = null
    }

    fun startLevel(levelNumber: Int, animateSlideIn: Boolean = true) {
        levelConfig = LevelGenerator.configForLevel(levelNumber)
        status = GameStatus.PLAYING
        score = 0
        shotsRemaining = levelConfig.shotsLimit
        comboStreak = 0
        missesSinceLastDrop = 0
        rowParityOffset = 0
        continuousDropFraction = 0f
        descentPauseTimer = 0.25f
        levelElapsedSeconds = 0f
        aimAssistActive = false
        isAiming = false
        isAimCancelled = false
        aimAngleRad = (-PI / 2.0).toFloat()
        flyingBubble = null
        swapAnim = null
        poppingBubbles.clear()
        fallingBubbles.clear()
        particles.clear()
        scorePopups.clear()
        coinsEarnedThisLevel = 0
        shotsBonusThisLevel = 0
        rowJustDescendedPulse = 0f
        lastDangerBucket = 0

        grid.clear()
        grid.putAll(
            LevelGenerator.generateInitialGrid(
                config = levelConfig,
                rowParityOffset = rowParityOffset,
                nextId = ::nextId
            )
        )

        val nextParity = HexGridMath.rowParity(0, rowParityOffset + 1)
        previewTopRow = LevelGenerator.generateIncomingRow(
            targetParity = nextParity,
            availableColors = activeBoardColors(),
            nextId = ::nextId,
            clusterBias = levelConfig.clusterBias,
            allowFrozen = levelConfig.hasFrozenBubbles && levelConfig.levelNumber >= 20,
            random = random
        )

        queue = generateInitialQueue()

        if (animateSlideIn) {
            rowSlideStartOffsetY = -(levelConfig.initialRows * metrics.rowHeight + metrics.bubbleRadius * 2f)
            rowSlideOffsetY = rowSlideStartOffsetY
            rowSlideElapsed = 0f
            rowSlideDuration = 0.52f
        } else {
            rowSlideStartOffsetY = 0f
            rowSlideOffsetY = 0f
            rowSlideElapsed = 1f
            rowSlideDuration = 0.3f
        }
        markGridDirty()
        markHudDirty()
    }

    fun setPaused(paused: Boolean) {
        if (paused && status == GameStatus.PLAYING) {
            status = GameStatus.PAUSED
            isAiming = false
            isAimCancelled = false
            markHudDirty()
        } else if (!paused && status == GameStatus.PAUSED) {
            status = GameStatus.PLAYING
            markHudDirty()
        }
    }

    fun swapWithLeft(): Boolean {
        if (!canSwapOrBoost()) return false
        val oldCenter = queue.center
        val oldLeft = queue.left
        queue = queue.copy(left = oldCenter, center = oldLeft)
        swapAnim = BubbleSwapAnim(
            side = SwapSide.LEFT,
            formerCenter = oldCenter,
            formerSide = oldLeft,
            progress = 0f
        )
        soundEvents.onSwap()
        markHudDirty()
        return true
    }

    fun swapWithRight(): Boolean {
        if (!canSwapOrBoost()) return false
        val oldCenter = queue.center
        val oldRight = queue.right
        queue = queue.copy(center = oldRight, right = oldCenter)
        swapAnim = BubbleSwapAnim(
            side = SwapSide.RIGHT,
            formerCenter = oldCenter,
            formerSide = oldRight,
            progress = 0f
        )
        soundEvents.onSwap()
        markHudDirty()
        return true
    }

    fun applyBooster(type: BoosterType, inventory: BoosterInventory): Boolean {
        if (status != GameStatus.PLAYING && !(type == BoosterType.EXTRA_SHOTS && status == GameStatus.GAME_OVER_SHOTS)) {
            return false
        }
        if (flyingBubble != null) return false
        if (inventory.countOf(type) <= 0) return false

        val applied = when (type) {
            BoosterType.SWAP -> {
                val frontierColors = lowestFrontierColors().ifEmpty { activeBoardColors() }
                if (frontierColors.isEmpty()) return false
                val newCenterColor = frontierColors.firstOrNull { it != queue.center.color }
                    ?: frontierColors[random.nextInt(frontierColors.size)]
                val newLeftColor = frontierColors.firstOrNull { it != newCenterColor }
                    ?: frontierColors[random.nextInt(frontierColors.size)]
                val newRightColor = frontierColors.lastOrNull { it != newCenterColor && it != newLeftColor }
                    ?: frontierColors[random.nextInt(frontierColors.size)]
                queue = ThreeBubbleQueue(
                    left = LauncherBubble(nextId(), newLeftColor, BubbleKind.NORMAL),
                    center = LauncherBubble(nextId(), newCenterColor, BubbleKind.NORMAL),
                    right = LauncherBubble(nextId(), newRightColor, BubbleKind.NORMAL)
                )
                spawnPopup(metrics.launcherCenterX, metrics.launcherCenterY - metrics.bubbleRadius * 2.2f, "SHUFFLED!", CyanGlow)
                soundEvents.onBooster()
                true
            }
            BoosterType.AIM_ASSIST -> {
                if (aimAssistActive) return false
                aimAssistActive = true
                cachedTrajectory = null
                spawnPopup(metrics.launcherCenterX, metrics.launcherCenterY - metrics.bubbleRadius * 2.2f, "AIM ASSIST!", CyanGlow)
                soundEvents.onBooster()
                true
            }
            BoosterType.RAINBOW -> {
                if (queue.center.kind == BubbleKind.RAINBOW) return false
                queue = queue.copy(center = queue.center.copy(kind = BubbleKind.RAINBOW))
                spawnPopup(metrics.launcherCenterX, metrics.launcherCenterY - metrics.bubbleRadius * 2.2f, "RAINBOW READY!", WarmGold)
                soundEvents.onBooster()
                true
            }
            BoosterType.BOMB -> {
                if (queue.center.kind == BubbleKind.BOMB) return false
                queue = queue.copy(center = queue.center.copy(kind = BubbleKind.BOMB))
                spawnPopup(metrics.launcherCenterX, metrics.launcherCenterY - metrics.bubbleRadius * 2.2f, "BOMB ARMED!", WarmGold)
                soundEvents.onBooster()
                true
            }
            BoosterType.EXTRA_SHOTS -> {
                shotsRemaining += 5
                if (status == GameStatus.GAME_OVER_SHOTS) {
                    status = GameStatus.PLAYING
                }
                spawnPopup(metrics.launcherCenterX, metrics.launcherCenterY - metrics.bubbleRadius * 2.2f, "+5 SHOTS!", EmeraldPositive)
                soundEvents.onBooster()
                true
            }
        }
        if (applied) markHudDirty()
        return applied
    }

    fun grantExtraShots(count: Int = 5) {
        shotsRemaining += count
        if (status == GameStatus.GAME_OVER_SHOTS) {
            status = GameStatus.PLAYING
        }
        spawnPopup(metrics.launcherCenterX, metrics.launcherCenterY - metrics.bubbleRadius * 2.2f, "+$count BALLS!", EmeraldPositive)
        soundEvents.onBooster()
        markHudDirty()
    }

    fun onAimStartOrMove(touchX: Float, touchY: Float) {
        if (status != GameStatus.PLAYING || flyingBubble != null) return
        val prevCancelled = isAimCancelled
        isAiming = true
        if (touchY >= metrics.cancelZoneY) {
            isAimCancelled = true
        } else {
            isAimCancelled = false
            aimAngleRad = HexGridMath.computeClampedAimAngle(
                touchX = touchX,
                touchY = touchY,
                originX = metrics.launcherCenterX,
                originY = metrics.launcherCenterY
            )
        }
        // Only trigger HUD recomposition if the cancel-zone pill visibility changed
        if (prevCancelled != isAimCancelled) {
            markHudDirty()
        }
    }

    fun onAimCancel() {
        val wasCancelled = isAimCancelled
        isAiming = false
        isAimCancelled = false
        if (wasCancelled) markHudDirty()
    }

    fun onAimRelease(): Boolean {
        if (!isAiming) return false
        val cancelled = isAimCancelled
        isAiming = false
        isAimCancelled = false
        if (cancelled) {
            markHudDirty()
            return false
        }
        if (status != GameStatus.PLAYING || flyingBubble != null || shotsRemaining <= 0) {
            return false
        }
        return launchCurrentBubble(aimAngleRad)
    }

    fun launchCurrentBubble(angleRad: Float): Boolean {
        if (status != GameStatus.PLAYING || flyingBubble != null || shotsRemaining <= 0) return false
        val clampedAngle = angleRad.coerceIn(
            (-166.0 * PI / 180.0).toFloat(),
            (-14.0 * PI / 180.0).toFloat()
        )
        aimAngleRad = clampedAngle
        val launched = queue.center
        shotsRemaining = (shotsRemaining - 1).coerceAtLeast(0)

        val nextRight = generateRandomBubble()
        queue = queue.copy(
            center = queue.right,
            right = nextRight
        )

        // Crisp, responsive launch velocity so shooting feels snappy and lag-free
        val speed = metrics.width * 3.25f
        flyingBubble = FlyingBubble(
            bubble = launched,
            x = metrics.launcherCenterX,
            y = metrics.launcherCenterY,
            vx = cos(clampedAngle) * speed,
            vy = sin(clampedAngle) * speed,
            trail = listOf(Vec2(metrics.launcherCenterX, metrics.launcherCenterY))
        )
        soundEvents.onShoot()
        markHudDirty()
        return true
    }

    /**
     * Inserts a new bubble row at row 0, preserving exact hexagonal X-alignment of every existing bubble.
     * When `animateDiscreteSlide = false`, used by continuous glide for sub-pixel seamless transition.
     */
    fun insertDescendingRow(animateDiscreteSlide: Boolean = true) {
        val newParityOffset = (rowParityOffset + 1) % 2
        val shifted = HashMap<GridCell, GridBubble>(grid.size + 12)

        for ((_, bubble) in grid) {
            val newRow = bubble.row + 1
            shifted[GridCell(newRow, bubble.col)] = bubble.copy(row = newRow)
        }

        val row0Parity = HexGridMath.rowParity(0, newParityOffset)
        val expectedCols = if (row0Parity == 0) BoardMetrics.COLS_EVEN else BoardMetrics.COLS_ODD
        val incoming = if (previewTopRow.size == expectedCols) {
            previewTopRow
        } else {
            LevelGenerator.generateIncomingRow(
                targetParity = row0Parity,
                availableColors = activeBoardColors(),
                nextId = ::nextId,
                clusterBias = levelConfig.clusterBias,
                allowFrozen = levelConfig.hasFrozenBubbles && levelConfig.levelNumber >= 20,
                random = random
            )
        }

        for (b in incoming) {
            shifted[GridCell(0, b.col)] = b.copy(row = 0)
        }

        grid.clear()
        grid.putAll(shifted)
        rowParityOffset = newParityOffset

        val futureParity = HexGridMath.rowParity(0, rowParityOffset + 1)
        previewTopRow = LevelGenerator.generateIncomingRow(
            targetParity = futureParity,
            availableColors = activeBoardColors(),
            nextId = ::nextId,
            clusterBias = levelConfig.clusterBias,
            allowFrozen = levelConfig.hasFrozenBubbles && levelConfig.levelNumber >= 20,
            random = random
        )

        if (animateDiscreteSlide) {
            rowSlideStartOffsetY = -metrics.rowHeight
            rowSlideOffsetY = rowSlideStartOffsetY
            rowSlideElapsed = 0f
            rowSlideDuration = 0.30f
            rowJustDescendedPulse = 1f
            soundEvents.onRowDescend()
        }

        markGridDirty()
        evaluateDangerLine()
        markHudDirty()
    }

    /**
     * Advances simulation by `dtSeconds`. Returns true ONLY if HUD-level Compose state needs sync.
     */
    fun step(dtSeconds: Float): Boolean {
        val dt = dtSeconds.coerceIn(0.001f, 0.05f)
        val revBefore = hudRevision

        // 1. Animate discrete row slide-in smoothly (ease-out cubic)
        if (rowSlideElapsed < rowSlideDuration) {
            rowSlideElapsed = (rowSlideElapsed + dt).coerceAtMost(rowSlideDuration)
            val t = (rowSlideElapsed / rowSlideDuration).coerceIn(0f, 1f)
            val eased = 1f - (1f - t) * (1f - t) * (1f - t)
            rowSlideOffsetY = rowSlideStartOffsetY * (1f - eased)
        } else {
            rowSlideOffsetY = 0f
        }

        if (rowJustDescendedPulse > 0f) {
            rowJustDescendedPulse = (rowJustDescendedPulse - dt * 1.4f).coerceAtLeast(0f)
        }

        // 2. Smooth Continuous Level-Scaled Downward Glide
        if (status == GameStatus.PLAYING && rowSlideElapsed >= rowSlideDuration && grid.isNotEmpty()) {
            levelElapsedSeconds += dt
            if (descentPauseTimer > 0f) {
                descentPauseTimer = (descentPauseTimer - dt).coerceAtLeast(0f)
            } else {
                continuousDropFraction += dt * levelConfig.descentRowsPerSec
                if (continuousDropFraction >= 1f) {
                    continuousDropFraction -= 1f
                    insertDescendingRow(animateDiscreteSlide = false)
                } else {
                    evaluateDangerLine()
                }
            }
            val bucket = if (computeDangerProximity() > 0.45f) 1 else 0
            if (bucket != lastDangerBucket) {
                lastDangerBucket = bucket
                markHudDirty()
            }
        }

        // 3. Animate launcher bubble swap
        swapAnim?.let { anim ->
            val nextProgress = anim.progress + dt / 0.18f
            swapAnim = if (nextProgress >= 1f) null else anim.copy(progress = nextProgress)
            markHudDirty()
        }

        // 4. Advance active flying bubble with fast squared-distance sub-stepping
        if (status == GameStatus.PLAYING) {
            stepFlyingBubble(dt)
        }

        // 5. Update popping bubbles
        for (i in poppingBubbles.indices.reversed()) {
            val item = poppingBubbles[i]
            val p = item.progress + dt / 0.24f
            if (p >= 1f) {
                poppingBubbles.removeAt(i)
            } else {
                poppingBubbles[i] = item.copy(progress = p)
            }
        }

        // 6. Update falling detached bubbles with gravity
        val gravity = metrics.height * 2.5f
        for (i in fallingBubbles.indices.reversed()) {
            val f = fallingBubbles[i]
            val ny = f.y + f.vy * dt
            val nx = f.x + f.vx * dt
            val nvy = f.vy + gravity * dt
            val alpha = if (ny > metrics.launcherCenterY) {
                (f.alpha - dt * 3.5f).coerceAtLeast(0f)
            } else {
                f.alpha
            }
            if (ny > metrics.height + metrics.bubbleRadius * 2f || alpha <= 0.01f) {
                fallingBubbles.removeAt(i)
            } else {
                fallingBubbles[i] = f.copy(x = nx, y = ny, vy = nvy, alpha = alpha)
            }
        }

        // 7. Update burst particles
        for (i in particles.indices.reversed()) {
            val p = particles[i]
            val prog = p.progress + dt / 0.40f
            if (prog >= 1f) {
                particles.removeAt(i)
            } else {
                particles[i] = p.copy(
                    x = p.x + p.vx * dt,
                    y = p.y + p.vy * dt,
                    vy = p.vy + metrics.height * 0.65f * dt,
                    progress = prog
                )
            }
        }

        // 8. Update floating score popups
        for (i in scorePopups.indices.reversed()) {
            val sp = scorePopups[i]
            val prog = sp.progress + dt / 0.88f
            if (prog >= 1f) {
                scorePopups.removeAt(i)
            } else {
                scorePopups[i] = sp.copy(
                    y = sp.y - metrics.bubbleRadius * 2.2f * dt,
                    progress = prog
                )
            }
        }

        return hudRevision != revBefore
    }

    private fun stepFlyingBubble(dt: Float) {
        val fb = flyingBubble ?: return
        val subSteps = 6
        val subDt = dt / subSteps
        val currOffset = effectiveRowOffsetY
        val leftWall = metrics.horizontalMargin + metrics.bubbleRadius
        val rightWall = metrics.width - metrics.horizontalMargin - metrics.bubbleRadius
        val topCeiling = metrics.boardTopY + metrics.bubbleRadius + currOffset
        val collisionDist = metrics.bubbleRadius * 1.84f
        val collisionDistSq = collisionDist * collisionDist

        var x = fb.x
        var y = fb.y
        var vx = fb.vx
        var vy = fb.vy

        for (stepIdx in 0 until subSteps) {
            x += vx * subDt
            y += vy * subDt

            if (x <= leftWall) {
                x = leftWall + (leftWall - x)
                vx = -vx
            } else if (x >= rightWall) {
                x = rightWall - (x - rightWall)
                vx = -vx
            }

            if (y <= topCeiling) {
                y = topCeiling
                settleBubble(fb.bubble, x, y)
                return
            }

            for (existing in grid.values) {
                val pos = HexGridMath.cellToPixel(
                    existing.row,
                    existing.col,
                    rowParityOffset,
                    metrics,
                    currOffset
                )
                val dx = x - pos.x
                val dy = y - pos.y
                if (dx * dx + dy * dy <= collisionDistSq) {
                    settleBubble(fb.bubble, x, y)
                    return
                }
            }
        }

        val updatedTrail = ArrayList<Vec2>(fb.trail.size + 1)
        val start = (fb.trail.size - 7).coerceAtLeast(0)
        for (i in start until fb.trail.size) {
            updatedTrail.add(fb.trail[i])
        }
        updatedTrail.add(Vec2(x, y))
        flyingBubble = fb.copy(x = x, y = y, vx = vx, vy = vy, trail = updatedTrail)
    }

    private fun settleBubble(bubble: LauncherBubble, impactX: Float, impactY: Float) {
        flyingBubble = null
        aimAssistActive = false
        val currOffset = effectiveRowOffsetY

        val snapCell = HexGridMath.findNearestFreeCell(
            x = impactX,
            y = impactY,
            rowParityOffset = rowParityOffset,
            metrics = metrics,
            occupied = grid,
            rowSlideOffsetY = currOffset
        )

        val placed = GridBubble(
            id = bubble.id,
            row = snapCell.row,
            col = snapCell.col,
            color = bubble.color,
            kind = bubble.kind,
            isFrozen = false
        )
        grid[snapCell] = placed
        markGridDirty()

        val poppedCells = resolveMatchesForPlacement(snapCell, placed)
        if (poppedCells.isNotEmpty()) {
            comboStreak++
            missesSinceLastDrop = 0
            // Brief crisp beat on pop without stopping visible downward progression
            descentPauseTimer = 0.14f
            removePoppedAndThawAdjacent(poppedCells)
            val droppedCount = detachFloatingBubbles()

            val popScore = poppedCells.size * 60 + (if (comboStreak > 1) comboStreak * 40 else 0)
            val dropScore = droppedCount * 100
            val totalGain = popScore + dropScore
            score += totalGain

            val centerPos = HexGridMath.cellToPixel(
                snapCell.row,
                snapCell.col,
                rowParityOffset,
                metrics,
                currOffset
            )
            val label = when {
                placed.kind == BubbleKind.BOMB -> "BOOM! +$totalGain"
                comboStreak >= 3 -> "COMBO x$comboStreak! +$totalGain"
                droppedCount >= 4 -> "AMAZING! +$totalGain"
                else -> "+$totalGain"
            }
            spawnPopup(centerPos.x, centerPos.y, label, WarmGold)
            if (placed.kind == BubbleKind.BOMB) {
                soundEvents.onBombBlast()
            } else {
                soundEvents.onPop(comboStreak)
            }
            soundEvents.onBubblesCleared(poppedCells.size, droppedCount)
        } else {
            comboStreak = 0
            missesSinceLastDrop++
        }

        sanitizeQueueColors()
        markHudDirty()

        // 1. Victory check (cleared when no poppable non-Stone bubbles remain)
        val hasPoppableRemaining = grid.values.any { it.kind != BubbleKind.STONE }
        if (!hasPoppableRemaining) {
            shotsBonusThisLevel = shotsRemaining * 150
            score += shotsBonusThisLevel
            val stars = computeStars(score)
            coinsEarnedThisLevel += 25 + stars * 15 + levelConfig.levelNumber * 2
            status = GameStatus.LEVEL_COMPLETE
            soundEvents.onLevelComplete()
            markHudDirty()
            return
        }

        // 2. Missed-shot extra pressure rule (triggers a discrete descending row)
        if (missesSinceLastDrop >= levelConfig.missesPerDrop) {
            missesSinceLastDrop = 0
            insertDescendingRow(animateDiscreteSlide = true)
            if (status != GameStatus.PLAYING) return
        }

        // 3. Danger line check AFTER pops and drops settle
        if (evaluateDangerLine()) return

        // 4. Out-of-shots check -> prompts player to buy extra balls or retry
        if (shotsRemaining <= 0) {
            status = GameStatus.GAME_OVER_SHOTS
            soundEvents.onGameOver()
            markHudDirty()
        }
    }

    private fun resolveMatchesForPlacement(
        origin: GridCell,
        placed: GridBubble
    ): Set<GridCell> {
        return when (placed.kind) {
            BubbleKind.BOMB -> {
                HexGridMath.cellsWithinHexRadius(origin, maxSteps = 2, rowParityOffset = rowParityOffset)
                    .filter { it in grid }
                    .toSet()
            }
            BubbleKind.RAINBOW -> {
                val matched = mutableSetOf(origin)
                val neighborColors = HexGridMath.neighborsOf(origin.row, origin.col, rowParityOffset)
                    .mapNotNull { grid[it] }
                    .filter { !it.isFrozen && it.kind != BubbleKind.STONE }
                    .map { it.color }
                    .distinct()

                for (targetColor in neighborColors) {
                    val cluster = findConnectedColorCluster(origin, targetColor, includeOrigin = true)
                    if (cluster.size >= 2) {
                        matched.addAll(cluster)
                    }
                }
                if (matched.size == 1) {
                    matched.addAll(
                        HexGridMath.neighborsOf(origin.row, origin.col, rowParityOffset)
                            .filter { cell -> grid[cell]?.let { it.kind != BubbleKind.STONE } == true }
                    )
                }
                matched
            }
            else -> {
                val cluster = findConnectedColorCluster(origin, placed.color, includeOrigin = true)
                if (cluster.size >= 3) cluster else emptySet()
            }
        }
    }

    private fun findConnectedColorCluster(
        origin: GridCell,
        targetColor: BubbleColor,
        includeOrigin: Boolean
    ): Set<GridCell> {
        val visited = mutableSetOf<GridCell>()
        val queueBfs = ArrayDeque<GridCell>()
        if (includeOrigin) {
            visited.add(origin)
            queueBfs.add(origin)
        }

        while (queueBfs.isNotEmpty()) {
            val curr = queueBfs.removeFirst()
            for (n in HexGridMath.neighborsOf(curr.row, curr.col, rowParityOffset)) {
                if (n in visited) continue
                val b = grid[n] ?: continue
                if (!b.isFrozen && b.kind != BubbleKind.STONE && (b.color == targetColor || b.kind == BubbleKind.RAINBOW)) {
                    visited.add(n)
                    queueBfs.add(n)
                }
            }
        }
        return visited
    }

    private fun removePoppedAndThawAdjacent(poppedCells: Set<GridCell>) {
        val currOffset = effectiveRowOffsetY
        val toThaw = mutableSetOf<GridCell>()
        for (cell in poppedCells) {
            for (n in HexGridMath.neighborsOf(cell.row, cell.col, rowParityOffset)) {
                if (n !in poppedCells) {
                    val nb = grid[n]
                    if (nb != null && nb.isFrozen) {
                        toThaw.add(n)
                    }
                }
            }
        }
        for (thawCell in toThaw) {
            val frozen = grid[thawCell] ?: continue
            grid[thawCell] = frozen.copy(isFrozen = false)
            val pos = HexGridMath.cellToPixel(frozen.row, frozen.col, rowParityOffset, metrics, currOffset)
            spawnBurstParticles(pos.x, pos.y, CyanGlow, count = 5)
        }

        for (cell in poppedCells) {
            val removed = grid.remove(cell) ?: continue
            val pos = HexGridMath.cellToPixel(removed.row, removed.col, rowParityOffset, metrics, currOffset)
            poppingBubbles.add(
                PoppingBubble(
                    id = removed.id,
                    x = pos.x,
                    y = pos.y,
                    color = removed.color,
                    kind = removed.kind,
                    progress = 0f
                )
            )
            spawnBurstParticles(
                x = pos.x,
                y = pos.y,
                color = if (removed.kind == BubbleKind.BOMB) WarmGold else removed.color.light,
                count = if (removed.kind == BubbleKind.BOMB) 10 else 5
            )
            if (removed.kind == BubbleKind.STAR) {
                score += 300
                coinsEarnedThisLevel += 10
                spawnPopup(pos.x, pos.y - metrics.bubbleRadius, "STAR +300!", WarmGold)
            }
        }
        markGridDirty()
    }

    private fun detachFloatingBubbles(): Int {
        val currOffset = effectiveRowOffsetY
        val anchored = HashSet<GridCell>(grid.size)
        val bfs = ArrayDeque<GridCell>()

        for (cell in grid.keys) {
            if (cell.row == 0) {
                anchored.add(cell)
                bfs.add(cell)
            }
        }

        while (bfs.isNotEmpty()) {
            val curr = bfs.removeFirst()
            for (n in HexGridMath.neighborsOf(curr.row, curr.col, rowParityOffset)) {
                if (n in grid && anchored.add(n)) {
                    bfs.add(n)
                }
            }
        }

        val floatingCells = grid.keys.filter { it !in anchored }
        for (cell in floatingCells) {
            val b = grid.remove(cell) ?: continue
            val pos = HexGridMath.cellToPixel(b.row, b.col, rowParityOffset, metrics, currOffset)
            fallingBubbles.add(
                FallingBubble(
                    id = b.id,
                    x = pos.x,
                    y = pos.y,
                    vx = (random.nextFloat() - 0.5f) * metrics.width * 0.35f,
                    vy = -metrics.height * (0.14f + random.nextFloat() * 0.10f),
                    color = b.color,
                    kind = b.kind,
                    alpha = 1f
                )
            )
            if (b.kind == BubbleKind.STAR) {
                score += 300
                coinsEarnedThisLevel += 10
                spawnPopup(pos.x, pos.y, "STAR +300!", WarmGold)
            }
        }
        if (floatingCells.isNotEmpty()) markGridDirty()
        return floatingCells.size
    }

    private fun evaluateDangerLine(): Boolean {
        val maxBottom = lowestBubbleBottomY(includeContinuous = true)
        if (maxBottom >= metrics.dangerLineY) {
            status = GameStatus.GAME_OVER_DANGER
            soundEvents.onGameOver()
            markHudDirty()
            return true
        }
        return false
    }

    private fun lowestBubbleBottomY(includeContinuous: Boolean): Float {
        if (grid.isEmpty()) return 0f
        val extraY = if (includeContinuous) continuousDropFraction * metrics.rowHeight else 0f
        var maxBottom = 0f
        for (b in grid.values) {
            val bottom = metrics.boardTopY + metrics.bubbleRadius * 2f + b.row * metrics.rowHeight + extraY
            if (bottom > maxBottom) maxBottom = bottom
        }
        return maxBottom
    }

    private fun computeDangerProximity(): Float {
        val maxBottom = lowestBubbleBottomY(includeContinuous = true)
        val warnStart = metrics.dangerLineY - metrics.rowHeight * 2.2f
        if (maxBottom <= warnStart) return 0f
        return ((maxBottom - warnStart) / (metrics.dangerLineY - warnStart)).coerceIn(0f, 1f)
    }

    private fun canSwapOrBoost(): Boolean {
        return status == GameStatus.PLAYING && flyingBubble == null && swapAnim == null
    }

    private fun activeBoardColors(): List<BubbleColor> {
        val present = grid.values.filter { it.kind != BubbleKind.STONE }.map { it.color }.distinct()
        return present.ifEmpty { BubbleColor.forCount(levelConfig.colorCount) }
    }

    private fun lowestFrontierColors(): List<BubbleColor> {
        val maxRow = grid.values.maxOfOrNull { it.row } ?: return emptyList()
        return grid.values
            .filter { it.row >= maxRow - 2 && !it.isFrozen && it.kind != BubbleKind.STONE }
            .sortedByDescending { it.row }
            .map { it.color }
            .distinct()
    }

    private fun generateRandomBubble(): LauncherBubble {
        // Slightly favor lowest reachable frontier colors on early levels for fun, snappy clearing
        val frontier = if (levelConfig.levelNumber <= 20) lowestFrontierColors() else emptyList()
        val colors = if (frontier.isNotEmpty() && random.nextFloat() < 0.65f) frontier else activeBoardColors()
        val chosen = colors[random.nextInt(colors.size)]
        return LauncherBubble(id = nextId(), color = chosen, kind = BubbleKind.NORMAL)
    }

    private fun generateInitialQueue(): ThreeBubbleQueue {
        val colors = lowestFrontierColors().ifEmpty { activeBoardColors() }.shuffled(random)
        val c1 = colors[0]
        val c2 = colors.getOrElse(1) { c1 }
        val c3 = colors.getOrElse(2) { c1 }
        return ThreeBubbleQueue(
            left = LauncherBubble(nextId(), c2),
            center = LauncherBubble(nextId(), c1),
            right = LauncherBubble(nextId(), c3)
        )
    }

    private fun sanitizeQueueColors() {
        val present = grid.values.map { it.color }.toSet()
        if (present.isEmpty()) return
        val presentList = present.toList()
        fun fix(b: LauncherBubble): LauncherBubble {
            if (b.kind != BubbleKind.NORMAL || b.color in present) return b
            return b.copy(color = presentList[random.nextInt(presentList.size)])
        }
        queue = ThreeBubbleQueue(
            left = fix(queue.left),
            center = fix(queue.center),
            right = fix(queue.right)
        )
    }

    private fun spawnBurstParticles(x: Float, y: Float, color: Color, count: Int) {
        if (particles.size > 48) return
        repeat(count) {
            val angle = random.nextFloat() * (2f * PI.toFloat())
            val speed = metrics.bubbleRadius * (3.5f + random.nextFloat() * 5.2f)
            particles.add(
                BurstParticle(
                    x = x,
                    y = y,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed - metrics.bubbleRadius * 1.4f,
                    radius = metrics.bubbleRadius * (0.14f + random.nextFloat() * 0.13f),
                    color = color,
                    progress = 0f
                )
            )
        }
    }

    private fun spawnPopup(x: Float, y: Float, text: String, color: Color) {
        scorePopups.add(
            FloatingScorePopup(
                id = nextId(),
                x = x.coerceIn(metrics.width * 0.18f, metrics.width * 0.82f),
                y = y.coerceAtLeast(metrics.boardTopY + metrics.bubbleRadius * 2f),
                text = text,
                color = color,
                progress = 0f
            )
        )
    }

    private fun computeStars(currentScore: Int): Int = when {
        currentScore >= levelConfig.star3Score -> 3
        currentScore >= levelConfig.star2Score -> 2
        currentScore >= levelConfig.star1Score -> 1
        else -> if (grid.isEmpty()) 1 else 0
    }

    fun snapshot(): GameEngineSnapshot {
        return GameEngineSnapshot(
            levelConfig = levelConfig,
            status = status,
            score = score,
            shotsRemaining = shotsRemaining,
            comboStreak = comboStreak,
            grid = grid.toMap(),
            previewTopRow = previewTopRow,
            rowParityOffset = rowParityOffset,
            rowSlideOffsetY = effectiveRowOffsetY,
            continuousDropFraction = continuousDropFraction,
            missesSinceLastDrop = missesSinceLastDrop,
            queue = queue,
            swapAnim = swapAnim,
            aimAngleRad = aimAngleRad,
            isAiming = isAiming,
            isAimCancelled = isAimCancelled,
            trajectory = trajectory,
            flyingBubble = flyingBubble,
            aimAssistActive = aimAssistActive,
            poppingBubbles = poppingBubbles.toList(),
            fallingBubbles = fallingBubbles.toList(),
            particles = particles.toList(),
            scorePopups = scorePopups.toList(),
            dangerProximity = computeDangerProximity(),
            rowJustDescendedPulse = rowJustDescendedPulse,
            coinsEarnedThisLevel = coinsEarnedThisLevel,
            shotsBonusThisLevel = shotsBonusThisLevel,
            starsEarned = computeStars(score)
        )
    }
}
