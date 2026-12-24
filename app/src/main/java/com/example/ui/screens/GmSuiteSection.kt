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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Speed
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
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.DiceAdvantage
import com.example.domain.DiceDie
import com.example.domain.DiceRollRequest
import com.example.domain.DiceRollResult
import com.example.domain.GmEncounterCard
import com.example.domain.GmEncounterCategory
import com.example.domain.GmEncounterCodec
import com.example.domain.GmEncounterSlot
import com.example.domain.InitiativeOrder
import com.example.domain.InitiativeStatus
import com.example.domain.InitiativeUnit
import com.example.domain.PokemonSummary
import com.example.domain.TeamWithMembers
import com.example.domain.artworkUrlFor
import com.example.ui.components.LcdWell
import com.example.ui.components.PokemonArtwork
import com.example.ui.components.TacticalPanelCard
import com.example.ui.theme.DarkInk
import com.example.ui.theme.IbmPlexMonoFontFamily
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.SilkscreenFontFamily
import com.example.ui.theme.SlateLight
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalPanel
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalViolet
import java.util.UUID

private enum class GmSubTab(val label: String) {
    DICE("DICE"),
    INITIATIVE("INIT"),
    CARDS("CARDS"),
    FUNDS("FUNDS")
}

@Composable
fun GmSuiteSection(
    allPokemon: List<PokemonSummary>,
    teams: List<TeamWithMembers>,
    shinyMode: Boolean,
    diceHistory: List<DiceRollResult>,
    onRollDice: (DiceRollRequest) -> Unit,
    onClearDiceHistory: () -> Unit,
    initiativeUnits: List<InitiativeUnit>,
    initiativeTrickRoom: Boolean,
    initiativeRound: Int,
    onAddInitiativeByDex: (Int) -> Unit,
    onLoadTeamToInitiative: (TeamWithMembers) -> Unit,
    onUpdateInitiativeUnit: (InitiativeUnit) -> Unit,
    onRemoveInitiativeUnit: (Long) -> Unit,
    onClearInitiative: () -> Unit,
    onToggleInitiativeTrickRoom: () -> Unit,
    onStepInitiativeTurn: (Boolean) -> Unit,
    gmCards: List<GmEncounterCard>,
    onSaveGmCard: (GmEncounterCard) -> Unit,
    onDeleteGmCard: (String) -> Unit,
    onLaunchGmCard: (GmEncounterCard) -> Unit,
    wallet: com.example.domain.SessionWalletSnapshot = com.example.domain.SessionWalletSnapshot(),
    onToggleGmInfiniteMoney: (Boolean) -> Unit = {},
    onGrantDollars: (Int, String) -> Unit = { _, _ -> },
    onSetDollars: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var activeSub by remember { mutableStateOf(GmSubTab.DICE) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(TacticalSurface)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GmSubTab.entries.forEach { tab ->
                val sel = activeSub == tab
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = if (sel) TacticalAmber else TacticalPanel,
                    border = BorderStroke(1.dp, if (sel) TacticalAmber else TacticalBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .clickable { activeSub = tab }
                        .testTag("gm_subtab_${tab.name.lowercase()}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = tab.label,
                            fontFamily = SilkscreenFontFamily,
                            fontSize = 10.sp,
                            color = if (sel) DarkInk else IceWhite
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = TacticalBorder)

        when (activeSub) {
            GmSubTab.DICE -> GmDiceDeckPane(
                history = diceHistory,
                onRoll = onRollDice,
                onClearHistory = onClearDiceHistory
            )
            GmSubTab.INITIATIVE -> GmInitiativePane(
                units = initiativeUnits,
                trickRoom = initiativeTrickRoom,
                round = initiativeRound,
                teams = teams,
                allPokemon = allPokemon,
                shinyMode = shinyMode,
                onAddByDex = onAddInitiativeByDex,
                onLoadTeam = onLoadTeamToInitiative,
                onUpdate = onUpdateInitiativeUnit,
                onRemove = onRemoveInitiativeUnit,
                onClear = onClearInitiative,
                onToggleTrickRoom = onToggleInitiativeTrickRoom,
                onStepTurn = onStepInitiativeTurn
            )
            GmSubTab.CARDS -> GmEncounterCardsPane(
                cards = gmCards,
                allPokemon = allPokemon,
                shinyMode = shinyMode,
                onSave = onSaveGmCard,
                onDelete = onDeleteGmCard,
                onLaunchArena = onLaunchGmCard
            )
            GmSubTab.FUNDS -> GmFundsPane(
                wallet = wallet,
                onToggleInfinite = onToggleGmInfiniteMoney,
                onGrantDollars = onGrantDollars,
                onSetDollars = onSetDollars
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GmFundsPane(
    wallet: com.example.domain.SessionWalletSnapshot,
    onToggleInfinite: (Boolean) -> Unit,
    onGrantDollars: (Int, String) -> Unit,
    onSetDollars: (Int) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var amountInput by remember { mutableStateOf("5000") }
    var recipientInput by remember { mutableStateOf("Party") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            TacticalPanelCard(borderColor = if (wallet.gmInfiniteMoney) TacticalAmber else TacticalBorder) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "GM TREASURY",
                                fontFamily = SilkscreenFontFamily,
                                fontSize = 11.sp,
                                color = TacticalAmber
                            )
                            Text(
                                if (wallet.gmInfiniteMoney) "INFINITE (∞)" else "$${wallet.pokeDollars}",
                                fontFamily = IbmPlexMonoFontFamily,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = IceWhite
                            )
                            Text(
                                if (wallet.gmInfiniteMoney) {
                                    "All Poké Mart purchases are free & balance never drops."
                                } else {
                                    "Standard funds mode · Max $${com.example.domain.SessionWalletSnapshot.MAX_DOLLARS}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateMuted
                            )
                        }
                        Button(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleInfinite(!wallet.gmInfiniteMoney)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (wallet.gmInfiniteMoney) TacticalAmber else TacticalPanel,
                                contentColor = if (wallet.gmInfiniteMoney) DarkInk else IceWhite
                            ),
                            shape = RoundedCornerShape(3.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("gm_infinite_money_toggle")
                        ) {
                            Text(
                                if (wallet.gmInfiniteMoney) "∞ ON" else "∞ OFF",
                                fontFamily = IbmPlexMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        item {
            TacticalPanelCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "GIVE / GRANT POKÉ DOLLARS",
                        fontFamily = SilkscreenFontFamily,
                        fontSize = 10.sp,
                        color = ScannerCyan
                    )
                    OutlinedTextField(
                        value = recipientInput,
                        onValueChange = { recipientInput = it.take(40) },
                        label = { Text("Recipient / Party Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(1000, 5000, 10000, 50000, 100000).forEach { amt ->
                            OutlinedButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onGrantDollars(amt, recipientInput.ifBlank { "Party" })
                                },
                                shape = RoundedCornerShape(3.dp),
                                modifier = Modifier.height(48.dp).testTag("gm_grant_$amt")
                            ) {
                                Text(
                                    "+$${amt / 1000}K",
                                    fontFamily = IbmPlexMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = TacticalEmerald
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = amountInput,
                            onValueChange = { v -> amountInput = v.filter { it.isDigit() }.take(7) },
                            label = { Text("Custom Amount") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val amt = amountInput.toIntOrNull() ?: 0
                                if (amt > 0) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onGrantDollars(amt, recipientInput.ifBlank { "Party" })
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = TacticalEmerald, contentColor = DarkInk),
                            shape = RoundedCornerShape(3.dp),
                            modifier = Modifier.height(48.dp).testTag("gm_grant_custom_btn")
                        ) {
                            Text("GIVE", fontFamily = IbmPlexMonoFontFamily, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                val amt = amountInput.toIntOrNull() ?: 0
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSetDollars(amt)
                            },
                            shape = RoundedCornerShape(3.dp),
                            modifier = Modifier.height(48.dp).testTag("gm_set_balance_btn")
                        ) {
                            Text("SET", fontFamily = IbmPlexMonoFontFamily, fontWeight = FontWeight.Bold, color = TacticalAmber)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GmDiceDeckPane(
    history: List<DiceRollResult>,
    onRoll: (DiceRollRequest) -> Unit,
    onClearHistory: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var die by remember { mutableStateOf(DiceDie.D20) }
    var count by remember { mutableIntStateOf(1) }
    var modifierVal by remember { mutableIntStateOf(0) }
    var advantage by remember { mutableStateOf(DiceAdvantage.NORMAL) }
    var useDc by remember { mutableStateOf(false) }
    var targetDc by remember { mutableIntStateOf(12) }
    var label by remember { mutableStateOf("") }

    val latest = history.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (latest != null) {
            item {
                val accent = when {
                    latest.isNatMax -> TacticalEmerald
                    latest.isNatMin -> SensorCrimson
                    latest.dcPassed == true -> TacticalEmerald
                    latest.dcPassed == false -> SensorCrimson
                    else -> ScannerCyan
                }
                TacticalPanelCard(borderColor = accent) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = latest.label.ifBlank { latest.notation }.uppercase(),
                                fontFamily = SilkscreenFontFamily,
                                fontSize = 10.sp,
                                color = accent
                            )
                            Text(
                                text = "${latest.notation} -> [${latest.keptRolls.joinToString("+")}]" +
                                    if (latest.droppedRolls.isNotEmpty()) " (drop ${latest.droppedRolls.joinToString("+")})" else "",
                                fontFamily = IbmPlexMonoFontFamily,
                                fontSize = 10.5.sp,
                                color = SlateLight
                            )
                            if (latest.targetDc != null) {
                                Text(
                                    text = "DC ${latest.targetDc}: ${if (latest.dcPassed == true) "PASS" else "FAIL"}",
                                    fontFamily = SilkscreenFontFamily,
                                    fontSize = 9.5.sp,
                                    color = if (latest.dcPassed == true) TacticalEmerald else SensorCrimson
                                )
                            }
                        }
                        LcdWell {
                            Text(
                                text = "${latest.total}",
                                fontFamily = SilkscreenFontFamily,
                                fontSize = 22.sp,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 8.dp).testTag("gm_dice_latest_total")
                            )
                        }
                    }
                }
            }
        }

        item {
            TacticalPanelCard {
                Text("DIE SELECT", fontFamily = SilkscreenFontFamily, fontSize = 10.sp, color = TacticalAmber)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DiceDie.entries.forEach { d ->
                        val sel = die == d
                        Surface(
                            shape = RoundedCornerShape(3.dp),
                            color = if (sel) TacticalAmber else TacticalPanel,
                            border = BorderStroke(1.dp, if (sel) TacticalAmber else TacticalBorder),
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .clickable { die = d }
                                .testTag("gm_die_${d.label}")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                Text(d.label.uppercase(), fontFamily = IbmPlexMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = if (sel) DarkInk else IceWhite)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PixelStepperBox("QTY", "$count", { count = (count - 1).coerceAtLeast(1) }, { count = (count + 1).coerceAtMost(12) }, Modifier.weight(1f))
                    PixelStepperBox("MOD", if (modifierVal >= 0) "+$modifierVal" else "$modifierVal", { modifierVal = (modifierVal - 1).coerceAtLeast(-10) }, { modifierVal = (modifierVal + 1).coerceAtMost(20) }, Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DiceAdvantage.entries.forEach { adv ->
                        val sel = advantage == adv
                        Surface(
                            shape = RoundedCornerShape(3.dp),
                            color = if (sel) ScannerCyan.copy(alpha = 0.24f) else TacticalPanel,
                            border = BorderStroke(1.dp, if (sel) ScannerCyan else TacticalBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .clickable { advantage = adv }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(adv.label, fontFamily = IbmPlexMonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (sel) ScannerCyan else SlateLight)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = if (useDc) TacticalEmerald.copy(alpha = 0.2f) else TacticalPanel,
                        border = BorderStroke(1.dp, if (useDc) TacticalEmerald else TacticalBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .clickable { useDc = !useDc }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(if (useDc) "DC ON" else "DC OFF", fontFamily = IbmPlexMonoFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (useDc) TacticalEmerald else SlateMuted)
                        }
                    }
                    if (useDc) {
                        PixelStepperBox("DC", "$targetDc", { targetDc = (targetDc - 1).coerceAtLeast(1) }, { targetDc = (targetDc + 1).coerceAtMost(40) }, Modifier.weight(1f))
                    } else {
                        OutlinedTextField(
                            value = label,
                            onValueChange = { label = it.take(24) },
                            label = { Text("Check label (optional)", fontSize = 11.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(3.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onRoll(DiceRollRequest(die, count, modifierVal, advantage, if (useDc) targetDc else null, label))
                    },
                    shape = RoundedCornerShape(3.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TacticalAmber, contentColor = DarkInk),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("gm_dice_roll_btn")
                ) {
                    Icon(Icons.Rounded.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("ROLL ${count}${die.label.uppercase()}", fontFamily = SilkscreenFontFamily, fontSize = 11.sp)
                }
            }
        }

        if (history.isNotEmpty()) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("ROLL TAPE (${history.size})", fontFamily = SilkscreenFontFamily, fontSize = 9.5.sp, color = SlateMuted)
                    TextButton(onClick = onClearHistory) {
                        Text("CLEAR", fontFamily = IbmPlexMonoFontFamily, fontSize = 10.sp, color = SensorCrimson)
                    }
                }
            }
            items(history, key = { it.id }) { res ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, TacticalBorder, RoundedCornerShape(3.dp))
                        .background(TacticalSurface)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(res.label.ifBlank { res.notation }, fontFamily = IbmPlexMonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = IceWhite)
                        Text("[${res.keptRolls.joinToString(",")}]" + (res.dcPassed?.let { if (it) " · PASS" else " · FAIL" } ?: ""), fontFamily = IbmPlexMonoFontFamily, fontSize = 9.5.sp, color = SlateMuted)
                    }
                    Text(
                        "${res.total}",
                        fontFamily = SilkscreenFontFamily,
                        fontSize = 14.sp,
                        color = when {
                            res.isNatMax -> TacticalEmerald
                            res.isNatMin -> SensorCrimson
                            else -> ScannerCyan
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PixelStepperBox(
    label: String,
    value: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .border(1.dp, TacticalBorder, RoundedCornerShape(3.dp))
            .background(TacticalPanel),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(onClick = onMinus) {
            Icon(Icons.Rounded.Remove, contentDescription = "Decrease $label", tint = IceWhite, modifier = Modifier.size(18.dp))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, fontFamily = IbmPlexMonoFontFamily, fontSize = 8.5.sp, color = SlateMuted)
            Text(value, fontFamily = IbmPlexMonoFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = IceWhite)
        }
        IconButton(onClick = onPlus) {
            Icon(Icons.Rounded.Add, contentDescription = "Increase $label", tint = IceWhite, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun GmInitiativePane(
    units: List<InitiativeUnit>,
    trickRoom: Boolean,
    round: Int,
    teams: List<TeamWithMembers>,
    allPokemon: List<PokemonSummary>,
    shinyMode: Boolean,
    onAddByDex: (Int) -> Unit,
    onLoadTeam: (TeamWithMembers) -> Unit,
    onUpdate: (InitiativeUnit) -> Unit,
    onRemove: (Long) -> Unit,
    onClear: () -> Unit,
    onToggleTrickRoom: () -> Unit,
    onStepTurn: (Boolean) -> Unit
) {
    var showDexPicker by remember { mutableStateOf(false) }
    var showTeamPicker by remember { mutableStateOf(false) }
    val ordered = remember(units, trickRoom) { InitiativeOrder.sort(units, trickRoom) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = { showDexPicker = true },
                    shape = RoundedCornerShape(3.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("gm_init_add_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("ADD", fontFamily = IbmPlexMonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                if (teams.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { showTeamPicker = true },
                        shape = RoundedCornerShape(3.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("SQUAD", fontFamily = IbmPlexMonoFontFamily, fontSize = 10.sp)
                    }
                }
                if (units.isNotEmpty()) {
                    IconButton(onClick = onClear) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear initiative", tint = SensorCrimson)
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onStepTurn(false) }, enabled = ordered.isNotEmpty()) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous turn", tint = IceWhite)
                }
                LcdWell(modifier = Modifier.weight(1f)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("RND $round", fontFamily = SilkscreenFontFamily, fontSize = 10.sp, color = TacticalEmerald)
                        Text(if (trickRoom) "TRICK RM" else "NORMAL", fontFamily = IbmPlexMonoFontFamily, fontSize = 10.sp, color = if (trickRoom) TacticalViolet else ScannerCyan, modifier = Modifier.clickable { onToggleTrickRoom() })
                    }
                }
                IconButton(onClick = { onStepTurn(true) }, enabled = ordered.isNotEmpty()) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Next turn", tint = TacticalEmerald)
                }
            }
        }

        if (ordered.isEmpty()) {
            item {
                TacticalPanelCard {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Speed, contentDescription = null, tint = ScannerCyan, modifier = Modifier.size(34.dp))
                        Text("INITIATIVE EMPTY", fontFamily = SilkscreenFontFamily, fontSize = 11.sp, color = IceWhite)
                        Text("Add units or load a squad. Saved offline on-device.", style = MaterialTheme.typography.bodySmall, color = SlateMuted, textAlign = TextAlign.Center)
                    }
                }
            }
        } else {
            items(ordered, key = { it.id }) { u ->
                val activeBorder = if (u.isActiveTurn) TacticalEmerald else TacticalBorder
                TacticalPanelCard(borderColor = activeBorder) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PokemonArtwork(artworkUrlFor(u.pokemonId, shinyMode), u.name, 42.dp, accentColor = activeBorder)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = (if (u.isActiveTurn) "> " else "") + "${u.name} Lv${u.level}",
                                fontFamily = IbmPlexMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (u.isActiveTurn) TacticalEmerald else IceWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text("HP ${u.currentHp}/${u.maxHp} · SPE ${u.effectiveSpeed}", fontFamily = IbmPlexMonoFontFamily, fontSize = 10.sp, color = SlateLight)
                        }
                        Surface(
                            shape = RoundedCornerShape(2.dp),
                            color = if (u.status == InitiativeStatus.OK) TacticalPanel else SensorCrimson.copy(alpha = 0.24f),
                            border = BorderStroke(1.dp, if (u.status == InitiativeStatus.OK) TacticalBorder else SensorCrimson),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { onUpdate(u.copy(status = u.status.next())) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(u.status.code, fontFamily = IbmPlexMonoFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (u.status == InitiativeStatus.OK) SlateLight else SensorCrimson)
                        }
                        IconButton(onClick = { onRemove(u.id) }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove ${u.name}", tint = SlateMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        SmallTogglePlate("HP-10", false, SensorCrimson) { onUpdate(u.copy(currentHp = (u.currentHp - 10).coerceAtLeast(0))) }
                        SmallTogglePlate("HP+10", false, TacticalEmerald) { onUpdate(u.copy(currentHp = (u.currentHp + 10).coerceAtMost(u.maxHp))) }
                        SmallTogglePlate("SCARF", u.hasChoiceScarf, TacticalAmber) { onUpdate(u.copy(hasChoiceScarf = !u.hasChoiceScarf)) }
                        SmallTogglePlate("WIND", u.hasTailwind, ScannerCyan) { onUpdate(u.copy(hasTailwind = !u.hasTailwind)) }
                        Spacer(Modifier.weight(1f))
                        Text(
                            if (u.speedStage >= 0) "+${u.speedStage}" else "${u.speedStage}",
                            fontFamily = IbmPlexMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = IceWhite,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .border(1.dp, TacticalBorder, RoundedCornerShape(2.dp))
                                .clickable {
                                    val next = if (u.speedStage >= 2) -1 else u.speedStage + 1
                                    onUpdate(u.copy(speedStage = next))
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }

    if (showDexPicker) {
        QuickDexPickerDialog(
            title = "Add to Initiative",
            allPokemon = allPokemon,
            shinyMode = shinyMode,
            onDismiss = { showDexPicker = false },
            onPick = { id -> onAddByDex(id); showDexPicker = false }
        )
    }

    if (showTeamPicker) {
        AlertDialog(
            onDismissRequest = { showTeamPicker = false },
            containerColor = TacticalSurface,
            shape = RoundedCornerShape(3.dp),
            title = { Text("LOAD SQUAD", fontFamily = SilkscreenFontFamily, fontSize = 12.sp, color = ScannerCyan) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    teams.forEach { t ->
                        Surface(
                            shape = RoundedCornerShape(3.dp),
                            color = TacticalPanel,
                            border = BorderStroke(1.dp, TacticalBorder),
                            modifier = Modifier.fillMaxWidth().clickable { onLoadTeam(t); showTeamPicker = false }
                        ) {
                            Text("${t.name} (${t.members.size})", fontFamily = IbmPlexMonoFontFamily, fontSize = 11.sp, color = IceWhite, modifier = Modifier.padding(12.dp))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showTeamPicker = false }) { Text("CLOSE") } }
        )
    }
}

@Composable
private fun SmallTogglePlate(label: String, active: Boolean, accent: Color, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(2.dp),
        color = if (active) accent.copy(alpha = 0.22f) else TacticalPanel,
        border = BorderStroke(1.dp, if (active) accent else TacticalBorder),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
            Text(label, fontFamily = IbmPlexMonoFontFamily, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = if (active) accent else SlateLight)
        }
    }
}

@Composable
private fun GmEncounterCardsPane(
    cards: List<GmEncounterCard>,
    allPokemon: List<PokemonSummary>,
    shinyMode: Boolean,
    onSave: (GmEncounterCard) -> Unit,
    onDelete: (String) -> Unit,
    onLaunchArena: (GmEncounterCard) -> Unit
) {
    var editing by remember { mutableStateOf<GmEncounterCard?>(null) }
    var sharingCard by remember { mutableStateOf<GmEncounterCard?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        editing = GmEncounterCard(
                            id = UUID.randomUUID().toString(),
                            title = "",
                            category = GmEncounterCategory.WILD,
                            regionName = "",
                            biomeTag = "Grass",
                            weatherTag = "Clear",
                            targetLevel = 25,
                            crScore = 4,
                            notes = "",
                            lootText = "",
                            slots = emptyList(),
                            updatedAt = System.currentTimeMillis()
                        )
                    },
                    shape = RoundedCornerShape(3.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TacticalEmerald, contentColor = DarkInk),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("gm_card_new_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("NEW CARD", fontFamily = SilkscreenFontFamily, fontSize = 10.sp)
                }
                OutlinedButton(
                    onClick = { showImportDialog = true },
                    shape = RoundedCornerShape(3.dp),
                    border = BorderStroke(1.dp, ScannerCyan),
                    modifier = Modifier.height(48.dp).testTag("gm_card_import_btn")
                ) {
                    Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = ScannerCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("IMPORT", fontFamily = SilkscreenFontFamily, fontSize = 10.sp, color = ScannerCyan)
                }
            }
        }

        if (cards.isEmpty()) {
            item {
                TacticalPanelCard {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = TacticalAmber, modifier = Modifier.size(34.dp))
                        Text("NO ENCOUNTER CARDS", fontFamily = SilkscreenFontFamily, fontSize = 11.sp, color = IceWhite)
                        Text("Build offline Wild, Trainer, Rival, or Boss cards with CR budget, loot notes, and one-tap Arena launch.", style = MaterialTheme.typography.bodySmall, color = SlateMuted, textAlign = TextAlign.Center)
                    }
                }
            }
        } else {
            items(cards, key = { it.id }) { card ->
                val accent = Color(card.category.colorHex)
                TacticalPanelCard(borderColor = accent) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${card.category.code} · CR ${card.crScore} · LV ${card.targetLevel}", fontFamily = IbmPlexMonoFontFamily, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = accent)
                            Text(card.title, fontFamily = SilkscreenFontFamily, fontSize = 11.5.sp, color = IceWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${card.biomeTag} / ${card.weatherTag}" + if (card.regionName.isNotBlank()) " · ${card.regionName}" else "", fontFamily = IbmPlexMonoFontFamily, fontSize = 9.5.sp, color = SlateMuted)
                        }
                        Row {
                            IconButton(onClick = { sharingCard = card }, modifier = Modifier.minimumInteractiveComponentSize().testTag("gm_card_qr_${card.id}")) { Icon(Icons.Rounded.QrCode2, contentDescription = "Share QR code", tint = TacticalAmber, modifier = Modifier.size(18.dp)) }
                            IconButton(onClick = { editing = card }, modifier = Modifier.minimumInteractiveComponentSize()) { Icon(Icons.Rounded.Edit, contentDescription = "Edit card", tint = ScannerCyan, modifier = Modifier.size(18.dp)) }
                            IconButton(onClick = { onSave(card.copy(id = UUID.randomUUID().toString(), title = "${card.title} Copy")) }, modifier = Modifier.minimumInteractiveComponentSize()) { Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate card", tint = SlateLight, modifier = Modifier.size(18.dp)) }
                            IconButton(onClick = { onDelete(card.id) }, modifier = Modifier.minimumInteractiveComponentSize()) { Icon(Icons.Rounded.Delete, contentDescription = "Delete card", tint = SensorCrimson, modifier = Modifier.size(18.dp)) }
                        }
                    }
                    if (card.slots.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(card.slots) { s ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.border(1.dp, TacticalBorder, RoundedCornerShape(2.dp)).background(TacticalPanel).padding(horizontal = 6.dp, vertical = 4.dp)
                                ) {
                                    PokemonArtwork(artworkUrlFor(s.pokemonId, shinyMode), s.speciesName, 26.dp, accentColor = accent)
                                    Spacer(Modifier.width(4.dp))
                                    Text("${s.speciesName} Lv${s.level}", fontFamily = IbmPlexMonoFontFamily, fontSize = 9.5.sp, color = IceWhite)
                                }
                            }
                        }
                    }
                    if (card.lootText.isNotBlank() || card.notes.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        LcdWell(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                if (card.lootText.isNotBlank()) Text("LOOT: ${card.lootText}", fontFamily = IbmPlexMonoFontFamily, fontSize = 9.5.sp, color = TacticalAmber)
                                if (card.notes.isNotBlank()) Text(card.notes, fontFamily = IbmPlexMonoFontFamily, fontSize = 9.5.sp, color = SlateLight)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { onLaunchArena(card) },
                        enabled = card.slots.isNotEmpty(),
                        shape = RoundedCornerShape(3.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = DarkInk),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("SEND TO ARENA", fontFamily = SilkscreenFontFamily, fontSize = 10.sp)
                    }
                }
            }
        }
    }

    editing?.let { initial ->
        GmEncounterCardEditorDialog(
            initial = initial,
            allPokemon = allPokemon,
            shinyMode = shinyMode,
            onDismiss = { editing = null },
            onSave = { updated -> onSave(updated); editing = null }
        )
    }

    sharingCard?.let { card ->
        GmCardQrShareDialog(
            card = card,
            onDismiss = { sharingCard = null }
        )
    }

    if (showImportDialog) {
        GmCardQrImportDialog(
            onImport = { imported -> onSave(imported) },
            onDismiss = { showImportDialog = false }
        )
    }
}

@Composable
private fun GmEncounterCardEditorDialog(
    initial: GmEncounterCard,
    allPokemon: List<PokemonSummary>,
    shinyMode: Boolean,
    onDismiss: () -> Unit,
    onSave: (GmEncounterCard) -> Unit
) {
    var title by remember { mutableStateOf(initial.title) }
    var category by remember { mutableStateOf(initial.category) }
    var regionName by remember { mutableStateOf(initial.regionName) }
    var biomeTag by remember { mutableStateOf(initial.biomeTag) }
    var weatherTag by remember { mutableStateOf(initial.weatherTag) }
    var targetLevel by remember { mutableIntStateOf(initial.targetLevel) }
    var lootText by remember { mutableStateOf(initial.lootText) }
    var notes by remember { mutableStateOf(initial.notes) }
    var slots by remember { mutableStateOf(initial.slots) }
    var showPicker by remember { mutableStateOf(false) }

    val crPreview = GmEncounterCodec.computeCr(slots, targetLevel, category)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TacticalSurface,
        shape = RoundedCornerShape(3.dp),
        title = { Text("ENCOUNTER CARD · CR $crPreview", fontFamily = SilkscreenFontFamily, fontSize = 11.sp, color = TacticalEmerald) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it.take(40) }, label = { Text("Title") }, singleLine = true, shape = RoundedCornerShape(3.dp), modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    GmEncounterCategory.entries.forEach { cat ->
                        val sel = category == cat
                        Surface(
                            shape = RoundedCornerShape(2.dp),
                            color = if (sel) Color(cat.colorHex).copy(alpha = 0.25f) else TacticalPanel,
                            border = BorderStroke(1.dp, if (sel) Color(cat.colorHex) else TacticalBorder),
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().clickable { category = cat }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                Text(cat.code, fontFamily = IbmPlexMonoFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (sel) Color(cat.colorHex) else SlateLight)
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = biomeTag, onValueChange = { biomeTag = it.take(18) }, label = { Text("Biome") }, singleLine = true, shape = RoundedCornerShape(3.dp), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = weatherTag, onValueChange = { weatherTag = it.take(18) }, label = { Text("Weather") }, singleLine = true, shape = RoundedCornerShape(3.dp), modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = regionName, onValueChange = { regionName = it.take(24) }, label = { Text("Region") }, singleLine = true, shape = RoundedCornerShape(3.dp), modifier = Modifier.weight(1f))
                    PixelStepperBox("LV", "$targetLevel", { targetLevel = (targetLevel - 5).coerceAtLeast(1) }, { targetLevel = (targetLevel + 5).coerceAtMost(100) }, Modifier.weight(1f))
                }
                OutlinedTextField(value = lootText, onValueChange = { lootText = it.take(80) }, label = { Text("Loot / Reward") }, singleLine = true, shape = RoundedCornerShape(3.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it.take(180) }, label = { Text("GM Notes") }, maxLines = 2, shape = RoundedCornerShape(3.dp), modifier = Modifier.fillMaxWidth())
                OutlinedButton(
                    onClick = { showPicker = true },
                    enabled = slots.size < 4,
                    shape = RoundedCornerShape(3.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text("ADD UNIT (${slots.size}/4)", fontFamily = IbmPlexMonoFontFamily, fontSize = 10.sp) }
                if (slots.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        itemsIndexed(slots, key = { idx, s -> "${idx}_${s.pokemonId}_${s.level}" }) { idx, s ->
                            Surface(
                                shape = RoundedCornerShape(2.dp),
                                color = TacticalPanel,
                                border = BorderStroke(1.dp, TacticalBorder),
                                modifier = Modifier.clickable { slots = slots.filterIndexed { i, _ -> i != idx } }
                            ) {
                                Text("${s.speciesName} x", fontFamily = IbmPlexMonoFontFamily, fontSize = 9.5.sp, color = IceWhite, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp))
                            }
                        }
                    }
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("CANCEL") } },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            title = title.ifBlank { "Untitled Encounter" },
                            category = category,
                            regionName = regionName,
                            biomeTag = biomeTag.ifBlank { "Grass" },
                            weatherTag = weatherTag.ifBlank { "Clear" },
                            targetLevel = targetLevel,
                            crScore = crPreview,
                            lootText = lootText,
                            notes = notes,
                            slots = slots
                        )
                    )
                },
                shape = RoundedCornerShape(3.dp)
            ) { Text("SAVE", fontFamily = IbmPlexMonoFontFamily, fontWeight = FontWeight.Bold) }
        }
    )

    if (showPicker) {
        QuickDexPickerDialog(
            title = "Add Unit to Card",
            allPokemon = allPokemon,
            shinyMode = shinyMode,
            onDismiss = { showPicker = false },
            onPick = { id ->
                val sp = allPokemon.firstOrNull { it.id == id }
                slots = slots + GmEncounterSlot(id, sp?.displayName ?: "#$id", targetLevel, if (slots.isEmpty()) "Lead" else "Support")
                showPicker = false
            }
        )
    }
}
