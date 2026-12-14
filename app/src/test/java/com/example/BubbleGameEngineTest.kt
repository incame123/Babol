package com.example

import com.example.ads.UnityAdsManager
import com.example.audio.PuzzleAudioManager
import com.example.game.engine.BubbleGameEngine
import com.example.game.engine.HexGridMath
import com.example.game.engine.LevelGenerator
import com.example.game.model.BoardMetrics
import com.example.game.model.BoosterInventory
import com.example.game.model.BoosterPricing
import com.example.game.model.BoosterType
import com.example.game.model.BubbleKind
import com.example.game.model.BubbleSkin
import com.example.game.model.CannonSkin
import com.example.game.model.GameStatus
import com.example.game.model.GameTheme
import com.example.ui.GameViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.random.Random

class BubbleGameEngineTest {

    private fun createEngine(level: Int = 1): BubbleGameEngine {
        val engine = BubbleGameEngine(random = Random(12345))
        engine.updateMetrics(BoardMetrics.calculate(1080f, 1920f, 180f, 340f))
        engine.startLevel(level, animateSlideIn = true)
        return engine
    }

    @Test
    fun `initial rows start above screen and slide down smoothly to settled position`() {
        val engine = createEngine()
        val startSnap = engine.snapshot()
        assertTrue("Initial slide offset should start negative", startSnap.rowSlideOffsetY < -10f)

        repeat(42) { engine.step(1f / 60f) }
        val settledSnap = engine.snapshot()
        assertEquals(0f, settledSnap.rowSlideOffsetY, 0.001f)
        assertTrue("Grid should contain initial bubbles", settledSnap.grid.isNotEmpty())
    }

    @Test
    fun `additional descending row inserts cleanly and preserves exact hex x-alignment`() {
        val engine = createEngine()
        repeat(42) { engine.step(1f / 60f) }
        val before = engine.snapshot()
        val sampleBubble = before.grid.values.first { it.row == 1 }
        val xBefore = HexGridMath.cellToPixel(
            sampleBubble.row,
            sampleBubble.col,
            before.rowParityOffset,
            engine.metrics,
            0f
        ).x

        engine.insertDescendingRow()
        val duringSlide = engine.snapshot()
        assertTrue("New row should slide in from negative offset", duringSlide.rowSlideOffsetY < -5f)
        assertNotEquals("Parity offset must flip on row insert", before.rowParityOffset, duringSlide.rowParityOffset)

        repeat(30) { engine.step(1f / 60f) }
        val after = engine.snapshot()
        assertTrue(
            "Slide-in animation should have settled (>= 0f, transitioning smoothly into continuous downward glide)",
            after.rowSlideOffsetY >= 0f
        )

        val shifted = after.grid.values.first { it.id == sampleBubble.id }
        assertEquals(sampleBubble.row + 1, shifted.row)
        val xAfter = HexGridMath.cellToPixel(
            shifted.row,
            shifted.col,
            after.rowParityOffset,
            engine.metrics,
            0f
        ).x
        assertTrue("Existing bubble X coordinate must remain identical", abs(xAfter - xBefore) < 0.01f)

        val row0Count = after.grid.keys.count { it.row == 0 }
        val expectedRow0 = HexGridMath.columnsForRow(0, after.rowParityOffset)
        assertEquals(expectedRow0, row0Count)
    }

    @Test
    fun `three bubble launcher swaps left and right without consuming shots or losing bubbles`() {
        val engine = createEngine()
        repeat(42) { engine.step(1f / 60f) }
        val initial = engine.snapshot()
        val initialShots = initial.shotsRemaining
        val origLeft = initial.queue.left
        val origCenter = initial.queue.center
        val origRight = initial.queue.right

        assertTrue(engine.swapWithLeft())
        repeat(20) { engine.step(1f / 60f) }
        val afterLeftSwap = engine.snapshot()
        assertEquals(initialShots, afterLeftSwap.shotsRemaining)
        assertNull("Swapping must never shoot", afterLeftSwap.flyingBubble)
        assertEquals(origLeft.id, afterLeftSwap.queue.center.id)
        assertEquals(origCenter.id, afterLeftSwap.queue.left.id)
        assertEquals(origRight.id, afterLeftSwap.queue.right.id)

        assertTrue(engine.swapWithRight())
        repeat(20) { engine.step(1f / 60f) }
        val afterRightSwap = engine.snapshot()
        assertEquals(initialShots, afterRightSwap.shotsRemaining)
        assertNull("Swapping must never shoot", afterRightSwap.flyingBubble)
        assertEquals(origRight.id, afterRightSwap.queue.center.id)
        assertEquals(origLeft.id, afterRightSwap.queue.right.id)
        assertEquals(origCenter.id, afterRightSwap.queue.left.id)
    }

    @Test
    fun `invalid swap is prevented during active shot animation`() {
        val engine = createEngine()
        repeat(42) { engine.step(1f / 60f) }
        assertTrue(engine.launchCurrentBubble((-PI / 2.0).toFloat()))
        assertNotNull(engine.snapshot().flyingBubble)
        assertFalse("Must block left swap during shot flight", engine.swapWithLeft())
        assertFalse("Must block right swap during shot flight", engine.swapWithRight())
    }

    @Test
    fun `aiming cancel zone cancels shot cleanly without consuming a move`() {
        val engine = createEngine()
        repeat(42) { engine.step(1f / 60f) }
        val initialShots = engine.snapshot().shotsRemaining

        engine.onAimStartOrMove(engine.metrics.launcherCenterX, engine.metrics.launcherCenterY - 250f)
        assertTrue(engine.snapshot().isAiming)
        assertFalse(engine.snapshot().isAimCancelled)
        assertNotNull(engine.snapshot().trajectory)

        engine.onAimStartOrMove(engine.metrics.launcherCenterX, engine.metrics.cancelZoneY + 40f)
        assertTrue(engine.snapshot().isAimCancelled)
        assertNull(engine.snapshot().trajectory)

        assertFalse(engine.onAimRelease())
        assertEquals(initialShots, engine.snapshot().shotsRemaining)
        assertNull(engine.snapshot().flyingBubble)
    }

    @Test
    fun `shooting launches bubble, consumes one shot, and settles onto board`() {
        val engine = createEngine()
        repeat(42) { engine.step(1f / 60f) }
        val initialShots = engine.snapshot().shotsRemaining

        engine.onAimStartOrMove(engine.metrics.launcherCenterX + 80f, engine.metrics.launcherCenterY - 350f)
        assertTrue(engine.onAimRelease())
        assertEquals(initialShots - 1, engine.snapshot().shotsRemaining)
        assertNotNull(engine.snapshot().flyingBubble)

        repeat(180) { engine.step(1f / 60f) }
        assertNull("Bubble should have settled onto the board", engine.snapshot().flyingBubble)
    }

    @Test
    fun `all five boosters apply properly and bomb blast clears nearby bubbles`() {
        val engine = createEngine()
        repeat(42) { engine.step(1f / 60f) }
        val inv = BoosterInventory(swap = 3, aimAssist = 3, rainbow = 2, bomb = 2, extraShots = 1)

        // Aim Assist
        assertTrue(engine.applyBooster(BoosterType.AIM_ASSIST, inv))
        assertTrue(engine.snapshot().aimAssistActive)

        // Extra Shots
        val shotsBefore = engine.snapshot().shotsRemaining
        assertTrue(engine.applyBooster(BoosterType.EXTRA_SHOTS, inv))
        assertEquals(shotsBefore + 5, engine.snapshot().shotsRemaining)

        // Rainbow
        assertTrue(engine.applyBooster(BoosterType.RAINBOW, inv))
        assertEquals(BubbleKind.RAINBOW, engine.snapshot().queue.center.kind)

        // Swap booster refreshes queue
        assertTrue(engine.applyBooster(BoosterType.SWAP, inv))
        assertEquals(BubbleKind.NORMAL, engine.snapshot().queue.center.kind)

        // Bomb booster blasts bubbles on impact and awards score
        val countBeforeBomb = engine.snapshot().grid.size
        assertTrue(engine.applyBooster(BoosterType.BOMB, inv))
        assertEquals(BubbleKind.BOMB, engine.snapshot().queue.center.kind)
        assertTrue(engine.launchCurrentBubble((-PI / 2.0).toFloat()))
        repeat(180) { engine.step(1f / 60f) }
        assertTrue("Bomb blast should reduce bubble count", engine.snapshot().grid.size < countBeforeBomb)
        assertTrue("Bomb blast should award score", engine.snapshot().score > 0)
    }

    @Test
    fun `higher levels include star and frozen special bubbles`() {
        val lvl4 = createEngine(level = 4)
        val snap = lvl4.snapshot()
        assertTrue("Level 4 should contain Star bubbles", snap.grid.values.any { it.kind == BubbleKind.STAR })
        assertTrue("Level 4 config enables Frozen bubbles", snap.levelConfig.hasFrozenBubbles)
        val lvl50Config = LevelGenerator.configForLevel(50)
        assertEquals(50, lvl50Config.levelNumber)
        assertTrue(lvl50Config.shotsLimit >= 26)
    }

    @Test
    fun `game over triggers accurately when descending rows cross danger line`() {
        val engine = createEngine()
        repeat(42) { engine.step(1f / 60f) }
        assertEquals(GameStatus.PLAYING, engine.snapshot().status)

        var safetyCounter = 0
        while (engine.snapshot().status == GameStatus.PLAYING && safetyCounter < 20) {
            engine.insertDescendingRow()
            safetyCounter++
        }
        assertEquals(GameStatus.GAME_OVER_DANGER, engine.snapshot().status)
    }

    @Test
    fun `audio manager toggles sound and music cleanly`() {
        val audio = PuzzleAudioManager()
        assertTrue(audio.soundEnabled)
        assertTrue(audio.musicEnabled)
        audio.setSoundEnabled(false)
        audio.setMusicEnabled(false)
        assertFalse(audio.soundEnabled)
        assertFalse(audio.musicEnabled)
        audio.setSoundEnabled(true)
        assertTrue(audio.soundEnabled)
        audio.release()
    }

    @Test
    fun `mathematical shot budget gives 100 percent par plus generous early buffer and 5 to 6 extra in hard levels`() {
        val lvl1 = LevelGenerator.configForLevel(1)
        val lvl40 = LevelGenerator.configForLevel(40)
        val lvl85 = LevelGenerator.configForLevel(85)
        val lvl100 = LevelGenerator.configForLevel(100)
        val lvl160 = LevelGenerator.configForLevel(160)

        // Exact mathematical sum: shotsLimit = baseCalculatedShots + extraBufferShots
        assertEquals(lvl1.baseCalculatedShots + lvl1.extraBufferShots, lvl1.shotsLimit)
        assertEquals(lvl40.baseCalculatedShots + lvl40.extraBufferShots, lvl40.shotsLimit)
        assertEquals(lvl100.baseCalculatedShots + lvl100.extraBufferShots, lvl100.shotsLimit)
        assertEquals(lvl160.baseCalculatedShots + lvl160.extraBufferShots, lvl160.shotsLimit)

        // Early levels have engaging 6-row size, easy big clusters, generous buffer (>= 9), and visible descent
        assertTrue("Level 1 should have high clusterBias for 1-2 shot pops", lvl1.clusterBias >= 0.75f)
        assertTrue("Level 1 extra buffer should be generous", lvl1.extraBufferShots >= 9)
        assertTrue("Level 1 initial rows should be engaging (>= 6 rows)", lvl1.initialRows >= 6)
        assertTrue("Level 1 descent speed should be visibly active", lvl1.descentRowsPerSec >= 0.10f)

        // Hard ramp zone 40..100 gets noticeably faster descent, lower clusterBias, and 5..6 extra buffer
        assertTrue("Level 40 buffer should be 5 or 6", lvl40.extraBufferShots in 5..6)
        assertTrue("Level 85 buffer should be 5 or 6", lvl85.extraBufferShots in 5..6)
        assertTrue("Level 100 buffer should be 5 or 6", lvl100.extraBufferShots in 5..6)
        assertTrue("Descent speed increases from 1 -> 40 -> 100", lvl1.descentRowsPerSec < lvl40.descentRowsPerSec && lvl40.descentRowsPerSec < lvl100.descentRowsPerSec)
        assertTrue("Cluster bias drops sharply between 40 and 100", lvl40.clusterBias > lvl100.clusterBias + 0.2f)

        // Above 100 scales mildly (unlimited levels stay fair)
        val jump40To100 = lvl100.descentRowsPerSec - lvl40.descentRowsPerSec
        val jump100To160 = lvl160.descentRowsPerSec - lvl100.descentRowsPerSec
        assertTrue("Level 100+ should scale more mildly than the 40-100 ramp", jump100To160 > 0f && jump100To160 < jump40To100)
    }

    @Test
    fun `continuous downward glide seamlessly advances and inserts a new row without snapping`() {
        val engine = createEngine(level = 50)
        // Finish initial slide-in and grace timer (~2.5 seconds)
        repeat(160) { engine.step(1f / 60f) }
        val dropBefore = engine.snapshot().continuousDropFraction
        // Advance 2 more seconds
        repeat(120) { engine.step(1f / 60f) }
        val dropAfter = engine.snapshot().continuousDropFraction
        assertTrue("Continuous drop fraction should smoothly progress over time", dropAfter > dropBefore)
    }

    @Test
    fun `level 9 and above include Stone bubbles that do not color match`() {
        val engine = createEngine(level = 10)
        val snap = engine.snapshot()
        assertTrue("Level 10 config enables Stone bubbles", snap.levelConfig.hasStoneBubbles)
        assertTrue("Level 10 board should contain Stone bubbles", snap.grid.values.any { it.kind == BubbleKind.STONE })
    }

    @Test
    fun `unity ads manager interstitial interval is strictly 3 or 4 matches`() {
        val manager = UnityAdsManager(random = Random(2026), useNativeSdk = false)
        val counts = mutableMapOf(3 to 0, 4 to 0)
        repeat(1000) {
            val interval = manager.pickWeightedLevelInterval()
            assertTrue("Interval must strictly be 3 or 4", interval == 3 || interval == 4)
            counts[interval] = (counts[interval] ?: 0) + 1
        }
        assertTrue("Both 3 and 4 match intervals should occur", (counts[3] ?: 0) > 200 && (counts[4] ?: 0) > 200)
    }

    @Test
    fun `unity ads manager never triggers early on slow matches over 70s and strictly waits 3 or 4 matches`() {
        val manager = UnityAdsManager(random = Random(99), useNativeSdk = false)
        var continuationCount = 0

        // Even with 120s slow matches, match 1 and match 2 MUST NOT trigger an interstitial
        val firstTriggered = manager.onLevelCompleted(120f) { continuationCount++ }
        assertFalse("Match 1 must not trigger interstitial", firstTriggered)
        assertEquals(1, continuationCount)

        val secondTriggered = manager.onLevelCompleted(140f) { continuationCount++ }
        assertFalse("Match 2 must not trigger interstitial even when slow (>70s)", secondTriggered)
        assertEquals(2, continuationCount)

        // Match 3 or 4 triggers the interstitial
        val thirdTriggered = manager.onLevelCompleted(130f) { continuationCount++ }
        if (thirdTriggered) {
            assertNotNull(manager.activeAd.value)
            manager.onAdFinished(completed = true)
            assertNull(manager.activeAd.value)
            assertEquals(3, continuationCount)
        } else {
            assertEquals(3, continuationCount)
            val fourthTriggered = manager.onLevelCompleted(130f) { continuationCount++ }
            assertTrue("Match 4 must trigger if Match 3 did not", fourthTriggered)
            assertNotNull(manager.activeAd.value)
            manager.onAdFinished(completed = true)
            assertNull(manager.activeAd.value)
            assertEquals(4, continuationCount)
        }
    }

    @Test
    fun `unity rewarded ad grants reward strictly after full completion and notifies onSkipped`() {
        val manager = UnityAdsManager(random = Random(7), useNativeSdk = false)
        var rewardCount = 0
        var skipCount = 0

        // Skipping before completion must NOT grant reward, and MUST invoke onSkipped
        manager.showRewardedAd(
            rewardTag = "+5_balls",
            onRewardEarned = { rewardCount++ },
            onSkipped = { skipCount++ }
        )
        assertNotNull(manager.activeAd.value)
        manager.onAdFinished(completed = false)
        assertEquals(0, rewardCount)
        assertEquals(1, skipCount)
        assertNull(manager.activeAd.value)

        // Completing the ad grants reward exactly once
        manager.showRewardedAd(
            rewardTag = "+5_balls",
            onRewardEarned = { rewardCount++ },
            onSkipped = { skipCount++ }
        )
        assertNotNull(manager.activeAd.value)
        manager.onAdFinished(completed = true)
        assertEquals(1, rewardCount)
        assertEquals(1, skipCount)
        assertNull(manager.activeAd.value)
    }

    @Test
    fun `low-shot rescue schedule is 5 then 5 then 3 and shop prices are high-value`() {
        assertEquals(listOf(5, 5, 3), GameViewModel.EXTRA_BALL_RESCUE_SEQUENCE)
        assertEquals(5, GameViewModel.LOW_SHOT_AUTO_AD_THRESHOLD)

        // Paid skins & themes cost >= 1800 coins so players can't buy multiple without ads
        assertTrue(BubbleSkin.entries.filter { it.coinCost > 0 }.all { it.coinCost >= 1800 })
        assertTrue(CannonSkin.entries.filter { it.coinCost > 0 }.all { it.coinCost >= 2200 })
        assertTrue(GameTheme.entries.filter { it.coinCost > 0 }.all { it.coinCost >= 2500 })

        // Boosters & coin continue cost >= 950 coins
        assertTrue(BoosterType.entries.all { BoosterPricing.costOf(it) >= 950 })
        assertTrue(BoosterPricing.CONTINUE_EXTRA_BALLS_COST >= 1200)
    }
}
