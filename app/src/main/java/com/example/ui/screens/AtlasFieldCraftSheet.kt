package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Route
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.AtlasCampEventRoller
import com.example.domain.AtlasCampsite
import com.example.domain.AtlasCustomRoute
import com.example.domain.AtlasFieldNote
import com.example.domain.AtlasRegionOverlays
import com.example.domain.AtlasRouteStyle
import com.example.domain.AtlasTerritoryOverlay
import com.example.domain.TileCoord
import com.example.domain.TtrpgBiome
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

/**
 * Compact tabletop Field Craft dialog for managing in-map Party Campsites, Quick Field Notes,
 * Custom Route lines, Territory Shading, and Breadcrumb trails (all Room-v14-safe!).
 */
@Composable
fun AtlasFieldCraftDialog(
    overlays: AtlasRegionOverlays,
    partyX: Int,
    partyY: Int,
    partyTeamId: Long,
    currentBiome: TtrpgBiome,
    regionPins: List<TtrpgPin>,
    showRoutes: Boolean,
    showTerritories: Boolean,
    showBreadcrumbs: Boolean,
    showCampsites: Boolean,
    showNotes: Boolean,
    enableClustering: Boolean,
    onToggleRoutes: () -> Unit,
    onToggleTerritories: () -> Unit,
    onToggleBreadcrumbs: () -> Unit,
    onToggleCampsites: () -> Unit,
    onToggleNotes: () -> Unit,
    onToggleClustering: () -> Unit,
    onUpdateOverlays: (AtlasRegionOverlays, String) -> Unit,
    onFocusTile: (Int, Int, Float) -> Unit,
    onDismiss: () -> Unit,
    onEnsureLayerVisible: (String) -> Unit = {}
) {
    var tab by remember { mutableIntStateOf(0) }
    var noteTitle by remember { mutableStateOf("") }
    var noteBody by remember { mutableStateOf("") }
    var campName by remember { mutableStateOf("Camp ($partyX,$partyY)") }
    var campNameDirty by remember { mutableStateOf(false) }
    var routeName by remember { mutableStateOf("Trail ${overlays.routes.size + 1}") }
    var routeNameDirty by remember { mutableStateOf(false) }
    var routeStyle by remember { mutableStateOf(AtlasRouteStyle.ROAD) }
    var territoryName by remember { mutableStateOf("Zone ${overlays.territories.size + 1}") }
    var territoryNameDirty by remember { mutableStateOf(false) }
    var territoryRadius by remember { mutableIntStateOf(8) }
    var territoryColor by remember { mutableStateOf(0xFF3D7AB8L) }

    LaunchedEffect(partyX, partyY) {
        if (!campNameDirty) campName = "Camp ($partyX,$partyY)"
    }
    LaunchedEffect(overlays.routes.size) {
        if (!routeNameDirty) routeName = "Trail ${overlays.routes.size + 1}"
    }
    LaunchedEffect(overlays.territories.size) {
        if (!territoryNameDirty) territoryName = "Zone ${overlays.territories.size + 1}"
    }

    val territoryColors = remember {
        listOf(0xFF3D7AB8L, 0xFF4E9A5AL, 0xFFC84B4BL, 0xFFC9983AL, 0xFF7C3AEDL)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 560.dp)
                .clip(RoundedCornerShape(4.dp))
                .border(1.5.dp, TacticalAmber, RoundedCornerShape(4.dp))
                .testTag("atlas_field_craft_dialog"),
            color = TacticalPanel
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Explore, contentDescription = null, tint = TacticalAmber, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Field Craft",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = IceWhite,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "($partyX, $partyY)",
                        fontFamily = IbmPlexMonoFontFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = ScannerCyan
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("field_craft_close_btn")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close Field Craft", tint = IceWhite)
                    }
                }

                // Layer & clustering toggles strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(selected = enableClustering, onClick = onToggleClustering, label = { Text("Cluster") })
                    FilterChip(selected = showRoutes, onClick = onToggleRoutes, label = { Text("Routes") })
                    FilterChip(selected = showTerritories, onClick = onToggleTerritories, label = { Text("Zones") })
                    FilterChip(selected = showBreadcrumbs, onClick = onToggleBreadcrumbs, label = { Text("Trail") })
                    FilterChip(selected = showCampsites, onClick = onToggleCampsites, label = { Text("Camps") })
                    FilterChip(selected = showNotes, onClick = onToggleNotes, label = { Text("Notes") })
                }

                // Section tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Camp", "Notes", "Routes", "Zones").forEachIndexed { idx, label ->
                        FilterChip(
                            selected = tab == idx,
                            onClick = { tab = idx },
                            label = { Text(label) },
                            modifier = Modifier.testTag("field_craft_tab_${label.lowercase()}")
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = TacticalBorder)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (tab) {
                        0 -> {
                            OutlinedTextField(
                                value = campName,
                                onValueChange = { campName = it.take(28); campNameDirty = true },
                                label = { Text("Campsite name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (!showCampsites) {
                                Text("Camps layer is currently hidden — setting a camp will turn it on.", style = MaterialTheme.typography.labelSmall, color = TacticalAmber)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = {
                                        val event = AtlasCampEventRoller.roll(currentBiome, 1, System.nanoTime())
                                        val camp = AtlasCampsite(
                                            id = "camp_${System.currentTimeMillis()}",
                                            name = campName.ifBlank { "Camp ($partyX,$partyY)" },
                                            tileX = partyX,
                                            tileY = partyY,
                                            teamId = partyTeamId,
                                            rationsSpent = 1,
                                            lastEventSummary = event,
                                            createdAtMs = System.currentTimeMillis()
                                        )
                                        val turnedOn = if (!showCampsites) {
                                            onToggleCampsites()
                                            onEnsureLayerVisible("camps")
                                            " (Camps layer enabled)"
                                        } else ""
                                        campNameDirty = false
                                        onUpdateOverlays(
                                            overlays.copy(campsites = (listOf(camp) + overlays.campsites).take(AtlasRegionOverlays.MAX_CAMPSITES)),
                                            "Camp set: $event$turnedOn"
                                        )
                                    },
                                    modifier = Modifier.weight(1f).testTag("field_craft_set_camp_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = TacticalAmber, contentColor = DarkInk)
                                ) {
                                    Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Set Camp")
                                }
                                OutlinedButton(
                                    onClick = {
                                        onUpdateOverlays(overlays.clearBreadcrumbs(), "Cleared party trails")
                                    },
                                    modifier = Modifier.testTag("field_craft_clear_trails_btn")
                                ) { Text("Clear Trail") }
                            }
                            if (overlays.campsites.isEmpty()) {
                                Text("No campsites placed yet. Set one at your party tile to log rest & camp rolls.", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                            } else {
                                overlays.campsites.forEach { camp ->
                                    Surface(color = TacticalSurface, shape = RoundedCornerShape(4.dp), modifier = Modifier.fillMaxWidth().border(1.dp, TacticalBorder, RoundedCornerShape(4.dp))) {
                                        Row(modifier = Modifier.padding(8.dp).clickable { onFocusTile(camp.tileX, camp.tileY, 2.5f); onDismiss() }, verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("${camp.name} · (${camp.tileX},${camp.tileY})", style = MaterialTheme.typography.labelLarge, color = TacticalAmber, fontWeight = FontWeight.Bold)
                                                Text(camp.lastEventSummary, style = MaterialTheme.typography.bodySmall, color = IceWhite)
                                            }
                                            IconButton(onClick = {
                                                onUpdateOverlays(overlays.copy(campsites = overlays.campsites.filterNot { it.id == camp.id }), "Removed ${camp.name}")
                                            }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "Delete campsite", tint = SensorCrimson)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            OutlinedTextField(
                                value = noteTitle,
                                onValueChange = { noteTitle = it.take(32) },
                                label = { Text("Quick note title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = noteBody,
                                onValueChange = { noteBody = it.take(180) },
                                label = { Text("Clue, encounter prep, or reminder") },
                                maxLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (!showNotes) {
                                Text("Notes layer is currently hidden — pinning a note will turn it on.", style = MaterialTheme.typography.labelSmall, color = TacticalAmber)
                            }
                            Button(
                                onClick = {
                                    val note = AtlasFieldNote(
                                        id = "note_${System.currentTimeMillis()}",
                                        title = noteTitle.ifBlank { "Field Note" },
                                        body = noteBody.ifBlank { "Marked at ($partyX, $partyY)" },
                                        tileX = partyX,
                                        tileY = partyY,
                                        createdAtMs = System.currentTimeMillis()
                                    )
                                    noteTitle = ""
                                    noteBody = ""
                                    val turnedOn = if (!showNotes) {
                                        onToggleNotes()
                                        onEnsureLayerVisible("notes")
                                        " (Notes layer enabled)"
                                    } else ""
                                    onUpdateOverlays(
                                        overlays.copy(notes = (listOf(note) + overlays.notes).take(AtlasRegionOverlays.MAX_NOTES)),
                                        "Pinned field note at ($partyX, $partyY)$turnedOn"
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().testTag("field_craft_add_note_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = ScannerCyan, contentColor = DarkInk)
                            ) {
                                Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Pin Note Here")
                            }
                            if (overlays.notes.isEmpty()) {
                                Text("No quick notes pinned yet.", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                            } else {
                                overlays.notes.forEach { n ->
                                    Surface(color = TacticalSurface, shape = RoundedCornerShape(4.dp), modifier = Modifier.fillMaxWidth().border(1.dp, TacticalBorder, RoundedCornerShape(4.dp))) {
                                        Row(modifier = Modifier.padding(8.dp).clickable { onFocusTile(n.tileX, n.tileY, 2.5f); onDismiss() }, verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("${n.title} · (${n.tileX},${n.tileY})", style = MaterialTheme.typography.labelLarge, color = ScannerCyan, fontWeight = FontWeight.Bold)
                                                Text(n.body, style = MaterialTheme.typography.bodySmall, color = IceWhite)
                                            }
                                            IconButton(onClick = {
                                                onUpdateOverlays(overlays.copy(notes = overlays.notes.filterNot { it.id == n.id }), "Removed note")
                                            }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "Delete note", tint = SensorCrimson)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        2 -> {
                            OutlinedTextField(
                                value = routeName,
                                onValueChange = { routeName = it.take(28); routeNameDirty = true },
                                label = { Text("Custom route name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (!showRoutes) {
                                Text("Routes layer is currently hidden — adding a route will turn it on.", style = MaterialTheme.typography.labelSmall, color = TacticalAmber)
                            }
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                AtlasRouteStyle.entries.forEach { s ->
                                    FilterChip(selected = routeStyle == s, onClick = { routeStyle = s }, label = { Text(s.label) })
                                }
                            }
                            val nearestTarget = regionPins.minByOrNull {
                                val dx = it.tileX - partyX; val dy = it.tileY - partyY
                                if (dx == 0 && dy == 0) Int.MAX_VALUE else dx * dx + dy * dy
                            }
                            Button(
                                onClick = {
                                    val end = nearestTarget?.let { TileCoord(it.tileX, it.tileY) }
                                        ?: TileCoord((partyX + 10).coerceAtLeast(0), (partyY + 6).coerceAtLeast(0))
                                    val route = AtlasCustomRoute(
                                        id = "rt_${System.currentTimeMillis()}",
                                        name = routeName.ifBlank { "Route ${overlays.routes.size + 1}" },
                                        style = routeStyle,
                                        colorArgb = routeStyle.defaultColorArgb,
                                        difficultyLabel = "Normal",
                                        waypoints = listOf(TileCoord(partyX, partyY), end)
                                    )
                                    routeNameDirty = false
                                    routeName = "Trail ${overlays.routes.size + 2}"
                                    val turnedOn = if (!showRoutes) {
                                        onToggleRoutes()
                                        onEnsureLayerVisible("routes")
                                        " (Routes layer enabled)"
                                    } else ""
                                    onUpdateOverlays(
                                        overlays.copy(routes = (listOf(route) + overlays.routes).take(AtlasRegionOverlays.MAX_ROUTES)),
                                        "Added ${route.style.label}: ${route.name}$turnedOn"
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().testTag("field_craft_add_route_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = TacticalEmerald, contentColor = DarkInk)
                            ) {
                                Icon(Icons.Rounded.Route, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (nearestTarget != null) "Link Party → ${nearestTarget.title}" else "Create Route From Party")
                            }
                            if (overlays.routes.isEmpty()) {
                                Text("No custom routes drawn yet.", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                            } else {
                                overlays.routes.forEach { r ->
                                    Surface(color = TacticalSurface, shape = RoundedCornerShape(4.dp), modifier = Modifier.fillMaxWidth().border(1.dp, TacticalBorder, RoundedCornerShape(4.dp))) {
                                        Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Box(modifier = Modifier.size(12.dp).background(Color(r.colorArgb), RoundedCornerShape(2.dp)))
                                            Spacer(Modifier.width(8.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(r.name, style = MaterialTheme.typography.labelLarge, color = IceWhite, fontWeight = FontWeight.Bold)
                                                Text("${r.style.label} · ${r.waypoints.size} waypoints", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                                            }
                                            IconButton(onClick = {
                                                onUpdateOverlays(overlays.copy(routes = overlays.routes.filterNot { it.id == r.id }), "Removed ${r.name}")
                                            }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "Delete route", tint = SensorCrimson)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            OutlinedTextField(
                                value = territoryName,
                                onValueChange = { territoryName = it.take(28); territoryNameDirty = true },
                                label = { Text("Territory / faction zone") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (!showTerritories) {
                                Text("Zones layer is currently hidden — adding a zone will turn it on.", style = MaterialTheme.typography.labelSmall, color = TacticalAmber)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                listOf(5, 8, 12, 16).forEach { rad ->
                                    FilterChip(selected = territoryRadius == rad, onClick = { territoryRadius = rad }, label = { Text("R$rad") })
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                territoryColors.forEach { col ->
                                    Surface(
                                        onClick = { territoryColor = col },
                                        shape = RoundedCornerShape(4.dp),
                                        color = Color(col),
                                        modifier = Modifier
                                            .size(36.dp)
                                            .border(if (territoryColor == col) 2.5.dp else 1.dp, if (territoryColor == col) IceWhite else TacticalBorder, RoundedCornerShape(4.dp))
                                    ) {}
                                }
                            }
                            Button(
                                onClick = {
                                    val zone = AtlasTerritoryOverlay(
                                        id = "zone_${System.currentTimeMillis()}",
                                        name = territoryName.ifBlank { "Zone ${overlays.territories.size + 1}" },
                                        colorArgb = territoryColor,
                                        centerX = partyX,
                                        centerY = partyY,
                                        radiusTiles = territoryRadius
                                    )
                                    territoryNameDirty = false
                                    territoryName = "Zone ${overlays.territories.size + 2}"
                                    val turnedOn = if (!showTerritories) {
                                        onToggleTerritories()
                                        onEnsureLayerVisible("territories")
                                        " (Zones layer enabled)"
                                    } else ""
                                    onUpdateOverlays(
                                        overlays.copy(territories = (listOf(zone) + overlays.territories).take(AtlasRegionOverlays.MAX_TERRITORIES)),
                                        "Added territory zone: ${zone.name}$turnedOn"
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().testTag("field_craft_add_zone_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(territoryColor), contentColor = IceWhite)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Territory Zone Here")
                            }
                            if (overlays.territories.isEmpty()) {
                                Text("No territory zones marked yet.", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                            } else {
                                overlays.territories.forEach { z ->
                                    Surface(color = TacticalSurface, shape = RoundedCornerShape(4.dp), modifier = Modifier.fillMaxWidth().border(1.dp, TacticalBorder, RoundedCornerShape(4.dp))) {
                                        Row(modifier = Modifier.padding(8.dp).clickable { onFocusTile(z.centerX, z.centerY, 1.8f); onDismiss() }, verticalAlignment = Alignment.CenterVertically) {
                                            Box(modifier = Modifier.size(12.dp).background(Color(z.colorArgb), RoundedCornerShape(2.dp)))
                                            Spacer(Modifier.width(8.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(z.name, style = MaterialTheme.typography.labelLarge, color = IceWhite, fontWeight = FontWeight.Bold)
                                                Text("(${z.centerX},${z.centerY}) · R${z.radiusTiles}", style = MaterialTheme.typography.bodySmall, color = SlateMuted, fontFamily = IbmPlexMonoFontFamily)
                                            }
                                            IconButton(onClick = {
                                                onUpdateOverlays(overlays.copy(territories = overlays.territories.filterNot { it.id == z.id }), "Removed ${z.name}")
                                            }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "Delete zone", tint = SensorCrimson)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
