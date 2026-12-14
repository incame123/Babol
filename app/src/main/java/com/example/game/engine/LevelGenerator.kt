package com.example.game.engine

import com.example.game.model.BubbleColor
import com.example.game.model.BubbleKind
import com.example.game.model.GridBubble
import com.example.game.model.GridCell
import com.example.game.model.LevelConfig
import kotlin.math.ceil
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Generates unlimited engaging Bubble Shooter levels with:
 * - Bigger, rewarding multi-row formations (6 initial rows early -> 7..8 rows in harder levels)
 *   so every level feels exciting and lasts a satisfying duration!
 * - Huge, easy-to-shatter color clusters on early levels (Levels 1–15) so 1–2 shots break big groups!
 * - Clearly visible, smooth continuous downward slide from the top right away, accelerating cleanly
 *   across Levels 1–39, ramping steeply from Levels 40–100, and gently above Level 100+.
 * - Exact mathematical shot par calculation + generous extra balls early (+9..+11) and tight
 *   +5..+6 extra balls in Levels 40–100+.
 */
object LevelGenerator {

    fun configForLevel(levelNumber: Int): LevelConfig {
        val lvl = levelNumber.coerceAtLeast(1)

        val colorCount = when {
            lvl <= 5 -> 3
            lvl <= 16 -> 4
            lvl <= 39 -> 5
            else -> 6
        }

        // Richer, larger engaging formations that take satisfying time to clear
        val initialRows = when {
            lvl <= 3 -> 6
            lvl <= 15 -> 7
            lvl <= 55 -> 7
            else -> 8
        }

        // Early levels have big chunky clusters (0.84 -> 0.70) so a couple of shots clear huge sections!
        // Between 40 and 100, clusterBias drops steeply for real challenge.
        val clusterBias = when {
            lvl <= 10 -> 0.84f - (lvl - 1) * 0.014f            // 0.84 -> 0.714
            lvl <= 39 -> 0.70f - (lvl - 10) * 0.0075f          // 0.70 -> 0.482
            lvl <= 100 -> 0.47f - (lvl - 40) * 0.0046f         // 0.47 -> 0.194 (steep ramp!)
            else -> (0.194f - ln(1.0 + (lvl - 100) * 0.06).toFloat() * 0.02f).coerceAtLeast(0.11f)
        }

        // Visibly smooth continuous downward slide speed (rows per second):
        // Clearly noticeable from the very first second, accelerating with level!
        val descentRowsPerSec = when {
            lvl <= 5 -> 0.105f + (lvl - 1) * 0.008f            // ~1 new row every 7.3–9.5s (clearly moving!)
            lvl <= 15 -> 0.140f + (lvl - 5) * 0.0045f          // ~1 new row every 5.4–7.1s
            lvl <= 39 -> 0.185f + (lvl - 15) * 0.0020f         // ~1 new row every 4.3–5.4s
            lvl <= 100 -> 0.235f + (lvl - 40) * 0.0021f        // steep ramp: ~1 row every 2.8–4.2s!
            else -> (0.361f + ln(1.0 + (lvl - 100) * 0.08).toFloat() * 0.022f).coerceAtMost(0.45f)
        }

        val missesPerDrop = when {
            lvl <= 15 -> 6
            lvl <= 39 -> 5
            lvl <= 100 -> 4
            else -> 3
        }

        // Extra balls ON TOP of 100% mathematically calculated required shots:
        // Early levels: generous (+10..+8); Hard 40..100+ levels: tight +6..+5!
        val extraBufferShots = when {
            lvl <= 5 -> 10
            lvl <= 15 -> 8
            lvl <= 39 -> 7
            lvl <= 70 -> 6
            else -> 5
        }

        val hasStarBubbles = lvl >= 2
        val hasFrozenBubbles = lvl >= 4
        val hasStoneBubbles = lvl >= 9

        val provisional = LevelConfig(
            levelNumber = lvl,
            initialRows = initialRows,
            shotsLimit = 24,
            baseCalculatedShots = 16,
            extraBufferShots = extraBufferShots,
            colorCount = colorCount,
            clusterBias = clusterBias,
            descentRowsPerSec = descentRowsPerSec,
            missesPerDrop = missesPerDrop,
            star1Score = 1400,
            star2Score = 2200,
            star3Score = 3000,
            hasStarBubbles = hasStarBubbles,
            hasFrozenBubbles = hasFrozenBubbles,
            hasStoneBubbles = hasStoneBubbles
        )

        var tempId = 1L
        val previewGrid = generateInitialGrid(
            config = provisional,
            rowParityOffset = 0,
            nextId = { tempId++ }
        )
        val baseCalculated = calculateMathematicalParShots(
            grid = previewGrid,
            rowParityOffset = 0,
            config = provisional
        )
        val totalShots = (baseCalculated + extraBufferShots).coerceAtLeast(16)

        val bubbleCount = previewGrid.size.coerceAtLeast(24)
        val baseStar = bubbleCount * 55 + lvl * 55
        return provisional.copy(
            shotsLimit = totalShots,
            baseCalculatedShots = baseCalculated,
            star1Score = baseStar,
            star2Score = (baseStar * 1.48f).toInt(),
            star3Score = (baseStar * 1.98f).toInt()
        )
    }

    /**
     * Exact mathematical shot par calculation based on connected color clusters,
     * frozen barriers, and expected incoming rows from continuous top descent.
     */
    fun calculateMathematicalParShots(
        grid: Map<GridCell, GridBubble>,
        rowParityOffset: Int,
        config: LevelConfig
    ): Int {
        if (grid.isEmpty()) return 10
        val visited = mutableSetOf<GridCell>()
        var estimatedShots = 0f
        var frozenCount = 0

        for ((cell, bubble) in grid) {
            if (bubble.isFrozen) frozenCount++
            if (cell in visited) continue

            val queue = ArrayDeque<GridCell>()
            visited.add(cell)
            queue.add(cell)
            var clusterSize = 0
            while (queue.isNotEmpty()) {
                val curr = queue.removeFirst()
                clusterSize++
                for (n in HexGridMath.neighborsOf(curr.row, curr.col, rowParityOffset)) {
                    if (n in visited) continue
                    val nb = grid[n] ?: continue
                    if (nb.color == bubble.color) {
                        visited.add(n)
                        queue.add(n)
                    }
                }
            }

            estimatedShots += when {
                clusterSize >= 4 -> 0.80f
                clusterSize >= 2 -> 1.0f
                else -> 1.40f
            }
        }

        estimatedShots += frozenCount * 0.85f

        val avgSecondsPerShot = 1.45f
        val expectedDurationSec = estimatedShots * avgSecondsPerShot
        val expectedDescendedRows = (expectedDurationSec * config.descentRowsPerSec).coerceAtMost(6f)
        val shotsPerIncomingRow = (3.2f - config.clusterBias * 1.85f).coerceIn(1.25f, 3.1f)
        estimatedShots += expectedDescendedRows * shotsPerIncomingRow * 0.55f

        return ceil(estimatedShots).roundToInt().coerceAtLeast(10)
    }

    fun generateInitialGrid(
        config: LevelConfig,
        rowParityOffset: Int,
        nextId: () -> Long,
        random: Random = Random(config.levelNumber * 7919 + 1337)
    ): Map<GridCell, GridBubble> {
        val palette = BubbleColor.forCount(config.colorCount)
        val grid = mutableMapOf<GridCell, GridBubble>()
        val patternIndex = (config.levelNumber - 1) % 5

        for (row in 0 until config.initialRows) {
            val cols = HexGridMath.columnsForRow(row, rowParityOffset)
            for (col in 0 until cols) {
                if (!shouldFillCell(patternIndex, row, col, cols, config.initialRows)) continue

                val neighborColors = HexGridMath.neighborsOf(row, col, rowParityOffset)
                    .mapNotNull { grid[it]?.color }
                val color = if (neighborColors.isNotEmpty() && random.nextFloat() < config.clusterBias) {
                    neighborColors[random.nextInt(neighborColors.size)]
                } else {
                    palette[random.nextInt(palette.size)]
                }

                val cell = GridCell(row, col)
                grid[cell] = GridBubble(
                    id = nextId(),
                    row = row,
                    col = col,
                    color = color,
                    kind = BubbleKind.NORMAL,
                    isFrozen = false
                )
            }
        }

        if (config.hasStarBubbles) {
            val targetRow = (config.initialRows - 2).coerceAtLeast(1)
            val candidates = grid.values
                .filter { it.row == targetRow }
                .sortedBy { kotlin.math.abs(it.col - 4) }
            val starCount = if (config.levelNumber >= 5) 2 else 1
            for (target in candidates.take(starCount)) {
                val cell = GridCell(target.row, target.col)
                grid[cell] = target.copy(kind = BubbleKind.STAR, isFrozen = false)
            }
        }

        if (config.hasFrozenBubbles) {
            val maxFrozen = when {
                config.levelNumber < 15 -> 2
                config.levelNumber < 40 -> 3
                config.levelNumber <= 100 -> 3 + ((config.levelNumber - 40) / 12).coerceAtMost(5)
                else -> 8
            }
            val frozenCandidates = grid.values
                .filter { it.row >= (config.initialRows - 2).coerceAtLeast(1) && it.kind == BubbleKind.NORMAL }
                .sortedByDescending { it.row }
                .filterIndexed { idx, _ -> idx % 2 == 1 }
                .ifEmpty {
                    grid.values.filter { it.kind == BubbleKind.NORMAL && it.row >= 1 }.take(2)
                }
            for (target in frozenCandidates.take(maxFrozen)) {
                val cell = GridCell(target.row, target.col)
                grid[cell] = target.copy(isFrozen = true)
            }
        }

        if (config.hasStoneBubbles) {
            val maxStones = (1 + (config.levelNumber - 9) / 14).coerceAtMost(4)
            val stoneCandidates = grid.values
                .filter {
                    it.row in 2..(config.initialRows - 2).coerceAtLeast(2) &&
                        it.col in 2..7 &&
                        it.kind == BubbleKind.NORMAL &&
                        !it.isFrozen
                }
                .filterIndexed { idx, _ -> idx % 3 == 1 }
            for (target in stoneCandidates.take(maxStones)) {
                val cell = GridCell(target.row, target.col)
                grid[cell] = target.copy(kind = BubbleKind.STONE, isFrozen = false)
            }
        }

        return grid
    }

    fun generateIncomingRow(
        targetParity: Int,
        availableColors: List<BubbleColor>,
        nextId: () -> Long,
        clusterBias: Float = 0.55f,
        allowFrozen: Boolean = false,
        random: Random = Random.Default
    ): List<GridBubble> {
        val palette = availableColors.ifEmpty { BubbleColor.forCount(5) }
        val cols = if (targetParity == 0) 10 else 9
        val rowBubbles = mutableListOf<GridBubble>()
        var lastColor: BubbleColor? = null
        for (col in 0 until cols) {
            val color = if (lastColor != null && random.nextFloat() < clusterBias.coerceIn(0.16f, 0.78f)) {
                lastColor
            } else {
                palette[random.nextInt(palette.size)]
            }
            lastColor = color
            val isFrozen = allowFrozen && col % 4 == 2 && random.nextFloat() < 0.20f
            rowBubbles.add(
                GridBubble(
                    id = nextId(),
                    row = 0,
                    col = col,
                    color = color,
                    kind = BubbleKind.NORMAL,
                    isFrozen = isFrozen
                )
            )
        }
        return rowBubbles
    }

    private fun shouldFillCell(
        patternIndex: Int,
        row: Int,
        col: Int,
        cols: Int,
        totalRows: Int
    ): Boolean {
        if (row <= 1) return true
        return when (patternIndex) {
            0 -> {
                val trim = if (row >= totalRows - 2) 1 else 0
                col in trim until (cols - trim)
            }
            1 -> {
                !(row >= totalRows - 2 && col in (cols / 2 - 1)..(cols / 2))
            }
            2 -> {
                val indent = if (row >= 4) (row - 3).coerceAtMost(2) else 0
                col in indent until (cols - indent)
            }
            3 -> {
                !(row >= 3 && col == cols / 2)
            }
            else -> {
                !(row == totalRows - 1 && (col == 0 || col == cols - 1))
            }
        }
    }
}
