package com.example.game

import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.min

data class MiniMapLandmark(
  val dx: Float,
  val dz: Float,
  val type: StructureType,
)

data class MiniMapDrop(
  val dx: Float,
  val dz: Float,
  val taken: Boolean,
)

data class TelemetrySnapshot(
  val speedKmh: Int,
  val distanceKm: Float,
  val isFlying: Boolean,
  val isCruise: Boolean,
  val isOnFoot: Boolean = false,
  val parkedCarX: Float = 0f,
  val parkedCarZ: Float = 0f,
  val autoDrive: Boolean = false,
  val speedGearNumber: Int = 1,
  val cameraMode: CameraMode,
  val playMode: GamePlayMode,
  val gear: GearStatus,
  val carX: Float,
  val carZ: Float,
  val carAngle: Float,
  val nearbyLandmarks: List<MiniMapLandmark>,
  val nearbyDrops: List<MiniMapDrop>,
  val mission: MissionSnapshot,
  val blackCatDx: Float = 0f,
  val blackCatDz: Float = 0f,
  val showBlackCat: Boolean = false,
)

internal class PrebuiltMeshes(
  val sky: MeshData,
  val cars: Map<VintageCarModel, CarMeshSet>,
  val windmillTower: MeshData,
  val windmillRotor: MeshData,
  val redBarn: MeshData,
  val yellowBarn: MeshData,
  val silos: MeshData,
  val hay: MeshData,
  val stoneWall: MeshData,
  val cottage: MeshData,
  val sunflower: MeshData,
  val wheat: MeshData,
  val cypress: MeshData,
  val grass: MeshData,
  val crow: MeshData,
  val petal: MeshData,
  val yellowHouse: MeshData,
  val pinkHouse: MeshData,
  val stRemyHouse: MeshData,
  val cafeHouse: MeshData,
  val church: MeshData,
  val giantCypress: MeshData,
  val almondTree: MeshData,
  val cafeTerrace: MeshData,
  val lampPost: MeshData,
  val paintDropGem: MeshData,
  val starDrop: MeshData,
  val beaconRing: MeshData,
  val beaconShaft: MeshData,
  val driverBust: MeshData,
  val driverBody: MeshData,
  val walkerTorso: MeshData,
  val walkerLeg: MeshData,
  val walkerLeftArm: MeshData,
  val walkerRightArm: MeshData,
  val wildIris: MeshData,
  val autumnFern: MeshData,
  val winterBush: MeshData,
  val peacefulBird: MeshData,
  val painterEasel: MeshData,
  val violinist: MeshData,
  val villagerPair: MeshData,
  val paintedTrain: MeshData,
  val trainSmoke: MeshData,
  val autumnTree: MeshData,
  val snowPine: MeshData,
  val oliveTree: MeshData,
  val stoneArchBridge: MeshData,
  val stoneTunnel: MeshData,
  val medHouse: MeshData,
  val snowCottage: MeshData,
  val boulevardCafe: MeshData,
  val lavenderBarn: MeshData,
  val cockpitDashboard: MeshData,
  val cockpitHood: MeshData,
  val cockpitSteeringWheel: MeshData,
  val flowerGirl: MeshData,
  val shepherd: MeshData,
  val cat: MeshData,
  val dog: MeshData,
  val cow: MeshData,
  val chicken: MeshData,
  val sheep: MeshData,
  val goat: MeshData,
  val goldenArch: MeshData,
  val photoMarker: MeshData,
  val deliveryParcel: MeshData,
  val blackCatBody: MeshData,
  val blackCatTail: MeshData,
)

internal class CarGlSet(set: CarMeshSet) {
  val paintBody = GlMesh(set.paintBody)
  val trimBody = GlMesh(set.trimBody)
  val glass = GlMesh(set.glass)
  val headlights = GlMesh(set.headlights)
  val brakeLights = GlMesh(set.brakeLights)
  val reverseLights = GlMesh(set.reverseLights)
  val wheel = GlMesh(set.wheel)
  val plate = set.plate?.let { GlMesh(it) }
  val hoodEyeZ = set.hoodEyeZ
  val hoodEyeY = set.hoodEyeY
  val headlightZ = set.headlightZ
  val headlightY = set.headlightY
  val wheelBaseOffsetFront = set.wheelBaseOffsetFront
  val wheelBaseOffsetRear = set.wheelBaseOffsetRear
  val wheelTrack = set.wheelTrack
  val wheelY = set.wheelY
  val driverSeatX = set.driverSeatX
  val driverSeatY = set.driverSeatY
  val driverSeatZ = set.driverSeatZ
}

internal class GlMesh(mesh: MeshData) {
  val vao: Int
  private val vbo: Int
  private val ebo: Int
  val indexCount: Int = mesh.indexCount

  init {
    val bufs = IntArray(2)
    val vaos = IntArray(1)
    GLES30.glGenVertexArrays(1, vaos, 0)
    GLES30.glGenBuffers(2, bufs, 0)
    vao = vaos[0]
    vbo = bufs[0]
    ebo = bufs[1]

    GLES30.glBindVertexArray(vao)
    GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
    val vb = mesh.toFloatBuffer()
    GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, vb.capacity() * 4, vb, GLES30.GL_STATIC_DRAW)

    GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, ebo)
    val ib = mesh.toShortBuffer()
    GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, ib.capacity() * 2, ib, GLES30.GL_STATIC_DRAW)

    val stride = 12 * 4
    GLES30.glEnableVertexAttribArray(0)
    GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
    GLES30.glEnableVertexAttribArray(1)
    GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 3 * 4)
    GLES30.glEnableVertexAttribArray(2)
    GLES30.glVertexAttribPointer(2, 3, GLES30.GL_FLOAT, false, stride, 6 * 4)
    GLES30.glEnableVertexAttribArray(3)
    GLES30.glVertexAttribPointer(3, 2, GLES30.GL_FLOAT, false, stride, 9 * 4)
    GLES30.glEnableVertexAttribArray(4)
    GLES30.glVertexAttribPointer(4, 1, GLES30.GL_FLOAT, false, stride, 11 * 4)
    GLES30.glBindVertexArray(0)
  }

  fun draw() {
    GLES30.glBindVertexArray(vao)
    GLES30.glDrawElements(GLES30.GL_TRIANGLES, indexCount, GLES30.GL_UNSIGNED_SHORT, 0)
    GLES30.glBindVertexArray(0)
  }
}

internal class InstancedGlMesh(mesh: MeshData, maxInstances: Int) {
  private val vao: Int
  private val vbo: Int
  private val ebo: Int
  private val instVbo: Int
  private val indexCount: Int = mesh.indexCount
  private var instanceCount: Int = 0
  private val maxInst = maxInstances

  init {
    val bufs = IntArray(3)
    val vaos = IntArray(1)
    GLES30.glGenVertexArrays(1, vaos, 0)
    GLES30.glGenBuffers(3, bufs, 0)
    vao = vaos[0]
    vbo = bufs[0]
    ebo = bufs[1]
    instVbo = bufs[2]

    GLES30.glBindVertexArray(vao)
    GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo)
    val vb = mesh.toFloatBuffer()
    GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, vb.capacity() * 4, vb, GLES30.GL_STATIC_DRAW)

    GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, ebo)
    val ib = mesh.toShortBuffer()
    GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, ib.capacity() * 2, ib, GLES30.GL_STATIC_DRAW)

    val stride = 12 * 4
    GLES30.glEnableVertexAttribArray(0)
    GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
    GLES30.glEnableVertexAttribArray(1)
    GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 3 * 4)
    GLES30.glEnableVertexAttribArray(2)
    GLES30.glVertexAttribPointer(2, 3, GLES30.GL_FLOAT, false, stride, 6 * 4)
    GLES30.glEnableVertexAttribArray(3)
    GLES30.glVertexAttribPointer(3, 2, GLES30.GL_FLOAT, false, stride, 9 * 4)
    GLES30.glEnableVertexAttribArray(4)
    GLES30.glVertexAttribPointer(4, 1, GLES30.GL_FLOAT, false, stride, 11 * 4)

    GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, instVbo)
    GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, maxInst * 8 * 4, null, GLES30.GL_DYNAMIC_DRAW)
    val instStride = 8 * 4
    GLES30.glEnableVertexAttribArray(5)
    GLES30.glVertexAttribPointer(5, 4, GLES30.GL_FLOAT, false, instStride, 0)
    GLES30.glVertexAttribDivisor(5, 1)
    GLES30.glEnableVertexAttribArray(6)
    GLES30.glVertexAttribPointer(6, 4, GLES30.GL_FLOAT, false, instStride, 4 * 4)
    GLES30.glVertexAttribDivisor(6, 1)

    GLES30.glBindVertexArray(0)
  }

  private val instFloatBuf =
    ByteBuffer.allocateDirect(maxInst * 8 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()

  fun updateInstances(data: FloatArray, count: Int) {
    instanceCount = min(count, maxInst)
    if (instanceCount <= 0) return
    instFloatBuf.clear()
    instFloatBuf.put(data, 0, instanceCount * 8)
    instFloatBuf.flip()
    GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, instVbo)
    GLES30.glBufferSubData(GLES30.GL_ARRAY_BUFFER, 0, instanceCount * 8 * 4, instFloatBuf)
  }

  fun draw() {
    if (instanceCount <= 0) return
    GLES30.glBindVertexArray(vao)
    GLES30.glDrawElementsInstanced(
      GLES30.GL_TRIANGLES,
      indexCount,
      GLES30.GL_UNSIGNED_SHORT,
      0,
      instanceCount,
    )
    GLES30.glBindVertexArray(0)
  }
}
