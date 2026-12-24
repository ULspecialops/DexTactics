package com.example.domain

import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure Kotlin full backup & restore JSON serializer for teams and battle replays.
 * Designed to pair with Android SAF CreateDocument / OpenDocument (zero storage permissions).
 */
data class BackupWalletSnapshot(
    val pokeDollars: Int,
    val bag: Map<String, Int> = emptyMap(),
    val gmInfiniteMoney: Boolean = false
)

data class FullBackupPayload(
    val teams: List<TeamWithMembers>,
    val replays: List<BattleReplayModel>,
    val exportedAt: Long,
    val wallet: BackupWalletSnapshot? = null
)

object BackupCodec {

    fun exportBackup(
        teams: List<TeamWithMembers>,
        replays: List<BattleReplayModel>,
        exportedAt: Long = System.currentTimeMillis(),
        wallet: BackupWalletSnapshot? = null
    ): String {
        val root = JSONObject()
        root.put("schema", "dextactics-backup-v1")
        root.put("exportedAt", exportedAt)

        val teamsArr = JSONArray()
        teams.forEach { t ->
            val tObj = JSONObject()
                .put("name", t.name)
                .put("notes", t.notes)
                .put("updatedAt", t.updatedAt)
                .put("folder", t.folder)
                .put("tagsCsv", t.tags.joinToString(","))
                .put("isFavorite", t.isFavorite)
                .put("wins", t.wins)
                .put("losses", t.losses)
            val memArr = JSONArray()
            t.members.forEach { m ->
                memArr.put(
                    JSONObject()
                        .put("slotOrder", m.slotOrder)
                        .put("pokemonId", m.pokemonId)
                        .put("apiName", m.apiName)
                        .put("speciesName", m.speciesName)
                        .put("nickname", m.nickname)
                        .put("typesCsv", m.types.joinToString(",") { it.name })
                        .put("ability", m.ability)
                        .put("heldItem", m.heldItem)
                        .put("teraType", m.teraType?.name ?: "")
                        .put("gender", m.gender.name)
                        .put("isShiny", m.isShiny)
                        .put("level", m.level)
                        .put("nature", m.nature.name)
                        .put("currentHp", m.currentHp)
                        .put("formId", m.formId)
                        .put("baseStats", statsToJson(m.baseStats))
                        .put("ivs", statsToJson(m.ivs))
                        .put("evs", statsToJson(m.evs))
                        .put("statPoints", statsToJson(m.statPoints))
                        .put("movesCsv", m.moveApiNames.joinToString(","))
                )
            }
            tObj.put("members", memArr)
            teamsArr.put(tObj)
        }
        root.put("teams", teamsArr)

        val replaysArr = JSONArray()
        replays.forEach { r ->
            replaysArr.put(JSONObject(ReplayCodec.exportReplay(r)))
        }
        root.put("replays", replaysArr)
        wallet?.let { w ->
            val bagObj = JSONObject()
            w.bag.forEach { (k, v) -> if (v > 0) bagObj.put(k, v) }
            root.put(
                "wallet",
                JSONObject()
                    .put("pokeDollars", w.pokeDollars.coerceAtLeast(0))
                    .put("gmInfiniteMoney", w.gmInfiniteMoney)
                    .put("bag", bagObj)
            )
        }
        return root.toString(2)
    }

    fun importBackup(json: String): Result<FullBackupPayload> = runCatching {
        val root = JSONObject(json)
        val schema = root.optString("schema", "")
        if (schema.isNotEmpty() && schema != "dextactics-backup-v1") {
            throw IllegalArgumentException("Unsupported backup schema: $schema")
        }
        require(root.has("teams") || root.has("replays") || root.has("wallet")) {
            "Backup JSON is missing teams, replays, and wallet sections."
        }
        val exportedAt = root.optLong("exportedAt", System.currentTimeMillis())

        val wallet = root.optJSONObject("wallet")?.let { wObj ->
            val bagMap = mutableMapOf<String, Int>()
            val bagObj = wObj.optJSONObject("bag")
            if (bagObj != null) {
                val keys = bagObj.keys()
                while (keys.hasNext()) {
                    val rawKey = keys.next()
                    val k = SessionWalletSnapshot.itemKey(rawKey)
                    val count = bagObj.optLong(rawKey, 0L).coerceIn(0L, SessionWalletSnapshot.MAX_ITEM_STACK.toLong()).toInt()
                    if (k.isNotEmpty() && count > 0) bagMap[k] = count
                }
            }
            BackupWalletSnapshot(
                pokeDollars = wObj.optLong("pokeDollars", 0L).coerceIn(0L, SessionWalletSnapshot.MAX_DOLLARS.toLong()).toInt(),
                bag = bagMap,
                gmInfiniteMoney = wObj.optBoolean("gmInfiniteMoney", false)
            )
        }

        val teams = mutableListOf<TeamWithMembers>()
        val teamsArr = root.optJSONArray("teams") ?: JSONArray()
        for (i in 0 until teamsArr.length()) {
            val tObj = teamsArr.getJSONObject(i)
            val memArr = tObj.optJSONArray("members") ?: JSONArray()
            val members = mutableListOf<TeamMemberModel>()
            for (j in 0 until memArr.length()) {
                val m = memArr.getJSONObject(j)
                val natureName = m.optString("nature", Nature.HARDY.name)
                val nature = Nature.entries.firstOrNull { it.name == natureName } ?: Nature.HARDY
                val types = m.optString("typesCsv", "NORMAL")
                    .split(",")
                    .mapNotNull { t -> PokeType.entries.firstOrNull { it.name == t.trim().uppercase() } }
                    .ifEmpty { listOf(PokeType.NORMAL) }
                val teraRaw = m.optString("teraType", "")
                val teraType = PokeType.entries.firstOrNull { it.name == teraRaw.uppercase() }
                val genderRaw = m.optString("gender", PokemonGender.UNKNOWN.name)
                val gender = PokemonGender.entries.firstOrNull { it.name == genderRaw } ?: PokemonGender.UNKNOWN
                val moveNames = m.optString("movesCsv", "")
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                val baseStats = statsFromJson(m.optJSONObject("baseStats"), StatsBlock(80, 80, 80, 80, 80, 80))
                val ivs = statsFromJson(m.optJSONObject("ivs"), StatsBlock.MAX_IVS)
                val evs = statsFromJson(m.optJSONObject("evs"), StatsBlock.ZERO_EVS)
                val pokemonId = m.optInt("pokemonId", 1)
                val level = m.optInt("level", 50)
                val fallbackHp = MainlineMechanics.calculateStats(baseStats, ivs, evs, level, nature, pokemonId).hp
                members += TeamMemberModel(
                    id = 0L,
                    teamId = 0L,
                    pokemonId = pokemonId,
                    apiName = m.optString("apiName", ""),
                    speciesName = m.optString("speciesName", "Pokémon"),
                    nickname = m.optString("nickname", ""),
                    level = level,
                    nature = nature,
                    ability = m.optString("ability", ""),
                    heldItem = m.optString("heldItem", ""),
                    teraType = teraType,
                    types = types,
                    baseStats = baseStats,
                    ivs = ivs,
                    evs = evs,
                    moveApiNames = moveNames,
                    currentHp = m.optInt("currentHp", fallbackHp),
                    slotOrder = m.optInt("slotOrder", j),
                    gender = gender,
                    isShiny = m.optBoolean("isShiny", false),
                    formId = m.optInt("formId", pokemonId),
                    statPoints = statsFromJson(m.optJSONObject("statPoints"), StatsBlock.ZERO_EVS)
                )
            }
            val tags = tObj.optString("tagsCsv", "")
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            teams += TeamWithMembers(
                id = 0L,
                name = tObj.optString("name", "Imported Team").ifBlank { "Imported Team" },
                notes = tObj.optString("notes", ""),
                updatedAt = tObj.optLong("updatedAt", System.currentTimeMillis()),
                members = members,
                folder = tObj.optString("folder", ""),
                tags = tags,
                isFavorite = tObj.optBoolean("isFavorite", false),
                wins = tObj.optInt("wins", 0),
                losses = tObj.optInt("losses", 0)
            )
        }

        val replays = mutableListOf<BattleReplayModel>()
        val replaysArr = root.optJSONArray("replays") ?: JSONArray()
        for (i in 0 until replaysArr.length()) {
            ReplayCodec.importReplay(replaysArr.getJSONObject(i).toString()).getOrNull()?.let(replays::add)
        }

        FullBackupPayload(teams = teams, replays = replays, exportedAt = exportedAt, wallet = wallet)
    }

    private fun statsToJson(s: StatsBlock): JSONObject = JSONObject()
        .put("hp", s.hp).put("atk", s.atk).put("def", s.def)
        .put("spa", s.spa).put("spd", s.spd).put("spe", s.spe)

    private fun statsFromJson(o: JSONObject?, fallback: StatsBlock): StatsBlock {
        if (o == null) return fallback
        return StatsBlock(
            hp = o.optInt("hp", fallback.hp),
            atk = o.optInt("atk", fallback.atk),
            def = o.optInt("def", fallback.def),
            spa = o.optInt("spa", fallback.spa),
            spd = o.optInt("spd", fallback.spd),
            spe = o.optInt("spe", fallback.spe)
        )
    }
}
