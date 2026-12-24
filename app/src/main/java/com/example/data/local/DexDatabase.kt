package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PokemonIndexEntity::class,
        PokemonDetailEntity::class,
        PokemonUserMetaEntity::class,
        EvolutionChainEntity::class,
        MoveCacheEntity::class,
        MoveIndexEntity::class,
        AbilityIndexEntity::class,
        AbilityCacheEntity::class,
        TeamEntity::class,
        TeamMemberEntity::class,
        BattleReplayEntity::class,
        BattleLogEntity::class,
        TtrpgWorldEntity::class,
        TtrpgRegionEntity::class,
        TtrpgPinEntity::class,
        PcBoxEntity::class,
        TrainerProfileEntity::class,
        BadgeCaseEntity::class,
        ExpeditionLogEntity::class,
        SearchIndexFtsEntity::class,
        GmEncounterCardEntity::class,
        InitiativeEntryEntity::class,
        NuzlockeRunEntity::class,
        NuzlockeEncounterEntity::class,
        ShinyHuntEntity::class,
        GymLeagueNodeEntity::class,
        WorldChronicleEntity::class,
        FactionStateEntity::class,
        DungeonProgressEntity::class,
        RegionPainterOverrideEntity::class
    ],
    version = 14,
    exportSchema = true
)
abstract class DexDatabase : RoomDatabase() {
    abstract fun dexDao(): DexDao

    companion object {
        @Volatile
        private var INSTANCE: DexDatabase? = null

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Move metadata enrichment
                db.execSQL("ALTER TABLE move_cache ADD COLUMN ailmentApiName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE move_cache ADD COLUMN ailmentChancePct INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE move_cache ADD COLUMN inflictsConfusion INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE move_cache ADD COLUMN flinchChancePct INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE move_cache ADD COLUMN statChancePct INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE move_cache ADD COLUMN statChangesSerialized TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE move_cache ADD COLUMN minHits INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE move_cache ADD COLUMN maxHits INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE move_cache ADD COLUMN drainPct INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE move_cache ADD COLUMN healingPct INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE move_cache ADD COLUMN critRate INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE move_cache ADD COLUMN categoryMeta TEXT NOT NULL DEFAULT ''")

                // Team folders, tags, favorites & win/loss record
                db.execSQL("ALTER TABLE teams ADD COLUMN folder TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE teams ADD COLUMN tagsCsv TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE teams ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE teams ADD COLUMN wins INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE teams ADD COLUMN losses INTEGER NOT NULL DEFAULT 0")

                // Team member gender, shiny, form & Champions stat points
                db.execSQL("ALTER TABLE team_members ADD COLUMN gender TEXT NOT NULL DEFAULT 'UNKNOWN'")
                db.execSQL("ALTER TABLE team_members ADD COLUMN isShiny INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE team_members ADD COLUMN formId INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE team_members ADD COLUMN statPointsCsv TEXT NOT NULL DEFAULT '0,0,0,0,0,0'")

                // Replay seed & snapshot fields
                db.execSQL("ALTER TABLE battle_replays ADD COLUMN seed INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE battle_replays ADD COLUMN ruleset TEXT NOT NULL DEFAULT 'MAINLINE'")
                db.execSQL("ALTER TABLE battle_replays ADD COLUMN initialSnapshotJson TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE battle_replays ADD COLUMN actionsJson TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ttrpg_worlds` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `seed` INTEGER NOT NULL,
                        `sizePresetName` TEXT NOT NULL,
                        `allowedGensCsv` TEXT NOT NULL,
                        `linksSerialized` TEXT NOT NULL,
                        `gmNotes` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_worlds_updatedAt` ON `ttrpg_worlds` (`updatedAt`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ttrpg_regions` (
                        `id` TEXT NOT NULL,
                        `worldId` TEXT NOT NULL,
                        `orderIndex` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        `seed` INTEGER NOT NULL,
                        `width` INTEGER NOT NULL,
                        `height` INTEGER NOT NULL,
                        `climateName` TEXT NOT NULL,
                        `minLevel` INTEGER NOT NULL,
                        `maxLevel` INTEGER NOT NULL,
                        `atlasX` REAL NOT NULL,
                        `atlasY` REAL NOT NULL,
                        `biomesEncoded` TEXT NOT NULL,
                        `elevationsEncoded` TEXT NOT NULL,
                        `riversEncoded` TEXT NOT NULL,
                        `roadsEncoded` TEXT NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`worldId`) REFERENCES `ttrpg_worlds`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_regions_worldId` ON `ttrpg_regions` (`worldId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ttrpg_pins` (
                        `id` TEXT NOT NULL,
                        `regionId` TEXT NOT NULL,
                        `tileX` INTEGER NOT NULL,
                        `tileY` INTEGER NOT NULL,
                        `categoryName` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `specialtyTypeApi` TEXT NOT NULL,
                        `recommendedLevel` INTEGER NOT NULL,
                        `linkedPokemonIdsCsv` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `discovered` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`regionId`) REFERENCES `ttrpg_regions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_pins_regionId` ON `ttrpg_pins` (`regionId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_pins_categoryName` ON `ttrpg_pins` (`categoryName`)")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `ttrpg_regions` ADD COLUMN `namingCultureName` TEXT NOT NULL DEFAULT 'NATURE_COMPOUND'")
                db.execSQL("ALTER TABLE `ttrpg_regions` ADD COLUMN `silhouetteName` TEXT NOT NULL DEFAULT 'CONTINENT_PENINSULA'")
                db.execSQL("ALTER TABLE `ttrpg_regions` ADD COLUMN `routeLabelsSerialized` TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `ttrpg_regions` ADD COLUMN `fogEncoded` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `ttrpg_regions` ADD COLUMN `partyX` INTEGER NOT NULL DEFAULT -1")
                db.execSQL("ALTER TABLE `ttrpg_regions` ADD COLUMN `partyY` INTEGER NOT NULL DEFAULT -1")
                db.execSQL("ALTER TABLE `ttrpg_pins` ADD COLUMN `dossierJson` TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pc_box_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `pokemonId` INTEGER NOT NULL,
                        `speciesName` TEXT NOT NULL,
                        `nickname` TEXT NOT NULL,
                        `level` INTEGER NOT NULL,
                        `isShiny` INTEGER NOT NULL,
                        `ballName` TEXT NOT NULL,
                        `caughtLocation` TEXT NOT NULL,
                        `boxName` TEXT NOT NULL,
                        `loyalty` INTEGER NOT NULL,
                        `notes` TEXT NOT NULL,
                        `caughtAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pc_box_entries_boxName` ON `pc_box_entries` (`boxName`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pc_box_entries_pokemonId` ON `pc_box_entries` (`pokemonId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `trainer_profile` (
                        `id` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        `pokeDollars` INTEGER NOT NULL,
                        `earnedBadgesCsv` TEXT NOT NULL,
                        `bagSerialized` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `expedition_log` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `worldId` TEXT NOT NULL,
                        `regionName` TEXT NOT NULL,
                        `dayNumber` INTEGER NOT NULL,
                        `seasonName` TEXT NOT NULL,
                        `categoryName` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `body` TEXT NOT NULL,
                        `tileX` INTEGER NOT NULL,
                        `tileY` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_expedition_log_createdAt` ON `expedition_log` (`createdAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_expedition_log_worldId` ON `expedition_log` (`worldId`)")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `ttrpg_worlds` ADD COLUMN `generatorVersion` INTEGER NOT NULL DEFAULT 2")
                db.execSQL("ALTER TABLE `ttrpg_worlds` ADD COLUMN `planetSettingsJson` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `ttrpg_worlds` ADD COLUMN `regionIdMapBlob` BLOB DEFAULT NULL")

                db.execSQL("ALTER TABLE `ttrpg_regions` ADD COLUMN `tierName` TEXT NOT NULL DEFAULT 'CONTINENT'")
                db.execSQL("ALTER TABLE `ttrpg_regions` ADD COLUMN `areaWeight` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `ttrpg_regions` ADD COLUMN `anchorLat` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `ttrpg_regions` ADD COLUMN `anchorLon` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `ttrpg_regions` ADD COLUMN `colorArgb` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `ttrpg_regions` ADD COLUMN `fogBitsetBlob` BLOB DEFAULT NULL")
                db.execSQL("ALTER TABLE `ttrpg_regions` ADD COLUMN `isArchipelago` INTEGER NOT NULL DEFAULT 0")

                db.execSQL(
                    "CREATE VIRTUAL TABLE IF NOT EXISTS `dex_search_fts` USING FTS4(`docKey` TEXT NOT NULL, `category` TEXT NOT NULL, `title` TEXT NOT NULL, `subtitle` TEXT NOT NULL)"
                )
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_isCached` ON `pokemon_index` (`isCached`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_team_members_teamId_slotOrder_id` ON `team_members` (`teamId`, `slotOrder`, `id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_regions_worldId_orderIndex` ON `ttrpg_regions` (`worldId`, `orderIndex`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pc_box_entries_boxName_caughtAt` ON `pc_box_entries` (`boxName`, `caughtAt`)")
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Living Dex tracking on pokemon_user_meta
                db.execSQL("ALTER TABLE `pokemon_user_meta` ADD COLUMN `dexStatus` TEXT NOT NULL DEFAULT 'UNSEEN'")
                db.execSQL("ALTER TABLE `pokemon_user_meta` ADD COLUMN `caughtAt` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_user_meta_dexStatus` ON `pokemon_user_meta` (`dexStatus`)")

                // DS Trainer Card extended stats & preferences
                db.execSQL("ALTER TABLE `trainer_profile` ADD COLUMN `trainerIdCode` INTEGER NOT NULL DEFAULT 40712")
                db.execSQL("ALTER TABLE `trainer_profile` ADD COLUMN `title` TEXT NOT NULL DEFAULT 'Ace Trainer'")
                db.execSQL("ALTER TABLE `trainer_profile` ADD COLUMN `motto` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `trainer_profile` ADD COLUMN `battleWins` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `trainer_profile` ADD COLUMN `battleLosses` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `trainer_profile` ADD COLUMN `totalKos` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `trainer_profile` ADD COLUMN `migrationsSeen` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `trainer_profile` ADD COLUMN `startedAt` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `trainer_profile` ADD COLUMN `badgeChimeEnabled` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `trainer_profile` ADD COLUMN `cardBackDefault` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `trainer_profile` ADD COLUMN `badgePolishCsv` TEXT NOT NULL DEFAULT ''")

                // Structured Badge Case table
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `badge_case_entries` (
                        `badgeId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `typeApi` TEXT NOT NULL,
                        `leaderName` TEXT NOT NULL,
                        `regionName` TEXT NOT NULL,
                        `earned` INTEGER NOT NULL,
                        `earnedAt` INTEGER NOT NULL,
                        `polishLevel` INTEGER NOT NULL,
                        PRIMARY KEY(`badgeId`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_badge_case_entries_earned` ON `badge_case_entries` (`earned`)")

                // Composite query performance indexes
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_isCached_bst` ON `pokemon_index` (`isCached`, `bst`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_detail_cache_evolutionChainId` ON `pokemon_detail_cache` (`evolutionChainId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_move_cache_typeApiName_categoryApiName` ON `move_cache` (`typeApiName`, `categoryApiName`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_pins_regionId_categoryName` ON `ttrpg_pins` (`regionId`, `categoryName`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_pins_regionId_discovered` ON `ttrpg_pins` (`regionId`, `discovered`)")
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `gm_encounter_cards` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `categoryName` TEXT NOT NULL,
                        `regionName` TEXT NOT NULL,
                        `biomeTag` TEXT NOT NULL,
                        `weatherTag` TEXT NOT NULL,
                        `targetLevel` INTEGER NOT NULL,
                        `crScore` INTEGER NOT NULL,
                        `notes` TEXT NOT NULL,
                        `lootText` TEXT NOT NULL,
                        `teamJson` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_gm_encounter_cards_updatedAt` ON `gm_encounter_cards` (`updatedAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_gm_encounter_cards_categoryName` ON `gm_encounter_cards` (`categoryName`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `initiative_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `pokemonId` INTEGER NOT NULL,
                        `level` INTEGER NOT NULL,
                        `baseSpeed` INTEGER NOT NULL,
                        `rawSpeed` INTEGER NOT NULL,
                        `currentHp` INTEGER NOT NULL,
                        `maxHp` INTEGER NOT NULL,
                        `statusCode` TEXT NOT NULL,
                        `hasChoiceScarf` INTEGER NOT NULL,
                        `hasTailwind` INTEGER NOT NULL,
                        `speedStage` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `isActiveTurn` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_initiative_entries_sortOrder` ON `initiative_entries` (`sortOrder`)")
            }
        }

        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `nuzlocke_runs` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `regionId` TEXT NOT NULL,
                        `regionName` TEXT NOT NULL,
                        `duplicateClause` INTEGER NOT NULL,
                        `setMode` INTEGER NOT NULL,
                        `hardcoreLevelCap` INTEGER NOT NULL,
                        `levelCap` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_nuzlocke_runs_updatedAt` ON `nuzlocke_runs` (`updatedAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_nuzlocke_runs_status` ON `nuzlocke_runs` (`status`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `nuzlocke_encounters` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `runId` TEXT NOT NULL,
                        `routeKey` TEXT NOT NULL,
                        `routeLabel` TEXT NOT NULL,
                        `pokemonId` INTEGER NOT NULL,
                        `speciesName` TEXT NOT NULL,
                        `nickname` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `caughtLevel` INTEGER NOT NULL,
                        `notes` TEXT NOT NULL,
                        `causeOfDefeat` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        FOREIGN KEY(`runId`) REFERENCES `nuzlocke_runs`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_nuzlocke_encounters_runId` ON `nuzlocke_encounters` (`runId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_nuzlocke_encounters_routeKey` ON `nuzlocke_encounters` (`routeKey`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_nuzlocke_encounters_status` ON `nuzlocke_encounters` (`status`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `shiny_hunts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `pokemonId` INTEGER NOT NULL,
                        `speciesName` TEXT NOT NULL,
                        `method` TEXT NOT NULL,
                        `currentCount` INTEGER NOT NULL,
                        `charmActive` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `startedAt` INTEGER NOT NULL,
                        `caughtAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_shiny_hunts_status` ON `shiny_hunts` (`status`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_shiny_hunts_startedAt` ON `shiny_hunts` (`startedAt`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `gym_league_nodes` (
                        `id` TEXT NOT NULL,
                        `regionKey` TEXT NOT NULL,
                        `orderIndex` INTEGER NOT NULL,
                        `tier` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `leaderName` TEXT NOT NULL,
                        `specialtyTypeApi` TEXT NOT NULL,
                        `levelCap` INTEGER NOT NULL,
                        `teamJson` TEXT NOT NULL,
                        `wins` INTEGER NOT NULL,
                        `losses` INTEGER NOT NULL,
                        `cleared` INTEGER NOT NULL,
                        `clearedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_gym_league_nodes_regionKey` ON `gym_league_nodes` (`regionKey`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_gym_league_nodes_orderIndex` ON `gym_league_nodes` (`orderIndex`)")
            }
        }

        val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `world_chronicle` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `worldId` TEXT NOT NULL,
                        `regionId` TEXT NOT NULL,
                        `worldDay` INTEGER NOT NULL,
                        `kind` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `detail` TEXT NOT NULL,
                        `tileX` INTEGER NOT NULL,
                        `tileY` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_world_chronicle_worldId` ON `world_chronicle` (`worldId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_world_chronicle_regionId` ON `world_chronicle` (`regionId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_world_chronicle_worldDay` ON `world_chronicle` (`worldDay`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_world_chronicle_createdAt` ON `world_chronicle` (`createdAt`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `faction_states` (
                        `id` TEXT NOT NULL,
                        `worldId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `colorArgb` INTEGER NOT NULL,
                        `ethos` TEXT NOT NULL,
                        `centerLon` REAL NOT NULL,
                        `centerLat` REAL NOT NULL,
                        `strength` INTEGER NOT NULL,
                        `relation` TEXT NOT NULL,
                        `capitalName` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_faction_states_worldId` ON `faction_states` (`worldId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_faction_states_relation` ON `faction_states` (`relation`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `dungeon_progress` (
                        `id` TEXT NOT NULL,
                        `regionId` TEXT NOT NULL,
                        `pinId` TEXT NOT NULL,
                        `floorIndex` INTEGER NOT NULL,
                        `playerX` INTEGER NOT NULL,
                        `playerY` INTEGER NOT NULL,
                        `keysHeld` INTEGER NOT NULL,
                        `unlockedDoorsCsv` TEXT NOT NULL,
                        `openedChestsCsv` TEXT NOT NULL,
                        `activatedSwitchesCsv` TEXT NOT NULL,
                        `boulderOffsetsJson` TEXT NOT NULL,
                        `revealedFogHex` TEXT NOT NULL,
                        `bossDefeated` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_dungeon_progress_regionId` ON `dungeon_progress` (`regionId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_dungeon_progress_pinId` ON `dungeon_progress` (`pinId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `region_painter_overrides` (
                        `regionId` TEXT NOT NULL,
                        `elevDeltaRle` TEXT NOT NULL,
                        `biomeOverrideRle` TEXT NOT NULL,
                        `roadMaskRle` TEXT NOT NULL,
                        `riverMaskRle` TEXT NOT NULL,
                        `fogOverrideHex` TEXT NOT NULL,
                        `secretPinsJson` TEXT NOT NULL,
                        `revision` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`regionId`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_region_painter_overrides_updatedAt` ON `region_painter_overrides` (`updatedAt`)")
            }
        }

        @Volatile private var lowRamDevice: Boolean = false

        private val perfCallback = object : Callback() {
            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                // Keep temp sorting/grouping tables in RAM (mmap_size intentionally left at 0 for flash safety).
                // Bound SQLite page cache tightly for 2-3GB RAM devices (4 MB low-RAM / 8 MB standard).
                val cacheKb = if (lowRamDevice) -4000 else -8000
                runCatching { db.execSQL("PRAGMA temp_store = MEMORY") }
                runCatching { db.execSQL("PRAGMA cache_size = $cacheKb") }
                runCatching { db.execSQL("PRAGMA synchronous = NORMAL") }
                runCatching { db.execSQL("PRAGMA busy_timeout = 5000") }
                runCatching { db.execSQL("PRAGMA wal_autocheckpoint = 1000") }
                runCatching { db.execSQL("PRAGMA optimize") }
            }
        }

        /** Total on-disk SQLite footprint (main DB + WAL + SHM) for Diagnostics HUD. */
        fun dbTotalBytes(context: Context): Long {
            val base = context.getDatabasePath("dextactics.db")
            var total = if (base.exists()) base.length() else 0L
            val wal = java.io.File("${base.path}-wal")
            val shm = java.io.File("${base.path}-shm")
            if (wal.exists()) total += wal.length()
            if (shm.exists()) total += shm.length()
            return total
        }

        fun getInstance(context: Context): DexDatabase {
            return INSTANCE ?: synchronized(this) {
                val appCtx = context.applicationContext
                val am = appCtx.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
                lowRamDevice = runCatching {
                    (am?.isLowRamDevice == true) || ((am?.memoryClass ?: 256) <= 192)
                }.getOrDefault(false)
                INSTANCE ?: Room.databaseBuilder(
                    appCtx,
                    DexDatabase::class.java,
                    "dextactics.db"
                )
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .addCallback(perfCallback)
                    .addMigrations(
                        MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7,
                        MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11,
                        MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14
                    )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

