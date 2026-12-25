package com.example.domain

import kotlin.math.PI
import kotlin.math.sin

enum class DsSfxType {
    UI_TICK,
    UI_CONFIRM,
    UI_BACK,
    BATTLE_HIT,
    SUPER_HIT,
    CRIT_HIT,
    FAINT,
    VICTORY_FANFARE,
    DICE_CLATTER,
    CAPTURE_TICK,
    BADGE_CHIME_0,
    BADGE_CHIME_1,
    BADGE_CHIME_2,
    BADGE_CHIME_3,
    HEAL_CHIME,
    MART_COIN,
    ENCOUNTER_ALERT,
    CAPTURE_CONFIRM,
    BALL_THROW,
    BALL_BREAK_FREE,
    SEAL_UNLOCK,
    LEVEL_UP_CHIME,
    EVOLUTION_FANFARE,
    DUNGEON_TRAP
}

/**
 * Pure Kotlin zero-asset DS chiptune PCM synthesizer (16-bit mono, 22.05 kHz).
 * Generates square, triangle, and LFSR noise waveforms for authentic Gen 4-5 SFX
 * with zero bundled audio files and safe clamping.
 */
object DsChiptuneWaveform {
    const val SAMPLE_RATE = 22050

    private data class Note(val freqHz: Double, val durationMs: Int, val wave: Int, val gain: Double)
    // wave: 0 = square (25% duty), 1 = square (50% duty), 2 = triangle, 3 = noise

    private fun notesFor(sfx: DsSfxType): List<Note> = when (sfx) {
        DsSfxType.UI_TICK -> listOf(
            Note(1180.0, 24, 0, 0.22)
        )
        DsSfxType.UI_CONFIRM -> listOf(
            Note(880.0, 42, 0, 0.26),
            Note(1320.0, 72, 0, 0.28)
        )
        DsSfxType.UI_BACK -> listOf(
            Note(660.0, 40, 1, 0.22),
            Note(440.0, 62, 1, 0.20)
        )
        DsSfxType.BATTLE_HIT -> listOf(
            Note(190.0, 40, 3, 0.36),
            Note(110.0, 65, 2, 0.32)
        )
        DsSfxType.SUPER_HIT -> listOf(
            Note(260.0, 35, 3, 0.38),
            Note(440.0, 45, 0, 0.32),
            Note(660.0, 75, 0, 0.30)
        )
        DsSfxType.CRIT_HIT -> listOf(
            Note(320.0, 30, 3, 0.42),
            Note(784.0, 38, 0, 0.35),
            Note(1046.5, 45, 0, 0.35),
            Note(1568.0, 90, 0, 0.32)
        )
        DsSfxType.FAINT -> listOf(
            Note(392.0, 65, 1, 0.28),
            Note(329.6, 65, 1, 0.26),
            Note(261.6, 80, 1, 0.24),
            Note(174.6, 160, 2, 0.26)
        )
        DsSfxType.VICTORY_FANFARE -> listOf(
            Note(523.25, 85, 0, 0.30),
            Note(659.25, 85, 0, 0.30),
            Note(783.99, 85, 0, 0.30),
            Note(1046.5, 240, 0, 0.34)
        )
        DsSfxType.DICE_CLATTER -> listOf(
            Note(920.0, 22, 3, 0.28),
            Note(0.0, 20, 3, 0.0),
            Note(1280.0, 20, 3, 0.26),
            Note(0.0, 18, 3, 0.0),
            Note(760.0, 24, 3, 0.24),
            Note(1046.5, 65, 2, 0.24)
        )
        DsSfxType.CAPTURE_TICK -> listOf(
            Note(587.33, 35, 2, 0.26),
            Note(880.0, 50, 0, 0.24)
        )
        DsSfxType.BADGE_CHIME_0 -> listOf(Note(523.25, 95, 0, 0.28))
        DsSfxType.BADGE_CHIME_1 -> listOf(Note(659.25, 95, 0, 0.28))
        DsSfxType.BADGE_CHIME_2 -> listOf(Note(783.99, 95, 0, 0.28))
        DsSfxType.BADGE_CHIME_3 -> listOf(
            Note(783.99, 65, 0, 0.28),
            Note(1046.5, 130, 0, 0.32)
        )
        // Classic 5-note rising Poké Center healing cadence
        DsSfxType.HEAL_CHIME -> listOf(
            Note(587.33, 90, 0, 0.26),
            Note(587.33, 90, 0, 0.26),
            Note(587.33, 90, 0, 0.26),
            Note(440.0, 95, 2, 0.26),
            Note(783.99, 220, 0, 0.30)
        )
        DsSfxType.MART_COIN -> listOf(
            Note(987.77, 52, 0, 0.26),
            Note(1318.5, 110, 0, 0.28)
        )
        DsSfxType.ENCOUNTER_ALERT -> listOf(
            Note(523.25, 38, 0, 0.30),
            Note(783.99, 38, 0, 0.32),
            Note(1046.5, 70, 0, 0.34),
            Note(1396.9, 105, 0, 0.32)
        )
        DsSfxType.CAPTURE_CONFIRM -> listOf(
            Note(523.25, 70, 2, 0.28),
            Note(659.25, 70, 2, 0.28),
            Note(783.99, 70, 0, 0.30),
            Note(1046.5, 180, 0, 0.32)
        )
        DsSfxType.BALL_THROW -> listOf(
            Note(440.0, 28, 2, 0.24),
            Note(660.0, 32, 0, 0.26),
            Note(990.0, 46, 0, 0.22)
        )
        DsSfxType.BALL_BREAK_FREE -> listOf(
            Note(392.0, 40, 3, 0.30),
            Note(293.66, 65, 1, 0.26),
            Note(220.0, 110, 2, 0.24)
        )
        DsSfxType.SEAL_UNLOCK -> listOf(
            Note(440.0, 65, 2, 0.26),
            Note(554.37, 65, 2, 0.28),
            Note(659.25, 65, 0, 0.30),
            Note(880.0, 110, 0, 0.32),
            Note(1318.5, 190, 0, 0.34)
        )
        DsSfxType.LEVEL_UP_CHIME -> listOf(
            Note(523.25, 55, 0, 0.28),
            Note(659.25, 55, 0, 0.28),
            Note(783.99, 55, 0, 0.30),
            Note(1046.5, 60, 0, 0.32),
            Note(1318.5, 175, 0, 0.34)
        )
        DsSfxType.EVOLUTION_FANFARE -> listOf(
            Note(392.0, 80, 2, 0.26),
            Note(523.25, 80, 2, 0.28),
            Note(659.25, 80, 0, 0.30),
            Note(783.99, 95, 0, 0.32),
            Note(1046.5, 120, 0, 0.34),
            Note(1318.5, 240, 0, 0.36)
        )
        DsSfxType.DUNGEON_TRAP -> listOf(
            Note(260.0, 38, 3, 0.38),
            Note(195.0, 52, 1, 0.30),
            Note(130.81, 105, 2, 0.32)
        )
    }

    fun synthesize(sfx: DsSfxType): ShortArray {
        val notes = notesFor(sfx)
        val totalSamples = notes.sumOf { (SAMPLE_RATE * it.durationMs) / 1000 }.coerceAtLeast(1)
        val out = ShortArray(totalSamples)
        var cursor = 0
        var lfsr = 0xACE1 // classic 16-bit LFSR noise seed
        for (note in notes) {
            val count = ((SAMPLE_RATE * note.durationMs) / 1000).coerceAtLeast(1)
            for (i in 0 until count) {
                if (cursor >= totalSamples) break
                val t = i.toDouble() / SAMPLE_RATE
                val env = (1.0 - (i.toDouble() / count) * 0.85).coerceAtLeast(0.05)
                val attack = if (i < 32) i / 32.0 else 1.0
                val raw = when {
                    note.freqHz <= 0.0 -> 0.0
                    note.wave == 0 -> {
                        val phase = (t * note.freqHz) % 1.0
                        if (phase < 0.25) 1.0 else -1.0
                    }
                    note.wave == 1 -> {
                        val phase = (t * note.freqHz) % 1.0
                        if (phase < 0.5) 1.0 else -1.0
                    }
                    note.wave == 2 -> {
                        val phase = (t * note.freqHz) % 1.0
                        4.0 * kotlin.math.abs(phase - 0.5) - 1.0
                    }
                    else -> {
                        if ((i and 7) == 0) {
                            val bit = ((lfsr shr 0) xor (lfsr shr 2) xor (lfsr shr 3) xor (lfsr shr 5)) and 1
                            lfsr = (lfsr shr 1) or (bit shl 15)
                        }
                        if ((lfsr and 1) == 0) 0.9 else -0.9
                    }
                }
                // Mild soft-limiting curve keeps chiptune pleasant on phone speakers
                val sample = sin(raw * (PI * 0.35)) * note.gain * env * attack
                out[cursor++] = (sample * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
        return out
    }
}
