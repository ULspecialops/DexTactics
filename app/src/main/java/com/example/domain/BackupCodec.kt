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

data class BackupLivingDexEntry(
    val pokemonId: Int,
    val status: LivingDexStatus
)

data class FullBackupPayload(
    val teams: List<TeamWithMembers>,
    val replays: List<BattleReplayModel>,
    val exportedAt: Long,
    val wallet: BackupWalletSnapshot? = null,
    val livingDex: List<BackupLivingDexEntry> = emptyList(),
    val leagueNodes: List<GymLeagueNodeModel> = emptyList(),
    val pcBox: List<PcBoxEntry> = emptyList(),
    val nuzlockeRuns: List<NuzlockeRunModel> = emptyList(),
    val nuzlockeEncounters: List<NuzlockeEncounterModel> = emptyList(),
    val schemaVersion: Int = 2,
    val partyVitals: BackupPartyVitalsSnapshot? = null,
    val campaignSettings: CampaignSettings? = null,
    val chronicle: List<BackupChronicleRecord> = emptyList(),
    val factions: List<BackupFactionRecord> = emptyList(),
    val dungeons: List<BackupDungeonRecord> = emptyList(),
    val regionTokens: List<BackupRegionTokenRecord> = emptyList(),
    val regionOverlays: List<BackupRegionOverlayRecord> = emptyList()
)

object BackupCodec {

    const val SCHEMA_V1 = "dextactics-backup-v1"
    const val SCHEMA_V2 = "dextactics-backup-v2"

    fun exportBackup(
        teams: List<TeamWithMembers>,
        replays: List<BattleReplayModel>,
        exportedAt: Long = System.currentTimeMillis(),
        wallet: BackupWalletSnapshot? = null,
        livingDex: List<BackupLivingDexEntry> = emptyList(),
        leagueNodes: List<GymLeagueNodeModel> = emptyList(),
        pcBox: List<PcBoxEntry> = emptyList(),
        nuzlockeRuns: List<NuzlockeRunModel> = emptyList(),
        nuzlockeEncounters: List<NuzlockeEncounterModel> = emptyList(),
        partyVitals: BackupPartyVitalsSnapshot? = null,
        campaignSettings: CampaignSettings? = null,
        chronicle: List<BackupChronicleRecord> = emptyList(),
        factions: List<BackupFactionRecord> = emptyList(),
        dungeons: List<BackupDungeonRecord> = emptyList(),
        regionTokens: List<BackupRegionTokenRecord> = emptyList(),
        regionOverlays: List<BackupRegionOverlayRecord> = emptyList()
    ): String {
        val root = JSONObject()
        root.put("schema", SCHEMA_V2)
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
        if (livingDex.isNotEmpty()) {
            val dexArr = JSONArray()
            livingDex.forEach { d ->
                dexArr.put(JSONObject().put("id", d.pokemonId).put("status", d.status.name))
            }
            root.put("livingDex", dexArr)
        }
        if (leagueNodes.isNotEmpty()) {
            val lgArr = JSONArray()
            leagueNodes.forEach { n ->
                val slotsArr = JSONArray()
                n.slots.forEach { s ->
                    slotsArr.put(
                        JSONObject()
                            .put("pokemonId", s.pokemonId)
                            .put("speciesName", s.speciesName)
                            .put("level", s.level)
                            .put("role", s.role)
                    )
                }
                lgArr.put(
                    JSONObject()
                        .put("id", n.id)
                        .put("regionKey", n.regionKey)
                        .put("orderIndex", n.orderIndex)
                        .put("tier", n.tier.name)
                        .put("title", n.title)
                        .put("leaderName", n.leaderName)
                        .put("specialtyType", n.specialtyType.name)
                        .put("levelCap", n.levelCap)
                        .put("wins", n.wins)
                        .put("losses", n.losses)
                        .put("cleared", n.cleared)
                        .put("clearedAt", n.clearedAt)
                        .put("slots", slotsArr)
                )
            }
            root.put("leagueNodes", lgArr)
        }
        if (pcBox.isNotEmpty()) {
            val boxArr = JSONArray()
            pcBox.forEach { e ->
                boxArr.put(
                    JSONObject()
                        .put("pokemonId", e.pokemonId)
                        .put("speciesName", e.speciesName)
                        .put("nickname", e.nickname)
                        .put("level", e.level)
                        .put("isShiny", e.isShiny)
                        .put("ballName", e.ballName)
                        .put("caughtLocation", e.caughtLocation)
                        .put("boxName", e.boxName)
                        .put("loyalty", e.loyalty)
                        .put("notes", e.notes)
                        .put("caughtAt", e.caughtAt)
                )
            }
            root.put("pcBox", boxArr)
        }
        if (nuzlockeRuns.isNotEmpty()) {
            val runsArr = JSONArray()
            nuzlockeRuns.forEach { r ->
                runsArr.put(
                    JSONObject()
                        .put("id", r.id)
                        .put("name", r.name)
                        .put("regionId", r.regionId)
                        .put("regionName", r.regionName)
                        .put("duplicateClause", r.duplicateClause)
                        .put("setMode", r.setMode)
                        .put("hardcoreLevelCap", r.hardcoreLevelCap)
                        .put("levelCap", r.levelCap)
                        .put("status", r.status.name)
                        .put("createdAt", r.createdAt)
                        .put("updatedAt", r.updatedAt)
                )
            }
            root.put("nuzlockeRuns", runsArr)
        }
        if (nuzlockeEncounters.isNotEmpty()) {
            val encArr = JSONArray()
            nuzlockeEncounters.forEach { e ->
                encArr.put(
                    JSONObject()
                        .put("runId", e.runId)
                        .put("routeKey", e.routeKey)
                        .put("routeLabel", e.routeLabel)
                        .put("pokemonId", e.pokemonId)
                        .put("speciesName", e.speciesName)
                        .put("nickname", e.nickname)
                        .put("status", e.status.name)
                        .put("caughtLevel", e.caughtLevel)
                        .put("notes", e.notes)
                        .put("causeOfDefeat", e.causeOfDefeat)
                        .put("updatedAt", e.updatedAt)
                )
            }
            root.put("nuzlockeEncounters", encArr)
        }
        partyVitals?.let { root.put("partyVitals", BackupV2Extensions.writePartyVitals(it)) }
        campaignSettings?.let { root.put("campaignSettings", BackupV2Extensions.writeCampaignSettings(it)) }
        if (chronicle.isNotEmpty()) root.put("chronicle", BackupV2Extensions.writeChronicle(chronicle))
        if (factions.isNotEmpty()) root.put("factions", BackupV2Extensions.writeFactions(factions))
        if (dungeons.isNotEmpty()) root.put("dungeons", BackupV2Extensions.writeDungeons(dungeons))
        if (regionTokens.isNotEmpty()) root.put("regionTokens", BackupV2Extensions.writeTokens(regionTokens))
        if (regionOverlays.isNotEmpty()) root.put("regionOverlays", BackupV2Extensions.writeOverlays(regionOverlays))
        return root.toString(2)
    }

    fun inspectBackup(json: String): Result<BackupInspectionSummary> = importBackup(json).map { p ->
        BackupInspectionSummary(
            schema = if (p.schemaVersion >= 2) SCHEMA_V2 else SCHEMA_V1,
            exportedAt = p.exportedAt,
            teamsCount = p.teams.size,
            replaysCount = p.replays.size,
            livingDexCount = p.livingDex.size,
            leagueNodesCount = p.leagueNodes.size,
            pcBoxCount = p.pcBox.size,
            nuzlockeRunsCount = p.nuzlockeRuns.size,
            nuzlockeEncountersCount = p.nuzlockeEncounters.size,
            hasWallet = p.wallet != null,
            hasPartyVitals = p.partyVitals != null,
            hasCampaignSettings = p.campaignSettings != null,
            chronicleCount = p.chronicle.size,
            factionsCount = p.factions.size,
            dungeonsCount = p.dungeons.size,
            tokensRegionsCount = p.regionTokens.size,
            overlaysRegionsCount = p.regionOverlays.size
        )
    }

    fun importBackup(json: String): Result<FullBackupPayload> = runCatching {
        val root = JSONObject(json)
        val schema = root.optString("schema", "")
        if (schema.isNotEmpty() && schema != SCHEMA_V1 && schema != SCHEMA_V2) {
            throw IllegalArgumentException("Unsupported backup schema: $schema")
        }
        val schemaVersion = if (schema == SCHEMA_V2) 2 else 1
        require(
            root.has("teams") || root.has("replays") || root.has("wallet") ||
                root.has("livingDex") || root.has("leagueNodes") || root.has("pcBox") ||
                root.has("nuzlockeRuns") || root.has("partyVitals") || root.has("campaignSettings") ||
                root.has("chronicle") || root.has("factions") || root.has("dungeons")
        ) {
            "Backup JSON is missing recognized sections."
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

        val livingDex = mutableListOf<BackupLivingDexEntry>()
        val dexArr = root.optJSONArray("livingDex") ?: JSONArray()
        for (i in 0 until dexArr.length()) {
            val d = dexArr.optJSONObject(i) ?: continue
            val id = d.optInt("id", 0)
            if (id <= 0) continue
            val status = LivingDexStatus.fromRaw(d.optString("status", LivingDexStatus.SEEN.name))
            livingDex += BackupLivingDexEntry(id, status)
        }

        val leagueNodes = mutableListOf<GymLeagueNodeModel>()
        val lgArr = root.optJSONArray("leagueNodes") ?: JSONArray()
        for (i in 0 until lgArr.length()) {
            val n = lgArr.optJSONObject(i) ?: continue
            val id = n.optString("id", "").ifBlank { continue }
            val slotsArr = n.optJSONArray("slots") ?: JSONArray()
            val slots = mutableListOf<GmEncounterSlot>()
            for (j in 0 until slotsArr.length()) {
                val s = slotsArr.optJSONObject(j) ?: continue
                slots += GmEncounterSlot(
                    pokemonId = s.optInt("pokemonId", 1).coerceAtLeast(1),
                    speciesName = s.optString("speciesName", "Pokémon"),
                    level = s.optInt("level", 10).coerceIn(1, 100),
                    role = s.optString("role", "Lead")
                )
            }
            val typeName = n.optString("specialtyType", PokeType.NORMAL.name)
            val specialty = PokeType.entries.firstOrNull { it.name.equals(typeName, ignoreCase = true) } ?: PokeType.NORMAL
            leagueNodes += GymLeagueNodeModel(
                id = id,
                regionKey = n.optString("regionKey", "default"),
                orderIndex = n.optInt("orderIndex", i).coerceAtLeast(0),
                tier = LeagueTier.fromRaw(n.optString("tier", LeagueTier.GYM.name)),
                title = n.optString("title", "Gym"),
                leaderName = n.optString("leaderName", "Leader"),
                specialtyType = specialty,
                levelCap = n.optInt("levelCap", 14).coerceIn(1, 100),
                slots = slots,
                wins = n.optInt("wins", 0).coerceAtLeast(0),
                losses = n.optInt("losses", 0).coerceAtLeast(0),
                cleared = n.optBoolean("cleared", false),
                clearedAt = n.optLong("clearedAt", 0L).coerceAtLeast(0L)
            )
        }

        val pcBox = mutableListOf<PcBoxEntry>()
        val boxArr = root.optJSONArray("pcBox") ?: JSONArray()
        for (i in 0 until boxArr.length()) {
            val e = boxArr.optJSONObject(i) ?: continue
            val pid = e.optInt("pokemonId", 0)
            if (pid <= 0) continue
            pcBox += PcBoxEntry(
                id = 0L,
                pokemonId = pid,
                speciesName = e.optString("speciesName", "Pokémon"),
                nickname = e.optString("nickname", ""),
                level = e.optInt("level", 10).coerceIn(1, 100),
                isShiny = e.optBoolean("isShiny", false),
                ballName = e.optString("ballName", "Poke Ball"),
                caughtLocation = e.optString("caughtLocation", ""),
                boxName = e.optString("boxName", "Box 1").ifBlank { "Box 1" },
                loyalty = e.optInt("loyalty", 70).coerceIn(0, 100),
                notes = e.optString("notes", ""),
                caughtAt = e.optLong("caughtAt", System.currentTimeMillis())
            )
        }

        val nuzlockeRuns = mutableListOf<NuzlockeRunModel>()
        val runsArr = root.optJSONArray("nuzlockeRuns") ?: JSONArray()
        for (i in 0 until runsArr.length()) {
            val r = runsArr.optJSONObject(i) ?: continue
            val id = r.optString("id", "").ifBlank { continue }
            nuzlockeRuns += NuzlockeRunModel(
                id = id,
                name = r.optString("name", "Run"),
                regionId = r.optString("regionId", ""),
                regionName = r.optString("regionName", "Kanto"),
                duplicateClause = r.optBoolean("duplicateClause", true),
                setMode = r.optBoolean("setMode", true),
                hardcoreLevelCap = r.optBoolean("hardcoreLevelCap", true),
                levelCap = r.optInt("levelCap", 14).coerceIn(1, 100),
                status = NuzlockeRunStatus.fromRaw(r.optString("status", NuzlockeRunStatus.ACTIVE.name)),
                createdAt = r.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = r.optLong("updatedAt", System.currentTimeMillis())
            )
        }

        val nuzlockeEncounters = mutableListOf<NuzlockeEncounterModel>()
        val encArr = root.optJSONArray("nuzlockeEncounters") ?: JSONArray()
        for (i in 0 until encArr.length()) {
            val e = encArr.optJSONObject(i) ?: continue
            val runId = e.optString("runId", "").ifBlank { continue }
            nuzlockeEncounters += NuzlockeEncounterModel(
                id = 0L,
                runId = runId,
                routeKey = e.optString("routeKey", "route"),
                routeLabel = e.optString("routeLabel", "Route"),
                pokemonId = e.optInt("pokemonId", 0).coerceAtLeast(0),
                speciesName = e.optString("speciesName", ""),
                nickname = e.optString("nickname", ""),
                status = NuzlockeEncounterStatus.fromRaw(e.optString("status", NuzlockeEncounterStatus.CAUGHT.name)),
                caughtLevel = e.optInt("caughtLevel", 5).coerceIn(1, 100),
                notes = e.optString("notes", ""),
                causeOfDefeat = e.optString("causeOfDefeat", ""),
                updatedAt = e.optLong("updatedAt", System.currentTimeMillis())
            )
        }

        FullBackupPayload(
            teams = teams,
            replays = replays,
            exportedAt = exportedAt,
            wallet = wallet,
            livingDex = livingDex,
            leagueNodes = leagueNodes,
            pcBox = pcBox,
            nuzlockeRuns = nuzlockeRuns,
            nuzlockeEncounters = nuzlockeEncounters,
            schemaVersion = schemaVersion,
            partyVitals = BackupV2Extensions.readPartyVitals(root.optJSONObject("partyVitals")),
            campaignSettings = BackupV2Extensions.readCampaignSettings(root.optJSONObject("campaignSettings")),
            chronicle = BackupV2Extensions.readChronicle(root.optJSONArray("chronicle")),
            factions = BackupV2Extensions.readFactions(root.optJSONArray("factions")),
            dungeons = BackupV2Extensions.readDungeons(root.optJSONArray("dungeons")),
            regionTokens = BackupV2Extensions.readTokens(root.optJSONArray("regionTokens")),
            regionOverlays = BackupV2Extensions.readOverlays(root.optJSONArray("regionOverlays"))
        )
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
