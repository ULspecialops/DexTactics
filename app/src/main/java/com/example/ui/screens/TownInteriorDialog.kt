package com.example.ui.screens

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.rounded.Adjust
import androidx.compose.material.icons.rounded.Anchor
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.HarborRouteInfo
import com.example.domain.SessionWalletSnapshot
import com.example.domain.TeamWithMembers
import com.example.domain.TownGymBlueprint
import com.example.domain.TtrpgPin
import com.example.ui.theme.DarkInk
import com.example.ui.theme.IbmPlexMonoFontFamily
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalPanel
import com.example.ui.theme.TacticalSurface

private data class TownShopItem(
    val name: String,
    val price: Int,
    val effect: String,
    val icon: ImageVector,
    val accent: @Composable () -> Color
)

private val MART_ITEMS = listOf(
    TownShopItem("Poke Ball", 200, "Standard capture sphere", Icons.Rounded.Adjust) { SensorCrimson },
    TownShopItem("Great Ball", 600, "1.5× capture rate", Icons.Rounded.Adjust) { ScannerCyan },
    TownShopItem("Super Potion", 700, "Restores 60 HP", Icons.Rounded.LocalHospital) { TacticalEmerald },
    TownShopItem("Revive", 2000, "Revives fainted ally (50% HP)", Icons.Rounded.LocalHospital) { TacticalAmber },
    TownShopItem("Escape Rope", 550, "Fast exit from dungeons", Icons.Rounded.Explore) { SlateMuted },
    TownShopItem("Travel Rations", 300, "+2 overworld march rations", Icons.Rounded.Restaurant) { TacticalAmber }
)

/**
 * Interactive DS pixel Town Interior Mini-Map dialog:
 * real Poké Center healing (saved teams), persistent Poké Mart bag,
 * deterministic climate-scaled Town Gym, and live Harbor destination routes.
 */
@Composable
fun TownInteriorDialog(
    pin: TtrpgPin,
    regionName: String,
    wallet: SessionWalletSnapshot,
    teams: List<TeamWithMembers>,
    gymBlueprint: TownGymBlueprint,
    harborRoutes: List<HarborRouteInfo>,
    onHealParty: (teamId: Long?) -> Unit,
    onPurchaseItem: (itemName: String, price: Int) -> Boolean,
    onChallengeGym: (TownGymBlueprint) -> Unit,
    onSailToRegion: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onToggleGmInfiniteMoney: ((Boolean) -> Unit)? = null,
    onGrantDollars: ((Int) -> Unit)? = null,
    districtFlavor: String = "",
    seasonalBargain: com.example.domain.TownDistrictEngine.SeasonalMartBargain? = null,
    rivalBlueprint: com.example.domain.TownDistrictEngine.RivalEncounterBlueprint? = null,
    onChallengeRival: ((com.example.domain.TownDistrictEngine.RivalEncounterBlueprint) -> Unit)? = null,
    onDismiss: () -> Unit,
    earnedBadgeIds: Set<String> = emptySet()
) {
    val view = LocalView.current
    var activeShop by remember { mutableStateOf(false) }
    var activeHarbor by remember { mutableStateOf(false) }
    var showTeamHealPicker by remember { mutableStateOf(false) }
    var healFeedback by remember { mutableStateOf<String?>(null) }
    var rumorIndex by remember { mutableIntStateOf(0) }
    val badgeEarned = gymBlueprint.badgeId in earnedBadgeIds
    val primaryTeamHpFraction = remember(teams) {
        val members = teams.firstOrNull()?.members.orEmpty()
        if (members.isEmpty()) null
        else {
            val totalMax = members.sumOf { it.calculatedStats.hp.coerceAtLeast(1) }.coerceAtLeast(1)
            val totalCur = members.sumOf { it.clampedCurrentHp }
            (totalCur.toFloat() / totalMax.toFloat()).coerceIn(0f, 1f)
        }
    }
    val rumors = remember(pin.id, gymBlueprint.leaderName) {
        listOf(
            "Locals whisper that ${gymBlueprint.leaderName} favors ${gymBlueprint.specialtyType.displayName}-type tactics at the ${pin.title} Gym.",
            "Rangers warn that storm fronts carry rare Electric migrations across nearby ridges.",
            if (harborRoutes.isNotEmpty()) {
                "Harbor vessels are boarding now for ${harborRoutes.first().destinationName} (${harborRoutes.first().voyageLabel})."
            } else {
                "The Harbor captain notes calm seas around ${pin.title} piers today."
            },
            "An old plaque mentions a hidden relic vault beneath the nearest dungeon floor."
        )
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(4.dp))
                .border(2.dp, TacticalBorder, RoundedCornerShape(4.dp)),
            color = TacticalSurface
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TacticalPanel)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            pin.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = IceWhite
                        )
                        Text(
                            "$regionName · Town District · ${if (wallet.gmInfiniteMoney) "GM ∞" else wallet.formattedBalance} · BAG ${wallet.totalBagItems}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TacticalAmber,
                            fontFamily = IbmPlexMonoFontFamily
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp).testTag("town_close_btn")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close town", tint = IceWhite)
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (districtFlavor.isNotBlank()) {
                        item {
                            Text(
                                text = districtFlavor,
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateMuted,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(TacticalPanel, RoundedCornerShape(3.dp))
                                    .border(1.dp, TacticalBorder, RoundedCornerShape(3.dp))
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                    if (seasonalBargain != null) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(TacticalPanel, RoundedCornerShape(3.dp))
                                    .border(1.dp, TacticalAmber, RoundedCornerShape(3.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${seasonalBargain.tag}: ${seasonalBargain.itemName}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TacticalAmber,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "Was ${seasonalBargain.originalPrice}₽ · Now ${seasonalBargain.salePrice}₽",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SlateMuted
                                    )
                                }
                                Button(
                                    onClick = {
                                        if (onPurchaseItem(seasonalBargain.itemName, seasonalBargain.salePrice)) {
                                            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                                            onShowMessage("Bought ${seasonalBargain.itemName} for ${seasonalBargain.salePrice}₽!")
                                        } else {
                                            onShowMessage("Not enough PokéDollars for ${seasonalBargain.itemName}.")
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = TacticalAmber, contentColor = DarkInk),
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier.height(48.dp).testTag("town_bargain_buy_btn")
                                ) {
                                    Text("Buy ${seasonalBargain.salePrice}₽", maxLines = 1)
                                }
                            }
                        }
                    }
                    if (rivalBlueprint != null && onChallengeRival != null) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(TacticalPanel, RoundedCornerShape(3.dp))
                                    .border(1.dp, SensorCrimson.copy(alpha = 0.72f), RoundedCornerShape(3.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        rivalBlueprint.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = IceWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "\"${rivalBlueprint.quote}\"",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SlateMuted,
                                        maxLines = 2
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = { onChallengeRival(rivalBlueprint) },
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier.height(48.dp).testTag("town_rival_btn")
                                ) {
                                    Text("Battle", color = SensorCrimson, maxLines = 1)
                                }
                            }
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DistrictTileButton(
                                title = "POKE CENTER",
                                subtitle = if (teams.isEmpty()) "No team saved" else "Heal ${teams.first().name.take(10)}",
                                icon = Icons.Rounded.LocalHospital,
                                accent = SensorCrimson,
                                hpFraction = primaryTeamHpFraction,
                                modifier = Modifier.weight(1f).testTag("town_center_btn"),
                                onClick = {
                                    when {
                                        teams.isEmpty() -> {
                                            healFeedback = "Create a party in the Teams tab to heal here."
                                            onShowMessage("No saved teams yet.")
                                        }
                                        teams.size == 1 -> {
                                            onHealParty(teams.first().id)
                                            healFeedback = "${teams.first().name} restored to 100% HP!"
                                            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                                        }
                                        else -> showTeamHealPicker = !showTeamHealPicker
                                    }
                                }
                            )
                            DistrictTileButton(
                                title = "POKE MART",
                                subtitle = "${wallet.totalBagItems} in bag",
                                icon = Icons.Rounded.ShoppingBag,
                                accent = ScannerCyan,
                                modifier = Modifier.weight(1f).testTag("town_mart_btn"),
                                onClick = { activeShop = !activeShop }
                            )
                        }
                    }

                    healFeedback?.let { fb ->
                        item {
                            Text(
                                text = fb,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (teams.isEmpty()) TacticalAmber else TacticalEmerald,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(TacticalPanel, RoundedCornerShape(3.dp))
                                    .border(1.dp, if (teams.isEmpty()) TacticalAmber else TacticalEmerald, RoundedCornerShape(3.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("town_heal_feedback")
                            )
                        }
                    }

                    if (showTeamHealPicker && teams.size > 1) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "SELECT PARTY TO HEAL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TacticalEmerald,
                                    fontFamily = IbmPlexMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    teams.forEach { team ->
                                        Surface(
                                            shape = RoundedCornerShape(3.dp),
                                            color = TacticalPanel,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .border(1.dp, TacticalEmerald, RoundedCornerShape(3.dp))
                                                .clip(RoundedCornerShape(3.dp))
                                                .clickable {
                                                    onHealParty(team.id)
                                                    healFeedback = "${team.name} restored to 100% HP!"
                                                    showTeamHealPicker = false
                                                    view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                                                }
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                                Text(team.name, style = MaterialTheme.typography.labelMedium, color = IceWhite, maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DistrictTileButton(
                                title = "TOWN GYM",
                                subtitle = "${gymBlueprint.leaderName} · ${gymBlueprint.specialtyType.displayName} · ${gymBlueprint.roster.size} mon",
                                icon = Icons.Rounded.Shield,
                                accent = if (badgeEarned) TacticalEmerald else TacticalAmber,
                                badgeLabel = if (badgeEarned) "BADGE EARNED" else null,
                                modifier = Modifier.weight(1f).testTag("town_gym_btn"),
                                onClick = {
                                    onChallengeGym(gymBlueprint)
                                    onDismiss()
                                }
                            )
                            DistrictTileButton(
                                title = "HARBOR",
                                subtitle = if (harborRoutes.isEmpty()) "Coastal pier" else "${harborRoutes.size} live route${if (harborRoutes.size == 1) "" else "s"}",
                                icon = Icons.Rounded.Anchor,
                                accent = TacticalEmerald,
                                modifier = Modifier.weight(1f).testTag("town_harbor_btn"),
                                onClick = { activeHarbor = !activeHarbor }
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(3.dp))
                                .background(TacticalPanel)
                                .border(1.dp, TacticalAmber.copy(alpha = 0.5f), RoundedCornerShape(3.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "GYM: ${gymBlueprint.roster.joinToString { "${it.displayName} Lv.${it.level}" }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = IceWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "+$${gymBlueprint.prizeDollars}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = IbmPlexMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = TacticalAmber
                            )
                        }
                    }

                    if (activeHarbor) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "LIVE FERRY ROUTES",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TacticalEmerald,
                                    fontFamily = IbmPlexMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                )
                                if (harborRoutes.isEmpty()) {
                                    Text(
                                        "No inter-region ferry links connect to $regionName yet.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SlateMuted
                                    )
                                } else {
                                    harborRoutes.forEach { route ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(TacticalPanel)
                                                .border(1.dp, TacticalEmerald.copy(alpha = 0.6f), RoundedCornerShape(3.dp))
                                                .clickable {
                                                    onSailToRegion(route.destinationRegionId)
                                                    onDismiss()
                                                }
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(route.destinationName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = IceWhite)
                                                Text(route.voyageLabel, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                            }
                                            Text("SAIL", fontFamily = IbmPlexMonoFontFamily, fontWeight = FontWeight.Bold, color = TacticalEmerald)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (activeShop) {
                        item {
                            Text(
                                "MART CATALOG (PERSISTENT BAG)",
                                style = MaterialTheme.typography.labelSmall,
                                color = ScannerCyan,
                                fontFamily = IbmPlexMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                        if (onToggleGmInfiniteMoney != null || onGrantDollars != null) {
                            item(key = "gm_mart_controls") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (onToggleGmInfiniteMoney != null) {
                                        OutlinedButton(
                                            onClick = { onToggleGmInfiniteMoney(!wallet.gmInfiniteMoney) },
                                            shape = RoundedCornerShape(3.dp),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text(
                                                if (wallet.gmInfiniteMoney) "GM ∞ ON" else "GM ∞",
                                                fontFamily = IbmPlexMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                color = TacticalAmber
                                            )
                                        }
                                    }
                                    if (onGrantDollars != null) {
                                        listOf(1000 to "+$1K", 10000 to "+$10K").forEach { (amt, lbl) ->
                                            OutlinedButton(
                                                onClick = { onGrantDollars(amt) },
                                                shape = RoundedCornerShape(3.dp),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text(lbl, fontFamily = IbmPlexMonoFontFamily, fontWeight = FontWeight.Bold, color = TacticalEmerald)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        MART_ITEMS.forEach { item ->
                            item(key = item.name) {
                                val ownedQty = wallet.countOf(SessionWalletSnapshot.itemKey(item.name))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(TacticalPanel)
                                        .border(1.dp, TacticalBorder, RoundedCornerShape(3.dp))
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val accent = item.accent()
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(32.dp)
                                            .background(accent.copy(alpha = 0.16f), RoundedCornerShape(3.dp))
                                            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(3.dp))
                                    ) {
                                        Icon(item.icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (ownedQty > 0) "${item.name}  ×$ownedQty" else item.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = IceWhite
                                        )
                                        Text(item.effect, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            var bought = 0
                                            repeat(5) {
                                                if (onPurchaseItem(item.name, item.price)) bought++
                                                else return@repeat
                                            }
                                            if (bought > 0) {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                onShowMessage("Bought ${bought}× ${item.name}!")
                                            } else {
                                                onShowMessage("Not enough PokéDollars for ${item.name}.")
                                            }
                                        },
                                        enabled = wallet.canAfford(item.price * 5),
                                        shape = RoundedCornerShape(3.dp),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("mart_buy5_${item.name.lowercase().replace(" ", "_")}")
                                    ) {
                                        Text(
                                            "×5",
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = IbmPlexMonoFontFamily,
                                            fontSize = 11.sp,
                                            color = if (wallet.canAfford(item.price * 5)) ScannerCyan else SlateMuted
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            if (onPurchaseItem(item.name, item.price)) {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = TacticalAmber,
                                            contentColor = DarkInk
                                        ),
                                        enabled = wallet.canAfford(item.price),
                                        shape = RoundedCornerShape(3.dp),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("mart_buy_${item.name.lowercase().replace(" ", "_")}")
                                    ) {
                                        Text(
                                            if (wallet.gmInfiniteMoney) "FREE" else "$${item.price}",
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = IbmPlexMonoFontFamily
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Quest Board Rumor Plaque
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(TacticalPanel)
                                .border(1.dp, TacticalBorder, RoundedCornerShape(3.dp))
                                .padding(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.AutoMirrored.Rounded.Assignment, contentDescription = null, tint = TacticalAmber, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "LOCAL BOARD & RUMORS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TacticalAmber,
                                    fontFamily = IbmPlexMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .clickable { rumorIndex = (rumorIndex + 1) % rumors.size }
                                        .padding(horizontal = 12.dp)
                                        .testTag("town_rumor_next_btn")
                                ) {
                                    Text(
                                        "NEXT",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ScannerCyan,
                                        fontFamily = IbmPlexMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(rumors[rumorIndex], style = MaterialTheme.typography.bodySmall, color = IceWhite)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DistrictTileButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    badgeLabel: String? = null,
    hpFraction: Float? = null,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .heightIn(min = 76.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(TacticalPanel)
            .border(1.5.dp, accent.copy(alpha = 0.72f), RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Column(horizontalAlignment = Alignment.Start, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
                if (badgeLabel != null) {
                    Text(
                        text = badgeLabel,
                        fontFamily = IbmPlexMonoFontFamily,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkInk,
                        modifier = Modifier
                            .background(TacticalEmerald, RoundedCornerShape(2.dp))
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = IceWhite, fontFamily = IbmPlexMonoFontFamily)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = SlateMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (hpFraction != null) {
                Spacer(Modifier.height(5.dp))
                val barCol = when {
                    hpFraction > 0.5f -> TacticalEmerald
                    hpFraction > 0.25f -> TacticalAmber
                    else -> SensorCrimson
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .background(TacticalSurface, RoundedCornerShape(2.dp))
                            .border(0.5.dp, TacticalBorder, RoundedCornerShape(2.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(hpFraction)
                                .height(5.dp)
                                .background(barCol, RoundedCornerShape(2.dp))
                        )
                    }
                    Text(
                        text = "${(hpFraction * 100).toInt()}%",
                        fontFamily = IbmPlexMonoFontFamily,
                        fontSize = 9.sp,
                        color = barCol,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
