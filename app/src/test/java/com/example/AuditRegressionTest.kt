package com.example

import androidx.compose.ui.graphics.Color
import com.example.domain.BackupCodec
import com.example.domain.BackupWalletSnapshot
import com.example.domain.BattleAction
import com.example.domain.BattleArenaState
import com.example.domain.BattleEffectsRegistry
import com.example.domain.BattleEngine
import com.example.domain.BattleFieldState
import com.example.domain.BattleFormat
import com.example.domain.BattleMoveSlot
import com.example.domain.BattleSideId
import com.example.domain.BattleSideState
import com.example.domain.BattleSlotId
import com.example.domain.BattleUnit
import com.example.domain.CalcExtensions
import com.example.domain.DungeonFloor
import com.example.domain.DungeonGenerator
import com.example.domain.DungeonTheme
import com.example.domain.DungeonTile
import com.example.domain.GameMasterState
import com.example.domain.GameMasterUnitOverride
import com.example.domain.SideHazards
import com.example.domain.HeldItem
import com.example.domain.MainlineMechanics
import com.example.domain.MajorStatus
import com.example.domain.MoveCategory
import com.example.domain.Nature
import com.example.domain.PokeType
import com.example.domain.ReplayCodec
import com.example.domain.SessionWalletSnapshot
import com.example.domain.StatsBlock
import com.example.domain.Terrain
import com.example.domain.Weather
import com.example.domain.WorldAtlasCodec
import com.example.ui.theme.LightDexColors
import com.example.ui.theme.ObsidianDarkDexColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.pow

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AuditRegressionTest {

    private fun relLum(c: Color): Double {
        fun ch(v: Float): Double {
            val d = v.toDouble()
            return if (d <= 0.03928) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * ch(c.red) + 0.7152 * ch(c.green) + 0.0722 * ch(c.blue)
    }

    private fun contrast(a: Color, b: Color): Double {
        val la = relLum(a)
        val lb = relLum(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    @Test
    fun allSemanticTokensPassWcagAaInLightAndDarkThemes() {
        listOf("Light" to LightDexColors, "Dark" to ObsidianDarkDexColors).forEach { (mode, p) ->
            val surfaces = listOf(p.bg, p.surface, p.panel, p.panelHigh, p.lcdWell)
            val inks = mapOf(
                "inkPrimary" to p.inkPrimary,
                "inkMuted" to p.inkMuted,
                "crimson" to p.crimson,
                "cyan" to p.cyan,
                "amber" to p.amber,
                "emerald" to p.emerald,
                "violet" to p.violet
            )
            inks.forEach { (name, ink) ->
                surfaces.forEachIndexed { idx, s ->
                    val ratio = contrast(ink, s)
                    assertTrue("$mode $name on surface[$idx] ratio=$ratio < 4.5", ratio >= 4.5)
                }
            }
            listOf(p.crimson, p.cyan, p.amber, p.emerald, p.violet).forEachIndexed { idx, accent ->
                val ratio = contrast(p.onAccent, accent)
                assertTrue("$mode onAccent on accent[$idx] ratio=$ratio < 4.5", ratio >= 4.5)
            }
        }
    }

    @Test
    fun gmInfiniteMoneyAllowsFreePurchasesAndGrantUpdatesBalance() {
        val start = SessionWalletSnapshot(pokeDollars = 100)
        val gmOn = SessionWalletSnapshot.setGmInfiniteMoney(start, true)
        assertEquals("∞", gmOn.formattedBalance)
        assertTrue(gmOn.canAfford(50_000))
        val afterBuy = SessionWalletSnapshot.spendAndAddItem(gmOn, "Ultra Ball", 1200)
        assertNotNull(afterBuy)
        assertEquals(100, afterBuy!!.pokeDollars)
        assertEquals(1, afterBuy.countOf("ultra_ball"))
        assertTrue(afterBuy.gmInfiniteMoney)

        val granted = SessionWalletSnapshot.earn(start, 5_000)
        assertEquals(5_100, granted.pokeDollars)
        val exact = SessionWalletSnapshot.setDollars(granted, 42_000)
        assertEquals(42_000, exact.pokeDollars)
    }

    @Test
    fun abilityMultipliersMatchMainlineRules() {
        // Ice Scales halves SPECIAL only and ignores crits
        assertEquals(0.5, BattleEffectsRegistry.abilityDefenseMultiplier("ice-scales", true, PokeType.FIRE, 1.0, false, MoveCategory.SPECIAL), 0.001)
        assertEquals(0.5, BattleEffectsRegistry.abilityDefenseMultiplier("ice-scales", true, PokeType.FIRE, 1.0, true, MoveCategory.SPECIAL), 0.001)
        assertEquals(1.0, BattleEffectsRegistry.abilityDefenseMultiplier("ice-scales", true, PokeType.FIGHTING, 1.0, false, MoveCategory.PHYSICAL), 0.001)

        // Sheer Force requires secondary effect
        assertEquals(1.0, BattleEffectsRegistry.abilityAttackMultiplier("sheer-force", 90, PokeType.WATER, MoveCategory.SPECIAL, false, false, hasSecondaryEffect = false), 0.001)
        assertEquals(1.3, BattleEffectsRegistry.abilityAttackMultiplier("sheer-force", 90, PokeType.WATER, MoveCategory.SPECIAL, false, false, hasSecondaryEffect = true), 0.001)

        // Iron Fist boosts punching moves by 1.2x
        assertEquals(1.2, BattleEffectsRegistry.abilityAttackMultiplier("iron-fist", 75, PokeType.ELECTRIC, MoveCategory.PHYSICAL, false, false, isPunchMove = true), 0.001)
        assertEquals(1.0, BattleEffectsRegistry.abilityAttackMultiplier("iron-fist", 100, PokeType.GROUND, MoveCategory.PHYSICAL, false, false, isPunchMove = false), 0.001)

        // Tough Claws requires contact
        assertEquals(1.3, BattleEffectsRegistry.abilityAttackMultiplier("tough-claws", 80, PokeType.DRAGON, MoveCategory.PHYSICAL, false, false, isContactMove = true), 0.001)
        assertEquals(1.0, BattleEffectsRegistry.abilityAttackMultiplier("tough-claws", 100, PokeType.GROUND, MoveCategory.PHYSICAL, false, false, isContactMove = false), 0.001)

        // Guts activates on any non-burn status too
        assertEquals(1.5, BattleEffectsRegistry.abilityAttackMultiplier("guts", 70, PokeType.NORMAL, MoveCategory.PHYSICAL, false, false, attackerHasStatus = true), 0.001)
    }

    @Test
    fun finalGambitSelfKosAttackerAndRespectsGhostImmunity() {
        val gambit = BattleMoveSlot("final-gambit", "Final Gambit", PokeType.FIGHTING, MoveCategory.SPECIAL, 1, 100, 5, 5)
        val attacker = BattleUnit(
            pokemonId = 448, name = "Lucario", types = listOf(PokeType.FIGHTING, PokeType.STEEL),
            level = 50, nature = Nature.JOLLY, ability = "inner-focus",
            baseStats = StatsBlock(70, 110, 70, 115, 70, 90),
            ivs = StatsBlock.MAX_IVS, evs = StatsBlock.ZERO_EVS,
            moves = listOf(gambit), currentHp = 145
        )
        val defender = BattleUnit(
            pokemonId = 143, name = "Snorlax", types = listOf(PokeType.NORMAL),
            level = 50, nature = Nature.ADAMANT, ability = "thick-fat",
            baseStats = StatsBlock(160, 110, 65, 65, 110, 30),
            ivs = StatsBlock.MAX_IVS, evs = StatsBlock.ZERO_EVS,
            moves = listOf(BattleMoveSlot("tackle", "Tackle", PokeType.NORMAL, MoveCategory.PHYSICAL, 40, 100, 35, 35)),
            currentHp = 235
        )
        val state = BattleArenaState(
            format = BattleFormat.SINGLES,
            sideA = BattleSideState(BattleSideId.SIDE_A, "A", listOf(attacker)),
            sideB = BattleSideState(BattleSideId.SIDE_B, "B", listOf(defender))
        )
        val next = BattleEngine.resolveTurn(
            state,
            mapOf(
                BattleSlotId.A1 to BattleAction.UseMove(0, targetSlot = BattleSlotId.B1),
                BattleSlotId.B1 to BattleAction.Pass
            )
        )
        assertTrue("Final Gambit attacker must faint", next.unitAt(BattleSlotId.A1)!!.isFainted)
        assertEquals(90, next.unitAt(BattleSlotId.B1)!!.currentHp)

        // Ghost immunity in previewDamage
        val ghost = defender.copy(pokemonId = 94, name = "Gengar", types = listOf(PokeType.GHOST, PokeType.POISON))
        val preview = BattleEngine.previewDamage(attacker, ghost, gambit, state.field, state.sideB)
        assertEquals(0, preview.maxDamage)
        assertEquals(0.0, preview.typeEffectiveness, 0.001)
    }

    @Test
    fun destinyBondExpiresOnNextMoveAttempt() {
        val dbUnit = BattleUnit(
            pokemonId = 94, name = "Gengar", types = listOf(PokeType.GHOST, PokeType.POISON),
            level = 50, nature = Nature.TIMID, ability = "cursed-body",
            baseStats = StatsBlock(60, 65, 60, 130, 75, 110),
            ivs = StatsBlock.MAX_IVS, evs = StatsBlock.ZERO_EVS,
            moves = listOf(BattleMoveSlot("shadow-ball", "Shadow Ball", PokeType.GHOST, MoveCategory.SPECIAL, 80, 100, 15, 15)),
            currentHp = 135,
            destinyBondActive = true
        )
        val foe = dbUnit.copy(pokemonId = 25, name = "Pikachu", types = listOf(PokeType.ELECTRIC), destinyBondActive = false)
        val state = BattleArenaState(
            format = BattleFormat.SINGLES,
            sideA = BattleSideState(BattleSideId.SIDE_A, "A", listOf(dbUnit)),
            sideB = BattleSideState(BattleSideId.SIDE_B, "B", listOf(foe))
        )
        val next = BattleEngine.resolveTurn(
            state,
            mapOf(
                BattleSlotId.A1 to BattleAction.UseMove(0, targetSlot = BattleSlotId.B1),
                BattleSlotId.B1 to BattleAction.Pass
            )
        )
        assertFalse(next.unitAt(BattleSlotId.A1)!!.destinyBondActive)
    }

    @Test
    fun terrainGroundingAndBlackSludgeAndSpeedMatch() {
        val stats = StatsBlock(100, 100, 100, 100, 100, 100)
        val flyingBoost = MainlineMechanics.calculateDamage(
            50, stats, listOf(PokeType.ELECTRIC, PokeType.FLYING),
            stats, listOf(PokeType.NORMAL), PokeType.ELECTRIC, MoveCategory.SPECIAL, 90,
            terrain = Terrain.ELECTRIC
        )
        assertEquals(1.0, flyingBoost.terrainMultiplier, 0.001)

        val groundedBoost = MainlineMechanics.calculateDamage(
            50, stats, listOf(PokeType.ELECTRIC),
            stats, listOf(PokeType.NORMAL), PokeType.ELECTRIC, MoveCategory.SPECIAL, 90,
            terrain = Terrain.ELECTRIC
        )
        assertEquals(1.3, groundedBoost.terrainMultiplier, 0.001)

        assertTrue(CalcExtensions.leftoversRecovery(160, HeldItem.BLACK_SLUDGE, listOf(PokeType.NORMAL)) < 0)
        assertTrue(CalcExtensions.leftoversRecovery(160, HeldItem.BLACK_SLUDGE, listOf(PokeType.POISON)) > 0)
        assertEquals(0, CalcExtensions.grassyTerrainRecovery(160, Terrain.GRASSY, listOf(PokeType.GROUND), ability = "levitate"))

        // Stage -> Choice Scarf -> Paralysis (/2 floored) -> Tailwind (*2)
        assertEquals(98, CalcExtensions.effectiveSpeed(99, 0, hasTailwind = true, isParalyzed = true))
        assertEquals(148, CalcExtensions.effectiveSpeed(99, 0, hasChoiceScarf = true))
        assertEquals(148, CalcExtensions.effectiveSpeed(99, 0, hasChoiceScarf = true, hasTailwind = true, isParalyzed = true))
    }

    @Test
    fun codecsRejectInvalidSchemasAndCorruptAtlasInputs() {
        assertTrue(BackupCodec.importBackup("""{"schema":"other-v9","teams":[]}""").isFailure)
        assertTrue(ReplayCodec.importReplay("""{"schema":"wrong-v9","events":[]}""").isFailure)
        assertTrue(ReplayCodec.importReplay("""{"title":"no events"}""").isFailure)
        assertTrue(
            WorldAtlasCodec.importWorld(
                """{"format":"dextactics-atlas-v2","encoding":"deflate-b64","data":"!!!INVALID!!!"}"""
            ).isFailure
        )
    }

    @Test
    fun backupCodecRoundTripsOptionalWalletAndAcceptsLegacyFormat() {
        val wallet = BackupWalletSnapshot(
            pokeDollars = 42000,
            bag = mapOf("poke-ball" to 12, "super-potion" to 3),
            gmInfiniteMoney = true
        )
        val exported = BackupCodec.exportBackup(emptyList(), emptyList(), exportedAt = 1234L, wallet = wallet)
        val imported = BackupCodec.importBackup(exported).getOrThrow()
        assertEquals(
            wallet.copy(bag = mapOf("poke_ball" to 12, "super_potion" to 3)),
            imported.wallet
        )

        val legacy = BackupCodec.importBackup("""{"schema":"dextactics-backup-v1","teams":[],"replays":[]}""").getOrThrow()
        assertEquals(null, legacy.wallet)
    }

    @Test
    fun freezeCounterIsSeparateFromSleepAndWeatherExpiresAfterFiveTurns() {
        val frozen = BattleUnit(
            pokemonId = 25, name = "Pikachu", types = listOf(PokeType.ELECTRIC),
            level = 50, nature = Nature.TIMID, ability = "drought",
            baseStats = StatsBlock(60, 55, 40, 50, 50, 90),
            ivs = StatsBlock.MAX_IVS, evs = StatsBlock.ZERO_EVS,
            moves = listOf(BattleMoveSlot("thunderbolt", "Thunderbolt", PokeType.ELECTRIC, MoveCategory.SPECIAL, 90, 100, 15, 15)),
            currentHp = 110, status = MajorStatus.FREEZE, sleepTurnsLeft = 3, freezeTurns = 1
        )
        val foe = frozen.copy(pokemonId = 143, name = "Snorlax", ability = "thick-fat", status = MajorStatus.NONE, sleepTurnsLeft = 0, freezeTurns = 0)
        var state = BattleArenaState(
            format = BattleFormat.SINGLES,
            sideA = BattleSideState(BattleSideId.SIDE_A, "A", listOf(frozen)),
            sideB = BattleSideState(BattleSideId.SIDE_B, "B", listOf(foe)),
            field = BattleFieldState(weather = Weather.SUN, weatherTurnsLeft = 1, terrain = Terrain.ELECTRIC, terrainTurnsLeft = 1)
        )
        // Force remaining frozen on turn 1 via GM override
        state = state.copy(
            gm = GameMasterState(unitOverrides = mapOf(BattleSlotId.A1 to GameMasterUnitOverride(forceThaw = false)))
        )
        val next = BattleEngine.resolveTurn(
            state,
            mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.Pass)
        )
        val after = next.unitAt(BattleSlotId.A1)!!
        assertEquals(3, after.sleepTurnsLeft)
        assertEquals(2, after.freezeTurns)
        assertEquals(Weather.NONE, next.field.weather)
        assertEquals(0, next.field.weatherTurnsLeft)
        assertEquals(Terrain.NONE, next.field.terrain)
        assertEquals(0, next.field.terrainTurnsLeft)
    }

    @Test
    fun suckerPunchFailsWhenTargetAlreadyActed() {
        val fastFoe = BattleUnit(
            pokemonId = 65, name = "Alakazam", types = listOf(PokeType.PSYCHIC),
            level = 50, nature = Nature.TIMID, ability = "synchronize",
            baseStats = StatsBlock(55, 50, 45, 135, 95, 120),
            ivs = StatsBlock.MAX_IVS, evs = StatsBlock.ZERO_EVS,
            moves = listOf(BattleMoveSlot("quick-attack", "Quick Attack", PokeType.NORMAL, MoveCategory.PHYSICAL, 40, 100, 30, 30, priority = 1)),
            currentHp = 130
        )
        val spUser = fastFoe.copy(
            pokemonId = 625, name = "Bisharp", types = listOf(PokeType.DARK, PokeType.STEEL),
            baseStats = StatsBlock(65, 125, 100, 60, 70, 70),
            moves = listOf(BattleMoveSlot("sucker-punch", "Sucker Punch", PokeType.DARK, MoveCategory.PHYSICAL, 70, 100, 5, 5, priority = 1)),
            currentHp = 140
        )
        val state = BattleArenaState(
            format = BattleFormat.SINGLES,
            sideA = BattleSideState(BattleSideId.SIDE_A, "A", listOf(spUser)),
            sideB = BattleSideState(BattleSideId.SIDE_B, "B", listOf(fastFoe))
        )
        val next = BattleEngine.resolveTurn(
            state,
            mapOf(
                BattleSlotId.A1 to BattleAction.UseMove(0, targetSlot = BattleSlotId.B1),
                BattleSlotId.B1 to BattleAction.UseMove(0, targetSlot = BattleSlotId.A1)
            )
        )
        // Faster Alakazam moved first at +1 priority, so Bisharp's Sucker Punch must fail
        assertEquals(130, next.unitAt(BattleSlotId.B1)!!.currentHp)
    }

    @Test
    fun forcedSwitchHazardKoRecomputesWinnerAndLockedDoorIsNotWalkable() {
        val dead = BattleUnit(
            pokemonId = 25, name = "Pikachu", types = listOf(PokeType.ELECTRIC),
            level = 50, nature = Nature.TIMID, ability = "static",
            baseStats = StatsBlock(35, 55, 40, 50, 50, 90),
            ivs = StatsBlock.MAX_IVS, evs = StatsBlock.ZERO_EVS,
            moves = listOf(BattleMoveSlot("tackle", "Tackle", PokeType.NORMAL, MoveCategory.PHYSICAL, 40, 100, 35, 35)),
            currentHp = 0
        )
        val fragileBench = dead.copy(
            pokemonId = 6, name = "Charizard", types = listOf(PokeType.FIRE, PokeType.FLYING),
            currentHp = 10
        )
        val foe = dead.copy(pokemonId = 143, name = "Snorlax", types = listOf(PokeType.NORMAL), currentHp = 200)
        val state = BattleArenaState(
            format = BattleFormat.SINGLES,
            sideA = BattleSideState(
                BattleSideId.SIDE_A, "A", listOf(dead, fragileBench),
                hazards = SideHazards(stealthRock = true)
            ),
            sideB = BattleSideState(BattleSideId.SIDE_B, "B", listOf(foe)),
            forcedSwitchSlots = listOf(BattleSlotId.A1)
        )
        val after = BattleEngine.applyForcedSwitch(state, BattleSlotId.A1, 1)
        assertTrue(after.unitAt(BattleSlotId.A1)!!.isFainted)
        assertEquals(BattleSideId.SIDE_B, after.winner)
        assertTrue(after.forcedSwitchSlots.isEmpty())

        assertFalse(DungeonTile.LOCKED_DOOR.walkable)
        val floor = DungeonFloor(
            floorNumber = 1,
            label = "B1F",
            width = 3,
            height = 1,
            tiles = arrayOf(DungeonTile.STAIRS_UP, DungeonTile.LOCKED_DOOR, DungeonTile.STAIRS_DOWN),
            rooms = emptyList(),
            entranceX = 0,
            entranceY = 0,
            exitX = 2,
            exitY = 0,
            theme = DungeonTheme.entries.first(),
            bossSpeciesId = 94,
            bossName = "Gengar",
            bossLevel = 20,
            lootTable = emptyMap()
        )
        assertTrue(DungeonGenerator.isConnected(floor))
    }

    @Test
    fun qrFormatInfoMatchesIsoMsbFirstAndKeepsDarkModule() {
        val m = com.example.domain.QrMatrixEncoder.encode("https://dextactics.app")
        val size = m.size
        val fmt = 0x77C4 // EC Level L + Mask 0 (111011111000100)
        // Mandatory dark module must remain dark
        assertTrue("Dark module at (size-8, 8) must stay true", m[size - 8][8])
        // Top-left MSB-first check
        for (i in 0..5) {
            assertEquals("QR fmt col $i", ((fmt ushr (14 - i)) and 1) != 0, m[8][i])
        }
        assertEquals(((fmt ushr 8) and 1) != 0, m[8][7])
        assertEquals(((fmt ushr 7) and 1) != 0, m[8][8])
        assertEquals(((fmt ushr 6) and 1) != 0, m[7][8])
        for (i in 0..5) {
            assertEquals("QR fmt row $i", ((fmt ushr i) and 1) != 0, m[i][8])
        }
        // Bottom-left / top-right split copy check
        for (i in 0..6) {
            assertEquals("QR split v $i", ((fmt ushr (14 - i)) and 1) != 0, m[size - 1 - i][8])
        }
        for (j in 0..7) {
            assertEquals("QR split h $j", ((fmt ushr (7 - j)) and 1) != 0, m[8][size - 8 + j])
        }
    }

    @Test
    fun restHealsAndAppliesTwoTurnSleep() {
        val restMove = BattleMoveSlot("rest", "Rest", PokeType.PSYCHIC, MoveCategory.STATUS, null, null, 10, 10)
        val user = BattleUnit(
            pokemonId = 143, name = "Snorlax", types = listOf(PokeType.NORMAL),
            level = 50, nature = Nature.ADAMANT, ability = "thick-fat",
            baseStats = StatsBlock(160, 110, 65, 65, 110, 30),
            ivs = StatsBlock.MAX_IVS, evs = StatsBlock.ZERO_EVS,
            moves = listOf(restMove), currentHp = 40
        )
        val foe = user.copy(pokemonId = 25, name = "Pikachu", types = listOf(PokeType.ELECTRIC), currentHp = 120)
        val state = BattleArenaState(
            format = BattleFormat.SINGLES,
            sideA = BattleSideState(BattleSideId.SIDE_A, "A", listOf(user)),
            sideB = BattleSideState(BattleSideId.SIDE_B, "B", listOf(foe))
        )
        val next = BattleEngine.resolveTurn(
            state,
            mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.Pass)
        )
        val after = next.unitAt(BattleSlotId.A1)!!
        assertEquals(after.maxHp, after.currentHp)
        assertEquals(MajorStatus.SLEEP, after.status)
        assertEquals(2, after.sleepTurnsLeft)
    }

    @Test
    fun mainlineCalculateDamageForwardsAbilityFlags() {
        val stats = StatsBlock(100, 100, 100, 100, 100, 100)
        val base = MainlineMechanics.calculateDamage(
            50, stats, listOf(PokeType.FIGHTING), stats, listOf(PokeType.NORMAL),
            PokeType.FIGHTING, MoveCategory.PHYSICAL, 75,
            attackerAbility = "iron-fist", isPunchMove = false
        )
        val punch = MainlineMechanics.calculateDamage(
            50, stats, listOf(PokeType.FIGHTING), stats, listOf(PokeType.NORMAL),
            PokeType.FIGHTING, MoveCategory.PHYSICAL, 75,
            attackerAbility = "iron-fist", isPunchMove = true
        )
        assertTrue("Iron Fist punch must outdamage non-punch", punch.maxDamage > base.maxDamage)

        val sfNoSec = MainlineMechanics.calculateDamage(
            50, stats, listOf(PokeType.FIRE), stats, listOf(PokeType.NORMAL),
            PokeType.FIRE, MoveCategory.SPECIAL, 90,
            attackerAbility = "sheer-force", hasSecondaryEffect = false
        )
        val sfSec = MainlineMechanics.calculateDamage(
            50, stats, listOf(PokeType.FIRE), stats, listOf(PokeType.NORMAL),
            PokeType.FIRE, MoveCategory.SPECIAL, 90,
            attackerAbility = "sheer-force", hasSecondaryEffect = true
        )
        assertTrue("Sheer Force must boost moves with secondary effects", sfSec.maxDamage > sfNoSec.maxDamage)

        val gutsNoStatus = MainlineMechanics.calculateDamage(
            50, stats, listOf(PokeType.NORMAL), stats, listOf(PokeType.NORMAL),
            PokeType.NORMAL, MoveCategory.PHYSICAL, 70,
            attackerAbility = "guts", attackerHasStatus = false
        )
        val gutsPoisoned = MainlineMechanics.calculateDamage(
            50, stats, listOf(PokeType.NORMAL), stats, listOf(PokeType.NORMAL),
            PokeType.NORMAL, MoveCategory.PHYSICAL, 70,
            attackerAbility = "guts", attackerHasStatus = true
        )
        assertTrue("Guts must boost damage when statused (even non-burn)", gutsPoisoned.maxDamage > gutsNoStatus.maxDamage)
    }

    @Test
    fun showdownImportDefaultsLevel100AndParsesUppercaseNature() {
        val text = """
            Garchomp @ Life Orb
            Ability: Rough Skin
            TIMID NATURE
            - Earthquake
        """.trimIndent()
        val parsed = com.example.domain.ShowdownCodec.parseTeam(text)
        assertEquals(1, parsed.size)
        assertEquals(100, parsed.first().level)
        assertEquals(Nature.TIMID, parsed.first().nature)
    }

    @Test
    fun terrainAndTypeStatusImmunitiesAndWideGuardAndEndeavorWork() {
        val atk = BattleUnit(
            pokemonId = 25, name = "Pikachu", types = listOf(PokeType.ELECTRIC),
            level = 50, nature = Nature.TIMID, ability = "prankster",
            baseStats = StatsBlock(60, 55, 40, 50, 50, 90),
            ivs = StatsBlock.MAX_IVS, evs = StatsBlock.ZERO_EVS,
            moves = listOf(
                BattleMoveSlot("thunder-wave", "Thunder Wave", PokeType.ELECTRIC, MoveCategory.STATUS, null, 100, 20, 20, ailment = MajorStatus.PARALYSIS),
                BattleMoveSlot("quick-attack", "Quick Attack", PokeType.NORMAL, MoveCategory.PHYSICAL, 40, 100, 30, 30, priority = 1),
                BattleMoveSlot("endeavor", "Endeavor", PokeType.NORMAL, MoveCategory.PHYSICAL, null, 100, 5, 5)
            ),
            currentHp = 120
        )
        val groundFoe = atk.copy(
            pokemonId = 445, name = "Garchomp", types = listOf(PokeType.DRAGON, PokeType.GROUND),
            ability = "rough-skin", currentHp = 100
        )
        // Thunder Wave fails vs Ground
        val twState = BattleArenaState(
            format = BattleFormat.SINGLES,
            sideA = BattleSideState(BattleSideId.SIDE_A, "A", listOf(atk)),
            sideB = BattleSideState(BattleSideId.SIDE_B, "B", listOf(groundFoe))
        )
        val twAfter = BattleEngine.resolveTurn(
            twState,
            mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.Pass)
        )
        assertEquals(MajorStatus.NONE, twAfter.unitAt(BattleSlotId.B1)!!.status)

        // Psychic Terrain blocks priority > 0 on grounded target
        val psyState = twState.copy(field = BattleFieldState(terrain = Terrain.PSYCHIC))
        val psyAfter = BattleEngine.resolveTurn(
            psyState,
            mapOf(BattleSlotId.A1 to BattleAction.UseMove(1), BattleSlotId.B1 to BattleAction.Pass)
        )
        assertEquals(100, psyAfter.unitAt(BattleSlotId.B1)!!.currentHp)

        // Misty Terrain blocks status on grounded target
        val normalFoe = groundFoe.copy(pokemonId = 143, name = "Snorlax", types = listOf(PokeType.NORMAL), currentHp = 150)
        val mistyState = BattleArenaState(
            format = BattleFormat.SINGLES,
            sideA = BattleSideState(BattleSideId.SIDE_A, "A", listOf(atk)),
            sideB = BattleSideState(BattleSideId.SIDE_B, "B", listOf(normalFoe)),
            field = BattleFieldState(terrain = Terrain.MISTY)
        )
        val mistyAfter = BattleEngine.resolveTurn(
            mistyState,
            mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.Pass)
        )
        assertEquals(MajorStatus.NONE, mistyAfter.unitAt(BattleSlotId.B1)!!.status)

        // Endeavor fails cleanly when defender HP <= attacker HP (no Rough Skin chip)
        val endAfter = BattleEngine.resolveTurn(
            twState,
            mapOf(BattleSlotId.A1 to BattleAction.UseMove(2), BattleSlotId.B1 to BattleAction.Pass)
        )
        assertEquals(120, endAfter.unitAt(BattleSlotId.A1)!!.currentHp)
        assertEquals(100, endAfter.unitAt(BattleSlotId.B1)!!.currentHp)
    }

    @Test
    fun atlasTeamTokensPreserveParkedPositionsAssignUniqueSymbolsAndRoundTrip() {
        val codec = com.example.domain.AtlasTeamTokenCodec

        // Empty teams list yields single fallback party token and preserves parked position
        val fallback = codec.syncWithTeams(emptyList(), emptyList(), defaultX = 10, defaultY = 12, mapWidth = 64, mapHeight = 48)
        assertEquals(1, fallback.size)
        assertEquals(codec.FALLBACK_PARTY_ID, fallback[0].teamId)
        assertEquals(10, fallback[0].tileX)
        assertEquals(12, fallback[0].tileY)

        val movedFallback = listOf(fallback[0].copy(tileX = 33, tileY = 27))
        val syncedFallback = codec.syncWithTeams(movedFallback, emptyList(), defaultX = 10, defaultY = 12, mapWidth = 64, mapHeight = 48)
        assertEquals(33, syncedFallback[0].tileX)
        assertEquals(27, syncedFallback[0].tileY)

        // Multiple teams get unique symbols and fan out slightly from spawn
        val initial = codec.syncWithTeams(emptyList(), listOf(1L, 2L, 3L, 4L), defaultX = 20, defaultY = 20, mapWidth = 64, mapHeight = 48)
        assertEquals(4, initial.size)
        assertEquals(4, initial.map { it.symbol }.toSet().size)
        assertEquals(4, initial.map { it.colorArgb }.toSet().size)

        // Parked positions & custom symbol survive adding team 5 and removing team 2
        val customized = initial.map { tok ->
            when (tok.teamId) {
                1L -> tok.copy(tileX = 5, tileY = 6, symbol = com.example.domain.AtlasTokenSymbol.HEX)
                3L -> tok.copy(tileX = 999, tileY = -5) // should clamp to bounds
                else -> tok
            }
        }
        val reconciled = codec.syncWithTeams(customized, listOf(1L, 3L, 4L, 5L), defaultX = 20, defaultY = 20, mapWidth = 64, mapHeight = 48)
        assertEquals(listOf(1L, 3L, 4L, 5L), reconciled.map { it.teamId })
        val t1 = reconciled.first { it.teamId == 1L }
        assertEquals(5, t1.tileX)
        assertEquals(6, t1.tileY)
        assertEquals(com.example.domain.AtlasTokenSymbol.HEX, t1.symbol)
        val t3 = reconciled.first { it.teamId == 3L }
        assertEquals(63, t3.tileX)
        assertEquals(0, t3.tileY)
        assertEquals(4, reconciled.map { it.symbol }.toSet().size)

        // Encode / decode round-trip and malformed entry resilience
        val encoded = codec.encode(reconciled)
        val decoded = codec.decode("$encoded;bad,entry;99,UNKNOWN_SYM,0,1,1")
        assertEquals(reconciled, decoded)

        // Symbol cycling wraps around all entries cleanly
        var sym = com.example.domain.AtlasTokenSymbol.STAR
        val visited = mutableSetOf<com.example.domain.AtlasTokenSymbol>()
        repeat(com.example.domain.AtlasTokenSymbol.entries.size) {
            visited.add(sym)
            sym = sym.next()
        }
        assertEquals(com.example.domain.AtlasTokenSymbol.entries.size, visited.size)
        assertEquals(com.example.domain.AtlasTokenSymbol.STAR, sym)
    }

    @Test
    fun sheerForceSuppressesSecondaryAndLifeOrbAndOpeningLeadsOrderBySpeed() {
        val atk = BattleUnit(
            pokemonId = 34, name = "Nidoking", types = listOf(PokeType.POISON, PokeType.GROUND),
            level = 50, nature = Nature.TIMID, ability = "sheer-force",
            baseStats = StatsBlock(81, 102, 77, 85, 75, 85),
            ivs = StatsBlock.MAX_IVS, evs = StatsBlock.ZERO_EVS,
            moves = listOf(
                BattleMoveSlot(
                    "sludge-bomb", "Sludge Bomb", PokeType.POISON, MoveCategory.SPECIAL, 90, 100, 10, 10,
                    ailment = MajorStatus.POISON, ailmentChancePct = 100
                )
            ),
            heldItem = HeldItem.LIFE_ORB,
            currentHp = 156
        )
        val def = atk.copy(
            pokemonId = 143, name = "Snorlax", types = listOf(PokeType.NORMAL),
            ability = "thick-fat", heldItem = HeldItem.NONE,
            baseStats = StatsBlock(160, 110, 65, 65, 110, 30), currentHp = 235
        )
        val state = BattleArenaState(
            format = BattleFormat.SINGLES,
            sideA = BattleSideState(BattleSideId.SIDE_A, "A", listOf(atk)),
            sideB = BattleSideState(BattleSideId.SIDE_B, "B", listOf(def))
        )
        val after = BattleEngine.resolveTurn(
            state,
            mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.Pass)
        )
        // Sheer Force + Life Orb must suppress BOTH 100% secondary poison AND Life Orb recoil
        assertEquals(MajorStatus.NONE, after.unitAt(BattleSlotId.B1)!!.status)
        assertEquals(156, after.unitAt(BattleSlotId.A1)!!.currentHp)

        // Opening leads: faster Drought runs first, slower Drizzle overwrites → RAIN wins!
        val fastSun = atk.copy(
            pokemonId = 38, name = "Ninetales", ability = "drought",
            baseStats = StatsBlock(73, 76, 75, 81, 100, 100), currentHp = 148
        )
        val slowRain = atk.copy(
            pokemonId = 279, name = "Pelipper", ability = "drizzle",
            baseStats = StatsBlock(60, 50, 100, 95, 70, 65), currentHp = 135
        )
        val leadState = BattleEngine.applyOpeningLeads(
            BattleArenaState(
                format = BattleFormat.SINGLES,
                sideA = BattleSideState(BattleSideId.SIDE_A, "A", listOf(fastSun)),
                sideB = BattleSideState(BattleSideId.SIDE_B, "B", listOf(slowRain))
            )
        )
        assertEquals(Weather.RAIN, leadState.field.weather)
    }

    @Test
    fun substituteHitStillTriggersSelfStatDropsAndPivot() {
        val atk = BattleUnit(
            pokemonId = 392, name = "Infernape", types = listOf(PokeType.FIRE, PokeType.FIGHTING),
            level = 50, nature = Nature.JOLLY, ability = "blaze",
            baseStats = StatsBlock(76, 104, 71, 104, 71, 108),
            ivs = StatsBlock.MAX_IVS, evs = StatsBlock.ZERO_EVS,
            moves = listOf(
                BattleMoveSlot(
                    "close-combat", "Close Combat", PokeType.FIGHTING, MoveCategory.PHYSICAL, 120, 100, 5, 5,
                    statChanges = listOf(
                        com.example.domain.StatStageChange(com.example.domain.BattleStatKind.DEF, -1, targetSelf = true, chancePct = 100),
                        com.example.domain.StatStageChange(com.example.domain.BattleStatKind.SPD, -1, targetSelf = true, chancePct = 100)
                    )
                ),
                BattleMoveSlot("u-turn", "U-turn", PokeType.BUG, MoveCategory.PHYSICAL, 70, 100, 20, 20)
            ),
            currentHp = 151
        )
        val bench = atk.copy(pokemonId = 25, name = "Pikachu", currentHp = 110)
        val subFoe = atk.copy(
            pokemonId = 143, name = "Snorlax", types = listOf(PokeType.NORMAL),
            baseStats = StatsBlock(160, 110, 120, 65, 110, 30),
            currentHp = 235, substituteHp = 200
        )
        val ccState = BattleArenaState(
            format = BattleFormat.SINGLES,
            sideA = BattleSideState(BattleSideId.SIDE_A, "A", listOf(atk, bench)),
            sideB = BattleSideState(BattleSideId.SIDE_B, "B", listOf(subFoe))
        )
        val ccAfter = BattleEngine.resolveTurn(
            ccState,
            mapOf(BattleSlotId.A1 to BattleAction.UseMove(0), BattleSlotId.B1 to BattleAction.Pass)
        )
        assertEquals(-1, ccAfter.unitAt(BattleSlotId.A1)!!.stageDef)
        assertEquals(-1, ccAfter.unitAt(BattleSlotId.A1)!!.stageSpd)

        val uturnAfter = BattleEngine.resolveTurn(
            ccState,
            mapOf(BattleSlotId.A1 to BattleAction.UseMove(1), BattleSlotId.B1 to BattleAction.Pass)
        )
        assertTrue(uturnAfter.forcedSwitchSlots.contains(BattleSlotId.A1))
    }
}
