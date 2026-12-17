package com.example.game

import android.opengl.GLES30
import android.util.Log

class ShaderProgram(vertexSrc: String, fragmentSrc: String) {
  val programId: Int

  init {
    val vs = compileShader(GLES30.GL_VERTEX_SHADER, vertexSrc)
    val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, fragmentSrc)
    programId = GLES30.glCreateProgram()
    GLES30.glAttachShader(programId, vs)
    GLES30.glAttachShader(programId, fs)
    GLES30.glLinkProgram(programId)
    val linkStatus = IntArray(1)
    GLES30.glGetProgramiv(programId, GLES30.GL_LINK_STATUS, linkStatus, 0)
    if (linkStatus[0] == 0) {
      val log = GLES30.glGetProgramInfoLog(programId)
      Log.e("ShaderProgram", "Link error: $log")
      GLES30.glDeleteProgram(programId)
      throw IllegalStateException("Shader link error: $log")
    }
    GLES30.glDeleteShader(vs)
    GLES30.glDeleteShader(fs)
  }

  fun use() = GLES30.glUseProgram(programId)

  fun loc(name: String): Int = GLES30.glGetUniformLocation(programId, name)

  private fun compileShader(type: Int, src: String): Int {
    val shader = GLES30.glCreateShader(type)
    GLES30.glShaderSource(shader, src)
    GLES30.glCompileShader(shader)
    val status = IntArray(1)
    GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, status, 0)
    if (status[0] == 0) {
      val log = GLES30.glGetShaderInfoLog(shader)
      Log.e("ShaderProgram", "Compile error ($type): $log")
      GLES30.glDeleteShader(shader)
      throw IllegalStateException("Shader compile error: $log")
    }
    return shader
  }
}

object Shaders {

  private const val COMMON_FOG_AND_NOISE = """
    float hash12(vec2 p) {
      vec3 p3 = fract(vec3(p.xyx) * 0.1031);
      p3 += dot(p3, p3.yzx + 33.33);
      return fract((p3.x + p3.y) * p3.z);
    }

    float vnoise(vec2 p) {
      vec2 i = floor(p);
      vec2 f = fract(p);
      vec2 u = f * f * (3.0 - 2.0 * f);
      return mix(
        mix(hash12(i), hash12(i + vec2(1.0, 0.0)), u.x),
        mix(hash12(i + vec2(0.0, 1.0)), hash12(i + vec2(1.0, 1.0)), u.x),
        u.y
      );
    }

    float fbm(vec2 p) {
      float v = 0.0;
      float a = 0.5;
      for (int i = 0; i < 3; i++) {
        v += a * vnoise(p);
        p *= 2.04;
        a *= 0.5;
      }
      return v;
    }

    vec3 sampleSkyEnv(sampler2D skyTex, vec3 dir, float animShift) {
      vec3 d = normalize(dir);
      float az = atan(d.z, d.x);
      float u = az / 6.2831853 + 0.5 + animShift;
      float v = clamp(1.0 - (d.y + 0.08) / 0.86, 0.02, 0.98);
      return texture(skyTex, vec2(u * 2.0, v)).rgb;
    }

    vec3 applyChapterPerspective(vec3 color, float dist, float rain, float mist, vec3 fogBase, float isNight) {
      float nearWarm = 1.0 - smoothstep(8.0, 34.0, dist);
      vec3 warmLift = mix(vec3(1.07, 1.01, 0.91), vec3(1.03, 0.99, 0.94), isNight);
      color *= mix(vec3(1.0), warmLift, nearWarm * (1.0 - 0.55 * rain) * (1.0 - 0.35 * mist));

      vec3 stormFog = mix(vec3(0.32, 0.39, 0.48), vec3(0.08, 0.12, 0.24), isNight);
      vec3 fogCol = mix(fogBase, stormFog, rain * 0.72);
      fogCol = mix(fogCol, vec3(0.84, 0.89, 0.93), mist * 0.48 * (1.0 - isNight * 0.65));
      float coolShift = smoothstep(32.0, 130.0, dist);
      color = mix(color, mix(color, fogCol * 0.88, 0.42), coolShift * 0.45);

      float density = mix(0.0062, 0.0112, rain) + mist * 0.0135;
      float f = 1.0 - exp(-pow(dist * density, 1.55));
      return mix(color, fogCol, clamp(f, 0.0, 1.0));
    }

    vec3 applySketchAndPaintRestore(
      vec3 col,
      vec2 worldXZ,
      vec4 zones[4],
      int zoneCount,
      vec4 wave,
      float time
    ) {
      float colorAmount = 1.0;
      for (int i = 0; i < 4; i++) {
        if (i >= zoneCount) break;
        float prog = clamp(zones[i].w, 0.0, 1.0);
        if (prog >= 0.999) continue;
        float edgeNoise = (fbm(worldXZ * 0.18 + vec2(float(i) * 3.1, 1.7)) - 0.5) * 4.4;
        float d = length(worldXZ - zones[i].xy) + edgeNoise;
        float rawGray = 1.0 - smoothstep(zones[i].z * 0.72, zones[i].z * 1.06, d);
        colorAmount = min(colorAmount, mix(1.0 - rawGray, 1.0, prog));
      }
      if (colorAmount < 0.999) {
        float luma = dot(col, vec3(0.299, 0.587, 0.114));
        float hatch = 0.92 + 0.08 * sin((worldXZ.x + worldXZ.y) * 5.2 + fbm(worldXZ * 0.9) * 2.5);
        vec3 charcoal = mix(vec3(0.30, 0.28, 0.25), vec3(0.84, 0.80, 0.72), clamp(luma * hatch, 0.0, 1.0));
        col = mix(charcoal, col, colorAmount);
      }
      if (wave.w > 0.01) {
        float wd = length(worldXZ - wave.xy);
        float waveFront = exp(-pow((wd - wave.z) / 2.6, 2.0)) * wave.w;
        vec3 brushGlow = mix(vec3(0.24, 0.62, 1.0), vec3(1.0, 0.85, 0.28), 0.5 + 0.5 * sin(wd * 1.4 - time * 8.0));
        col += brushGlow * waveFront * 1.15;
        float trailBoost = smoothstep(wave.z + 2.0, max(0.0, wave.z - 8.0), wd) * wave.w * 0.22;
        float lum = dot(col, vec3(0.299, 0.587, 0.114));
        col = mix(vec3(lum), col, 1.0 + trailBoost);
      }
      return col;
    }

    vec3 filmicToneMap(vec3 x) {
      x *= 1.08;
      return clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);
    }
  """

  val SKY_VS = """
    #version 300 es
    layout(location = 0) in vec3 aPos;
    uniform mat4 uViewProj;
    uniform vec3 uCamPos;
    out vec3 vDir;
    void main() {
      vDir = normalize(aPos);
      gl_Position = uViewProj * vec4(uCamPos + aPos, 1.0);
    }
  """.trimIndent()

  val SKY_FS = """
    #version 300 es
    precision highp float;
    in vec3 vDir;
    uniform sampler2D uSkyTex;
    uniform sampler2D uPaintTex;
    uniform float uPaintHor;
    uniform float uPaintGlow;
    uniform float uTime;
    uniform float uRain;
    uniform float uStarry;
    uniform float uSunset;
    uniform float uMountain;
    uniform float uMist;
    uniform float uSnow;
    uniform float uPaintBurst;
    uniform float uSunsetTint;
    uniform vec3 uHorizon;
    uniform vec3 uZenith;
    uniform vec3 uSunDir;
    uniform vec3 uSunColor;
    out vec4 fragColor;
    $COMMON_FOG_AND_NOISE

    // Flow-aligned Van Gogh impasto brushstroke layer across the entire sky dome
    vec4 vanGoghBrushBand(vec2 p, float angleOffset, float scaleX, float scaleY) {
      float c = cos(angleOffset), s = sin(angleOffset);
      vec2 rp = vec2(p.x * c - p.y * s, p.x * s + p.y * c);
      rp.y += sin(rp.x * 1.45) * 0.52;
      vec2 sc = rp * vec2(scaleX, scaleY);
      vec2 cell = floor(sc);
      vec2 f = fract(sc) - 0.5;
      float rnd = hash12(cell);
      vec2 centerShift = vec2((fract(rnd * 17.3) - 0.5) * 0.28, (fract(rnd * 29.1) - 0.5) * 0.24);
      vec2 dp = f - centerShift;
      float dab = smoothstep(0.49, 0.12, abs(dp.y) * 1.15 + abs(dp.x) * 0.42);
      float bristle = 0.85 + 0.15 * sin(dp.y * 26.0 + rnd * 19.0);
      float bevel = smoothstep(0.48, 0.0, dp.y + 0.12) - smoothstep(0.48, 0.0, -dp.y + 0.12);
      return vec4(dab * bristle, rnd, bevel, 1.0);
    }

    void main() {
      vec3 d = normalize(vDir);
      float az = atan(d.z, d.x);

      // Sample the real Van Gogh painting along the sky horizon band (360-degree mirrored seam wrap)
      float uRaw = az / 6.2831853 + 0.5;
      float uPing = 1.0 - abs(fract(uRaw * 2.0) * 2.0 - 1.0);
      float bandTop = clamp(uPaintHor + 0.08, 0.25, 0.92);
      float vPaint = clamp((1.0 - clamp(d.y / 0.52, 0.0, 1.0)) * bandTop, 0.02, 0.96);
      vec3 realPaintingRgb = texture(uPaintTex, vec2(uPing, vPaint)).rgb;

      vec3 paintedDay = sampleSkyEnv(uSkyTex, d, uTime * 0.0018);
      vec3 gradSky = mix(uHorizon, uZenith, pow(clamp(d.y, 0.0, 1.0), 0.54));
      vec3 sky = mix(gradSky, paintedDay * mix(vec3(0.95), uZenith * 1.38 + 0.22, 0.36), 0.34);
      float paintMask = smoothstep(-0.04, 0.09, d.y) * (1.0 - smoothstep(0.32, 0.62, d.y));
      sky = mix(sky, realPaintingRgb * (0.86 + 0.34 * uPaintGlow), paintMask * 0.64);

      vec3 sunN = normalize(uSunDir);
      float s = max(dot(d, sunN), 0.0);
      float horizonRibbon = pow(1.0 - clamp(d.y, 0.0, 1.0), 3.6) * max(uSunset, uSunsetTint);

      // Project sky sphere onto flowing brushstroke plane (swirling currents + radial sunburst)
      vec2 suv = d.xz / (max(d.y, -0.10) + 0.36);
      float flowAng = atan(suv.y, suv.x) + sin(suv.x * 1.8 - uTime * 0.08) * 0.48 + cos(suv.y * 1.6) * 0.38;
      vec4 dabBroad = vanGoghBrushBand(suv + vec2(uTime * 0.008, 0.0), flowAng * 0.42, 3.6, 13.5);
      vec4 dabFine = vanGoghBrushBand(suv * 1.45 - vec2(uTime * 0.005, 0.0), flowAng * 0.55 + 0.25, 5.5, 22.0);

      // Rich impasto daylight/sunset pigment variations (golden cream dabs, cobalt dabs, amber sunburst strokes)
      float skySunGlow = pow(s, 5.0) * 0.58 + pow(s, 2.5) * (0.28 + 0.30 * max(uSunset, uSunsetTint));
      vec3 dabHue = mix(
        mix(uZenith * 1.22, uHorizon * 1.08, clamp(dabBroad.y * 0.85, 0.0, 1.0)),
        mix(uSunColor * 1.28, vec3(1.0, 0.95, 0.72), 0.58),
        clamp(skySunGlow + step(0.75, dabFine.y) * 0.38, 0.0, 1.0)
      );
      vec3 dayImpasto = mix(sky * 0.90, dabHue, dabBroad.x * 0.74);
      dayImpasto = mix(dayImpasto, dabHue * 1.15, dabFine.x * 0.48);
      dayImpasto += dabBroad.z * 0.105 * mix(vec3(0.82, 0.92, 1.0), uSunColor, 0.68);
      dayImpasto += dabFine.z * 0.068;
      sky = mix(sky, dayImpasto, (1.0 - uStarry * 0.65) * 0.92);

      // Pastel rose-lavender sunset glaze when uSunsetTint is active
      if (uSunsetTint > 0.01) {
        vec3 pastelRose = mix(vec3(0.98, 0.62, 0.64), vec3(0.62, 0.42, 0.78), smoothstep(0.0, 0.48, d.y));
        sky = mix(sky, pastelRose, uSunsetTint * 0.38 * (1.0 - uStarry));
      }

      // Radial painted golden-hour & daytime sun bursts + glowing disk
      float sunAngle = atan(d.y - sunN.y, dot(d - sunN, cross(vec3(0.0, 1.0, 0.0), sunN)));
      float sunburst = 0.5 + 0.5 * sin(sunAngle * 18.0 + sin(s * 24.0) * 1.8 - uTime * 0.35);
      sky += (1.0 - uStarry) * (
        uSunColor * (
          pow(s, 10.0) * 0.52 +
          pow(s, 3.2) * (0.20 + 0.26 * uSunset + sunburst * 0.14) +
          smoothstep(0.9968, 0.9993, s) * 2.15
        ) +
        vec3(1.0, 0.48, 0.16) * horizonRibbon * 0.56 * (0.45 + 0.55 * s)
      );

      // Painterly swirling cumulus oil-brush clouds with sunlit silver-gold rims
      if (uStarry < 0.95 && d.y > 0.01) {
        vec2 cloudUv = d.xz / (d.y + 0.19) * 0.68 + vec2(uTime * 0.014, uTime * 0.004);
        float c1 = fbm(cloudUv * 1.45);
        float c2 = fbm(cloudUv * 3.4 + vec2(c1 * 1.4));
        float cloudDabs = vanGoghBrushBand(cloudUv * 1.8, 0.35 + c1 * 1.6, 3.8, 16.0).x;
        float cloudDensity = c1 * 0.60 + c2 * 0.25 + cloudDabs * 0.22;
        float cloudMask = smoothstep(0.41, 0.74, cloudDensity) * smoothstep(0.01, 0.20, d.y);
        float cloudEdgeRim = smoothstep(0.38, 0.56, cloudDensity) * (1.0 - smoothstep(0.60, 0.78, cloudDensity));
        vec3 cloudShadow = mix(mix(uHorizon * 0.82, uZenith * 0.76, 0.35), vec3(0.34, 0.41, 0.53), uRain * 0.76);
        cloudShadow = mix(cloudShadow, vec3(0.54, 0.31, 0.43), max(uSunset, uSunsetTint) * 0.48);
        vec3 cloudLit = mix(vec3(1.04, 0.99, 0.91), uSunColor * 1.24, 0.36 + 0.48 * pow(s, 3.5) + uSunset * 0.34);
        vec3 cloudCol = mix(cloudShadow, cloudLit, smoothstep(0.26, 0.74, c2 * 0.68 + cloudDabs * 0.34 + pow(s, 3.0) * 0.32));
        cloudCol += uSunColor * cloudEdgeRim * (0.20 + 0.45 * pow(s, 4.0)) * (1.0 - 0.6 * uRain);
        sky = mix(sky, cloudCol, cloudMask * (1.0 - uStarry) * (1.0 - 0.42 * uRain) * 0.88);
      }

      // Amplified Van Gogh Starry Night swirling vortex eddies, thick brush bands, haloed stars & crescent moon
      if (uStarry > 0.01) {
        float sw = 0.0;
        vec2 cs[3];
        cs[0] = vec2(-0.55, -1.35);
        cs[1] = vec2(0.52, -1.85);
        cs[2] = vec2(1.35, -0.78);
        vec2 vortexWarp = vec2(0.0);
        for (int i = 0; i < 3; i++) {
          vec2 q = suv - cs[i];
          float r = length(q);
          float a = atan(q.y, q.x);
          float w = exp(-r * 1.45);
          sw += sin(a * 3.0 + r * 17.5 - uTime * 0.34) * w;
          vortexWarp += vec2(-q.y, q.x) / max(r, 0.15) * w;
        }
        float above = smoothstep(-0.02, 0.18, d.y);
        vec3 night = mix(uHorizon, uZenith * 1.18, clamp(d.y * 2.1, 0.0, 1.0));
        vec4 nightDab = vanGoghBrushBand(suv + vortexWarp * 0.35, atan(vortexWarp.y, vortexWarp.x) + flowAng * 0.3, 4.2, 18.0);
        vec3 nightStrokeCol = mix(vec3(0.09, 0.22, 0.54), vec3(0.36, 0.66, 0.99), nightDab.y);
        night = mix(night, nightStrokeCol, nightDab.x * 0.66 * above);
        night += nightDab.z * 0.08 * above;
        night += vec3(0.28, 0.58, 1.0) * max(sw, 0.0) * 0.66 * above;
        night += vec3(1.0, 0.89, 0.48) * max(-sw, 0.0) * 0.26 * above;

        vec2 g = suv * 5.6;
        vec2 id = floor(g), f = fract(g) - 0.5;
        float rnd = hash12(id);
        if (rnd > 0.76) {
          vec2 off = (vec2(fract(rnd * 13.7), fract(rnd * 7.3)) - 0.5) * 0.50;
          float dd = length(f - off);
          float angStar = atan(f.y - off.y, f.x - off.x);
          float ringDash = 0.72 + 0.28 * sin(angStar * 10.0 + rnd * 20.0);
          float tw = 0.74 + 0.26 * sin(uTime * 2.2 + rnd * 40.0);
          float starCore = smoothstep(0.088, 0.0, dd) * 1.95;
          float starHalo = smoothstep(0.42, 0.05, dd) * 0.58 * ringDash;
          night += vec3(1.0, 0.91, 0.52) * (starCore + starHalo) * tw * above;
        }

        float md = acos(clamp(dot(d, sunN), -1.0, 1.0));
        float moon = smoothstep(0.072, 0.058, md);
        float cut = smoothstep(0.064, 0.051, acos(clamp(dot(d, normalize(sunN + vec3(0.036, 0.020, 0.0))), -1.0, 1.0)));
        float moonHaloRings = 0.78 + 0.22 * sin(md * 85.0 - uTime * 0.6);
        night += vec3(1.0, 0.90, 0.46) * moon * (1.0 - cut) * 2.1 +
          vec3(1.0, 0.84, 0.36) * smoothstep(0.48, 0.0, md) * 0.56 * moonHaloRings;

        sky = mix(sky, night, uStarry);
      }

      // Layered 360-degree undulating Alpilles & Alpine mountain silhouettes with atmospheric haze & crest light
      float mScale = 1.0 + uMountain * 3.4;
      float hill1 = (0.062 + 0.034 * sin(az * 5.0 + 0.7) + 0.016 * cos(az * 11.0)) * mScale;
      float hill2 = (0.028 + 0.024 * sin(az * 8.0 + 2.4) + 0.011 * sin(az * 19.0)) * (1.0 + uMountain * 2.1);
      if (d.y < hill1) {
        float fade = smoothstep(hill1, hill1 - 0.014, d.y);
        vec3 ridgeCol = mix(uZenith * 0.52 + vec3(0.04, 0.08, 0.16), vec3(0.18, 0.26, 0.36), uRain);
        float snowCap = smoothstep(hill1 * 0.52, hill1 * 0.88, d.y) * max(uSnow, uMountain * 0.78);
        ridgeCol = mix(ridgeCol, vec3(0.94, 0.96, 1.0), snowCap * 0.88);
        float crestRim = smoothstep(hill1 - 0.018, hill1 - 0.002, d.y) * (0.3 + 0.7 * s);
        ridgeCol += uSunColor * crestRim * 0.16 * (1.0 - uStarry * 0.7);
        float waveTex = 0.84 + 0.16 * sin(d.y * 320.0 + sin(az * 24.0) * 2.8);
        ridgeCol = mix(ridgeCol * waveTex, uHorizon, smoothstep(hill1 * 0.65, 0.0, d.y) * 0.28);
        sky = mix(sky, ridgeCol, fade * 0.92);
      }
      if (d.y < hill2) {
        float fade = smoothstep(hill2, hill2 - 0.010, d.y);
        vec3 nearRidge = mix(uZenith * 0.68 + vec3(0.07, 0.12, 0.18), vec3(0.24, 0.32, 0.42), uRain);
        nearRidge = mix(nearRidge, vec3(0.86, 0.92, 0.99), uSnow * 0.68);
        nearRidge = mix(nearRidge, uHorizon * 0.92, smoothstep(hill2 * 0.7, 0.0, d.y) * 0.22);
        sky = mix(sky, nearRidge, fade * 0.88);
      }

      if (uRain > 0.001 && uSnow < 0.5) {
        vec2 cUv = vec2(az * 2.2 + uTime * 0.024, d.y * 5.0);
        float cloud = fbm(cUv + fbm(cUv * 1.6 - uTime * 0.015));
        float stormDash = vanGoghBrushBand(cUv * 1.4, -0.45, 3.0, 14.0).x;
        vec3 stormBase = mix(vec3(0.15, 0.21, 0.31), vec3(0.42, 0.50, 0.58), cloud * 0.7 + stormDash * 0.3);
        if (uStarry > 0.4) stormBase *= 0.56;
        sky = mix(sky, stormBase, uRain * 0.78);
      }

      // Swirled mist ribbons & luminous morning fog veils
      float mistBand = smoothstep(0.11 + uMist * 0.24, -0.05, d.y);
      vec3 stormMist = mix(vec3(0.32, 0.39, 0.48), vec3(0.08, 0.12, 0.24), uStarry);
      vec3 morningMist = mix(uHorizon, vec3(0.86, 0.91, 0.94), 0.52);
      vec3 mistTarget = mix(mix(uHorizon, morningMist, uMist * 0.85), stormMist, uRain * 0.65);
      sky = mix(sky, mistTarget, clamp(mistBand * (0.72 + uMist * 0.26), 0.0, 0.96));
      if (uPaintBurst > 0.01) {
        sky += vec3(0.22, 0.18, 0.06) * uPaintBurst * smoothstep(-0.1, 0.6, d.y);
      }

      fragColor = vec4(sky, 1.0);
    }
  """.trimIndent()

  val TERRAIN_VS = """
    #version 300 es
    layout(location = 0) in vec3 aPos;
    layout(location = 1) in vec3 aNormal;
    layout(location = 2) in vec3 aColor;
    uniform mat4 uViewProj;
    out vec3 vWorldPos;
    out vec3 vNormal;
    void main() {
      vWorldPos = aPos;
      vNormal = aNormal;
      gl_Position = uViewProj * vec4(aPos, 1.0);
    }
  """.trimIndent()

  val TERRAIN_FS = """
    #version 300 es
    precision highp float;
    in vec3 vWorldPos;
    in vec3 vNormal;
    uniform sampler2D uGrassTex;
    uniform sampler2D uDirtTex;
    uniform sampler2D uSkyTex;
    uniform sampler2D uImpastoNormTex;
    uniform vec3 uCamPos;
    uniform vec3 uCarPos;
    uniform float uCarAlt;
    uniform float uCarYaw;
    uniform vec3 uWalkerPos;
    uniform float uWalkerActive;
    uniform float uHeadlight;
    uniform vec3 uLampLightPos;
    uniform float uLampGlow;
    uniform float uTime;
    uniform float uRain;
    uniform float uBraking;
    uniform float uStarry;
    uniform float uLightLevel;
    uniform int uRoadStyle;
    uniform int uWaterMode;
    uniform float uWaterLevel;
    uniform float uSnow;
    uniform float uMist;
    uniform float uNeon;
    uniform vec3 uSunDir;
    uniform vec3 uSunColor;
    uniform vec3 uFogColor;
    uniform vec3 uGroundLow;
    uniform vec3 uGroundHigh;
    uniform vec3 uCatPos;
    uniform float uCatActive;
    uniform vec4 uColorZones[4];
    uniform int uColorZoneCount;
    uniform vec4 uPaintWave;
    out vec4 fragColor;
    $COMMON_FOG_AND_NOISE

    float wrapMod(float v, float p) {
      return v - p * floor((v + 0.5 * p) / p);
    }

    float roadDistAnalytic(vec2 xz) {
      float offX = 14.0 * sin(xz.y * 0.021) + 6.0 * cos(xz.y * 0.047);
      float dOffX = 14.0 * 0.021 * cos(xz.y * 0.021) - 6.0 * 0.047 * sin(xz.y * 0.047);
      float dx = abs(wrapMod(xz.x - offX, 192.0)) / sqrt(1.0 + dOffX * dOffX);

      float offZ = 12.0 * sin(xz.x * 0.025) + 5.0 * cos(xz.x * 0.053);
      float dOffZ = 12.0 * 0.025 * cos(xz.x * 0.025) - 5.0 * 0.053 * sin(xz.x * 0.053);
      float dz = abs(wrapMod(xz.y - offZ, 160.0)) / sqrt(1.0 + dOffZ * dOffZ);

      float diag = (xz.x - offX) * 0.72 + (xz.y - offZ) * 0.69;
      float dBranch = abs(wrapMod(diag, 224.0));

      return min(min(dx, dz), dBranch);
    }

    void main() {
      // Exact vertex normal matching 360-degree valley/cliff/pass terrain + dual-scale impasto relief
      vec3 geoN = normalize(vNormal);
      vec3 impBroad = texture(uImpastoNormTex, vWorldPos.xz * 0.17).xyz * 2.0 - 1.0;
      vec3 impFine = texture(uImpastoNormTex, vWorldPos.xz * 0.65 + vec2(0.31, 0.47)).xyz * 2.0 - 1.0;
      vec3 imp = impBroad * 0.64 + impFine * 0.36;
      vec3 n = normalize(geoN + vec3(imp.x * 0.46, 0.0, imp.y * 0.46));

      float rd = roadDistAnalytic(vWorldPos.xz);
      float isWater = 0.0;
      if (uWaterMode > 0 && vWorldPos.y < uWaterLevel + 0.08) {
        isWater = smoothstep(uWaterLevel + 0.08, uWaterLevel - 0.18, vWorldPos.y);
      }

      // Directional Van Gogh impasto brushstroke dabs across rolling fields / lavender rows / snow slopes
      float flowAngle = sin(vWorldPos.x * 0.045) * 0.45 + cos(vWorldPos.z * 0.052) * 0.45;
      float cf = cos(flowAngle), sf = sin(flowAngle);
      vec2 flowPos = vec2(vWorldPos.x * cf - vWorldPos.z * sf, vWorldPos.x * sf + vWorldPos.z * cf);
      vec2 fieldCell = floor(flowPos * vec2(1.15, 3.6) + vec2(sin(flowPos.y * 0.25) * 0.9, 0.0));
      vec2 subCell = floor(flowPos * vec2(2.4, 7.2));
      float fieldStroke = hash12(fieldCell) - 0.5;
      float subStroke = hash12(subCell) - 0.5;
      vec3 grassTexA = texture(uGrassTex, vWorldPos.xz * 0.16).rgb;
      vec3 grassTexB = texture(uGrassTex, vWorldPos.xz * 0.048 + vec2(0.37, 0.71)).rgb;
      float grassDetail = dot(mix(grassTexA, grassTexB, 0.45), vec3(0.30, 0.58, 0.12));
      float hFactor = smoothstep(0.2, 6.2, vWorldPos.y);
      vec3 paletteField = mix(uGroundLow, uGroundHigh, hFactor);
      vec3 grassCol = paletteField * mix(0.60, 1.50, grassDetail) * mix(0.84, 1.20, vnoise(vWorldPos.xz * 0.06));
      grassCol *= (1.0 + fieldStroke * 0.28 + subStroke * 0.14);
      // Warm sunlit crest vs cool cobalt/ochre paint shadow inside each brush ridge
      grassCol += vec3(0.08, 0.06, -0.02) * max(fieldStroke, 0.0) + vec3(-0.03, 0.015, 0.065) * max(-fieldStroke, 0.0);

      // Snow blanket shading on high cliffs/alpine village
      if (uSnow > 0.25) {
        float slopeSnow = smoothstep(0.68, 0.94, geoN.y);
        vec3 snowPaint = mix(vec3(0.68, 0.79, 0.94), vec3(0.95, 0.97, 1.0), clamp(0.5 + fieldStroke * 0.9, 0.0, 1.0));
        grassCol = mix(grassCol, snowPaint, slopeSnow * uSnow);
      }

      // 6 distinct painterly road materials with sharp pebble/cobble texture & wheel-rut shading
      vec3 dirtA = texture(uDirtTex, vWorldPos.xz * 0.24).rgb;
      vec3 dirtB = texture(uDirtTex, vWorldPos.xz * 0.082 + vec2(0.19, 0.53)).rgb;
      float rut = exp(-pow((rd - 1.08) / 0.38, 2.0));
      float centerCrown = exp(-pow(rd / 0.55, 2.0));
      float roadStroke = sin(rd * 12.0 + vnoise(vWorldPos.xz * 0.95) * 4.5) * 0.085;
      float pebble = (hash12(floor(vWorldPos.xz * 6.5)) - 0.5) * 0.11;
      vec3 roadCol = mix(dirtA, dirtB, 0.45) * mix(1.06, 0.68, rut * 0.74) * (1.0 + roadStroke + pebble + centerCrown * 0.07);

      if (uRoadStyle == 1) {
        // Painted Cobblestone street with sculpted bevel stones & deep mortar
        vec2 cobUv = vWorldPos.xz * 1.55;
        vec2 cobCell = floor(cobUv);
        vec2 cobF = fract(cobUv) - 0.5;
        float cobRnd = hash12(cobCell);
        float stoneEdge = smoothstep(0.47, 0.32, max(abs(cobF.x), abs(cobF.y)));
        float stoneCrown = smoothstep(0.44, 0.0, length(cobF)) * 0.14;
        vec3 stoneCol = mix(vec3(0.30, 0.35, 0.46), vec3(0.58, 0.52, 0.45), cobRnd) + stoneCrown;
        roadCol = mix(vec3(0.11, 0.13, 0.19), stoneCol, stoneEdge) * (0.94 + roadStroke * 0.55);
      } else if (uRoadStyle == 2) {
        // Wet Rainy Night Boulevard asphalt with specular puddle sheen & curb stones
        roadCol = mix(vec3(0.10, 0.12, 0.18), vec3(0.21, 0.24, 0.33), dirtA.r + pebble * 0.5) * (0.92 + roadStroke * 0.45);
        float curb = smoothstep(3.15, 3.45, rd);
        roadCol = mix(roadCol, vec3(0.40, 0.37, 0.32), curb * 0.62);
      } else if (uRoadStyle == 3) {
        // Alpine granite flagstone pass
        vec2 grUv = vWorldPos.xz * 1.05;
        float grRnd = hash12(floor(grUv));
        roadCol = mix(vec3(0.40, 0.44, 0.50), vec3(0.60, 0.62, 0.67), grRnd) * mix(1.06, 0.76, rut * 0.62);
      } else if (uRoadStyle == 4) {
        // Snow-rimmed winter track
        vec3 snowTrack = mix(vec3(0.76, 0.84, 0.94), vec3(0.94, 0.96, 1.0), dirtA.r);
        vec3 wheelTrack = vec3(0.42, 0.40, 0.39);
        roadCol = mix(snowTrack, wheelTrack, rut * 0.72);
      } else if (uRoadStyle == 5) {
        // Autumn forest leaf-dappled path
        float leafMask = smoothstep(0.64, 0.92, hash12(floor(vWorldPos.xz * 2.8)));
        vec3 leafCol = mix(vec3(0.88, 0.32, 0.12), vec3(0.97, 0.70, 0.16), hash12(floor(vWorldPos.xz * 2.8 + 7.0)));
        roadCol = mix(roadCol * vec3(0.86, 0.74, 0.58), leafCol, leafMask * 0.68);
      }

      if (uStarry > 0.3 && uRoadStyle == 0) {
        roadCol *= mix(vec3(1.0), vec3(0.64, 0.68, 0.84), uStarry);
      }

      vec3 dirtCol = mix(roadCol, roadCol * vec3(0.54, 0.50, 0.46), uRain * (uRoadStyle == 2 ? 0.25 : 0.78));
      float edgeNoise = (dirtA.r - 0.52) * 0.88 + (vnoise(vWorldPos.xz * 0.56) - 0.5) * 0.60;
      float roadMask = smoothstep(4.15, 2.40, rd + edgeNoise) * (1.0 - isWater);
      // Warm golden-ochre wildflower & tall grass verge right outside the road edge
      float verge = smoothstep(2.9, 4.0, rd) * (1.0 - smoothstep(4.2, 5.9, rd)) * (1.0 - isWater);
      float vergeSpark = smoothstep(0.76, 0.94, hash12(floor(vWorldPos.xz * 2.6)));
      vec3 vergeCol = mix(grassCol * 0.86, uSunColor * 0.88 + vec3(0.18, 0.12, 0.0), vergeSpark * (1.0 - uSnow));
      vec3 fieldAndVerge = mix(grassCol, vergeCol, verge * 0.48);
      vec3 albedo = mix(fieldAndVerge, dirtCol, roadMask);

      // Shoreline wet darkening, crisp foam & painterly shimmering water
      if (isWater > 0.01) {
        float wave = sin(vWorldPos.z * 2.8 + uTime * 2.1 + vWorldPos.x * 1.1) * 0.5 + 0.5;
        float ripple = sin(vWorldPos.x * 5.2 - uTime * 2.6 + vWorldPos.z * 3.4) * 0.5 + 0.5;
        vec3 deepWater = (uWaterMode == 2) ? vec3(0.05, 0.40, 0.58) : vec3(0.07, 0.20, 0.46);
        vec3 lightWater = (uWaterMode == 2) ? vec3(0.18, 0.74, 0.78) : vec3(0.24, 0.50, 0.78);
        vec3 waterCol = mix(deepWater, lightWater, wave * 0.54 + ripple * 0.24 + fieldStroke * 0.28);
        float foam = smoothstep(uWaterLevel - 0.08, uWaterLevel + 0.05, vWorldPos.y);
        waterCol = mix(waterCol, vec3(0.90, 0.95, 0.99), foam * 0.62);
        albedo = mix(albedo, waterCol, isWater);
        n = normalize(mix(n, vec3(sin(vWorldPos.z * 3.0 + uTime * 2.0) * 0.10, 1.0, cos(vWorldPos.x * 2.4 + uTime * 1.7) * 0.10), isWater * 0.88));
      } else if (uWaterMode > 0 && vWorldPos.y < uWaterLevel + 0.36) {
        float wetShore = smoothstep(uWaterLevel + 0.36, uWaterLevel + 0.06, vWorldPos.y);
        albedo *= mix(1.0, 0.66, wetShore);
      }

      vec3 sunN = normalize(uSunDir);
      float diff = max(dot(n, sunN), 0.0);
      vec3 sunCol = mix(uSunColor, vec3(0.62, 0.68, 0.78), uRain * 0.75) * (0.68 + 0.56 * uLightLevel);
      vec3 hemiSky = mix(vec3(0.46, 0.64, 0.84), vec3(0.20, 0.34, 0.62), uStarry) * (0.55 + 0.55 * uLightLevel);
      hemiSky = mix(hemiSky, vec3(0.32, 0.38, 0.46), uRain * 0.75);
      vec3 hemiGround = mix(uGroundLow * 0.40, vec3(0.08, 0.14, 0.28), uStarry * 0.45);
      vec3 hemi = mix(hemiGround, hemiSky, n.y * 0.5 + 0.5);
      vec3 lit = albedo * (hemi * 0.60 + sunCol * diff * 0.90);

      // Dual warm headlight beams sweeping road & field
      if (uHeadlight > 0.01) {
        vec2 fwd = vec2(-sin(uCarYaw), -cos(uCarYaw));
        vec2 right = vec2(cos(uCarYaw), -sin(uCarYaw));
        vec2 toFrag = vWorldPos.xz - (uCarPos.xz + fwd * 1.65);
        float forwardD = dot(toFrag, fwd);
        float sideD = dot(toFrag, right);
        if (forwardD > -0.2 && forwardD < 44.0) {
          float beamSpread = 0.24 * forwardD + 0.85;
          float leftBeam = exp(-pow((sideD + 0.62) / beamSpread, 2.0));
          float rightBeam = exp(-pow((sideD - 0.62) / beamSpread, 2.0));
          float falloff = exp(-forwardD * 0.058) * smoothstep(-0.2, 1.4, forwardD);
          float altAtten = clamp(1.0 - uCarAlt * 0.14, 0.15, 1.0);
          lit += albedo * vec3(1.55, 1.32, 0.88) * (leftBeam + rightBeam) * falloff * uHeadlight * altAtten;
        }
      }

      // Warm golden street-lamp / Cafe Terrace / Neon pool near player
      if (uLampGlow > 0.01) {
        float dLamp = length(vWorldPos.xz - uLampLightPos.xz);
        float pool = exp(-dLamp * 0.11);
        vec3 lampTint = mix(vec3(1.65, 1.12, 0.42), vec3(1.75, 0.78, 0.52), uNeon * 0.45);
        lit += albedo * lampTint * pool * uLampGlow;
      }

      // Mirror reflections on 360-degree River / Sea water + tactile impasto glint
      vec3 viewDir = normalize(uCamPos - vWorldPos);
      vec3 halfVec = normalize(sunN + viewDir);
      float impSpec = pow(max(dot(n, halfVec), 0.0), 22.0) * 0.17 * (1.0 - 0.35 * uRain);
      lit += sunCol * impSpec;

      if (isWater > 0.05) {
        vec3 refl = reflect(-viewDir, n);
        float fresnel = pow(1.0 - max(dot(viewDir, n), 0.0), 2.5);
        vec3 skyRefl = sampleSkyEnv(uSkyTex, refl, uTime * 0.0022);
        float sunShimmer = pow(max(dot(refl, sunN), 0.0), 42.0) * 1.4;
        lit = mix(lit, skyRefl * 0.92 + sunCol * sunShimmer, isWater * (0.34 + 0.56 * fresnel));
      }

      // Rain puddles & boulevard neon reflections on road
      float wetness = max(uRain, uNeon * 0.75);
      if (wetness > 0.01 && roadMask > 0.18) {
        float puddleNoise = fbm(vWorldPos.xz * 0.22 + vec2(3.1, 7.4));
        float puddleMask = smoothstep(0.42, 0.62, puddleNoise + rut * 0.22 + uNeon * 0.14) * roadMask * wetness;
        vec3 refl = reflect(-viewDir, vec3(0.0, 1.0, 0.0));
        float fresnel = pow(1.0 - max(dot(viewDir, n), 0.0), 3.0);
        vec3 skyRefl = mix(sampleSkyEnv(uSkyTex, refl, uTime * 0.0018), vec3(0.35, 0.43, 0.52), 0.40);
        if (uNeon > 0.2) {
          float neonStrip = 0.5 + 0.5 * sin(vWorldPos.z * 0.24);
          skyRefl += mix(vec3(1.0, 0.58, 0.18), vec3(0.28, 0.85, 0.96), neonStrip) * uNeon * 0.42;
        }
        lit = mix(lit, skyRefl, puddleMask * (0.42 + 0.52 * fresnel));
        float behindDist = length(vWorldPos.xz - uCarPos.xz);
        if (behindDist < 8.5) {
          vec3 taillightGlow = mix(vec3(0.88, 0.22, 0.14), vec3(1.1, 0.18, 0.10), uBraking);
          lit += taillightGlow * puddleMask * exp(-behindDist * 0.45) * 0.36;
        }
      }

      // Contact AO + 4-Wheel Tire Contact Shadows + Sun-projected directional shadow under the car
      vec2 shadowShift = sunN.xz * (0.48 + uCarAlt * 0.36);
      vec2 carDelta = vWorldPos.xz - (uCarPos.xz - shadowShift);
      float c = cos(-uCarYaw);
      float s = sin(-uCarYaw);
      vec2 localCar = vec2(carDelta.x * c - carDelta.y * s, carDelta.x * s + carDelta.y * c);
      vec2 boxNorm = localCar / vec2(1.06 + uCarAlt * 0.08, 2.02 + uCarAlt * 0.10);
      float shadowOval = exp(-dot(boxNorm, boxNorm) * 2.1);
      float altFade = clamp(1.0 - uCarAlt / 6.5, 0.0, 1.0);
      lit *= (1.0 - (0.64 - 0.24 * uRain) * shadowOval * altFade);

      // Direct 4-wheel rubber-to-road contact AO right under each wheel footprint
      if (uCarAlt < 1.2) {
        vec2 rawDelta = vWorldPos.xz - uCarPos.xz;
        vec2 localWheels = vec2(rawDelta.x * c - rawDelta.y * s, rawDelta.x * s + rawDelta.y * c);
        vec2 wFL = (localWheels - vec2(-0.84, -1.32)) / vec2(0.32, 0.48);
        vec2 wFR = (localWheels - vec2(0.84, -1.32)) / vec2(0.32, 0.48);
        vec2 wRL = (localWheels - vec2(-0.84, 1.32)) / vec2(0.32, 0.48);
        vec2 wRR = (localWheels - vec2(0.84, 1.32)) / vec2(0.32, 0.48);
        float tireContact = max(
          max(exp(-dot(wFL, wFL) * 2.4), exp(-dot(wFR, wFR) * 2.4)),
          max(exp(-dot(wRL, wRL) * 2.4), exp(-dot(wRR, wRR) * 2.4))
        );
        float wheelFade = clamp(1.0 - uCarAlt / 1.2, 0.0, 1.0);
        lit *= (1.0 - 0.56 * tireContact * wheelFade);
      }

      if (uWalkerActive > 0.5) {
        vec2 walkDelta = vWorldPos.xz - (uWalkerPos.xz - sunN.xz * 0.22);
        float walkShadow = exp(-dot(walkDelta, walkDelta) / 0.36);
        lit *= (1.0 - (0.48 - 0.18 * uRain) * walkShadow);
      }

      if (uCatActive > 0.5) {
        vec2 catDelta = vWorldPos.xz - (uCatPos.xz - sunN.xz * 0.10);
        float catShadow = exp(-dot(catDelta, catDelta) / 0.085);
        lit *= (1.0 - (0.46 - 0.16 * uRain) * catShadow);
      }

      lit = applySketchAndPaintRestore(lit, vWorldPos.xz, uColorZones, uColorZoneCount, uPaintWave, uTime);

      float dist = length(uCamPos - vWorldPos);
      if (uMist > 0.05) {
        float groundMist = smoothstep(9.0, 62.0, dist) * uMist * 0.55;
        lit = mix(lit, mix(uFogColor, vec3(0.84, 0.89, 0.93), 0.35), groundMist);
      }
      lit = applyChapterPerspective(lit, dist, uRain, uMist, uFogColor, uStarry);
      lit = filmicToneMap(lit);
      fragColor = vec4(lit, 1.0);
    }
  """.trimIndent()

  val WORLD_OBJECT_VS = """
    #version 300 es
    layout(location = 0) in vec3 aPos;
    layout(location = 1) in vec3 aNormal;
    layout(location = 2) in vec3 aColor;
    layout(location = 3) in vec2 aUv;
    layout(location = 4) in float aBend;

    uniform mat4 uModel;
    uniform mat4 uViewProj;
    uniform mat3 uNormalMat;

    out vec3 vWorldPos;
    out vec3 vNormal;
    out vec3 vColor;
    out vec2 vUv;

    void main() {
      vec4 wp = uModel * vec4(aPos, 1.0);
      vWorldPos = wp.xyz;
      vNormal = normalize(uNormalMat * aNormal);
      vColor = aColor;
      vUv = aUv;
      gl_Position = uViewProj * wp;
    }
  """.trimIndent()

  val WORLD_OBJECT_FS = """
    #version 300 es
    precision highp float;
    in vec3 vWorldPos;
    in vec3 vNormal;
    in vec3 vColor;
    in vec2 vUv;

    uniform vec3 uCamPos;
    uniform vec3 uSunDir;
    uniform vec3 uSunColor;
    uniform vec3 uFogColor;
    uniform vec3 uTintColor;
    uniform float uTime;
    uniform float uRain;
    uniform float uEmissive;
    uniform float uGloss;
    uniform float uAlpha;
    uniform float uLightLevel;
    uniform float uStarry;
    uniform float uMist;
    uniform int uUseTex;
    uniform int uIsPortrait;
    uniform int uSkipDesaturate;
    uniform vec4 uUvRect;
    uniform vec4 uColorZones[4];
    uniform int uColorZoneCount;
    uniform vec4 uPaintWave;
    uniform sampler2D uTex;
    uniform sampler2D uSkyTex;
    uniform sampler2D uImpastoNormTex;

    out vec4 fragColor;
    $COMMON_FOG_AND_NOISE

    void main() {
      vec3 baseN = normalize(vNormal);
      vec2 triUv = (abs(baseN.y) > 0.7) ? vWorldPos.xz : (abs(baseN.x) > 0.7) ? vWorldPos.zy : vWorldPos.xy;
      vec3 imp = texture(uImpastoNormTex, triUv * 0.58).xyz * 2.0 - 1.0;
      float impStrength = (uIsPortrait == 1) ? 0.10 : mix(0.52, 0.022, smoothstep(0.05, 0.55, uGloss));
      vec3 n = normalize(baseN + vec3(imp.x, imp.y * 0.78, imp.y) * impStrength);

      vec3 base = vColor * uTintColor;
      if (uUseTex == 1) {
        if (uIsPortrait == 1) {
          vec2 oval = (vUv - vec2(0.50, 0.47)) * vec2(2.30, 2.05);
          float faceMask = smoothstep(1.0, 0.62, length(oval));
          if (faceMask < 0.05) discard;
        }
        vec2 sampleUv = vUv * uUvRect.zw + uUvRect.xy;
        base *= texture(uTex, sampleUv).rgb;
      } else if (uGloss < 0.36 && uEmissive < 0.15 && uSkipDesaturate == 0) {
        // Expressive Van Gogh directional impasto dabs right on houses, trees, people & masonry
        vec2 brushUv = vec2(triUv.x + sin(triUv.y * 1.8) * 0.16, triUv.y);
        float strokeBand = hash12(floor(brushUv * vec2(3.2, 10.5))) - 0.5;
        float fineStroke = hash12(floor(brushUv * vec2(7.5, 22.0))) - 0.5;
        float microGrain = vnoise(triUv * 6.5) * 0.20 + vnoise(triUv * 22.0) * 0.12 + strokeBand * 0.26 + fineStroke * 0.14 - 0.14;
        base *= (1.0 + microGrain);
        base += vec3(0.065, 0.05, -0.02) * max(strokeBand, 0.0) + vec3(-0.035, 0.015, 0.075) * max(-strokeBand, 0.0);
      } else if (uGloss < 0.55 && uEmissive < 0.15 && uSkipDesaturate == 1) {
        // Fine satin fabric/fur micro-weave detail for Van Gogh and companion cat
        float fineWeave = vnoise(triUv * 28.0) * 0.07 + vnoise(triUv * 64.0) * 0.04 - 0.055;
        base *= (1.0 + fineWeave);
      }

      // Subtle metallic flake micro-sparkle on automotive clearcoat paint
      if (uGloss > 0.70 && uGloss < 0.85) {
        float flake = hash12(floor(triUv * 85.0)) - 0.5;
        base *= 1.0 + flake * 0.045;
      }

      vec3 sunN = normalize(uSunDir);
      vec3 viewDir = normalize(uCamPos - vWorldPos);
      float NdotL = max(dot(n, sunN), 0.0);
      float NdotV = max(dot(n, viewDir), 0.0);
      vec3 halfVec = normalize(sunN + viewDir);
      float NdotH = max(dot(n, halfVec), 0.0);

      vec3 sunCol = mix(uSunColor, vec3(0.66, 0.72, 0.82), uRain * 0.75) * (0.72 + 0.48 * uLightLevel);
      vec3 hemiSky = mix(vec3(0.48, 0.67, 0.90), vec3(0.22, 0.38, 0.72), uStarry) * (0.62 + 0.48 * uLightLevel);
      hemiSky = mix(hemiSky, vec3(0.36, 0.43, 0.54), uRain * 0.75);
      vec3 hemiGround = mix(vec3(0.26, 0.27, 0.19), vec3(0.11, 0.16, 0.27), uStarry);
      vec3 hemi = mix(hemiGround, hemiSky, n.y * 0.5 + 0.5);

      float metallic = smoothstep(0.79, 0.94, uGloss);
      vec3 diffCol = base * (1.0 - 0.55 * metallic);
      float lightWrap = (uIsPortrait == 1) ? (0.44 + 0.56 * NdotL) : NdotL;
      vec3 lit = diffCol * (hemi * 0.54 + sunCol * lightWrap * 0.88);

      float isWarmWindow = smoothstep(0.90, 0.99, base.r) * smoothstep(0.70, 0.86, base.g) * (1.0 - smoothstep(0.35, 0.65, base.b));
      float nightGlow = mix(0.45, 1.65, clamp(uStarry, 0.0, 1.0));
      lit += base * isWarmWindow * nightGlow * (1.0 - float(uIsPortrait));

      // Blender Principled BSDF dual-lobe clearcoat specular + Schlick Fresnel
      float f0 = mix(0.04, 0.75, metallic);
      float fresnel = f0 + (1.0 - f0) * pow(1.0 - NdotV, 4.2);
      float specRough = pow(NdotH, mix(20.0, 76.0, uGloss)) * (0.16 + 0.52 * uGloss);
      float specClearcoat = pow(NdotH, mix(65.0, 240.0, uGloss)) * (0.28 + 1.05 * uGloss);

      if (uGloss > 0.35) {
        vec3 reflDir = reflect(-viewDir, n);
        vec3 envSky = mix(sampleSkyEnv(uSkyTex, reflDir, uTime * 0.0018), vec3(0.40, 0.48, 0.58), uRain * 0.6);
        vec3 envGround = mix(hemiGround * 1.4, envSky, smoothstep(-0.20, 0.25, reflDir.y));
        float envStrength = uGloss * (0.14 + 0.68 * fresnel);
        lit = mix(lit, envGround * mix(vec3(1.0), base * 1.15, metallic), clamp(envStrength, 0.0, 0.82));
      }

      // Soft golden-hour grazing rim light on rounded silhouettes
      float rim = pow(1.0 - NdotV, 2.8) * (0.35 + 0.65 * max(dot(-viewDir, sunN), 0.0));
      lit += sunCol * rim * mix(0.10, 0.34, uGloss);

      // Rich painted indigo-ink contours on buildings, windmills, cypresses & walls (skipped for portraits & hero characters)
      if (uIsPortrait == 0 && uEmissive < 0.35 && uGloss < 0.26 && uSkipDesaturate == 0) {
        float contour = smoothstep(0.28, 0.07, NdotV);
        vec3 inkColor = vec3(0.06, 0.09, 0.18);
        lit = mix(lit, inkColor, contour * 0.34);
      }

      lit += sunCol * (specRough * 0.48 + specClearcoat * 0.65) * (1.0 - 0.3 * uRain);
      lit += base * uEmissive;

      if (uSkipDesaturate == 0 && uIsPortrait == 0 && uAlpha > 0.95) {
        lit = applySketchAndPaintRestore(lit, vWorldPos.xz, uColorZones, uColorZoneCount, uPaintWave, uTime);
      }

      float dist = length(uCamPos - vWorldPos);
      if (uEmissive < 0.65 && uAlpha > 0.95) {
        lit = applyChapterPerspective(lit, dist, uRain, uMist, uFogColor, uStarry);
        lit = filmicToneMap(lit);
      } else {
        lit = clamp(lit, 0.0, 1.0);
      }
      fragColor = vec4(clamp(lit, 0.0, 1.0), uAlpha);
    }
  """.trimIndent()

  val CAR_VS = """
    #version 300 es
    layout(location = 0) in vec3 aPos;
    layout(location = 1) in vec3 aNormal;
    layout(location = 2) in vec3 aColor;
    layout(location = 3) in vec2 aUv;
    layout(location = 4) in float aBend;

    uniform mat4 uModel;
    uniform mat4 uViewProj;
    uniform mat3 uNormalMat;

    out vec3 vWorldPos;
    out vec3 vNormal;
    out vec3 vColor;
    out vec2 vUv;

    void main() {
      vec4 wp = uModel * vec4(aPos, 1.0);
      vWorldPos = wp.xyz;
      vNormal = normalize(uNormalMat * aNormal);
      vColor = aColor;
      vUv = aUv;
      gl_Position = uViewProj * wp;
    }
  """.trimIndent()

  /**
   * Dedicated crisp, 100% realistic automotive clearcoat, chrome & glass shader.
   * Zero impasto brushstroke distortion, zero outline ink, sharp metallic reflection.
   */
  val CAR_FS = """
    #version 300 es
    precision highp float;
    in vec3 vWorldPos;
    in vec3 vNormal;
    in vec3 vColor;
    in vec2 vUv;

    uniform vec3 uCamPos;
    uniform vec3 uSunDir;
    uniform vec3 uSunColor;
    uniform vec3 uFogColor;
    uniform vec3 uTintColor;
    uniform float uTime;
    uniform float uRain;
    uniform float uEmissive;
    uniform float uGloss;
    uniform float uAlpha;
    uniform float uLightLevel;
    uniform float uStarry;
    uniform float uMist;
    uniform int uUseTex;
    uniform sampler2D uTex;
    uniform sampler2D uSkyTex;

    out vec4 fragColor;
    $COMMON_FOG_AND_NOISE

    void main() {
      vec3 n = normalize(vNormal);
      vec3 base = vColor * uTintColor;
      if (uUseTex == 1) {
        base *= texture(uTex, vUv).rgb;
      }

      vec3 sunN = normalize(uSunDir);
      vec3 viewDir = normalize(uCamPos - vWorldPos);
      float NdotL = max(dot(n, sunN), 0.0);
      float NdotV = max(dot(n, viewDir), 0.0);
      vec3 halfVec = normalize(sunN + viewDir);
      float NdotH = max(dot(n, halfVec), 0.0);

      vec3 sunCol = mix(uSunColor, vec3(0.70, 0.76, 0.86), uRain * 0.65) * (0.78 + 0.45 * uLightLevel);
      vec3 hemiSky = mix(vec3(0.55, 0.72, 0.94), vec3(0.24, 0.42, 0.76), uStarry) * (0.68 + 0.44 * uLightLevel);
      hemiSky = mix(hemiSky, vec3(0.42, 0.48, 0.58), uRain * 0.65);
      vec3 hemiGround = mix(vec3(0.26, 0.25, 0.20), vec3(0.12, 0.16, 0.26), uStarry);
      vec3 hemi = mix(hemiGround, hemiSky, n.y * 0.5 + 0.5);

      // Separate deep matte-satin rubber tires & dark radiator slots from bright chrome & clearcoat body paint
      float albedoLuma = dot(vColor, vec3(0.333));
      float effGloss = (uAlpha > 0.95 && uEmissive < 0.05)
        ? mix(0.16, uGloss, smoothstep(0.16, 0.38, albedoLuma))
        : uGloss;

      float isChrome = smoothstep(0.80, 0.94, effGloss);
      float isClearcoat = smoothstep(0.58, 0.80, effGloss) * (1.0 - isChrome);

      vec3 lit = base * (1.0 - 0.65 * isChrome) * (hemi * 0.54 + sunCol * NdotL * 0.94);

      // Sharp multi-zone studio & horizon sky reflection
      vec3 reflDir = reflect(-viewDir, n);
      vec3 envSky = mix(sampleSkyEnv(uSkyTex, reflDir, uTime * 0.0012), vec3(0.42, 0.49, 0.58), uRain * 0.5);
      float horizonBand = exp(-abs(reflDir.y) * 9.0) * 0.38;
      envSky += uSunColor * horizonBand * (1.0 - 0.6 * uRain);
      vec3 envGround = mix(hemiGround * 1.35, envSky, smoothstep(-0.18, 0.20, reflDir.y));
      float f0 = mix(0.04, 0.84, isChrome);
      float fresnel = f0 + (1.0 - f0) * pow(1.0 - NdotV, 4.2);
      float reflWeight = clamp(mix(0.02, 0.90, isChrome) + isClearcoat * (0.18 + 0.64 * fresnel), 0.0, 0.92);
      lit = mix(lit, envGround * mix(vec3(1.0), base * 1.14, isChrome), reflWeight);

      // Crisp specular highlight (dual clearcoat + chrome sheen + golden grazing rim on fenders)
      float specPrimary = pow(NdotH, mix(18.0, 96.0, effGloss)) * (0.12 + 0.62 * effGloss);
      float specCoat = pow(NdotH, mix(60.0, 290.0, effGloss)) * (0.16 + 1.25 * effGloss);
      float fenderRim = pow(1.0 - NdotV, 3.2) * (0.25 + 0.75 * max(dot(-viewDir, sunN), 0.0)) * (isClearcoat + isChrome * 0.5);
      lit += sunCol * (specPrimary * 0.45 + specCoat * 0.78 + fenderRim * 0.26) * (1.0 - 0.25 * uRain);

      // Emissive headlights / brake lights / reverse lights
      lit += base * uEmissive;

      float dist = length(uCamPos - vWorldPos);
      if (uEmissive < 0.5 && uAlpha > 0.95) {
        lit = applyChapterPerspective(lit, dist * 0.45, uRain, uMist * 0.5, uFogColor, uStarry);
        lit = filmicToneMap(lit);
      } else {
        lit = clamp(lit, 0.0, 1.0);
      }
      fragColor = vec4(clamp(lit, 0.0, 1.0), uAlpha);
    }
  """.trimIndent()

  val INSTANCED_FOLIAGE_VS = """
    #version 300 es
    layout(location = 0) in vec3 aPos;
    layout(location = 1) in vec3 aNormal;
    layout(location = 2) in vec3 aColor;
    layout(location = 3) in vec2 aUv;
    layout(location = 4) in float aBend;

    layout(location = 5) in vec4 aInstPosScale;
    layout(location = 6) in vec4 aInstRotPhase;

    uniform mat4 uViewProj;
    uniform float uTime;
    uniform float uRain;
    uniform vec3 uCarPos;
    uniform float uCarAlt;

    out vec3 vWorldPos;
    out vec3 vNormal;
    out vec3 vColor;
    out vec2 vUv;
    out float vBend;

    void main() {
      float scale = aInstPosScale.w;
      float c = aInstRotPhase.x;
      float s = aInstRotPhase.y;
      float phase = aInstRotPhase.z;
      float tint = aInstRotPhase.w;

      vec3 lp = aPos * scale;
      if (aUv.x < -1.5) {
        lp.y += sin(uTime * 13.5 + phase) * 0.46 * aBend * scale;
      }

      vec3 rp = vec3(lp.x * c - lp.z * s, lp.y, lp.x * s + lp.z * c);
      vec3 rn = vec3(aNormal.x * c - aNormal.z * s, aNormal.y, aNormal.x * s + aNormal.z * c);

      vec3 worldPos = aInstPosScale.xyz + rp;

      if (aUv.x >= -1.5) {
        float windAmp = mix(0.11, 0.24, uRain) * aBend * scale;
        float wave = sin(uTime * 2.1 + worldPos.x * 0.13 + worldPos.z * 0.11 + phase);
        float wave2 = cos(uTime * 1.55 + worldPos.z * 0.19 + phase * 1.7);
        worldPos.x += wave * windAmp;
        worldPos.z += wave2 * windAmp * 0.7;

        if (uCarAlt < 2.2) {
          vec2 away = worldPos.xz - uCarPos.xz;
          float d = length(away);
          float pushRadius = 2.5;
          if (d < pushRadius && d > 0.001) {
            float push = smoothstep(pushRadius, 0.55, d) * aBend * (1.0 - clamp(uCarAlt / 2.2, 0.0, 1.0));
            vec2 dir = away / d;
            worldPos.xz += dir * push * 1.22;
            worldPos.y -= push * 0.85 * scale;
          }
        }
      }

      vWorldPos = worldPos;
      vNormal = normalize(rn);
      vColor = aColor * mix(0.90, 1.12, tint);
      vUv = aUv;
      vBend = aBend;
      gl_Position = uViewProj * vec4(worldPos, 1.0);
    }
  """.trimIndent()

  val INSTANCED_FOLIAGE_FS = """
    #version 300 es
    precision highp float;
    in vec3 vWorldPos;
    in vec3 vNormal;
    in vec3 vColor;
    in vec2 vUv;
    in float vBend;

    uniform vec3 uCamPos;
    uniform vec3 uSunDir;
    uniform vec3 uSunColor;
    uniform vec3 uFogColor;
    uniform vec3 uFlowerTint;
    uniform vec3 uPetalColor;
    uniform float uBlossom;
    uniform float uTime;
    uniform float uRain;
    uniform float uLightLevel;
    uniform float uStarry;
    uniform float uMist;
    uniform float uAmbientGlow;
    uniform int uFoliageMode;
    uniform vec4 uColorZones[4];
    uniform int uColorZoneCount;
    uniform vec4 uPaintWave;
    uniform sampler2D uAtlasTex;

    out vec4 fragColor;
    $COMMON_FOG_AND_NOISE

    void main() {
      vec3 base = vColor;
      if (vUv.x >= 0.0) {
        vec4 tex = texture(uAtlasTex, vUv);
        if (tex.a < 0.36) discard;
        vec3 texRgb = tex.rgb;
        if (uBlossom > 0.01 && vUv.y < 0.49) {
          float isPetal = step(0.68, texRgb.r) * step(texRgb.b, 0.36);
          float shade = dot(texRgb, vec3(0.35, 0.55, 0.10));
          texRgb = mix(texRgb, uPetalColor * (0.68 + 0.42 * shade), uBlossom * isPetal);
        }
        if (uFoliageMode == 3 && vUv.y < 0.49) {
          texRgb = mix(texRgb, vec3(0.95, 0.42, 0.12), 0.72);
        } else if (uFoliageMode == 4 && vUv.y < 0.49) {
          texRgb = mix(texRgb, vec3(0.84, 0.92, 1.0), 0.78);
        }
        base *= texRgb * uFlowerTint;
      } else if (vUv.x > -1.5) {
        if (uAmbientGlow > 0.5) {
          float twinkle = 0.65 + 0.35 * sin(uTime * 3.8 + vWorldPos.x * 1.7 + vWorldPos.z);
          vec3 lifeCol = mix(uPetalColor, vec3(1.0, 0.92, 0.48), uStarry);
          fragColor = vec4(lifeCol * (1.2 + uStarry * 0.6) * twinkle, 1.0);
          return;
        }
        if (vUv.x < -1.15) {
          base *= mix(vec3(1.0), uFlowerTint, 0.25);
        } else if (uFoliageMode == 2) {
          // Lavender stalks: sage green stem + vibrant violet-purple top spikes
          base = (vUv.y > 0.5) ? vec3(0.56, 0.34, 0.94) * uFlowerTint * 1.35 : vec3(0.32, 0.48, 0.30);
        } else {
          if (vUv.y > 0.5) {
            base *= uPetalColor;
          } else {
            base *= uFlowerTint;
          }
        }
      }

      vec3 n = normalize(vNormal);
      if (!gl_FrontFacing) n = -n;
      float diff = max(dot(n, normalize(uSunDir)), 0.0);
      vec3 sunCol = mix(uSunColor, vec3(0.62, 0.68, 0.78), uRain * 0.75) * (0.65 + 0.50 * uLightLevel);
      vec3 hemiSky = mix(vec3(0.50, 0.66, 0.85), vec3(0.22, 0.36, 0.66), uStarry) * (0.55 + 0.50 * uLightLevel);
      hemiSky = mix(hemiSky, vec3(0.36, 0.42, 0.52), uRain * 0.75);
      vec3 hemiGround = mix(vec3(0.22, 0.26, 0.12), vec3(0.10, 0.15, 0.24), uStarry);
      vec3 hemi = mix(hemiGround, hemiSky, n.y * 0.5 + 0.5);

      float groundAo = mix(0.62, 1.0, clamp(vBend * 1.18, 0.0, 1.0));
      vec3 lit = base * (hemi * 0.58 + sunCol * diff * 0.88) * groundAo;

      if (vUv.x >= 0.0 && vUv.y < 0.5) {
        float back = pow(max(dot(normalize(uCamPos - vWorldPos), -normalize(uSunDir)), 0.0), 1.8);
        lit += base * sunCol * (0.18 + 0.38 * back) * (1.0 - 0.55 * uRain);
      }

      lit = applySketchAndPaintRestore(lit, vWorldPos.xz, uColorZones, uColorZoneCount, uPaintWave, uTime);

      float dist = length(uCamPos - vWorldPos);
      lit = applyChapterPerspective(lit, dist, uRain, uMist, uFogColor, uStarry);
      lit = filmicToneMap(lit);
      fragColor = vec4(lit, 1.0);
    }
  """.trimIndent()

  val RAIN_VS = """
    #version 300 es
    uniform mat4 uViewProj;
    uniform vec3 uCamPos;
    uniform float uTime;
    uniform float uSnowMode;

    out float vAlpha;

    float h1(float n) { return fract(sin(n) * 43758.5453123); }

    void main() {
      int id = gl_InstanceID;
      int vert = gl_VertexID;
      float fId = float(id);

      float rx = (h1(fId * 1.17 + 0.3) - 0.5) * 44.0;
      float rz = (h1(fId * 2.31 + 1.7) - 0.5) * 44.0;
      float speed = mix(22.0 + h1(fId * 3.7) * 10.0, 2.6 + h1(fId * 3.7) * 1.8, uSnowMode);
      float sway = sin(uTime * 1.7 + fId * 0.9) * uSnowMode * 1.8;
      float ry = mod(h1(fId * 5.1) * 28.0 - uTime * speed, 28.0) - 4.0;

      vec3 center = vec3(
        uCamPos.x + mod(rx + sway - uCamPos.x + 22.0, 44.0) - 22.0,
        uCamPos.y + ry,
        uCamPos.z + mod(rz - uCamPos.z + 22.0, 44.0) - 22.0
      );

      float qw = mix(0.015, 0.085, uSnowMode);
      float qh = mix(0.95, 0.17, uSnowMode);
      vec2 quad[6] = vec2[6](
        vec2(-qw, 0.0), vec2(qw, 0.0), vec2(qw, qh),
        vec2(-qw, 0.0), vec2(qw, qh), vec2(-qw, qh)
      );
      vec2 q = quad[vert];
      vec3 toCam = normalize(vec3(uCamPos.x - center.x, 0.0, uCamPos.z - center.z));
      vec3 right = normalize(cross(vec3(0.0, 1.0, 0.0), toCam));
      vec3 pos = center + right * q.x + vec3(mix(0.08, 0.0, uSnowMode), 1.0, mix(0.04, 0.0, uSnowMode)) * q.y;

      vAlpha = mix((1.0 - abs(q.y / max(qh, 0.01) - 0.5) * 1.8) * 0.44, 0.78, uSnowMode);
      gl_Position = uViewProj * vec4(pos, 1.0);
    }
  """.trimIndent()

  val RAIN_FS = """
    #version 300 es
    precision highp float;
    in float vAlpha;
    uniform float uRain;
    uniform float uSnowMode;
    out vec4 fragColor;
    void main() {
      vec3 col = mix(vec3(0.82, 0.89, 0.98), vec3(0.97, 0.99, 1.0), uSnowMode);
      fragColor = vec4(col, max(vAlpha, 0.0) * uRain);
    }
  """.trimIndent()

  val POST_BRUSH_VS = """
    #version 300 es
    out vec2 vUv;
    void main() {
      vec2 pos[3] = vec2[3](vec2(-1.0, -1.0), vec2(3.0, -1.0), vec2(-1.0, 3.0));
      vec2 p = pos[gl_VertexID];
      vUv = p * 0.5 + 0.5;
      gl_Position = vec4(p, 0.0, 1.0);
    }
  """.trimIndent()

  val POST_BRUSH_FS = """
    #version 300 es
    precision highp float;
    in vec2 vUv;
    uniform sampler2D tScene;
    uniform vec2 uRes;
    uniform float uTime;
    uniform float uStrength;
    uniform float uRain;
    out vec4 fragColor;

    float hash(vec2 p) { return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453); }
    float noise(vec2 p) {
      vec2 i = floor(p), f = fract(p);
      f = f * f * (3.0 - 2.0 * f);
      return mix(
        mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x),
        mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x),
        f.y
      );
    }

    vec2 flow(vec2 uv) {
      vec2 p = uv * vec2(uRes.x / max(uRes.y, 1.0), 1.0);
      float a = (noise(p * 5.6 + uTime * 0.06) * 0.7 + noise(p * 15.0 - uTime * 0.05) * 0.3) * 6.2832;
      return vec2(cos(a), sin(a));
    }

    float luma(vec3 c) { return dot(c, vec3(0.299, 0.587, 0.114)); }

    void main() {
      vec2 px = 1.0 / max(uRes, vec2(1.0));
      vec3 base = texture(tScene, vUv).rgb;
      vec3 col = base;

      if (uStrength > 0.005) {
        // Keep outer viewport edges crystal clean (no outer-border smear or dark vignette frame);
        // concentrate contour-following impasto brushstrokes directly inside scene objects & forms!
        float edgeSafe = smoothstep(0.0, 0.035, min(min(vUv.x, 1.0 - vUv.x), min(vUv.y, 1.0 - vUv.y)));

        vec3 cN = texture(tScene, clamp(vUv + vec2(0.0, px.y * 1.4), 0.0, 1.0)).rgb;
        vec3 cS = texture(tScene, clamp(vUv - vec2(0.0, px.y * 1.4), 0.0, 1.0)).rgb;
        vec3 cE = texture(tScene, clamp(vUv + vec2(px.x * 1.4, 0.0), 0.0, 1.0)).rgb;
        vec3 cW = texture(tScene, clamp(vUv - vec2(px.x * 1.4, 0.0), 0.0, 1.0)).rgb;
        vec2 grad = vec2(luma(cE) - luma(cW), luma(cN) - luma(cS));
        float edgeMag = clamp(length(grad) * 7.2, 0.0, 1.0);
        vec2 swirlFlow = flow(vUv);
        vec2 tangent = (length(grad) > 0.008)
          ? mix(swirlFlow, normalize(vec2(-grad.y, grad.x)), 0.78)
          : swirlFlow;

        // Edge-preserving directional oil brushstroke blend strictly attenuated away from screen border
        float reach = edgeSafe * uStrength;
        vec2 step1 = tangent * px * 2.2 * reach;
        vec2 step2 = tangent * px * 4.4 * reach;
        vec3 s1 = texture(tScene, clamp(vUv + step1, 0.0, 1.0)).rgb;
        vec3 s2 = texture(tScene, clamp(vUv - step1, 0.0, 1.0)).rgb;
        vec3 s3 = texture(tScene, clamp(vUv + step2, 0.0, 1.0)).rgb;
        vec3 s4 = texture(tScene, clamp(vUv - step2, 0.0, 1.0)).rgb;
        vec3 strokeSmooth = base * 0.36 + (s1 + s2) * 0.22 + (s3 + s4) * 0.10;
        vec3 sharp = clamp(base + (base - (cN + cS + cE + cW) * 0.25) * 0.48, 0.0, 1.0);
        vec3 painted = mix(strokeSmooth, sharp, smoothstep(0.16, 0.58, edgeMag));
        col = mix(base, painted, reach * 0.90);

        // Bold 3D Palette-Knife Impasto Ridge Relief & Bristle Grooves across objects
        vec2 fc = vUv * uRes;
        vec2 flowSpace = vec2(dot(fc, tangent), dot(fc, vec2(-tangent.y, tangent.x)));
        float bristleWave = sin(flowSpace.y * 0.62 + noise(fc * 0.055) * 6.2);
        float strokeEnd = sin(flowSpace.x * 0.12 + noise(fc * 0.03) * 4.0);
        float ridge = bristleWave * 0.65 + strokeEnd * 0.35;
        float ridgeNext = sin((flowSpace.y + 2.0) * 0.62 + noise(fc * 0.055) * 6.2) * 0.65 + strokeEnd * 0.35;
        float reliefHighlight = (ridgeNext - ridge) * 0.115 * (0.38 + edgeMag * 0.62);
        col += vec3(1.08, 0.99, 0.85) * reliefHighlight * reach;

        // Sunlit pigment bloom + vibrant Van Gogh oil saturation + fine interior canvas weave
        vec3 bloomAcc = max(cN - 0.70, 0.0) + max(cS - 0.70, 0.0) + max(cE - 0.70, 0.0) + max(cW - 0.70, 0.0);
        col += (bloomAcc * 0.25) * 0.28 * reach;
        col = mix(vec3(luma(col)), col, 1.0 + 0.28 * uStrength);
        float weave = sin(fc.x * 1.45) * sin(fc.y * 1.45) * 0.5 + 0.5;
        float grain = noise(fc * 0.55) * 0.6 + weave * 0.4;
        col *= 1.0 - (grain - 0.5) * 0.048 * reach;
      }

      // Subtle atmospheric storm tint (no outer screen vignette!)
      float l = luma(col);
      col = mix(col, vec3(l) * vec3(0.88, 0.94, 1.06), uRain * 0.10);

      fragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
    }
  """.trimIndent()
}
