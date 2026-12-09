package com.ehsaan.play.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.ehsaan.play.data.model.EhsaanBackupPayload
import com.ehsaan.play.data.model.MediaType
import com.ehsaan.play.data.model.RatingTag
import com.ehsaan.play.data.model.SortOption
import com.ehsaan.play.data.model.WatchStatus
import com.ehsaan.play.ui.m3e.ExpressiveScrollBar
import com.ehsaan.play.ui.m3e.PetalBottomSheet
import com.ehsaan.play.ui.m3e.PetalFilterChip
import com.ehsaan.play.ui.m3e.PetalGroup
import com.ehsaan.play.ui.m3e.PetalGroupNavigationRow
import com.ehsaan.play.ui.m3e.PetalGroupRadioRow
import com.ehsaan.play.ui.m3e.PetalHeroCard
import com.ehsaan.play.ui.m3e.PetalSectionLabel
import com.ehsaan.play.ui.m3e.PetalText
import com.ehsaan.play.ui.m3e.PetalTonalButton
import com.ehsaan.play.ui.m3e.spectraNavBarContentPadding

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WatchlistScreen(
    payload: EhsaanBackupPayload,
    activeFilter: WatchStatus?,
    typeFilter: MediaType?,
    tagFilter: RatingTag?,
    favoritesOnly: Boolean,
    sortOption: SortOption,
    topPadding: PaddingValues,
    onSelectFilter: (WatchStatus?) -> Unit,
    onSelectTypeFilter: (MediaType?) -> Unit,
    onSelectTagFilter: (RatingTag?) -> Unit,
    onToggleFavoritesOnly: (Boolean) -> Unit,
    onSelectSort: (SortOption) -> Unit,
    onBatchSetStatus: (Set<String>, WatchStatus) -> Unit,
    onBatchAddToList: (String, Set<String>) -> Unit,
    onBatchRemove: (Set<String>) -> Unit,
    onOpenDetail: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showSortSheet by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var showBatchListSheet by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val haptics = LocalHapticFeedback.current
    val stateMap = remember(payload.states) { payload.states.associateBy { it.mediaId } }

    val filteredItems = remember(
        payload.items, stateMap, activeFilter, typeFilter, tagFilter, favoritesOnly, sortOption
    ) {
        val base = payload.items.filter { item ->
            val st = stateMap[item.id]
            val matchesStatus = activeFilter == null || st?.status == activeFilter
            val matchesType = typeFilter == null || item.type == typeFilter
            val matchesTag = tagFilter == null || st?.ratingTag == tagFilter
            val matchesFav = !favoritesOnly || st?.isFavorite == true
            matchesStatus && matchesType && matchesTag && matchesFav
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
    val gridState = rememberLazyGridState()

    BackHandler(enabled = selectedIds.isNotEmpty()) {
        selectedIds = emptySet()
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(columns),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = topPadding.calculateTopPadding() + 12.dp,
                bottom = spectraNavBarContentPadding().calculateBottomPadding() + 24.dp,
                start = 16.dp,
                end = 22.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
        item(span = { GridItemSpan(columns) }) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (selectedIds.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${selectedIds.size} selected", style = PetalText.rowTitle, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Row {
                                IconButton(onClick = {
                                    onBatchSetStatus(selectedIds, WatchStatus.WATCHLIST)
                                    selectedIds = emptySet()
                                }) {
                                    Icon(Icons.Rounded.Bookmark, "Move to Watchlist")
                                }
                                IconButton(onClick = {
                                    onBatchSetStatus(selectedIds, WatchStatus.WATCHED)
                                    selectedIds = emptySet()
                                }) {
                                    Icon(Icons.Rounded.CheckCircle, "Mark Watched")
                                }
                                IconButton(onClick = { showBatchListSheet = true }) {
                                    Icon(Icons.Rounded.Layers, "Add to Shelf")
                                }
                                IconButton(onClick = {
                                    onBatchRemove(selectedIds)
                                    selectedIds = emptySet()
                                }) {
                                    Icon(Icons.Rounded.Delete, "Remove")
                                }
                                IconButton(onClick = { selectedIds = emptySet() }) {
                                    Icon(Icons.Rounded.Close, "Cancel")
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PetalSectionLabel("Watchlist (${filteredItems.size})")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PetalTonalButton(
                                onClick = { showFilterSheet = true },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Rounded.FilterList, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Filter")
                            }
                            PetalTonalButton(
                                onClick = { showSortSheet = true },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Rounded.Sort, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Sort")
                            }
                        }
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
                    Icon(Icons.Rounded.Bookmark, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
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
                val isSelected = item.id in selectedIds
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .then(
                            if (isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(20.dp))
                            else Modifier
                        )
                        .combinedClickable(
                            onClick = {
                                if (selectedIds.isNotEmpty()) {
                                    selectedIds = if (isSelected) selectedIds - item.id else selectedIds + item.id
                                } else {
                                    onOpenDetail(item.id)
                                }
                            },
                            onLongClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                selectedIds = if (isSelected) selectedIds - item.id else selectedIds + item.id
                            }
                        )
                ) {
                    MediaPosterCard(
                        item = item,
                        onClick = {
                            if (selectedIds.isNotEmpty()) {
                                selectedIds = if (isSelected) selectedIds - item.id else selectedIds + item.id
                            } else {
                                onOpenDetail(item.id)
                            }
                        }
                    )
                }
            }
        }
    }
        ExpressiveScrollBar(
            gridState = gridState,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(
                    top = topPadding.calculateTopPadding() + 16.dp,
                    bottom = spectraNavBarContentPadding().calculateBottomPadding() + 24.dp
                ),
            dragLabelProvider = { idx ->
                filteredItems.getOrNull(idx)?.title?.take(1)?.uppercase()
            }
        )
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

    if (showFilterSheet) {
        PetalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            title = "Filter Library"
        ) {
            Text("Format", style = PetalText.badge, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PetalFilterChip(
                    selected = typeFilter == null,
                    onClick = { onSelectTypeFilter(null) },
                    label = { Text("All") }
                )
                MediaType.entries.forEach { t ->
                    PetalFilterChip(
                        selected = typeFilter == t,
                        onClick = { onSelectTypeFilter(if (typeFilter == t) null else t) },
                        label = { Text(t.label) }
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text("Rating Tier", style = PetalText.badge, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(RatingTag.entries.size) { idx ->
                    val tag = RatingTag.entries[idx]
                    PetalFilterChip(
                        selected = tagFilter == tag,
                        onClick = { onSelectTagFilter(if (tagFilter == tag) null else tag) },
                        label = { Text(tag.label) }
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showBatchListSheet) {
        PetalBottomSheet(
            onDismissRequest = { showBatchListSheet = false },
            title = "Add ${selectedIds.size} Titles to Shelf"
        ) {
            if (payload.lists.isEmpty()) {
                Text("No custom shelves yet. Create one in Lists.")
            } else {
                PetalGroup(rowCount = payload.lists.size) { idx, pos ->
                    val list = payload.lists[idx]
                    PetalGroupNavigationRow(
                        title = list.name,
                        subtitle = "${list.itemIds.size} titles",
                        icon = Icons.Rounded.Layers,
                        position = pos,
                        onClick = {
                            onBatchAddToList(list.id, selectedIds)
                            selectedIds = emptySet()
                            showBatchListSheet = false
                        }
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
