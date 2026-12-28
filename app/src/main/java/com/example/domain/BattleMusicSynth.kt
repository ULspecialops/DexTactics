package com.example.domain

import kotlin.math.PI
import kotlin.math.sin

/**
 * Procedural zero-asset DS chiptune music loop synthesizer for Town, Wild, Trainer,
 * and Gym/Boss battle contexts. Click-free seamless mono 16-bit PCM.
 */
object BattleMusicSynth {
    const val SAMPLE_RATE = 16000

    private val TOWN_MELODY = doubleArrayOf(261.63, 329.63, 392.0, 329.63, 293.66, 349.23, 392.0, 440.0)
    private val WILD_MELODY = doubleArrayOf(293.66, 349.23, 440.0, 392.0, 329.63, 349.23, 440.0, 523.25)
    private val TRAINER_MELODY = doubleArrayOf(329.63, 392.0, 493.88, 392.0, 349.23, 440.0, 523.25, 493.88)
    private val BOSS_MELODY = doubleArrayOf(220.0, 261.63, 329.63, 277.18, 220.0, 293.66, 349.23, 415.30)

    fun synthesizeLoop(
        track: BattleMusicTrack,
        sampleRate: Int = SAMPLE_RATE,
        durationSeconds: Int = 2
    ): ShortArray {
        val count = (sampleRate * durationSeconds).coerceAtLeast(1024)
        if (track == BattleMusicTrack.NONE) return ShortArray(count)

        val melody = when (track) {
            BattleMusicTrack.TOWN -> TOWN_MELODY
            BattleMusicTrack.WILD -> WILD_MELODY
            BattleMusicTrack.TRAINER -> TRAINER_MELODY
            BattleMusicTrack.GYM_BOSS -> BOSS_MELODY
            BattleMusicTrack.NONE -> TOWN_MELODY
        }
        val bassMult = when (track) {
            BattleMusicTrack.TOWN -> 0.5
            BattleMusicTrack.WILD -> 0.5
            BattleMusicTrack.TRAINER -> 0.5
            BattleMusicTrack.GYM_BOSS -> 0.25
            BattleMusicTrack.NONE -> 0.5
        }
        val gain = when (track) {
            BattleMusicTrack.TOWN -> 0.14
            BattleMusicTrack.WILD -> 0.17
            BattleMusicTrack.TRAINER -> 0.18
            BattleMusicTrack.GYM_BOSS -> 0.20
            BattleMusicTrack.NONE -> 0.0
        }

        val out = ShortArray(count)
        val stepCount = melody.size
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val pos = (i.toDouble() / count) * stepCount
            val stepIdx = pos.toInt().coerceIn(0, stepCount - 1)
            val frac = pos - stepIdx
            val env = when {
                frac < 0.08 -> frac / 0.08
                frac > 0.85 -> (1.0 - frac) / 0.15
                else -> 1.0
            }.coerceIn(0.0, 1.0)

            val leadHz = melody[stepIdx]
            val lead = if (track == BattleMusicTrack.TOWN) {
                // Soft triangle-like sine mix for calm towns
                sin(2.0 * PI * leadHz * t) * 0.7 + sin(4.0 * PI * leadHz * t) * 0.2
            } else {
                // Crisp DS square-wave approximation
                val sq = if (sin(2.0 * PI * leadHz * t) >= 0.0) 1.0 else -1.0
                sq * 0.45 + sin(2.0 * PI * leadHz * t) * 0.35
            }

            val bassHz = melody[(stepIdx / 2) * 2] * bassMult
            val bass = sin(2.0 * PI * bassHz * t) * 0.5

            val edge = minOf(i, count - 1 - i)
            val seamFade = if (edge < 192) edge / 192.0 else 1.0

            val sample = ((lead * env * 0.65) + (bass * 0.35)) * gain * seamFade
            out[i] = (sample.coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}
