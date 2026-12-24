package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.DayWindow
import com.example.domain.DexLocatorIndex
import com.example.domain.EncounterMethod
import com.example.domain.HabitatHit
import com.example.domain.PokemonTaxonomy
import com.example.domain.artworkUrlFor
import com.example.ui.components.PokemonArtwork
import com.example.ui.components.SpriteRequestFactory
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SilkscreenFontFamily
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalViolet

/**
 * DS Gen 4-5 offline Dex Locator dialog showing every region, biome, encounter method,
 * time-of-day window, and exact % slot odds for a given Pokémon.
 */
@Composable
fun DexLocatorDialog(
    pokemonId: Int,
    pokemonName: String,
    locatorIndex: DexLocatorIndex?,
    shinyMode: Boolean,
    onJumpToRegion: (regionId: String, tileX: Int, tileY: Int, method: EncounterMethod, window: DayWindow) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var methodFilter by remember { mutableStateOf<EncounterMethod?>(null) }
    var windowFilter by remember { mutableStateOf<DayWindow?>(null) }

    val allHits = remember(pokemonId, locatorIndex) {
        locatorIndex?.locate(pokemonId).orEmpty()
    }
    val filteredHits = remember(allHits, methodFilter, windowFilter) {
        allHits.filter { h ->
            (methodFilter == null || h.method == methodFilter) &&
                (windowFilter == null || h.dayWindow == windowFilter)
        }
    }
    val endemicRegion = remember(pokemonId, locatorIndex) {
        locatorIndex?.endemicRegionBySpecies?.get(pokemonId)
    }

    LaunchedEffect(pokemonId, shinyMode) {
        SpriteRequestFactory.prefetchIds(context, listOf(pokemonId), shinyMode, SpriteRequestFactory.SizeBucket.CARD)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = TacticalSurface,
            border = BorderStroke(2.dp, TacticalBorder),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 580.dp)
                .testTag("dex_locator_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianBg)
                        .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PokemonArtwork(artworkUrlFor(pokemonId, shinyMode), pokemonName, 40.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "LOCATOR // #${pokemonId.toString().padStart(3, '0')}",
                            fontFamily = SilkscreenFontFamily,
                            fontSize = 10.sp,
                            color = ScannerCyan
                        )
                        Text(
                            text = pokemonName.uppercase(),
                            fontFamily = SilkscreenFontFamily,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val sub = when {
                            endemicRegion != null -> "ENDEMIC: $endemicRegion"
                            locatorIndex == null || locatorIndex.worldId.isBlank() -> "NO WORLD LOADED"
                            else -> "${allHits.size} SLOTS · ${locatorIndex.season.shortLabel}"
                        }
                        Text(sub, fontFamily = JetBrainsMonoFontFamily, fontSize = 9.5.sp, color = if (endemicRegion != null) TacticalEmerald else SlateMuted)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("dex_locator_close")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close locator")
                    }
                }
                HorizontalDivider(color = TacticalBorder)

                // Method Filter Tabs
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    item(key = "m_all") {
                        LocatorTabChip("ALL", methodFilter == null, ScannerCyan) { methodFilter = null }
                    }
                    items(EncounterMethod.entries, key = { it.name }) { method ->
                        LocatorTabChip(method.shortLabel, methodFilter == method, TacticalEmerald) {
                            methodFilter = if (methodFilter == method) null else method
                        }
                    }
                }

                // DayWindow Filter Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    LocatorTabChip("ALL TIME", windowFilter == null, ScannerCyan) { windowFilter = null }
                    DayWindow.entries.forEach { w ->
                        LocatorTabChip(w.label, windowFilter == w, TacticalAmber) {
                            windowFilter = if (windowFilter == w) null else w
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                HorizontalDivider(color = TacticalBorder.copy(alpha = 0.6f))

                // Results or crisp empty state
                if (locatorIndex == null || locatorIndex.worldId.isBlank()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "GENERATE A WORLD IN ATLAS\nTO SCAN WILD HABITAT SLOTS.",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            color = SlateMuted
                        )
                    }
                } else if (filteredHits.isEmpty()) {
                    val isRestricted = pokemonId in PokemonTaxonomy.nonWildRestrictedIds
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isRestricted) "RESTRICTED / NO WILD SLOTS" else "NO MATCHING SLOTS",
                            fontFamily = SilkscreenFontFamily,
                            fontSize = 11.sp,
                            color = TacticalAmber
                        )
                        Text(
                            text = if (isRestricted) "Obtain via shrine, event, or tabletop GM encounter."
                            else "Try clearing method/time filters or evolving from pre-evo.",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = SlateMuted
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                        contentPadding = PaddingValues(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(
                            items = filteredHits.take(60),
                            key = { "${it.regionId}_${it.biome.name}_${it.method.name}_${it.dayWindow.name}_${it.tileX}_${it.tileY}" }
                        ) { hit ->
                            LocatorHitRow(
                                hit = hit,
                                onJump = {
                                    onJumpToRegion(hit.regionId, hit.tileX, hit.tileY, hit.method, hit.dayWindow)
                                    onDismiss()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LocatorTabChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(3.dp),
        color = if (selected) accent else ObsidianBg,
        border = BorderStroke(1.dp, if (selected) accent else TacticalBorder),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun LocatorHitRow(
    hit: HabitatHit,
    onJump: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(3.dp),
        color = ObsidianBg,
        border = BorderStroke(1.dp, if (hit.isEndemic) TacticalEmerald else if (hit.isMigrating) TacticalViolet else TacticalBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onJump)
            .testTag("locator_hit_${hit.regionId}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = hit.regionName.uppercase(),
                        fontFamily = SilkscreenFontFamily,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (hit.isEndemic) {
                        LocatorTag("ENDEMIC", TacticalEmerald)
                    } else if (hit.isMigrating) {
                        LocatorTag("MIGR", TacticalViolet)
                    }
                }
                Text(
                    text = "${hit.biome.shortLabel} · ${hit.method.shortLabel} · ${hit.dayWindow.label} · LV ${hit.minLevel}-${hit.maxLevel}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.5.sp,
                    color = SlateMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                // Stepped flat % odds bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .background(TacticalSurface)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((hit.ratePercent / 70f).coerceIn(0.06f, 1f))
                            .height(5.dp)
                            .background(
                                when {
                                    hit.ratePercent >= 20 -> TacticalEmerald
                                    hit.ratePercent >= 10 -> ScannerCyan
                                    else -> TacticalAmber
                                }
                            )
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${hit.ratePercent}%",
                    fontFamily = SilkscreenFontFamily,
                    fontSize = 11.sp,
                    color = ScannerCyan
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Place, contentDescription = "Jump to region", tint = TacticalEmerald, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(2.dp))
                    Text("JUMP", fontFamily = JetBrainsMonoFontFamily, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = TacticalEmerald)
                }
            }
        }
    }
}

@Composable
private fun LocatorTag(text: String, color: Color) {
    Surface(shape = RoundedCornerShape(2.dp), color = color) {
        Text(
            text = text,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 7.5.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
        )
    }
}
