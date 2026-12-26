package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.LeaderPokemonSlot
import com.example.domain.LocationDossier
import com.example.domain.TownService
import com.example.domain.TtrpgPin
import com.example.domain.TtrpgPinCategory
import com.example.domain.TtrpgRegion
import com.example.domain.TtrpgRouteLabel
import com.example.domain.artworkUrlFor
import com.example.ui.components.PokemonArtwork
import com.example.ui.components.TypeBadge
import com.example.ui.theme.DarkInk
import com.example.ui.theme.IbmPlexMonoFontFamily
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.SlateLight
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalPanel
import com.example.ui.theme.TacticalSurface

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LocationDossierDialog(
    pin: TtrpgPin,
    dossier: LocationDossier,
    shinyMode: Boolean,
    onMovePartyHere: () -> Unit,
    onChallengeLeader: (String, List<LeaderPokemonSlot>) -> Unit,
    onExploreDungeon: (() -> Unit)? = null,
    onOpenPokemonDossier: (Int) -> Unit,
    onEditPin: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = Color(pin.category.colorArgb)
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f).clip(RoundedCornerShape(4.dp)).border(1.5.dp, TacticalBorder, RoundedCornerShape(4.dp)),
            color = TacticalSurface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.size(40.dp).clip(CircleShape).background(accent),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(pin.category.code.take(1), color = Color.White, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pin.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = IceWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "${pin.category.label} · Lv.${pin.recommendedLevel} · (${pin.tileX}, ${pin.tileY})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SlateMuted,
                                    fontFamily = IbmPlexMonoFontFamily
                                )
                            }
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close dossier", tint = SlateMuted)
                    }
                }

                if (pin.specialtyType != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        TypeBadge(pin.specialtyType)
                        if (dossier.badgeName.isNotBlank()) {
                            Surface(shape = RoundedCornerShape(8.dp), color = TacticalAmber.copy(alpha = 0.16f)) {
                                Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = TacticalAmber, modifier = Modifier.size(14.dp))
                                    Text(dossier.badgeName, style = MaterialTheme.typography.labelSmall, color = TacticalAmber, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                if (dossier.flavorText.isNotBlank()) {
                    Text(dossier.flavorText, style = MaterialTheme.typography.bodySmall, color = SlateLight)
                }

                // Gym Leader / Champion Card
                if (dossier.leaderName.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = TacticalPanel,
                        modifier = Modifier.fillMaxWidth().border(1.dp, accent.copy(alpha = 0.3f), RoundedCornerShape(3.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(dossier.leaderName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = IceWhite)
                                    Text(dossier.leaderTitle, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold)
                                }
                                if (dossier.badgeName.isNotBlank() && pin.specialtyType == null) {
                                    Text(dossier.badgeName, style = MaterialTheme.typography.labelSmall, color = TacticalAmber, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (dossier.leaderQuote.isNotBlank()) {
                                Text("“${dossier.leaderQuote}”", style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic, color = SlateLight)
                            }

                            if (dossier.leaderTeam.isNotEmpty()) {
                                HorizontalDivider(color = TacticalBorder)
                                Text("Signature Team (${dossier.leaderTeam.size})", style = MaterialTheme.typography.labelMedium, color = IceWhite, fontWeight = FontWeight.Bold)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    dossier.leaderTeam.forEach { slot ->
                                        Surface(
                                            shape = RoundedCornerShape(3.dp),
                                            color = TacticalSurface,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(3.dp))
                                                .clickable { onOpenPokemonDossier(slot.pokemonId) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                PokemonArtwork(url = artworkUrlFor(slot.pokemonId, shinyMode), contentDescription = slot.displayName, size = 34.dp)
                                                Column {
                                                    Text(slot.displayName, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = IceWhite)
                                                    Text("Lv.${slot.level}${if (slot.role == "Ace") " ACE" else ""}", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = if (slot.role == "Ace") TacticalAmber else SlateMuted)
                                                }
                                            }
                                        }
                                    }
                                }

                                Button(
                                    onClick = { onChallengeLeader("${dossier.leaderName} (${pin.title})", dossier.leaderTeam) },
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("atlas_challenge_leader_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = SensorCrimson, contentColor = DarkInk),
                                    shape = RoundedCornerShape(3.dp)
                                ) {
                                    Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Battle ${dossier.leaderName}", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Town Services
                if (dossier.services.isNotEmpty()) {
                    Text("Local Services", style = MaterialTheme.typography.labelLarge, color = IceWhite, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        dossier.services.forEach { svc ->
                            val (icon, tint) = when (svc) {
                                TownService.POKE_CENTER -> Icons.Rounded.LocalHospital to SensorCrimson
                                TownService.POKE_MART -> Icons.Rounded.Storefront to ScannerCyan
                                TownService.FERRY -> Icons.Rounded.Navigation to Color(0xFF0284C7)
                                TownService.MOVE_TUTOR -> Icons.Rounded.EmojiEvents to TacticalAmber
                                TownService.DAY_CARE -> Icons.Rounded.Place to TacticalEmerald
                                TownService.BATTLE_CAFE -> Icons.Rounded.LocalFireDepartment to Color(0xFF8B5CF6)
                            }
                            Surface(shape = RoundedCornerShape(10.dp), color = TacticalPanel) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(15.dp))
                                    Text(svc.label, style = MaterialTheme.typography.labelSmall, color = IceWhite, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                if (pin.note.isNotBlank()) {
                    Surface(shape = RoundedCornerShape(3.dp), color = TacticalPanel, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Campaign Notes", style = MaterialTheme.typography.labelSmall, color = SlateMuted, fontWeight = FontWeight.Bold)
                            Text(pin.note, style = MaterialTheme.typography.bodySmall, color = SlateLight)
                        }
                    }
                }

                if (onExploreDungeon != null) {
                    Button(
                        onClick = onExploreDungeon,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("atlas_explore_dungeon_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = TacticalAmber, contentColor = DarkInk),
                        shape = RoundedCornerShape(3.dp)
                    ) {
                        Icon(Icons.Rounded.Navigation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Explore Floor Map (B1F–B3F)", fontWeight = FontWeight.Bold)
                    }
                }

                // Action buttons
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onMovePartyHere,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("atlas_move_party_here_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = ScannerCyan, contentColor = DarkInk),
                        shape = RoundedCornerShape(3.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.DirectionsWalk, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Move Party", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onEditPin,
                        modifier = Modifier.height(48.dp).testTag("atlas_edit_pin_btn"),
                        shape = RoundedCornerShape(3.dp)
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Edit")
                    }
                }
            }
        }
    }
}

private enum class DirectoryFilter(val label: String) {
    ALL("All"),
    TOWNS("Towns"),
    GYMS("Gyms"),
    DUNGEONS("Dungeons"),
    ROUTES("Routes"),
    SECRETS("Secrets")
}

private sealed class DirectoryEntry {
    abstract val label: String
    abstract val tileX: Int
    abstract val tileY: Int
    data class PinItem(val pin: TtrpgPin) : DirectoryEntry() {
        override val label: String = pin.title
        override val tileX: Int = pin.tileX
        override val tileY: Int = pin.tileY
    }
    data class RouteItem(val route: TtrpgRouteLabel) : DirectoryEntry() {
        override val label: String = route.name
        override val tileX: Int = route.tileX
        override val tileY: Int = route.tileY
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LocationDirectoryDialog(
    region: TtrpgRegion,
    pins: List<TtrpgPin>,
    gmView: Boolean,
    onJumpToTile: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(DirectoryFilter.ALL) }

    val entries = remember(pins, region.routeLabels, gmView, query, filter) {
        val visiblePins = pins.filter { gmView || it.discovered }.filter { pin ->
            when (filter) {
                DirectoryFilter.ALL -> true
                DirectoryFilter.TOWNS -> pin.category in setOf(TtrpgPinCategory.TOWN, TtrpgPinCategory.CITY, TtrpgPinCategory.PORT, TtrpgPinCategory.CAMP)
                DirectoryFilter.GYMS -> pin.category in setOf(TtrpgPinCategory.GYM, TtrpgPinCategory.LEAGUE)
                DirectoryFilter.DUNGEONS -> pin.category in setOf(TtrpgPinCategory.DUNGEON, TtrpgPinCategory.DANGER)
                DirectoryFilter.ROUTES -> false
                DirectoryFilter.SECRETS -> pin.category in setOf(TtrpgPinCategory.SHRINE, TtrpgPinCategory.ROAMING, TtrpgPinCategory.GM_NOTE)
            }
        }.map { DirectoryEntry.PinItem(it) }

        val routes = if (filter == DirectoryFilter.ALL || filter == DirectoryFilter.ROUTES) {
            region.routeLabels.map { DirectoryEntry.RouteItem(it) }
        } else emptyList()

        val q = query.trim().lowercase()
        (visiblePins + routes).filter { q.isEmpty() || it.label.lowercase().contains(q) }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f).clip(RoundedCornerShape(4.dp)).border(1.5.dp, TacticalBorder, RoundedCornerShape(4.dp)),
            color = TacticalSurface,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("${region.name} Directory", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = IceWhite)
                        Text("Tap any location to focus camera", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close directory", tint = SlateMuted)
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search towns, gyms, routes…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("atlas_directory_search")
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    DirectoryFilter.entries.forEach { f ->
                        FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(f.label) })
                    }
                }

                if (entries.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = TacticalPanel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, TacticalBorder, RoundedCornerShape(3.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = SlateMuted, modifier = Modifier.size(24.dp))
                            Text(
                                text = "No matching locations",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = IceWhite
                            )
                            Text(
                                text = if (query.isNotBlank()) "Try a different search term or filter." else "No discovered locations in this filter yet.",
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateMuted
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        itemsIndexed(
                            items = entries,
                            key = { idx, item ->
                                when (item) {
                                    is DirectoryEntry.PinItem -> "pin_${item.pin.id}"
                                    is DirectoryEntry.RouteItem -> "route_${item.route.number}_${item.route.name}_${item.route.tileX}_${item.route.tileY}_$idx"
                                }
                            }
                        ) { _, item ->
                        Surface(
                            shape = RoundedCornerShape(3.dp),
                            color = TacticalPanel,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(3.dp))
                                .clickable {
                                    onJumpToTile(item.tileX, item.tileY)
                                    onDismiss()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                when (item) {
                                    is DirectoryEntry.PinItem -> {
                                        Box(
                                            modifier = Modifier.size(32.dp).clip(CircleShape).background(Color(item.pin.category.colorArgb)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(item.pin.category.code.take(1), color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.pin.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = IceWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                "${item.pin.category.label} · Lv.${item.pin.recommendedLevel}${if (!item.pin.discovered) " · Hidden" else ""}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (!item.pin.discovered) TacticalAmber else SlateMuted
                                            )
                                        }
                                    }
                                    is DirectoryEntry.RouteItem -> {
                                        Box(
                                            modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).background(if (item.route.isSea) Color(0xFF0284C7) else ScannerCyan),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Route, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.route.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = IceWhite)
                                            Text(if (item.route.isSea) "Water Route" else "Overland Route", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                                        }
                                    }
                                }
                                Text("(${item.tileX}, ${item.tileY})", style = MaterialTheme.typography.labelSmall, color = SlateMuted, fontFamily = IbmPlexMonoFontFamily)
                            }
                        }
                    }
                }
                }
            }
        }
    }
}
