package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Backpack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.DungeonGenerator
import com.example.domain.DungeonTile
import com.example.domain.GeneratedDungeon
import com.example.domain.LeaderPokemonSlot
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
import kotlin.math.min

private const val HEX_CHARS = "0123456789abcdef"

private fun encodeFloorFogHex(fogByFloor: Map<Int, BooleanArray>, floorCount: Int): String {
    return buildString {
        for (f in 0 until floorCount) {
            if (f > 0) append('|')
            val arr = fogByFloor[f] ?: continue
            var nibble = 0
            var bit = 0
            for (i in arr.indices) {
                if (arr[i]) nibble = nibble or (1 shl bit)
                bit++
                if (bit == 4) {
                    append(HEX_CHARS[nibble])
                    nibble = 0
                    bit = 0
                }
            }
            if (bit > 0) append(HEX_CHARS[nibble])
        }
    }
}

private fun decodeFloorFogHex(
    encoded: String,
    floors: List<com.example.domain.DungeonFloor>
): MutableMap<Int, BooleanArray> {
    val map = mutableMapOf<Int, BooleanArray>()
    if (encoded.isBlank()) return map
    val parts = encoded.split('|')
    for (f in floors.indices) {
        val hex = parts.getOrNull(f).orEmpty()
        if (hex.isBlank()) continue
        val floor = floors[f]
        val arr = BooleanArray(floor.width * floor.height)
        for (ci in hex.indices) {
            val v = hex[ci].digitToIntOrNull(16) ?: continue
            val base = ci * 4
            for (b in 0 until 4) {
                val idx = base + b
                if (idx < arr.size && ((v shr b) and 1) == 1) {
                    arr[idx] = true
                }
            }
        }
        map[f] = arr
    }
    return map
}

/**
 * Interactive procedural multi-floor Dungeon / Cave / Shrine explorer dialog.
 * Supports floor switching (B1F–B3F), circular fog-of-war exploration, chest looting,
 * healing springs, floor hazards, and 1-tap Boss encounter launch into Battle Arena.
 */
@Composable
fun DungeonExplorerDialog(
    dungeon: GeneratedDungeon,
    gmView: Boolean,
    onChallengeBoss: (String, List<LeaderPokemonSlot>) -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit,
    initialProgress: com.example.domain.DungeonProgressModel? = null,
    regionId: String = "",
    onSaveProgress: ((com.example.domain.DungeonProgressModel) -> Unit)? = null,
    wallet: com.example.domain.SessionWalletSnapshot = com.example.domain.SessionWalletSnapshot(),
    teams: List<com.example.domain.TeamWithMembers> = emptyList(),
    onUseBagMedicineOnTeam: ((itemKey: String, teamId: Long, memberId: Long) -> String)? = null,
    onUseEscapeRope: (() -> Unit)? = null,
    onConsumeFieldItem: (String) -> Boolean = { false },
    sfxEnabled: Boolean = true,
    onBossDefeated: (() -> Unit)? = null
) {
    val haptic = LocalHapticFeedback.current
    var floorIdx by remember(dungeon.pinId) { mutableIntStateOf(initialProgress?.floorIndex?.coerceIn(0, dungeon.floors.lastIndex) ?: 0) }
    val floor = dungeon.floors[floorIdx.coerceIn(0, dungeon.floors.lastIndex)]

    // Per-floor player coordinates, keys, puzzles, boss & fog state
    val fogByFloor = remember(dungeon.pinId) {
        mutableStateMapOf<Int, BooleanArray>().apply {
            val decoded = decodeFloorFogHex(initialProgress?.revealedFogHex.orEmpty(), dungeon.floors)
            putAll(decoded)
        }
    }
    val openedChests = remember(dungeon.pinId) {
        mutableStateMapOf<String, Boolean>().apply {
            initialProgress?.openedChestsCsv?.split(',')
                ?.filter { it.isNotBlank() && !it.startsWith("K:") }
                ?.forEach { put(it, true) }
        }
    }
    val unlockedDoors = remember(dungeon.pinId) {
        mutableStateMapOf<String, Boolean>().apply {
            initialProgress?.unlockedDoorsCsv?.split(',')?.filter { it.isNotBlank() }?.forEach { put(it, true) }
        }
    }
    val collectedKeys = remember(dungeon.pinId) {
        mutableStateMapOf<String, Boolean>().apply {
            initialProgress?.openedChestsCsv?.split(',')
                ?.filter { it.startsWith("K:") }
                ?.forEach { put(it.removePrefix("K:"), true) }
        }
    }
    val activatedSwitches = remember(dungeon.pinId) {
        mutableStateMapOf<String, Boolean>().apply {
            initialProgress?.activatedSwitchesCsv?.split(',')?.filter { it.isNotBlank() }?.forEach { put(it, true) }
        }
    }
    var bossDefeated by remember(dungeon.pinId) { mutableStateOf(initialProgress?.bossDefeated ?: false) }
    var keysHeld by remember(dungeon.pinId) { mutableIntStateOf(initialProgress?.keysHeld ?: 0) }
    var playerX by remember(dungeon.pinId) {
        mutableIntStateOf(
            if (initialProgress != null) initialProgress.playerX.coerceIn(0, floor.width - 1) else floor.entranceX
        )
    }
    var playerY by remember(dungeon.pinId) {
        mutableIntStateOf(
            if (initialProgress != null) initialProgress.playerY.coerceIn(0, floor.height - 1) else floor.entranceY
        )
    }
    var revealAll by remember(gmView) { mutableStateOf(gmView) }
    var showBagDrawer by remember { mutableStateOf(false) }
    var statusText by remember(dungeon.pinId) {
        mutableStateOf("Tap any lit room tile or use the D-Pad to explore ${floor.label}.")
    }

    fun persistProgress() {
        val mergedChestsAndKeys = buildList {
            addAll(openedChests.keys)
            collectedKeys.keys.forEach { add("K:$it") }
        }.joinToString(",")
        onSaveProgress?.invoke(
            com.example.domain.DungeonProgressModel(
                id = "${regionId}:${dungeon.pinId}",
                regionId = regionId,
                pinId = dungeon.pinId,
                floorIndex = floorIdx,
                playerX = playerX,
                playerY = playerY,
                keysHeld = keysHeld,
                unlockedDoorsCsv = unlockedDoors.keys.joinToString(","),
                openedChestsCsv = mergedChestsAndKeys,
                activatedSwitchesCsv = activatedSwitches.keys.joinToString(","),
                revealedFogHex = encodeFloorFogHex(fogByFloor, dungeon.floors.size),
                bossDefeated = bossDefeated
            )
        )
    }

    val currentFog = fogByFloor.getOrPut(floorIdx) {
        DungeonGenerator.revealFloorFog(
            BooleanArray(floor.width * floor.height),
            floor.width,
            floor.height,
            floor.entranceX,
            floor.entranceY,
            radius = 4
        )
    }
    var fogRevision by remember { mutableIntStateOf(0) }
    val exploredPct = remember(floorIdx, fogRevision) {
        val walkable = floor.tiles.count { it.walkable }.coerceAtLeast(1)
        val seen = floor.tiles.indices.count { floor.tiles[it].walkable && currentFog[it] }
        ((seen * 100) / walkable).coerceIn(0, 100)
    }

    val bossVisible = revealAll || currentFog[floor.index(floor.exitX, floor.exitY)]
    val nearBoss = floor.tileAt(playerX, playerY) == DungeonTile.BOSS || (
        (-1..1).any { dy ->
            (-1..1).any { dx ->
                floor.inBounds(playerX + dx, playerY + dy) &&
                    floor.tileAt(playerX + dx, playerY + dy) == DungeonTile.BOSS
            }
        }
    )

    fun stepToTile(tx: Int, ty: Int) {
        if (!floor.inBounds(tx, ty)) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            com.example.ui.components.DsChiptunePlayer.playAsync(com.example.domain.DsSfxType.UI_BACK, sfxEnabled)
            return
        }
        val tile = floor.tileAt(tx, ty)
        val doorKey = "${floorIdx}_${tx}_${ty}"
        val isLockedDoor = tile == DungeonTile.LOCKED_DOOR && unlockedDoors[doorKey] != true
        if (!tile.walkable && !isLockedDoor) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            com.example.ui.components.DsChiptunePlayer.playAsync(com.example.domain.DsSfxType.UI_BACK, sfxEnabled)
            statusText = "Blocked by ${tile.label}."
            return
        }

        if (isLockedDoor) {
            if (keysHeld > 0) {
                keysHeld--
                unlockedDoors[doorKey] = true
                playerX = tx
                playerY = ty
                val nextFog = DungeonGenerator.revealFloorFog(currentFog, floor.width, floor.height, tx, ty, radius = 4)
                fogByFloor[floorIdx] = nextFog
                fogRevision++
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                com.example.ui.components.DsChiptunePlayer.playAsync(com.example.domain.DsSfxType.SEAL_UNLOCK, sfxEnabled)
                statusText = "Used 1 Floor Key to unlock the door!"
                onShowMessage("Door unlocked!")
            } else {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                com.example.ui.components.DsChiptunePlayer.playAsync(com.example.domain.DsSfxType.UI_BACK, sfxEnabled)
                statusText = "Locked Door! Find a gold Floor Key pedestal first."
            }
            persistProgress()
            return
        }

        playerX = tx
        playerY = ty
        val nextFog = DungeonGenerator.revealFloorFog(currentFog, floor.width, floor.height, tx, ty, radius = 4)
        fogByFloor[floorIdx] = nextFog
        fogRevision++

        when (tile) {
            DungeonTile.CHEST -> {
                val chestKey = "${floorIdx}_${tx}_${ty}"
                if (openedChests[chestKey] != true) {
                    openedChests[chestKey] = true
                    val loot = floor.lootTable[floor.index(tx, ty)] ?: "Rare Item"
                    statusText = "Opened Supply Chest: Found $loot!"
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    com.example.ui.components.DsChiptunePlayer.playAsync(com.example.domain.DsSfxType.MART_COIN, sfxEnabled)
                    onShowMessage("Looted $loot!")
                } else {
                    statusText = "Empty chest (already looted)."
                }
            }
            DungeonTile.TRAP -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                com.example.ui.components.DsChiptunePlayer.playAsync(com.example.domain.DsSfxType.DUNGEON_TRAP, sfxEnabled)
                statusText = "Floor Hazard triggered! Roll DC 13 Acrobatics or take minor hazard damage."
            }
            DungeonTile.SPRING -> {
                com.example.ui.components.DsChiptunePlayer.playAsync(com.example.domain.DsSfxType.HEAL_CHIME, sfxEnabled)
                statusText = "Crystal Rest Spring: Party recovers HP, PP & status conditions."
            }
            DungeonTile.SHRINE -> {
                com.example.ui.components.DsChiptunePlayer.playAsync(com.example.domain.DsSfxType.BADGE_CHIME_2, sfxEnabled)
                statusText = "Ancient Relic Altar hums with legendary energy."
            }
            DungeonTile.STAIRS_DOWN -> {
                if (floorIdx < dungeon.floors.lastIndex) {
                    floorIdx++
                    playerX = dungeon.floors[floorIdx].entranceX
                    playerY = dungeon.floors[floorIdx].entranceY
                    com.example.ui.components.DsChiptunePlayer.playAsync(com.example.domain.DsSfxType.UI_CONFIRM, sfxEnabled)
                    statusText = "Descended to ${dungeon.floors[floorIdx].label}."
                }
            }
            DungeonTile.STAIRS_UP -> {
                if (floorIdx > 0) {
                    floorIdx--
                    playerX = dungeon.floors[floorIdx].exitX
                    playerY = dungeon.floors[floorIdx].exitY
                    com.example.ui.components.DsChiptunePlayer.playAsync(com.example.domain.DsSfxType.UI_BACK, sfxEnabled)
                    statusText = "Ascended to ${dungeon.floors[floorIdx].label}."
                }
            }
            DungeonTile.LOCKED_DOOR -> {
                statusText = "Passed through unlocked iron door."
            }
            DungeonTile.KEY_PEDESTAL -> {
                val kKey = "${floorIdx}_${tx}_${ty}"
                if (collectedKeys[kKey] != true) {
                    collectedKeys[kKey] = true
                    keysHeld++
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    com.example.ui.components.DsChiptunePlayer.playAsync(com.example.domain.DsSfxType.MART_COIN, sfxEnabled)
                    statusText = "Picked up a Floor Key! ($keysHeld held)"
                    onShowMessage("Found Floor Key!")
                } else {
                    statusText = "Empty key pedestal."
                }
            }
            DungeonTile.SWITCH -> {
                val sKey = "${floorIdx}_${tx}_${ty}"
                activatedSwitches[sKey] = !(activatedSwitches[sKey] ?: false)
                com.example.ui.components.DsChiptunePlayer.playAsync(com.example.domain.DsSfxType.SEAL_UNLOCK, sfxEnabled)
                statusText = if (activatedSwitches[sKey] == true) {
                    "Floor Switch depressed! A distant mechanism clicks."
                } else {
                    "Floor Switch released."
                }
            }
            DungeonTile.CRUMBLE_FLOOR -> {
                com.example.ui.components.DsChiptunePlayer.playAsync(com.example.domain.DsSfxType.DUNGEON_TRAP, sfxEnabled)
                statusText = "Cracked tile shifts beneath your boots! Tread lightly."
            }
            DungeonTile.BOSS -> {
                com.example.ui.components.DsChiptunePlayer.playAsync(com.example.domain.DsSfxType.ENCOUNTER_ALERT, sfxEnabled)
                statusText = if (bossDefeated) {
                    "Guardian Chamber cleared (${floor.bossName})."
                } else {
                    "Guardian Chamber: ${floor.bossName} (Lv.${floor.bossLevel}) · Tap Fight!"
                }
            }
            else -> {
                statusText = "${tile.label} at ($tx, $ty) · Room cleared."
            }
        }
        persistProgress()
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxSize().padding(10.dp).clip(RoundedCornerShape(4.dp)).border(1.5.dp, TacticalBorder, RoundedCornerShape(4.dp)),
            color = TacticalSurface,
            tonalElevation = 8.dp
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth().background(TacticalPanel).padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(dungeon.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = IceWhite)
                        Text(
                            "${dungeon.theme.label} · ${floor.label} · $exploredPct% · Keys: $keysHeld${if (bossDefeated) " · CLEARED" else ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(dungeon.theme.accentColor),
                            fontFamily = IbmPlexMonoFontFamily
                        )
                    }
                    IconButton(
                        onClick = { showBagDrawer = true },
                        modifier = Modifier.size(48.dp).testTag("dungeon_bag_btn")
                    ) {
                        Icon(
                            Icons.Rounded.Backpack,
                            contentDescription = "Open Bag with ${wallet.totalBagItems} items",
                            tint = ScannerCyan
                        )
                    }
                    if (gmView) {
                        IconButton(
                            onClick = { revealAll = !revealAll },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Visibility,
                                contentDescription = "Toggle full map reveal",
                                tint = if (revealAll) TacticalAmber else SlateMuted
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp).testTag("dungeon_close_btn")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close dungeon map", tint = IceWhite)
                    }
                }

                // Floor Tabs
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    dungeon.floors.forEachIndexed { idx, fl ->
                        FilterChip(
                            selected = floorIdx == idx,
                            onClick = {
                                if (idx != floorIdx) {
                                    val goingUp = idx < floorIdx
                                    floorIdx = idx
                                    val target = dungeon.floors[idx]
                                    playerX = if (goingUp) target.exitX else target.entranceX
                                    playerY = if (goingUp) target.exitY else target.entranceY
                                    val nextFog = DungeonGenerator.revealFloorFog(
                                        fogByFloor[idx] ?: BooleanArray(target.width * target.height),
                                        target.width,
                                        target.height,
                                        playerX,
                                        playerY,
                                        radius = 4
                                    )
                                    fogByFloor[idx] = nextFog
                                    fogRevision++
                                    statusText = "Entered ${target.label}."
                                    persistProgress()
                                }
                            },
                            label = { Text(fl.label, fontWeight = FontWeight.Bold, fontFamily = IbmPlexMonoFontFamily) }
                        )
                    }
                }

                // Procedural Floor Canvas
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(floor.theme.voidColor))
                        .border(1.dp, TacticalBorder, RoundedCornerShape(3.dp))
                ) {
                    val viewW = constraints.maxWidth.toFloat()
                    val viewH = constraints.maxHeight.toFloat()
                    val cell = min(viewW / floor.width, viewH / floor.height)
                    val offsetX = (viewW - cell * floor.width) / 2f
                    val offsetY = (viewH - cell * floor.height) / 2f

                    val entryCol = TacticalEmerald
                    val stairsUpCol = ScannerCyan
                    val stairsDownCol = TacticalAmber
                    val mutedCol = SlateMuted
                    val dangerCol = SensorCrimson

                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(floorIdx, fogRevision, revealAll, keysHeld) {
                                detectTapGestures { tap ->
                                    val tx = ((tap.x - offsetX) / cell).toInt()
                                    val ty = ((tap.y - offsetY) / cell).toInt()
                                    stepToTile(tx, ty)
                                }
                            }
                    ) {
                        val wallColor = Color(floor.theme.wallColor)
                        val floorColor = Color(floor.theme.floorColor)
                        val accentColor = Color(floor.theme.accentColor)
                        val voidColor = Color(floor.theme.voidColor)
                        val pad = (cell * 0.05f).coerceAtLeast(0.5f)

                        for (y in 0 until floor.height) {
                            for (x in 0 until floor.width) {
                                val idx = floor.index(x, y)
                                val visible = revealAll || currentFog[idx]
                                val left = offsetX + x * cell
                                val top = offsetY + y * cell
                                if (!visible) {
                                    drawRect(voidColor.copy(alpha = 0.94f), Offset(left, top), Size(cell, cell))
                                    continue
                                }
                                val tile = floor.tiles[idx]
                                val bg = when (tile) {
                                    DungeonTile.VOID -> voidColor
                                    DungeonTile.WALL -> wallColor
                                    DungeonTile.CORRIDOR -> floorColor.copy(alpha = 0.85f)
                                    else -> floorColor
                                }
                                drawRect(bg, Offset(left, top), Size(cell + 0.5f, cell + 0.5f))

                                val cx = left + cell / 2f
                                val cy = top + cell / 2f
                                when (tile) {
                                    DungeonTile.WALL -> {
                                        drawRect(Color.White.copy(alpha = 0.08f), Offset(left + pad, top + pad), Size(cell - pad * 2, cell * 0.25f))
                                    }
                                    DungeonTile.ENTRANCE -> {
                                        drawCircle(entryCol, cell * 0.34f, Offset(cx, cy))
                                    }
                                    DungeonTile.STAIRS_UP -> {
                                        drawRoundRect(stairsUpCol, Offset(left + cell * 0.2f, top + cell * 0.2f), Size(cell * 0.6f, cell * 0.6f), CornerRadius(4f, 4f))
                                    }
                                    DungeonTile.STAIRS_DOWN -> {
                                        drawRoundRect(stairsDownCol, Offset(left + cell * 0.2f, top + cell * 0.2f), Size(cell * 0.6f, cell * 0.6f), CornerRadius(4f, 4f))
                                    }
                                    DungeonTile.CHEST -> {
                                        val opened = openedChests["${floorIdx}_${x}_${y}"] == true
                                        drawRoundRect(
                                            if (opened) mutedCol else Color(0xFFF59E0B),
                                            Offset(left + cell * 0.22f, top + cell * 0.28f),
                                            Size(cell * 0.56f, cell * 0.44f),
                                            CornerRadius(3f, 3f)
                                        )
                                    }
                                    DungeonTile.TRAP -> {
                                        drawCircle(dangerCol.copy(alpha = 0.85f), cell * 0.22f, Offset(cx, cy), style = Stroke(2.2f))
                                    }
                                    DungeonTile.SPRING -> {
                                        drawCircle(Color(0xFF38BDF8), cell * 0.30f, Offset(cx, cy))
                                        drawCircle(Color.White.copy(alpha = 0.65f), cell * 0.14f, Offset(cx - cell * 0.06f, cy - cell * 0.06f))
                                    }
                                    DungeonTile.SHRINE -> {
                                        drawCircle(accentColor, cell * 0.32f, Offset(cx, cy), style = Stroke(2.6f))
                                        drawCircle(Color.White, cell * 0.12f, Offset(cx, cy))
                                    }
                                    DungeonTile.BOSS -> {
                                        drawCircle(dangerCol, cell * 0.38f, Offset(cx, cy))
                                        drawCircle(stairsDownCol, cell * 0.18f, Offset(cx, cy))
                                    }
                                    DungeonTile.LOCKED_DOOR -> {
                                        val isOpen = unlockedDoors["${floorIdx}_${x}_${y}"] == true
                                        drawRoundRect(
                                            if (isOpen) entryCol.copy(alpha = 0.45f) else Color(0xFFB45309),
                                            Offset(left + cell * 0.14f, top + cell * 0.14f),
                                            Size(cell * 0.72f, cell * 0.72f),
                                            CornerRadius(2f, 2f)
                                        )
                                        if (!isOpen) drawCircle(Color.Black, cell * 0.12f, Offset(cx, cy))
                                    }
                                    DungeonTile.KEY_PEDESTAL -> {
                                        val taken = collectedKeys["${floorIdx}_${x}_${y}"] == true
                                        if (!taken) {
                                            drawCircle(Color(0xFFFDE047), cell * 0.24f, Offset(cx, cy))
                                            drawRect(Color(0xFFFDE047), Offset(cx - cell * 0.06f, cy), Size(cell * 0.12f, cell * 0.32f))
                                        }
                                    }
                                    DungeonTile.BOULDER -> {
                                        drawCircle(Color(0xFF475569), cell * 0.36f, Offset(cx, cy))
                                        drawCircle(Color(0xFF94A3B8), cell * 0.16f, Offset(cx - cell * 0.09f, cy - cell * 0.09f))
                                    }
                                    DungeonTile.SWITCH -> {
                                        val on = activatedSwitches["${floorIdx}_${x}_${y}"] == true
                                        drawRect(
                                            if (on) entryCol else Color(0xFF94A3B8),
                                            Offset(left + cell * 0.24f, top + cell * 0.24f),
                                            Size(cell * 0.52f, cell * 0.52f)
                                        )
                                    }
                                    DungeonTile.CRUMBLE_FLOOR -> {
                                        drawLine(voidColor, Offset(left + cell * 0.2f, top + cell * 0.2f), Offset(cx, cy), 1.5f)
                                        drawLine(voidColor, Offset(cx, cy), Offset(left + cell * 0.8f, top + cell * 0.72f), 1.5f)
                                    }
                                    else -> Unit
                                }
                            }
                        }

                        // Party marker
                        val px = offsetX + (playerX + 0.5f) * cell
                        val py = offsetY + (playerY + 0.5f) * cell
                        drawCircle(Color.White, cell * 0.38f, Offset(px, py))
                        drawCircle(stairsUpCol, cell * 0.26f, Offset(px, py))
                    }
                }

                // Compact Symbol Legend Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .background(TacticalPanel, RoundedCornerShape(3.dp))
                        .border(1.dp, TacticalBorder, RoundedCornerShape(3.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val legendItems = listOf(
                        "Chest" to Color(0xFFF59E0B),
                        "Key" to Color(0xFFFDE047),
                        "Door" to Color(0xFFB45309),
                        "Switch" to Color(0xFF94A3B8),
                        "Spring" to Color(0xFF38BDF8),
                        "Trap" to SensorCrimson,
                        "Boss" to Color(0xFFEF4444)
                    )
                    legendItems.forEach { (label, color) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(color, RoundedCornerShape(1.dp))
                            )
                            Text(
                                text = label,
                                fontFamily = IbmPlexMonoFontFamily,
                                fontSize = 8.5.sp,
                                color = SlateMuted,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Manual DS D-Pad + Status + Floor Actions + Boss Battle Button
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    com.example.ui.components.VirtualDpad(
                        buttonSize = 40.dp,
                        actionLabel = "A",
                        actionHighlighted = floor.tileAt(playerX, playerY) in setOf(
                            DungeonTile.STAIRS_DOWN, DungeonTile.STAIRS_UP, DungeonTile.BOSS,
                            DungeonTile.CHEST, DungeonTile.KEY_PEDESTAL, DungeonTile.SWITCH
                        ) || (nearBoss && floorIdx == dungeon.floors.lastIndex),
                        onStep = { dx, dy -> stepToTile(playerX + dx, playerY + dy) },
                        onAction = {
                            val curTile = floor.tileAt(playerX, playerY)
                            when {
                                nearBoss && floorIdx == dungeon.floors.lastIndex -> {
                                    bossDefeated = true
                                    persistProgress()
                                    onBossDefeated?.invoke()
                                    onChallengeBoss(
                                        "${floor.bossName} (Boss)",
                                        listOf(LeaderPokemonSlot(floor.bossSpeciesId, floor.bossName, floor.bossLevel, role = "Ace"))
                                    )
                                }
                                curTile == DungeonTile.STAIRS_DOWN && floorIdx < dungeon.floors.lastIndex -> {
                                    floorIdx++
                                    playerX = dungeon.floors[floorIdx].entranceX
                                    playerY = dungeon.floors[floorIdx].entranceY
                                    com.example.ui.components.DsChiptunePlayer.playAsync(com.example.domain.DsSfxType.UI_CONFIRM, sfxEnabled)
                                    statusText = "Descended to ${dungeon.floors[floorIdx].label}."
                                    persistProgress()
                                }
                                curTile == DungeonTile.STAIRS_UP && floorIdx > 0 -> {
                                    floorIdx--
                                    playerX = dungeon.floors[floorIdx].exitX
                                    playerY = dungeon.floors[floorIdx].exitY
                                    com.example.ui.components.DsChiptunePlayer.playAsync(com.example.domain.DsSfxType.UI_BACK, sfxEnabled)
                                    statusText = "Ascended to ${dungeon.floors[floorIdx].label}."
                                    persistProgress()
                                }
                                else -> statusText = "At ($playerX, $playerY) · ${curTile.label}"
                            }
                        }
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(shape = RoundedCornerShape(3.dp), color = TacticalPanel, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(statusText, style = MaterialTheme.typography.bodySmall, color = IceWhite, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "D-Pad to walk · Keys: $keysHeld · ($playerX,$playerY)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = IbmPlexMonoFontFamily,
                                    color = SlateMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (floorIdx > 0) {
                                OutlinedButton(
                                    onClick = {
                                        floorIdx--
                                        playerX = dungeon.floors[floorIdx].exitX
                                        playerY = dungeon.floors[floorIdx].exitY
                                        com.example.ui.components.DsChiptunePlayer.playAsync(com.example.domain.DsSfxType.UI_BACK, sfxEnabled)
                                        statusText = "Ascended to ${dungeon.floors[floorIdx].label}."
                                        persistProgress()
                                    },
                                    shape = RoundedCornerShape(3.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(2.dp))
                                    Text("Up", fontSize = 11.sp, fontFamily = IbmPlexMonoFontFamily)
                                }
                            }
                            if (floorIdx < dungeon.floors.lastIndex) {
                                OutlinedButton(
                                    onClick = {
                                        floorIdx++
                                        playerX = dungeon.floors[floorIdx].entranceX
                                        playerY = dungeon.floors[floorIdx].entranceY
                                        com.example.ui.components.DsChiptunePlayer.playAsync(com.example.domain.DsSfxType.UI_CONFIRM, sfxEnabled)
                                        statusText = "Descended to ${dungeon.floors[floorIdx].label}."
                                        persistProgress()
                                    },
                                    shape = RoundedCornerShape(3.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(2.dp))
                                    Text("Down", fontSize = 11.sp, fontFamily = IbmPlexMonoFontFamily)
                                }
                            }
                            val canFightBoss = floorIdx == dungeon.floors.lastIndex && (nearBoss || (gmView && bossVisible))
                            if (canFightBoss) {
                                Button(
                                    onClick = {
                                        bossDefeated = true
                                        persistProgress()
                                        onBossDefeated?.invoke()
                                        onChallengeBoss(
                                            "${floor.bossName} (Boss)",
                                            listOf(LeaderPokemonSlot(floor.bossSpeciesId, floor.bossName, floor.bossLevel, role = "Ace"))
                                        )
                                    },
                                    shape = RoundedCornerShape(3.dp),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("dungeon_boss_battle_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = SensorCrimson, contentColor = DarkInk)
                                ) {
                                    Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (bossDefeated) "Rematch" else "Fight", fontWeight = FontWeight.Bold, fontSize = 11.sp, fontFamily = IbmPlexMonoFontFamily)
                                }
                            } else if (gmView) {
                                Button(
                                    onClick = {
                                        fogByFloor[floorIdx] = BooleanArray(floor.width * floor.height) { true }
                                        fogRevision++
                                        persistProgress()
                                    },
                                    shape = RoundedCornerShape(3.dp),
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = ScannerCyan, contentColor = DarkInk)
                                ) {
                                    Text("Reveal", fontWeight = FontWeight.Bold, fontSize = 11.sp, fontFamily = IbmPlexMonoFontFamily)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBagDrawer) {
        com.example.ui.components.BagInventoryDrawer(
            wallet = wallet,
            savedTeams = teams,
            canThrowBall = false,
            onUseMedicineOnTeam = onUseBagMedicineOnTeam,
            onUseFieldItem = { itemName ->
                if (itemName == "Escape Rope" && onUseEscapeRope != null) {
                    showBagDrawer = false
                    onUseEscapeRope()
                } else {
                    val key = com.example.domain.SessionWalletSnapshot.itemKey(itemName)
                    if (onConsumeFieldItem(key)) {
                        statusText = "Used $itemName in ${floor.label}."
                        onShowMessage("Used $itemName!")
                    } else {
                        statusText = "No $itemName remaining in bag."
                        onShowMessage("No $itemName left!")
                    }
                }
            },
            onDismiss = { showBagDrawer = false }
        )
    }
}
