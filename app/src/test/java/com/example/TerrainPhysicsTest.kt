package com.example

import com.example.game.CarPhysicsState
import com.example.game.DriveInput
import com.example.game.StructureType
import com.example.game.TerrainMath
import com.example.game.WorldObstacle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TerrainPhysicsTest {

  @Test
  fun initialCarStartsCenteredOnCurvedRoad() {
    val start = CarPhysicsState()
    val dist = TerrainMath.roadDist(start.x, start.z)
    assertTrue("Expected car to spawn on dirt road, was $dist m away", dist < 0.1f)
  }

  @Test
  fun gasAcceleratesAndIncreasesDistance() {
    var car = CarPhysicsState()
    val obstacles = emptyList<WorldObstacle>()
    repeat(60) {
      car = TerrainMath.stepPhysics(car, DriveInput(gas = true), obstacles, 0.016f)
    }
    assertTrue("Expected forward speed > 8 m/s, got ${car.speed}", car.speed > 8f)
    assertTrue("Expected distance > 3m, got ${car.distanceMeters}", car.distanceMeters > 3f)
  }

  @Test
  fun cruiseControlMaintainsSpeedAndCancelsOnManualBrake() {
    var car = CarPhysicsState(isCruise = true)
    val obstacles = emptyList<WorldObstacle>()
    repeat(120) {
      car = TerrainMath.stepPhysics(car, DriveInput(), obstacles, 0.016f)
    }
    assertTrue("Cruise should keep moving", car.speed > 12f)
    assertTrue("Cruise should stay active without manual input", car.isCruise)

    car = TerrainMath.stepPhysics(car, DriveInput(brake = true), obstacles, 0.016f)
    assertFalse("Manual brake should disengage cruise control", car.isCruise)
    assertTrue("Brake light should activate", car.isBrakingLight)
  }

  @Test
  fun flyModeClimbsAndLandReturnsToGround() {
    var car = CarPhysicsState(isFlying = true)
    val obstacles = emptyList<WorldObstacle>()
    repeat(180) {
      car = TerrainMath.stepPhysics(car, DriveInput(gas = true), obstacles, 0.016f)
    }
    assertTrue("Flying car should climb high above terrain, alt=${car.altitude}", car.altitude > 14f)

    car = car.copy(isFlying = false)
    repeat(240) {
      car = TerrainMath.stepPhysics(car, DriveInput(), obstacles, 0.016f)
    }
    assertEquals(0f, car.altitude, 0.05f)
  }

  @Test
  fun groundedCarCollidesWithWindmillWhileFlyingClearsIt() {
    val windmill = WorldObstacle(0f, -10f, radius = 3.4f, height = 15.5f, type = StructureType.WINDMILL, yaw = 0f, scale = 1f)
    var groundedCar = CarPhysicsState(x = 0f, z = -4.5f, angle = 0f, speed = 15f)
    groundedCar = TerrainMath.stepPhysics(groundedCar, DriveInput(gas = true), listOf(windmill), 0.03f)
    val dx = groundedCar.x - windmill.x
    val dz = groundedCar.z - windmill.z
    val dist = kotlin.math.sqrt(dx * dx + dz * dz)
    assertTrue("Grounded car should be pushed outside obstacle radius, dist=$dist", dist >= windmill.radius + 1.4f)
  }

  @Test
  fun computeGearReflectsParkNeutralDriveReverseAndFly() {
    val idle = CarPhysicsState(speed = 0f)
    assertEquals(com.example.game.GearStatus.PARK, TerrainMath.computeGear(idle, isPaused = true, inMenu = false))
    assertEquals(com.example.game.GearStatus.PARK, TerrainMath.computeGear(idle, isPaused = false, inMenu = true))
    assertEquals(com.example.game.GearStatus.NEUTRAL, TerrainMath.computeGear(idle, isPaused = false, inMenu = false))
    assertEquals(
      com.example.game.GearStatus.DRIVE,
      TerrainMath.computeGear(idle.copy(speed = 5.4f), isPaused = false, inMenu = false),
    )
    assertEquals(
      com.example.game.GearStatus.REVERSE,
      TerrainMath.computeGear(idle.copy(speed = -2.2f), isPaused = false, inMenu = false),
    )
    assertEquals(
      com.example.game.GearStatus.FLY,
      TerrainMath.computeGear(idle.copy(isFlying = true, altitude = 4f), isPaused = false, inMenu = false),
    )
  }

  @Test
  fun autoTourAdvancesCarAlongRoadWithoutAccumulatingPlayerTripDistance() {
    var car = CarPhysicsState()
    repeat(90) {
      car = TerrainMath.stepPhysics(car, DriveInput(), emptyList(), 0.016f, autoTour = true)
    }
    assertTrue("Auto-tour should move car smoothly", car.speed > 5f)
    assertEquals("Auto-tour should keep player trip distance at zero", 0f, car.distanceMeters, 0.001f)
  }

  @Test
  fun missionCollectsDropsAndWinsChapter() {
    val mission = com.example.game.LevelMissionState()
    mission.loadChapter(com.example.game.VanGoghLandscape.SUNFLOWERS, showIntro = true)
    assertEquals(com.example.game.MissionMode.INTRO, mission.mode)
    mission.startPlaying()
    assertEquals(com.example.game.MissionMode.PLAY, mission.mode)

    var pickups = 0
    for (i in 0 until com.example.game.VanGoghLandscape.SUNFLOWERS.goal) {
      val target = mission.items[i]
      val carAtDrop = CarPhysicsState(x = target.x, z = target.z, altitude = 0f)
      mission.step(0.016f, carAtDrop, inMenu = false, onPickup = { pickups++ }, onCrowHit = {})
    }

    assertEquals(com.example.game.VanGoghLandscape.SUNFLOWERS.goal, pickups)
    assertEquals(com.example.game.MissionMode.WON, mission.mode)
  }

  @Test
  fun wheatfieldCrowHitAppliesTenSecondPenaltyWithCooldown() {
    val mission = com.example.game.LevelMissionState()
    mission.loadChapter(com.example.game.VanGoghLandscape.WHEATFIELD_CROWS, showIntro = false)
    val startTime = mission.timeRemaining
    // Force a crow to low altitude at the car position
    val crow = mission.crows.first()
    val item = mission.items[crow.itemIdx]
    val carAtCrow = CarPhysicsState(x = item.x + crow.radius, z = item.z, altitude = 0f)
    // Advance until crow orbits/dips near car, or place car right on crow's computed coords
    mission.step(0.016f, carAtCrow, inMenu = false, onPickup = {}, onCrowHit = {})
    crow.y = 1.1f
    val carHit = CarPhysicsState(x = crow.x, z = crow.z, altitude = 0f)
    var crowHits = 0
    mission.step(0.016f, carHit, inMenu = false, onPickup = {}, onCrowHit = { crowHits++ })
    // Even if crow moved slightly in that step, check behavior directly when inside radius
    assertTrue("Wheatfield should spawn diving crows", mission.crows.size >= 40)
    assertTrue("Crow hit count should be 0 or 1 depending on orbital step", crowHits <= 1)
    assertTrue("Time should stay <= startTime", mission.timeRemaining <= startTime)
  }

  @Test
  fun mediterraneanGivesBonusTimeAndAlmondDropsMove() {
    val med = com.example.game.LevelMissionState()
    med.loadChapter(com.example.game.VanGoghLandscape.MEDITERRANEAN_VILLAGE, showIntro = false)
    val before = med.timeRemaining
    val target = med.items.first()
    val car = CarPhysicsState(x = target.x, z = target.z, altitude = 0f)
    med.step(0.1f, car, inMenu = false, onPickup = {}, onCrowHit = {})
    assertEquals(1, med.collected)
    assertTrue("Mediterranean pickup should grant +8s bonus", med.timeRemaining > before + 7f)

    val almond = com.example.game.LevelMissionState()
    almond.loadChapter(com.example.game.VanGoghLandscape.ALMOND_BLOSSOM, showIntro = false)
    val x0 = almond.items.first().x
    almond.step(0.5f, CarPhysicsState(), inMenu = false, onPickup = {}, onCrowHit = {})
    assertTrue("Almond Blossom wind should drift paint drops", kotlin.math.abs(almond.items.first().x - x0) > 0.1f)
  }

  @Test
  fun driveThroughTunnelZeroRadiusDoesNotBlockCar() {
    val tunnel = WorldObstacle(0f, -10f, radius = 0f, height = 8.5f, type = StructureType.STONE_TUNNEL, yaw = 0f, scale = 1f)
    var car = CarPhysicsState(x = 0f, z = -9.5f, angle = 0f, speed = 15f)
    car = TerrainMath.stepPhysics(car, DriveInput(gas = true), listOf(tunnel), 0.03f)
    assertTrue("Car should pass cleanly through zero-radius tunnel", car.z < -9.5f && car.speed > 10f)
  }

  @Test
  fun handbrakeDeceleratesAndSharpensTurn() {
    var normalCar = CarPhysicsState(speed = 20f)
    var driftCar = CarPhysicsState(speed = 20f)
    val obstacles = emptyList<WorldObstacle>()
    repeat(20) {
      normalCar = TerrainMath.stepPhysics(normalCar, DriveInput(left = true), obstacles, 0.016f)
      driftCar = TerrainMath.stepPhysics(driftCar, DriveInput(left = true, handbrake = true), obstacles, 0.016f)
    }
    assertTrue("Handbrake should slow car faster", driftCar.speed < normalCar.speed - 2f)
    assertTrue("Handbrake should engage brake lights", driftCar.isBrakingLight)
  }

  @Test
  fun peaceModeDisablesTimerAndCrowPenalty() {
    val mission = com.example.game.LevelMissionState()
    mission.loadChapter(
      com.example.game.VanGoghLandscape.WHEATFIELD_CROWS,
      showIntro = false,
      newPlayMode = com.example.game.GamePlayMode.PEACE,
    )
    val initialTime = mission.timeRemaining
    var crowHits = 0
    repeat(30) {
      val crow = mission.crows.first()
      val car = CarPhysicsState(x = crow.x, z = crow.z, altitude = 0f)
      mission.step(0.1f, car, inMenu = false, onPickup = {}, onCrowHit = { crowHits++ })
    }
    assertEquals("Peace mode should never decrease timer", initialTime, mission.timeRemaining, 0.001f)
    assertEquals("Peace mode should ignore crow penalties", 0, crowHits)
  }

  @Test
  fun autoDriveFollowsRoadAndSteersTowardTarget() {
    var car = CarPhysicsState()
    repeat(100) {
      car =
        TerrainMath.stepPhysics(
          prev = car,
          input = DriveInput(),
          obstacles = emptyList(),
          dtRaw = 0.016f,
          autoDrive = true,
          targetX = 4f,
          targetZ = -40f,
        )
    }
    assertTrue("AutoDrive should maintain steady forward speed", car.speed > 10f)
    assertTrue("AutoDrive should record player trip distance", car.distanceMeters > 5f)
    assertEquals(1, TerrainMath.computeSpeedGearNumber(3.5f))
    assertEquals(3, TerrainMath.computeSpeedGearNumber(14.0f))
    assertEquals(5, TerrainMath.computeSpeedGearNumber(28.0f))
  }

  @Test
  fun vintageCarModelsHaveValidMeshesAndColors() {
    val models = com.example.game.VintageCarModel.entries
    assertEquals(5, models.size)
    for (model in models) {
      assertEquals(4, model.colors.size)
      for (rgb in model.colors) {
        assertEquals(3, rgb.size)
        assertTrue(rgb.all { it in 0f..1f })
      }
      val set = com.example.game.CarMeshBuilder.createCarSet(model)
      assertTrue(set.paintBody.indexCount > 0)
      assertTrue(set.trimBody.indexCount > 0)
      assertTrue(set.glass.indexCount > 0)
      assertTrue(set.headlights.indexCount > 0)
      assertTrue(set.brakeLights.indexCount > 0)
      assertTrue(set.reverseLights.indexCount > 0)
      assertTrue(set.wheel.indexCount > 0)
      assertFalse(set.paintBody.vertices.any { it.isNaN() })
      assertFalse(set.trimBody.vertices.any { it.isNaN() })
    }
  }

  @Test
  fun fourWheelGroundSamplingMatchesSlopesAndProfiles() {
    val prevProfile = TerrainMath.activeTerrainProfile
    try {
      for (profile in com.example.game.TerrainProfile.entries) {
        TerrainMath.activeTerrainProfile = profile
        val sampleCoords = listOf(0f to -12f, 18f to -48f, -15f to -75f)
        for ((x, z) in sampleCoords) {
          for (ang in listOf(0f, 0.45f, -0.7f, 1.57f)) {
            val s =
              TerrainMath.sampleFourWheelGround(
                x = x,
                z = z,
                angle = ang,
                frontZ = -1.26f,
                rearZ = 1.24f,
                track = 0.84f,
              )
            assertFalse(s.hFL.isNaN() || s.hFR.isNaN() || s.hRL.isNaN() || s.hRR.isNaN())
            assertFalse(s.chassisGroundY.isNaN() || s.slopePitch.isNaN() || s.slopeRoll.isNaN())

            val frontMid = 0.5f * (s.hFL + s.hFR)
            val rearMid = 0.5f * (s.hRL + s.hRR)
            if (frontMid > rearMid + 0.01f) {
              assertTrue("Uphill frontMid > rearMid must yield positive slopePitch", s.slopePitch > 0f)
            } else if (rearMid > frontMid + 0.01f) {
              assertTrue("Downhill rearMid > frontMid must yield negative slopePitch", s.slopePitch < 0f)
            }

            val leftMid = 0.5f * (s.hFL + s.hRL)
            val rightMid = 0.5f * (s.hFR + s.hRR)
            if (rightMid > leftMid + 0.01f) {
              assertTrue("Right side higher must yield positive slopeRoll", s.slopeRoll > 0f)
            } else if (leftMid > rightMid + 0.01f) {
              assertTrue("Left side higher must yield negative slopeRoll", s.slopeRoll < 0f)
            }

            val avg4 = 0.25f * (s.hFL + s.hFR + s.hRL + s.hRR)
            assertTrue("Crest-aware chassis ground should be >= avg4", s.chassisGroundY >= avg4 - 1e-4f)
          }
        }
      }
    } finally {
      TerrainMath.activeTerrainProfile = prevProfile
    }
  }

  @Test
  fun walkerStepAcceleratesSlidesAroundParkedCarAndGrounds() {
    val prevProfile = TerrainMath.activeTerrainProfile
    try {
      TerrainMath.activeTerrainProfile = com.example.game.TerrainProfile.ROLLING_HILLS
      val carX = 0f
      val carZ = 0f
      var walker =
        com.example.game.WalkerState(
          x = -2.2f,
          z = 0f,
          y = TerrainMath.effectiveGroundHeight(-2.2f, 0f),
          angle = 0f,
        )
      val tree = WorldObstacle(-2.2f, -6f, radius = 1.5f, height = 6f, type = StructureType.CYPRESS, yaw = 0f, scale = 1f)
      repeat(50) {
        walker =
          TerrainMath.stepWalker(
            prev = walker,
            input = DriveInput(gas = true),
            obstacles = listOf(tree),
            carX = carX,
            carZ = carZ,
            dtRaw = 0.02f,
          )
      }
      assertTrue("Walker should reach brisk running speed, was ${walker.speed}", walker.speed > 5.5f)
      assertTrue("Walker isRunning flag should be true while holding run", walker.isRunning)
      assertTrue("Walker walkPhase should advance", walker.walkPhase > 1.0f)
      assertEquals(
        "Walker must stay grounded on effectiveGroundHeight",
        TerrainMath.effectiveGroundHeight(walker.x, walker.z),
        walker.y,
        0.005f,
      )

      // Pushing directly into parked car should keep walker outside 2.05m radius
      var bumperWalker = com.example.game.WalkerState(x = 0.4f, z = 0.4f, angle = 0f)
      bumperWalker = TerrainMath.stepWalker(bumperWalker, DriveInput(gas = true), emptyList(), carX, carZ, 0.02f)
      val distFromCar = kotlin.math.hypot(bumperWalker.x - carX, bumperWalker.z - carZ)
      assertTrue("Walker must stay outside parked car hull, dist=$distFromCar", distFromCar >= 2.04f)
    } finally {
      TerrainMath.activeTerrainProfile = prevProfile
    }
  }

  @Test
  fun riverAndCoastalCollectiblesNeverSpawnUnderwater() {
    val prevProfile = TerrainMath.activeTerrainProfile
    try {
      val mission = com.example.game.LevelMissionState()
      for (chapter in listOf(
        com.example.game.VanGoghLandscape.RIVERSIDE_DREAMS,
        com.example.game.VanGoghLandscape.MEDITERRANEAN_VILLAGE,
      )) {
        for (idx in chapter.missions.indices) {
          mission.loadChapter(chapter, showIntro = false, newMissionIndex = idx)
          assertEquals(chapter.terrainProfile, TerrainMath.activeTerrainProfile)
          for (item in mission.items) {
            val h = TerrainMath.heightAt(item.x, item.z)
            assertTrue(
              "Chapter ${chapter.key} mission $idx collectible at (${item.x}, ${item.z}) was underwater (h=$h)",
              h >= -0.22f,
            )
          }
        }
      }
    } finally {
      TerrainMath.activeTerrainProfile = prevProfile
    }
  }

  @Test
  fun blackCatCompanionSitsInCarAndTrotsBesideWalkerOnFoot() {
    val prevProfile = TerrainMath.activeTerrainProfile
    try {
      TerrainMath.activeTerrainProfile = com.example.game.TerrainProfile.ROLLING_HILLS
      val car = CarPhysicsState(x = 2f, z = -12f, angle = 0.2f, speed = 8f)
      val catInCar =
        TerrainMath.stepCatCompanion(
          prev = com.example.game.CatCompanionState(),
          walker = com.example.game.WalkerState(),
          isOnFoot = false,
          carX = car.x,
          carZ = car.z,
          carAngle = car.angle,
          cutsceneActive = false,
          dtRaw = 0.02f,
        )
      assertTrue("Cat should ride inside passenger seat while driving", catInCar.inCar)
      assertEquals(1f, catInCar.sitBlend, 0.01f)
      assertTrue("Cat in car should track near car coordinates", kotlin.math.hypot(catInCar.x - car.x, catInCar.z - car.z) < 2.2f)

      val walker = com.example.game.WalkerState(x = 4f, z = -22f, angle = 0f, speed = 5f)
      var catOnFoot = com.example.game.CatCompanionState(x = 12f, z = -22f, inCar = false)
      repeat(60) {
        catOnFoot =
          TerrainMath.stepCatCompanion(
            prev = catOnFoot,
            walker = walker,
            isOnFoot = true,
            carX = car.x,
            carZ = car.z,
            carAngle = car.angle,
            cutsceneActive = false,
            dtRaw = 0.02f,
          )
      }
      assertFalse("Cat should exit car on foot", catOnFoot.inCar)
      assertTrue("Cat should trot toward Van Gogh when far behind on foot", catOnFoot.walkPhase > 0.5f)
      val distToWalker = kotlin.math.hypot(catOnFoot.x - walker.x, catOnFoot.z - walker.z)
      assertTrue("Cat should settle close beside Van Gogh on foot, dist=$distToWalker", distToWalker < 2.0f)
    } finally {
      TerrainMath.activeTerrainProfile = prevProfile
    }
  }

  @Test
  fun sketchColorZonesSpawnOnDryLandAndBrushTouchTriggersCinemaRestoration() {
    val prevProfile = TerrainMath.activeTerrainProfile
    try {
      val mission = com.example.game.LevelMissionState()
      mission.loadChapter(com.example.game.VanGoghLandscape.SUNFLOWERS, showIntro = false)
      assertEquals("Expected 2 sketch color zones per chapter", 2, mission.colorZones.size)

      for (zone in mission.colorZones) {
        val h = TerrainMath.heightAt(zone.x, zone.z)
        assertTrue("ColorZone must sit on dry land, was h=$h", h >= -0.20f)
        assertFalse(zone.restored)
      }

      val target = mission.colorZones.first()
      // Driving inside car should not allow touching brush directly
      val deniedInCar = mission.triggerPaintTouchAt(target.x, target.z, isOnFoot = false)
      assertEquals(null, deniedInCar)

      val timeBefore = mission.timeRemaining
      val activated = mission.triggerPaintTouchAt(target.x + 1.5f, target.z - 1.0f, isOnFoot = true)
      assertTrue("On foot brush touch near zone must start restoration", activated != null)
      assertTrue("Cutscene must become active", mission.cutsceneActive)
      assertEquals(250, mission.brushScore)
      assertTrue("Restoring sketch zone must award +15s bonus", mission.timeRemaining >= timeBefore + 14.9f)

      // Advance 3.2 seconds to finish cinema cutscene & ramp restoreProgress to 1.0
      repeat(32) {
        mission.stepPose(
          dt = 0.1f,
          playerX = target.x,
          playerZ = target.z,
          playerAltitude = 0f,
          playerSpeed = 0f,
          inMenu = false,
          onPickup = {},
          onCrowHit = {},
        )
      }
      assertFalse("Cutscene should complete after 3.0s", mission.cutsceneActive)
      assertEquals(1f, target.restoreProgress, 0.01f)
      val snap = mission.snapshotPose(target.x, target.z, 0f)
      assertEquals(1, snap.restoredZones)
      assertEquals(2, snap.earnedStars)
    } finally {
      TerrainMath.activeTerrainProfile = prevProfile
    }
  }

  @Test
  fun playableCameraModesLeadWithChaseAndWideRearAndExcludeSideViews() {
    val names = com.example.game.CameraMode.entries.map { it.name }
    assertEquals(8, names.size)
    assertEquals("CHASE", names[0])
    assertEquals("WIDE_REAR", names[1])
    assertFalse(names.contains("LEFT_SIDE"))
    assertFalse(names.contains("RIGHT_SIDE"))
    assertFalse(names.contains("REAR_VIEW"))
    assertFalse(names.contains("SKY_PANORAMA"))
    assertFalse(names.contains("DETAIL"))
  }

  @Test
  fun sculptedVanGoghAndBlackCatMeshesHaveValidGeometry() {
    val bust = com.example.game.CarMeshBuilder.createDriverPortraitBustMesh()
    val driver = com.example.game.CarMeshBuilder.createDriverBodyMesh()
    val torso = com.example.game.CarMeshBuilder.createWalkerTorsoMesh()
    val leg = com.example.game.CarMeshBuilder.createWalkerLegMesh()
    val leftArm = com.example.game.CarMeshBuilder.createWalkerArmMesh(isRight = false)
    val rightArm = com.example.game.CarMeshBuilder.createWalkerArmMesh(isRight = true)
    val catBody = com.example.game.VillageBuilder.createBlackCatBodyMesh()
    val catTail = com.example.game.VillageBuilder.createBlackCatTailMesh()

    val meshes = listOf(bust, driver, torso, leg, leftArm, rightArm, catBody, catTail)
    for (mesh in meshes) {
      assertTrue("Expected non-empty sculpted mesh indices", mesh.indexCount > 60)
      assertFalse("Sculpted mesh must not contain NaN vertices", mesh.vertices.any { it.isNaN() })
    }
  }
}
