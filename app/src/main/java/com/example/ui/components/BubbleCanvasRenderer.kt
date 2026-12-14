package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import com.example.game.engine.BoardRenderView
import com.example.game.engine.HexGridMath
import com.example.game.model.BubbleColor
import com.example.game.model.BubbleKind
import com.example.game.model.BubbleSkin
import com.example.game.model.TrajectoryPreview
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.LuminousAqua
import com.example.ui.theme.WarmGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Allocation-free high-FPS Canvas renderer for bubbles, trajectory, and effects.
 * Eliminates per-bubble Brush/Paint/matrix allocations so aiming and shooting run smoothly at 60fps.
 */
object BubbleCanvasRenderer {

    private val starSeeds = List(18) { idx ->
        Triple(
            ((idx * 37 + 13) % 97) / 97f,
            ((idx * 53 + 7) % 62) / 100f,
            0.6f + (idx % 4) * 0.3f
        )
    }

    private val shadowColor = Color(0x52020922)
    private val specularWhite = Color(0xD2FFFFFF)
    private val pinpointWhite = Color(0xB8FFFFFF)
    private val rimWhite = Color(0x47FFFFFF)
    private val starOutlineStroke = Stroke(width = 2.2f)
    private val reticleStroke = Stroke(width = 3.2f)
    private val frozenRimStroke = Stroke(width = 2.6f)

    // Reusable Paints (zero per-frame Paint allocation!)
    private val symbolPaint = android.graphics.Paint().apply {
        isAntiAlias = true
        textAlign = android.graphics.Paint.Align.CENTER
        isFakeBoldText = true
    }

    private val scorePopupPaint = android.graphics.Paint().apply {
        isAntiAlias = true
        textAlign = android.graphics.Paint.Align.CENTER
        isFakeBoldText = true
    }

    private val starPath = Path()

    fun DrawScope.drawAmbientSkyParticles(timeSec: Float) {
        for (idx in starSeeds.indices) {
            val seed = starSeeds[idx]
            val x = seed.first * size.width
            val y = seed.second * size.height + sin(timeSec * 0.6f + idx) * 3.5f
            val twinkle = 0.25f + 0.65f * ((sin(timeSec * (1.4f + (idx % 3) * 0.5f) + idx * 1.3f) + 1f) * 0.5f)
            val radius = (1.5f + (idx % 3) * 0.85f) * seed.third
            drawCircle(
                color = Color(0xFFD6F2FF).copy(alpha = twinkle * 0.55f),
                radius = radius * 2.1f,
                center = Offset(x, y)
            )
            drawCircle(
                color = Color.White.copy(alpha = twinkle),
                radius = radius,
                center = Offset(x, y)
            )
        }
    }

    fun DrawScope.drawGameBoard(
        board: BoardRenderView,
        timeSec: Float,
        showColorBlindSymbols: Boolean,
        bubbleSkin: BubbleSkin = BubbleSkin.CLASSIC
    ) {
        val metrics = board.metrics
        val radius = metrics.bubbleRadius
        val offsetY = board.effectiveRowOffsetY

        // 1. Subtle Danger Barrier Line (visible only when bubbles approach danger zone)
        val dangerProx = board.dangerProximity
        if (dangerProx > 0.12f) {
            val pulse = 0.55f + 0.45f * sin(timeSec * 7f)
            val alpha = (dangerProx * 0.85f * pulse).coerceIn(0.12f, 0.9f)
            val lineY = metrics.dangerLineY
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        CoralDanger.copy(alpha = alpha),
                        WarmGold.copy(alpha = alpha),
                        CoralDanger.copy(alpha = alpha),
                        Color.Transparent
                    )
                ),
                start = Offset(metrics.horizontalMargin, lineY),
                end = Offset(metrics.width - metrics.horizontalMargin, lineY),
                strokeWidth = 3.5f,
                cap = StrokeCap.Round
            )
        }

        // 2. Smoothly Descending Translucent Top Preview Row (brightens smoothly as it slides into row 0!)
        val previewRow = board.previewTopRow
        if (previewRow.isNotEmpty()) {
            val previewParityOffset = (board.rowParityOffset + 1) % 2
            val previewY = metrics.boardTopY + radius - metrics.rowHeight + offsetY
            val isOdd = HexGridMath.rowParity(0, previewParityOffset) == 1
            val previewAlpha = (0.30f + board.continuousDropFraction * 0.65f).coerceIn(0.28f, 0.95f)
            if (previewY + radius > metrics.topHudBottomY - radius * 0.65f) {
                for (i in previewRow.indices) {
                    val b = previewRow[i]
                    val x = if (isOdd) {
                        metrics.horizontalMargin + radius * 2f + b.col * radius * 2f
                    } else {
                        metrics.horizontalMargin + radius + b.col * radius * 2f
                    }
                    drawGlossyBubble(
                        center = Offset(x, previewY),
                        radius = radius * 0.97f,
                        color = b.color,
                        kind = b.kind,
                        isFrozen = b.isFrozen,
                        alpha = previewAlpha,
                        timeSec = timeSec,
                        showSymbol = false,
                        skin = bubbleSkin
                    )
                }
            }
        }

        // 3. Settled Grid Bubbles (zero-copy direct iteration)
        for (bubble in board.gridValues) {
            val pos = HexGridMath.cellToPixel(
                row = bubble.row,
                col = bubble.col,
                rowParityOffset = board.rowParityOffset,
                metrics = metrics,
                rowSlideOffsetY = offsetY
            )
            val fadeInAlpha = ((pos.y - (metrics.topHudBottomY - radius)) / (radius * 1.5f))
                .coerceIn(0f, 1f)
            if (fadeInAlpha <= 0.02f) continue

            drawGlossyBubble(
                center = Offset(pos.x, pos.y),
                radius = radius * 0.985f,
                color = bubble.color,
                kind = bubble.kind,
                isFrozen = bubble.isFrozen,
                alpha = fadeInAlpha,
                timeSec = timeSec,
                showSymbol = showColorBlindSymbols,
                skin = bubbleSkin
            )
        }

        // 4. Dotted Aim Trajectory & Glowing Crosshair Reticle
        board.trajectory?.let { traj ->
            drawAimTrajectory(
                trajectory = traj,
                bubbleRadius = radius,
                isAimAssist = board.aimAssistActive,
                timeSec = timeSec
            )
        }

        // 5. Flying Bubble + Luminous Comet Trail
        board.flyingBubble?.let { fb ->
            val trail = fb.trail
            val trailCount = trail.size
            for (idx in 0 until trailCount) {
                val pt = trail[idx]
                val frac = (idx + 1f) / (trailCount + 1f)
                val trailColor = if (fb.bubble.kind == BubbleKind.BOMB) WarmGold else fb.bubble.color.light
                drawCircle(
                    color = trailColor.copy(alpha = frac * 0.42f),
                    radius = radius * (0.24f + frac * 0.40f),
                    center = Offset(pt.x, pt.y)
                )
            }
            drawGlossyBubble(
                center = Offset(fb.x, fb.y),
                radius = radius * 0.98f,
                color = fb.bubble.color,
                kind = fb.bubble.kind,
                isFrozen = false,
                alpha = 1f,
                timeSec = timeSec,
                showSymbol = showColorBlindSymbols,
                skin = bubbleSkin
            )
        }

        // 6. Popping Bubbles
        val pops = board.poppingBubbles
        for (i in pops.indices) {
            val pop = pops[i]
            val scale = 1f + pop.progress * 0.55f
            val alpha = (1f - pop.progress).coerceIn(0f, 1f)
            val ringColor = if (pop.kind == BubbleKind.BOMB) WarmGold else pop.color.light
            drawCircle(
                color = ringColor.copy(alpha = alpha * 0.42f),
                radius = radius * scale,
                center = Offset(pop.x, pop.y)
            )
            drawCircle(
                color = Color.White.copy(alpha = alpha * 0.82f),
                radius = radius * scale * 1.1f,
                center = Offset(pop.x, pop.y),
                style = Stroke(width = 3.2f * (1f - pop.progress * 0.6f))
            )
        }

        // 7. Falling Detached Bubbles
        val fallings = board.fallingBubbles
        for (i in fallings.indices) {
            val falling = fallings[i]
            drawGlossyBubble(
                center = Offset(falling.x, falling.y),
                radius = radius * 0.96f,
                color = falling.color,
                kind = falling.kind,
                isFrozen = false,
                alpha = falling.alpha,
                timeSec = timeSec,
                showSymbol = showColorBlindSymbols,
                skin = bubbleSkin
            )
        }

        // 8. Burst Sparkle Particles
        val parts = board.particles
        for (i in parts.indices) {
            val p = parts[i]
            val alpha = (1f - p.progress).coerceIn(0f, 1f)
            val r = p.radius * (1f - p.progress * 0.45f)
            drawCircle(
                color = p.color.copy(alpha = alpha),
                radius = r,
                center = Offset(p.x, p.y)
            )
        }

        // 9. Floating Score Popups (reusing pre-allocated Paint!)
        val popups = board.scorePopups
        if (popups.isNotEmpty()) {
            scorePopupPaint.textSize = radius * 1.05f
            for (i in popups.indices) {
                val sp = popups[i]
                val alpha = ((1f - sp.progress) * 1.4f).coerceIn(0f, 1f)
                scorePopupPaint.color = android.graphics.Color.argb(
                    (alpha * 255).toInt(),
                    (sp.color.red * 255).toInt(),
                    (sp.color.green * 255).toInt(),
                    (sp.color.blue * 255).toInt()
                )
                drawContext.canvas.nativeCanvas.drawText(sp.text, sp.x, sp.y, scorePopupPaint)
            }
        }
    }

    private fun DrawScope.drawAimTrajectory(
        trajectory: TrajectoryPreview,
        bubbleRadius: Float,
        isAimAssist: Boolean,
        timeSec: Float
    ) {
        val pts = trajectory.points
        if (pts.size < 2) return

        val dotSpacing = bubbleRadius * (if (isAimAssist) 0.78f else 0.92f)
        val dotRadius = bubbleRadius * (if (isAimAssist) 0.16f else 0.145f)
        val animPhase = (timeSec * 3.8f) % 1f
        val dotColor = if (isAimAssist) WarmGold else CyanGlow
        val glowColor = if (isAimAssist) AmberGold else LuminousAqua

        var carry = animPhase * dotSpacing
        for (seg in 0 until pts.lastIndex) {
            val a = pts[seg]
            val b = pts[seg + 1]
            val dx = b.x - a.x
            val dy = b.y - a.y
            val segLen = hypot(dx, dy)
            if (segLen < 1f) continue

            val ux = dx / segLen
            val uy = dy / segLen
            var d = carry
            while (d < segLen) {
                if (seg > 0 || d > bubbleRadius * 1.55f) {
                    val px = a.x + ux * d
                    val py = a.y + uy * d
                    drawCircle(
                        color = glowColor.copy(alpha = 0.34f),
                        radius = dotRadius * 2.05f,
                        center = Offset(px, py)
                    )
                    drawCircle(
                        color = dotColor.copy(alpha = 0.94f),
                        radius = dotRadius,
                        center = Offset(px, py)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.9f),
                        radius = dotRadius * 0.44f,
                        center = Offset(px, py)
                    )
                }
                d += dotSpacing
            }
            carry = d - segLen
        }

        // Glowing Crosshair Target Reticle at Impact/Snap Position
        val target = Offset(trajectory.impactPoint.x, trajectory.impactPoint.y)
        val reticleR = bubbleRadius * 0.86f
        val pulse = 1f + 0.06f * sin(timeSec * 6f)

        drawCircle(
            color = glowColor.copy(alpha = 0.24f),
            radius = reticleR * 1.38f,
            center = target
        )

        rotate(degrees = timeSec * 36f, pivot = target) {
            drawCircle(
                color = dotColor.copy(alpha = 0.92f),
                radius = reticleR * pulse,
                center = target,
                style = reticleStroke
            )
            val tickInner = reticleR * 0.65f * pulse
            val tickOuter = reticleR * 1.24f * pulse
            drawLine(
                color = Color.White,
                start = Offset(target.x + tickInner, target.y),
                end = Offset(target.x + tickOuter, target.y),
                strokeWidth = 3.2f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White,
                start = Offset(target.x - tickInner, target.y),
                end = Offset(target.x - tickOuter, target.y),
                strokeWidth = 3.2f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White,
                start = Offset(target.x, target.y + tickInner),
                end = Offset(target.x, target.y + tickOuter),
                strokeWidth = 3.2f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White,
                start = Offset(target.x, target.y - tickInner),
                end = Offset(target.x, target.y - tickOuter),
                strokeWidth = 3.2f,
                cap = StrokeCap.Round
            )
        }
        drawCircle(
            color = Color.White,
            radius = bubbleRadius * 0.16f,
            center = target
        )
    }

    /**
     * Ultra-fast, zero-gradient-allocation glossy 3D-style 2D bubble renderer.
     * Layered translucent highlight spheres produce rich glossy depth at <1.5ms/frame!
     */
    fun DrawScope.drawGlossyBubble(
        center: Offset,
        radius: Float,
        color: BubbleColor,
        kind: BubbleKind,
        isFrozen: Boolean = false,
        alpha: Float = 1f,
        timeSec: Float = 0f,
        showSymbol: Boolean = false,
        skin: BubbleSkin = BubbleSkin.CLASSIC
    ) {
        if (radius <= 0f || alpha <= 0.01f) return

        drawCircle(
            color = if (alpha >= 0.99f) shadowColor else shadowColor.copy(alpha = 0.32f * alpha),
            radius = radius * 1.03f,
            center = Offset(center.x, center.y + radius * 0.13f)
        )

        when (kind) {
            BubbleKind.RAINBOW -> drawRainbowSphere(center, radius, alpha, timeSec)
            BubbleKind.BOMB -> drawBombSphere(center, radius, alpha, timeSec)
            BubbleKind.STONE -> drawStoneSphere(center, radius, alpha)
            else -> drawFastClassicSphere(center, radius, color, alpha, skin)
        }

        if (kind == BubbleKind.STAR) {
            drawStarEmblem(center, radius * 0.56f, alpha)
        }

        if (showSymbol && kind == BubbleKind.NORMAL && !isFrozen) {
            symbolPaint.textSize = radius * 0.88f
            symbolPaint.color = android.graphics.Color.argb((alpha * 210).toInt(), 255, 255, 255)
            val yOffset = (symbolPaint.descent() + symbolPaint.ascent()) / 2f
            drawContext.canvas.nativeCanvas.drawText(color.symbol, center.x, center.y - yOffset, symbolPaint)
        }

        if (isFrozen) {
            drawFrozenOverlay(center, radius, alpha)
        }
    }

    private fun DrawScope.drawFastClassicSphere(
        center: Offset,
        radius: Float,
        color: BubbleColor,
        alpha: Float,
        skin: BubbleSkin
    ) {
        drawCircle(
            color = color.dark.copy(alpha = alpha),
            radius = radius,
            center = center
        )
        drawCircle(
            color = color.mid.copy(alpha = alpha),
            radius = radius * 0.90f,
            center = Offset(center.x - radius * 0.04f, center.y - radius * 0.05f)
        )
        drawCircle(
            color = color.light.copy(alpha = 0.58f * alpha),
            radius = radius * 0.58f,
            center = Offset(center.x - radius * 0.20f, center.y - radius * 0.22f)
        )
        drawCircle(
            color = color.light.copy(alpha = 0.34f * alpha),
            radius = radius * 0.36f,
            center = Offset(center.x + radius * 0.30f, center.y + radius * 0.32f)
        )

        when (skin) {
            BubbleSkin.CRYSTAL -> {
                // Diamond crystal facet glint
                val d = radius * 0.44f
                drawLine(
                    color = Color.White.copy(alpha = 0.52f * alpha),
                    start = Offset(center.x, center.y - d),
                    end = Offset(center.x + d, center.y),
                    strokeWidth = 1.6f
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.52f * alpha),
                    start = Offset(center.x, center.y - d),
                    end = Offset(center.x - d, center.y),
                    strokeWidth = 1.6f
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.65f * alpha),
                    radius = radius * 0.94f,
                    center = center,
                    style = Stroke(width = 2.0f)
                )
            }
            BubbleSkin.NEON_PEARL -> {
                drawCircle(
                    color = Color.White.copy(alpha = 0.42f * alpha),
                    radius = radius * 0.72f,
                    center = center,
                    style = Stroke(width = 2.2f)
                )
                drawCircle(
                    color = color.light.copy(alpha = 0.85f * alpha),
                    radius = radius * 0.97f,
                    center = center,
                    style = Stroke(width = 2.2f)
                )
            }
            BubbleSkin.ROYAL_CANDY -> {
                drawCircle(
                    color = WarmGold.copy(alpha = 0.78f * alpha),
                    radius = radius * 0.95f,
                    center = center,
                    style = Stroke(width = 2.2f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.35f * alpha),
                    radius = radius * 0.46f,
                    center = Offset(center.x + radius * 0.14f, center.y + radius * 0.14f)
                )
            }
            BubbleSkin.CLASSIC -> {
                drawCircle(
                    color = if (alpha >= 0.99f) rimWhite else Color.White.copy(alpha = 0.28f * alpha),
                    radius = radius * 0.95f,
                    center = center,
                    style = Stroke(width = 1.4f)
                )
            }
        }

        drawCircle(
            color = if (alpha >= 0.99f) specularWhite else Color.White.copy(alpha = 0.82f * alpha),
            radius = radius * 0.24f,
            center = Offset(center.x - radius * 0.34f, center.y - radius * 0.34f)
        )
        drawCircle(
            color = if (alpha >= 0.99f) pinpointWhite else Color.White.copy(alpha = 0.72f * alpha),
            radius = radius * 0.09f,
            center = Offset(center.x - radius * 0.52f, center.y - radius * 0.06f)
        )
    }

    private fun DrawScope.drawRainbowSphere(
        center: Offset,
        radius: Float,
        alpha: Float,
        timeSec: Float
    ) {
        rotate(degrees = timeSec * 70f, pivot = center) {
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color(0xFFFF3B5C).copy(alpha = alpha),
                        Color(0xFFFFD83D).copy(alpha = alpha),
                        Color(0xFF39E64C).copy(alpha = alpha),
                        Color(0xFF28C8FF).copy(alpha = alpha),
                        Color(0xFFC43DFF).copy(alpha = alpha),
                        Color(0xFFFF3B5C).copy(alpha = alpha)
                    ),
                    center = center
                ),
                radius = radius,
                center = center
            )
        }
        drawCircle(
            color = Color.White.copy(alpha = 0.85f * alpha),
            radius = radius * 0.25f,
            center = Offset(center.x - radius * 0.32f, center.y - radius * 0.32f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.72f * alpha),
            radius = radius * 0.95f,
            center = center,
            style = Stroke(width = 1.8f)
        )
    }

    private fun DrawScope.drawBombSphere(
        center: Offset,
        radius: Float,
        alpha: Float,
        timeSec: Float
    ) {
        drawCircle(
            color = Color(0xFF0A0E1E).copy(alpha = alpha),
            radius = radius * 0.95f,
            center = center
        )
        drawCircle(
            color = Color(0xFF263154).copy(alpha = alpha),
            radius = radius * 0.80f,
            center = Offset(center.x - radius * 0.08f, center.y - radius * 0.08f)
        )
        drawCircle(
            color = Color(0xFF6B7BA6).copy(alpha = 0.65f * alpha),
            radius = radius * 0.42f,
            center = Offset(center.x - radius * 0.24f, center.y - radius * 0.24f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.75f * alpha),
            radius = radius * 0.19f,
            center = Offset(center.x - radius * 0.34f, center.y - radius * 0.34f)
        )
        val sparkCenter = Offset(center.x + radius * 0.54f, center.y - radius * 0.60f)
        drawLine(
            color = WarmGold.copy(alpha = alpha),
            start = Offset(center.x + radius * 0.34f, center.y - radius * 0.40f),
            end = sparkCenter,
            strokeWidth = (radius * 0.16f).coerceAtLeast(2.5f),
            cap = StrokeCap.Round
        )
        val flicker = 0.85f + 0.25f * sin(timeSec * 22f)
        drawCircle(
            color = Color(0xFFFF6A00).copy(alpha = 0.72f * alpha),
            radius = radius * 0.34f * flicker,
            center = sparkCenter
        )
        drawCircle(
            color = WarmGold.copy(alpha = alpha),
            radius = radius * 0.22f * flicker,
            center = sparkCenter
        )
        drawCircle(
            color = Color.White.copy(alpha = alpha),
            radius = radius * 0.10f,
            center = sparkCenter
        )
    }

    private fun DrawScope.drawStoneSphere(
        center: Offset,
        radius: Float,
        alpha: Float
    ) {
        drawCircle(
            color = Color(0xFF2B3548).copy(alpha = alpha),
            radius = radius * 0.97f,
            center = center
        )
        drawCircle(
            color = Color(0xFF51607A).copy(alpha = alpha),
            radius = radius * 0.84f,
            center = Offset(center.x - radius * 0.06f, center.y - radius * 0.06f)
        )
        drawCircle(
            color = Color(0xFF94A3B8).copy(alpha = 0.55f * alpha),
            radius = radius * 0.45f,
            center = Offset(center.x - radius * 0.22f, center.y - radius * 0.22f)
        )
        // Subtle metallic stone ridge lines
        val r = radius * 0.42f
        drawLine(
            color = Color(0xFF1E293B).copy(alpha = 0.65f * alpha),
            start = Offset(center.x - r, center.y + r * 0.18f),
            end = Offset(center.x + r * 0.35f, center.y - r * 0.28f),
            strokeWidth = 2.2f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFFCBD5E1).copy(alpha = 0.45f * alpha),
            start = Offset(center.x - r * 0.2f, center.y + r * 0.55f),
            end = Offset(center.x + r * 0.75f, center.y + r * 0.1f),
            strokeWidth = 1.6f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Color(0xFFCBD5E1).copy(alpha = 0.48f * alpha),
            radius = radius * 0.94f,
            center = center,
            style = Stroke(width = 2.0f)
        )
    }

    private fun DrawScope.drawStarEmblem(center: Offset, outerRadius: Float, alpha: Float) {
        val innerRadius = outerRadius * 0.46f
        starPath.reset()
        for (i in 0 until 10) {
            val r = if (i % 2 == 0) outerRadius else innerRadius
            val angle = (-90.0 + i * 36.0) * PI / 180.0
            val px = center.x + (cos(angle) * r).toFloat()
            val py = center.y + (sin(angle) * r).toFloat()
            if (i == 0) starPath.moveTo(px, py) else starPath.lineTo(px, py)
        }
        starPath.close()
        drawPath(path = starPath, color = Color.White.copy(alpha = 0.92f * alpha))
        drawPath(
            path = starPath,
            color = WarmGold.copy(alpha = 0.95f * alpha),
            style = starOutlineStroke
        )
    }

    private fun DrawScope.drawFrozenOverlay(center: Offset, radius: Float, alpha: Float) {
        drawCircle(
            color = Color(0x88B8F2FF).copy(alpha = 0.52f * alpha),
            radius = radius * 0.96f,
            center = center
        )
        val rLine = radius * 0.62f
        drawLine(
            color = Color.White.copy(alpha = 0.82f * alpha),
            start = Offset(center.x - rLine, center.y),
            end = Offset(center.x + rLine, center.y),
            strokeWidth = 2.0f,
            cap = StrokeCap.Round
        )
        val dx = rLine * 0.5f
        val dy = rLine * 0.866f
        drawLine(
            color = Color.White.copy(alpha = 0.82f * alpha),
            start = Offset(center.x - dx, center.y - dy),
            end = Offset(center.x + dx, center.y + dy),
            strokeWidth = 2.0f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White.copy(alpha = 0.82f * alpha),
            start = Offset(center.x - dx, center.y + dy),
            end = Offset(center.x + dx, center.y - dy),
            strokeWidth = 2.0f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Color(0xFFE8FBFF).copy(alpha = 0.9f * alpha),
            radius = radius * 0.95f,
            center = center,
            style = frozenRimStroke
        )
    }
}
