package com.example.ui.map

import android.content.Context
import android.graphics.SurfaceTexture
import android.opengl.GLES20
import android.util.Log
import android.view.TextureView
import com.example.domain.AtlasRenderStats
import com.example.domain.HdPlanetTextureBundle
import java.util.concurrent.locks.ReentrantLock
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGL11
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLContext
import javax.microedition.khronos.egl.EGLDisplay
import javax.microedition.khronos.egl.EGLSurface
import kotlin.concurrent.withLock

/**
 * Shared render snapshot updated on vsync/gestures and read lock-free by the dedicated EGL thread.
 */
class PlanetGlFrameState {
    @Volatile var centerX: Float = 0f
    @Volatile var centerYFromTop: Float = 0f
    @Volatile var radiusPx: Float = 160f
    @Volatile var yawRad: Float = 0.45f
    @Volatile var pitchRad: Float = -0.14f
    @Volatile var sunX: Float = 0.6f
    @Volatile var sunY: Float = 0.2f
    @Volatile var sunZ: Float = 0.77f
    @Volatile var timeSec: Float = 0f
    @Volatile var cloudShift: Float = 0f
    @Volatile var moonAngle: Float = 0.8f
    @Volatile var selectedRegionId: Int = 0
    @Volatile var showDayNight: Boolean = true
    @Volatile var showClouds: Boolean = true
    @Volatile var showRings: Boolean = true
    @Volatile var showMoon: Boolean = true
    @Volatile var showWaves: Boolean = true
    @Volatile var darkTheme: Boolean = false
    @Volatile var pixelScale: Float = 3f
    @Volatile var showGraticule: Boolean = false
}

/**
 * Hardware-accelerated OpenGL ES 2.0/3.0 TextureView host for the 3D Planet Globe.
 *
 * Uses TextureView (NOT GLSurfaceView) so it integrates seamlessly with Jetpack Compose:
 * - Crisp RoundedCornerShape clipping (zero hole-punch black rectangles!)
 * - Clean alpha fades, tab transitions, and ModalBottomSheet overlays on API 23–37+
 * - Dedicated EGL render thread with demand-gated wakeups (0% idle CPU/GPU when paused)
 * - Automatic graceful fallback callback if EGL initialization fails on any headless/emulated setup
 */
class PlanetGlTextureView(
    context: Context,
    private val frameState: PlanetGlFrameState,
    private val onGlInfo: (renderer: String, vramBytes: Long) -> Unit,
    private val onGlUnavailable: () -> Unit
) : TextureView(context), TextureView.SurfaceTextureListener {

    private val bundleLock = Any()
    private var renderThread: GlRenderThread? = null
    @Volatile private var pendingBundle: HdPlanetTextureBundle? = null
    @Volatile private var lastUploadedHash: String = ""

    init {
        isOpaque = true
        surfaceTextureListener = this
    }

    fun setTextureBundle(bundle: HdPlanetTextureBundle) {
        synchronized(bundleLock) {
            if (bundle.settingsHash == lastUploadedHash && pendingBundle == null) return
            pendingBundle = bundle
        }
        requestRender()
    }

    fun requestRender() {
        renderThread?.signalFrame()
    }

    fun pauseRender() {
        renderThread?.setPaused(true)
    }

    fun resumeRender() {
        renderThread?.setPaused(false)
        renderThread?.signalFrame()
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        stopThread()
        synchronized(bundleLock) {
            lastUploadedHash = ""
        }
        val thread = GlRenderThread(surface, width, height)
        renderThread = thread
        thread.start()
        thread.signalFrame()
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        renderThread?.onResize(width, height)
        renderThread?.signalFrame()
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        stopThread()
        synchronized(bundleLock) {
            pendingBundle = null
            lastUploadedHash = ""
        }
        return true
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit

    override fun onDetachedFromWindow() {
        stopThread()
        synchronized(bundleLock) {
            pendingBundle = null
            lastUploadedHash = ""
        }
        super.onDetachedFromWindow()
    }

    private fun stopThread() {
        val t = renderThread ?: return
        renderThread = null
        t.shutdown()
        try {
            t.join(80L)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
    }

    private inner class GlRenderThread(
        private val surfaceTexture: SurfaceTexture,
        initialWidth: Int,
        initialHeight: Int
    ) : Thread("DexPlanetGL") {

        private val lock = ReentrantLock()
        private val wake = lock.newCondition()
        @Volatile private var running = true
        @Volatile private var paused = false
        @Volatile private var dirty = true
        @Volatile private var viewW = initialWidth.coerceAtLeast(1)
        @Volatile private var viewH = initialHeight.coerceAtLeast(1)

        private var egl: EGL10? = null
        private var eglDisplay: EGLDisplay = EGL10.EGL_NO_DISPLAY
        private var eglContext: EGLContext = EGL10.EGL_NO_CONTEXT
        private var eglSurface: EGLSurface = EGL10.EGL_NO_SURFACE
        private var glProgram: PlanetGlProgram? = null

        fun signalFrame() {
            lock.withLock {
                dirty = true
                wake.signalAll()
            }
        }

        fun setPaused(value: Boolean) {
            lock.withLock {
                paused = value
                if (!value) dirty = true
                wake.signalAll()
            }
        }

        fun onResize(w: Int, h: Int) {
            lock.withLock {
                viewW = w.coerceAtLeast(1)
                viewH = h.coerceAtLeast(1)
                dirty = true
                wake.signalAll()
            }
        }

        fun shutdown() {
            lock.withLock {
                running = false
                wake.signalAll()
            }
        }

        override fun run() {
            if (!initEgl()) {
                post { onGlUnavailable() }
                return
            }
            val prog = PlanetGlProgram()
            if (!prog.init()) {
                releaseEgl()
                post { onGlUnavailable() }
                return
            }
            glProgram = prog
            synchronized(bundleLock) {
                lastUploadedHash = ""
            }
            // Make sure initial pending bundle uploads immediately
            var infoReported = false

            while (running) {
                var shouldDraw = false
                var w = 1
                var h = 1
                lock.withLock {
                    while (running && (paused || !dirty)) {
                        try {
                            wake.await()
                        } catch (_: InterruptedException) {
                            return@withLock
                        }
                    }
                    if (!running) return@withLock
                    shouldDraw = dirty
                    dirty = false
                    w = viewW
                    h = viewH
                }
                if (!running || !shouldDraw) continue

                val frameStartNs = System.nanoTime()

                val bundle = synchronized(bundleLock) {
                    val b = pendingBundle
                    if (b != null) pendingBundle = null
                    if (b != null && b.settingsHash != lastUploadedHash) b else null
                }
                if (bundle != null) {
                    prog.uploadBundle(bundle)
                    synchronized(bundleLock) { lastUploadedHash = bundle.settingsHash }
                    val rName = prog.glRendererName
                    val vram = prog.uploadedVramBytes
                    post { onGlInfo(rName, vram) }
                    infoReported = true
                } else if (!infoReported) {
                    val rName = prog.glRendererName
                    val vram = prog.uploadedVramBytes
                    post { onGlInfo(rName, vram) }
                    infoReported = true
                }

                prog.draw(
                    viewW = w,
                    viewH = h,
                    centerX = frameState.centerX,
                    centerYFromTop = frameState.centerYFromTop,
                    radiusPx = frameState.radiusPx,
                    yawRad = frameState.yawRad,
                    pitchRad = frameState.pitchRad,
                    sunX = frameState.sunX,
                    sunY = frameState.sunY,
                    sunZ = frameState.sunZ,
                    timeSec = frameState.timeSec,
                    cloudShift = frameState.cloudShift,
                    moonAngle = frameState.moonAngle,
                    selectedRegionId = frameState.selectedRegionId,
                    showDayNight = frameState.showDayNight,
                    showClouds = frameState.showClouds,
                    showRings = frameState.showRings,
                    showMoon = frameState.showMoon,
                    showWaves = frameState.showWaves,
                    darkTheme = frameState.darkTheme,
                    pixelScale = frameState.pixelScale,
                    showGraticule = frameState.showGraticule
                )

                val eglInst = egl
                if (eglInst != null && eglSurface !== EGL10.EGL_NO_SURFACE) {
                    val ok = eglInst.eglSwapBuffers(eglDisplay, eglSurface)
                    if (!ok) {
                        val err = eglInst.eglGetError()
                        Log.w("PlanetGlTextureView", "eglSwapBuffers failed: 0x${err.toString(16)}")
                        if (err == EGL11.EGL_CONTEXT_LOST || err == EGL10.EGL_BAD_SURFACE || err == EGL10.EGL_BAD_NATIVE_WINDOW) {
                            running = false
                            post { onGlUnavailable() }
                            break
                        }
                    }
                }
                AtlasRenderStats.recordGlobeFrame(System.nanoTime() - frameStartNs, minOf(w, h))
            }

            prog.release()
            glProgram = null
            releaseEgl()
        }

        private fun initEgl(): Boolean {
            return runCatching {
                val eglInst = EGLContext.getEGL() as EGL10
                egl = eglInst
                val disp = eglInst.eglGetDisplay(EGL10.EGL_DEFAULT_DISPLAY)
                if (disp === EGL10.EGL_NO_DISPLAY) return false
                eglDisplay = disp

                val version = IntArray(2)
                if (!eglInst.eglInitialize(disp, version)) return false

                // Prefer opaque RGB888 (saves 25% surface bandwidth on 2-3GB devices); fallback to RGBA8888
                val rgb888 = intArrayOf(
                    EGL10.EGL_RENDERABLE_TYPE, 4, // EGL_OPENGL_ES2_BIT
                    EGL10.EGL_RED_SIZE, 8,
                    EGL10.EGL_GREEN_SIZE, 8,
                    EGL10.EGL_BLUE_SIZE, 8,
                    EGL10.EGL_ALPHA_SIZE, 0,
                    EGL10.EGL_DEPTH_SIZE, 0,
                    EGL10.EGL_STENCIL_SIZE, 0,
                    EGL10.EGL_NONE
                )
                val rgba8888 = intArrayOf(
                    EGL10.EGL_RENDERABLE_TYPE, 4,
                    EGL10.EGL_RED_SIZE, 8,
                    EGL10.EGL_GREEN_SIZE, 8,
                    EGL10.EGL_BLUE_SIZE, 8,
                    EGL10.EGL_ALPHA_SIZE, 8,
                    EGL10.EGL_DEPTH_SIZE, 0,
                    EGL10.EGL_STENCIL_SIZE, 0,
                    EGL10.EGL_NONE
                )
                val configs = arrayOfNulls<EGLConfig>(1)
                val numConfig = IntArray(1)
                val choseRgb = eglInst.eglChooseConfig(disp, rgb888, configs, 1, numConfig) && numConfig[0] > 0
                if (!choseRgb && (!eglInst.eglChooseConfig(disp, rgba8888, configs, 1, numConfig) || numConfig[0] <= 0)) {
                    return false
                }
                val config = configs[0] ?: return false

                val ctxAttribs = intArrayOf(0x3098, 2, EGL10.EGL_NONE) // EGL_CONTEXT_CLIENT_VERSION = 2
                val ctx = eglInst.eglCreateContext(disp, config, EGL10.EGL_NO_CONTEXT, ctxAttribs)
                if (ctx == null || ctx === EGL10.EGL_NO_CONTEXT) {
                    releaseEgl()
                    return false
                }
                eglContext = ctx

                val surf = eglInst.eglCreateWindowSurface(disp, config, surfaceTexture, null)
                if (surf == null || surf === EGL10.EGL_NO_SURFACE) {
                    releaseEgl()
                    return false
                }
                eglSurface = surf

                if (!eglInst.eglMakeCurrent(disp, surf, surf, ctx)) {
                    releaseEgl()
                    return false
                }
                // Sanity-check GL driver availability
                val check = GLES20.glGetString(GLES20.GL_RENDERER)
                if (check.isNullOrBlank()) {
                    releaseEgl()
                    return false
                }
                true
            }.getOrElse {
                Log.w("PlanetGlTextureView", "EGL init unavailable, falling back: ${it.message}")
                releaseEgl()
                false
            }
        }

        private fun releaseEgl() {
            val eglInst = egl ?: return
            if (eglDisplay !== EGL10.EGL_NO_DISPLAY) {
                eglInst.eglMakeCurrent(eglDisplay, EGL10.EGL_NO_SURFACE, EGL10.EGL_NO_SURFACE, EGL10.EGL_NO_CONTEXT)
                if (eglSurface !== EGL10.EGL_NO_SURFACE) eglInst.eglDestroySurface(eglDisplay, eglSurface)
                if (eglContext !== EGL10.EGL_NO_CONTEXT) eglInst.eglDestroyContext(eglDisplay, eglContext)
                eglInst.eglTerminate(eglDisplay)
            }
            eglSurface = EGL10.EGL_NO_SURFACE
            eglContext = EGL10.EGL_NO_CONTEXT
            eglDisplay = EGL10.EGL_NO_DISPLAY
            egl = null
        }
    }
}
