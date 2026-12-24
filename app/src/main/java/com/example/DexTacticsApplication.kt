package com.example

import android.app.ActivityManager
import android.app.Application
import android.content.ComponentCallbacks2
import android.content.Context
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import com.example.domain.AtlasRenderStats
import com.example.domain.DsPixelSpriteAtlas
import com.example.domain.HdPlanetTextureBaker
import com.example.domain.PlanetAtlasEngine
import com.example.ui.components.SpriteRequestFactory
import com.example.ui.map.ChunkedAtlasRenderer
import com.example.ui.map.DevicePerfDetector
import com.example.ui.map.RegionBitmapRenderer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit

class DexTacticsApplication : Application(), ImageLoaderFactory {

    private val prewarmScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        // Immediate off-main DB open on IO dispatcher; defer non-critical Atlas prewarm past first frame
        // so 2-3GB RAM devices reach an interactive frame sharply faster (lower TTID).
        prewarmScope.launch(Dispatchers.IO) {
            runCatching {
                com.example.data.local.DexDatabase.getInstance(this@DexTacticsApplication).openHelper.readableDatabase
            }
        }
        prewarmScope.launch {
            runCatching {
                kotlinx.coroutines.delay(450L)
                val caps = DevicePerfDetector.detect(this@DexTacticsApplication)
                val profile = com.example.domain.PerformanceGovernor.resolve(
                    DevicePerfDetector.loadPerfMode(this@DexTacticsApplication),
                    caps
                )
                PlanetAtlasEngine.getOrBuildLut(profile.globeResolutionPx)
                DsPixelSpriteAtlas.rasterizeLandmark(com.example.domain.TtrpgPinCategory.TOWN)
                AtlasRenderStats.prewarmComplete = true
            }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> trimAllCaches(hard = true)
            level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> trimAllCaches(hard = false)
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        trimAllCaches(hard = true)
    }

    companion object {
        /** Shared safe cache-shedding path used by onTrimMemory, onLowMemory, and Diagnostics "Trim Now". */
        fun trimAllCaches(hard: Boolean): Long {
            val beforeBytes = ChunkedAtlasRenderer.cacheUsageBytes()
            AtlasRenderStats.recordTrim()
            if (hard) {
                ChunkedAtlasRenderer.clearAll()
            } else {
                ChunkedAtlasRenderer.trimMemory()
            }
            RegionBitmapRenderer.trimMemory()
            PlanetAtlasEngine.trimCaches()
            HdPlanetTextureBaker.trimCaches()
            com.example.domain.TectonicPlanetEngine.trimCache()
            com.example.domain.DsPixelChunkRasterizer.trimCaches()
            SpriteRequestFactory.clearPrefetchTracker()
            val afterBytes = ChunkedAtlasRenderer.cacheUsageBytes()
            return (beforeBytes - afterBytes).coerceAtLeast(0L)
        }
    }

    override fun newImageLoader(): ImageLoader {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val isLowRam = runCatching { am?.isLowRamDevice ?: false }.getOrDefault(false)
        val imageOkHttp = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(18, TimeUnit.SECONDS)
            .connectionPool(okhttp3.ConnectionPool(8, 5, TimeUnit.MINUTES))
            .build()

        return ImageLoader.Builder(this)
            .okHttpClient(imageOkHttp)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(if (isLowRam) 0.14 else 0.25)
                    .strongReferencesEnabled(!isLowRam)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "sprite_disk_cache"))
                    .maxSizeBytes(if (isLowRam) 80L * 1024L * 1024L else 180L * 1024L * 1024L)
                    .build()
            }
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .respectCacheHeaders(false) // PokéAPI sprite URLs are effectively immutable
            .crossfade(false) // Crisp instant sprite swaps with zero alpha-overdraw during fast flings
            .allowHardware(true)
            .build()
    }
}
