package com.example.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.QualityPreset
import com.example.game.SavedPhotoEntry
import com.example.game.VanGoghLandscape
import com.example.ui.theme.AtelierCardBg
import com.example.ui.theme.AtelierCardElevated
import com.example.ui.theme.AtelierGoldBorder
import com.example.ui.theme.AtelierMintGlow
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
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun StoryChaptersPanel(
  completedMissionIds: Set<String>,
  onPlayChapter: (VanGoghLandscape) -> Unit,
  onOpenInfo: (VanGoghLandscape) -> Unit,
) {
  val ordered = remember { VanGoghLandscape.entries.sortedBy { it.storyChapter } }
  LazyColumn(
    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
    modifier = Modifier.fillMaxSize().testTag("story_chapters_list"),
  ) {
    item {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = AtelierCardElevated,
        border = BorderStroke(1.3.dp, AtelierGoldBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          PaintingAssetImage(
            assetKey = "vincent_portre",
            contentDescription = stringResource(R.string.driver_name),
            isPortrait = true,
            modifier = Modifier.size(64.dp).clip(CircleShape).border(1.8.dp, SunlitGold, CircleShape),
          )
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
              text = "Vincent Van Gogh · 12 Bölümlük Yolculuk",
              fontFamily = NunitoFontFamily,
              fontWeight = FontWeight.Black,
              fontSize = 14.5.sp,
              color = SunlitGold,
            )
            Text(
              text = "Brabant’tan Paris’e, Arles’tan Auvers-sur-Oise’a uzanan mektupları ve tabloları sürüşle keşfet.",
              fontFamily = NunitoFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 12.sp,
              color = SoftCreamText,
            )
          }
        }
      }
    }

    items(ordered, key = { it.id }) { chapter ->
      val starsEarned = (0..2).count { idx -> "${chapter.key}_$idx" in completedMissionIds }
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = AtelierCardBg,
        border = BorderStroke(1.dp, if (starsEarned > 0) AtelierGoldBorder else AtelierSubtleBorder),
        modifier = Modifier.fillMaxWidth().testTag("story_card_${chapter.key}"),
      ) {
        Row(
          modifier = Modifier.padding(12.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          PaintingAssetImage(
            assetKey = chapter.key,
            contentDescription = chapter.paintingTitle,
            paletteHex = chapter.paletteHex,
            modifier = Modifier.size(74.dp).clip(RoundedCornerShape(14.dp)).border(1.2.dp, AtelierGoldBorder, RoundedCornerShape(14.dp)),
          )
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "${chapter.storyChapter}. ${chapter.paintingTitle}",
                fontFamily = NunitoFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = 14.sp,
                color = CreamPaper,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                for (s in 0..2) {
                  Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = if (s < starsEarned) SunlitGold else Color(0x38FFFFFF),
                    modifier = Modifier.size(15.dp),
                  )
                }
              }
            }
            Text(
              text = chapter.storyTextTr,
              fontFamily = NunitoFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = 12.sp,
              color = SoftCreamText,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              CasualPillButton(
                onClick = { onPlayChapter(chapter) },
                fillColor = CasualYellow,
                shadowColor = CasualYellowShadow,
                contentColor = CasualOutline,
                height = 48.dp,
                contentPadding = PaddingValues(horizontal = 16.dp),
              ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                  Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = CasualOutline, modifier = Modifier.size(16.dp))
                  Text("Sür", fontFamily = NunitoFontFamily, fontWeight = FontWeight.Black, fontSize = 12.5.sp, color = CasualOutline)
                }
              }
              CasualPillButton(
                onClick = { onOpenInfo(chapter) },
                fillColor = AtelierCardElevated,
                shadowColor = AtelierSoftOutline,
                contentColor = CreamPaper,
                borderColor = AtelierSubtleBorder,
                height = 48.dp,
                contentPadding = PaddingValues(horizontal = 12.dp),
              ) {
                Icon(Icons.Rounded.Info, contentDescription = stringResource(R.string.hud_info_card), tint = AtelierSkySoft, modifier = Modifier.size(18.dp))
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun GalleryPanel(
  unlockedPaintings: Set<String>,
  savedPhotos: List<SavedPhotoEntry>,
  onOpenInfo: (VanGoghLandscape) -> Unit,
  onDeletePhoto: (String) -> Unit,
) {
  var subTab by remember { mutableStateOf(0) } // 0: Paintings, 1: Photos
  var lightboxPhoto by remember { mutableStateOf<SavedPhotoEntry?>(null) }

  Box(modifier = Modifier.fillMaxSize()) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val paintingsSelected = subTab == 0
        CasualPillButton(
          onClick = { subTab = 0 },
          fillColor = if (paintingsSelected) CasualYellow else AtelierCardElevated,
          shadowColor = if (paintingsSelected) CasualYellowShadow else AtelierSoftOutline,
          contentColor = if (paintingsSelected) CasualOutline else CreamPaper,
          borderColor = if (paintingsSelected) CasualYellowShadow else AtelierSubtleBorder,
          height = 48.dp,
          modifier = Modifier.weight(1f).testTag("gallery_tab_paintings"),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(
              Icons.Rounded.AutoStories,
              contentDescription = null,
              tint = if (paintingsSelected) CasualOutline else AtelierSkySoft,
              modifier = Modifier.size(17.dp),
            )
            Text(
              "Tablolar (${unlockedPaintings.size}/12)",
              fontFamily = NunitoFontFamily,
              fontWeight = FontWeight.Black,
              fontSize = 12.sp,
              color = if (paintingsSelected) CasualOutline else CreamPaper,
            )
          }
        }
        val photosSelected = subTab == 1
        CasualPillButton(
          onClick = { subTab = 1 },
          fillColor = if (photosSelected) CasualYellow else AtelierCardElevated,
          shadowColor = if (photosSelected) CasualYellowShadow else AtelierSoftOutline,
          contentColor = if (photosSelected) CasualOutline else CreamPaper,
          borderColor = if (photosSelected) CasualYellowShadow else AtelierSubtleBorder,
          height = 48.dp,
          modifier = Modifier.weight(1f).testTag("gallery_tab_photos"),
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(
              Icons.Rounded.PhotoLibrary,
              contentDescription = null,
              tint = if (photosSelected) CasualOutline else AtelierSkySoft,
              modifier = Modifier.size(17.dp),
            )
            Text(
              "Fotoğraflarım (${savedPhotos.size})",
              fontFamily = NunitoFontFamily,
              fontWeight = FontWeight.Black,
              fontSize = 12.sp,
              color = if (photosSelected) CasualOutline else CreamPaper,
            )
          }
        }
      }

      if (subTab == 0) {
        LazyColumn(
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          items(VanGoghLandscape.entries, key = { it.key }) { item ->
            val unlocked = item.key in unlockedPaintings
            Surface(
              onClick = { onOpenInfo(item) },
              shape = RoundedCornerShape(18.dp),
              color = if (unlocked) AtelierCardElevated else AtelierCardBg,
              border = BorderStroke(if (unlocked) 1.3.dp else 1.dp, if (unlocked) AtelierGoldBorder else AtelierSubtleBorder),
              modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
            ) {
              Row(
                modifier = Modifier.padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(modifier = Modifier.size(72.dp).clip(RoundedCornerShape(12.dp)).border(1.2.dp, AtelierGoldBorder, RoundedCornerShape(12.dp))) {
                  PaintingAssetImage(
                    assetKey = item.key,
                    contentDescription = item.paintingTitle,
                    paletteHex = item.paletteHex,
                    modifier = Modifier.fillMaxSize(),
                  )
                  if (!unlocked) {
                    Box(modifier = Modifier.fillMaxSize().background(Color(0x990A1324)), contentAlignment = Alignment.Center) {
                      Icon(Icons.Rounded.Lock, contentDescription = "Kilitli", tint = CreamPaper, modifier = Modifier.size(22.dp))
                    }
                  }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(item.paintingTitle, fontFamily = NunitoFontFamily, fontWeight = FontWeight.Black, fontSize = 14.sp, color = SunlitGold)
                  Text(item.paintingDate, fontFamily = NunitoFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = CreamPaper)
                  Text(item.museumWhere, fontFamily = NunitoFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = AtelierSkySoft)
                }
                Icon(Icons.Rounded.Info, contentDescription = stringResource(R.string.hud_info_card), tint = SunlitGold)
              }
            }
          }
        }
      } else {
        if (savedPhotos.isEmpty()) {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = SunlitGold, modifier = Modifier.size(40.dp))
              Text(
                text = "Henüz fotoğraf çekilmedi.\nSürüşte 'Foto' tuşuna dokun!",
                fontFamily = NunitoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                color = SoftCreamText,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
              )
            }
          }
        } else {
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 8.dp),
            modifier = Modifier.fillMaxSize(),
          ) {
            items(savedPhotos, key = { it.id }) { photo ->
              PhotoThumbnailCard(
                photo = photo,
                onClick = { lightboxPhoto = photo },
                onDelete = { onDeletePhoto(photo.id) },
              )
            }
          }
        }
      }
    }

    lightboxPhoto?.let { photo ->
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(Color(0xDD060D1C))
            .clickable { lightboxPhoto = null }
            .padding(16.dp),
        contentAlignment = Alignment.Center,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
          PhotoBitmapView(
            filePath = photo.filePath,
            contentDescription = photo.regionTitle,
            modifier = Modifier.fillMaxWidth().weight(1f, fill = false).clip(RoundedCornerShape(18.dp)).border(1.5.dp, AtelierGoldBorder, RoundedCornerShape(18.dp)),
          )
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CasualPillButton(
              onClick = {
                onDeletePhoto(photo.id)
                lightboxPhoto = null
              },
              fillColor = CasualOrange,
              shadowColor = CasualOrangeShadow,
              contentColor = CasualOutline,
              height = 48.dp,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Rounded.Delete, contentDescription = null, tint = CasualOutline, modifier = Modifier.size(17.dp))
                Text("Sil", fontFamily = NunitoFontFamily, fontWeight = FontWeight.Black, fontSize = 13.sp, color = CasualOutline)
              }
            }
            CasualPillButton(
              onClick = { lightboxPhoto = null },
              fillColor = CasualYellow,
              shadowColor = CasualYellowShadow,
              contentColor = CasualOutline,
              height = 48.dp,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = null, tint = CasualOutline, modifier = Modifier.size(17.dp))
                Text("Kapat", fontFamily = NunitoFontFamily, fontWeight = FontWeight.Black, fontSize = 13.sp, color = CasualOutline)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PhotoThumbnailCard(
  photo: SavedPhotoEntry,
  onClick: () -> Unit,
  onDelete: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(18.dp),
    color = AtelierCardElevated,
    border = BorderStroke(1.2.dp, AtelierGoldBorder),
    modifier = Modifier.width(180.dp).height(158.dp).minimumInteractiveComponentSize(),
  ) {
    Column(modifier = Modifier.padding(7.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      PhotoBitmapView(
        filePath = photo.filePath,
        contentDescription = photo.regionTitle,
        modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(12.dp)),
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = photo.regionTitle,
          fontFamily = NunitoFontFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 11.5.sp,
          color = CreamPaper,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Surface(
          onClick = onDelete,
          shape = CircleShape,
          color = CasualOrange,
          modifier = Modifier.size(48.dp).minimumInteractiveComponentSize(),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Delete, contentDescription = "Fotoğrafı sil", tint = CasualOutline, modifier = Modifier.size(18.dp))
          }
        }
      }
    }
  }
}

@Composable
private fun PhotoBitmapView(
  filePath: String,
  contentDescription: String,
  modifier: Modifier = Modifier,
) {
  val bmp by
    produceState<ImageBitmap?>(initialValue = null, filePath) {
      value =
        withContext(Dispatchers.IO) {
          runCatching {
            val file = File(filePath)
            if (file.exists()) BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap() else null
          }.getOrNull()
        }
    }
  val loaded = bmp
  if (loaded != null) {
    Image(
      bitmap = loaded,
      contentDescription = contentDescription,
      contentScale = ContentScale.Crop,
      modifier = modifier,
    )
  } else {
    Box(modifier = modifier.background(AtelierCardBg), contentAlignment = Alignment.Center) {
      Icon(Icons.Rounded.CameraAlt, contentDescription = contentDescription, tint = SunlitGold)
    }
  }
}

@Composable
fun SettingsPanel(
  masterVolume: Float,
  musicVolume: Float,
  natureVolume: Float,
  qualityPreset: QualityPreset,
  showSpeedometer: Boolean,
  onVolumesChange: (Float, Float, Float) -> Unit,
  onQualityChange: (QualityPreset) -> Unit,
  onSpeedometerChange: (Boolean) -> Unit,
  onResetProgress: () -> Unit,
) {
  var showResetConfirm by remember { mutableStateOf(false) }

  LazyColumn(
    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
    modifier = Modifier.fillMaxSize().testTag("settings_panel"),
  ) {
    item {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = AtelierCardBg,
        border = BorderStroke(1.dp, AtelierSubtleBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Ses Seviyeleri", fontFamily = NunitoFontFamily, fontWeight = FontWeight.Black, fontSize = 14.5.sp, color = SunlitGold)
          VolumeSliderRow("Ana Ses", masterVolume) { onVolumesChange(it, musicVolume, natureVolume) }
          VolumeSliderRow("Müzik & Radyo", musicVolume) { onVolumesChange(masterVolume, it, natureVolume) }
          VolumeSliderRow("Doğa & Kuşlar", natureVolume) { onVolumesChange(masterVolume, musicVolume, it) }
        }
      }
    }

    item {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = AtelierCardBg,
        border = BorderStroke(1.dp, AtelierSubtleBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Grafik Kalitesi", fontFamily = NunitoFontFamily, fontWeight = FontWeight.Black, fontSize = 14.5.sp, color = SunlitGold)
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QualityPreset.entries.forEach { preset ->
              val selected = preset == qualityPreset
              CasualPillButton(
                onClick = { onQualityChange(preset) },
                fillColor = if (selected) CasualYellow else AtelierCardElevated,
                shadowColor = if (selected) CasualYellowShadow else AtelierSoftOutline,
                contentColor = if (selected) CasualOutline else CreamPaper,
                borderColor = if (selected) CasualYellowShadow else AtelierSubtleBorder,
                height = 48.dp,
                modifier = Modifier.weight(1f).testTag("quality_${preset.name.lowercase()}"),
              ) {
                Text(
                  preset.labelTr,
                  fontFamily = NunitoFontFamily,
                  fontWeight = FontWeight.Black,
                  fontSize = 12.sp,
                  color = if (selected) CasualOutline else CreamPaper,
                )
              }
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Hız Göstergesi & Vites", fontFamily = NunitoFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = CreamPaper)
            Switch(checked = showSpeedometer, onCheckedChange = onSpeedometerChange)
          }
        }
      }
    }

    item {
      CasualPillButton(
        onClick = { showResetConfirm = true },
        fillColor = CasualOrange,
        shadowColor = CasualOrangeShadow,
        contentColor = CasualOutline,
        height = 48.dp,
        modifier = Modifier.fillMaxWidth().testTag("reset_progress_button"),
      ) {
        Text("İlerlemeyi Sıfırla", fontFamily = NunitoFontFamily, fontWeight = FontWeight.Black, fontSize = 13.sp, color = CasualOutline)
      }
    }
  }

  if (showResetConfirm) {
    AlertDialog(
      onDismissRequest = { showResetConfirm = false },
      containerColor = AtelierCardElevated,
      titleContentColor = SunlitGold,
      textContentColor = SoftCreamText,
      title = { Text("İlerleme Sıfırlansın mı?", fontFamily = NunitoFontFamily, fontWeight = FontWeight.Black) },
      text = { Text("Kazanılan yıldızlar, açılan tablolar ve kaydedilen fotoğraflar silinecek.", fontFamily = NunitoFontFamily) },
      confirmButton = {
        Button(
          onClick = {
            onResetProgress()
            showResetConfirm = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = CasualOrange, contentColor = CasualOutline),
        ) {
          Text("Evet, Sıfırla", fontFamily = NunitoFontFamily, fontWeight = FontWeight.Black)
        }
      },
      dismissButton = {
        TextButton(onClick = { showResetConfirm = false }) {
          Text("Vazgeç", fontFamily = NunitoFontFamily, fontWeight = FontWeight.Bold, color = CreamPaper)
        }
      },
    )
  }
}

@Composable
private fun VolumeSliderRow(
  label: String,
  value: Float,
  onValueChange: (Float) -> Unit,
) {
  Column {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      Text(label, fontFamily = NunitoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = CreamPaper)
      Text("${(value * 100).toInt()}%", fontFamily = NunitoFontFamily, fontWeight = FontWeight.Black, fontSize = 12.sp, color = SunlitGold)
    }
    Slider(
      value = value,
      onValueChange = onValueChange,
      colors =
        SliderDefaults.colors(
          thumbColor = SunlitGold,
          activeTrackColor = SunlitGold,
          inactiveTrackColor = AtelierSoftOutline,
        ),
    )
  }
}

@Composable
fun HelpGuidePanel() {
  val tips = remember {
    listOf(
      Triple("Kolay Sürüş & Çift Dokunuş Geri", "Sol / Sağ oklarıyla direksiyonu çevir, İleri tuşuyla sür. Geri gitmek için İleri tuşuna art arda iki kez basılı tut!", Icons.Rounded.TouchApp),
      Triple("Uçuş & 360° Bakış", "Uç tuşuyla tablo gökyüzüne yüksel, parmağınla ekranda sürükleyerek arabanın içinden (Kokpit) veya dışından 360° etrafa bak!", Icons.Rounded.FlightTakeoff),
      Triple("Harita, Kamera & AI Beste", "Sol üst mini haritada parlak sarı görev noktalarını takip et. Üstteki 4 sade tuşla Kamerayı, Sesi, AI Besteyi ve Menüyü kontrol et.", Icons.Rounded.Videocam),
      Triple("Klavye Kısayolları", "W/S/A/D veya Yön Tuşları · F: Uç · V: Kamera · O: Oto · G: Foto · R: Hava · M: Ses", Icons.Rounded.Gamepad),
    )
  }
  LazyColumn(
    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
    modifier = Modifier.fillMaxSize().testTag("help_guide_panel"),
  ) {
    items(tips) { (title, body, icon) ->
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = AtelierCardBg,
        border = BorderStroke(1.dp, AtelierSubtleBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier = Modifier.size(46.dp).clip(CircleShape).background(AtelierCardElevated).border(1.2.dp, AtelierGoldBorder, CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Icon(icon, contentDescription = null, tint = SunlitGold, modifier = Modifier.size(22.dp))
          }
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, fontFamily = NunitoFontFamily, fontWeight = FontWeight.Black, fontSize = 13.5.sp, color = SunlitGold)
            Text(body, fontFamily = NunitoFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = SoftCreamText, lineHeight = 17.sp)
          }
        }
      }
    }
  }
}
