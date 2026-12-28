package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Snapshot of persistent campaign party vitals, XP, evolution dismissals,
 * first-clear dungeon boss rewards, rival arc progression, and ambient audio state.
 * Stored in SharedPreferences so Room schema stays unchanged.
 */
data class PartyVitalsSnapshot(
    val memberMovePp: Map<String, Int> = emptyMap(),
    val memberXp: Map<Long, Int> = emptyMap(),
    val dismissedEvoLevels: Map<Long, Int> = emptyMap(),
    val claimedBossRewards: Set<String> = emptySet(),
    val rivalArcStages: Map<String, Int> = emptyMap(),
    val ambientAudioEnabled: Boolean = false
)

/**
 * Thread-safe offline persistence matching [SessionWalletStore] conventions.
 */
class PartyVitalsStore(context: Context) {

    private val lock = Any()
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(readSnapshot())
    val state: StateFlow<PartyVitalsSnapshot> = _state.asStateFlow()

    private fun readSnapshot(): PartyVitalsSnapshot {
        val movePp = deserializeStringIntMap(prefs.getString(KEY_MOVE_PP, "").orEmpty())
        val memberXp = deserializeLongIntMap(prefs.getString(KEY_MEMBER_XP, "").orEmpty())
        val dismissedEvo = deserializeLongIntMap(prefs.getString(KEY_DISMISSED_EVO, "").orEmpty())
        val rivalStages = deserializeStringIntMap(prefs.getString(KEY_RIVAL_STAGES, "").orEmpty())
        val claimedBosses = prefs.getStringSet(KEY_CLAIMED_BOSSES, emptySet()).orEmpty().toSet()
        val ambientEnabled = prefs.getBoolean(KEY_AMBIENT_AUDIO, false)
        return PartyVitalsSnapshot(
            memberMovePp = movePp,
            memberXp = memberXp,
            dismissedEvoLevels = dismissedEvo,
            claimedBossRewards = claimedBosses,
            rivalArcStages = rivalStages,
            ambientAudioEnabled = ambientEnabled
        )
    }

    private fun persistLocked(snapshot: PartyVitalsSnapshot) {
        prefs.edit()
            .putString(KEY_MOVE_PP, serializeStringIntMap(snapshot.memberMovePp))
            .putString(KEY_MEMBER_XP, serializeLongIntMap(snapshot.memberXp))
            .putString(KEY_DISMISSED_EVO, serializeLongIntMap(snapshot.dismissedEvoLevels))
            .putString(KEY_RIVAL_STAGES, serializeStringIntMap(snapshot.rivalArcStages))
            .putStringSet(KEY_CLAIMED_BOSSES, snapshot.claimedBossRewards)
            .putBoolean(KEY_AMBIENT_AUDIO, snapshot.ambientAudioEnabled)
            .apply()
        _state.value = snapshot
    }

    fun setMovePpBatch(updates: Map<String, Int>) = synchronized(lock) {
        if (updates.isEmpty()) return@synchronized
        val cur = _state.value
        val nextPp = cur.memberMovePp.toMutableMap()
        updates.forEach { (k, v) ->
            if (k.isNotBlank()) nextPp[k] = v.coerceAtLeast(0)
        }
        persistLocked(cur.copy(memberMovePp = nextPp))
    }

    fun restoreAllPpForMembers(memberIds: Collection<Long>) = synchronized(lock) {
        if (memberIds.isEmpty()) return@synchronized
        val prefixes = memberIds.map { "${it}:" }.toSet()
        val cur = _state.value
        val nextPp = cur.memberMovePp.filterKeys { key -> prefixes.none { key.startsWith(it) } }
        if (nextPp.size != cur.memberMovePp.size) {
            persistLocked(cur.copy(memberMovePp = nextPp))
        }
    }

    fun setMemberXp(memberId: Long, xp: Int) = synchronized(lock) {
        val cur = _state.value
        val nextXp = cur.memberXp.toMutableMap().apply { put(memberId, xp.coerceAtLeast(0)) }
        persistLocked(cur.copy(memberXp = nextXp))
    }

    fun dismissEvolutionAtLevel(memberId: Long, level: Int) = synchronized(lock) {
        val cur = _state.value
        val next = cur.dismissedEvoLevels.toMutableMap().apply { put(memberId, level.coerceIn(1, 100)) }
        persistLocked(cur.copy(dismissedEvoLevels = next))
    }

    fun clearEvolutionDismissal(memberId: Long) = synchronized(lock) {
        val cur = _state.value
        if (memberId !in cur.dismissedEvoLevels) return@synchronized
        val next = cur.dismissedEvoLevels.toMutableMap().apply { remove(memberId) }
        persistLocked(cur.copy(dismissedEvoLevels = next))
    }

    fun claimBossReward(rewardKey: String): Boolean = synchronized(lock) {
        val normalized = rewardKey.trim()
        if (normalized.isEmpty()) return@synchronized false
        val cur = _state.value
        if (normalized in cur.claimedBossRewards) return@synchronized false
        persistLocked(cur.copy(claimedBossRewards = cur.claimedBossRewards + normalized))
        true
    }

    fun advanceRivalArc(worldId: String): Int = synchronized(lock) {
        val key = worldId.trim().ifEmpty { "default" }
        val cur = _state.value
        val nextStage = ((cur.rivalArcStages[key] ?: 0) + 1).coerceAtMost(MAX_RIVAL_STAGE)
        val nextMap = cur.rivalArcStages.toMutableMap().apply { put(key, nextStage) }
        persistLocked(cur.copy(rivalArcStages = nextMap))
        nextStage
    }

    fun setAmbientAudioEnabled(enabled: Boolean) = synchronized(lock) {
        val cur = _state.value
        if (cur.ambientAudioEnabled == enabled) return@synchronized
        persistLocked(cur.copy(ambientAudioEnabled = enabled))
    }

    fun replaceAll(snapshot: PartyVitalsSnapshot) = synchronized(lock) {
        persistLocked(snapshot)
    }

    companion object {
        private const val PREFS_NAME = "dextactics_party_vitals"
        private const val KEY_MOVE_PP = "member_move_pp"
        private const val KEY_MEMBER_XP = "member_xp"
        private const val KEY_DISMISSED_EVO = "dismissed_evo_levels"
        private const val KEY_CLAIMED_BOSSES = "claimed_boss_rewards"
        private const val KEY_RIVAL_STAGES = "rival_arc_stages"
        private const val KEY_AMBIENT_AUDIO = "ambient_audio_enabled"
        private const val MAX_RIVAL_STAGE = 10

        fun ppKey(memberId: Long, moveApiName: String): String =
            "${memberId}:${moveApiName.lowercase().trim()}"

        private fun serializeStringIntMap(map: Map<String, Int>): String =
            map.entries
                .filter { it.key.isNotBlank() }
                .joinToString(";") { (k, v) -> "${k.replace(";", "_").replace("=", "_")}=$v" }

        private fun deserializeStringIntMap(raw: String): Map<String, Int> {
            if (raw.isBlank()) return emptyMap()
            val out = HashMap<String, Int>()
            raw.split(';').forEach { pair ->
                val idx = pair.lastIndexOf('=')
                if (idx > 0) {
                    val k = pair.substring(0, idx)
                    val v = pair.substring(idx + 1).toIntOrNull()
                    if (k.isNotBlank() && v != null) out[k] = v
                }
            }
            return out
        }

        private fun serializeLongIntMap(map: Map<Long, Int>): String =
            map.entries.joinToString(";") { (k, v) -> "$k=$v" }

        private fun deserializeLongIntMap(raw: String): Map<Long, Int> {
            if (raw.isBlank()) return emptyMap()
            val out = HashMap<Long, Int>()
            raw.split(';').forEach { pair ->
                val idx = pair.indexOf('=')
                if (idx > 0) {
                    val k = pair.substring(0, idx).toLongOrNull()
                    val v = pair.substring(idx + 1).toIntOrNull()
                    if (k != null && v != null) out[k] = v
                }
            }
            return out
        }
    }
}
