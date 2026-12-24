package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.DexDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RoomMigrationTest {

    @Test
    fun migration3To4_preservesExistingTeamsNotesAndReplays(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_migration_3_4.db"
        context.deleteDatabase(dbName)

        // Create a real v3 schema database with saved user data
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(3) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_index` (`id` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `isCached` INTEGER NOT NULL, `bst` INTEGER NOT NULL, `baseHp` INTEGER NOT NULL, `baseAtk` INTEGER NOT NULL, `baseDef` INTEGER NOT NULL, `baseSpa` INTEGER NOT NULL, `baseSpd` INTEGER NOT NULL, `baseSpe` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_displayName` ON `pokemon_index` (`displayName`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_apiName` ON `pokemon_index` (`apiName`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_bst` ON `pokemon_index` (`bst`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_baseSpe` ON `pokemon_index` (`baseSpe`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_detail_cache` (`id` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `baseHp` INTEGER NOT NULL, `baseAtk` INTEGER NOT NULL, `baseDef` INTEGER NOT NULL, `baseSpa` INTEGER NOT NULL, `baseSpd` INTEGER NOT NULL, `baseSpe` INTEGER NOT NULL, `heightDecimeters` INTEGER NOT NULL, `weightHectograms` INTEGER NOT NULL, `baseExperience` INTEGER NOT NULL, `abilitiesSerialized` TEXT NOT NULL, `movesSerialized` TEXT NOT NULL, `genus` TEXT NOT NULL, `flavorText` TEXT NOT NULL, `evolutionChainId` INTEGER, `speciesId` INTEGER NOT NULL, `learnsetVersion` TEXT NOT NULL, `varietiesSerialized` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_user_meta` (`pokemonId` INTEGER NOT NULL, `isFavorite` INTEGER NOT NULL, `personalNote` TEXT NOT NULL, `lastViewedAt` INTEGER NOT NULL, PRIMARY KEY(`pokemonId`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_user_meta_isFavorite` ON `pokemon_user_meta` (`isFavorite`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_user_meta_lastViewedAt` ON `pokemon_user_meta` (`lastViewedAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `evolution_chain_cache` (`chainId` INTEGER NOT NULL, `serializedTree` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`chainId`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `move_cache` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typeApiName` TEXT NOT NULL, `categoryApiName` TEXT NOT NULL, `power` INTEGER, `accuracy` INTEGER, `pp` INTEGER, `priority` INTEGER NOT NULL, `effectText` TEXT NOT NULL, `targetApiName` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `move_index` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_move_index_displayName` ON `move_index` (`displayName`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ability_index` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ability_index_displayName` ON `ability_index` (`displayName`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ability_cache` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `shortEffect` TEXT NOT NULL, `fullEffect` TEXT NOT NULL, `generation` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `teams` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `notes` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `team_members` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `teamId` INTEGER NOT NULL, `pokemonId` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `speciesName` TEXT NOT NULL, `nickname` TEXT NOT NULL, `level` INTEGER NOT NULL, `natureName` TEXT NOT NULL, `ability` TEXT NOT NULL, `heldItem` TEXT NOT NULL, `teraTypeApi` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `baseStatsCsv` TEXT NOT NULL, `ivsCsv` TEXT NOT NULL, `evsCsv` TEXT NOT NULL, `movesCsv` TEXT NOT NULL, `currentHp` INTEGER NOT NULL, `slotOrder` INTEGER NOT NULL, FOREIGN KEY(`teamId`) REFERENCES `teams`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_team_members_teamId` ON `team_members` (`teamId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `battle_replays` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `format` TEXT NOT NULL, `sideALabel` TEXT NOT NULL, `sideBLabel` TEXT NOT NULL, `winnerLabel` TEXT NOT NULL, `turnCount` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `eventsSerialized` TEXT NOT NULL)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_battle_replays_createdAt` ON `battle_replays` (`createdAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `battle_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `timestamp` INTEGER NOT NULL, `summary` TEXT NOT NULL, `detail` TEXT NOT NULL, `effectiveness` REAL NOT NULL, `wasCrit` INTEGER NOT NULL)")

                        // Seed user records that MUST survive migration
                        db.execSQL("INSERT INTO teams (id, name, notes, updatedAt) VALUES (1, 'Legacy Champions', 'Saved before upgrade', 1000)")
                        db.execSQL("INSERT INTO team_members (id, teamId, pokemonId, apiName, speciesName, nickname, level, natureName, ability, heldItem, teraTypeApi, typesCsv, baseStatsCsv, ivsCsv, evsCsv, movesCsv, currentHp, slotOrder) VALUES (1, 1, 445, 'garchomp', 'Garchomp', 'Chomp', 50, 'JOLLY', 'Rough Skin', 'focus_sash', 'ground', 'dragon,ground', '108,130,95,80,85,102', '31,31,31,31,31,31', '4,252,0,0,0,252', 'swords-dance,earthquake', 183, 0)")
                        db.execSQL("INSERT INTO pokemon_user_meta (pokemonId, isFavorite, personalNote, lastViewedAt) VALUES (445, 1, 'My ace dragon', 2000)")
                        db.execSQL("INSERT INTO battle_replays (id, title, format, sideALabel, sideBLabel, winnerLabel, turnCount, createdAt, eventsSerialized) VALUES (1, 'Old Clash', 'SINGLES', 'Blue', 'Red', 'Blue', 4, 3000, '1|1|NEUTRAL|Battle started!')")
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        helper.writableDatabase.close()

        // Re-open with Room v7 + explicit migrations v3->v7
        val db = Room.databaseBuilder(context, DexDatabase::class.java, dbName)
            .addMigrations(
                DexDatabase.MIGRATION_3_4,
                DexDatabase.MIGRATION_4_5,
                DexDatabase.MIGRATION_5_6,
                DexDatabase.MIGRATION_6_7,
                DexDatabase.MIGRATION_7_8,
                DexDatabase.MIGRATION_8_9,
                DexDatabase.MIGRATION_9_10,
                DexDatabase.MIGRATION_10_11, DexDatabase.MIGRATION_11_12, DexDatabase.MIGRATION_12_13, DexDatabase.MIGRATION_13_14
            )
            .allowMainThreadQueries()
            .build()

        val dao = db.dexDao()
        val note = dao.getUserMeta(445)
        assertTrue("Personal note must survive v3->v5 migration", note?.isFavorite == true && note.personalNote == "My ace dragon")

        val cursor = db.openHelper.readableDatabase.query("SELECT name, notes, folder, wins FROM teams WHERE id = 1")
        assertTrue(cursor.moveToFirst())
        assertEquals("Legacy Champions", cursor.getString(0))
        assertEquals("Saved before upgrade", cursor.getString(1))
        assertEquals("", cursor.getString(2))
        assertEquals(0, cursor.getInt(3))
        cursor.close()

        val replayCursor = db.openHelper.readableDatabase.query("SELECT title, ruleset, seed FROM battle_replays WHERE id = 1")
        assertTrue(replayCursor.moveToFirst())
        assertEquals("Old Clash", replayCursor.getString(0))
        assertEquals("MAINLINE", replayCursor.getString(1))
        assertEquals(0L, replayCursor.getLong(2))
        replayCursor.close()

        db.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun migration4To5_preservesExistingDataAndCreatesAtlasTables(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_migration_4_5.db"
        context.deleteDatabase(dbName)

        // Create a v4 schema database containing user teams, notes, and replays
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(4) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_index` (`id` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `isCached` INTEGER NOT NULL, `bst` INTEGER NOT NULL, `baseHp` INTEGER NOT NULL, `baseAtk` INTEGER NOT NULL, `baseDef` INTEGER NOT NULL, `baseSpa` INTEGER NOT NULL, `baseSpd` INTEGER NOT NULL, `baseSpe` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_displayName` ON `pokemon_index` (`displayName`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_apiName` ON `pokemon_index` (`apiName`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_bst` ON `pokemon_index` (`bst`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_baseSpe` ON `pokemon_index` (`baseSpe`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_detail_cache` (`id` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `baseHp` INTEGER NOT NULL, `baseAtk` INTEGER NOT NULL, `baseDef` INTEGER NOT NULL, `baseSpa` INTEGER NOT NULL, `baseSpd` INTEGER NOT NULL, `baseSpe` INTEGER NOT NULL, `heightDecimeters` INTEGER NOT NULL, `weightHectograms` INTEGER NOT NULL, `baseExperience` INTEGER NOT NULL, `abilitiesSerialized` TEXT NOT NULL, `movesSerialized` TEXT NOT NULL, `genus` TEXT NOT NULL, `flavorText` TEXT NOT NULL, `evolutionChainId` INTEGER, `speciesId` INTEGER NOT NULL, `learnsetVersion` TEXT NOT NULL, `varietiesSerialized` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_user_meta` (`pokemonId` INTEGER NOT NULL, `isFavorite` INTEGER NOT NULL, `personalNote` TEXT NOT NULL, `lastViewedAt` INTEGER NOT NULL, PRIMARY KEY(`pokemonId`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_user_meta_isFavorite` ON `pokemon_user_meta` (`isFavorite`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_user_meta_lastViewedAt` ON `pokemon_user_meta` (`lastViewedAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `evolution_chain_cache` (`chainId` INTEGER NOT NULL, `serializedTree` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`chainId`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `move_cache` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typeApiName` TEXT NOT NULL, `categoryApiName` TEXT NOT NULL, `power` INTEGER, `accuracy` INTEGER, `pp` INTEGER, `priority` INTEGER NOT NULL, `effectText` TEXT NOT NULL, `targetApiName` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, `ailmentApiName` TEXT NOT NULL, `ailmentChancePct` INTEGER NOT NULL, `inflictsConfusion` INTEGER NOT NULL, `flinchChancePct` INTEGER NOT NULL, `statChancePct` INTEGER NOT NULL, `statChangesSerialized` TEXT NOT NULL, `minHits` INTEGER NOT NULL, `maxHits` INTEGER NOT NULL, `drainPct` INTEGER NOT NULL, `healingPct` INTEGER NOT NULL, `critRate` INTEGER NOT NULL, `categoryMeta` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `move_index` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_move_index_displayName` ON `move_index` (`displayName`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ability_index` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ability_index_displayName` ON `ability_index` (`displayName`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ability_cache` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `shortEffect` TEXT NOT NULL, `fullEffect` TEXT NOT NULL, `generation` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `teams` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `notes` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `folder` TEXT NOT NULL, `tagsCsv` TEXT NOT NULL, `isFavorite` INTEGER NOT NULL, `wins` INTEGER NOT NULL, `losses` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `team_members` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `teamId` INTEGER NOT NULL, `pokemonId` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `speciesName` TEXT NOT NULL, `nickname` TEXT NOT NULL, `level` INTEGER NOT NULL, `natureName` TEXT NOT NULL, `ability` TEXT NOT NULL, `heldItem` TEXT NOT NULL, `teraTypeApi` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `baseStatsCsv` TEXT NOT NULL, `ivsCsv` TEXT NOT NULL, `evsCsv` TEXT NOT NULL, `movesCsv` TEXT NOT NULL, `currentHp` INTEGER NOT NULL, `slotOrder` INTEGER NOT NULL, `gender` TEXT NOT NULL, `isShiny` INTEGER NOT NULL, `formId` INTEGER NOT NULL, `statPointsCsv` TEXT NOT NULL, FOREIGN KEY(`teamId`) REFERENCES `teams`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_team_members_teamId` ON `team_members` (`teamId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `battle_replays` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `format` TEXT NOT NULL, `sideALabel` TEXT NOT NULL, `sideBLabel` TEXT NOT NULL, `winnerLabel` TEXT NOT NULL, `turnCount` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `eventsSerialized` TEXT NOT NULL, `seed` INTEGER NOT NULL, `ruleset` TEXT NOT NULL, `initialSnapshotJson` TEXT NOT NULL, `actionsJson` TEXT NOT NULL)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_battle_replays_createdAt` ON `battle_replays` (`createdAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `battle_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `timestamp` INTEGER NOT NULL, `summary` TEXT NOT NULL, `detail` TEXT NOT NULL, `effectiveness` REAL NOT NULL, `wasCrit` INTEGER NOT NULL)")

                        db.execSQL("INSERT INTO teams (id, name, notes, updatedAt, folder, tagsCsv, isFavorite, wins, losses) VALUES (7, 'Campaign Party', 'Keep safe', 5000, 'TTRPG', 'adventure', 1, 3, 1)")
                        db.execSQL("INSERT INTO pokemon_user_meta (pokemonId, isFavorite, personalNote, lastViewedAt) VALUES (25, 1, 'Starter partner', 6000)")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        helper.writableDatabase.close()

        val db = Room.databaseBuilder(context, DexDatabase::class.java, dbName)
            .addMigrations(
                DexDatabase.MIGRATION_4_5,
                DexDatabase.MIGRATION_5_6,
                DexDatabase.MIGRATION_6_7,
                DexDatabase.MIGRATION_7_8,
                DexDatabase.MIGRATION_8_9,
                DexDatabase.MIGRATION_9_10,
                DexDatabase.MIGRATION_10_11, DexDatabase.MIGRATION_11_12, DexDatabase.MIGRATION_12_13, DexDatabase.MIGRATION_13_14
            )
            .allowMainThreadQueries()
            .build()

        val dao = db.dexDao()
        assertEquals("Starter partner", dao.getUserMeta(25)?.personalNote)

        val tc = db.openHelper.readableDatabase.query("SELECT name, wins, losses FROM teams WHERE id = 7")
        assertTrue(tc.moveToFirst())
        assertEquals("Campaign Party", tc.getString(0))
        assertEquals(3, tc.getInt(1))
        assertEquals(1, tc.getInt(2))
        tc.close()

        // Verify new TTRPG atlas tables accept writes & reads cleanly
        dao.upsertTtrpgWorld(
            com.example.data.local.TtrpgWorldEntity(
                id = "w1",
                name = "Aetherion",
                seed = 123L,
                sizePresetName = "STANDARD",
                allowedGensCsv = "1,2,3",
                linksSerialized = "",
                gmNotes = "Session 1"
            )
        )
        val wc = db.openHelper.readableDatabase.query("SELECT name, seed FROM ttrpg_worlds WHERE id = 'w1'")
        assertTrue(wc.moveToFirst())
        assertEquals("Aetherion", wc.getString(0))
        assertEquals(123L, wc.getLong(1))
        wc.close()

        db.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun migration5To6_preservesWorldsRegionsTeamsAndAddsRouteMetadata(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_migration_5_6.db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(5) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_index` (`id` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `isCached` INTEGER NOT NULL, `bst` INTEGER NOT NULL, `baseHp` INTEGER NOT NULL, `baseAtk` INTEGER NOT NULL, `baseDef` INTEGER NOT NULL, `baseSpa` INTEGER NOT NULL, `baseSpd` INTEGER NOT NULL, `baseSpe` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_displayName` ON `pokemon_index` (`displayName`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_apiName` ON `pokemon_index` (`apiName`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_bst` ON `pokemon_index` (`bst`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_baseSpe` ON `pokemon_index` (`baseSpe`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_detail_cache` (`id` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `baseHp` INTEGER NOT NULL, `baseAtk` INTEGER NOT NULL, `baseDef` INTEGER NOT NULL, `baseSpa` INTEGER NOT NULL, `baseSpd` INTEGER NOT NULL, `baseSpe` INTEGER NOT NULL, `heightDecimeters` INTEGER NOT NULL, `weightHectograms` INTEGER NOT NULL, `baseExperience` INTEGER NOT NULL, `abilitiesSerialized` TEXT NOT NULL, `movesSerialized` TEXT NOT NULL, `genus` TEXT NOT NULL, `flavorText` TEXT NOT NULL, `evolutionChainId` INTEGER, `speciesId` INTEGER NOT NULL, `learnsetVersion` TEXT NOT NULL, `varietiesSerialized` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_user_meta` (`pokemonId` INTEGER NOT NULL, `isFavorite` INTEGER NOT NULL, `personalNote` TEXT NOT NULL, `lastViewedAt` INTEGER NOT NULL, PRIMARY KEY(`pokemonId`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_user_meta_isFavorite` ON `pokemon_user_meta` (`isFavorite`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_user_meta_lastViewedAt` ON `pokemon_user_meta` (`lastViewedAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `evolution_chain_cache` (`chainId` INTEGER NOT NULL, `serializedTree` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`chainId`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `move_cache` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typeApiName` TEXT NOT NULL, `categoryApiName` TEXT NOT NULL, `power` INTEGER, `accuracy` INTEGER, `pp` INTEGER, `priority` INTEGER NOT NULL, `effectText` TEXT NOT NULL, `targetApiName` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, `ailmentApiName` TEXT NOT NULL, `ailmentChancePct` INTEGER NOT NULL, `inflictsConfusion` INTEGER NOT NULL, `flinchChancePct` INTEGER NOT NULL, `statChancePct` INTEGER NOT NULL, `statChangesSerialized` TEXT NOT NULL, `minHits` INTEGER NOT NULL, `maxHits` INTEGER NOT NULL, `drainPct` INTEGER NOT NULL, `healingPct` INTEGER NOT NULL, `critRate` INTEGER NOT NULL, `categoryMeta` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `move_index` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_move_index_displayName` ON `move_index` (`displayName`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ability_index` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ability_index_displayName` ON `ability_index` (`displayName`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ability_cache` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `shortEffect` TEXT NOT NULL, `fullEffect` TEXT NOT NULL, `generation` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `teams` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `notes` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `folder` TEXT NOT NULL, `tagsCsv` TEXT NOT NULL, `isFavorite` INTEGER NOT NULL, `wins` INTEGER NOT NULL, `losses` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `team_members` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `teamId` INTEGER NOT NULL, `pokemonId` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `speciesName` TEXT NOT NULL, `nickname` TEXT NOT NULL, `level` INTEGER NOT NULL, `natureName` TEXT NOT NULL, `ability` TEXT NOT NULL, `heldItem` TEXT NOT NULL, `teraTypeApi` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `baseStatsCsv` TEXT NOT NULL, `ivsCsv` TEXT NOT NULL, `evsCsv` TEXT NOT NULL, `movesCsv` TEXT NOT NULL, `currentHp` INTEGER NOT NULL, `slotOrder` INTEGER NOT NULL, `gender` TEXT NOT NULL, `isShiny` INTEGER NOT NULL, `formId` INTEGER NOT NULL, `statPointsCsv` TEXT NOT NULL, FOREIGN KEY(`teamId`) REFERENCES `teams`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_team_members_teamId` ON `team_members` (`teamId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `battle_replays` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `format` TEXT NOT NULL, `sideALabel` TEXT NOT NULL, `sideBLabel` TEXT NOT NULL, `winnerLabel` TEXT NOT NULL, `turnCount` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `eventsSerialized` TEXT NOT NULL, `seed` INTEGER NOT NULL, `ruleset` TEXT NOT NULL, `initialSnapshotJson` TEXT NOT NULL, `actionsJson` TEXT NOT NULL)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_battle_replays_createdAt` ON `battle_replays` (`createdAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `battle_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `timestamp` INTEGER NOT NULL, `summary` TEXT NOT NULL, `detail` TEXT NOT NULL, `effectiveness` REAL NOT NULL, `wasCrit` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ttrpg_worlds` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `seed` INTEGER NOT NULL, `sizePresetName` TEXT NOT NULL, `allowedGensCsv` TEXT NOT NULL, `linksSerialized` TEXT NOT NULL, `gmNotes` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_worlds_updatedAt` ON `ttrpg_worlds` (`updatedAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ttrpg_regions` (`id` TEXT NOT NULL, `worldId` TEXT NOT NULL, `orderIndex` INTEGER NOT NULL, `name` TEXT NOT NULL, `seed` INTEGER NOT NULL, `width` INTEGER NOT NULL, `height` INTEGER NOT NULL, `climateName` TEXT NOT NULL, `minLevel` INTEGER NOT NULL, `maxLevel` INTEGER NOT NULL, `atlasX` REAL NOT NULL, `atlasY` REAL NOT NULL, `biomesEncoded` TEXT NOT NULL, `elevationsEncoded` TEXT NOT NULL, `riversEncoded` TEXT NOT NULL, `roadsEncoded` TEXT NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`worldId`) REFERENCES `ttrpg_worlds`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_regions_worldId` ON `ttrpg_regions` (`worldId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ttrpg_pins` (`id` TEXT NOT NULL, `regionId` TEXT NOT NULL, `tileX` INTEGER NOT NULL, `tileY` INTEGER NOT NULL, `categoryName` TEXT NOT NULL, `title` TEXT NOT NULL, `specialtyTypeApi` TEXT NOT NULL, `recommendedLevel` INTEGER NOT NULL, `linkedPokemonIdsCsv` TEXT NOT NULL, `note` TEXT NOT NULL, `discovered` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`regionId`) REFERENCES `ttrpg_regions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_pins_regionId` ON `ttrpg_pins` (`regionId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_pins_categoryName` ON `ttrpg_pins` (`categoryName`)")

                        db.execSQL("INSERT INTO ttrpg_worlds VALUES ('w5', 'Indigo Atlas', 999, 'STANDARD', '1,2,3', '', 'Campaign notes', 100, 200)")
                        db.execSQL("INSERT INTO ttrpg_regions VALUES ('r5', 'w5', 0, 'Verdale', 111, 2, 2, 'TEMPERATE', 3, 40, 0.5, 0.5, 'BA==', 'BA==', 'BA==', 'BA==')")
                        db.execSQL("INSERT INTO teams (id, name, notes, updatedAt, folder, tagsCsv, isFavorite, wins, losses) VALUES (9, 'Indigo Six', 'Preserved', 300, '', '', 0, 5, 2)")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        helper.writableDatabase.close()

        val db = Room.databaseBuilder(context, DexDatabase::class.java, dbName)
            .addMigrations(
                DexDatabase.MIGRATION_5_6,
                DexDatabase.MIGRATION_6_7,
                DexDatabase.MIGRATION_7_8,
                DexDatabase.MIGRATION_8_9,
                DexDatabase.MIGRATION_9_10,
                DexDatabase.MIGRATION_10_11, DexDatabase.MIGRATION_11_12, DexDatabase.MIGRATION_12_13, DexDatabase.MIGRATION_13_14
            )
            .allowMainThreadQueries()
            .build()

        val rc = db.openHelper.readableDatabase.query("SELECT name, namingCultureName, silhouetteName, routeLabelsSerialized FROM ttrpg_regions WHERE id = 'r5'")
        assertTrue(rc.moveToFirst())
        assertEquals("Verdale", rc.getString(0))
        assertEquals("NATURE_COMPOUND", rc.getString(1))
        assertEquals("CONTINENT_PENINSULA", rc.getString(2))
        assertEquals("", rc.getString(3))
        rc.close()

        val tc = db.openHelper.readableDatabase.query("SELECT name, wins, losses FROM teams WHERE id = 9")
        assertTrue(tc.moveToFirst())
        assertEquals("Indigo Six", tc.getString(0))
        assertEquals(5, tc.getInt(1))
        assertEquals(2, tc.getInt(2))
        tc.close()

        db.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun migration6To7_preservesWorldsRegionsPinsAndAddsExplorationColumns(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_migration_6_7.db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(6) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_index` (`id` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `isCached` INTEGER NOT NULL, `bst` INTEGER NOT NULL, `baseHp` INTEGER NOT NULL, `baseAtk` INTEGER NOT NULL, `baseDef` INTEGER NOT NULL, `baseSpa` INTEGER NOT NULL, `baseSpd` INTEGER NOT NULL, `baseSpe` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_displayName` ON `pokemon_index` (`displayName`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_apiName` ON `pokemon_index` (`apiName`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_bst` ON `pokemon_index` (`bst`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_baseSpe` ON `pokemon_index` (`baseSpe`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_detail_cache` (`id` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `baseHp` INTEGER NOT NULL, `baseAtk` INTEGER NOT NULL, `baseDef` INTEGER NOT NULL, `baseSpa` INTEGER NOT NULL, `baseSpd` INTEGER NOT NULL, `baseSpe` INTEGER NOT NULL, `heightDecimeters` INTEGER NOT NULL, `weightHectograms` INTEGER NOT NULL, `baseExperience` INTEGER NOT NULL, `abilitiesSerialized` TEXT NOT NULL, `movesSerialized` TEXT NOT NULL, `genus` TEXT NOT NULL, `flavorText` TEXT NOT NULL, `evolutionChainId` INTEGER, `speciesId` INTEGER NOT NULL, `learnsetVersion` TEXT NOT NULL, `varietiesSerialized` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_user_meta` (`pokemonId` INTEGER NOT NULL, `isFavorite` INTEGER NOT NULL, `personalNote` TEXT NOT NULL, `lastViewedAt` INTEGER NOT NULL, PRIMARY KEY(`pokemonId`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_user_meta_isFavorite` ON `pokemon_user_meta` (`isFavorite`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_user_meta_lastViewedAt` ON `pokemon_user_meta` (`lastViewedAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `evolution_chain_cache` (`chainId` INTEGER NOT NULL, `serializedTree` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`chainId`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `move_cache` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typeApiName` TEXT NOT NULL, `categoryApiName` TEXT NOT NULL, `power` INTEGER, `accuracy` INTEGER, `pp` INTEGER, `priority` INTEGER NOT NULL, `effectText` TEXT NOT NULL, `targetApiName` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, `ailmentApiName` TEXT NOT NULL, `ailmentChancePct` INTEGER NOT NULL, `inflictsConfusion` INTEGER NOT NULL, `flinchChancePct` INTEGER NOT NULL, `statChancePct` INTEGER NOT NULL, `statChangesSerialized` TEXT NOT NULL, `minHits` INTEGER NOT NULL, `maxHits` INTEGER NOT NULL, `drainPct` INTEGER NOT NULL, `healingPct` INTEGER NOT NULL, `critRate` INTEGER NOT NULL, `categoryMeta` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `move_index` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_move_index_displayName` ON `move_index` (`displayName`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ability_index` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ability_index_displayName` ON `ability_index` (`displayName`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ability_cache` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `shortEffect` TEXT NOT NULL, `fullEffect` TEXT NOT NULL, `generation` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `teams` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `notes` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `folder` TEXT NOT NULL, `tagsCsv` TEXT NOT NULL, `isFavorite` INTEGER NOT NULL, `wins` INTEGER NOT NULL, `losses` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `team_members` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `teamId` INTEGER NOT NULL, `pokemonId` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `speciesName` TEXT NOT NULL, `nickname` TEXT NOT NULL, `level` INTEGER NOT NULL, `natureName` TEXT NOT NULL, `ability` TEXT NOT NULL, `heldItem` TEXT NOT NULL, `teraTypeApi` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `baseStatsCsv` TEXT NOT NULL, `ivsCsv` TEXT NOT NULL, `evsCsv` TEXT NOT NULL, `movesCsv` TEXT NOT NULL, `currentHp` INTEGER NOT NULL, `slotOrder` INTEGER NOT NULL, `gender` TEXT NOT NULL, `isShiny` INTEGER NOT NULL, `formId` INTEGER NOT NULL, `statPointsCsv` TEXT NOT NULL, FOREIGN KEY(`teamId`) REFERENCES `teams`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_team_members_teamId` ON `team_members` (`teamId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `battle_replays` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `format` TEXT NOT NULL, `sideALabel` TEXT NOT NULL, `sideBLabel` TEXT NOT NULL, `winnerLabel` TEXT NOT NULL, `turnCount` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `eventsSerialized` TEXT NOT NULL, `seed` INTEGER NOT NULL, `ruleset` TEXT NOT NULL, `initialSnapshotJson` TEXT NOT NULL, `actionsJson` TEXT NOT NULL)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_battle_replays_createdAt` ON `battle_replays` (`createdAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `battle_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `timestamp` INTEGER NOT NULL, `summary` TEXT NOT NULL, `detail` TEXT NOT NULL, `effectiveness` REAL NOT NULL, `wasCrit` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ttrpg_worlds` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `seed` INTEGER NOT NULL, `sizePresetName` TEXT NOT NULL, `allowedGensCsv` TEXT NOT NULL, `linksSerialized` TEXT NOT NULL, `gmNotes` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_worlds_updatedAt` ON `ttrpg_worlds` (`updatedAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ttrpg_regions` (`id` TEXT NOT NULL, `worldId` TEXT NOT NULL, `orderIndex` INTEGER NOT NULL, `name` TEXT NOT NULL, `seed` INTEGER NOT NULL, `width` INTEGER NOT NULL, `height` INTEGER NOT NULL, `climateName` TEXT NOT NULL, `minLevel` INTEGER NOT NULL, `maxLevel` INTEGER NOT NULL, `atlasX` REAL NOT NULL, `atlasY` REAL NOT NULL, `biomesEncoded` TEXT NOT NULL, `elevationsEncoded` TEXT NOT NULL, `riversEncoded` TEXT NOT NULL, `roadsEncoded` TEXT NOT NULL, `namingCultureName` TEXT NOT NULL, `silhouetteName` TEXT NOT NULL, `routeLabelsSerialized` TEXT NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`worldId`) REFERENCES `ttrpg_worlds`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_regions_worldId` ON `ttrpg_regions` (`worldId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ttrpg_pins` (`id` TEXT NOT NULL, `regionId` TEXT NOT NULL, `tileX` INTEGER NOT NULL, `tileY` INTEGER NOT NULL, `categoryName` TEXT NOT NULL, `title` TEXT NOT NULL, `specialtyTypeApi` TEXT NOT NULL, `recommendedLevel` INTEGER NOT NULL, `linkedPokemonIdsCsv` TEXT NOT NULL, `note` TEXT NOT NULL, `discovered` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`regionId`) REFERENCES `ttrpg_regions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_pins_regionId` ON `ttrpg_pins` (`regionId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_pins_categoryName` ON `ttrpg_pins` (`categoryName`)")

                        db.execSQL("INSERT INTO ttrpg_worlds VALUES ('w6', 'Cobalt Atlas', 321, 'STANDARD', '1,2,3,4', '', 'Session 4', 100, 200)")
                        db.execSQL("INSERT INTO ttrpg_regions VALUES ('r6', 'w6', 0, 'Indigoa', 555, 2, 2, 'TEMPERATE', 3, 45, 0.5, 0.5, 'BA==', 'BA==', 'BA==', 'BA==', 'PIGMENT_HUE', 'CRESCENT_BAY', '')")
                        db.execSQL("INSERT INTO ttrpg_pins VALUES ('p6', 'r6', 1, 1, 'GYM', 'Tide Gym', 'water', 22, '', 'Beat harbor skipper', 1)")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        helper.writableDatabase.close()

        val db = Room.databaseBuilder(context, DexDatabase::class.java, dbName)
            .addMigrations(
                DexDatabase.MIGRATION_6_7,
                DexDatabase.MIGRATION_7_8,
                DexDatabase.MIGRATION_8_9,
                DexDatabase.MIGRATION_9_10,
                DexDatabase.MIGRATION_10_11, DexDatabase.MIGRATION_11_12, DexDatabase.MIGRATION_12_13, DexDatabase.MIGRATION_13_14
            )
            .allowMainThreadQueries()
            .build()

        val rc = db.openHelper.readableDatabase.query("SELECT name, fogEncoded, partyX, partyY FROM ttrpg_regions WHERE id = 'r6'")
        assertTrue(rc.moveToFirst())
        assertEquals("Indigoa", rc.getString(0))
        assertEquals("", rc.getString(1))
        assertEquals(-1, rc.getInt(2))
        assertEquals(-1, rc.getInt(3))
        rc.close()

        val pc = db.openHelper.readableDatabase.query("SELECT title, dossierJson FROM ttrpg_pins WHERE id = 'p6'")
        assertTrue(pc.moveToFirst())
        assertEquals("Tide Gym", pc.getString(0))
        assertEquals("", pc.getString(1))
        pc.close()

        db.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun migration7To8_preservesDataAndCreatesCampaignTables(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_migration_7_8.db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(7) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_index` (`id` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `isCached` INTEGER NOT NULL, `bst` INTEGER NOT NULL, `baseHp` INTEGER NOT NULL, `baseAtk` INTEGER NOT NULL, `baseDef` INTEGER NOT NULL, `baseSpa` INTEGER NOT NULL, `baseSpd` INTEGER NOT NULL, `baseSpe` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_displayName` ON `pokemon_index` (`displayName`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_apiName` ON `pokemon_index` (`apiName`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_bst` ON `pokemon_index` (`bst`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_baseSpe` ON `pokemon_index` (`baseSpe`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_detail_cache` (`id` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `baseHp` INTEGER NOT NULL, `baseAtk` INTEGER NOT NULL, `baseDef` INTEGER NOT NULL, `baseSpa` INTEGER NOT NULL, `baseSpd` INTEGER NOT NULL, `baseSpe` INTEGER NOT NULL, `heightDecimeters` INTEGER NOT NULL, `weightHectograms` INTEGER NOT NULL, `baseExperience` INTEGER NOT NULL, `abilitiesSerialized` TEXT NOT NULL, `movesSerialized` TEXT NOT NULL, `genus` TEXT NOT NULL, `flavorText` TEXT NOT NULL, `evolutionChainId` INTEGER, `speciesId` INTEGER NOT NULL, `learnsetVersion` TEXT NOT NULL, `varietiesSerialized` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_user_meta` (`pokemonId` INTEGER NOT NULL, `isFavorite` INTEGER NOT NULL, `personalNote` TEXT NOT NULL, `lastViewedAt` INTEGER NOT NULL, PRIMARY KEY(`pokemonId`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_user_meta_isFavorite` ON `pokemon_user_meta` (`isFavorite`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_user_meta_lastViewedAt` ON `pokemon_user_meta` (`lastViewedAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `evolution_chain_cache` (`chainId` INTEGER NOT NULL, `serializedTree` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`chainId`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `move_cache` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typeApiName` TEXT NOT NULL, `categoryApiName` TEXT NOT NULL, `power` INTEGER, `accuracy` INTEGER, `pp` INTEGER, `priority` INTEGER NOT NULL, `effectText` TEXT NOT NULL, `targetApiName` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, `ailmentApiName` TEXT NOT NULL, `ailmentChancePct` INTEGER NOT NULL, `inflictsConfusion` INTEGER NOT NULL, `flinchChancePct` INTEGER NOT NULL, `statChancePct` INTEGER NOT NULL, `statChangesSerialized` TEXT NOT NULL, `minHits` INTEGER NOT NULL, `maxHits` INTEGER NOT NULL, `drainPct` INTEGER NOT NULL, `healingPct` INTEGER NOT NULL, `critRate` INTEGER NOT NULL, `categoryMeta` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `move_index` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_move_index_displayName` ON `move_index` (`displayName`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ability_index` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ability_index_displayName` ON `ability_index` (`displayName`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ability_cache` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `shortEffect` TEXT NOT NULL, `fullEffect` TEXT NOT NULL, `generation` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `teams` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `notes` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `folder` TEXT NOT NULL, `tagsCsv` TEXT NOT NULL, `isFavorite` INTEGER NOT NULL, `wins` INTEGER NOT NULL, `losses` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `team_members` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `teamId` INTEGER NOT NULL, `pokemonId` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `speciesName` TEXT NOT NULL, `nickname` TEXT NOT NULL, `level` INTEGER NOT NULL, `natureName` TEXT NOT NULL, `ability` TEXT NOT NULL, `heldItem` TEXT NOT NULL, `teraTypeApi` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `baseStatsCsv` TEXT NOT NULL, `ivsCsv` TEXT NOT NULL, `evsCsv` TEXT NOT NULL, `movesCsv` TEXT NOT NULL, `currentHp` INTEGER NOT NULL, `slotOrder` INTEGER NOT NULL, `gender` TEXT NOT NULL, `isShiny` INTEGER NOT NULL, `formId` INTEGER NOT NULL, `statPointsCsv` TEXT NOT NULL, FOREIGN KEY(`teamId`) REFERENCES `teams`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_team_members_teamId` ON `team_members` (`teamId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `battle_replays` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `format` TEXT NOT NULL, `sideALabel` TEXT NOT NULL, `sideBLabel` TEXT NOT NULL, `winnerLabel` TEXT NOT NULL, `turnCount` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `eventsSerialized` TEXT NOT NULL, `seed` INTEGER NOT NULL, `ruleset` TEXT NOT NULL, `initialSnapshotJson` TEXT NOT NULL, `actionsJson` TEXT NOT NULL)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_battle_replays_createdAt` ON `battle_replays` (`createdAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `battle_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `timestamp` INTEGER NOT NULL, `summary` TEXT NOT NULL, `detail` TEXT NOT NULL, `effectiveness` REAL NOT NULL, `wasCrit` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ttrpg_worlds` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `seed` INTEGER NOT NULL, `sizePresetName` TEXT NOT NULL, `allowedGensCsv` TEXT NOT NULL, `linksSerialized` TEXT NOT NULL, `gmNotes` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_worlds_updatedAt` ON `ttrpg_worlds` (`updatedAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ttrpg_regions` (`id` TEXT NOT NULL, `worldId` TEXT NOT NULL, `orderIndex` INTEGER NOT NULL, `name` TEXT NOT NULL, `seed` INTEGER NOT NULL, `width` INTEGER NOT NULL, `height` INTEGER NOT NULL, `climateName` TEXT NOT NULL, `minLevel` INTEGER NOT NULL, `maxLevel` INTEGER NOT NULL, `atlasX` REAL NOT NULL, `atlasY` REAL NOT NULL, `biomesEncoded` TEXT NOT NULL, `elevationsEncoded` TEXT NOT NULL, `riversEncoded` TEXT NOT NULL, `roadsEncoded` TEXT NOT NULL, `namingCultureName` TEXT NOT NULL, `silhouetteName` TEXT NOT NULL, `routeLabelsSerialized` TEXT NOT NULL, `fogEncoded` TEXT NOT NULL, `partyX` INTEGER NOT NULL, `partyY` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`worldId`) REFERENCES `ttrpg_worlds`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_regions_worldId` ON `ttrpg_regions` (`worldId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ttrpg_pins` (`id` TEXT NOT NULL, `regionId` TEXT NOT NULL, `tileX` INTEGER NOT NULL, `tileY` INTEGER NOT NULL, `categoryName` TEXT NOT NULL, `title` TEXT NOT NULL, `specialtyTypeApi` TEXT NOT NULL, `recommendedLevel` INTEGER NOT NULL, `linkedPokemonIdsCsv` TEXT NOT NULL, `note` TEXT NOT NULL, `discovered` INTEGER NOT NULL, `dossierJson` TEXT NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`regionId`) REFERENCES `ttrpg_regions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_pins_regionId` ON `ttrpg_pins` (`regionId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_pins_categoryName` ON `ttrpg_pins` (`categoryName`)")

                        db.execSQL("INSERT INTO ttrpg_worlds VALUES ('w7', 'Amber Atlas', 777, 'STANDARD', '1,2,3,4', '', 'Session 7', 100, 200)")
                        db.execSQL("INSERT INTO ttrpg_regions VALUES ('r7', 'w7', 0, 'Solstice', 888, 2, 2, 'TEMPERATE', 5, 50, 0.4, 0.6, 'BA==', 'BA==', 'BA==', 'BA==', 'PIGMENT_HUE', 'CRESCENT_BAY', '', '', 1, 1)")
                        db.execSQL("INSERT INTO ttrpg_pins VALUES ('p7', 'r7', 1, 1, 'GYM', 'Amber Gym', 'fire', 28, '', 'Gym note', 1, '{}')")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        helper.writableDatabase.close()

        val db = Room.databaseBuilder(context, DexDatabase::class.java, dbName)
            .addMigrations(
                DexDatabase.MIGRATION_7_8,
                DexDatabase.MIGRATION_8_9,
                DexDatabase.MIGRATION_9_10,
                DexDatabase.MIGRATION_10_11,
                DexDatabase.MIGRATION_11_12,
                DexDatabase.MIGRATION_12_13,
                DexDatabase.MIGRATION_13_14
            )
            .allowMainThreadQueries()
            .build()

        val wCursor = db.openHelper.readableDatabase.query("SELECT name FROM ttrpg_worlds WHERE id = 'w7'")
        assertTrue(wCursor.moveToFirst())
        assertEquals("Amber Atlas", wCursor.getString(0))
        wCursor.close()

        db.openHelper.writableDatabase.execSQL("INSERT INTO pc_box_entries (pokemonId, speciesName, nickname, level, isShiny, ballName, caughtLocation, boxName, loyalty, notes, caughtAt) VALUES (25, 'Pikachu', 'Sparky', 18, 0, 'poke-ball', 'Solstice', 'Box 1', 70, '', 1000)")
        val boxCursor = db.openHelper.readableDatabase.query("SELECT speciesName FROM pc_box_entries WHERE pokemonId = 25")
        assertTrue(boxCursor.moveToFirst())
        assertEquals("Pikachu", boxCursor.getString(0))
        boxCursor.close()

        db.openHelper.writableDatabase.execSQL("INSERT INTO trainer_profile (id, name, pokeDollars, earnedBadgesCsv, bagSerialized) VALUES (1, 'Red', 5000, 'boulder', '')")
        val tpCursor = db.openHelper.readableDatabase.query("SELECT name, pokeDollars FROM trainer_profile WHERE id = 1")
        assertTrue(tpCursor.moveToFirst())
        assertEquals("Red", tpCursor.getString(0))
        assertEquals(5000, tpCursor.getInt(1))
        tpCursor.close()

        db.openHelper.writableDatabase.execSQL("INSERT INTO expedition_log (worldId, regionName, dayNumber, seasonName, categoryName, title, body, tileX, tileY, createdAt) VALUES ('w7', 'Solstice', 1, 'SPRING', 'CAMP', 'First Camp', 'Rested safely', 1, 1, 2000)")
        val logCursor = db.openHelper.readableDatabase.query("SELECT title FROM expedition_log WHERE worldId = 'w7'")
        assertTrue(logCursor.moveToFirst())
        assertEquals("First Camp", logCursor.getString(0))
        logCursor.close()

        db.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun migration8To9_preservesWorldsRegionsPinsAndCreatesFts4(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_migration_8_9.db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(8) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_index` (`id` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `isCached` INTEGER NOT NULL, `bst` INTEGER NOT NULL, `baseHp` INTEGER NOT NULL, `baseAtk` INTEGER NOT NULL, `baseDef` INTEGER NOT NULL, `baseSpa` INTEGER NOT NULL, `baseSpd` INTEGER NOT NULL, `baseSpe` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_displayName` ON `pokemon_index` (`displayName`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_apiName` ON `pokemon_index` (`apiName`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_bst` ON `pokemon_index` (`bst`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_baseSpe` ON `pokemon_index` (`baseSpe`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_detail_cache` (`id` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `baseHp` INTEGER NOT NULL, `baseAtk` INTEGER NOT NULL, `baseDef` INTEGER NOT NULL, `baseSpa` INTEGER NOT NULL, `baseSpd` INTEGER NOT NULL, `baseSpe` INTEGER NOT NULL, `heightDecimeters` INTEGER NOT NULL, `weightHectograms` INTEGER NOT NULL, `baseExperience` INTEGER NOT NULL, `abilitiesSerialized` TEXT NOT NULL, `movesSerialized` TEXT NOT NULL, `genus` TEXT NOT NULL, `flavorText` TEXT NOT NULL, `evolutionChainId` INTEGER, `speciesId` INTEGER NOT NULL, `learnsetVersion` TEXT NOT NULL, `varietiesSerialized` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_user_meta` (`pokemonId` INTEGER NOT NULL, `isFavorite` INTEGER NOT NULL, `personalNote` TEXT NOT NULL, `lastViewedAt` INTEGER NOT NULL, PRIMARY KEY(`pokemonId`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_user_meta_isFavorite` ON `pokemon_user_meta` (`isFavorite`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_user_meta_lastViewedAt` ON `pokemon_user_meta` (`lastViewedAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `evolution_chain_cache` (`chainId` INTEGER NOT NULL, `serializedTree` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`chainId`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `move_cache` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typeApiName` TEXT NOT NULL, `categoryApiName` TEXT NOT NULL, `power` INTEGER, `accuracy` INTEGER, `pp` INTEGER, `priority` INTEGER NOT NULL, `effectText` TEXT NOT NULL, `targetApiName` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, `ailmentApiName` TEXT NOT NULL, `ailmentChancePct` INTEGER NOT NULL, `inflictsConfusion` INTEGER NOT NULL, `flinchChancePct` INTEGER NOT NULL, `statChancePct` INTEGER NOT NULL, `statChangesSerialized` TEXT NOT NULL, `minHits` INTEGER NOT NULL, `maxHits` INTEGER NOT NULL, `drainPct` INTEGER NOT NULL, `healingPct` INTEGER NOT NULL, `critRate` INTEGER NOT NULL, `categoryMeta` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `move_index` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_move_index_displayName` ON `move_index` (`displayName`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ability_index` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ability_index_displayName` ON `ability_index` (`displayName`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ability_cache` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `shortEffect` TEXT NOT NULL, `fullEffect` TEXT NOT NULL, `generation` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `teams` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `notes` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `folder` TEXT NOT NULL, `tagsCsv` TEXT NOT NULL, `isFavorite` INTEGER NOT NULL, `wins` INTEGER NOT NULL, `losses` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `team_members` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `teamId` INTEGER NOT NULL, `pokemonId` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `speciesName` TEXT NOT NULL, `nickname` TEXT NOT NULL, `level` INTEGER NOT NULL, `natureName` TEXT NOT NULL, `ability` TEXT NOT NULL, `heldItem` TEXT NOT NULL, `teraTypeApi` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `baseStatsCsv` TEXT NOT NULL, `ivsCsv` TEXT NOT NULL, `evsCsv` TEXT NOT NULL, `movesCsv` TEXT NOT NULL, `currentHp` INTEGER NOT NULL, `slotOrder` INTEGER NOT NULL, `gender` TEXT NOT NULL, `isShiny` INTEGER NOT NULL, `formId` INTEGER NOT NULL, `statPointsCsv` TEXT NOT NULL, FOREIGN KEY(`teamId`) REFERENCES `teams`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_team_members_teamId` ON `team_members` (`teamId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `battle_replays` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `format` TEXT NOT NULL, `sideALabel` TEXT NOT NULL, `sideBLabel` TEXT NOT NULL, `winnerLabel` TEXT NOT NULL, `turnCount` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `eventsSerialized` TEXT NOT NULL, `seed` INTEGER NOT NULL, `ruleset` TEXT NOT NULL, `initialSnapshotJson` TEXT NOT NULL, `actionsJson` TEXT NOT NULL)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_battle_replays_createdAt` ON `battle_replays` (`createdAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `battle_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `timestamp` INTEGER NOT NULL, `summary` TEXT NOT NULL, `detail` TEXT NOT NULL, `effectiveness` REAL NOT NULL, `wasCrit` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ttrpg_worlds` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `seed` INTEGER NOT NULL, `sizePresetName` TEXT NOT NULL, `allowedGensCsv` TEXT NOT NULL, `linksSerialized` TEXT NOT NULL, `gmNotes` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_worlds_updatedAt` ON `ttrpg_worlds` (`updatedAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ttrpg_regions` (`id` TEXT NOT NULL, `worldId` TEXT NOT NULL, `orderIndex` INTEGER NOT NULL, `name` TEXT NOT NULL, `seed` INTEGER NOT NULL, `width` INTEGER NOT NULL, `height` INTEGER NOT NULL, `climateName` TEXT NOT NULL, `minLevel` INTEGER NOT NULL, `maxLevel` INTEGER NOT NULL, `atlasX` REAL NOT NULL, `atlasY` REAL NOT NULL, `biomesEncoded` TEXT NOT NULL, `elevationsEncoded` TEXT NOT NULL, `riversEncoded` TEXT NOT NULL, `roadsEncoded` TEXT NOT NULL, `namingCultureName` TEXT NOT NULL, `silhouetteName` TEXT NOT NULL, `routeLabelsSerialized` TEXT NOT NULL, `fogEncoded` TEXT NOT NULL, `partyX` INTEGER NOT NULL, `partyY` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`worldId`) REFERENCES `ttrpg_worlds`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_regions_worldId` ON `ttrpg_regions` (`worldId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ttrpg_pins` (`id` TEXT NOT NULL, `regionId` TEXT NOT NULL, `tileX` INTEGER NOT NULL, `tileY` INTEGER NOT NULL, `categoryName` TEXT NOT NULL, `title` TEXT NOT NULL, `specialtyTypeApi` TEXT NOT NULL, `recommendedLevel` INTEGER NOT NULL, `linkedPokemonIdsCsv` TEXT NOT NULL, `note` TEXT NOT NULL, `discovered` INTEGER NOT NULL, `dossierJson` TEXT NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`regionId`) REFERENCES `ttrpg_regions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_pins_regionId` ON `ttrpg_pins` (`regionId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_pins_categoryName` ON `ttrpg_pins` (`categoryName`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pc_box_entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `pokemonId` INTEGER NOT NULL, `speciesName` TEXT NOT NULL, `nickname` TEXT NOT NULL, `level` INTEGER NOT NULL, `isShiny` INTEGER NOT NULL, `ballName` TEXT NOT NULL, `caughtLocation` TEXT NOT NULL, `boxName` TEXT NOT NULL, `loyalty` INTEGER NOT NULL, `notes` TEXT NOT NULL, `caughtAt` INTEGER NOT NULL)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pc_box_entries_boxName` ON `pc_box_entries` (`boxName`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pc_box_entries_pokemonId` ON `pc_box_entries` (`pokemonId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `trainer_profile` (`id` INTEGER NOT NULL, `name` TEXT NOT NULL, `pokeDollars` INTEGER NOT NULL, `earnedBadgesCsv` TEXT NOT NULL, `bagSerialized` TEXT NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `expedition_log` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `worldId` TEXT NOT NULL, `regionName` TEXT NOT NULL, `dayNumber` INTEGER NOT NULL, `seasonName` TEXT NOT NULL, `categoryName` TEXT NOT NULL, `title` TEXT NOT NULL, `body` TEXT NOT NULL, `tileX` INTEGER NOT NULL, `tileY` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_expedition_log_createdAt` ON `expedition_log` (`createdAt`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_expedition_log_worldId` ON `expedition_log` (`worldId`)")

                        db.execSQL("INSERT INTO ttrpg_worlds VALUES ('w8', 'Astral Globe', 777, 'STANDARD', '1,2,3,4,5', '', 'Pre-v9 campaign', 100, 200)")
                        db.execSQL("INSERT INTO ttrpg_regions VALUES ('r8', 'w8', 0, 'Solara', 888, 2, 2, 'TEMPERATE', 3, 50, 0.4, 0.6, 'BA==', 'BA==', 'BA==', 'BA==', 'CELESTIAL', 'CONTINENT_PENINSULA', '', '', 1, 1)")
                        db.execSQL("INSERT INTO ttrpg_pins VALUES ('p8', 'r8', 1, 1, 'GYM', 'Beacon Gym', 'electric', 30, '', 'Keep me!', 1, '')")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        helper.writableDatabase.close()

        val db = Room.databaseBuilder(context, DexDatabase::class.java, dbName)
            .addMigrations(
                DexDatabase.MIGRATION_8_9,
                DexDatabase.MIGRATION_9_10,
                DexDatabase.MIGRATION_10_11, DexDatabase.MIGRATION_11_12, DexDatabase.MIGRATION_12_13, DexDatabase.MIGRATION_13_14
            )
            .allowMainThreadQueries()
            .build()

        val wc = db.openHelper.readableDatabase.query("SELECT name, generatorVersion, planetSettingsJson FROM ttrpg_worlds WHERE id = 'w8'")
        assertTrue(wc.moveToFirst())
        assertEquals("Astral Globe", wc.getString(0))
        assertEquals(2, wc.getInt(1))
        assertEquals("", wc.getString(2))
        wc.close()

        val rc = db.openHelper.readableDatabase.query("SELECT name, tierName, isArchipelago FROM ttrpg_regions WHERE id = 'r8'")
        assertTrue(rc.moveToFirst())
        assertEquals("Solara", rc.getString(0))
        assertEquals("CONTINENT", rc.getString(1))
        assertEquals(0, rc.getInt(2))
        rc.close()

        val pc = db.openHelper.readableDatabase.query("SELECT title, note FROM ttrpg_pins WHERE id = 'p8'")
        assertTrue(pc.moveToFirst())
        assertEquals("Beacon Gym", pc.getString(0))
        assertEquals("Keep me!", pc.getString(1))
        pc.close()

        val dao = db.dexDao()
        dao.insertFtsBatch(
            listOf(
                com.example.data.local.SearchIndexFtsEntity(
                    docKey = "pokemon:445",
                    category = "POKEMON",
                    title = "Garchomp",
                    subtitle = "Dragon / Ground"
                )
            )
        )
        val ftsHits = dao.searchFts("Garchomp*")
        assertEquals(1, ftsHits.size)
        assertEquals("pokemon:445", ftsHits.first().docKey)

        db.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun migration9To10_addsCompositeIndicesAndPreservesData(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_migration_9_10.db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(9) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_index` (`id` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `isCached` INTEGER NOT NULL, `bst` INTEGER NOT NULL, `baseHp` INTEGER NOT NULL, `baseAtk` INTEGER NOT NULL, `baseDef` INTEGER NOT NULL, `baseSpa` INTEGER NOT NULL, `baseSpd` INTEGER NOT NULL, `baseSpe` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_displayName` ON `pokemon_index` (`displayName`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_apiName` ON `pokemon_index` (`apiName`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_bst` ON `pokemon_index` (`bst`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_baseSpe` ON `pokemon_index` (`baseSpe`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_detail_cache` (`id` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `baseHp` INTEGER NOT NULL, `baseAtk` INTEGER NOT NULL, `baseDef` INTEGER NOT NULL, `baseSpa` INTEGER NOT NULL, `baseSpd` INTEGER NOT NULL, `baseSpe` INTEGER NOT NULL, `heightDecimeters` INTEGER NOT NULL, `weightHectograms` INTEGER NOT NULL, `baseExperience` INTEGER NOT NULL, `abilitiesSerialized` TEXT NOT NULL, `movesSerialized` TEXT NOT NULL, `genus` TEXT NOT NULL, `flavorText` TEXT NOT NULL, `evolutionChainId` INTEGER, `speciesId` INTEGER NOT NULL, `learnsetVersion` TEXT NOT NULL, `varietiesSerialized` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_user_meta` (`pokemonId` INTEGER NOT NULL, `isFavorite` INTEGER NOT NULL, `personalNote` TEXT NOT NULL, `lastViewedAt` INTEGER NOT NULL, PRIMARY KEY(`pokemonId`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_user_meta_isFavorite` ON `pokemon_user_meta` (`isFavorite`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_user_meta_lastViewedAt` ON `pokemon_user_meta` (`lastViewedAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `evolution_chain_cache` (`chainId` INTEGER NOT NULL, `serializedTree` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`chainId`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `move_cache` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typeApiName` TEXT NOT NULL, `categoryApiName` TEXT NOT NULL, `power` INTEGER, `accuracy` INTEGER, `pp` INTEGER, `priority` INTEGER NOT NULL, `effectText` TEXT NOT NULL, `targetApiName` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, `ailmentApiName` TEXT NOT NULL, `ailmentChancePct` INTEGER NOT NULL, `inflictsConfusion` INTEGER NOT NULL, `flinchChancePct` INTEGER NOT NULL, `statChancePct` INTEGER NOT NULL, `statChangesSerialized` TEXT NOT NULL, `minHits` INTEGER NOT NULL, `maxHits` INTEGER NOT NULL, `drainPct` INTEGER NOT NULL, `healingPct` INTEGER NOT NULL, `critRate` INTEGER NOT NULL, `categoryMeta` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `move_index` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_move_index_displayName` ON `move_index` (`displayName`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ability_index` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ability_index_displayName` ON `ability_index` (`displayName`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ability_cache` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `shortEffect` TEXT NOT NULL, `fullEffect` TEXT NOT NULL, `generation` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `teams` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `notes` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `folder` TEXT NOT NULL, `tagsCsv` TEXT NOT NULL, `isFavorite` INTEGER NOT NULL, `wins` INTEGER NOT NULL, `losses` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `team_members` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `teamId` INTEGER NOT NULL, `pokemonId` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `speciesName` TEXT NOT NULL, `nickname` TEXT NOT NULL, `level` INTEGER NOT NULL, `natureName` TEXT NOT NULL, `ability` TEXT NOT NULL, `heldItem` TEXT NOT NULL, `teraTypeApi` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `baseStatsCsv` TEXT NOT NULL, `ivsCsv` TEXT NOT NULL, `evsCsv` TEXT NOT NULL, `movesCsv` TEXT NOT NULL, `currentHp` INTEGER NOT NULL, `slotOrder` INTEGER NOT NULL, `gender` TEXT NOT NULL, `isShiny` INTEGER NOT NULL, `formId` INTEGER NOT NULL, `statPointsCsv` TEXT NOT NULL, FOREIGN KEY(`teamId`) REFERENCES `teams`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_team_members_teamId` ON `team_members` (`teamId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `battle_replays` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `format` TEXT NOT NULL, `sideALabel` TEXT NOT NULL, `sideBLabel` TEXT NOT NULL, `winnerLabel` TEXT NOT NULL, `turnCount` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `eventsSerialized` TEXT NOT NULL, `seed` INTEGER NOT NULL, `ruleset` TEXT NOT NULL, `initialSnapshotJson` TEXT NOT NULL, `actionsJson` TEXT NOT NULL)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_battle_replays_createdAt` ON `battle_replays` (`createdAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `battle_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `timestamp` INTEGER NOT NULL, `summary` TEXT NOT NULL, `detail` TEXT NOT NULL, `effectiveness` REAL NOT NULL, `wasCrit` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ttrpg_worlds` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `seed` INTEGER NOT NULL, `sizePresetName` TEXT NOT NULL, `allowedGensCsv` TEXT NOT NULL, `linksSerialized` TEXT NOT NULL, `gmNotes` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `generatorVersion` INTEGER NOT NULL DEFAULT 2, `planetSettingsJson` TEXT NOT NULL DEFAULT '', `regionIdMapBlob` BLOB DEFAULT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_worlds_updatedAt` ON `ttrpg_worlds` (`updatedAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ttrpg_regions` (`id` TEXT NOT NULL, `worldId` TEXT NOT NULL, `orderIndex` INTEGER NOT NULL, `name` TEXT NOT NULL, `seed` INTEGER NOT NULL, `width` INTEGER NOT NULL, `height` INTEGER NOT NULL, `climateName` TEXT NOT NULL, `minLevel` INTEGER NOT NULL, `maxLevel` INTEGER NOT NULL, `atlasX` REAL NOT NULL, `atlasY` REAL NOT NULL, `biomesEncoded` TEXT NOT NULL, `elevationsEncoded` TEXT NOT NULL, `riversEncoded` TEXT NOT NULL, `roadsEncoded` TEXT NOT NULL, `namingCultureName` TEXT NOT NULL, `silhouetteName` TEXT NOT NULL, `routeLabelsSerialized` TEXT NOT NULL, `fogEncoded` TEXT NOT NULL, `partyX` INTEGER NOT NULL, `partyY` INTEGER NOT NULL, `tierName` TEXT NOT NULL DEFAULT 'CONTINENT', `areaWeight` REAL NOT NULL DEFAULT 0.0, `anchorLat` REAL NOT NULL DEFAULT 0.0, `anchorLon` REAL NOT NULL DEFAULT 0.0, `colorArgb` INTEGER NOT NULL DEFAULT 0, `fogBitsetBlob` BLOB DEFAULT NULL, `isArchipelago` INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(`id`), FOREIGN KEY(`worldId`) REFERENCES `ttrpg_worlds`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_regions_worldId` ON `ttrpg_regions` (`worldId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ttrpg_pins` (`id` TEXT NOT NULL, `regionId` TEXT NOT NULL, `tileX` INTEGER NOT NULL, `tileY` INTEGER NOT NULL, `categoryName` TEXT NOT NULL, `title` TEXT NOT NULL, `specialtyTypeApi` TEXT NOT NULL, `recommendedLevel` INTEGER NOT NULL, `linkedPokemonIdsCsv` TEXT NOT NULL, `note` TEXT NOT NULL, `discovered` INTEGER NOT NULL, `dossierJson` TEXT NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`regionId`) REFERENCES `ttrpg_regions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_pins_regionId` ON `ttrpg_pins` (`regionId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_pins_categoryName` ON `ttrpg_pins` (`categoryName`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pc_box_entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `pokemonId` INTEGER NOT NULL, `speciesName` TEXT NOT NULL, `nickname` TEXT NOT NULL, `level` INTEGER NOT NULL, `isShiny` INTEGER NOT NULL, `ballName` TEXT NOT NULL, `caughtLocation` TEXT NOT NULL, `boxName` TEXT NOT NULL, `loyalty` INTEGER NOT NULL, `notes` TEXT NOT NULL, `caughtAt` INTEGER NOT NULL)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pc_box_entries_boxName` ON `pc_box_entries` (`boxName`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pc_box_entries_pokemonId` ON `pc_box_entries` (`pokemonId`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `trainer_profile` (`id` INTEGER NOT NULL, `name` TEXT NOT NULL, `pokeDollars` INTEGER NOT NULL, `earnedBadgesCsv` TEXT NOT NULL, `bagSerialized` TEXT NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `expedition_log` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `worldId` TEXT NOT NULL, `regionName` TEXT NOT NULL, `dayNumber` INTEGER NOT NULL, `seasonName` TEXT NOT NULL, `categoryName` TEXT NOT NULL, `title` TEXT NOT NULL, `body` TEXT NOT NULL, `tileX` INTEGER NOT NULL, `tileY` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_expedition_log_createdAt` ON `expedition_log` (`createdAt`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_expedition_log_worldId` ON `expedition_log` (`worldId`)")
                        db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS `dex_search_fts` USING FTS4(`docKey` TEXT NOT NULL, `category` TEXT NOT NULL, `title` TEXT NOT NULL, `subtitle` TEXT NOT NULL)")

                        db.execSQL("INSERT INTO teams (id, name, notes, updatedAt, folder, tagsCsv, isFavorite, wins, losses) VALUES (4, 'League Core', 'v9 survivor', 500, 'Ranked', '', 1, 8, 2)")
                        db.execSQL("INSERT INTO team_members (id, teamId, pokemonId, apiName, speciesName, nickname, level, natureName, ability, heldItem, teraTypeApi, typesCsv, baseStatsCsv, ivsCsv, evsCsv, movesCsv, currentHp, slotOrder, gender, isShiny, formId, statPointsCsv) VALUES (10, 4, 445, 'garchomp', 'Garchomp', 'Chomp', 50, 'JOLLY', 'Rough Skin', 'focus_sash', 'ground', 'dragon,ground', '108,130,95,80,85,102', '31,31,31,31,31,31', '4,252,0,0,0,252', 'earthquake', 183, 0, 'M', 0, 0, '')")
                        db.execSQL("INSERT INTO ttrpg_worlds VALUES ('w9', 'Vertex Prime', 4242, 'STANDARD', '1,2,3', '', 'Saved v9', 100, 200, 2, '', NULL)")
                        db.execSQL("INSERT INTO ttrpg_regions VALUES ('r9', 'w9', 0, 'Koralia', 99, 2, 2, 'TEMPERATE', 5, 45, 0.5, 0.5, 'BA==', 'BA==', 'BA==', 'BA==', 'NATURE_COMPOUND', 'CONTINENT_PENINSULA', '', '', -1, -1, 'CONTINENT', 0.0, 0.0, 0.0, 0, NULL, 0)")
                        db.execSQL("INSERT INTO pc_box_entries (id, pokemonId, speciesName, nickname, level, isShiny, ballName, caughtLocation, boxName, loyalty, notes, caughtAt) VALUES (3, 25, 'Pikachu', 'Volt', 18, 1, 'ultra', 'Route 2', 'Box 1', 100, '', 700)")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        helper.writableDatabase.close()

        val db = Room.databaseBuilder(context, DexDatabase::class.java, dbName)
            .addMigrations(DexDatabase.MIGRATION_9_10, DexDatabase.MIGRATION_10_11, DexDatabase.MIGRATION_11_12, DexDatabase.MIGRATION_12_13, DexDatabase.MIGRATION_13_14)
            .allowMainThreadQueries()
            .build()

        val idxNames = mutableSetOf<String>()
        db.openHelper.readableDatabase.query("SELECT name FROM sqlite_master WHERE type = 'index'").use { c ->
            while (c.moveToNext()) idxNames.add(c.getString(0))
        }
        assertTrue("Missing pokemon_index.isCached index", "index_pokemon_index_isCached" in idxNames)
        assertTrue("Missing team_members composite index", "index_team_members_teamId_slotOrder_id" in idxNames)
        assertTrue("Missing ttrpg_regions composite index", "index_ttrpg_regions_worldId_orderIndex" in idxNames)
        assertTrue("Missing pc_box_entries composite index", "index_pc_box_entries_boxName_caughtAt" in idxNames)

        val tc = db.openHelper.readableDatabase.query("SELECT name FROM teams WHERE id = 4")
        assertTrue(tc.moveToFirst())
        assertEquals("League Core", tc.getString(0))
        tc.close()

        val rc = db.openHelper.readableDatabase.query("SELECT name FROM ttrpg_regions WHERE id = 'r9'")
        assertTrue(rc.moveToFirst())
        assertEquals("Koralia", rc.getString(0))
        rc.close()

        val pc = db.openHelper.readableDatabase.query("SELECT nickname FROM pc_box_entries WHERE id = 3")
        assertTrue(pc.moveToFirst())
        assertEquals("Volt", pc.getString(0))
        pc.close()

        db.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun migration10To11_addsLivingDexTrainerCardBadgeCaseAndIndexes(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_migration_10_11.db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(10) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_index` (`id` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `isCached` INTEGER NOT NULL, `bst` INTEGER NOT NULL, `baseHp` INTEGER NOT NULL, `baseAtk` INTEGER NOT NULL, `baseDef` INTEGER NOT NULL, `baseSpa` INTEGER NOT NULL, `baseSpd` INTEGER NOT NULL, `baseSpe` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_displayName` ON `pokemon_index` (`displayName`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_apiName` ON `pokemon_index` (`apiName`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_bst` ON `pokemon_index` (`bst`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_baseSpe` ON `pokemon_index` (`baseSpe`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_isCached` ON `pokemon_index` (`isCached`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_detail_cache` (`id` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `baseHp` INTEGER NOT NULL, `baseAtk` INTEGER NOT NULL, `baseDef` INTEGER NOT NULL, `baseSpa` INTEGER NOT NULL, `baseSpd` INTEGER NOT NULL, `baseSpe` INTEGER NOT NULL, `heightDecimeters` INTEGER NOT NULL, `weightHectograms` INTEGER NOT NULL, `baseExperience` INTEGER NOT NULL, `abilitiesSerialized` TEXT NOT NULL, `movesSerialized` TEXT NOT NULL, `genus` TEXT NOT NULL, `flavorText` TEXT NOT NULL, `evolutionChainId` INTEGER, `speciesId` INTEGER NOT NULL, `learnsetVersion` TEXT NOT NULL, `varietiesSerialized` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_user_meta` (`pokemonId` INTEGER NOT NULL, `isFavorite` INTEGER NOT NULL, `personalNote` TEXT NOT NULL, `lastViewedAt` INTEGER NOT NULL, PRIMARY KEY(`pokemonId`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_user_meta_isFavorite` ON `pokemon_user_meta` (`isFavorite`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_user_meta_lastViewedAt` ON `pokemon_user_meta` (`lastViewedAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `evolution_chain_cache` (`chainId` INTEGER NOT NULL, `serializedTree` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`chainId`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `move_cache` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typeApiName` TEXT NOT NULL, `categoryApiName` TEXT NOT NULL, `power` INTEGER, `accuracy` INTEGER, `pp` INTEGER, `priority` INTEGER NOT NULL, `effectText` TEXT NOT NULL, `targetApiName` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, `ailmentApiName` TEXT NOT NULL, `ailmentChancePct` INTEGER NOT NULL, `inflictsConfusion` INTEGER NOT NULL, `flinchChancePct` INTEGER NOT NULL, `statChancePct` INTEGER NOT NULL, `statChangesSerialized` TEXT NOT NULL, `minHits` INTEGER NOT NULL, `maxHits` INTEGER NOT NULL, `drainPct` INTEGER NOT NULL, `healingPct` INTEGER NOT NULL, `critRate` INTEGER NOT NULL, `categoryMeta` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `move_index` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_move_index_displayName` ON `move_index` (`displayName`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ability_index` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ability_index_displayName` ON `ability_index` (`displayName`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ability_cache` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `shortEffect` TEXT NOT NULL, `fullEffect` TEXT NOT NULL, `generation` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `teams` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `notes` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `folder` TEXT NOT NULL, `tagsCsv` TEXT NOT NULL, `isFavorite` INTEGER NOT NULL, `wins` INTEGER NOT NULL, `losses` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `team_members` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `teamId` INTEGER NOT NULL, `pokemonId` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `speciesName` TEXT NOT NULL, `nickname` TEXT NOT NULL, `level` INTEGER NOT NULL, `natureName` TEXT NOT NULL, `ability` TEXT NOT NULL, `heldItem` TEXT NOT NULL, `teraTypeApi` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `baseStatsCsv` TEXT NOT NULL, `ivsCsv` TEXT NOT NULL, `evsCsv` TEXT NOT NULL, `movesCsv` TEXT NOT NULL, `currentHp` INTEGER NOT NULL, `slotOrder` INTEGER NOT NULL, `gender` TEXT NOT NULL, `isShiny` INTEGER NOT NULL, `formId` INTEGER NOT NULL, `statPointsCsv` TEXT NOT NULL, FOREIGN KEY(`teamId`) REFERENCES `teams`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_team_members_teamId` ON `team_members` (`teamId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_team_members_teamId_slotOrder_id` ON `team_members` (`teamId`, `slotOrder`, `id`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `battle_replays` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `format` TEXT NOT NULL, `sideALabel` TEXT NOT NULL, `sideBLabel` TEXT NOT NULL, `winnerLabel` TEXT NOT NULL, `turnCount` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `eventsSerialized` TEXT NOT NULL, `seed` INTEGER NOT NULL, `ruleset` TEXT NOT NULL, `initialSnapshotJson` TEXT NOT NULL, `actionsJson` TEXT NOT NULL)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_battle_replays_createdAt` ON `battle_replays` (`createdAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `battle_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `timestamp` INTEGER NOT NULL, `summary` TEXT NOT NULL, `detail` TEXT NOT NULL, `effectiveness` REAL NOT NULL, `wasCrit` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ttrpg_worlds` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `seed` INTEGER NOT NULL, `sizePresetName` TEXT NOT NULL, `allowedGensCsv` TEXT NOT NULL, `linksSerialized` TEXT NOT NULL, `gmNotes` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `generatorVersion` INTEGER NOT NULL DEFAULT 2, `planetSettingsJson` TEXT NOT NULL DEFAULT '', `regionIdMapBlob` BLOB DEFAULT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_worlds_updatedAt` ON `ttrpg_worlds` (`updatedAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ttrpg_regions` (`id` TEXT NOT NULL, `worldId` TEXT NOT NULL, `orderIndex` INTEGER NOT NULL, `name` TEXT NOT NULL, `seed` INTEGER NOT NULL, `width` INTEGER NOT NULL, `height` INTEGER NOT NULL, `climateName` TEXT NOT NULL, `minLevel` INTEGER NOT NULL, `maxLevel` INTEGER NOT NULL, `atlasX` REAL NOT NULL, `atlasY` REAL NOT NULL, `biomesEncoded` TEXT NOT NULL, `elevationsEncoded` TEXT NOT NULL, `riversEncoded` TEXT NOT NULL, `roadsEncoded` TEXT NOT NULL, `namingCultureName` TEXT NOT NULL, `silhouetteName` TEXT NOT NULL, `routeLabelsSerialized` TEXT NOT NULL, `fogEncoded` TEXT NOT NULL, `partyX` INTEGER NOT NULL, `partyY` INTEGER NOT NULL, `tierName` TEXT NOT NULL DEFAULT 'CONTINENT', `areaWeight` REAL NOT NULL DEFAULT 0.0, `anchorLat` REAL NOT NULL DEFAULT 0.0, `anchorLon` REAL NOT NULL DEFAULT 0.0, `colorArgb` INTEGER NOT NULL DEFAULT 0, `fogBitsetBlob` BLOB DEFAULT NULL, `isArchipelago` INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(`id`), FOREIGN KEY(`worldId`) REFERENCES `ttrpg_worlds`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_regions_worldId` ON `ttrpg_regions` (`worldId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_regions_worldId_orderIndex` ON `ttrpg_regions` (`worldId`, `orderIndex`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ttrpg_pins` (`id` TEXT NOT NULL, `regionId` TEXT NOT NULL, `tileX` INTEGER NOT NULL, `tileY` INTEGER NOT NULL, `categoryName` TEXT NOT NULL, `title` TEXT NOT NULL, `specialtyTypeApi` TEXT NOT NULL, `recommendedLevel` INTEGER NOT NULL, `linkedPokemonIdsCsv` TEXT NOT NULL, `note` TEXT NOT NULL, `discovered` INTEGER NOT NULL, `dossierJson` TEXT NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`regionId`) REFERENCES `ttrpg_regions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_pins_regionId` ON `ttrpg_pins` (`regionId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_pins_categoryName` ON `ttrpg_pins` (`categoryName`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pc_box_entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `pokemonId` INTEGER NOT NULL, `speciesName` TEXT NOT NULL, `nickname` TEXT NOT NULL, `level` INTEGER NOT NULL, `isShiny` INTEGER NOT NULL, `ballName` TEXT NOT NULL, `caughtLocation` TEXT NOT NULL, `boxName` TEXT NOT NULL, `loyalty` INTEGER NOT NULL, `notes` TEXT NOT NULL, `caughtAt` INTEGER NOT NULL)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pc_box_entries_boxName` ON `pc_box_entries` (`boxName`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pc_box_entries_pokemonId` ON `pc_box_entries` (`pokemonId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pc_box_entries_boxName_caughtAt` ON `pc_box_entries` (`boxName`, `caughtAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `trainer_profile` (`id` INTEGER NOT NULL, `name` TEXT NOT NULL, `pokeDollars` INTEGER NOT NULL, `earnedBadgesCsv` TEXT NOT NULL, `bagSerialized` TEXT NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `expedition_log` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `worldId` TEXT NOT NULL, `regionName` TEXT NOT NULL, `dayNumber` INTEGER NOT NULL, `seasonName` TEXT NOT NULL, `categoryName` TEXT NOT NULL, `title` TEXT NOT NULL, `body` TEXT NOT NULL, `tileX` INTEGER NOT NULL, `tileY` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_expedition_log_createdAt` ON `expedition_log` (`createdAt`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_expedition_log_worldId` ON `expedition_log` (`worldId`)")
                        db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS `dex_search_fts` USING FTS4(`docKey` TEXT NOT NULL, `category` TEXT NOT NULL, `title` TEXT NOT NULL, `subtitle` TEXT NOT NULL)")

                        db.execSQL("INSERT INTO pokemon_user_meta (pokemonId, isFavorite, personalNote, lastViewedAt) VALUES (445, 1, 'Ace', 1234)")
                        db.execSQL("INSERT INTO trainer_profile (id, name, pokeDollars, earnedBadgesCsv, bagSerialized) VALUES (1, 'Dawn', 9500, 'b1,b2', '')")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        helper.writableDatabase.close()

        val db = Room.databaseBuilder(context, DexDatabase::class.java, dbName)
            .addMigrations(DexDatabase.MIGRATION_10_11, DexDatabase.MIGRATION_11_12, DexDatabase.MIGRATION_12_13, DexDatabase.MIGRATION_13_14)
            .allowMainThreadQueries()
            .build()

        val idxNames = mutableSetOf<String>()
        db.openHelper.readableDatabase.query("SELECT name FROM sqlite_master WHERE type = 'index'").use { c ->
            while (c.moveToNext()) idxNames.add(c.getString(0))
        }
        assertTrue("Missing dexStatus index", "index_pokemon_user_meta_dexStatus" in idxNames)
        assertTrue("Missing badge_case_entries earned index", "index_badge_case_entries_earned" in idxNames)
        assertTrue("Missing pokemon_index (isCached, bst) index", "index_pokemon_index_isCached_bst" in idxNames)
        assertTrue("Missing detail evolutionChainId index", "index_pokemon_detail_cache_evolutionChainId" in idxNames)
        assertTrue("Missing move_cache (type, category) index", "index_move_cache_typeApiName_categoryApiName" in idxNames)
        assertTrue("Missing ttrpg_pins (regionId, categoryName) index", "index_ttrpg_pins_regionId_categoryName" in idxNames)
        assertTrue("Missing ttrpg_pins (regionId, discovered) index", "index_ttrpg_pins_regionId_discovered" in idxNames)

        val meta = db.dexDao().getUserMeta(445)
        assertEquals("Ace", meta?.personalNote)
        assertEquals("UNSEEN", meta?.dexStatus)
        assertEquals(0L, meta?.caughtAt)

        db.openHelper.readableDatabase.query(
            "SELECT name, pokeDollars, earnedBadgesCsv, trainerIdCode, title, badgeChimeEnabled FROM trainer_profile WHERE id = 1"
        ).use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("Dawn", c.getString(0))
            assertEquals(9500, c.getInt(1))
            assertEquals("b1,b2", c.getString(2))
            assertEquals(40712, c.getInt(3))
            assertEquals("Ace Trainer", c.getString(4))
            assertEquals(1, c.getInt(5))
        }

        db.dexDao().upsertBadgeEntry(
            com.example.data.local.BadgeCaseEntity(
                badgeId = "b_test",
                title = "Coal Badge",
                typeApi = "rock",
                leaderName = "Roark",
                regionName = "Sinnoh",
                earned = true,
                earnedAt = 999L,
                polishLevel = 2
            )
        )
        db.openHelper.readableDatabase.query("SELECT title, polishLevel FROM badge_case_entries WHERE badgeId = 'b_test'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("Coal Badge", c.getString(0))
            assertEquals(2, c.getInt(1))
        }

        db.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun migration11To12_createsGmTablesAndIndexes(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_migration_11_12.db"
        context.deleteDatabase(dbName)

        // Start from a fresh v11 schema by copying current schema tables via callback
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(11) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        // Start from exact verified v10 schema, then run MIGRATION_10_11 to reach exact v11
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_index` (`id` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `isCached` INTEGER NOT NULL, `bst` INTEGER NOT NULL, `baseHp` INTEGER NOT NULL, `baseAtk` INTEGER NOT NULL, `baseDef` INTEGER NOT NULL, `baseSpa` INTEGER NOT NULL, `baseSpd` INTEGER NOT NULL, `baseSpe` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_displayName` ON `pokemon_index` (`displayName`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_apiName` ON `pokemon_index` (`apiName`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_bst` ON `pokemon_index` (`bst`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_baseSpe` ON `pokemon_index` (`baseSpe`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_isCached` ON `pokemon_index` (`isCached`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_detail_cache` (`id` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `baseHp` INTEGER NOT NULL, `baseAtk` INTEGER NOT NULL, `baseDef` INTEGER NOT NULL, `baseSpa` INTEGER NOT NULL, `baseSpd` INTEGER NOT NULL, `baseSpe` INTEGER NOT NULL, `heightDecimeters` INTEGER NOT NULL, `weightHectograms` INTEGER NOT NULL, `baseExperience` INTEGER NOT NULL, `abilitiesSerialized` TEXT NOT NULL, `movesSerialized` TEXT NOT NULL, `genus` TEXT NOT NULL, `flavorText` TEXT NOT NULL, `evolutionChainId` INTEGER, `speciesId` INTEGER NOT NULL, `learnsetVersion` TEXT NOT NULL, `varietiesSerialized` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_user_meta` (`pokemonId` INTEGER NOT NULL, `isFavorite` INTEGER NOT NULL, `personalNote` TEXT NOT NULL, `lastViewedAt` INTEGER NOT NULL, PRIMARY KEY(`pokemonId`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_user_meta_isFavorite` ON `pokemon_user_meta` (`isFavorite`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_user_meta_lastViewedAt` ON `pokemon_user_meta` (`lastViewedAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `evolution_chain_cache` (`chainId` INTEGER NOT NULL, `serializedTree` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`chainId`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `move_cache` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typeApiName` TEXT NOT NULL, `categoryApiName` TEXT NOT NULL, `power` INTEGER, `accuracy` INTEGER, `pp` INTEGER, `priority` INTEGER NOT NULL, `effectText` TEXT NOT NULL, `targetApiName` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, `ailmentApiName` TEXT NOT NULL, `ailmentChancePct` INTEGER NOT NULL, `inflictsConfusion` INTEGER NOT NULL, `flinchChancePct` INTEGER NOT NULL, `statChancePct` INTEGER NOT NULL, `statChangesSerialized` TEXT NOT NULL, `minHits` INTEGER NOT NULL, `maxHits` INTEGER NOT NULL, `drainPct` INTEGER NOT NULL, `healingPct` INTEGER NOT NULL, `critRate` INTEGER NOT NULL, `categoryMeta` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `move_index` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_move_index_displayName` ON `move_index` (`displayName`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ability_index` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ability_index_displayName` ON `ability_index` (`displayName`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ability_cache` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `shortEffect` TEXT NOT NULL, `fullEffect` TEXT NOT NULL, `generation` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `teams` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `notes` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `folder` TEXT NOT NULL, `tagsCsv` TEXT NOT NULL, `isFavorite` INTEGER NOT NULL, `wins` INTEGER NOT NULL, `losses` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `team_members` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `teamId` INTEGER NOT NULL, `pokemonId` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `speciesName` TEXT NOT NULL, `nickname` TEXT NOT NULL, `level` INTEGER NOT NULL, `natureName` TEXT NOT NULL, `ability` TEXT NOT NULL, `heldItem` TEXT NOT NULL, `teraTypeApi` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `baseStatsCsv` TEXT NOT NULL, `ivsCsv` TEXT NOT NULL, `evsCsv` TEXT NOT NULL, `movesCsv` TEXT NOT NULL, `currentHp` INTEGER NOT NULL, `slotOrder` INTEGER NOT NULL, `gender` TEXT NOT NULL, `isShiny` INTEGER NOT NULL, `formId` INTEGER NOT NULL, `statPointsCsv` TEXT NOT NULL, FOREIGN KEY(`teamId`) REFERENCES `teams`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_team_members_teamId` ON `team_members` (`teamId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_team_members_teamId_slotOrder_id` ON `team_members` (`teamId`, `slotOrder`, `id`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `battle_replays` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `format` TEXT NOT NULL, `sideALabel` TEXT NOT NULL, `sideBLabel` TEXT NOT NULL, `winnerLabel` TEXT NOT NULL, `turnCount` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `eventsSerialized` TEXT NOT NULL, `seed` INTEGER NOT NULL, `ruleset` TEXT NOT NULL, `initialSnapshotJson` TEXT NOT NULL, `actionsJson` TEXT NOT NULL)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_battle_replays_createdAt` ON `battle_replays` (`createdAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `battle_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `timestamp` INTEGER NOT NULL, `summary` TEXT NOT NULL, `detail` TEXT NOT NULL, `effectiveness` REAL NOT NULL, `wasCrit` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ttrpg_worlds` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `seed` INTEGER NOT NULL, `sizePresetName` TEXT NOT NULL, `allowedGensCsv` TEXT NOT NULL, `linksSerialized` TEXT NOT NULL, `gmNotes` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `generatorVersion` INTEGER NOT NULL DEFAULT 2, `planetSettingsJson` TEXT NOT NULL DEFAULT '', `regionIdMapBlob` BLOB DEFAULT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_worlds_updatedAt` ON `ttrpg_worlds` (`updatedAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ttrpg_regions` (`id` TEXT NOT NULL, `worldId` TEXT NOT NULL, `orderIndex` INTEGER NOT NULL, `name` TEXT NOT NULL, `seed` INTEGER NOT NULL, `width` INTEGER NOT NULL, `height` INTEGER NOT NULL, `climateName` TEXT NOT NULL, `minLevel` INTEGER NOT NULL, `maxLevel` INTEGER NOT NULL, `atlasX` REAL NOT NULL, `atlasY` REAL NOT NULL, `biomesEncoded` TEXT NOT NULL, `elevationsEncoded` TEXT NOT NULL, `riversEncoded` TEXT NOT NULL, `roadsEncoded` TEXT NOT NULL, `namingCultureName` TEXT NOT NULL, `silhouetteName` TEXT NOT NULL, `routeLabelsSerialized` TEXT NOT NULL, `fogEncoded` TEXT NOT NULL, `partyX` INTEGER NOT NULL, `partyY` INTEGER NOT NULL, `tierName` TEXT NOT NULL DEFAULT 'CONTINENT', `areaWeight` REAL NOT NULL DEFAULT 0.0, `anchorLat` REAL NOT NULL DEFAULT 0.0, `anchorLon` REAL NOT NULL DEFAULT 0.0, `colorArgb` INTEGER NOT NULL DEFAULT 0, `fogBitsetBlob` BLOB DEFAULT NULL, `isArchipelago` INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(`id`), FOREIGN KEY(`worldId`) REFERENCES `ttrpg_worlds`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_regions_worldId` ON `ttrpg_regions` (`worldId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_regions_worldId_orderIndex` ON `ttrpg_regions` (`worldId`, `orderIndex`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ttrpg_pins` (`id` TEXT NOT NULL, `regionId` TEXT NOT NULL, `tileX` INTEGER NOT NULL, `tileY` INTEGER NOT NULL, `categoryName` TEXT NOT NULL, `title` TEXT NOT NULL, `specialtyTypeApi` TEXT NOT NULL, `recommendedLevel` INTEGER NOT NULL, `linkedPokemonIdsCsv` TEXT NOT NULL, `note` TEXT NOT NULL, `discovered` INTEGER NOT NULL, `dossierJson` TEXT NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`regionId`) REFERENCES `ttrpg_regions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_pins_regionId` ON `ttrpg_pins` (`regionId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_pins_categoryName` ON `ttrpg_pins` (`categoryName`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pc_box_entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `pokemonId` INTEGER NOT NULL, `speciesName` TEXT NOT NULL, `nickname` TEXT NOT NULL, `level` INTEGER NOT NULL, `isShiny` INTEGER NOT NULL, `ballName` TEXT NOT NULL, `caughtLocation` TEXT NOT NULL, `boxName` TEXT NOT NULL, `loyalty` INTEGER NOT NULL, `notes` TEXT NOT NULL, `caughtAt` INTEGER NOT NULL)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pc_box_entries_boxName` ON `pc_box_entries` (`boxName`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pc_box_entries_pokemonId` ON `pc_box_entries` (`pokemonId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pc_box_entries_boxName_caughtAt` ON `pc_box_entries` (`boxName`, `caughtAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `trainer_profile` (`id` INTEGER NOT NULL, `name` TEXT NOT NULL, `pokeDollars` INTEGER NOT NULL, `earnedBadgesCsv` TEXT NOT NULL, `bagSerialized` TEXT NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `expedition_log` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `worldId` TEXT NOT NULL, `regionName` TEXT NOT NULL, `dayNumber` INTEGER NOT NULL, `seasonName` TEXT NOT NULL, `categoryName` TEXT NOT NULL, `title` TEXT NOT NULL, `body` TEXT NOT NULL, `tileX` INTEGER NOT NULL, `tileY` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_expedition_log_createdAt` ON `expedition_log` (`createdAt`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_expedition_log_worldId` ON `expedition_log` (`worldId`)")
                        db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS `dex_search_fts` USING FTS4(`docKey` TEXT NOT NULL, `category` TEXT NOT NULL, `title` TEXT NOT NULL, `subtitle` TEXT NOT NULL)")
                        DexDatabase.MIGRATION_10_11.migrate(db)
                        db.execSQL("INSERT INTO trainer_profile (id, name, pokeDollars, earnedBadgesCsv, bagSerialized) VALUES (1, 'Lucas', 5000, 'b1', '')")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        helper.writableDatabase.close()

        val db = Room.databaseBuilder(context, DexDatabase::class.java, dbName)
            .addMigrations(DexDatabase.MIGRATION_11_12, DexDatabase.MIGRATION_12_13, DexDatabase.MIGRATION_13_14)
            .allowMainThreadQueries()
            .build()

        val dao = db.dexDao()
        dao.upsertGmEncounterCard(
            com.example.data.local.GmEncounterCardEntity(
                id = "gm_test_1",
                title = "Route 214 Ambush",
                categoryName = "TRAINER",
                regionName = "Sinnoh",
                biomeTag = "Hills",
                weatherTag = "Clear",
                targetLevel = 28,
                crScore = 4,
                notes = "Starts in sand",
                lootText = "Revive",
                teamJson = "[]",
                updatedAt = 100L
            )
        )
        dao.upsertInitiativeEntry(
            com.example.data.local.InitiativeEntryEntity(
                name = "Garchomp",
                pokemonId = 445,
                level = 50,
                baseSpeed = 102,
                rawSpeed = 169,
                currentHp = 183,
                maxHp = 183,
                statusCode = "OK",
                isActiveTurn = true,
                sortOrder = 0
            )
        )

        assertEquals(1, dao.countGmEncounterCards())
        assertEquals(1, dao.countInitiativeEntries())
        db.openHelper.readableDatabase.query("SELECT name FROM trainer_profile WHERE id = 1").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("Lucas", c.getString(0))
        }

        db.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun migration12To13_createsNuzlockeShinyLeagueTablesAndIndexes(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_migration_12_13.db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(12) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_index` (`id` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `isCached` INTEGER NOT NULL, `bst` INTEGER NOT NULL, `baseHp` INTEGER NOT NULL, `baseAtk` INTEGER NOT NULL, `baseDef` INTEGER NOT NULL, `baseSpa` INTEGER NOT NULL, `baseSpd` INTEGER NOT NULL, `baseSpe` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_displayName` ON `pokemon_index` (`displayName`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_apiName` ON `pokemon_index` (`apiName`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_bst` ON `pokemon_index` (`bst`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_baseSpe` ON `pokemon_index` (`baseSpe`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_isCached` ON `pokemon_index` (`isCached`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_detail_cache` (`id` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `baseHp` INTEGER NOT NULL, `baseAtk` INTEGER NOT NULL, `baseDef` INTEGER NOT NULL, `baseSpa` INTEGER NOT NULL, `baseSpd` INTEGER NOT NULL, `baseSpe` INTEGER NOT NULL, `heightDecimeters` INTEGER NOT NULL, `weightHectograms` INTEGER NOT NULL, `baseExperience` INTEGER NOT NULL, `abilitiesSerialized` TEXT NOT NULL, `movesSerialized` TEXT NOT NULL, `genus` TEXT NOT NULL, `flavorText` TEXT NOT NULL, `evolutionChainId` INTEGER, `speciesId` INTEGER NOT NULL, `learnsetVersion` TEXT NOT NULL, `varietiesSerialized` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_user_meta` (`pokemonId` INTEGER NOT NULL, `isFavorite` INTEGER NOT NULL, `personalNote` TEXT NOT NULL, `lastViewedAt` INTEGER NOT NULL, PRIMARY KEY(`pokemonId`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_user_meta_isFavorite` ON `pokemon_user_meta` (`isFavorite`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_user_meta_lastViewedAt` ON `pokemon_user_meta` (`lastViewedAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `evolution_chain_cache` (`chainId` INTEGER NOT NULL, `serializedTree` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`chainId`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `move_cache` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typeApiName` TEXT NOT NULL, `categoryApiName` TEXT NOT NULL, `power` INTEGER, `accuracy` INTEGER, `pp` INTEGER, `priority` INTEGER NOT NULL, `effectText` TEXT NOT NULL, `targetApiName` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, `ailmentApiName` TEXT NOT NULL, `ailmentChancePct` INTEGER NOT NULL, `inflictsConfusion` INTEGER NOT NULL, `flinchChancePct` INTEGER NOT NULL, `statChancePct` INTEGER NOT NULL, `statChangesSerialized` TEXT NOT NULL, `minHits` INTEGER NOT NULL, `maxHits` INTEGER NOT NULL, `drainPct` INTEGER NOT NULL, `healingPct` INTEGER NOT NULL, `critRate` INTEGER NOT NULL, `categoryMeta` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `move_index` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_move_index_displayName` ON `move_index` (`displayName`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ability_index` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ability_index_displayName` ON `ability_index` (`displayName`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ability_cache` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `shortEffect` TEXT NOT NULL, `fullEffect` TEXT NOT NULL, `generation` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `teams` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `notes` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `folder` TEXT NOT NULL, `tagsCsv` TEXT NOT NULL, `isFavorite` INTEGER NOT NULL, `wins` INTEGER NOT NULL, `losses` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `team_members` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `teamId` INTEGER NOT NULL, `pokemonId` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `speciesName` TEXT NOT NULL, `nickname` TEXT NOT NULL, `level` INTEGER NOT NULL, `natureName` TEXT NOT NULL, `ability` TEXT NOT NULL, `heldItem` TEXT NOT NULL, `teraTypeApi` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `baseStatsCsv` TEXT NOT NULL, `ivsCsv` TEXT NOT NULL, `evsCsv` TEXT NOT NULL, `movesCsv` TEXT NOT NULL, `currentHp` INTEGER NOT NULL, `slotOrder` INTEGER NOT NULL, `gender` TEXT NOT NULL, `isShiny` INTEGER NOT NULL, `formId` INTEGER NOT NULL, `statPointsCsv` TEXT NOT NULL, FOREIGN KEY(`teamId`) REFERENCES `teams`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_team_members_teamId` ON `team_members` (`teamId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_team_members_teamId_slotOrder_id` ON `team_members` (`teamId`, `slotOrder`, `id`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `battle_replays` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `format` TEXT NOT NULL, `sideALabel` TEXT NOT NULL, `sideBLabel` TEXT NOT NULL, `winnerLabel` TEXT NOT NULL, `turnCount` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `eventsSerialized` TEXT NOT NULL, `seed` INTEGER NOT NULL, `ruleset` TEXT NOT NULL, `initialSnapshotJson` TEXT NOT NULL, `actionsJson` TEXT NOT NULL)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_battle_replays_createdAt` ON `battle_replays` (`createdAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `battle_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `timestamp` INTEGER NOT NULL, `summary` TEXT NOT NULL, `detail` TEXT NOT NULL, `effectiveness` REAL NOT NULL, `wasCrit` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ttrpg_worlds` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `seed` INTEGER NOT NULL, `sizePresetName` TEXT NOT NULL, `allowedGensCsv` TEXT NOT NULL, `linksSerialized` TEXT NOT NULL, `gmNotes` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `generatorVersion` INTEGER NOT NULL DEFAULT 2, `planetSettingsJson` TEXT NOT NULL DEFAULT '', `regionIdMapBlob` BLOB DEFAULT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_worlds_updatedAt` ON `ttrpg_worlds` (`updatedAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ttrpg_regions` (`id` TEXT NOT NULL, `worldId` TEXT NOT NULL, `orderIndex` INTEGER NOT NULL, `name` TEXT NOT NULL, `seed` INTEGER NOT NULL, `width` INTEGER NOT NULL, `height` INTEGER NOT NULL, `climateName` TEXT NOT NULL, `minLevel` INTEGER NOT NULL, `maxLevel` INTEGER NOT NULL, `atlasX` REAL NOT NULL, `atlasY` REAL NOT NULL, `biomesEncoded` TEXT NOT NULL, `elevationsEncoded` TEXT NOT NULL, `riversEncoded` TEXT NOT NULL, `roadsEncoded` TEXT NOT NULL, `namingCultureName` TEXT NOT NULL, `silhouetteName` TEXT NOT NULL, `routeLabelsSerialized` TEXT NOT NULL, `fogEncoded` TEXT NOT NULL, `partyX` INTEGER NOT NULL, `partyY` INTEGER NOT NULL, `tierName` TEXT NOT NULL DEFAULT 'CONTINENT', `areaWeight` REAL NOT NULL DEFAULT 0.0, `anchorLat` REAL NOT NULL DEFAULT 0.0, `anchorLon` REAL NOT NULL DEFAULT 0.0, `colorArgb` INTEGER NOT NULL DEFAULT 0, `fogBitsetBlob` BLOB DEFAULT NULL, `isArchipelago` INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(`id`), FOREIGN KEY(`worldId`) REFERENCES `ttrpg_worlds`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_regions_worldId` ON `ttrpg_regions` (`worldId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_regions_worldId_orderIndex` ON `ttrpg_regions` (`worldId`, `orderIndex`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ttrpg_pins` (`id` TEXT NOT NULL, `regionId` TEXT NOT NULL, `tileX` INTEGER NOT NULL, `tileY` INTEGER NOT NULL, `categoryName` TEXT NOT NULL, `title` TEXT NOT NULL, `specialtyTypeApi` TEXT NOT NULL, `recommendedLevel` INTEGER NOT NULL, `linkedPokemonIdsCsv` TEXT NOT NULL, `note` TEXT NOT NULL, `discovered` INTEGER NOT NULL, `dossierJson` TEXT NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`regionId`) REFERENCES `ttrpg_regions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_pins_regionId` ON `ttrpg_pins` (`regionId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_pins_categoryName` ON `ttrpg_pins` (`categoryName`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pc_box_entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `pokemonId` INTEGER NOT NULL, `speciesName` TEXT NOT NULL, `nickname` TEXT NOT NULL, `level` INTEGER NOT NULL, `isShiny` INTEGER NOT NULL, `ballName` TEXT NOT NULL, `caughtLocation` TEXT NOT NULL, `boxName` TEXT NOT NULL, `loyalty` INTEGER NOT NULL, `notes` TEXT NOT NULL, `caughtAt` INTEGER NOT NULL)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pc_box_entries_boxName` ON `pc_box_entries` (`boxName`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pc_box_entries_pokemonId` ON `pc_box_entries` (`pokemonId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pc_box_entries_boxName_caughtAt` ON `pc_box_entries` (`boxName`, `caughtAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `trainer_profile` (`id` INTEGER NOT NULL, `name` TEXT NOT NULL, `pokeDollars` INTEGER NOT NULL, `earnedBadgesCsv` TEXT NOT NULL, `bagSerialized` TEXT NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `expedition_log` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `worldId` TEXT NOT NULL, `regionName` TEXT NOT NULL, `dayNumber` INTEGER NOT NULL, `seasonName` TEXT NOT NULL, `categoryName` TEXT NOT NULL, `title` TEXT NOT NULL, `body` TEXT NOT NULL, `tileX` INTEGER NOT NULL, `tileY` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_expedition_log_createdAt` ON `expedition_log` (`createdAt`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_expedition_log_worldId` ON `expedition_log` (`worldId`)")
                        db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS `dex_search_fts` USING FTS4(`docKey` TEXT NOT NULL, `category` TEXT NOT NULL, `title` TEXT NOT NULL, `subtitle` TEXT NOT NULL)")
                        DexDatabase.MIGRATION_10_11.migrate(db)
                        DexDatabase.MIGRATION_11_12.migrate(db)
                        db.execSQL("INSERT INTO trainer_profile (id, name, pokeDollars, earnedBadgesCsv, bagSerialized) VALUES (1, 'Dawn', 8500, 'b1,b2', '')")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        helper.writableDatabase.close()

        val db = Room.databaseBuilder(context, DexDatabase::class.java, dbName)
            .addMigrations(DexDatabase.MIGRATION_12_13, DexDatabase.MIGRATION_13_14)
            .allowMainThreadQueries()
            .build()

        val dao = db.dexDao()
        dao.upsertNuzlockeRun(
            com.example.data.local.NuzlockeRunEntity(
                id = "run_1",
                name = "Sinnoh HC",
                regionId = "r1",
                regionName = "Sinnoh",
                duplicateClause = true,
                setMode = true,
                hardcoreLevelCap = true,
                levelCap = 14,
                status = "ACTIVE",
                createdAt = 1L,
                updatedAt = 1L
            )
        )
        dao.upsertNuzlockeEncounter(
            com.example.data.local.NuzlockeEncounterEntity(
                runId = "run_1",
                routeKey = "route_201",
                routeLabel = "Route 201",
                pokemonId = 396,
                speciesName = "Starly",
                nickname = "Jet",
                status = "ALIVE",
                caughtLevel = 3,
                notes = "",
                causeOfDefeat = "",
                updatedAt = 2L
            )
        )
        dao.upsertShinyHunt(
            com.example.data.local.ShinyHuntEntity(
                pokemonId = 133,
                speciesName = "Eevee",
                method = "MASUDA",
                currentCount = 42,
                charmActive = true,
                status = "ACTIVE",
                notes = "",
                startedAt = 3L,
                caughtAt = 0L
            )
        )
        dao.upsertGymLeagueNode(
            com.example.data.local.GymLeagueNodeEntity(
                id = "lg_0",
                regionKey = "default",
                orderIndex = 0,
                tier = "GYM",
                title = "Boulder Badge",
                leaderName = "Brock",
                specialtyTypeApi = "rock",
                levelCap = 14,
                teamJson = "[]",
                wins = 0,
                losses = 0,
                cleared = false,
                clearedAt = 0L
            )
        )

        assertEquals(1, dao.countNuzlockeRuns())
        assertEquals(1, dao.countNuzlockeEncounters())
        assertEquals(1, dao.countShinyHunts())
        assertEquals(1, dao.countGymLeagueNodes())
        db.openHelper.readableDatabase.query("SELECT name FROM trainer_profile WHERE id = 1").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("Dawn", c.getString(0))
        }

        db.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun migration13To14_createsChronicleFactionsDungeonAndPainterTables(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "test_migration_13_14.db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(13) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_index` (`id` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `isCached` INTEGER NOT NULL, `bst` INTEGER NOT NULL, `baseHp` INTEGER NOT NULL, `baseAtk` INTEGER NOT NULL, `baseDef` INTEGER NOT NULL, `baseSpa` INTEGER NOT NULL, `baseSpd` INTEGER NOT NULL, `baseSpe` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_displayName` ON `pokemon_index` (`displayName`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_apiName` ON `pokemon_index` (`apiName`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_bst` ON `pokemon_index` (`bst`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_baseSpe` ON `pokemon_index` (`baseSpe`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_index_isCached` ON `pokemon_index` (`isCached`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_detail_cache` (`id` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `baseHp` INTEGER NOT NULL, `baseAtk` INTEGER NOT NULL, `baseDef` INTEGER NOT NULL, `baseSpa` INTEGER NOT NULL, `baseSpd` INTEGER NOT NULL, `baseSpe` INTEGER NOT NULL, `heightDecimeters` INTEGER NOT NULL, `weightHectograms` INTEGER NOT NULL, `baseExperience` INTEGER NOT NULL, `abilitiesSerialized` TEXT NOT NULL, `movesSerialized` TEXT NOT NULL, `genus` TEXT NOT NULL, `flavorText` TEXT NOT NULL, `evolutionChainId` INTEGER, `speciesId` INTEGER NOT NULL, `learnsetVersion` TEXT NOT NULL, `varietiesSerialized` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pokemon_user_meta` (`pokemonId` INTEGER NOT NULL, `isFavorite` INTEGER NOT NULL, `personalNote` TEXT NOT NULL, `lastViewedAt` INTEGER NOT NULL, PRIMARY KEY(`pokemonId`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_user_meta_isFavorite` ON `pokemon_user_meta` (`isFavorite`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pokemon_user_meta_lastViewedAt` ON `pokemon_user_meta` (`lastViewedAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `evolution_chain_cache` (`chainId` INTEGER NOT NULL, `serializedTree` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`chainId`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `move_cache` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `typeApiName` TEXT NOT NULL, `categoryApiName` TEXT NOT NULL, `power` INTEGER, `accuracy` INTEGER, `pp` INTEGER, `priority` INTEGER NOT NULL, `effectText` TEXT NOT NULL, `targetApiName` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, `ailmentApiName` TEXT NOT NULL, `ailmentChancePct` INTEGER NOT NULL, `inflictsConfusion` INTEGER NOT NULL, `flinchChancePct` INTEGER NOT NULL, `statChancePct` INTEGER NOT NULL, `statChangesSerialized` TEXT NOT NULL, `minHits` INTEGER NOT NULL, `maxHits` INTEGER NOT NULL, `drainPct` INTEGER NOT NULL, `healingPct` INTEGER NOT NULL, `critRate` INTEGER NOT NULL, `categoryMeta` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `move_index` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_move_index_displayName` ON `move_index` (`displayName`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ability_index` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ability_index_displayName` ON `ability_index` (`displayName`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ability_cache` (`apiName` TEXT NOT NULL, `displayName` TEXT NOT NULL, `shortEffect` TEXT NOT NULL, `fullEffect` TEXT NOT NULL, `generation` TEXT NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`apiName`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `teams` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `notes` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, `folder` TEXT NOT NULL, `tagsCsv` TEXT NOT NULL, `isFavorite` INTEGER NOT NULL, `wins` INTEGER NOT NULL, `losses` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `team_members` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `teamId` INTEGER NOT NULL, `pokemonId` INTEGER NOT NULL, `apiName` TEXT NOT NULL, `speciesName` TEXT NOT NULL, `nickname` TEXT NOT NULL, `level` INTEGER NOT NULL, `natureName` TEXT NOT NULL, `ability` TEXT NOT NULL, `heldItem` TEXT NOT NULL, `teraTypeApi` TEXT NOT NULL, `typesCsv` TEXT NOT NULL, `baseStatsCsv` TEXT NOT NULL, `ivsCsv` TEXT NOT NULL, `evsCsv` TEXT NOT NULL, `movesCsv` TEXT NOT NULL, `currentHp` INTEGER NOT NULL, `slotOrder` INTEGER NOT NULL, `gender` TEXT NOT NULL, `isShiny` INTEGER NOT NULL, `formId` INTEGER NOT NULL, `statPointsCsv` TEXT NOT NULL, FOREIGN KEY(`teamId`) REFERENCES `teams`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_team_members_teamId` ON `team_members` (`teamId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_team_members_teamId_slotOrder_id` ON `team_members` (`teamId`, `slotOrder`, `id`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `battle_replays` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `format` TEXT NOT NULL, `sideALabel` TEXT NOT NULL, `sideBLabel` TEXT NOT NULL, `winnerLabel` TEXT NOT NULL, `turnCount` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `eventsSerialized` TEXT NOT NULL, `seed` INTEGER NOT NULL, `ruleset` TEXT NOT NULL, `initialSnapshotJson` TEXT NOT NULL, `actionsJson` TEXT NOT NULL)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_battle_replays_createdAt` ON `battle_replays` (`createdAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `battle_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `timestamp` INTEGER NOT NULL, `summary` TEXT NOT NULL, `detail` TEXT NOT NULL, `effectiveness` REAL NOT NULL, `wasCrit` INTEGER NOT NULL)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ttrpg_worlds` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `seed` INTEGER NOT NULL, `sizePresetName` TEXT NOT NULL, `allowedGensCsv` TEXT NOT NULL, `linksSerialized` TEXT NOT NULL, `gmNotes` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `generatorVersion` INTEGER NOT NULL DEFAULT 2, `planetSettingsJson` TEXT NOT NULL DEFAULT '', `regionIdMapBlob` BLOB DEFAULT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_worlds_updatedAt` ON `ttrpg_worlds` (`updatedAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ttrpg_regions` (`id` TEXT NOT NULL, `worldId` TEXT NOT NULL, `orderIndex` INTEGER NOT NULL, `name` TEXT NOT NULL, `seed` INTEGER NOT NULL, `width` INTEGER NOT NULL, `height` INTEGER NOT NULL, `climateName` TEXT NOT NULL, `minLevel` INTEGER NOT NULL, `maxLevel` INTEGER NOT NULL, `atlasX` REAL NOT NULL, `atlasY` REAL NOT NULL, `biomesEncoded` TEXT NOT NULL, `elevationsEncoded` TEXT NOT NULL, `riversEncoded` TEXT NOT NULL, `roadsEncoded` TEXT NOT NULL, `namingCultureName` TEXT NOT NULL, `silhouetteName` TEXT NOT NULL, `routeLabelsSerialized` TEXT NOT NULL, `fogEncoded` TEXT NOT NULL, `partyX` INTEGER NOT NULL, `partyY` INTEGER NOT NULL, `tierName` TEXT NOT NULL DEFAULT 'CONTINENT', `areaWeight` REAL NOT NULL DEFAULT 0.0, `anchorLat` REAL NOT NULL DEFAULT 0.0, `anchorLon` REAL NOT NULL DEFAULT 0.0, `colorArgb` INTEGER NOT NULL DEFAULT 0, `fogBitsetBlob` BLOB DEFAULT NULL, `isArchipelago` INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(`id`), FOREIGN KEY(`worldId`) REFERENCES `ttrpg_worlds`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_regions_worldId` ON `ttrpg_regions` (`worldId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_regions_worldId_orderIndex` ON `ttrpg_regions` (`worldId`, `orderIndex`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `ttrpg_pins` (`id` TEXT NOT NULL, `regionId` TEXT NOT NULL, `tileX` INTEGER NOT NULL, `tileY` INTEGER NOT NULL, `categoryName` TEXT NOT NULL, `title` TEXT NOT NULL, `specialtyTypeApi` TEXT NOT NULL, `recommendedLevel` INTEGER NOT NULL, `linkedPokemonIdsCsv` TEXT NOT NULL, `note` TEXT NOT NULL, `discovered` INTEGER NOT NULL, `dossierJson` TEXT NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`regionId`) REFERENCES `ttrpg_regions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_pins_regionId` ON `ttrpg_pins` (`regionId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ttrpg_pins_categoryName` ON `ttrpg_pins` (`categoryName`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `pc_box_entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `pokemonId` INTEGER NOT NULL, `speciesName` TEXT NOT NULL, `nickname` TEXT NOT NULL, `level` INTEGER NOT NULL, `isShiny` INTEGER NOT NULL, `ballName` TEXT NOT NULL, `caughtLocation` TEXT NOT NULL, `boxName` TEXT NOT NULL, `loyalty` INTEGER NOT NULL, `notes` TEXT NOT NULL, `caughtAt` INTEGER NOT NULL)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pc_box_entries_boxName` ON `pc_box_entries` (`boxName`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pc_box_entries_pokemonId` ON `pc_box_entries` (`pokemonId`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_pc_box_entries_boxName_caughtAt` ON `pc_box_entries` (`boxName`, `caughtAt`)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `trainer_profile` (`id` INTEGER NOT NULL, `name` TEXT NOT NULL, `pokeDollars` INTEGER NOT NULL, `earnedBadgesCsv` TEXT NOT NULL, `bagSerialized` TEXT NOT NULL, PRIMARY KEY(`id`))")
                        db.execSQL("CREATE TABLE IF NOT EXISTS `expedition_log` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `worldId` TEXT NOT NULL, `regionName` TEXT NOT NULL, `dayNumber` INTEGER NOT NULL, `seasonName` TEXT NOT NULL, `categoryName` TEXT NOT NULL, `title` TEXT NOT NULL, `body` TEXT NOT NULL, `tileX` INTEGER NOT NULL, `tileY` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_expedition_log_createdAt` ON `expedition_log` (`createdAt`)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_expedition_log_worldId` ON `expedition_log` (`worldId`)")
                        db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS `dex_search_fts` USING FTS4(`docKey` TEXT NOT NULL, `category` TEXT NOT NULL, `title` TEXT NOT NULL, `subtitle` TEXT NOT NULL)")
                        DexDatabase.MIGRATION_10_11.migrate(db)
                        DexDatabase.MIGRATION_11_12.migrate(db)
                        DexDatabase.MIGRATION_12_13.migrate(db)
                        db.execSQL("INSERT INTO trainer_profile (id, name, pokeDollars, earnedBadgesCsv, bagSerialized) VALUES (1, 'Lucas', 4200, 'b1', '')")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        helper.writableDatabase.close()

        val db = Room.databaseBuilder(context, DexDatabase::class.java, dbName)
            .addMigrations(DexDatabase.MIGRATION_13_14)
            .allowMainThreadQueries()
            .build()

        val dao = db.dexDao()
        dao.insertChronicleEntry(
            com.example.data.local.WorldChronicleEntity(
                worldId = "w1",
                regionId = "r1",
                worldDay = 5,
                kind = "GYM_CLEAR",
                title = "Cleared Oreburgh Gym"
            )
        )
        dao.upsertFaction(
            com.example.data.local.FactionStateEntity(
                id = "fac_1",
                worldId = "w1",
                name = "League Vanguard",
                colorArgb = 0xFF3D7AB8L
            )
        )
        dao.upsertDungeonProgress(
            com.example.data.local.DungeonProgressEntity(
                id = "r1:pin_d1",
                regionId = "r1",
                pinId = "pin_d1",
                floorIndex = 1,
                keysHeld = 2
            )
        )
        dao.upsertRegionPainterOverride(
            com.example.data.local.RegionPainterOverrideEntity(
                regionId = "r1",
                elevDeltaRle = "120:10",
                revision = 3
            )
        )

        assertEquals(1, dao.countWorldChronicle())
        assertEquals(1, dao.countFactions())
        assertEquals(1, dao.countDungeonProgress())
        assertEquals(1, dao.countRegionPainterOverrides())
        db.openHelper.readableDatabase.query("SELECT name FROM trainer_profile WHERE id = 1").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("Lucas", c.getString(0))
        }

        db.close()
        context.deleteDatabase(dbName)
    }
}

