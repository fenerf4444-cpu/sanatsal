package com.example.game

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Interleaved vertex layout:
 * [px, py, pz, nx, ny, nz, r, g, b, u, v, bend] (12 floats = 48 bytes)
 * u < 0: solid vertex color without atlas lookup.
 * u <= -1.5: crow flapping wing animation using bend.
 */
class MeshData(val vertices: FloatArray, val indices: ShortArray) {
  val indexCount: Int = indices.size

  fun toFloatBuffer(): FloatBuffer =
    ByteBuffer.allocateDirect(vertices.size * 4)
      .order(ByteOrder.nativeOrder())
      .asFloatBuffer()
      .put(vertices)
      .apply { position(0) }

  fun toShortBuffer(): ShortBuffer =
    ByteBuffer.allocateDirect(indices.size * 2)
      .order(ByteOrder.nativeOrder())
      .asShortBuffer()
      .put(indices)
      .apply { position(0) }
}

class MeshBuilder {
  private val verts = ArrayList<Float>(1024)
  private val inds = ArrayList<Short>(1024)

  fun addVertex(
    x: Float,
    y: Float,
    z: Float,
    nx: Float,
    ny: Float,
    nz: Float,
    r: Float,
    g: Float,
    b: Float,
    u: Float = -1f,
    v: Float = 0f,
    bend: Float = 0f,
  ): Int {
    val idx = verts.size / 12
    verts.add(x)
    verts.add(y)
    verts.add(z)
    verts.add(nx)
    verts.add(ny)
    verts.add(nz)
    verts.add(r)
    verts.add(g)
    verts.add(b)
    verts.add(u)
    verts.add(v)
    verts.add(bend)
    return idx
  }

  fun addTriangle(a: Int, b: Int, c: Int) {
    inds.add(a.toShort())
    inds.add(b.toShort())
    inds.add(c.toShort())
  }

  fun addQuad(a: Int, b: Int, c: Int, d: Int) {
    addTriangle(a, b, c)
    addTriangle(a, c, d)
  }

  fun addBox(
    cx: Float,
    cy: Float,
    cz: Float,
    sx: Float,
    sy: Float,
    sz: Float,
    r: Float,
    g: Float,
    b: Float,
    bendBottom: Float = 0f,
    bendTop: Float = 0f,
    topScaleX: Float = 1f,
    topScaleZ: Float = 1f,
    topSkewX: Float = 0f,
    topSkewZ: Float = 0f,
  ) {
    val hx = sx * 0.5f
    val hy = sy * 0.5f
    val hz = sz * 0.5f
    val thx = hx * topScaleX
    val thz = hz * topScaleZ

    fun face(
      p0: FloatArray,
      p1: FloatArray,
      p2: FloatArray,
      p3: FloatArray,
      nx: Float,
      ny: Float,
      nz: Float,
      b0: Float,
      b1: Float,
      b2: Float,
      b3: Float,
    ) {
      val i0 = addVertex(cx + p0[0], cy + p0[1], cz + p0[2], nx, ny, nz, r, g, b, -1f, 0f, b0)
      val i1 = addVertex(cx + p1[0], cy + p1[1], cz + p1[2], nx, ny, nz, r, g, b, -1f, 0f, b1)
      val i2 = addVertex(cx + p2[0], cy + p2[1], cz + p2[2], nx, ny, nz, r, g, b, -1f, 0f, b2)
      val i3 = addVertex(cx + p3[0], cy + p3[1], cz + p3[2], nx, ny, nz, r, g, b, -1f, 0f, b3)
      addQuad(i0, i1, i2, i3)
    }

    face(floatArrayOf(-hx, -hy, hz), floatArrayOf(hx, -hy, hz), floatArrayOf(thx + topSkewX, hy, thz + topSkewZ), floatArrayOf(-thx + topSkewX, hy, thz + topSkewZ), 0f, 0f, 1f, bendBottom, bendBottom, bendTop, bendTop)
    face(floatArrayOf(hx, -hy, -hz), floatArrayOf(-hx, -hy, -hz), floatArrayOf(-thx + topSkewX, hy, -thz + topSkewZ), floatArrayOf(thx + topSkewX, hy, -thz + topSkewZ), 0f, 0f, -1f, bendBottom, bendBottom, bendTop, bendTop)
    face(floatArrayOf(hx, -hy, hz), floatArrayOf(hx, -hy, -hz), floatArrayOf(thx + topSkewX, hy, -thz + topSkewZ), floatArrayOf(thx + topSkewX, hy, thz + topSkewZ), 1f, 0f, 0f, bendBottom, bendBottom, bendTop, bendTop)
    face(floatArrayOf(-hx, -hy, -hz), floatArrayOf(-hx, -hy, hz), floatArrayOf(-thx + topSkewX, hy, thz + topSkewZ), floatArrayOf(-thx + topSkewX, hy, -thz + topSkewZ), -1f, 0f, 0f, bendBottom, bendBottom, bendTop, bendTop)
    face(floatArrayOf(-thx + topSkewX, hy, thz + topSkewZ), floatArrayOf(thx + topSkewX, hy, thz + topSkewZ), floatArrayOf(thx + topSkewX, hy, -thz + topSkewZ), floatArrayOf(-thx + topSkewX, hy, -thz + topSkewZ), 0f, 1f, 0f, bendTop, bendTop, bendTop, bendTop)
    face(floatArrayOf(-hx, -hy, -hz), floatArrayOf(hx, -hy, -hz), floatArrayOf(hx, -hy, hz), floatArrayOf(-hx, -hy, hz), 0f, -1f, 0f, bendBottom, bendBottom, bendBottom, bendBottom)
  }

  fun addCylinder(
    cx: Float,
    cy: Float,
    cz: Float,
    rBottom: Float,
    rTop: Float,
    height: Float,
    segs: Int,
    r: Float,
    g: Float,
    b: Float,
    bendBottom: Float = 0f,
    bendTop: Float = 0f,
    capTop: Boolean = true,
    capBottom: Boolean = true,
    topSkewX: Float = 0f,
  ) {
    val y0 = cy - height * 0.5f
    val y1 = cy + height * 0.5f
    val slope = (rBottom - rTop) / height.coerceAtLeast(0.001f)
    val nLen = sqrt(1f + slope * slope)

    val ring0 = IntArray(segs + 1)
    val ring1 = IntArray(segs + 1)
    for (i in 0..segs) {
      val a = (i.toFloat() / segs) * (2f * PI.toFloat())
      val ca = cos(a)
      val sa = sin(a)
      val nx = ca / nLen
      val ny = slope / nLen
      val nz = sa / nLen
      ring0[i] = addVertex(cx + ca * rBottom, y0, cz + sa * rBottom, nx, ny, nz, r, g, b, -1f, 0f, bendBottom)
      ring1[i] = addVertex(cx + topSkewX + ca * rTop, y1, cz + sa * rTop, nx, ny, nz, r, g, b, -1f, 1f, bendTop)
    }
    for (i in 0 until segs) {
      addQuad(ring0[i], ring1[i], ring1[i + 1], ring0[i + 1])
    }

    if (capTop && rTop > 0.001f) {
      val center = addVertex(cx + topSkewX, y1, cz, 0f, 1f, 0f, r, g, b, -1f, 1f, bendTop)
      val topRing = IntArray(segs + 1)
      for (i in 0..segs) {
        val a = (i.toFloat() / segs) * (2f * PI.toFloat())
        topRing[i] = addVertex(cx + topSkewX + cos(a) * rTop, y1, cz + sin(a) * rTop, 0f, 1f, 0f, r, g, b, -1f, 1f, bendTop)
      }
      for (i in 0 until segs) addTriangle(center, topRing[i + 1], topRing[i])
    }
    if (capBottom && rBottom > 0.001f) {
      val center = addVertex(cx, y0, cz, 0f, -1f, 0f, r, g, b, -1f, 0f, bendBottom)
      val botRing = IntArray(segs + 1)
      for (i in 0..segs) {
        val a = (i.toFloat() / segs) * (2f * PI.toFloat())
        botRing[i] = addVertex(cx + cos(a) * rBottom, y0, cz + sin(a) * rBottom, 0f, -1f, 0f, r, g, b, -1f, 0f, bendBottom)
      }
      for (i in 0 until segs) addTriangle(center, botRing[i], botRing[i + 1])
    }
  }

  fun addCylinderX(
    cx: Float,
    cy: Float,
    cz: Float,
    radius: Float,
    width: Float,
    segs: Int,
    r: Float,
    g: Float,
    b: Float,
  ) {
    val x0 = cx - width * 0.5f
    val x1 = cx + width * 0.5f
    val ring0 = IntArray(segs + 1)
    val ring1 = IntArray(segs + 1)
    for (i in 0..segs) {
      val a = (i.toFloat() / segs) * (2f * PI.toFloat())
      val ca = cos(a)
      val sa = sin(a)
      ring0[i] = addVertex(x0, cy + ca * radius, cz + sa * radius, 0f, ca, sa, r, g, b, -1f)
      ring1[i] = addVertex(x1, cy + ca * radius, cz + sa * radius, 0f, ca, sa, r, g, b, -1f)
    }
    for (i in 0 until segs) addQuad(ring0[i], ring0[i + 1], ring1[i + 1], ring1[i])

    val c0 = addVertex(x0, cy, cz, -1f, 0f, 0f, r * 0.9f, g * 0.9f, b * 0.9f, -1f)
    val c1 = addVertex(x1, cy, cz, 1f, 0f, 0f, r * 0.9f, g * 0.9f, b * 0.9f, -1f)
    for (i in 0 until segs) {
      val a0 = (i.toFloat() / segs) * (2f * PI.toFloat())
      val a1 = ((i + 1).toFloat() / segs) * (2f * PI.toFloat())
      val p0 = addVertex(x0, cy + cos(a0) * radius, cz + sin(a0) * radius, -1f, 0f, 0f, r, g, b, -1f)
      val p1 = addVertex(x0, cy + cos(a1) * radius, cz + sin(a1) * radius, -1f, 0f, 0f, r, g, b, -1f)
      addTriangle(c0, p1, p0)
      val q0 = addVertex(x1, cy + cos(a0) * radius, cz + sin(a0) * radius, 1f, 0f, 0f, r, g, b, -1f)
      val q1 = addVertex(x1, cy + cos(a1) * radius, cz + sin(a1) * radius, 1f, 0f, 0f, r, g, b, -1f)
      addTriangle(c1, q0, q1)
    }
  }

  /** Outward-facing torus revolved around the X axis (sculpted tire sidewalls & chrome rim lips) */
  fun addTorusX(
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
    scaleX: Float = 1f,
    scaleR: Float = 1f,
  ) {
    val grid = Array(majorSegs + 1) { IntArray(minorSegs + 1) }
    for (i in 0..majorSegs) {
      val u = (i.toFloat() / majorSegs) * (2f * PI.toFloat())
      val cu = cos(u)
      val su = sin(u)
      for (j in 0..minorSegs) {
        val v = (j.toFloat() / minorSegs) * (2f * PI.toFloat())
        val cv = cos(v)
        val sv = sin(v)
        val radial = majorR + minorR * scaleR * cv
        val x = cx + minorR * scaleX * sv
        val y = cy + radial * cu
        val z = cz + radial * su
        var nx = sv / scaleX.coerceAtLeast(0.1f)
        var ny = (cv * cu) / scaleR.coerceAtLeast(0.1f)
        var nz = (cv * su) / scaleR.coerceAtLeast(0.1f)
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
        nx /= len; ny /= len; nz /= len
        grid[i][j] = addVertex(x, y, z, nx, ny, nz, r, g, b, -1f)
      }
    }
    for (i in 0 until majorSegs) {
      for (j in 0 until minorSegs) {
        addQuad(grid[i][j], grid[i + 1][j], grid[i + 1][j + 1], grid[i][j + 1])
      }
    }
  }

  /** Outward-facing torus in the XY plane facing the driver along Z (classic steering wheel rim) */
  fun addTorusZ(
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
  ) {
    val grid = Array(majorSegs + 1) { IntArray(minorSegs + 1) }
    for (i in 0..majorSegs) {
      val u = (i.toFloat() / majorSegs) * (2f * PI.toFloat())
      val cu = cos(u)
      val su = sin(u)
      for (j in 0..minorSegs) {
        val v = (j.toFloat() / minorSegs) * (2f * PI.toFloat())
        val cv = cos(v)
        val sv = sin(v)
        val radial = majorR + minorR * cv
        val x = cx + radial * cu
        val y = cy + radial * su
        val z = cz + minorR * sv
        var nx = cv * cu
        var ny = cv * su
        var nz = sv
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
        nx /= len; ny /= len; nz /= len
        grid[i][j] = addVertex(x, y, z, nx, ny, nz, r, g, b, -1f)
      }
    }
    for (i in 0 until majorSegs) {
      for (j in 0 until minorSegs) {
        addQuad(grid[i][j], grid[i + 1][j], grid[i + 1][j + 1], grid[i][j + 1])
      }
    }
  }

  /** Smooth sculpted 3D organic ellipsoid for painterly tree canopies, rocks, animal bodies & heads */
  fun addEllipsoid(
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
    tiltZ: Float = 0f,
    tiltX: Float = 0f,
    bend: Float = 0f,
  ) {
    val czTilt = cos(tiltZ)
    val szTilt = sin(tiltZ)
    val cxTilt = cos(tiltX)
    val sxTilt = sin(tiltX)
    val grid = Array(segsV + 1) { IntArray(segsU + 1) }
    for (iv in 0..segsV) {
      val phi = (iv.toFloat() / segsV) * PI.toFloat()
      val sp = sin(phi)
      val cp = cos(phi)
      for (iu in 0..segsU) {
        val theta = (iu.toFloat() / segsU) * (2f * PI.toFloat())
        val ct = cos(theta)
        val st = sin(theta)
        val lx = rx * sp * ct
        val ly = ry * cp
        val lz = rz * sp * st
        // Tilt around X then Z
        val y1 = ly * cxTilt - lz * sxTilt
        val z1 = ly * sxTilt + lz * cxTilt
        val x2 = lx * czTilt - y1 * szTilt
        val y2 = lx * szTilt + y1 * czTilt
        var nx = (sp * ct) / rx.coerceAtLeast(0.05f)
        var ny = cp / ry.coerceAtLeast(0.05f)
        var nz = (sp * st) / rz.coerceAtLeast(0.05f)
        val ny1 = ny * cxTilt - nz * sxTilt
        val nz1 = ny * sxTilt + nz * cxTilt
        val nx2 = nx * czTilt - ny1 * szTilt
        val ny2 = nx * szTilt + ny1 * cxTilt
        val len = sqrt(nx2 * nx2 + ny2 * ny2 + nz1 * nz1).coerceAtLeast(1e-5f)
        val shade = 0.90f + 0.14f * cp
        grid[iv][iu] = addVertex(
          cx + x2, cy + y2, cz + nz1 * 0f + z1,
          nx2 / len, ny2 / len, nz1 / len,
          (r * shade).coerceIn(0f, 1f), (g * shade).coerceIn(0f, 1f), (b * shade).coerceIn(0f, 1f),
          -1f, 0f, bend,
        )
      }
    }
    for (iv in 0 until segsV) {
      for (iu in 0 until segsU) {
        addQuad(grid[iv][iu], grid[iv + 1][iu], grid[iv + 1][iu + 1], grid[iv][iu + 1])
      }
    }
  }

  /** True curved semicircular stone masonry arch spanning X around (cx, cy, cz) with depth along Z */
  fun addArchVault(
    cx: Float,
    cy: Float,
    cz: Float,
    innerR: Float,
    outerR: Float,
    depthZ: Float,
    segs: Int,
    r: Float,
    g: Float,
    b: Float,
  ) {
    val hz = depthZ * 0.5f
    val inF = IntArray(segs + 1)
    val inB = IntArray(segs + 1)
    val outF = IntArray(segs + 1)
    val outB = IntArray(segs + 1)
    for (i in 0..segs) {
      val a = (i.toFloat() / segs) * PI.toFloat() // 0 (+X) -> PI (-X)
      val ca = cos(a)
      val sa = sin(a)
      val stoneJitter = if (i % 2 == 0) 1.04f else 0.94f
      val sr = (r * stoneJitter).coerceIn(0f, 1f)
      val sg = (g * stoneJitter).coerceIn(0f, 1f)
      val sb = (b * stoneJitter).coerceIn(0f, 1f)
      inF[i] = addVertex(cx + ca * innerR, cy + sa * innerR, cz + hz, -ca, -sa, 0.25f, sr * 0.85f, sg * 0.85f, sb * 0.85f)
      inB[i] = addVertex(cx + ca * innerR, cy + sa * innerR, cz - hz, -ca, -sa, -0.25f, sr * 0.85f, sg * 0.85f, sb * 0.85f)
      outF[i] = addVertex(cx + ca * outerR, cy + sa * outerR, cz + hz, ca, sa, 0.25f, sr, sg, sb)
      outB[i] = addVertex(cx + ca * outerR, cy + sa * outerR, cz - hz, ca, sa, -0.25f, sr, sg, sb)
    }
    for (i in 0 until segs) {
      // Front arch ring (+Z)
      addQuad(inF[i], outF[i], outF[i + 1], inF[i + 1])
      // Back arch ring (-Z)
      addQuad(inB[i + 1], outB[i + 1], outB[i], inB[i])
      // Inner vault soffit
      addQuad(inF[i], inF[i + 1], inB[i + 1], inB[i])
      // Outer arch extrados
      addQuad(outF[i + 1], outF[i], outB[i], outB[i + 1])
    }
  }

  /** Sculpted overhanging pitched gabled roof aligned with ridge along Z */
  fun addGabledRoof(
    cx: Float,
    baseY: Float,
    cz: Float,
    widthX: Float,
    peakH: Float,
    lengthZ: Float,
    overhangX: Float,
    overhangZ: Float,
    r: Float,
    g: Float,
    b: Float,
    skewX: Float = 0f,
  ) {
    val hx = widthX * 0.5f + overhangX
    val hz = lengthZ * 0.5f + overhangZ
    val rx = skewX
    val slopeLen = sqrt(hx * hx + peakH * peakH).coerceAtLeast(0.01f)
    val nLx = -peakH / slopeLen
    val nLy = hx / slopeLen
    val nRx = peakH / slopeLen
    val nRy = hx / slopeLen

    // Left roof slope
    val l0 = addVertex(cx - hx, baseY, cz + hz, nLx, nLy, 0f, r * 0.94f, g * 0.94f, b * 0.94f)
    val l1 = addVertex(cx + rx, baseY + peakH, cz + hz, nLx, nLy, 0f, r * 1.05f, g * 1.05f, b * 1.05f)
    val l2 = addVertex(cx + rx, baseY + peakH, cz - hz, nLx, nLy, 0f, r * 1.05f, g * 1.05f, b * 1.05f)
    val l3 = addVertex(cx - hx, baseY, cz - hz, nLx, nLy, 0f, r * 0.94f, g * 0.94f, b * 0.94f)
    addQuad(l0, l1, l2, l3)

    // Right roof slope
    val r0 = addVertex(cx + hx, baseY, cz - hz, nRx, nRy, 0f, r * 0.88f, g * 0.88f, b * 0.88f)
    val r1 = addVertex(cx + rx, baseY + peakH, cz - hz, nRx, nRy, 0f, r * 1.0f, g * 1.0f, b * 1.0f)
    val r2 = addVertex(cx + rx, baseY + peakH, cz + hz, nRx, nRy, 0f, r * 1.0f, g * 1.0f, b * 1.0f)
    val r3 = addVertex(cx + hx, baseY, cz + hz, nRx, nRy, 0f, r * 0.88f, g * 0.88f, b * 0.88f)
    addQuad(r0, r1, r2, r3)

    // Underside soffit + front/back gable triangles
    val u0 = addVertex(cx - hx, baseY, cz + hz, 0f, -1f, 0f, r * 0.55f, g * 0.55f, b * 0.55f)
    val u1 = addVertex(cx + hx, baseY, cz + hz, 0f, -1f, 0f, r * 0.55f, g * 0.55f, b * 0.55f)
    val u2 = addVertex(cx + hx, baseY, cz - hz, 0f, -1f, 0f, r * 0.55f, g * 0.55f, b * 0.55f)
    val u3 = addVertex(cx - hx, baseY, cz - hz, 0f, -1f, 0f, r * 0.55f, g * 0.55f, b * 0.55f)
    addQuad(u3, u2, u1, u0)

    val gfL = addVertex(cx - hx * 0.92f, baseY, cz + hz * 0.92f, 0f, 0f, 1f, r * 0.85f, g * 0.85f, b * 0.85f)
    val gfR = addVertex(cx + hx * 0.92f, baseY, cz + hz * 0.92f, 0f, 0f, 1f, r * 0.85f, g * 0.85f, b * 0.85f)
    val gfT = addVertex(cx + rx, baseY + peakH, cz + hz * 0.92f, 0f, 0f, 1f, r * 0.92f, g * 0.92f, b * 0.92f)
    addTriangle(gfL, gfR, gfT)

    val gbL = addVertex(cx - hx * 0.92f, baseY, cz - hz * 0.92f, 0f, 0f, -1f, r * 0.85f, g * 0.85f, b * 0.85f)
    val gbR = addVertex(cx + hx * 0.92f, baseY, cz - hz * 0.92f, 0f, 0f, -1f, r * 0.85f, g * 0.85f, b * 0.85f)
    val gbT = addVertex(cx + rx, baseY + peakH, cz - hz * 0.92f, 0f, 0f, -1f, r * 0.92f, g * 0.92f, b * 0.92f)
    addTriangle(gbR, gbL, gbT)
  }

  data class TubeStation(
    val x: Float,
    val y: Float,
    val z: Float,
    val rx: Float,
    val ry: Float,
    val r: Float,
    val g: Float,
    val b: Float,
    val crownLift: Float = 0f,
    val roundness: Float = 1.0f,
  )

  /** Smooth multi-station 3D lofted organic tube aligned along an arbitrary 3D spline chain. */
  fun addSculptedTube(
    stations: List<TubeStation>,
    ringSegs: Int = 24,
    capStart: Boolean = true,
    capEnd: Boolean = true,
  ) {
    if (stations.size < 2) return
    val n = stations.size
    val coords = Array(n) { Array(ringSegs + 1) { FloatArray(3) } }
    val tangents = Array(n) { FloatArray(3) }

    for (s in 0 until n) {
      val prev = stations[maxOf(0, s - 1)]
      val next = stations[minOf(n - 1, s + 1)]
      var tx = next.x - prev.x
      var ty = next.y - prev.y
      var tz = next.z - prev.z
      val len = sqrt(tx * tx + ty * ty + tz * tz).coerceAtLeast(1e-5f)
      tangents[s] = floatArrayOf(tx / len, ty / len, tz / len)
    }

    // Parallel-transport frame along the spline to prevent twists on curved cat tails/limbs
    var t0x = tangents[0][0]
    var t0y = tangents[0][1]
    var t0z = tangents[0][2]
    var ux = if (kotlin.math.abs(t0x) < 0.85f) 1f else 0f
    var uy = if (kotlin.math.abs(t0x) < 0.85f) 0f else 1f
    var uz = 0f
    val dot0 = ux * t0x + uy * t0y + uz * t0z
    ux -= dot0 * t0x; uy -= dot0 * t0y; uz -= dot0 * t0z
    val uLen0 = sqrt(ux * ux + uy * uy + uz * uz).coerceAtLeast(1e-5f)
    ux /= uLen0; uy /= uLen0; uz /= uLen0

    val ringVerts = Array(n) { IntArray(ringSegs + 1) }

    for (s in 0 until n) {
      val st = stations[s]
      val tx = tangents[s][0]
      val ty = tangents[s][1]
      val tz = tangents[s][2]
      // Re-orthogonalize u against current tangent
      val d = ux * tx + uy * ty + uz * tz
      ux -= d * tx; uy -= d * ty; uz -= d * tz
      val uL = sqrt(ux * ux + uy * uy + uz * uz).coerceAtLeast(1e-5f)
      ux /= uL; uy /= uL; uz /= uL
      // v = tangent x u
      val vx = ty * uz - tz * uy
      val vy = tz * ux - tx * uz
      val vz = tx * uy - ty * ux

      for (i in 0..ringSegs) {
        val theta = (i.toFloat() / ringSegs) * (2f * PI.toFloat())
        val ct = cos(theta)
        val stSin = sin(theta)
        val p = st.roundness
        val lx = kotlin.math.sign(ct) * kotlin.math.abs(ct).pow(p) * st.rx
        var ly = kotlin.math.sign(stSin) * kotlin.math.abs(stSin).pow(p) * st.ry
        if (stSin > 0f) ly += st.crownLift * stSin * stSin
        coords[s][i] = floatArrayOf(
          st.x + ux * lx + vx * ly,
          st.y + uy * lx + vy * ly,
          st.z + uz * lx + vz * ly,
        )
      }
    }

    for (s in 0 until n) {
      val st = stations[s]
      val prevS = maxOf(0, s - 1)
      val nextS = minOf(n - 1, s + 1)
      for (i in 0..ringSegs) {
        val p = coords[s][i]
        val prevI = if (i == 0) ringSegs - 1 else i - 1
        val nextI = if (i == ringSegs) 1 else i + 1
        val dux = coords[s][nextI][0] - coords[s][prevI][0]
        val duy = coords[s][nextI][1] - coords[s][prevI][1]
        val duz = coords[s][nextI][2] - coords[s][prevI][2]
        val dvx = coords[nextS][i][0] - coords[prevS][i][0]
        val dvy = coords[nextS][i][1] - coords[prevS][i][1]
        val dvz = coords[nextS][i][2] - coords[prevS][i][2]
        var nx = duy * dvz - duz * dvy
        var ny = duz * dvx - dux * dvz
        var nz = dux * dvy - duy * dvx
        val nLen = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
        nx /= nLen; ny /= nLen; nz /= nLen
        ringVerts[s][i] = addVertex(p[0], p[1], p[2], nx, ny, nz, st.r, st.g, st.b)
      }
    }

    for (s in 0 until n - 1) {
      for (i in 0 until ringSegs) {
        addQuad(ringVerts[s][i], ringVerts[s][i + 1], ringVerts[s + 1][i + 1], ringVerts[s + 1][i])
      }
    }

    if (capStart) {
      val f = stations.first()
      val t = tangents.first()
      val fc = addVertex(f.x, f.y, f.z, -t[0], -t[1], -t[2], f.r, f.g, f.b)
      for (i in 0 until ringSegs) {
        val p0 = coords[0][i]
        val p1 = coords[0][i + 1]
        val v0 = addVertex(p0[0], p0[1], p0[2], -t[0], -t[1], -t[2], f.r, f.g, f.b)
        val v1 = addVertex(p1[0], p1[1], p1[2], -t[0], -t[1], -t[2], f.r, f.g, f.b)
        addTriangle(fc, v1, v0)
      }
    }
    if (capEnd) {
      val b = stations.last()
      val t = tangents.last()
      val bc = addVertex(b.x, b.y, b.z, t[0], t[1], t[2], b.r, b.g, b.b)
      for (i in 0 until ringSegs) {
        val p0 = coords.last()[i]
        val p1 = coords.last()[i + 1]
        val v0 = addVertex(p0[0], p0[1], p0[2], t[0], t[1], t[2], b.r, b.g, b.b)
        val v1 = addVertex(p1[0], p1[1], p1[2], t[0], t[1], t[2], b.r, b.g, b.b)
        addTriangle(bc, v0, v1)
      }
    }
  }

  fun build(): MeshData = MeshData(verts.toFloatArray(), inds.toShortArray())
}

object WorldMeshes {

  fun createSkySphere(): MeshData {
    val mb = MeshBuilder()
    val segsW = 48
    val segsH = 20
    val radius = 280f
    val grid = Array(segsH + 1) { IntArray(segsW + 1) }
    for (iy in 0..segsH) {
      val v = iy.toFloat() / segsH
      val phi = v * PI.toFloat()
      val y = cos(phi) * radius
      val rRing = sin(phi) * radius
      for (ix in 0..segsW) {
        val u = ix.toFloat() / segsW
        val theta = u * 2f * PI.toFloat()
        val x = cos(theta) * rRing
        val z = sin(theta) * rRing
        grid[iy][ix] = mb.addVertex(x, y, z, -x / radius, -y / radius, -z / radius, 1f, 1f, 1f, u * 2f, v, 0f)
      }
    }
    for (iy in 0 until segsH) {
      for (ix in 0 until segsW) {
        mb.addQuad(grid[iy][ix], grid[iy][ix + 1], grid[iy + 1][ix + 1], grid[iy + 1][ix])
      }
    }
    return mb.build()
  }

  fun createSunflower(): MeshData {
    val mb = MeshBuilder()
    mb.addCylinder(0f, 0.48f, 0f, 0.055f, 0.042f, 0.96f, 5, 0.23f, 0.42f, 0.14f, 0.0f, 0.55f, false, false)
    mb.addCylinder(0f, 1.32f, 0.04f, 0.042f, 0.030f, 0.78f, 5, 0.28f, 0.48f, 0.16f, 0.55f, 1.0f, false, false)

    fun addLeafCard(side: Float, y: Float, zOff: Float, scale: Float, bendVal: Float) {
      val tipX = side * 0.44f * scale
      val tipY = y - 0.04f * scale
      val tipZ = zOff + 0.06f * scale
      val midX = side * 0.22f * scale
      val midY = y + 0.08f * scale
      val wZ = 0.16f * scale

      val base = mb.addVertex(0f, y, zOff, 0f, 0.85f, 0.45f, 1f, 1f, 1f, 0.165f, 0.96f, bendVal * 0.65f)
      val midL = mb.addVertex(midX, midY - 0.04f, zOff - wZ, 0f, 0.88f, 0.35f, 1f, 1f, 1f, 0.01f, 0.74f, bendVal * 0.9f)
      val midR = mb.addVertex(midX, midY - 0.04f, zOff + wZ, 0f, 0.88f, 0.35f, 1f, 1f, 1f, 0.32f, 0.74f, bendVal * 0.9f)
      val tip = mb.addVertex(tipX, tipY, tipZ, 0f, 0.82f, 0.48f, 1f, 1f, 1f, 0.165f, 0.54f, bendVal * 1.05f)
      mb.addTriangle(base, midL, tip)
      mb.addTriangle(base, tip, midR)
    }
    addLeafCard(1f, 0.55f, 0.02f, 1.08f, 0.38f)
    addLeafCard(-1f, 0.82f, -0.02f, 1.00f, 0.55f)
    addLeafCard(1f, 1.12f, 0.06f, 0.84f, 0.76f)

    val hy = 1.72f
    val hz = 0.08f
    val rHead = 0.62f
    val tilt = 0.34f
    val ct = cos(tilt)
    val st = sin(tilt)
    val centerU = 0.50f
    val centerV = 0.25f
    val uvR = 0.242f

    val cIdx = mb.addVertex(0f, hy + 0.08f * st, hz + 0.08f * ct, 0f, st, ct, 1f, 1f, 1f, centerU, centerV, 1f)
    val segs = 12
    val ring = IntArray(segs + 1)
    for (i in 0..segs) {
      val a = (i.toFloat() / segs) * (2f * PI.toFloat())
      val lx = cos(a) * rHead
      val ly = sin(a) * rHead
      val lz = -0.03f + 0.025f * sin(a * 4f)
      val wy = hy + ly * ct - lz * st
      val wz = hz + ly * st + lz * ct
      val u = centerU + cos(a) * uvR
      val v = centerV - sin(a) * uvR
      ring[i] = mb.addVertex(lx, wy, wz, cos(a) * 0.15f, st + sin(a) * 0.15f, ct, 1f, 1f, 1f, u, v, 1f)
    }
    for (i in 0 until segs) mb.addTriangle(cIdx, ring[i], ring[i + 1])

    return mb.build()
  }

  /**
   * Golden wheat stalk clump for Wheatfield with Crows landscape
   */
  fun createWheatClump(): MeshData {
    val mb = MeshBuilder()
    val stalks = 5
    for (i in 0 until stalks) {
      val ang = (i.toFloat() / stalks) * (2f * PI.toFloat())
      val ox = cos(ang) * 0.18f
      val oz = sin(ang) * 0.18f
      val leanX = cos(ang + 0.4f) * 0.16f
      val leanZ = sin(ang + 0.4f) * 0.16f
      val h = 1.05f + (i % 3) * 0.18f
      // Stalk + golden wheat ear head
      mb.addCylinder(ox, h * 0.4f, oz, 0.024f, 0.016f, h * 0.8f, 4, 0.78f, 0.62f, 0.20f, 0f, 0.65f, false, false, topSkewX = leanX * 0.5f)
      mb.addBox(ox + leanX * 0.65f, h * 0.88f, oz + leanZ * 0.65f, 0.09f, 0.34f, 0.09f, 0.96f, 0.77f, 0.24f, 0.65f, 1.0f, topScaleX = 0.45f, topScaleZ = 0.45f, topSkewX = leanX * 0.4f)
    }
    return mb.build()
  }

  /**
   * Van Gogh style wild cobalt-blue and violet irises with sword leaves (u = -1.25f preserves vertex hues)
   */
  fun createWildIrisClump(): MeshData {
    val mb = MeshBuilder()
    val uBot = -1.25f
    // Sword-shaped teal-emerald leaves
    for (i in 0 until 5) {
      val ang = (i.toFloat() / 5f) * (2f * PI.toFloat()) + 0.2f
      val ca = cos(ang)
      val sa = sin(ang)
      val tipX = ca * 0.42f
      val tipZ = sa * 0.42f
      val i0 = mb.addVertex(-sa * 0.06f, 0f, ca * 0.06f, ca * 0.3f, 0.9f, sa * 0.3f, 0.16f, 0.46f, 0.28f, uBot, 0f, 0.1f)
      val i1 = mb.addVertex(sa * 0.06f, 0f, -ca * 0.06f, ca * 0.3f, 0.9f, sa * 0.3f, 0.16f, 0.46f, 0.28f, uBot, 0f, 0.1f)
      val i2 = mb.addVertex(tipX, 0.78f + (i % 2) * 0.16f, tipZ, ca * 0.4f, 0.85f, sa * 0.4f, 0.26f, 0.62f, 0.34f, uBot, 1f, 0.8f)
      mb.addTriangle(i0, i1, i2)
    }
    // 3 Iris blooms (cobalt & lavender-violet petals + golden crest)
    for (k in 0 until 3) {
      val a = k * 2.1f + 0.3f
      val bx = cos(a) * 0.15f
      val bz = sin(a) * 0.15f
      val h = 0.88f + (k % 2) * 0.18f
      val sc = mb.addVertex(bx - 0.02f, 0.05f, bz, 0f, 0.8f, 0.6f, 0.20f, 0.50f, 0.26f, uBot, 0f, 0.1f)
      val sc2 = mb.addVertex(bx + 0.02f, 0.05f, bz, 0f, 0.8f, 0.6f, 0.20f, 0.50f, 0.26f, uBot, 0f, 0.1f)
      val st = mb.addVertex(bx, h, bz, 0f, 0.9f, 0.4f, 0.28f, 0.58f, 0.30f, uBot, 0.5f, 0.85f)
      mb.addTriangle(sc, sc2, st)

      val rColor = if (k == 1) 0.46f else 0.22f
      val gColor = if (k == 1) 0.26f else 0.34f
      val bColor = if (k == 1) 0.88f else 0.92f
      val center = mb.addVertex(bx, h + 0.10f, bz, 0f, 1f, 0f, 0.98f, 0.82f, 0.22f, uBot, 1f, 0.95f)
      for (p in 0 until 4) {
        val pa = p * (PI.toFloat() * 0.5f) + k * 0.4f
        val p1 = mb.addVertex(bx + cos(pa - 0.38f) * 0.17f, h - 0.02f, bz + sin(pa - 0.38f) * 0.17f, cos(pa), 0.7f, sin(pa), rColor, gColor, bColor, uBot, 1f, 1.0f)
        val p2 = mb.addVertex(bx + cos(pa + 0.38f) * 0.17f, h - 0.02f, bz + sin(pa + 0.38f) * 0.17f, cos(pa), 0.7f, sin(pa), rColor * 0.85f, gColor * 0.85f, bColor, uBot, 1f, 1.0f)
        mb.addTriangle(center, p1, p2)
      }
    }
    return mb.build()
  }

  /**
   * Fiery crimson, burnt-orange & ochre forest fern clump for Autumn Forest
   */
  fun createAutumnFernClump(): MeshData {
    val mb = MeshBuilder()
    val uBot = -1.25f
    val fronds = 7
    for (i in 0 until fronds) {
      val ang = (i.toFloat() / fronds) * (2f * PI.toFloat())
      val ca = cos(ang)
      val sa = sin(ang)
      val reach = 0.44f + (i % 2) * 0.12f
      val topY = 0.62f + (i % 3) * 0.14f
      val r = if (i % 3 == 0) 0.88f else if (i % 3 == 1) 0.96f else 0.74f
      val g = if (i % 3 == 0) 0.26f else if (i % 3 == 1) 0.56f else 0.18f
      val b = 0.10f
      val p0 = mb.addVertex(-sa * 0.05f, 0.02f, ca * 0.05f, 0f, 1f, 0f, r * 0.75f, g * 0.75f, b, uBot, 0f, 0.1f)
      val p1 = mb.addVertex(sa * 0.05f, 0.02f, -ca * 0.05f, 0f, 1f, 0f, r * 0.75f, g * 0.75f, b, uBot, 0f, 0.1f)
      val midL = mb.addVertex(ca * reach * 0.55f - sa * 0.16f, topY * 0.68f, sa * reach * 0.55f + ca * 0.16f, 0f, 0.9f, 0.3f, r, g, b, uBot, 0.5f, 0.6f)
      val midR = mb.addVertex(ca * reach * 0.55f + sa * 0.16f, topY * 0.68f, sa * reach * 0.55f - ca * 0.16f, 0f, 0.9f, 0.3f, r, g, b, uBot, 0.5f, 0.6f)
      val tip = mb.addVertex(ca * reach, topY * 0.78f, sa * reach, ca * 0.3f, 0.8f, sa * 0.3f, r * 1.05f, g * 1.1f, b, uBot, 1f, 0.95f)
      mb.addQuad(p0, p1, midR, midL)
      mb.addTriangle(midL, midR, tip)
    }
    return mb.build()
  }

  /**
   * Snow-dusted evergreen heather & alpine dwarf pine tuft for Winter & Mountain Pass chapters
   */
  fun createWinterShrubClump(): MeshData {
    val mb = MeshBuilder()
    val uBot = -1.25f
    for (i in 0 until 6) {
      val ang = (i.toFloat() / 6f) * (2f * PI.toFloat())
      val ca = cos(ang)
      val sa = sin(ang)
      val b0 = mb.addVertex(-sa * 0.07f, 0f, ca * 0.07f, 0f, 0.9f, 0.4f, 0.14f, 0.32f, 0.24f, uBot, 0f, 0.05f)
      val b1 = mb.addVertex(sa * 0.07f, 0f, -ca * 0.07f, 0f, 0.9f, 0.4f, 0.14f, 0.32f, 0.24f, uBot, 0f, 0.05f)
      val midL = mb.addVertex(ca * 0.20f - sa * 0.14f, 0.38f, sa * 0.20f + ca * 0.14f, 0f, 0.9f, 0.3f, 0.24f, 0.46f, 0.38f, uBot, 0.5f, 0.35f)
      val midR = mb.addVertex(ca * 0.20f + sa * 0.14f, 0.38f, sa * 0.20f - ca * 0.14f, 0f, 0.9f, 0.3f, 0.24f, 0.46f, 0.38f, uBot, 0.5f, 0.35f)
      val tip = mb.addVertex(ca * 0.30f, 0.64f + (i % 2) * 0.12f, sa * 0.30f, 0f, 1f, 0f, 0.90f, 0.95f, 1.0f, uBot, 1f, 0.65f)
      mb.addQuad(b0, b1, midR, midL)
      mb.addTriangle(midL, midR, tip)
    }
    return mb.build()
  }

  /**
   * Peaceful soaring sky-dove / meadow swallow (all vertices u = -2f so wingtips flap via bend)
   */
  fun createPeacefulBird(): MeshData {
    val mb = MeshBuilder()
    // Cream-white streamlined body & tail (-Z nose, +Z tail)
    val nose = mb.addVertex(0f, 0.02f, -0.24f, 0f, 0.6f, -0.8f, 0.98f, 0.97f, 0.92f, -2f, 0f, 0f)
    val midL = mb.addVertex(-0.07f, 0.02f, 0.02f, -0.6f, 0.8f, 0f, 0.95f, 0.94f, 0.88f, -2f, 0f, 0f)
    val midR = mb.addVertex(0.07f, 0.02f, 0.02f, 0.6f, 0.8f, 0f, 0.95f, 0.94f, 0.88f, -2f, 0f, 0f)
    val back = mb.addVertex(0f, 0.05f, 0.02f, 0f, 1f, 0f, 0.82f, 0.88f, 0.96f, -2f, 0f, 0f)
    val tailL = mb.addVertex(-0.09f, 0.04f, 0.24f, 0f, 1f, 0f, 0.24f, 0.44f, 0.78f, -2f, 0f, 0.15f)
    val tailR = mb.addVertex(0.09f, 0.04f, 0.24f, 0f, 1f, 0f, 0.24f, 0.44f, 0.78f, -2f, 0f, 0.15f)
    mb.addTriangle(nose, midL, back)
    mb.addTriangle(nose, back, midR)
    mb.addTriangle(midL, tailL, back)
    mb.addTriangle(back, tailL, tailR)
    mb.addTriangle(back, tailR, midR)

    // Left & Right sweeping dove wings with cobalt wingtips
    val cL = mb.addVertex(-0.04f, 0.03f, -0.09f, 0f, 1f, 0f, 0.98f, 0.97f, 0.92f, -2f, 0f, 0.0f)
    val bL = mb.addVertex(-0.04f, 0.02f, 0.11f, 0f, 1f, 0f, 0.92f, 0.94f, 0.98f, -2f, 0f, 0.0f)
    val tL = mb.addVertex(-0.62f, 0.11f, 0.06f, 0f, 1f, 0f, 0.28f, 0.54f, 0.92f, -2f, 0f, 1.0f)
    mb.addTriangle(cL, tL, bL)

    val cR = mb.addVertex(0.04f, 0.03f, -0.09f, 0f, 1f, 0f, 0.98f, 0.97f, 0.92f, -2f, 0f, 0.0f)
    val bR = mb.addVertex(0.04f, 0.02f, 0.11f, 0f, 1f, 0f, 0.92f, 0.94f, 0.98f, -2f, 0f, 0.0f)
    val tR = mb.addVertex(0.62f, 0.11f, 0.06f, 0f, 1f, 0f, 0.28f, 0.54f, 0.92f, -2f, 0f, 1.0f)
    mb.addTriangle(cR, bR, tR)
    return mb.build()
  }

  /**
   * Animated flapping black crow silhouette (u = -2f triggers wing flap in vertex shader)
   */
  fun createCrow(): MeshData {
    val mb = MeshBuilder()
    // Body
    mb.addBox(0f, 0f, 0f, 0.14f, 0.10f, 0.48f, 0.07f, 0.08f, 0.12f, 0f, 0f)
    // Left & Right Wings (bend = 1.0 at wingtips so they flap!)
    val cL = mb.addVertex(-0.06f, 0.02f, -0.10f, 0f, 1f, 0f, 0.08f, 0.09f, 0.13f, -2f, 0f, 0.0f)
    val bL = mb.addVertex(-0.06f, 0.01f, 0.14f, 0f, 1f, 0f, 0.08f, 0.09f, 0.13f, -2f, 0f, 0.0f)
    val tL = mb.addVertex(-0.72f, 0.12f, 0.05f, 0f, 1f, 0f, 0.11f, 0.12f, 0.17f, -2f, 0f, 1.0f)
    mb.addTriangle(cL, tL, bL)

    val cR = mb.addVertex(0.06f, 0.02f, -0.10f, 0f, 1f, 0f, 0.08f, 0.09f, 0.13f, -2f, 0f, 0.0f)
    val bR = mb.addVertex(0.06f, 0.01f, 0.14f, 0f, 1f, 0f, 0.08f, 0.09f, 0.13f, -2f, 0f, 0.0f)
    val tR = mb.addVertex(0.72f, 0.12f, 0.05f, 0f, 1f, 0f, 0.11f, 0.12f, 0.17f, -2f, 0f, 1.0f)
    mb.addTriangle(cR, bR, tR)
    return mb.build()
  }

  fun createCypress(): MeshData {
    val mb = MeshBuilder()
    mb.addCylinder(0f, 1.4f, 0f, 0.30f, 0.18f, 2.8f, 6, 0.28f, 0.18f, 0.10f, 0f, 0.10f)
    val tiers =
      listOf(
        Triple(0.0f, 4.6f, 2.5f),
        Triple(0.42f, 7.2f, 2.2f),
        Triple(0.84f, 9.5f, 1.6f),
      )
    val angles = floatArrayOf(0f, 0.78f, 1.57f, 2.36f)
    for ((tierIdx, t) in tiers.withIndex()) {
      val yBot = 1.4f + tierIdx * 2.5f
      val yTop = yBot + 4.4f - tierIdx * 0.4f
      val halfW = t.third * 0.65f
      val bBot = 0.15f + tierIdx * 0.25f
      val bTop = 0.45f + tierIdx * 0.30f
      for (a in angles) {
        val ang = a + tierIdx * 0.32f
        val ca = cos(ang)
        val sa = sin(ang)
        val i0 = mb.addVertex(-halfW * ca, yBot, -halfW * sa, -sa, 0.3f, ca, 1f, 1f, 1f, 0.345f, 0.98f, bBot)
        val i1 = mb.addVertex(halfW * ca, yBot, halfW * sa, -sa, 0.3f, ca, 1f, 1f, 1f, 0.655f, 0.98f, bBot)
        val i2 = mb.addVertex(halfW * ca, yTop, halfW * sa, -sa, 0.3f, ca, 1f, 1f, 1f, 0.655f, 0.51f, bTop)
        val i3 = mb.addVertex(-halfW * ca, yTop, -halfW * sa, -sa, 0.3f, ca, 1f, 1f, 1f, 0.345f, 0.51f, bTop)
        mb.addQuad(i0, i1, i2, i3)
      }
    }
    return mb.build()
  }

  fun createGrassTuft(): MeshData {
    val mb = MeshBuilder()
    val w = 0.52f
    val h = 0.62f
    val angles = floatArrayOf(0.2f, 1.77f)
    for (a in angles) {
      val ca = cos(a)
      val sa = sin(a)
      val i0 = mb.addVertex(-w * ca, 0f, -w * sa, -sa, 0.5f, ca, 1f, 1f, 1f, 0.675f, 0.99f, 0.0f)
      val i1 = mb.addVertex(w * ca, 0f, w * sa, -sa, 0.5f, ca, 1f, 1f, 1f, 0.99f, 0.99f, 0.0f)
      val i2 = mb.addVertex(w * ca, h, w * sa, -sa, 0.5f, ca, 1f, 1f, 1f, 0.99f, 0.53f, 0.72f)
      val i3 = mb.addVertex(-w * ca, h, -w * sa, -sa, 0.5f, ca, 1f, 1f, 1f, 0.675f, 0.53f, 0.72f)
      mb.addQuad(i0, i1, i2, i3)
    }
    return mb.build()
  }

  /**
   * Rustic Provençal dry-stone wall built from individual rounded fieldstone boulders (organic silhouettes)
   */
  fun createStoneWall(): MeshData {
    val mb = MeshBuilder()
    val stoneOffsets = floatArrayOf(-1.45f, -0.75f, -0.05f, 0.70f, 1.42f)
    for ((idx, sz) in stoneOffsets.withIndex()) {
      val shade = 0.86f + (idx % 3) * 0.08f
      mb.addEllipsoid(0.03f * (idx % 2 - 0.5f), 0.34f, sz, 0.38f, 0.36f, 0.46f, 8, 6, 0.56f * shade, 0.53f * shade, 0.46f * shade)
      mb.addEllipsoid(-0.04f * (idx % 2 - 0.5f), 0.76f, sz + 0.14f, 0.31f, 0.28f, 0.39f, 8, 5, 0.64f * shade, 0.60f * shade, 0.52f * shade)
    }
    // Mossy fieldstone top cap & side wildflower bush tuft
    mb.addEllipsoid(0.02f, 1.02f, -0.55f, 0.28f, 0.19f, 0.42f, 7, 5, 0.42f, 0.52f, 0.34f)
    mb.addEllipsoid(-0.02f, 1.00f, 0.85f, 0.27f, 0.18f, 0.38f, 7, 5, 0.46f, 0.54f, 0.36f)
    return mb.build()
  }

  /**
   * Painterly Provençal stone-and-plaster cottage with timber beams, overhanging gabled terracotta roof & flower boxes
   */
  fun createCottage(): MeshData {
    val mb = MeshBuilder()
    // Fieldstone plinth + warm ochre hand-troweled plaster walls
    mb.addBox(0f, 0.36f, 0f, 5.65f, 0.72f, 5.05f, 0.50f, 0.48f, 0.43f)
    mb.addBox(0f, 2.25f, 0f, 5.35f, 3.15f, 4.75f, 0.92f, 0.85f, 0.64f, topScaleX = 1.03f, topSkewX = 0.16f, topSkewZ = 0.06f)
    // Exposed timber corner posts & lintel beam
    for (cx in floatArrayOf(-2.65f, 2.65f)) {
      for (cz in floatArrayOf(-2.35f, 2.35f)) {
        mb.addCylinder(cx, 2.15f, cz, 0.14f, 0.13f, 3.55f, 6, 0.35f, 0.22f, 0.12f)
      }
    }
    // Overhanging pitched gabled terracotta roof + ridge tiles + crooked stone chimney
    mb.addGabledRoof(0.10f, 3.82f, 0.04f, 5.4f, 2.05f, 4.8f, 0.55f, 0.48f, 0.74f, 0.32f, 0.18f, skewX = -0.10f)
    mb.addCylinder(0f, 5.88f, 0.04f, 0.12f, 0.12f, 0.24f, 6, 0.62f, 0.24f, 0.14f)
    mb.addBox(1.48f, 5.25f, -1.1f, 0.64f, 1.75f, 0.64f, 0.58f, 0.28f, 0.18f, topSkewX = 0.08f)
    mb.addEllipsoid(1.54f, 6.45f, -1.1f, 0.42f, 0.28f, 0.38f, 7, 5, 0.82f, 0.86f, 0.92f)
    // Arched wooden front door, cobalt shutters & warm glowing lantern-lit windows with flower boxes
    mb.addBox(0f, 1.12f, 2.44f, 1.06f, 2.16f, 0.16f, 0.34f, 0.21f, 0.11f)
    mb.addEllipsoid(0f, 2.16f, 2.44f, 0.53f, 0.35f, 0.14f, 8, 5, 0.34f, 0.21f, 0.11f)
    for (wx in floatArrayOf(-1.50f, 1.50f)) {
      mb.addBox(wx, 2.24f, 2.44f, 0.86f, 0.96f, 0.14f, 1.0f, 0.84f, 0.28f)
      mb.addBox(wx - 0.54f, 2.24f, 2.45f, 0.20f, 0.96f, 0.10f, 0.18f, 0.42f, 0.74f)
      mb.addBox(wx + 0.54f, 2.24f, 2.45f, 0.20f, 0.96f, 0.10f, 0.18f, 0.42f, 0.74f)
      mb.addBox(wx, 1.66f, 2.52f, 0.96f, 0.20f, 0.24f, 0.36f, 0.22f, 0.12f)
      mb.addEllipsoid(wx, 1.84f, 2.56f, 0.46f, 0.16f, 0.18f, 7, 5, 0.88f, 0.28f, 0.34f)
    }
    mb.addBox(-1.45f, 2.24f, -2.42f, 0.86f, 0.96f, 0.14f, 1.0f, 0.84f, 0.28f)
    return mb.build()
  }

  fun createWindmillTower(): MeshData {
    val mb = MeshBuilder()
    mb.addCylinder(0f, 0.7f, 0f, 3.25f, 2.95f, 1.4f, 14, 0.54f, 0.51f, 0.46f)
    // Subtle subjective hand-built slight lean (topSkewX = 0.16f)
    mb.addCylinder(0f, 6.2f, 0f, 2.82f, 1.76f, 9.8f, 14, 0.87f, 0.85f, 0.79f, topSkewX = 0.16f)
    mb.addCylinder(0.06f, 3.8f, 0f, 2.98f, 2.98f, 0.30f, 14, 0.44f, 0.29f, 0.17f)
    mb.addCylinder(0.16f, 12.6f, 0f, 2.08f, 0.08f, 3.3f, 14, 0.25f, 0.29f, 0.35f, topSkewX = -0.10f)
    mb.addBox(0f, 1.3f, 2.86f, 1.0f, 2.0f, 0.3f, 0.36f, 0.23f, 0.13f)
    mb.addBox(0.08f, 6.6f, 2.25f, 0.65f, 0.9f, 0.25f, 0.98f, 0.82f, 0.34f)
    return mb.build()
  }

  fun createWindmillRotor(): MeshData {
    val mb = MeshBuilder()
    mb.addCylinder(0f, 0f, 0f, 0.36f, 0.36f, 0.65f, 10, 0.38f, 0.26f, 0.15f)
    for (i in 0 until 4) {
      val angle = i * (PI.toFloat() * 0.5f)
      val ca = cos(angle)
      val sa = sin(angle)
      fun rotBox(lx: Float, ly: Float, sx: Float, sy: Float, r: Float, g: Float, b: Float) {
        val hx = sx * 0.5f
        val hy = sy * 0.5f
        val hz = 0.04f
        val corners =
          arrayOf(
            floatArrayOf(lx - hx, ly - hy),
            floatArrayOf(lx + hx, ly - hy),
            floatArrayOf(lx + hx, ly + hy),
            floatArrayOf(lx - hx, ly + hy),
          )
        val front = corners.map { c -> mb.addVertex(c[0] * ca - c[1] * sa, c[0] * sa + c[1] * ca, hz, 0f, 0f, 1f, r, g, b, -1f) }
        val back = corners.map { c -> mb.addVertex(c[0] * ca - c[1] * sa, c[0] * sa + c[1] * ca, -hz, 0f, 0f, -1f, r * 0.85f, g * 0.85f, b * 0.85f, -1f) }
        mb.addQuad(front[0], front[1], front[2], front[3])
        mb.addQuad(back[3], back[2], back[1], back[0])
      }
      rotBox(0f, 3.0f, 0.18f, 5.8f, 0.42f, 0.29f, 0.17f)
      rotBox(0.54f, 3.4f, 0.86f, 4.6f, 0.86f, 0.83f, 0.72f)
    }
    return mb.build()
  }

  fun createBarn(isRed: Boolean): MeshData {
    val mb = MeshBuilder()
    val wr = if (isRed) 0.68f else 0.84f
    val wg = if (isRed) 0.19f else 0.65f
    val wb = if (isRed) 0.16f else 0.24f
    mb.addBox(0f, 0.25f, 0f, 7.8f, 0.5f, 6.4f, 0.48f, 0.46f, 0.42f)
    mb.addBox(0f, 2.4f, 0f, 7.6f, 4.4f, 6.2f, wr, wg, wb, topScaleX = 1.03f, topSkewX = 0.14f)
    mb.addBox(0.14f, 5.75f, 0f, 8.4f, 2.3f, 7.0f, 0.26f, 0.28f, 0.32f, topScaleX = 0.08f, topScaleZ = 0.96f, topSkewX = -0.10f)
    for (sz in floatArrayOf(3.15f, -3.15f)) {
      mb.addBox(0f, 1.55f, sz, 2.4f, 2.9f, 0.12f, 0.92f, 0.90f, 0.84f)
      mb.addBox(0.06f, 3.65f, sz, 1.1f, 0.9f, 0.12f, 0.98f, 0.84f, 0.36f)
    }
    return mb.build()
  }

  fun createTwinSilos(): MeshData {
    val mb = MeshBuilder()
    for (sx in floatArrayOf(-1.65f, 1.65f)) {
      mb.addCylinder(sx, 4.4f, 0f, 1.45f, 1.42f, 8.8f, 14, 0.76f, 0.77f, 0.78f, topSkewX = if (sx < 0f) 0.08f else -0.08f)
      mb.addCylinder(sx + (if (sx < 0f) 0.08f else -0.08f), 9.5f, 0f, 1.48f, 0.12f, 1.55f, 14, 0.56f, 0.59f, 0.64f)
    }
    mb.addBox(0f, 6.5f, 0f, 1.9f, 0.35f, 0.4f, 0.45f, 0.47f, 0.50f)
    return mb.build()
  }

  fun createHayBales(): MeshData {
    val mb = MeshBuilder()
    mb.addCylinderX(-0.75f, 0.65f, 0f, 0.65f, 1.25f, 14, 0.84f, 0.67f, 0.24f)
    mb.addCylinderX(0.75f, 0.65f, 0.15f, 0.65f, 1.25f, 14, 0.80f, 0.63f, 0.21f)
    mb.addCylinderX(0f, 1.72f, 0.05f, 0.62f, 1.25f, 14, 0.87f, 0.71f, 0.27f)
    return mb.build()
  }

  fun createPetalQuad(): MeshData {
    val mb = MeshBuilder()
    val i0 = mb.addVertex(-0.11f, 0f, -0.05f, 0f, 1f, 0f, 1.0f, 1.0f, 1.0f, -1f, 1f, 1f)
    val i1 = mb.addVertex(0.11f, 0f, -0.05f, 0f, 1f, 0f, 1.0f, 1.0f, 1.0f, -1f, 1f, 1f)
    val i2 = mb.addVertex(0.08f, 0f, 0.06f, 0f, 1f, 0f, 0.94f, 0.94f, 0.94f, -1f, 1f, 1f)
    val i3 = mb.addVertex(-0.08f, 0f, 0.06f, 0f, 1f, 0f, 0.94f, 0.94f, 0.94f, -1f, 1f, 1f)
    mb.addQuad(i0, i1, i2, i3)
    return mb.build()
  }

  /** Sculpted burled-walnut & stitched leather dashboard cowl + glowing ivory gauges for clip-free Cockpit camera */
  fun createCockpitDashboard(): MeshData {
    val mb = MeshBuilder()
    // Leather upper glare pad + rounded walnut instrument panel
    mb.addBox(0f, -0.06f, -0.48f, 1.48f, 0.08f, 0.34f, 0.14f, 0.10f, 0.08f, topScaleX = 0.94f)
    mb.addBox(0f, -0.19f, -0.43f, 1.44f, 0.22f, 0.24f, 0.42f, 0.22f, 0.10f, topScaleX = 0.96f)
    // Chrome gauge bezels & glowing cream speedometer / clock dials in front of driver (left side x = -0.22)
    mb.addTorusZ(-0.22f, -0.14f, -0.305f, 0.068f, 0.011f, 20, 8, 0.88f, 0.90f, 0.94f)
    mb.addCylinder(-0.22f, -0.14f, -0.312f, 0.062f, 0.062f, 0.018f, 18, 0.98f, 0.94f, 0.80f)
    mb.addTorusZ(-0.04f, -0.14f, -0.305f, 0.054f, 0.009f, 18, 8, 0.88f, 0.90f, 0.94f)
    mb.addCylinder(-0.04f, -0.14f, -0.312f, 0.048f, 0.048f, 0.018f, 16, 0.98f, 0.94f, 0.80f)
    // Golden brass clock & glovebox trim strip on right
    mb.addBox(0.28f, -0.16f, -0.305f, 0.36f, 0.028f, 0.02f, 0.88f, 0.72f, 0.26f)
    // Wide chrome side windshield corner posts far outside center sightline
    for (sx in floatArrayOf(-0.75f, 0.75f)) {
      mb.addCylinder(sx, 0.22f, -0.58f, 0.024f, 0.020f, 0.56f, 10, 0.86f, 0.88f, 0.92f, topSkewX = if (sx < 0f) 0.06f else -0.06f)
    }
    return mb.build()
  }

  /** Smoothly curved vintage car hood visible in front of the cockpit windshield (tinted by selected car paint) */
  fun createCockpitHood(): MeshData {
    val mb = MeshBuilder()
    // Central domed hood panel + left/right sculpted fender shoulders
    mb.addBox(0f, -0.22f, -1.04f, 0.92f, 0.14f, 0.92f, 0.96f, 0.96f, 0.96f, topScaleX = 0.88f, topScaleZ = 0.96f)
    mb.addBox(0f, -0.26f, -1.48f, 0.82f, 0.12f, 0.24f, 0.94f, 0.94f, 0.94f, topScaleX = 0.82f)
    for (sx in floatArrayOf(-0.56f, 0.56f)) {
      mb.addBox(sx, -0.21f, -1.06f, 0.32f, 0.16f, 0.88f, 0.96f, 0.96f, 0.96f, topScaleX = 0.84f)
    }
    // Bright chrome center bonnet rib visible down the nose
    mb.addBox(0f, -0.145f, -1.05f, 0.042f, 0.022f, 0.86f, 0.88f, 0.90f, 0.94f)
    return mb.build()
  }

  /** Classic wood-rim & 3-spoke banjo steering wheel centered at origin so turning rotates smoothly around Z */
  fun createCockpitSteeringWheel(): MeshData {
    val mb = MeshBuilder()
    // Outer varnished mahogany grip ring
    mb.addTorusZ(0f, 0f, 0f, 0.165f, 0.020f, 24, 10, 0.56f, 0.29f, 0.11f)
    // Chrome center horn ring & brass Van Gogh emblem boss
    mb.addTorusZ(0f, 0f, 0.008f, 0.048f, 0.007f, 16, 6, 0.88f, 0.90f, 0.94f)
    mb.addCylinder(0f, 0f, 0.010f, 0.042f, 0.036f, 0.022f, 14, 0.92f, 0.74f, 0.24f)
    // 3 classic steering spokes (bottom vertical, left, right)
    mb.addBox(0f, -0.095f, 0.002f, 0.024f, 0.115f, 0.014f, 0.86f, 0.88f, 0.92f)
    mb.addBox(-0.092f, 0.022f, 0.002f, 0.115f, 0.020f, 0.014f, 0.86f, 0.88f, 0.92f)
    mb.addBox(0.092f, 0.022f, 0.002f, 0.115f, 0.020f, 0.014f, 0.86f, 0.88f, 0.92f)
    return mb.build()
  }

  /** Tall golden-painted triumphal drive-through arch for FRAMES missions (~6m wide x ~6.5m tall) */
  fun createGoldenArchFrame(): MeshData {
    val mb = MeshBuilder()
    val pillarH = 4.6f
    for (sx in floatArrayOf(-3.1f, 3.1f)) {
      mb.addCylinder(sx, 0.35f, 0f, 0.52f, 0.44f, 0.70f, 12, 0.82f, 0.60f, 0.16f)
      mb.addCylinder(sx, pillarH * 0.5f + 0.35f, 0f, 0.32f, 0.28f, pillarH, 12, 0.98f, 0.82f, 0.22f)
      mb.addCylinder(sx, pillarH + 0.42f, 0f, 0.44f, 0.38f, 0.35f, 12, 1.0f, 0.88f, 0.32f)
    }
    // Sweeping semicircular painted arch spanning x = -3.1 .. +3.1 above pillar tops
    val segs = 14
    val rCenter = 3.1f
    val tubeR = 0.30f
    for (i in 0..segs) {
      val a0 = (i.toFloat() / segs) * PI.toFloat()
      val a1 = ((i + 1).toFloat() / segs) * PI.toFloat()
      if (i < segs) {
        val am = (a0 + a1) * 0.5f
        val ax = -cos(am) * rCenter
        val ay = pillarH + 0.45f + sin(am) * 2.1f
        val goldShade = if (i % 2 == 0) 0.99f else 0.92f
        mb.addBox(ax, ay, 0f, 0.88f, tubeR * 2.1f, 0.60f, goldShade, 0.80f, 0.18f)
      }
    }
    mb.addCylinder(0f, pillarH + 2.75f, 0f, 0.34f, 0.08f, 0.68f, 10, 1.0f, 0.92f, 0.42f)
    return mb.build()
  }

  /** Wooden artist tripod & brass viewfinder pedestal for PHOTO viewpoint missions */
  fun createPhotoSpotMarker(): MeshData {
    val mb = MeshBuilder()
    mb.addCylinder(-0.55f, 0.95f, 0.45f, 0.055f, 0.045f, 2.0f, 8, 0.48f, 0.28f, 0.14f, topSkewX = 0.48f)
    mb.addCylinder(0.55f, 0.95f, 0.45f, 0.055f, 0.045f, 2.0f, 8, 0.48f, 0.28f, 0.14f, topSkewX = -0.48f)
    mb.addCylinder(0f, 0.95f, -0.58f, 0.055f, 0.045f, 2.0f, 8, 0.46f, 0.26f, 0.12f)
    mb.addCylinder(0f, 1.95f, 0f, 0.24f, 0.24f, 0.14f, 12, 0.88f, 0.72f, 0.24f)
    // Vintage bellows brass-and-mahogany field camera on top
    mb.addBox(0f, 2.26f, 0.04f, 0.56f, 0.46f, 0.54f, 0.36f, 0.18f, 0.09f)
    mb.addCylinder(0f, 2.26f, -0.32f, 0.16f, 0.18f, 0.26f, 12, 0.90f, 0.74f, 0.26f)
    mb.addCylinder(0f, 2.26f, -0.46f, 0.12f, 0.12f, 0.05f, 12, 0.22f, 0.56f, 0.86f)
    // Floating golden viewfinder halo ring
    mb.addTorusX(0f, 3.05f, 0f, 0.62f, 0.06f, 18, 8, 0.48f, 0.82f, 1.0f, scaleX = 0.25f)
    return mb.build()
  }

  /** Warm kraft-paper painter's parcel & canvas bundle tied with twine for DELIVER missions */
  fun createDeliveryParcel(): MeshData {
    val mb = MeshBuilder()
    mb.addBox(0f, 0.46f, 0f, 0.96f, 0.64f, 0.82f, 0.86f, 0.68f, 0.42f)
    mb.addBox(0f, 0.46f, 0f, 1.00f, 0.68f, 0.14f, 0.78f, 0.22f, 0.18f)
    mb.addBox(0f, 0.46f, 0f, 0.14f, 0.68f, 0.86f, 0.78f, 0.22f, 0.18f)
    mb.addCylinder(0f, 0.86f, 0f, 0.16f, 0.14f, 0.22f, 10, 0.98f, 0.84f, 0.24f)
    return mb.build()
  }
}
