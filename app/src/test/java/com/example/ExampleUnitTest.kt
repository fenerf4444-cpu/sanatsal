package com.example

import com.example.audio.RadioStation
import com.example.game.CarMeshBuilder
import com.example.game.CarPhysicsState
import com.example.game.DriveInput
import com.example.game.FoliageMode
import com.example.game.GearStatus
import com.example.game.MeshData
import com.example.game.SkyTransition
import com.example.game.TerrainMath
import com.example.game.VanGoghLandscape
import com.example.game.VillageBuilder
import com.example.game.VillageKey
import com.example.game.VillagePieceKind
import com.example.game.VintageCarModel
import com.example.game.WeatherAtmosphere
import com.example.game.WorldMeshes
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {

  private fun assertValidMesh(name: String, mesh: MeshData, minVerts: Int = 3) {
    assertTrue("$name vertices empty or not stride-12", mesh.vertices.isNotEmpty() && mesh.vertices.size % 12 == 0)
    assertTrue("$name indices empty or not triangles", mesh.indices.isNotEmpty() && mesh.indices.size % 3 == 0)
    val vertCount = mesh.vertices.size / 12
    assertTrue("$name vertex count ($vertCount) below $minVerts", vertCount >= minVerts)
    assertTrue("$name vertex count ($vertCount) exceeds Short max", vertCount < 65535)
    for (v in mesh.vertices) {
      assertFalse("$name contains NaN vertex float", v.isNaN())
      assertFalse("$name contains infinite vertex float", v.isInfinite())
    }
    for (idx in mesh.indices) {
      val i = idx.toInt() and 0xFFFF
      assertTrue("$name index $i out of bounds ($vertCount)", i < vertCount)
    }
  }

  @Test
  fun skyTransition_blendsFromGoldenHourToStarryNight() {
    val start = SkyTransition.computeAtmosphere(VanGoghLandscape.SUNFLOWERS, 0f)
    val sunset = SkyTransition.computeAtmosphere(VanGoghLandscape.SUNFLOWERS, 190f)
    val night = SkyTransition.computeAtmosphere(VanGoghLandscape.SUNFLOWERS, 600f)

    assertEquals(0f, start.starryAmount, 0.001f)
    assertEquals(0f, start.sunsetAmount, 0.001f)
    assertTrue("Expected golden-hour sunset glow around 190m", sunset.sunsetAmount > 0.55f)
    assertTrue("Expected lower sunset sun elevation", sunset.sunHeight < start.sunHeight)
    assertEquals(1f, night.starryAmount, 0.001f)
    assertTrue("Sunset should fade out into full Starry Night", night.sunsetAmount < 0.01f)
  }

  @Test
  fun dynamicWeatherModes_modulateAtmosphereDistinctly() {
    val sun = SkyTransition.computeAtmosphere(VanGoghLandscape.STARRY_NIGHT, 0f, WeatherAtmosphere.GOLDEN_SUNLIGHT)
    val rain = SkyTransition.computeAtmosphere(VanGoghLandscape.SUNFLOWERS, 0f, WeatherAtmosphere.STARRY_RAIN)
    val mist = SkyTransition.computeAtmosphere(VanGoghLandscape.SUNFLOWERS, 0f, WeatherAtmosphere.MISTY_FOG)

    assertTrue("Golden sunlight should brighten daylight even in starry chapter", sun.lightLevel >= 0.95f)
    assertTrue("Starry rain should bring starry night skies", rain.starryAmount >= 0.90f)
    assertTrue("Misty morning fog should raise mistAmount", mist.mistAmount >= 0.85f)
  }

  @Test
  fun sunflowers_appearOnlyInSunflowersChapterAndNotStarryNight() {
    assertEquals(FoliageMode.SUNFLOWERS, VanGoghLandscape.SUNFLOWERS.foliageMode)
    for (chapter in VanGoghLandscape.entries) {
      if (chapter != VanGoghLandscape.SUNFLOWERS) {
        assertNotEquals(
          "Chapter ${chapter.name} must use authentic foliage instead of tinted sunflowers",
          FoliageMode.SUNFLOWERS,
          chapter.foliageMode,
        )
      }
    }
    assertEquals(RadioStation.CHAPTER_THEME, RadioStation.entries.first())
  }

  @Test
  fun driverPortraitBust_facesForwardOnlyAndPhysicsSupportsReverseAndCruise() {
    val bust = CarMeshBuilder.createDriverPortraitBustMesh()
    val vertCount = bust.vertices.size / 12
    for (i in 0 until vertCount) {
      val nz = bust.vertices[i * 12 + 5]
      assertTrue("Driver portrait bust vertex $i should face forward (-Z), got nz=$nz", nz < -0.5f)
    }

    var state = CarPhysicsState()
    repeat(30) {
      state = TerrainMath.stepPhysics(state, DriveInput(reverse = true), emptyList(), 0.03f, autoTour = false)
    }
    assertTrue("Holding reverse should move car backward, speed=${state.speed}", state.speed < -1.0f)
    assertEquals(GearStatus.REVERSE, TerrainMath.computeGear(state, isPaused = false, inMenu = false))

    var cruiseState = CarPhysicsState(isCruise = true, speed = 8f)
    cruiseState = TerrainMath.stepPhysics(cruiseState, DriveInput(left = true), emptyList(), 0.03f, autoTour = false)
    assertTrue("Steering should keep cruise active", cruiseState.isCruise)
  }

  @Test
  fun allWorldAndVillageMeshes_areValidAndNonEmpty() {
    val meshes =
      mapOf(
        "sky" to WorldMeshes.createSkySphere(),
        "driverBust" to CarMeshBuilder.createDriverPortraitBustMesh(),
        "driverBody" to CarMeshBuilder.createDriverBodyMesh(),
        "wildIris" to WorldMeshes.createWildIrisClump(),
        "autumnFern" to WorldMeshes.createAutumnFernClump(),
        "winterBush" to WorldMeshes.createWinterShrubClump(),
        "peacefulBird" to WorldMeshes.createPeacefulBird(),
        "painterEasel" to VillageBuilder.createPainterAtEasel(),
        "violinist" to VillageBuilder.createViolinistFigure(),
        "villagerPair" to VillageBuilder.createVillagerPair(),
        "flowerGirl" to VillageBuilder.createFlowerGirl(),
        "shepherd" to VillageBuilder.createShepherd(),
        "cat" to VillageBuilder.createCatMesh(),
        "dog" to VillageBuilder.createDogMesh(),
        "cow" to VillageBuilder.createCowMesh(),
        "chicken" to VillageBuilder.createChickenMesh(),
        "sheep" to VillageBuilder.createSheepMesh(),
        "goat" to VillageBuilder.createGoatMesh(),
        "paintedTrain" to VillageBuilder.createPaintedTrain(),
        "trainSmoke" to VillageBuilder.createTrainSmoke(),
        "windmillTower" to WorldMeshes.createWindmillTower(),
        "windmillRotor" to WorldMeshes.createWindmillRotor(),
        "redBarn" to WorldMeshes.createBarn(isRed = true),
        "yellowBarn" to WorldMeshes.createBarn(isRed = false),
        "silos" to WorldMeshes.createTwinSilos(),
        "hay" to WorldMeshes.createHayBales(),
        "stoneWall" to WorldMeshes.createStoneWall(),
        "cottage" to WorldMeshes.createCottage(),
        "sunflower" to WorldMeshes.createSunflower(),
        "wheat" to WorldMeshes.createWheatClump(),
        "cypress" to WorldMeshes.createCypress(),
        "grass" to WorldMeshes.createGrassTuft(),
        "crow" to WorldMeshes.createCrow(),
        "petal" to WorldMeshes.createPetalQuad(),
        "cockpitDashboard" to WorldMeshes.createCockpitDashboard(),
        "yellowHouse" to VillageBuilder.createYellowHouse(),
        "pinkHouse" to VillageBuilder.createTownHouse(0.91f, 0.65f, 0.63f, litWindows = false),
        "stRemyHouse" to VillageBuilder.createTownHouse(0.48f, 0.53f, 0.66f, litWindows = true),
        "cafeHouse" to VillageBuilder.createTownHouse(0.66f, 0.58f, 0.44f, litWindows = true),
        "church" to VillageBuilder.createChurch(),
        "giantCypress" to VillageBuilder.createGiantCypress(),
        "almondTree" to VillageBuilder.createAlmondTree(),
        "cafeTerrace" to VillageBuilder.createCafeTerrace(),
        "lampPost" to VillageBuilder.createLampPost(),
        "paintDropGem" to VillageBuilder.createPaintDropGem(),
        "starDrop" to VillageBuilder.createStarDrop(),
        "beaconRing" to VillageBuilder.createBeaconRing(),
        "beaconShaft" to VillageBuilder.createBeaconShaft(),
        "autumnTree" to VillageBuilder.createAutumnTree(),
        "snowPine" to VillageBuilder.createSnowPine(),
        "oliveTree" to VillageBuilder.createOliveTree(),
        "stoneArchBridge" to VillageBuilder.createStoneArchBridge(),
        "stoneTunnel" to VillageBuilder.createStoneTunnelArch(),
        "medHouse" to VillageBuilder.createMedHouse(),
        "snowCottage" to VillageBuilder.createSnowCottage(),
        "boulevardCafe" to VillageBuilder.createBoulevardCafe(),
        "lavenderBarn" to VillageBuilder.createLavenderBarn(),
        "goldenArch" to WorldMeshes.createGoldenArchFrame(),
        "photoMarker" to WorldMeshes.createPhotoSpotMarker(),
        "deliveryParcel" to WorldMeshes.createDeliveryParcel(),
      )
    meshes.forEach { (name, mesh) -> assertValidMesh(name, mesh) }

    val peopleKinds = setOf(
      VillagePieceKind.PAINTER_EASEL,
      VillagePieceKind.VIOLINIST,
      VillagePieceKind.VILLAGER_PAIR,
      VillagePieceKind.FLOWER_GIRL,
      VillagePieceKind.SHEPHERD,
    )
    val animalKinds = setOf(
      VillagePieceKind.CAT,
      VillagePieceKind.DOG,
      VillagePieceKind.COW,
      VillagePieceKind.CHICKEN,
      VillagePieceKind.SHEEP,
      VillagePieceKind.GOAT,
    )

    for (key in VillageKey.entries) {
      val placements = VillageBuilder.buildChapterVillage(key)
      assertTrue("Village $key should contain 360-degree placements", placements.size >= 5)
      assertTrue("Village $key should contain roadside people", placements.any { it.kind in peopleKinds })
      assertTrue("Village $key should contain farm animals", placements.any { it.kind in animalKinds })
    }
  }

  @Test
  fun twelveLandscapesHaveThirtySixMissionsUniqueStoriesAndLetters() {
    val chapters = VanGoghLandscape.entries
    assertEquals(12, chapters.size)
    assertTrue(chapters.contains(VanGoghLandscape.MONTMARTRE_MILLS))
    val storyNums = chapters.map { it.storyChapter }.toSet()
    assertEquals((1..12).toSet(), storyNums)
    var totalMissions = 0
    for (chapter in chapters) {
      assertEquals("${chapter.name} must have 3 missions", 3, chapter.missions.size)
      assertEquals("${chapter.name} must have 3 letters", 3, chapter.lettersTr.size)
      assertTrue("${chapter.name} must have >= 4 palette hex colors", chapter.paletteHex.size >= 4)
      totalMissions += chapter.missions.size
    }
    assertEquals(36, totalMissions)
  }

  @Test
  fun gameProgressStoreHandlesNullContextSafely() {
    val store = com.example.game.GameProgressStore(null)
    assertEquals(0, store.totalStars())
    store.markMissionDone("sunflowers", 0, storyChapter = 1)
    assertEquals(1, store.totalStars())
    assertTrue(store.isMissionDone("sunflowers", 0))
    assertTrue("sunflowers_0" in store.getCompletedMissionDisplayIds())
    store.setCarSelection(4, 2)
    assertEquals(4, store.selectedCarIndex)
    assertEquals(2, store.selectedColorIndex)
    store.resetAllProgress()
    assertEquals(0, store.totalStars())
  }

  @Test
  fun carMeshes_haveValidBodyAndVisibleWheelGeometry() {
    assertEquals(5, VintageCarModel.entries.size)
    for (model in VintageCarModel.entries) {
      val set = CarMeshBuilder.createCarSet(model)
      assertValidMesh("${model.name}.paintBody", set.paintBody, minVerts = 50)
      assertValidMesh("${model.name}.trimBody", set.trimBody, minVerts = 20)
      assertValidMesh("${model.name}.glass", set.glass, minVerts = 8)
      assertValidMesh("${model.name}.headlights", set.headlights, minVerts = 12)
      assertValidMesh("${model.name}.brakeLights", set.brakeLights, minVerts = 12)
      assertValidMesh("${model.name}.reverseLights", set.reverseLights, minVerts = 8)
      assertValidMesh("${model.name}.wheel", set.wheel, minVerts = 24)
      set.plate?.let { assertValidMesh("${model.name}.plate", it, minVerts = 4) }
    }
  }
}
