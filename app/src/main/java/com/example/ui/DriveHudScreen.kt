package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FlightLand
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.audio.AiComposerState
import com.example.audio.RadioStation
import com.example.game.GlTextureView
import com.example.game.MissionMode
import com.example.ui.theme.AtelierCardBg
import com.example.ui.theme.AtelierCardElevated
import com.example.ui.theme.AtelierGoldBorder
import com.example.ui.theme.AtelierSkySoft
import com.example.ui.theme.AtelierSoftOutline
import com.example.ui.theme.AtelierSubtleBorder
import com.example.ui.theme.CasualMint
import com.example.ui.theme.CasualMintShadow
import com.example.ui.theme.CasualOrange
import com.example.ui.theme.CasualOrangeShadow
import com.example.ui.theme.CasualOutline
import com.example.ui.theme.CasualSkyBlue
import com.example.ui.theme.CasualSkyDark
import com.example.ui.theme.CasualYellow
import com.example.ui.theme.CasualYellowShadow
import com.example.ui.theme.CreamPaper
import com.example.ui.theme.NunitoFontFamily
import com.example.ui.theme.SoftCreamText
import com.example.ui.theme.SunlitGold

@Composable
fun DriveHudScreen(
  viewModel: DriveViewModel,
  onGlViewCreated: (GlTextureView) -> Unit = {},
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()

  BackHandler(enabled = state.showInfoCard) { viewModel.toggleInfoCard(false) }
  BackHandler(enabled = state.isWeatherMenuOpen && !state.showInfoCard) { viewModel.closeWeatherMenu() }
  BackHandler(enabled = state.isPaused && !state.inMenu && !state.isWeatherMenuOpen && !state.showInfoCard) {
    viewModel.setPaused(false)
  }
  BackHandler(enabled = !state.isPaused && !state.inMenu && !state.isWeatherMenuOpen && !state.showInfoCard) {
    viewModel.setPaused(true)
  }

  val flashAlpha = remember { Animatable(0f) }
  LaunchedEffect(state.photoFlashId) {
    if (state.photoFlashId > 0) {
      flashAlpha.snapTo(0.85f)
      flashAlpha.animateTo(0f, animationSpec = tween(durationMillis = 360))
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    // 3D OpenGL ES 3.0 Living Van Gogh World Viewport via TextureView
    AndroidView(
      factory = { context ->
        GlTextureView(context).apply {
          setRenderer(viewModel.renderer)
          onGlViewCreated(this)
        }
      },
      onRelease = { view ->
        view.onPause()
      },
      modifier = Modifier.fillMaxSize().testTag("gl_world_surface"),
    )

    // 360-degree free-look touch drag surface (captures open-viewport drags below HUD buttons)
    Box(
      modifier =
        Modifier.fillMaxSize()
          .testTag("look_360_gesture_layer")
          .pointerInput(Unit) {
            detectDragGestures { change, dragAmount ->
              change.consume()
              viewModel.onLookDrag(dragAmount.x, dragAmount.y)
            }
          }
    )

    BoxWithConstraints(
      modifier =
        Modifier.fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
      val isWide = maxWidth >= 700.dp

      if (state.inMenu) {
        // Start Menu Top Header: Driver Cameo + World Badge on Left; Weather Menu + Info + Sound on Right
        Row(
          modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier.weight(1f).padding(end = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            DriverCameoBadge(
              portraitSize = if (isWide) 44.dp else 38.dp,
              showLabel = isWide,
            )
            Surface(
              shape = RoundedCornerShape(50),
              color = AtelierCardElevated,
              border = BorderStroke(1.1.dp, AtelierGoldBorder),
              modifier = Modifier.weight(1f, fill = false),
            ) {
              Text(
                text = "${state.landscape.id + 1}. ${state.landscape.paintingTitle} · ${state.landscape.paintingDate}",
                fontFamily = NunitoFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.sp,
                color = SunlitGold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
              )
            }
          }

          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            HudCircleButton(
              icon = Icons.Rounded.Info,
              contentDescription = stringResource(R.string.cd_info_card),
              active = state.showInfoCard,
              testTag = "top_info_card_button",
              onClick = { viewModel.toggleInfoCard(true) },
            )
            WeatherMenuTriggerButton(
              weatherAtmosphere = state.weatherAtmosphere,
              isExpanded = state.isWeatherMenuOpen,
              compact = !isWide,
              onClick = viewModel::toggleWeatherMenu,
            )
            HudCircleButton(
              icon =
                if (state.isSoundEnabled) Icons.AutoMirrored.Rounded.VolumeUp
                else Icons.AutoMirrored.Rounded.VolumeOff,
              contentDescription = stringResource(R.string.cd_sound_toggle),
              active = state.isSoundEnabled,
              testTag = "sound_toggle_button",
              onClick = viewModel::toggleSound,
            )
          }
        }
      } else if (!state.mission.isCutsceneActive) {
        // Minimal 7-Year-Old-Friendly Driving HUD:
        // Top-left: LiveMiniMap with mission targets + MissionProgressHeader
        // Top-right: ONLY 4 buttons (Camera, Sound, Music/AI, Exit)
        Column(
          modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
          verticalArrangement = Arrangement.spacedBy(6.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              LiveMiniMap(
                carX = state.carX,
                carZ = state.carZ,
                carAngle = state.carAngle,
                landmarks = state.nearbyLandmarks,
                drops = state.nearbyDrops,
                landscape = state.landscape,
                mapSize = if (isWide) 88.dp else 74.dp,
                targetHomeX = state.mission.targetHomeX,
                targetHomeZ = state.mission.targetHomeZ,
                parkedCarX = if (state.isOnFoot) state.parkedCarX else null,
                parkedCarZ = if (state.isOnFoot) state.parkedCarZ else null,
                colorZones = state.mission.colorZonesForMap,
                blackCatDx = if (state.showBlackCat) state.blackCatDx else null,
                blackCatDz = if (state.showBlackCat) state.blackCatDz else null,
              )
              if (isWide) {
                MissionProgressHeader(mission = state.mission, isWide = true)
              }
            }

            Row(
              modifier = Modifier.weight(1f).padding(start = 6.dp).horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              HudModePill(
                icon = Icons.Rounded.Videocam,
                label = stringResource(state.cameraMode.labelRes),
                contentDescription = stringResource(R.string.cd_camera_cycle),
                active = false,
                testTag = "camera_cycle_button",
                onClick = viewModel::cycleCamera,
              )
              HudCircleButton(
                icon =
                  if (state.isSoundEnabled) Icons.AutoMirrored.Rounded.VolumeUp
                  else Icons.AutoMirrored.Rounded.VolumeOff,
                contentDescription = stringResource(R.string.cd_sound_toggle),
                active = state.isSoundEnabled,
                testTag = "sound_toggle_button",
                onClick = viewModel::toggleSound,
              )
              val musicLabel =
                when {
                  state.aiComposerState is AiComposerState.Composing -> "AI…"
                  state.radioStation == RadioStation.AI_COMPOSER -> stringResource(R.string.radio_station_ai)
                  else -> stringResource(R.string.hud_music_next)
                }
              HudModePill(
                icon = Icons.Rounded.MusicNote,
                label = musicLabel,
                contentDescription = stringResource(R.string.cd_music_next),
                active = state.isRadioPlaying && state.radioStation == RadioStation.AI_COMPOSER,
                testTag = "music_next_button",
                onClick = viewModel::cycleHudMusicTrack,
              )
              HudCircleButton(
                icon = Icons.AutoMirrored.Rounded.ExitToApp,
                contentDescription = stringResource(R.string.cd_exit_drive),
                active = false,
                testTag = "exit_button",
                onClick = viewModel::exitToMenu,
              )
            }
          }

          if (!isWide) {
            MissionProgressHeader(mission = state.mission, isWide = false)
          }

          FloatingToastNotices(mission = state.mission)

          when (val aiState = state.aiComposerState) {
            is AiComposerState.Composing -> {
              Surface(
                shape = RoundedCornerShape(50),
                color = AtelierCardElevated,
                border = BorderStroke(1.2.dp, AtelierGoldBorder),
                modifier = Modifier.testTag("ai_composer_hud_status"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  CircularProgressIndicator(
                    color = SunlitGold,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(14.dp),
                  )
                  Text(
                    text = stringResource(R.string.ai_composing_hint),
                    fontFamily = NunitoFontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.5.sp,
                    color = CreamPaper,
                  )
                }
              }
            }
            is AiComposerState.Error -> {
              Surface(
                onClick = viewModel::dismissAiComposerNotice,
                shape = RoundedCornerShape(50),
                color = CasualOrange,
                border = BorderStroke(1.2.dp, AtelierSoftOutline),
                modifier = Modifier.minimumInteractiveComponentSize().testTag("ai_composer_hud_status"),
              ) {
                Text(
                  text = aiState.message,
                  fontFamily = NunitoFontFamily,
                  fontWeight = FontWeight.Black,
                  fontSize = 11.sp,
                  color = CasualOutline,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
              }
            }
            else -> Unit
          }
        }

        // Intro / Victory / Time-Up Painted Card
        AnimatedVisibility(
          visible = state.mission.mode != MissionMode.PLAY && !state.isPaused && !state.showInfoCard,
          enter = fadeIn(),
          exit = fadeOut(),
          modifier = Modifier.align(Alignment.Center),
        ) {
          MissionBannerOverlay(
            mission = state.mission,
            onConfirm = viewModel::confirmMissionBanner,
            onOpenInfoCard = { viewModel.toggleInfoCard(true) },
          )
        }

        // Bottom Controls: Steer Left / Right (+ optional Speedometer) on Left; Fly + Hero Gas (Double-Tap = Reverse) on Right
        Row(
          modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Bottom,
        ) {
          Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.Start,
          ) {
            if (state.showSpeedometer && !state.isOnFoot) {
              SpeedometerDial(
                speedKmh = state.speedKmh,
                distanceKm = state.distanceKm,
                dialSize = if (isWide) 84.dp else 66.dp,
                speedGearNumber = state.speedGearNumber,
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              HoldablePadButton(
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDesc = stringResource(R.string.cd_steer_left),
                testTag = "steer_left_button",
                padSize = if (isWide) 64.dp else 58.dp,
                onPressedChange = viewModel::setLeft,
              )
              HoldablePadButton(
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDesc = stringResource(R.string.cd_steer_right),
                testTag = "steer_right_button",
                padSize = if (isWide) 64.dp else 58.dp,
                onPressedChange = viewModel::setRight,
              )
            }
          }

          Column(
            modifier = Modifier.padding(start = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.End,
          ) {
            if (!state.isOnFoot && state.mission.nearUnpaintedZone && state.mission.mode == MissionMode.PLAY) {
              Surface(
                shape = RoundedCornerShape(50),
                color = AtelierCardElevated,
                border = BorderStroke(1.2.dp, AtelierGoldBorder),
                modifier = Modifier.testTag("car_brush_zone_hint"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(Icons.Rounded.Brush, contentDescription = null, tint = CasualYellow, modifier = Modifier.size(16.dp))
                  Text(
                    text = stringResource(R.string.hud_brush_hint_car),
                    fontFamily = NunitoFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    color = CasualYellow,
                  )
                }
              }
            }

            if (state.isOnFoot && state.mission.mode == MissionMode.PLAY) {
              val readyToPaint = state.mission.nearUnpaintedZone
              val paintFill = if (readyToPaint) CasualYellow else AtelierCardElevated
              val paintShadow = if (readyToPaint) CasualYellowShadow else AtelierSoftOutline
              val paintBorder = if (readyToPaint) CasualOutline else AtelierSubtleBorder
              val paintTextColor = if (readyToPaint) CasualOutline else CreamPaper
              val paintIconTint = if (readyToPaint) CasualOutline else SunlitGold
              val cdPaint = stringResource(R.string.cd_paint_touch)
              CasualPillButton(
                onClick = viewModel::triggerPaintTouch,
                fillColor = paintFill,
                shadowColor = paintShadow,
                contentColor = paintTextColor,
                borderColor = paintBorder,
                height = 50.dp,
                contentPadding = PaddingValues(horizontal = 14.dp),
                modifier = Modifier.semantics { contentDescription = cdPaint }.testTag("paint_touch_button"),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  if (readyToPaint) {
                    BouncingBadgeIcon(isStar = true, containerColor = CasualMint, badgeSize = 20.dp)
                  }
                  Icon(
                    imageVector = Icons.Rounded.Brush,
                    contentDescription = null,
                    tint = paintIconTint,
                    modifier = Modifier.size(20.dp),
                  )
                  Text(
                    text = stringResource(R.string.hud_paint_touch),
                    fontFamily = NunitoFontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 12.5.sp,
                    color = paintTextColor,
                    maxLines = 1,
                  )
                }
              }
            }

            HudModePill(
              icon =
                if (state.isOnFoot) Icons.Rounded.DirectionsCar
                else Icons.AutoMirrored.Rounded.DirectionsWalk,
              label = stringResource(if (state.isOnFoot) R.string.hud_enter_car else R.string.hud_exit_car),
              contentDescription = stringResource(R.string.cd_on_foot_toggle),
              active = state.isOnFoot,
              testTag = "on_foot_toggle_button",
              onClick = viewModel::toggleOnFoot,
            )

            if (!state.isOnFoot) {
              HudModePill(
                icon = if (state.isFlying) Icons.Rounded.FlightLand else Icons.Rounded.FlightTakeoff,
                label = stringResource(if (state.isFlying) R.string.hud_land else R.string.hud_fly),
                contentDescription = stringResource(R.string.cd_fly_toggle),
                active = state.isFlying,
                testTag = "fly_toggle_button",
                onClick = viewModel::toggleFly,
              )
            }

            val isReverse = !state.isOnFoot && state.isDoubleTapReverse
            HoldableDirectionButton(
              icon =
                when {
                  state.isOnFoot -> Icons.AutoMirrored.Rounded.DirectionsRun
                  isReverse -> Icons.Rounded.Replay
                  else -> Icons.Rounded.KeyboardArrowUp
                },
              label =
                when {
                  state.isOnFoot -> stringResource(R.string.hud_run)
                  isReverse -> stringResource(R.string.hud_reverse_active)
                  else -> stringResource(R.string.hud_forward)
                },
              subLabel = if (state.isOnFoot || isReverse) null else stringResource(R.string.hud_double_tap_reverse),
              contentDesc =
                when {
                  state.isOnFoot -> stringResource(R.string.cd_run)
                  isReverse -> stringResource(R.string.cd_reverse)
                  else -> stringResource(R.string.cd_gas)
                },
              testTag = "gas_button",
              fillColor =
                when {
                  state.isOnFoot -> CasualMint
                  isReverse -> CasualOrange
                  else -> CasualYellow
                },
              shadowColor =
                when {
                  state.isOnFoot -> CasualMintShadow
                  isReverse -> CasualOrangeShadow
                  else -> CasualYellowShadow
                },
              pressedColor =
                when {
                  state.isOnFoot -> CasualYellow
                  isReverse -> CasualOrange
                  else -> CasualMint
                },
              pressedShadowColor =
                when {
                  state.isOnFoot -> CasualYellowShadow
                  isReverse -> CasualOrangeShadow
                  else -> CasualMintShadow
                },
              padSize = if (isWide) 76.dp else 70.dp,
              onPressedChange = viewModel::setGas,
            )
          }
        }
      }

      // Click-away scrim + floating Dynamic Weather Dropdown Menu
      if (state.isWeatherMenuOpen) {
        Box(
          modifier =
            Modifier.fillMaxSize()
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = viewModel::closeWeatherMenu,
              )
        )
        WeatherDropdownCard(
          selectedWeather = state.weatherAtmosphere,
          onSelectWeather = viewModel::setWeather,
          modifier = Modifier.align(Alignment.TopEnd).padding(top = 56.dp),
        )
      }
    }

    // Painterly Cinema Cutscene Overlay (Letterbox bars, poetic caption & golden progress ribbon)
    AnimatedVisibility(
      visible = !state.inMenu && state.mission.isCutsceneActive,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      CinemaBrushCutsceneOverlay(
        caption = state.mission.cutsceneCaptionTr,
        progress = state.mission.cutsceneProgress,
      )
    }

    // Museum Hub, Regions, Garage Showcase, Story, Gallery, Settings & Help Overlay
    if (state.inMenu) {
      BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 700.dp
        HomeHubOverlay(
          state = state,
          isWide = isWide,
          onSelectSection = viewModel::setHubSection,
          onSelectLandscape = { chapter, missionIdx ->
            viewModel.selectLandscape(chapter, showIntro = true, missionIndex = missionIdx)
          },
          onPlayChapterAndMission = { chapter, missionIdx ->
            viewModel.selectMissionAndPlay(chapter, missionIdx)
          },
          onSelectPlayMode = viewModel::setPlayMode,
          onSelectCar = viewModel::selectCar,
          onToggleRadio = viewModel::toggleRadio,
          onNextRadioStation = viewModel::nextRadioStation,
          onComposeAiMusic = viewModel::composeAiMusicForScene,
          onStartDrive = viewModel::startOrResumeFromMenu,
          onFreeRoam = viewModel::startFreeRoam,
          onRestartDrive = viewModel::restartDrive,
          onOpenInfoCard = { chapter ->
            if (chapter != state.landscape) {
              viewModel.selectLandscape(chapter, showIntro = true, missionIndex = 0)
            }
            viewModel.toggleInfoCard(true)
          },
          onDeletePhoto = viewModel::deletePhoto,
          onVolumesChange = viewModel::setVolumes,
          onQualityChange = viewModel::setQualityPreset,
          onSpeedometerChange = viewModel::setShowSpeedometer,
          onResetProgress = viewModel::resetProgress,
        )
      }
    }

    // Painting Info Card Modal
    if (state.showInfoCard) {
      PaintingInfoModal(
        landscape = state.landscape,
        onClose = { viewModel.toggleInfoCard(false) },
      )
    }

    // Pause Modal Overlay
    AnimatedVisibility(
      visible = state.isPaused && !state.inMenu && !state.showInfoCard,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      PauseModalOverlay(
        onResume = { viewModel.setPaused(false) },
        onOpenMenu = viewModel::exitToMenu,
        onRestart = viewModel::restartDrive,
      )
    }

    // Camera Shutter Flash Effect
    if (flashAlpha.value > 0.01f) {
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(Color.White.copy(alpha = flashAlpha.value))
      )
    }
  }
}

@Composable
private fun HudCircleButton(
  icon: ImageVector,
  contentDescription: String,
  active: Boolean,
  testTag: String,
  onClick: () -> Unit,
) {
  val bg = if (active) CasualYellow else AtelierCardElevated
  val border = if (active) CasualYellowShadow else AtelierSubtleBorder
  val tint = if (active) CasualOutline else CreamPaper

  Surface(
    onClick = onClick,
    shape = CircleShape,
    color = bg,
    border = BorderStroke(1.2.dp, border),
    modifier = Modifier.size(48.dp).minimumInteractiveComponentSize().testTag(testTag),
  ) {
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = tint,
        modifier = Modifier.size(22.dp),
      )
    }
  }
}

@Composable
private fun HudModePill(
  icon: ImageVector,
  label: String,
  contentDescription: String,
  active: Boolean,
  testTag: String,
  onClick: () -> Unit,
) {
  val bg = if (active) CasualYellow else AtelierCardElevated
  val shadow = if (active) CasualYellowShadow else AtelierSoftOutline
  val border = if (active) CasualYellowShadow else AtelierSubtleBorder
  val fg = if (active) CasualOutline else CreamPaper
  val iconTint = if (active) CasualOutline else AtelierSkySoft

  CasualPillButton(
    onClick = onClick,
    fillColor = bg,
    shadowColor = shadow,
    contentColor = fg,
    borderColor = border,
    height = 48.dp,
    contentPadding = PaddingValues(horizontal = 12.dp),
    modifier = Modifier.semantics { this.contentDescription = contentDescription }.testTag(testTag),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
      Text(
        text = label,
        fontFamily = NunitoFontFamily,
        fontWeight = FontWeight.Black,
        fontSize = 11.5.sp,
        color = fg,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun HoldablePadButton(
  icon: ImageVector,
  contentDesc: String,
  testTag: String,
  padSize: Dp = 54.dp,
  onPressedChange: (Boolean) -> Unit,
) {
  var pressed by remember { mutableStateOf(false) }
  val fill = if (pressed) CasualMint else CasualSkyBlue
  val shadow = if (pressed) CasualMintShadow else CasualSkyDark

  Box(
    modifier =
      Modifier.size(padSize)
        .minimumInteractiveComponentSize()
        .clip(CircleShape)
        .background(shadow)
        .border(2.5.dp, CasualOutline, CircleShape)
        .padding(bottom = if (pressed) 1.dp else 4.dp)
        .clip(CircleShape)
        .background(fill)
        .semantics { contentDescription = contentDesc }
        .testTag(testTag)
        .pointerInput(Unit) {
          awaitPointerEventScope {
            while (true) {
              val event = awaitPointerEvent()
              val anyDown = event.changes.any { it.pressed }
              if (anyDown != pressed) {
                pressed = anyDown
                onPressedChange(anyDown)
              }
              if (event.type == PointerEventType.Exit || event.type == PointerEventType.Release) {
                if (!anyDown && pressed) {
                  pressed = false
                  onPressedChange(false)
                }
              }
            }
          }
        },
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDesc,
      tint = CasualOutline,
      modifier = Modifier.size(28.dp),
    )
  }
}

@Composable
private fun HoldableDirectionButton(
  icon: ImageVector,
  label: String,
  subLabel: String?,
  contentDesc: String,
  testTag: String,
  fillColor: Color,
  shadowColor: Color,
  pressedColor: Color,
  pressedShadowColor: Color,
  padSize: Dp = 54.dp,
  onPressedChange: (Boolean) -> Unit,
) {
  var pressed by remember { mutableStateOf(false) }
  val fill = if (pressed) pressedColor else fillColor
  val shadow = if (pressed) pressedShadowColor else shadowColor

  Box(
    modifier =
      Modifier.size(padSize)
        .minimumInteractiveComponentSize()
        .clip(CircleShape)
        .background(shadow)
        .border(2.5.dp, CasualOutline, CircleShape)
        .padding(bottom = if (pressed) 1.dp else 4.dp)
        .clip(CircleShape)
        .background(fill)
        .semantics { contentDescription = contentDesc }
        .testTag(testTag)
        .pointerInput(Unit) {
          awaitPointerEventScope {
            while (true) {
              val event = awaitPointerEvent()
              val anyDown = event.changes.any { it.pressed }
              if (anyDown != pressed) {
                pressed = anyDown
                onPressedChange(anyDown)
              }
              if (event.type == PointerEventType.Exit || event.type == PointerEventType.Release) {
                if (!anyDown && pressed) {
                  pressed = false
                  onPressedChange(false)
                }
              }
            }
          }
        },
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = CasualOutline,
        modifier = Modifier.size(19.dp),
      )
      Text(
        text = label,
        fontFamily = NunitoFontFamily,
        fontWeight = FontWeight.Black,
        fontSize = 9.5.sp,
        lineHeight = 10.sp,
        color = CasualOutline,
      )
      if (subLabel != null) {
        Text(
          text = subLabel,
          fontFamily = NunitoFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 7.5.sp,
          lineHeight = 8.sp,
          color = CasualOutline.copy(alpha = 0.78f),
        )
      }
    }
  }
}

@Composable
private fun PauseModalOverlay(
  onResume: () -> Unit,
  onOpenMenu: () -> Unit,
  onRestart: () -> Unit,
) {
  val scrimInteraction = remember { MutableInteractionSource() }
  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(Color(0x9E0B1522))
        .clickable(interactionSource = scrimInteraction, indication = null, onClick = onResume)
        .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(28.dp),
      color = AtelierCardElevated,
      border = BorderStroke(1.4.dp, AtelierGoldBorder),
      modifier =
        Modifier.fillMaxWidth()
          .widthIn(max = 360.dp)
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
          )
          .testTag("pause_dialog"),
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = stringResource(R.string.pause_title),
          style = MaterialTheme.typography.titleLarge,
          color = SunlitGold,
        )
        Text(
          text = stringResource(R.string.pause_subtitle),
          style = MaterialTheme.typography.bodyLarge,
          color = SoftCreamText,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(2.dp))
        CasualPillButton(
          onClick = onResume,
          fillColor = CasualYellow,
          shadowColor = CasualYellowShadow,
          contentColor = CasualOutline,
          height = 52.dp,
          modifier = Modifier.fillMaxWidth().testTag("resume_button"),
        ) {
          Text(
            text = stringResource(R.string.pause_resume),
            fontFamily = NunitoFontFamily,
            fontWeight = FontWeight.Black,
            fontSize = 15.sp,
            color = CasualOutline,
          )
        }
        CasualPillButton(
          onClick = onOpenMenu,
          fillColor = AtelierCardBg,
          shadowColor = AtelierSoftOutline,
          contentColor = CreamPaper,
          borderColor = AtelierSubtleBorder,
          height = 52.dp,
          modifier = Modifier.fillMaxWidth().testTag("open_menu_button"),
        ) {
          Text(
            text = stringResource(R.string.pause_main_menu),
            fontFamily = NunitoFontFamily,
            fontWeight = FontWeight.Black,
            fontSize = 15.sp,
            color = CreamPaper,
          )
        }
        CasualPillButton(
          onClick = onRestart,
          fillColor = CasualOrange,
          shadowColor = CasualOrangeShadow,
          contentColor = CasualOutline,
          height = 52.dp,
          modifier = Modifier.fillMaxWidth().testTag("restart_button"),
        ) {
          Text(
            text = stringResource(R.string.pause_restart),
            fontFamily = NunitoFontFamily,
            fontWeight = FontWeight.Black,
            fontSize = 15.sp,
            color = CasualOutline,
          )
        }
      }
    }
  }
}

@Composable
private fun CinemaBrushCutsceneOverlay(
  caption: String,
  progress: Float,
) {
  Box(
    modifier =
      Modifier.fillMaxSize()
        .testTag("cinema_cutscene_overlay"),
  ) {
    // Top matte indigo letterbox bar
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(58.dp)
          .align(Alignment.TopCenter)
          .background(Color(0xEB071022))
          .border(BorderStroke(1.dp, AtelierGoldBorder)),
    )

    // Bottom matte indigo letterbox bar with poetic caption + golden progress bar
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .align(Alignment.BottomCenter)
          .background(Color(0xEB071022))
          .border(BorderStroke(1.dp, AtelierGoldBorder))
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(horizontal = 20.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Brush,
          contentDescription = null,
          tint = SunlitGold,
          modifier = Modifier.size(18.dp),
        )
        Text(
          text = caption.ifBlank { stringResource(R.string.hud_paint_touch) },
          fontFamily = NunitoFontFamily,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 14.sp,
          color = CreamPaper,
          textAlign = TextAlign.Center,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Box(
        modifier =
          Modifier.fillMaxWidth(0.72f)
            .height(8.dp)
            .clip(RoundedCornerShape(50))
            .background(Color(0xFF152340))
            .border(1.dp, AtelierGoldBorder, RoundedCornerShape(50)),
      ) {
        Box(
          modifier =
            Modifier.fillMaxWidth(progress.coerceIn(0f, 1f))
              .height(8.dp)
              .clip(RoundedCornerShape(50))
              .background(CasualYellow),
        )
      }
    }
  }
}
