package com.ehsaan.play.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ehsaan.play.data.model.MediaItem
import com.ehsaan.play.data.model.WatchStatus
import com.ehsaan.play.ui.m3e.PetalBadgeVariant
import com.ehsaan.play.ui.m3e.PetalBottomSheet
import com.ehsaan.play.ui.m3e.PetalButton
import com.ehsaan.play.ui.m3e.PetalFilterChip
import com.ehsaan.play.ui.m3e.PetalGroup
import com.ehsaan.play.ui.m3e.PetalGroupNavigationRow
import com.ehsaan.play.ui.m3e.PetalGroupPosition
import com.ehsaan.play.ui.m3e.PetalHeroCard
import com.ehsaan.play.ui.m3e.PetalLinearProgress
import com.ehsaan.play.ui.m3e.PetalText
import com.ehsaan.play.ui.m3e.PetalTonalButton
import com.ehsaan.play.ui.m3e.SpectraContainedLoadingIndicator
import com.ehsaan.play.ui.m3e.SpectraSearchField

@Composable
fun SearchBottomSheet(
    localItems: List<MediaItem>,
    remoteResults: List<MediaItem>,
    searchHistory: List<String> = emptyList(),
    isSearching: Boolean,
    searchError: String?,
    onQuerySubmit: (String) -> Unit,
    onSelectLocal: (String) -> Unit,
    onAddRemote: (MediaItem) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    LaunchedEffect(query) {
        if (query.trim().length >= 2) {
            kotlinx.coroutines.delay(350)
            onQuerySubmit(query)
        }
    }
    val localMatches = remember(query, localItems) {
        if (query.isBlank()) localItems.take(6)
        else localItems.filter { it.title.contains(query, ignoreCase = true) }
    }

    PetalBottomSheet(
        onDismissRequest = onDismiss,
        title = "Search Cinema"
    ) {
        SpectraSearchField(
            query = query,
            onQueryChange = { query = it },
            placeholder = "Search library, TMDB, or OMDb...",
            autoFocus = true,
            onSearch = { onQuerySubmit(query) },
            modifier = Modifier.fillMaxWidth()
        )
        if (query.isBlank() && searchHistory.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(searchHistory.size) { idx ->
                    val hist = searchHistory[idx]
                    PetalFilterChip(
                        selected = false,
                        onClick = {
                            query = hist
                            onQuerySubmit(hist)
                        },
                        label = { Text(hist) }
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            PetalTonalButton(
                onClick = { onQuerySubmit(query) },
                enabled = query.isNotBlank()
            ) {
                Text("Search Online")
            }
        }
        if (isSearching) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                SpectraContainedLoadingIndicator()
            }
        }
        searchError?.let { err ->
            Text(
                text = err,
                style = PetalText.rowSubtitle,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(vertical = 6.dp)
            )
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (localMatches.isNotEmpty()) {
                item {
                    Text("In Your Library", style = PetalText.badge, color = MaterialTheme.colorScheme.primary)
                }
                itemsIndexed(localMatches, key = { _, it -> "local_${it.id}" }) { idx, item ->
                    PetalGroupNavigationRow(
                        title = item.title,
                        subtitle = "${item.type.label} • ${item.year}",
                        icon = Icons.Rounded.Movie,
                        variant = PetalBadgeVariant.PRIMARY,
                        position = when {
                            localMatches.size == 1 -> PetalGroupPosition.SINGLE
                            idx == 0 -> PetalGroupPosition.TOP
                            idx == localMatches.lastIndex -> PetalGroupPosition.BOTTOM
                            else -> PetalGroupPosition.MIDDLE
                        },
                        onClick = {
                            onSelectLocal(item.id)
                            onDismiss()
                        }
                    )
                }
            }
            if (query.trim().length >= 2 && !isSearching && remoteResults.isEmpty() && searchError == null) {
                item {
                    Text(
                        "No online matches for \"${query.trim()}\"",
                        style = PetalText.rowSubtitle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }
            if (remoteResults.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(6.dp))
                    Text("Online Results", style = PetalText.badge, color = MaterialTheme.colorScheme.tertiary)
                }
                itemsIndexed(remoteResults, key = { _, it -> "remote_${it.id}" }) { idx, item ->
                    PetalGroupNavigationRow(
                        title = item.title,
                        subtitle = "${item.type.label} • ${item.year} — Tap to add",
                        icon = Icons.Rounded.Add,
                        variant = PetalBadgeVariant.TERTIARY,
                        position = when {
                            remoteResults.size == 1 -> PetalGroupPosition.SINGLE
                            idx == 0 -> PetalGroupPosition.TOP
                            idx == remoteResults.lastIndex -> PetalGroupPosition.BOTTOM
                            else -> PetalGroupPosition.MIDDLE
                        },
                        onClick = {
                            onAddRemote(item)
                            onDismiss()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ImdbImportBottomSheet(
    previewItem: MediaItem?,
    isLoading: Boolean,
    error: String?,
    onLookup: (String) -> Unit,
    onAddItem: (MediaItem) -> Unit,
    onDismiss: () -> Unit
) {
    var input by remember { mutableStateOf("") }
    PetalBottomSheet(
        onDismissRequest = onDismiss,
        title = "IMDb Quick Import"
    ) {
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            label = { Text("IMDb URL or tt-ID (e.g. tt0816692)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        PetalButton(
            onClick = { onLookup(input) },
            enabled = input.isNotBlank() && !isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Fetch from IMDb")
        }
        if (isLoading) {
            Spacer(Modifier.height(14.dp))
            PetalLinearProgress()
        }
        error?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, style = PetalText.rowSubtitle, color = MaterialTheme.colorScheme.error)
        }
        previewItem?.let { item ->
            Spacer(Modifier.height(14.dp))
            PetalHeroCard {
                Text("${item.title} (${item.year})", style = PetalText.rowTitle)
                Spacer(Modifier.height(4.dp))
                Text(
                    item.overview.ifBlank { "${item.type.label} • IMDb ${item.rating}" },
                    style = PetalText.rowSubtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                PetalButton(
                    onClick = {
                        onAddItem(item)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Add to Watchlist")
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun RandomPickBottomSheet(
    items: List<MediaItem>,
    onOpenDetail: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var picked by remember(items) { mutableStateOf(items.randomOrNull()) }
    PetalBottomSheet(
        onDismissRequest = onDismiss,
        title = "Random Pick"
    ) {
        if (picked == null) {
            Text("Your library is empty. Add titles first!")
        } else {
            val current = picked!!
            PetalHeroCard {
                Text(current.title, style = PetalText.rowTitle)
                Spacer(Modifier.height(4.dp))
                Text(
                    "${current.type.label} • ${current.year}\n${current.overview}",
                    style = PetalText.rowSubtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                PetalButton(
                    onClick = {
                        onOpenDetail(current.id)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open Title")
                }
            }
            Spacer(Modifier.height(12.dp))
            PetalTonalButton(
                onClick = { picked = items.randomOrNull() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Shuffle Again")
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun SwapNavBottomSheet(
    swapSearchAndLists: Boolean,
    onConfirmSwap: () -> Unit,
    onDismiss: () -> Unit
) {
    PetalBottomSheet(
        onDismissRequest = onDismiss,
        title = "Swap Search & Lists"
    ) {
        PetalHeroCard {
            Text(
                if (swapSearchAndLists) "Move Lists back to Bottom Bar?" else "Move Search to Bottom Bar?",
                style = PetalText.rowTitle
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "This swaps the Search button in the top header with the Lists shortcut.",
                style = PetalText.rowSubtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            PetalButton(
                onClick = {
                    onConfirmSwap()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Swap Now")
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
