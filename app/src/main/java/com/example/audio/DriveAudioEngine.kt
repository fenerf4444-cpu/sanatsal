package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.annotation.StringRes
import com.example.R
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

enum class RadioStation(
  val freqLabel: String,
  @param:StringRes val nameRes: Int,
) {
  CHAPTER_THEME("88.0 FM", R.string.radio_station_chapter),
  CLASSICAL("91.4 FM", R.string.radio_station_classical),
  ACCORDION("95.8 FM", R.string.radio_station_accordion),
  ROMANCE("101.6 FM", R.string.radio_station_romance),
  AI_COMPOSER("AI Beste", R.string.radio_station_ai),
}

private data class ChapterScore(
  val stepDur: Float,
  val timbre: Int, // 0: harp+celesta, 1: violin/flute, 2: musette+guitar, 3: winter bell+strings, 4: felt piano+cello
  val mel: IntArray,
  val harm: IntArray,
  val bass: IntArray,
)

private fun thirdHarmonyOf(mel: IntArray): IntArray =
  IntArray(mel.size) { i -> if (mel[i] > 0) (mel[i] - 4).coerceAtLeast(52) else -1 }

private val CHAPTER_SCORES = arrayOf(
  // 0: Starry Night — Dreamy nocturnal harp & flute nocturne in E minor
  ChapterScore(
    stepDur = 0.34f,
    timbre = 0,
    mel = intArrayOf(76, -1, 79, 83, 81, 79, 76, -1, 74, 76, 79, 78, 76, -1, 71, -1, 72, 74, 76, 79, 78, 76, 74, -1),
    harm = intArrayOf(71, -1, 74, 79, 76, 74, 71, -1, 69, 71, 74, 74, 71, -1, 67, -1, 67, 69, 72, 74, 74, 71, 69, -1),
    bass = intArrayOf(40, 47, 52, 55, 52, 47, 43, 50, 55, 59, 55, 50, 48, 55, 60, 64, 60, 55, 47, 54, 59, 63, 59, 54),
  ),
  // 1: Sunflowers — Cheerful golden pastoral melody in G major
  ChapterScore(
    stepDur = 0.28f,
    timbre = 1,
    mel = intArrayOf(79, -1, 83, 86, 84, 83, 81, 79, 78, 79, 81, -1, 79, 83, 86, 88, 86, 83, 81, 79, 78, 76, 79, -1),
    harm = intArrayOf(74, -1, 79, 83, 79, 78, 76, 74, 74, 74, 76, -1, 74, 79, 83, 84, 83, 79, 76, 74, 74, 72, 74, -1),
    bass = intArrayOf(43, 55, 59, 62, 59, 55, 48, 55, 60, 64, 60, 55, 50, 57, 62, 66, 62, 57, 43, 55, 59, 62, 59, 55),
  ),
  // 2: Cafe Terrace — Warm Parisian boulevard cafe waltz
  ChapterScore(
    stepDur = 0.27f,
    timbre = 2,
    mel = intArrayOf(76, 77, 79, 84, 83, 81, 79, -1, 76, 74, 72, 74, 76, 79, 77, 74, 72, -1, 76, 79, 81, 79, 77, 74),
    harm = intArrayOf(72, 72, 76, 79, 79, 76, 76, -1, 72, 69, 67, 69, 72, 74, 72, 69, 67, -1, 72, 74, 76, 74, 72, 71),
    bass = intArrayOf(48, 60, 55, 60, 48, 60, 55, 60, 45, 57, 52, 57, 41, 53, 48, 53, 43, 55, 50, 55, 48, 60, 55, 43),
  ),
  // 3: Riverside Dreams — Flowing Rhone barcarolle in F major
  ChapterScore(
    stepDur = 0.31f,
    timbre = 0,
    mel = intArrayOf(77, 81, 84, 86, 84, 81, 79, 81, 84, -1, 81, 79, 77, 79, 81, 84, 81, 77, 76, 77, 79, -1, 77, -1),
    harm = intArrayOf(72, 77, 81, 81, 79, 77, 74, 76, 79, -1, 76, 74, 72, 74, 77, 81, 77, 72, 72, 72, 76, -1, 72, -1),
    bass = intArrayOf(41, 48, 53, 57, 53, 48, 48, 55, 60, 64, 60, 55, 46, 53, 58, 62, 58, 53, 48, 55, 60, 58, 55, 52),
  ),
  // 4: Almond Blossom — Springtime pentatonic breeze in D major
  ChapterScore(
    stepDur = 0.30f,
    timbre = 3,
    mel = intArrayOf(78, 81, 83, 86, -1, 83, 81, 78, 76, 78, 81, -1, 83, 86, 88, 90, 88, 86, 83, 81, 78, 76, 74, -1),
    harm = intArrayOf(74, 78, 79, 81, -1, 78, 76, 74, 71, 74, 76, -1, 78, 81, 83, 86, 83, 81, 78, 76, 74, 71, 69, -1),
    bass = intArrayOf(50, 57, 62, 66, 62, 57, 45, 52, 57, 61, 57, 52, 47, 54, 59, 62, 59, 54, 50, 57, 62, 66, 62, 57),
  ),
  // 5: Wheatfield with Crows — Poetic golden wind & sweeping violin in D minor
  ChapterScore(
    stepDur = 0.32f,
    timbre = 1,
    mel = intArrayOf(74, -1, 77, 81, 82, 81, 79, 77, 76, 77, 79, -1, 81, 84, 86, 84, 82, 81, 79, 77, 76, 74, 72, 74),
    harm = intArrayOf(69, -1, 72, 77, 77, 76, 74, 72, 72, 72, 74, -1, 77, 79, 81, 79, 77, 76, 74, 72, 72, 69, 67, 69),
    bass = intArrayOf(38, 45, 50, 53, 50, 45, 46, 53, 58, 62, 58, 53, 41, 48, 53, 57, 53, 48, 45, 52, 57, 61, 57, 52),
  ),
  // 6: Autumn Forest — Warm violin & forest woodwind reverie in A minor
  ChapterScore(
    stepDur = 0.33f,
    timbre = 4,
    mel = intArrayOf(81, 83, 84, 81, 79, 76, 77, 79, 81, -1, 76, 74, 72, 74, 76, 79, 77, 76, 74, 72, 71, 72, 69, -1),
    harm = intArrayOf(76, 79, 79, 76, 74, 72, 72, 74, 76, -1, 72, 69, 67, 69, 72, 74, 72, 71, 69, 67, 67, 67, 64, -1),
    bass = intArrayOf(45, 52, 57, 60, 57, 52, 41, 48, 53, 57, 53, 48, 48, 55, 60, 64, 60, 55, 40, 47, 52, 56, 52, 47),
  ),
  // 7: Mediterranean Village — Sunny seaside coastal breeze in C major
  ChapterScore(
    stepDur = 0.25f,
    timbre = 2,
    mel = intArrayOf(79, 83, 84, 86, 84, 83, 81, 79, 76, 79, 83, 84, 83, 81, 79, -1, 77, 81, 84, 83, 81, 79, 76, 79),
    harm = intArrayOf(76, 79, 79, 83, 79, 79, 76, 74, 72, 76, 79, 79, 79, 76, 74, -1, 72, 76, 79, 79, 76, 74, 72, 76),
    bass = intArrayOf(48, 55, 60, 64, 60, 55, 43, 50, 55, 59, 55, 50, 45, 52, 57, 60, 41, 48, 53, 57, 43, 50, 55, 59),
  ),
  // 8: Mountain Pass — Soaring Alpine horizon melody in Eb/C
  ChapterScore(
    stepDur = 0.35f,
    timbre = 1,
    mel = intArrayOf(72, -1, 79, 84, 83, 79, 76, -1, 77, 81, 84, 83, 79, -1, 74, 76, 79, 84, 86, 84, 83, 81, 79, -1),
    harm = intArrayOf(67, -1, 74, 79, 79, 74, 72, -1, 72, 77, 79, 79, 74, -1, 69, 72, 74, 79, 81, 79, 79, 76, 74, -1),
    bass = intArrayOf(48, 55, 60, 64, 60, 55, 41, 48, 53, 57, 53, 48, 43, 50, 55, 59, 55, 50, 48, 55, 60, 64, 60, 55),
  ),
  // 9: Montmartre / Rainy Boulevard — Gentle French waltz & jazz rain nocturne
  ChapterScore(
    stepDur = 0.34f,
    timbre = 4,
    mel = intArrayOf(77, -1, 76, 74, 72, 71, 69, -1, 72, 74, 76, 79, 77, -1, 74, -1, 76, 77, 79, 83, 81, 79, 76, -1),
    harm = intArrayOf(72, -1, 72, 69, 67, 67, 65, -1, 67, 69, 72, 74, 72, -1, 69, -1, 72, 72, 74, 79, 76, 74, 72, -1),
    bass = intArrayOf(38, 50, 53, 57, 60, 57, 43, 55, 59, 62, 65, 62, 48, 55, 60, 64, 67, 64, 45, 52, 57, 60, 64, 60),
  ),
  // 10: Lavender Dreams — Pastel twilight valse in Bb / G minor
  ChapterScore(
    stepDur = 0.31f,
    timbre = 0,
    mel = intArrayOf(74, 77, 82, 81, 79, 77, 74, -1, 79, 81, 82, 86, 84, 82, 81, -1, 77, 79, 82, 81, 79, 77, 74, -1),
    harm = intArrayOf(70, 74, 77, 77, 74, 74, 70, -1, 74, 77, 79, 82, 81, 79, 77, -1, 74, 74, 77, 77, 74, 74, 70, -1),
    bass = intArrayOf(46, 53, 58, 62, 58, 53, 43, 50, 55, 58, 55, 50, 39, 46, 51, 55, 51, 46, 41, 48, 53, 57, 53, 48),
  ),
  // 11: Snow Village — Sparkling winter music-box chimes & warm strings
  ChapterScore(
    stepDur = 0.29f,
    timbre = 3,
    mel = intArrayOf(84, -1, 83, 84, 88, 86, 84, -1, 81, 84, 88, 86, 84, 83, 81, -1, 79, 83, 86, 84, 83, 81, 79, 84),
    harm = intArrayOf(79, -1, 79, 79, 84, 81, 79, -1, 77, 81, 84, 81, 79, 79, 76, -1, 74, 79, 81, 79, 79, 76, 74, 79),
    bass = intArrayOf(48, 60, 64, 67, 64, 60, 41, 53, 57, 60, 57, 53, 45, 57, 60, 64, 60, 57, 43, 55, 59, 62, 59, 55),
  ),
)

class DriveAudioEngine {
  @Volatile private var targetSpeed = 0f
  @Volatile private var targetRain = 0f
  @Volatile private var targetActive = false
  @Volatile private var targetInMenu = true
  @Volatile private var targetRadioEnabled = true
  @Volatile private var targetRadioStation = 0
  @Volatile private var targetChapterId = 0
  @Volatile private var targetAmbTag = "birds"
  @Volatile private var volMaster = 1.0f
  @Volatile private var volMusic = 0.72f
  @Volatile private var volNature = 0.78f
  @Volatile private var released = false

  @Volatile private var activeAiScore: AiMusicScore? = null

  @Volatile private var pendingPickupChime = false
  @Volatile private var pendingCrowHit = false
  @Volatile private var pendingHorn = false
  @Volatile private var pendingFanfare = false
  @Volatile private var pendingShutter = false
  @Volatile private var pendingSurprise = false
  @Volatile private var pendingPaintRestore = false
  @Volatile private var pendingCatMeow = false
  @Volatile private var pendingRadioTuneBurst = false

  private var workerThread: Thread? = null

  fun setVolumes(master: Float, music: Float, nature: Float) {
    volMaster = master.coerceIn(0f, 1f)
    volMusic = music.coerceIn(0f, 1f)
    volNature = nature.coerceIn(0f, 1f)
  }

  fun setAiScore(score: AiMusicScore) {
    activeAiScore = score
    pendingRadioTuneBurst = true
  }

  fun triggerPickupChime() {
    pendingPickupChime = true
  }

  fun triggerCrowHitThud() {
    pendingCrowHit = true
  }

  fun triggerHorn() {
    pendingHorn = true
  }

  fun triggerFanfare() {
    pendingFanfare = true
  }

  fun triggerShutterSfx() {
    pendingShutter = true
  }

  fun triggerSurpriseSfx() {
    pendingSurprise = true
  }

  fun triggerPaintRestoreSfx() {
    pendingPaintRestore = true
  }

  fun triggerCatMeowSfx() {
    pendingCatMeow = true
  }

  fun setRadio(enabled: Boolean, stationOrdinal: Int, triggerTuneClick: Boolean = false) {
    targetRadioEnabled = enabled
    targetRadioStation = stationOrdinal.coerceIn(0, RadioStation.entries.lastIndex)
    if (triggerTuneClick && enabled) {
      pendingRadioTuneBurst = true
    }
  }

  fun start() {
    if (workerThread != null || released) return
    workerThread =
      thread(isDaemon = true, name = "SunflowerAudio8D") {
        val sampleRate = 22050
        val minBuf =
          AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT,
          )
        val bufferFrames = maxOf(minBuf / 4, 1024)
        val track =
          try {
            AudioTrack.Builder()
              .setAudioAttributes(
                AudioAttributes.Builder()
                  .setUsage(AudioAttributes.USAGE_GAME)
                  .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                  .build()
              )
              .setAudioFormat(
                AudioFormat.Builder()
                  .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                  .setSampleRate(sampleRate)
                  .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                  .build()
              )
              .setBufferSizeInBytes(bufferFrames * 4)
              .setTransferMode(AudioTrack.MODE_STREAM)
              .build()
          } catch (_: Throwable) {
            return@thread
          }

        val frameCount = 512
        val pcm = ShortArray(frameCount * 2) // interleaved L, R
        val rng = Random(1337)
        var phase1 = 0.0
        var smoothSpeed = 0f
        var smoothRain = 0f
        var masterGain = 0f
        var lpWind = 0f
        var lpBreezeLA = 0f
        var lpBreezeLB = 0f
        var lpBreezeRA = 0f
        var lpBreezeRB = 0f
        var prevNoiseL = 0f
        var prevNoiseR = 0f
        var hpRainL = 0f
        var hpRainR = 0f
        var isPlaying = false
        var engineMix = 0f
        var smoothRpm = 0.22f
        val gearTop = floatArrayOf(7.0f, 12.5f, 18.5f, 25.0f, 40.0f)

        // True Stereo Cross-Fed Schroeder Concert Hall Reverb (coprime L/R delay taps ~160..240ms)
        val reverbLen = 4608
        val reverbBufL = FloatArray(reverbLen)
        val reverbBufR = FloatArray(reverbLen)
        var reverbIdx = 0
        var reverbLpL = 0f
        var reverbLpR = 0f

        // 8D Binaural ITD Delay Lines (up to 16 samples ~0.72ms acoustic ear offset) + head-shadow lowpass
        val itdLen = 32
        val melDelayBuf = FloatArray(itdLen)
        val harmDelayBuf = FloatArray(itdLen)
        var itdIdx = 0
        var melShadowLp = 0f
        var harmShadowLp = 0f
        var orbitMelPhase = 0.0
        var orbitHarmPhase = 2.1
        var breezePanPhase = 0.0

        // Serene 3D nature soundscape: stereo breeze, water surf, crickets, 3 spatially perched bird species
        var breezeLfo = 0.0
        var surfLfo = 0.0
        var lpSurfLA = 0f
        var lpSurfLB = 0f
        var lpSurfRA = 0f
        var lpSurfRB = 0f
        var cicadaPhaseA = 0.0
        var cicadaPhaseB = 0.0
        var cicadaPulseLfo = 0.0
        var cicadaSwellLfo = 0.0

        // Bird 1: Skylark cheerful 3-note warble with per-flight 3D azimuth
        var bird1Cooldown = 0.5f
        var bird1Timer = 99f
        var bird1Dur = 0.48f
        var bird1Phase = 0.0
        var bird1BaseFreq = 2150.0
        var bird1Pan = -0.55f

        // Bird 2: Songbird crystalline double chirp
        var bird2Cooldown = 1.6f
        var bird2Timer = 99f
        var bird2Dur = 0.30f
        var bird2Phase = 0.0
        var bird2BaseFreq = 2850.0
        var bird2Pan = 0.62f

        // Bird 3: Warm distant wood-dove / blackbird flute call
        var bird3Cooldown = 2.8f
        var bird3Timer = 99f
        var bird3Dur = 0.54f
        var bird3Phase = 0.0
        var bird3BaseFreq = 1320.0
        var bird3Pan = -0.25f

        // Polyphonic Impressionist 8D Synthesizer
        val midiFreq = DoubleArray(128) { m -> 440.0 * 2.0.pow((m - 69) / 12.0) }
        val classicalMel = intArrayOf(
          76, -1, 79, 81, 80, 76,
          74, -1, 76, 77, 76, 72,
          69, -1, 72, 76, 74, 72,
          71, -1, 72, 74, 72, 71,
        )
        val classicalHarm = thirdHarmonyOf(classicalMel)
        val classicalBass = intArrayOf(
          45, 57, 60, 64, 60, 57,
          41, 53, 57, 60, 57, 53,
          48, 55, 60, 64, 60, 55,
          40, 52, 56, 59, 56, 52,
        )
        val accordionMel = intArrayOf(
          76, 77, 79, 84, 83, 81, 79, 77,
          76, -1, 74, 76, 77, 79, 76, 72,
          74, 76, 77, 81, 79, 77, 76, 74,
          72, 74, 76, 79, 77, 74, 72, -1,
        )
        val accordionHarm = thirdHarmonyOf(accordionMel)
        val accordionBass = intArrayOf(
          48, 60, 55, 60, 48, 60, 55, 60,
          45, 57, 52, 57, 45, 57, 52, 57,
          41, 53, 48, 53, 43, 55, 50, 55,
          48, 60, 55, 60, 48, 60, 55, 43,
        )
        val romanceMel = intArrayOf(
          69, -1, 72, 76, -1, 74,
          72, -1, 71, 69, -1, 67,
          65, -1, 69, 72, -1, 71,
          69, -1, 64, 68, 71, -1,
        )
        val romanceHarm = thirdHarmonyOf(romanceMel)
        val romanceBass = intArrayOf(
          45, 52, 57, 60, 57, 52,
          48, 55, 60, 64, 60, 55,
          41, 48, 53, 57, 53, 48,
          40, 47, 52, 56, 52, 47,
        )

        var radioGain = 0f
        var radioStepIdx = 0
        var radioStepTime = 0f
        var melPhaseA = 0.0
        var melPhaseB = 0.0
        var melPhaseC = 0.0
        var harmPhase = 0.0
        var bassPhase = 0.0
        var chordPhase = 0.0
        var vibratoPhase = 0.0
        var activeMelMidi = 76
        var activeHarmMidi = 72
        var activeBassMidi = 45
        var activeChordMidi = 60
        var melAttackAge = 0f
        var harmAttackAge = 0f
        var bassAttackAge = 0f
        var radioLpL = 0f
        var radioLpR = 0f
        var tuneBurstAge = 99f

        var sfxTime = 99f
        var sfxDur = 0.55f
        var sfxPhase = 0.0
        var sfxPhaseB = 0.0
        var sfxType = 0

        try {
          while (!released) {
            if (pendingPickupChime) {
              pendingPickupChime = false
              sfxTime = 0f; sfxDur = 0.55f; sfxPhase = 0.0; sfxType = 0
            }
            if (pendingCrowHit) {
              pendingCrowHit = false
              sfxTime = 0f; sfxDur = 0.45f; sfxPhase = 0.0; sfxType = 1
            }
            if (pendingHorn) {
              pendingHorn = false
              sfxTime = 0f; sfxDur = 0.36f; sfxPhase = 0.0; sfxPhaseB = 0.0; sfxType = 2
            }
            if (pendingFanfare) {
              pendingFanfare = false
              sfxTime = 0f; sfxDur = 0.95f; sfxPhase = 0.0; sfxPhaseB = 0.0; sfxType = 3
            }
            if (pendingShutter) {
              pendingShutter = false
              sfxTime = 0f; sfxDur = 0.16f; sfxPhase = 0.0; sfxPhaseB = 0.0; sfxType = 4
            }
            if (pendingSurprise) {
              pendingSurprise = false
              sfxTime = 0f; sfxDur = 0.62f; sfxPhase = 0.0; sfxPhaseB = 0.0; sfxType = 5
            }
            if (pendingPaintRestore) {
              pendingPaintRestore = false
              sfxTime = 0f; sfxDur = 1.95f; sfxPhase = 0.0; sfxPhaseB = 0.0; sfxType = 6
            }
            if (pendingCatMeow) {
              pendingCatMeow = false
              sfxTime = 0f; sfxDur = 0.42f; sfxPhase = 0.0; sfxPhaseB = 0.0; sfxType = 7
            }
            if (pendingRadioTuneBurst) {
              pendingRadioTuneBurst = false
              tuneBurstAge = 0f
            }

            val active = targetActive
            val goalGain = if (active) 1f else 0f
            val sfxActive = sfxTime < sfxDur

            if (!active && masterGain < 0.002f && !sfxActive) {
              if (isPlaying) {
                track.pause()
                track.flush()
                isPlaying = false
              }
              Thread.sleep(35)
              continue
            }

            if (!isPlaying) {
              track.play()
              isPlaying = true
            }

            val spdGoal = abs(targetSpeed)
            val rainGoal = targetRain
            val engineGoal = if (targetInMenu) 0f else 1f
            val radioGoal = if (targetRadioEnabled) 1f else 0f
            val stationIdx = targetRadioStation
            val chapScore = CHAPTER_SCORES[targetChapterId.coerceIn(0, CHAPTER_SCORES.lastIndex)]
            val aiScore = if (stationIdx == RadioStation.AI_COMPOSER.ordinal) activeAiScore else null

            val ambTag = targetAmbTag
            val isNightAmb = ambTag == "night"
            val isWaterAmb = ambTag == "water" || ambTag == "sea"
            val isWindAmb = ambTag == "wind" || ambTag == "mountain"
            val aiBirdScale = aiScore?.birdDensity ?: 1.0f
            val aiBreezeScale = aiScore?.breezeLevel ?: 1.0f
            val aiNatureScale = aiScore?.natureMix ?: 1.0f
            val reverbMix = (aiScore?.reverbMix ?: 0.42f).coerceIn(0.28f, 0.72f)

            val birdScale = (if (isNightAmb) 0.46f else 1.15f) * aiBirdScale
            val cricketScale = if (isNightAmb) 1.55f else 0.92f
            val windScale = (if (isWindAmb) 1.45f else if (ambTag == "cafe" || ambTag == "rain") 0.72f else 1.05f) * aiBreezeScale
            val dtSample = 1f / sampleRate

            val stepDur =
              aiScore?.tempoStepSec ?: when (stationIdx) {
                0 -> chapScore.stepDur
                2 -> 0.25f
                3 -> 0.33f
                else -> 0.30f
              }
            val melPattern =
              aiScore?.melodyMidi ?: when (stationIdx) {
                0 -> chapScore.mel
                2 -> accordionMel
                3 -> romanceMel
                else -> classicalMel
              }
            val harmPattern =
              aiScore?.harmonyMidi ?: when (stationIdx) {
                0 -> chapScore.harm
                2 -> accordionHarm
                3 -> romanceHarm
                else -> classicalHarm
              }
            val bassPattern =
              aiScore?.bassMidi ?: when (stationIdx) {
                0 -> chapScore.bass
                2 -> accordionBass
                3 -> romanceBass
                else -> classicalBass
              }
            val effectiveTimbre = aiScore?.timbre ?: chapScore.timbre

            for (i in 0 until frameCount) {
              masterGain += (goalGain - masterGain) * 0.004f
              engineMix += (engineGoal - engineMix) * 0.0008f
              radioGain += (radioGoal - radioGain) * 0.0009f
              smoothSpeed += (spdGoal - smoothSpeed) * 0.0015f
              smoothRain += (rainGoal - smoothRain) * 0.001f

              // Slow smooth 8D azimuth orbital LFOs for surrounding immersion
              orbitMelPhase += (2.0 * PI * 0.085) / sampleRate
              orbitHarmPhase += (2.0 * PI * 0.068) / sampleRate
              breezePanPhase += (2.0 * PI * 0.055) / sampleRate
              if (orbitMelPhase > 2.0 * PI) orbitMelPhase -= 2.0 * PI
              if (orbitHarmPhase > 2.0 * PI) orbitHarmPhase -= 2.0 * PI
              if (breezePanPhase > 2.0 * PI) breezePanPhase -= 2.0 * PI

              // Feather-soft vintage electric-warm motor purr (centered softly beneath the music)
              var gearIdx = 0
              while (gearIdx < 4 && smoothSpeed > gearTop[gearIdx]) gearIdx++
              val gearMin = if (gearIdx == 0) 0f else gearTop[gearIdx - 1]
              val gearSpan = (gearTop[gearIdx] - gearMin).coerceAtLeast(1f)
              val rpmFrac = ((smoothSpeed - gearMin) / gearSpan).coerceIn(0f, 1f)
              val targetRpm = 0.22f + rpmFrac * 0.78f
              smoothRpm += (targetRpm - smoothRpm) * 0.0045f
              val glideFreq = 56.0 + smoothRpm * 52.0 + gearIdx * 3.5
              phase1 += (2.0 * PI * glideFreq) / sampleRate
              if (phase1 > 2.0 * PI) phase1 -= 2.0 * PI
              val engRaw = (sin(phase1) * 0.56 + sin(phase1 * 2.0) * 0.11).toFloat()
              val engGain = ((smoothSpeed / 38f).coerceIn(0.025f, 1f) * 0.0075f) * engineMix

              val whiteL = rng.nextFloat() * 2f - 1f
              val whiteR = rng.nextFloat() * 2f - 1f
              val whiteMid = (whiteL + whiteR) * 0.5f
              lpWind += (whiteMid - lpWind) * (0.020f + (smoothSpeed / 48f).coerceIn(0f, 1f) * 0.062f)
              val windGain = (smoothSpeed / 40f).coerceIn(0f, 1f) * 0.028f * engineMix

              // True stereo decorrelated 8D breeze & coastal/river surf
              breezeLfo += (2.0 * PI * 0.13) / sampleRate
              surfLfo += (2.0 * PI * 0.18) / sampleRate
              if (breezeLfo > 2.0 * PI) breezeLfo -= 2.0 * PI
              if (surfLfo > 2.0 * PI) surfLfo -= 2.0 * PI
              lpBreezeLA += (whiteL - lpBreezeLA) * 0.015f
              lpBreezeLB += (lpBreezeLA - lpBreezeLB) * 0.024f
              lpBreezeRA += (whiteR - lpBreezeRA) * 0.015f
              lpBreezeRB += (lpBreezeRA - lpBreezeRB) * 0.024f
              lpSurfLA += (whiteL - lpSurfLA) * 0.024f
              lpSurfLB += (lpSurfLA - lpSurfLB) * 0.035f
              lpSurfRA += (whiteR - lpSurfRA) * 0.024f
              lpSurfRB += (lpSurfRA - lpSurfRB) * 0.035f
              val breezeSwellL = (0.55 + 0.45 * sin(breezeLfo + breezePanPhase * 0.5)).toFloat()
              val breezeSwellR = (0.55 + 0.45 * sin(breezeLfo - breezePanPhase * 0.5)).toFloat()
              val breezeGain = (1f - smoothRain * 0.40f) * 0.060f * windScale
              val surfGainL = if (isWaterAmb) (0.032f + 0.044f * (0.5f + 0.5f * sin(surfLfo).toFloat())) else 0f
              val surfGainR = if (isWaterAmb) (0.032f + 0.044f * (0.5f + 0.5f * sin(surfLfo + 0.8).toFloat())) else 0f

              // Soft summer meadow cicadas / warm evening crickets with wide stereo field
              val natureQuietness = (1f - smoothRain * 0.65f).coerceIn(0.20f, 1f)
              cicadaPhaseA += (2.0 * PI * 3640.0) / sampleRate
              cicadaPhaseB += (2.0 * PI * 3810.0) / sampleRate
              cicadaPulseLfo += (2.0 * PI * 14.0) / sampleRate
              cicadaSwellLfo += (2.0 * PI * 0.21) / sampleRate
              if (cicadaPhaseA > 2.0 * PI) cicadaPhaseA -= 2.0 * PI
              if (cicadaPhaseB > 2.0 * PI) cicadaPhaseB -= 2.0 * PI
              if (cicadaPulseLfo > 2.0 * PI) cicadaPulseLfo -= 2.0 * PI
              if (cicadaSwellLfo > 2.0 * PI) cicadaSwellLfo -= 2.0 * PI
              val cicadaPulse = (0.5 + 0.5 * sin(cicadaPulseLfo)).toFloat()
              val cicadaSwell = ((0.35 + 0.65 * sin(cicadaSwellLfo)).coerceIn(0.0, 1.0)).toFloat()
              val cicadaL = (sin(cicadaPhaseA) * 0.72 + sin(cicadaPhaseB) * 0.35).toFloat() * cicadaPulse * cicadaSwell * 0.011f * natureQuietness * cricketScale
              val cicadaR = (sin(cicadaPhaseB) * 0.72 + sin(cicadaPhaseA) * 0.35).toFloat() * cicadaPulse * cicadaSwell * 0.011f * natureQuietness * cricketScale

              // Three 3D-spatialized bird species fluttering Left <-> Right across the painted valley
              var birdL = 0f
              var birdR = 0f
              if (natureQuietness > 0.22f) {
                bird1Cooldown -= dtSample
                if (bird1Cooldown <= 0f && bird1Timer >= bird1Dur) {
                  bird1Timer = 0f
                  bird1Dur = 0.48f
                  bird1Phase = 0.0
                  bird1BaseFreq = 1960.0 + rng.nextDouble() * 440.0
                  bird1Pan = (rng.nextFloat() * 1.56f) - 0.78f
                  bird1Cooldown = (1.6f + rng.nextFloat() * 2.0f) / birdScale.coerceIn(0.35f, 1.8f)
                }
                bird2Cooldown -= dtSample
                if (bird2Cooldown <= 0f && bird2Timer >= bird2Dur) {
                  bird2Timer = 0f
                  bird2Dur = 0.30f
                  bird2Phase = 0.0
                  bird2BaseFreq = 2600.0 + rng.nextDouble() * 480.0
                  bird2Pan = (rng.nextFloat() * 1.56f) - 0.78f
                  bird2Cooldown = (2.1f + rng.nextFloat() * 2.6f) / birdScale.coerceIn(0.35f, 1.8f)
                }
                bird3Cooldown -= dtSample
                if (bird3Cooldown <= 0f && bird3Timer >= bird3Dur) {
                  bird3Timer = 0f
                  bird3Dur = 0.54f
                  bird3Phase = 0.0
                  bird3BaseFreq = 1220.0 + rng.nextDouble() * 220.0
                  bird3Pan = (rng.nextFloat() * 1.36f) - 0.68f
                  bird3Cooldown = (3.4f + rng.nextFloat() * 3.0f) / birdScale.coerceIn(0.35f, 1.8f)
                }
              }
              if (bird1Timer < bird1Dur) {
                val nPos = when {
                  bird1Timer < 0.14f -> bird1Timer / 0.14f
                  bird1Timer in 0.17f..0.31f -> (bird1Timer - 0.17f) / 0.14f
                  bird1Timer > 0.34f -> (bird1Timer - 0.34f) / 0.14f
                  else -> -1f
                }
                if (nPos in 0f..1f) {
                  val pitchStep = when {
                    bird1Timer > 0.34f -> 380.0
                    bird1Timer > 0.17f -> 190.0
                    else -> 0.0
                  }
                  val f = bird1BaseFreq + sin(nPos * PI) * 510.0 + pitchStep
                  bird1Phase += (2.0 * PI * f) / sampleRate
                  if (bird1Phase > 2.0 * PI) bird1Phase -= 2.0 * PI
                  val env = sin(nPos * PI).toFloat()
                  val s = (sin(bird1Phase) * 0.048 * env * natureQuietness).toFloat()
                  val lGain = (0.72f - bird1Pan * 0.42f).coerceIn(0.25f, 1.0f)
                  val rGain = (0.72f + bird1Pan * 0.42f).coerceIn(0.25f, 1.0f)
                  birdL += s * lGain
                  birdR += s * rGain
                }
                bird1Timer += dtSample
              }
              if (bird2Timer < bird2Dur) {
                val nPos = if (bird2Timer < 0.12f) bird2Timer / 0.12f else if (bird2Timer > 0.17f) (bird2Timer - 0.17f) / 0.13f else -1f
                if (nPos in 0f..1f) {
                  val f = bird2BaseFreq + sin(nPos * PI) * 620.0 + (if (bird2Timer > 0.17f) 260.0 else 0.0)
                  bird2Phase += (2.0 * PI * f) / sampleRate
                  if (bird2Phase > 2.0 * PI) bird2Phase -= 2.0 * PI
                  val env = sin(nPos * PI).toFloat()
                  val s = (sin(bird2Phase) * 0.038 * env * natureQuietness).toFloat()
                  val lGain = (0.72f - bird2Pan * 0.42f).coerceIn(0.25f, 1.0f)
                  val rGain = (0.72f + bird2Pan * 0.42f).coerceIn(0.25f, 1.0f)
                  birdL += s * lGain
                  birdR += s * rGain
                }
                bird2Timer += dtSample
              }
              if (bird3Timer < bird3Dur) {
                val nPos = if (bird3Timer < 0.22f) bird3Timer / 0.22f else if (bird3Timer > 0.28f) (bird3Timer - 0.28f) / 0.26f else -1f
                if (nPos in 0f..1f) {
                  val f = bird3BaseFreq + sin(nPos * PI) * 155.0 - (if (bird3Timer > 0.28f) 85.0 else 0.0)
                  bird3Phase += (2.0 * PI * f) / sampleRate
                  if (bird3Phase > 2.0 * PI) bird3Phase -= 2.0 * PI
                  val env = sin(nPos * PI).toFloat()
                  val s = (sin(bird3Phase) * 0.036 * env * natureQuietness).toFloat()
                  val lGain = (0.74f - bird3Pan * 0.36f).coerceIn(0.30f, 1.0f)
                  val rGain = (0.74f + bird3Pan * 0.36f).coerceIn(0.30f, 1.0f)
                  birdL += s * lGain
                  birdR += s * rGain
                }
                bird3Timer += dtSample
              }

              hpRainL = 0.72f * (hpRainL + whiteL - prevNoiseL)
              hpRainR = 0.72f * (hpRainR + whiteR - prevNoiseR)
              prevNoiseL = whiteL
              prevNoiseR = whiteR
              val rainGain = smoothRain * 0.088f

              val countrysideL =
                (lpBreezeLB * breezeGain * breezeSwellL + lpSurfLB * surfGainL + cicadaL + birdL * birdScale) *
                  volNature *
                  aiNatureScale
              val countrysideR =
                (lpBreezeRB * breezeGain * breezeSwellR + lpSurfRB * surfGainR + cicadaR + birdR * birdScale) *
                  volNature *
                  aiNatureScale

              // Polyphonic 8D Spatial Impressionist Synthesizer + Cross-Fed Stereo Hall Reverb
              var radioSampleL = 0f
              var radioSampleR = 0f
              if (radioGain > 0.003f) {
                radioStepTime += dtSample
                if (radioStepTime >= stepDur) {
                  radioStepTime -= stepDur
                  radioStepIdx = (radioStepIdx + 1) % melPattern.size
                  val nextMel = melPattern[radioStepIdx]
                  if (nextMel > 0) {
                    activeMelMidi = nextMel
                    melAttackAge = 0f
                  }
                  val nextHarm = harmPattern[radioStepIdx % harmPattern.size]
                  if (nextHarm > 0) {
                    activeHarmMidi = nextHarm
                    harmAttackAge = 0f
                  }
                  val nextBass = bassPattern[radioStepIdx % bassPattern.size]
                  if (nextBass > 0) {
                    activeBassMidi = nextBass
                    activeChordMidi = nextBass + 7
                    bassAttackAge = 0f
                  }
                }
                melAttackAge += dtSample
                harmAttackAge += dtSample
                bassAttackAge += dtSample

                vibratoPhase += (2.0 * PI * 4.8) / sampleRate
                if (vibratoPhase > 2.0 * PI) vibratoPhase -= 2.0 * PI
                val vib = 1.0 + 0.0028 * sin(vibratoPhase)

                val fMel = midiFreq[activeMelMidi.coerceIn(24, 110)] * vib
                val fHarm = midiFreq[activeHarmMidi.coerceIn(24, 110)]
                val fBass = midiFreq[activeBassMidi.coerceIn(24, 110)]
                val fChord = midiFreq[activeChordMidi.coerceIn(24, 110)]

                melPhaseA += (2.0 * PI * fMel) / sampleRate
                val isAccordion = (stationIdx == 2) || ((stationIdx == 0 || stationIdx == 4) && effectiveTimbre == 2)
                val detune = if (isAccordion) 1.0046 else 2.0
                melPhaseB += (2.0 * PI * fMel * detune) / sampleRate
                melPhaseC += (2.0 * PI * fMel * 1.0022) / sampleRate
                harmPhase += (2.0 * PI * fHarm) / sampleRate
                bassPhase += (2.0 * PI * fBass) / sampleRate
                chordPhase += (2.0 * PI * fChord) / sampleRate
                if (melPhaseA > 2.0 * PI) melPhaseA -= 2.0 * PI
                if (melPhaseB > 2.0 * PI) melPhaseB -= 2.0 * PI
                if (melPhaseC > 2.0 * PI) melPhaseC -= 2.0 * PI
                if (harmPhase > 2.0 * PI) harmPhase -= 2.0 * PI
                if (bassPhase > 2.0 * PI) bassPhase -= 2.0 * PI
                if (chordPhase > 2.0 * PI) chordPhase -= 2.0 * PI

                val melVoice: Float
                val harmVoice: Float
                val bassVoice: Float
                when {
                  isAccordion -> {
                    val reedA = sin(melPhaseA) + 0.34 * sin(melPhaseA * 2.0) + 0.12 * sin(melPhaseA * 3.0)
                    val reedB = sin(melPhaseB) + 0.32 * sin(melPhaseB * 2.0) + 0.10 * sin(melPhaseB * 3.0)
                    val bellowsEnv = (melAttackAge / 0.032f).coerceIn(0f, 1f) * exp(-melAttackAge * 1.15f)
                    melVoice = ((reedA + reedB) * 0.30).toFloat() * bellowsEnv
                    val harmEnv = (harmAttackAge / 0.035f).coerceIn(0f, 1f) * exp(-harmAttackAge * 1.75f)
                    harmVoice = (sin(harmPhase) * 0.58 + sin(harmPhase * 2.0) * 0.18).toFloat() * harmEnv
                    val oomPahEnv = (bassAttackAge / 0.020f).coerceIn(0f, 1f) * exp(-bassAttackAge * 3.6f)
                    bassVoice = ((sin(bassPhase) * 0.72 + sin(chordPhase) * 0.36) * oomPahEnv).toFloat()
                  }
                  (stationIdx == 0 || stationIdx == 4) && effectiveTimbre == 1 -> {
                    // Rich orchestral violin + ensemble shimmer + flute counter-melody
                    val bowOsc = sin(melPhaseA) * 0.48 + sin(melPhaseC) * 0.30 + sin(melPhaseA * 2.0) * 0.16 + sin(melPhaseA * 3.0) * 0.06
                    val bowEnv = (melAttackAge / 0.055f).coerceIn(0f, 1f) * exp(-melAttackAge * 1.18f)
                    melVoice = bowOsc.toFloat() * bowEnv
                    val fluteEnv = (harmAttackAge / 0.045f).coerceIn(0f, 1f) * exp(-harmAttackAge * 1.60f)
                    harmVoice = (sin(harmPhase) * 0.76 + sin(harmPhase * 2.0) * 0.14).toFloat() * fluteEnv
                    val pizzEnv = (bassAttackAge / 0.014f).coerceIn(0f, 1f) * exp(-bassAttackAge * 3.1f)
                    bassVoice = ((sin(bassPhase) * 0.68 + sin(chordPhase) * 0.36) * pizzEnv).toFloat()
                  }
                  (stationIdx == 0 || stationIdx == 4) && (effectiveTimbre == 3 || effectiveTimbre == 4) -> {
                    // Warm Impressionist Felt Piano + Acoustic Cello
                    val pianoOsc = sin(melPhaseA) * 0.56 + sin(melPhaseC) * 0.22 + sin(melPhaseB) * 0.18 + sin(melPhaseA * 3.0) * 0.04
                    val pianoEnv = (melAttackAge / 0.014f).coerceIn(0f, 1f) * exp(-melAttackAge * 1.75f)
                    melVoice = pianoOsc.toFloat() * pianoEnv
                    val padEnv = (harmAttackAge / 0.040f).coerceIn(0f, 1f) * exp(-harmAttackAge * 1.65f)
                    harmVoice = (sin(harmPhase) * 0.70 + sin(harmPhase * 2.0) * 0.18).toFloat() * padEnv
                    val celloEnv = (bassAttackAge / 0.022f).coerceIn(0f, 1f) * exp(-bassAttackAge * 2.4f)
                    bassVoice = ((sin(bassPhase) * 0.70 + sin(chordPhase) * 0.35) * celloEnv).toFloat()
                  }
                  stationIdx == 3 -> {
                    val leadOsc = sin(melPhaseA) * 0.54 + sin(melPhaseC) * 0.26 + sin(melPhaseB) * 0.20
                    val leadEnv = (melAttackAge / 0.045f).coerceIn(0f, 1f) * exp(-melAttackAge * 1.28f)
                    melVoice = leadOsc.toFloat() * leadEnv
                    val harmEnv = (harmAttackAge / 0.035f).coerceIn(0f, 1f) * exp(-harmAttackAge * 1.85f)
                    harmVoice = (sin(harmPhase) * 0.68 + sin(harmPhase * 2.0) * 0.12).toFloat() * harmEnv
                    val pluckEnv = (bassAttackAge / 0.008f).coerceIn(0f, 1f) * exp(-bassAttackAge * 4.2f)
                    bassVoice = ((sin(bassPhase) * 0.66 + sin(chordPhase) * 0.40) * pluckEnv).toFloat()
                  }
                  else -> {
                    // Classical Harp + Romantic Celesta & Strings
                    val harpOsc = sin(melPhaseA) * 0.54 + sin(melPhaseC) * 0.22 + sin(melPhaseB) * 0.20 + sin(melPhaseA * 3.0) * 0.04
                    val harpEnv = (melAttackAge / 0.015f).coerceIn(0f, 1f) * exp(-melAttackAge * 1.78f)
                    melVoice = harpOsc.toFloat() * harpEnv
                    val celestaEnv = (harmAttackAge / 0.018f).coerceIn(0f, 1f) * exp(-harmAttackAge * 2.05f)
                    harmVoice = (sin(harmPhase) * 0.74 + sin(harmPhase * 2.0) * 0.16).toFloat() * celestaEnv
                    val arpEnv = (bassAttackAge / 0.016f).coerceIn(0f, 1f) * exp(-bassAttackAge * 2.6f)
                    bassVoice = ((sin(bassPhase) * 0.66 + sin(chordPhase) * 0.36) * arpEnv).toFloat()
                  }
                }

                var tuneStatic = 0f
                if (tuneBurstAge < 0.14f) {
                  val burstEnv = sin((tuneBurstAge / 0.14f) * PI).toFloat()
                  tuneStatic = whiteMid * 0.036f * burstEnv
                  tuneBurstAge += dtSample
                }

                // True 8D Binaural ITD + ILD + Head-Shadow orbital positioning on Melody & Harmony
                melDelayBuf[itdIdx] = melVoice * 0.165f
                harmDelayBuf[itdIdx] = harmVoice * 0.095f

                val panMel = (sin(orbitMelPhase) * 0.76).toFloat()
                val panHarm = (-sin(orbitHarmPhase) * 0.72).toFloat()
                val melItdSamples = (abs(panMel) * 13f).toInt().coerceIn(0, itdLen - 2)
                val harmItdSamples = (abs(panHarm) * 12f).toInt().coerceIn(0, itdLen - 2)
                val melDelayed = melDelayBuf[(itdIdx - melItdSamples + itdLen) % itdLen]
                val harmDelayed = harmDelayBuf[(itdIdx - harmItdSamples + itdLen) % itdLen]
                melShadowLp += (melDelayed - melShadowLp) * 0.42f
                harmShadowLp += (harmDelayed - harmShadowLp) * 0.42f
                itdIdx = (itdIdx + 1) % itdLen

                val melDirect = melVoice * 0.165f
                val harmDirect = harmVoice * 0.095f
                val melGainL = (0.76f - panMel * 0.36f)
                val melGainR = (0.76f + panMel * 0.36f)
                val melL = (if (panMel <= 0f) melDirect else melShadowLp) * melGainL
                val melR = (if (panMel >= 0f) melDirect else melShadowLp) * melGainR

                val harmGainL = (0.76f - panHarm * 0.35f)
                val harmGainR = (0.76f + panHarm * 0.35f)
                val harmL = (if (panHarm <= 0f) harmDirect else harmShadowLp) * harmGainL
                val harmR = (if (panHarm >= 0f) harmDirect else harmShadowLp) * harmGainR

                val bassCenter = bassVoice * 0.105f
                val dryL = melL + harmL + bassCenter + tuneStatic * 0.9f
                val dryR = melR + harmR + bassCenter * 0.98f + tuneStatic * 1.1f

                // Coprime cross-fed Stereo Schroeder Hall Reverb
                val tapLA = reverbBufL[(reverbIdx - 1913 + reverbLen) % reverbLen]
                val tapLB = reverbBufL[(reverbIdx - 3217 + reverbLen) % reverbLen]
                val tapLC = reverbBufR[(reverbIdx - 2543 + reverbLen) % reverbLen]
                val tapRA = reverbBufR[(reverbIdx - 2111 + reverbLen) % reverbLen]
                val tapRB = reverbBufR[(reverbIdx - 3557 + reverbLen) % reverbLen]
                val tapRC = reverbBufL[(reverbIdx - 2797 + reverbLen) % reverbLen]

                val wetRawL = tapLA * 0.46f + tapLB * 0.32f + tapLC * 0.22f
                val wetRawR = tapRA * 0.46f + tapRB * 0.32f + tapRC * 0.22f
                reverbLpL += (wetRawL - reverbLpL) * 0.34f
                reverbLpR += (wetRawR - reverbLpR) * 0.34f
                reverbBufL[reverbIdx] = dryL + reverbLpL * 0.34f + reverbLpR * 0.10f
                reverbBufR[reverbIdx] = dryR + reverbLpR * 0.34f + reverbLpL * 0.10f
                reverbIdx = (reverbIdx + 1) % reverbLen

                val blendedL = dryL * (1f - reverbMix * 0.35f) + reverbLpL * reverbMix
                val blendedR = dryR * (1f - reverbMix * 0.35f) + reverbLpR * reverbMix
                radioLpL += (blendedL - radioLpL) * 0.54f
                radioLpR += (blendedR - radioLpR) * 0.54f
                radioSampleL = radioLpL * radioGain * volMusic
                radioSampleR = radioLpR * radioGain * volMusic
              }

              var sfxL = 0f
              var sfxR = 0f
              if (sfxTime < sfxDur) {
                when (sfxType) {
                  1 -> {
                    val f = 300.0 - 190.0 * (sfxTime / 0.25f).coerceIn(0f, 1f)
                    sfxPhase += (2.0 * PI * f) / sampleRate
                    if (sfxPhase > 2.0 * PI) sfxPhase -= 2.0 * PI
                    val env = exp(-sfxTime * 7.5f) * (sfxTime / 0.015f).coerceIn(0f, 1f)
                    val s = (sin(sfxPhase) * 0.24 * env).toFloat()
                    sfxL = s; sfxR = s
                  }
                  2 -> {
                    sfxPhase += (2.0 * PI * 392.0) / sampleRate
                    sfxPhaseB += (2.0 * PI * 493.88) / sampleRate
                    if (sfxPhase > 2.0 * PI) sfxPhase -= 2.0 * PI
                    if (sfxPhaseB > 2.0 * PI) sfxPhaseB -= 2.0 * PI
                    val attack = (sfxTime / 0.02f).coerceIn(0f, 1f)
                    val release = ((sfxDur - sfxTime) / 0.08f).coerceIn(0f, 1f)
                    sfxL = (sin(sfxPhase) * 0.14 + sin(sfxPhaseB) * 0.08).toFloat() * attack * release
                    sfxR = (sin(sfxPhaseB) * 0.14 + sin(sfxPhase) * 0.08).toFloat() * attack * release
                  }
                  3 -> {
                    val f =
                      when {
                        sfxTime < 0.13f -> 523.25
                        sfxTime < 0.26f -> 659.25
                        sfxTime < 0.39f -> 783.99
                        else -> 1046.50
                      }
                    sfxPhase += (2.0 * PI * f) / sampleRate
                    if (sfxPhase > 2.0 * PI) sfxPhase -= 2.0 * PI
                    val env = exp(-sfxTime * 2.8f) * (sfxTime / 0.015f).coerceIn(0f, 1f)
                    val s = (sin(sfxPhase) * 0.24 * env).toFloat()
                    sfxL = s * 1.05f; sfxR = s * 0.95f
                  }
                  4 -> {
                    val env = exp(-sfxTime * 34f)
                    val clickPitch = if (sfxTime < 0.05f) 1650.0 else 920.0
                    sfxPhase += (2.0 * PI * clickPitch) / sampleRate
                    if (sfxPhase > 2.0 * PI) sfxPhase -= 2.0 * PI
                    val s = ((whiteMid * 0.45f + sin(sfxPhase).toFloat() * 0.55f) * 0.28f * env)
                    sfxL = s; sfxR = s
                  }
                  5 -> {
                    val f =
                      when {
                        sfxTime < 0.16f -> 523.25
                        sfxTime < 0.34f -> 659.25
                        else -> 783.99
                      }
                    sfxPhase += (2.0 * PI * f) / sampleRate
                    if (sfxPhase > 2.0 * PI) sfxPhase -= 2.0 * PI
                    val env = exp(-sfxTime * 4.2f) * (sfxTime / 0.015f).coerceIn(0f, 1f)
                    val s = (sin(sfxPhase) * 0.20 * env).toFloat()
                    sfxL = s; sfxR = s
                  }
                  6 -> {
                    // Ascending golden 8D Impressionist harp + celesta arpeggio swirling L <-> R during brush touch
                    val notes = doubleArrayOf(392.00, 493.88, 587.33, 659.25, 783.99, 987.77, 1174.66)
                    val step = ((sfxTime / 0.18f).toInt()).coerceIn(0, notes.lastIndex)
                    val localT = sfxTime - step * 0.18f
                    val fA = notes[step]
                    val fB = notes[minOf(step + 2, notes.lastIndex)]
                    sfxPhase += (2.0 * PI * fA) / sampleRate
                    sfxPhaseB += (2.0 * PI * fB) / sampleRate
                    if (sfxPhase > 2.0 * PI) sfxPhase -= 2.0 * PI
                    if (sfxPhaseB > 2.0 * PI) sfxPhaseB -= 2.0 * PI
                    val noteEnv = exp(-localT * 4.2f) * (localT / 0.012f).coerceIn(0f, 1f)
                    val masterTail = ((sfxDur - sfxTime) / 0.45f).coerceIn(0f, 1f)
                    val sweepPan = sin((sfxTime / sfxDur) * PI * 2.0).toFloat() * 0.55f
                    val shimmer = (sin(sfxPhase) * 0.65 + sin(sfxPhase * 2.0) * 0.18 + sin(sfxPhaseB) * 0.35).toFloat() * 0.24f * noteEnv * masterTail
                    sfxL = shimmer * (0.85f - sweepPan * 0.40f)
                    sfxR = shimmer * (0.85f + sweepPan * 0.40f)
                  }
                  7 -> {
                    val u = (sfxTime / sfxDur).coerceIn(0f, 1f)
                    val f = 560.0 + sin(u * PI) * 340.0 - u * 150.0
                    sfxPhase += (2.0 * PI * f) / sampleRate
                    if (sfxPhase > 2.0 * PI) sfxPhase -= 2.0 * PI
                    val env = sin(u * PI).pow(0.8).toFloat()
                    val tone = sin(sfxPhase) * 0.72 + sin(sfxPhase * 2.0) * 0.22 + sin(sfxPhase * 3.0) * 0.06
                    val s = (tone * 0.19 * env).toFloat()
                    sfxL = s * 0.85f; sfxR = s * 1.12f
                  }
                  else -> {
                    val f = 880.0 + 440.0 * (sfxTime / 0.16f).coerceIn(0f, 1f)
                    sfxPhase += (2.0 * PI * f) / sampleRate
                    if (sfxPhase > 2.0 * PI) sfxPhase -= 2.0 * PI
                    val env = exp(-sfxTime * 6.0f) * (sfxTime / 0.015f).coerceIn(0f, 1f)
                    val s = (sin(sfxPhase) * 0.24 * env).toFloat()
                    sfxL = s; sfxR = s
                  }
                }
                sfxTime += 1f / sampleRate
              }

              val ambientL =
                (engRaw * engGain + lpWind * windGain + hpRainL * rainGain * volNature + countrysideL + radioSampleL) *
                  masterGain *
                  volMaster
              val ambientR =
                (engRaw * engGain + lpWind * windGain + hpRainR * rainGain * volNature + countrysideR + radioSampleR) *
                  masterGain *
                  volMaster
              val mixedL = ambientL + (if (active || sfxActive) sfxL * volMaster else 0f)
              val mixedR = ambientR + (if (active || sfxActive) sfxR * volMaster else 0f)
              pcm[i * 2] = (mixedL.coerceIn(-0.92f, 0.92f) * 32767f).toInt().toShort()
              pcm[i * 2 + 1] = (mixedR.coerceIn(-0.92f, 0.92f) * 32767f).toInt().toShort()
            }

            track.write(pcm, 0, pcm.size)
          }
        } catch (_: Throwable) {
          // Audio playback stopped gracefully
        } finally {
          try {
            track.stop()
          } catch (_: Throwable) {}
          track.release()
        }
      }
  }

  fun update(
    speed: Float,
    rain: Float,
    soundEnabled: Boolean,
    paused: Boolean,
    inMenu: Boolean = false,
    radioEnabled: Boolean = targetRadioEnabled,
    radioStation: Int = targetRadioStation,
    chapterId: Int = targetChapterId,
    ambTag: String = targetAmbTag,
  ) {
    targetSpeed = speed
    targetRain = rain
    targetInMenu = inMenu
    targetRadioEnabled = radioEnabled
    targetRadioStation = radioStation.coerceIn(0, RadioStation.entries.lastIndex)
    targetChapterId = chapterId.coerceIn(0, CHAPTER_SCORES.lastIndex)
    targetAmbTag = ambTag
    targetActive = soundEnabled && !paused
  }

  fun release() {
    released = true
    targetActive = false
    workerThread?.interrupt()
    workerThread = null
  }
}
