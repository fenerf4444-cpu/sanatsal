package com.example.game

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.round
import kotlin.math.sin
import kotlin.random.Random

enum class MissionMode {
  INTRO,
  PLAY,
  WON,
  LOST,
}

enum class SurpriseKind {
  BIRD_FLOCK,
  ANIMAL_HERD,
  PETAL_SWIRL,
  BONUS_STAR,
  WAVING_VILLAGER,
}

data class CollectibleItem(
  var x: Float,
  var z: Float,
  val bx: Float,
  val bz: Float,
  var y: Float,
  var yaw: Float = 0f,
  var taken: Boolean = false,
)

data class DiveCrow(
  val itemIdx: Int,
  val radius: Float,
  val phase: Float,
  val speed: Float,
  val dip: Float,
  var x: Float = 0f,
  var y: Float = 99f,
  var z: Float = 0f,
  var heading: Float = 0f,
)

data class DeliveryHomePoint(
  val x: Float,
  val z: Float,
  val y: Float,
)

data class SurpriseState(
  val id: Int = 0,
  val kind: SurpriseKind? = null,
  val labelTr: String = "",
  val worldX: Float = 0f,
  val worldZ: Float = 0f,
)

data class ColorZone(
  val id: Int,
  val x: Float,
  val z: Float,
  var y: Float,
  val radius: Float = 11.8f,
  var restored: Boolean = false,
  var restoreProgress: Float = 0f,
  val titleTr: String = "Renksiz Tuval",
)

data class MissionSnapshot(
  val chapter: VanGoghLandscape = VanGoghLandscape.SUNFLOWERS,
  val missionIndex: Int = 0,
  val missionSpec: MissionSpec = VanGoghLandscape.SUNFLOWERS.missionAt(0),
  val mode: MissionMode = MissionMode.INTRO,
  val playMode: GamePlayMode = GamePlayMode.ADVENTURE,
  val collected: Int = 0,
  val goal: Int = 10,
  val carryingDeliverables: Int = 0,
  val photoHoldProgress: Float = 0f,
  val insidePhotoSpot: Boolean = false,
  val timeRemainingSec: Int = 90,
  val nearestBearingRad: Float = 0f,
  val nearestDistanceM: Float = 0f,
  val hasTarget: Boolean = false,
  val targetHomeX: Float? = null,
  val targetHomeZ: Float? = null,
  val eventNoticeId: Int = 0,
  val lastEventWasPenalty: Boolean = false,
  val lastEventBonusSec: Int = 0,
  val lastEventText: String = "",
  val letterNoticeId: Int = 0,
  val activeLetterText: String = "",
  val surpriseNoticeId: Int = 0,
  val activeSurpriseText: String = "",
  val completedChapters: Set<VanGoghLandscape> = emptySet(),
  val restoredZones: Int = 0,
  val totalZones: Int = 0,
  val nearUnpaintedZone: Boolean = false,
  val nearestUnpaintedTitle: String = "",
  val nearestUnpaintedDistM: Float = 0f,
  val isCutsceneActive: Boolean = false,
  val cutsceneProgress: Float = 0f,
  val cutsceneCaptionTr: String = "",
  val brushScore: Int = 0,
  val earnedStars: Int = 1,
  val colorZonesForMap: List<MiniMapDrop> = emptyList(),
)

class LevelMissionState {
  var chapter: VanGoghLandscape = VanGoghLandscape.SUNFLOWERS
    private set

  var missionIndex: Int = 0
    private set

  val missionSpec: MissionSpec
    get() = chapter.missionAt(missionIndex)

  var mode: MissionMode = MissionMode.INTRO
    private set

  var playMode: GamePlayMode = GamePlayMode.ADVENTURE
    private set

  var collected: Int = 0
    private set

  var carryingDeliverables: Int = 0
    private set

  var timeRemaining: Float = 90f
    private set

  var photoHoldProgress: Float = 0f
    private set

  var insidePhotoSpot: Boolean = false
    private set

  var deliveryHome: DeliveryHomePoint? = null
    private set

  val completedChapters = LinkedHashSet<VanGoghLandscape>()
  val items = ArrayList<CollectibleItem>(20)
  val crows = ArrayList<DiveCrow>(48)
  val colorZones = ArrayList<ColorZone>(4)

  var cutsceneActive: Boolean = false
    private set
  var cutsceneTimer: Float = 0f
    private set
  var cutsceneCaptionTr: String = ""
    private set
  var activeCutsceneZoneIdx: Int = -1
    private set
  var brushScore: Int = 0
    private set

  private var hitCooldown = 0f
  private var elapsed = 0f
  private var playElapsed = 0f
  private var eventCounter = 0
  private var lastEventPenalty = false
  private var lastEventBonus = 0
  private var lastEventText = ""

  private var letterCounter = 0
  private var activeLetterText = ""
  private val lettersShown = BooleanArray(3)

  private var surpriseCounter = 0
  private var surpriseCooldown = 14f
  private var activeSurpriseText = ""
  private var bonusStarPos: Pair<Float, Float>? = null

  fun loadChapter(
    newChapter: VanGoghLandscape,
    showIntro: Boolean = true,
    newPlayMode: GamePlayMode = playMode,
    newMissionIndex: Int = 0,
  ) {
    chapter = newChapter
    TerrainMath.activeTerrainProfile = newChapter.terrainProfile
    missionIndex = newMissionIndex.coerceIn(0, newChapter.missions.lastIndex)
    playMode = newPlayMode
    collected = 0
    carryingDeliverables = 0
    photoHoldProgress = 0f
    insidePhotoSpot = false
    timeRemaining = missionSpec.timeSec.toFloat()
    hitCooldown = 0f
    playElapsed = 0f
    cutsceneActive = false
    cutsceneTimer = 0f
    cutsceneCaptionTr = ""
    activeCutsceneZoneIdx = -1
    brushScore = 0
    lettersShown.fill(false)
    activeLetterText = ""
    surpriseCooldown = 12f
    activeSurpriseText = ""
    mode = if (showIntro) MissionMode.INTRO else MissionMode.PLAY
    placeItems()
  }

  fun startPlaying() {
    if (mode == MissionMode.INTRO) {
      mode = MissionMode.PLAY
    }
  }

  fun triggerPhotoCaptureFromHud(
    car: CarPhysicsState,
    onPickup: () -> Unit,
  ): Boolean = triggerPhotoCaptureFromPose(car.x, car.z, onPickup)

  fun triggerPhotoCaptureFromPose(
    playerX: Float,
    playerZ: Float,
    onPickup: () -> Unit,
  ): Boolean {
    if (mode != MissionMode.PLAY || missionSpec.kind != MissionKind.PHOTO) return false
    for (it in items) {
      if (!it.taken && hypot(it.x - playerX, it.z - playerZ) < 11.5f) {
        it.taken = true
        collected++
        photoHoldProgress = 0f
        insidePhotoSpot = false
        eventCounter++
        lastEventPenalty = false
        lastEventBonus = 0
        lastEventText = "Kare yakalandı! ($collected/${missionSpec.goal})"
        onPickup()
        checkWinState()
        return true
      }
    }
    return false
  }

  private fun ensureDryLandCoords(
    rawX: Float,
    rawZ: Float,
    preferredZ: Float = rawZ,
  ): Pair<Float, Float> {
    var x = rawX
    var z = preferredZ
    if (chapter.waterMode != WaterMode.NONE && TerrainMath.heightAt(x, z) < -0.20f) {
      // Shift onto safe inland side of the winding road so collectibles never submerge under river/sea
      val rx = TerrainMath.roadOffsetX(z)
      val off = x - rx
      val leftCandidate = rx - kotlin.math.abs(off).coerceIn(3.2f, 22.0f)
      x =
        if (TerrainMath.heightAt(leftCandidate, z) >= -0.15f) {
          leftCandidate
        } else {
          rx
        }
    }
    return Pair(x, z)
  }

  private fun placeItems() {
    items.clear()
    crows.clear()
    colorZones.clear()
    deliveryHome = null
    bonusStarPos = null

    val zoneTitles =
      listOf(
        "Solgun Köşe Tuvali",
        "Kurşun Kalem Vadisi",
      )
    val zoneCoords =
      listOf(
        -26f to -6.8f,
        -72f to 7.2f,
      )
    for ((idx, pair) in zoneCoords.withIndex()) {
      val (zz, sideOff) = pair
      val rawX = TerrainMath.roadOffsetX(zz) + sideOff
      val (zx, safeZ) = ensureDryLandCoords(rawX, zz)
      colorZones.add(
        ColorZone(
          id = idx,
          x = zx,
          z = safeZ,
          y = TerrainMath.effectiveGroundHeight(zx, safeZ),
          radius = 12.2f,
          restored = false,
          restoreProgress = 0f,
          titleTr = zoneTitles[idx],
        )
      )
    }

    val spec = missionSpec
    val rng = Random(4200 + chapter.id * 97 + missionIndex * 31)

    when (spec.kind) {
      MissionKind.COLLECT -> {
        val n = spec.goal + 2
        for (i in 0 until n) {
          val a = (i.toFloat() / n) * (2f * PI.toFloat()) + rng.nextFloat() * 0.4f
          val r = if (i == 0) 24f else 42f + rng.nextFloat() * 145f
          var x = sin(a) * r
          var z = -cos(a) * r
          if (spec.onRoad) {
            if (i < 4) {
              val lz = -22f - i * 24f
              x = TerrainMath.roadOffsetX(lz) + (if (i % 2 == 0) 3.4f else -3.4f)
              z = lz
            } else if (rng.nextFloat() < 0.55f) {
              val k = round((x - TerrainMath.roadOffsetX(z)) / TerrainMath.GRID_X)
              x = TerrainMath.roadOffsetX(z) + k * TerrainMath.GRID_X + 3.4f
            } else {
              val k = round((z - TerrainMath.roadOffsetZ(x)) / TerrainMath.GRID_Z)
              z = TerrainMath.roadOffsetZ(x) + k * TerrainMath.GRID_Z + 3.4f
            }
          } else if (i % 2 == 0) {
            if (rng.nextFloat() < 0.5f) {
              val k = round((x - TerrainMath.roadOffsetX(z)) / TerrainMath.GRID_X)
              x = TerrainMath.roadOffsetX(z) + k * TerrainMath.GRID_X
            } else {
              val k = round((z - TerrainMath.roadOffsetZ(x)) / TerrainMath.GRID_Z)
              z = TerrainMath.roadOffsetZ(x) + k * TerrainMath.GRID_Z
            }
          }
          val (safeX, safeZ) = ensureDryLandCoords(x, z)
          x = safeX
          z = safeZ
          val lift =
            when {
              spec.onRoad -> 3.1f
              spec.hidden -> 0.78f
              else -> 1.35f
            }
          items.add(
            CollectibleItem(
              x = x,
              z = z,
              bx = x,
              bz = z,
              y = TerrainMath.effectiveGroundHeight(x, z) + lift,
              taken = false,
            )
          )
        }
      }
      MissionKind.FRAMES -> {
        val n = spec.goal + 1
        for (i in 0 until n) {
          val gz = -26f - i * 28f
          val gx = TerrainMath.roadOffsetX(gz)
          val tangent = TerrainMath.roadOffsetXDerivative(gz)
          val yaw = atan2(-tangent, 1f)
          items.add(
            CollectibleItem(
              x = gx,
              z = gz,
              bx = gx,
              bz = gz,
              y = TerrainMath.effectiveGroundHeight(gx, gz),
              yaw = yaw,
              taken = false,
            )
          )
        }
      }
      MissionKind.PHOTO -> {
        val n = spec.goal + 1
        for (i in 0 until n) {
          val pz = -36f - i * 44f
          val side = if (i % 2 == 0) 6.2f else -6.2f
          val (px, safePz) = ensureDryLandCoords(TerrainMath.roadOffsetX(pz) + side, pz)
          val tangent = TerrainMath.roadOffsetXDerivative(safePz)
          val yaw = atan2(-tangent, 1f) + (if (px > TerrainMath.roadOffsetX(safePz)) -0.9f else 0.9f)
          items.add(
            CollectibleItem(
              x = px,
              z = safePz,
              bx = px,
              bz = safePz,
              y = TerrainMath.effectiveGroundHeight(px, safePz) + 0.1f,
              yaw = yaw,
              taken = false,
            )
          )
        }
      }
      MissionKind.DELIVER -> {
        val (hx, hz) = ensureDryLandCoords(TerrainMath.roadOffsetX(-8f) - 6.8f, -8f)
        deliveryHome = DeliveryHomePoint(hx, hz, TerrainMath.effectiveGroundHeight(hx, hz) + 0.1f)
        val n = spec.goal + 1
        for (i in 0 until n) {
          val pz = -42f - i * 36f
          val (px, safePz) = ensureDryLandCoords(TerrainMath.roadOffsetX(pz) + (if (i % 2 == 0) -2.4f else 2.4f), pz)
          items.add(
            CollectibleItem(
              x = px,
              z = safePz,
              bx = px,
              bz = safePz,
              y = TerrainMath.effectiveGroundHeight(px, safePz) + 1.1f,
              taken = false,
            )
          )
        }
      }
    }

    if (chapter.crowCount > 0 && items.isNotEmpty()) {
      val perItem = ceil(chapter.crowCount.toFloat() / items.size).toInt().coerceAtLeast(1)
      for (k in items.indices) {
        for (j in 0 until perItem) {
          if (crows.size >= 48) break
          crows.add(
            DiveCrow(
              itemIdx = k,
              radius = 4.0f + rng.nextFloat() * 4.2f,
              phase = rng.nextFloat() * 6.283f,
              speed = (0.65f + rng.nextFloat() * 0.65f) * (if (rng.nextBoolean()) 1f else -1f),
              dip = 0.55f + rng.nextFloat() * 0.55f,
            )
          )
        }
      }
    }
  }

  fun step(
    dt: Float,
    car: CarPhysicsState,
    inMenu: Boolean,
    onPickup: () -> Unit,
    onCrowHit: () -> Unit,
    onSurprise: (SurpriseKind) -> Unit = {},
  ) = stepPose(
    dt = dt,
    playerX = car.x,
    playerZ = car.z,
    playerAltitude = car.altitude,
    playerSpeed = car.speed,
    inMenu = inMenu,
    onPickup = onPickup,
    onCrowHit = onCrowHit,
    onSurprise = onSurprise,
  )

  fun triggerPaintTouchAt(
    playerX: Float,
    playerZ: Float,
    isOnFoot: Boolean,
  ): ColorZone? {
    if (!isOnFoot || mode != MissionMode.PLAY || cutsceneActive) return null
    var nearest: ColorZone? = null
    var nearestIdx = -1
    var bestDist = 9.5f
    for ((idx, z) in colorZones.withIndex()) {
      if (z.restored) continue
      val d = hypot(z.x - playerX, z.z - playerZ)
      if (d < bestDist) {
        bestDist = d
        nearest = z
        nearestIdx = idx
      }
    }
    if (nearest == null) return null
    nearest.restored = true
    activeCutsceneZoneIdx = nearestIdx
    cutsceneActive = true
    cutsceneTimer = CUTSCENE_DURATION_SEC
    cutsceneCaptionTr = "${chapter.paintingTitle} • Fırçanın dokunuşuyla renkleniyor"
    brushScore += 250
    val isPeace = playMode == GamePlayMode.PEACE
    if (!isPeace) {
      timeRemaining += 15f
    }
    eventCounter++
    lastEventPenalty = false
    lastEventBonus = if (isPeace) 0 else 15
    lastEventText = if (isPeace) "+250 Altın Fırça! Tuval canlandı" else "+15 sn & +250 Puan! Tuval canlandı"
    return nearest
  }

  fun stepPose(
    dt: Float,
    playerX: Float,
    playerZ: Float,
    playerAltitude: Float,
    playerSpeed: Float,
    inMenu: Boolean,
    onPickup: () -> Unit,
    onCrowHit: () -> Unit,
    onSurprise: (SurpriseKind) -> Unit = {},
  ) {
    elapsed += dt
    val spec = missionSpec

    if (spec.moving || chapter.movingDrops) {
      for (i in items.indices) {
        val it = items[i]
        if (it.taken) continue
        val nextX = it.bx + sin(elapsed * 0.35f + i * 1.7f) * 10f
        val nextZ = it.bz + cos(elapsed * 0.27f + i * 2.3f) * 10f
        val (safeX, safeZ) = ensureDryLandCoords(nextX, nextZ)
        it.x = safeX
        it.z = safeZ
        it.y = TerrainMath.effectiveGroundHeight(it.x, it.z) + 1.35f
      }
    }

    for (c in crows) {
      val it = items[c.itemIdx]
      val a = c.phase + elapsed * c.speed
      val cx = it.x + cos(a) * c.radius
      val cz = it.z + sin(a) * c.radius
      val lift = 0.85f + 4.1f * (0.5f + 0.5f * sin(elapsed * 0.82f * c.dip + c.phase))
      c.x = cx
      c.z = cz
      c.y = lift
      c.heading = -a + (if (c.speed > 0f) 0f else PI.toFloat())
    }

    if (inMenu || mode != MissionMode.PLAY) return
    if (cutsceneActive) {
      cutsceneTimer = (cutsceneTimer - dt).coerceAtLeast(0f)
      val prog = 1f - (cutsceneTimer / CUTSCENE_DURATION_SEC).coerceIn(0f, 1f)
      if (activeCutsceneZoneIdx in colorZones.indices) {
        colorZones[activeCutsceneZoneIdx].restoreProgress = (prog * 1.18f).coerceIn(0f, 1f)
      }
      if (cutsceneTimer <= 0f) {
        if (activeCutsceneZoneIdx in colorZones.indices) {
          colorZones[activeCutsceneZoneIdx].restoreProgress = 1f
        }
        cutsceneActive = false
        activeCutsceneZoneIdx = -1
      }
      return
    }

    playElapsed += dt
    val isPeace = playMode == GamePlayMode.PEACE
    if (!isPeace) {
      timeRemaining -= dt
    }
    if (hitCooldown > 0f) hitCooldown -= dt

    // Check Vincent's 3 emotional letters during the drive or walk
    if (!lettersShown[0] && playElapsed >= 5.0f && chapter.lettersTr.isNotEmpty()) {
      lettersShown[0] = true
      activeLetterText = chapter.lettersTr[0]
      letterCounter++
    } else if (!lettersShown[1] && collected >= (spec.goal / 2).coerceAtLeast(1) && chapter.lettersTr.size > 1) {
      lettersShown[1] = true
      activeLetterText = chapter.lettersTr[1]
      letterCounter++
    }

    // Periodic gentle roadside surprises (non-punitive delight moments)
    surpriseCooldown -= dt
    if (surpriseCooldown <= 0f) {
      surpriseCooldown = 26f + (absOf((playerX + playerZ) * 0.1f) % 12f)
      val pickIdx = ((playElapsed * 3.1f).toInt() + chapter.id) % SurpriseKind.entries.size
      val sKind = SurpriseKind.entries[pickIdx]
      surpriseCounter++
      activeSurpriseText =
        when (sKind) {
          SurpriseKind.BIRD_FLOCK -> "Kuş sürüsü havalandı!"
          SurpriseKind.ANIMAL_HERD -> "Çiftlik sürüsü yol kenarından geçiyor"
          SurpriseKind.PETAL_SWIRL -> "Rüzgârla renkli yapraklar uçuşuyor!"
          SurpriseKind.BONUS_STAR -> {
            if (!isPeace) timeRemaining += 8f
            "Altın yıldız sürprizi (+8 sn)!"
          }
          SurpriseKind.WAVING_VILLAGER -> "Köylüler el sallıyor!"
        }
      onSurprise(sKind)
    }

    when (spec.kind) {
      MissionKind.COLLECT -> {
        val pickupRadius = if (spec.onRoad) 4.4f else 3.1f
        for (it in items) {
          if (!it.taken && hypot(it.x - playerX, it.z - playerZ) < pickupRadius && playerAltitude < 5.5f) {
            it.taken = true
            collected++
            if (!isPeace && spec.timeBonusSec > 0) {
              timeRemaining += spec.timeBonusSec
              eventCounter++
              lastEventPenalty = false
              lastEventBonus = spec.timeBonusSec
              lastEventText = "+${spec.timeBonusSec} sn!"
            }
            onPickup()
          }
        }
      }
      MissionKind.FRAMES -> {
        for (it in items) {
          if (!it.taken && hypot(it.x - playerX, it.z - playerZ) < 4.9f && playerAltitude < 6.5f) {
            it.taken = true
            collected++
            eventCounter++
            lastEventPenalty = false
            lastEventBonus = 0
            lastEventText = "Kemer geçildi! ($collected/${spec.goal})"
            onPickup()
          }
        }
      }
      MissionKind.PHOTO -> {
        var foundInside = false
        for (it in items) {
          if (!it.taken && hypot(it.x - playerX, it.z - playerZ) < 9.0f && playerAltitude < 6.5f) {
            foundInside = true
            val speedKmh = kotlin.math.abs(playerSpeed) * 3.6f
            val rate = if (speedKmh < 18f) 0.95f else 0.42f
            photoHoldProgress = (photoHoldProgress + dt * rate).coerceIn(0f, 1f)
            if (photoHoldProgress >= 1f) {
              it.taken = true
              collected++
              photoHoldProgress = 0f
              eventCounter++
              lastEventPenalty = false
              lastEventBonus = 0
              lastEventText = "Manzara karesi çekildi! ($collected/${spec.goal})"
              onPickup()
            }
            break
          }
        }
        insidePhotoSpot = foundInside
        if (!foundInside) {
          photoHoldProgress = (photoHoldProgress - dt * 1.2f).coerceAtLeast(0f)
        }
      }
      MissionKind.DELIVER -> {
        if (carryingDeliverables < 2) {
          for (it in items) {
            if (!it.taken && hypot(it.x - playerX, it.z - playerZ) < 3.8f && playerAltitude < 5.5f) {
              it.taken = true
              carryingDeliverables++
              eventCounter++
              lastEventPenalty = false
              lastEventBonus = 0
              lastEventText = "${spec.itemTr} alındı! Yuvaya götür"
              onPickup()
              break
            }
          }
        }
        val home = deliveryHome
        if (home != null && carryingDeliverables > 0 && hypot(home.x - playerX, home.z - playerZ) < 6.5f) {
          collected += carryingDeliverables
          carryingDeliverables = 0
          eventCounter++
          lastEventPenalty = false
          lastEventBonus = 0
          lastEventText = "Teslim edildi! ($collected/${spec.goal})"
          onPickup()
        }
      }
    }

    if (!isPeace && hitCooldown <= 0f && crows.isNotEmpty() && playerAltitude < 2.5f) {
      for (c in crows) {
        if (c.y < 2.2f && hypot(c.x - playerX, c.z - playerZ) < 2.3f) {
          timeRemaining -= 10f
          hitCooldown = 2.0f
          eventCounter++
          lastEventPenalty = true
          lastEventBonus = 0
          lastEventText = "-10 sn! Kargaya çarptın"
          onCrowHit()
          break
        }
      }
    }

    checkWinState()
    if (mode == MissionMode.PLAY && !isPeace && timeRemaining <= 0f) {
      timeRemaining = 0f
      mode = MissionMode.LOST
    }
  }

  private fun checkWinState() {
    if (collected >= missionSpec.goal) {
      completedChapters.add(chapter)
      if (!lettersShown[2] && chapter.lettersTr.size > 2) {
        lettersShown[2] = true
        activeLetterText = chapter.lettersTr[2]
        letterCounter++
      }
      mode = MissionMode.WON
    }
  }

  private fun absOf(v: Float): Float = if (v < 0f) -v else v

  fun snapshot(car: CarPhysicsState): MissionSnapshot = snapshotPose(car.x, car.z, car.angle)

  fun snapshotPose(
    playerX: Float,
    playerZ: Float,
    playerAngle: Float,
  ): MissionSnapshot {
    val spec = missionSpec
    var targetX: Float? = null
    var targetZ: Float? = null
    var bestDist = Float.MAX_VALUE

    if (spec.kind == MissionKind.DELIVER && carryingDeliverables > 0 && deliveryHome != null) {
      val home = deliveryHome!!
      targetX = home.x
      targetZ = home.z
      bestDist = hypot(home.x - playerX, home.z - playerZ)
    } else {
      for (it in items) {
        if (it.taken) continue
        val d = hypot(it.x - playerX, it.z - playerZ)
        if (d < bestDist) {
          bestDist = d
          targetX = it.x
          targetZ = it.z
        }
      }
    }

    var relAngle = 0f
    if (targetX != null && targetZ != null) {
      val targetBearing = atan2(-(targetX - playerX), -(targetZ - playerZ))
      relAngle = TerrainMath.wrapAngle(playerAngle - targetBearing)
    }

    var nearUnpainted = false
    var nearestZoneTitle = ""
    var nearestZoneDist = Float.MAX_VALUE
    var restoredCount = 0
    val zonePins = ArrayList<MiniMapDrop>(colorZones.size)
    for (z in colorZones) {
      if (z.restored) {
        restoredCount++
      } else {
        val zd = hypot(z.x - playerX, z.z - playerZ)
        if (zd < nearestZoneDist) {
          nearestZoneDist = zd
          nearestZoneTitle = z.titleTr
        }
        if (zd < 9.5f) {
          nearUnpainted = true
        }
      }
      zonePins.add(MiniMapDrop(z.x - playerX, z.z - playerZ, z.restored))
    }
    val totalZones = colorZones.size
    val stars =
      1 +
        (if (restoredCount >= 1) 1 else 0) +
        (if (totalZones > 0 && restoredCount >= totalZones) 1 else 0)
    val cProg =
      if (cutsceneActive) (1f - (cutsceneTimer / CUTSCENE_DURATION_SEC)).coerceIn(0f, 1f) else 0f

    return MissionSnapshot(
      chapter = chapter,
      missionIndex = missionIndex,
      missionSpec = spec,
      mode = mode,
      playMode = playMode,
      collected = collected,
      goal = spec.goal,
      carryingDeliverables = carryingDeliverables,
      photoHoldProgress = photoHoldProgress,
      insidePhotoSpot = insidePhotoSpot,
      timeRemainingSec = ceil(timeRemaining.coerceAtLeast(0f)).toInt(),
      nearestBearingRad = relAngle,
      nearestDistanceM = if (targetX != null) bestDist else 0f,
      hasTarget = targetX != null,
      targetHomeX = deliveryHome?.x,
      targetHomeZ = deliveryHome?.z,
      eventNoticeId = eventCounter,
      lastEventWasPenalty = lastEventPenalty,
      lastEventBonusSec = lastEventBonus,
      lastEventText = lastEventText,
      letterNoticeId = letterCounter,
      activeLetterText = activeLetterText,
      surpriseNoticeId = surpriseCounter,
      activeSurpriseText = activeSurpriseText,
      completedChapters = completedChapters.toSet(),
      restoredZones = restoredCount,
      totalZones = totalZones,
      nearUnpaintedZone = nearUnpainted,
      nearestUnpaintedTitle = nearestZoneTitle,
      nearestUnpaintedDistM = if (nearestZoneDist < Float.MAX_VALUE) nearestZoneDist else 0f,
      isCutsceneActive = cutsceneActive,
      cutsceneProgress = cProg,
      cutsceneCaptionTr = cutsceneCaptionTr,
      brushScore = brushScore,
      earnedStars = stars,
      colorZonesForMap = zonePins,
    )
  }

  companion object {
    const val CUTSCENE_DURATION_SEC = 3.0f
  }
}
