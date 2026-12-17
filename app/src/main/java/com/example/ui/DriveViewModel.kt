package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AiComposerState
import com.example.audio.AiMusicComposer
import com.example.audio.DriveAudioEngine
import com.example.audio.FirebaseAiMusicComposer
import com.example.audio.RadioStation
import com.example.game.CameraMode
import com.example.game.DriveInput
import com.example.game.GamePlayMode
import com.example.game.GameProgressStore
import com.example.game.GearStatus
import com.example.game.MiniMapDrop
import com.example.game.MiniMapLandmark
import com.example.game.MissionMode
import com.example.game.MissionSnapshot
import com.example.game.QualityPreset
import com.example.game.SavedPhotoEntry
import com.example.game.SunflowerRenderer
import com.example.game.TelemetrySnapshot
import com.example.game.TerrainMath
import com.example.game.VanGoghLandscape
import com.example.game.VintageCarModel
import com.example.game.WeatherAtmosphere
import com.example.game.defaultWeatherAtmosphere
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class HomeHubSection {
  HUB,
  STORY,
  REGIONS,
  GARAGE,
  GALLERY,
  SETTINGS,
  HELP,
}

data class DriveUiState(
  val speedKmh: Int = 0,
  val distanceKm: Float = 0f,
  val speedGearNumber: Int = 1,
  val isFlying: Boolean = false,
  val isOnFoot: Boolean = false,
  val parkedCarX: Float = TerrainMath.roadOffsetX(0f),
  val parkedCarZ: Float = 0f,
  val blackCatDx: Float = 0f,
  val blackCatDz: Float = 0f,
  val showBlackCat: Boolean = false,
  val totalBrushScore: Int = 0,
  val autoDrive: Boolean = false,
  val gear: GearStatus = GearStatus.PARK,
  val carX: Float = TerrainMath.roadOffsetX(0f),
  val carZ: Float = 0f,
  val carAngle: Float = TerrainMath.initialRoadAngle(),
  val nearbyLandmarks: List<MiniMapLandmark> = emptyList(),
  val nearbyDrops: List<MiniMapDrop> = emptyList(),
  val mission: MissionSnapshot = MissionSnapshot(),
  val weatherAtmosphere: WeatherAtmosphere = VanGoghLandscape.SUNFLOWERS.defaultWeatherAtmosphere(),
  val isWeatherMenuOpen: Boolean = false,
  val isSoundEnabled: Boolean = true,
  val isPaused: Boolean = false,
  val isCruise: Boolean = false,
  val inMenu: Boolean = true,
  val hubSection: HomeHubSection = HomeHubSection.HUB,
  val menuShowcaseCar: Boolean = false,
  val hasStartedOnce: Boolean = false,
  val landscape: VanGoghLandscape = VanGoghLandscape.SUNFLOWERS,
  val selectedMissionIndex: Int = 0,
  val playMode: GamePlayMode = GamePlayMode.ADVENTURE,
  val cameraMode: CameraMode = CameraMode.CHASE,
  val carModel: VintageCarModel = VintageCarModel.MAVI_KIRLANGIC,
  val carColorIdx: Int = 0,
  val isRadioPlaying: Boolean = true,
  val radioStation: RadioStation = RadioStation.CHAPTER_THEME,
  val aiComposerState: AiComposerState = AiComposerState.Idle,
  val isDoubleTapReverse: Boolean = false,
  val hasCustomLook: Boolean = false,
  val showInfoCard: Boolean = false,
  val photoFlashId: Int = 0,
  val masterVolume: Float = 1.0f,
  val musicVolume: Float = 0.72f,
  val natureVolume: Float = 0.78f,
  val qualityPreset: QualityPreset = QualityPreset.FLUENT,
  val showSpeedometer: Boolean = true,
  val completedMissionIds: Set<String> = emptySet(),
  val unlockedPaintings: Set<String> = emptySet(),
  val savedPhotos: List<SavedPhotoEntry> = emptyList(),
  val input: DriveInput = DriveInput(),
)

class DriveViewModel(application: Application) : AndroidViewModel(application) {
  private val appContext = application.applicationContext
  private val progressStore = GameProgressStore(appContext)
  private val initialCarModel =
    VintageCarModel.entries.getOrElse(progressStore.selectedCarIndex) { VintageCarModel.MAVI_KIRLANGIC }
  private val initialCarColor =
    progressStore.selectedColorIndex.coerceIn(0, initialCarModel.colors.lastIndex)

  private val _uiState =
    MutableStateFlow(
      DriveUiState(
        carModel = initialCarModel,
        carColorIdx = initialCarColor,
        masterVolume = progressStore.masterVolume,
        musicVolume = progressStore.musicVolume,
        natureVolume = progressStore.natureVolume,
        qualityPreset = progressStore.quality,
        showSpeedometer = progressStore.showSpeedometer,
        completedMissionIds = progressStore.getCompletedMissionDisplayIds(),
        unlockedPaintings = progressStore.getUnlockedPaintingKeys(),
        savedPhotos = progressStore.getSavedPhotos(),
        totalBrushScore = progressStore.totalBrushScore,
      )
    )
  val uiState: StateFlow<DriveUiState> = _uiState.asStateFlow()

  private val audioEngine =
    DriveAudioEngine().apply {
      setVolumes(
        master = progressStore.masterVolume,
        music = progressStore.musicVolume,
        nature = progressStore.natureVolume,
      )
      start()
    }
  internal var aiComposer: AiMusicComposer = FirebaseAiMusicComposer()
  private var aiComposeJob: Job? = null
  private var isLifecyclePaused = false
  private var lastRecordedWonKey: String? = null
  private var lastGasDownMs = 0L
  private var doubleTapReverseActive = false

  val renderer: SunflowerRenderer =
    SunflowerRenderer(
      resources = application.resources,
      onTelemetry = { snap: TelemetrySnapshot ->
        if (snap.mission.mode == MissionMode.WON) {
          val wonKey = "${snap.mission.chapter.key}_${snap.mission.missionIndex}"
          if (lastRecordedWonKey != wonKey) {
            lastRecordedWonKey = wonKey
            recordMissionWon(
              chapter = snap.mission.chapter,
              missionIdx = snap.mission.missionIndex,
              earnedStars = snap.mission.earnedStars,
              brushScore = snap.mission.brushScore,
            )
          }
        } else if (snap.mission.mode == MissionMode.PLAY) {
          lastRecordedWonKey = null
        }

        _uiState.update { cur ->
          val clearedInput =
            if (snap.mission.mode != MissionMode.PLAY && cur.input != DriveInput()) {
              doubleTapReverseActive = false
              DriveInput().also { rendererInputReset() }
            } else {
              cur.input
            }
          cur.copy(
            speedKmh = snap.speedKmh,
            distanceKm = snap.distanceKm,
            speedGearNumber = snap.speedGearNumber,
            isFlying = snap.isFlying,
            isOnFoot = snap.isOnFoot,
            parkedCarX = snap.parkedCarX,
            parkedCarZ = snap.parkedCarZ,
            blackCatDx = snap.blackCatDx,
            blackCatDz = snap.blackCatDz,
            showBlackCat = snap.showBlackCat,
            autoDrive = snap.autoDrive,
            gear = snap.gear,
            carX = snap.carX,
            carZ = snap.carZ,
            carAngle = snap.carAngle,
            nearbyLandmarks = snap.nearbyLandmarks,
            nearbyDrops = snap.nearbyDrops,
            mission = snap.mission,
            isCruise = snap.isCruise,
            cameraMode = snap.cameraMode,
            playMode = snap.playMode,
            isDoubleTapReverse = !snap.isOnFoot && doubleTapReverseActive && snap.mission.mode == MissionMode.PLAY,
            input = clearedInput,
          )
        }
      },
      onAudioUpdate = { speed, rain, paused, inMenu ->
        val cur = _uiState.value
        audioEngine.update(
          speed = speed,
          rain = rain,
          soundEnabled = cur.isSoundEnabled && !isLifecyclePaused,
          paused = paused || isLifecyclePaused,
          inMenu = inMenu,
          radioEnabled = cur.isRadioPlaying,
          radioStation = cur.radioStation.ordinal,
          chapterId = cur.landscape.id,
          ambTag = cur.landscape.ambTag,
        )
      },
      onPickupSfx = {
        if (_uiState.value.isSoundEnabled && !isLifecyclePaused) {
          audioEngine.triggerPickupChime()
        }
      },
      onCrowHitSfx = {
        if (_uiState.value.isSoundEnabled && !isLifecyclePaused) {
          audioEngine.triggerCrowHitThud()
        }
      },
      onWinSfx = {
        if (_uiState.value.isSoundEnabled && !isLifecyclePaused) {
          audioEngine.triggerFanfare()
        }
      },
      onSurpriseSfx = {
        if (_uiState.value.isSoundEnabled && !isLifecyclePaused) {
          audioEngine.triggerSurpriseSfx()
        }
      },
      onPaintRestoreSfx = {
        if (_uiState.value.isSoundEnabled && !isLifecyclePaused) {
          audioEngine.triggerPaintRestoreSfx()
        }
      },
      onCatMeowSfx = {
        if (_uiState.value.isSoundEnabled && !isLifecyclePaused) {
          audioEngine.triggerCatMeowSfx()
        }
      },
    ).apply {
      carModel = initialCarModel
      carColorIdx = initialCarColor
      qualityPreset = progressStore.quality
    }

  private fun recordMissionWon(
    chapter: VanGoghLandscape,
    missionIdx: Int,
    earnedStars: Int,
    brushScore: Int,
  ) {
    viewModelScope.launch(Dispatchers.IO) {
      progressStore.markMissionDone(
        regionKey = chapter.key,
        missionIndex = missionIdx,
        storyChapter = chapter.storyChapter,
        earnedStars = earnedStars,
        brushPoints = brushScore,
      )
      val entries = VanGoghLandscape.entries
      val nextChapter = entries[(chapter.ordinal + 1) % entries.size]
      progressStore.unlockPainting(nextChapter.key)
      _uiState.update {
        it.copy(
          completedMissionIds = progressStore.getCompletedMissionDisplayIds(),
          unlockedPaintings = progressStore.getUnlockedPaintingKeys(),
          totalBrushScore = progressStore.totalBrushScore,
        )
      }
    }
  }

  private fun rendererInputReset() {
    renderer.input = DriveInput()
  }

  fun setGas(pressed: Boolean) {
    if (_uiState.value.isOnFoot) {
      doubleTapReverseActive = false
      lastGasDownMs = 0L
      updateInput(isDoubleReverse = false) { it.copy(gas = pressed, reverse = false) }
      return
    }
    if (pressed) {
      val now = System.currentTimeMillis()
      val isDoubleTap = now - lastGasDownMs in 40L..500L
      if (isDoubleTap) {
        doubleTapReverseActive = true
        lastGasDownMs = 0L
        updateInput(isDoubleReverse = true) { it.copy(gas = false, reverse = true) }
      } else {
        doubleTapReverseActive = false
        lastGasDownMs = now
        updateInput(isDoubleReverse = false) { it.copy(gas = true, reverse = false) }
      }
    } else {
      val wasDoubleReverse = doubleTapReverseActive
      doubleTapReverseActive = false
      updateInput(isDoubleReverse = false) { cur ->
        cur.copy(gas = false, reverse = if (wasDoubleReverse) false else cur.reverse)
      }
    }
  }

  fun setReverse(pressed: Boolean) {
    doubleTapReverseActive = false
    updateInput(isDoubleReverse = false) { it.copy(reverse = pressed) }
  }

  fun setLeft(pressed: Boolean) = updateInput { it.copy(left = pressed) }

  fun setRight(pressed: Boolean) = updateInput { it.copy(right = pressed) }

  fun setHandbrake(pressed: Boolean) = updateInput { it.copy(handbrake = pressed) }

  private inline fun updateInput(
    isDoubleReverse: Boolean = doubleTapReverseActive,
    transform: (DriveInput) -> DriveInput,
  ) {
    _uiState.update { state ->
      if (state.inMenu || state.isPaused || state.mission.mode != MissionMode.PLAY) {
        return@update state
      }
      val nextInput = transform(state.input)
      renderer.input = nextInput
      state.copy(input = nextInput, isDoubleTapReverse = isDoubleReverse)
    }
  }

  fun setHubSection(section: HomeHubSection) {
    val showcase = section == HomeHubSection.GARAGE
    renderer.menuShowcaseCar = showcase
    _uiState.update { it.copy(hubSection = section, menuShowcaseCar = showcase, showInfoCard = false) }
  }

  fun startOrResumeFromMenu() {
    renderer.inMenu = false
    renderer.isPaused = false
    renderer.menuShowcaseCar = false
    val cleared = DriveInput()
    renderer.input = cleared
    doubleTapReverseActive = false
    _uiState.update { state ->
      state.copy(
        inMenu = false,
        hubSection = HomeHubSection.HUB,
        isPaused = false,
        isWeatherMenuOpen = false,
        showInfoCard = false,
        menuShowcaseCar = false,
        hasStartedOnce = true,
        isDoubleTapReverse = false,
        input = cleared,
      )
    }
  }

  fun startFreeRoam() {
    setPlayMode(GamePlayMode.PEACE)
    selectLandscape(_uiState.value.landscape, missionIndex = _uiState.value.selectedMissionIndex, showIntro = false)
    startOrResumeFromMenu()
  }

  fun exitToMenu() {
    renderer.inMenu = true
    renderer.isPaused = false
    renderer.menuShowcaseCar = false
    renderer.setOnFootEnabled(false)
    val cleared = DriveInput()
    renderer.input = cleared
    doubleTapReverseActive = false
    _uiState.update { state ->
      state.copy(
        inMenu = true,
        hubSection = HomeHubSection.HUB,
        isPaused = false,
        isOnFoot = false,
        isWeatherMenuOpen = false,
        showInfoCard = false,
        menuShowcaseCar = false,
        isDoubleTapReverse = false,
        input = cleared,
      )
    }
  }

  fun openMenu() = exitToMenu()

  fun setMenuShowcaseCar(showcase: Boolean) {
    renderer.menuShowcaseCar = showcase
    _uiState.update { it.copy(menuShowcaseCar = showcase) }
  }

  fun selectLandscape(
    landscape: VanGoghLandscape,
    showIntro: Boolean = true,
    missionIndex: Int = 0,
  ) {
    val defaultWeather = landscape.defaultWeatherAtmosphere()
    val mode = _uiState.value.playMode
    val clampedMission = missionIndex.coerceIn(0, landscape.missions.lastIndex)
    val missionSpec = landscape.missionAt(clampedMission)
    renderer.weatherAtmosphere = defaultWeather
    renderer.setOnFootEnabled(false)
    renderer.selectChapter(landscape, showIntro = showIntro, mode = mode, missionIndex = clampedMission)
    val cleared = DriveInput()
    renderer.input = cleared
    doubleTapReverseActive = false
    _uiState.update { state ->
      state.copy(
        landscape = landscape,
        selectedMissionIndex = clampedMission,
        weatherAtmosphere = defaultWeather,
        isWeatherMenuOpen = false,
        isCruise = false,
        isOnFoot = false,
        isFlying = false,
        isDoubleTapReverse = false,
        mission =
          state.mission.copy(
            chapter = landscape,
            missionIndex = clampedMission,
            missionSpec = missionSpec,
            collected = 0,
            goal = missionSpec.goal,
            mode = if (!showIntro) MissionMode.PLAY else MissionMode.INTRO,
          ),
        input = cleared,
      )
    }
  }

  fun selectMissionAndPlay(
    landscape: VanGoghLandscape,
    missionIndex: Int,
    mode: GamePlayMode = _uiState.value.playMode,
  ) {
    setPlayMode(mode)
    selectLandscape(landscape, showIntro = true, missionIndex = missionIndex)
    startOrResumeFromMenu()
  }

  fun setPlayMode(mode: GamePlayMode) {
    renderer.setGamePlayMode(mode)
    _uiState.update { it.copy(playMode = mode) }
  }

  fun selectCar(model: VintageCarModel, colorIdx: Int = _uiState.value.carColorIdx) {
    val clampedIdx = colorIdx.coerceIn(0, model.colors.lastIndex)
    renderer.carModel = model
    renderer.carColorIdx = clampedIdx
    _uiState.update { it.copy(carModel = model, carColorIdx = clampedIdx) }
    viewModelScope.launch(Dispatchers.IO) {
      progressStore.setCarSelection(model.ordinal, clampedIdx)
    }
  }

  fun cycleCamera() {
    val state = _uiState.value
    if (!state.inMenu && !state.isPaused) {
      val next = renderer.cycleCamera()
      _uiState.update { it.copy(cameraMode = next, hasCustomLook = false) }
    }
  }

  fun setCamera(mode: CameraMode) {
    renderer.setCamera(mode)
    _uiState.update { it.copy(cameraMode = mode, hasCustomLook = false) }
  }

  fun onLookDrag(dxPx: Float, dyPx: Float) {
    val yawDelta = dxPx * 0.0042f
    val pitchDelta = -dyPx * 0.0028f
    renderer.addTouchLook(yawDelta, pitchDelta)
    if (!_uiState.value.hasCustomLook) {
      _uiState.update { it.copy(hasCustomLook = true) }
    }
  }

  fun resetLook() {
    renderer.resetTouchLook()
    _uiState.update { it.copy(hasCustomLook = false) }
  }

  fun confirmMissionBanner() {
    val state = _uiState.value
    val cleared = DriveInput()
    renderer.input = cleared
    doubleTapReverseActive = false
    when (state.mission.mode) {
      MissionMode.INTRO -> {
        renderer.startMissionPlay()
        _uiState.update {
          it.copy(
            mission = it.mission.copy(mode = MissionMode.PLAY),
            isDoubleTapReverse = false,
            input = cleared,
          )
        }
      }
      MissionMode.WON -> {
        val nextMission = state.mission.missionIndex + 1
        if (nextMission < state.mission.chapter.missions.size) {
          selectLandscape(state.mission.chapter, showIntro = true, missionIndex = nextMission)
        } else {
          val entries = VanGoghLandscape.entries
          val next = entries[(state.mission.chapter.ordinal + 1) % entries.size]
          selectLandscape(next, showIntro = true, missionIndex = 0)
        }
      }
      MissionMode.LOST -> {
        selectLandscape(state.mission.chapter, showIntro = false, missionIndex = state.mission.missionIndex)
      }
      MissionMode.PLAY -> Unit
    }
  }

  fun toggleInfoCard(show: Boolean? = null) {
    _uiState.update { cur ->
      val next = show ?: !cur.showInfoCard
      cur.copy(showInfoCard = next, isWeatherMenuOpen = false)
    }
  }

  fun setWeather(weather: WeatherAtmosphere) {
    renderer.weatherAtmosphere = weather
    _uiState.update { it.copy(weatherAtmosphere = weather, isWeatherMenuOpen = false) }
  }

  fun toggleWeatherMenu() {
    _uiState.update { it.copy(isWeatherMenuOpen = !it.isWeatherMenuOpen) }
  }

  fun closeWeatherMenu() {
    _uiState.update { it.copy(isWeatherMenuOpen = false) }
  }

  fun cycleWeather() {
    val entries = WeatherAtmosphere.entries
    val next = entries[(_uiState.value.weatherAtmosphere.ordinal + 1) % entries.size]
    setWeather(next)
  }

  fun toggleSound() {
    _uiState.update { state ->
      val next = !state.isSoundEnabled
      state.copy(isSoundEnabled = next)
    }
  }

  fun toggleRadio() {
    _uiState.update { state ->
      val nextPlaying = !state.isRadioPlaying
      val nextSound = if (nextPlaying) true else state.isSoundEnabled
      audioEngine.setRadio(
        enabled = nextPlaying,
        stationOrdinal = state.radioStation.ordinal,
        triggerTuneClick = nextPlaying,
      )
      state.copy(isRadioPlaying = nextPlaying, isSoundEnabled = nextSound)
    }
  }

  fun nextRadioStation() {
    var shouldComposeAi = false
    _uiState.update { state ->
      val stations = RadioStation.entries
      val nextStation = stations[(state.radioStation.ordinal + 1) % stations.size]
      shouldComposeAi = nextStation == RadioStation.AI_COMPOSER && state.aiComposerState !is AiComposerState.Ready
      audioEngine.setRadio(
        enabled = true,
        stationOrdinal = nextStation.ordinal,
        triggerTuneClick = true,
      )
      state.copy(
        isRadioPlaying = true,
        isSoundEnabled = true,
        radioStation = nextStation,
      )
    }
    if (shouldComposeAi) {
      composeAiMusicForScene()
    }
  }

  fun cycleHudMusicTrack() = nextRadioStation()

  fun composeAiMusicForScene() {
    val cur = _uiState.value
    aiComposeJob?.cancel()
    _uiState.update { it.copy(aiComposerState = AiComposerState.Composing) }
    aiComposeJob =
      viewModelScope.launch {
        try {
          val score = aiComposer.composeForScene(cur.landscape, cur.weatherAtmosphere, cur.isFlying)
          audioEngine.setAiScore(score)
          audioEngine.setRadio(
            enabled = true,
            stationOrdinal = RadioStation.AI_COMPOSER.ordinal,
            triggerTuneClick = true,
          )
          _uiState.update {
            it.copy(
              aiComposerState = AiComposerState.Ready(score),
              radioStation = RadioStation.AI_COMPOSER,
              isRadioPlaying = true,
              isSoundEnabled = true,
            )
          }
        } catch (e: TimeoutCancellationException) {
          _uiState.update {
            it.copy(aiComposerState = AiComposerState.Error("AI müzik zaman aşımına uğradı. Tekrar dene."))
          }
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          _uiState.update {
            it.copy(
              aiComposerState =
                AiComposerState.Error(
                  e.localizedMessage?.takeIf { msg -> msg.isNotBlank() } ?: "AI müzik oluşturulamadı."
                )
            )
          }
        }
      }
  }

  fun dismissAiComposerNotice() {
    _uiState.update { cur ->
      if (cur.aiComposerState is AiComposerState.Error) {
        cur.copy(aiComposerState = AiComposerState.Idle)
      } else {
        cur
      }
    }
  }

  fun togglePause() {
    if (_uiState.value.inMenu) return
    _uiState.update { state ->
      val next = !state.isPaused
      renderer.isPaused = next
      if (next) {
        val cleared = DriveInput()
        renderer.input = cleared
        doubleTapReverseActive = false
        state.copy(isPaused = true, isWeatherMenuOpen = false, showInfoCard = false, isDoubleTapReverse = false, input = cleared)
      } else {
        state.copy(isPaused = false)
      }
    }
  }

  fun setPaused(paused: Boolean) {
    if (_uiState.value.inMenu) return
    _uiState.update { state ->
      renderer.isPaused = paused
      val cleared = if (paused) DriveInput() else state.input
      if (paused) {
        renderer.input = cleared
        doubleTapReverseActive = false
      }
      state.copy(
        isPaused = paused,
        isWeatherMenuOpen = if (paused) false else state.isWeatherMenuOpen,
        showInfoCard = if (paused) false else state.showInfoCard,
        isDoubleTapReverse = if (paused) false else state.isDoubleTapReverse,
        input = cleared,
      )
    }
  }

  fun toggleCruise() {
    val state = _uiState.value
    if (!state.inMenu && !state.isPaused && state.mission.mode == MissionMode.PLAY) {
      renderer.toggleCruise()
    }
  }

  fun toggleOnFoot() {
    val state = _uiState.value
    if (state.inMenu || state.isPaused || state.mission.mode != MissionMode.PLAY || state.mission.isCutsceneActive) return
    val nextOnFoot = renderer.toggleOnFoot()
    val cleared = DriveInput()
    renderer.input = cleared
    doubleTapReverseActive = false
    lastGasDownMs = 0L
    _uiState.update { cur ->
      cur.copy(
        isOnFoot = nextOnFoot,
        isFlying = false,
        isCruise = false,
        autoDrive = false,
        parkedCarX = if (nextOnFoot) cur.carX else cur.parkedCarX,
        parkedCarZ = if (nextOnFoot) cur.carZ else cur.parkedCarZ,
        isDoubleTapReverse = false,
        input = cleared,
      )
    }
  }

  fun triggerPaintTouch() {
    val state = _uiState.value
    if (!state.inMenu && !state.isPaused && state.isOnFoot && state.mission.mode == MissionMode.PLAY && !state.mission.isCutsceneActive) {
      renderer.triggerPaintTouch()
    }
  }

  fun toggleFly() {
    val state = _uiState.value
    if (!state.inMenu && !state.isPaused && !state.isOnFoot) {
      renderer.toggleFly()
    }
  }

  fun toggleAutoDrive() {
    val state = _uiState.value
    if (!state.inMenu && !state.isPaused) {
      val next = renderer.toggleAutoDrive()
      _uiState.update { it.copy(autoDrive = next) }
    }
  }

  fun triggerHorn() {
    if (_uiState.value.isSoundEnabled && !isLifecyclePaused) {
      audioEngine.triggerHorn()
    }
  }

  fun capturePhoto() {
    val state = _uiState.value
    if (state.inMenu || state.isPaused) return
    if (state.isSoundEnabled && !isLifecyclePaused) {
      audioEngine.triggerShutterSfx()
    }
    renderer.triggerMissionPhotoFromHud()
    val chapterSnapshot = state.landscape
    _uiState.update { it.copy(photoFlashId = it.photoFlashId + 1) }
    renderer.requestPhotoCapture { bmp: Bitmap ->
      viewModelScope.launch(Dispatchers.IO) {
        progressStore.saveCapturedPhoto(bmp, chapterSnapshot)
        bmp.recycle()
        _uiState.update {
          it.copy(
            savedPhotos = progressStore.getSavedPhotos(),
            unlockedPaintings = progressStore.getUnlockedPaintingKeys(),
          )
        }
      }
    }
  }

  fun deletePhoto(photoId: String) {
    viewModelScope.launch(Dispatchers.IO) {
      progressStore.deletePhoto(photoId)
      _uiState.update { it.copy(savedPhotos = progressStore.getSavedPhotos()) }
    }
  }

  fun setVolumes(master: Float, music: Float, nature: Float) {
    val m = master.coerceIn(0f, 1f)
    val mu = music.coerceIn(0f, 1f)
    val n = nature.coerceIn(0f, 1f)
    audioEngine.setVolumes(m, mu, n)
    _uiState.update { it.copy(masterVolume = m, musicVolume = mu, natureVolume = n) }
    viewModelScope.launch(Dispatchers.IO) {
      progressStore.setVolumes(m, mu, n)
    }
  }

  fun setQualityPreset(preset: QualityPreset) {
    renderer.qualityPreset = preset
    _uiState.update { it.copy(qualityPreset = preset) }
    viewModelScope.launch(Dispatchers.IO) {
      progressStore.setQualityPreset(preset)
    }
  }

  fun setShowSpeedometer(show: Boolean) {
    _uiState.update { it.copy(showSpeedometer = show) }
    viewModelScope.launch(Dispatchers.IO) {
      progressStore.setShowSpeedometerEnabled(show)
    }
  }

  fun resetProgress() {
    viewModelScope.launch(Dispatchers.IO) {
      progressStore.resetAllProgress()
      _uiState.update {
        it.copy(
          completedMissionIds = progressStore.getCompletedMissionDisplayIds(),
          unlockedPaintings = progressStore.getUnlockedPaintingKeys(),
          savedPhotos = progressStore.getSavedPhotos(),
          totalBrushScore = 0,
        )
      }
    }
  }

  fun restartDrive() {
    val current = _uiState.value.landscape
    val defaultWeather = current.defaultWeatherAtmosphere()
    renderer.weatherAtmosphere = defaultWeather
    renderer.resetDrive()
    renderer.inMenu = false
    renderer.isPaused = false
    renderer.menuShowcaseCar = false
    val cleared = DriveInput()
    renderer.input = cleared
    doubleTapReverseActive = false
    _uiState.update { state ->
      state.copy(
        speedKmh = 0,
        distanceKm = 0f,
        speedGearNumber = 1,
        gear = GearStatus.NEUTRAL,
        weatherAtmosphere = defaultWeather,
        isWeatherMenuOpen = false,
        showInfoCard = false,
        isPaused = false,
        inMenu = false,
        isOnFoot = false,
        isFlying = false,
        isDoubleTapReverse = false,
        hubSection = HomeHubSection.HUB,
        menuShowcaseCar = false,
        hasStartedOnce = true,
        isCruise = false,
        input = cleared,
      )
    }
  }

  fun onActivityPause() {
    isLifecyclePaused = true
    audioEngine.update(0f, 0f, soundEnabled = false, paused = true)
  }

  fun onActivityResume() {
    isLifecyclePaused = false
  }

  override fun onCleared() {
    super.onCleared()
    audioEngine.release()
  }
}
