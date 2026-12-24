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
import androidx.compose.material.icons.rounded.Anchor
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalHospital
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.domain.HarborRouteInfo
import com.example.domain.SessionWalletSnapshot
import com.example.domain.TeamWithMembers
import com.example.domain.TownGymBlueprint
import com.example.domain.TtrpgPin
import com.example.ui.theme.DarkInk
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalPanel
import com.example.ui.theme.TacticalSurface

private data class TownShopItem(val name: String, val price: Int, val effect: String)

private val MART_ITEMS = listOf(
    TownShopItem("Poke Ball", 200, "Standard capture sphere"),
    TownShopItem("Great Ball", 600, "1.5× capture rate"),
    TownShopItem("Super Potion", 700, "Restores 60 HP"),
    TownShopItem("Revive", 2000, "Revives fainted ally (50% HP)"),
    TownShopItem("Escape Rope", 550, "Fast exit from dungeons"),
    TownShopItem("Travel Rations", 300, "+2 overworld march rations")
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
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    var activeShop by remember { mutableStateOf(false) }
    var activeHarbor by remember { mutableStateOf(false) }
    var showTeamHealPicker by remember { mutableStateOf(false) }
    var healFeedback by remember { mutableStateOf<String?>(null) }
    var rumorIndex by remember { mutableIntStateOf(0) }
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

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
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
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("town_close_btn")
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

                    if (healFeedback != null) {
                        item {
                            Text(
                                text = healFeedback!!,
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
                                    fontFamily = FontFamily.Monospace,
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
                                accent = TacticalAmber,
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
                                fontFamily = FontFamily.Monospace,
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
                                    fontFamily = FontFamily.Monospace,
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
                                            Text("SAIL", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = TacticalEmerald)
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
                                fontFamily = FontFamily.Monospace,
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
                                                fontFamily = FontFamily.Monospace,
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
                                                Text(lbl, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = TacticalEmerald)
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
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (ownedQty > 0) "${item.name}  ×$ownedQty" else item.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = IceWhite
                                        )
                                        Text(item.effect, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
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
                                            if (wallet.gmInfiniteMoney) "FREE (∞)" else "$${item.price}",
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace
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
                                    fontFamily = FontFamily.Monospace,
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
                                        fontFamily = FontFamily.Monospace,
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
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .heightIn(min = 72.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(TacticalPanel)
            .border(1.5.dp, accent.copy(alpha = 0.72f), RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Column(horizontalAlignment = Alignment.Start) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(6.dp))
            Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = IceWhite, fontFamily = FontFamily.Monospace)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = SlateMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
