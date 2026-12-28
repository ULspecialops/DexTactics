package com.example.ui.components

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.domain.DsChiptuneWaveform
import com.example.domain.DsSfxType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * Android AudioTrack wrapper for zero-asset DS chiptune SFX.
 * Caches synthesized ShortArrays in memory and plays fire-and-forget on a background pool,
 * failing silently in headless/muted/test environments.
 */
object DsChiptunePlayer {
    private val cache = ConcurrentHashMap<DsSfxType, ShortArray>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun playAsync(sfx: DsSfxType, enabled: Boolean = true) {
        if (!enabled) return
        scope.launch {
            playSuspend(sfx, enabled = true)
        }
    }

    suspend fun playSuspend(sfx: DsSfxType, enabled: Boolean = true) {
        if (!enabled) return
        withContext(Dispatchers.IO) {
            runCatching {
                val pcm = cache.getOrPut(sfx) { DsChiptuneWaveform.synthesize(sfx) }
                val bytes = pcm.size * 2
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(DsChiptuneWaveform.SAMPLE_RATE)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bytes.coerceAtLeast(1024))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                try {
                    AudioMixer.duckBriefly(380L)
                    track.setVolume(AudioMixer.sfxVolume.coerceIn(0f, 1f))
                    track.write(pcm, 0, pcm.size)
                    track.play()
                    val waitMs = ((pcm.size * 1000L) / DsChiptuneWaveform.SAMPLE_RATE) + 25L
                    kotlinx.coroutines.delay(waitMs.coerceIn(30L, 700L))
                } finally {
                    runCatching { track.stop() }
                    runCatching { track.release() }
                }
            }
        }
    }
}
