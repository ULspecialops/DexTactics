package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DexDao {
    // Index queries
    @Query("SELECT * FROM pokemon_index ORDER BY id ASC")
    fun observePokemonIndex(): Flow<List<PokemonIndexEntity>>

    @Query("SELECT COUNT(*) FROM pokemon_index")
    suspend fun getIndexCount(): Int

    @Query("SELECT COUNT(*) FROM pokemon_detail_cache")
    fun observeCachedDetailCount(): Flow<Int>

    @Query("SELECT id FROM pokemon_detail_cache WHERE id BETWEEN 1 AND 1025")
    suspend fun getCachedDetailIds(): List<Int>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIndexBatch(items: List<PokemonIndexEntity>)

    @Query(
        """
        UPDATE pokemon_index 
        SET typesCsv = :typesCsv, isCached = 1, 
            bst = :bst, baseHp = :hp, baseAtk = :atk, baseDef = :def, 
            baseSpa = :spa, baseSpd = :spd, baseSpe = :spe 
        WHERE id = :id
        """
    )
    suspend fun markIndexCached(
        id: Int,
        typesCsv: String,
        bst: Int,
        hp: Int,
        atk: Int,
        def: Int,
        spa: Int,
        spd: Int,
        spe: Int
    )

    // Detail cache queries
    @Query("SELECT * FROM pokemon_detail_cache WHERE id = :id LIMIT 1")
    suspend fun getCachedDetail(id: Int): PokemonDetailEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDetail(detail: PokemonDetailEntity)

    // User metadata (Favorites, Notes, Recent History)
    @Query("SELECT * FROM pokemon_user_meta")
    fun observeAllUserMeta(): Flow<List<PokemonUserMetaEntity>>

    @Query("SELECT * FROM pokemon_user_meta WHERE pokemonId = :pokemonId LIMIT 1")
    suspend fun getUserMeta(pokemonId: Int): PokemonUserMetaEntity?

    @Query("SELECT * FROM pokemon_user_meta WHERE pokemonId IN (:ids)")
    suspend fun getUserMetaBatch(ids: List<Int>): List<PokemonUserMetaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserMeta(meta: PokemonUserMetaEntity)

    // Evolution chain cache
    @Query("SELECT * FROM evolution_chain_cache WHERE chainId = :chainId LIMIT 1")
    suspend fun getCachedEvolutionChain(chainId: Int): EvolutionChainEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEvolutionChain(entity: EvolutionChainEntity)

    // Move cache & index
    @Query("SELECT * FROM move_cache WHERE apiName = :apiName LIMIT 1")
    suspend fun getCachedMove(apiName: String): MoveCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMove(move: MoveCacheEntity)

    @Query("SELECT * FROM move_cache ORDER BY displayName ASC")
    fun observeAllCachedMoves(): Flow<List<MoveCacheEntity>>

    @Query("SELECT * FROM move_cache ORDER BY displayName ASC")
    suspend fun getAllCachedMoves(): List<MoveCacheEntity>

    @Query("SELECT * FROM move_index ORDER BY displayName ASC")
    fun observeMoveIndex(): Flow<List<MoveIndexEntity>>

    @Query("SELECT COUNT(*) FROM move_index")
    suspend fun getMoveIndexCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMoveIndexBatch(items: List<MoveIndexEntity>)

    // Ability index & cache
    @Query("SELECT * FROM ability_index ORDER BY displayName ASC")
    fun observeAbilityIndex(): Flow<List<AbilityIndexEntity>>

    @Query("SELECT COUNT(*) FROM ability_index")
    suspend fun getAbilityIndexCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAbilityIndexBatch(items: List<AbilityIndexEntity>)

    @Query("SELECT * FROM ability_cache WHERE apiName = :apiName LIMIT 1")
    suspend fun getCachedAbility(apiName: String): AbilityCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAbility(ability: AbilityCacheEntity)

    // Team queries
    @Query("SELECT * FROM teams ORDER BY updatedAt DESC")
    fun observeTeams(): Flow<List<TeamEntity>>

    @Query("SELECT * FROM team_members ORDER BY teamId ASC, slotOrder ASC, id ASC")
    fun observeAllTeamMembers(): Flow<List<TeamMemberEntity>>

    @Query("SELECT COUNT(*) FROM team_members WHERE teamId = :teamId")
    suspend fun getMemberCount(teamId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTeam(team: TeamEntity): Long

    @Update
    suspend fun updateTeam(team: TeamEntity)

    @Query("UPDATE teams SET updatedAt = :timestamp WHERE id = :teamId")
    suspend fun touchTeam(teamId: Long, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE teams SET folder = :folder, tagsCsv = :tagsCsv, isFavorite = :isFavorite, updatedAt = :timestamp WHERE id = :teamId")
    suspend fun updateTeamMeta(
        teamId: Long,
        folder: String,
        tagsCsv: String,
        isFavorite: Boolean,
        timestamp: Long = System.currentTimeMillis()
    )

    @Query("UPDATE teams SET wins = wins + :winDelta, losses = losses + :lossDelta, updatedAt = :timestamp WHERE id = :teamId")
    suspend fun updateTeamRecord(
        teamId: Long,
        winDelta: Int,
        lossDelta: Int,
        timestamp: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM teams WHERE id = :teamId")
    suspend fun deleteTeam(teamId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTeamMember(member: TeamMemberEntity): Long

    @Update
    suspend fun updateTeamMember(member: TeamMemberEntity)

    @Query("UPDATE team_members SET currentHp = :hp WHERE id = :memberId")
    suspend fun updateMemberHp(memberId: Long, hp: Int)

    @Query("DELETE FROM team_members WHERE id = :memberId")
    suspend fun deleteTeamMember(memberId: Long)

    @Transaction
    suspend fun saveCachedPokemon(detail: PokemonDetailEntity) {
        upsertDetail(detail)
        val bst = detail.baseHp + detail.baseAtk + detail.baseDef + detail.baseSpa + detail.baseSpd + detail.baseSpe
        if (detail.id in 1..1025) {
            markIndexCached(
                id = detail.id,
                typesCsv = detail.typesCsv,
                bst = bst,
                hp = detail.baseHp,
                atk = detail.baseAtk,
                def = detail.baseDef,
                spa = detail.baseSpa,
                spd = detail.baseSpd,
                spe = detail.baseSpe
            )
        }
    }

    @Transaction
    suspend fun saveCachedPokemonBatch(details: List<PokemonDetailEntity>) {
        if (details.isEmpty()) return
        details.forEach { saveCachedPokemon(it) }
    }

    // Battle Replays
    @Query("SELECT * FROM battle_replays ORDER BY createdAt DESC LIMIT 40")
    fun observeBattleReplays(): Flow<List<BattleReplayEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReplay(replay: BattleReplayEntity): Long

    @Query("DELETE FROM battle_replays WHERE id = :replayId")
    suspend fun deleteReplay(replayId: Long)

    // Legacy battle logs
    @Query("SELECT * FROM battle_logs ORDER BY timestamp DESC LIMIT 50")
    fun observeBattleLogs(): Flow<List<BattleLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBattleLog(log: BattleLogEntity)

    @Query("DELETE FROM battle_logs")
    suspend fun clearBattleLogs()

    // TTRPG World Atlas
    @Query("SELECT * FROM ttrpg_worlds ORDER BY updatedAt DESC")
    fun observeTtrpgWorlds(): Flow<List<TtrpgWorldEntity>>

    @Query("SELECT * FROM ttrpg_regions ORDER BY worldId ASC, orderIndex ASC")
    fun observeAllTtrpgRegions(): Flow<List<TtrpgRegionEntity>>

    @Query("SELECT * FROM ttrpg_pins ORDER BY regionId ASC, id ASC")
    fun observeAllTtrpgPins(): Flow<List<TtrpgPinEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTtrpgWorld(world: TtrpgWorldEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTtrpgRegions(regions: List<TtrpgRegionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTtrpgPins(pins: List<TtrpgPinEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTtrpgPin(pin: TtrpgPinEntity)

    @Query("DELETE FROM ttrpg_pins WHERE id = :pinId")
    suspend fun deleteTtrpgPin(pinId: String)

    @Query("DELETE FROM ttrpg_worlds WHERE id = :worldId")
    suspend fun deleteTtrpgWorld(worldId: String)

    @Query("UPDATE ttrpg_worlds SET gmNotes = :notes, updatedAt = :timestamp WHERE id = :worldId")
    suspend fun updateTtrpgWorldNotes(worldId: String, notes: String, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE ttrpg_worlds SET updatedAt = :timestamp WHERE id = :worldId")
    suspend fun touchTtrpgWorld(worldId: String, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE ttrpg_regions SET fogEncoded = :fogEncoded, partyX = :partyX, partyY = :partyY WHERE id = :regionId")
    suspend fun updateRegionExploration(regionId: String, fogEncoded: String, partyX: Int, partyY: Int)

    @Transaction
    suspend fun saveWorldGraph(
        world: TtrpgWorldEntity,
        regions: List<TtrpgRegionEntity>,
        pins: List<TtrpgPinEntity>
    ) {
        upsertTtrpgWorld(world)
        upsertTtrpgRegions(regions)
        upsertTtrpgPins(pins)
    }

    @Query("UPDATE ttrpg_regions SET name = :name WHERE id = :regionId")
    suspend fun updateRegionName(regionId: String, name: String)

    @Transaction
    suspend fun renameWorldContents(
        worldId: String,
        regionNames: List<Pair<String, String>>,
        pins: List<TtrpgPinEntity>,
        timestamp: Long = System.currentTimeMillis()
    ) {
        regionNames.forEach { (id, name) -> updateRegionName(id, name) }
        if (pins.isNotEmpty()) upsertTtrpgPins(pins)
        touchTtrpgWorld(worldId, timestamp)
    }

    // Campaign PC Box
    @Query("SELECT * FROM pc_box_entries ORDER BY boxName ASC, caughtAt DESC")
    fun observePcBox(): Flow<List<PcBoxEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPcBoxEntry(entry: PcBoxEntity): Long

    @Query("DELETE FROM pc_box_entries WHERE id = :id")
    suspend fun deletePcBoxEntry(id: Long)

    // Living Dex batch upsert
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserMetaBatch(items: List<PokemonUserMetaEntity>)

    // Trainer Profile & Badge Case
    @Query("SELECT * FROM trainer_profile WHERE id = 1 LIMIT 1")
    fun observeTrainerProfile(): Flow<TrainerProfileEntity?>

    @Query("SELECT * FROM trainer_profile WHERE id = 1 LIMIT 1")
    suspend fun getTrainerProfileSnapshot(): TrainerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrainerProfile(profile: TrainerProfileEntity)

    @Query("SELECT * FROM badge_case_entries ORDER BY badgeId ASC")
    fun observeBadgeCase(): Flow<List<BadgeCaseEntity>>

    @Query("SELECT * FROM badge_case_entries ORDER BY badgeId ASC")
    suspend fun getBadgeCaseSnapshot(): List<BadgeCaseEntity>

    @Query("SELECT * FROM badge_case_entries WHERE badgeId = :badgeId LIMIT 1")
    suspend fun getBadgeByIdSnapshot(badgeId: String): BadgeCaseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBadgeEntry(entry: BadgeCaseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBadgeBatch(entries: List<BadgeCaseEntity>)

    @Query("UPDATE badge_case_entries SET polishLevel = :polishLevel WHERE badgeId = :badgeId")
    suspend fun updateBadgePolish(badgeId: String, polishLevel: Int)

    @Query("UPDATE badge_case_entries SET earned = :earned, earnedAt = :earnedAt WHERE badgeId = :badgeId")
    suspend fun updateBadgeEarned(badgeId: String, earned: Boolean, earnedAt: Long)

    // Expedition / Hex-Crawl Campaign Log
    @Query("SELECT * FROM expedition_log ORDER BY createdAt DESC LIMIT 200")
    fun observeExpeditionLog(): Flow<List<ExpeditionLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpeditionLog(entry: ExpeditionLogEntity): Long

    @Query("DELETE FROM expedition_log WHERE id = :id")
    suspend fun deleteExpeditionLog(id: Long)

    @Query("DELETE FROM expedition_log WHERE worldId = :worldId")
    suspend fun deleteExpeditionLogsForWorld(worldId: String)

    // FTS4 unified offline prefix search (Pokémon, moves, abilities, towns, notes)
    @Insert
    suspend fun insertFtsBatch(entries: List<SearchIndexFtsEntity>)

    @Query("DELETE FROM dex_search_fts")
    suspend fun clearFts()

    @Transaction
    suspend fun replaceFtsEntries(entries: List<SearchIndexFtsEntity>) {
        clearFts()
        if (entries.isNotEmpty()) {
            entries.chunked(400).forEach { batch -> insertFtsBatch(batch) }
        }
    }

    @Query("SELECT docKey, category, title, subtitle FROM dex_search_fts WHERE dex_search_fts MATCH :ftsQuery LIMIT :limit")
    suspend fun searchFts(ftsQuery: String, limit: Int = 40): List<SearchIndexFtsEntity>

    @Query("SELECT COUNT(*) FROM dex_search_fts")
    suspend fun countFtsRows(): Int

    @Query("SELECT * FROM pokemon_index ORDER BY id ASC")
    suspend fun getPokemonIndexSnapshot(): List<PokemonIndexEntity>

    @Query("SELECT * FROM move_index ORDER BY displayName ASC")
    suspend fun getMoveIndexSnapshot(): List<MoveIndexEntity>

    @Query("SELECT * FROM ability_index ORDER BY displayName ASC")
    suspend fun getAbilityIndexSnapshot(): List<AbilityIndexEntity>

    @Query("SELECT * FROM ttrpg_regions ORDER BY orderIndex ASC")
    suspend fun getAllTtrpgRegionsSnapshot(): List<TtrpgRegionEntity>

    @Query("SELECT * FROM ttrpg_pins ORDER BY title ASC")
    suspend fun getAllTtrpgPinsSnapshot(): List<TtrpgPinEntity>

    // Room v12: GM Encounter Cards
    @Query("SELECT * FROM gm_encounter_cards ORDER BY updatedAt DESC")
    fun observeGmEncounterCards(): Flow<List<GmEncounterCardEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGmEncounterCard(card: GmEncounterCardEntity)

    @Query("DELETE FROM gm_encounter_cards WHERE id = :id")
    suspend fun deleteGmEncounterCard(id: String)

    // Room v12: Persistent Initiative Ladder
    @Query("SELECT * FROM initiative_entries ORDER BY sortOrder ASC, id ASC")
    fun observeInitiativeEntries(): Flow<List<InitiativeEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInitiativeEntry(entry: InitiativeEntryEntity): Long

    @Query("DELETE FROM initiative_entries WHERE id = :id")
    suspend fun deleteInitiativeEntry(id: Long)

    @Query("DELETE FROM initiative_entries")
    suspend fun clearInitiativeEntries()

    @Query("UPDATE initiative_entries SET isActiveTurn = CASE WHEN id = :activeId THEN 1 ELSE 0 END")
    suspend fun setActiveInitiativeTurn(activeId: Long)

    // Diagnostics live row counts
    @Query("SELECT COUNT(*) FROM pokemon_index")
    suspend fun countPokemonIndex(): Int

    @Query("SELECT COUNT(*) FROM pokemon_detail_cache")
    suspend fun countPokemonDetails(): Int

    @Query("SELECT COUNT(*) FROM teams")
    suspend fun countTeams(): Int

    @Query("SELECT COUNT(*) FROM gm_encounter_cards")
    suspend fun countGmEncounterCards(): Int

    @Query("SELECT COUNT(*) FROM initiative_entries")
    suspend fun countInitiativeEntries(): Int

    @Query("SELECT COUNT(*) FROM ttrpg_regions")
    suspend fun countTtrpgRegions(): Int

    @Query("SELECT COUNT(*) FROM badge_case_entries WHERE earned = 1")
    suspend fun countEarnedBadges(): Int

    // Room v13: Nuzlocke Runs & Route Encounters
    @Query("SELECT * FROM nuzlocke_runs ORDER BY updatedAt DESC")
    fun observeNuzlockeRuns(): Flow<List<NuzlockeRunEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNuzlockeRun(run: NuzlockeRunEntity)

    @Query("DELETE FROM nuzlocke_runs WHERE id = :runId")
    suspend fun deleteNuzlockeRun(runId: String)

    @Query("SELECT * FROM nuzlocke_runs WHERE status = 'ACTIVE' ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getActiveNuzlockeRunSnapshot(): NuzlockeRunEntity?

    @Query("SELECT id FROM ttrpg_regions WHERE worldId = :worldId")
    suspend fun getRegionIdsForWorld(worldId: String): List<String>

    @Query("SELECT * FROM nuzlocke_encounters ORDER BY updatedAt DESC")
    fun observeAllNuzlockeEncounters(): Flow<List<NuzlockeEncounterEntity>>

    @Query("SELECT * FROM nuzlocke_encounters ORDER BY updatedAt DESC")
    suspend fun getAllNuzlockeEncountersSnapshot(): List<NuzlockeEncounterEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNuzlockeEncounter(entry: NuzlockeEncounterEntity): Long

    @Query("DELETE FROM nuzlocke_encounters WHERE id = :id")
    suspend fun deleteNuzlockeEncounter(id: Long)

    // Room v13: Shiny Hunt Chains
    @Query("SELECT * FROM shiny_hunts ORDER BY CASE WHEN status = 'ACTIVE' THEN 0 ELSE 1 END, startedAt DESC")
    fun observeShinyHunts(): Flow<List<ShinyHuntEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShinyHunt(hunt: ShinyHuntEntity): Long

    @Query("UPDATE shiny_hunts SET currentCount = :count WHERE id = :id")
    suspend fun updateShinyHuntCount(id: Long, count: Int)

    @Query("DELETE FROM shiny_hunts WHERE id = :id")
    suspend fun deleteShinyHunt(id: Long)

    // Room v13: Gym League Bracket Nodes
    @Query("SELECT * FROM gym_league_nodes ORDER BY regionKey ASC, orderIndex ASC")
    fun observeGymLeagueNodes(): Flow<List<GymLeagueNodeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGymLeagueNodes(nodes: List<GymLeagueNodeEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGymLeagueNode(node: GymLeagueNodeEntity)

    @Query("DELETE FROM gym_league_nodes WHERE regionKey = :regionKey")
    suspend fun deleteGymLeagueForRegion(regionKey: String)

    // Room v13: GM card snapshot for FTS4 indexing + extra diagnostics counts
    @Query("SELECT * FROM gm_encounter_cards ORDER BY updatedAt DESC")
    suspend fun getAllGmEncounterCardsSnapshot(): List<GmEncounterCardEntity>

    @Query("SELECT COUNT(*) FROM nuzlocke_runs")
    suspend fun countNuzlockeRuns(): Int

    @Query("SELECT COUNT(*) FROM nuzlocke_encounters")
    suspend fun countNuzlockeEncounters(): Int

    @Query("SELECT COUNT(*) FROM shiny_hunts")
    suspend fun countShinyHunts(): Int

    @Query("SELECT COUNT(*) FROM gym_league_nodes")
    suspend fun countGymLeagueNodes(): Int

    // Room v14: World Chronicle Timeline
    @Query("SELECT * FROM world_chronicle ORDER BY worldDay DESC, createdAt DESC LIMIT 300")
    fun observeWorldChronicle(): Flow<List<WorldChronicleEntity>>

    @Query("SELECT * FROM world_chronicle WHERE worldId = :worldId ORDER BY worldDay DESC, createdAt DESC LIMIT 300")
    fun observeWorldChronicleForWorld(worldId: String): Flow<List<WorldChronicleEntity>>

    @Query("SELECT * FROM world_chronicle ORDER BY createdAt DESC LIMIT 300")
    suspend fun getAllWorldChronicleSnapshot(): List<WorldChronicleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChronicleEntry(entry: WorldChronicleEntity): Long

    @Query("DELETE FROM world_chronicle WHERE id = :id")
    suspend fun deleteChronicleEntry(id: Long)

    @Query("DELETE FROM world_chronicle WHERE worldId = :worldId")
    suspend fun deleteChronicleForWorld(worldId: String)

    @Query("SELECT COUNT(*) FROM world_chronicle")
    suspend fun countWorldChronicle(): Int

    // Room v14: Faction States
    @Query("SELECT * FROM faction_states ORDER BY strength DESC, name ASC")
    fun observeAllFactions(): Flow<List<FactionStateEntity>>

    @Query("SELECT * FROM faction_states WHERE worldId = :worldId ORDER BY strength DESC, name ASC")
    suspend fun getFactionsForWorldSnapshot(worldId: String): List<FactionStateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFactions(factions: List<FactionStateEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFaction(faction: FactionStateEntity)

    @Query("DELETE FROM faction_states WHERE worldId = :worldId")
    suspend fun deleteFactionsForWorld(worldId: String)

    @Query("SELECT COUNT(*) FROM faction_states")
    suspend fun countFactions(): Int

    // Room v14: Dungeon Progress Persistence
    @Query("SELECT * FROM dungeon_progress ORDER BY updatedAt DESC")
    fun observeAllDungeonProgress(): Flow<List<DungeonProgressEntity>>

    @Query("SELECT * FROM dungeon_progress WHERE id = :id LIMIT 1")
    suspend fun getDungeonProgress(id: String): DungeonProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDungeonProgress(progress: DungeonProgressEntity)

    @Query("DELETE FROM dungeon_progress WHERE id = :id")
    suspend fun deleteDungeonProgress(id: String)

    @Query("DELETE FROM dungeon_progress WHERE regionId IN (:regionIds)")
    suspend fun deleteDungeonProgressForRegions(regionIds: List<String>)

    @Query("SELECT COUNT(*) FROM dungeon_progress")
    suspend fun countDungeonProgress(): Int

    // Room v14: Region GM Painter Overrides
    @Query("SELECT * FROM region_painter_overrides ORDER BY updatedAt DESC")
    fun observeAllRegionPainterOverrides(): Flow<List<RegionPainterOverrideEntity>>

    @Query("SELECT * FROM region_painter_overrides WHERE regionId = :regionId LIMIT 1")
    suspend fun getRegionPainterOverride(regionId: String): RegionPainterOverrideEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRegionPainterOverride(override: RegionPainterOverrideEntity)

    @Query("DELETE FROM region_painter_overrides WHERE regionId = :regionId")
    suspend fun deleteRegionPainterOverride(regionId: String)

    @Query("DELETE FROM region_painter_overrides WHERE regionId IN (:regionIds)")
    suspend fun deletePainterOverridesForRegions(regionIds: List<String>)

    @Query("SELECT COUNT(*) FROM region_painter_overrides")
    suspend fun countRegionPainterOverrides(): Int

    @Transaction
    suspend fun deleteWorldCascade(worldId: String) {
        val regionIds = getRegionIdsForWorld(worldId)
        if (regionIds.isNotEmpty()) {
            deleteDungeonProgressForRegions(regionIds)
            deletePainterOverridesForRegions(regionIds)
        }
        deleteChronicleForWorld(worldId)
        deleteFactionsForWorld(worldId)
        deleteExpeditionLogsForWorld(worldId)
        deleteTtrpgWorld(worldId)
    }

    @Transaction
    suspend fun healMembersAndTouch(teamId: Long, hpUpdates: List<Pair<Long, Int>>) {
        hpUpdates.forEach { (memberId, hp) -> updateMemberHp(memberId, hp) }
        touchTeam(teamId)
    }

    @Transaction
    suspend fun upsertPinAndTouch(worldId: String, pin: TtrpgPinEntity) {
        upsertTtrpgPin(pin)
        touchTtrpgWorld(worldId)
    }

    @Transaction
    suspend fun deletePinAndTouch(worldId: String, pinId: String) {
        deleteTtrpgPin(pinId)
        touchTtrpgWorld(worldId)
    }

    @Transaction
    suspend fun updateTeamMemberAndTouch(member: TeamMemberEntity) {
        updateTeamMember(member)
        touchTeam(member.teamId)
    }

    @Transaction
    suspend fun removeTeamMemberAndTouch(teamId: Long, memberId: Long) {
        deleteTeamMember(memberId)
        touchTeam(teamId)
    }

    @Transaction
    suspend fun reorderTeamMembersAndTouch(teamId: Long, members: List<TeamMemberEntity>) {
        members.forEach { updateTeamMember(it) }
        touchTeam(teamId)
    }

    @Transaction
    suspend fun duplicateTeamAtomic(newTeam: TeamEntity, members: List<TeamMemberEntity>): Long {
        val newTeamId = insertTeam(newTeam)
        members.forEachIndexed { idx, m ->
            insertTeamMember(m.copy(id = 0L, teamId = newTeamId, slotOrder = idx))
        }
        return newTeamId
    }

    @Transaction
    suspend fun insertTeamMemberIfRoom(teamId: Long, member: TeamMemberEntity): Long {
        val count = getMemberCount(teamId)
        if (count >= 6) return -1L
        val id = insertTeamMember(member.copy(slotOrder = count))
        touchTeam(teamId)
        return id
    }
}

