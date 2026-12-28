package com.example.domain

import org.json.JSONArray
import org.json.JSONObject

/**
 * Modular v2 unified backup payload models and JSON helpers so [BackupCodec]
 * remains concise and easy to audit.
 */
data class BackupPartyVitalsSnapshot(
    val memberMovePp: Map<String, Int> = emptyMap(),
    val memberXp: Map<Long, Int> = emptyMap(),
    val dismissedEvoLevels: Map<Long, Int> = emptyMap(),
    val claimedBossRewards: Set<String> = emptySet(),
    val rivalArcStages: Map<String, Int> = emptyMap()
)

data class BackupChronicleRecord(
    val id: String,
    val regionId: String,
    val title: String,
    val body: String,
    val tag: String,
    val createdAt: Long
)

data class BackupFactionRecord(
    val id: String,
    val regionId: String,
    val name: String,
    val reputation: Int,
    val standing: String,
    val notes: String
)

data class BackupDungeonRecord(
    val dungeonKey: String,
    val floor: Int,
    val cleared: Boolean,
    val notes: String,
    val updatedAt: Long
)

data class BackupRegionTokenRecord(
    val regionId: String,
    val encodedTokens: String,
    val selectedTeamId: Long?
)

data class BackupRegionOverlayRecord(
    val regionId: String,
    val encodedOverlays: String
)

data class BackupInspectionSummary(
    val schema: String,
    val exportedAt: Long,
    val teamsCount: Int,
    val replaysCount: Int,
    val livingDexCount: Int,
    val leagueNodesCount: Int,
    val pcBoxCount: Int,
    val nuzlockeRunsCount: Int,
    val nuzlockeEncountersCount: Int,
    val hasWallet: Boolean,
    val hasPartyVitals: Boolean,
    val hasCampaignSettings: Boolean,
    val chronicleCount: Int,
    val factionsCount: Int,
    val dungeonsCount: Int,
    val tokensRegionsCount: Int,
    val overlaysRegionsCount: Int
)

object BackupV2Extensions {

    fun writePartyVitals(v: BackupPartyVitalsSnapshot): JSONObject {
        val ppObj = JSONObject()
        v.memberMovePp.forEach { (k, count) -> if (k.isNotBlank()) ppObj.put(k, count.coerceAtLeast(0)) }
        val xpObj = JSONObject()
        v.memberXp.forEach { (k, xp) -> xpObj.put(k.toString(), xp.coerceAtLeast(0)) }
        val evoObj = JSONObject()
        v.dismissedEvoLevels.forEach { (k, lv) -> evoObj.put(k.toString(), lv.coerceIn(1, 100)) }
        val rivalObj = JSONObject()
        v.rivalArcStages.forEach { (k, st) -> if (k.isNotBlank()) rivalObj.put(k, st.coerceAtLeast(0)) }
        val bossesArr = JSONArray()
        v.claimedBossRewards.forEach { if (it.isNotBlank()) bossesArr.put(it) }
        return JSONObject()
            .put("memberMovePp", ppObj)
            .put("memberXp", xpObj)
            .put("dismissedEvoLevels", evoObj)
            .put("rivalArcStages", rivalObj)
            .put("claimedBossRewards", bossesArr)
    }

    fun readPartyVitals(obj: JSONObject?): BackupPartyVitalsSnapshot? {
        if (obj == null) return null
        val pp = mutableMapOf<String, Int>()
        obj.optJSONObject("memberMovePp")?.let { o ->
            o.keys().forEach { k -> pp[k] = o.optInt(k, 0).coerceAtLeast(0) }
        }
        val xp = mutableMapOf<Long, Int>()
        obj.optJSONObject("memberXp")?.let { o ->
            o.keys().forEach { k -> k.toLongOrNull()?.let { id -> xp[id] = o.optInt(k, 0).coerceAtLeast(0) } }
        }
        val evo = mutableMapOf<Long, Int>()
        obj.optJSONObject("dismissedEvoLevels")?.let { o ->
            o.keys().forEach { k -> k.toLongOrNull()?.let { id -> evo[id] = o.optInt(k, 1).coerceIn(1, 100) } }
        }
        val rival = mutableMapOf<String, Int>()
        obj.optJSONObject("rivalArcStages")?.let { o ->
            o.keys().forEach { k -> rival[k] = o.optInt(k, 0).coerceAtLeast(0) }
        }
        val bosses = mutableSetOf<String>()
        obj.optJSONArray("claimedBossRewards")?.let { arr ->
            for (i in 0 until arr.length()) {
                val s = arr.optString(i, "").trim()
                if (s.isNotEmpty()) bosses.add(s)
            }
        }
        return BackupPartyVitalsSnapshot(pp, xp, evo, bosses, rival)
    }

    fun writeCampaignSettings(s: CampaignSettings): JSONObject {
        val defeatedArr = JSONArray()
        s.defeatedTrainerIds.forEach { if (it.isNotBlank()) defeatedArr.put(it) }
        return JSONObject()
            .put("difficulty", s.difficulty.name)
            .put("enforcePermadeath", s.nuzlockeRules.enforcePermadeath)
            .put("enforceDupesClause", s.nuzlockeRules.enforceDupesClause)
            .put("enforceShinyClause", s.nuzlockeRules.enforceShinyClause)
            .put("ambientEnabled", s.audio.ambientEnabled)
            .put("battleMusicEnabled", s.audio.battleMusicEnabled)
            .put("ambientVolume", s.audio.ambientVolume.toDouble())
            .put("musicVolume", s.audio.musicVolume.toDouble())
            .put("sfxVolume", s.audio.sfxVolume.toDouble())
            .put("defeatedTrainerIds", defeatedArr)
    }

    fun readCampaignSettings(obj: JSONObject?): CampaignSettings? {
        if (obj == null) return null
        val diff = runCatching {
            CampaignDifficulty.valueOf(obj.optString("difficulty", CampaignDifficulty.STANDARD.name))
        }.getOrDefault(CampaignDifficulty.STANDARD)
        val defeated = mutableSetOf<String>()
        obj.optJSONArray("defeatedTrainerIds")?.let { arr ->
            for (i in 0 until arr.length()) {
                val s = arr.optString(i, "").trim()
                if (s.isNotEmpty()) defeated.add(s)
            }
        }
        return CampaignSettings(
            difficulty = diff,
            nuzlockeRules = NuzlockeRules(
                enforcePermadeath = obj.optBoolean("enforcePermadeath", true),
                enforceDupesClause = obj.optBoolean("enforceDupesClause", true),
                enforceShinyClause = obj.optBoolean("enforceShinyClause", true)
            ),
            audio = AudioMixerSettings(
                ambientEnabled = obj.optBoolean("ambientEnabled", false),
                battleMusicEnabled = obj.optBoolean("battleMusicEnabled", false),
                ambientVolume = obj.optDouble("ambientVolume", 0.28).toFloat(),
                musicVolume = obj.optDouble("musicVolume", 0.24).toFloat(),
                sfxVolume = obj.optDouble("sfxVolume", 0.85).toFloat()
            ).clamped(),
            defeatedTrainerIds = defeated
        )
    }

    fun writeChronicle(items: List<BackupChronicleRecord>): JSONArray {
        val arr = JSONArray()
        items.forEach { c ->
            arr.put(
                JSONObject()
                    .put("id", c.id)
                    .put("regionId", c.regionId)
                    .put("title", c.title)
                    .put("body", c.body)
                    .put("tag", c.tag)
                    .put("createdAt", c.createdAt)
            )
        }
        return arr
    }

    fun readChronicle(arr: JSONArray?): List<BackupChronicleRecord> {
        if (arr == null) return emptyList()
        val out = mutableListOf<BackupChronicleRecord>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id", "").ifBlank { continue }
            out += BackupChronicleRecord(
                id = id,
                regionId = o.optString("regionId", ""),
                title = o.optString("title", "Note"),
                body = o.optString("body", ""),
                tag = o.optString("tag", "Session"),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }
        return out
    }

    fun writeFactions(items: List<BackupFactionRecord>): JSONArray {
        val arr = JSONArray()
        items.forEach { f ->
            arr.put(
                JSONObject()
                    .put("id", f.id)
                    .put("regionId", f.regionId)
                    .put("name", f.name)
                    .put("reputation", f.reputation)
                    .put("standing", f.standing)
                    .put("notes", f.notes)
            )
        }
        return arr
    }

    fun readFactions(arr: JSONArray?): List<BackupFactionRecord> {
        if (arr == null) return emptyList()
        val out = mutableListOf<BackupFactionRecord>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id", "").ifBlank { continue }
            out += BackupFactionRecord(
                id = id,
                regionId = o.optString("regionId", ""),
                name = o.optString("name", "Faction"),
                reputation = o.optInt("reputation", 0),
                standing = o.optString("standing", "Neutral"),
                notes = o.optString("notes", "")
            )
        }
        return out
    }

    fun writeDungeons(items: List<BackupDungeonRecord>): JSONArray {
        val arr = JSONArray()
        items.forEach { d ->
            arr.put(
                JSONObject()
                    .put("dungeonKey", d.dungeonKey)
                    .put("floor", d.floor)
                    .put("cleared", d.cleared)
                    .put("notes", d.notes)
                    .put("updatedAt", d.updatedAt)
            )
        }
        return arr
    }

    fun readDungeons(arr: JSONArray?): List<BackupDungeonRecord> {
        if (arr == null) return emptyList()
        val out = mutableListOf<BackupDungeonRecord>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val key = o.optString("dungeonKey", "").ifBlank { continue }
            out += BackupDungeonRecord(
                dungeonKey = key,
                floor = o.optInt("floor", 1).coerceAtLeast(1),
                cleared = o.optBoolean("cleared", false),
                notes = o.optString("notes", ""),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }
        return out
    }

    fun writeTokens(items: List<BackupRegionTokenRecord>): JSONArray {
        val arr = JSONArray()
        items.forEach { t ->
            val o = JSONObject()
                .put("regionId", t.regionId)
                .put("encodedTokens", t.encodedTokens)
            t.selectedTeamId?.let { o.put("selectedTeamId", it) }
            arr.put(o)
        }
        return arr
    }

    fun readTokens(arr: JSONArray?): List<BackupRegionTokenRecord> {
        if (arr == null) return emptyList()
        val out = mutableListOf<BackupRegionTokenRecord>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val rId = o.optString("regionId", "").ifBlank { continue }
            val sel = if (o.has("selectedTeamId")) o.optLong("selectedTeamId") else null
            out += BackupRegionTokenRecord(rId, o.optString("encodedTokens", ""), sel)
        }
        return out
    }

    fun writeOverlays(items: List<BackupRegionOverlayRecord>): JSONArray {
        val arr = JSONArray()
        items.forEach { ov ->
            arr.put(
                JSONObject()
                    .put("regionId", ov.regionId)
                    .put("encodedOverlays", ov.encodedOverlays)
            )
        }
        return arr
    }

    fun readOverlays(arr: JSONArray?): List<BackupRegionOverlayRecord> {
        if (arr == null) return emptyList()
        val out = mutableListOf<BackupRegionOverlayRecord>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val rId = o.optString("regionId", "").ifBlank { continue }
            out += BackupRegionOverlayRecord(rId, o.optString("encodedOverlays", ""))
        }
        return out
    }
}
