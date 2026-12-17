package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.game.ProceduralTextures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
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
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Sunflower Drive", appName)
  }

  @Test
  fun `procedural textures build all bitmaps safely`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val bitmaps = ProceduralTextures.buildAllBitmaps(context.resources)
    assertFalse(bitmaps.sky.isRecycled)
    assertFalse(bitmaps.grass.isRecycled)
    assertFalse(bitmaps.dirt.isRecycled)
    assertFalse(bitmaps.atlas.isRecycled)
    assertFalse(bitmaps.impastoNormal.isRecycled)
    assertFalse(bitmaps.plate.isRecycled)
    assertTrue(bitmaps.sky.width > 0 && bitmaps.sky.height > 0)
    assertTrue(bitmaps.atlas.width > 0 && bitmaps.impastoNormal.width > 0)
    val gifBytes = context.resources.openRawResource(R.raw.van_gogh_driver).use { it.readBytes() }
    assertTrue("Driver GIF asset should be bundled", gifBytes.isNotEmpty())
    assertNotNull(bitmaps.plate)
  }

  @Test
  fun `main screen shows 3d viewport, dynamic weather menu, and streamlined driving hud`() {
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("gl_world_surface").assertIsDisplayed()
    composeRule.onNodeWithTag("van_gogh_start_menu").assertIsDisplayed()
    composeRule.onNodeWithTag("driver_gif_portrait").assertIsDisplayed()
    composeRule.onNodeWithTag("radio_ai_compose_button").assertIsDisplayed()

    // Navigate Hub -> Story -> Back
    composeRule.onNodeWithTag("hub_tile_story").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("hub_back_button").assertIsDisplayed().performClick()

    // Navigate Hub -> Garage -> Select car & swatch -> Back
    composeRule.onNodeWithTag("menu_tab_garage").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("car_card_mavi_kirlangic").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("car_color_swatch_1").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("hub_back_button").assertIsDisplayed().performClick()

    // Navigate Hub -> Gallery -> Back, Settings -> Back, Help -> Back
    composeRule.onNodeWithTag("hub_tile_gallery").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("hub_back_button").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("hub_tile_settings").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("hub_back_button").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("hub_tile_help").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("hub_back_button").assertIsDisplayed().performClick()

    // Navigate Hub -> Regions -> Mission pills, Info Card Modal & Weather Menu
    composeRule.onNodeWithTag("menu_tab_chapters").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("mission_pill_0").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("mission_pill_1").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("info_card_button").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("painting_info_modal").assertIsDisplayed()
    composeRule.onNodeWithTag("info_card_close").assertIsDisplayed().performClick()

    composeRule.onNodeWithTag("weather_menu_button").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("weather_dropdown_menu").assertIsDisplayed()
    composeRule.onNodeWithTag("weather_opt_sun").assertIsDisplayed()
    composeRule.onNodeWithTag("weather_opt_rain").assertIsDisplayed()
    composeRule.onNodeWithTag("weather_opt_mist").assertIsDisplayed()
    composeRule.onNodeWithTag("weather_opt_rain").performClick()

    composeRule.onNodeWithTag("menu_start_button").assertIsDisplayed().performClick()

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("mission_confirm_button").assertIsDisplayed().performClick()

    composeRule.waitForIdle()
    // Streamlined 7-year-old-friendly driving controls
    composeRule.onNodeWithTag("gas_button").assertIsDisplayed()
    composeRule.onNodeWithTag("fly_toggle_button").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("steer_left_button").assertIsDisplayed()
    composeRule.onNodeWithTag("steer_right_button").assertIsDisplayed()
    composeRule.onNodeWithTag("speedometer_dial").assertIsDisplayed()
    composeRule.onNodeWithTag("mini_map_radar").assertIsDisplayed()
    composeRule.onNodeWithTag("mission_progress_card").assertIsDisplayed()

    // Exactly 4 top-right HUD buttons
    composeRule.onNodeWithTag("camera_cycle_button").performScrollTo().assertIsDisplayed().performClick().performClick()
    composeRule.onNodeWithTag("sound_toggle_button").performScrollTo().assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("music_next_button").performScrollTo().assertIsDisplayed().performClick()

    // Toggle Van Gogh exiting the car on foot: Gas turns into Koş, Fırçayı Dokun appears, car-only controls hide
    composeRule.onNodeWithTag("on_foot_toggle_button").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("Koş").assertIsDisplayed()
    composeRule.onNodeWithText("Arabaya Bin").assertIsDisplayed()
    composeRule.onNodeWithTag("paint_touch_button").assertIsDisplayed()
    composeRule.onNodeWithTag("fly_toggle_button").assertDoesNotExist()
    composeRule.onNodeWithTag("speedometer_dial").assertDoesNotExist()

    // Board back into the car: Forward/Fly/Speedometer restore, paint_touch_button hides
    composeRule.onNodeWithTag("on_foot_toggle_button").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("İleri").assertIsDisplayed()
    composeRule.onNodeWithTag("paint_touch_button").assertDoesNotExist()
    composeRule.onNodeWithTag("fly_toggle_button").assertIsDisplayed()
    composeRule.onNodeWithTag("speedometer_dial").assertIsDisplayed()

    // Cluttered buttons removed from active driving HUD
    composeRule.onNodeWithTag("reverse_button").assertDoesNotExist()
    composeRule.onNodeWithTag("handbrake_button").assertDoesNotExist()
    composeRule.onNodeWithTag("horn_button").assertDoesNotExist()
    composeRule.onNodeWithTag("cruise_toggle_button").assertDoesNotExist()
    composeRule.onNodeWithTag("autodrive_toggle_button").assertDoesNotExist()
    composeRule.onNodeWithTag("photo_capture_button").assertDoesNotExist()
    composeRule.onNodeWithTag("pause_button").assertDoesNotExist()

    composeRule.onNodeWithTag("exit_button").performScrollTo().assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("van_gogh_start_menu").assertIsDisplayed()
  }
}
