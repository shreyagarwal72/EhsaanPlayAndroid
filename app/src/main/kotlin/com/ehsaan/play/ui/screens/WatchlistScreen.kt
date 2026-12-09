package com.ehsaan.play.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ehsaan.play.data.model.EhsaanBackupPayload
import com.ehsaan.play.data.model.SortOption
import com.ehsaan.play.data.model.WatchStatus
import com.ehsaan.play.ui.m3e.PetalBottomSheet
import com.ehsaan.play.ui.m3e.PetalFilterChip
import com.ehsaan.play.ui.m3e.PetalGroup
import com.ehsaan.play.ui.m3e.PetalGroupPosition
import com.ehsaan.play.ui.m3e.PetalGroupRadioRow
import com.ehsaan.play.ui.m3e.PetalHeroCard
import com.ehsaan.play.ui.m3e.PetalSectionLabel
import com.ehsaan.play.ui.m3e.PetalText
import com.ehsaan.play.ui.m3e.PetalTonalButton
import com.ehsaan.play.ui.m3e.spectraNavBarContentPadding

@Composable
fun WatchlistScreen(
    payload: EhsaanBackupPayload,
    activeFilter: WatchStatus?,
    favoritesOnly: Boolean,
    sortOption: SortOption,
    topPadding: PaddingValues,
    onSelectFilter: (WatchStatus?) -> Unit,
    onToggleFavoritesOnly: (Boolean) -> Unit,
    onSelectSort: (SortOption) -> Unit,
    onOpenDetail: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showSortSheet by remember { mutableStateOf(false) }
    val stateMap = remember(payload.states) { payload.states.associateBy { it.mediaId } }

    val filteredItems = remember(payload.items, stateMap, activeFilter, favoritesOnly, sortOption) {
        val base = payload.items.filter { item ->
            val st = stateMap[item.id]
            val matchesStatus = activeFilter == null || st?.status == activeFilter
            val matchesFav = !favoritesOnly || st?.isFavorite == true
            matchesStatus && matchesFav
        }
        when (sortOption) {
            SortOption.RECENT -> base.sortedByDescending { stateMap[it.id]?.updatedAtEpochMs ?: 0L }
            SortOption.TITLE_ASC -> base.sortedBy { it.title.lowercase() }
            SortOption.TITLE_DESC -> base.sortedByDescending { it.title.lowercase() }
            SortOption.RATING_DESC -> base.sortedByDescending { stateMap[it.id]?.personalRating?.takeIf { r -> r > 0f }?.toDouble() ?: it.rating }
            SortOption.YEAR_DESC -> base.sortedByDescending { it.year }
        }
    }

    val columns = payload.settings.watchlistColumns.coerceIn(2, 4)

    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = topPadding.calculateTopPadding() + 12.dp,
            bottom = spectraNavBarContentPadding().calculateBottomPadding() + 24.dp,
            start = 16.dp,
            end = 16.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(columns) }) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PetalSectionLabel("Watchlist (${filteredItems.size})")
                    PetalTonalButton(
                        onClick = { showSortSheet = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Rounded.Sort, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(sortOption.label)
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        PetalFilterChip(
                            selected = activeFilter == null && !favoritesOnly,
                            onClick = {
                                onSelectFilter(null)
                                onToggleFavoritesOnly(false)
                            },
                            label = { Text("All") },
                            leadingIcon = if (activeFilter == null && !favoritesOnly) {
                                { Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp)) }
                            } else null
                        )
                    }
                    items(WatchStatus.entries.size) { idx ->
                        val status = WatchStatus.entries[idx]
                        PetalFilterChip(
                            selected = activeFilter == status,
                            onClick = { onSelectFilter(if (activeFilter == status) null else status) },
                            label = { Text(status.label) },
                            leadingIcon = if (activeFilter == status) {
                                { Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp)) }
                            } else null
                        )
                    }
                    item {
                        PetalFilterChip(
                            selected = favoritesOnly,
                            onClick = { onToggleFavoritesOnly(!favoritesOnly) },
                            label = { Text("Favorites") },
                            leadingIcon = { Icon(Icons.Rounded.Favorite, null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }
            }
        }

        if (filteredItems.isEmpty()) {
            item(span = { GridItemSpan(columns) }) {
                PetalHeroCard {
                    Icon(
                        imageVector = Icons.Rounded.Bookmark,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("No titles match this filter", style = PetalText.rowTitle)
                    Text(
                        "Switch filters above or search for new movies and series to add.",
                        style = PetalText.rowSubtitle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(filteredItems, key = { it.id }) { item ->
                MediaPosterCard(
                    item = item,
                    onClick = { onOpenDetail(item.id) }
                )
            }
        }
    }

    if (showSortSheet) {
        PetalBottomSheet(
            onDismissRequest = { showSortSheet = false },
            title = "Sort Watchlist"
        ) {
            PetalGroup(rowCount = SortOption.entries.size) { idx, pos ->
                val opt = SortOption.entries[idx]
                PetalGroupRadioRow(
                    icon = Icons.Rounded.Sort,
                    title = opt.label,
                    selected = sortOption == opt,
                    onClick = {
                        onSelectSort(opt)
                        showSortSheet = false
                    },
                    position = pos
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
