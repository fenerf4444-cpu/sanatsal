package com.example.game

import android.content.res.Resources
import android.graphics.Bitmap
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.ConcurrentHashMap
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

class SunflowerRenderer(
  private val resources: Resources,
  private val onTelemetry: (TelemetrySnapshot) -> Unit,
  private val onAudioUpdate: (speed: Float, rain: Float, paused: Boolean, inMenu: Boolean) -> Unit,
  private val onPickupSfx: () -> Unit,
  private val onCrowHitSfx: () -> Unit,
  private val onWinSfx: () -> Unit,
  private val onSurpriseSfx: () -> Unit = {},
  private val onPaintRestoreSfx: () -> Unit = {},
  private val onCatMeowSfx: () -> Unit = {},
) : GLSurfaceView.Renderer {

  @Volatile var input = DriveInput()
  @Volatile var isPaused = false
  @Volatile var inMenu = true
  @Volatile var menuShowcaseCar = false
  @Volatile var weatherAtmosphere = VanGoghLandscape.SUNFLOWERS.defaultWeatherAtmosphere()
  @Volatile var landscape = VanGoghLandscape.SUNFLOWERS
  @Volatile var carModel = VintageCarModel.MAVI_KIRLANGIC
  @Volatile var carColorIdx = 0
  @Volatile var cameraMode = CameraMode.CHASE
  @Volatile var playMode = GamePlayMode.ADVENTURE
  @Volatile var qualityPreset = QualityPreset.FLUENT
  @Volatile var autoDrive = false
  @Volatile var touchYawOffset = 0f
  @Volatile var touchPitchOffset = 0f

  private var car = CarPhysicsState()
  private var walker = WalkerState()
  private var catCompanion = CatCompanionState()
  @Volatile private var isOnFoot = false
  @Volatile private var desiredOnFoot = false
  private val mission = LevelMissionState().apply { loadChapter(VanGoghLandscape.SUNFLOWERS, showIntro = true) }
  private var activeVillagePlacements: List<VillagePlacement> = VillageBuilder.buildChapterVillage(landscape.villageKey)

  private var pendingFlyToggle = false
  private var pendingFlySet: Boolean? = null
  @Volatile private var pendingOnFootSet: Boolean? = null
  private var pendingCruiseToggle = false
  private var pendingReset = false
  private var pendingChapterChange: Triple<VanGoghLandscape, Boolean, GamePlayMode>? = null
  private var pendingMissionIndex = 0
  private var pendingPlayModeChange: GamePlayMode? = null
  private var pendingStartMissionPlay = false
  private var pendingPhotoHudTrigger = false
  @Volatile private var pendingPaintTouch = false
  @Volatile private var pendingPhotoCapture: ((Bitmap) -> Unit)? = null

  private var simTime = 0f
  private var paintWaveX = 0f
  private var paintWaveZ = 0f
  private var paintWaveRadius = 0f
  private var paintWaveIntensity = 0f
  private val colorZoneUniformVecs = FloatArray(16)
  private var rainMix = 0f
  private var mistMix = 0f
  private var currentFov = 56f
  private var smoothTouchYaw = 0f
  private var smoothTouchPitch = 0f
  private var lastFrameNs = 0L
  private var lastHudSyncMs = 0L

  private var camX = car.x + sin(car.angle) * 7.8f
  private var camY = car.y + 3.4f
  private var camZ = car.z + cos(car.angle) * 7.8f

  private var viewWidth = 1
  private var viewHeight = 1
  private var sceneFbo = 0
  private var sceneTex = 0
  private var sceneDepthRb = 0
  private var fboW = 0
  private var fboH = 0
  private var fboValid = false
  private var postVao = 0

  private var initStage = 0
  private var lastQualityPreset = QualityPreset.FLUENT
  @Volatile private var prebuiltBitmaps: PrebuiltBitmaps? = null
  @Volatile private var prebuiltMeshes: PrebuiltMeshes? = null
  @Volatile private var initialPrepComplete = false
  @Volatile private var bitmapPrepRunning = false
  private val pendingCarMeshes = ConcurrentHashMap<VintageCarModel, CarMeshSet>()

  init {
    thread(isDaemon = true, name = "SunflowerAssetPrep", priority = Thread.NORM_PRIORITY) {
      try {
        val initialCar = mapOf(VintageCarModel.MAVI_KIRLANGIC to CarMeshBuilder.createCarSet(VintageCarModel.MAVI_KIRLANGIC))
        prebuiltMeshes =
          PrebuiltMeshes(
            sky = WorldMeshes.createSkySphere(),
            cars = initialCar,
            driverBust = CarMeshBuilder.createDriverPortraitBustMesh(),
            driverBody = CarMeshBuilder.createDriverBodyMesh(),
            walkerTorso = CarMeshBuilder.createWalkerTorsoMesh(),
            walkerLeg = CarMeshBuilder.createWalkerLegMesh(),
            walkerLeftArm = CarMeshBuilder.createWalkerArmMesh(isRight = false),
            walkerRightArm = CarMeshBuilder.createWalkerArmMesh(isRight = true),
            wildIris = WorldMeshes.createWildIrisClump(),
            autumnFern = WorldMeshes.createAutumnFernClump(),
            winterBush = WorldMeshes.createWinterShrubClump(),
            peacefulBird = WorldMeshes.createPeacefulBird(),
            painterEasel = VillageBuilder.createPainterAtEasel(),
            violinist = VillageBuilder.createViolinistFigure(),
            villagerPair = VillageBuilder.createVillagerPair(),
            paintedTrain = VillageBuilder.createPaintedTrain(),
            trainSmoke = VillageBuilder.createTrainSmoke(),
            windmillTower = WorldMeshes.createWindmillTower(),
            windmillRotor = WorldMeshes.createWindmillRotor(),
            redBarn = WorldMeshes.createBarn(isRed = true),
            yellowBarn = WorldMeshes.createBarn(isRed = false),
            silos = WorldMeshes.createTwinSilos(),
            hay = WorldMeshes.createHayBales(),
            stoneWall = WorldMeshes.createStoneWall(),
            cottage = WorldMeshes.createCottage(),
            sunflower = WorldMeshes.createSunflower(),
            wheat = WorldMeshes.createWheatClump(),
            cypress = WorldMeshes.createCypress(),
            grass = WorldMeshes.createGrassTuft(),
            crow = WorldMeshes.createCrow(),
            petal = WorldMeshes.createPetalQuad(),
            yellowHouse = VillageBuilder.createYellowHouse(),
            pinkHouse = VillageBuilder.createTownHouse(0.91f, 0.65f, 0.63f, litWindows = false),
            stRemyHouse = VillageBuilder.createTownHouse(0.48f, 0.53f, 0.66f, litWindows = true),
            cafeHouse = VillageBuilder.createTownHouse(0.66f, 0.58f, 0.44f, litWindows = true),
            church = VillageBuilder.createChurch(),
            giantCypress = VillageBuilder.createGiantCypress(),
            almondTree = VillageBuilder.createAlmondTree(),
            cafeTerrace = VillageBuilder.createCafeTerrace(),
            lampPost = VillageBuilder.createLampPost(),
            paintDropGem = VillageBuilder.createPaintDropGem(),
            starDrop = VillageBuilder.createStarDrop(),
            beaconRing = VillageBuilder.createBeaconRing(),
            beaconShaft = VillageBuilder.createBeaconShaft(),
            autumnTree = VillageBuilder.createAutumnTree(),
            snowPine = VillageBuilder.createSnowPine(),
            oliveTree = VillageBuilder.createOliveTree(),
            stoneArchBridge = VillageBuilder.createStoneArchBridge(),
            stoneTunnel = VillageBuilder.createStoneTunnelArch(),
            medHouse = VillageBuilder.createMedHouse(),
            snowCottage = VillageBuilder.createSnowCottage(),
            boulevardCafe = VillageBuilder.createBoulevardCafe(),
            lavenderBarn = VillageBuilder.createLavenderBarn(),
            cockpitDashboard = WorldMeshes.createCockpitDashboard(),
            cockpitHood = WorldMeshes.createCockpitHood(),
            cockpitSteeringWheel = WorldMeshes.createCockpitSteeringWheel(),
            flowerGirl = VillageBuilder.createFlowerGirl(),
            shepherd = VillageBuilder.createShepherd(),
            cat = VillageBuilder.createCatMesh(),
            dog = VillageBuilder.createDogMesh(),
            cow = VillageBuilder.createCowMesh(),
            chicken = VillageBuilder.createChickenMesh(),
            sheep = VillageBuilder.createSheepMesh(),
            goat = VillageBuilder.createGoatMesh(),
            goldenArch = WorldMeshes.createGoldenArchFrame(),
            photoMarker = WorldMeshes.createPhotoSpotMarker(),
            deliveryParcel = WorldMeshes.createDeliveryParcel(),
            blackCatBody = VillageBuilder.createBlackCatBodyMesh(),
            blackCatTail = VillageBuilder.createBlackCatTailMesh(),
          )
      } catch (t: Throwable) {
        android.util.Log.e("SunflowerRenderer", "Failed to build prebuilt meshes", t)
      }
      bitmapPrepRunning = true
      try {
        prebuiltBitmaps = ProceduralTextures.buildAllBitmaps(resources)
      } catch (t: Throwable) {
        android.util.Log.e("SunflowerRenderer", "Failed to build procedural bitmaps", t)
      } finally {
        bitmapPrepRunning = false
        initialPrepComplete = true
      }
      for (model in VintageCarModel.entries) {
        if (model != VintageCarModel.MAVI_KIRLANGIC && !pendingCarMeshes.containsKey(model)) {
          runCatching { CarMeshBuilder.createCarSet(model) }.getOrNull()?.let { set ->
            pendingCarMeshes[model] = set
          }
        }
      }
    }
  }

  private fun ensureBitmapPrepStarted() {
    if (!initialPrepComplete || prebuiltBitmaps != null || bitmapPrepRunning) return
    bitmapPrepRunning = true
    thread(isDaemon = true, name = "SunflowerTexturePrep", priority = Thread.NORM_PRIORITY) {
      try {
        prebuiltBitmaps = ProceduralTextures.buildAllBitmaps(resources)
      } catch (t: Throwable) {
        android.util.Log.e("SunflowerRenderer", "Failed to rebuild procedural bitmaps", t)
      } finally {
        bitmapPrepRunning = false
      }
    }
  }

  private lateinit var skyShader: ShaderProgram
  private lateinit var terrainShader: ShaderProgram
  private lateinit var objShader: ShaderProgram
  private lateinit var carShader: ShaderProgram
  private lateinit var foliageShader: ShaderProgram
  private lateinit var rainShader: ShaderProgram

  private var skyTex = 0
  private var grassTex = 0
  private var dirtTex = 0
  private var atlasTex = 0
  private var impastoNormTex = 0
  private var plateTex = 0
  private var driverAtlasTex = 0
  private val paintingTexCache = HashMap<String, Int>()
  private var activePaintTex = 0
  private var activePaintKey = ""

  private lateinit var skyMesh: GlMesh
  private val carGlSets = HashMap<VintageCarModel, CarGlSet>()
  private lateinit var driverBustMesh: GlMesh
  private lateinit var driverBodyMesh: GlMesh
  private lateinit var walkerTorsoMesh: GlMesh
  private lateinit var walkerLegMesh: GlMesh
  private lateinit var walkerLeftArmMesh: GlMesh
  private lateinit var walkerRightArmMesh: GlMesh
  private lateinit var painterEaselMesh: GlMesh
  private lateinit var violinistMesh: GlMesh
  private lateinit var villagerPairMesh: GlMesh
  private lateinit var paintedTrainMesh: GlMesh
  private lateinit var trainSmokeMesh: GlMesh
  private lateinit var windmillTowerMesh: GlMesh
  private lateinit var windmillRotorMesh: GlMesh
  private lateinit var redBarnMesh: GlMesh
  private lateinit var yellowBarnMesh: GlMesh
  private lateinit var silosMesh: GlMesh
  private lateinit var hayMesh: GlMesh
  private lateinit var stoneWallMesh: GlMesh
  private lateinit var cottageMesh: GlMesh
  private lateinit var yellowHouseMesh: GlMesh
  private lateinit var pinkHouseMesh: GlMesh
  private lateinit var stRemyHouseMesh: GlMesh
  private lateinit var cafeHouseMesh: GlMesh
  private lateinit var churchMesh: GlMesh
  private lateinit var giantCypressMesh: GlMesh
  private lateinit var almondTreeMesh: GlMesh
  private lateinit var cafeTerraceMesh: GlMesh
  private lateinit var lampPostMesh: GlMesh
  private lateinit var paintDropGemMesh: GlMesh
  private lateinit var starDropMesh: GlMesh
  private lateinit var beaconRingMesh: GlMesh
  private lateinit var beaconShaftMesh: GlMesh
  private lateinit var autumnTreeMesh: GlMesh
  private lateinit var snowPineMesh: GlMesh
  private lateinit var oliveTreeMesh: GlMesh
  private lateinit var stoneArchBridgeMesh: GlMesh
  private lateinit var stoneTunnelMesh: GlMesh
  private lateinit var medHouseMesh: GlMesh
  private lateinit var snowCottageMesh: GlMesh
  private lateinit var boulevardCafeMesh: GlMesh
  private lateinit var lavenderBarnMesh: GlMesh
  private lateinit var cockpitDashboardMesh: GlMesh
  private lateinit var cockpitHoodMesh: GlMesh
  private lateinit var cockpitSteeringWheelMesh: GlMesh
  private lateinit var flowerGirlMesh: GlMesh
  private lateinit var shepherdMesh: GlMesh
  private lateinit var catMesh: GlMesh
  private lateinit var dogMesh: GlMesh
  private lateinit var cowMesh: GlMesh
  private lateinit var chickenMesh: GlMesh
  private lateinit var sheepMesh: GlMesh
  private lateinit var goatMesh: GlMesh
  private lateinit var goldenArchMesh: GlMesh
  private lateinit var photoMarkerMesh: GlMesh
  private lateinit var deliveryParcelMesh: GlMesh
  private lateinit var blackCatBodyMesh: GlMesh
  private lateinit var blackCatTailMesh: GlMesh

  private lateinit var sunflowerInst: InstancedGlMesh
  private lateinit var wheatInst: InstancedGlMesh
  private lateinit var irisInst: InstancedGlMesh
  private lateinit var autumnFernInst: InstancedGlMesh
  private lateinit var winterBushInst: InstancedGlMesh
  private lateinit var cypressInst: InstancedGlMesh
  private lateinit var grassInst: InstancedGlMesh
  private lateinit var crowInst: InstancedGlMesh
  private lateinit var peacefulBirdInst: InstancedGlMesh
  private lateinit var petalInst: InstancedGlMesh
  private lateinit var ambientLifeInst: InstancedGlMesh
  private var rainVao = 0

  private val gridN = 97
  private val terrainVertCount = gridN * gridN
  private val terrainFloatStride = 12
  private val terrainData = FloatArray(terrainVertCount * terrainFloatStride)
  private lateinit var terrainBuffer: FloatBuffer
  private var terrainVao = 0
  private var terrainVbo = 0
  private var terrainIndexCount = 0
  private var lastTerrainX = Float.NaN
  private var lastTerrainZ = Float.NaN

  private var lastChunkX = Int.MIN_VALUE
  private var lastChunkZ = Int.MIN_VALUE
  private val activeObstacles = ArrayList<WorldObstacle>(140)
  private val maxSunflowers = 3400
  private val maxGrassTufts = 1500
  private val sunflowerBuf = FloatArray(maxSunflowers * 8)
  private val wheatBuf = FloatArray(maxSunflowers * 8)
  private val cypressBuf = FloatArray(80 * 8)
  private val grassBuf = FloatArray(maxGrassTufts * 8)
  private val crowBuf = FloatArray(48 * 8)
  private val peacefulBirdBuf = FloatArray(36 * 8)
  private val peacefulBirdOffsets = FloatArray(36 * 4)
  private val petalBuf = FloatArray(200 * 8)
  private val petalOffsets = FloatArray(200 * 4)
  private val ambientLifeBuf = FloatArray(80 * 8)
  private val ambientLifeOffsets = FloatArray(80 * 4)

  private val projMat = FloatArray(16)
  private val viewMat = FloatArray(16)
  private val vpMat = FloatArray(16)
  private val modelMat = FloatArray(16)
  private val normalMat4 = FloatArray(16)
  private val normalMat3 = FloatArray(9)

  private var sunDir = normalize3(floatArrayOf(0.55f, 0.42f, -0.72f))

  fun toggleFly() {
    pendingFlyToggle = true
  }

  fun setFlyEnabled(enabled: Boolean) {
    pendingFlySet = enabled
  }

  fun toggleOnFoot(): Boolean {
    val next = !desiredOnFoot
    desiredOnFoot = next
    pendingOnFootSet = next
    return next
  }

  fun setOnFootEnabled(enabled: Boolean) {
    desiredOnFoot = enabled
    pendingOnFootSet = enabled
  }

  fun toggleCruise() {
    pendingCruiseToggle = true
  }

  fun setAutoDriveEnabled(enabled: Boolean) {
    autoDrive = enabled
  }

  fun toggleAutoDrive(): Boolean {
    val next = !autoDrive
    autoDrive = next
    return next
  }

  fun resetDrive() {
    pendingReset = true
  }

  fun triggerMissionPhotoFromHud() {
    pendingPhotoHudTrigger = true
  }

  fun triggerPaintTouch() {
    pendingPaintTouch = true
  }

  fun requestPhotoCapture(onBitmap: (Bitmap) -> Unit) {
    pendingPhotoCapture = onBitmap
  }

  fun selectChapter(
    chapter: VanGoghLandscape,
    showIntro: Boolean = true,
    mode: GamePlayMode = playMode,
    missionIndex: Int = 0,
  ) {
    landscape = chapter
    playMode = mode
    pendingMissionIndex = missionIndex.coerceIn(0, chapter.missions.lastIndex)
    pendingChapterChange = Triple(chapter, showIntro, mode)
  }

  fun setGamePlayMode(mode: GamePlayMode) {
    playMode = mode
    pendingPlayModeChange = mode
  }

  fun cycleCamera(): CameraMode {
    val entries = CameraMode.entries
    val next = entries[(cameraMode.ordinal + 1) % entries.size]
    cameraMode = next
    resetTouchLook()
    return next
  }

  fun setCamera(mode: CameraMode) {
    cameraMode = mode
    resetTouchLook()
  }

  fun addTouchLook(dxRad: Float, dyRad: Float) {
    touchYawOffset += dxRad
    touchPitchOffset = (touchPitchOffset + dyRad).coerceIn(-0.45f, 0.85f)
  }

  fun resetTouchLook() {
    touchYawOffset = 0f
    touchPitchOffset = 0f
  }

  fun startMissionPlay() {
    pendingStartMissionPlay = true
  }

  override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
    GLES30.glClearColor(0.14f, 0.27f, 0.48f, 1f)
    GLES30.glEnable(GLES30.GL_DEPTH_TEST)
    GLES30.glEnable(GLES30.GL_CULL_FACE)
    GLES30.glCullFace(GLES30.GL_BACK)
    initStage = 0
    paintingTexCache.clear()
    activePaintTex = 0
    activePaintKey = ""
    fboW = 0
    fboH = 0
    fboValid = false
    lastTerrainX = Float.NaN
    lastChunkX = Int.MIN_VALUE
    lastFrameNs = System.nanoTime()
    ensureBitmapPrepStarted()
  }

  private fun initCoreMeshes(meshes: PrebuiltMeshes) {
    skyMesh = GlMesh(meshes.sky)
    carGlSets.clear()
    meshes.cars.forEach { (model, set) -> carGlSets[model] = CarGlSet(set) }
    driverBustMesh = GlMesh(meshes.driverBust)
    driverBodyMesh = GlMesh(meshes.driverBody)
    walkerTorsoMesh = GlMesh(meshes.walkerTorso)
    walkerLegMesh = GlMesh(meshes.walkerLeg)
    walkerLeftArmMesh = GlMesh(meshes.walkerLeftArm)
    walkerRightArmMesh = GlMesh(meshes.walkerRightArm)
  }

  private fun initWorldMeshesPartA(meshes: PrebuiltMeshes) {
    windmillTowerMesh = GlMesh(meshes.windmillTower)
    windmillRotorMesh = GlMesh(meshes.windmillRotor)
    redBarnMesh = GlMesh(meshes.redBarn)
    yellowBarnMesh = GlMesh(meshes.yellowBarn)
    silosMesh = GlMesh(meshes.silos)
    hayMesh = GlMesh(meshes.hay)
    stoneWallMesh = GlMesh(meshes.stoneWall)
    cottageMesh = GlMesh(meshes.cottage)
    yellowHouseMesh = GlMesh(meshes.yellowHouse)
    pinkHouseMesh = GlMesh(meshes.pinkHouse)
    stRemyHouseMesh = GlMesh(meshes.stRemyHouse)
    cafeHouseMesh = GlMesh(meshes.cafeHouse)
    churchMesh = GlMesh(meshes.church)
    giantCypressMesh = GlMesh(meshes.giantCypress)
    almondTreeMesh = GlMesh(meshes.almondTree)
    cafeTerraceMesh = GlMesh(meshes.cafeTerrace)
    lampPostMesh = GlMesh(meshes.lampPost)
  }

  private fun initWorldMeshesPartB(meshes: PrebuiltMeshes) {
    paintDropGemMesh = GlMesh(meshes.paintDropGem)
    starDropMesh = GlMesh(meshes.starDrop)
    beaconRingMesh = GlMesh(meshes.beaconRing)
    beaconShaftMesh = GlMesh(meshes.beaconShaft)
    painterEaselMesh = GlMesh(meshes.painterEasel)
    violinistMesh = GlMesh(meshes.violinist)
    villagerPairMesh = GlMesh(meshes.villagerPair)
    paintedTrainMesh = GlMesh(meshes.paintedTrain)
    trainSmokeMesh = GlMesh(meshes.trainSmoke)
    autumnTreeMesh = GlMesh(meshes.autumnTree)
    snowPineMesh = GlMesh(meshes.snowPine)
    oliveTreeMesh = GlMesh(meshes.oliveTree)
    stoneArchBridgeMesh = GlMesh(meshes.stoneArchBridge)
    stoneTunnelMesh = GlMesh(meshes.stoneTunnel)
    medHouseMesh = GlMesh(meshes.medHouse)
    snowCottageMesh = GlMesh(meshes.snowCottage)
    boulevardCafeMesh = GlMesh(meshes.boulevardCafe)
    lavenderBarnMesh = GlMesh(meshes.lavenderBarn)
    cockpitDashboardMesh = GlMesh(meshes.cockpitDashboard)
    cockpitHoodMesh = GlMesh(meshes.cockpitHood)
    cockpitSteeringWheelMesh = GlMesh(meshes.cockpitSteeringWheel)
    flowerGirlMesh = GlMesh(meshes.flowerGirl)
    shepherdMesh = GlMesh(meshes.shepherd)
    catMesh = GlMesh(meshes.cat)
    dogMesh = GlMesh(meshes.dog)
    cowMesh = GlMesh(meshes.cow)
    chickenMesh = GlMesh(meshes.chicken)
    sheepMesh = GlMesh(meshes.sheep)
    goatMesh = GlMesh(meshes.goat)
    goldenArchMesh = GlMesh(meshes.goldenArch)
    photoMarkerMesh = GlMesh(meshes.photoMarker)
    deliveryParcelMesh = GlMesh(meshes.deliveryParcel)
    blackCatBodyMesh = GlMesh(meshes.blackCatBody)
    blackCatTailMesh = GlMesh(meshes.blackCatTail)

    sunflowerInst = InstancedGlMesh(meshes.sunflower, maxSunflowers)
    wheatInst = InstancedGlMesh(meshes.wheat, maxSunflowers)
    irisInst = InstancedGlMesh(meshes.wildIris, maxSunflowers)
    autumnFernInst = InstancedGlMesh(meshes.autumnFern, maxSunflowers)
    winterBushInst = InstancedGlMesh(meshes.winterBush, maxSunflowers)
    cypressInst = InstancedGlMesh(meshes.cypress, 80)
    grassInst = InstancedGlMesh(meshes.grass, maxGrassTufts)
    crowInst = InstancedGlMesh(meshes.crow, 48)
    peacefulBirdInst = InstancedGlMesh(meshes.peacefulBird, 36)
    petalInst = InstancedGlMesh(meshes.petal, 200)
    ambientLifeInst = InstancedGlMesh(meshes.petal, 80)

    val vaos = IntArray(2)
    GLES30.glGenVertexArrays(2, vaos, 0)
    rainVao = vaos[0]
    postVao = vaos[1]

    initTerrainBuffers()
    initPetalOffsets()
    initAmbientLifeOffsets()
    initPeacefulBirdOffsets()
  }

  private fun initTexturesPartA(bitmaps: PrebuiltBitmaps) {
    skyTex = ProceduralTextures.uploadTexture(bitmaps.sky, wrapRepeatX = true)
    grassTex = ProceduralTextures.uploadTexture(bitmaps.grass, wrapRepeatX = true, wrapRepeatY = true)
    dirtTex = ProceduralTextures.uploadTexture(bitmaps.dirt, wrapRepeatX = true, wrapRepeatY = true)
  }

  private fun initTexturesPartB(bitmaps: PrebuiltBitmaps) {
    atlasTex = ProceduralTextures.uploadTexture(bitmaps.atlas, wrapRepeatX = false, wrapRepeatY = false)
    impastoNormTex = ProceduralTextures.uploadTexture(bitmaps.impastoNormal, wrapRepeatX = true, wrapRepeatY = true)
    plateTex = ProceduralTextures.uploadTexture(bitmaps.plate, wrapRepeatX = false, wrapRepeatY = false)
    driverAtlasTex =
      bitmaps.driverAtlas?.let { ProceduralTextures.uploadTexture(it, wrapRepeatX = false, wrapRepeatY = false) } ?: 0
    prebuiltBitmaps = null
  }

  override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
    viewWidth = width.coerceAtLeast(1)
    viewHeight = height.coerceAtLeast(1)
    GLES30.glViewport(0, 0, viewWidth, viewHeight)
    val aspect = viewWidth.toFloat() / viewHeight.toFloat()
    Matrix.perspectiveM(projMat, 0, currentFov, aspect, 0.2f, 420f)
  }

  private fun ensureSceneFbo(w: Int, h: Int) {
    if (fboW == w && fboH == h && sceneFbo != 0) return
    if (sceneFbo != 0) {
      GLES30.glDeleteFramebuffers(1, intArrayOf(sceneFbo), 0)
      GLES30.glDeleteTextures(1, intArrayOf(sceneTex), 0)
      GLES30.glDeleteRenderbuffers(1, intArrayOf(sceneDepthRb), 0)
    }

    val fbos = IntArray(1)
    val texs = IntArray(1)
    val rbs = IntArray(1)
    GLES30.glGenFramebuffers(1, fbos, 0)
    GLES30.glGenTextures(1, texs, 0)
    GLES30.glGenRenderbuffers(1, rbs, 0)

    sceneFbo = fbos[0]
    sceneTex = texs[0]
    sceneDepthRb = rbs[0]
    fboW = w
    fboH = h

    GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, sceneTex)
    GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA8, w, h, 0, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, null)
    GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
    GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
    GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
    GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)

    GLES30.glBindRenderbuffer(GLES30.GL_RENDERBUFFER, sceneDepthRb)
    GLES30.glRenderbufferStorage(GLES30.GL_RENDERBUFFER, GLES30.GL_DEPTH_COMPONENT16, w, h)

    GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, sceneFbo)
    GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_COLOR_ATTACHMENT0, GLES30.GL_TEXTURE_2D, sceneTex, 0)
    GLES30.glFramebufferRenderbuffer(GLES30.GL_FRAMEBUFFER, GLES30.GL_DEPTH_ATTACHMENT, GLES30.GL_RENDERBUFFER, sceneDepthRb)

    fboValid = GLES30.glCheckFramebufferStatus(GLES30.GL_FRAMEBUFFER) == GLES30.GL_FRAMEBUFFER_COMPLETE
    GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
  }

  override fun onDrawFrame(gl: GL10?) {
    if (initStage < 3) {
      GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
      when (initStage) {
        0 -> {
          try {
            skyShader = ShaderProgram(Shaders.SKY_VS, Shaders.SKY_FS)
            terrainShader = ShaderProgram(Shaders.TERRAIN_VS, Shaders.TERRAIN_FS)
            objShader = ShaderProgram(Shaders.WORLD_OBJECT_VS, Shaders.WORLD_OBJECT_FS)
            carShader = ShaderProgram(Shaders.CAR_VS, Shaders.CAR_FS)
            foliageShader = ShaderProgram(Shaders.INSTANCED_FOLIAGE_VS, Shaders.INSTANCED_FOLIAGE_FS)
            rainShader = ShaderProgram(Shaders.RAIN_VS, Shaders.RAIN_FS)
            initStage = 1
          } catch (t: Throwable) {
            android.util.Log.e("SunflowerRenderer", "Shader compilation failed", t)
          }
          return
        }
        1 -> {
          val meshes = prebuiltMeshes ?: return
          initCoreMeshes(meshes)
          initWorldMeshesPartA(meshes)
          initWorldMeshesPartB(meshes)
          initStage = 2
          return
        }
        2 -> {
          ensureBitmapPrepStarted()
          val bitmaps = prebuiltBitmaps ?: return
          initTexturesPartA(bitmaps)
          initTexturesPartB(bitmaps)
          TerrainMath.activeTerrainProfile = landscape.terrainProfile
          val cx = floor(car.x / TerrainMath.CHUNK_SIZE).toInt()
          val cz = floor(car.z / TerrainMath.CHUNK_SIZE).toInt()
          lastChunkX = cx
          lastChunkZ = cz
          lastQualityPreset = qualityPreset
          rebuildChunks(cx, cz)
          lastTerrainX = car.x
          lastTerrainZ = car.z
          rebuildTerrainMesh(car.x, car.z)
          initStage = 3
          lastFrameNs = System.nanoTime()
        }
      }
    }

    val nowNs = System.nanoTime()
    val rawDt = if (lastFrameNs == 0L) 0.016f else (nowNs - lastFrameNs) / 1_000_000_000f
    lastFrameNs = nowNs
    val dt = rawDt.coerceIn(0.001f, 0.05f)

    handlePendingCommands()

    val effectivePaused = isPaused && !inMenu
    val canDriveCar = !inMenu && !effectivePaused && mission.mode == MissionMode.PLAY
    if (!effectivePaused) {
      simTime += dt
      val weatherAtmo = SkyTransition.computeAtmosphere(landscape, car.distanceMeters, weatherAtmosphere)
      val rainGoal = if (weatherAtmosphere == WeatherAtmosphere.STARRY_RAIN) 1f else 0f
      rainMix += (rainGoal - rainMix) * (1f - exp(-2.2f * dt))
      mistMix += (weatherAtmo.mistAmount - mistMix) * (1f - exp(-2.2f * dt))

      if (inMenu) {
        // Keep car stationary in Garage showcase so user can admire paint & details, drive along road on Chapters tab
        if (!menuShowcaseCar) {
          car = TerrainMath.stepPhysics(car, input, activeObstacles, dt, autoTour = true)
        }
      } else if (canDriveCar) {
        if (isOnFoot) {
          if (!mission.cutsceneActive) {
            walker =
              TerrainMath.stepWalker(
                prev = walker,
                input = input,
                obstacles = activeObstacles,
                carX = car.x,
                carZ = car.z,
                dtRaw = dt,
              )
          }
        } else {
          val snap = mission.snapshot(car)
          val navTargetX =
            if (snap.missionSpec.kind == MissionKind.DELIVER && snap.carryingDeliverables > 0 && snap.targetHomeX != null) {
              snap.targetHomeX
            } else {
              mission.items.firstOrNull { !it.taken }?.x
            }
          val navTargetZ =
            if (snap.missionSpec.kind == MissionKind.DELIVER && snap.carryingDeliverables > 0 && snap.targetHomeZ != null) {
              snap.targetHomeZ
            } else {
              mission.items.firstOrNull { !it.taken }?.z
            }
          car =
            TerrainMath.stepPhysics(
              prev = car,
              input = input,
              obstacles = activeObstacles,
              dtRaw = dt,
              autoTour = false,
              autoDrive = autoDrive,
              targetX = navTargetX,
              targetZ = navTargetZ,
            )
        }
      }

      val activeX = if (!inMenu && isOnFoot) walker.x else car.x
      val activeZ = if (!inMenu && isOnFoot) walker.z else car.z
      val activeAlt = if (!inMenu && isOnFoot) 0f else car.altitude
      val activeSpd = if (!inMenu && isOnFoot) walker.speed else car.speed

      val prevMode = mission.mode
      mission.stepPose(
        dt = dt,
        playerX = activeX,
        playerZ = activeZ,
        playerAltitude = activeAlt,
        playerSpeed = activeSpd,
        inMenu = inMenu,
        onPickup = onPickupSfx,
        onCrowHit = onCrowHitSfx,
        onSurprise = { onSurpriseSfx() },
      )
      if (prevMode == MissionMode.PLAY && mission.mode == MissionMode.WON) {
        onWinSfx()
      }

      catCompanion =
        TerrainMath.stepCatCompanion(
          prev = catCompanion,
          walker = walker,
          isOnFoot = !inMenu && isOnFoot,
          carX = car.x,
          carZ = car.z,
          carAngle = car.angle,
          cutsceneActive = mission.cutsceneActive,
          dtRaw = dt,
        )

      if (mission.cutsceneActive) {
        val cProg = (1f - (mission.cutsceneTimer / LevelMissionState.CUTSCENE_DURATION_SEC)).coerceIn(0f, 1f)
        paintWaveRadius = cProg * 28f
        paintWaveIntensity = sin(cProg * PI.toFloat()).coerceIn(0f, 1f)
      } else {
        paintWaveIntensity = 0f
      }
    }

    val playerX = if (!inMenu && isOnFoot) walker.x else car.x
    val playerZ = if (!inMenu && isOnFoot) walker.z else car.z
    val playerAngle = if (!inMenu && isOnFoot) walker.angle else car.angle
    val playerSpeed = if (!inMenu && isOnFoot) walker.speed else car.speed

    onAudioUpdate(if (canDriveCar && !isOnFoot) car.speed else 0f, rainMix, effectivePaused, inMenu)

    val cx = floor(playerX / TerrainMath.CHUNK_SIZE).toInt()
    val cz = floor(playerZ / TerrainMath.CHUNK_SIZE).toInt()
    if (cx != lastChunkX || cz != lastChunkZ || lastQualityPreset != qualityPreset) {
      lastChunkX = cx
      lastChunkZ = cz
      lastQualityPreset = qualityPreset
      rebuildChunks(cx, cz)
    }

    if (lastTerrainX.isNaN() || absDist(playerX - lastTerrainX, playerZ - lastTerrainZ) > 2.2f) {
      lastTerrainX = playerX
      lastTerrainZ = playerZ
      rebuildTerrainMesh(playerX, playerZ)
    }

    updateCamera(dt)
    updatePetals(playerX, playerZ)
    updateAmbientLife(playerX, playerZ)
    if (landscape.crowCount == 0) updatePeacefulBirds(playerX, playerZ)
    if (mission.crows.isNotEmpty()) updateCrowsFromMission()

    val nowMs = nowNs / 1_000_000L
    if (nowMs - lastHudSyncMs >= 50L) {
      lastHudSyncMs = nowMs
      val kmh = kotlin.math.round(kotlin.math.abs(playerSpeed) * 3.6f).toInt()
      val landmarks =
        activeObstacles
          .asSequence()
          .filter {
            it.type != StructureType.CYPRESS &&
              it.type != StructureType.STONE_WALL &&
              it.type != StructureType.ANIMAL
          }
          .map { MiniMapLandmark(it.x - playerX, it.z - playerZ, it.type) }
          .filter { it.dx * it.dx + it.dz * it.dz < 115f * 115f }
          .take(12)
          .toList()

      val drops =
        mission.items.map { MiniMapDrop(it.x - playerX, it.z - playerZ, it.taken) }

      val reportedOnFoot = desiredOnFoot && !inMenu
      onTelemetry(
        TelemetrySnapshot(
          speedKmh = kmh,
          distanceKm = car.distanceMeters / 1000f,
          isFlying = if (reportedOnFoot) false else car.isFlying,
          isCruise = if (reportedOnFoot) false else car.isCruise,
          isOnFoot = reportedOnFoot,
          parkedCarX = car.x,
          parkedCarZ = car.z,
          autoDrive = if (reportedOnFoot) false else autoDrive,
          speedGearNumber = if (reportedOnFoot) 1 else TerrainMath.computeSpeedGearNumber(car.speed),
          cameraMode = cameraMode,
          playMode = mission.playMode,
          gear = if (reportedOnFoot) GearStatus.PARK else TerrainMath.computeGear(car, isPaused, inMenu),
          carX = playerX,
          carZ = playerZ,
          carAngle = playerAngle,
          nearbyLandmarks = landmarks,
          nearbyDrops = drops,
          mission = mission.snapshotPose(playerX, playerZ, playerAngle),
          blackCatDx = catCompanion.x - playerX,
          blackCatDz = catCompanion.z - playerZ,
          showBlackCat = !inMenu && isOnFoot,
        )
      )
    }

    renderFrameWithPostProcess()
  }

  private fun applyOnFootMode(enable: Boolean) {
    if (enable == isOnFoot) return
    if (enable) {
      autoDrive = false
      car =
        car.copy(
          speed = 0f,
          isCruise = false,
          isFlying = false,
          altitude = 0f,
          altVelocity = 0f,
          y = TerrainMath.effectiveGroundHeight(car.x, car.z),
          isBrakingLight = false,
        )
      val wx = car.x - cos(car.angle) * 2.15f
      val wz = car.z + sin(car.angle) * 2.15f
      walker =
        WalkerState(
          x = wx,
          z = wz,
          y = TerrainMath.effectiveGroundHeight(wx, wz),
          angle = car.angle,
          speed = 0f,
          walkPhase = 0f,
          isRunning = false,
        )
      isOnFoot = true
      desiredOnFoot = true
    } else {
      isOnFoot = false
      desiredOnFoot = false
      walker = WalkerState()
      car = car.copy(speed = 0f, isCruise = false, isBrakingLight = false)
    }
  }

  private fun handlePendingCommands() {
    pendingChapterChange?.let { (chapter, showIntro, mode) ->
      pendingChapterChange = null
      landscape = chapter
      playMode = mode
      TerrainMath.activeTerrainProfile = chapter.terrainProfile
      sunDir = normalize3(floatArrayOf(30f, chapter.sunHeight, -20f))
      activeVillagePlacements = VillageBuilder.buildChapterVillage(chapter.villageKey)
      mission.loadChapter(chapter, showIntro = showIntro, newPlayMode = mode, newMissionIndex = pendingMissionIndex)
      isOnFoot = false
      desiredOnFoot = false
      pendingOnFootSet = null
      walker = WalkerState()
      resetTouchLook()
      resetCarPosition()
    }
    pendingPlayModeChange?.let { mode ->
      pendingPlayModeChange = null
      playMode = mode
      val keepIntro = mission.mode == MissionMode.INTRO || inMenu
      mission.loadChapter(landscape, showIntro = keepIntro, newPlayMode = mode, newMissionIndex = mission.missionIndex)
    }
    if (pendingStartMissionPlay) {
      pendingStartMissionPlay = false
      mission.startPlaying()
    }
    if (pendingReset) {
      pendingReset = false
      isOnFoot = false
      desiredOnFoot = false
      pendingOnFootSet = null
      walker = WalkerState()
      mission.loadChapter(landscape, showIntro = false, newPlayMode = playMode, newMissionIndex = mission.missionIndex)
      resetCarPosition()
    }
    pendingOnFootSet?.let { enabled ->
      pendingOnFootSet = null
      applyOnFootMode(enabled)
      if (enabled) onCatMeowSfx()
    }
    pendingFlySet?.let { enabled ->
      pendingFlySet = null
      if (isOnFoot) applyOnFootMode(false)
      car = car.copy(isFlying = enabled)
    }
    if (pendingFlyToggle) {
      pendingFlyToggle = false
      if (!isOnFoot) {
        car = car.copy(isFlying = !car.isFlying)
      }
    }
    if (pendingCruiseToggle) {
      pendingCruiseToggle = false
      if (!isOnFoot) {
        car = car.copy(isCruise = !car.isCruise)
      }
    }
    if (pendingPhotoHudTrigger) {
      pendingPhotoHudTrigger = false
      val px = if (!inMenu && isOnFoot) walker.x else car.x
      val pz = if (!inMenu && isOnFoot) walker.z else car.z
      mission.triggerPhotoCaptureFromPose(px, pz, onPickup = onPickupSfx)
    }
    if (pendingPaintTouch) {
      pendingPaintTouch = false
      val zone = mission.triggerPaintTouchAt(walker.x, walker.z, isOnFoot)
      if (zone != null) {
        val faceYaw = atan2(-(zone.x - walker.x), -(zone.z - walker.z))
        walker = walker.copy(angle = faceYaw, speed = 0f, isRunning = false)
        paintWaveX = zone.x
        paintWaveZ = zone.z
        paintWaveRadius = 0f
        paintWaveIntensity = 1f
        onPaintRestoreSfx()
      }
    }
  }

  private fun resetCarPosition() {
    car = CarPhysicsState()
    camX = car.x + sin(car.angle) * 7.8f
    camY = car.y + 3.4f
    camZ = car.z + cos(car.angle) * 7.8f
    lastChunkX = Int.MIN_VALUE
    lastTerrainX = Float.NaN
  }

  private fun activeCarSet(): CarGlSet {
    carGlSets[carModel]?.let { return it }
    pendingCarMeshes.remove(carModel)?.let { meshSet ->
      val glSet = CarGlSet(meshSet)
      carGlSets[carModel] = glSet
      return glSet
    }
    return carGlSets.getValue(VintageCarModel.MAVI_KIRLANGIC)
  }

  private fun updateCamera(dt: Float) {
    val walking = !inMenu && isOnFoot
    val focusX = if (walking) walker.x else car.x
    val focusY = if (walking) walker.y + 0.35f else car.y
    val focusZ = if (walking) walker.z else car.z
    val focusAngle = if (walking) walker.angle else car.angle
    val speedAbs = kotlin.math.abs(if (walking) walker.speed else car.speed)
    val activeCar = activeCarSet()

    val lookBlend = 1f - exp(-12f * dt)
    smoothTouchYaw += (touchYawOffset - smoothTouchYaw) * lookBlend
    smoothTouchPitch += (touchPitchOffset - smoothTouchPitch) * lookBlend

    val targetFov =
      when {
        inMenu -> 50f
        cameraMode == CameraMode.HOOD -> 68f
        cameraMode == CameraMode.COCKPIT -> 72f
        cameraMode == CameraMode.WIDE_REAR -> 68f + (speedAbs * 0.24f).coerceIn(0f, 8f)
        cameraMode == CameraMode.BIRDS_EYE -> 60f
        cameraMode == CameraMode.CINEMATIC -> 48f
        cameraMode == CameraMode.CLOSE -> 58f + (speedAbs * 0.20f).coerceIn(0f, 8f)
        else -> 56f + (speedAbs * 0.26f).coerceIn(0f, 11f)
      }
    currentFov += (targetFov - currentFov) * (1f - exp(-5f * dt))
    val aspect = viewWidth.toFloat() / viewHeight.toFloat()
    val nearClip = if (!inMenu && cameraMode == CameraMode.COCKPIT) 0.10f else 0.2f
    Matrix.perspectiveM(projMat, 0, currentFov, aspect, nearClip, 420f)

    if (walking && (cameraMode == CameraMode.HOOD || cameraMode == CameraMode.COCKPIT)) {
      val stepBob = if (kotlin.math.abs(walker.speed) > 0.3f) kotlin.math.abs(sin(walker.walkPhase)) * 0.055f else 0f
      camX = walker.x - sin(walker.angle) * 0.12f
      camZ = walker.z - cos(walker.angle) * 0.12f
      camY = walker.y + 1.66f + stepBob
      val lookAngle = walker.angle + smoothTouchYaw
      val lookX = camX - sin(lookAngle) * 20f
      val lookZ = camZ - cos(lookAngle) * 20f
      val lookY = camY - 0.35f + smoothTouchPitch * 16f
      Matrix.setLookAtM(viewMat, 0, camX, camY, camZ, lookX, lookY, lookZ, 0f, 1f, 0f)
      Matrix.multiplyMM(vpMat, 0, projMat, 0, viewMat, 0)
      return
    }

    if (!inMenu && !walking && cameraMode == CameraMode.HOOD) {
      // Rock-solid hood camera perched right ahead of windscreen, rotatable 360° with touch look
      val zOff = activeCar.hoodEyeZ - 0.34f
      val yOff = activeCar.hoodEyeY - 0.14f
      camX = car.x + sin(car.angle) * zOff
      camZ = car.z + cos(car.angle) * zOff
      camY = car.y + yOff
      val lookAngle = car.angle + smoothTouchYaw
      val pitchDelta = smoothTouchPitch * 18f - car.pitch * 8f
      val lookX = camX - sin(lookAngle) * 24f
      val lookZ = camZ - cos(lookAngle) * 24f
      val lookY = camY - 0.5f + pitchDelta
      Matrix.setLookAtM(viewMat, 0, camX, camY, camZ, lookX, lookY, lookZ, 0f, 1f, 0f)
      Matrix.multiplyMM(vpMat, 0, projMat, 0, viewMat, 0)
      return
    }

    if (!inMenu && !walking && cameraMode == CameraMode.COCKPIT) {
      // Clip-free panoramic driver eye behind rotating wooden steering wheel & painted hood
      val localX = -0.22f
      val localZ = activeCar.driverSeatZ + 0.08f
      val cosA = cos(car.angle)
      val sinA = sin(car.angle)
      camX = car.x + localX * cosA + localZ * sinA
      camZ = car.z - localX * sinA + localZ * cosA
      camY = car.y + activeCar.driverSeatY + 0.16f
      val lookAngle = car.angle + smoothTouchYaw
      val lookX = camX - sin(lookAngle) * 24f
      val lookZ = camZ - cos(lookAngle) * 24f
      val lookY = camY - 0.85f + smoothTouchPitch * 18f - car.pitch * 6f
      Matrix.setLookAtM(viewMat, 0, camX, camY, camZ, lookX, lookY, lookZ, 0f, 1f, 0f)
      Matrix.multiplyMM(vpMat, 0, projMat, 0, viewMat, 0)
      return
    }

    if (!inMenu && walking && mission.cutsceneActive) {
      val prog = (1f - (mission.cutsceneTimer / LevelMissionState.CUTSCENE_DURATION_SEC)).coerceIn(0f, 1f)
      val orbit = walker.angle + 0.72f - prog * 1.10f
      val dist = 3.55f + sin(prog * PI.toFloat()) * 0.55f
      val cTargetX = walker.x + sin(orbit) * dist
      val cTargetZ = walker.z + cos(orbit) * dist
      val cTargetY = walker.y + 1.48f + prog * 0.48f
      val follow = 1f - exp(-8.5f * dt)
      camX += (cTargetX - camX) * follow
      camY += (cTargetY - camY) * follow
      camZ += (cTargetZ - camZ) * follow
      val lookX = walker.x - sin(walker.angle) * 1.9f
      val lookZ = walker.z - cos(walker.angle) * 1.9f
      val lookY = walker.y + 1.05f
      Matrix.setLookAtM(viewMat, 0, camX, camY, camZ, lookX, lookY, lookZ, 0f, 1f, 0f)
      Matrix.multiplyMM(vpMat, 0, projMat, 0, viewMat, 0)
      return
    }

    var targetCamX: Float
    var targetCamY: Float
    var targetCamZ: Float
    var lookAheadX: Float
    var lookAheadY: Float
    var lookAheadZ: Float

    if (inMenu && menuShowcaseCar) {
      val orbit = car.angle + simTime * 0.45f + smoothTouchYaw
      val dist = 5.4f
      targetCamX = car.x + sin(orbit) * dist
      targetCamZ = car.z + cos(orbit) * dist
      targetCamY = car.y + 1.95f + sin(simTime * 0.6f) * 0.14f + smoothTouchPitch * 2.2f
      lookAheadX = car.x
      lookAheadZ = car.z
      lookAheadY = car.y - 0.48f
    } else if (inMenu && (menuShowcaseCar || cameraMode == CameraMode.CHASE)) {
      val orbit = car.angle + smoothTouchYaw
      val tourSway = sin(simTime * 0.28f) * 1.8f
      val dist = 7.2f
      targetCamX = car.x + sin(orbit) * dist + cos(orbit) * tourSway
      targetCamZ = car.z + cos(orbit) * dist - sin(orbit) * tourSway
      targetCamY = car.y + 2.85f - smoothTouchPitch * 1.4f
      lookAheadX = car.x - sin(orbit) * 3.0f
      lookAheadZ = car.z - cos(orbit) * 3.0f
      lookAheadY = car.y - 0.62f + smoothTouchPitch * 6.0f
    } else {
      when (cameraMode) {
        CameraMode.WIDE_REAR -> {
          val orbit = focusAngle + smoothTouchYaw
          val dist = if (walking) 6.3f else 10.6f + speedAbs * 0.055f + (if (car.isFlying) 1.5f else 0f)
          val height = (if (walking) 2.95f else 4.35f + (if (car.isFlying) 1.2f else 0f)) - smoothTouchPitch * 1.8f
          targetCamX = focusX + sin(orbit) * dist
          targetCamZ = focusZ + cos(orbit) * dist
          targetCamY = focusY + height
          lookAheadX = focusX - sin(orbit) * 5.2f
          lookAheadZ = focusZ - cos(orbit) * 5.2f
          lookAheadY = focusY + 1.12f + smoothTouchPitch * 7.2f
        }
        CameraMode.FRONT_LANDSCAPE -> {
          val orbit = focusAngle + PI.toFloat() + smoothTouchYaw
          val dist = if (walking) 4.6f else 8.4f
          targetCamX = focusX + sin(orbit) * dist
          targetCamZ = focusZ + cos(orbit) * dist
          targetCamY = focusY + (if (walking) 2.25f else 3.85f) - smoothTouchPitch * 1.5f
          lookAheadX = focusX - sin(focusAngle + smoothTouchYaw) * 18f
          lookAheadZ = focusZ - cos(focusAngle + smoothTouchYaw) * 18f
          lookAheadY = focusY + 1.65f + smoothTouchPitch * 7.5f
        }
        CameraMode.BIRDS_EYE -> {
          val orbit = focusAngle + smoothTouchYaw
          targetCamX = focusX + sin(orbit) * 5.2f
          targetCamZ = focusZ + cos(orbit) * 5.2f
          targetCamY = focusY + (if (walking) 17.5f else 24.5f) - smoothTouchPitch * 4.0f
          lookAheadX = focusX - sin(orbit) * 4.0f
          lookAheadZ = focusZ - cos(orbit) * 4.0f
          lookAheadY = focusY + 0.5f
        }
        CameraMode.CINEMATIC -> {
          val orbit = focusAngle + sin(simTime * 0.24f) * 0.92f + smoothTouchYaw
          val dist = if (walking) 6.2f else 10.4f
          targetCamX = focusX + sin(orbit) * dist
          targetCamZ = focusZ + cos(orbit) * dist
          targetCamY = focusY + (if (walking) 3.0f else 4.8f) + cos(simTime * 0.35f) * 0.65f - smoothTouchPitch * 2.0f
          lookAheadX = focusX - sin(focusAngle) * 2.8f
          lookAheadZ = focusZ - cos(focusAngle) * 2.8f
          lookAheadY = focusY + 0.95f + smoothTouchPitch * 5.0f
        }
        CameraMode.CLOSE -> {
          val orbit = focusAngle + smoothTouchYaw
          val dist = if (walking) 3.15f else 5.0f + speedAbs * 0.025f + (if (car.isFlying) 0.8f else 0f)
          val height = (if (walking) 1.72f else 2.15f + (if (car.isFlying) 0.7f else 0f)) - smoothTouchPitch * 1.1f
          targetCamX = focusX + sin(orbit) * dist
          targetCamZ = focusZ + cos(orbit) * dist
          targetCamY = focusY + height
          lookAheadX = focusX - sin(orbit) * 3.0f
          lookAheadZ = focusZ - cos(orbit) * 3.0f
          lookAheadY = focusY + 0.95f + smoothTouchPitch * 5.5f
        }
        CameraMode.CHASE,
        CameraMode.COCKPIT,
        CameraMode.HOOD -> {
          val orbit = focusAngle + smoothTouchYaw
          val dist = if (walking) 4.25f else 7.3f + speedAbs * 0.042f + (if (car.isFlying) 1.1f else 0f)
          val height = (if (walking) 2.05f else 3.02f + (if (car.isFlying) 0.95f else 0f)) - smoothTouchPitch * 1.5f
          targetCamX = focusX + sin(orbit) * dist
          targetCamZ = focusZ + cos(orbit) * dist
          targetCamY = focusY + height
          lookAheadX = focusX - sin(orbit) * 3.2f
          lookAheadZ = focusZ - cos(orbit) * 3.2f
          lookAheadY = focusY + 1.05f + smoothTouchPitch * 6.5f
        }
      }
    }

    for (obs in activeObstacles) {
      if (
        obs.radius <= 0.05f ||
          obs.type == StructureType.HAY_BALE ||
          obs.type == StructureType.STONE_WALL ||
          obs.type == StructureType.STONE_TUNNEL ||
          obs.type == StructureType.STONE_ARCH_BRIDGE
      ) {
        continue
      }
      val dx = targetCamX - obs.x
      val dz = targetCamZ - obs.z
      val minR = obs.radius + 1.1f
      if (dx * dx + dz * dz < minR * minR && targetCamY < TerrainMath.heightAt(obs.x, obs.z) + obs.height) {
        targetCamX = focusX + sin(focusAngle) * 3.5f
        targetCamZ = focusZ + cos(focusAngle) * 3.5f
      }
    }

    val terrainUnderCam = TerrainMath.heightAt(targetCamX, targetCamZ)
    if (targetCamY < terrainUnderCam + 1.35f) {
      targetCamY = terrainUnderCam + 1.35f
    }

    val followRate = if (cameraMode == CameraMode.CLOSE && !inMenu) 10.5f else 9.0f
    val follow = 1f - exp(-followRate * dt)
    camX += (targetCamX - camX) * follow
    camY += (targetCamY - camY) * follow
    camZ += (targetCamZ - camZ) * follow

    Matrix.setLookAtM(viewMat, 0, camX, camY, camZ, lookAheadX, lookAheadY, lookAheadZ, 0f, 1f, 0f)
    Matrix.multiplyMM(vpMat, 0, projMat, 0, viewMat, 0)
  }

  private fun initTerrainBuffers() {
    val quads = (gridN - 1) * (gridN - 1)
    terrainIndexCount = quads * 6
    val indices = ShortArray(terrainIndexCount)
    var p = 0
    for (iz in 0 until gridN - 1) {
      for (ix in 0 until gridN - 1) {
        val a = iz * gridN + ix
        val b = a + 1
        val c = a + gridN + 1
        val d = a + gridN
        indices[p++] = a.toShort()
        indices[p++] = d.toShort()
        indices[p++] = c.toShort()
        indices[p++] = a.toShort()
        indices[p++] = c.toShort()
        indices[p++] = b.toShort()
      }
    }
    val ib =
      ByteBuffer.allocateDirect(indices.size * 2)
        .order(ByteOrder.nativeOrder())
        .asShortBuffer()
        .put(indices)
    ib.position(0)

    terrainBuffer =
      ByteBuffer.allocateDirect(terrainData.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()

    val vaos = IntArray(1)
    val bufs = IntArray(2)
    GLES30.glGenVertexArrays(1, vaos, 0)
    GLES30.glGenBuffers(2, bufs, 0)
    terrainVao = vaos[0]
    terrainVbo = bufs[0]
    val ebo = bufs[1]

    GLES30.glBindVertexArray(terrainVao)
    GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, terrainVbo)
    GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, terrainData.size * 4, null, GLES30.GL_DYNAMIC_DRAW)
    GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, ebo)
    GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, indices.size * 2, ib, GLES30.GL_STATIC_DRAW)

    val stride = terrainFloatStride * 4
    GLES30.glEnableVertexAttribArray(0)
    GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
    GLES30.glEnableVertexAttribArray(1)
    GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 3 * 4)
    GLES30.glEnableVertexAttribArray(2)
    GLES30.glVertexAttribPointer(2, 3, GLES30.GL_FLOAT, false, stride, 6 * 4)
    GLES30.glBindVertexArray(0)
  }

  private fun rebuildTerrainMesh(centerX: Float, centerZ: Float) {
    val half = (gridN - 1) * 0.5f
    val maxExtent = 185f
    var idx = 0
    for (iz in 0 until gridN) {
      val nz = (iz - half) / half
      val offZ = sign(nz) * (0.18f * kotlin.math.abs(nz) + 0.82f * nz * nz) * maxExtent
      val wz = centerZ + offZ
      for (ix in 0 until gridN) {
        val nx = (ix - half) / half
        val offX = sign(nx) * (0.18f * kotlin.math.abs(nx) + 0.82f * nx * nx) * maxExtent
        val wx = centerX + offX
        val wy = TerrainMath.heightAt(wx, wz)
        val n = TerrainMath.normalAt(wx, wz)

        terrainData[idx++] = wx
        terrainData[idx++] = wy
        terrainData[idx++] = wz
        terrainData[idx++] = n[0]
        terrainData[idx++] = n[1]
        terrainData[idx++] = n[2]
        terrainData[idx++] = 1f
        terrainData[idx++] = 1f
        terrainData[idx++] = 1f
        terrainData[idx++] = 0f
        terrainData[idx++] = 0f
        terrainData[idx++] = 0f
      }
    }
    terrainBuffer.clear()
    terrainBuffer.put(terrainData)
    terrainBuffer.position(0)
    GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, terrainVbo)
    GLES30.glBufferSubData(GLES30.GL_ARRAY_BUFFER, 0, terrainData.size * 4, terrainBuffer)
  }

  private fun rebuildChunks(centerCx: Int, centerCz: Int) {
    activeObstacles.clear()
    for (vp in activeVillagePlacements) {
      activeObstacles.add(
        WorldObstacle(
          x = vp.x,
          z = vp.z,
          radius = vp.radius,
          height = 12f,
          type =
            when (vp.kind) {
              VillagePieceKind.WINDMILL -> StructureType.WINDMILL
              VillagePieceKind.HAYSTACK -> StructureType.HAY_BALE
              VillagePieceKind.STONE_WALL -> StructureType.STONE_WALL
              VillagePieceKind.CYPRESS_GIANT -> StructureType.CYPRESS
              VillagePieceKind.AUTUMN_TREE -> StructureType.AUTUMN_TREE
              VillagePieceKind.SNOW_PINE -> StructureType.SNOW_PINE
              VillagePieceKind.OLIVE_TREE -> StructureType.OLIVE_TREE
              VillagePieceKind.STONE_ARCH_BRIDGE -> StructureType.STONE_ARCH_BRIDGE
              VillagePieceKind.STONE_TUNNEL -> StructureType.STONE_TUNNEL
              VillagePieceKind.MED_HOUSE -> StructureType.MED_HOUSE
              VillagePieceKind.SNOW_COTTAGE -> StructureType.SNOW_COTTAGE
              VillagePieceKind.BOULEVARD_CAFE -> StructureType.BOULEVARD_CAFE
              VillagePieceKind.LAVENDER_BARN -> StructureType.LAVENDER_BARN
              VillagePieceKind.PAINTER_EASEL,
              VillagePieceKind.VIOLINIST,
              VillagePieceKind.VILLAGER_PAIR,
              VillagePieceKind.FLOWER_GIRL,
              VillagePieceKind.SHEPHERD -> StructureType.PERSON
              VillagePieceKind.CAT,
              VillagePieceKind.DOG,
              VillagePieceKind.COW,
              VillagePieceKind.CHICKEN,
              VillagePieceKind.SHEEP,
              VillagePieceKind.GOAT -> StructureType.ANIMAL
              else -> StructureType.COTTAGE
            },
          yaw = vp.yaw,
          scale = vp.scale,
        )
      )
    }

    var sfCount = 0
    var whCount = 0
    var cyCount = 0
    var grCount = 0
    val radius = 3
    val hasWater = landscape.waterMode != WaterMode.NONE
    val waterCutoff =
      (if (landscape.waterMode == WaterMode.SEA_COAST) TerrainMath.WATER_LEVEL_SEA else TerrainMath.WATER_LEVEL_RIVER) + 0.14f

    for (dz in -radius..radius) {
      for (dx in -radius..radius) {
        val cx = centerCx + dx
        val cz = centerCz + dz
        val chunkObs = TerrainMath.structuresInChunk(cx, cz)
        activeObstacles.addAll(chunkObs)

        for (obs in chunkObs) {
          if (obs.type == StructureType.CYPRESS && cyCount < 80) {
            val base = cyCount * 8
            val y = TerrainMath.heightAt(obs.x, obs.z) - 0.1f
            cypressBuf[base] = obs.x
            cypressBuf[base + 1] = y
            cypressBuf[base + 2] = obs.z
            cypressBuf[base + 3] = obs.scale
            cypressBuf[base + 4] = cos(obs.yaw)
            cypressBuf[base + 5] = sin(obs.yaw)
            cypressBuf[base + 6] = TerrainMath.hash(cx, cz, cyCount) * 6.28f
            cypressBuf[base + 7] = 0.3f + 0.5f * TerrainMath.hash(cx, cz, cyCount + 9)
            cyCount++
          }
        }

        val distChunk = max(kotlin.math.abs(dx), kotlin.math.abs(dz))
        val baseX = cx * TerrainMath.CHUNK_SIZE
        val baseZ = cz * TerrainMath.CHUNK_SIZE

        fun addFlowerOrWheat(fx: Float, fz: Float, scale: Float, yaw: Float, phase: Float, tint: Float) {
          if (TerrainMath.roadDist(fx, fz) < 4.02f) return
          val rawH = TerrainMath.heightAt(fx, fz)
          if (hasWater && rawH < waterCutoff) return
          for (obs in activeObstacles) {
            if (obs.radius <= 0.05f) continue
            val odx = fx - obs.x
            val odz = fz - obs.z
            if (odx * odx + odz * odz < (obs.radius + 1.0f) * (obs.radius + 1.0f)) return
          }
          val fy = rawH - 0.05f
          val cy = cos(yaw)
          val sy = sin(yaw)
          if (sfCount < maxSunflowers) {
            val base = sfCount * 8
            sunflowerBuf[base] = fx
            sunflowerBuf[base + 1] = fy
            sunflowerBuf[base + 2] = fz
            sunflowerBuf[base + 3] = scale
            sunflowerBuf[base + 4] = cy
            sunflowerBuf[base + 5] = sy
            sunflowerBuf[base + 6] = phase
            sunflowerBuf[base + 7] = tint
            sfCount++
          }
          if (whCount < maxSunflowers) {
            val base = whCount * 8
            wheatBuf[base] = fx
            wheatBuf[base + 1] = fy
            wheatBuf[base + 2] = fz
            wheatBuf[base + 3] = scale * 1.15f
            wheatBuf[base + 4] = cy
            wheatBuf[base + 5] = sy
            wheatBuf[base + 6] = phase
            wheatBuf[base + 7] = tint
            whCount++
          }
        }

        // Dense roadside double-banked sunflower / crop avenue hugging both shoulders of nearby roads
        if (distChunk <= 2) {
          val midX = baseX + TerrainMath.CHUNK_SIZE * 0.5f
          val midZ = baseZ + TerrainMath.CHUNK_SIZE * 0.5f
          val kX = kotlin.math.round((midX - TerrainMath.roadOffsetX(midZ)) / TerrainMath.GRID_X)
          val nsSteps = 22
          for (s in 0 until nsSteps) {
            val fz = baseZ + (s + 0.5f) * (TerrainMath.CHUNK_SIZE / nsSteps)
            val rx = TerrainMath.roadOffsetX(fz) + kX * TerrainMath.GRID_X
            if (rx < baseX - 9f || rx > baseX + TerrainMath.CHUNK_SIZE + 9f) continue
            for (side in floatArrayOf(-1f, 1f)) {
              for (row in 0..1) {
                if (sfCount >= maxSunflowers && whCount >= maxSunflowers) break
                val h = TerrainMath.hash(cx, cz, 900 + s * 7 + row * 3 + if (side > 0f) 1 else 0)
                val lat = (4.18f + row * 1.38f + h * 0.85f) * side
                val jz = (TerrainMath.hash(cx, cz, 1200 + s * 5 + row) - 0.5f) * 0.9f
                val fx = rx + lat
                val pz = fz + jz
                val sc = 0.95f + 0.45f * TerrainMath.hash(cx, cz, 1500 + s * 3 + row)
                val yaw = (h - 0.5f) * 1.1f + if (side < 0f) 0.25f else -0.25f
                addFlowerOrWheat(fx, pz, sc, yaw, h * 6.283f, h)
              }
            }
          }

          val kZ = kotlin.math.round((midZ - TerrainMath.roadOffsetZ(midX)) / TerrainMath.GRID_Z)
          val ewSteps = 20
          for (s in 0 until ewSteps) {
            val fx = baseX + (s + 0.5f) * (TerrainMath.CHUNK_SIZE / ewSteps)
            val rz = TerrainMath.roadOffsetZ(fx) + kZ * TerrainMath.GRID_Z
            if (rz < baseZ - 9f || rz > baseZ + TerrainMath.CHUNK_SIZE + 9f) continue
            for (side in floatArrayOf(-1f, 1f)) {
              for (row in 0..1) {
                if (sfCount >= maxSunflowers && whCount >= maxSunflowers) break
                val h = TerrainMath.hash(cx, cz, 2100 + s * 7 + row * 3 + if (side > 0f) 1 else 0)
                val lat = (4.18f + row * 1.38f + h * 0.85f) * side
                val jx = (TerrainMath.hash(cx, cz, 2400 + s * 5 + row) - 0.5f) * 0.9f
                val px = fx + jx
                val fz = rz + lat
                val sc = 0.92f + 0.45f * TerrainMath.hash(cx, cz, 2700 + s * 3 + row)
                val yaw = (h - 0.5f) * 1.2f
                addFlowerOrWheat(px, fz, sc, yaw, h * 6.283f, h)
              }
            }
          }
        }

        val densityFactor =
          when (qualityPreset) {
            QualityPreset.FLUENT -> 0.65f
            QualityPreset.BALANCED -> 0.85f
            QualityPreset.RICH -> 1.0f
          }
        val baseFlowers =
          when (distChunk) {
            0 -> 150
            1 -> 105
            2 -> 52
            else -> 22
          }
        val targetFlowers = (baseFlowers * densityFactor).toInt().coerceAtLeast(10)
        for (i in 0 until targetFlowers) {
          if (sfCount >= maxSunflowers && whCount >= maxSunflowers) break
          val fx = baseX + TerrainMath.hash(cx, cz, i * 3 + 1) * TerrainMath.CHUNK_SIZE
          val fz = baseZ + TerrainMath.hash(cx, cz, i * 3 + 2) * TerrainMath.CHUNK_SIZE
          val scale = 0.85f + 0.48f * TerrainMath.hash(cx, cz, i * 3 + 3)
          val yaw = (TerrainMath.hash(cx, cz, i * 5 + 7) - 0.5f) * 1.4f
          val phase = TerrainMath.hash(cx, cz, i * 7 + 11) * 6.283f
          val tint = TerrainMath.hash(cx, cz, i * 11 + 13)
          addFlowerOrWheat(fx, fz, scale, yaw, phase, tint)
        }

        if (distChunk <= 2) {
          val baseGrass = if (distChunk == 0) 110 else if (distChunk == 1) 70 else 32
          val targetGrass = (baseGrass * densityFactor).toInt().coerceAtLeast(12)
          for (i in 0 until targetGrass) {
            if (grCount >= maxGrassTufts) break
            val gx = baseX + TerrainMath.hash(cx, cz, i * 5 + 401) * TerrainMath.CHUNK_SIZE
            val gz = baseZ + TerrainMath.hash(cx, cz, i * 5 + 402) * TerrainMath.CHUNK_SIZE
            if (TerrainMath.roadDist(gx, gz) < 3.55f) continue
            val rawGy = TerrainMath.heightAt(gx, gz)
            if (hasWater && rawGy < waterCutoff) continue
            val gy = rawGy - 0.04f
            val yaw = TerrainMath.hash(cx, cz, i * 5 + 403) * 6.283f
            val scale = 0.75f + 0.55f * TerrainMath.hash(cx, cz, i * 5 + 404)
            val base = grCount * 8
            grassBuf[base] = gx
            grassBuf[base + 1] = gy
            grassBuf[base + 2] = gz
            grassBuf[base + 3] = scale
            grassBuf[base + 4] = cos(yaw)
            grassBuf[base + 5] = sin(yaw)
            grassBuf[base + 6] = TerrainMath.hash(cx, cz, i * 5 + 405) * 6.283f
            grassBuf[base + 7] = TerrainMath.hash(cx, cz, i * 5 + 406)
            grCount++
          }
        }
      }
    }

    sunflowerInst.updateInstances(sunflowerBuf, sfCount)
    wheatInst.updateInstances(wheatBuf, whCount)
    irisInst.updateInstances(sunflowerBuf, sfCount)
    autumnFernInst.updateInstances(sunflowerBuf, sfCount)
    winterBushInst.updateInstances(sunflowerBuf, sfCount)
    cypressInst.updateInstances(cypressBuf, cyCount)
    grassInst.updateInstances(grassBuf, grCount)
  }

  private fun initPetalOffsets() {
    for (i in 0 until 200) {
      val b = i * 4
      petalOffsets[b] = (TerrainMath.hash(i, 1, 71) - 0.5f) * 38f
      petalOffsets[b + 1] = 0.6f + TerrainMath.hash(i, 2, 73) * 7.5f
      petalOffsets[b + 2] = (TerrainMath.hash(i, 3, 79) - 0.5f) * 38f
      petalOffsets[b + 3] = TerrainMath.hash(i, 4, 83) * 6.28f
    }
  }

  private fun initAmbientLifeOffsets() {
    for (i in 0 until 80) {
      val b = i * 4
      ambientLifeOffsets[b] = (TerrainMath.hash(i, 5, 191) - 0.5f) * 44f
      ambientLifeOffsets[b + 1] = 0.8f + TerrainMath.hash(i, 6, 193) * 3.8f
      ambientLifeOffsets[b + 2] = (TerrainMath.hash(i, 7, 197) - 0.5f) * 44f
      ambientLifeOffsets[b + 3] = TerrainMath.hash(i, 8, 199) * 6.28f
    }
  }

  private fun updatePetals(anchorX: Float, anchorZ: Float) {
    for (i in 0 until 200) {
      val ob = i * 4
      val phase = petalOffsets[ob + 3]
      val px = anchorX + wrapSigned(petalOffsets[ob] + simTime * 1.6f + sin(simTime + phase), 38f)
      val pz = anchorZ + wrapSigned(petalOffsets[ob + 2] + simTime * 0.9f + cos(simTime * 0.8f + phase), 38f)
      val py = TerrainMath.heightAt(px, pz) + wrapPositive(petalOffsets[ob + 1] - simTime * 0.55f, 8.5f)
      val yaw = simTime * 2.4f + phase
      val b = i * 8
      petalBuf[b] = px
      petalBuf[b + 1] = py
      petalBuf[b + 2] = pz
      petalBuf[b + 3] = 0.9f + 0.45f * sin(phase)
      petalBuf[b + 4] = cos(yaw)
      petalBuf[b + 5] = sin(yaw)
      petalBuf[b + 6] = phase
      petalBuf[b + 7] = 0.6f
    }
    petalInst.updateInstances(petalBuf, 200)
  }

  private fun updateAmbientLife(anchorX: Float, anchorZ: Float) {
    for (i in 0 until 80) {
      val ob = i * 4
      val phase = ambientLifeOffsets[ob + 3]
      val lx = anchorX + wrapSigned(ambientLifeOffsets[ob] + sin(simTime * 0.65f + phase) * 3.2f, 44f)
      val lz = anchorZ + wrapSigned(ambientLifeOffsets[ob + 2] + cos(simTime * 0.55f + phase * 1.3f) * 3.2f, 44f)
      val ly = TerrainMath.heightAt(lx, lz) + ambientLifeOffsets[ob + 1] + sin(simTime * 1.8f + phase) * 0.45f
      val yaw = simTime * 4.2f + phase
      val b = i * 8
      ambientLifeBuf[b] = lx
      ambientLifeBuf[b + 1] = ly
      ambientLifeBuf[b + 2] = lz
      ambientLifeBuf[b + 3] = 0.65f + 0.35f * sin(phase * 2f)
      ambientLifeBuf[b + 4] = cos(yaw)
      ambientLifeBuf[b + 5] = sin(yaw)
      ambientLifeBuf[b + 6] = phase
      ambientLifeBuf[b + 7] = 0.8f
    }
    ambientLifeInst.updateInstances(ambientLifeBuf, 80)
  }

  private fun initPeacefulBirdOffsets() {
    for (i in 0 until 36) {
      val b = i * 4
      peacefulBirdOffsets[b] = (TerrainMath.hash(i, 9, 307) - 0.5f) * 90f
      peacefulBirdOffsets[b + 1] = 10.5f + TerrainMath.hash(i, 10, 311) * 14.0f
      peacefulBirdOffsets[b + 2] = (TerrainMath.hash(i, 11, 313) - 0.5f) * 90f
      peacefulBirdOffsets[b + 3] = TerrainMath.hash(i, 12, 317) * 6.28f
    }
  }

  private fun updatePeacefulBirds(anchorX: Float, anchorZ: Float) {
    for (i in 0 until 36) {
      val ob = i * 4
      val phase = peacefulBirdOffsets[ob + 3]
      val orbitAng = simTime * (0.28f + (i % 4) * 0.05f) + phase
      val bx = anchorX + wrapSigned(peacefulBirdOffsets[ob] + cos(orbitAng) * 14f, 96f)
      val bz = anchorZ + wrapSigned(peacefulBirdOffsets[ob + 2] + sin(orbitAng) * 14f - simTime * 3.8f, 96f)
      val by = TerrainMath.heightAt(bx, bz) + peacefulBirdOffsets[ob + 1] + sin(simTime * 1.4f + phase) * 1.2f
      val heading = orbitAng + PI.toFloat() * 0.5f
      val b = i * 8
      peacefulBirdBuf[b] = bx
      peacefulBirdBuf[b + 1] = by
      peacefulBirdBuf[b + 2] = bz
      peacefulBirdBuf[b + 3] = 0.85f + 0.25f * sin(phase)
      peacefulBirdBuf[b + 4] = cos(heading)
      peacefulBirdBuf[b + 5] = sin(heading)
      peacefulBirdBuf[b + 6] = phase * 3.1f + i * 0.4f
      peacefulBirdBuf[b + 7] = 0.5f + 0.5f * cos(phase)
    }
    peacefulBirdInst.updateInstances(peacefulBirdBuf, 36)
  }

  private fun updateCrowsFromMission() {
    val list = mission.crows
    val count = min(list.size, 48)
    for (i in 0 until count) {
      val c = list[i]
      val wy = TerrainMath.heightAt(c.x, c.z) + c.y
      val b = i * 8
      crowBuf[b] = c.x
      crowBuf[b + 1] = wy
      crowBuf[b + 2] = c.z
      crowBuf[b + 3] = 0.92f
      crowBuf[b + 4] = cos(c.heading)
      crowBuf[b + 5] = sin(c.heading)
      crowBuf[b + 6] = c.phase * 2.7f + i * 0.5f
      crowBuf[b + 7] = 0.35f
    }
    crowInst.updateInstances(crowBuf, count)
  }

  private fun resolveActivePaintingTex(key: String): Int {
    if (activePaintKey == key && activePaintTex != 0) return activePaintTex
    val cached = paintingTexCache[key]
    if (cached != null) {
      activePaintKey = key
      activePaintTex = cached
      return cached
    }
    val uploaded =
      runCatching {
        ProceduralTextures.loadPaintingBitmap(resources, key, maxSize = 1024)?.let { bmp ->
          val tex = ProceduralTextures.uploadTexture(bmp, wrapRepeatX = false, wrapRepeatY = false)
          bmp.recycle()
          tex
        } ?: 0
      }.getOrDefault(0)
    paintingTexCache[key] = uploaded
    activePaintKey = key
    activePaintTex = uploaded
    return uploaded
  }

  private fun captureCurrentFramebuffer(callback: (Bitmap) -> Unit) {
    val w = viewWidth.coerceAtLeast(1)
    val h = viewHeight.coerceAtLeast(1)
    try {
      GLES30.glFinish()
      val buf = ByteBuffer.allocateDirect(w * h * 4).order(ByteOrder.nativeOrder())
      GLES30.glReadPixels(0, 0, w, h, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, buf)
      buf.rewind()
      val rawPixels = IntArray(w * h)
      val bytes = ByteArray(w * h * 4)
      buf.get(bytes)
      for (y in 0 until h) {
        val srcRow = (h - 1 - y) * w * 4
        val dstRow = y * w
        for (x in 0 until w) {
          val p = srcRow + x * 4
          val r = bytes[p].toInt() and 0xFF
          val g = bytes[p + 1].toInt() and 0xFF
          val b = bytes[p + 2].toInt() and 0xFF
          val a = 0xFF
          rawPixels[dstRow + x] = (a shl 24) or (r shl 16) or (g shl 8) or b
        }
      }
      val full = Bitmap.createBitmap(rawPixels, w, h, Bitmap.Config.ARGB_8888)
      val finalBmp =
        if (w > 1280) {
          val scaledH = ((h.toFloat() / w) * 1280f).toInt().coerceAtLeast(1)
          Bitmap.createScaledBitmap(full, 1280, scaledH, true).also {
            if (it !== full) full.recycle()
          }
        } else {
          full
        }
      callback(finalBmp)
    } catch (t: Throwable) {
      android.util.Log.e("SunflowerRenderer", "Photo capture failed", t)
    }
  }

  private fun renderFrameWithPostProcess() {
    // Render crisp directly to default framebuffer (zero full-screen blur filter over the clear car & sky)
    GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
    GLES30.glViewport(0, 0, viewWidth, viewHeight)
    renderWorldScene()
    pendingPhotoCapture?.let { callback ->
      pendingPhotoCapture = null
      captureCurrentFramebuffer(callback)
    }
  }

  private fun findNearestWarmLampPool(ch: VanGoghLandscape, anchorX: Float, anchorZ: Float): FloatArray {
    var bestX = anchorX
    var bestZ = anchorZ
    var bestDist = Float.MAX_VALUE
    var glow = 0f

    if (ch.onRoadLamps) {
      for (it in mission.items) {
        if (!it.taken) continue
        val d = absDist(it.x - anchorX, it.z - anchorZ)
        if (d < bestDist && d < 46f) {
          bestDist = d
          bestX = it.x
          bestZ = it.z
          glow = 1.05f
        }
      }
      for (vp in activeVillagePlacements) {
        if (vp.kind == VillagePieceKind.CAFE_TERRACE) {
          val d = absDist(vp.x - anchorX, vp.z - anchorZ)
          if (d < bestDist && d < 54f) {
            bestDist = d
            bestX = vp.x
            bestZ = vp.z
            glow = 1.25f
          }
        }
      }
    }
    return floatArrayOf(bestX, 0f, bestZ, glow)
  }

  private fun renderWorldScene() {
    GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
    val ch = landscape
    val atmo = SkyTransition.computeAtmosphere(ch, car.distanceMeters, weatherAtmosphere)
    sunDir = normalize3(floatArrayOf(30f + atmo.sunsetAmount * 8f, atmo.sunHeight, -20f))
    val activeX = if (!inMenu && isOnFoot) walker.x else car.x
    val activeY = if (!inMenu && isOnFoot) walker.y else car.y
    val activeZ = if (!inMenu && isOnFoot) walker.z else car.z
    val activeAlt = if (!inMenu && isOnFoot) 0f else car.altitude

    // 1. Sky Dome + Per-Region Real Van Gogh Painting Backdrop
    GLES30.glDisable(GLES30.GL_CULL_FACE)
    GLES30.glDepthMask(false)
    skyShader.use()
    GLES30.glUniformMatrix4fv(skyShader.loc("uViewProj"), 1, false, vpMat, 0)
    GLES30.glUniform3f(skyShader.loc("uCamPos"), camX, camY, camZ)
    GLES30.glUniform1f(skyShader.loc("uTime"), simTime)
    GLES30.glUniform1f(skyShader.loc("uRain"), rainMix)
    GLES30.glUniform1f(skyShader.loc("uStarry"), atmo.starryAmount)
    GLES30.glUniform1f(skyShader.loc("uSunset"), atmo.sunsetAmount)
    GLES30.glUniform1f(skyShader.loc("uMountain"), ch.mountainScale)
    GLES30.glUniform1f(skyShader.loc("uMist"), mistMix)
    GLES30.glUniform1f(skyShader.loc("uSnow"), if (ch.snowDefault) 1f else 0f)
    GLES30.glUniform1f(skyShader.loc("uPaintBurst"), paintWaveIntensity)
    GLES30.glUniform1f(skyShader.loc("uSunsetTint"), ch.sunsetBias)
    GLES30.glUniform1f(skyShader.loc("uPaintHor"), ch.horFrac)
    GLES30.glUniform1f(skyShader.loc("uPaintGlow"), ch.paintGlow)
    GLES30.glUniform3f(skyShader.loc("uHorizon"), atmo.fogColor[0], atmo.fogColor[1], atmo.fogColor[2])
    GLES30.glUniform3f(skyShader.loc("uZenith"), atmo.zenithColor[0], atmo.zenithColor[1], atmo.zenithColor[2])
    GLES30.glUniform3f(skyShader.loc("uSunDir"), sunDir[0], sunDir[1], sunDir[2])
    GLES30.glUniform3f(skyShader.loc("uSunColor"), atmo.sunColor[0], atmo.sunColor[1], atmo.sunColor[2])
    GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
    GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, skyTex)
    GLES30.glUniform1i(skyShader.loc("uSkyTex"), 0)
    val paintTex = resolveActivePaintingTex(ch.key)
    GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
    GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, if (paintTex != 0) paintTex else skyTex)
    GLES30.glUniform1i(skyShader.loc("uPaintTex"), 1)
    skyMesh.draw()
    GLES30.glDepthMask(true)
    GLES30.glEnable(GLES30.GL_CULL_FACE)

    // 2. Rolling Terrain, Dirt/Cobble/Snow/Wet Roads & Water Channels
    val nightHeadlightWeight = max(atmo.starryAmount * 1.15f, max(atmo.sunsetAmount * 0.45f, rainMix * 0.72f))
    val headlightStrength = if (isOnFoot && !inMenu) 0f else nightHeadlightWeight.coerceIn(0f, 1.2f)
    val lampInfo = findNearestWarmLampPool(ch, activeX, activeZ)

    terrainShader.use()
    GLES30.glUniformMatrix4fv(terrainShader.loc("uViewProj"), 1, false, vpMat, 0)
    GLES30.glUniform3f(terrainShader.loc("uCamPos"), camX, camY, camZ)
    GLES30.glUniform3f(terrainShader.loc("uCarPos"), car.x, car.y, car.z)
    GLES30.glUniform1f(terrainShader.loc("uCarAlt"), car.altitude)
    GLES30.glUniform1f(terrainShader.loc("uCarYaw"), car.angle)
    GLES30.glUniform3f(terrainShader.loc("uWalkerPos"), walker.x, walker.y, walker.z)
    GLES30.glUniform1f(terrainShader.loc("uWalkerActive"), if (!inMenu && isOnFoot) 1f else 0f)
    GLES30.glUniform1f(terrainShader.loc("uHeadlight"), headlightStrength)
    GLES30.glUniform3f(terrainShader.loc("uLampLightPos"), lampInfo[0], lampInfo[1], lampInfo[2])
    GLES30.glUniform1f(terrainShader.loc("uLampGlow"), lampInfo[3])
    GLES30.glUniform1f(terrainShader.loc("uTime"), simTime)
    GLES30.glUniform1f(terrainShader.loc("uRain"), rainMix)
    GLES30.glUniform1f(terrainShader.loc("uBraking"), if (!isOnFoot && car.isBrakingLight) 1f else 0f)
    GLES30.glUniform1f(terrainShader.loc("uStarry"), atmo.starryAmount)
    GLES30.glUniform1f(terrainShader.loc("uLightLevel"), atmo.lightLevel)
    GLES30.glUniform1i(terrainShader.loc("uRoadStyle"), ch.roadStyle.id)
    GLES30.glUniform1i(terrainShader.loc("uWaterMode"), ch.waterMode.id)
    val waterLevel =
      if (ch.waterMode == WaterMode.SEA_COAST) TerrainMath.WATER_LEVEL_SEA else TerrainMath.WATER_LEVEL_RIVER
    GLES30.glUniform1f(terrainShader.loc("uWaterLevel"), waterLevel)
    GLES30.glUniform1f(terrainShader.loc("uSnow"), if (ch.snowDefault) 1f else 0f)
    GLES30.glUniform1f(terrainShader.loc("uMist"), mistMix)
    GLES30.glUniform1f(terrainShader.loc("uNeon"), ch.neonAmount)
    GLES30.glUniform3f(terrainShader.loc("uSunDir"), sunDir[0], sunDir[1], sunDir[2])
    GLES30.glUniform3f(terrainShader.loc("uSunColor"), atmo.sunColor[0], atmo.sunColor[1], atmo.sunColor[2])
    val zoneCount = min(mission.colorZones.size, 4)
    for (zi in 0 until zoneCount) {
      val cz = mission.colorZones[zi]
      val baseIdx = zi * 4
      colorZoneUniformVecs[baseIdx] = cz.x
      colorZoneUniformVecs[baseIdx + 1] = cz.z
      colorZoneUniformVecs[baseIdx + 2] = cz.radius
      colorZoneUniformVecs[baseIdx + 3] = cz.restoreProgress
    }

    GLES30.glUniform3f(terrainShader.loc("uFogColor"), atmo.fogColor[0], atmo.fogColor[1], atmo.fogColor[2])
    GLES30.glUniform3f(terrainShader.loc("uGroundLow"), atmo.groundLow[0], atmo.groundLow[1], atmo.groundLow[2])
    GLES30.glUniform3f(terrainShader.loc("uGroundHigh"), atmo.groundHigh[0], atmo.groundHigh[1], atmo.groundHigh[2])
    GLES30.glUniform3f(terrainShader.loc("uCatPos"), catCompanion.x, catCompanion.y, catCompanion.z)
    GLES30.glUniform1f(terrainShader.loc("uCatActive"), if (!inMenu && isOnFoot) 1f else 0f)
    GLES30.glUniform1i(terrainShader.loc("uColorZoneCount"), zoneCount)
    if (zoneCount > 0) {
      GLES30.glUniform4fv(terrainShader.loc("uColorZones"), zoneCount, colorZoneUniformVecs, 0)
    }
    GLES30.glUniform4f(terrainShader.loc("uPaintWave"), paintWaveX, paintWaveZ, paintWaveRadius, paintWaveIntensity)

    GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
    GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, grassTex)
    GLES30.glUniform1i(terrainShader.loc("uGrassTex"), 0)
    GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
    GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, dirtTex)
    GLES30.glUniform1i(terrainShader.loc("uDirtTex"), 1)
    GLES30.glActiveTexture(GLES30.GL_TEXTURE2)
    GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, skyTex)
    GLES30.glUniform1i(terrainShader.loc("uSkyTex"), 2)
    GLES30.glActiveTexture(GLES30.GL_TEXTURE3)
    GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, impastoNormTex)
    GLES30.glUniform1i(terrainShader.loc("uImpastoNormTex"), 3)

    GLES30.glBindVertexArray(terrainVao)
    GLES30.glDrawElements(GLES30.GL_TRIANGLES, terrainIndexCount, GLES30.GL_UNSIGNED_SHORT, 0)
    GLES30.glBindVertexArray(0)

    // 3. Instanced Flowers, Wheat, Lavender, Cypresses, Grass, Crows, Petals & Fireflies/Butterflies
    GLES30.glDisable(GLES30.GL_CULL_FACE)
    foliageShader.use()
    GLES30.glUniformMatrix4fv(foliageShader.loc("uViewProj"), 1, false, vpMat, 0)
    GLES30.glUniform3f(foliageShader.loc("uCamPos"), camX, camY, camZ)
    GLES30.glUniform3f(foliageShader.loc("uSunDir"), sunDir[0], sunDir[1], sunDir[2])
    GLES30.glUniform3f(foliageShader.loc("uSunColor"), atmo.sunColor[0], atmo.sunColor[1], atmo.sunColor[2])
    GLES30.glUniform3f(foliageShader.loc("uFogColor"), atmo.fogColor[0], atmo.fogColor[1], atmo.fogColor[2])
    GLES30.glUniform3f(foliageShader.loc("uFlowerTint"), atmo.flowerTint[0], atmo.flowerTint[1], atmo.flowerTint[2])
    GLES30.glUniform3f(foliageShader.loc("uPetalColor"), ch.petalColor[0], ch.petalColor[1], ch.petalColor[2])
    GLES30.glUniform1f(foliageShader.loc("uBlossom"), ch.blossomAmount)
    GLES30.glUniform1f(foliageShader.loc("uTime"), simTime)
    GLES30.glUniform1f(foliageShader.loc("uRain"), rainMix)
    GLES30.glUniform1f(foliageShader.loc("uLightLevel"), atmo.lightLevel)
    GLES30.glUniform1f(foliageShader.loc("uStarry"), atmo.starryAmount)
    GLES30.glUniform1f(foliageShader.loc("uMist"), mistMix)
    GLES30.glUniform1f(foliageShader.loc("uAmbientGlow"), 0f)
    GLES30.glUniform1i(foliageShader.loc("uFoliageMode"), ch.foliageMode.id)
    GLES30.glUniform3f(foliageShader.loc("uCarPos"), activeX, activeY, activeZ)
    GLES30.glUniform1f(foliageShader.loc("uCarAlt"), activeAlt)
    GLES30.glUniform1i(foliageShader.loc("uColorZoneCount"), zoneCount)
    if (zoneCount > 0) {
      GLES30.glUniform4fv(foliageShader.loc("uColorZones"), zoneCount, colorZoneUniformVecs, 0)
    }
    GLES30.glUniform4f(foliageShader.loc("uPaintWave"), paintWaveX, paintWaveZ, paintWaveRadius, paintWaveIntensity)
    GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
    GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, atlasTex)
    GLES30.glUniform1i(foliageShader.loc("uAtlasTex"), 0)

    grassInst.draw()
    when (ch.foliageMode) {
      FoliageMode.SUNFLOWERS -> sunflowerInst.draw()
      FoliageMode.WHEAT,
      FoliageMode.LAVENDER -> wheatInst.draw()
      FoliageMode.AUTUMN -> autumnFernInst.draw()
      FoliageMode.WINTER -> winterBushInst.draw()
      FoliageMode.COASTAL_IRISES -> irisInst.draw()
    }
    cypressInst.draw()
    if (mission.crows.isNotEmpty()) {
      crowInst.draw()
    } else if (ch.crowCount == 0) {
      peacefulBirdInst.draw()
    }
    if (ch.petalsEnabled) {
      petalInst.draw()
    }
    if (rainMix < 0.55f) {
      GLES30.glUniform1f(foliageShader.loc("uAmbientGlow"), 1.0f)
      ambientLifeInst.draw()
    }
    GLES30.glEnable(GLES30.GL_CULL_FACE)

    // 4. World Landmarks, Village Structures, Collectibles, Vintage Car & Walking Van Gogh
    objShader.use()
    GLES30.glUniformMatrix4fv(objShader.loc("uViewProj"), 1, false, vpMat, 0)
    GLES30.glUniform3f(objShader.loc("uCamPos"), camX, camY, camZ)
    GLES30.glUniform3f(objShader.loc("uSunDir"), sunDir[0], sunDir[1], sunDir[2])
    GLES30.glUniform3f(objShader.loc("uSunColor"), atmo.sunColor[0], atmo.sunColor[1], atmo.sunColor[2])
    GLES30.glUniform3f(objShader.loc("uFogColor"), atmo.fogColor[0], atmo.fogColor[1], atmo.fogColor[2])
    GLES30.glUniform1f(objShader.loc("uTime"), simTime)
    GLES30.glUniform1f(objShader.loc("uRain"), rainMix)
    GLES30.glUniform1f(objShader.loc("uLightLevel"), atmo.lightLevel)
    GLES30.glUniform1f(objShader.loc("uStarry"), atmo.starryAmount)
    GLES30.glUniform1f(objShader.loc("uMist"), mistMix)
    GLES30.glUniform1i(objShader.loc("uColorZoneCount"), zoneCount)
    if (zoneCount > 0) {
      GLES30.glUniform4fv(objShader.loc("uColorZones"), zoneCount, colorZoneUniformVecs, 0)
    }
    GLES30.glUniform4f(objShader.loc("uPaintWave"), paintWaveX, paintWaveZ, paintWaveRadius, paintWaveIntensity)
    GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
    GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, skyTex)
    GLES30.glUniform1i(objShader.loc("uSkyTex"), 1)
    GLES30.glActiveTexture(GLES30.GL_TEXTURE2)
    GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, impastoNormTex)
    GLES30.glUniform1i(objShader.loc("uImpastoNormTex"), 2)

    renderStructures()
    renderVillage()
    if (ch == VanGoghLandscape.SUNFLOWERS || ch == VanGoghLandscape.WHEATFIELD_CROWS) {
      renderPaintedTrain()
    }
    renderMissionCollectibles()
    renderCar(atmo)
    renderWalker()
    renderBlackCatCompanion()

    // 5. Instanced Rain Streaks or Drifting Painterly Snowflakes
    val isSnowing = ch.snowDefault && weatherAtmosphere != WeatherAtmosphere.STARRY_RAIN
    val precipStrength = if (isSnowing) 0.92f else rainMix
    if (precipStrength > 0.02f) {
      GLES30.glEnable(GLES30.GL_BLEND)
      GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
      GLES30.glDepthMask(false)
      GLES30.glDisable(GLES30.GL_CULL_FACE)
      rainShader.use()
      GLES30.glUniformMatrix4fv(rainShader.loc("uViewProj"), 1, false, vpMat, 0)
      GLES30.glUniform3f(rainShader.loc("uCamPos"), camX, camY, camZ)
      GLES30.glUniform1f(rainShader.loc("uTime"), simTime)
      GLES30.glUniform1f(rainShader.loc("uRain"), precipStrength)
      GLES30.glUniform1f(rainShader.loc("uSnowMode"), if (isSnowing) 1f else 0f)
      GLES30.glBindVertexArray(rainVao)
      GLES30.glDrawArraysInstanced(GLES30.GL_TRIANGLES, 0, 6, 420)
      GLES30.glBindVertexArray(0)
      GLES30.glEnable(GLES30.GL_CULL_FACE)
      GLES30.glDepthMask(true)
      GLES30.glDisable(GLES30.GL_BLEND)
    }
  }

  private fun drawWorldMesh(
    mesh: GlMesh,
    gloss: Float = 0.1f,
    emissive: Float = 0f,
    texId: Int = 0,
    tintR: Float = 1f,
    tintG: Float = 1f,
    tintB: Float = 1f,
    alpha: Float = 1f,
    uvOffX: Float = 0f,
    uvOffY: Float = 0f,
    uvScaleX: Float = 1f,
    uvScaleY: Float = 1f,
    isPortrait: Boolean = false,
    skipDesaturate: Boolean = false,
  ) {
    Matrix.invertM(normalMat4, 0, modelMat, 0)
    normalMat3[0] = normalMat4[0]
    normalMat3[1] = normalMat4[4]
    normalMat3[2] = normalMat4[8]
    normalMat3[3] = normalMat4[1]
    normalMat3[4] = normalMat4[5]
    normalMat3[5] = normalMat4[9]
    normalMat3[6] = normalMat4[2]
    normalMat3[7] = normalMat4[6]
    normalMat3[8] = normalMat4[10]

    GLES30.glUniformMatrix4fv(objShader.loc("uModel"), 1, false, modelMat, 0)
    GLES30.glUniformMatrix3fv(objShader.loc("uNormalMat"), 1, false, normalMat3, 0)
    GLES30.glUniform1f(objShader.loc("uGloss"), gloss)
    GLES30.glUniform1f(objShader.loc("uEmissive"), emissive)
    GLES30.glUniform1f(objShader.loc("uAlpha"), alpha)
    GLES30.glUniform3f(objShader.loc("uTintColor"), tintR, tintG, tintB)
    GLES30.glUniform4f(objShader.loc("uUvRect"), uvOffX, uvOffY, uvScaleX, uvScaleY)
    GLES30.glUniform1i(objShader.loc("uIsPortrait"), if (isPortrait) 1 else 0)
    GLES30.glUniform1i(objShader.loc("uSkipDesaturate"), if (skipDesaturate) 1 else 0)
    if (texId != 0) {
      GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
      GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
      GLES30.glUniform1i(objShader.loc("uTex"), 0)
      GLES30.glUniform1i(objShader.loc("uUseTex"), 1)
    } else {
      GLES30.glUniform1i(objShader.loc("uUseTex"), 0)
    }
    mesh.draw()
  }

  private fun renderVillage() {
    for (vp in activeVillagePlacements) {
      val wy =
        when (vp.kind) {
          VillagePieceKind.STONE_ARCH_BRIDGE -> TerrainMath.WATER_LEVEL_RIVER - 0.10f
          VillagePieceKind.PAINTER_EASEL,
          VillagePieceKind.VIOLINIST,
          VillagePieceKind.VILLAGER_PAIR,
          VillagePieceKind.FLOWER_GIRL,
          VillagePieceKind.SHEPHERD,
          VillagePieceKind.CAT,
          VillagePieceKind.DOG,
          VillagePieceKind.COW,
          VillagePieceKind.CHICKEN,
          VillagePieceKind.SHEEP,
          VillagePieceKind.GOAT -> TerrainMath.effectiveGroundHeight(vp.x, vp.z) - 0.015f
          else -> TerrainMath.effectiveGroundHeight(vp.x, vp.z) - 0.12f
        }
      Matrix.setIdentityM(modelMat, 0)
      Matrix.translateM(modelMat, 0, vp.x, wy, vp.z)
      Matrix.rotateM(modelMat, 0, vp.yaw * (180f / PI.toFloat()), 0f, 1f, 0f)
      Matrix.scaleM(modelMat, 0, vp.scale, vp.scale, vp.scale)

      when (vp.kind) {
        VillagePieceKind.YELLOW_HOUSE -> drawWorldMesh(yellowHouseMesh, gloss = 0.08f)
        VillagePieceKind.PINK_HOUSE -> drawWorldMesh(pinkHouseMesh, gloss = 0.08f)
        VillagePieceKind.ST_REMY_HOUSE -> drawWorldMesh(stRemyHouseMesh, gloss = 0.08f)
        VillagePieceKind.CAFE_HOUSE -> drawWorldMesh(cafeHouseMesh, gloss = 0.08f)
        VillagePieceKind.CHURCH -> drawWorldMesh(churchMesh, gloss = 0.08f)
        VillagePieceKind.ALMOND_TREE -> drawWorldMesh(almondTreeMesh, gloss = 0.06f)
        VillagePieceKind.CAFE_TERRACE -> drawWorldMesh(cafeTerraceMesh, gloss = 0.12f)
        VillagePieceKind.STONE_WALL -> drawWorldMesh(stoneWallMesh, gloss = 0.06f)
        VillagePieceKind.HAYSTACK -> drawWorldMesh(hayMesh, gloss = 0.05f)
        VillagePieceKind.AUTUMN_TREE -> drawWorldMesh(autumnTreeMesh, gloss = 0.06f)
        VillagePieceKind.SNOW_PINE -> drawWorldMesh(snowPineMesh, gloss = 0.10f)
        VillagePieceKind.OLIVE_TREE -> drawWorldMesh(oliveTreeMesh, gloss = 0.06f)
        VillagePieceKind.STONE_ARCH_BRIDGE -> drawWorldMesh(stoneArchBridgeMesh, gloss = 0.08f)
        VillagePieceKind.STONE_TUNNEL -> drawWorldMesh(stoneTunnelMesh, gloss = 0.06f)
        VillagePieceKind.MED_HOUSE -> drawWorldMesh(medHouseMesh, gloss = 0.10f)
        VillagePieceKind.SNOW_COTTAGE -> drawWorldMesh(snowCottageMesh, gloss = 0.10f)
        VillagePieceKind.BOULEVARD_CAFE -> drawWorldMesh(boulevardCafeMesh, gloss = 0.16f)
        VillagePieceKind.LAVENDER_BARN -> drawWorldMesh(lavenderBarnMesh, gloss = 0.08f)
        VillagePieceKind.PAINTER_EASEL -> drawWorldMesh(painterEaselMesh, gloss = 0.06f)
        VillagePieceKind.VIOLINIST -> {
          Matrix.rotateM(modelMat, 0, sin(simTime * 2.6f + vp.z) * 4.5f, 0f, 0f, 1f)
          drawWorldMesh(violinistMesh, gloss = 0.06f)
        }
        VillagePieceKind.VILLAGER_PAIR -> drawWorldMesh(villagerPairMesh, gloss = 0.06f)
        VillagePieceKind.FLOWER_GIRL -> {
          Matrix.rotateM(modelMat, 0, sin(simTime * 1.8f + vp.z) * 2.5f, 0f, 0f, 1f)
          drawWorldMesh(flowerGirlMesh, gloss = 0.06f)
        }
        VillagePieceKind.SHEPHERD -> {
          Matrix.rotateM(modelMat, 0, sin(simTime * 1.3f + vp.z) * 1.8f, 0f, 0f, 1f)
          drawWorldMesh(shepherdMesh, gloss = 0.06f)
        }
        VillagePieceKind.CAT -> {
          Matrix.rotateM(modelMat, 0, sin(simTime * 2.4f + vp.z) * 3.0f, 0f, 1f, 0f)
          drawWorldMesh(catMesh, gloss = 0.08f)
        }
        VillagePieceKind.DOG -> {
          Matrix.rotateM(modelMat, 0, sin(simTime * 5.2f + vp.z) * 4.2f, 0f, 0f, 1f)
          drawWorldMesh(dogMesh, gloss = 0.08f)
        }
        VillagePieceKind.COW -> {
          Matrix.rotateM(modelMat, 0, sin(simTime * 1.1f + vp.z) * 3.5f, 1f, 0f, 0f)
          drawWorldMesh(cowMesh, gloss = 0.06f)
        }
        VillagePieceKind.CHICKEN -> {
          val peck = kotlin.math.abs(sin(simTime * 3.8f + vp.z)) * 10.0f
          Matrix.rotateM(modelMat, 0, peck, 1f, 0f, 0f)
          drawWorldMesh(chickenMesh, gloss = 0.08f)
        }
        VillagePieceKind.SHEEP -> {
          Matrix.rotateM(modelMat, 0, sin(simTime * 1.5f + vp.z) * 3.0f, 1f, 0f, 0f)
          drawWorldMesh(sheepMesh, gloss = 0.04f)
        }
        VillagePieceKind.GOAT -> {
          Matrix.rotateM(modelMat, 0, sin(simTime * 2.2f + vp.z) * 5.0f, 0f, 1f, 0f)
          drawWorldMesh(goatMesh, gloss = 0.06f)
        }
        VillagePieceKind.CYPRESS_GIANT -> {
          Matrix.rotateM(modelMat, 0, sin(simTime * 0.9f) * 3.0f, 0f, 0f, 1f)
          Matrix.rotateM(modelMat, 0, sin(simTime * 0.7f + 1f) * 1.8f, 1f, 0f, 0f)
          drawWorldMesh(giantCypressMesh, gloss = 0.05f)
        }
        VillagePieceKind.WINDMILL -> {
          drawWorldMesh(windmillTowerMesh, gloss = 0.08f)
          Matrix.translateM(modelMat, 0, 0f, 10.6f, 2.02f)
          Matrix.rotateM(modelMat, 0, simTime * 42f, 0f, 0f, 1f)
          drawWorldMesh(windmillRotorMesh, gloss = 0.08f)
        }
      }
    }
  }

  private fun renderPaintedTrain() {
    val loopZ = wrapSigned(-simTime * 8.5f - car.z, 220f)
    val tz = car.z + loopZ
    val tx = TerrainMath.roadOffsetX(tz) + 22.0f
    val ty = TerrainMath.heightAt(tx, tz) - 0.06f
    val txAhead = TerrainMath.roadOffsetX(tz - 2.0f) + 22.0f
    val tyAhead = TerrainMath.heightAt(txAhead, tz - 2.0f) - 0.06f
    val yawDeg = kotlin.math.atan2(TerrainMath.roadOffsetXDerivative(tz), 1f) * (180f / PI.toFloat())
    val pitchDeg = kotlin.math.atan2(tyAhead - ty, 2.0f) * (180f / PI.toFloat())

    Matrix.setIdentityM(modelMat, 0)
    Matrix.translateM(modelMat, 0, tx, ty, tz)
    Matrix.rotateM(modelMat, 0, yawDeg, 0f, 1f, 0f)
    Matrix.rotateM(modelMat, 0, pitchDeg, 1f, 0f, 0f)
    drawWorldMesh(paintedTrainMesh, gloss = 0.16f)

    // Billowing Van Gogh cobalt-blue steam swirls curling gracefully from the locomotive chimney
    val puffScale = 0.96f + 0.08f * sin(simTime * 3.4f)
    Matrix.scaleM(modelMat, 0, puffScale, puffScale, puffScale)
    drawWorldMesh(trainSmokeMesh, gloss = 0.04f, emissive = 0.12f)
  }

  private fun renderMissionCollectibles() {
    val ch = landscape
    val spec = mission.missionSpec
    val dc = spec.colorRgb
    val isLamps = ch.onRoadLamps && spec.kind == MissionKind.COLLECT && spec.onRoad
    val isStar = ch == VanGoghLandscape.STARRY_NIGHT
    val isHidden = spec.hidden || ch.hiddenSmallDrops

    for (i in mission.items.indices) {
      val it = mission.items[i]
      if (!isLamps && it.taken) continue

      when (spec.kind) {
        MissionKind.FRAMES -> {
          Matrix.setIdentityM(modelMat, 0)
          Matrix.translateM(modelMat, 0, it.x, it.y, it.z)
          Matrix.rotateM(modelMat, 0, it.yaw * (180f / PI.toFloat()), 0f, 1f, 0f)
          drawWorldMesh(goldenArchMesh, gloss = 0.65f, emissive = 0.42f, tintR = dc[0], tintG = dc[1], tintB = dc[2])
        }
        MissionKind.PHOTO -> {
          Matrix.setIdentityM(modelMat, 0)
          Matrix.translateM(modelMat, 0, it.x, it.y, it.z)
          Matrix.rotateM(modelMat, 0, it.yaw * (180f / PI.toFloat()), 0f, 1f, 0f)
          drawWorldMesh(photoMarkerMesh, gloss = 0.42f, emissive = 0.35f)
        }
        MissionKind.DELIVER -> {
          val bob = sin(simTime * 2.4f + i) * 0.16f
          Matrix.setIdentityM(modelMat, 0)
          Matrix.translateM(modelMat, 0, it.x, it.y + bob, it.z)
          Matrix.rotateM(modelMat, 0, simTime * 42f + i * 25f, 0f, 1f, 0f)
          drawWorldMesh(deliveryParcelMesh, gloss = 0.35f, emissive = 0.25f, tintR = dc[0], tintG = dc[1], tintB = dc[2])
        }
        MissionKind.COLLECT -> {
          if (isLamps) {
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, it.x, it.y - 3.1f, it.z)
            drawWorldMesh(lampPostMesh, gloss = 0.3f)

            val pulse = if (it.taken) 1.05f + 0.12f * sin(simTime * 6f + i) else 0.72f
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, it.x, it.y, it.z)
            Matrix.rotateM(modelMat, 0, simTime * 35f, 0f, 1f, 0f)
            Matrix.scaleM(modelMat, 0, pulse, pulse, pulse)
            if (it.taken) {
              drawWorldMesh(paintDropGemMesh, gloss = 0.4f, emissive = 1.65f, tintR = 1.0f, tintG = 0.75f, tintB = 0.25f)
            } else {
              drawWorldMesh(paintDropGemMesh, gloss = 0.3f, emissive = 0.25f, tintR = 0.30f, tintG = 0.42f, tintB = 0.85f)
            }
          } else {
            val bob = sin(simTime * 2.2f + i) * (if (isHidden) 0.08f else 0.24f)
            val sc = (if (isHidden) 0.62f else 1.05f) * (1f + 0.14f * sin(simTime * 5f + i))
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, it.x, it.y + bob, it.z)
            Matrix.rotateM(modelMat, 0, simTime * 65f + i * 30f, 0f, 1f, 0f)
            if (!isStar) Matrix.rotateM(modelMat, 0, simTime * 40f, 1f, 0f, 0f)
            Matrix.scaleM(modelMat, 0, sc, sc, sc)
            val mesh = if (isStar) starDropMesh else paintDropGemMesh
            drawWorldMesh(mesh, gloss = 0.5f, emissive = 1.25f, tintR = dc[0], tintG = dc[1], tintB = dc[2])
          }
        }
      }
    }

    // Translucent ground halo rings & vertical sky beacon pillars
    GLES30.glEnable(GLES30.GL_BLEND)
    GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
    GLES30.glDepthMask(false)
    GLES30.glDisable(GLES30.GL_CULL_FACE)

    for (i in mission.items.indices) {
      val it = mission.items[i]
      if (!isLamps && it.taken) continue
      val gy = TerrainMath.effectiveGroundHeight(it.x, it.z) + 0.08f
      val ringScale =
        when (spec.kind) {
          MissionKind.PHOTO -> 2.15f + 0.25f * sin(simTime * 3.5f + i)
          MissionKind.FRAMES -> 1.45f + 0.15f * sin(simTime * 3.0f + i)
          else -> if (isHidden) 0.85f else (1.25f + 0.22f * sin(simTime * 3.5f + i))
        }

      Matrix.setIdentityM(modelMat, 0)
      Matrix.translateM(modelMat, 0, it.x, gy, it.z)
      Matrix.scaleM(modelMat, 0, ringScale, 1f, ringScale)
      if (isLamps) {
        if (it.taken) {
          drawWorldMesh(beaconRingMesh, gloss = 0f, emissive = 1.3f, tintR = 1.0f, tintG = 0.78f, tintB = 0.26f, alpha = 0.80f)
        } else {
          drawWorldMesh(beaconRingMesh, gloss = 0f, emissive = 1.0f, tintR = 0.48f, tintG = 0.68f, tintB = 1.0f, alpha = 0.72f)
        }
      } else {
        drawWorldMesh(beaconRingMesh, gloss = 0f, emissive = 1.25f, tintR = dc[0], tintG = dc[1], tintB = dc[2], alpha = 0.85f)
        if (!isHidden && spec.kind != MissionKind.FRAMES) {
          Matrix.setIdentityM(modelMat, 0)
          Matrix.translateM(modelMat, 0, it.x, gy, it.z)
          drawWorldMesh(beaconShaftMesh, gloss = 0f, emissive = 1.35f, tintR = dc[0], tintG = dc[1], tintB = dc[2], alpha = 0.16f)
        }
      }
    }

    if (spec.kind == MissionKind.DELIVER) {
      mission.deliveryHome?.let { home ->
        val gy = TerrainMath.effectiveGroundHeight(home.x, home.z) + 0.10f
        val activeGlow = if (mission.carryingDeliverables > 0) 1.55f else 0.90f
        val homeScale = 2.4f + 0.25f * sin(simTime * 4f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, home.x, gy, home.z)
        Matrix.scaleM(modelMat, 0, homeScale, 1f, homeScale)
        drawWorldMesh(beaconRingMesh, gloss = 0f, emissive = activeGlow, tintR = 1.0f, tintG = 0.85f, tintB = 0.22f, alpha = 0.92f)
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, home.x, gy, home.z)
        drawWorldMesh(beaconShaftMesh, gloss = 0f, emissive = activeGlow, tintR = 1.0f, tintG = 0.85f, tintB = 0.22f, alpha = if (mission.carryingDeliverables > 0) 0.28f else 0.14f)
      }
    }

    // Unpainted Grayscale Sketch Zone Beacons (guide player to dismount & paint with brush)
    for (zi in mission.colorZones.indices) {
      val cz = mission.colorZones[zi]
      if (cz.restored) continue
      val gy = TerrainMath.effectiveGroundHeight(cz.x, cz.z) + 0.14f
      val ringScale = 3.2f + 0.35f * sin(simTime * 2.8f + zi)
      Matrix.setIdentityM(modelMat, 0)
      Matrix.translateM(modelMat, 0, cz.x, gy, cz.z)
      Matrix.scaleM(modelMat, 0, ringScale, 1f, ringScale)
      drawWorldMesh(beaconRingMesh, gloss = 0f, emissive = 1.1f, tintR = 0.88f, tintG = 0.90f, tintB = 0.94f, alpha = 0.85f, skipDesaturate = true)

      Matrix.setIdentityM(modelMat, 0)
      Matrix.translateM(modelMat, 0, cz.x, gy, cz.z)
      drawWorldMesh(beaconShaftMesh, gloss = 0f, emissive = 1.0f, tintR = 0.84f, tintG = 0.88f, tintB = 0.96f, alpha = 0.18f, skipDesaturate = true)
    }

    GLES30.glEnable(GLES30.GL_CULL_FACE)
    GLES30.glDepthMask(true)
    GLES30.glDisable(GLES30.GL_BLEND)
  }

  private fun renderStructures() {
    for (obs in activeObstacles) {
      if (obs.type == StructureType.CYPRESS) continue
      val isVillageSpot = activeVillagePlacements.any { it.x == obs.x && it.z == obs.z }
      if (isVillageSpot) continue

      val wy = TerrainMath.effectiveGroundHeight(obs.x, obs.z) - 0.12f
      Matrix.setIdentityM(modelMat, 0)
      Matrix.translateM(modelMat, 0, obs.x, wy, obs.z)
      Matrix.rotateM(modelMat, 0, obs.yaw * (180f / PI.toFloat()), 0f, 1f, 0f)
      Matrix.scaleM(modelMat, 0, obs.scale, obs.scale, obs.scale)

      when (obs.type) {
        StructureType.WINDMILL -> {
          drawWorldMesh(windmillTowerMesh, gloss = 0.08f)
          Matrix.translateM(modelMat, 0, 0f, 10.6f, 2.02f)
          Matrix.rotateM(modelMat, 0, simTime * 36f + obs.yaw * 40f, 0f, 0f, 1f)
          drawWorldMesh(windmillRotorMesh, gloss = 0.08f)
        }
        StructureType.COTTAGE -> drawWorldMesh(cottageMesh, gloss = 0.10f)
        StructureType.STONE_WALL -> drawWorldMesh(stoneWallMesh, gloss = 0.06f)
        StructureType.RED_BARN -> drawWorldMesh(redBarnMesh, gloss = 0.12f)
        StructureType.YELLOW_BARN -> drawWorldMesh(yellowBarnMesh, gloss = 0.12f)
        StructureType.SILOS -> drawWorldMesh(silosMesh, gloss = 0.42f)
        StructureType.HAY_BALE -> drawWorldMesh(hayMesh, gloss = 0.05f)
        StructureType.AUTUMN_TREE -> drawWorldMesh(autumnTreeMesh, gloss = 0.06f)
        StructureType.SNOW_PINE -> drawWorldMesh(snowPineMesh, gloss = 0.10f)
        StructureType.OLIVE_TREE -> drawWorldMesh(oliveTreeMesh, gloss = 0.06f)
        StructureType.STONE_ARCH_BRIDGE -> drawWorldMesh(stoneArchBridgeMesh, gloss = 0.08f)
        StructureType.STONE_TUNNEL -> drawWorldMesh(stoneTunnelMesh, gloss = 0.06f)
        StructureType.MED_HOUSE -> drawWorldMesh(medHouseMesh, gloss = 0.10f)
        StructureType.SNOW_COTTAGE -> drawWorldMesh(snowCottageMesh, gloss = 0.10f)
        StructureType.BOULEVARD_CAFE -> drawWorldMesh(boulevardCafeMesh, gloss = 0.16f)
        StructureType.LAVENDER_BARN -> drawWorldMesh(lavenderBarnMesh, gloss = 0.08f)
        StructureType.CYPRESS,
        StructureType.PERSON,
        StructureType.ANIMAL -> Unit
      }
    }
  }

  private fun bindCarShaderGlobals(atmo: SkyAtmosphereState) {
    carShader.use()
    GLES30.glUniformMatrix4fv(carShader.loc("uViewProj"), 1, false, vpMat, 0)
    GLES30.glUniform3f(carShader.loc("uCamPos"), camX, camY, camZ)
    GLES30.glUniform3f(carShader.loc("uSunDir"), sunDir[0], sunDir[1], sunDir[2])
    GLES30.glUniform3f(carShader.loc("uSunColor"), atmo.sunColor[0], atmo.sunColor[1], atmo.sunColor[2])
    GLES30.glUniform3f(carShader.loc("uFogColor"), atmo.fogColor[0], atmo.fogColor[1], atmo.fogColor[2])
    GLES30.glUniform1f(carShader.loc("uTime"), simTime)
    GLES30.glUniform1f(carShader.loc("uRain"), rainMix)
    GLES30.glUniform1f(carShader.loc("uLightLevel"), atmo.lightLevel)
    GLES30.glUniform1f(carShader.loc("uStarry"), atmo.starryAmount)
    GLES30.glUniform1f(carShader.loc("uMist"), mistMix)
    GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
    GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, skyTex)
    GLES30.glUniform1i(carShader.loc("uSkyTex"), 1)
  }

  private fun drawCarMesh(
    mesh: GlMesh,
    gloss: Float = 0.78f,
    emissive: Float = 0f,
    texId: Int = 0,
    tintR: Float = 1f,
    tintG: Float = 1f,
    tintB: Float = 1f,
    alpha: Float = 1f,
  ) {
    Matrix.invertM(normalMat4, 0, modelMat, 0)
    normalMat3[0] = normalMat4[0]
    normalMat3[1] = normalMat4[4]
    normalMat3[2] = normalMat4[8]
    normalMat3[3] = normalMat4[1]
    normalMat3[4] = normalMat4[5]
    normalMat3[5] = normalMat4[9]
    normalMat3[6] = normalMat4[2]
    normalMat3[7] = normalMat4[6]
    normalMat3[8] = normalMat4[10]

    GLES30.glUniformMatrix4fv(carShader.loc("uModel"), 1, false, modelMat, 0)
    GLES30.glUniformMatrix3fv(carShader.loc("uNormalMat"), 1, false, normalMat3, 0)
    GLES30.glUniform1f(carShader.loc("uGloss"), gloss)
    GLES30.glUniform1f(carShader.loc("uEmissive"), emissive)
    GLES30.glUniform1f(carShader.loc("uAlpha"), alpha)
    GLES30.glUniform3f(carShader.loc("uTintColor"), tintR, tintG, tintB)
    if (texId != 0) {
      GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
      GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
      GLES30.glUniform1i(carShader.loc("uTex"), 0)
      GLES30.glUniform1i(carShader.loc("uUseTex"), 1)
    } else {
      GLES30.glUniform1i(carShader.loc("uUseTex"), 0)
    }
    mesh.draw()
  }

  private val wheelWorldScratch = FloatArray(4)
  private val wheelLocalScratch = FloatArray(4)

  private fun renderCar(atmo: SkyAtmosphereState) {
    val activeSet = activeCarSet()
    val tint = carModel.colors[carColorIdx.coerceIn(0, carModel.colors.lastIndex)]
    val groundAlign = (1f - car.altitude / 3.0f).coerceIn(0f, 1f)
    val wheelSample =
      TerrainMath.sampleFourWheelGround(
        x = car.x,
        z = car.z,
        angle = car.angle,
        frontZ = activeSet.wheelBaseOffsetFront,
        rearZ = activeSet.wheelBaseOffsetRear,
        track = activeSet.wheelTrack,
      )
    val slopePitch = wheelSample.slopePitch * groundAlign
    val slopeRoll = wheelSample.slopeRoll * groundAlign
    val totalPitch = car.pitch + slopePitch
    val totalRoll = car.roll + slopeRoll
    val centerGroundY = TerrainMath.effectiveGroundHeight(car.x, car.z)
    val chassisY = wheelSample.chassisGroundY * groundAlign + centerGroundY * (1f - groundAlign) + car.altitude

    val engineVibration =
      if (car.altitude < 0.3f && kotlin.math.abs(car.speed) > 1.5f)
        sin(simTime * 22f) * 0.010f
      else 0f

    fun applyUnsprungTransform(m: FloatArray, extraY: Float = 0f) {
      Matrix.setIdentityM(m, 0)
      Matrix.translateM(m, 0, car.x, chassisY + extraY, car.z)
      Matrix.rotateM(m, 0, car.angle * (180f / PI.toFloat()), 0f, 1f, 0f)
      Matrix.rotateM(m, 0, totalPitch * (180f / PI.toFloat()), 1f, 0f, 0f)
      Matrix.rotateM(m, 0, totalRoll * (180f / PI.toFloat()), 0f, 0f, 1f)
    }

    fun applyCarBaseTransform(m: FloatArray) = applyUnsprungTransform(m, engineVibration)

    val showDriver = !isOnFoot && (inMenu || (cameraMode != CameraMode.HOOD && cameraMode != CameraMode.COCKPIT))
    if (showDriver) {
      // Painterly 3D Van Gogh driver inside the cockpit (rendered with objShader for animated GIF portrait UV)
      val bobY = sin(simTime * 4.2f) * 0.012f
      val headTurn = car.steer * 14f + sin(simTime * 1.4f) * 2.5f
      applyCarBaseTransform(modelMat)
      Matrix.translateM(modelMat, 0, activeSet.driverSeatX, activeSet.driverSeatY + bobY, activeSet.driverSeatZ)
      Matrix.rotateM(modelMat, 0, headTurn, 0f, 1f, 0f)
      drawWorldMesh(driverBodyMesh, gloss = 0.20f, skipDesaturate = true)

      if (driverAtlasTex != 0) {
        val frameIdx = ((simTime * 11f).toInt() % 16 + 16) % 16
        val col = frameIdx % 4
        val row = frameIdx / 4
        applyCarBaseTransform(modelMat)
        Matrix.translateM(modelMat, 0, activeSet.driverSeatX, activeSet.driverSeatY + bobY, activeSet.driverSeatZ)
        Matrix.rotateM(modelMat, 0, headTurn, 0f, 1f, 0f)
        drawWorldMesh(
          driverBustMesh,
          gloss = 0.08f,
          emissive = 0.20f,
          texId = driverAtlasTex,
          uvOffX = col * 0.25f,
          uvOffY = row * 0.25f,
          uvScaleX = 0.25f,
          uvScaleY = 0.25f,
          isPortrait = true,
          skipDesaturate = true,
        )
      }
    }

    // Switch to crisp realistic clearcoat / chrome / glass shader for all vehicle hardware
    bindCarShaderGlobals(atmo)

    val isCockpitView = !inMenu && !isOnFoot && cameraMode == CameraMode.COCKPIT
    if (isCockpitView) {
      // Clip-free open cockpit cowl, car-tinted hood, chrome dials & dynamically turning steering wheel
      applyCarBaseTransform(modelMat)
      Matrix.translateM(modelMat, 0, 0f, activeSet.driverSeatY + 0.02f, activeSet.driverSeatZ - 0.18f)
      drawCarMesh(cockpitHoodMesh, gloss = 0.76f, tintR = tint[0], tintG = tint[1], tintB = tint[2])

      applyCarBaseTransform(modelMat)
      Matrix.translateM(modelMat, 0, 0f, activeSet.driverSeatY + 0.02f, activeSet.driverSeatZ - 0.18f)
      drawCarMesh(cockpitDashboardMesh, gloss = 0.42f)

      applyCarBaseTransform(modelMat)
      Matrix.translateM(modelMat, 0, -0.22f, activeSet.driverSeatY - 0.04f, activeSet.driverSeatZ - 0.24f)
      Matrix.rotateM(modelMat, 0, -24f, 1f, 0f, 0f)
      Matrix.rotateM(modelMat, 0, car.steer * 210f, 0f, 0f, 1f)
      drawCarMesh(cockpitSteeringWheelMesh, gloss = 0.56f)
    } else {
      applyCarBaseTransform(modelMat)
      drawCarMesh(activeSet.paintBody, gloss = 0.78f, tintR = tint[0], tintG = tint[1], tintB = tint[2])

      applyCarBaseTransform(modelMat)
      drawCarMesh(activeSet.trimBody, gloss = 0.90f)

      activeSet.plate?.let { plate ->
        applyCarBaseTransform(modelMat)
        drawCarMesh(plate, gloss = 0.30f, texId = plateTex)
      }

      val nightOrRain = max(atmo.starryAmount, max(atmo.sunsetAmount * 0.45f, rainMix * 0.7f))
      applyCarBaseTransform(modelMat)
      drawCarMesh(
        activeSet.headlights,
        gloss = 0.86f,
        emissive = if (nightOrRain > 0.2f) 1.55f else 0.35f,
      )

      applyCarBaseTransform(modelMat)
      val brakeEmissive = if (car.isBrakingLight) 1.50f else if (nightOrRain > 0.2f) 0.58f else 0.14f
      drawCarMesh(activeSet.brakeLights, gloss = 0.68f, emissive = brakeEmissive)

      applyCarBaseTransform(modelMat)
      val reverseEmissive = if (car.speed < -0.5f || input.reverse) 1.65f else if (nightOrRain > 0.2f) 0.14f else 0.03f
      drawCarMesh(activeSet.reverseLights, gloss = 0.72f, emissive = reverseEmissive)

      val wheelOffsets =
        arrayOf(
          floatArrayOf(-activeSet.wheelTrack, activeSet.wheelY, activeSet.wheelBaseOffsetFront, 1f, wheelSample.hFL),
          floatArrayOf(activeSet.wheelTrack, activeSet.wheelY, activeSet.wheelBaseOffsetFront, 1f, wheelSample.hFR),
          floatArrayOf(-activeSet.wheelTrack, activeSet.wheelY, activeSet.wheelBaseOffsetRear, 0f, wheelSample.hRL),
          floatArrayOf(activeSet.wheelTrack, activeSet.wheelY, activeSet.wheelBaseOffsetRear, 0f, wheelSample.hRR),
        )
      val spinDeg = -car.wheelSpin * (180f / PI.toFloat())
      val steerDeg = car.steer * (180f / PI.toFloat())
      val cosTilt = (cos(totalPitch) * cos(totalRoll)).coerceAtLeast(0.65f)
      for (w in wheelOffsets) {
        applyUnsprungTransform(modelMat)
        wheelLocalScratch[0] = w[0]
        wheelLocalScratch[1] = w[1]
        wheelLocalScratch[2] = w[2]
        wheelLocalScratch[3] = 1f
        Matrix.multiplyMV(wheelWorldScratch, 0, modelMat, 0, wheelLocalScratch, 0)
        // Plant each tire flush onto its exact sampled terrain patch (8mm rubber contact compression)
        val targetWheelCenterY = w[4] + activeSet.wheelY - 0.008f
        val suspDeltaWorld = ((targetWheelCenterY - wheelWorldScratch[1]) * groundAlign).coerceIn(-0.24f, 0.28f)
        val suspLocalY = suspDeltaWorld / cosTilt
        Matrix.translateM(modelMat, 0, w[0], w[1] + suspLocalY, w[2])
        if (w[3] > 0.5f) Matrix.rotateM(modelMat, 0, steerDeg, 0f, 1f, 0f)
        Matrix.rotateM(modelMat, 0, spinDeg, 1f, 0f, 0f)
        drawCarMesh(activeSet.wheel, gloss = 0.84f)
      }

      GLES30.glEnable(GLES30.GL_BLEND)
      GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
      GLES30.glDepthMask(false)
      applyCarBaseTransform(modelMat)
      drawCarMesh(activeSet.glass, gloss = 0.98f, alpha = 0.36f)
      GLES30.glDepthMask(true)
      GLES30.glDisable(GLES30.GL_BLEND)
    }

    // Restore objShader for any subsequent world draws
    objShader.use()
  }

  private fun renderWalker() {
    if (inMenu || !isOnFoot || cameraMode == CameraMode.COCKPIT || cameraMode == CameraMode.HOOD) return
    val speedFrac = (kotlin.math.abs(walker.speed) / 7.2f).coerceIn(0f, 1f)
    val stride = sin(walker.walkPhase) * 34f * speedFrac
    val bobY = kotlin.math.abs(sin(walker.walkPhase)) * 0.055f * speedFrac + sin(simTime * 2.4f) * 0.008f
    val yawDeg = walker.angle * (180f / PI.toFloat())
    val groundY = TerrainMath.effectiveGroundHeight(walker.x, walker.z)

    val cProg =
      if (mission.cutsceneActive) (1f - (mission.cutsceneTimer / LevelMissionState.CUTSCENE_DURATION_SEC)).coerceIn(0f, 1f)
      else 0f
    // Smooth wind-up -> full forward lean & arm extension -> sweeping painterly stroke -> serene return
    val reachEnvelope =
      if (mission.cutsceneActive) {
        when {
          cProg < 0.16f -> cProg / 0.16f
          cProg < 0.84f -> 1f
          else -> ((1f - cProg) / 0.16f).coerceIn(0f, 1f)
        }
      } else {
        0f
      }
    val torsoLeanDeg = -18f * reachEnvelope
    val waistTwistDeg = sin(cProg * PI.toFloat() * 3.0f) * 14f * reachEnvelope

    fun setWalkerBase() {
      Matrix.setIdentityM(modelMat, 0)
      Matrix.translateM(modelMat, 0, walker.x, groundY, walker.z)
      Matrix.rotateM(modelMat, 0, yawDeg, 0f, 1f, 0f)
    }

    fun applyUpperBodyPivot() {
      setWalkerBase()
      Matrix.translateM(modelMat, 0, 0f, 0.88f + bobY, 0f)
      if (mission.cutsceneActive) {
        Matrix.rotateM(modelMat, 0, waistTwistDeg, 0f, 1f, 0f)
        Matrix.rotateM(modelMat, 0, torsoLeanDeg, 1f, 0f, 0f)
      } else {
        Matrix.rotateM(modelMat, 0, sin(walker.walkPhase) * 3.5f * speedFrac, 0f, 1f, 0f)
      }
      Matrix.translateM(modelMat, 0, 0f, -0.88f, 0f)
    }

    // Torso, tailored coat, lapels, cravat, sketchbook pocket & curved straw hat
    applyUpperBodyPivot()
    drawWorldMesh(walkerTorsoMesh, gloss = 0.22f, skipDesaturate = true)

    // Animated GIF portrait seamlessly inset on Van Gogh's face
    if (driverAtlasTex != 0) {
      val frameIdx = ((simTime * 11f).toInt() % 16 + 16) % 16
      val col = frameIdx % 4
      val row = frameIdx / 4
      applyUpperBodyPivot()
      Matrix.translateM(modelMat, 0, 0f, 1.59f, 0f)
      drawWorldMesh(
        driverBustMesh,
        gloss = 0.08f,
        emissive = 0.20f,
        texId = driverAtlasTex,
        uvOffX = col * 0.25f,
        uvOffY = row * 0.25f,
        uvScaleX = 0.25f,
        uvScaleY = 0.25f,
        isPortrait = true,
        skipDesaturate = true,
      )
    }

    // Left & Right Articulated Legs pivoting at hips (y = 0.88f), stepping slightly forward into the brushstroke
    setWalkerBase()
    Matrix.translateM(modelMat, 0, -0.11f, 0.88f + bobY * 0.5f, 0f)
    Matrix.rotateM(modelMat, 0, if (mission.cutsceneActive) -12f * reachEnvelope else stride, 1f, 0f, 0f)
    drawWorldMesh(walkerLegMesh, gloss = 0.20f, skipDesaturate = true)

    setWalkerBase()
    Matrix.translateM(modelMat, 0, 0.11f, 0.88f + bobY * 0.5f, 0f)
    Matrix.rotateM(modelMat, 0, if (mission.cutsceneActive) 16f * reachEnvelope else -stride, 1f, 0f, 0f)
    drawWorldMesh(walkerLegMesh, gloss = 0.20f, skipDesaturate = true)

    // Left Arm (painter's palette held out gracefully during brush stroke)
    applyUpperBodyPivot()
    Matrix.translateM(modelMat, 0, -0.25f, 1.38f, 0f)
    if (mission.cutsceneActive) {
      Matrix.rotateM(modelMat, 0, 36f * reachEnvelope, 1f, 0f, 0f)
      Matrix.rotateM(modelMat, 0, -24f * reachEnvelope, 0f, 0f, 1f)
    } else {
      Matrix.rotateM(modelMat, 0, -stride * 0.78f, 1f, 0f, 0f)
    }
    drawWorldMesh(walkerLeftArmMesh, gloss = 0.22f, skipDesaturate = true)

    // Right Arm (full shoulder extension reaching brush far outward & sweeping across the unpainted ground)
    applyUpperBodyPivot()
    Matrix.translateM(modelMat, 0, 0.25f, 1.38f, -0.06f * reachEnvelope)
    if (mission.cutsceneActive) {
      val sweepYaw = sin(cProg * PI.toFloat() * 3.5f) * 32f * reachEnvelope
      val reachPitch = (56f + cos(cProg * PI.toFloat() * 4.5f) * 12f) * reachEnvelope
      Matrix.rotateM(modelMat, 0, sweepYaw, 0f, 1f, 0f)
      Matrix.rotateM(modelMat, 0, reachPitch, 1f, 0f, 0f)
      Matrix.scaleM(modelMat, 0, 1f, 1f + 0.16f * reachEnvelope, 1f + 0.12f * reachEnvelope)
    } else {
      Matrix.rotateM(modelMat, 0, stride * 0.85f, 1f, 0f, 0f)
    }
    drawWorldMesh(walkerRightArmMesh, gloss = 0.22f, skipDesaturate = true)
  }

  private fun renderBlackCatCompanion() {
    if (!inMenu && (cameraMode == CameraMode.COCKPIT || cameraMode == CameraMode.HOOD)) return
    val activeCar = activeCarSet()
    val tailSwing = sin(catCompanion.wagPhase) * 26f
    if (!isOnFoot || inMenu) {
      // Cozy passenger seat companion beside Van Gogh when driving / showroom
      val bob = sin(simTime * 3.8f) * 0.008f
      val yawDeg = car.angle * (180f / PI.toFloat())
      val cosA = cos(car.angle)
      val sinA = sin(car.angle)
      val seatLocalX = activeCar.driverSeatX + 0.56f
      val seatLocalZ = activeCar.driverSeatZ + 0.04f
      val wx = car.x + seatLocalX * cosA + seatLocalZ * sinA
      val wz = car.z - seatLocalX * sinA + seatLocalZ * cosA
      val wy = TerrainMath.effectiveGroundHeight(car.x, car.z) + car.altitude + activeCar.driverSeatY - 0.14f + bob

      Matrix.setIdentityM(modelMat, 0)
      Matrix.translateM(modelMat, 0, wx, wy, wz)
      Matrix.rotateM(modelMat, 0, yawDeg, 0f, 1f, 0f)
      Matrix.rotateM(modelMat, 0, 12f, 1f, 0f, 0f)
      drawWorldMesh(blackCatBodyMesh, gloss = 0.52f, skipDesaturate = true)

      Matrix.setIdentityM(modelMat, 0)
      Matrix.translateM(modelMat, 0, wx, wy, wz)
      Matrix.rotateM(modelMat, 0, yawDeg, 0f, 1f, 0f)
      Matrix.translateM(modelMat, 0, 0f, 0.23f, 0.24f)
      Matrix.rotateM(modelMat, 0, tailSwing, 0f, 0f, 1f)
      drawWorldMesh(blackCatTailMesh, gloss = 0.46f, skipDesaturate = true)
    } else {
      // Trotting / sitting beside Van Gogh on foot
      val speedFrac = (catCompanion.speed / 6.0f).coerceIn(0f, 1f)
      val trotHop = kotlin.math.abs(sin(catCompanion.walkPhase)) * 0.085f * speedFrac * (1f - catCompanion.sitBlend)
      val yawDeg = catCompanion.angle * (180f / PI.toFloat())
      val sitPitch = catCompanion.sitBlend * 14f
      val wy = catCompanion.y + trotHop

      Matrix.setIdentityM(modelMat, 0)
      Matrix.translateM(modelMat, 0, catCompanion.x, wy, catCompanion.z)
      Matrix.rotateM(modelMat, 0, yawDeg, 0f, 1f, 0f)
      Matrix.rotateM(modelMat, 0, sitPitch, 1f, 0f, 0f)
      drawWorldMesh(blackCatBodyMesh, gloss = 0.52f, skipDesaturate = true)

      Matrix.setIdentityM(modelMat, 0)
      Matrix.translateM(modelMat, 0, catCompanion.x, wy, catCompanion.z)
      Matrix.rotateM(modelMat, 0, yawDeg, 0f, 1f, 0f)
      Matrix.translateM(modelMat, 0, 0f, 0.23f, 0.24f)
      Matrix.rotateM(modelMat, 0, tailSwing, 0f, 0f, 1f)
      drawWorldMesh(blackCatTailMesh, gloss = 0.46f, skipDesaturate = true)
    }
  }

  private fun wrapSigned(v: Float, period: Float): Float {
    var r = v % period
    if (r > period * 0.5f) r -= period
    if (r < -period * 0.5f) r += period
    return r
  }

  private fun wrapPositive(v: Float, period: Float): Float {
    val r = v % period
    return if (r < 0f) r + period else r
  }

  private fun absDist(dx: Float, dz: Float): Float = sqrt(dx * dx + dz * dz)

  private fun normalize3(v: FloatArray): FloatArray {
    val l = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]).coerceAtLeast(1e-5f)
    return floatArrayOf(v[0] / l, v[1] / l, v[2] / l)
  }
}
