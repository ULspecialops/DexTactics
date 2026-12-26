package com.example.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.example.domain.ChronicleEventKind
import com.example.domain.DungeonProgressModel
import com.example.domain.FactionStateModel
import com.example.domain.GeneratedDungeon
import com.example.domain.LeaderPokemonSlot
import com.example.domain.PendingGymBadge
import com.example.domain.PokemonSummary
import com.example.domain.RegionWeather
import com.example.domain.SessionWalletSnapshot
import com.example.domain.TeamWithMembers
import com.example.domain.TownDistrictEngine
import com.example.domain.TtrpgPin
import com.example.domain.TtrpgRegion
import com.example.domain.TtrpgWorld
import com.example.domain.WorldChronicleEntry
import com.example.domain.WorldClockState
import com.example.domain.WorldFrontsAndFactionsEngine

/**
 * Extracted overlay host for Atlas district dialogs (Dungeon Explorer, Town Interior, World Chronicle)
 * to keep AtlasScreen focused and modular.
 */
@Composable
fun AtlasDistrictOverlays(
    world: TtrpgWorld,
    region: TtrpgRegion,
    clock: WorldClockState,
    gmView: Boolean,
    effectiveWeather: RegionWeather,
    allPokemon: List<PokemonSummary>,
    wallet: SessionWalletSnapshot,
    teams: List<TeamWithMembers>,
    activeDungeon: GeneratedDungeon?,
    activeTownPin: TtrpgPin?,
    showChronicle: Boolean,
    chronicleEntries: List<WorldChronicleEntry>,
    factions: List<FactionStateModel>,
    dungeonProgressList: List<DungeonProgressModel>,
    onDismissDungeon: () -> Unit,
    onDismissTown: () -> Unit,
    onDismissChronicle: () -> Unit,
    onSaveDungeonProgress: (DungeonProgressModel) -> Unit,
    onChallengeDungeonBoss: (String, List<LeaderPokemonSlot>, RegionWeather) -> Unit,
    onChallengeTownGym: (String, List<LeaderPokemonSlot>, RegionWeather, PendingGymBadge?, Int) -> Unit,
    onHealPartyFromTown: (teamId: Long?, townTitle: String) -> Unit,
    onPurchaseMartItem: (itemName: String, price: Int) -> Boolean,
    onSailToRegion: (String) -> Unit,
    onLogChronicle: (ChronicleEventKind, String, String) -> Unit,
    onDeleteChronicleEntry: (Long) -> Unit,
    onSaveFactions: (List<FactionStateModel>) -> Unit,
    onUpdateFaction: (FactionStateModel) -> Unit,
    onShowMessage: (String) -> Unit,
    onUseBagMedicineOnTeam: (itemKey: String, teamId: Long, memberId: Long) -> String = { _, _, _ -> "Bag unavailable." },
    onConsumeFieldItem: (String) -> Boolean = { false },
    onResetGroupNames: () -> Unit = {},
    onToggleGmInfiniteMoney: ((Boolean) -> Unit)? = null,
    onGrantDollars: ((Int) -> Unit)? = null,
    activeSeason: com.example.domain.WorldSeason = com.example.domain.WorldSeason.SPRING,
    isFestivalActive: Boolean = false,
    rivalArcStage: Int = 0,
    sfxEnabled: Boolean = true
) {
    activeDungeon?.let { dungeon ->
        val progKey = "${region.id}:${dungeon.pinId}"
        val savedProg = remember(dungeonProgressList, progKey) {
            dungeonProgressList.firstOrNull { it.id == progKey }
        }
        val markBossDefeated: () -> Unit = {
            val base = savedProg ?: DungeonProgressModel(
                id = progKey,
                regionId = region.id,
                pinId = dungeon.pinId,
                floorIndex = dungeon.floors.lastIndex
            )
            onSaveDungeonProgress(base.copy(bossDefeated = true, updatedAt = System.currentTimeMillis()))
        }
        DungeonExplorerDialog(
            dungeon = dungeon,
            gmView = gmView,
            initialProgress = savedProg,
            regionId = region.id,
            onSaveProgress = onSaveDungeonProgress,
            onBossDefeated = markBossDefeated,
            onChallengeBoss = { title, roster ->
                markBossDefeated()
                onDismissDungeon()
                onChallengeDungeonBoss(title, roster, effectiveWeather)
            },
            onShowMessage = onShowMessage,
            onDismiss = onDismissDungeon,
            wallet = wallet,
            teams = teams,
            onUseBagMedicineOnTeam = onUseBagMedicineOnTeam,
            onUseEscapeRope = {
                if (onConsumeFieldItem("Escape Rope")) {
                    onShowMessage("Used Escape Rope! Returned safely to the surface.")
                    onDismissDungeon()
                } else {
                    onShowMessage("No Escape Rope left in Bag.")
                }
            },
            onConsumeFieldItem = onConsumeFieldItem,
            sfxEnabled = sfxEnabled
        )
    }

    activeTownPin?.let { townPin ->
        val gymBlueprint = remember(world.seed, region.id, townPin.id, allPokemon.size) {
            TownDistrictEngine.buildTownGym(world.seed, region, townPin, allPokemon)
        }
        val harborRoutes = remember(world.links, world.regions, region.id) {
            TownDistrictEngine.buildHarborRoutes(world, region.id)
        }
        val districtFlavor = remember(world.seed, townPin.id) {
            TownDistrictEngine.districtPersonality(townPin, world.seed)
        }
        val bargain = remember(activeSeason, isFestivalActive) {
            TownDistrictEngine.seasonalBargain(activeSeason, isFestivalActive)
        }
        val gymsFound = remember(world.pins, region.id) {
            world.pins.count { it.regionId == region.id && it.category == com.example.domain.TtrpgPinCategory.GYM && it.discovered }
        }
        val rivalBp = remember(world.seed, region.id, allPokemon.size, gymsFound, rivalArcStage) {
            TownDistrictEngine.buildRivalEncounter(world.seed, region, gymsFound, allPokemon, arcStage = rivalArcStage)
        }
        TownInteriorDialog(
            pin = townPin,
            regionName = region.name,
            wallet = wallet,
            teams = teams,
            gymBlueprint = gymBlueprint,
            harborRoutes = harborRoutes,
            onHealParty = { teamId -> onHealPartyFromTown(teamId, townPin.title) },
            onPurchaseItem = onPurchaseMartItem,
            districtFlavor = districtFlavor,
            seasonalBargain = bargain,
            rivalBlueprint = rivalBp,
            onChallengeRival = { bp ->
                onDismissTown()
                onChallengeTownGym(bp.title, bp.roster, effectiveWeather, null, bp.prizeDollars)
            },
            onChallengeGym = { bp ->
                onChallengeTownGym(
                    bp.leaderTitle,
                    bp.roster,
                    effectiveWeather,
                    PendingGymBadge(
                        badgeId = bp.badgeId,
                        title = bp.badgeTitle,
                        type = bp.specialtyType,
                        leaderName = bp.leaderName,
                        regionName = region.name
                    ),
                    bp.prizeDollars
                )
            },
            onSailToRegion = onSailToRegion,
            onShowMessage = onShowMessage,
            onToggleGmInfiniteMoney = onToggleGmInfiniteMoney,
            onGrantDollars = onGrantDollars,
            onDismiss = onDismissTown
        )
    }

    if (showChronicle) {
        AtlasChronicleDialog(
            worldName = world.name,
            worldDay = clock.dayCount,
            entries = chronicleEntries.filter { it.worldId == world.id || it.worldId == "default" },
            factions = factions.filter { it.worldId == world.id },
            onAddNote = { title, detail, kind ->
                onLogChronicle(kind, title, detail)
                onShowMessage("Added to Journal!")
            },
            onDeleteEntry = onDeleteChronicleEntry,
            onCycleFactionRelation = { fac ->
                val nextRel = when (fac.relation) {
                    "NEUTRAL" -> "ALLIED"
                    "ALLIED" -> "RIVAL"
                    else -> "NEUTRAL"
                }
                onUpdateFaction(fac.copy(relation = nextRel))
            },
            onSeedDefaultFactions = {
                val seeded = WorldFrontsAndFactionsEngine.generateDefaultFactions(
                    world.id, world.seed, world.regions
                )
                onSaveFactions(seeded)
                onShowMessage("Created 4 local groups!")
            },
            onResetGroupNames = onResetGroupNames,
            onDismiss = onDismissChronicle
        )
    }
}
