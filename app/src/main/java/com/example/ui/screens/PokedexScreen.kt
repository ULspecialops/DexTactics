package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Grade
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.GenFilter
import com.example.domain.PokeType
import com.example.domain.PokemonSummary
import com.example.ui.DexFilterState
import com.example.ui.DexSortMode
import com.example.ui.FullSyncStatus
import com.example.ui.FullSyncUiState
import com.example.ui.components.PokemonArtwork
import com.example.ui.components.SelectableTypeChip
import com.example.ui.components.SpriteRequestFactory
import com.example.ui.components.TacticalPanelCard
import com.example.ui.components.TacticalPillButton
import com.example.ui.components.TypeBadge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalPanel
import com.example.ui.theme.TacticalSurface

@Composable
fun PokedexScreen(
    pokemonList: List<PokemonSummary>,
    recentPokemon: List<PokemonSummary>,
    totalIndexedCount: Int,
    cachedCount: Int,
    isLoading: Boolean,
    errorMessage: String?,
    filterState: DexFilterState,
    fullSyncState: FullSyncUiState,
    shinyMode: Boolean,
    darkTheme: Boolean = false,
    onToggleDarkTheme: () -> Unit = {},
    onToggleShiny: () -> Unit,
    onToggleFavorite: (Int) -> Unit,
    onPauseFullSync: () -> Unit,
    onResumeFullSync: () -> Unit,
    onDismissSyncBanner: () -> Unit,
    onQueryChange: (String) -> Unit,
    onGenSelect: (GenFilter) -> Unit,
    onTypeToggle: (PokeType) -> Unit,
    onSortSelect: (DexSortMode) -> Unit,
    onToggleFavoritesOnly: () -> Unit,
    onToggleCachedOnly: () -> Unit,
    onStatThresholdsChange: (Int, Int, Int, Int) -> Unit,
    onResetAdvanced: () -> Unit,
    onRefresh: () -> Unit,
    onPokemonClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAdvancedFilters by remember { mutableStateOf(false) }
    var headerVisible by remember { mutableStateOf(true) }
    val context = LocalContext.current
    val gridState = rememberLazyGridState()
    val firstVisible by remember { derivedStateOf { gridState.firstVisibleItemIndex } }
    LaunchedEffect(firstVisible, pokemonList.size, shinyMode) {
        if (pokemonList.isNotEmpty()) {
            val start = (firstVisible + 6).coerceAtMost(pokemonList.lastIndex)
            val end = (start + 18).coerceAtMost(pokemonList.size)
            if (end > start) {
                val ids = pokemonList.subList(start, end).map { it.id }
                SpriteRequestFactory.prefetchIds(context, ids, shinyMode, SpriteRequestFactory.SizeBucket.CARD)
            }
        }
    }
    LaunchedEffect(
        gridState.firstVisibleItemIndex,
        gridState.firstVisibleItemScrollOffset,
        gridState.canScrollForward,
        gridState.canScrollBackward
    ) {
        if ((!gridState.canScrollForward && !gridState.canScrollBackward) ||
            (gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset < 24)
        ) {
            headerVisible = true
        }
    }
    val nestedScrollConnection = remember {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            private var accum = 0f
            override fun onPreScroll(
                available: Offset,
                source: androidx.compose.ui.input.nestedscroll.NestedScrollSource
            ): Offset {
                val dy = available.y
                if (dy < -2f) {
                    accum = if (accum > 0f) dy else accum + dy
                    if (accum < -36f && headerVisible && (gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 40)) {
                        headerVisible = false
                        showAdvancedFilters = false
                        accum = 0f
                    }
                } else if (dy > 2f) {
                    accum = if (accum < 0f) dy else accum + dy
                    if (accum > 28f && !headerVisible) {
                        headerVisible = true
                        accum = 0f
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(
                consumed: androidx.compose.ui.unit.Velocity,
                available: androidx.compose.ui.unit.Velocity
            ): androidx.compose.ui.unit.Velocity {
                accum = 0f
                return androidx.compose.ui.unit.Velocity.Zero
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .nestedScroll(nestedScrollConnection)
    ) {
        // Collapsible Daylight Header — hides on scroll down, reveals on scroll up
        AnimatedVisibility(
            visible = headerVisible,
            enter = androidx.compose.animation.expandVertically() + androidx.compose.animation.fadeIn(),
            exit = androidx.compose.animation.shrinkVertically() + androidx.compose.animation.fadeOut()
        ) {
            Surface(
                color = TacticalSurface,
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(13.dp)
                                        .clip(androidx.compose.foundation.shape.CircleShape)
                                        .background(ScannerCyan)
                                        .border(2.dp, TacticalBorder, androidx.compose.foundation.shape.CircleShape)
                                )
                                Box(Modifier.size(4.5.dp).clip(androidx.compose.foundation.shape.CircleShape).background(SensorCrimson))
                                Box(Modifier.size(4.5.dp).clip(androidx.compose.foundation.shape.CircleShape).background(TacticalAmber))
                                Box(Modifier.size(4.5.dp).clip(androidx.compose.foundation.shape.CircleShape).background(TacticalEmerald))
                            }
                            Text(
                                text = "Pokédex",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${pokemonList.size} / $totalIndexedCount",
                                fontFamily = com.example.ui.theme.IbmPlexMonoFontFamily,
                                fontSize = 11.5.sp,
                                color = SlateMuted
                            )
                            Text("·", color = SlateMuted)
                            Text(
                                text = "$cachedCount offline",
                                fontFamily = com.example.ui.theme.IbmPlexMonoFontFamily,
                                fontSize = 11.5.sp,
                                color = TacticalEmerald
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleDarkTheme,
                            modifier = Modifier.testTag("pokedex_theme_toggle")
                        ) {
                            Icon(
                                imageVector = if (darkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = if (darkTheme) "Switch to Day theme" else "Switch to Night theme",
                                tint = if (darkTheme) TacticalAmber else ScannerCyan
                            )
                        }
                        IconButton(
                            onClick = onToggleShiny,
                            modifier = Modifier.testTag("pokedex_shiny_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Grade,
                                contentDescription = "Toggle shiny sprites",
                                tint = if (shinyMode) TacticalAmber else SlateMuted
                            )
                        }
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.testTag("pokedex_refresh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.cd_refresh_index),
                                tint = ScannerCyan
                            )
                        }
                    }
                }

                // One-time full Pokédex offline download progress banner
                AnimatedVisibility(visible = fullSyncState.shouldShowBanner) {
                    val pct = (fullSyncState.progress * 100).toInt()
                    val isRunning = fullSyncState.status == FullSyncStatus.RUNNING
                    val isError = fullSyncState.status == FullSyncStatus.PARTIAL_ERROR
                    val accent = when {
                        isError -> SensorCrimson
                        isRunning -> ScannerCyan
                        else -> TacticalAmber
                    }
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = accent.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 8.dp)
                            .testTag("pokedex_full_sync_banner")
                    ) {
                        Column(
                            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = when (fullSyncState.status) {
                                            FullSyncStatus.RUNNING -> "Downloading all Pokémon (one-time)"
                                            FullSyncStatus.PAUSED -> "Offline download paused"
                                            FullSyncStatus.PARTIAL_ERROR -> "Some Pokémon couldn't download (${fullSyncState.failed})"
                                            else -> ""
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = accent,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${fullSyncState.completed} / ${fullSyncState.total} cached · $pct%",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.sp,
                                        color = SlateMuted
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { if (isRunning) onPauseFullSync() else onResumeFullSync() },
                                        modifier = Modifier.testTag("pokedex_sync_action_button")
                                    ) {
                                        Icon(
                                            imageVector = when {
                                                isRunning -> Icons.Rounded.Pause
                                                isError -> Icons.Rounded.Refresh
                                                else -> Icons.Rounded.PlayArrow
                                            },
                                            contentDescription = if (isRunning) "Pause download" else if (isError) "Retry download" else "Resume download",
                                            tint = accent
                                        )
                                    }
                                    if (!isRunning) {
                                        IconButton(
                                            onClick = onDismissSyncBanner,
                                            modifier = Modifier.testTag("pokedex_sync_dismiss_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Hide download banner",
                                                tint = SlateMuted
                                            )
                                        }
                                    }
                                }
                            }
                            LinearProgressIndicator(
                                progress = { fullSyncState.progress },
                                color = accent,
                                trackColor = TacticalPanel,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(end = 8.dp)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )
                        }
                    }
                }

                // Search & Filter Toggle Row
                Row(
                    modifier = Modifier.padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = filterState.query,
                        onValueChange = onQueryChange,
                        placeholder = {
                            Text(
                                "Search Pokémon or #001...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SlateMuted
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = stringResource(R.string.cd_search),
                                tint = SlateMuted
                            )
                        },
                        trailingIcon = {
                            if (filterState.query.isNotEmpty()) {
                                IconButton(onClick = { onQueryChange("") }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.cd_clear_search),
                                        tint = SlateMuted
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(3.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ScannerCyan,
                            unfocusedBorderColor = TacticalBorder,
                            focusedContainerColor = ObsidianBg,
                            unfocusedContainerColor = ObsidianBg,
                            cursorColor = ScannerCyan
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pokedex_search_input")
                    )
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = if (showAdvancedFilters || filterState.hasAdvancedFilters)
                            ScannerCyan else ObsidianBg,
                        border = BorderStroke(
                            1.dp,
                            if (showAdvancedFilters || filterState.hasAdvancedFilters) ScannerCyan else TacticalBorder
                        )
                    ) {
                        IconButton(
                            onClick = { showAdvancedFilters = !showAdvancedFilters },
                            modifier = Modifier.testTag("pokedex_filter_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Advanced Filters",
                                tint = if (showAdvancedFilters || filterState.hasAdvancedFilters) com.example.ui.theme.DarkInk else SlateMuted
                            )
                        }
                    }
                }

                // Quick Pills: Favorites, Saved, Gen Filter
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(end = 8.dp)
                ) {
                    item {
                        TacticalPillButton(
                            text = if (filterState.favoritesOnly) "FAV ON" else "FAV",
                            selected = filterState.favoritesOnly,
                            onClick = onToggleFavoritesOnly,
                            accentColor = SensorCrimson
                        )
                    }
                    item {
                        TacticalPillButton(
                            text = "Saved",
                            selected = filterState.cachedOnly,
                            onClick = onToggleCachedOnly,
                            accentColor = TacticalEmerald
                        )
                    }
                    items(GenFilter.entries, key = { it.name }) { gen ->
                        TacticalPillButton(
                            text = gen.label,
                            selected = filterState.genFilter == gen,
                            onClick = { onGenSelect(gen) },
                            accentColor = ScannerCyan
                        )
                    }
                }

                // PokemonDB-Style Dual-Type & Stat Threshold Drawer
                AnimatedVisibility(visible = showAdvancedFilters) {
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = ObsidianBg,
                        border = BorderStroke(1.dp, TacticalBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 8.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "DUAL-TYPE & STAT FILTERS",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ScannerCyan
                                )
                                if (filterState.hasAdvancedFilters || filterState.sortMode != DexSortMode.ID) {
                                    TextButton(onClick = onResetAdvanced) {
                                        Text("Reset", color = SensorCrimson, fontSize = 12.sp)
                                    }
                                }
                            }

                            // Sort Modes
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(DexSortMode.entries, key = { it.name }) { mode ->
                                    TacticalPillButton(
                                        text = mode.label,
                                        selected = filterState.sortMode == mode,
                                        onClick = { onSortSelect(mode) },
                                        accentColor = SensorCrimson
                                    )
                                }
                            }

                            // Dual-Type Selector
                            Text(
                                text = "TYPES (UP TO 2)" + (
                                    listOfNotNull(filterState.typeFilter, filterState.typeFilter2)
                                        .takeIf { it.isNotEmpty() }
                                        ?.joinToString(" + ", " · ") { it.shortName } ?: ""
                                    ),
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateMuted
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(PokeType.entries, key = { it.name }) { type ->
                                    SelectableTypeChip(
                                        type = type,
                                        selected = filterState.typeFilter == type || filterState.typeFilter2 == type,
                                        onClick = { onTypeToggle(type) },
                                        compact = true
                                    )
                                }
                            }

                            // Stat Threshold Sliders (matches locally saved Pokémon)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "MIN BST: ${if (filterState.minBst == 0) "Any" else filterState.minBst}",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp,
                                        color = SlateMuted
                                    )
                                    Slider(
                                        value = filterState.minBst.toFloat(),
                                        onValueChange = { onStatThresholdsChange(it.toInt(), filterState.minSpe, filterState.minAtk, filterState.minSpa) },
                                        valueRange = 0f..680f,
                                        colors = SliderDefaults.colors(thumbColor = ScannerCyan, activeTrackColor = ScannerCyan)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "MIN SPE: ${if (filterState.minSpe == 0) "Any" else filterState.minSpe}",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp,
                                        color = SlateMuted
                                    )
                                    Slider(
                                        value = filterState.minSpe.toFloat(),
                                        onValueChange = { onStatThresholdsChange(filterState.minBst, it.toInt(), filterState.minAtk, filterState.minSpa) },
                                        valueRange = 0f..160f,
                                        colors = SliderDefaults.colors(thumbColor = SensorCrimson, activeTrackColor = SensorCrimson)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "MIN ATK: ${if (filterState.minAtk == 0) "Any" else filterState.minAtk}",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp,
                                        color = SlateMuted
                                    )
                                    Slider(
                                        value = filterState.minAtk.toFloat(),
                                        onValueChange = { onStatThresholdsChange(filterState.minBst, filterState.minSpe, it.toInt(), filterState.minSpa) },
                                        valueRange = 0f..160f,
                                        colors = SliderDefaults.colors(thumbColor = TacticalAmber, activeTrackColor = TacticalAmber)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "MIN SPA: ${if (filterState.minSpa == 0) "Any" else filterState.minSpa}",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp,
                                        color = SlateMuted
                                    )
                                    Slider(
                                        value = filterState.minSpa.toFloat(),
                                        onValueChange = { onStatThresholdsChange(filterState.minBst, filterState.minSpe, filterState.minAtk, it.toInt()) },
                                        valueRange = 0f..160f,
                                        colors = SliderDefaults.colors(thumbColor = ScannerCyan, activeTrackColor = ScannerCyan)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }
        HorizontalDivider(color = TacticalBorder)

        // Large Artwork Gallery Grid
        when {
            isLoading && totalIndexedCount == 0 -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = SensorCrimson)
                        Text(
                            "Loading 1,025 Pokémon from PokéAPI...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SlateMuted
                        )
                    }
                }
            }
            errorMessage != null && totalIndexedCount == 0 -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    TacticalPanelCard(borderColor = SensorCrimson.copy(alpha = 0.4f)) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = SensorCrimson, modifier = Modifier.size(44.dp))
                            Text(errorMessage, style = MaterialTheme.typography.bodyMedium)
                            Button(
                                onClick = onRefresh,
                                colors = ButtonDefaults.buttonColors(containerColor = SensorCrimson),
                                modifier = Modifier.testTag("pokedex_retry_button")
                            ) {
                                Text("Retry Sync")
                            }
                        }
                    }
                }
            }
            else -> {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Adaptive(minSize = 158.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize().testTag("pokedex_grid")
                ) {
                    // Recent History Strip
                    if (recentPokemon.isNotEmpty() && filterState.query.isBlank() && !filterState.hasAdvancedFilters) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "recent_strip") {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    "RECENTLY VIEWED",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SlateMuted
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(recentPokemon, key = { "recent_${it.id}" }, contentType = { "recent_pokemon" }) { rec ->
                                        Surface(
                                            shape = RoundedCornerShape(3.dp),
                                            color = TacticalSurface,
                                            border = BorderStroke(1.dp, TacticalBorder),
                                            modifier = Modifier.clickable { onPokemonClick(rec.id) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                PokemonArtwork(
                                                    url = rec.displayArtwork(shinyMode),
                                                    contentDescription = rec.displayName,
                                                    size = 36.dp,
                                                    accentColor = rec.types.firstOrNull()?.color ?: ScannerCyan
                                                )
                                                Column {
                                                    Text(
                                                        rec.displayName,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        rec.formattedId,
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        fontSize = 9.5.sp,
                                                        color = SlateMuted
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                            }
                        }
                    }

                    if (pokemonList.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            TacticalPanelCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("No matching Pokémon", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        if (filterState.hasAdvancedFilters)
                                            "Type and stat filters match offline-saved dossiers. Open Pokémon to cache them or reset filters."
                                        else
                                            "Try clearing your search or picking another generation.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SlateMuted
                                    )
                                }
                            }
                        }
                    } else {
                        items(
                            items = pokemonList,
                            key = { it.id },
                            contentType = { "pokemon_card" }
                        ) { summary ->
                            GalleryPokemonCard(
                                summary = summary,
                                shinyMode = shinyMode,
                                onToggleFavorite = { onToggleFavorite(summary.id) },
                                onClick = { onPokemonClick(summary.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GalleryPokemonCard(
    summary: PokemonSummary,
    shinyMode: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit
) {
    val accent = summary.types.firstOrNull()?.color ?: Color(0xFF64748B)
    val pedestalBg = if (summary.types.isNotEmpty()) accent.copy(alpha = 0.13f) else TacticalPanel

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .testTag("pokemon_card_${summary.id}"),
        shape = RoundedCornerShape(3.dp),
        color = TacticalSurface,
        border = BorderStroke(1.5.dp, if (summary.isFavorite) SensorCrimson.copy(alpha = 0.75f) else TacticalBorder),
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Crisp flat DS sprite bay with pixel accent rule (zero radial/vertical gradient)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp)
                    .background(pedestalBg)
                    .drawWithCache {
                        val topBevel = accent
                        val bottomRule = accent.copy(alpha = 0.35f)
                        onDrawBehind {
                            drawRect(color = topBevel, topLeft = Offset.Zero, size = Size(size.width, 3.dp.toPx()))
                            drawRect(
                                color = bottomRule,
                                topLeft = Offset(0f, size.height - 1.5.dp.toPx()),
                                size = Size(size.width, 1.5.dp.toPx())
                            )
                        }
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                // Top ID & Favorite row
                Row(
                    modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(TacticalSurface.copy(alpha = 0.92f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = summary.formattedId,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = SlateMuted
                            )
                        }
                        if (summary.isCached) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Saved offline",
                                tint = TacticalEmerald,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        if (summary.hasNote) {
                            Icon(
                                imageVector = Icons.Rounded.EditNote,
                                contentDescription = "Has personal note",
                                tint = ScannerCyan,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (summary.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite ${summary.displayName}",
                            tint = if (summary.isFavorite) SensorCrimson else SlateMuted.copy(alpha = 0.65f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                PokemonArtwork(
                    url = summary.displayArtwork(shinyMode),
                    contentDescription = summary.displayName,
                    size = 112.dp,
                    accentColor = if (shinyMode) TacticalAmber else accent,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            // Species Name, Types & BST
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = summary.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (summary.bst > 0) {
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${summary.bst}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                            color = ScannerCyan
                        )
                    }
                }
                if (summary.types.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        summary.types.forEach { t -> TypeBadge(type = t, compact = true) }
                    }
                } else {
                    Text(
                        text = "Tap for full profile",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateMuted
                    )
                }
            }
        }
    }
}
