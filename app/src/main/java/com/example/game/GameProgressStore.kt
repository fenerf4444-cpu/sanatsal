package com.example.game

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

/** Saved in-game snapshot captured via Photo Mode or Viewpoint missions. */
data class SavedPhotoEntry(
  val id: String,
  val filePath: String,
  val regionKey: String,
  val regionTitle: String,
  val timestampMs: Long,
) {
  fun formattedDate(): String {
    val sdf = SimpleDateFormat("dd MMM HH:mm", Locale("tr", "TR"))
    return sdf.format(Date(timestampMs))
  }
}

enum class QualityPreset(
  val id: Int,
  val labelTr: String,
  val subtitleTr: String,
  val foliageMultiplier: Float,
  val terrainHalfSpan: Float,
  val terrainStepMultiplier: Int,
) {
  FLUENT(
    id = 0,
    labelTr = "Akıcı",
    subtitleTr = "Telefonlar için en akıcı kare hızı",
    foliageMultiplier = 0.65f,
    terrainHalfSpan = 105f,
    terrainStepMultiplier = 1,
  ),
  BALANCED(
    id = 1,
    labelTr = "Dengeli",
    subtitleTr = "Canlı detaylar ve akıcı sürüş dengesi",
    foliageMultiplier = 0.85f,
    terrainHalfSpan = 122f,
    terrainStepMultiplier = 1,
  ),
  RICH(
    id = 2,
    labelTr = "Zengin",
    subtitleTr = "En yoğun fırça tarlaları ve ufuk",
    foliageMultiplier = 1.0f,
    terrainHalfSpan = 136f,
    terrainStepMultiplier = 1,
  );

  companion object {
    fun fromId(id: Int): QualityPreset = entries.firstOrNull { it.id == id } ?: FLUENT
  }
}

/**
 * Persistent game progress & user settings store backed by SharedPreferences + JSON
 * and app-private PNG storage for captured painting snapshots.
 */
class GameProgressStore(private val context: Context?) {
  private val prefs = context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  var selectedCarIndex: Int = 0
    private set
  var selectedColorIndex: Int = 0
    private set
  var selectedRegionKey: String = "sunflowers"
    private set
  var quality: QualityPreset = QualityPreset.FLUENT
    private set
  var masterVolume: Float = 0.85f
    private set
  var musicVolume: Float = 0.72f
    private set
  var natureVolume: Float = 0.78f
    private set
  var showSpeedometer: Boolean = true
    private set
  var currentStoryChapter: Int = 1
    private set

  var totalBrushScore: Int = 0
    private set

  private val completedMissionKeys = LinkedHashSet<String>()
  private val completedRegionKeys = LinkedHashSet<String>()
  private val unlockedPaintings = LinkedHashSet<String>()
  private val chapterBestStars = HashMap<String, Int>()
  private val savedPhotos = mutableListOf<SavedPhotoEntry>()

  init {
    load()
  }

  fun isMissionDone(regionKey: String, missionIndex: Int): Boolean =
    completedMissionKeys.contains("$regionKey:$missionIndex")

  fun isRegionDone(regionKey: String): Boolean =
    completedRegionKeys.contains(regionKey) || (0..2).any { isMissionDone(regionKey, it) }

  fun isPaintingUnlocked(regionKey: String): Boolean =
    unlockedPaintings.contains(regionKey) || isRegionDone(regionKey)

  fun totalStars(): Int = completedMissionKeys.size.coerceAtMost(36)

  fun regionStars(regionKey: String): Int =
    (0..2).count { isMissionDone(regionKey, it) }

  fun bestBrushStarsForRegion(regionKey: String): Int =
    chapterBestStars[regionKey] ?: if (isRegionDone(regionKey)) 1 else 0

  fun getCompletedRegions(): Set<VanGoghLandscape> =
    VanGoghLandscape.entries.filterTo(LinkedHashSet()) { isRegionDone(it.key) }

  fun getUnlockedPaintingKeys(): Set<String> = unlockedPaintings.toSet()

  fun getCompletedMissionDisplayIds(): Set<String> =
    completedMissionKeys.mapTo(LinkedHashSet()) { it.replace(':', '_') }

  fun getSavedPhotos(): List<SavedPhotoEntry> = savedPhotos.toList()

  fun markMissionDone(
    regionKey: String,
    missionIndex: Int,
    storyChapter: Int? = null,
    earnedStars: Int = 1,
    brushPoints: Int = 0,
  ) {
    completedMissionKeys.add("$regionKey:$missionIndex")
    completedRegionKeys.add(regionKey)
    unlockedPaintings.add(regionKey)
    val prevStars = chapterBestStars[regionKey] ?: 0
    chapterBestStars[regionKey] = maxOf(prevStars, earnedStars.coerceIn(1, 3))
    if (brushPoints > 0) {
      totalBrushScore += brushPoints
    }
    if (storyChapter != null && storyChapter >= currentStoryChapter) {
      currentStoryChapter = (storyChapter + 1).coerceAtMost(12)
    }
    save()
  }

  fun unlockPainting(regionKey: String) {
    unlockedPaintings.add(regionKey)
    save()
  }

  fun setStoryChapter(chapter: Int) {
    currentStoryChapter = chapter.coerceIn(1, 12)
    save()
  }

  fun setCarSelection(carIdx: Int, colorIdx: Int) {
    selectedCarIndex = carIdx.coerceIn(0, VintageCarModel.entries.lastIndex)
    selectedColorIndex = colorIdx.coerceIn(0, 3)
    save()
  }

  fun setRegionKey(regionKey: String) {
    selectedRegionKey = regionKey
    save()
  }

  fun setQualityPreset(preset: QualityPreset) {
    quality = preset
    save()
  }

  fun setVolumes(master: Float, music: Float, nature: Float) {
    masterVolume = master.coerceIn(0f, 1f)
    musicVolume = music.coerceIn(0f, 1f)
    natureVolume = nature.coerceIn(0f, 1f)
    save()
  }

  fun setShowSpeedometerEnabled(enabled: Boolean) {
    showSpeedometer = enabled
    save()
  }

  fun saveCapturedPhoto(bitmap: Bitmap, landscape: VanGoghLandscape): SavedPhotoEntry? {
    val ctx = context ?: return null
    return runCatching {
      val dir = File(ctx.filesDir, "photos").apply { mkdirs() }
      val ts = System.currentTimeMillis()
      val id = "vg_${landscape.key}_$ts"
      val outFile = File(dir, "$id.png")
      FileOutputStream(outFile).use { fos ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 92, fos)
      }
      val entry =
        SavedPhotoEntry(
          id = id,
          filePath = outFile.absolutePath,
          regionKey = landscape.key,
          regionTitle = landscape.paintingTitle,
          timestampMs = ts,
        )
      savedPhotos.add(0, entry)
      if (savedPhotos.size > 36) {
        val removed = savedPhotos.removeAt(savedPhotos.lastIndex)
        runCatching { File(removed.filePath).delete() }
      }
      unlockedPaintings.add(landscape.key)
      save()
      entry
    }.getOrNull()
  }

  fun deletePhoto(photoId: String) {
    val idx = savedPhotos.indexOfFirst { it.id == photoId }
    if (idx >= 0) {
      val entry = savedPhotos.removeAt(idx)
      runCatching { File(entry.filePath).delete() }
      save()
    }
  }

  fun loadPhotoBitmap(entry: SavedPhotoEntry): Bitmap? =
    runCatching { BitmapFactory.decodeFile(entry.filePath) }.getOrNull()

  fun resetAllProgress() {
    completedMissionKeys.clear()
    completedRegionKeys.clear()
    unlockedPaintings.clear()
    chapterBestStars.clear()
    totalBrushScore = 0
    currentStoryChapter = 1
    save()
  }

  private fun load() {
    val raw = prefs?.getString(KEY_JSON, null) ?: return
    runCatching {
      val root = JSONObject(raw)
      selectedCarIndex = root.optInt("carIdx", 0).coerceIn(0, VintageCarModel.entries.lastIndex)
      selectedColorIndex = root.optInt("colorIdx", 0).coerceIn(0, 3)
      selectedRegionKey = root.optString("regionKey", "sunflowers")
      quality = QualityPreset.fromId(root.optInt("quality", 0))
      masterVolume = root.optDouble("masterVol", 0.85).toFloat().coerceIn(0f, 1f)
      musicVolume = root.optDouble("musicVol", 0.72).toFloat().coerceIn(0f, 1f)
      natureVolume = root.optDouble("natureVol", 0.78).toFloat().coerceIn(0f, 1f)
      showSpeedometer = root.optBoolean("speedo", true)
      currentStoryChapter = root.optInt("storyChapter", 1).coerceIn(1, 12)
      totalBrushScore = root.optInt("brushScore", 0).coerceAtLeast(0)
      chapterBestStars.clear()
      root.optJSONObject("chapterStars")?.let { obj ->
        val keys = obj.keys()
        while (keys.hasNext()) {
          val k = keys.next()
          chapterBestStars[k] = obj.optInt(k, 1).coerceIn(1, 3)
        }
      }

      completedMissionKeys.clear()
      root.optJSONArray("missions")?.let { arr ->
        for (i in 0 until arr.length()) {
          val s = arr.optString(i)
          if (s.isNotBlank()) completedMissionKeys.add(s)
        }
      }
      completedRegionKeys.clear()
      root.optJSONArray("regions")?.let { arr ->
        for (i in 0 until arr.length()) {
          val s = arr.optString(i)
          if (s.isNotBlank()) completedRegionKeys.add(s)
        }
      }
      unlockedPaintings.clear()
      root.optJSONArray("paintings")?.let { arr ->
        for (i in 0 until arr.length()) {
          val s = arr.optString(i)
          if (s.isNotBlank()) unlockedPaintings.add(s)
        }
      }
      savedPhotos.clear()
      root.optJSONArray("photos")?.let { arr ->
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val path = obj.optString("filePath")
          if (path.isNotBlank() && File(path).exists()) {
            savedPhotos.add(
              SavedPhotoEntry(
                id = obj.optString("id"),
                filePath = path,
                regionKey = obj.optString("regionKey"),
                regionTitle = obj.optString("regionTitle"),
                timestampMs = obj.optLong("timestampMs"),
              )
            )
          }
        }
      }
    }
  }

  private fun save() {
    val p = prefs ?: return
    val root =
      JSONObject().apply {
        put("carIdx", selectedCarIndex)
        put("colorIdx", selectedColorIndex)
        put("regionKey", selectedRegionKey)
        put("quality", quality.id)
        put("masterVol", masterVolume.toDouble())
        put("musicVol", musicVolume.toDouble())
        put("natureVol", natureVolume.toDouble())
        put("speedo", showSpeedometer)
        put("storyChapter", currentStoryChapter)
        put("brushScore", totalBrushScore)
        val starsObj = JSONObject()
        for ((k, v) in chapterBestStars) {
          starsObj.put(k, v)
        }
        put("chapterStars", starsObj)
        put("missions", JSONArray(completedMissionKeys.toList()))
        put("regions", JSONArray(completedRegionKeys.toList()))
        put("paintings", JSONArray(unlockedPaintings.toList()))
        val photosArr = JSONArray()
        for (photo in savedPhotos) {
          photosArr.put(
            JSONObject().apply {
              put("id", photo.id)
              put("filePath", photo.filePath)
              put("regionKey", photo.regionKey)
              put("regionTitle", photo.regionTitle)
              put("timestampMs", photo.timestampMs)
            }
          )
        }
        put("photos", photosArr)
      }
    p.edit().putString(KEY_JSON, root.toString()).apply()
  }

  companion object {
    private const val PREFS_NAME = "van_gogh_drive_progress_v2"
    private const val KEY_JSON = "state_json"
  }
}
