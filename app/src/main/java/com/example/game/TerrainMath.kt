package com.example.game

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

enum class StructureType {
  WINDMILL,
  RED_BARN,
  YELLOW_BARN,
  SILOS,
  HAY_BALE,
  CYPRESS,
  STONE_WALL,
  COTTAGE,
  AUTUMN_TREE,
  SNOW_PINE,
  OLIVE_TREE,
  STONE_ARCH_BRIDGE,
  STONE_TUNNEL,
  MED_HOUSE,
  SNOW_COTTAGE,
  BOULEVARD_CAFE,
  LAVENDER_BARN,
  PERSON,
  ANIMAL,
}

data class WorldObstacle(
  val x: Float,
  val z: Float,
  val radius: Float,
  val height: Float,
  val type: StructureType,
  val yaw: Float,
  val scale: Float,
)

data class DriveInput(
  val gas: Boolean = false,
  val brake: Boolean = false,
  val reverse: Boolean = false,
  val left: Boolean = false,
  val right: Boolean = false,
  val handbrake: Boolean = false,
)

data class CarPhysicsState(
  val x: Float = TerrainMath.roadOffsetX(0f),
  val z: Float = 0f,
  val y: Float = TerrainMath.heightAt(TerrainMath.roadOffsetX(0f), 0f),
  val altitude: Float = 0f,
  val altVelocity: Float = 0f,
  val speed: Float = 0f,
  val angle: Float = TerrainMath.initialRoadAngle(),
  val steer: Float = 0f,
  val pitch: Float = 0f,
  val roll: Float = 0f,
  val wheelSpin: Float = 0f,
  val distanceMeters: Float = 0f,
  val isFlying: Boolean = false,
  val isCruise: Boolean = false,
  val isBrakingLight: Boolean = false,
)

data class FourWheelGroundSample(
  val hFL: Float,
  val hFR: Float,
  val hRL: Float,
  val hRR: Float,
  val chassisGroundY: Float,
  val slopePitch: Float,
  val slopeRoll: Float,
)

data class WalkerState(
  val x: Float = 0f,
  val z: Float = 0f,
  val y: Float = 0f,
  val angle: Float = 0f,
  val speed: Float = 0f,
  val walkPhase: Float = 0f,
  val isRunning: Boolean = false,
)

data class CatCompanionState(
  val x: Float = 0.55f,
  val z: Float = 0f,
  val y: Float = 0f,
  val angle: Float = 0f,
  val speed: Float = 0f,
  val walkPhase: Float = 0f,
  val sitBlend: Float = 1f,
  val wagPhase: Float = 0f,
  val inCar: Boolean = true,
)

object TerrainMath {
  const val GRID_X = 192f
  const val GRID_Z = 160f
  const val CHUNK_SIZE = 32f
  const val ROAD_HALF_WIDTH = 3.7f
  const val MAX_FLIGHT_ALTITUDE = 21.0f
  const val WATER_LEVEL_RIVER = -0.78f
  const val WATER_LEVEL_SEA = -0.82f

  @Volatile var activeTerrainProfile: TerrainProfile = TerrainProfile.ROLLING_HILLS

  fun roadOffsetX(z: Float): Float = 14f * sin(z * 0.021f) + 6f * cos(z * 0.047f)

  fun roadOffsetXDerivative(z: Float): Float =
    14f * 0.021f * cos(z * 0.021f) - 6f * 0.047f * sin(z * 0.047f)

  fun roadOffsetZ(x: Float): Float = 12f * sin(x * 0.025f) + 5f * cos(x * 0.053f)

  fun roadOffsetZDerivative(x: Float): Float =
    12f * 0.025f * cos(x * 0.025f) - 5f * 0.053f * sin(x * 0.053f)

  // Diagonal third leading-line branch (inspired by Wheatfield with Crows 3-way dirt fork)
  fun roadBranchOffset(x: Float, z: Float): Float {
    val diag = (x - roadOffsetX(z)) * 0.72f + (z - roadOffsetZ(x)) * 0.69f
    return abs(wrapMod(diag, 224f))
  }

  fun initialRoadAngle(): Float {
    val dOff = roadOffsetXDerivative(0f)
    return atan2(dOff, 1f)
  }

  private fun wrapMod(v: Float, period: Float): Float {
    var r = v % period
    if (r > period * 0.5f) r -= period
    if (r < -period * 0.5f) r += period
    return r
  }

  fun roadSignedOffsetX(x: Float, z: Float): Float {
    val dOffX = roadOffsetXDerivative(z)
    val raw = wrapMod(x - roadOffsetX(z), GRID_X)
    return raw / sqrt(1f + dOffX * dOffX)
  }

  fun roadSignedOffsetZ(x: Float, z: Float): Float {
    val dOffZ = roadOffsetZDerivative(x)
    val raw = wrapMod(z - roadOffsetZ(x), GRID_Z)
    return raw / sqrt(1f + dOffZ * dOffZ)
  }

  fun roadDist(x: Float, z: Float): Float {
    val dx = abs(roadSignedOffsetX(x, z))
    val dz = abs(roadSignedOffsetZ(x, z))
    val dBranch = roadBranchOffset(x, z)
    return min(min(dx, dz), dBranch)
  }

  fun heightAt(x: Float, z: Float): Float {
    // Rolling Van Gogh hills for elevated-horizon composition
    val base =
      5.2f * sin(x / 42f) * sin(z / 49f) +
        2.8f * (1f - cos(x / 27f)) +
        2.1f * (1f - cos(z / 43f)) +
        0.7f * sin(z / 17f)
    val rd = roadDist(x, z)
    val roadMask = smoothstep(5.4f, 2.2f, rd)
    val rut = -0.03f * exp(-((rd - 1.05f) * (rd - 1.05f)) / 0.34f)

    return when (activeTerrainProfile) {
      TerrainProfile.ROLLING_HILLS -> base + roadMask * rut
      TerrainProfile.RIVER_VALLEY -> {
        val sx = roadSignedOffsetX(x, z)
        val sz = abs(roadSignedOffsetZ(x, z))
        val crossMask = smoothstep(5.5f, 10.8f, sz)
        // Gently elevated left bank + winding riverbed channel on the right side (+X), rising back to far hills
        val valleyBase = base * 0.38f + 2.35f + roadMask * rut
        val leftHill = smoothstep(-8f, -34f, sx) * 3.8f
        val farRightBank = smoothstep(42f, 66f, sx) * 5.2f
        val riverChannel = smoothstep(9.5f, 17.5f, sx) * smoothstep(52f, 38f, sx) * crossMask
        val h = valleyBase + leftHill + farRightBank
        h * (1f - riverChannel) + (-1.62f) * riverChannel
      }
      TerrainProfile.COASTAL_CLIFF -> {
        val sx = roadSignedOffsetX(x, z)
        val sz = abs(roadSignedOffsetZ(x, z))
        val crossMask = smoothstep(5.8f, 11.2f, sz)
        val roadBench = base * 0.34f + 3.10f + roadMask * rut
        val inlandRise = smoothstep(-6f, -30f, sx) * 5.5f
        val seaDrop = smoothstep(10.0f, 20.5f, sx) * crossMask
        val h = roadBench + inlandRise
        h * (1f - seaDrop) + (-1.78f) * seaDrop
      }
      TerrainProfile.ALPINE_PASS -> {
        val passBase = base * 0.65f + roadMask * rut
        val wallLeftRight = smoothstep(8.2f, 32.0f, rd) * 16.5f
        val ridges = smoothstep(15.0f, 48.0f, rd) * 12.0f * (0.62f + 0.38f * sin(x * 0.07f + z * 0.06f))
        passBase + wallLeftRight + ridges
      }
    }
  }

  fun normalAt(x: Float, z: Float, eps: Float = 0.65f): FloatArray {
    if (activeTerrainProfile == TerrainProfile.ROLLING_HILLS) {
      val dhdx =
        (5.2f / 42f) * cos(x / 42f) * sin(z / 49f) +
          (2.8f / 27f) * sin(x / 27f)
      val dhdz =
        (5.2f / 49f) * sin(x / 42f) * cos(z / 49f) +
          (2.1f / 43f) * sin(z / 43f) +
          (0.7f / 17f) * cos(z / 17f)
      val nx = -dhdx
      val ny = 1f
      val nz = -dhdz
      val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
      return floatArrayOf(nx / len, ny / len, nz / len)
    }
    val hL = heightAt(x - eps, z)
    val hR = heightAt(x + eps, z)
    val hD = heightAt(x, z - eps)
    val hU = heightAt(x, z + eps)
    val nx = (hL - hR) / (2f * eps)
    val ny = 1f
    val nz = (hD - hU) / (2f * eps)
    val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
    return floatArrayOf(nx / len, ny / len, nz / len)
  }

  fun effectiveGroundHeight(x: Float, z: Float): Float {
    val h = heightAt(x, z)
    return if (
      (activeTerrainProfile == TerrainProfile.RIVER_VALLEY || activeTerrainProfile == TerrainProfile.COASTAL_CLIFF) &&
        h < -0.45f
    ) {
      -0.45f
    } else {
      h
    }
  }

  fun sampleFourWheelGround(
    x: Float,
    z: Float,
    angle: Float,
    frontZ: Float,
    rearZ: Float,
    track: Float,
  ): FourWheelGroundSample {
    val ca = cos(angle)
    val sa = sin(angle)
    fun wheelH(lx: Float, lz: Float): Float {
      val wx = x + lx * ca + lz * sa
      val wz = z - lx * sa + lz * ca
      return effectiveGroundHeight(wx, wz)
    }
    val hFL = wheelH(-track, frontZ)
    val hFR = wheelH(track, frontZ)
    val hRL = wheelH(-track, rearZ)
    val hRR = wheelH(track, rearZ)

    val frontMidY = 0.5f * (hFL + hFR)
    val rearMidY = 0.5f * (hRL + hRR)
    val leftMidY = 0.5f * (hFL + hRL)
    val rightMidY = 0.5f * (hFR + hRR)
    val wheelBase = (rearZ - frontZ).coerceAtLeast(0.4f)
    val trackSpan = (2f * track).coerceAtLeast(0.4f)

    // Positive Rx lifts -Z (front nose) up; positive Rz lifts +X (right side) up
    val slopePitch = atan2(frontMidY - rearMidY, wheelBase)
    val slopeRoll = atan2(rightMidY - leftMidY, trackSpan)

    val avg4 = 0.25f * (hFL + hFR + hRL + hRR)
    val centerH = effectiveGroundHeight(x, z)
    val max4 = maxOf(hFL, hFR, hRL, hRR)
    val crestBump = (centerH - avg4).coerceAtLeast(0f) * 0.65f + (max4 - avg4).coerceAtLeast(0f) * 0.12f
    return FourWheelGroundSample(
      hFL = hFL,
      hFR = hFR,
      hRL = hRL,
      hRR = hRR,
      chassisGroundY = avg4 + crestBump,
      slopePitch = slopePitch,
      slopeRoll = slopeRoll,
    )
  }

  fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
  }

  fun hash(ix: Int, iz: Int, salt: Int = 0): Float {
    var n = ix * 374761393 + iz * 668265263 + salt * 1442695041
    n = (n xor (n ushr 13)) * 1274126177
    n = n xor (n ushr 16)
    return ((n and 0x7fffffff).toFloat()) / 2147483647f
  }

  fun wrapAngle(a: Float): Float {
    var r = a % (2f * Math.PI.toFloat())
    if (r > Math.PI.toFloat()) r -= 2f * Math.PI.toFloat()
    if (r < -Math.PI.toFloat()) r += 2f * Math.PI.toFloat()
    return r
  }

  fun computeGear(car: CarPhysicsState, isPaused: Boolean, inMenu: Boolean): GearStatus =
    when {
      isPaused || inMenu -> GearStatus.PARK
      car.isFlying || car.altitude > 0.7f -> GearStatus.FLY
      car.speed < -0.6f -> GearStatus.REVERSE
      abs(car.speed) < 0.6f -> GearStatus.NEUTRAL
      else -> GearStatus.DRIVE
    }

  fun structuresInChunk(cx: Int, cz: Int): List<WorldObstacle> {
    val list = ArrayList<WorldObstacle>(6)
    val baseX = cx * CHUNK_SIZE
    val baseZ = cz * CHUNK_SIZE

    // Foreground-framing tall cypress trees along roadsides and hills
    val cypressCount = if (hash(cx, cz, 11) > 0.28f) 2 else 1
    for (i in 0 until cypressCount) {
      val tx = baseX + (0.12f + 0.76f * hash(cx, cz, 100 + i * 7)) * CHUNK_SIZE
      val tz = baseZ + (0.12f + 0.76f * hash(cx, cz, 200 + i * 7)) * CHUNK_SIZE
      val rd = roadDist(tx, tz)
      val ty = heightAt(tx, tz)
      if (rd > 5.4f && ty > -0.35f) {
        val scale = 0.85f + 0.60f * hash(cx, cz, 300 + i * 7)
        list.add(
          WorldObstacle(
            x = tx,
            z = tz,
            radius = 0.85f * scale,
            height = 10.5f * scale,
            type = StructureType.CYPRESS,
            yaw = hash(cx, cz, 400 + i * 7) * 6.283f,
            scale = scale,
          )
        )
      }
    }

    // Low rustic stone walls framing the dirt road edges
    if (hash(cx, cz, 711) > 0.45f) {
      val wx = baseX + (0.20f + 0.60f * hash(cx, cz, 712)) * CHUNK_SIZE
      val wz = baseZ + (0.20f + 0.60f * hash(cx, cz, 713)) * CHUNK_SIZE
      val rd = roadDist(wx, wz)
      val wy = heightAt(wx, wz)
      if (rd in 4.7f..7.2f && wy > -0.30f) {
        val dOffX = roadOffsetXDerivative(wz)
        val wallYaw = atan2(dOffX, 1f)
        list.add(
          WorldObstacle(
            x = wx,
            z = wz,
            radius = 1.15f,
            height = 1.25f,
            type = StructureType.STONE_WALL,
            yaw = wallYaw,
            scale = 1.0f,
          )
        )
      }
    }

    // Midground landmarks (windmill, barns, glowing cottages, twin silos, hay bales)
    val roll = hash(cx, cz, 991)
    if (roll > 0.80f) {
      val lx = baseX + (0.25f + 0.5f * hash(cx, cz, 501)) * CHUNK_SIZE
      val lz = baseZ + (0.25f + 0.5f * hash(cx, cz, 502)) * CHUNK_SIZE
      val rd = roadDist(lx, lz)
      val ly = heightAt(lx, lz)
      if (rd in 9.5f..36f && ly > -0.25f) {
        val kindRoll = hash(cx, cz, 503)
        val type =
          when {
            kindRoll < 0.22f -> StructureType.WINDMILL
            kindRoll < 0.39f -> StructureType.COTTAGE
            kindRoll < 0.56f -> StructureType.RED_BARN
            kindRoll < 0.70f -> StructureType.YELLOW_BARN
            kindRoll < 0.84f -> StructureType.SILOS
            else -> StructureType.HAY_BALE
          }
        val (radius, height, scale) =
          when (type) {
            StructureType.WINDMILL -> Triple(3.4f, 15.5f, 1.0f)
            StructureType.COTTAGE -> Triple(3.6f, 6.2f, 1.0f)
            StructureType.RED_BARN -> Triple(4.8f, 7.6f, 1.0f)
            StructureType.YELLOW_BARN -> Triple(4.2f, 6.8f, 1.0f)
            StructureType.SILOS -> Triple(3.2f, 11.2f, 1.0f)
            StructureType.HAY_BALE -> Triple(1.5f, 1.9f, 1.0f)
            else -> Triple(1.1f, 3.0f, 1.0f)
          }
        val yaw = hash(cx, cz, 504) * 6.28318f
        list.add(WorldObstacle(lx, lz, radius, height, type, yaw, scale))
      }
    }
    return list
  }

  fun computeSpeedGearNumber(speed: Float): Int {
    val absS = abs(speed)
    return when {
      absS < 7.0f -> 1
      absS < 12.5f -> 2
      absS < 18.5f -> 3
      absS < 25.0f -> 4
      else -> 5
    }
  }

  private fun computeRoadFollowSteer(x: Float, z: Float, angle: Float): Pair<Float, Float> {
    val dxRoad = abs(roadSignedOffsetX(x, z))
    val dzRoad = abs(roadSignedOffsetZ(x, z))
    return if (dxRoad <= dzRoad) {
      val dOff = roadOffsetXDerivative(z)
      val signDir = if (cos(angle) >= 0f) 1f else -1f
      val lookZ = z - 8f * signDir
      val targetX = roadOffsetX(lookZ)
      val k = floor((x - roadOffsetX(z)) / GRID_X + 0.5f)
      val laneX = targetX + k * GRID_X
      val targetAngle =
        if (signDir > 0f) atan2(x - laneX + dOff * 8f, 8f)
        else atan2(x - laneX - dOff * 8f, -8f)
      val diff = wrapAngle(targetAngle - angle)
      Pair((diff * 1.8f).coerceIn(-0.85f, 0.85f), diff)
    } else {
      val dOff = roadOffsetZDerivative(x)
      val signDir = if (sin(angle) >= 0f) 1f else -1f
      val k = floor((z - roadOffsetZ(x)) / GRID_Z + 0.5f)
      val lookX = x - 8f * signDir
      val laneZ = roadOffsetZ(lookX) + k * GRID_Z
      val targetAngle =
        if (signDir > 0f) atan2(8f, z - laneZ + dOff * 8f)
        else atan2(-8f, z - laneZ - dOff * 8f)
      val diff = wrapAngle(targetAngle - angle)
      Pair((diff * 1.8f).coerceIn(-0.85f, 0.85f), diff)
    }
  }

  fun stepPhysics(
    prev: CarPhysicsState,
    input: DriveInput,
    obstacles: List<WorldObstacle>,
    dtRaw: Float,
    autoTour: Boolean = false,
    autoDrive: Boolean = false,
    targetX: Float? = null,
    targetZ: Float? = null,
  ): CarPhysicsState {
    val dt = dtRaw.coerceIn(0.001f, 0.05f)
    val longitudinalManual = input.gas || input.brake || input.reverse || input.handbrake
    val steeringManual = input.left || input.right
    // Manual steering nudges gently turn without cancelling automatic cruise; pedals cancel cruise
    var isCruise = if (autoTour) true else (prev.isCruise && !longitudinalManual)
    val selfDriving = autoTour || autoDrive || isCruise

    var speed = prev.speed
    var angle = prev.angle
    var steer = prev.steer
    var x = prev.x
    var z = prev.z
    var alt = prev.altitude
    var altVel = prev.altVelocity
    val isFlying = prev.isFlying

    val rd = roadDist(x, z)
    val grounded = alt < 0.75f
    val onRoad = rd < ROAD_HALF_WIDTH

    var steerInput = (if (input.left) 1f else 0f) - (if (input.right) 1f else 0f)
    if (selfDriving) {
      if (autoDrive && (input.brake || input.reverse || input.handbrake)) {
        if (input.handbrake) {
          speed -= sign(speed) * min(abs(speed), 26f * dt)
        } else {
          speed -= (if (speed > 0.2f) 24f else 9.6f) * dt
        }
      } else {
        val cruiseTarget =
          when {
            autoTour -> 11.5f
            autoDrive && input.gas -> if (isFlying) 30f else 23.5f
            autoDrive -> if (isFlying) 18.5f else 14.2f
            isFlying -> 21.0f
            else -> 15.8f
          }
        speed += (cruiseTarget - speed) * (1f - exp(-2.8f * dt))
      }

      if (!steeringManual || autoTour) {
        val nearTargetDist =
          if (autoDrive && targetX != null && targetZ != null) {
            sqrt((targetX - x) * (targetX - x) + (targetZ - z) * (targetZ - z))
          } else {
            Float.MAX_VALUE
          }
        if (autoDrive && targetX != null && targetZ != null && nearTargetDist in 4.0f..55.0f) {
          val targetAngle = atan2(-(targetX - x), -(targetZ - z))
          val diff = wrapAngle(targetAngle - angle)
          steerInput = (diff * 1.45f).coerceIn(-0.82f, 0.82f)
        } else {
          steerInput = computeRoadFollowSteer(x, z, angle).first
        }
      }
    } else {
      val maxForward = if (isFlying) 34.0f else if (onRoad) 24.5f else 18.5f
      if (input.handbrake) {
        speed -= sign(speed) * min(abs(speed), 28f * dt)
      } else if (input.reverse) {
        speed -= (if (speed > 0.2f) 32f else 11.4f) * dt
      } else if (input.gas) {
        val torque = if (speed < 0f) 28f else 14.8f * (1f - max(0f, speed) / (maxForward * 1.12f))
        speed += torque * dt
      } else if (input.brake) {
        speed -= (if (speed > 0.2f) 26f else 8.0f) * dt
      }
      speed -= speed * abs(speed) * 0.0036f * dt
      if (!input.gas && !input.brake && !input.reverse && !input.handbrake) {
        val decel = if (isFlying) 1.1f else 2.2f
        speed -= sign(speed) * min(abs(speed), decel * dt)
      }

      // Gentle auto-centering steering assist along curved roads so kids glide comfortably
      if (!steeringManual && abs(speed) > 1.2f && rd < ROAD_HALF_WIDTH * 1.55f) {
        val (_, diff) = computeRoadFollowSteer(x, z, angle)
        if (abs(diff) < 0.72f) {
          steerInput = (diff * 0.42f).coerceIn(-0.30f, 0.30f)
        }
      }
    }

    if (grounded && !onRoad && !selfDriving) {
      val grassFactor = ((rd - ROAD_HALF_WIDTH) / 4f).coerceIn(0f, 1f)
      speed -= speed * grassFactor * 0.36f * dt
    }

    if (grounded) {
      val hAhead = heightAt(x - sin(angle) * 0.8f, z - cos(angle) * 0.8f)
      val hBehind = heightAt(x + sin(angle) * 0.8f, z + cos(angle) * 0.8f)
      val slope = (hAhead - hBehind) / 1.6f
      speed -= slope * 4.8f * dt
    }

    val maxSpeed = if (isFlying) 34.0f else 24.5f
    speed = speed.coerceIn(-7.5f, maxSpeed)

    val driftTurnBoost = if (input.handbrake && abs(speed) > 3f) 1.48f else 1.0f
    val maxSteer = if (isFlying) 0.58f else (0.58f * driftTurnBoost) / (1f + abs(speed) * 0.038f)
    steer += (steerInput * maxSteer - steer) * (1f - exp(-11.5f * dt))
    val turnSpeed = if (isFlying && abs(speed) < 6f) sign(if (speed >= 0f) 1f else -1f) * 6f else speed
    angle = wrapAngle(angle + turnSpeed * tan(steer) / 2.52f * dt)

    val prevX = x
    val prevZ = z
    x -= sin(angle) * speed * dt
    z -= cos(angle) * speed * dt

    val targetAlt = if (isFlying) MAX_FLIGHT_ALTITUDE else 0f
    val springK = if (isFlying) 4.4f else 7.8f
    val damp = if (isFlying) 3.6f else 4.8f
    altVel += ((targetAlt - alt) * springK - altVel * damp) * dt
    alt = max(0f, alt + altVel * dt)
    if (alt == 0f && altVel < 0f) altVel = 0f

    var groundY = heightAt(x, z)
    if ((activeTerrainProfile == TerrainProfile.RIVER_VALLEY || activeTerrainProfile == TerrainProfile.COASTAL_CLIFF) && groundY < -0.45f) {
      groundY = -0.45f
      if (!isFlying && alt < 0.1f) {
        speed *= (1f - 1.2f * dt)
      }
    }
    var y = groundY + alt

    for (obs in obstacles) {
      if (obs.radius <= 0.05f) continue
      val dx = x - obs.x
      val dz = z - obs.z
      val minDist = obs.radius + 1.45f
      val distSq = dx * dx + dz * dz
      if (distSq < minDist * minDist && alt < obs.height + 0.4f) {
        val dist = sqrt(distSq).coerceAtLeast(0.001f)
        val nx = dx / dist
        val nz = dz / dist
        x = obs.x + nx * minDist
        z = obs.z + nz * minDist
        // Project velocity tangentially along obstacle surface for gentle slide-off without getting stuck
        val vx = -sin(angle) * speed
        val vz = -cos(angle) * speed
        val vn = vx * nx + vz * nz
        if (vn < 0f) {
          val tx = -nz
          val tz = nx
          val vt = vx * tx + vz * tz
          val slideSign = if (vt >= 0f) 1f else -1f
          val slideAngle = atan2(-(tx * slideSign), -(tz * slideSign))
          val delta = wrapAngle(slideAngle - angle)
          angle = wrapAngle(angle + delta * 0.22f)
          speed *= 0.90f
        }
        if (abs(speed) > 2f && !autoTour) isCruise = false
        y = max(heightAt(x, z), -0.45f) + alt
      }
    }

    val dxStep = x - prevX
    val dzStep = z - prevZ
    val stepDist = sqrt(dxStep * dxStep + dzStep * dzStep)
    val wheelSpin = prev.wheelSpin + (speed * dt) / 0.34f

    val targetPitch =
      if (isFlying) {
        (altVel * 0.032f - (if (input.gas) 0.035f else 0f)).coerceIn(-0.24f, 0.28f)
      } else {
        val acc = (speed - prev.speed) / dt
        // Positive pitch lifts the front nose slightly under acceleration, dips slightly under braking
        (acc * 0.0042f).coerceIn(-0.068f, 0.068f)
      }
    val targetRoll =
      if (isFlying) {
        (steer * 0.72f * (0.4f + 0.6f * (abs(speed) / 25f).coerceIn(0f, 1f))).coerceIn(-0.42f, 0.42f)
      } else {
        (steer * speed * (if (input.handbrake) 0.014f else 0.0095f)).coerceIn(-0.16f, 0.16f)
      }

    val pitch = prev.pitch + (targetPitch - prev.pitch) * (1f - exp(-8f * dt))
    val roll = prev.roll + (targetRoll - prev.roll) * (1f - exp(-8f * dt))

    return CarPhysicsState(
      x = x,
      z = z,
      y = y,
      altitude = alt,
      altVelocity = altVel,
      speed = speed,
      angle = angle,
      steer = steer,
      pitch = pitch,
      roll = roll,
      wheelSpin = wheelSpin,
      distanceMeters = if (autoTour) prev.distanceMeters else prev.distanceMeters + stepDist,
      isFlying = isFlying,
      isCruise = if (autoTour) prev.isCruise else isCruise,
      isBrakingLight = (input.brake || input.handbrake) && !isCruise && !autoTour,
    )
  }

  fun stepWalker(
    prev: WalkerState,
    input: DriveInput,
    obstacles: List<WorldObstacle>,
    carX: Float,
    carZ: Float,
    dtRaw: Float,
  ): WalkerState {
    val dt = dtRaw.coerceIn(0.001f, 0.05f)
    val turnInput = (if (input.left) 1f else 0f) - (if (input.right) 1f else 0f)
    val angle = wrapAngle(prev.angle + turnInput * 2.55f * dt)

    val targetSpeed =
      when {
        input.gas -> 7.2f
        input.reverse -> -2.4f
        else -> 0f
      }
    val accelRate = if (input.gas || input.reverse) 10.5f else 14.0f
    var speed = prev.speed + (targetSpeed - prev.speed) * (1f - exp(-accelRate * dt))
    if (!input.gas && !input.reverse && abs(speed) < 0.08f) {
      speed = 0f
    }

    var x = prev.x - sin(angle) * speed * dt
    var z = prev.z - cos(angle) * speed * dt

    val rawH = heightAt(x, z)
    if (
      (activeTerrainProfile == TerrainProfile.RIVER_VALLEY || activeTerrainProfile == TerrainProfile.COASTAL_CLIFF) &&
        rawH < -0.45f
    ) {
      speed *= (1f - 1.8f * dt)
    }

    // Keep Van Gogh outside solid parked-car hull
    val cdx = x - carX
    val cdz = z - carZ
    val minCarDist = 2.05f
    val cDistSq = cdx * cdx + cdz * cdz
    if (cDistSq < minCarDist * minCarDist) {
      val cDist = sqrt(cDistSq).coerceAtLeast(0.001f)
      x = carX + (cdx / cDist) * minCarDist
      z = carZ + (cdz / cDist) * minCarDist
    }

    // Smoothly slide around world obstacles (trees, buildings, people, animals; skip pass-throughs)
    for (obs in obstacles) {
      if (obs.radius <= 0.05f) continue
      val dx = x - obs.x
      val dz = z - obs.z
      val minDist = obs.radius + 0.55f
      val distSq = dx * dx + dz * dz
      if (distSq < minDist * minDist) {
        val dist = sqrt(distSq).coerceAtLeast(0.001f)
        x = obs.x + (dx / dist) * minDist
        z = obs.z + (dz / dist) * minDist
      }
    }

    val y = effectiveGroundHeight(x, z)
    val moving = abs(speed) > 0.35f
    val walkPhase = if (moving) prev.walkPhase + abs(speed) * dt * 2.15f else 0f

    return WalkerState(
      x = x,
      z = z,
      y = y,
      angle = angle,
      speed = speed,
      walkPhase = walkPhase,
      isRunning = input.gas && abs(speed) > 0.8f,
    )
  }

  fun stepCatCompanion(
    prev: CatCompanionState,
    walker: WalkerState,
    isOnFoot: Boolean,
    carX: Float,
    carZ: Float,
    carAngle: Float,
    cutsceneActive: Boolean,
    dtRaw: Float,
  ): CatCompanionState {
    val dt = dtRaw.coerceIn(0.001f, 0.05f)
    val wagPhase = prev.wagPhase + dt * (if (cutsceneActive) 6.2f else 3.4f)
    if (!isOnFoot) {
      // Perched alertly beside Van Gogh on the passenger seat when driving
      val px = carX + cos(carAngle) * 0.44f + sin(carAngle) * 0.05f
      val pz = carZ - sin(carAngle) * 0.44f + cos(carAngle) * 0.05f
      return prev.copy(
        x = px,
        z = pz,
        y = effectiveGroundHeight(px, pz),
        angle = carAngle,
        speed = 0f,
        walkPhase = 0f,
        sitBlend = 1f,
        wagPhase = wagPhase,
        inCar = true,
      )
    }

    // On foot: companion trots right alongside Van Gogh's left/front flank so it's always warmly framed
    val fwdX = -sin(walker.angle)
    val fwdZ = -cos(walker.angle)
    val rightX = cos(walker.angle)
    val rightZ = -sin(walker.angle)
    val sideOffset = if (cutsceneActive) -0.92f else -0.88f
    val fwdOffset = if (cutsceneActive) 0.55f else 0.38f
    val targetX = walker.x + rightX * sideOffset + fwdX * fwdOffset
    val targetZ = walker.z + rightZ * sideOffset + fwdZ * fwdOffset

    val startX = if (prev.inCar) walker.x + rightX * -1.05f else prev.x
    val startZ = if (prev.inCar) walker.z + rightZ * -1.05f else prev.z

    val dx = targetX - startX
    val dz = targetZ - startZ
    val dist = sqrt(dx * dx + dz * dz)

    val desiredSpeed =
      if (cutsceneActive) {
        if (dist > 0.30f) min(5.5f, dist * 4.5f) else 0f
      } else {
        when {
          dist > 8.0f -> 11.5f
          dist > 0.42f -> (dist * 4.4f).coerceIn(1.6f, 8.8f)
          else -> 0f
        }
      }

    val moveStep = min(dist, desiredSpeed * dt)
    val nx = if (dist > 0.001f) startX + (dx / dist) * moveStep else startX
    val nz = if (dist > 0.001f) startZ + (dz / dist) * moveStep else startZ

    val targetAngle =
      if (dist > 0.45f) {
        atan2(-dx, -dz)
      } else {
        walker.angle
      }
    val dAng = wrapAngle(targetAngle - prev.angle)
    val angle = wrapAngle(prev.angle + dAng * (1f - exp(-9.5f * dt)))

    val isMoving = desiredSpeed > 0.45f && dist > 0.30f
    val walkPhase = if (isMoving) prev.walkPhase + desiredSpeed * dt * 3.1f else prev.walkPhase
    val targetSit = if (isMoving) 0f else 1f
    val sitBlend = prev.sitBlend + (targetSit - prev.sitBlend) * (1f - exp(-7.5f * dt))

    return CatCompanionState(
      x = nx,
      z = nz,
      y = effectiveGroundHeight(nx, nz),
      angle = angle,
      speed = desiredSpeed,
      walkPhase = walkPhase,
      sitBlend = sitBlend,
      wagPhase = wagPhase,
      inCar = false,
    )
  }
}
