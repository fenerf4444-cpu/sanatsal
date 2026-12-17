package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GamePlayMode
import com.example.game.QualityPreset
import com.example.game.VanGoghLandscape
import com.example.game.VintageCarModel
import com.example.ui.theme.AtelierCardBg
import com.example.ui.theme.AtelierCardElevated
import com.example.ui.theme.AtelierGoldBorder
import com.example.ui.theme.AtelierMintGlow
import com.example.ui.theme.AtelierSkySoft
import com.example.ui.theme.AtelierSubtleBorder
import com.example.ui.theme.AtelierSurfaceBottom
import com.example.ui.theme.AtelierSurfaceTop
import com.example.ui.theme.CasualMint
import com.example.ui.theme.CasualMintShadow
import com.example.ui.theme.CasualOrange
import com.example.ui.theme.CasualOutline
import com.example.ui.theme.CasualYellow
import com.example.ui.theme.CasualYellowShadow
import com.example.ui.theme.CreamPaper
import com.example.ui.theme.NunitoFontFamily
import com.example.ui.theme.SoftCreamText
import com.example.ui.theme.SunlitGold

@Composable
fun HomeHubOverlay(
  state: DriveUiState,
  isWide: Boolean,
  onSelectSection: (HomeHubSection) -> Unit,
  onSelectLandscape: (VanGoghLandscape, Int) -> Unit,
  onPlayChapterAndMission: (VanGoghLandscape, Int) -> Unit,
  onSelectPlayMode: (GamePlayMode) -> Unit,
  onSelectCar: (VintageCarModel, Int) -> Unit,
  onToggleRadio: () -> Unit,
  onNextRadioStation: () -> Unit,
  onComposeAiMusic: () -> Unit = {},
  onStartDrive: () -> Unit,
  onFreeRoam: () -> Unit,
  onRestartDrive: () -> Unit,
  onOpenInfoCard: (VanGoghLandscape) -> Unit,
  onDeletePhoto: (String) -> Unit,
  onVolumesChange: (Float, Float, Float) -> Unit,
  onQualityChange: (QualityPreset) -> Unit,
  onSpeedometerChange: (Boolean) -> Unit,
  onResetProgress: () -> Unit,
) {
  BackHandler(enabled = state.hubSection != HomeHubSection.HUB && !state.showInfoCard) {
    onSelectSection(HomeHubSection.HUB)
  }

  Box(modifier = Modifier.fillMaxSize().testTag("van_gogh_start_menu")) {
    when (state.hubSection) {
      HomeHubSection.HUB -> {
        GameLobbyOverlayContent(
          state = state,
          isWide = isWide,
          onSelectSection = onSelectSection,
          onStartDrive = onStartDrive,
          onFreeRoam = onFreeRoam,
          onRestartDrive = onRestartDrive,
          onToggleRadio = onToggleRadio,
          onNextRadioStation = onNextRadioStation,
          onComposeAiMusic = onComposeAiMusic,
        )
      }

      HomeHubSection.REGIONS -> {
        Box(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
          MuseumDockFrame {
            RegionsDockContent(
              state = state,
              isWide = isWide,
              onBack = { onSelectSection(HomeHubSection.HUB) },
              onStartDrive = onStartDrive,
              onSelectLandscape = onSelectLandscape,
              onSelectPlayMode = onSelectPlayMode,
              onOpenInfoCard = { onOpenInfoCard(state.landscape) },
            )
          }
        }
      }

      HomeHubSection.GARAGE -> {
        // Upper viewport stays open so the sunlit 3D classic coupe shines clearly
        Box(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
          MuseumDockFrame {
            GarageDockContent(
              state = state,
              isWide = isWide,
              onBack = { onSelectSection(HomeHubSection.HUB) },
              onStartDrive = onStartDrive,
              onSelectCar = onSelectCar,
            )
          }
        }
      }

      HomeHubSection.STORY,
      HomeHubSection.GALLERY,
      HomeHubSection.SETTINGS,
      HomeHubSection.HELP -> {
        val headerTitle =
          when (state.hubSection) {
            HomeHubSection.STORY -> stringResource(R.string.menu_tab_story)
            HomeHubSection.GALLERY -> stringResource(R.string.menu_tab_gallery)
            HomeHubSection.SETTINGS -> stringResource(R.string.menu_tab_settings)
            HomeHubSection.HELP -> stringResource(R.string.menu_tab_help)
            else -> ""
          }
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(Brush.verticalGradient(listOf(AtelierSurfaceTop, AtelierSurfaceBottom))),
        ) {
          Column(
            modifier =
              Modifier.fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 58.dp, bottom = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            SubSectionHeaderBar(
              title = headerTitle,
              onBack = { onSelectSection(HomeHubSection.HUB) },
              onStartDrive = onStartDrive,
              modifier = Modifier.fillMaxWidth().widthIn(max = 980.dp).padding(horizontal = 14.dp, vertical = 6.dp),
            )
            Box(modifier = Modifier.weight(1f).fillMaxWidth().widthIn(max = 980.dp)) {
              when (state.hubSection) {
                HomeHubSection.STORY ->
                  StoryChaptersPanel(
                    completedMissionIds = state.completedMissionIds,
                    onPlayChapter = { chapter -> onPlayChapterAndMission(chapter, 0) },
                    onOpenInfo = onOpenInfoCard,
                  )
                HomeHubSection.GALLERY ->
                  GalleryPanel(
                    unlockedPaintings = state.unlockedPaintings,
                    savedPhotos = state.savedPhotos,
                    onOpenInfo = onOpenInfoCard,
                    onDeletePhoto = onDeletePhoto,
                  )
                HomeHubSection.SETTINGS ->
                  SettingsPanel(
                    masterVolume = state.masterVolume,
                    musicVolume = state.musicVolume,
                    natureVolume = state.natureVolume,
                    qualityPreset = state.qualityPreset,
                    showSpeedometer = state.showSpeedometer,
                    onVolumesChange = onVolumesChange,
                    onQualityChange = onQualityChange,
                    onSpeedometerChange = onSpeedometerChange,
                    onResetProgress = onResetProgress,
                  )
                HomeHubSection.HELP -> HelpGuidePanel()
                else -> Unit
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun MuseumDockFrame(
  content: @Composable () -> Unit,
) {
  val shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
  Box(
    modifier =
      Modifier.fillMaxWidth()
        .padding(horizontal = 6.dp, vertical = 4.dp)
        .clip(shape)
        .border(
          width = 1.4.dp,
          brush = Brush.horizontalGradient(listOf(Color(0x55FFD859), AtelierGoldBorder, SunlitGold.copy(alpha = 0.72f), AtelierGoldBorder, Color(0x55FFD859))),
          shape = shape,
        )
  ) {
    Canvas(modifier = Modifier.matchParentSize()) {
      val w = size.width
      val h = size.height
      drawRect(
        brush = Brush.verticalGradient(listOf(Color(0xD80D1C36), Color(0xEA081327), Color(0xF4050B18))),
        size = size,
      )
      // Subtle atmospheric Van Gogh brushwork texture behind crisp foreground UI
      val strokeCount = 18
      for (i in 0 until strokeCount) {
        val fx = (i.toFloat() / (strokeCount - 1)) * w
        val fy = ((i * 53) % 100) / 100f * h
        val len = 72f + ((i * 37) % 58)
        val lift = ((i % 5) - 2) * 12f
        val baseColor =
          when (i % 4) {
            0 -> Color(0xFF1E4482)
            1 -> Color(0xFF285499)
            2 -> Color(0xFF1A4A48)
            else -> Color(0xFF7D5D22)
          }
        val path =
          Path().apply {
            moveTo(fx - len * 0.5f, fy + lift * 0.4f)
            quadraticTo(fx, fy - lift, fx + len * 0.5f, fy + lift * 0.3f)
          }
        drawPath(path, baseColor.copy(alpha = 0.24f), style = Stroke(width = 12f, cap = StrokeCap.Round))
      }
      val eddyCx = w * 0.90f
      val eddyCy = h * 0.20f
      for (ring in 1..3) {
        val r = ring * 16f
        drawArc(
          color = Color(0x26FFD750),
          startAngle = ring * 42f,
          sweepAngle = 225f,
          useCenter = false,
          topLeft = Offset(eddyCx - r, eddyCy - r),
          size = Size(r * 2f, r * 2f),
          style = Stroke(width = 3.2f, cap = StrokeCap.Round),
        )
      }
    }

    Column(
      modifier =
        Modifier.fillMaxWidth()
          .windowInsetsPadding(WindowInsets.navigationBars)
          .padding(top = 12.dp, bottom = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      content()
    }
  }
}

@Composable
private fun GameLobbyOverlayContent(
  state: DriveUiState,
  isWide: Boolean,
  onSelectSection: (HomeHubSection) -> Unit,
  onStartDrive: () -> Unit,
  onFreeRoam: () -> Unit,
  onRestartDrive: () -> Unit,
  onToggleRadio: () -> Unit,
  onNextRadioStation: () -> Unit,
  onComposeAiMusic: () -> Unit,
) {
  Box(modifier = Modifier.fillMaxSize()) {
    // Feather-soft bottom atmospheric scrim so the 3D painted road, Van Gogh & Black Cat blend seamlessly into UI
    Box(
      modifier =
        Modifier.align(Alignment.BottomCenter)
          .fillMaxWidth()
          .height(if (isWide) 184.dp else 252.dp)
          .background(
            Brush.verticalGradient(
              listOf(
                Color.Transparent,
                Color(0x6E071124),
                Color(0xC8050C1B),
                Color(0xEB040915),
              )
            )
          )
    )

    if (isWide) {
      // Console / Tablet split lobby wings: leaves the center 3D car, Van Gogh & cat heroically unobstructed
      Row(
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .fillMaxWidth()
            .widthIn(max = 1080.dp)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
      ) {
        Column(
          modifier = Modifier.weight(1f).widthIn(max = 390.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          LobbyActiveChapterTicket(
            state = state,
            onOpenRegions = { onSelectSection(HomeHubSection.REGIONS) },
          )
          LobbyLaunchActionRow(
            state = state,
            onStartDrive = onStartDrive,
            onFreeRoam = onFreeRoam,
            onRestartDrive = onRestartDrive,
          )
        }

        Spacer(modifier = Modifier.weight(0.24f))

        Column(
          modifier = Modifier.weight(1.06f).widthIn(max = 430.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          LobbyJewelIconDock(onSelectSection = onSelectSection)
          VintageRadioBar(
            isPlaying = state.isRadioPlaying,
            station = state.radioStation,
            isWide = true,
            onTogglePlay = onToggleRadio,
            onNextStation = onNextRadioStation,
            aiComposerState = state.aiComposerState,
            onComposeAiMusic = onComposeAiMusic,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    } else {
      // Handheld portrait game deck: sleek layered floating capsules leaving upper-center 3D showcase open
      Column(
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        LobbyActiveChapterTicket(
          state = state,
          onOpenRegions = { onSelectSection(HomeHubSection.REGIONS) },
        )
        LobbyLaunchActionRow(
          state = state,
          onStartDrive = onStartDrive,
          onFreeRoam = onFreeRoam,
          onRestartDrive = onRestartDrive,
        )
        LobbyJewelIconDock(onSelectSection = onSelectSection)
        VintageRadioBar(
          isPlaying = state.isRadioPlaying,
          station = state.radioStation,
          isWide = false,
          onTogglePlay = onToggleRadio,
          onNextStation = onNextRadioStation,
          aiComposerState = state.aiComposerState,
          onComposeAiMusic = onComposeAiMusic,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    }
  }
}

@Composable
private fun LobbyActiveChapterTicket(
  state: DriveUiState,
  onOpenRegions: () -> Unit,
) {
  val activeMission = state.landscape.missions[state.selectedMissionIndex.coerceIn(0, state.landscape.missions.lastIndex)]
  Surface(
    onClick = onOpenRegions,
    shape = RoundedCornerShape(18.dp),
    color = Color(0xC60B1A34),
    border = BorderStroke(1.2.dp, AtelierGoldBorder),
    shadowElevation = 6.dp,
    modifier = Modifier.fillMaxWidth().height(54.dp).minimumInteractiveComponentSize(),
  ) {
    Row(
      modifier = Modifier.fillMaxSize().padding(horizontal = 9.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      PaintingAssetImage(
        assetKey = state.landscape.key,
        contentDescription = state.landscape.paintingTitle,
        paletteHex = state.landscape.paletteHex,
        modifier =
          Modifier.size(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .border(1.2.dp, AtelierGoldBorder, RoundedCornerShape(10.dp)),
      )
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
          text = "${state.landscape.storyChapter}. ${state.landscape.paintingTitle}",
          fontFamily = NunitoFontFamily,
          fontWeight = FontWeight.Black,
          fontSize = 13.sp,
          color = SunlitGold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${activeMission.titleTr} · ${activeMission.goal} ${activeMission.itemTr}",
          fontFamily = NunitoFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 11.sp,
          color = SoftCreamText,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(50),
          color = Color(0xCC091326),
          border = BorderStroke(1.dp, AtelierGoldBorder),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Icon(Icons.Rounded.Star, contentDescription = null, tint = SunlitGold, modifier = Modifier.size(12.dp))
            Text(
              text = "${state.completedMissionIds.size}/36",
              fontFamily = NunitoFontFamily,
              fontWeight = FontWeight.Black,
              fontSize = 10.5.sp,
              color = CreamPaper,
            )
          }
        }
        Surface(
          shape = RoundedCornerShape(50),
          color = Color(0xCC091326),
          border = BorderStroke(1.dp, AtelierSubtleBorder),
          modifier = Modifier.testTag("hub_brush_score_pill"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Icon(Icons.Rounded.Brush, contentDescription = null, tint = CasualMint, modifier = Modifier.size(11.dp))
            Text(
              text = "${state.totalBrushScore}",
              fontFamily = NunitoFontFamily,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 10.5.sp,
              color = CasualMint,
            )
          }
        }
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
          contentDescription = null,
          tint = SunlitGold,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@Composable
private fun LobbyLaunchActionRow(
  state: DriveUiState,
  onStartDrive: () -> Unit,
  onFreeRoam: () -> Unit,
  onRestartDrive: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    CasualPillButton(
      onClick = onStartDrive,
      fillColor = CasualYellow,
      shadowColor = CasualYellowShadow,
      contentColor = CasualOutline,
      height = 50.dp,
      contentPadding = PaddingValues(horizontal = 16.dp),
      modifier = Modifier.weight(1.38f).testTag("menu_start_button"),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = CasualOutline, modifier = Modifier.size(22.dp))
        Text(
          text = if (state.hasStartedOnce) stringResource(R.string.menu_resume_drive) else stringResource(R.string.hud_play),
          fontFamily = NunitoFontFamily,
          fontWeight = FontWeight.Black,
          fontSize = 15.sp,
          color = CasualOutline,
          maxLines = 1,
        )
      }
    }

    CasualPillButton(
      onClick = onFreeRoam,
      fillColor = CasualMint,
      shadowColor = CasualMintShadow,
      contentColor = CasualOutline,
      height = 50.dp,
      contentPadding = PaddingValues(horizontal = 12.dp),
      modifier = Modifier.weight(1f).testTag("free_roam_button"),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Icon(Icons.Rounded.Spa, contentDescription = null, tint = CasualOutline, modifier = Modifier.size(18.dp))
        Text(
          text = stringResource(R.string.hud_free_roam),
          fontFamily = NunitoFontFamily,
          fontWeight = FontWeight.Black,
          fontSize = 13.sp,
          color = CasualOutline,
          maxLines = 1,
        )
      }
    }

    if (state.hasStartedOnce) {
      Surface(
        onClick = onRestartDrive,
        shape = CircleShape,
        color = AtelierCardElevated,
        border = BorderStroke(1.2.dp, AtelierGoldBorder),
        modifier = Modifier.size(50.dp).minimumInteractiveComponentSize().testTag("menu_restart_button"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            Icons.Rounded.Refresh,
            contentDescription = stringResource(R.string.menu_restart),
            tint = CreamPaper,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun LobbyJewelIconDock(
  onSelectSection: (HomeHubSection) -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = Color(0xC60B1A34),
    border = BorderStroke(1.1.dp, AtelierSubtleBorder),
    shadowElevation = 6.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(2.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      LobbyDockJewelTile(
        icon = Icons.Rounded.AutoStories,
        label = stringResource(R.string.hub_dock_story),
        contentDesc = stringResource(R.string.menu_tab_story),
        testTag = "hub_tile_story",
        badgeColor = AtelierSkySoft,
        modifier = Modifier.weight(1f),
        onClick = { onSelectSection(HomeHubSection.STORY) },
      )
      LobbyDockJewelTile(
        icon = Icons.Rounded.Palette,
        label = stringResource(R.string.hub_dock_chapters),
        contentDesc = stringResource(R.string.menu_tab_chapters),
        testTag = "menu_tab_chapters",
        badgeColor = SunlitGold,
        highlighted = true,
        modifier = Modifier.weight(1f),
        onClick = { onSelectSection(HomeHubSection.REGIONS) },
      )
      LobbyDockJewelTile(
        icon = Icons.Rounded.DirectionsCar,
        label = stringResource(R.string.hub_dock_garage),
        contentDesc = stringResource(R.string.menu_tab_garage),
        testTag = "menu_tab_garage",
        badgeColor = AtelierMintGlow,
        modifier = Modifier.weight(1f),
        onClick = { onSelectSection(HomeHubSection.GARAGE) },
      )
      LobbyDockJewelTile(
        icon = Icons.Rounded.PhotoLibrary,
        label = stringResource(R.string.hub_dock_gallery),
        contentDesc = stringResource(R.string.menu_tab_gallery),
        testTag = "hub_tile_gallery",
        badgeColor = Color(0xFFFFB74D),
        modifier = Modifier.weight(1f),
        onClick = { onSelectSection(HomeHubSection.GALLERY) },
      )
      LobbyDockJewelTile(
        icon = Icons.Rounded.Settings,
        label = stringResource(R.string.hub_dock_settings),
        contentDesc = stringResource(R.string.menu_tab_settings),
        testTag = "hub_tile_settings",
        badgeColor = Color(0xFF90CAF9),
        modifier = Modifier.weight(1f),
        onClick = { onSelectSection(HomeHubSection.SETTINGS) },
      )
      LobbyDockJewelTile(
        icon = Icons.Rounded.HelpOutline,
        label = stringResource(R.string.hub_dock_help),
        contentDesc = stringResource(R.string.menu_tab_help),
        testTag = "hub_tile_help",
        badgeColor = Color(0xFFA5D6A7),
        modifier = Modifier.weight(1f),
        onClick = { onSelectSection(HomeHubSection.HELP) },
      )
    }
  }
}

@Composable
private fun LobbyDockJewelTile(
  icon: ImageVector,
  label: String,
  contentDesc: String,
  testTag: String,
  badgeColor: Color,
  modifier: Modifier = Modifier,
  highlighted: Boolean = false,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(15.dp),
    color = if (highlighted) Color(0x45284B82) else Color.Transparent,
    border = if (highlighted) BorderStroke(1.2.dp, SunlitGold.copy(alpha = 0.85f)) else null,
    modifier =
      modifier
        .height(54.dp)
        .minimumInteractiveComponentSize()
        .semantics { contentDescription = contentDesc }
        .testTag(testTag),
  ) {
    Column(
      modifier = Modifier.fillMaxSize().padding(horizontal = 2.dp, vertical = 4.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Box(
        modifier =
          Modifier.size(30.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
              Brush.verticalGradient(
                listOf(badgeColor.copy(alpha = 0.34f), badgeColor.copy(alpha = 0.16f))
              )
            )
            .border(1.2.dp, badgeColor.copy(alpha = if (highlighted) 0.92f else 0.58f), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(17.dp))
      }
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = label,
        fontFamily = NunitoFontFamily,
        fontWeight = if (highlighted) FontWeight.Black else FontWeight.ExtraBold,
        fontSize = 9.5.sp,
        lineHeight = 11.sp,
        color = if (highlighted) SunlitGold else CreamPaper,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun SubSectionHeaderBar(
  title: String,
  onBack: () -> Unit,
  onStartDrive: () -> Unit,
  modifier: Modifier = Modifier,
  extraAction: (@Composable () -> Unit)? = null,
) {
  Row(
    modifier = modifier,
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      modifier = Modifier.weight(1f).padding(end = 8.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        onClick = onBack,
        shape = CircleShape,
        color = AtelierCardElevated,
        border = BorderStroke(1.2.dp, AtelierGoldBorder),
        modifier = Modifier.size(48.dp).minimumInteractiveComponentSize().testTag("hub_back_button"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = stringResource(R.string.cd_back),
            tint = CreamPaper,
            modifier = Modifier.size(21.dp),
          )
        }
      }
      Text(
        text = title,
        fontFamily = NunitoFontFamily,
        fontWeight = FontWeight.Black,
        fontSize = 17.sp,
        color = SunlitGold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
      extraAction?.invoke()
      CasualPillButton(
        onClick = onStartDrive,
        fillColor = CasualYellow,
        shadowColor = CasualYellowShadow,
        contentColor = CasualOutline,
        height = 48.dp,
        contentPadding = PaddingValues(horizontal = 16.dp),
        modifier = Modifier.testTag("menu_start_button"),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = CasualOutline, modifier = Modifier.size(19.dp))
          Text(stringResource(R.string.hud_play), fontFamily = NunitoFontFamily, fontWeight = FontWeight.Black, fontSize = 13.5.sp, color = CasualOutline)
        }
      }
    }
  }
}

@Composable
private fun RegionsDockContent(
  state: DriveUiState,
  isWide: Boolean,
  onBack: () -> Unit,
  onStartDrive: () -> Unit,
  onSelectLandscape: (VanGoghLandscape, Int) -> Unit,
  onSelectPlayMode: (GamePlayMode) -> Unit,
  onOpenInfoCard: () -> Unit,
) {
  val landscape = state.landscape
  Column(
    modifier = Modifier.fillMaxWidth().widthIn(max = 980.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    SubSectionHeaderBar(
      title = landscape.paintingTitle,
      onBack = onBack,
      onStartDrive = onStartDrive,
      extraAction = {
        Surface(
          onClick = onOpenInfoCard,
          shape = RoundedCornerShape(50),
          color = AtelierCardElevated,
          border = BorderStroke(1.2.dp, AtelierGoldBorder),
          modifier = Modifier.height(48.dp).minimumInteractiveComponentSize().testTag("info_card_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(Icons.Rounded.Info, contentDescription = stringResource(R.string.cd_info_card), tint = SunlitGold, modifier = Modifier.size(18.dp))
            if (isWide) {
              Text(stringResource(R.string.hud_info_card), fontFamily = NunitoFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = CreamPaper)
            }
          }
        }
      },
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
    )

    // Sleek Segmented Play Mode Toggle
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      val advSel = state.playMode == GamePlayMode.ADVENTURE
      Surface(
        onClick = { onSelectPlayMode(GamePlayMode.ADVENTURE) },
        shape = RoundedCornerShape(50),
        color = if (advSel) SunlitGold else AtelierCardBg,
        border = BorderStroke(1.2.dp, if (advSel) SunlitGold else AtelierSubtleBorder),
        modifier = Modifier.height(48.dp).minimumInteractiveComponentSize().testTag("mode_adventure_btn"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Icon(Icons.Rounded.Explore, contentDescription = null, tint = if (advSel) CasualOutline else SunlitGold, modifier = Modifier.size(16.dp))
          Text(
            stringResource(R.string.mode_adventure),
            fontFamily = NunitoFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 12.sp,
            color = if (advSel) CasualOutline else CreamPaper,
          )
        }
      }

      val peaceSel = state.playMode == GamePlayMode.PEACE
      Surface(
        onClick = { onSelectPlayMode(GamePlayMode.PEACE) },
        shape = RoundedCornerShape(50),
        color = if (peaceSel) AtelierMintGlow else AtelierCardBg,
        border = BorderStroke(1.2.dp, if (peaceSel) AtelierMintGlow else AtelierSubtleBorder),
        modifier = Modifier.height(48.dp).minimumInteractiveComponentSize().testTag("mode_peace_btn"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Icon(Icons.Rounded.Spa, contentDescription = null, tint = if (peaceSel) CasualOutline else AtelierMintGlow, modifier = Modifier.size(16.dp))
          Text(
            stringResource(R.string.mode_peace),
            fontFamily = NunitoFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 12.sp,
            color = if (peaceSel) CasualOutline else CreamPaper,
          )
        }
      }
    }

    // 3 Missions Selector Cards for Selected Painting
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      landscape.missions.forEachIndexed { idx, spec ->
        val selected = idx == state.selectedMissionIndex
        val done = "${landscape.key}_$idx" in state.completedMissionIds
        Surface(
          onClick = { onSelectLandscape(landscape, idx) },
          shape = RoundedCornerShape(14.dp),
          color = if (selected) SunlitGold else AtelierCardBg,
          border = BorderStroke(1.2.dp, if (selected) SunlitGold else AtelierSubtleBorder),
          modifier = Modifier.weight(1f).height(56.dp).minimumInteractiveComponentSize().testTag("mission_pill_$idx"),
        ) {
          Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 9.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.Center,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
              if (done) {
                Icon(Icons.Rounded.Star, contentDescription = null, tint = if (selected) CasualOutline else SunlitGold, modifier = Modifier.size(13.dp))
              }
              Text(
                text = spec.titleTr,
                fontFamily = NunitoFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = 11.sp,
                color = if (selected) CasualOutline else SunlitGold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Text(
              text = "${spec.goal} ${spec.itemTr}",
              fontFamily = NunitoFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 10.sp,
              color = if (selected) CasualOutline.copy(alpha = 0.85f) else SoftCreamText,
              maxLines = 1,
            )
          }
        }
      }
    }

    // 12 Real Painting Cards Carousel
    LazyRow(
      contentPadding = PaddingValues(horizontal = 14.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      items(VanGoghLandscape.entries, key = { it.id }) { item ->
        val selected = item == landscape
        val stars = (0..2).count { mIdx -> "${item.key}_$mIdx" in state.completedMissionIds }
        Surface(
          onClick = { onSelectLandscape(item, 0) },
          shape = RoundedCornerShape(16.dp),
          color = if (selected) SunlitGold else AtelierCardElevated,
          border = BorderStroke(if (selected) 1.8.dp else 1.dp, if (selected) SunlitGold else AtelierSubtleBorder),
          tonalElevation = if (selected) 4.dp else 1.dp,
          modifier =
            Modifier.width(154.dp)
              .height(110.dp)
              .minimumInteractiveComponentSize()
              .testTag("landscape_card_${item.name.lowercase()}"),
        ) {
          Column(
            modifier = Modifier.fillMaxSize().padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .weight(1f)
                  .clip(RoundedCornerShape(11.dp))
                  .border(1.dp, if (selected) CasualOutline.copy(alpha = 0.45f) else AtelierSubtleBorder, RoundedCornerShape(11.dp))
            ) {
              PaintingAssetImage(
                assetKey = item.key,
                contentDescription = item.paintingTitle,
                paletteHex = item.paletteHex,
                modifier = Modifier.fillMaxSize(),
              )
              Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xCC0A1324),
                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
              ) {
                Row(modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                  for (s in 0..2) {
                    Icon(
                      Icons.Rounded.Star,
                      contentDescription = null,
                      tint = if (s < stars) SunlitGold else Color(0x44FFFFFF),
                      modifier = Modifier.size(11.dp),
                    )
                  }
                }
              }
            }
            Text(
              text = "${item.id + 1}. ${item.paintingTitle}",
              fontFamily = NunitoFontFamily,
              fontWeight = FontWeight.Black,
              fontSize = 11.sp,
              color = if (selected) CasualOutline else CreamPaper,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 2.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun GarageDockContent(
  state: DriveUiState,
  isWide: Boolean,
  onBack: () -> Unit,
  onStartDrive: () -> Unit,
  onSelectCar: (VintageCarModel, Int) -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxWidth().widthIn(max = 980.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    SubSectionHeaderBar(
      title = stringResource(state.carModel.nameRes),
      onBack = onBack,
      onStartDrive = onStartDrive,
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
    )

    Text(
      text = stringResource(state.carModel.descRes),
      fontFamily = NunitoFontFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = 12.sp,
      color = SoftCreamText,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 16.dp),
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      LazyRow(
        modifier = Modifier.weight(1f),
        contentPadding = PaddingValues(start = 14.dp, end = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(VintageCarModel.entries, key = { it.name }) { model ->
          val isSel = model == state.carModel
          val swatch = model.colors[0]
          Surface(
            onClick = { onSelectCar(model, state.carColorIdx) },
            shape = RoundedCornerShape(16.dp),
            color = if (isSel) SunlitGold else AtelierCardElevated,
            border = BorderStroke(if (isSel) 1.8.dp else 1.dp, if (isSel) SunlitGold else AtelierSubtleBorder),
            modifier =
              Modifier.width(if (isWide) 160.dp else 140.dp)
                .height(102.dp)
                .minimumInteractiveComponentSize()
                .testTag("car_card_${model.name.lowercase()}"),
          ) {
            Column(
              modifier = Modifier.fillMaxSize().padding(horizontal = 11.dp, vertical = 9.dp),
              verticalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier =
                    Modifier.size(22.dp)
                      .clip(CircleShape)
                      .background(Color(swatch[0], swatch[1], swatch[2]))
                      .border(1.5.dp, if (isSel) CasualOutline else CreamPaper.copy(alpha = 0.7f), CircleShape)
                )
                Icon(
                  imageVector = Icons.Rounded.DirectionsCar,
                  contentDescription = null,
                  tint = if (isSel) CasualOutline else AtelierSkySoft,
                  modifier = Modifier.size(22.dp),
                )
              }
              Text(
                text = stringResource(model.nameRes),
                fontFamily = NunitoFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = 13.sp,
                color = if (isSel) CasualOutline else CreamPaper,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = stringResource(model.descRes),
                fontFamily = NunitoFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp,
                lineHeight = 12.5.sp,
                color = if (isSel) CasualOutline.copy(alpha = 0.85f) else SoftCreamText.copy(alpha = 0.85f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      Column(
        modifier = Modifier.padding(end = 14.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        for (rowIdx in 0..1) {
          Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            for (colIdx in 0..1) {
              val idx = rowIdx * 2 + colIdx
              if (idx < state.carModel.colors.size) {
                val rgb = state.carModel.colors[idx]
                val active = idx == state.carColorIdx
                val cdColor = stringResource(R.string.garage_color_cd, idx + 1)
                Surface(
                  onClick = { onSelectCar(state.carModel, idx) },
                  shape = CircleShape,
                  color = if (active) SunlitGold else AtelierCardElevated,
                  border = BorderStroke(1.2.dp, if (active) SunlitGold else AtelierSubtleBorder),
                  modifier =
                    Modifier.size(48.dp)
                      .minimumInteractiveComponentSize()
                      .semantics { contentDescription = cdColor }
                      .testTag("car_color_swatch_$idx"),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Box(
                      modifier =
                        Modifier.size(30.dp)
                          .clip(CircleShape)
                          .background(Color(rgb[0], rgb[1], rgb[2]))
                          .border(1.5.dp, if (active) CasualOutline else CreamPaper.copy(alpha = 0.65f), CircleShape)
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
