package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.domain.BadgePolishTier
import com.example.domain.CampaignBadgeSlot
import com.example.domain.DexLocatorIndex
import com.example.domain.LivingDexStatus
import com.example.domain.LivingDexSummary
import com.example.domain.PokemonEcologyEngine
import com.example.domain.PokemonSummary
import com.example.domain.TeamWithMembers
import com.example.domain.TrainerProfile
import com.example.ui.components.BadgeChimeAudio
import com.example.ui.components.SpriteRequestFactory
import com.example.ui.components.TacticalPanelCard
import com.example.ui.components.rememberSpriteRequest
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.SilkscreenFontFamily
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalViolet
import kotlinx.coroutines.launch

private enum class LivingDexFilter(val label: String) {
    ALL("ALL"),
    MISSING("MISSING"),
    CAUGHT("CAUGHT"),
    SHINY("SHINY"),
    IN_BOX("BOX"),
    ENDEMIC("ENDEMIC")
}

/**
 * Offline DS Gen 4-5 Trainer Card, polishable Badge Case, and PC-Box-style Living Dex tracker.
 * Zero logins, zero cloud sync, strictly persisted in local Room DB v14.
 */
@Composable
fun DsTrainerCardPanel(
    profile: TrainerProfile,
    badges: List<CampaignBadgeSlot>,
    livingDex: LivingDexSummary,
    activeTeam: TeamWithMembers?,
    expeditionCount: Int,
    onSaveProfile: (TrainerProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    var showBack by remember(profile.cardBackDefault) { mutableStateOf(profile.cardBackDefault) }
    var showEditDialog by remember { mutableStateOf(false) }

    val earnedCount = badges.count { it.earned }
    val totalPolished = badges.count { it.earned && it.polishLevel >= 2 }

    // Classic DS Trainer Card tier color by badge count
    val cardAccent = when {
        earnedCount >= 8 -> Color(0xFFD4A024) // Gold
        earnedCount >= 6 -> Color(0xFF7B8CA6) // Silver
        earnedCount >= 4 -> Color(0xFF2E9A74) // Emerald
        earnedCount >= 2 -> Color(0xFF3E78C8) // Cobalt
        else -> ScannerCyan
    }

    if (showEditDialog) {
        var nameInput by remember { mutableStateOf(profile.name) }
        var titleInput by remember { mutableStateOf(profile.title) }
        var mottoInput by remember { mutableStateOf(profile.motto) }
        var moneyInput by remember { mutableStateOf(profile.pokeDollars.toString()) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("EDIT TRAINER CARD", fontFamily = SilkscreenFontFamily, fontSize = 13.sp) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    OutlinedTextField(value = nameInput, onValueChange = { nameInput = it.take(20) }, label = { Text("Name") }, singleLine = true)
                    OutlinedTextField(value = titleInput, onValueChange = { titleInput = it.take(22) }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = mottoInput, onValueChange = { mottoInput = it.take(80) }, label = { Text("Card Note / Motto") }, maxLines = 2)
                    OutlinedTextField(value = moneyInput, onValueChange = { moneyInput = it.filter(Char::isDigit).take(6) }, label = { Text("PokéDollars (max 999,999)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveProfile(
                        profile.copy(
                            name = nameInput.trim().ifBlank { "Ace Trainer" },
                            title = titleInput.trim().ifBlank { "Ace Trainer" },
                            motto = mottoInput.trim(),
                            pokeDollars = moneyInput.toIntOrNull()?.coerceIn(0, com.example.domain.SessionWalletSnapshot.MAX_DOLLARS) ?: profile.pokeDollars
                        )
                    )
                    showEditDialog = false
                }) { Text("SAVE") }
            },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text("CANCEL") } }
        )
    }

    TacticalPanelCard(borderColor = cardAccent, modifier = modifier.testTag("ds_trainer_card")) {
        // Card Header Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (showBack) "TRAINER RECORD" else "TRAINER CARD",
                    fontFamily = SilkscreenFontFamily,
                    fontSize = 11.sp,
                    color = cardAccent
                )
                Text(
                    text = "ID No.${TrainerProfile.formatTrainerId(profile.trainerIdCode)} · ${profile.title.uppercase()}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.sp,
                    color = SlateMuted
                )
            }
            Row {
                IconButton(
                    onClick = { onSaveProfile(profile.copy(badgeChimeEnabled = !profile.badgeChimeEnabled)) },
                    modifier = Modifier.testTag("badge_chime_toggle")
                ) {
                    Icon(
                        if (profile.badgeChimeEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = "Toggle badge polish chime",
                        tint = if (profile.badgeChimeEnabled) cardAccent else SlateMuted
                    )
                }
                IconButton(onClick = { showEditDialog = true }, modifier = Modifier.testTag("trainer_card_edit")) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit trainer card", tint = cardAccent)
                }
                IconButton(onClick = { showBack = !showBack }, modifier = Modifier.testTag("trainer_card_flip")) {
                    Icon(Icons.Rounded.Flip, contentDescription = "Flip trainer card", tint = cardAccent)
                }
            }
        }
        HorizontalDivider(color = cardAccent.copy(alpha = 0.45f), modifier = Modifier.padding(vertical = 6.dp))

        if (!showBack) {
            // FRONT SIDE: Name, Money, Dex, Badges, Active Party Strip
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    CardStatRow("NAME", profile.name)
                    CardStatRow("MONEY", "¥${profile.pokeDollars}")
                    CardStatRow("POKEDEX", "${livingDex.caught} / ${livingDex.total}")
                    CardStatRow("SEEN", "${livingDex.seen}")
                    CardStatRow("BADGES", "$earnedCount / ${badges.size}")
                    CardStatRow("RECORD", "${profile.battleWins}W - ${profile.battleLosses}L")
                }
                // Badge/Rank stamp box
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .background(ObsidianBg, RoundedCornerShape(3.dp))
                        .border(1.5.dp, cardAccent, RoundedCornerShape(3.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$earnedCount", fontFamily = SilkscreenFontFamily, fontSize = 22.sp, color = cardAccent)
                        Text("BADGES", fontFamily = JetBrainsMonoFontFamily, fontSize = 7.5.sp, color = SlateMuted)
                    }
                }
            }
            if (profile.motto.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianBg, RoundedCornerShape(2.dp))
                        .border(1.dp, TacticalBorder, RoundedCornerShape(2.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = profile.motto,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            // Active Party 6-slot mini sprite strip
            val party = activeTeam?.members.orEmpty().take(6)
            if (party.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (slot in 0 until 6) {
                        val m = party.getOrNull(slot)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .background(ObsidianBg, RoundedCornerShape(2.dp))
                                .border(1.dp, TacticalBorder, RoundedCornerShape(2.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (m != null) {
                                val req = rememberSpriteRequest(m.pokemonId, m.isShiny, SpriteRequestFactory.SizeBucket.ICON)
                                AsyncImage(
                                    model = req,
                                    contentDescription = m.speciesName,
                                    filterQuality = FilterQuality.None,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize(0.88f)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // BACK SIDE: Deep Career Record
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                CardStatRow("TOTAL KOS", "${profile.totalKos}")
                CardStatRow("SHINY DEX", "${livingDex.shiny}")
                CardStatRow("IN PC BOX", "${livingDex.inBoxIds.size}")
                CardStatRow("LOGS", "$expeditionCount")
                CardStatRow("POLISHED", "$totalPolished / ${badges.size}")
                CardStatRow("MIGRATIONS", "${profile.migrationsSeen}")
                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = if (profile.cardBackDefault) "DEFAULT: BACK" else "DEFAULT: FRONT",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        color = SlateMuted
                    )
                    Text(
                        text = "PIN SIDE",
                        fontFamily = SilkscreenFontFamily,
                        fontSize = 9.sp,
                        color = cardAccent,
                        modifier = Modifier.clickable {
                            onSaveProfile(profile.copy(cardBackDefault = !profile.cardBackDefault))
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CardStatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontFamily = JetBrainsMonoFontFamily, fontSize = 9.5.sp, color = SlateMuted)
        Text(value, fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

/**
 * Interactive DS Gen 4 Badge Case:
 * Tap/scrub earned badges to polish them from Dull -> Clean -> Gleam -> Mirror with pixel glint lines.
 * Tap locked badge or long-press via button to toggle earned status for GM/tabletop play.
 */
@Composable
fun DsBadgeCasePanel(
    badges: List<CampaignBadgeSlot>,
    chimeEnabled: Boolean,
    onToggleBadgeEarned: (badgeId: String, earned: Boolean) -> Unit,
    onUpdateBadgePolish: (badgeId: String, level: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var selectedBadgeId by remember { mutableStateOf<String?>(null) }
    val selected = badges.firstOrNull { it.id == selectedBadgeId }

    TacticalPanelCard(modifier = modifier.testTag("ds_badge_case")) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("BADGE CASE", fontFamily = SilkscreenFontFamily, fontSize = 11.sp, color = TacticalAmber)
                Text("Tap to toggle · Scrub earned badges to polish", fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = SlateMuted)
            }
            Text(
                "${badges.count { it.earned }}/${badges.size}",
                fontFamily = SilkscreenFontFamily,
                fontSize = 12.sp,
                color = TacticalAmber
            )
        }
        Spacer(Modifier.height(8.dp))

        // Recessed velvet 4x2 Badge Case grid
        val rows = badges.chunked(4)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF231D2E), RoundedCornerShape(3.dp))
                .border(2.dp, Color(0xFF4A3D5C), RoundedCornerShape(3.dp))
                .padding(8.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { slot ->
                            var scrubAccum by remember(slot.id) { mutableFloatStateOf(0f) }
                            val isSelected = slot.id == selectedBadgeId
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .background(Color(0xFF181322), RoundedCornerShape(2.dp))
                                    .border(1.dp, if (isSelected) TacticalAmber else Color(0xFF3A2F4A), RoundedCornerShape(2.dp))
                                    .clickable {
                                        selectedBadgeId = slot.id
                                        if (!slot.earned) {
                                            onToggleBadgeEarned(slot.id, true)
                                            scope.launch { BadgeChimeAudio.playPolishTone(1, chimeEnabled) }
                                        } else {
                                            val nextLv = (slot.polishLevel + 1).coerceAtMost(3)
                                            onUpdateBadgePolish(slot.id, nextLv)
                                            scope.launch { BadgeChimeAudio.playPolishTone(nextLv, chimeEnabled) }
                                        }
                                    }
                                    .pointerInput(slot.id, slot.earned, slot.polishLevel) {
                                        if (!slot.earned) return@pointerInput
                                        detectDragGestures { _, drag ->
                                            scrubAccum += kotlin.math.abs(drag.x) + kotlin.math.abs(drag.y)
                                            if (scrubAccum >= 48f) {
                                                scrubAccum = 0f
                                                val nextLv = (slot.polishLevel + 1).coerceAtMost(3)
                                                if (nextLv != slot.polishLevel) {
                                                    onUpdateBadgePolish(slot.id, nextLv)
                                                    scope.launch { BadgeChimeAudio.playPolishTone(nextLv, chimeEnabled) }
                                                }
                                            }
                                        }
                                    }
                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                                    .testTag("badge_slot_${slot.id}")
                            ) {
                                PixelBadgeEmblem(slot = slot, modifier = Modifier.size(38.dp))
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = slot.title.removeSuffix(" Badge").uppercase(),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 8.sp,
                                    color = if (slot.earned) Color(0xFFF4EFE6) else Color(0xFF6B6278),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (slot.earned) slot.polishTier.label.uppercase() else "LOCK",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 7.sp,
                                    color = if (slot.earned) when (slot.polishTier) {
                                        BadgePolishTier.MIRROR -> Color(0xFFFFE680)
                                        BadgePolishTier.GLEAMING -> ScannerCyan
                                        BadgePolishTier.CLEAN -> TacticalEmerald
                                        BadgePolishTier.DULL -> SlateMuted
                                    } else Color(0xFF51485E)
                                )
                            }
                        }
                        repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

        if (selected != null) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${selected.title} (${selected.type.shortName})", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    val meta = buildString {
                        if (selected.leaderName.isNotBlank()) append("Leader: ${selected.leaderName}")
                        if (selected.regionName.isNotBlank()) {
                            if (isNotEmpty()) append(" · ")
                            append(selected.regionName)
                        }
                        if (isEmpty()) append("Shine: ${selected.polishTier.label} (${selected.polishLevel}/3)")
                    }
                    Text(meta, fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = SlateMuted)
                }
                OutlinedButton(
                    onClick = { onToggleBadgeEarned(selected.id, !selected.earned) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.heightIn(min = 36.dp)
                ) {
                    Text(if (selected.earned) "REVOKE" else "UNLOCK", fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp)
                }
            }
        }
    }
}

@Composable
private fun PixelBadgeEmblem(slot: CampaignBadgeSlot, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val r = minOf(w, h) * 0.42f
        val base = if (slot.earned) Color(slot.type.colorHex) else Color(0xFF2B2436)
        val hi = if (slot.earned) Color.White.copy(alpha = 0.25f + slot.polishLevel * 0.14f) else Color(0xFF3E354B)
        val rim = if (slot.earned) Color(0xFF0E131D) else Color(0xFF1E1928)

        val diamond = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r * 0.85f, cy)
            lineTo(cx, cy + r)
            lineTo(cx - r * 0.85f, cy)
            close()
        }
        drawPath(diamond, rim)

        val inner = Path().apply {
            moveTo(cx, cy - r * 0.82f)
            lineTo(cx + r * 0.68f, cy)
            lineTo(cx, cy + r * 0.82f)
            lineTo(cx - r * 0.68f, cy)
            close()
        }
        drawPath(inner, base)

        // Upper bevel pixel highlight
        val bevel = Path().apply {
            moveTo(cx, cy - r * 0.78f)
            lineTo(cx + r * 0.56f, cy - r * 0.08f)
            lineTo(cx, cy - r * 0.18f)
            lineTo(cx - r * 0.56f, cy - r * 0.08f)
            close()
        }
        drawPath(bevel, hi)

        // Polish glint bars (tier 1..3)
        if (slot.earned && slot.polishLevel >= 1) {
            drawRect(Color.White.copy(alpha = 0.75f), Offset(cx - r * 0.25f, cy - r * 0.48f), Size(r * 0.18f, r * 0.18f))
        }
        if (slot.earned && slot.polishLevel >= 2) {
            drawRect(Color(0xFFFFF8C4), Offset(cx + r * 0.18f, cy - r * 0.24f), Size(r * 0.16f, r * 0.16f))
        }
        if (slot.earned && slot.polishLevel >= 3) {
            drawRect(Color.White, Offset(cx - r * 0.08f, cy + r * 0.16f), Size(r * 0.22f, r * 0.22f))
        }
    }
}

/**
 * Offline DS PC-box-style Living Dex tracker with 6-column nearest-neighbor grid,
 * completion bars per generation, status cycling, bulk actions, and sprite prefetching.
 */
@Composable
fun LivingDexTrackerSection(
    allPokemon: List<PokemonSummary>,
    summary: LivingDexSummary,
    locatorIndex: DexLocatorIndex?,
    onSetStatus: (pokemonId: Int, status: LivingDexStatus) -> Unit,
    onSetBatchStatus: (ids: List<Int>, status: LivingDexStatus) -> Unit,
    onOpenLocator: (pokemonId: Int, name: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var filter by remember { mutableStateOf(LivingDexFilter.ALL) }
    var genFilter by remember { mutableIntStateOf(0) } // 0 = all gens
    var selectedId by remember { mutableStateOf<Int?>(null) }
    val gridState = rememberLazyGridState()

    val filtered by remember(allPokemon, summary, filter, genFilter, locatorIndex) {
        derivedStateOf {
            allPokemon.filter { p ->
                if (genFilter > 0 && PokemonEcologyEngine.generationOf(p.id) != genFilter) return@filter false
                val st = summary.statusById[p.id] ?: LivingDexStatus.UNSEEN
                when (filter) {
                    LivingDexFilter.ALL -> true
                    LivingDexFilter.MISSING -> !st.isCaughtOrShiny
                    LivingDexFilter.CAUGHT -> st.isCaughtOrShiny
                    LivingDexFilter.SHINY -> st == LivingDexStatus.SHINY_CAUGHT
                    LivingDexFilter.IN_BOX -> p.id in summary.inBoxIds
                    LivingDexFilter.ENDEMIC -> locatorIndex?.isEndemicAnywhere(p.id) == true
                }
            }
        }
    }

    // RAM-aware ahead-of-scroll sprite prefetching for upcoming Living Dex rows
    val firstVisible by remember { derivedStateOf { gridState.firstVisibleItemIndex } }
    LaunchedEffect(firstVisible, filtered.size) {
        if (filtered.isNotEmpty()) {
            val start = (firstVisible + 12).coerceAtMost(filtered.lastIndex)
            val end = (start + 24).coerceAtMost(filtered.size)
            if (end > start) {
                val ids = filtered.subList(start, end).map { it.id }
                SpriteRequestFactory.prefetchIds(context, ids, false, SpriteRequestFactory.SizeBucket.ICON)
            }
        }
    }

    val selectedMon = filtered.firstOrNull { it.id == selectedId } ?: allPokemon.firstOrNull { it.id == selectedId }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Completion summary header
        TacticalPanelCard(borderColor = TacticalEmerald) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("LIVING DEX", fontFamily = SilkscreenFontFamily, fontSize = 11.sp, color = TacticalEmerald)
                    Text(
                        "CAUGHT ${summary.caught}/${summary.total} · SEEN ${summary.seen} · SHINY ${summary.shiny}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.sp,
                        color = SlateMuted
                    )
                }
                Text(
                    "${(summary.completionPct * 100f).toInt()}%",
                    fontFamily = SilkscreenFontFamily,
                    fontSize = 14.sp,
                    color = TacticalEmerald
                )
            }
            Spacer(Modifier.height(6.dp))
            Box(modifier = Modifier.fillMaxWidth().height(8.dp).background(ObsidianBg).border(1.dp, TacticalBorder)) {
                Box(modifier = Modifier.fillMaxWidth(summary.completionPct).height(8.dp).background(TacticalEmerald))
            }
            if (summary.byGen.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    item(key = "gen_all") {
                        GenCompletionChip("ALL", genFilter == 0, summary.completionPct) { genFilter = 0 }
                    }
                    items(summary.byGen, key = { it.generation }) { gp ->
                        GenCompletionChip("G${gp.generation} ${gp.caught}/${gp.total}", genFilter == gp.generation, gp.pct) {
                            genFilter = if (genFilter == gp.generation) 0 else gp.generation
                        }
                    }
                }
            }
        }

        // Filter row & Bulk action
        LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            items(LivingDexFilter.entries, key = { it.name }) { f ->
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = if (filter == f) ScannerCyan else ObsidianBg,
                    border = BorderStroke(1.dp, if (filter == f) ScannerCyan else TacticalBorder),
                    modifier = Modifier.heightIn(min = 34.dp).clickable { filter = f }
                ) {
                    Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp), contentAlignment = Alignment.Center) {
                        Text(f.label, fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (filter == f) Color.White else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            item(key = "bulk_mark_caught") {
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = TacticalEmerald.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, TacticalEmerald),
                    modifier = Modifier.heightIn(min = 34.dp).clickable {
                        onSetBatchStatus(filtered.take(30).map { it.id }, LivingDexStatus.CAUGHT)
                    }
                ) {
                    Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp), contentAlignment = Alignment.Center) {
                        Text("MARK +30", fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TacticalEmerald)
                    }
                }
            }
        }

        // Selected Pokémon quick inspector strip
        if (selectedMon != null) {
            val st = summary.statusById[selectedMon.id] ?: LivingDexStatus.UNSEEN
            TacticalPanelCard(borderColor = ScannerCyan) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val req = rememberSpriteRequest(selectedMon.id, st == LivingDexStatus.SHINY_CAUGHT, SpriteRequestFactory.SizeBucket.ICON)
                    AsyncImage(model = req, contentDescription = selectedMon.displayName, filterQuality = FilterQuality.None, modifier = Modifier.size(40.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("#${selectedMon.id.toString().padStart(3, '0')} ${selectedMon.displayName}", fontFamily = SilkscreenFontFamily, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "STATUS: ${st.displayLabel.uppercase()}" + if (selectedMon.id in summary.inBoxIds) " · IN BOX" else "",
                            fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp, color = SlateMuted
                        )
                    }
                    Button(
                        onClick = { onSetStatus(selectedMon.id, st.next()) },
                        colors = ButtonDefaults.buttonColors(containerColor = TacticalEmerald),
                        shape = RoundedCornerShape(3.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.heightIn(min = 36.dp)
                    ) { Text(st.next().shortLabel, fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp) }
                    OutlinedButton(
                        onClick = { onOpenLocator(selectedMon.id, selectedMon.displayName) },
                        shape = RoundedCornerShape(3.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.heightIn(min = 36.dp)
                    ) { Text("LOCATE", fontFamily = JetBrainsMonoFontFamily, fontSize = 9.sp) }
                }
            }
        }

        // 6-column DS PC Box grid
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .background(ObsidianBg, RoundedCornerShape(3.dp))
                .border(1.5.dp, TacticalBorder, RoundedCornerShape(3.dp))
                .padding(6.dp)
        ) {
            if (filtered.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("NO SPECIES MATCH FILTER", fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, color = SlateMuted)
                }
            } else {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(6),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filtered, key = { it.id }) { mon ->
                        val st = summary.statusById[mon.id] ?: LivingDexStatus.UNSEEN
                        val borderColor = when {
                            mon.id == selectedId -> ScannerCyan
                            st == LivingDexStatus.SHINY_CAUGHT -> TacticalAmber
                            st == LivingDexStatus.CAUGHT -> TacticalEmerald
                            st == LivingDexStatus.SEEN -> TacticalViolet
                            else -> TacticalBorder
                        }
                        val bg = when (st) {
                            LivingDexStatus.SHINY_CAUGHT -> TacticalAmber.copy(alpha = 0.16f)
                            LivingDexStatus.CAUGHT -> TacticalEmerald.copy(alpha = 0.14f)
                            LivingDexStatus.SEEN -> TacticalViolet.copy(alpha = 0.10f)
                            LivingDexStatus.UNSEEN -> TacticalSurface
                        }
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .background(bg, RoundedCornerShape(2.dp))
                                .border(if (mon.id == selectedId) 2.dp else 1.dp, borderColor, RoundedCornerShape(2.dp))
                                .clickable {
                                    if (selectedId == mon.id) {
                                        onSetStatus(mon.id, st.next())
                                    } else {
                                        selectedId = mon.id
                                    }
                                }
                                .testTag("ldex_cell_${mon.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            val req = rememberSpriteRequest(mon.id, st == LivingDexStatus.SHINY_CAUGHT, SpriteRequestFactory.SizeBucket.ICON)
                            AsyncImage(
                                model = req,
                                contentDescription = "${mon.displayName} ${st.displayLabel}",
                                filterQuality = FilterQuality.None,
                                contentScale = ContentScale.Fit,
                                alpha = if (st == LivingDexStatus.UNSEEN) 0.28f else 1f,
                                modifier = Modifier.fillMaxSize(0.84f)
                            )
                            Text(
                                text = mon.id.toString(),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 8.5.sp,
                                color = if (st.isCaughtOrShiny) borderColor else SlateMuted,
                                textAlign = TextAlign.End,
                                modifier = Modifier.align(Alignment.TopStart).padding(2.dp)
                            )
                            if (st == LivingDexStatus.SHINY_CAUGHT) {
                                Box(modifier = Modifier.size(6.dp).background(TacticalAmber).align(Alignment.TopEnd))
                            } else if (mon.id in summary.inBoxIds) {
                                Box(modifier = Modifier.size(5.dp).background(ScannerCyan).align(Alignment.TopEnd))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GenCompletionChip(label: String, selected: Boolean, pct: Float, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(2.dp),
        color = if (selected) TacticalEmerald else ObsidianBg,
        border = BorderStroke(1.dp, if (selected) TacticalEmerald else TacticalBorder),
        modifier = Modifier.heightIn(min = 48.dp).clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(label, fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(2.dp))
            Box(modifier = Modifier.width(36.dp).height(3.dp).background(Color.Black.copy(alpha = 0.25f))) {
                Box(modifier = Modifier.width(36.dp * pct.coerceIn(0f, 1f)).height(3.dp).background(if (selected) Color.White else TacticalEmerald))
            }
        }
    }
}
