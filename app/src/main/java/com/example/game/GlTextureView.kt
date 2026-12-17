package com.example.game

import android.content.Context
import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLSurfaceView
import android.util.AttributeSet
import android.util.Log
import android.view.TextureView

/**
 * OpenGL ES 3.0 TextureView host that renders a [GLSurfaceView.Renderer] directly into
 * Compose's hardware UI layer, avoiding SurfaceView SurfaceSyncGroup timeouts and hole-punching issues.
 */
class GlTextureView @JvmOverloads constructor(
  context: Context,
  attrs: AttributeSet? = null,
  defStyleAttr: Int = 0,
) : TextureView(context, attrs, defStyleAttr), TextureView.SurfaceTextureListener {

  private var renderer: GLSurfaceView.Renderer? = null
  private var renderThread: GlRenderThread? = null
  private var isPaused = false

  init {
    isOpaque = true
    surfaceTextureListener = this
  }

  fun setRenderer(renderer: GLSurfaceView.Renderer) {
    this.renderer = renderer
    val tex = surfaceTexture
    if (tex != null && renderThread == null && width > 0 && height > 0) {
      startRenderThread(tex, width, height)
    }
  }

  fun onResume() {
    isPaused = false
    renderThread?.setPaused(false)
  }

  fun onPause() {
    isPaused = true
    renderThread?.setPaused(true)
  }

  override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
    startRenderThread(surface, width, height)
  }

  override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
    renderThread?.onSurfaceSizeChanged(width, height)
  }

  override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
    stopRenderThread()
    return true
  }

  override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit

  override fun onDetachedFromWindow() {
    stopRenderThread()
    super.onDetachedFromWindow()
  }

  private fun startRenderThread(surface: SurfaceTexture, width: Int, height: Int) {
    val activeRenderer = renderer ?: return
    stopRenderThread()
    renderThread =
      GlRenderThread(
          surfaceTexture = surface,
          initialWidth = width.coerceAtLeast(1),
          initialHeight = height.coerceAtLeast(1),
          renderer = activeRenderer,
          startPaused = isPaused,
        )
        .also { it.start() }
  }

  private fun stopRenderThread() {
    renderThread?.requestExitAndWait()
    renderThread = null
  }

  private class GlRenderThread(
    private val surfaceTexture: SurfaceTexture,
    initialWidth: Int,
    initialHeight: Int,
    private val renderer: GLSurfaceView.Renderer,
    startPaused: Boolean,
  ) : Thread("SunflowerGLThread") {

    private val lock = Object()
    private var paused = startPaused
    private var shouldExit = false
    private var pendingWidth = initialWidth
    private var pendingHeight = initialHeight
    private var sizeChanged = true

    fun setPaused(pause: Boolean) {
      synchronized(lock) {
        paused = pause
        lock.notifyAll()
      }
    }

    fun onSurfaceSizeChanged(width: Int, height: Int) {
      synchronized(lock) {
        pendingWidth = width.coerceAtLeast(1)
        pendingHeight = height.coerceAtLeast(1)
        sizeChanged = true
        lock.notifyAll()
      }
    }

    fun requestExitAndWait() {
      synchronized(lock) {
        shouldExit = true
        paused = false
        lock.notifyAll()
      }
      try {
        join(600)
      } catch (_: InterruptedException) {
        currentThread().interrupt()
      }
    }

    override fun run() {
      var display: EGLDisplay = EGL14.EGL_NO_DISPLAY
      var context: EGLContext = EGL14.EGL_NO_CONTEXT
      var surface: EGLSurface = EGL14.EGL_NO_SURFACE
      try {
        display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        if (display === EGL14.EGL_NO_DISPLAY) {
          Log.e(TAG, "eglGetDisplay failed")
          return
        }
        val version = IntArray(2)
        if (!EGL14.eglInitialize(display, version, 0, version, 1)) {
          Log.e(TAG, "eglInitialize failed")
          return
        }

        val config = chooseConfig(display) ?: run {
          Log.e(TAG, "No compatible EGLConfig found")
          return
        }

        val ctxAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE)
        context = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)
        if (context === EGL14.EGL_NO_CONTEXT || EGL14.eglGetError() != EGL14.EGL_SUCCESS) {
          Log.e(TAG, "eglCreateContext (ES3) failed: ${EGL14.eglGetError()}")
          return
        }

        val surfAttribs = intArrayOf(EGL14.EGL_NONE)
        surface = EGL14.eglCreateWindowSurface(display, config, surfaceTexture, surfAttribs, 0)
        if (surface === EGL14.EGL_NO_SURFACE) {
          Log.e(TAG, "eglCreateWindowSurface failed: ${EGL14.eglGetError()}")
          return
        }

        if (!EGL14.eglMakeCurrent(display, surface, surface, context)) {
          Log.e(TAG, "eglMakeCurrent failed: ${EGL14.eglGetError()}")
          return
        }

        renderer.onSurfaceCreated(null, null)

        while (true) {
          var w = 0
          var h = 0
          var resized = false
          synchronized(lock) {
            while (paused && !shouldExit) {
              try {
                lock.wait(100)
              } catch (_: InterruptedException) {
                if (shouldExit) break
              }
            }
            if (shouldExit) break
            if (sizeChanged) {
              w = pendingWidth
              h = pendingHeight
              sizeChanged = false
              resized = true
            }
          }
          if (shouldExit) break

          val frameStartNs = System.nanoTime()
          if (resized) {
            renderer.onSurfaceChanged(null, w, h)
          }
          renderer.onDrawFrame(null)

          if (!EGL14.eglSwapBuffers(display, surface)) {
            val err = EGL14.eglGetError()
            if (err == EGL14.EGL_BAD_SURFACE || err == EGL14.EGL_CONTEXT_LOST) {
              break
            }
          }

          val elapsedMs = (System.nanoTime() - frameStartNs) / 1_000_000L
          if (elapsedMs < 14L) {
            try {
              sleep(14L - elapsedMs)
            } catch (_: InterruptedException) {
              if (shouldExit) break
            }
          }
        }
      } catch (t: Throwable) {
        Log.e(TAG, "Render loop terminated with error", t)
      } finally {
        if (display !== EGL14.EGL_NO_DISPLAY) {
          EGL14.eglMakeCurrent(
            display,
            EGL14.EGL_NO_SURFACE,
            EGL14.EGL_NO_SURFACE,
            EGL14.EGL_NO_CONTEXT,
          )
          if (surface !== EGL14.EGL_NO_SURFACE) {
            EGL14.eglDestroySurface(display, surface)
          }
          if (context !== EGL14.EGL_NO_CONTEXT) {
            EGL14.eglDestroyContext(display, context)
          }
          EGL14.eglTerminate(display)
        }
      }
    }

    private fun chooseConfig(display: EGLDisplay): EGLConfig? {
      val candidates =
        arrayOf(
          // OpenGL ES 3.0 KHR RGBA8888 + Depth16
          intArrayOf(
            EGL14.EGL_RED_SIZE, 8,
            EGL14.EGL_GREEN_SIZE, 8,
            EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_DEPTH_SIZE, 16,
            EGL14.EGL_RENDERABLE_TYPE, EGL_OPENGL_ES3_BIT_KHR,
            EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT,
            EGL14.EGL_NONE,
          ),
          // Standard ES2 bit + Depth16 (ES3 context works with ES2_BIT on many drivers)
          intArrayOf(
            EGL14.EGL_RED_SIZE, 8,
            EGL14.EGL_GREEN_SIZE, 8,
            EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_DEPTH_SIZE, 16,
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT,
            EGL14.EGL_NONE,
          ),
          // RGB565 fallback
          intArrayOf(
            EGL14.EGL_RED_SIZE, 5,
            EGL14.EGL_GREEN_SIZE, 6,
            EGL14.EGL_BLUE_SIZE, 5,
            EGL14.EGL_DEPTH_SIZE, 16,
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT,
            EGL14.EGL_NONE,
          ),
        )
      val configs = arrayOfNulls<EGLConfig>(1)
      val numConfigs = IntArray(1)
      for (spec in candidates) {
        if (EGL14.eglChooseConfig(display, spec, 0, configs, 0, 1, numConfigs, 0) && numConfigs[0] > 0) {
          return configs[0]
        }
      }
      return null
    }

    companion object {
      private const val EGL_OPENGL_ES3_BIT_KHR = 0x0040
      private const val TAG = "GlTextureView"
    }
  }
}
