package com.example.ui.map

import android.opengl.GLES20
import android.util.Log
import com.example.domain.HdPlanetTextureBundle
import com.example.domain.HdPlanetTextureBaker
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

/**
 * Pure-GLSL OpenGL ES 2.0 Analytic Raycast 3D Planet Engine (API 23–37+).
 *
 * Renders an ultra-smooth, anti-aliased orbital planet with:
 * - Real-time tangent-space normal-mapped terrain relief (Sobel normals from 1024×512 heightfield)
 * - Ocean Blinn-Phong + Fresnel specular sun glint with subtle animated micro-ripples
 * - Drifting domain-warped cyclonic cloud layer casting real directional offset shadows
 * - Physically inspired Rayleigh/Mie atmospheric scattering halo + warm sunset terminator
 * - Glowing amber night-side harbor/city lights + shimmering emerald-cyan polar auroras
 * - Tilted translucent planetary ice rings with Cassini division & real planet shadow occlusion
 * - Depth-sorted orbiting cratered moon with phase lighting and earthshine
 * - 3-layer parallax deep-space starfield & soft cosmic nebula backdrop
 * - Exact camera alignment with PlanetAtlasEngine.projectPoint & pickRegionAtScreenPoint
 */
class PlanetGlProgram {
    private var programId: Int = 0
    private var vboId: Int = 0

    // GPU Texture handles
    private var texAlbedo: Int = 0
    private var texNormalSpecLight: Int = 0
    private var texClouds: Int = 0
    private var texMoon: Int = 0
    private var texRegionIds: Int = 0
    private var texturesUploaded: Boolean = false
    private var lastMoonSeed: Long = Long.MIN_VALUE

    // Decoupled upload hashes to skip redundant GPU transfers on layer/cloud/theme changes
    private var lastNormalHash: String = ""
    private var lastCloudHash: String = ""
    private var lastPickHash: String = ""
    private var lastTexW: Int = 0
    private var lastTexH: Int = 0
    private var lastCloudW: Int = 0
    private var lastCloudH: Int = 0
    private var lastPickW: Int = 0
    private var lastPickH: Int = 0

    // Virtual-pixel internal FBO (1:1 texel-exact DS pixel scale -> 4x-9x fewer fragment invocations!)
    private var fboId: Int = 0
    private var fboTexId: Int = 0
    private var fboW: Int = 0
    private var fboH: Int = 0
    private var blitProgId: Int = 0
    private var aBlitPosLoc: Int = -1
    private var uBlitTexLoc: Int = -1
    private var uBlitUvScaleLoc: Int = -1

    // Reusable direct native buffers & scratch arrays (zero per-upload/release alloc churn!)
    private var rgbaDirectBuf: ByteBuffer? = null
    private var alphaDirectBuf: ByteBuffer? = null
    private var rgbaPackScratch: IntArray = IntArray(0)
    private var regByteScratch: ByteArray = ByteArray(0)
    private val singleIdBuf: IntArray = IntArray(1)

    private fun obtainRgbaBuffer(byteCount: Int): ByteBuffer {
        val existing = rgbaDirectBuf
        if (existing != null && existing.capacity() >= byteCount) {
            existing.clear()
            existing.limit(byteCount)
            return existing
        }
        return ByteBuffer.allocateDirect(byteCount).order(ByteOrder.nativeOrder()).also {
            rgbaDirectBuf = it
        }
    }

    private fun obtainAlphaBuffer(byteCount: Int): ByteBuffer {
        val existing = alphaDirectBuf
        if (existing != null && existing.capacity() >= byteCount) {
            existing.clear()
            existing.limit(byteCount)
            return existing
        }
        return ByteBuffer.allocateDirect(byteCount).order(ByteOrder.nativeOrder()).also {
            alphaDirectBuf = it
        }
    }

    // Attribute & Uniform locations
    private var aPosLoc: Int = -1
    private var uResLoc: Int = -1
    private var uCenterLoc: Int = -1
    private var uRadiusLoc: Int = -1
    private var uYawPitchLoc: Int = -1
    private var uSunDirLoc: Int = -1
    private var uTimeCloudMoonLoc: Int = -1 // x=time, y=cloudShift, z=moonAngle, w=selectedRegNorm
    private var uFlagsLoc: Int = -1         // x=dayNight, y=clouds, z=rings, w=moon
    private var uFlags2Loc: Int = -1        // x=waves, y=darkTheme, z=hasSelection|graticule, w=effScale
    private var uViewDirWorldLoc: Int = -1
    private var uRingNormalViewLoc: Int = -1
    private var uMoonViewPosLoc: Int = -1
    private var uMoonDirEclipseLoc: Int = -1 // xyz=moonDirWorld, w=sunMoonAlign
    private var uPickTexelLoc: Int = -1
    private var uTexAlbedoLoc: Int = -1
    private var uTexNormalLoc: Int = -1
    private var uTexCloudLoc: Int = -1
    private var uTexMoonLoc: Int = -1
    private var uTexRegionLoc: Int = -1

    var glRendererName: String = "Unknown GPU"
        private set
    var glVersionName: String = "OpenGL ES 2.0"
        private set
    var uploadedVramBytes: Long = 0L
        private set

    private val quadBuffer: FloatBuffer = ByteBuffer
        .allocateDirect(8 * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f))
            position(0)
        }

    fun init(): Boolean {
        glRendererName = runCatching { GLES20.glGetString(GLES20.GL_RENDERER) }.getOrNull() ?: "GPU"
        glVersionName = runCatching { GLES20.glGetString(GLES20.GL_VERSION) }.getOrNull() ?: "ES 2.0"

        val vert = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val frag = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        if (vert == 0 || frag == 0) {
            if (vert != 0) GLES20.glDeleteShader(vert)
            if (frag != 0) GLES20.glDeleteShader(frag)
            return false
        }

        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vert)
        GLES20.glAttachShader(prog, frag)
        GLES20.glLinkProgram(prog)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, singleIdBuf, 0)
        GLES20.glDeleteShader(vert)
        GLES20.glDeleteShader(frag)
        if (singleIdBuf[0] == 0) {
            Log.e("PlanetGlProgram", "Program link failed: ${GLES20.glGetProgramInfoLog(prog)}")
            GLES20.glDeleteProgram(prog)
            return false
        }
        programId = prog

        GLES20.glGenBuffers(1, singleIdBuf, 0)
        vboId = singleIdBuf[0]
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, 8 * 4, quadBuffer, GLES20.GL_STATIC_DRAW)

        val tex = IntArray(5)
        GLES20.glGenTextures(5, tex, 0)
        texAlbedo = tex[0]
        texNormalSpecLight = tex[1]
        texClouds = tex[2]
        texMoon = tex[3]
        texRegionIds = tex[4]

        aPosLoc = GLES20.glGetAttribLocation(prog, "aPos")
        uResLoc = GLES20.glGetUniformLocation(prog, "uRes")
        uCenterLoc = GLES20.glGetUniformLocation(prog, "uCenter")
        uRadiusLoc = GLES20.glGetUniformLocation(prog, "uRadius")
        uYawPitchLoc = GLES20.glGetUniformLocation(prog, "uYawPitch")
        uSunDirLoc = GLES20.glGetUniformLocation(prog, "uSunDir")
        uTimeCloudMoonLoc = GLES20.glGetUniformLocation(prog, "uTimeCloudMoon")
        uFlagsLoc = GLES20.glGetUniformLocation(prog, "uFlags")
        uFlags2Loc = GLES20.glGetUniformLocation(prog, "uFlags2")
        uViewDirWorldLoc = GLES20.glGetUniformLocation(prog, "uViewDirWorld")
        uRingNormalViewLoc = GLES20.glGetUniformLocation(prog, "uRingNormalView")
        uMoonViewPosLoc = GLES20.glGetUniformLocation(prog, "uMoonViewPos")
        uMoonDirEclipseLoc = GLES20.glGetUniformLocation(prog, "uMoonDirEclipse")
        uPickTexelLoc = GLES20.glGetUniformLocation(prog, "uPickTexel")
        uTexAlbedoLoc = GLES20.glGetUniformLocation(prog, "uTexAlbedo")
        uTexNormalLoc = GLES20.glGetUniformLocation(prog, "uTexNormal")
        uTexCloudLoc = GLES20.glGetUniformLocation(prog, "uTexCloud")
        uTexMoonLoc = GLES20.glGetUniformLocation(prog, "uTexMoon")
        uTexRegionLoc = GLES20.glGetUniformLocation(prog, "uTexRegion")

        // Compile tiny nearest-neighbor blit program for virtual-pixel FBO upscaling
        val bVert = compileShader(GLES20.GL_VERTEX_SHADER, BLIT_VERTEX_SHADER)
        val bFrag = compileShader(GLES20.GL_FRAGMENT_SHADER, BLIT_FRAGMENT_SHADER)
        if (bVert != 0 && bFrag != 0) {
            val bProg = GLES20.glCreateProgram()
            GLES20.glAttachShader(bProg, bVert)
            GLES20.glAttachShader(bProg, bFrag)
            GLES20.glLinkProgram(bProg)
            GLES20.glGetProgramiv(bProg, GLES20.GL_LINK_STATUS, singleIdBuf, 0)
            GLES20.glDeleteShader(bVert)
            GLES20.glDeleteShader(bFrag)
            if (singleIdBuf[0] != 0) {
                blitProgId = bProg
                aBlitPosLoc = GLES20.glGetAttribLocation(bProg, "aPos")
                uBlitTexLoc = GLES20.glGetUniformLocation(bProg, "uTex")
                uBlitUvScaleLoc = GLES20.glGetUniformLocation(bProg, "uUvScale")
            } else {
                GLES20.glDeleteProgram(bProg)
            }
        } else {
            if (bVert != 0) GLES20.glDeleteShader(bVert)
            if (bFrag != 0) GLES20.glDeleteShader(bFrag)
        }

        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        return true
    }

    private fun ensureFbo(targetW: Int, targetH: Int): Boolean {
        if (blitProgId == 0) return false
        if (fboId != 0 && fboTexId != 0 && fboW == targetW && fboH == targetH) return true
        releaseFbo()
        GLES20.glGenTextures(1, singleIdBuf, 0)
        fboTexId = singleIdBuf[0]
        GLES20.glGenFramebuffers(1, singleIdBuf, 0)
        fboId = singleIdBuf[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, fboTexId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_NEAREST)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_NEAREST)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, targetW, targetH, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null)
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fboId)
        GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_TEXTURE_2D, fboTexId, 0)
        val status = GLES20.glCheckFramebufferStatus(GLES20.GL_FRAMEBUFFER)
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
        if (status != GLES20.GL_FRAMEBUFFER_COMPLETE) {
            releaseFbo()
            return false
        }
        fboW = targetW
        fboH = targetH
        return true
    }

    private fun releaseFbo() {
        if (fboId != 0) {
            singleIdBuf[0] = fboId
            GLES20.glDeleteFramebuffers(1, singleIdBuf, 0)
            fboId = 0
        }
        if (fboTexId != 0) {
            singleIdBuf[0] = fboTexId
            GLES20.glDeleteTextures(1, singleIdBuf, 0)
            fboTexId = 0
        }
        fboW = 0
        fboH = 0
    }

    /** Uploads direct lossless RGBA ByteBuffers with GL_NEAREST, reusing native buffers & skipping unchanged layers. */
    fun uploadBundle(bundle: HdPlanetTextureBundle) {
        if (programId == 0) return

        val sameMainDims = (bundle.width == lastTexW && bundle.height == lastTexH)
        // 1. Albedo + Elevation Height (always updated when bundle hash changed)
        uploadRgbaIntArray(texAlbedo, bundle.width, bundle.height, bundle.albedoHeightArgb, linear = false, useSubImage = sameMainDims && texturesUploaded)

        // 2. Sobel Normals + Water Specular + Night Lights (skip when geometry unchanged!)
        if (!texturesUploaded || bundle.normalHash != lastNormalHash || !sameMainDims) {
            uploadRgbaIntArray(texNormalSpecLight, bundle.width, bundle.height, bundle.normalWaterLightArgb, linear = false, useSubImage = sameMainDims && texturesUploaded)
            lastNormalHash = bundle.normalHash
        }
        lastTexW = bundle.width
        lastTexH = bundle.height

        // 3. Seamless Cloud Layer (skip when cloud seed+density unchanged!)
        val sameCloudDims = (bundle.cloudWidth == lastCloudW && bundle.cloudHeight == lastCloudH)
        if (!texturesUploaded || bundle.cloudHash != lastCloudHash || !sameCloudDims) {
            uploadAlphaByteArray(texClouds, bundle.cloudWidth, bundle.cloudHeight, bundle.cloudAlpha, linear = false, useSubImage = sameCloudDims && texturesUploaded)
            lastCloudHash = bundle.cloudHash
            lastCloudW = bundle.cloudWidth
            lastCloudH = bundle.cloudHeight
        }

        // 4. Exact Region ID mask (skip when world layout unchanged!)
        val pickCount = bundle.pickWidth * bundle.pickHeight
        val samePickDims = (bundle.pickWidth == lastPickW && bundle.pickHeight == lastPickH)
        if (!texturesUploaded || bundle.pickHash != lastPickHash || !samePickDims) {
            if (regByteScratch.size < pickCount) regByteScratch = ByteArray(pickCount)
            val src = bundle.regionIdMap
            for (i in 0 until pickCount) {
                regByteScratch[i] = (src[i].toInt() and 0xFF).toByte()
            }
            uploadAlphaByteArray(texRegionIds, bundle.pickWidth, bundle.pickHeight, regByteScratch, linear = false, useSubImage = samePickDims && texturesUploaded)
            lastPickHash = bundle.pickHash
            lastPickW = bundle.pickWidth
            lastPickH = bundle.pickHeight
        }

        val moonSeed = bundle.planetaryAtlas.settings.seed
        if (lastMoonSeed != moonSeed) {
            val moonPixels = HdPlanetTextureBaker.bakeMoonTexture(moonSeed)
            uploadRgbaIntArray(
                texMoon,
                HdPlanetTextureBaker.MOON_W,
                HdPlanetTextureBaker.MOON_H,
                moonPixels,
                linear = false,
                useSubImage = texturesUploaded && lastMoonSeed != Long.MIN_VALUE
            )
            lastMoonSeed = moonSeed
        }

        uploadedVramBytes = bundle.approxGpuBytes + (HdPlanetTextureBaker.MOON_W * HdPlanetTextureBaker.MOON_H * 4L)
        texturesUploaded = true
    }

    fun uploadMoonIfNeeded(seed: Long) {
        if (programId == 0 || lastMoonSeed == seed) return
        val moonPixels = HdPlanetTextureBaker.bakeMoonTexture(seed)
        uploadRgbaIntArray(
            texMoon,
            HdPlanetTextureBaker.MOON_W,
            HdPlanetTextureBaker.MOON_H,
            moonPixels,
            linear = false,
            useSubImage = texturesUploaded && lastMoonSeed != Long.MIN_VALUE
        )
        lastMoonSeed = seed
    }

    private fun uploadRgbaIntArray(texId: Int, w: Int, h: Int, pixels: IntArray, linear: Boolean, useSubImage: Boolean) {
        val count = w * h
        val totalBytes = count * 4
        if (rgbaPackScratch.size < count) rgbaPackScratch = IntArray(count)
        val dst = rgbaPackScratch
        // Little-endian RGBA memory order: byte[0]=R, byte[1]=G, byte[2]=B, byte[3]=A
        if (ByteOrder.nativeOrder() === ByteOrder.LITTLE_ENDIAN) {
            for (i in 0 until count) {
                val c = pixels[i]
                dst[i] = (c and -0xff0100) or ((c and 0x000000FF) shl 16) or ((c ushr 16) and 0x000000FF)
            }
        } else {
            for (i in 0 until count) {
                val c = pixels[i]
                dst[i] = (c shl 8) or ((c ushr 24) and 0xFF)
            }
        }
        val buf = obtainRgbaBuffer(totalBytes)
        val intBuf = buf.asIntBuffer()
        intBuf.put(dst, 0, count)
        buf.position(0)
        val filter = if (linear) GLES20.GL_LINEAR else GLES20.GL_NEAREST
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 1)
        if (useSubImage) {
            GLES20.glTexSubImage2D(GLES20.GL_TEXTURE_2D, 0, 0, 0, w, h, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, buf)
        } else {
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, filter)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, filter)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, w, h, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, buf)
        }
    }

    private fun uploadAlphaByteArray(texId: Int, w: Int, h: Int, data: ByteArray, linear: Boolean, useSubImage: Boolean) {
        val totalBytes = w * h
        val buf = obtainAlphaBuffer(totalBytes)
        buf.put(data, 0, totalBytes)
        buf.position(0)
        val filter = if (linear) GLES20.GL_LINEAR else GLES20.GL_NEAREST
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glPixelStorei(GLES20.GL_UNPACK_ALIGNMENT, 1)
        if (useSubImage) {
            GLES20.glTexSubImage2D(GLES20.GL_TEXTURE_2D, 0, 0, 0, w, h, GLES20.GL_LUMINANCE, GLES20.GL_UNSIGNED_BYTE, buf)
        } else {
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, filter)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, filter)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_LUMINANCE, w, h, 0, GLES20.GL_LUMINANCE, GLES20.GL_UNSIGNED_BYTE, buf)
        }
    }

    fun draw(
        viewW: Int,
        viewH: Int,
        centerX: Float,
        centerYFromTop: Float,
        radiusPx: Float,
        yawRad: Float,
        pitchRad: Float,
        sunX: Float,
        sunY: Float,
        sunZ: Float,
        timeSec: Float,
        cloudShift: Float,
        moonAngle: Float,
        selectedRegionId: Int,
        showDayNight: Boolean,
        showClouds: Boolean,
        showRings: Boolean,
        showMoon: Boolean,
        showWaves: Boolean,
        darkTheme: Boolean,
        pixelScale: Float = 3f,
        showGraticule: Boolean = false
    ) {
        if (programId == 0 || !texturesUploaded) {
            GLES20.glClearColor(0.03f, 0.05f, 0.11f, 1f)
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
            return
        }

        // Precompute frame invariants once on CPU instead of repeating on every GPU pixel!
        val clampedScale = pixelScale.coerceIn(1f, 6f)
        val intScale = clampedScale.toInt().coerceAtLeast(1)
        val useFbo = intScale >= 2 && viewW >= 64 && viewH >= 64 &&
            ensureFbo((viewW + intScale - 1) / intScale, (viewH + intScale - 1) / intScale)
        val rtW = if (useFbo) fboW else viewW
        val rtH = if (useFbo) fboH else viewH
        val rtScale = if (useFbo) 1f else clampedScale
        val invDiv = if (useFbo) 1f / intScale.toFloat() else 1f

        val cy = kotlin.math.cos(yawRad)
        val sy = kotlin.math.sin(yawRad)
        val cp = kotlin.math.cos(pitchRad)
        val sp = kotlin.math.sin(pitchRad)
        val sunLen = kotlin.math.sqrt(sunX * sunX + sunY * sunY + sunZ * sunZ).coerceAtLeast(1e-5f)
        val snx = sunX / sunLen; val sny = sunY / sunLen; val snz = sunZ / sunLen

        // viewToWorld(0,0,1)
        val vdRy = -sp; val vdRz = cp
        val vdWx = vdRz * sy; val vdWy = vdRy; val vdWz = vdRz * cy
        // Ring normal world->view (rTilt = 0.14)
        val rnWx = kotlin.math.sin(0.14f); val rnWy = kotlin.math.cos(0.14f)
        val rnVx = rnWx * cy
        val rnVz1 = rnWx * sy
        val rnVy = rnWy * cp + rnVz1 * sp
        val rnVz = -rnWy * sp + rnVz1 * cp
        val rnLen = kotlin.math.sqrt(rnVx * rnVx + rnVy * rnVy + rnVz * rnVz).coerceAtLeast(1e-5f)
        // Orbiting moon view position (orbitR = 1.62)
        val mwX = kotlin.math.cos(moonAngle) * 1.62f
        val mwY = kotlin.math.sin(moonAngle * 0.7f) * 0.30f + 0.20f
        val mwZ = kotlin.math.sin(moonAngle) * 1.62f
        val mvX = mwX * cy - mwZ * sy
        val mvZ1 = mwX * sy + mwZ * cy
        val mvY = mwY * cp + mvZ1 * sp
        val mvZ = -mwY * sp + mvZ1 * cp
        // Eclipse moon world dir aligned with visible moon orbit
        val meLen = kotlin.math.sqrt(mwX * mwX + mwY * mwY + mwZ * mwZ).coerceAtLeast(1e-5f)
        val mdX = mwX / meLen; val mdY = mwY / meLen; val mdZ = mwZ / meLen
        val mSunAlign = mdX * snx + mdY * sny + mdZ * snz

        if (useFbo) {
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fboId)
        }
        GLES20.glViewport(0, 0, rtW, rtH)
        GLES20.glUseProgram(programId)

        GLES20.glUniform2f(uResLoc, rtW.toFloat(), rtH.toFloat())
        // Convert Compose top-origin centerY to OpenGL bottom-origin gl_FragCoord.y!
        GLES20.glUniform2f(uCenterLoc, centerX * invDiv, (viewH - centerYFromTop) * invDiv)
        GLES20.glUniform1f(uRadiusLoc, (radiusPx * invDiv).coerceAtLeast(12f))
        GLES20.glUniform2f(uYawPitchLoc, yawRad, pitchRad)
        GLES20.glUniform3f(uSunDirLoc, snx, sny, snz)
        GLES20.glUniform4f(
            uTimeCloudMoonLoc,
            timeSec,
            cloudShift,
            moonAngle,
            (selectedRegionId.coerceIn(0, 255)) / 255f
        )
        GLES20.glUniform4f(
            uFlagsLoc,
            if (showDayNight) 1f else 0f,
            if (showClouds) 1f else 0f,
            if (showRings) 1f else 0f,
            if (showMoon) 1f else 0f
        )
        val selFlag = if (selectedRegionId > 0) 1f else 0f
        val gratFlag = if (showGraticule) 2f else 0f
        GLES20.glUniform4f(
            uFlags2Loc,
            if (showWaves) 1f else 0f,
            if (darkTheme) 1f else 0f,
            selFlag + gratFlag,
            rtScale
        )
        GLES20.glUniform3f(uViewDirWorldLoc, vdWx, vdWy, vdWz)
        GLES20.glUniform3f(uRingNormalViewLoc, rnVx / rnLen, rnVy / rnLen, rnVz / rnLen)
        GLES20.glUniform3f(uMoonViewPosLoc, mvX, mvY, mvZ)
        GLES20.glUniform4f(uMoonDirEclipseLoc, mdX, mdY, mdZ, mSunAlign)
        val pickDu = if (lastPickW > 0) 1f / lastPickW.toFloat() else 0.00390625f
        val pickDv = if (lastPickH > 0) 1f / lastPickH.toFloat() else 0.0078125f
        GLES20.glUniform2f(uPickTexelLoc, pickDu, pickDv)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texAlbedo)
        GLES20.glUniform1i(uTexAlbedoLoc, 0)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texNormalSpecLight)
        GLES20.glUniform1i(uTexNormalLoc, 1)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE2)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texClouds)
        GLES20.glUniform1i(uTexCloudLoc, 2)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE3)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texMoon)
        GLES20.glUniform1i(uTexMoonLoc, 3)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE4)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texRegionIds)
        GLES20.glUniform1i(uTexRegionLoc, 4)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glEnableVertexAttribArray(aPosLoc)
        GLES20.glVertexAttribPointer(aPosLoc, 2, GLES20.GL_FLOAT, false, 0, 0)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDisableVertexAttribArray(aPosLoc)

        if (useFbo) {
            // Blit virtual-pixel FBO upward to full screen with exact GL_NEAREST crispness
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0)
            GLES20.glViewport(0, 0, viewW, viewH)
            GLES20.glUseProgram(blitProgId)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, fboTexId)
            GLES20.glUniform1i(uBlitTexLoc, 0)
            val uvW = (viewW.toFloat() / (fboW * intScale).toFloat()).coerceIn(0.01f, 1f)
            val uvH = (viewH.toFloat() / (fboH * intScale).toFloat()).coerceIn(0.01f, 1f)
            GLES20.glUniform2f(uBlitUvScaleLoc, uvW, uvH)
            GLES20.glEnableVertexAttribArray(aBlitPosLoc)
            GLES20.glVertexAttribPointer(aBlitPosLoc, 2, GLES20.GL_FLOAT, false, 0, 0)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            GLES20.glDisableVertexAttribArray(aBlitPosLoc)
        }
    }

    fun release() {
        releaseFbo()
        if (blitProgId != 0) {
            GLES20.glDeleteProgram(blitProgId)
            blitProgId = 0
        }
        if (programId != 0) {
            GLES20.glDeleteProgram(programId)
            programId = 0
        }
        if (vboId != 0) {
            singleIdBuf[0] = vboId
            GLES20.glDeleteBuffers(1, singleIdBuf, 0)
            vboId = 0
        }
        val tex = intArrayOf(texAlbedo, texNormalSpecLight, texClouds, texMoon, texRegionIds)
        GLES20.glDeleteTextures(5, tex, 0)
        texAlbedo = 0; texNormalSpecLight = 0; texClouds = 0; texMoon = 0; texRegionIds = 0
        texturesUploaded = false
        lastMoonSeed = Long.MIN_VALUE
        lastNormalHash = ""
        lastCloudHash = ""
        lastPickHash = ""
        rgbaDirectBuf = null
        alphaDirectBuf = null
        rgbaPackScratch = IntArray(0)
        regByteScratch = ByteArray(0)
        uploadedVramBytes = 0L
    }

    private fun compileShader(type: Int, source: String): Int {
        val id = GLES20.glCreateShader(type)
        GLES20.glShaderSource(id, source)
        GLES20.glCompileShader(id)
        GLES20.glGetShaderiv(id, GLES20.GL_COMPILE_STATUS, singleIdBuf, 0)
        if (singleIdBuf[0] == 0) {
            Log.e("PlanetGlProgram", "Shader compile failed ($type): ${GLES20.glGetShaderInfoLog(id)}")
            GLES20.glDeleteShader(id)
            return 0
        }
        return id
    }

    companion object {
        private const val VERTEX_SHADER = """
            attribute vec2 aPos;
            void main() {
                gl_Position = vec4(aPos, 0.0, 1.0);
            }
        """

        /**
         * Crisp DS Gen 4-5 Pixel-Art GLSL ES 2.0 3D Planet Shader.
         * - Integer-snapped virtual pixel grid (uFlags2.w = pixelScale)
         * - 4x4 Bayer ordered dithering across terminator, sky band, clouds, rings & rim
         * - Quantized cel-shaded lighting + crisp 1px dark outline silhouette
         * - Exact rotation alignment with PlanetAtlasEngine.projectPoint & pickRegionAtScreenPoint
         */
        private const val BLIT_VERTEX_SHADER = """
            attribute vec2 aPos;
            varying vec2 vUv;
            uniform vec2 uUvScale;
            void main() {
                vUv = (aPos * 0.5 + 0.5) * uUvScale;
                gl_Position = vec4(aPos, 0.0, 1.0);
            }
        """

        private const val BLIT_FRAGMENT_SHADER = """
            precision mediump float;
            varying vec2 vUv;
            uniform sampler2D uTex;
            void main() {
                gl_FragColor = texture2D(uTex, vUv);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision highp float;

            uniform vec2 uRes;
            uniform vec2 uCenter;
            uniform float uRadius;
            uniform vec2 uYawPitch;       // x = yawRad, y = pitchRad
            uniform vec3 uSunDir;         // pre-normalized world-space sun unit vector
            uniform vec4 uTimeCloudMoon;  // x=timeSec, y=cloudShift, z=moonAngle, w=selectedReg/255
            uniform vec4 uFlags;          // x=dayNight, y=clouds, z=rings, w=moon
            uniform vec4 uFlags2;         // x=waves, y=darkTheme, z=hasSelection|graticule, w=pixelScale
            uniform vec3 uViewDirWorld;   // hoisted camera view dir in world space
            uniform vec3 uRingNormalView; // hoisted tilted ring normal in view space
            uniform vec3 uMoonViewPos;    // hoisted moon center in view space
            uniform vec4 uMoonDirEclipse; // xyz=moonDirWorld, w=sunMoonAlign
            uniform vec2 uPickTexel;      // (1/pickW, 1/pickH)

            uniform sampler2D uTexAlbedo;
            uniform sampler2D uTexNormal;
            uniform sampler2D uTexCloud;
            uniform sampler2D uTexMoon;
            uniform sampler2D uTexRegion;

            const float INV_2PI = 0.15915494309;
            const float INV_PI = 0.31830988618;

            mediump float hash21(vec2 p) {
                p = fract(p * vec2(123.34, 456.21));
                p += dot(p, p + 45.32);
                return fract(p.x * p.y);
            }

            // Exact branch-free GLSL ES 2.0 4x4 Bayer threshold (zero warp divergence)
            mediump float bayer4(vec2 pix) {
                vec2 p = mod(floor(pix), 4.0);
                vec2 pLo = mod(p, 2.0);
                vec2 pHi = floor(p * 0.5);
                mediump float m0 = 2.0 * abs(pLo.x - pLo.y) + pLo.y;
                mediump float m1 = 2.0 * abs(pHi.x - pHi.y) + pHi.y;
                return (4.0 * m0 + m1 + 0.5) * 0.0625;
            }

            mediump vec3 quantizeDs(mediump vec3 c) {
                return floor(clamp(c, 0.0, 1.0) * 18.0 + 0.5) * 0.05555556;
            }

            vec3 viewToWorld(vec3 v, float cy, float sy, float cp, float sp) {
                float ry = v.y * cp - v.z * sp;
                float rz = v.y * sp + v.z * cp;
                return vec3(v.x * cy + rz * sy, ry, -v.x * sy + rz * cy);
            }

            vec2 dirToEquirect(vec3 d) {
                float lenXZ = abs(d.x) + abs(d.z);
                float u = (lenXZ < 0.00001) ? 0.5 : (0.5 + atan(d.x, d.z) * INV_2PI);
                float v = 0.5 - asin(clamp(d.y, -1.0, 1.0)) * INV_PI;
                return vec2(u, v);
            }

            mediump vec3 renderPixelSpace(vec2 pix, float yaw, float pitch, float timeSec, mediump float dither, mediump float isDark) {
                vec2 vRes = max(uRes / max(uFlags2.w, 1.0), vec2(1.0));
                vec2 uv = pix / vRes;
                mediump float band = clamp(uv.y * 0.85 + 0.08 + dither * 0.14, 0.0, 1.0);
                mediump vec3 skyDeep = mix(vec3(0.055, 0.082, 0.176), vec3(0.028, 0.044, 0.105), isDark);
                mediump vec3 skyMid  = mix(vec3(0.082, 0.125, 0.255), vec3(0.048, 0.072, 0.165), isDark);
                mediump vec3 skyLite = mix(vec3(0.118, 0.176, 0.330), vec3(0.072, 0.110, 0.228), isDark);
                mediump vec3 col = (band < 0.42) ? skyDeep : (band < 0.78) ? skyMid : skyLite;

                mediump float diag = abs((uv.y - 0.52) + (uv.x - 0.5) * 0.42);
                if (diag < 0.14 && dither > diag * 5.8 + 0.18) {
                    col += vec3(0.045, 0.068, 0.125);
                }

                for (int layer = 0; layer < 2; layer++) {
                    float fl = float(layer);
                    float speed = 18.0 + fl * 26.0;
                    vec2 shift = floor(vec2(yaw * speed, -pitch * (speed * 0.65)));
                    mediump float rnd = hash21(pix + shift + fl * 31.7);
                    mediump float thresh = 0.992 - fl * 0.004;
                    if (rnd > thresh) {
                        mediump float stepBlink = step(0.28, fract(timeSec * 0.45 + rnd * 19.0));
                        mediump vec3 sCol = (rnd > 0.996)
                            ? vec3(1.0, 0.95, 0.72)
                            : vec3(0.76, 0.89, 1.0);
                        col = mix(col, sCol, (fl < 0.5) ? (0.72 + 0.28 * stepBlink) : (0.50 + 0.30 * stepBlink));
                    }
                }
                return col;
            }

            mediump vec4 samplePixelRings(vec2 p, float cy, float sy, float cp, float sp, float wantFront, mediump float dither) {
                if (uFlags.z < 0.5 || dot(p, p) > 3.25) return vec4(0.0);
                float denom = -uRingNormalView.z;
                if (abs(denom) < 0.02) return vec4(0.0);
                float t = -(p.x * uRingNormalView.x + p.y * uRingNormalView.y + 3.0 * uRingNormalView.z) / denom;
                if (t <= 0.0) return vec4(0.0);
                vec3 hitView = vec3(p.x, p.y, 3.0 - t);
                if (abs(step(0.0, hitView.z) - wantFront) > 0.1) return vec4(0.0);

                float dist = length(hitView);
                if (dist < 1.24 || dist > 1.78) return vec4(0.0);
                float rn = (dist - 1.24) * 1.85185185;
                if (rn > 0.57 && rn < 0.65) return vec4(0.0);
                mediump float alpha = (rn < 0.08 || rn > 0.92) ? 0.38 : (rn < 0.57 ? 0.78 : 0.62);
                if (dither > alpha) return vec4(0.0);

                mediump vec3 iceCol = (fract(rn * 9.0) > 0.45) ? vec3(0.84, 0.88, 0.94) : vec3(0.95, 0.88, 0.76);
                vec3 hitWorld = viewToWorld(hitView, cy, sy, cp, sp);
                float projSun = dot(hitWorld, uSunDir);
                mediump float shadow = 1.0;
                if (uFlags.x > 0.5 && projSun < 0.0) {
                    vec3 perp = hitWorld - uSunDir * projSun;
                    if (dot(perp, perp) < 1.0) shadow = 0.24;
                }
                return vec4(iceCol * shadow, 1.0);
            }

            mediump vec4 samplePixelMoon(vec2 p, float cy, float sy, float cp, float sp, float wantFront, mediump float dither, float pxStep) {
                if (uFlags.w < 0.5) return vec4(0.0);
                if (abs(step(0.0, uMoonViewPos.z) - wantFront) > 0.1) return vec4(0.0);
                vec2 rel = (p - uMoonViewPos.xy) * 5.5555556; // / 0.18
                float r2 = dot(rel, rel);
                if (r2 > 1.0) return vec4(0.0);

                float dist = sqrt(r2);
                if (dist > 1.0 - (pxStep * 5.5555556) * 1.15) {
                    return vec4(vec3(0.08, 0.11, 0.19), 1.0);
                }

                float mz = sqrt(max(1.0 - r2, 0.0));
                vec3 mNormalWorld = normalize(viewToWorld(vec3(rel.x, rel.y, mz), cy, sy, cp, sp));
                vec2 mUv = dirToEquirect(mNormalWorld);
                mUv.x += uTimeCloudMoon.z * INV_2PI;
                mediump vec4 mTex = texture2D(uTexMoon, mUv);
                mediump float ndl = dot(mNormalWorld, uSunDir);
                mediump vec3 mLight;
                if (uFlags.x > 0.5) {
                    mediump float ld = ndl + (dither - 0.5) * 0.16;
                    if (ld > 0.42) {
                        mLight = vec3(1.08, 1.06, 1.02);
                    } else if (ld > 0.05) {
                        mLight = vec3(0.76, 0.78, 0.82);
                    } else {
                        mediump float earthFacing = clamp(dot(mNormalWorld, -uMoonDirEclipse.xyz), 0.0, 1.0);
                        mediump float shine = step(0.35, earthFacing + (dither - 0.5) * 0.22) * earthFacing;
                        mLight = vec3(0.20, 0.24, 0.34) + vec3(0.10, 0.26, 0.34) * shine;
                    }
                } else {
                    mLight = (ndl > 0.25) ? vec3(1.05) : vec3(0.74);
                }
                return vec4(quantizeDs(mTex.rgb * mLight * (0.86 + mTex.a * 0.22)), 1.0);
            }

            void main() {
                float scale = max(uFlags2.w, 1.0);
                vec2 pix = floor(gl_FragCoord.xy / scale);
                vec2 snappedFrag = pix * scale + 0.5 * scale;
                vec2 p = (snappedFrag - uCenter) / max(uRadius, 1.0);
                float pxStep = scale / max(uRadius, 1.0);
                float r2 = dot(p, p);
                float r = sqrt(r2);
                mediump float dither = bayer4(pix);

                float cy = cos(uYawPitch.x);
                float sy = sin(uYawPitch.x);
                float cp = cos(uYawPitch.y);
                float sp = sin(uYawPitch.y);
                float timeSec = uTimeCloudMoon.x;

                mediump vec3 col = vec3(0.0);
                if (r > 1.0) {
                    col = renderPixelSpace(pix, uYawPitch.x, uYawPitch.y, timeSec, dither, uFlags2.y);

                    mediump vec4 backRing = samplePixelRings(p, cy, sy, cp, sp, 0.0, dither);
                    if (backRing.a > 0.5) col = backRing.rgb;
                    mediump vec4 backMoon = samplePixelMoon(p, cy, sy, cp, sp, 0.0, dither, pxStep);
                    if (backMoon.a > 0.5) col = backMoon.rgb;

                    if (r < 1.12) {
                        mediump float rimT = (r - 1.0) * 8.3333333;
                        vec3 rimWorld = normalize(viewToWorld(vec3(p / max(r, 0.001), 0.15), cy, sy, cp, sp));
                        mediump float sunSide = (uFlags.x > 0.5) ? step(-0.22, dot(rimWorld, uSunDir)) : 1.0;
                        if (rimT < 0.34) {
                            col = mix(vec3(0.16, 0.34, 0.62), vec3(0.36, 0.78, 0.98), sunSide);
                        } else if (dither > rimT * 1.15) {
                            col = mix(vec3(0.12, 0.25, 0.48), vec3(0.28, 0.62, 0.86), sunSide);
                        }
                    }
                } else {
                    if (r > 1.0 - pxStep * 1.18) {
                        col = vec3(0.06, 0.09, 0.16);
                    } else {
                        float vz = sqrt(max(1.0 - r2, 0.0));
                        vec3 worldN = normalize(viewToWorld(vec3(p.x, p.y, vz), cy, sy, cp, sp));
                        vec2 uv = dirToEquirect(worldN);

                        mediump vec4 albedoH = texture2D(uTexAlbedo, uv);
                        mediump vec4 nsl = texture2D(uTexNormal, uv);
                        mediump vec3 baseCol = albedoH.rgb;
                        mediump float isWater = nsl.b;
                        mediump float nightLight = nsl.a;

                        float hasSelFlag = mod(uFlags2.z, 2.0);
                        float showGratFlag = step(1.5, uFlags2.z);
                        if (hasSelFlag > 0.5) {
                            float selId = uTimeCloudMoon.w;
                            float hereId = texture2D(uTexRegion, uv).r;
                            if (abs(hereId - selId) < 0.002) {
                                float dU = uPickTexel.x;
                                float dV = uPickTexel.y;
                                float nDiff =
                                    step(0.002, abs(texture2D(uTexRegion, uv + vec2(dU, 0.0)).r - selId)) +
                                    step(0.002, abs(texture2D(uTexRegion, uv - vec2(dU, 0.0)).r - selId)) +
                                    step(0.002, abs(texture2D(uTexRegion, uv + vec2(0.0, dV)).r - selId)) +
                                    step(0.002, abs(texture2D(uTexRegion, uv - vec2(0.0, dV)).r - selId));
                                if (nDiff > 0.5) {
                                    baseCol = vec3(1.0, 0.94, 0.44);
                                }
                            } else {
                                baseCol *= vec3(0.55, 0.58, 0.68);
                            }
                        }

                        if (showGratFlag > 0.5) {
                            float lonGrid = abs(fract(uv.x * 12.0 + 0.5) - 0.5);
                            float latGrid = abs(fract(uv.y * 6.0 + 0.5) - 0.5);
                            if (lonGrid < 0.016 || latGrid < 0.020) {
                                baseCol = mix(baseCol, vec3(0.92, 0.96, 1.0), 0.34);
                            }
                        }

                        vec3 east = (abs(worldN.y) > 0.99)
                            ? vec3(1.0, 0.0, 0.0)
                            : normalize(vec3(worldN.z, 0.0, -worldN.x));
                        vec3 north = normalize(cross(worldN, east));
                        float reliefAmp = 0.72 * (1.0 - smoothstep(0.92, 0.99, abs(worldN.y)));
                        vec3 reliefN = normalize(worldN + east * ((nsl.r * 2.0 - 1.0) * reliefAmp) + north * ((nsl.g * 2.0 - 1.0) * reliefAmp));

                        mediump float ndlMacro = dot(worldN, uSunDir);
                        mediump float ndlRelief = dot(reliefN, uSunDir);

                        vec2 cloudUv = vec2(uv.x + uTimeCloudMoon.y, uv.y);
                        mediump float cloudVal = 0.0;
                        mediump float cloudHit = 0.0;
                        mediump float cloudShadow = 0.0;
                        if (uFlags.y > 0.5) {
                            cloudVal = texture2D(uTexCloud, cloudUv).r;
                            cloudHit = step(0.46, cloudVal);
                            if (cloudHit < 0.5 && (uFlags.x < 0.5 || ndlMacro >= -0.22)) {
                                vec2 shadUv = vec2(cloudUv.x - 0.012, clamp(cloudUv.y + 0.009, 0.0, 1.0));
                                cloudShadow = step(0.50, texture2D(uTexCloud, shadUv).r);
                            }
                        }

                        mediump vec3 surfaceCol;
                        if (uFlags.x > 0.5) {
                            mediump float dVal = ndlRelief * 0.55 + ndlMacro * 0.45 + (dither - 0.5) * 0.14;
                            mediump vec3 litTint;
                            if (dVal > 0.52) litTint = vec3(1.10, 1.08, 1.02);
                            else if (dVal > 0.18) litTint = vec3(0.88, 0.90, 0.94);
                            else if (dVal > -0.02) litTint = vec3(0.86, 0.56, 0.46);
                            else if (dVal > -0.22) litTint = vec3(0.36, 0.40, 0.62);
                            else litTint = vec3(0.18, 0.22, 0.38);
                            surfaceCol = baseCol * litTint;
                            if (cloudShadow > 0.5) surfaceCol *= vec3(0.68, 0.72, 0.84);

                            if (uFlags2.x > 0.5 && isWater > 0.4 && ndlMacro > 0.05) {
                                mediump float wave = step(0.88, sin(uv.x * 113.09733 + floor(timeSec * 2.5) * 0.8) * cos(uv.y * 64.0));
                                if (wave > 0.5 && cloudShadow < 0.5) {
                                    surfaceCol = mix(surfaceCol, vec3(0.85, 0.96, 1.0), 0.72);
                                }
                                vec3 H = normalize(uSunDir + uViewDirWorld);
                                if (dot(reliefN, H) > 0.965 && dither > 0.25 && cloudShadow < 0.5) {
                                    surfaceCol = vec3(1.0, 0.98, 0.88);
                                }
                            }

                            if (nightLight > 0.18 && ndlMacro < -0.04) {
                                surfaceCol = (nightLight > 0.65)
                                    ? vec3(1.0, 0.92, 0.48)
                                    : vec3(0.98, 0.62, 0.20);
                            }

                            // Hoisted orbital moon solar eclipse umbra & penumbra
                            if (uFlags.w > 0.5 && ndlMacro > 0.02 && uMoonDirEclipse.w > 0.72) {
                                vec3 mDir = uMoonDirEclipse.xyz;
                                vec3 projToRay = worldN - uSunDir * ndlMacro;
                                vec3 mToRay = mDir - uSunDir * uMoonDirEclipse.w;
                                float umbraDist2 = dot(projToRay - mToRay * 0.45, projToRay - mToRay * 0.45);
                                if (umbraDist2 < 0.0196) {
                                    surfaceCol *= vec3(0.24, 0.22, 0.36);
                                } else if (umbraDist2 < 0.0784 && dither > (sqrt(umbraDist2) - 0.14) * 7.142857) {
                                    surfaceCol *= vec3(0.52, 0.48, 0.64);
                                }
                            }

                            // Dual-curtain animated polar auroras on night latitudes (emerald + violet)
                            mediump float absLat = abs(worldN.y);
                            if (absLat > 0.72 && absLat < 0.95 && ndlMacro < 0.12) {
                                float stepT = floor(timeSec * 3.0) * 0.55;
                                mediump float aw1 = sin(uv.x * 25.13274 + stepT);
                                mediump float aw2 = cos(uv.x * 37.69911 - stepT * 0.8 + absLat * 14.0);
                                if (absLat > 0.76 && absLat < 0.88 && aw1 > 0.34 && dither > 0.38) {
                                    surfaceCol = vec3(0.22, 0.94, 0.72);
                                } else if (absLat > 0.82 && absLat < 0.94 && aw2 > 0.48 && dither > 0.48) {
                                    surfaceCol = vec3(0.76, 0.38, 0.96);
                                }
                            }
                        } else {
                            mediump float dVal = ndlRelief + (dither - 0.5) * 0.12;
                            mediump float shade = (dVal > 0.45) ? 1.08 : (dVal > 0.0) ? 0.92 : 0.78;
                            surfaceCol = baseCol * shade;
                            if (cloudShadow > 0.5) surfaceCol *= 0.82;
                        }

                        if (cloudHit > 0.5) {
                            mediump float topMask = step(0.62, cloudVal + (dither - 0.5) * 0.14);
                            if (uFlags.x > 0.5) {
                                if (ndlMacro > 0.12) {
                                    surfaceCol = (topMask > 0.5)
                                        ? vec3(0.99, 1.0, 1.0)
                                        : vec3(0.80, 0.86, 0.94);
                                } else if (ndlMacro >= -0.08) {
                                    mediump float termT = (ndlMacro + 0.08) * 5.0 + (dither - 0.5) * 0.24;
                                    mediump vec3 dayCloud = (topMask > 0.5) ? vec3(0.99, 1.0, 1.0) : vec3(0.80, 0.86, 0.94);
                                    mediump vec3 rimCloud = (topMask > 0.5) ? vec3(1.0, 0.82, 0.58) : vec3(0.76, 0.50, 0.44);
                                    mediump vec3 nightCloud = (topMask > 0.5) ? vec3(0.32, 0.38, 0.58) : vec3(0.20, 0.24, 0.40);
                                    surfaceCol = (termT > 0.72) ? dayCloud
                                        : (termT < 0.22) ? nightCloud
                                        : rimCloud;
                                } else {
                                    surfaceCol = (topMask > 0.5)
                                        ? vec3(0.32, 0.38, 0.58)
                                        : vec3(0.20, 0.24, 0.40);
                                }
                            } else {
                                surfaceCol = (topMask > 0.5)
                                    ? vec3(0.99, 1.0, 1.0)
                                    : vec3(0.82, 0.88, 0.96);
                            }
                        }

                        if (vz < 0.24 && (uFlags.x < 0.5 || ndlMacro > 0.0) && dither > 0.52) {
                            surfaceCol = mix(surfaceCol, vec3(0.54, 0.84, 1.0), 0.38);
                        }

                        col = quantizeDs(surfaceCol);
                    }
                }

                mediump vec4 frontRing = samplePixelRings(p, cy, sy, cp, sp, 1.0, dither);
                if (frontRing.a > 0.5) col = frontRing.rgb;
                mediump vec4 frontMoon = samplePixelMoon(p, cy, sy, cp, sp, 1.0, dither, pxStep);
                if (frontMoon.a > 0.5) col = frontMoon.rgb;

                gl_FragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
            }
        """
    }
}
