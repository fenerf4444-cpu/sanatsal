package com.example.audio

import android.util.Log
import com.example.game.VanGoghLandscape
import com.example.game.WeatherAtmosphere
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "AiMusicComposer"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
  "unavailable",
  "overloaded",
  "high demand",
  "resource exhausted",
  "resource_exhausted",
  "quota",
  "rate limit",
  "too many requests",
  "deadline exceeded",
)

data class AiMusicScore(
  val title: String,
  val moodTr: String,
  val tempoStepSec: Float,
  val timbre: Int, // 0: harp+celesta, 1: violin+flute, 2: accordion+guitar, 3: felt piano+cello, 4: music box+strings
  val melodyMidi: IntArray,
  val harmonyMidi: IntArray,
  val bassMidi: IntArray,
  val reverbMix: Float,
  val natureMix: Float,
  val birdDensity: Float,
  val breezeLevel: Float,
) {
  override fun equals(other: Any?): Boolean {
    if (this === other) return true
    if (other !is AiMusicScore) return false
    return title == other.title &&
      moodTr == other.moodTr &&
      tempoStepSec == other.tempoStepSec &&
      timbre == other.timbre &&
      melodyMidi.contentEquals(other.melodyMidi) &&
      harmonyMidi.contentEquals(other.harmonyMidi) &&
      bassMidi.contentEquals(other.bassMidi)
  }

  override fun hashCode(): Int = title.hashCode() * 31 + timbre
}

sealed interface AiComposerState {
  data object Idle : AiComposerState
  data object Composing : AiComposerState
  data class Ready(val score: AiMusicScore) : AiComposerState
  data class Error(val message: String) : AiComposerState
}

interface AiMusicComposer {
  suspend fun composeForScene(
    landscape: VanGoghLandscape,
    weather: WeatherAtmosphere,
    isFlying: Boolean,
  ): AiMusicScore
}

class FirebaseAiMusicComposer : AiMusicComposer {

  private val musicSchema =
    Schema.obj(
      properties = mapOf(
        "title" to Schema.string(description = "Short Turkish poetic Impressionist piece title (2-4 words)"),
        "moodTr" to Schema.string(description = "Short Turkish mood & nature sound description (4-8 words)"),
        "tempoStepSec" to Schema.double(description = "Duration of each 16th/8th step in seconds, between 0.22 and 0.38"),
        "timbre" to Schema.integer(description = "0=Harp/Celesta, 1=Violin/Flute, 2=Paris Accordion, 3=Felt Piano/Cello, 4=Bells/Strings"),
        "melodyMidi" to Schema.array(
          items = Schema.integer(description = "MIDI note 57..88 or -1 for rest"),
          description = "Exactly 24 or 32 melodic MIDI notes or -1 rests",
        ),
        "harmonyMidi" to Schema.array(
          items = Schema.integer(description = "MIDI note 52..84 or -1 for rest"),
          description = "Same length array of gentle harmony notes (3rds/6ths/5ths)",
        ),
        "bassMidi" to Schema.array(
          items = Schema.integer(description = "MIDI note 36..67 or -1 for sustain"),
          description = "Same length array of warm bass/arpeggio MIDI notes",
        ),
        "reverbMix" to Schema.double(description = "Concert hall reverb wet mix 0.15..0.55"),
        "natureMix" to Schema.double(description = "Ambient nature prominence 0.5..1.3"),
        "birdDensity" to Schema.double(description = "Melodic birdsong density 0.2..1.5"),
        "breezeLevel" to Schema.double(description = "Meadow wind/water breeze intensity 0.3..1.4"),
      ),
    )

  private val sysInstruction =
    content {
      text(
        """
        You are an Impressionist film & nature soundscape composer scoring an artistic, joyful 3D driving journey inside living Vincent van Gogh paintings (suitable for families and 7-year-old children).
        Compose peaceful, melodic, memorable tonal music in the spirit of Debussy, Satie, and warm French countryside waltzes—never dissonant or harsh.
        Keep melodyMidi, harmonyMidi, and bassMidi at identical length (prefer 24 steps). Use -1 sparingly for gentle breathing rests.
        Write Turkish title and moodTr naturally. Return strictly valid JSON matching the schema.
        """.trimIndent()
      )
    }

  private fun buildConfig(level: ThinkingLevel) =
    generationConfig {
      responseMimeType = "application/json"
      responseSchema = musicSchema
      maxOutputTokens = 4096
      temperature = 0.85f
      thinkingConfig = thinkingConfig {
        thinkingLevel = level
      }
    }

  private val primaryModel by lazy {
    // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; use LOW safely.
    Firebase.ai.generativeModel(
      modelName = "gemini-4-hydrogen",
      generationConfig = buildConfig(ThinkingLevel.LOW),
      systemInstruction = sysInstruction,
    )
  }

  private val fallbackModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3.5-flash-lite",
      generationConfig = buildConfig(ThinkingLevel.MINIMAL),
      systemInstruction = sysInstruction,
    )
  }

  private fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) {
      return true
    }
    if (e is ServerException) {
      val message = e.message.orEmpty().lowercase()
      if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
        return false
      }
      return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
        TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
    }
    return false
  }

  private suspend fun <T> runWithFallback(
    block: suspend (GenerativeModel) -> T,
  ): T {
    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) {
        throw e
      }
      Log.w(TAG, "Primary model hit transient error; falling back", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
  }

  override suspend fun composeForScene(
    landscape: VanGoghLandscape,
    weather: WeatherAtmosphere,
    isFlying: Boolean,
  ): AiMusicScore {
    val weatherDesc =
      when (weather) {
        WeatherAtmosphere.GOLDEN_SUNLIGHT -> "Golden Provençal sunlight, warm gentle meadow breeze, cheerful birdsong"
        WeatherAtmosphere.STARRY_RAIN -> "Starry cobalt rainstorm, soft patter of raindrops, glowing warm lantern reflections"
        WeatherAtmosphere.MISTY_FOG -> "Misty peaceful morning dawn, dreamy river valley fog, soft acoustic shimmer"
      }
    val prompt =
      """
      Compose a 24-step Impressionist driving soundtrack & nature ambience profile for:
      - World: ${landscape.paintingTitle} (${landscape.paintingDate})
      - Scene story: ${landscape.storyTextTr}
      - Ambient environment tag: ${landscape.ambTag}
      - Current weather: $weatherDesc
      - Mode: ${if (isFlying) "Soaring gracefully above the painted hills in flight mode" else "Cruising joyfully along curved country roads"}
      Return raw JSON matching the schema with harmonious 24-note melodyMidi, harmonyMidi, and bassMidi.
      """.trimIndent()

    val jsonString =
      runWithFallback { model ->
        val sb = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) {
            sb.append(delta)
          }
        }
        sb.toString()
      }

    if (jsonString.isBlank()) {
      throw IllegalStateException("Yapay zekâ bestecisi boş yanıt döndürdü.")
    }

    return parseScoreJson(jsonString)
  }

  companion object {
    fun parseScoreJson(jsonString: String): AiMusicScore {
      val root = JSONObject(jsonString)
      val title = root.optString("title", "Yıldızlı Yolculuk").trim().ifBlank { "Yıldızlı Yolculuk" }
      val moodTr = root.optString("moodTr", "Huzurlu kır rüzgârı ve kuş sesleri").trim()
        .ifBlank { "Huzurlu kır rüzgârı ve kuş sesleri" }
      val stepSec = root.optDouble("tempoStepSec", 0.30).toFloat().coerceIn(0.20f, 0.42f)
      val timbre = root.optInt("timbre", 0).coerceIn(0, 4)
      val reverbMix = root.optDouble("reverbMix", 0.34).toFloat().coerceIn(0.10f, 0.65f)
      val natureMix = root.optDouble("natureMix", 1.0).toFloat().coerceIn(0.35f, 1.45f)
      val birdDensity = root.optDouble("birdDensity", 1.0).toFloat().coerceIn(0.15f, 1.65f)
      val breezeLevel = root.optDouble("breezeLevel", 1.0).toFloat().coerceIn(0.25f, 1.60f)

      val rawMel = readNoteArray(root.optJSONArray("melodyMidi"), defaultNotes = DEFAULT_MEL)
      val stepLen = rawMel.size.coerceIn(16, 32)
      val mel = normalizeNotes(rawMel, stepLen, minNote = 55, maxNote = 91)
      val harm = normalizeNotes(readNoteArray(root.optJSONArray("harmonyMidi"), rawMel), stepLen, minNote = 50, maxNote = 86)
      val bass = normalizeNotes(readNoteArray(root.optJSONArray("bassMidi"), DEFAULT_BASS), stepLen, minNote = 36, maxNote = 69)

      return AiMusicScore(
        title = title,
        moodTr = moodTr,
        tempoStepSec = stepSec,
        timbre = timbre,
        melodyMidi = mel,
        harmonyMidi = harm,
        bassMidi = bass,
        reverbMix = reverbMix,
        natureMix = natureMix,
        birdDensity = birdDensity,
        breezeLevel = breezeLevel,
      )
    }

    private fun readNoteArray(arr: JSONArray?, defaultNotes: IntArray): IntArray {
      if (arr == null || arr.length() == 0) return defaultNotes
      return IntArray(arr.length()) { idx -> arr.optInt(idx, -1) }
    }

    private fun normalizeNotes(src: IntArray, targetLen: Int, minNote: Int, maxNote: Int): IntArray {
      if (src.isEmpty()) return IntArray(targetLen) { -1 }
      return IntArray(targetLen) { i ->
        val raw = src[i % src.size]
        if (raw < 0) -1 else raw.coerceIn(minNote, maxNote)
      }
    }

    private val DEFAULT_MEL = intArrayOf(76, -1, 79, 83, 81, 79, 76, -1, 74, 76, 79, 78, 76, -1, 72, -1, 74, 76, 79, 81, 79, 76, 74, -1)
    private val DEFAULT_BASS = intArrayOf(48, 55, 60, 64, 60, 55, 45, 52, 57, 60, 57, 52, 41, 48, 53, 57, 53, 48, 43, 50, 55, 59, 55, 50)
  }
}
