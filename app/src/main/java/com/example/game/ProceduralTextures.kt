package com.example.game

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Movie
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.opengl.GLES30
import android.opengl.GLUtils
import com.example.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

data class PrebuiltBitmaps(
  val sky: Bitmap,
  val grass: Bitmap,
  val dirt: Bitmap,
  val atlas: Bitmap,
  val impastoNormal: Bitmap,
  val plate: Bitmap,
  val driverAtlas: Bitmap?,
)

object ProceduralTextures {

  fun buildAllBitmaps(resources: Resources? = null): PrebuiltBitmaps =
    PrebuiltBitmaps(
      sky = safeBitmap(Color.rgb(24, 62, 126)) { createStarrySkyBitmap() },
      grass = safeBitmap(Color.rgb(68, 102, 34)) { createGrassBitmap() },
      dirt = safeBitmap(Color.rgb(142, 118, 82)) { createDirtRoadBitmap() },
      atlas = safeBitmap(Color.TRANSPARENT) { createFoliageAtlasBitmap() },
      impastoNormal = safeBitmap(Color.rgb(128, 128, 255)) { createImpastoNormalBitmap() },
      plate = safeBitmap(Color.rgb(240, 236, 224)) { createLicensePlateBitmap() },
      driverAtlas = resources?.let { createDriverGifAtlasBitmap(it) },
    )

  private inline fun safeBitmap(fallbackColor: Int, block: () -> Bitmap): Bitmap =
    try {
      block()
    } catch (_: Throwable) {
      Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888).apply { eraseColor(fallbackColor) }
    }

  /**
   * Decodes the bundled Van Gogh animated driver GIF into a high-resolution 4x4 sprite-sheet atlas (1024x1280)
   * so the 3D cockpit and walker portrait renders crisply in sync with the HUD GIF badge.
   */
  @Suppress("DEPRECATION")
  fun createDriverGifAtlasBitmap(resources: Resources): Bitmap? {
    return try {
      val stream = resources.openRawResource(R.raw.van_gogh_driver)
      val movie = stream.use { Movie.decodeStream(it) } ?: return null
      val tileW = 256
      val tileH = 320
      val cols = 4
      val rows = 4
      val atlas = Bitmap.createBitmap(tileW * cols, tileH * rows, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(atlas)
      val mw = movie.width().coerceAtLeast(1)
      val mh = movie.height().coerceAtLeast(1)
      val dur = movie.duration().coerceAtLeast(1000)

      val tileBmp = Bitmap.createBitmap(mw, mh, Bitmap.Config.ARGB_8888)
      val tileCanvas = Canvas(tileBmp)
      val dstRect = RectF()
      val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

      for (idx in 0 until (cols * rows)) {
        val tMs = ((idx.toFloat() / (cols * rows)) * dur).toInt()
        movie.setTime(tMs)
        // Warm amber-sienna base so portrait edge feathering never shows a cold dark box
        tileCanvas.drawColor(Color.rgb(208, 152, 108))
        movie.draw(tileCanvas, 0f, 0f)
        val col = idx % cols
        val row = idx / cols
        dstRect.set(
          (col * tileW).toFloat(),
          (row * tileH).toFloat(),
          ((col + 1) * tileW).toFloat(),
          ((row + 1) * tileH).toFloat(),
        )
        canvas.drawBitmap(tileBmp, null, dstRect, paint)
      }
      tileBmp.recycle()
      atlas
    } catch (_: Throwable) {
      null
    }
  }

  /**
   * Synthesize a seamless 512x512 tangent-space impasto brushstroke normal map
   * with broad palette-knife ridges and fine bristle grooves for real tactile paint relief.
   */
  fun createImpastoNormalBitmap(): Bitmap {
    val size = 512
    val heightBmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(heightBmp)
    canvas.drawColor(Color.rgb(128, 128, 128))
    val rng = Random(8821)
    val paint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
      }

    // Broad palette-knife & thick brush strokes
    for (i in 0 until 1350) {
      val x = rng.nextFloat() * size
      val y = rng.nextFloat() * size
      val ang = 0.25f + (rng.nextFloat() - 0.5f) * 0.85f
      val len = 18f + rng.nextFloat() * 38f
      val dx = cos(ang) * len
      val dy = sin(ang) * len
      val ridge = 148 + rng.nextInt(104)
      val groove = 22 + rng.nextInt(54)
      val pad = 56f
      val oxMin = if (x < pad || x + dx < pad) -1 else 0
      val oxMax = if (x > size - pad || x + dx > size - pad) 1 else 0
      val oyMin = if (y < pad || y + dy < pad) -1 else 0
      val oyMax = if (y > size - pad || y + dy > size - pad) 1 else 0
      val grooveCol = Color.argb(120, groove, groove, groove)
      val grooveWidth = 7.5f + rng.nextFloat() * 6.5f
      val ridgeCol = Color.argb(170, ridge, ridge, ridge)
      val ridgeWidth = 4.2f + rng.nextFloat() * 4.2f
      for (ox in oxMin..oxMax) {
        for (oy in oyMin..oyMax) {
          val bx = x + ox * size
          val by = y + oy * size
          paint.strokeWidth = grooveWidth
          paint.color = grooveCol
          canvas.drawLine(bx, by + 2.0f, bx + dx, by + dy + 2.0f, paint)
          paint.strokeWidth = ridgeWidth
          paint.color = ridgeCol
          canvas.drawLine(bx, by, bx + dx, by + dy, paint)
        }
      }
    }

    // Fine directional bristle tracks inside oil ridges
    for (i in 0 until 950) {
      val x = rng.nextFloat() * size
      val y = rng.nextFloat() * size
      val ang = 0.25f + (rng.nextFloat() - 0.5f) * 0.6f
      val len = 10f + rng.nextFloat() * 18f
      val dx = cos(ang) * len
      val dy = sin(ang) * len
      val shade = if (i % 2 == 0) 215 else 55
      paint.strokeWidth = 1.4f + rng.nextFloat() * 1.4f
      paint.color = Color.argb(95, shade, shade, shade)
      canvas.drawLine(x, y, x + dx, y + dy, paint)
    }

    val pixels = IntArray(size * size)
    heightBmp.getPixels(pixels, 0, size, 0, 0, size, size)
    heightBmp.recycle()

    val normPixels = IntArray(size * size)
    val strength = 3.2f
    val inv255 = 1f / 255f
    for (y in 0 until size) {
      val ym = (y - 1 + size) and (size - 1)
      val yp = (y + 1) and (size - 1)
      val rowOff = y * size
      val rowM = ym * size
      val rowP = yp * size
      for (x in 0 until size) {
        val xm = (x - 1 + size) and (size - 1)
        val xp = (x + 1) and (size - 1)
        val hl = ((pixels[rowOff + xm] shr 16) and 0xFF) * inv255
        val hr = ((pixels[rowOff + xp] shr 16) and 0xFF) * inv255
        val hu = ((pixels[rowM + x] shr 16) and 0xFF) * inv255
        val hd = ((pixels[rowP + x] shr 16) and 0xFF) * inv255

        val nx = (hl - hr) * strength
        val ny = (hu - hd) * strength
        val nz = 1.0f
        val invLen = 1f / sqrt(nx * nx + ny * ny + nz * nz)
        val r = (((nx * invLen) * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255)
        val g = (((ny * invLen) * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255)
        val b = (((nz * invLen) * 0.5f + 0.5f) * 255f).toInt().coerceIn(0, 255)
        normPixels[rowOff + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
      }
    }
    val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    out.setPixels(normPixels, 0, size, 0, 0, size, size)
    return out
  }

  fun createStarrySkyBitmap(): Bitmap {
    val w = 1536
    val h = 384
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    bgPaint.shader =
      LinearGradient(
        0f,
        0f,
        0f,
        h.toFloat(),
        intArrayOf(
          Color.rgb(16, 40, 92),
          Color.rgb(28, 72, 138),
          Color.rgb(54, 118, 176),
          Color.rgb(138, 188, 218),
          Color.rgb(218, 224, 198),
        ),
        floatArrayOf(0f, 0.32f, 0.64f, 0.88f, 1.0f),
        Shader.TileMode.CLAMP,
      )
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

    val rng = Random(42071)
    val strokePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
      }

    val skyPalette =
      intArrayOf(
        Color.rgb(18, 48, 108),
        Color.rgb(30, 74, 146),
        Color.rgb(46, 112, 178),
        Color.rgb(86, 156, 204),
        Color.rgb(142, 198, 220),
        Color.rgb(214, 226, 196),
        Color.rgb(22, 62, 126),
      )

    for (band in 0 until 420) {
      val sx = rng.nextFloat() * w
      val sy = rng.nextFloat() * h * 0.94f
      val len = 42f + rng.nextFloat() * 105f
      val amp = 7f + rng.nextFloat() * 18f
      val freq = 0.018f + rng.nextFloat() * 0.025f
      val phase = rng.nextFloat() * 6.28f
      val col = skyPalette[rng.nextInt(skyPalette.size)]
      strokePaint.color =
        Color.argb(135 + rng.nextInt(95), Color.red(col), Color.green(col), Color.blue(col))
      strokePaint.strokeWidth = 3.0f + rng.nextFloat() * 5.2f

      fun drawWaveAt(offsetX: Float) {
        val path = Path()
        val steps = 7
        for (s in 0..steps) {
          val t = s / steps.toFloat()
          val px = offsetX + sx + t * len
          val py = sy + sin(px * freq + phase) * amp + cos(sy * 0.045f) * 5f
          if (s == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        canvas.drawPath(path, strokePaint)
      }
      drawWaveAt(0f)
      if (sx + len > w) drawWaveAt(-w.toFloat())
      if (sx < 120f) drawWaveAt(w.toFloat())
    }

    data class Swirl(val cx: Float, val cy: Float, val maxR: Float, val turns: Float)
    val swirls =
      listOf(
        Swirl(w * 0.34f, h * 0.44f, 118f, 2.9f),
        Swirl(w * 0.77f, h * 0.39f, 92f, 2.4f),
      )
    val swirlColors =
      intArrayOf(
        Color.rgb(232, 240, 228),
        Color.rgb(162, 212, 232),
        Color.rgb(72, 146, 206),
        Color.rgb(28, 72, 142),
        Color.rgb(206, 230, 236),
      )
    for (sw in swirls) {
      for (arm in 0 until 38) {
        val baseAngle = arm * 0.42f + rng.nextFloat() * 0.25f
        val rStart = 10f + rng.nextFloat() * 20f
        val rEnd = sw.maxR * (0.68f + rng.nextFloat() * 0.42f)
        val c = swirlColors[arm % swirlColors.size]
        strokePaint.color = Color.argb(190, Color.red(c), Color.green(c), Color.blue(c))
        strokePaint.strokeWidth = 3.6f + rng.nextFloat() * 4.8f
        val path = Path()
        val segs = 12
        for (i in 0..segs) {
          val f = i / segs.toFloat()
          val r = rStart + (rEnd - rStart) * f
          val ang = baseAngle + f * sw.turns * 2f
          val px = sw.cx + cos(ang) * r * 1.48f
          val py = sw.cy + sin(ang) * r * 0.86f
          if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        canvas.drawPath(path, strokePaint)
      }
    }

    data class Celestial(val cx: Float, val cy: Float, val r: Float, val isSun: Boolean)
    val bodies =
      listOf(
        Celestial(w * 0.56f, h * 0.41f, 80f, true),
        Celestial(w * 0.24f, h * 0.54f, 40f, false),
        Celestial(w * 0.43f, h * 0.46f, 44f, false),
        Celestial(w * 0.13f, h * 0.34f, 34f, false),
        Celestial(w * 0.68f, h * 0.25f, 33f, false),
        Celestial(w * 0.88f, h * 0.51f, 42f, false),
        Celestial(w * 0.05f, h * 0.49f, 32f, false),
      )

    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    for (b in bodies) {
      fun drawBodyAt(ox: Float) {
        val gx = ox + b.cx
        val gy = b.cy
        glowPaint.shader =
          RadialGradient(
            gx,
            gy,
            b.r * 1.38f,
            intArrayOf(
              Color.argb(250, 255, 248, 184),
              Color.argb(225, 255, 214, 54),
              Color.argb(135, 246, 174, 32),
              Color.argb(0, 246, 174, 32),
            ),
            floatArrayOf(0f, 0.34f, 0.68f, 1f),
            Shader.TileMode.CLAMP,
          )
        canvas.drawCircle(gx, gy, b.r * 1.38f, glowPaint)

        val ringCount = if (b.isSun) 6 else 4
        for (ring in 1..ringCount) {
          val rad = b.r * (ring / (ringCount + 0.5f))
          val dashes = 10 + ring * 5
          for (d in 0 until dashes) {
            val a0 = (d.toFloat() / dashes) * (2f * PI.toFloat()) + rng.nextFloat() * 0.14f
            val a1 = a0 + (0.28f + rng.nextFloat() * 0.26f)
            strokePaint.color =
              if (ring <= 2) Color.argb(240, 255, 248, 172)
              else Color.argb(210, 248, 198, 38)
            strokePaint.strokeWidth = if (b.isSun) 4.6f else 3.4f
            val path = Path()
            for (k in 0..4) {
              val ang = a0 + (a1 - a0) * (k / 4f)
              val px = gx + cos(ang) * rad * 1.18f
              val py = gy + sin(ang) * rad
              if (k == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            canvas.drawPath(path, strokePaint)
          }
        }
      }
      drawBodyAt(0f)
      if (b.cx + b.r * 1.4f > w) drawBodyAt(-w.toFloat())
      if (b.cx - b.r * 1.4f < 0f) drawBodyAt(w.toFloat())
    }

    return bmp
  }

  fun createGrassBitmap(): Bitmap {
    val size = 512
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(Color.rgb(68, 102, 34))
    val rng = Random(5102)
    val paint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
      }
    val palette =
      intArrayOf(
        Color.rgb(44, 72, 20),
        Color.rgb(64, 98, 30),
        Color.rgb(88, 124, 38),
        Color.rgb(118, 148, 48),
        Color.rgb(52, 84, 24),
        Color.rgb(138, 152, 52),
      )
    for (i in 0 until 2100) {
      val x = rng.nextFloat() * size
      val y = rng.nextFloat() * size
      val ang = -0.35f + (rng.nextFloat() - 0.5f) * 0.85f
      val len = 14f + rng.nextFloat() * 28f
      val dx = cos(ang) * len
      val dy = sin(ang) * len
      val col = palette[rng.nextInt(palette.size)]
      paint.color = Color.argb(155, Color.red(col), Color.green(col), Color.blue(col))
      paint.strokeWidth = 2.8f + rng.nextFloat() * 4.5f
      val pad = 46f
      val oxMin = if (x < pad || x + dx < pad) -1 else 0
      val oxMax = if (x > size - pad || x + dx > size - pad) 1 else 0
      val oyMin = if (y < pad || y + dy < pad) -1 else 0
      val oyMax = if (y > size - pad || y + dy > size - pad) 1 else 0
      for (ox in oxMin..oxMax) {
        for (oy in oyMin..oyMax) {
          canvas.drawLine(x + ox * size, y + oy * size, x + ox * size + dx, y + oy * size + dy, paint)
        }
      }
    }
    val speckPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    for (i in 0 until 450) {
      val sx = rng.nextFloat() * size
      val sy = rng.nextFloat() * size
      speckPaint.color = Color.argb(90, 42, 62, 18)
      canvas.drawCircle(sx, sy, 1.5f + rng.nextFloat() * 2.5f, speckPaint)
    }
    return bmp
  }

  fun createDirtRoadBitmap(): Bitmap {
    val size = 512
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(Color.rgb(142, 118, 82))
    val rng = Random(7741)
    val paint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
      }
    val palette =
      intArrayOf(
        Color.rgb(104, 82, 54),
        Color.rgb(128, 106, 72),
        Color.rgb(160, 136, 96),
        Color.rgb(180, 158, 116),
        Color.rgb(92, 72, 48),
      )
    for (i in 0 until 1700) {
      val x = rng.nextFloat() * size
      val y = rng.nextFloat() * size
      val dx = (rng.nextFloat() - 0.5f) * 20f
      val dy = 12f + rng.nextFloat() * 28f
      val col = palette[rng.nextInt(palette.size)]
      paint.color = Color.argb(145, Color.red(col), Color.green(col), Color.blue(col))
      paint.strokeWidth = 2.4f + rng.nextFloat() * 4.8f
      val pad = 44f
      val oxMin = if (x < pad || x + dx < pad) -1 else 0
      val oxMax = if (x > size - pad || x + dx > size - pad) 1 else 0
      val oyMin = if (y < pad || y + dy < pad) -1 else 0
      val oyMax = if (y > size - pad || y + dy > size - pad) 1 else 0
      for (ox in oxMin..oxMax) {
        for (oy in oyMin..oyMax) {
          canvas.drawLine(x + ox * size, y + oy * size, x + ox * size + dx, y + oy * size + dy, paint)
        }
      }
    }
    val pebblePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    for (i in 0 until 520) {
      val px = rng.nextFloat() * size
      val py = rng.nextFloat() * size
      val r = 1.6f + rng.nextFloat() * 3.4f
      val shade = 88 + rng.nextInt(78)
      pebblePaint.color = Color.argb(165, shade + 14, shade + 2, shade - 18)
      canvas.drawCircle(px, py, r, pebblePaint)
    }
    return bmp
  }

  fun createFoliageAtlasBitmap(): Bitmap {
    val size = 512
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
    val rng = Random(3091)

    val cx = 256f
    val cy = 128f
    val petalPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val veinPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
      }

    fun drawPetalRing(count: Int, angleOffset: Float, rInner: Float, rOuter: Float, widthScale: Float, bright: Boolean) {
      for (i in 0 until count) {
        val a = angleOffset + (i.toFloat() / count) * (2f * PI.toFloat()) + (rng.nextFloat() - 0.5f) * 0.04f
        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(a * 180f / PI.toFloat())
        val pw = (16f + rng.nextFloat() * 3f) * widthScale
        val p =
          Path().apply {
            moveTo(rInner, -pw * 0.45f)
            quadTo((rInner + rOuter) * 0.5f, -pw, rOuter, 0f)
            quadTo((rInner + rOuter) * 0.5f, pw, rInner, pw * 0.45f)
            close()
          }
        val baseC = if (bright) Color.rgb(218, 138, 12) else Color.rgb(192, 108, 10)
        val midC = if (bright) Color.rgb(252, 204, 28) else Color.rgb(242, 178, 18)
        val tipC = if (bright) Color.rgb(255, 232, 86) else Color.rgb(252, 214, 52)
        petalPaint.shader =
          LinearGradient(rInner, 0f, rOuter, 0f, intArrayOf(baseC, midC, tipC), floatArrayOf(0f, 0.52f, 1f), Shader.TileMode.CLAMP)
        canvas.drawPath(p, petalPaint)

        veinPaint.color = Color.argb(90, 170, 95, 8)
        veinPaint.strokeWidth = 1.6f
        canvas.drawLine(rInner + 4f, 0f, rOuter - 10f, 0f, veinPaint)
        canvas.restore()
      }
    }

    drawPetalRing(20, 0f, 44f, 122f, 1.05f, bright = false)
    drawPetalRing(20, PI.toFloat() / 20f, 42f, 114f, 0.92f, bright = true)

    val discPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    discPaint.shader =
      RadialGradient(
        cx,
        cy,
        56f,
        intArrayOf(
          Color.rgb(42, 22, 10),
          Color.rgb(66, 36, 14),
          Color.rgb(122, 74, 22),
          Color.rgb(208, 144, 26),
        ),
        floatArrayOf(0f, 0.58f, 0.84f, 1f),
        Shader.TileMode.CLAMP,
      )
    canvas.drawCircle(cx, cy, 55f, discPaint)

    val seedPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val goldenAngle = 2.3999632f
    for (k in 0 until 130) {
      val r = 4.2f * sqrt(k.toFloat())
      if (r > 51f) break
      val theta = k * goldenAngle
      val sx = cx + cos(theta) * r
      val sy = cy + sin(theta) * r
      seedPaint.color =
        when {
          r > 41f -> Color.argb(215, 228, 166, 36)
          r > 30f -> Color.argb(190, 98, 56, 18)
          else -> Color.argb(195, 34, 17, 7)
        }
      canvas.drawCircle(sx, sy, if (r > 38f) 2.6f else 2.2f, seedPaint)
    }

    val leafCx = 85f
    val leafTop = 276f
    val leafBot = 496f
    val leafPath =
      Path().apply {
        moveTo(leafCx, leafTop)
        cubicTo(leafCx + 68f, leafTop + 48f, leafCx + 76f, leafBot - 44f, leafCx, leafBot)
        cubicTo(leafCx - 76f, leafBot - 44f, leafCx - 68f, leafTop + 48f, leafCx, leafTop)
        close()
      }
    val leafPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    leafPaint.shader =
      LinearGradient(
        leafCx,
        leafTop,
        leafCx,
        leafBot,
        intArrayOf(Color.rgb(86, 144, 42), Color.rgb(58, 108, 28), Color.rgb(42, 82, 20)),
        floatArrayOf(0f, 0.55f, 1f),
        Shader.TileMode.CLAMP,
      )
    canvas.drawPath(leafPath, leafPaint)
    veinPaint.color = Color.argb(165, 134, 178, 72)
    veinPaint.strokeWidth = 3.2f
    canvas.drawLine(leafCx, leafTop + 14f, leafCx, leafBot - 8f, veinPaint)
    veinPaint.strokeWidth = 1.9f
    for (v in 0 until 4) {
      val vy = leafTop + 54f + v * 38f
      canvas.drawLine(leafCx, vy, leafCx + 42f - v * 4f, vy - 24f, veinPaint)
      canvas.drawLine(leafCx, vy, leafCx - 42f + v * 4f, vy - 24f, veinPaint)
    }

    val cyCx = 256f
    val cyPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
      }
    val cyColors =
      intArrayOf(
        Color.rgb(24, 52, 24),
        Color.rgb(34, 68, 30),
        Color.rgb(46, 86, 38),
        Color.rgb(58, 98, 44),
        Color.rgb(20, 44, 20),
      )
    for (i in 0 until 150) {
      val t = rng.nextFloat()
      val yBase = 498f - t * 222f
      val halfW = (1f - t * 0.72f) * 64f
      val x0 = cyCx + (rng.nextFloat() - 0.5f) * halfW * 0.55f
      val side = if (rng.nextBoolean()) 1f else -1f
      val x1 = x0 + side * (16f + rng.nextFloat() * halfW * 0.7f)
      val y1 = yBase - (24f + rng.nextFloat() * 34f)
      val c = cyColors[rng.nextInt(cyColors.size)]
      cyPaint.color = Color.argb(235, Color.red(c), Color.green(c), Color.blue(c))
      cyPaint.strokeWidth = 4.5f + rng.nextFloat() * 5.0f
      val path = Path()
      path.moveTo(x0, yBase)
      path.quadTo((x0 + x1) * 0.5f + side * 6f, (yBase + y1) * 0.5f, x1, y1)
      canvas.drawPath(path, cyPaint)
    }

    val grCx = 427f
    for (i in 0 until 24) {
      val frac = (i / 23f) - 0.5f
      val x0 = grCx + frac * 54f
      val y0 = 504f
      val lean = frac * 98f + (rng.nextFloat() - 0.5f) * 26f
      val tipY = 290f + rng.nextFloat() * 88f
      val gPath =
        Path().apply {
          moveTo(x0 - 5f, y0)
          quadTo(x0 + lean * 0.35f, (y0 + tipY) * 0.5f, x0 + lean, tipY)
          quadTo(x0 + lean * 0.45f + 5f, (y0 + tipY) * 0.5f, x0 + 5f, y0)
          close()
        }
      val gShade = rng.nextInt(3)
      leafPaint.shader =
        LinearGradient(
          x0,
          y0,
          x0 + lean,
          tipY,
          intArrayOf(
            Color.rgb(36 + gShade * 8, 66 + gShade * 10, 18),
            Color.rgb(86 + gShade * 16, 128 + gShade * 14, 34),
            Color.rgb(138 + gShade * 12, 168 + gShade * 10, 48),
          ),
          floatArrayOf(0f, 0.55f, 1f),
          Shader.TileMode.CLAMP,
        )
      canvas.drawPath(gPath, leafPaint)
    }

    return bmp
  }

  fun createLicensePlateBitmap(): Bitmap {
    val w = 256
    val h = 96
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val bg = Paint(Paint.ANTI_ALIAS_FLAG)
    bg.shader =
      LinearGradient(
        0f,
        0f,
        0f,
        h.toFloat(),
        intArrayOf(Color.rgb(248, 244, 232), Color.rgb(228, 222, 206)),
        null,
        Shader.TileMode.CLAMP,
      )
    canvas.drawRoundRect(RectF(2f, 2f, w - 2f, h - 2f), 10f, 10f, bg)
    val border =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(38, 42, 48)
        style = Paint.Style.STROKE
        strokeWidth = 6f
      }
    canvas.drawRoundRect(RectF(6f, 6f, w - 6f, h - 6f), 8f, 8f, border)
    val textPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(28, 32, 38)
        textSize = 48f
        isFakeBoldText = true
        letterSpacing = 0.08f
        textAlign = Paint.Align.CENTER
      }
    val fm = textPaint.fontMetrics
    val cy = h * 0.5f - (fm.ascent + fm.descent) * 0.5f
    canvas.drawText("SUNNY", w * 0.5f, cy, textPaint)
    return bmp
  }

  fun loadPaintingBitmap(
    resources: Resources,
    key: String,
    maxSize: Int = 1024,
  ): Bitmap? {
    return runCatching {
      val optsBounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
      resources.assets.open("paintings/$key.jpg").use {
        android.graphics.BitmapFactory.decodeStream(it, null, optsBounds)
      }
      var sample = 1
      val maxDim = maxOf(optsBounds.outWidth, optsBounds.outHeight)
      while (maxDim / sample > maxSize) {
        sample *= 2
      }
      val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
      resources.assets.open("paintings/$key.jpg").use {
        android.graphics.BitmapFactory.decodeStream(it, null, opts)
      }
    }.getOrNull()
  }

  fun uploadTexture(
    bmp: Bitmap,
    wrapRepeatX: Boolean = false,
    wrapRepeatY: Boolean = false,
  ): Int {
    if (bmp.isRecycled) return 0
    val ids = IntArray(1)
    GLES30.glGenTextures(1, ids, 0)
    val id = ids[0]
    GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, id)
    GLES30.glTexParameteri(
      GLES30.GL_TEXTURE_2D,
      GLES30.GL_TEXTURE_MIN_FILTER,
      GLES30.GL_LINEAR_MIPMAP_LINEAR,
    )
    GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
    GLES30.glTexParameteri(
      GLES30.GL_TEXTURE_2D,
      GLES30.GL_TEXTURE_WRAP_S,
      if (wrapRepeatX) GLES30.GL_REPEAT else GLES30.GL_CLAMP_TO_EDGE,
    )
    GLES30.glTexParameteri(
      GLES30.GL_TEXTURE_2D,
      GLES30.GL_TEXTURE_WRAP_T,
      if (wrapRepeatY) GLES30.GL_REPEAT else GLES30.GL_CLAMP_TO_EDGE,
    )
    GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bmp, 0)
    GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
    bmp.recycle()
    return id
  }
}
