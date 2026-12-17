package com.example.ui

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MailOutline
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.MissionSnapshot
import com.example.game.VanGoghLandscape
import com.example.ui.theme.AtelierCardBg
import com.example.ui.theme.AtelierCardElevated
import com.example.ui.theme.AtelierGoldBorder
import com.example.ui.theme.AtelierSoftOutline
import com.example.ui.theme.AtelierSubtleBorder
import com.example.ui.theme.CasualOutline
import com.example.ui.theme.CasualYellow
import com.example.ui.theme.CasualYellowShadow
import com.example.ui.theme.CreamPaper
import com.example.ui.theme.NunitoFontFamily
import com.example.ui.theme.SoftCreamText
import com.example.ui.theme.SunlitGold
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun PaintingAssetImage(
  assetKey: String,
  contentDescription: String?,
  modifier: Modifier = Modifier,
  paletteHex: List<Long> = listOf(0xFF1C4482, 0xFFFAD144, 0xFF7BB8B4),
  contentScale: ContentScale = ContentScale.Crop,
  isPortrait: Boolean = false,
) {
  val context = LocalContext.current
  val bitmapState by
    produceState<ImageBitmap?>(initialValue = null, assetKey, isPortrait) {
      value =
        withContext(Dispatchers.IO) {
          runCatching {
            val path = if (isPortrait) "vincent_portre.jpg" else "paintings/$assetKey.jpg"
            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
            context.assets.open(path).use { stream ->
              BitmapFactory.decodeStream(stream, null, opts)?.asImageBitmap()
            }
          }.getOrNull()
        }
    }

  val img = bitmapState
  if (img != null) {
    Image(
      bitmap = img,
      contentDescription = contentDescription,
      contentScale = contentScale,
      modifier = modifier,
    )
  } else {
    val c0 = Color(paletteHex.getOrElse(0) { 0xFF1C4482 })
    val c1 = Color(paletteHex.getOrElse(1) { 0xFFFAD144 })
    val c2 = Color(paletteHex.getOrElse(2) { 0xFF7BB8B4 })
    Canvas(modifier = modifier) {
      drawRect(Brush.linearGradient(listOf(c0, c2, c1)))
      val w = size.width
      val h = size.height
      for (i in 0..5) {
        val py = h * (0.15f + i * 0.14f)
        val p = Path().apply {
          moveTo(0f, py)
          quadraticTo(w * 0.5f, py - 14f, w, py + 6f)
        }
        drawPath(
          path = p,
          color = if (i % 2 == 0) c1.copy(alpha = 0.45f) else c0.copy(alpha = 0.35f),
          style = Stroke(width = 8f, cap = StrokeCap.Round),
        )
      }
      drawCircle(color = c1.copy(alpha = 0.72f), radius = w * 0.12f, center = Offset(w * 0.76f, h * 0.28f))
    }
  }
}

@Composable
fun PaintingInfoModal(
  landscape: VanGoghLandscape,
  onClose: () -> Unit,
) {
  val scrimInteraction = remember { MutableInteractionSource() }
  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(Color(0xA6081224))
        .clickable(interactionSource = scrimInteraction, indication = null, onClick = onClose)
        .padding(18.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(26.dp),
      color = AtelierCardElevated,
      border = BorderStroke(1.3.dp, AtelierGoldBorder),
      modifier =
        Modifier.fillMaxWidth()
          .widthIn(max = 460.dp)
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
          )
          .testTag("painting_info_modal"),
    ) {
      Column(
        modifier =
          Modifier.verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = landscape.paintingTitle,
              fontFamily = NunitoFontFamily,
              fontWeight = FontWeight.Black,
              fontSize = 19.sp,
              color = SunlitGold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "${landscape.origTitle} · ${landscape.paintingDate}",
              fontFamily = NunitoFontFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 12.sp,
              fontStyle = FontStyle.Italic,
              color = SoftCreamText,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Surface(
            onClick = onClose,
            shape = CircleShape,
            color = AtelierCardBg,
            border = BorderStroke(1.dp, AtelierSubtleBorder),
            modifier = Modifier.size(48.dp).minimumInteractiveComponentSize().testTag("info_card_close"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.bible_close), tint = CreamPaper)
            }
          }
        }

        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(174.dp)
              .clip(RoundedCornerShape(16.dp))
              .border(1.3.dp, AtelierGoldBorder, RoundedCornerShape(16.dp))
        ) {
          PaintingAssetImage(
            assetKey = landscape.key,
            contentDescription = landscape.paintingTitle,
            paletteHex = landscape.paletteHex,
            modifier = Modifier.fillMaxSize(),
          )
          Surface(
            shape = RoundedCornerShape(50),
            color = Color(0xCC0D182E),
            border = BorderStroke(1.dp, AtelierSubtleBorder),
            modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
          ) {
            Text(
              text = landscape.museumWhere,
              fontFamily = NunitoFontFamily,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 11.sp,
              color = SunlitGold,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Palet:",
            fontFamily = NunitoFontFamily,
            fontWeight = FontWeight.Black,
            fontSize = 12.sp,
            color = CreamPaper,
          )
          landscape.paletteHex.forEach { hex ->
            Box(
              modifier =
                Modifier.size(24.dp)
                  .clip(CircleShape)
                  .background(Color(hex))
                  .border(1.2.dp, AtelierSubtleBorder, CircleShape)
            )
          }
        }

        Text(
          text = landscape.storyTextTr,
          fontFamily = NunitoFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 13.5.sp,
          color = SunlitGold,
          lineHeight = 19.sp,
        )

        Text(
          text = stringResource(landscape.factRes),
          fontFamily = NunitoFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 13.sp,
          color = CreamPaper,
          lineHeight = 19.sp,
        )

        Spacer(modifier = Modifier.height(2.dp))
        CasualPillButton(
          onClick = onClose,
          fillColor = CasualYellow,
          shadowColor = CasualYellowShadow,
          contentColor = CasualOutline,
          height = 48.dp,
          contentPadding = PaddingValues(horizontal = 24.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = stringResource(R.string.bible_close),
            fontFamily = NunitoFontFamily,
            fontWeight = FontWeight.Black,
            fontSize = 14.sp,
            color = CasualOutline,
          )
        }
      }
    }
  }
}

@Composable
fun FloatingToastNotices(
  mission: MissionSnapshot,
  modifier: Modifier = Modifier,
) {
  var showLetter by remember { mutableStateOf(false) }
  var showSurprise by remember { mutableStateOf(false) }

  LaunchedEffect(mission.letterNoticeId) {
    if (mission.letterNoticeId > 0 && mission.activeLetterText.isNotEmpty()) {
      showLetter = true
      delay(4600L)
      showLetter = false
    }
  }

  LaunchedEffect(mission.surpriseNoticeId) {
    if (mission.surpriseNoticeId > 0 && mission.activeSurpriseText.isNotEmpty()) {
      showSurprise = true
      delay(3000L)
      showSurprise = false
    }
  }

  Column(
    modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    AnimatedVisibility(visible = showLetter, enter = fadeIn(), exit = fadeOut()) {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = AtelierCardElevated,
        border = BorderStroke(1.2.dp, AtelierGoldBorder),
        modifier = Modifier.widthIn(max = 420.dp).testTag("vincent_letter_toast"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(Icons.Rounded.MailOutline, contentDescription = null, tint = SunlitGold, modifier = Modifier.size(22.dp))
          Text(
            text = "“${mission.activeLetterText}” — Vincent",
            fontFamily = NunitoFontFamily,
            fontWeight = FontWeight.Bold,
            fontStyle = FontStyle.Italic,
            fontSize = 12.5.sp,
            color = CreamPaper,
            textAlign = TextAlign.Start,
            lineHeight = 16.sp,
          )
        }
      }
    }

    AnimatedVisibility(visible = showSurprise, enter = fadeIn(), exit = fadeOut()) {
      Surface(
        shape = RoundedCornerShape(50),
        color = CasualYellow,
        border = BorderStroke(1.2.dp, AtelierSoftOutline),
        modifier = Modifier.testTag("roadside_surprise_toast"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = CasualOutline, modifier = Modifier.size(16.dp))
          Text(
            text = mission.activeSurpriseText,
            fontFamily = NunitoFontFamily,
            fontWeight = FontWeight.Black,
            fontSize = 12.sp,
            color = CasualOutline,
          )
        }
      }
    }
  }
}
