package com.example.ui.components

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.AmbientAudioSynth
import com.example.domain.AmbientSoundProfile
import com.example.domain.BattleMusicSynth
import com.example.domain.BattleMusicTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/**
 * Shared real-time audio mixer holding live gain scaling and transient SFX ducking
 * for both the static-loop ambient biome player and procedural battle/town music.
 */
object AudioMixer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var duckJob: Job? = null

    @Volatile var ambientVolume: Float = 0.28f
    @Volatile var musicVolume: Float = 0.24f
    @Volatile var sfxVolume: Float = 0.85f
    @Volatile private var duckFactor: Float = 1f

    @Volatile private var ambientTrack: AudioTrack? = null
    @Volatile private var musicTrack: AudioTrack? = null

    fun applyVolumes(ambient: Float, music: Float, sfx: Float) {
        ambientVolume = ambient.coerceIn(0f, 1f)
        musicVolume = music.coerceIn(0f, 1f)
        sfxVolume = sfx.coerceIn(0f, 1f)
        syncTrackGains()
    }

    fun duckBriefly(durationMs: Long = 380L) {
        duckJob?.cancel()
        duckFactor = 0.30f
        syncTrackGains()
        duckJob = scope.launch {
            delay(durationMs.coerceIn(120L, 1200L))
            duckFactor = 1f
            syncTrackGains()
        }
    }

    internal fun attachAmbient(track: AudioTrack?) {
        ambientTrack = track
        syncTrackGains()
    }

    internal fun attachMusic(track: AudioTrack?) {
        musicTrack = track
        syncTrackGains()
    }

    private fun syncTrackGains() {
        runCatching { ambientTrack?.setVolume((ambientVolume * duckFactor).coerceIn(0f, 1f)) }
        runCatching { musicTrack?.setVolume((musicVolume * duckFactor).coerceIn(0f, 1f)) }
    }
}

private object AmbientAudioLoopPlayer {
    private val cache = ConcurrentHashMap<AmbientSoundProfile, ShortArray>()

    fun start(profile: AmbientSoundProfile): AudioTrack? = runCatching {
        val pcm = cache.getOrPut(profile) { AmbientAudioSynth.synthesizeLoop(profile) }
        buildLoopTrack(pcm, AmbientAudioSynth.SAMPLE_RATE, AudioMixer.ambientVolume)
    }.getOrNull()

    fun release(track: AudioTrack?) {
        if (track == null) return
        runCatching { track.stop() }
        runCatching { track.release() }
    }
}

private object BattleMusicLoopPlayer {
    private val cache = ConcurrentHashMap<BattleMusicTrack, ShortArray>()

    fun start(trackKind: BattleMusicTrack): AudioTrack? = runCatching {
        if (trackKind == BattleMusicTrack.NONE) return@runCatching null
        val pcm = cache.getOrPut(trackKind) { BattleMusicSynth.synthesizeLoop(trackKind) }
        buildLoopTrack(pcm, BattleMusicSynth.SAMPLE_RATE, AudioMixer.musicVolume)
    }.getOrNull()

    fun release(track: AudioTrack?) {
        if (track == null) return
        runCatching { track.stop() }
        runCatching { track.release() }
    }
}

private fun buildLoopTrack(pcm: ShortArray, sampleRate: Int, volume: Float): AudioTrack {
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
                .setSampleRate(sampleRate)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
        )
        .setBufferSizeInBytes(bytes.coerceAtLeast(1024))
        .setTransferMode(AudioTrack.MODE_STATIC)
        .build()
    track.write(pcm, 0, pcm.size)
    track.setLoopPoints(0, pcm.size, -1)
    track.setVolume(volume.coerceIn(0f, 1f))
    track.play()
    return track
}

/**
 * Lifecycle-aware ambient loop binder for the World Atlas.
 * Automatically pauses when the screen backgrounds, releases on dispose,
 * and supports live volume scaling + SFX ducking via [AudioMixer].
 */
@Composable
fun BindAmbientAudioLifecycle(
    enabled: Boolean,
    profile: AmbientSoundProfile,
    volume: Float = AudioMixer.ambientVolume
) {
    LaunchedEffect(volume) {
        AudioMixer.applyVolumes(volume, AudioMixer.musicVolume, AudioMixer.sfxVolume)
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(enabled, profile, lifecycleOwner) {
        var activeTrack: AudioTrack? = if (enabled) AmbientAudioLoopPlayer.start(profile) else null
        AudioMixer.attachAmbient(activeTrack)
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    if (enabled && activeTrack == null) {
                        activeTrack = AmbientAudioLoopPlayer.start(profile)
                        AudioMixer.attachAmbient(activeTrack)
                    }
                }
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    AudioMixer.attachAmbient(null)
                    AmbientAudioLoopPlayer.release(activeTrack)
                    activeTrack = null
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            AudioMixer.attachAmbient(null)
            AmbientAudioLoopPlayer.release(activeTrack)
            activeTrack = null
        }
    }
}

/**
 * Lifecycle-aware procedural chiptune music binder for Battles, Gyms, Bosses, and Towns.
 */
@Composable
fun BindBattleMusicLifecycle(
    enabled: Boolean,
    trackKind: BattleMusicTrack,
    volume: Float = AudioMixer.musicVolume
) {
    LaunchedEffect(volume) {
        AudioMixer.applyVolumes(AudioMixer.ambientVolume, volume, AudioMixer.sfxVolume)
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(enabled, trackKind, lifecycleOwner) {
        var activeTrack: AudioTrack? =
            if (enabled && trackKind != BattleMusicTrack.NONE) BattleMusicLoopPlayer.start(trackKind) else null
        AudioMixer.attachMusic(activeTrack)
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    if (enabled && trackKind != BattleMusicTrack.NONE && activeTrack == null) {
                        activeTrack = BattleMusicLoopPlayer.start(trackKind)
                        AudioMixer.attachMusic(activeTrack)
                    }
                }
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    AudioMixer.attachMusic(null)
                    BattleMusicLoopPlayer.release(activeTrack)
                    activeTrack = null
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            AudioMixer.attachMusic(null)
            BattleMusicLoopPlayer.release(activeTrack)
            activeTrack = null
        }
    }
}
