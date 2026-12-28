package com.example.data

import android.content.Context
import com.example.domain.AudioMixerSettings
import com.example.domain.CampaignDifficulty
import com.example.domain.CampaignSettings
import com.example.domain.NuzlockeRules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Thread-safe SharedPreferences store for campaign difficulty presets,
 * Nuzlocke automation toggles, audio mixer levels/toggles, and defeated Atlas route trainers.
 * Room schema v14 remains untouched; full state folds into Unified Backup v2.
 */
class CampaignSettingsStore(context: Context) {

    private val lock = Any()
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(readSnapshot())
    val state: StateFlow<CampaignSettings> = _state.asStateFlow()

    private fun readSnapshot(): CampaignSettings {
        val diffName = prefs.getString(KEY_DIFFICULTY, CampaignDifficulty.STANDARD.name).orEmpty()
        val difficulty = runCatching { CampaignDifficulty.valueOf(diffName) }
            .getOrDefault(CampaignDifficulty.STANDARD)
        val nuzlocke = NuzlockeRules(
            enforcePermadeath = prefs.getBoolean(KEY_NUZ_PERMADEATH, true),
            enforceDupesClause = prefs.getBoolean(KEY_NUZ_DUPES, true),
            enforceShinyClause = prefs.getBoolean(KEY_NUZ_SHINY, true)
        )
        val audio = AudioMixerSettings(
            ambientEnabled = prefs.getBoolean(KEY_AMBIENT_ENABLED, false),
            battleMusicEnabled = prefs.getBoolean(KEY_MUSIC_ENABLED, false),
            ambientVolume = prefs.getFloat(KEY_AMBIENT_VOL, 0.28f),
            musicVolume = prefs.getFloat(KEY_MUSIC_VOL, 0.24f),
            sfxVolume = prefs.getFloat(KEY_SFX_VOL, 0.85f)
        ).clamped()
        val defeated = prefs.getStringSet(KEY_DEFEATED_TRAINERS, emptySet()).orEmpty().toSet()
        return CampaignSettings(
            difficulty = difficulty,
            nuzlockeRules = nuzlocke,
            audio = audio,
            defeatedTrainerIds = defeated
        )
    }

    private fun persistLocked(settings: CampaignSettings) {
        val clean = settings.copy(audio = settings.audio.clamped())
        prefs.edit()
            .putString(KEY_DIFFICULTY, clean.difficulty.name)
            .putBoolean(KEY_NUZ_PERMADEATH, clean.nuzlockeRules.enforcePermadeath)
            .putBoolean(KEY_NUZ_DUPES, clean.nuzlockeRules.enforceDupesClause)
            .putBoolean(KEY_NUZ_SHINY, clean.nuzlockeRules.enforceShinyClause)
            .putBoolean(KEY_AMBIENT_ENABLED, clean.audio.ambientEnabled)
            .putBoolean(KEY_MUSIC_ENABLED, clean.audio.battleMusicEnabled)
            .putFloat(KEY_AMBIENT_VOL, clean.audio.ambientVolume)
            .putFloat(KEY_MUSIC_VOL, clean.audio.musicVolume)
            .putFloat(KEY_SFX_VOL, clean.audio.sfxVolume)
            .putStringSet(KEY_DEFEATED_TRAINERS, clean.defeatedTrainerIds)
            .apply()
        _state.value = clean
    }

    fun setDifficulty(difficulty: CampaignDifficulty) = synchronized(lock) {
        persistLocked(_state.value.copy(difficulty = difficulty))
    }

    fun updateNuzlockeRules(transform: (NuzlockeRules) -> NuzlockeRules) = synchronized(lock) {
        persistLocked(_state.value.copy(nuzlockeRules = transform(_state.value.nuzlockeRules)))
    }

    fun updateAudio(transform: (AudioMixerSettings) -> AudioMixerSettings) = synchronized(lock) {
        persistLocked(_state.value.copy(audio = transform(_state.value.audio).clamped()))
    }

    fun markTrainerDefeated(trainerId: String) = synchronized(lock) {
        val id = trainerId.trim()
        if (id.isEmpty()) return@synchronized
        val cur = _state.value
        if (id in cur.defeatedTrainerIds) return@synchronized
        persistLocked(cur.copy(defeatedTrainerIds = cur.defeatedTrainerIds + id))
    }

    fun resetDefeatedTrainers() = synchronized(lock) {
        persistLocked(_state.value.copy(defeatedTrainerIds = emptySet()))
    }

    fun replaceAll(settings: CampaignSettings) = synchronized(lock) {
        persistLocked(settings)
    }

    companion object {
        private const val PREFS_NAME = "dextactics_campaign_settings"
        private const val KEY_DIFFICULTY = "difficulty_preset"
        private const val KEY_NUZ_PERMADEATH = "nuz_permadeath"
        private const val KEY_NUZ_DUPES = "nuz_dupes"
        private const val KEY_NUZ_SHINY = "nuz_shiny"
        private const val KEY_AMBIENT_ENABLED = "audio_ambient_enabled"
        private const val KEY_MUSIC_ENABLED = "audio_music_enabled"
        private const val KEY_AMBIENT_VOL = "audio_ambient_volume"
        private const val KEY_MUSIC_VOL = "audio_music_volume"
        private const val KEY_SFX_VOL = "audio_sfx_volume"
        private const val KEY_DEFEATED_TRAINERS = "defeated_trainer_ids"
    }
}
