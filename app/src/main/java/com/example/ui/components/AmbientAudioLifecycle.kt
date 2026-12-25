package com.example.ui.components

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.AmbientAudioSynth
import com.example.domain.AmbientSoundProfile
import java.util.concurrent.ConcurrentHashMap

private object AmbientAudioLoopPlayer {
    private val cache = ConcurrentHashMap<AmbientSoundProfile, ShortArray>()

    fun start(profile: AmbientSoundProfile): AudioTrack? = runCatching {
        val pcm = cache.getOrPut(profile) { AmbientAudioSynth.synthesizeLoop(profile) }
        val bytes = pcm.size * 2
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(AmbientAudioSynth.SAMPLE_RATE)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(bytes.coerceAtLeast(1024))
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(pcm, 0, pcm.size)
        track.setLoopPoints(0, pcm.size, -1)
        track.setVolume(0.28f)
        track.play()
        track
    }.getOrNull()

    fun release(track: AudioTrack?) {
        if (track == null) return
        runCatching { track.stop() }
        runCatching { track.release() }
    }
}

/**
 * Lifecycle-aware ambient loop binder for the World Atlas.
 * Automatically pauses when the screen backgrounds and releases resources on dispose.
 */
@Composable
fun BindAmbientAudioLifecycle(
    enabled: Boolean,
    profile: AmbientSoundProfile
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(enabled, profile, lifecycleOwner) {
        var activeTrack: AudioTrack? = if (enabled) AmbientAudioLoopPlayer.start(profile) else null
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    if (enabled && activeTrack == null) {
                        activeTrack = AmbientAudioLoopPlayer.start(profile)
                    }
                }
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    AmbientAudioLoopPlayer.release(activeTrack)
                    activeTrack = null
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            AmbientAudioLoopPlayer.release(activeTrack)
            activeTrack = null
        }
    }
}
