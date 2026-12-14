package com.example.game.engine

import com.example.game.model.BoardMetrics
import com.example.game.model.GridBubble
import com.example.game.model.GridCell
import com.example.game.model.TrajectoryPreview
import com.example.game.model.Vec2
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

object HexGridMath {

    fun rowParity(row: Int, rowParityOffset: Int): Int {
        val raw = (row + rowParityOffset) % 2
        return if (raw < 0) raw + 2 else raw
    }

    fun columnsForRow(row: Int, rowParityOffset: Int): Int {
        return if (rowParity(row, rowParityOffset) == 0) {
            BoardMetrics.COLS_EVEN
        } else {
            BoardMetrics.COLS_ODD
        }
    }

    fun isValidCell(row: Int, col: Int, rowParityOffset: Int): Boolean {
        if (row < 0) return false
        val maxCols = columnsForRow(row, rowParityOffset)
        return col in 0 until maxCols
    }

    fun cellToPixel(
        row: Int,
        col: Int,
        rowParityOffset: Int,
        metrics: BoardMetrics,
        rowSlideOffsetY: Float = 0f
    ): Vec2 {
        val isOdd = rowParity(row, rowParityOffset) == 1
        val x = if (isOdd) {
            metrics.horizontalMargin + metrics.bubbleRadius * 2f + col * metrics.bubbleRadius * 2f
        } else {
            metrics.horizontalMargin + metrics.bubbleRadius + col * metrics.bubbleRadius * 2f
        }
        val y = metrics.boardTopY + metrics.bubbleRadius + row * metrics.rowHeight + rowSlideOffsetY
        return Vec2(x, y)
    }

    fun neighborsOf(row: Int, col: Int, rowParityOffset: Int): List<GridCell> {
        val isOdd = rowParity(row, rowParityOffset) == 1
        val offsets = if (!isOdd) {
            listOf(
                0 to -1, 0 to 1,
                -1 to -1, -1 to 0,
                1 to -1, 1 to 0
            )
        } else {
            listOf(
                0 to -1, 0 to 1,
                -1 to 0, -1 to 1,
                1 to 0, 1 to 1
            )
        }
        return offsets.mapNotNull { (dr, dc) ->
            val nr = row + dr
            val nc = col + dc
            if (isValidCell(nr, nc, rowParityOffset)) GridCell(nr, nc) else null
        }
    }

    /**
     * Finds the nearest unoccupied valid hex grid cell to (x, y).
     */
    fun findNearestFreeCell(
        x: Float,
        y: Float,
        rowParityOffset: Int,
        metrics: BoardMetrics,
        occupied: Map<GridCell, GridBubble>,
        rowSlideOffsetY: Float = 0f
    ): GridCell {
        val approxRow = ((y - rowSlideOffsetY - metrics.boardTopY - metrics.bubbleRadius) / metrics.rowHeight)
            .roundToInt()
            .coerceAtLeast(0)

        var bestCell: GridCell? = null
        var bestDistSq = Float.MAX_VALUE
        val anchorPenalty = metrics.bubbleRadius * 6f

        for (r in (approxRow - 2).coerceAtLeast(0)..(approxRow + 2)) {
            val cols = columnsForRow(r, rowParityOffset)
            for (c in 0 until cols) {
                val candidate = GridCell(r, c)
                if (candidate in occupied) continue
                val isAnchored = r == 0 || neighborsOf(r, c, rowParityOffset).any { it in occupied }
                val pos = cellToPixel(r, c, rowParityOffset, metrics, rowSlideOffsetY)
                val dx = pos.x - x
                val dy = pos.y - y
                val distSq = dx * dx + dy * dy
                val weighted = if (isAnchored) distSq else distSq + anchorPenalty * anchorPenalty
                if (weighted < bestDistSq) {
                    bestDistSq = weighted
                    bestCell = candidate
                }
            }
        }
        return bestCell ?: GridCell(0, 0)
    }

    /**
     * Computes clamped aim angle in radians. Upward is -PI/2.
     * Clamped between -166 deg and -14 deg so shots always climb smoothly.
     */
    fun computeClampedAimAngle(
        touchX: Float,
        touchY: Float,
        originX: Float,
        originY: Float
    ): Float {
        val dx = touchX - originX
        val dy = (touchY - originY).coerceAtMost(-10f)
        val raw = atan2(dy.toDouble(), dx.toDouble()).toFloat()
        val minAngle = (-166.0 * PI / 180.0).toFloat()
        val maxAngle = (-14.0 * PI / 180.0).toFloat()
        return raw.coerceIn(minAngle, maxAngle)
    }

    /**
     * Raycasts the dotted aiming trajectory from the launcher with wall bounces.
     * Uses fast flat FloatArray coordinates and squared distance checks for zero GC lag.
     */
    fun computeTrajectory(
        angleRad: Float,
        maxBounces: Int,
        metrics: BoardMetrics,
        occupied: Map<GridCell, GridBubble>,
        rowParityOffset: Int,
        rowSlideOffsetY: Float = 0f
    ): TrajectoryPreview {
        val startX = metrics.launcherCenterX
        val startY = metrics.launcherCenterY
        val leftWall = metrics.horizontalMargin + metrics.bubbleRadius
        val rightWall = metrics.width - metrics.horizontalMargin - metrics.bubbleRadius
        val topCeiling = metrics.boardTopY + metrics.bubbleRadius + rowSlideOffsetY
        val collisionDist = metrics.bubbleRadius * 1.84f
        val collisionDistSq = collisionDist * collisionDist

        val points = ArrayList<Vec2>(4)
        points.add(Vec2(startX, startY))
        var x = startX
        var y = startY
        var vx = cos(angleRad)
        var vy = sin(angleRad)
        var bounces = 0
        val step = (metrics.bubbleRadius * 0.34f).coerceAtLeast(5f)
        val maxSteps = 380

        val count = occupied.size
        val posX = FloatArray(count)
        val posY = FloatArray(count)
        var idx = 0
        for (b in occupied.values) {
            val pos = cellToPixel(b.row, b.col, rowParityOffset, metrics, rowSlideOffsetY)
            posX[idx] = pos.x
            posY[idx] = pos.y
            idx++
        }

        var hit = false
        for (i in 0 until maxSteps) {
            x += vx * step
            y += vy * step

            if (x <= leftWall) {
                x = leftWall + (leftWall - x)
                vx = -vx
                points.add(Vec2(leftWall, y))
                bounces++
                if (bounces > maxBounces) break
            } else if (x >= rightWall) {
                x = rightWall - (x - rightWall)
                vx = -vx
                points.add(Vec2(rightWall, y))
                bounces++
                if (bounces > maxBounces) break
            }

            if (y <= topCeiling) {
                y = topCeiling
                hit = true
                break
            }

            var collided = false
            for (j in 0 until count) {
                val dx = x - posX[j]
                val dy = y - posY[j]
                if (dx * dx + dy * dy <= collisionDistSq) {
                    collided = true
                    break
                }
            }
            if (collided) {
                hit = true
                break
            }
        }

        val impact = Vec2(x, y)
        points.add(impact)

        val snapCell = if (hit) {
            findNearestFreeCell(x, y, rowParityOffset, metrics, occupied, rowSlideOffsetY)
        } else {
            null
        }
        val reticlePos = if (snapCell != null) {
            cellToPixel(snapCell.row, snapCell.col, rowParityOffset, metrics, rowSlideOffsetY)
        } else {
            impact
        }

        return TrajectoryPreview(
            points = points,
            impactPoint = reticlePos,
            snapCell = snapCell
        )
    }

    /**
     * Collects all cells within `maxSteps` hexagonal BFS hops from origin (for Bomb blast).
     */
    fun cellsWithinHexRadius(
        origin: GridCell,
        maxSteps: Int,
        rowParityOffset: Int
    ): Set<GridCell> {
        val visited = mutableSetOf(origin)
        var frontier = listOf(origin)
        repeat(maxSteps) {
            val next = mutableListOf<GridCell>()
            for (cell in frontier) {
                for (n in neighborsOf(cell.row, cell.col, rowParityOffset)) {
                    if (visited.add(n)) {
                        next.add(n)
                    }
                }
            }
            frontier = next
        }
        return visited
    }
}
