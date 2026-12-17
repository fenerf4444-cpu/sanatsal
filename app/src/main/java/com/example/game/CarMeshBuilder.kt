package com.example.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

data class CarMeshSet(
  val paintBody: MeshData,
  val trimBody: MeshData,
  val glass: MeshData,
  val headlights: MeshData,
  val brakeLights: MeshData,
  val reverseLights: MeshData,
  val wheel: MeshData,
  val plate: MeshData?,
  val hoodEyeZ: Float,
  val hoodEyeY: Float,
  val headlightZ: Float,
  val headlightY: Float,
  val wheelBaseOffsetFront: Float,
  val wheelBaseOffsetRear: Float,
  val wheelTrack: Float,
  val wheelY: Float,
  val driverSeatX: Float,
  val driverSeatY: Float,
  val driverSeatZ: Float,
)

object CarMeshBuilder {

  private data class LoftStation(
    val z: Float,
    val halfW: Float,
    val yBot: Float,
    val yTop: Float,
    val roundness: Float,
    val r: Float,
    val g: Float,
    val b: Float,
    val crownLift: Float = 0.0f,
    val shoulderPinch: Float = 0.0f,
  )

  private fun addLoftedBody(
    mb: MeshBuilder,
    stations: List<LoftStation>,
    ringSegs: Int = 32,
  ) {
    val ringVerts = Array(stations.size) { IntArray(ringSegs + 1) }
    val coords = Array(stations.size) { Array(ringSegs + 1) { FloatArray(3) } }

    for (sIdx in stations.indices) {
      val st = stations[sIdx]
      val cy = (st.yBot + st.yTop) * 0.5f
      val hy = (st.yTop - st.yBot) * 0.5f
      for (i in 0..ringSegs) {
        val theta = (i.toFloat() / ringSegs) * (2f * PI.toFloat())
        val ct = cos(theta)
        val stSin = sin(theta)
        val p = st.roundness
        var x = sign(ct) * abs(ct).pow(p) * st.halfW
        var y = cy + sign(stSin) * abs(stSin).pow(p) * hy
        if (stSin > 0f) {
          y += st.crownLift * stSin * stSin
          x *= 1f - st.shoulderPinch * stSin
        }
        coords[sIdx][i] = floatArrayOf(x, y, st.z)
      }
    }

    for (sIdx in stations.indices) {
      val st = stations[sIdx]
      val prevS = maxOf(0, sIdx - 1)
      val nextS = minOf(stations.lastIndex, sIdx + 1)
      for (i in 0..ringSegs) {
        val p = coords[sIdx][i]
        val prevI = if (i == 0) ringSegs - 1 else i - 1
        val nextI = if (i == ringSegs) 1 else i + 1
        val tx = coords[sIdx][nextI][0] - coords[sIdx][prevI][0]
        val ty = coords[sIdx][nextI][1] - coords[sIdx][prevI][1]
        val tz = 0f

        val zx = coords[nextS][i][0] - coords[prevS][i][0]
        val zy = coords[nextS][i][1] - coords[prevS][i][1]
        val zz = coords[nextS][i][2] - coords[prevS][i][2]

        var nx = ty * zz - tz * zy
        var ny = tz * zx - tx * zz
        var nz = tx * zy - ty * zx
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
        nx /= len
        ny /= len
        nz /= len

        ringVerts[sIdx][i] = mb.addVertex(p[0], p[1], p[2], nx, ny, nz, st.r, st.g, st.b)
      }
    }

    for (sIdx in 0 until stations.lastIndex) {
      for (i in 0 until ringSegs) {
        mb.addQuad(
          ringVerts[sIdx][i],
          ringVerts[sIdx][i + 1],
          ringVerts[sIdx + 1][i + 1],
          ringVerts[sIdx + 1][i],
        )
      }
    }

    val fSt = stations.first()
    val fCenter = mb.addVertex(0f, (fSt.yBot + fSt.yTop) * 0.5f, fSt.z, 0f, 0f, -1f, fSt.r, fSt.g, fSt.b)
    for (i in 0 until ringSegs) {
      val p0 = coords[0][i]
      val p1 = coords[0][i + 1]
      val v0 = mb.addVertex(p0[0], p0[1], p0[2], 0f, 0f, -1f, fSt.r, fSt.g, fSt.b)
      val v1 = mb.addVertex(p1[0], p1[1], p1[2], 0f, 0f, -1f, fSt.r, fSt.g, fSt.b)
      mb.addTriangle(fCenter, v1, v0)
    }

    val bSt = stations.last()
    val bCenter = mb.addVertex(0f, (bSt.yBot + bSt.yTop) * 0.5f, bSt.z, 0f, 0f, 1f, bSt.r, bSt.g, bSt.b)
    for (i in 0 until ringSegs) {
      val p0 = coords.last()[i]
      val p1 = coords.last()[i + 1]
      val v0 = mb.addVertex(p0[0], p0[1], p0[2], 0f, 0f, 1f, bSt.r, bSt.g, bSt.b)
      val v1 = mb.addVertex(p1[0], p1[1], p1[2], 0f, 0f, 1f, bSt.r, bSt.g, bSt.b)
      mb.addTriangle(bCenter, v0, v1)
    }
  }

  private fun addEllipsoid(
    mb: MeshBuilder,
    cx: Float,
    cy: Float,
    cz: Float,
    rx: Float,
    ry: Float,
    rz: Float,
    segsU: Int,
    segsV: Int,
    r: Float,
    g: Float,
    b: Float,
    minVFrac: Float = 0f,
    maxVFrac: Float = 1f,
  ) {
    val grid = Array(segsV + 1) { IntArray(segsU + 1) }
    for (iv in 0..segsV) {
      val vf = minVFrac + (maxVFrac - minVFrac) * (iv.toFloat() / segsV)
      val phi = vf * PI.toFloat()
      val sp = sin(phi)
      val cp = cos(phi)
      for (iu in 0..segsU) {
        val theta = (iu.toFloat() / segsU) * (2f * PI.toFloat())
        val ct = cos(theta)
        val st = sin(theta)
        val x = cx + sp * ct * rx
        val y = cy + cp * ry
        val z = cz + sp * st * rz
        var nx = (sp * ct) / rx.coerceAtLeast(0.01f)
        var ny = cp / ry.coerceAtLeast(0.01f)
        var nz = (sp * st) / rz.coerceAtLeast(0.01f)
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
        nx /= len; ny /= len; nz /= len
        grid[iv][iu] = mb.addVertex(x, y, z, nx, ny, nz, r, g, b)
      }
    }
    for (iv in 0 until segsV) {
      for (iu in 0 until segsU) {
        mb.addQuad(grid[iv][iu], grid[iv][iu + 1], grid[iv + 1][iu + 1], grid[iv + 1][iu])
      }
    }
  }

  /** Smooth torus bezel ring facing Z axis (for chrome headlight bezels & steering wheels) */
  private fun addTorusZ(
    mb: MeshBuilder,
    cx: Float,
    cy: Float,
    cz: Float,
    majorR: Float,
    minorR: Float,
    majorSegs: Int,
    minorSegs: Int,
    r: Float,
    g: Float,
    b: Float,
    tiltXRad: Float = 0f,
  ) {
    val ctTilt = cos(tiltXRad)
    val stTilt = sin(tiltXRad)
    val grid = Array(majorSegs + 1) { IntArray(minorSegs + 1) }
    for (i in 0..majorSegs) {
      val u = (i.toFloat() / majorSegs) * (2f * PI.toFloat())
      val cu = cos(u)
      val su = sin(u)
      for (j in 0..minorSegs) {
        val v = (j.toFloat() / minorSegs) * (2f * PI.toFloat())
        val cv = cos(v)
        val sv = sin(v)
        val lx = (majorR + minorR * cv) * cu
        val ly0 = (majorR + minorR * cv) * su
        val lz0 = minorR * sv
        val ly = ly0 * ctTilt - lz0 * stTilt
        val lz = ly0 * stTilt + lz0 * ctTilt
        val nx = cv * cu
        val ny0 = cv * su
        val nz0 = sv
        val ny = ny0 * ctTilt - nz0 * stTilt
        val nz = ny0 * stTilt + nz0 * ctTilt
        grid[i][j] = mb.addVertex(cx + lx, cy + ly, cz + lz, nx, ny, nz, r, g, b)
      }
    }
    for (i in 0 until majorSegs) {
      for (j in 0 until minorSegs) {
        mb.addQuad(grid[i][j], grid[i + 1][j], grid[i + 1][j + 1], grid[i][j + 1])
      }
    }
  }

  /** Sculpted flared fender eyebrow + dark recessed wheel-well arch pocket */
  private fun addFenderArch(
    paint: MeshBuilder,
    trim: MeshBuilder,
    sideSign: Float,
    xCenter: Float,
    yCenter: Float,
    zCenter: Float,
    archRadius: Float,
    flareWidth: Float,
    segs: Int = 14,
  ) {
    val rIn = archRadius
    val rOut = archRadius + 0.14f
    val xIn = xCenter - sideSign * flareWidth * 0.45f
    val xOut = xCenter + sideSign * flareWidth * 0.55f

    val lipIn = IntArray(segs + 1)
    val lipOut = IntArray(segs + 1)
    val topOut = IntArray(segs + 1)
    val linerIn = IntArray(segs + 1)
    val linerOut = IntArray(segs + 1)

    for (i in 0..segs) {
      val a = -0.15f + (i.toFloat() / segs) * (PI.toFloat() + 0.30f)
      val ca = cos(a)
      val sa = sin(a)
      val yIn = yCenter + sa * rIn
      val zIn = zCenter + ca * rIn
      val yOut = yCenter + sa * rOut
      val zOut = zCenter + ca * rOut

      lipIn[i] = paint.addVertex(xIn, yIn, zIn, sideSign * 0.3f, sa * 0.8f, ca * 0.8f, 0.98f, 0.98f, 0.98f)
      lipOut[i] = paint.addVertex(xOut, yIn, zIn, sideSign * 0.9f, sa * 0.35f, ca * 0.35f, 1.0f, 1.0f, 1.0f)
      topOut[i] = paint.addVertex(xIn + sideSign * flareWidth * 0.25f, yOut, zOut, sideSign * 0.4f, sa * 0.85f, ca * 0.85f, 0.98f, 0.98f, 0.98f)

      // Dark wheel well pocket behind wheel
      linerIn[i] = trim.addVertex(xIn - sideSign * 0.18f, yIn * 0.98f, zIn * 0.98f + zCenter * 0.02f, 0f, -sa, -ca, 0.08f, 0.08f, 0.10f)
      linerOut[i] = trim.addVertex(xOut - sideSign * 0.04f, yIn, zIn, sideSign * 0.2f, -sa, -ca, 0.09f, 0.09f, 0.11f)
    }

    for (i in 0 until segs) {
      if (sideSign > 0f) {
        paint.addQuad(lipOut[i], lipOut[i + 1], topOut[i + 1], topOut[i])
        paint.addQuad(lipIn[i], lipIn[i + 1], lipOut[i + 1], lipOut[i])
        trim.addQuad(linerIn[i], linerIn[i + 1], linerOut[i + 1], linerOut[i])
      } else {
        paint.addQuad(lipOut[i], topOut[i], topOut[i + 1], lipOut[i + 1])
        paint.addQuad(lipIn[i], lipOut[i], lipOut[i + 1], lipIn[i + 1])
        trim.addQuad(linerIn[i], linerOut[i], linerOut[i + 1], linerIn[i + 1])
      }
    }
  }

  private fun addHeadlightAssembly(
    trim: MeshBuilder,
    hl: MeshBuilder,
    cx: Float,
    cy: Float,
    cz: Float,
    radius: Float,
  ) {
    // Chrome bezel ring + bright recessed bulb dome
    addTorusZ(trim, cx, cy, cz + 0.02f, radius * 1.05f, radius * 0.22f, 18, 8, 0.92f, 0.93f, 0.95f)
    addEllipsoid(hl, cx, cy, cz - 0.01f, radius * 0.88f, radius * 0.88f, radius * 0.48f, 14, 10, 1.0f, 0.96f, 0.84f)
  }

  private fun addSideMirror(
    trim: MeshBuilder,
    sideSign: Float,
    x: Float,
    y: Float,
    z: Float,
  ) {
    trim.addCylinder(x - sideSign * 0.055f, y - 0.03f, z, 0.016f, 0.018f, 0.06f, 8, 0.86f, 0.88f, 0.90f, topSkewX = sideSign * 0.045f)
    addEllipsoid(trim, x, y, z + 0.01f, 0.088f, 0.058f, 0.062f, 12, 8, 0.91f, 0.92f, 0.94f)
  }

  /** Smooth curved chrome blade bumper sweeping gracefully around front/rear corners */
  private fun addCurvedBumper(
    trim: MeshBuilder,
    cy: Float,
    cz: Float,
    halfSpanX: Float,
    curveDirZ: Float, // +1 curves back into body on rear, -1 curves back on front (+Z for front corners, -Z for rear corners)
    height: Float = 0.09f,
    depth: Float = 0.085f,
    overriderX: Float = 0.38f,
  ) {
    val segs = 12
    val ringSegs = 8
    val grid = Array(segs + 1) { IntArray(ringSegs + 1) }
    val hy = height * 0.5f
    val hz = depth * 0.5f
    for (s in 0..segs) {
      val t = (s.toFloat() / segs) * 2f - 1f // -1..+1
      val x = t * halfSpanX
      val sweepZ = cz + curveDirZ * (t * t) * 0.14f
      val taper = 1f - 0.28f * (t * t)
      for (r in 0..ringSegs) {
        val a = (r.toFloat() / ringSegs) * (2f * PI.toFloat())
        val ca = cos(a)
        val sa = sin(a)
        val vy = cy + sa * hy * taper
        val vz = sweepZ + ca * hz * taper
        grid[s][r] = trim.addVertex(x, vy, vz, t * 0.18f, sa, ca, 0.92f, 0.93f, 0.95f)
      }
    }
    for (s in 0 until segs) {
      for (r in 0 until ringSegs) {
        trim.addQuad(grid[s][r], grid[s + 1][r], grid[s + 1][r + 1], grid[s][r + 1])
      }
    }
    addEllipsoid(trim, -halfSpanX, cy, cz + curveDirZ * 0.14f, 0.04f, hy * 0.7f, hz * 0.7f, 8, 6, 0.90f, 0.91f, 0.94f)
    addEllipsoid(trim, halfSpanX, cy, cz + curveDirZ * 0.14f, 0.04f, hy * 0.7f, hz * 0.7f, 8, 6, 0.90f, 0.91f, 0.94f)
    if (overriderX > 0f) {
      val ovZ = cz - curveDirZ * 0.03f
      for (sx in floatArrayOf(-overriderX, overriderX)) {
        addEllipsoid(trim, sx, cy + 0.035f, ovZ, 0.034f, height * 0.85f, depth * 0.48f, 10, 8, 0.93f, 0.94f, 0.96f)
      }
    }
  }

  /** Vintage ruby-red oval taillight with chrome bezel on rear fascia (+Z) */
  private fun addOvalTaillight(
    trim: MeshBuilder,
    bl: MeshBuilder,
    cx: Float,
    cy: Float,
    cz: Float,
    rx: Float,
    ry: Float,
  ) {
    addEllipsoid(trim, cx, cy, cz, rx * 1.18f, ry * 1.18f, 0.042f, 12, 8, 0.90f, 0.92f, 0.95f)
    addEllipsoid(bl, cx, cy, cz + 0.024f, rx * 0.90f, ry * 0.90f, 0.036f, 12, 8, 0.92f, 0.14f, 0.12f)
  }

  /** Bright crisp cool-white reverse light pod on rear fascia (+Z) */
  private fun addReverseLightPod(
    trim: MeshBuilder,
    rl: MeshBuilder,
    cx: Float,
    cy: Float,
    cz: Float,
    rx: Float = 0.055f,
    ry: Float = 0.040f,
  ) {
    addEllipsoid(trim, cx, cy, cz, rx * 1.24f, ry * 1.24f, 0.036f, 10, 8, 0.88f, 0.90f, 0.94f)
    addEllipsoid(rl, cx, cy, cz + 0.022f, rx * 0.88f, ry * 0.86f, 0.028f, 10, 8, 0.98f, 0.99f, 1.0f)
  }

  /** Shared sculpted classic coupe interior cockpit visible through glass & in cockpit cam */
  private fun addCoupeInterior(
    trim: MeshBuilder,
    seatX: Float,
    floorY: Float,
    dashZ: Float,
    seatZ: Float,
  ) {
    trim.addBox(0f, floorY, seatZ - 0.05f, 1.24f, 0.10f, 1.25f, 0.14f, 0.12f, 0.11f)
    trim.addBox(0f, floorY + 0.34f, dashZ, 1.28f, 0.18f, 0.22f, 0.34f, 0.19f, 0.10f, topScaleX = 0.95f)
    trim.addCylinder(seatX, floorY + 0.36f, dashZ + 0.11f, 0.055f, 0.055f, 0.03f, 12, 0.96f, 0.92f, 0.78f)
    trim.addCylinder(seatX + 0.14f, floorY + 0.36f, dashZ + 0.11f, 0.045f, 0.045f, 0.03f, 12, 0.96f, 0.92f, 0.78f)
    addTorusZ(trim, seatX, floorY + 0.41f, dashZ + 0.23f, 0.165f, 0.020f, 18, 8, 0.26f, 0.14f, 0.08f, tiltXRad = -0.45f)
    trim.addCylinder(seatX, floorY + 0.36f, dashZ + 0.15f, 0.018f, 0.018f, 0.18f, 8, 0.88f, 0.90f, 0.92f)
    for (sx in floatArrayOf(-kotlin.math.abs(seatX), kotlin.math.abs(seatX))) {
      trim.addBox(sx, floorY + 0.14f, seatZ, 0.44f, 0.14f, 0.46f, 0.46f, 0.24f, 0.16f, topScaleX = 0.90f)
      trim.addBox(sx, floorY + 0.40f, seatZ + 0.22f, 0.42f, 0.42f, 0.12f, 0.48f, 0.25f, 0.17f, topScaleX = 0.84f)
    }
  }

  fun createCarSet(model: VintageCarModel): CarMeshSet =
    when (model) {
      VintageCarModel.MAVI_KIRLANGIC -> buildMaviKirlangic()
      VintageCarModel.ALTIN_PARS -> buildAltinPars()
      VintageCarModel.KIRMIZI_GEZGIN -> buildKirmiziGezgin()
      VintageCarModel.GUMUS_ZARAFET -> buildGumusZarafet()
      VintageCarModel.TURKUAZ_KUPE -> buildTurkuazKupe()
    }

  /** 1. Mavi Kırlangıç — nimble 1960s classic European sport coupe */
  private fun buildMaviKirlangic(): CarMeshSet {
    val paint = MeshBuilder()
    val trim = MeshBuilder()
    val glass = MeshBuilder()
    val hl = MeshBuilder()
    val bl = MeshBuilder()
    val rl = MeshBuilder()

    val hull =
      listOf(
        LoftStation(-1.94f, 0.56f, 0.35f, 0.66f, 0.56f, 0.95f, 0.95f, 0.95f, crownLift = 0.04f),
        LoftStation(-1.68f, 0.72f, 0.32f, 0.82f, 0.48f, 0.99f, 0.99f, 0.99f, crownLift = 0.06f),
        LoftStation(-1.24f, 0.74f, 0.32f, 0.89f, 0.44f, 1.00f, 1.00f, 1.00f, crownLift = 0.05f),
        LoftStation(-0.74f, 0.80f, 0.30f, 0.93f, 0.42f, 1.00f, 1.00f, 1.00f, crownLift = 0.02f),
        LoftStation(0.14f, 0.81f, 0.30f, 0.93f, 0.42f, 1.00f, 1.00f, 1.00f),
        LoftStation(0.96f, 0.76f, 0.32f, 0.94f, 0.46f, 0.99f, 0.99f, 0.99f),
        LoftStation(1.58f, 0.72f, 0.33f, 0.85f, 0.52f, 0.97f, 0.97f, 0.97f),
        LoftStation(1.90f, 0.61f, 0.36f, 0.69f, 0.58f, 0.94f, 0.94f, 0.94f),
      )
    addLoftedBody(paint, hull, 32)

    addEllipsoid(paint, 0f, 0.85f, -1.28f, 0.45f, 0.13f, 0.58f, 18, 10, 1.0f, 1.0f, 1.0f, maxVFrac = 0.52f)
    for (sx in floatArrayOf(-0.62f, 0.62f)) {
      addEllipsoid(paint, sx, 0.75f, -1.50f, 0.18f, 0.15f, 0.45f, 14, 10, 1.0f, 1.0f, 1.0f, maxVFrac = 0.65f)
      addFenderArch(paint, trim, sign(sx), sx * 1.38f, 0.34f, -1.16f, 0.39f, 0.21f)
      addFenderArch(paint, trim, sign(sx), sx * 1.38f, 0.34f, 1.16f, 0.39f, 0.21f)
      addHeadlightAssembly(trim, hl, sx, 0.73f, -1.84f, 0.125f)
      addSideMirror(trim, sign(sx), sx * 1.48f, 1.00f, -0.58f)
      addOvalTaillight(trim, bl, sx, 0.69f, 1.86f, 0.08f, 0.12f)
      addReverseLightPod(trim, rl, sx * 0.66f, 0.64f, 1.88f, 0.052f, 0.036f)
      paint.addBox(sx * 0.98f, 1.14f, -0.64f, 0.075f, 0.45f, 0.095f, 0.98f, 0.98f, 0.98f, topScaleX = 0.72f, topScaleZ = 0.75f, topSkewX = -sign(sx) * 0.06f, topSkewZ = 0.20f)
      paint.addBox(sx * 1.06f, 1.14f, 0.14f, 0.060f, 0.44f, 0.080f, 0.98f, 0.98f, 0.98f, topScaleX = 0.75f, topScaleZ = 0.80f, topSkewX = -sign(sx) * 0.04f)
      paint.addBox(sx * 0.96f, 1.14f, 0.88f, 0.11f, 0.45f, 0.20f, 0.98f, 0.98f, 0.98f, topScaleX = 0.70f, topScaleZ = 0.78f, topSkewX = -sign(sx) * 0.06f, topSkewZ = -0.18f)
      trim.addBox(sx * 1.32f, 0.84f, 0.04f, 0.018f, 0.022f, 2.65f, 0.90f, 0.92f, 0.95f)
    }

    val glassLoft =
      listOf(
        LoftStation(-0.80f, 0.55f, 0.91f, 1.32f, 0.44f, 0.10f, 0.16f, 0.25f),
        LoftStation(-0.52f, 0.62f, 0.91f, 1.36f, 0.40f, 0.11f, 0.18f, 0.28f),
        LoftStation(0.14f, 0.63f, 0.91f, 1.36f, 0.40f, 0.11f, 0.18f, 0.28f),
        LoftStation(0.74f, 0.59f, 0.91f, 1.34f, 0.42f, 0.10f, 0.17f, 0.26f),
        LoftStation(1.04f, 0.50f, 0.90f, 1.29f, 0.48f, 0.09f, 0.15f, 0.23f),
      )
    addLoftedBody(glass, glassLoft, 24)
    addCoupeInterior(trim, -0.28f, 0.58f, -0.56f, 0.12f)

    val roofLoft =
      listOf(
        LoftStation(-0.78f, 0.55f, 1.33f, 1.41f, 0.58f, 0.96f, 0.94f, 0.89f),
        LoftStation(-0.42f, 0.67f, 1.34f, 1.48f, 0.50f, 0.98f, 0.96f, 0.91f, crownLift = 0.03f),
        LoftStation(0.20f, 0.68f, 1.34f, 1.49f, 0.50f, 0.98f, 0.96f, 0.91f, crownLift = 0.03f),
        LoftStation(0.76f, 0.64f, 1.34f, 1.46f, 0.54f, 0.96f, 0.94f, 0.89f),
        LoftStation(1.04f, 0.49f, 1.31f, 1.38f, 0.62f, 0.94f, 0.92f, 0.87f),
      )
    addLoftedBody(trim, roofLoft, 24)

    addEllipsoid(trim, 0f, 0.57f, -1.92f, 0.37f, 0.115f, 0.045f, 16, 10, 0.89f, 0.91f, 0.94f)
    for (k in -2..2) {
      trim.addCylinderX(0f, 0.57f + k * 0.032f, -1.95f, 0.008f, 0.56f, 8, 0.20f, 0.21f, 0.24f)
    }
    addCurvedBumper(trim, 0.40f, -1.99f, 0.76f, +1f, height = 0.09f, depth = 0.085f, overriderX = 0.40f)
    addCurvedBumper(trim, 0.40f, 1.96f, 0.77f, -1f, height = 0.09f, depth = 0.085f, overriderX = 0.40f)
    trim.addCylinder(-0.48f, 0.29f, 1.98f, 0.036f, 0.036f, 0.22f, 10, 0.84f, 0.86f, 0.90f)

    return CarMeshSet(
      paintBody = paint.build(),
      trimBody = trim.build(),
      glass = glass.build(),
      headlights = hl.build(),
      brakeLights = bl.build(),
      reverseLights = rl.build(),
      wheel = createSpokedWheel(whitewall = false, radius = 0.34f),
      plate = createLicensePlateQuad(1.92f, 0.62f),
      hoodEyeZ = -0.78f,
      hoodEyeY = 1.44f,
      headlightZ = -1.90f,
      headlightY = 0.73f,
      wheelBaseOffsetFront = -1.16f,
      wheelBaseOffsetRear = 1.16f,
      wheelTrack = 0.84f,
      wheelY = 0.34f,
      driverSeatX = -0.28f,
      driverSeatY = 1.14f,
      driverSeatZ = 0.08f,
    )
  }

  /** 2. Altın Pars — 1950s grand coupe with long sculpted hood, flared fenders & whitewall wire wheels */
  private fun buildAltinPars(): CarMeshSet {
    val paint = MeshBuilder()
    val trim = MeshBuilder()
    val glass = MeshBuilder()
    val hl = MeshBuilder()
    val bl = MeshBuilder()
    val rl = MeshBuilder()

    val hull =
      listOf(
        LoftStation(-2.14f, 0.56f, 0.36f, 0.70f, 0.56f, 0.95f, 0.95f, 0.95f, crownLift = 0.05f),
        LoftStation(-1.68f, 0.76f, 0.33f, 0.89f, 0.46f, 0.99f, 0.99f, 0.99f, crownLift = 0.08f),
        LoftStation(-1.02f, 0.80f, 0.32f, 0.95f, 0.42f, 1.00f, 1.00f, 1.00f, crownLift = 0.06f),
        LoftStation(-0.42f, 0.84f, 0.31f, 0.96f, 0.40f, 1.00f, 1.00f, 1.00f, crownLift = 0.02f),
        LoftStation(0.32f, 0.84f, 0.31f, 0.95f, 0.40f, 1.00f, 1.00f, 1.00f),
        LoftStation(1.08f, 0.81f, 0.32f, 0.93f, 0.44f, 0.99f, 0.99f, 0.99f),
        LoftStation(1.66f, 0.76f, 0.34f, 0.87f, 0.48f, 0.97f, 0.97f, 0.97f),
        LoftStation(2.12f, 0.65f, 0.37f, 0.74f, 0.56f, 0.94f, 0.94f, 0.94f),
      )
    addLoftedBody(paint, hull, 32)

    addEllipsoid(paint, 0f, 0.94f, -1.30f, 0.36f, 0.12f, 0.66f, 16, 8, 1.0f, 1.0f, 1.0f, maxVFrac = 0.50f)
    for (sx in floatArrayOf(-0.72f, 0.72f)) {
      val sg = sign(sx)
      addEllipsoid(paint, sx, 0.78f, -1.58f, 0.19f, 0.16f, 0.50f, 14, 10, 1.0f, 1.0f, 1.0f, maxVFrac = 0.65f)
      addFenderArch(paint, trim, sg, sx * 1.16f, 0.36f, -1.40f, 0.41f, 0.19f)
      addFenderArch(paint, trim, sg, sx * 1.16f, 0.36f, 1.40f, 0.41f, 0.19f)
      addHeadlightAssembly(trim, hl, sx * 0.90f, 0.76f, -2.08f, 0.125f)
      addSideMirror(trim, sg, sx * 1.18f, 1.03f, -0.44f)
      addOvalTaillight(trim, bl, sx * 0.92f, 0.75f, 2.11f, 0.072f, 0.108f)
      addReverseLightPod(trim, rl, sx * 0.58f, 0.66f, 2.12f, 0.056f, 0.038f)
      paint.addBox(sx * 0.90f, 1.15f, -0.48f, 0.07f, 0.42f, 0.09f, 0.99f, 0.99f, 0.99f, topScaleX = 0.72f, topScaleZ = 0.75f, topSkewX = -sg * 0.06f, topSkewZ = 0.22f)
      paint.addBox(sx * 0.96f, 1.15f, 0.26f, 0.055f, 0.42f, 0.075f, 0.99f, 0.99f, 0.99f, topScaleX = 0.76f, topSkewX = -sg * 0.04f)
      paint.addBox(sx * 0.88f, 1.14f, 0.98f, 0.11f, 0.42f, 0.22f, 0.99f, 0.99f, 0.99f, topScaleX = 0.70f, topScaleZ = 0.74f, topSkewX = -sg * 0.06f, topSkewZ = -0.24f)
      trim.addBox(sx * 1.16f, 0.78f, 0.02f, 0.018f, 0.026f, 3.50f, 0.91f, 0.93f, 0.96f)
      trim.addCylinder(sx * 0.54f, 0.30f, 2.16f, 0.038f, 0.038f, 0.24f, 10, 0.86f, 0.88f, 0.92f)
    }

    val glassCabin =
      listOf(
        LoftStation(-0.56f, 0.61f, 0.94f, 1.30f, 0.48f, 0.10f, 0.16f, 0.26f),
        LoftStation(-0.14f, 0.65f, 0.94f, 1.35f, 0.44f, 0.11f, 0.18f, 0.28f),
        LoftStation(0.56f, 0.63f, 0.94f, 1.33f, 0.46f, 0.10f, 0.17f, 0.27f),
        LoftStation(1.06f, 0.52f, 0.92f, 1.24f, 0.54f, 0.09f, 0.15f, 0.23f),
      )
    addLoftedBody(glass, glassCabin, 24)
    addCoupeInterior(trim, -0.32f, 0.60f, -0.34f, 0.28f)

    val roofCrown =
      listOf(
        LoftStation(-0.42f, 0.60f, 1.31f, 1.40f, 0.56f, 0.98f, 0.98f, 0.98f, crownLift = 0.03f),
        LoftStation(0.16f, 0.65f, 1.33f, 1.44f, 0.52f, 1.00f, 1.00f, 1.00f, crownLift = 0.04f),
        LoftStation(0.76f, 0.61f, 1.31f, 1.41f, 0.56f, 0.98f, 0.98f, 0.98f, crownLift = 0.03f),
        LoftStation(1.12f, 0.50f, 1.18f, 1.29f, 0.60f, 0.95f, 0.95f, 0.95f),
      )
    addLoftedBody(paint, roofCrown, 26)

    addEllipsoid(trim, 0f, 0.68f, -2.14f, 0.44f, 0.125f, 0.045f, 16, 10, 0.90f, 0.92f, 0.95f)
    for (k in -3..3) {
      trim.addCylinder(k * 0.095f, 0.68f, -2.17f, 0.012f, 0.012f, 0.16f, 6, 0.20f, 0.20f, 0.22f)
    }
    addCurvedBumper(trim, 0.44f, -2.19f, 0.85f, +1f, height = 0.09f, depth = 0.09f, overriderX = 0.42f)
    addCurvedBumper(trim, 0.44f, 2.18f, 0.85f, -1f, height = 0.09f, depth = 0.09f, overriderX = 0.42f)

    return CarMeshSet(
      paintBody = paint.build(),
      trimBody = trim.build(),
      glass = glass.build(),
      headlights = hl.build(),
      brakeLights = bl.build(),
      reverseLights = rl.build(),
      wheel = createSpokedWheel(whitewall = true, radius = 0.36f),
      plate = createLicensePlateQuad(2.15f, 0.63f),
      hoodEyeZ = -0.34f,
      hoodEyeY = 1.42f,
      headlightZ = -2.10f,
      headlightY = 0.76f,
      wheelBaseOffsetFront = -1.40f,
      wheelBaseOffsetRear = 1.40f,
      wheelTrack = 0.84f,
      wheelY = 0.36f,
      driverSeatX = -0.32f,
      driverSeatY = 1.12f,
      driverSeatZ = 0.24f,
    )
  }

  /** 3. Kırmızı Gezgin — sleek Italian fastback GT coupe */
  private fun buildKirmiziGezgin(): CarMeshSet {
    val paint = MeshBuilder()
    val trim = MeshBuilder()
    val glass = MeshBuilder()
    val hl = MeshBuilder()
    val bl = MeshBuilder()
    val rl = MeshBuilder()

    val hull =
      listOf(
        LoftStation(-2.18f, 0.56f, 0.34f, 0.64f, 0.54f, 0.94f, 0.94f, 0.94f, crownLift = 0.03f),
        LoftStation(-1.74f, 0.77f, 0.31f, 0.83f, 0.44f, 0.99f, 0.99f, 0.99f, crownLift = 0.06f),
        LoftStation(-1.08f, 0.81f, 0.30f, 0.90f, 0.40f, 1.00f, 1.00f, 1.00f, crownLift = 0.05f),
        LoftStation(-0.42f, 0.85f, 0.30f, 0.92f, 0.38f, 1.00f, 1.00f, 1.00f),
        LoftStation(0.36f, 0.86f, 0.30f, 0.92f, 0.38f, 1.00f, 1.00f, 1.00f),
        LoftStation(1.16f, 0.84f, 0.31f, 0.90f, 0.42f, 0.99f, 0.99f, 0.99f),
        LoftStation(1.74f, 0.78f, 0.33f, 0.84f, 0.46f, 0.97f, 0.97f, 0.97f),
        LoftStation(2.14f, 0.66f, 0.36f, 0.72f, 0.54f, 0.93f, 0.93f, 0.93f),
      )
    addLoftedBody(paint, hull, 32)

    addEllipsoid(paint, 0f, 0.91f, -1.26f, 0.32f, 0.10f, 0.62f, 14, 8, 1.0f, 1.0f, 1.0f, maxVFrac = 0.50f)
    addEllipsoid(trim, 0f, 0.94f, -1.86f, 0.18f, 0.025f, 0.03f, 10, 6, 0.88f, 0.90f, 0.93f)

    for (sx in floatArrayOf(-0.74f, 0.74f)) {
      val sg = sign(sx)
      addFenderArch(paint, trim, sg, sx * 1.15f, 0.35f, -1.42f, 0.41f, 0.20f)
      addFenderArch(paint, trim, sg, sx * 1.15f, 0.35f, 1.42f, 0.41f, 0.20f)
      addHeadlightAssembly(trim, hl, sx * 0.86f, 0.72f, -2.12f, 0.12f)
      addSideMirror(trim, sg, sx * 1.15f, 0.99f, -0.42f)
      addOvalTaillight(trim, bl, sx * 0.84f, 0.72f, 2.13f, 0.068f, 0.095f)
      addReverseLightPod(trim, rl, sx * 0.52f, 0.65f, 2.14f, 0.056f, 0.038f)
      paint.addBox(sx * 0.88f, 1.11f, -0.44f, 0.065f, 0.39f, 0.085f, 0.99f, 0.99f, 0.99f, topScaleX = 0.72f, topSkewX = -sg * 0.06f, topSkewZ = 0.24f)
      paint.addBox(sx * 0.92f, 1.10f, 0.92f, 0.12f, 0.38f, 0.28f, 0.99f, 0.99f, 0.99f, topScaleX = 0.68f, topSkewX = -sg * 0.06f, topSkewZ = -0.34f)
      trim.addBox(sx * 1.16f, 0.72f, 0.02f, 0.018f, 0.022f, 3.55f, 0.90f, 0.92f, 0.95f)
      trim.addCylinder(sx * 0.52f, 0.29f, 2.18f, 0.038f, 0.038f, 0.24f, 10, 0.86f, 0.88f, 0.92f)
    }

    val fastbackGlass =
      listOf(
        LoftStation(-0.54f, 0.59f, 0.90f, 1.24f, 0.48f, 0.09f, 0.15f, 0.25f),
        LoftStation(-0.10f, 0.63f, 0.90f, 1.30f, 0.44f, 0.10f, 0.17f, 0.27f),
        LoftStation(0.56f, 0.60f, 0.90f, 1.26f, 0.48f, 0.10f, 0.16f, 0.25f),
        LoftStation(1.28f, 0.50f, 0.88f, 1.06f, 0.54f, 0.09f, 0.14f, 0.22f),
      )
    addLoftedBody(glass, fastbackGlass, 24)
    addCoupeInterior(trim, -0.32f, 0.56f, -0.36f, 0.24f)

    val fastbackRoof =
      listOf(
        LoftStation(-0.38f, 0.58f, 1.25f, 1.34f, 0.56f, 0.98f, 0.98f, 0.98f, crownLift = 0.03f),
        LoftStation(0.18f, 0.62f, 1.28f, 1.38f, 0.52f, 1.00f, 1.00f, 1.00f, crownLift = 0.03f),
        LoftStation(0.86f, 0.56f, 1.18f, 1.29f, 0.56f, 0.98f, 0.98f, 0.98f),
        LoftStation(1.48f, 0.48f, 0.96f, 1.08f, 0.60f, 0.96f, 0.96f, 0.96f),
      )
    addLoftedBody(paint, fastbackRoof, 24)

    addEllipsoid(trim, 0f, 0.60f, -2.17f, 0.42f, 0.11f, 0.045f, 16, 10, 0.90f, 0.92f, 0.95f)
    for (k in -2..2) {
      trim.addCylinderX(0f, 0.60f + k * 0.030f, -2.20f, 0.008f, 0.64f, 8, 0.20f, 0.21f, 0.24f)
    }
    addCurvedBumper(trim, 0.41f, -2.23f, 0.85f, +1f, height = 0.085f, depth = 0.085f, overriderX = 0.40f)
    addCurvedBumper(trim, 0.41f, 2.19f, 0.85f, -1f, height = 0.085f, depth = 0.085f, overriderX = 0.40f)

    return CarMeshSet(
      paintBody = paint.build(),
      trimBody = trim.build(),
      glass = glass.build(),
      headlights = hl.build(),
      brakeLights = bl.build(),
      reverseLights = rl.build(),
      wheel = createSpokedWheel(whitewall = false, radius = 0.35f),
      plate = createLicensePlateQuad(2.16f, 0.61f),
      hoodEyeZ = -0.34f,
      hoodEyeY = 1.36f,
      headlightZ = -2.14f,
      headlightY = 0.72f,
      wheelBaseOffsetFront = -1.42f,
      wheelBaseOffsetRear = 1.42f,
      wheelTrack = 0.85f,
      wheelY = 0.35f,
      driverSeatX = -0.32f,
      driverSeatY = 1.09f,
      driverSeatZ = 0.22f,
    )
  }

  /** 4. Gümüş Zarafet — stately wide 1960s gran turismo luxury coupe with quad headlamps & chrome grille */
  private fun buildGumusZarafet(): CarMeshSet {
    val paint = MeshBuilder()
    val trim = MeshBuilder()
    val glass = MeshBuilder()
    val hl = MeshBuilder()
    val bl = MeshBuilder()
    val rl = MeshBuilder()

    val hull =
      listOf(
        LoftStation(-2.22f, 0.62f, 0.35f, 0.72f, 0.50f, 0.94f, 0.94f, 0.94f, crownLift = 0.04f),
        LoftStation(-1.74f, 0.83f, 0.32f, 0.90f, 0.42f, 0.99f, 0.99f, 0.99f, crownLift = 0.06f),
        LoftStation(-0.98f, 0.86f, 0.31f, 0.96f, 0.38f, 1.00f, 1.00f, 1.00f, crownLift = 0.04f),
        LoftStation(-0.24f, 0.88f, 0.31f, 0.97f, 0.38f, 1.00f, 1.00f, 1.00f),
        LoftStation(0.56f, 0.87f, 0.31f, 0.96f, 0.38f, 1.00f, 1.00f, 1.00f),
        LoftStation(1.36f, 0.84f, 0.32f, 0.93f, 0.42f, 0.99f, 0.99f, 0.99f),
        LoftStation(1.88f, 0.79f, 0.34f, 0.87f, 0.46f, 0.97f, 0.97f, 0.97f),
        LoftStation(2.22f, 0.68f, 0.37f, 0.74f, 0.52f, 0.93f, 0.93f, 0.93f),
      )
    addLoftedBody(paint, hull, 32)

    for (sx in floatArrayOf(-0.76f, 0.76f)) {
      val sg = sign(sx)
      addFenderArch(paint, trim, sg, sx * 1.17f, 0.36f, -1.44f, 0.41f, 0.21f)
      addFenderArch(paint, trim, sg, sx * 1.17f, 0.36f, 1.44f, 0.41f, 0.21f)
      // Quad luxury headlamps
      addHeadlightAssembly(trim, hl, sx * 0.94f, 0.74f, -2.18f, 0.105f)
      addHeadlightAssembly(trim, hl, sx * 0.68f, 0.74f, -2.19f, 0.095f)
      addSideMirror(trim, sg, sx * 1.20f, 1.04f, -0.40f)
      addOvalTaillight(trim, bl, sx * 0.90f, 0.74f, 2.21f, 0.08f, 0.11f)
      addReverseLightPod(trim, rl, sx * 0.56f, 0.68f, 2.22f, 0.060f, 0.042f)
      paint.addBox(sx * 0.94f, 1.17f, -0.46f, 0.075f, 0.42f, 0.095f, 0.99f, 0.99f, 0.99f, topScaleX = 0.72f, topSkewX = -sg * 0.06f, topSkewZ = 0.18f)
      paint.addBox(sx * 0.98f, 1.17f, 0.26f, 0.06f, 0.42f, 0.08f, 0.99f, 0.99f, 0.99f, topScaleX = 0.76f, topSkewX = -sg * 0.04f)
      paint.addBox(sx * 0.92f, 1.16f, 1.02f, 0.12f, 0.42f, 0.22f, 0.99f, 0.99f, 0.99f, topScaleX = 0.72f, topSkewX = -sg * 0.06f, topSkewZ = -0.20f)
      trim.addBox(sx * 1.19f, 0.78f, 0.0f, 0.02f, 0.032f, 3.75f, 0.92f, 0.94f, 0.97f)
      trim.addCylinder(sx * 0.56f, 0.30f, 2.26f, 0.038f, 0.038f, 0.24f, 10, 0.86f, 0.88f, 0.92f)
    }

    val gtGlass =
      listOf(
        LoftStation(-0.56f, 0.64f, 0.95f, 1.32f, 0.46f, 0.10f, 0.16f, 0.26f),
        LoftStation(-0.08f, 0.69f, 0.95f, 1.36f, 0.42f, 0.11f, 0.18f, 0.28f),
        LoftStation(0.64f, 0.66f, 0.95f, 1.34f, 0.44f, 0.10f, 0.17f, 0.27f),
        LoftStation(1.14f, 0.56f, 0.93f, 1.26f, 0.50f, 0.09f, 0.15f, 0.23f),
      )
    addLoftedBody(glass, gtGlass, 24)
    addCoupeInterior(trim, -0.34f, 0.60f, -0.36f, 0.28f)

    val gtRoof =
      listOf(
        LoftStation(-0.44f, 0.63f, 1.33f, 1.42f, 0.54f, 0.98f, 0.98f, 0.98f, crownLift = 0.03f),
        LoftStation(0.20f, 0.68f, 1.35f, 1.45f, 0.50f, 1.00f, 1.00f, 1.00f, crownLift = 0.04f),
        LoftStation(0.84f, 0.64f, 1.33f, 1.42f, 0.54f, 0.98f, 0.98f, 0.98f, crownLift = 0.03f),
        LoftStation(1.22f, 0.52f, 1.18f, 1.29f, 0.58f, 0.95f, 0.95f, 0.95f),
      )
    addLoftedBody(paint, gtRoof, 26)

    // Wide executive chrome slat grille
    addEllipsoid(trim, 0f, 0.64f, -2.23f, 0.50f, 0.12f, 0.04f, 16, 10, 0.91f, 0.93f, 0.96f)
    for (k in -2..2) {
      trim.addCylinderX(0f, 0.64f + k * 0.032f, -2.255f, 0.009f, 0.78f, 8, 0.22f, 0.23f, 0.26f)
    }
    addCurvedBumper(trim, 0.43f, -2.28f, 0.90f, +1f, height = 0.095f, depth = 0.095f, overriderX = 0.45f)
    addCurvedBumper(trim, 0.43f, 2.27f, 0.90f, -1f, height = 0.095f, depth = 0.095f, overriderX = 0.45f)

    return CarMeshSet(
      paintBody = paint.build(),
      trimBody = trim.build(),
      glass = glass.build(),
      headlights = hl.build(),
      brakeLights = bl.build(),
      reverseLights = rl.build(),
      wheel = createSpokedWheel(whitewall = true, radius = 0.36f),
      plate = createLicensePlateQuad(2.24f, 0.61f),
      hoodEyeZ = -0.34f,
      hoodEyeY = 1.44f,
      headlightZ = -2.20f,
      headlightY = 0.74f,
      wheelBaseOffsetFront = -1.44f,
      wheelBaseOffsetRear = 1.44f,
      wheelTrack = 0.87f,
      wheelY = 0.36f,
      driverSeatX = -0.34f,
      driverSeatY = 1.12f,
      driverSeatZ = 0.26f,
    )
  }

  /** 5. Turkuaz Kupe — airy 1970s French Riviera sunlit coupe with panoramic glass & roof rack */
  private fun buildTurkuazKupe(): CarMeshSet {
    val paint = MeshBuilder()
    val trim = MeshBuilder()
    val glass = MeshBuilder()
    val hl = MeshBuilder()
    val bl = MeshBuilder()
    val rl = MeshBuilder()

    val hull =
      listOf(
        LoftStation(-2.06f, 0.58f, 0.36f, 0.68f, 0.56f, 0.95f, 0.95f, 0.95f, crownLift = 0.04f),
        LoftStation(-1.62f, 0.75f, 0.33f, 0.86f, 0.48f, 0.99f, 0.99f, 0.99f, crownLift = 0.06f),
        LoftStation(-1.02f, 0.79f, 0.32f, 0.92f, 0.44f, 1.00f, 1.00f, 1.00f, crownLift = 0.04f),
        LoftStation(-0.34f, 0.82f, 0.31f, 0.94f, 0.42f, 1.00f, 1.00f, 1.00f),
        LoftStation(0.42f, 0.82f, 0.31f, 0.94f, 0.42f, 1.00f, 1.00f, 1.00f),
        LoftStation(1.16f, 0.78f, 0.32f, 0.92f, 0.46f, 0.99f, 0.99f, 0.99f),
        LoftStation(1.72f, 0.74f, 0.34f, 0.85f, 0.50f, 0.97f, 0.97f, 0.97f),
        LoftStation(2.04f, 0.64f, 0.37f, 0.72f, 0.58f, 0.94f, 0.94f, 0.94f),
      )
    addLoftedBody(paint, hull, 32)

    for (sx in floatArrayOf(-0.68f, 0.68f)) {
      val sg = sign(sx)
      addEllipsoid(paint, sx, 0.76f, -1.52f, 0.18f, 0.15f, 0.46f, 14, 10, 1.0f, 1.0f, 1.0f, maxVFrac = 0.65f)
      addFenderArch(paint, trim, sg, sx * 1.24f, 0.35f, -1.30f, 0.40f, 0.20f)
      addFenderArch(paint, trim, sg, sx * 1.24f, 0.35f, 1.30f, 0.40f, 0.20f)
      addHeadlightAssembly(trim, hl, sx * 0.90f, 0.75f, -2.01f, 0.125f)
      addSideMirror(trim, sg, sx * 1.24f, 1.02f, -0.46f)
      addOvalTaillight(trim, bl, sx * 0.88f, 0.74f, 2.03f, 0.075f, 0.115f)
      addReverseLightPod(trim, rl, sx * 0.56f, 0.66f, 2.04f, 0.056f, 0.040f)
      paint.addBox(sx * 0.92f, 1.17f, -0.56f, 0.07f, 0.46f, 0.09f, 0.99f, 0.99f, 0.99f, topScaleX = 0.72f, topSkewX = -sg * 0.06f, topSkewZ = 0.18f)
      paint.addBox(sx * 0.98f, 1.17f, 0.20f, 0.055f, 0.46f, 0.075f, 0.99f, 0.99f, 0.99f, topScaleX = 0.76f, topSkewX = -sg * 0.04f)
      paint.addBox(sx * 0.90f, 1.16f, 0.96f, 0.105f, 0.46f, 0.19f, 0.99f, 0.99f, 0.99f, topScaleX = 0.72f, topSkewX = -sg * 0.06f, topSkewZ = -0.18f)
      trim.addBox(sx * 1.21f, 0.82f, 0.02f, 0.018f, 0.024f, 3.25f, 0.90f, 0.92f, 0.95f)
      trim.addCylinder(sx * 0.52f, 0.30f, 2.09f, 0.036f, 0.036f, 0.22f, 10, 0.84f, 0.86f, 0.90f)
    }

    val airyGlass =
      listOf(
        LoftStation(-0.68f, 0.58f, 0.92f, 1.36f, 0.44f, 0.10f, 0.16f, 0.25f),
        LoftStation(-0.22f, 0.64f, 0.92f, 1.40f, 0.40f, 0.11f, 0.18f, 0.28f),
        LoftStation(0.46f, 0.63f, 0.92f, 1.39f, 0.42f, 0.11f, 0.17f, 0.27f),
        LoftStation(1.04f, 0.54f, 0.91f, 1.33f, 0.48f, 0.09f, 0.15f, 0.23f),
      )
    addLoftedBody(glass, airyGlass, 24)
    addCoupeInterior(trim, -0.30f, 0.58f, -0.44f, 0.18f)

    // Cream-ivory Riviera roof + chrome roof rack
    val rivieraRoof =
      listOf(
        LoftStation(-0.58f, 0.58f, 1.37f, 1.45f, 0.56f, 0.97f, 0.95f, 0.89f),
        LoftStation(-0.08f, 0.66f, 1.38f, 1.51f, 0.50f, 0.98f, 0.96f, 0.91f, crownLift = 0.03f),
        LoftStation(0.62f, 0.64f, 1.38f, 1.50f, 0.52f, 0.98f, 0.96f, 0.91f, crownLift = 0.03f),
        LoftStation(1.06f, 0.52f, 1.34f, 1.43f, 0.60f, 0.95f, 0.93f, 0.87f),
      )
    addLoftedBody(trim, rivieraRoof, 24)
    for (sz in floatArrayOf(-0.28f, 0.06f, 0.40f, 0.72f)) {
      trim.addCylinderX(0f, 1.56f, sz, 0.013f, 0.92f, 8, 0.90f, 0.92f, 0.95f)
    }

    addEllipsoid(trim, 0f, 0.62f, -2.07f, 0.40f, 0.12f, 0.045f, 16, 10, 0.90f, 0.92f, 0.95f)
    for (k in -3..3) {
      trim.addCylinder(k * 0.085f, 0.62f, -2.10f, 0.012f, 0.012f, 0.16f, 6, 0.22f, 0.23f, 0.26f)
    }
    addCurvedBumper(trim, 0.42f, -2.12f, 0.82f, +1f, height = 0.09f, depth = 0.085f, overriderX = 0.40f)
    addCurvedBumper(trim, 0.42f, 2.11f, 0.82f, -1f, height = 0.09f, depth = 0.085f, overriderX = 0.40f)

    return CarMeshSet(
      paintBody = paint.build(),
      trimBody = trim.build(),
      glass = glass.build(),
      headlights = hl.build(),
      brakeLights = bl.build(),
      reverseLights = rl.build(),
      wheel = createSpokedWheel(whitewall = true, radius = 0.35f),
      plate = createLicensePlateQuad(2.07f, 0.62f),
      hoodEyeZ = -0.48f,
      hoodEyeY = 1.44f,
      headlightZ = -2.03f,
      headlightY = 0.75f,
      wheelBaseOffsetFront = -1.30f,
      wheelBaseOffsetRear = 1.30f,
      wheelTrack = 0.84f,
      wheelY = 0.35f,
      driverSeatX = -0.30f,
      driverSeatY = 1.14f,
      driverSeatZ = 0.16f,
    )
  }

  /**
   * Sculpted 3D convex Van Gogh facial relief dome wrapping seamlessly over the front face (-Z)
   * with soft nasal-bridge contour and oval UV mapping so 3/4 angles look sculptural without clipping.
   */
  fun createDriverPortraitBustMesh(): MeshData {
    val mb = MeshBuilder()
    val rx = 0.134f
    val ry = 0.172f
    val cy = 0.072f
    val baseZ = -0.058f
    val depthZ = 0.094f
    val rings = 10
    val segs = 32

    val grid = Array(rings + 1) { IntArray(segs + 1) }
    for (ir in 0..rings) {
      val t = ir.toFloat() / rings
      val dome = cos(t * (PI.toFloat() * 0.48f)).coerceAtLeast(0f)
      for (i in 0..segs) {
        val a = (i.toFloat() / segs) * (2f * PI.toFloat())
        val ca = cos(a)
        val sa = sin(a)
        val vx = ca * rx * t
        val vy = cy + sa * ry * t
        val noseWeight = kotlin.math.exp(-((vx / 0.036f) * (vx / 0.036f) + ((vy - cy) / 0.058f) * ((vy - cy) / 0.058f)))
        val vz = baseZ - depthZ * dome - 0.012f * noseWeight
        var nx = vx * 1.45f
        var ny = (vy - cy) * 1.05f + 0.06f
        var nz = -(0.88f + 0.34f * dome)
        val nLen = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
        nx /= nLen
        ny /= nLen
        nz /= nLen
        val u = 0.5f - ca * 0.40f * t
        val v = 0.47f - sa * 0.42f * t
        grid[ir][i] = mb.addVertex(vx, vy, vz, nx, ny, nz, 1f, 0.96f, 0.92f, u, v, 0f)
      }
    }
    for (ir in 0 until rings) {
      for (i in 0 until segs) {
        mb.addQuad(grid[ir][i + 1], grid[ir][i], grid[ir + 1][i], grid[ir + 1][i + 1])
      }
    }
    return mb.build()
  }

  private fun addVanGoghHeadAndHat(mb: MeshBuilder, headCenterY: Float) {
    // Anatomical neck rising smoothly into chin/jawline and cranium (set back slightly so front portrait dome sits flush)
    mb.addSculptedTube(
      stations =
        listOf(
          MeshBuilder.TubeStation(0f, headCenterY - 0.21f, 0.010f, 0.068f, 0.066f, 0.85f, 0.60f, 0.45f),
          MeshBuilder.TubeStation(0f, headCenterY - 0.13f, 0.012f, 0.072f, 0.070f, 0.87f, 0.62f, 0.47f),
          MeshBuilder.TubeStation(0f, headCenterY - 0.05f, 0.018f, 0.120f, 0.122f, 0.88f, 0.64f, 0.48f),
          MeshBuilder.TubeStation(0f, headCenterY + 0.03f, 0.016f, 0.138f, 0.132f, 0.89f, 0.65f, 0.49f),
          MeshBuilder.TubeStation(0f, headCenterY + 0.11f, 0.018f, 0.132f, 0.126f, 0.86f, 0.62f, 0.46f),
          MeshBuilder.TubeStation(0f, headCenterY + 0.175f, 0.020f, 0.082f, 0.082f, 0.72f, 0.34f, 0.14f),
        ),
      ringSegs = 22,
    )

    // Textured 3D auburn hair waves framing temples, nape & crown
    addEllipsoid(mb, 0f, headCenterY + 0.015f, 0.055f, 0.146f, 0.165f, 0.116f, 16, 12, 0.66f, 0.28f, 0.11f)
    addEllipsoid(mb, -0.105f, headCenterY + 0.018f, 0.028f, 0.048f, 0.108f, 0.078f, 10, 8, 0.70f, 0.31f, 0.12f)
    addEllipsoid(mb, 0.105f, headCenterY + 0.018f, 0.028f, 0.048f, 0.108f, 0.078f, 10, 8, 0.70f, 0.31f, 0.12f)
    // Sculpted anatomical ears
    addEllipsoid(mb, -0.142f, headCenterY + 0.002f, 0.010f, 0.022f, 0.042f, 0.032f, 10, 8, 0.86f, 0.59f, 0.43f)
    addEllipsoid(mb, 0.142f, headCenterY + 0.002f, 0.010f, 0.022f, 0.042f, 0.032f, 10, 8, 0.86f, 0.59f, 0.43f)

    // Iconic red-gold tapered Van Gogh chin & jawline beard framing below the animated portrait cheeks
    mb.addSculptedTube(
      stations =
        listOf(
          MeshBuilder.TubeStation(0f, headCenterY - 0.185f, -0.088f, 0.032f, 0.024f, 0.78f, 0.34f, 0.12f),
          MeshBuilder.TubeStation(0f, headCenterY - 0.135f, -0.095f, 0.074f, 0.052f, 0.74f, 0.31f, 0.11f),
          MeshBuilder.TubeStation(0f, headCenterY - 0.085f, -0.082f, 0.106f, 0.068f, 0.70f, 0.29f, 0.11f),
        ),
      ringSegs = 16,
    )

    // Sculpted curved Provence woven straw sunhat (organic tilted brim wave + tapered crown + cobalt ribbon)
    mb.addSculptedTube(
      stations =
        listOf(
          MeshBuilder.TubeStation(0f, headCenterY + 0.146f, 0.014f, 0.305f, 0.295f, 0.95f, 0.81f, 0.34f),
          MeshBuilder.TubeStation(0f, headCenterY + 0.162f, 0.014f, 0.235f, 0.228f, 0.91f, 0.76f, 0.30f),
          MeshBuilder.TubeStation(0f, headCenterY + 0.172f, 0.014f, 0.174f, 0.168f, 0.14f, 0.28f, 0.58f),
          MeshBuilder.TubeStation(0f, headCenterY + 0.200f, 0.014f, 0.168f, 0.162f, 0.14f, 0.28f, 0.58f),
          MeshBuilder.TubeStation(0f, headCenterY + 0.212f, 0.014f, 0.156f, 0.150f, 0.90f, 0.74f, 0.28f),
          MeshBuilder.TubeStation(0f, headCenterY + 0.278f, 0.014f, 0.128f, 0.122f, 0.86f, 0.69f, 0.25f),
          MeshBuilder.TubeStation(0f, headCenterY + 0.288f, 0.014f, 0.072f, 0.068f, 0.82f, 0.65f, 0.23f),
        ),
      ringSegs = 28,
    )
  }

  /**
   * High-craft 3D sculpted Van Gogh driver: tailored painter's coat, shirt collar, cravat, bent steering arms
   * gripping the wheel, sculpted auburn hair, Van Gogh beard, seamless portrait dome & Provence straw hat.
   */
  fun createDriverBodyMesh(): MeshData {
    val mb = MeshBuilder()
    // Tailored seated painter's coat torso & sculpted shoulders
    mb.addSculptedTube(
      stations =
        listOf(
          MeshBuilder.TubeStation(0f, -0.34f, 0.03f, 0.21f, 0.145f, 0.12f, 0.28f, 0.25f, crownLift = 0.01f, roundness = 0.88f),
          MeshBuilder.TubeStation(0f, -0.22f, 0.02f, 0.225f, 0.152f, 0.14f, 0.32f, 0.28f, crownLift = 0.01f, roundness = 0.86f),
          MeshBuilder.TubeStation(0f, -0.09f, 0.01f, 0.242f, 0.148f, 0.15f, 0.34f, 0.30f, crownLift = 0.02f, roundness = 0.84f),
          MeshBuilder.TubeStation(0f, -0.02f, 0.005f, 0.125f, 0.105f, 0.94f, 0.92f, 0.86f),
        ),
      ringSegs = 22,
    )
    // Coat lapels & folded azure cravat knot
    mb.addBox(-0.075f, -0.11f, -0.125f, 0.068f, 0.18f, 0.028f, 0.11f, 0.25f, 0.22f, topScaleX = 1.25f, topSkewX = -0.03f)
    mb.addBox(0.075f, -0.11f, -0.125f, 0.068f, 0.18f, 0.028f, 0.11f, 0.25f, 0.22f, topScaleX = 1.25f, topSkewX = 0.03f)
    mb.addBox(0f, -0.11f, -0.122f, 0.075f, 0.16f, 0.020f, 0.95f, 0.93f, 0.88f)
    addEllipsoid(mb, 0f, -0.055f, -0.126f, 0.038f, 0.044f, 0.026f, 10, 8, 0.18f, 0.44f, 0.74f)

    // Left & Right tailored curved arms reaching naturally to the steering wheel rim
    for (sx in floatArrayOf(-1f, 1f)) {
      mb.addSculptedTube(
        stations =
          listOf(
            MeshBuilder.TubeStation(sx * 0.21f, -0.095f, 0.00f, 0.062f, 0.058f, 0.14f, 0.32f, 0.28f),
            MeshBuilder.TubeStation(sx * 0.22f, -0.155f, -0.08f, 0.054f, 0.052f, 0.14f, 0.32f, 0.28f),
            MeshBuilder.TubeStation(sx * 0.18f, -0.115f, -0.18f, 0.046f, 0.045f, 0.13f, 0.30f, 0.27f),
            MeshBuilder.TubeStation(sx * 0.15f, -0.085f, -0.235f, 0.040f, 0.038f, 0.95f, 0.93f, 0.88f),
            MeshBuilder.TubeStation(sx * 0.14f, -0.075f, -0.265f, 0.036f, 0.032f, 0.87f, 0.63f, 0.47f),
          ),
        ringSegs = 14,
      )
    }

    addVanGoghHeadAndHat(mb, headCenterY = 0.07f)
    return mb.build()
  }

  /** Sculpted tailored Van Gogh coat torso, belt, lapels, cravat, sketchbook pocket & straw sunhat (feet at y = 0). */
  fun createWalkerTorsoMesh(): MeshData {
    val mb = MeshBuilder()
    // Tailored long artist frock-coat lofted smoothly from flared hem -> belted waist -> sculpted broad shoulders
    mb.addSculptedTube(
      stations =
        listOf(
          MeshBuilder.TubeStation(0f, 0.74f, 0.015f, 0.245f, 0.175f, 0.11f, 0.26f, 0.23f, roundness = 0.88f),
          MeshBuilder.TubeStation(0f, 0.92f, 0.012f, 0.215f, 0.152f, 0.13f, 0.30f, 0.27f, roundness = 0.86f),
          MeshBuilder.TubeStation(0f, 1.00f, 0.010f, 0.198f, 0.142f, 0.14f, 0.32f, 0.28f, roundness = 0.86f),
          MeshBuilder.TubeStation(0f, 1.18f, 0.008f, 0.228f, 0.154f, 0.14f, 0.33f, 0.29f, roundness = 0.84f),
          MeshBuilder.TubeStation(0f, 1.36f, 0.005f, 0.252f, 0.150f, 0.15f, 0.34f, 0.30f, crownLift = 0.012f, roundness = 0.82f),
          MeshBuilder.TubeStation(0f, 1.44f, 0.002f, 0.145f, 0.115f, 0.14f, 0.32f, 0.28f),
          MeshBuilder.TubeStation(0f, 1.50f, 0.002f, 0.095f, 0.092f, 0.95f, 0.93f, 0.88f),
        ),
      ringSegs = 26,
    )
    // Stitched leather waist belt + gleaming brass buckle
    mb.addSculptedTube(
      stations =
        listOf(
          MeshBuilder.TubeStation(0f, 0.968f, 0.010f, 0.206f, 0.149f, 0.27f, 0.15f, 0.09f, roundness = 0.86f),
          MeshBuilder.TubeStation(0f, 1.022f, 0.010f, 0.204f, 0.147f, 0.27f, 0.15f, 0.09f, roundness = 0.86f),
        ),
      ringSegs = 24,
    )
    mb.addBox(0f, 0.995f, -0.144f, 0.072f, 0.062f, 0.022f, 0.92f, 0.76f, 0.28f)
    // Crisp white shirt front, tailored coat lapels, azure silk cravat & brass coat buttons
    mb.addBox(0f, 1.30f, -0.132f, 0.078f, 0.26f, 0.020f, 0.95f, 0.93f, 0.88f)
    mb.addBox(-0.072f, 1.29f, -0.136f, 0.064f, 0.25f, 0.026f, 0.11f, 0.26f, 0.23f, topScaleX = 1.25f, topSkewX = -0.025f)
    mb.addBox(0.072f, 1.29f, -0.136f, 0.064f, 0.25f, 0.026f, 0.11f, 0.26f, 0.23f, topScaleX = 1.25f, topSkewX = 0.025f)
    addEllipsoid(mb, 0f, 1.425f, -0.138f, 0.040f, 0.046f, 0.026f, 10, 8, 0.18f, 0.44f, 0.74f)
    mb.addBox(0f, 1.355f, -0.142f, 0.036f, 0.105f, 0.018f, 0.18f, 0.44f, 0.74f, topScaleX = 0.75f)
    for (by in floatArrayOf(1.16f, 1.07f)) {
      addEllipsoid(mb, 0.028f, by, -0.145f, 0.013f, 0.013f, 0.010f, 8, 6, 0.90f, 0.74f, 0.26f)
    }
    // Small cream sketchbook tucked cleanly into chest pocket
    mb.addBox(-0.112f, 1.255f, -0.138f, 0.076f, 0.095f, 0.020f, 0.95f, 0.89f, 0.65f)

    addVanGoghHeadAndHat(mb, headCenterY = 1.66f)
    return mb.build()
  }

  /** Sculpted trouser leg (thigh -> knee -> calf -> cuff) & contoured brown leather boot resting at y = -0.88f. */
  fun createWalkerLegMesh(): MeshData {
    val mb = MeshBuilder()
    mb.addSculptedTube(
      stations =
        listOf(
          MeshBuilder.TubeStation(0f, 0.02f, 0.00f, 0.092f, 0.092f, 0.14f, 0.22f, 0.36f),
          MeshBuilder.TubeStation(0f, -0.24f, -0.01f, 0.080f, 0.082f, 0.15f, 0.24f, 0.38f),
          MeshBuilder.TubeStation(0f, -0.44f, -0.022f, 0.068f, 0.072f, 0.15f, 0.24f, 0.38f),
          MeshBuilder.TubeStation(0f, -0.66f, -0.008f, 0.064f, 0.066f, 0.14f, 0.22f, 0.36f),
          MeshBuilder.TubeStation(0f, -0.74f, 0.00f, 0.066f, 0.068f, 0.12f, 0.19f, 0.32f),
        ),
      ringSegs = 16,
    )
    // Sculpted brown leather ankle boot upper & sole curving neatly into the toe box
    mb.addSculptedTube(
      stations =
        listOf(
          MeshBuilder.TubeStation(0f, -0.73f, 0.00f, 0.062f, 0.064f, 0.29f, 0.16f, 0.09f),
          MeshBuilder.TubeStation(0f, -0.82f, -0.005f, 0.060f, 0.068f, 0.27f, 0.15f, 0.08f),
          MeshBuilder.TubeStation(0f, -0.848f, -0.055f, 0.062f, 0.044f, 0.26f, 0.14f, 0.08f),
          MeshBuilder.TubeStation(0f, -0.858f, -0.125f, 0.054f, 0.032f, 0.24f, 0.13f, 0.07f),
          MeshBuilder.TubeStation(0f, -0.865f, -0.155f, 0.034f, 0.022f, 0.22f, 0.12f, 0.07f),
        ),
      ringSegs = 16,
    )
    return mb.build()
  }

  /**
   * Sculpted coat sleeve, crisp cuff, anatomical hand & palette (L) or long-handled artist brush (R)
   * pivoting at shoulder (0, 0, 0). Extended naturally at slight elbow bend down toward -Y/-Z.
   */
  fun createWalkerArmMesh(isRight: Boolean): MeshData {
    val mb = MeshBuilder()
    val signX = if (isRight) 0.01f else -0.01f
    mb.addSculptedTube(
      stations =
        listOf(
          MeshBuilder.TubeStation(0f, 0.01f, 0.00f, 0.072f, 0.070f, 0.14f, 0.32f, 0.28f),
          MeshBuilder.TubeStation(signX, -0.14f, -0.015f, 0.062f, 0.060f, 0.14f, 0.32f, 0.28f),
          MeshBuilder.TubeStation(signX, -0.28f, -0.038f, 0.055f, 0.054f, 0.13f, 0.30f, 0.27f),
          MeshBuilder.TubeStation(0f, -0.45f, -0.115f, 0.046f, 0.046f, 0.13f, 0.30f, 0.27f),
          MeshBuilder.TubeStation(0f, -0.49f, -0.135f, 0.040f, 0.040f, 0.95f, 0.93f, 0.88f),
          MeshBuilder.TubeStation(0f, -0.54f, -0.165f, 0.036f, 0.030f, 0.88f, 0.64f, 0.48f),
          MeshBuilder.TubeStation(0f, -0.57f, -0.195f, 0.026f, 0.022f, 0.86f, 0.61f, 0.45f),
        ),
      ringSegs = 16,
    )
    if (isRight) {
      // Sculpted long-handled walnut oil-painting brush, brass ferrule & cadmium-yellow loaded tip pointing forward (-Z)
      mb.addSculptedTube(
        stations =
          listOf(
            MeshBuilder.TubeStation(0f, -0.535f, -0.11f, 0.011f, 0.011f, 0.44f, 0.25f, 0.11f),
            MeshBuilder.TubeStation(0f, -0.550f, -0.26f, 0.013f, 0.013f, 0.50f, 0.28f, 0.13f),
            MeshBuilder.TubeStation(0f, -0.562f, -0.42f, 0.015f, 0.015f, 0.88f, 0.72f, 0.24f),
            MeshBuilder.TubeStation(0f, -0.568f, -0.48f, 0.017f, 0.017f, 0.90f, 0.76f, 0.28f),
            MeshBuilder.TubeStation(0f, -0.574f, -0.55f, 0.022f, 0.022f, 0.99f, 0.82f, 0.16f),
            MeshBuilder.TubeStation(0f, -0.578f, -0.60f, 0.008f, 0.008f, 0.99f, 0.88f, 0.26f),
          ),
        ringSegs = 12,
      )
    } else {
      // Sculpted walnut artist's palette with vivid oil paint mounds
      addEllipsoid(mb, -0.02f, -0.555f, -0.21f, 0.135f, 0.016f, 0.175f, 16, 6, 0.56f, 0.34f, 0.16f)
      addEllipsoid(mb, -0.06f, -0.536f, -0.27f, 0.028f, 0.014f, 0.028f, 8, 6, 0.98f, 0.82f, 0.14f)
      addEllipsoid(mb, 0.02f, -0.536f, -0.31f, 0.026f, 0.014f, 0.026f, 8, 6, 0.16f, 0.44f, 0.90f)
      addEllipsoid(mb, -0.08f, -0.536f, -0.17f, 0.025f, 0.014f, 0.025f, 8, 6, 0.88f, 0.24f, 0.18f)
      addEllipsoid(mb, 0.04f, -0.536f, -0.20f, 0.024f, 0.014f, 0.024f, 8, 6, 0.24f, 0.70f, 0.38f)
    }
    return mb.build()
  }

  private fun createLicensePlateQuad(z: Float, cy: Float): MeshData {
    val mb = MeshBuilder()
    val w = 0.27f
    val h = 0.085f
    val i0 = mb.addVertex(-w, cy - h, z, 0f, 0f, 1f, 1f, 1f, 1f, 0f, 1f, 0f)
    val i1 = mb.addVertex(w, cy - h, z, 0f, 0f, 1f, 1f, 1f, 1f, 1f, 1f, 0f)
    val i2 = mb.addVertex(w, cy + h, z, 0f, 0f, 1f, 1f, 1f, 1f, 1f, 0f, 0f)
    val i3 = mb.addVertex(-w, cy + h, z, 0f, 0f, 1f, 1f, 1f, 1f, 0f, 0f, 0f)
    mb.addQuad(i0, i1, i2, i3)
    return mb.build()
  }

  /** Solid 3D spoked wheel with sculpted rubber torus sidewalls, whitewall ring, brake disc, chrome rim & radial spokes */
  private fun createSpokedWheel(whitewall: Boolean, radius: Float): MeshData {
    val mb = MeshBuilder()
    val tireW = if (whitewall) 0.25f else 0.24f

    // 1. Plump sculpted rubber tire casing + crisp outer tread band + shoulder tread blocks
    mb.addTorusX(
      cx = 0f,
      cy = 0f,
      cz = 0f,
      majorR = radius * 0.76f,
      minorR = radius * 0.23f,
      majorSegs = 28,
      minorSegs = 12,
      r = 0.11f,
      g = 0.12f,
      b = 0.14f,
      scaleX = 1.42f,
      scaleR = 1.0f,
    )
    mb.addCylinderX(0f, 0f, 0f, radius * 0.995f, tireW * 0.66f, 28, 0.095f, 0.105f, 0.12f)
    // Solid inner rubber sidewall core closing the tire interior completely
    mb.addCylinderX(0f, 0f, 0f, radius * 0.78f, tireW * 0.92f, 24, 0.13f, 0.14f, 0.16f)

    // 2. Classic creamy whitewall ring on outer & inner tire shoulders when enabled
    if (whitewall) {
      for (side in floatArrayOf(-1f, 1f)) {
        mb.addTorusX(
          cx = side * tireW * 0.37f,
          cy = 0f,
          cz = 0f,
          majorR = radius * 0.66f,
          minorR = radius * 0.072f,
          majorSegs = 24,
          minorSegs = 8,
          r = 0.95f,
          g = 0.93f,
          b = 0.86f,
          scaleX = 0.45f,
          scaleR = 1.0f,
        )
      }
    }

    // 3. Dark wheel barrel + steel ventilated brake disc + painted brake caliper
    mb.addCylinderX(0f, 0f, 0f, radius * 0.56f, tireW * 0.80f, 22, 0.17f, 0.18f, 0.21f)
    mb.addCylinderX(0f, 0f, 0f, radius * 0.41f, tireW * 0.58f, 20, 0.56f, 0.58f, 0.62f)
    mb.addBox(0f, radius * 0.25f, -radius * 0.22f, tireW * 0.45f, radius * 0.18f, radius * 0.22f, 0.78f, 0.15f, 0.12f)

    // 4. Polished chrome outer rim lips on both wheel faces
    for (side in floatArrayOf(-1f, 1f)) {
      mb.addTorusX(
        cx = side * tireW * 0.42f,
        cy = 0f,
        cz = 0f,
        majorR = radius * 0.545f,
        minorR = 0.022f,
        majorSegs = 24,
        minorSegs = 8,
        r = 0.88f,
        g = 0.90f,
        b = 0.93f,
        scaleX = 0.85f,
        scaleR = 1.0f,
      )
    }

    // 5. 10 radial slender chrome wire spokes on both outer faces + domed chrome knock-off hubcap
    val spokeCount = 10
    val rInner = radius * 0.18f
    val rOuter = radius * 0.54f
    for (side in floatArrayOf(-1f, 1f)) {
      val faceX = side * tireW * 0.40f
      for (i in 0 until spokeCount) {
        val a = (i.toFloat() / spokeCount) * (2f * PI.toFloat())
        addRadialSpoke(mb, faceX, a, rInner, rOuter, 0.024f, 0.015f, 0.88f, 0.90f, 0.94f)
      }
      // Chrome center hub + knock-off wingnut
      mb.addCylinderX(side * tireW * 0.41f, 0f, 0f, radius * 0.20f, 0.042f, 16, 0.91f, 0.92f, 0.95f)
      mb.addCylinderX(side * tireW * 0.47f, 0f, 0f, radius * 0.095f, 0.036f, 12, 0.84f, 0.86f, 0.90f)
    }
    return mb.build()
  }

  private fun addRadialSpoke(
    mb: MeshBuilder,
    cx: Float,
    angle: Float,
    r0: Float,
    r1: Float,
    thickX: Float,
    halfW: Float,
    r: Float,
    g: Float,
    b: Float,
  ) {
    val ca = cos(angle)
    val sa = sin(angle)
    val py = -sa * halfW
    val pz = ca * halfW
    val hx = thickX * 0.5f

    val p0 = floatArrayOf(r0 * ca - py, r0 * sa - pz)
    val p1 = floatArrayOf(r1 * ca - py, r1 * sa - pz)
    val p2 = floatArrayOf(r1 * ca + py, r1 * sa + pz)
    val p3 = floatArrayOf(r0 * ca + py, r0 * sa + pz)

    val f0 = mb.addVertex(cx + hx, p0[0], p0[1], 1f, 0f, 0f, r, g, b)
    val f1 = mb.addVertex(cx + hx, p1[0], p1[1], 1f, 0f, 0f, r, g, b)
    val f2 = mb.addVertex(cx + hx, p2[0], p2[1], 1f, 0f, 0f, r, g, b)
    val f3 = mb.addVertex(cx + hx, p3[0], p3[1], 1f, 0f, 0f, r, g, b)
    mb.addQuad(f0, f3, f2, f1)

    val b0 = mb.addVertex(cx - hx, p0[0], p0[1], -1f, 0f, 0f, r, g, b)
    val b1 = mb.addVertex(cx - hx, p1[0], p1[1], -1f, 0f, 0f, r, g, b)
    val b2 = mb.addVertex(cx - hx, p2[0], p2[1], -1f, 0f, 0f, r, g, b)
    val b3 = mb.addVertex(cx - hx, p3[0], p3[1], -1f, 0f, 0f, r, g, b)
    mb.addQuad(b0, b1, b2, b3)
  }
}
