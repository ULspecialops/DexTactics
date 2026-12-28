package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.AtlasArtStyle
import com.example.domain.TtrpgPinCategory
import com.example.domain.WorldSeason
import com.example.ui.theme.IbmPlexMonoFontFamily
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SlateLight
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalPanel
import com.example.ui.theme.TacticalSurface

/**
 * Categorized DS-styled modal sheet for toggling Atlas overlays, pin filters,
 * visual style, performance profile, ambient audio, and inspecting legend swatches.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AtlasLayersSheet(
    regionName: String,
    activeLayerLabel: String,
    perfTierName: String,
    artStyle: AtlasArtStyle,
    activeSeason: WorldSeason,
    gmView: Boolean,
    showHabitatZones: Boolean,
    showMigrations: Boolean,
    showFactionBorders: Boolean,
    showWonders: Boolean,
    showWeatherFx: Boolean,
    enablePinClustering: Boolean,
    showFilterStrip: Boolean,
    layerFilter: PinLayerFilter,
    ambientAudioEnabled: Boolean,
    ambientProfileLabel: String,
    onToggleHabitatZones: () -> Unit,
    onToggleMigrations: () -> Unit,
    onToggleFactionBorders: () -> Unit,
    onToggleWonders: () -> Unit,
    onToggleWeatherFx: () -> Unit,
    onTogglePinClustering: () -> Unit,
    onToggleFilterStrip: () -> Unit,
    onToggleGmView: () -> Unit,
    onSelectPinFilter: (PinLayerFilter) -> Unit,
    onCycleSeason: () -> Unit,
    onCycleArtStyle: () -> Unit,
    onOpenPerfDialog: () -> Unit,
    onToggleAmbientAudio: () -> Unit,
    audioSettings: com.example.domain.AudioMixerSettings? = null,
    onUpdateAudio: (((com.example.domain.AudioMixerSettings) -> com.example.domain.AudioMixerSettings) -> Unit)? = null,
    onResetZoom: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = TacticalSurface,
            border = BorderStroke(1.5.dp, TacticalBorder),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(horizontal = 12.dp, vertical = 20.dp)
                .testTag("atlas_layers_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "LAYERS & DISPLAY",
                            fontFamily = IbmPlexMonoFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = ScannerCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$regionName · $activeLayerLabel · $perfTierName",
                            fontFamily = IbmPlexMonoFontFamily,
                            fontSize = 10.sp,
                            color = SlateMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("atlas_layers_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close layers sheet",
                            tint = SlateLight
                        )
                    }
                }

                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(TacticalBorder))

                // Map Overlays section
                SectionHeader("MAP OVERLAYS")
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        OverlayToggleChip(
                            label = "Habitats",
                            active = showHabitatZones,
                            accent = TacticalEmerald,
                            onClick = onToggleHabitatZones,
                            modifier = Modifier.weight(1f).testTag("layers_toggle_habitats")
                        )
                        OverlayToggleChip(
                            label = "Migrations",
                            active = showMigrations,
                            accent = ScannerCyan,
                            onClick = onToggleMigrations,
                            modifier = Modifier.weight(1f).testTag("layers_toggle_migrations")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        OverlayToggleChip(
                            label = "Borders",
                            active = showFactionBorders,
                            accent = TacticalAmber,
                            onClick = onToggleFactionBorders,
                            modifier = Modifier.weight(1f).testTag("layers_toggle_borders")
                        )
                        OverlayToggleChip(
                            label = "Wonders",
                            active = showWonders,
                            accent = ScannerCyan,
                            onClick = onToggleWonders,
                            modifier = Modifier.weight(1f).testTag("layers_toggle_wonders")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        OverlayToggleChip(
                            label = "Weather FX",
                            active = showWeatherFx,
                            accent = TacticalEmerald,
                            onClick = onToggleWeatherFx,
                            modifier = Modifier.weight(1f).testTag("layers_toggle_weather")
                        )
                        OverlayToggleChip(
                            label = "Clusters",
                            active = enablePinClustering,
                            accent = TacticalAmber,
                            onClick = onTogglePinClustering,
                            modifier = Modifier.weight(1f).testTag("layers_toggle_clusters")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        OverlayToggleChip(
                            label = "Filter Bar",
                            active = showFilterStrip,
                            accent = SlateLight,
                            onClick = onToggleFilterStrip,
                            modifier = Modifier.weight(1f).testTag("layers_toggle_filter_strip")
                        )
                        OverlayToggleChip(
                            label = if (gmView) "GM View" else "Player View",
                            active = gmView,
                            accent = TacticalAmber,
                            onClick = onToggleGmView,
                            modifier = Modifier.weight(1f).testTag("layers_toggle_gm_view")
                        )
                    }
                }

                // Pin Filters section
                SectionHeader("PIN FILTERS")
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PinLayerFilter.entries.forEach { filter ->
                        val active = layerFilter == filter
                        Surface(
                            shape = RoundedCornerShape(3.dp),
                            color = if (active) ScannerCyan.copy(alpha = 0.20f) else TacticalPanel,
                            border = BorderStroke(
                                width = if (active) 1.5.dp else 1.dp,
                                color = if (active) ScannerCyan else TacticalBorder
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(3.dp))
                                .clickable { onSelectPinFilter(filter) }
                                .testTag("layers_pin_filter_${filter.name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .height(48.dp)
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = filter.label,
                                    fontFamily = IbmPlexMonoFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) ScannerCyan else SlateLight,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(TacticalBorder))

                // Quick Display / Style / Audio row
                SectionHeader("DISPLAY, STYLE & AUDIO")
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        QuickActionButton(
                            label = "Season: ${activeSeason.displayName}",
                            accent = TacticalAmber,
                            icon = { Icon(Icons.Rounded.Public, contentDescription = null, tint = TacticalAmber, modifier = Modifier.size(16.dp)) },
                            onClick = onCycleSeason,
                            modifier = Modifier.weight(1f).testTag("layers_cycle_season_btn")
                        )
                        QuickActionButton(
                            label = "Style: ${artStyle.shortLabel}",
                            accent = ScannerCyan,
                            icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ScannerCyan, modifier = Modifier.size(16.dp)) },
                            onClick = onCycleArtStyle,
                            modifier = Modifier.weight(1f).testTag("layers_cycle_style_btn")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        QuickActionButton(
                            label = "Perf: $perfTierName",
                            accent = TacticalEmerald,
                            icon = { Icon(Icons.Rounded.Speed, contentDescription = null, tint = TacticalEmerald, modifier = Modifier.size(16.dp)) },
                            onClick = {
                                onDismiss()
                                onOpenPerfDialog()
                            },
                            modifier = Modifier.weight(1f).testTag("layers_perf_btn")
                        )
                        QuickActionButton(
                            label = "Reset Zoom",
                            accent = SlateLight,
                            icon = { Icon(Icons.Rounded.CenterFocusStrong, contentDescription = null, tint = SlateLight, modifier = Modifier.size(16.dp)) },
                            onClick = {
                                onResetZoom()
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f).testTag("layers_reset_zoom_btn")
                        )
                    }
                    QuickActionButton(
                        label = if (ambientAudioEnabled) "Ambient Audio: ON ($ambientProfileLabel)" else "Ambient Audio: OFF",
                        accent = if (ambientAudioEnabled) ScannerCyan else SlateMuted,
                        icon = {
                            Icon(
                                if (ambientAudioEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                contentDescription = null,
                                tint = if (ambientAudioEnabled) ScannerCyan else SlateMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        onClick = onToggleAmbientAudio,
                        modifier = Modifier.fillMaxWidth().testTag("atlas_ambient_audio_toggle")
                    )
                    if (audioSettings != null && onUpdateAudio != null) {
                        com.example.ui.components.AudioMixerPanel(
                            audio = audioSettings,
                            onUpdateAudio = onUpdateAudio
                        )
                    }
                }

                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(TacticalBorder))

                // Legend Swatches
                SectionHeader("LEGEND")
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LegendSwatch("Town", Color(TtrpgPinCategory.TOWN.colorArgb))
                    LegendSwatch("Gym", Color(TtrpgPinCategory.GYM.colorArgb))
                    LegendSwatch("Dungeon", Color(TtrpgPinCategory.DUNGEON.colorArgb))
                    LegendSwatch("Shrine", Color(TtrpgPinCategory.SHRINE.colorArgb))
                    LegendSwatch("Habitat", TacticalEmerald)
                    LegendSwatch("Migration", ScannerCyan)
                    LegendSwatch("Border", TacticalAmber)
                    LegendSwatch("Note", Color(TtrpgPinCategory.GM_NOTE.colorArgb))
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        fontFamily = IbmPlexMonoFontFamily,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        color = SlateMuted,
        letterSpacing = 0.8.sp
    )
}

@Composable
private fun OverlayToggleChip(
    label: String,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(3.dp),
        color = if (active) accent.copy(alpha = 0.16f) else TacticalPanel,
        border = BorderStroke(
            width = if (active) 1.5.dp else 1.dp,
            color = if (active) accent else TacticalBorder
        ),
        modifier = modifier
            .clip(RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(if (active) accent else SlateMuted.copy(alpha = 0.35f), RoundedCornerShape(2.dp))
                    .border(1.dp, if (active) IceWhite else TacticalBorder, RoundedCornerShape(2.dp))
            )
            Text(
                text = label,
                fontFamily = IbmPlexMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = if (active) IceWhite else SlateMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (active) "ON" else "OFF",
                fontFamily = IbmPlexMonoFontFamily,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = if (active) accent else SlateMuted.copy(alpha = 0.7f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QuickActionButton(
    label: String,
    accent: Color,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(3.dp),
        color = TacticalPanel,
        border = BorderStroke(1.dp, TacticalBorder),
        modifier = modifier
            .clip(RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .height(48.dp)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            icon()
            Text(
                text = label,
                fontFamily = IbmPlexMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (accent == SlateMuted) SlateMuted else IceWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LegendSwatch(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, RoundedCornerShape(2.dp))
                .border(1.dp, IceWhite.copy(alpha = 0.7f), RoundedCornerShape(2.dp))
        )
        Text(
            text = label,
            fontFamily = IbmPlexMonoFontFamily,
            fontSize = 10.sp,
            color = SlateLight,
            maxLines = 1
        )
    }
}
