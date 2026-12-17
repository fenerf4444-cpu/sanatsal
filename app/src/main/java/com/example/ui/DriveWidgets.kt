package com.example.ui

import android.graphics.ImageDecoder
import android.graphics.Movie
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.widget.ImageView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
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
import com.example.R
import com.example.audio.AiComposerState
import com.example.audio.RadioStation
import com.example.game.GamePlayMode
import com.example.game.MiniMapDrop
import com.example.game.MiniMapLandmark
import com.example.game.MissionKind
import com.example.game.MissionMode
import com.example.game.MissionSnapshot
import com.example.game.StructureType
import com.example.game.TerrainMath
import com.example.game.VanGoghLandscape
import com.example.game.WeatherAtmosphere
import com.example.ui.theme.AtelierCardBg
import com.example.ui.theme.AtelierCardElevated
import com.example.ui.theme.AtelierGoldBorder
import com.example.ui.theme.AtelierMintGlow
import com.example.ui.theme.AtelierSkySoft
import com.example.ui.theme.AtelierSoftOutline
import com.example.ui.theme.AtelierSubtleBorder
import com.example.ui.theme.CasualCream
import com.example.ui.theme.CasualMint
import com.example.ui.theme.CasualMintShadow
import com.example.ui.theme.CasualNavy
import com.example.ui.theme.CasualNavyDark
import com.example.ui.theme.CasualOrange
import com.example.ui.theme.CasualOrangeShadow
import com.example.ui.theme.CasualOutline
import com.example.ui.theme.CasualSkyBlue
import com.example.ui.theme.CasualSkyDark
import com.example.ui.theme.CasualYellow
import com.example.ui.theme.CasualYellowShadow
import com.example.ui.theme.CreamPaper
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.NunitoFontFamily
import com.example.ui.theme.SoftCreamText
import com.example.ui.theme.SunlitGold
import com.example.ui.theme.TwilightCard
import com.example.ui.theme.TwilightGlass
import com.example.ui.theme.TwilightGlassBorder
import com.example.ui.theme.VintageCrimson
import com.example.ui.theme.WarmAmber
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.round
import kotlin.math.sin
import kotlinx.coroutines.delay

/** Bouncing star or exclamation notification badge for Hiper-Canli Casual UI */
@Composable
fun BouncingBadgeIcon(
  isStar: Boolean,
  modifier: Modifier = Modifier,
  containerColor: Color = CasualYellow,
  badgeSize: Dp = 22.dp,
) {
  val inf = rememberInfiniteTransition(label = "casual_badge_bounce")
  val dy by
    inf.animateFloat(
      initialValue = 0f,
      targetValue = -5f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 620),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "badge_dy",
    )

  Box(
    modifier =
      modifier
        .padding(top = (dy + 5f).coerceAtLeast(0f).dp)
        .size(badgeSize)
        .clip(CircleShape)
        .background(containerColor)
        .border(1.5.dp, AtelierSoftOutline, CircleShape),
    contentAlignment = Alignment.Center,
  ) {
    if (isStar) {
      Icon(
        imageVector = Icons.Rounded.Star,
        contentDescription = null,
        tint = CasualOutline,
        modifier = Modifier.size(badgeSize * 0.64f),
      )
    } else {
      Text(
        text = "!",
        fontFamily = NunitoFontFamily,
        fontWeight = FontWeight.Black,
        fontSize = (badgeSize.value * 0.62f).sp,
        color = CasualOutline,
        lineHeight = (badgeSize.value * 0.66f).sp,
      )
    }
  }
}

/** Refined tactile pill button with subtle vertical bevel, soft border, and >= 48.dp touch target */
@Composable
fun CasualPillButton(
  onClick: () -> Unit,
  fillColor: Color,
  shadowColor: Color,
  contentColor: Color,
  modifier: Modifier = Modifier,
  borderColor: Color = AtelierSoftOutline,
  height: Dp = 48.dp,
  contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp),
  content: @Composable () -> Unit,
) {
  val topTint =
    Color(
      red = (fillColor.red * 0.88f + 0.12f).coerceIn(0f, 1f),
      green = (fillColor.green * 0.88f + 0.12f).coerceIn(0f, 1f),
      blue = (fillColor.blue * 0.88f + 0.12f).coerceIn(0f, 1f),
      alpha = fillColor.alpha,
    )
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(50),
    color = shadowColor.copy(alpha = 0.92f),
    border = BorderStroke(1.2.dp, borderColor),
    tonalElevation = 2.dp,
    shadowElevation = 4.dp,
    modifier = modifier.height(height).minimumInteractiveComponentSize(),
  ) {
    Box(
      modifier =
        Modifier.fillMaxHeight()
          .padding(bottom = 2.5.dp)
          .clip(RoundedCornerShape(50))
          .background(Brush.verticalGradient(listOf(topTint, fillColor)))
          .border(0.8.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(50))
          .padding(contentPadding),
      contentAlignment = Alignment.Center,
    ) {
      content()
    }
  }
}

@Composable
fun AnimatedDriverGifPortrait(
  portraitSize: Dp,
  modifier: Modifier = Modifier,
) {
  val cd = stringResource(R.string.cd_driver_portrait)

  Box(
    modifier =
      modifier
        .size(portraitSize)
        .clip(CircleShape)
        .background(CasualNavyDark)
        .border(2.2.dp, SunlitGold.copy(alpha = 0.94f), CircleShape)
        .padding(2.dp)
        .border(1.dp, EspressoInk.copy(alpha = 0.55f), CircleShape)
        .clip(CircleShape)
        .semantics { contentDescription = cd }
        .testTag("driver_gif_portrait"),
    contentAlignment = Alignment.Center,
  ) {
    val context = LocalContext.current
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      val animatedDrawable by
        produceState<Drawable?>(initialValue = null, context) {
          value =
            withContext(Dispatchers.IO) {
              runCatching {
                val source = ImageDecoder.createSource(context.resources, R.raw.van_gogh_driver)
                ImageDecoder.decodeDrawable(source) { decoder, info, _ ->
                  val w = info.size.width.coerceAtLeast(1)
                  val h = info.size.height.coerceAtLeast(1)
                  if (w > 288 || h > 360) {
                    decoder.setTargetSize(288, 360)
                  }
                }
              }.getOrNull()
            }
        }
      AndroidView(
        factory = { ctx ->
          ImageView(ctx).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
          }
        },
        update = { imageView ->
          val d = animatedDrawable
          if (d != null && imageView.tag !== d) {
            imageView.tag = d
            imageView.setImageDrawable(d)
            (d as? AnimatedImageDrawable)?.start()
          }
        },
        onRelease = { imageView ->
          (imageView.drawable as? AnimatedImageDrawable)?.stop()
          imageView.setImageDrawable(null)
          imageView.tag = null
        },
        modifier = Modifier.fillMaxSize().clip(CircleShape),
      )
    } else {
      @Suppress("DEPRECATION")
      val movie by
        produceState<Movie?>(initialValue = null, context) {
          value =
            withContext(Dispatchers.IO) {
              runCatching {
                context.resources.openRawResource(R.raw.van_gogh_driver).use { Movie.decodeStream(it) }
              }.getOrNull()
            }
        }
      val inf = rememberInfiniteTransition(label = "driver_gif_legacy")
      val durMs = (movie?.duration() ?: 0).coerceAtLeast(3000)
      val animMs by
        inf.animateFloat(
          initialValue = 0f,
          targetValue = durMs.toFloat(),
          animationSpec = infiniteRepeatable(tween(durMs, easing = LinearEasing), RepeatMode.Restart),
          label = "gif_frame_ms",
        )
      Canvas(modifier = Modifier.fillMaxSize()) {
        val m = movie ?: return@Canvas
        m.setTime(animMs.toInt() % durMs)
        val mw = m.width().coerceAtLeast(1).toFloat()
        val mh = m.height().coerceAtLeast(1).toFloat()
        val sc = maxOf(size.width / mw, size.height / mh)
        drawIntoCanvas { canvas ->
          canvas.nativeCanvas.save()
          canvas.nativeCanvas.translate((size.width - mw * sc) * 0.5f, (size.height - mh * sc) * 0.5f)
          canvas.nativeCanvas.scale(sc, sc)
          m.draw(canvas.nativeCanvas, 0f, 0f)
          canvas.nativeCanvas.restore()
        }
      }
    }
  }
}

@Composable
fun DriverCameoBadge(
  portraitSize: Dp,
  showLabel: Boolean,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(50),
    color = AtelierCardElevated,
    border = BorderStroke(1.2.dp, AtelierGoldBorder),
    shadowElevation = 4.dp,
    modifier = modifier.testTag("driver_cameo_badge"),
  ) {
    Row(
      modifier =
        Modifier.padding(start = 4.dp, top = 4.dp, bottom = 4.dp, end = if (showLabel) 14.dp else 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      AnimatedDriverGifPortrait(portraitSize = portraitSize)
      if (showLabel) {
        Text(
          text = stringResource(R.string.driver_role_badge),
          fontFamily = NunitoFontFamily,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 12.sp,
          color = CreamPaper,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun SpeedometerDial(
  speedKmh: Int,
  distanceKm: Float,
  dialSize: Dp,
  modifier: Modifier = Modifier,
  speedGearNumber: Int = 1,
) {
  val animatedSpeed by
    animateFloatAsState(
      targetValue = speedKmh.coerceIn(0, 125).toFloat(),
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "speed_needle",
    )
  val cd = stringResource(R.string.cd_speedometer)

  Row(
    verticalAlignment = Alignment.Bottom,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    modifier = modifier.semantics { contentDescription = cd }.testTag("speedometer_dial"),
  ) {
    Box(
      modifier =
        Modifier.size(dialSize)
          .clip(CircleShape)
          .background(TwilightCard.copy(alpha = 0.88f))
          .border(1.5.dp, SunlitGold.copy(alpha = 0.65f), CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
        val strokeW = size.minDimension * 0.085f
        val arcRect = Size(size.width - strokeW, size.height - strokeW)
        val topLeft = Offset(strokeW * 0.5f, strokeW * 0.5f)
        val startAngle = 135f
        val sweepMax = 270f
        val frac = (animatedSpeed / 120f).coerceIn(0f, 1f)

        drawArc(
          color = Color(0x45FFFAE7),
          startAngle = startAngle,
          sweepAngle = sweepMax,
          useCenter = false,
          topLeft = topLeft,
          size = arcRect,
          style = Stroke(width = strokeW, cap = StrokeCap.Round),
        )

        drawArc(
          brush = Brush.sweepGradient(listOf(Color(0xFF4287C9), WarmAmber, SunlitGold, VintageCrimson)),
          startAngle = startAngle,
          sweepAngle = sweepMax * frac,
          useCenter = false,
          topLeft = topLeft,
          size = arcRect,
          style = Stroke(width = strokeW, cap = StrokeCap.Round),
        )

        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val outerR = size.minDimension * 0.45f
        for (i in 0..12) {
          val deg = startAngle + (sweepMax / 12f) * i
          val rad = deg * (PI.toFloat() / 180f)
          val innerR = if (i % 2 == 0) outerR * 0.78f else outerR * 0.86f
          drawLine(
            color = if (i >= 10) VintageCrimson else CreamPaper.copy(alpha = 0.72f),
            start = Offset(cx + cos(rad) * innerR, cy + sin(rad) * innerR),
            end = Offset(cx + cos(rad) * outerR, cy + sin(rad) * outerR),
            strokeWidth = if (i % 2 == 0) 2.2f else 1.2f,
            cap = StrokeCap.Round,
          )
        }

        val needleDeg = startAngle + sweepMax * frac
        val needleRad = needleDeg * (PI.toFloat() / 180f)
        val needleLen = size.minDimension * 0.34f
        drawLine(
          color = VintageCrimson,
          start = Offset(cx, cy),
          end = Offset(cx + cos(needleRad) * needleLen, cy + sin(needleRad) * needleLen),
          strokeWidth = 3.2f,
          cap = StrokeCap.Round,
        )
        drawCircle(color = SunlitGold, radius = 4.2f, center = Offset(cx, cy))
      }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(top = 26.dp),
      ) {
        Text(
          text = speedKmh.toString(),
          fontFamily = NunitoFontFamily,
          fontWeight = FontWeight.ExtraBold,
          fontSize = if (dialSize >= 96.dp) 22.sp else 18.sp,
          color = CreamPaper,
          lineHeight = 22.sp,
        )
        Text(
          text = stringResource(R.string.hud_unit_kmh),
          fontFamily = NunitoFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 10.sp,
          color = SunlitGold,
        )
      }
    }

    Column(
      verticalArrangement = Arrangement.spacedBy(4.dp),
      horizontalAlignment = Alignment.Start,
      modifier = Modifier.padding(bottom = 4.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(50),
        color = CasualNavyDark.copy(alpha = 0.90f),
        border = BorderStroke(1.2.dp, CasualYellow.copy(alpha = 0.72f)),
      ) {
        Text(
          text = stringResource(R.string.hud_gear_format, speedGearNumber.coerceIn(1, 5)),
          fontFamily = NunitoFontFamily,
          fontWeight = FontWeight.Black,
          fontSize = 11.sp,
          color = CasualYellow,
          modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
        )
      }
      Surface(
        shape = RoundedCornerShape(50),
        color = TwilightGlass,
        border = BorderStroke(1.dp, TwilightGlassBorder),
      ) {
        Text(
          text = String.format(Locale.US, "%.2f %s", distanceKm, stringResource(R.string.hud_unit_km)),
          fontFamily = NunitoFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 12.5.sp,
          color = CreamPaper,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
      }
    }
  }
}

@Composable
fun LiveMiniMap(
  carX: Float,
  carZ: Float,
  carAngle: Float,
  landmarks: List<MiniMapLandmark>,
  drops: List<MiniMapDrop>,
  landscape: VanGoghLandscape,
  mapSize: Dp,
  modifier: Modifier = Modifier,
  targetHomeX: Float? = null,
  targetHomeZ: Float? = null,
  parkedCarX: Float? = null,
  parkedCarZ: Float? = null,
  colorZones: List<MiniMapDrop> = emptyList(),
  blackCatDx: Float? = null,
  blackCatDz: Float? = null,
) {
  val cd = stringResource(R.string.cd_mini_map)
  val bgPalette =
    when (landscape) {
      VanGoghLandscape.STARRY_NIGHT -> listOf(Color(0xD90E2346), Color(0xE608142B))
      VanGoghLandscape.SUNFLOWERS -> listOf(Color(0xD91E3A2A), Color(0xE6122434))
      VanGoghLandscape.CAFE_TERRACE -> listOf(Color(0xD91A2546), Color(0xE60D142B))
      VanGoghLandscape.RIVERSIDE_DREAMS -> listOf(Color(0xD915324E), Color(0xE60B1E36))
      VanGoghLandscape.ALMOND_BLOSSOM -> listOf(Color(0xD918484D), Color(0xE6102A36))
      VanGoghLandscape.WHEATFIELD_CROWS -> listOf(Color(0xD93E3016), Color(0xE617223B))
      VanGoghLandscape.AUTUMN_FOREST -> listOf(Color(0xD9452412), Color(0xE622140B))
      VanGoghLandscape.MEDITERRANEAN_VILLAGE -> listOf(Color(0xD9194A60), Color(0xE6102B3D))
      VanGoghLandscape.MOUNTAIN_PASS -> listOf(Color(0xD9243448), Color(0xE6111B29))
      VanGoghLandscape.MONTMARTRE_MILLS -> listOf(Color(0xD93B2A1E), Color(0xE61C1410))
      VanGoghLandscape.LAVENDER_DREAMS -> listOf(Color(0xD9352452), Color(0xE61B1230))
      VanGoghLandscape.SNOW_VILLAGE -> listOf(Color(0xD92A415C), Color(0xE6142336))
    }
  val dropColor =
    Color(
      red = landscape.dropColor[0].coerceIn(0f, 1f),
      green = landscape.dropColor[1].coerceIn(0f, 1f),
      blue = landscape.dropColor[2].coerceIn(0f, 1f),
    )

  Box(
    modifier =
      modifier
        .size(mapSize)
        .clip(CircleShape)
        .background(Brush.radialGradient(bgPalette))
        .border(1.5.dp, SunlitGold.copy(alpha = 0.72f), CircleShape)
        .semantics { contentDescription = cd }
        .testTag("mini_map_radar"),
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val cx = size.width * 0.5f
      val cy = size.height * 0.5f
      val r = size.minDimension * 0.48f
      val worldRange = 92f
      val scale = r / worldRange
      val cosA = cos(carAngle)
      val sinA = sin(carAngle)

      fun toScreen(wx: Float, wz: Float): Offset {
        val dx = wx - carX
        val dz = wz - carZ
        val localRight = dx * cosA - dz * sinA
        val localForward = -dx * sinA - dz * cosA
        return Offset(cx + localRight * scale, cy - localForward * scale)
      }

      val clipCircle = Path().apply {
        addOval(androidx.compose.ui.geometry.Rect(cx - r, cy - r, cx + r, cy + r))
      }

      clipPath(clipCircle) {
        drawCircle(
          color = Color(0x28FFFAE7),
          radius = r * 0.5f,
          center = Offset(cx, cy),
          style = Stroke(width = 1.2f),
        )

        val kX = round((carX - TerrainMath.roadOffsetX(carZ)) / TerrainMath.GRID_X)
        val nsPath = Path()
        for (i in 0..14) {
          val wz = carZ - worldRange + (2f * worldRange * i / 14f)
          val wx = TerrainMath.roadOffsetX(wz) + kX * TerrainMath.GRID_X
          val pt = toScreen(wx, wz)
          if (i == 0) nsPath.moveTo(pt.x, pt.y) else nsPath.lineTo(pt.x, pt.y)
        }
        drawPath(nsPath, color = Color(0xFFD6AC64), style = Stroke(width = 5.2f, cap = StrokeCap.Round))

        val kZ = round((carZ - TerrainMath.roadOffsetZ(carX)) / TerrainMath.GRID_Z)
        val ewPath = Path()
        for (i in 0..14) {
          val wx = carX - worldRange + (2f * worldRange * i / 14f)
          val wz = TerrainMath.roadOffsetZ(wx) + kZ * TerrainMath.GRID_Z
          val pt = toScreen(wx, wz)
          if (i == 0) ewPath.moveTo(pt.x, pt.y) else ewPath.lineTo(pt.x, pt.y)
        }
        drawPath(ewPath, color = Color(0xFFD6AC64), style = Stroke(width = 5.2f, cap = StrokeCap.Round))

        val diagNow = (carX - TerrainMath.roadOffsetX(carZ)) * 0.72f + (carZ - TerrainMath.roadOffsetZ(carX)) * 0.69f
        val mDiag = round(diagNow / 224f) * 224f
        val forkPath = Path()
        for (i in 0..12) {
          val s = -worldRange + (2f * worldRange * i / 12f)
          val bx = carX - 0.69f * s
          val bz = carZ + 0.72f * s
          val err = mDiag - ((bx - TerrainMath.roadOffsetX(bz)) * 0.72f + (bz - TerrainMath.roadOffsetZ(bx)) * 0.69f)
          val wx = bx + err * 0.72f
          val wz = bz + err * 0.69f
          val pt = toScreen(wx, wz)
          if (i == 0) forkPath.moveTo(pt.x, pt.y) else forkPath.lineTo(pt.x, pt.y)
        }
        drawPath(forkPath, color = Color(0xAAECC57A), style = Stroke(width = 3.8f, cap = StrokeCap.Round))

        for (lm in landmarks) {
          val localRight = lm.dx * cosA - lm.dz * sinA
          val localForward = -lm.dx * sinA - lm.dz * cosA
          val px = cx + localRight * scale
          val py = cy - localForward * scale
          val dotColor =
            when (lm.type) {
              StructureType.WINDMILL -> SunlitGold
              StructureType.COTTAGE,
              StructureType.MED_HOUSE,
              StructureType.SNOW_COTTAGE,
              StructureType.BOULEVARD_CAFE -> Color(0xFFFFB24A)
              StructureType.RED_BARN -> VintageCrimson
              StructureType.YELLOW_BARN,
              StructureType.LAVENDER_BARN -> WarmAmber
              StructureType.SILOS,
              StructureType.STONE_ARCH_BRIDGE,
              StructureType.STONE_TUNNEL -> Color(0xFF8CC4F0)
              StructureType.HAY_BALE -> Color(0xFFE7CE68)
              StructureType.AUTUMN_TREE -> Color(0xFFE66A24)
              StructureType.SNOW_PINE -> Color(0xFFD6EEFF)
              StructureType.OLIVE_TREE,
              StructureType.CYPRESS,
              StructureType.STONE_WALL -> Color(0xFF5D9251)
              StructureType.PERSON -> Color(0xFFFFE066)
              StructureType.ANIMAL -> Color(0xFFFFA85C)
            }
          drawCircle(color = EspressoInk, radius = 4.2f, center = Offset(px, py))
          drawCircle(color = dotColor, radius = 2.8f, center = Offset(px, py))
        }

        // Uncollected mission collectibles pinned inside or along radar rim with bright beacon halo
        var nearestTargetLocalX = 0f
        var nearestTargetLocalY = 0f
        var nearestTargetDistSq = Float.MAX_VALUE
        var hasNearestTarget = false

        for (drop in drops) {
          if (drop.taken) continue
          val localRight = drop.dx * cosA - drop.dz * sinA
          val localForward = -drop.dx * sinA - drop.dz * cosA
          val dSq = localRight * localRight + localForward * localForward
          if (dSq < nearestTargetDistSq) {
            nearestTargetDistSq = dSq
            nearestTargetLocalX = localRight
            nearestTargetLocalY = -localForward
            hasNearestTarget = true
          }
          val rawX = localRight * scale
          val rawY = -localForward * scale
          val distPx = kotlin.math.hypot(rawX, rawY)
          val maxRim = r * 0.86f
          val clampedScale = if (distPx > maxRim && distPx > 1e-3f) maxRim / distPx else 1f
          val pt = Offset(cx + rawX * clampedScale, cy + rawY * clampedScale)
          drawCircle(color = SunlitGold.copy(alpha = 0.42f), radius = 8.5f, center = pt)
          drawCircle(color = EspressoInk, radius = 5.6f, center = pt)
          drawCircle(color = dropColor, radius = 4.2f, center = pt)
          drawCircle(color = CreamPaper.copy(alpha = 0.85f), radius = 1.4f, center = Offset(pt.x - 1.1f, pt.y - 1.1f))
        }

        if (targetHomeX != null && targetHomeZ != null) {
          val hdx = targetHomeX - carX
          val hdz = targetHomeZ - carZ
          val localRight = hdx * cosA - hdz * sinA
          val localForward = -hdx * sinA - hdz * cosA
          if (!hasNearestTarget) {
            nearestTargetLocalX = localRight
            nearestTargetLocalY = -localForward
            hasNearestTarget = true
          }
          val rawX = localRight * scale
          val rawY = -localForward * scale
          val distPx = kotlin.math.hypot(rawX, rawY)
          val maxRim = r * 0.84f
          val clampedScale = if (distPx > maxRim && distPx > 1e-3f) maxRim / distPx else 1f
          val hp = Offset(cx + rawX * clampedScale, cy + rawY * clampedScale)
          drawCircle(color = SunlitGold.copy(alpha = 0.38f), radius = 10f, center = hp)
          val diamond = Path().apply {
            moveTo(hp.x, hp.y - 7.5f)
            lineTo(hp.x + 6.5f, hp.y)
            lineTo(hp.x, hp.y + 7.5f)
            lineTo(hp.x - 6.5f, hp.y)
            close()
          }
          drawPath(diamond, color = SunlitGold)
          drawPath(diamond, color = EspressoInk, style = Stroke(width = 1.8f))
        }

        if (parkedCarX != null && parkedCarZ != null) {
          val pdx = parkedCarX - carX
          val pdz = parkedCarZ - carZ
          val localRight = pdx * cosA - pdz * sinA
          val localForward = -pdx * sinA - pdz * cosA
          val rawX = localRight * scale
          val rawY = -localForward * scale
          val distPx = kotlin.math.hypot(rawX, rawY)
          val maxRim = r * 0.85f
          val clampedScale = if (distPx > maxRim && distPx > 1e-3f) maxRim / distPx else 1f
          val cp = Offset(cx + rawX * clampedScale, cy + rawY * clampedScale)
          drawCircle(color = CasualSkyBlue.copy(alpha = 0.36f), radius = 9.0f, center = cp)
          drawRoundRect(
            color = CasualSkyBlue,
            topLeft = Offset(cp.x - 5.2f, cp.y - 3.6f),
            size = Size(10.4f, 7.2f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.4f, 2.4f),
          )
          drawRoundRect(
            color = EspressoInk,
            topLeft = Offset(cp.x - 5.2f, cp.y - 3.6f),
            size = Size(10.4f, 7.2f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.4f, 2.4f),
            style = Stroke(width = 1.6f),
          )
        }

        // Grayscale sketch zones (silver-white ring when unpainted, golden bloom when restored)
        for (zone in colorZones) {
          val localRight = zone.dx * cosA - zone.dz * sinA
          val localForward = -zone.dx * sinA - zone.dz * cosA
          val rawX = localRight * scale
          val rawY = -localForward * scale
          val distPx = kotlin.math.hypot(rawX, rawY)
          val maxRim = r * 0.85f
          val clampedScale = if (distPx > maxRim && distPx > 1e-3f) maxRim / distPx else 1f
          val zp = Offset(cx + rawX * clampedScale, cy + rawY * clampedScale)
          if (!zone.taken) {
            drawCircle(color = Color(0x66ECE6D8), radius = 9.5f, center = zp)
            drawCircle(color = Color(0xFFD8D4C8), radius = 5.4f, center = zp)
            drawCircle(color = EspressoInk, radius = 5.4f, center = zp, style = Stroke(width = 1.7f))
          } else {
            drawCircle(color = SunlitGold.copy(alpha = 0.85f), radius = 4.2f, center = zp)
          }
        }

        // Black Cat companion dot on foot
        if (blackCatDx != null && blackCatDz != null) {
          val localRight = blackCatDx * cosA - blackCatDz * sinA
          val localForward = -blackCatDx * sinA - blackCatDz * cosA
          val rawX = localRight * scale
          val rawY = -localForward * scale
          val distPx = kotlin.math.hypot(rawX, rawY)
          val maxRim = r * 0.86f
          val clampedScale = if (distPx > maxRim && distPx > 1e-3f) maxRim / distPx else 1f
          val catPt = Offset(cx + rawX * clampedScale, cy + rawY * clampedScale)
          drawCircle(color = Color(0xFF8FF5B0).copy(alpha = 0.45f), radius = 6.2f, center = catPt)
          drawCircle(color = Color(0xFF141820), radius = 4.0f, center = catPt)
          drawCircle(color = Color(0xFF8FF5B0), radius = 1.5f, center = catPt)
        }
      }

      // Bright perimeter directional chevron pointing to nearest mission target
      var beaconRight = 0f
      var beaconUp = 0f
      var beaconDistSq = Float.MAX_VALUE
      for (drop in drops) {
        if (drop.taken) continue
        val lr = drop.dx * cosA - drop.dz * sinA
        val lf = -drop.dx * sinA - drop.dz * cosA
        val dSq = lr * lr + lf * lf
        if (dSq < beaconDistSq) {
          beaconDistSq = dSq
          beaconRight = lr
          beaconUp = lf
        }
      }
      if (beaconDistSq == Float.MAX_VALUE && targetHomeX != null && targetHomeZ != null) {
        val hdx = targetHomeX - carX
        val hdz = targetHomeZ - carZ
        beaconRight = hdx * cosA - hdz * sinA
        beaconUp = -hdx * sinA - hdz * cosA
        beaconDistSq = beaconRight * beaconRight + beaconUp * beaconUp
      }
      if (beaconDistSq < Float.MAX_VALUE && beaconDistSq > 1e-3f) {
        val len = kotlin.math.sqrt(beaconDistSq)
        val ux = beaconRight / len
        val uy = -beaconUp / len
        val px = -uy
        val py = ux
        val tip = Offset(cx + ux * (r * 0.99f), cy + uy * (r * 0.99f))
        val base1 = Offset(cx + ux * (r * 0.80f) + px * 5.2f, cy + uy * (r * 0.80f) + py * 5.2f)
        val base2 = Offset(cx + ux * (r * 0.80f) - px * 5.2f, cy + uy * (r * 0.80f) - py * 5.2f)
        val wedge = Path().apply {
          moveTo(tip.x, tip.y)
          lineTo(base1.x, base1.y)
          lineTo(base2.x, base2.y)
          close()
        }
        drawPath(wedge, color = CasualYellow)
        drawPath(wedge, color = EspressoInk, style = Stroke(width = 1.5f))
      }

      val northPos = Offset(cx + sinA * (r * 0.88f), cy - cosA * (r * 0.88f))
      drawCircle(color = SunlitGold, radius = 3.4f, center = northPos)

      val carPath = Path().apply {
        moveTo(cx, cy - 8f)
        lineTo(cx + 6f, cy + 6f)
        lineTo(cx, cy + 3f)
        lineTo(cx - 6f, cy + 6f)
        close()
      }
      drawPath(carPath, color = VintageCrimson)
      drawPath(carPath, color = CreamPaper, style = Stroke(width = 1.4f))
    }
  }
}

@Composable
fun MissionProgressHeader(
  mission: MissionSnapshot,
  isWide: Boolean,
  modifier: Modifier = Modifier,
) {
  val chapter = mission.chapter
  val spec = mission.missionSpec
  val mins = mission.timeRemainingSec / 60
  val secs = mission.timeRemainingSec % 60
  val isPeace = mission.playMode == GamePlayMode.PEACE
  val unitLabel = spec.itemTr
  val progressText =
    when {
      isPeace -> "${mission.collected} / ${mission.goal} $unitLabel · ∞"
      else -> String.format(Locale.US, "%d / %d %s · %d:%02d", mission.collected, mission.goal, unitLabel, mins, secs)
    }
  val progressFraction =
    if (mission.goal > 0) (mission.collected.toFloat() / mission.goal.toFloat()).coerceIn(0f, 1f)
    else 0f
  val animatedFraction by
    animateFloatAsState(targetValue = progressFraction, label = "mission_progress_bar")

  var showNotice by remember { mutableStateOf(false) }
  LaunchedEffect(mission.eventNoticeId) {
    if (mission.eventNoticeId > 0) {
      showNotice = true
      delay(2200L)
      showNotice = false
    }
  }

  Column(
    modifier = modifier,
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = AtelierCardElevated,
      border = BorderStroke(1.2.dp, AtelierGoldBorder),
      shadowElevation = 4.dp,
      modifier = Modifier.widthIn(min = if (isWide) 268.dp else 188.dp, max = 352.dp).testTag("mission_progress_card"),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (!isPeace) {
          BouncingBadgeIcon(
            isStar = progressFraction >= 1f,
            containerColor = if (mission.timeRemainingSec <= 15) CasualOrange else CasualYellow,
            badgeSize = 24.dp,
          )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "${chapter.id + 1}. ${spec.titleTr}",
              fontFamily = NunitoFontFamily,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 12.5.sp,
              color = CasualYellow,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = progressText,
              fontFamily = NunitoFontFamily,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 11.5.sp,
              color = if (!isPeace && mission.timeRemainingSec <= 15) CasualOrange else CasualCream,
              maxLines = 1,
            )
          }

          if (spec.kind == MissionKind.DELIVER) {
            Text(
              text = "Taşınan: ${mission.carryingDeliverables}/2",
              fontFamily = NunitoFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 10.5.sp,
              color = CasualSkyBlue,
              maxLines = 1,
            )
          }

          if (mission.totalZones > 0) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Brush,
                  contentDescription = null,
                  tint = if (mission.restoredZones >= mission.totalZones) CasualMint else SunlitGold,
                  modifier = Modifier.size(12.dp),
                )
                Text(
                  text = stringResource(R.string.hud_canvas_progress, mission.restoredZones, mission.totalZones),
                  fontFamily = NunitoFontFamily,
                  fontWeight = FontWeight.ExtraBold,
                  fontSize = 10.5.sp,
                  color = if (mission.restoredZones >= mission.totalZones) CasualMint else SoftCreamText,
                  maxLines = 1,
                )
              }
              if (mission.nearUnpaintedZone) {
                Text(
                  text = stringResource(R.string.hud_brush_hint_foot),
                  fontFamily = NunitoFontFamily,
                  fontWeight = FontWeight.Black,
                  fontSize = 10.sp,
                  color = CasualYellow,
                  maxLines = 1,
                )
              }
            }
          }

          Box(
            modifier =
              Modifier.fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(50))
                .background(CasualNavyDark)
                .border(1.5.dp, CasualOutline, RoundedCornerShape(50))
          ) {
            Box(
              modifier =
                Modifier.fillMaxWidth(animatedFraction)
                  .height(10.dp)
                  .clip(RoundedCornerShape(50))
                  .background(CasualYellow)
            )
          }

          if (spec.kind == MissionKind.PHOTO && (mission.insidePhotoSpot || mission.photoHoldProgress > 0f)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = CasualMint, modifier = Modifier.size(13.dp))
              Box(
                modifier =
                  Modifier.weight(1f)
                    .height(7.dp)
                    .clip(RoundedCornerShape(50))
                    .background(CasualNavyDark)
                    .border(1.dp, CasualOutline, RoundedCornerShape(50))
              ) {
                Box(
                  modifier =
                    Modifier.fillMaxWidth(mission.photoHoldProgress.coerceIn(0f, 1f))
                      .height(7.dp)
                      .clip(RoundedCornerShape(50))
                      .background(CasualMint)
                )
              }
            }
          }
        }

        if (mission.hasTarget) {
          val deg = -mission.nearestBearingRad * (180f / PI.toFloat())
          val cdArrow = stringResource(R.string.cd_mission_arrow)
          Box(
            modifier =
              Modifier.size(34.dp)
                .clip(CircleShape)
                .background(CasualSkyBlue)
                .border(2.dp, CasualOutline, CircleShape)
                .semantics { contentDescription = cdArrow }
                .testTag("mission_compass_arrow"),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Navigation,
              contentDescription = null,
              tint = CasualOutline,
              modifier = Modifier.size(19.dp).rotate(deg),
            )
          }
        }
      }
    }

    AnimatedVisibility(visible = showNotice, enter = fadeIn(), exit = fadeOut()) {
      val noticeBg = if (mission.lastEventWasPenalty) CasualOrange else CasualMint
      val noticeText =
        when {
          mission.lastEventWasPenalty -> stringResource(R.string.mission_crow_penalty)
          mission.lastEventText.isNotBlank() -> mission.lastEventText
          else -> stringResource(R.string.mission_bonus_time, mission.lastEventBonusSec)
        }
      Surface(
        shape = RoundedCornerShape(50),
        color = noticeBg,
        border = BorderStroke(2.5.dp, CasualOutline),
        modifier = Modifier.testTag("mission_event_notice"),
      ) {
        Text(
          text = noticeText,
          fontFamily = NunitoFontFamily,
          fontWeight = FontWeight.Black,
          fontSize = 12.5.sp,
          color = CasualOutline,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
        )
      }
    }
  }
}

@Composable
fun MissionBannerOverlay(
  mission: MissionSnapshot,
  onConfirm: () -> Unit,
  modifier: Modifier = Modifier,
  onOpenInfoCard: (() -> Unit)? = null,
) {
  val chapter = mission.chapter
  val spec = mission.missionSpec
  val entries = VanGoghLandscape.entries
  val nextChapter = entries[(chapter.ordinal + 1) % entries.size]

  val title: String
  val body: String
  val buttonText: String
  val accentColor: Color
  val shadowColor: Color
  when (mission.mode) {
    MissionMode.INTRO -> {
      title = "${chapter.id + 1}. ${chapter.paintingTitle} · ${spec.titleTr}"
      body = spec.descTr
      buttonText = stringResource(R.string.mission_start_btn)
      accentColor = CasualYellow
      shadowColor = CasualYellowShadow
    }
    MissionMode.WON -> {
      title = stringResource(R.string.mission_won_title)
      body = "${chapter.storyTextTr}\n\n${stringResource(chapter.factRes)}"
      buttonText =
        if (mission.missionIndex + 1 < chapter.missions.size) {
          "Sonraki Görev: ${chapter.missions[mission.missionIndex + 1].titleTr}"
        } else if (chapter.ordinal + 1 < entries.size) {
          stringResource(R.string.mission_won_next, nextChapter.paintingTitle)
        } else {
          stringResource(R.string.mission_won_all)
        }
      accentColor = CasualMint
      shadowColor = CasualMintShadow
    }
    MissionMode.LOST -> {
      title = stringResource(R.string.mission_lost_title)
      body = stringResource(R.string.mission_lost_desc)
      buttonText = stringResource(R.string.mission_lost_btn)
      accentColor = CasualOrange
      shadowColor = CasualOrangeShadow
    }
    MissionMode.PLAY -> return
  }

  Box(
    modifier = modifier.fillMaxSize().padding(20.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      onClick = onConfirm,
      shape = RoundedCornerShape(28.dp),
      color = AtelierCardElevated,
      border = BorderStroke(1.5.dp, AtelierGoldBorder),
      shadowElevation = 12.dp,
      modifier =
        Modifier.fillMaxWidth()
          .widthIn(max = 440.dp)
          .testTag("mission_banner_card"),
    ) {
      Column(
        modifier =
          Modifier.background(Brush.verticalGradient(listOf(Color(0xF215284A), Color(0xF70A162C))))
            .padding(horizontal = 22.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (mission.mode != MissionMode.LOST) {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .height(112.dp)
                .clip(RoundedCornerShape(18.dp))
                .border(1.5.dp, AtelierGoldBorder, RoundedCornerShape(18.dp))
          ) {
            PaintingAssetImage(
              assetKey = chapter.key,
              contentDescription = chapter.paintingTitle,
              paletteHex = chapter.paletteHex,
              modifier = Modifier.fillMaxSize(),
            )
          }
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          BouncingBadgeIcon(
            isStar = mission.mode != MissionMode.LOST,
            containerColor = accentColor,
            badgeSize = 26.dp,
          )
          Text(
            text = title,
            fontFamily = NunitoFontFamily,
            fontWeight = FontWeight.Black,
            fontSize = 18.sp,
            color = accentColor,
            textAlign = TextAlign.Center,
          )
        }
        if (mission.mode == MissionMode.WON) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
              for (starIdx in 1..3) {
                val earned = starIdx <= mission.earnedStars
                Icon(
                  imageVector = Icons.Rounded.Star,
                  contentDescription = null,
                  tint = if (earned) SunlitGold else Color(0x55A7B8D6),
                  modifier = Modifier.size(22.dp),
                )
              }
            }
            if (mission.brushScore > 0) {
              Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xCC0A162C),
                border = BorderStroke(1.dp, AtelierGoldBorder),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(Icons.Rounded.Brush, contentDescription = null, tint = SunlitGold, modifier = Modifier.size(13.dp))
                  Text(
                    text = "+${mission.brushScore}",
                    fontFamily = NunitoFontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.5.sp,
                    color = SunlitGold,
                  )
                }
              }
            }
          }
        }
        Text(
          text = body,
          fontFamily = NunitoFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 13.5.sp,
          color = CreamPaper,
          textAlign = TextAlign.Center,
          lineHeight = 19.sp,
        )
        Row(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (onOpenInfoCard != null && mission.mode != MissionMode.LOST) {
            CasualPillButton(
              onClick = onOpenInfoCard,
              fillColor = AtelierSkySoft,
              shadowColor = CasualSkyDark,
              contentColor = CasualOutline,
              height = 50.dp,
              contentPadding = PaddingValues(horizontal = 14.dp),
              modifier = Modifier.testTag("banner_info_card_button"),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = CasualOutline, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.hud_info_card), fontFamily = NunitoFontFamily, fontWeight = FontWeight.Black, fontSize = 12.5.sp, color = CasualOutline)
              }
            }
          }
          CasualPillButton(
            onClick = onConfirm,
            fillColor = accentColor,
            shadowColor = shadowColor,
            contentColor = CasualOutline,
            height = 50.dp,
            contentPadding = PaddingValues(horizontal = 24.dp),
            modifier = Modifier.testTag("mission_confirm_button"),
          ) {
            Text(
              text = buttonText,
              fontFamily = NunitoFontFamily,
              fontWeight = FontWeight.Black,
              fontSize = 14.sp,
              color = CasualOutline,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
fun WeatherMenuTriggerButton(
  weatherAtmosphere: WeatherAtmosphere,
  isExpanded: Boolean,
  compact: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val accentTint =
    when (weatherAtmosphere) {
      WeatherAtmosphere.GOLDEN_SUNLIGHT -> SunlitGold
      WeatherAtmosphere.STARRY_RAIN -> AtelierSkySoft
      WeatherAtmosphere.MISTY_FOG -> CreamPaper
    }
  val icon =
    when (weatherAtmosphere) {
      WeatherAtmosphere.GOLDEN_SUNLIGHT -> Icons.Rounded.WbSunny
      WeatherAtmosphere.STARRY_RAIN -> Icons.Outlined.WaterDrop
      WeatherAtmosphere.MISTY_FOG -> Icons.Rounded.Cloud
    }
  val cd = stringResource(R.string.cd_weather_menu)

  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(50),
    color = if (isExpanded) SunlitGold else AtelierCardElevated,
    border = BorderStroke(1.2.dp, if (isExpanded) SunlitGold else AtelierGoldBorder),
    shadowElevation = 4.dp,
    modifier = modifier.height(48.dp).minimumInteractiveComponentSize().semantics { contentDescription = cd }.testTag("weather_menu_button"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = if (compact) 12.dp else 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (isExpanded) CasualOutline else accentTint,
        modifier = Modifier.size(18.dp),
      )
      if (!compact) {
        Text(
          text = stringResource(weatherAtmosphere.labelRes),
          fontFamily = NunitoFontFamily,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 12.sp,
          color = if (isExpanded) CasualOutline else CreamPaper,
          maxLines = 1,
        )
      }
      Icon(
        imageVector = Icons.Rounded.ExpandMore,
        contentDescription = null,
        tint = if (isExpanded) CasualOutline else SoftCreamText,
        modifier = Modifier.size(16.dp).rotate(if (isExpanded) 180f else 0f),
      )
    }
  }
}

@Composable
fun WeatherDropdownCard(
  selectedWeather: WeatherAtmosphere,
  onSelectWeather: (WeatherAtmosphere) -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(22.dp),
    color = AtelierCardElevated,
    border = BorderStroke(1.3.dp, AtelierGoldBorder),
    shadowElevation = 10.dp,
    modifier = modifier.widthIn(min = 204.dp, max = 238.dp).testTag("weather_dropdown_menu"),
  ) {
    Column(
      modifier = Modifier.padding(8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      WeatherOptionPill(
        weather = WeatherAtmosphere.GOLDEN_SUNLIGHT,
        icon = Icons.Rounded.WbSunny,
        selected = selectedWeather == WeatherAtmosphere.GOLDEN_SUNLIGHT,
        testTag = "weather_opt_sun",
        onClick = { onSelectWeather(WeatherAtmosphere.GOLDEN_SUNLIGHT) },
      )
      WeatherOptionPill(
        weather = WeatherAtmosphere.STARRY_RAIN,
        icon = Icons.Outlined.WaterDrop,
        selected = selectedWeather == WeatherAtmosphere.STARRY_RAIN,
        testTag = "weather_opt_rain",
        onClick = { onSelectWeather(WeatherAtmosphere.STARRY_RAIN) },
      )
      WeatherOptionPill(
        weather = WeatherAtmosphere.MISTY_FOG,
        icon = Icons.Rounded.Cloud,
        selected = selectedWeather == WeatherAtmosphere.MISTY_FOG,
        testTag = "weather_opt_mist",
        onClick = { onSelectWeather(WeatherAtmosphere.MISTY_FOG) },
      )
    }
  }
}

@Composable
private fun WeatherOptionPill(
  weather: WeatherAtmosphere,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  selected: Boolean,
  testTag: String,
  onClick: () -> Unit,
) {
  val label = stringResource(weather.labelRes)
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    color = if (selected) SunlitGold else AtelierCardBg,
    border = BorderStroke(1.dp, if (selected) SunlitGold else AtelierSubtleBorder),
    modifier = Modifier.fillMaxWidth().height(48.dp).minimumInteractiveComponentSize().semantics { contentDescription = label }.testTag(testTag),
  ) {
    Row(
      modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = if (selected) CasualOutline else SunlitGold,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = label,
        fontFamily = NunitoFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 12.5.sp,
        color = if (selected) CasualOutline else CreamPaper,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
fun VintageRadioBar(
  isPlaying: Boolean,
  station: RadioStation,
  isWide: Boolean,
  onTogglePlay: () -> Unit,
  onNextStation: () -> Unit,
  modifier: Modifier = Modifier,
  aiComposerState: AiComposerState = AiComposerState.Idle,
  onComposeAiMusic: (() -> Unit)? = null,
) {
  val inf = rememberInfiniteTransition(label = "radio_vu")
  val vuPhase by
    inf.animateFloat(
      initialValue = 0f,
      targetValue = 6.283185f,
      animationSpec = infiniteRepeatable(tween(950, easing = LinearEasing), RepeatMode.Restart),
      label = "vu_phase",
    )

  val headlineText =
    when {
      aiComposerState is AiComposerState.Composing -> stringResource(R.string.ai_composing_hint)
      station == RadioStation.AI_COMPOSER && aiComposerState is AiComposerState.Ready -> aiComposerState.score.title
      aiComposerState is AiComposerState.Error -> aiComposerState.message
      else -> stringResource(station.nameRes)
    }
  val subtitleText =
    when {
      station == RadioStation.AI_COMPOSER && aiComposerState is AiComposerState.Ready -> aiComposerState.score.moodTr
      else -> stringResource(R.string.radio_title)
    }

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = AtelierCardBg,
    border = BorderStroke(1.2.dp, AtelierSubtleBorder),
    modifier = modifier.height(if (isWide) 58.dp else 54.dp).testTag("vintage_radio_bar"),
  ) {
    Row(
      modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Surface(
        onClick = onTogglePlay,
        shape = CircleShape,
        color = if (isPlaying) SunlitGold else AtelierCardElevated,
        border = BorderStroke(1.2.dp, if (isPlaying) SunlitGold else AtelierGoldBorder),
        modifier = Modifier.size(48.dp).minimumInteractiveComponentSize().testTag("radio_play_button"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = stringResource(R.string.cd_radio_toggle),
            tint = if (isPlaying) CasualOutline else CreamPaper,
            modifier = Modifier.size(22.dp),
          )
        }
      }

      Surface(
        onClick = onTogglePlay,
        shape = RoundedCornerShape(12.dp),
        color = if (isPlaying) Color(0xCC1E180E) else Color(0x990B1528),
        border = BorderStroke(1.dp, if (isPlaying) AtelierGoldBorder else AtelierSubtleBorder),
        modifier = Modifier.weight(1f).height(48.dp).minimumInteractiveComponentSize().testTag("radio_dial_window"),
      ) {
        Row(
          modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = if (isPlaying) Icons.Rounded.MusicNote else Icons.Rounded.Radio,
            contentDescription = null,
            tint = if (isPlaying) SunlitGold else SoftCreamText.copy(alpha = 0.72f),
            modifier = Modifier.size(16.dp),
          )

          Text(
            text = station.freqLabel,
            fontFamily = NunitoFontFamily,
            fontWeight = FontWeight.Black,
            fontSize = 11.sp,
            color = if (isPlaying) SunlitGold else Color(0xFFBFA879),
            maxLines = 1,
          )

          Box(
            modifier =
              Modifier.width(1.dp)
                .height(18.dp)
                .background(if (isPlaying) AtelierGoldBorder else Color(0x44C8A35A))
          )

          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text(
              text = headlineText,
              fontFamily = NunitoFontFamily,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 11.5.sp,
              color =
                when {
                  aiComposerState is AiComposerState.Error -> CasualOrange
                  isPlaying -> CreamPaper
                  else -> SoftCreamText.copy(alpha = 0.85f)
                },
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (isWide) {
              Text(
                text = subtitleText,
                fontFamily = NunitoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.5.sp,
                color = AtelierSkySoft.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          Row(
            horizontalArrangement = Arrangement.spacedBy(2.5.dp),
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.height(16.dp),
          ) {
            for (bar in 0..3) {
              val hFrac =
                if (isPlaying) {
                  0.28f + 0.68f * kotlin.math.abs(kotlin.math.sin(vuPhase + bar * 1.15f))
                } else {
                  0.18f
                }
              Box(
                modifier =
                  Modifier.width(3.5.dp)
                    .height((15f * hFrac).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (isPlaying) SunlitGold else Color(0x44C8A35A))
              )
            }
          }
        }
      }

      if (onComposeAiMusic != null) {
        val isComposing = aiComposerState is AiComposerState.Composing
        val cdAi = stringResource(R.string.cd_ai_compose)
        CasualPillButton(
          onClick = { if (!isComposing) onComposeAiMusic() },
          fillColor = if (station == RadioStation.AI_COMPOSER) AtelierMintGlow else SunlitGold,
          shadowColor = if (station == RadioStation.AI_COMPOSER) CasualMintShadow else CasualYellowShadow,
          contentColor = CasualOutline,
          height = 48.dp,
          contentPadding = PaddingValues(horizontal = 10.dp),
          modifier = Modifier.semantics { contentDescription = cdAi }.testTag("radio_ai_compose_button"),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            if (isComposing) {
              CircularProgressIndicator(
                color = CasualOutline,
                strokeWidth = 2.dp,
                modifier = Modifier.size(16.dp),
              )
            } else {
              Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = CasualOutline,
                modifier = Modifier.size(16.dp),
              )
            }
            Text(
              text = stringResource(R.string.ai_compose_btn),
              fontFamily = NunitoFontFamily,
              fontWeight = FontWeight.Black,
              fontSize = 11.sp,
              color = CasualOutline,
              maxLines = 1,
            )
          }
        }
      }

      Surface(
        onClick = onNextStation,
        shape = RoundedCornerShape(50),
        color = AtelierCardElevated,
        border = BorderStroke(1.2.dp, AtelierSubtleBorder),
        modifier = Modifier.height(48.dp).minimumInteractiveComponentSize().testTag("radio_next_button"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = if (isWide) 12.dp else 11.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.SkipNext,
            contentDescription = stringResource(R.string.cd_radio_next),
            tint = CreamPaper,
            modifier = Modifier.size(18.dp),
          )
          if (isWide) {
            Text(
              text = stringResource(R.string.radio_next_station),
              fontFamily = NunitoFontFamily,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 11.5.sp,
              color = CreamPaper,
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}
