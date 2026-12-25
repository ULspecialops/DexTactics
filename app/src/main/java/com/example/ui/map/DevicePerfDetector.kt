package com.example.ui.map

import android.app.ActivityManager
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.PowerManager
import android.view.Display
import com.example.domain.AtlasArtStyle
import com.example.domain.AtlasOverviewMode
import com.example.domain.AtlasRenderStats
import com.example.domain.DeviceCapabilities
import com.example.domain.PerfMode
import com.example.domain.PerformanceGovernor
import com.example.domain.ResolvedPerfProfile

/**
 * Android 6.0 (API 23+) through API 36+ safe hardware capability detector & lightweight preference store.
 * Reads display refresh rate exclusively via DisplayManager (no Activity leak risk).
 */
object DevicePerfDetector {
    private const val PREFS_NAME = "dextactics_atlas_prefs"
    private const val KEY_PERF_MODE = "perf_mode"
    private const val KEY_ART_STYLE = "art_style"
    private const val KEY_OVERVIEW_MODE = "overview_mode"
    private const val KEY_PLANET_MIGRATED_PREFIX = "planet_migrated_"

    fun detect(context: Context): DeviceCapabilities {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val dm = context.getSystemService(DisplayManager::class.java)
        val isLowRam = runCatching { am?.isLowRamDevice ?: false }.getOrDefault(false)
        val memClass = runCatching { am?.memoryClass ?: 192 }.getOrDefault(192)
        val powerSave = runCatching { pm?.isPowerSaveMode ?: false }.getOrDefault(false)
        val refreshHz = runCatching {
            dm?.getDisplay(Display.DEFAULT_DISPLAY)?.refreshRate?.toInt() ?: 60
        }.getOrDefault(60).coerceIn(60, 120)
        AtlasRenderStats.displayRefreshHz = refreshHz
        return DeviceCapabilities(
            apiLevel = Build.VERSION.SDK_INT,
            isLowRamDevice = isLowRam,
            memoryClassMb = memClass,
            isPowerSaveMode = powerSave,
            displayRefreshHz = refreshHz
        )
    }

    fun resolveForDevice(context: Context, mode: PerfMode): ResolvedPerfProfile =
        PerformanceGovernor.resolve(mode, detect(context))

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadPerfMode(context: Context): PerfMode {
        val name = runCatching {
            prefs(context).getString(KEY_PERF_MODE, PerfMode.AUTO.name)
        }.getOrNull()
        return PerfMode.entries.firstOrNull { it.name == name } ?: PerfMode.AUTO
    }

    fun savePerfMode(context: Context, mode: PerfMode) {
        runCatching { prefs(context).edit().putString(KEY_PERF_MODE, mode.name).apply() }
    }

    fun loadArtStyle(context: Context): AtlasArtStyle {
        val name = runCatching {
            prefs(context).getString(KEY_ART_STYLE, AtlasArtStyle.PIXEL_DS.name)
        }.getOrNull()
        return AtlasArtStyle.entries.firstOrNull { it.name == name } ?: AtlasArtStyle.PIXEL_DS
    }

    fun saveArtStyle(context: Context, style: AtlasArtStyle) {
        runCatching { prefs(context).edit().putString(KEY_ART_STYLE, style.name).apply() }
    }

    fun loadOverviewMode(context: Context): AtlasOverviewMode {
        val name = runCatching {
            prefs(context).getString(KEY_OVERVIEW_MODE, AtlasOverviewMode.GLOBE.name)
        }.getOrNull()
        return AtlasOverviewMode.entries.firstOrNull { it.name == name } ?: AtlasOverviewMode.GLOBE
    }

    fun saveOverviewMode(context: Context, mode: AtlasOverviewMode) {
        runCatching { prefs(context).edit().putString(KEY_OVERVIEW_MODE, mode.name).apply() }
    }

    fun isWorldPlanetMigrated(context: Context, worldId: String): Boolean = runCatching {
        prefs(context).getBoolean("$KEY_PLANET_MIGRATED_PREFIX$worldId", false)
    }.getOrDefault(false)

    fun markWorldPlanetMigrated(context: Context, worldId: String) {
        runCatching { prefs(context).edit().putBoolean("$KEY_PLANET_MIGRATED_PREFIX$worldId", true).apply() }
    }

    fun isSystemReducedMotion(context: Context): Boolean = runCatching {
        android.provider.Settings.Global.getFloat(
            context.applicationContext.contentResolver,
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) == 0f
    }.getOrDefault(false)

    fun loadReducedMotion(context: Context): Boolean = runCatching {
        val p = prefs(context)
        if (p.contains("reduced_motion")) p.getBoolean("reduced_motion", false)
        else isSystemReducedMotion(context)
    }.getOrDefault(false)

    fun saveReducedMotion(context: Context, enabled: Boolean) {
        runCatching { prefs(context).edit().putBoolean("reduced_motion", enabled).apply() }
    }

    /** Returns 0 for Auto (from PerfMode), or explicit diameter in {64, 96, 128, 160, 224}. */
    fun loadGlobeResolutionOverride(context: Context): Int = runCatching {
        prefs(context).getInt("globe_resolution_override", 0)
    }.getOrDefault(0)

    fun saveGlobeResolutionOverride(context: Context, px: Int) {
        runCatching { prefs(context).edit().putInt("globe_resolution_override", px).apply() }
    }

    fun loadPlanetSettings(context: Context, worldId: String): com.example.domain.PlanetarySettings? = runCatching {
        val raw = prefs(context).getString("planet_settings_$worldId", null)
        raw?.let { com.example.domain.PlanetarySettings.fromCompactJson(it) }
    }.getOrNull()

    fun savePlanetSettings(context: Context, worldId: String, settings: com.example.domain.PlanetarySettings) {
        runCatching {
            prefs(context).edit().putString("planet_settings_$worldId", settings.toCompactJson()).apply()
        }
    }

    fun deleteWorldKeys(context: Context, worldId: String) {
        runCatching {
            prefs(context).edit()
                .remove("$KEY_PLANET_MIGRATED_PREFIX$worldId")
                .remove("planet_settings_$worldId")
                .apply()
        }
    }
}
