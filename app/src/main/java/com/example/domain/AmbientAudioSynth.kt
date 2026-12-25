package com.example.domain

import kotlin.math.PI
import kotlin.math.sin

/**
 * Procedural zero-asset ambient soundscape profiles for the World Atlas.
 */
enum class AmbientSoundProfile(
    val label: String,
    val baseHz: Double,
    val harmonicHz: Double,
    val noiseGain: Double,
    val pulseHz: Double
) {
    PLAINS("Plains Breeze", 196.0, 293.66, 0.045, 0.25),
    FOREST("Forest Canopy", 220.0, 329.63, 0.055, 0.32),
    OCEAN("Coastal Surf", 130.81, 196.0, 0.095, 0.18),
    CAVE("Cavern Echo", 98.0, 146.83, 0.040, 0.12),
    RAIN("Soft Rain", 174.61, 261.63, 0.125, 0.40),
    SNOW("Alpine Wind", 261.63, 392.0, 0.085, 0.22),
    DESERT("Dune Gusts", 164.81, 246.94, 0.075, 0.20),
    VOLCANO("Caldera Rumble", 73.42, 110.0, 0.080, 0.16),
    NIGHT("Night Crickets", 146.83, 220.0, 0.035, 0.55)
}

object AmbientAudioSynth {
    const val SAMPLE_RATE = 16000

    fun resolveProfile(
        biome: TtrpgBiome,
        isNight: Boolean,
        isRaining: Boolean,
        isUnderground: Boolean
    ): AmbientSoundProfile = when {
        isUnderground -> AmbientSoundProfile.CAVE
        isRaining -> AmbientSoundProfile.RAIN
        biome == TtrpgBiome.DEEP_OCEAN || biome == TtrpgBiome.COASTAL_SEA || biome == TtrpgBiome.HARBOR_PIER || biome == TtrpgBiome.FRESHWATER_LAKE ->
            AmbientSoundProfile.OCEAN
        biome == TtrpgBiome.VOLCANIC_CALDERA -> AmbientSoundProfile.VOLCANO
        biome == TtrpgBiome.TUNDRA || biome == TtrpgBiome.SNOW_ALPINE -> AmbientSoundProfile.SNOW
        biome == TtrpgBiome.DESERT_DUNES || biome == TtrpgBiome.BADLANDS_CANYON -> AmbientSoundProfile.DESERT
        isNight -> AmbientSoundProfile.NIGHT
        biome == TtrpgBiome.TEMPERATE_FOREST || biome == TtrpgBiome.JUNGLE || biome == TtrpgBiome.SWAMP_MARSH ->
            AmbientSoundProfile.FOREST
        else -> AmbientSoundProfile.PLAINS
    }

    /**
     * Synthesizes a seamless looping mono 16-bit PCM buffer for [profile].
     */
    fun synthesizeLoop(
        profile: AmbientSoundProfile,
        sampleRate: Int = SAMPLE_RATE,
        durationSeconds: Int = 2
    ): ShortArray {
        val count = (sampleRate * durationSeconds).coerceAtLeast(1024)
        val out = ShortArray(count)
        var lfsr = 0x5A3D
        var smoothNoise = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            // Smooth LFO locked to loop duration so looping never clicks
            val lfo = 0.65 + 0.35 * sin(2.0 * PI * (i.toDouble() / count) * (profile.pulseHz * durationSeconds).coerceAtLeast(1.0).toInt())
            val pad = (sin(2.0 * PI * profile.baseHz * t) * 0.045 +
                sin(2.0 * PI * profile.harmonicHz * t) * 0.025) * lfo

            val bit = ((lfsr shr 0) xor (lfsr shr 2) xor (lfsr shr 3) xor (lfsr shr 5)) and 1
            lfsr = (lfsr shr 1) or (bit shl 15)
            val white = if ((lfsr and 1) == 0) 1.0 else -1.0
            smoothNoise = smoothNoise * 0.92 + white * 0.08

            // Gentle crossfade window near boundaries to guarantee click-free loop seam
            val edge = minOf(i, count - 1 - i)
            val fade = if (edge < 256) edge / 256.0 else 1.0

            val sample = (pad + smoothNoise * profile.noiseGain * lfo) * fade
            out[i] = (sample.coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}
