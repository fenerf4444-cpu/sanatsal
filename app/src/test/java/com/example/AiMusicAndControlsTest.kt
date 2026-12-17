package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AiComposerState
import com.example.audio.AiMusicComposer
import com.example.audio.AiMusicScore
import com.example.audio.FirebaseAiMusicComposer
import com.example.audio.RadioStation
import com.example.game.VanGoghLandscape
import com.example.game.WeatherAtmosphere
import com.example.game.WorldMeshes
import com.example.ui.DriveViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AiMusicAndControlsTest {

  @Test
  fun parseScoreJsonNormalizesNotesAndClampsRanges() {
    val raw =
      """
      {
        "title": "Güneşli Kır Valsi",
        "moodTr": "Ilık rüzgâr ve neşeli serçe cıvıltısı",
        "tempoStepSec": 0.99,
        "timbre": 9,
        "melodyMidi": [72, 76, 79, -1, 120, 74, 72, 69, 67, -1, 71, 72, 74, 76, 79, 81],
        "harmonyMidi": [67, 71, 74],
        "bassMidi": [20, 48, 55, 60],
        "reverbMix": 0.95,
        "natureMix": 2.5,
        "birdDensity": 0.01,
        "breezeLevel": 3.0
      }
      """.trimIndent()

    val score = FirebaseAiMusicComposer.parseScoreJson(raw)
    assertEquals("Güneşli Kır Valsi", score.title)
    assertEquals(0.42f, score.tempoStepSec, 0.001f)
    assertEquals(4, score.timbre)
    assertEquals(16, score.melodyMidi.size)
    assertEquals(16, score.harmonyMidi.size)
    assertEquals(16, score.bassMidi.size)
    assertEquals(91, score.melodyMidi[4])
    assertEquals(-1, score.melodyMidi[3])
    assertEquals(36, score.bassMidi[0])
    assertEquals(0.65f, score.reverbMix, 0.001f)
    assertEquals(1.45f, score.natureMix, 0.001f)
    assertEquals(0.15f, score.birdDensity, 0.001f)
    assertEquals(1.60f, score.breezeLevel, 0.001f)
  }

  @Test
  fun cockpitMeshesBuildCleanlyWithValidTriangles() {
    val dash = WorldMeshes.createCockpitDashboard()
    val hood = WorldMeshes.createCockpitHood()
    val wheel = WorldMeshes.createCockpitSteeringWheel()

    assertTrue("Cockpit dashboard indices should be non-empty", dash.indexCount > 0)
    assertTrue("Cockpit hood indices should be non-empty", hood.indexCount > 0)
    assertTrue("Cockpit steering wheel indices should be non-empty", wheel.indexCount > 0)
    assertFalse(dash.vertices.any { it.isNaN() })
    assertFalse(hood.vertices.any { it.isNaN() })
    assertFalse(wheel.vertices.any { it.isNaN() })
  }

  @Test
  fun doubleTapGasEngagesAndReleasesReverseMode() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = DriveViewModel(app)
    vm.startOrResumeFromMenu()
    vm.confirmMissionBanner()

    vm.setGas(true)
    assertFalse(vm.uiState.value.isDoubleTapReverse)
    assertTrue(vm.uiState.value.input.gas)
    vm.setGas(false)

    Thread.sleep(75L)
    vm.setGas(true)
    assertTrue("Second quick tap should engage double-tap reverse", vm.uiState.value.isDoubleTapReverse)
    assertTrue(vm.uiState.value.input.reverse)
    assertFalse(vm.uiState.value.input.gas)

    vm.setGas(false)
    assertFalse("Release should disengage double-tap reverse", vm.uiState.value.isDoubleTapReverse)
    assertFalse(vm.uiState.value.input.reverse)
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun composeAiMusicTransitionsToReadyAndSurfacesErrors() = runTest {
    val testDispatcher = StandardTestDispatcher(testScheduler)
    Dispatchers.setMain(testDispatcher)
    try {
      val app = ApplicationProvider.getApplicationContext<Application>()
      val vm = DriveViewModel(app)
      val sampleScore =
        AiMusicScore(
          title = "Provence Esintisi",
          moodTr = "Sıcak gün ışığı ve kuşlar",
          tempoStepSec = 0.28f,
          timbre = 1,
          melodyMidi = IntArray(24) { 76 },
          harmonyMidi = IntArray(24) { 72 },
          bassMidi = IntArray(24) { 48 },
          reverbMix = 0.32f,
          natureMix = 1.0f,
          birdDensity = 1.2f,
          breezeLevel = 0.9f,
        )
      vm.aiComposer =
        object : AiMusicComposer {
          override suspend fun composeForScene(
            landscape: VanGoghLandscape,
            weather: WeatherAtmosphere,
            isFlying: Boolean,
          ): AiMusicScore = sampleScore
        }

      vm.composeAiMusicForScene()
      assertTrue(vm.uiState.value.aiComposerState is AiComposerState.Composing)
      advanceUntilIdle()
      assertEquals(AiComposerState.Ready(sampleScore), vm.uiState.value.aiComposerState)
      assertEquals(RadioStation.AI_COMPOSER, vm.uiState.value.radioStation)

      vm.aiComposer =
        object : AiMusicComposer {
          override suspend fun composeForScene(
            landscape: VanGoghLandscape,
            weather: WeatherAtmosphere,
            isFlying: Boolean,
          ): AiMusicScore = throw IllegalStateException("Ağ bağlantısı hatası")
        }
      vm.composeAiMusicForScene()
      advanceUntilIdle()
      val errState = vm.uiState.value.aiComposerState
      assertTrue("Expected AiComposerState.Error, got $errState", errState is AiComposerState.Error)
      assertEquals("Ağ bağlantısı hatası", (errState as AiComposerState.Error).message)
    } finally {
      Dispatchers.resetMain()
    }
  }
}
