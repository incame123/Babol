package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `app name matches Bubble Pop Kingdom`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Bubble Pop Kingdom", appName)
    }

    @Test
    fun `splash to home to levels to gameplay flow and HUD, launcher, boosters, and settings all work`() {
        composeRule.mainClock.advanceTimeBy(1400L)
        composeRule.waitForIdle()

        // Home Screen -> Shop -> Back -> Awards -> Back
        composeRule.onNodeWithTag("home_shop_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shop_back_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("home_awards_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("awards_back_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Tap PLAY to open Levels Screen
        composeRule.onNodeWithTag("home_play_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Tap Level 1 tile to enter Gameplay
        composeRule.onNodeWithTag("level_tile_1").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Top HUD elements
        composeRule.onNodeWithTag("pause_button").assertIsDisplayed()
        composeRule.onNodeWithTag("hud_level_value").assertIsDisplayed()
        composeRule.onNodeWithTag("hud_score_value").assertIsDisplayed()
        composeRule.onNodeWithTag("hud_shots_value").assertIsDisplayed()
        composeRule.onNodeWithTag("sound_toggle_button").assertIsDisplayed()

        // Three-bubble launcher & pedestal countdown
        composeRule.onNodeWithTag("left_reserve_bubble").assertIsDisplayed()
        composeRule.onNodeWithTag("center_launcher_bubble").assertIsDisplayed()
        composeRule.onNodeWithTag("right_reserve_bubble").assertIsDisplayed()
        composeRule.onNodeWithTag("launcher_shots_countdown").assertIsDisplayed()

        // Tap left & right reserve bubbles to verify smooth swapping UI works
        composeRule.onNodeWithTag("left_reserve_bubble").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("right_reserve_bubble").performClick()
        composeRule.waitForIdle()

        // Bottom 5 booster/control icons
        composeRule.onNodeWithTag("booster_swap").assertIsDisplayed()
        composeRule.onNodeWithTag("booster_aim").assertIsDisplayed()
        composeRule.onNodeWithTag("booster_rainbow").assertIsDisplayed()
        composeRule.onNodeWithTag("booster_bomb").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_button").assertIsDisplayed()

        // Activate Aim Assist booster and toggle sound
        composeRule.onNodeWithTag("booster_aim").performClick()
        composeRule.onNodeWithTag("sound_toggle_button").performClick()
        composeRule.waitForIdle()

        // Open Settings popup and toggle music switch
        composeRule.onNodeWithTag("settings_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("setting_music_switch").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("setting_sound_switch").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("popup_close_button").performClick()
        composeRule.waitForIdle()

        // Open Pause popup -> navigate to Levels -> Back -> Home
        composeRule.onNodeWithTag("pause_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("levels_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("level_tile_1").assertIsDisplayed()
        composeRule.onNodeWithTag("levels_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_play_button").assertIsDisplayed()
    }
}
