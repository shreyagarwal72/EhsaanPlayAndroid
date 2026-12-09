package com.ehsaan.play.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.ehsaan.play.data.local.LibraryRepository
import com.ehsaan.play.data.model.EhsaanBackupPayload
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
import com.ehsaan.play.ui.m3e.PetalSectionLabel
import com.ehsaan.play.ui.m3e.PetalSkeletonGroup
import com.ehsaan.play.ui.m3e.PetalSwipeActionRow
import com.ehsaan.play.ui.m3e.PetalText
import com.ehsaan.play.ui.m3e.PetalTonalButton
import com.ehsaan.play.ui.m3e.ToggleSegmentButton
import com.ehsaan.play.ui.m3e.spectraNavBarContentPadding

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ListsScreen(
    payload: EhsaanBackupPayload,
    selectedMixGenres: Set<String>,
    genreTopTitle: String?,
    genreTopItems: List<MediaItem>,
    genreTopLoading: Boolean,
    genreTopNotice: String? = null,
    topPadding: PaddingValues,
    onToggleMixGenre: (String) -> Unit,
    onOpenGenreTop: (Set<String>, Int) -> Unit,
    onDismissGenreTop: () -> Unit,
    onAddGenreItem: (MediaItem) -> Unit,
    onSaveGenreAsList: (String, List<MediaItem>) -> Unit,
    onToggleList: (String, String) -> Unit = { _, _ -> },
    onCreateList: (String, String) -> Unit,
    onOpenDetail: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var subMode by remember { mutableIntStateOf(0) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var selectedListId by remember { mutableStateOf<String?>(null) }
    var selectedCount by remember { mutableIntStateOf(15) }
    val haptics = LocalHapticFeedback.current
    val itemMap = remember(payload.items) { payload.items.associateBy { it.id } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = topPadding.calculateTopPadding() + 12.dp,
            bottom = spectraNavBarContentPadding().calculateBottomPadding() + 24.dp,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ToggleSegmentButton(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp),
                        active = subMode == 0,
                        activeColor = MaterialTheme.colorScheme.primary,
                        inactiveColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        onClick = { subMode = 0 },
                        text = "Collections",
                        imageVector = Icons.Rounded.Layers
                    )
                    ToggleSegmentButton(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp),
                        active = subMode == 1,
                        activeColor = MaterialTheme.colorScheme.primary,
                        inactiveColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        onClick = { subMode = 1 },
                        text = "Genres",
                        imageVector = Icons.Rounded.AutoAwesome
                    )
                }
                if (subMode == 0) {
                    PetalTonalButton(
                        onClick = { showCreateSheet = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                        Text("New")
                    }
                }
            }
        }

        if (subMode == 0) {
            if (payload.lists.isEmpty()) {
                item {
                    PetalHeroCard {
                        Icon(Icons.Rounded.Layers, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("No custom collections yet", style = PetalText.rowTitle)
                        Text(
                            "Create themed cinema shelves to organize your movies and series.",
                            style = PetalText.rowSubtitle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                item {
                    PetalSectionLabel("Custom Shelves")
                }
                item {
                    PetalGroup(rowCount = payload.lists.size) { idx, pos ->
                        val list = payload.lists[idx]
                        PetalGroupNavigationRow(
                            title = list.name,
                            subtitle = list.description.ifBlank { "${list.itemIds.size} titles" },
                            icon = Icons.Rounded.Layers,
                            variant = PetalBadgeVariant.PRIMARY,
                            position = pos,
                            trailing = {
                                Text("${list.itemIds.size}", style = PetalText.badge, color = MaterialTheme.colorScheme.primary)
                            },
                            onClick = { selectedListId = list.id }
                        )
                    }
                }
            }
        } else {
            item {
                PetalHeroCard {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("AI Genre Curation & Mix Mode", style = PetalText.rowTitle)
                    Text(
                        "Tap a genre to generate its Top $selectedCount collection, or long-press multiple genres to mix.",
                        style = PetalText.rowSubtitle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(10, 15, 25, 50).forEach { cnt ->
                            PetalFilterChip(
                                selected = selectedCount == cnt,
                                onClick = { selectedCount = cnt },
                                label = { Text("Top $cnt") }
                            )
                        }
                    }
                }
            }
            items(LibraryRepository.CURATED_GENRES, key = { it.id }) { genre ->
                val isSelected = genre.id in selectedMixGenres
                val accent = Color(android.graphics.Color.parseColor(genre.accentHex))
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .combinedClickable(
                            onClick = {
                                if (selectedMixGenres.isNotEmpty()) {
                                    onToggleMixGenre(genre.id)
                                } else {
                                    onOpenGenreTop(setOf(genre.id), selectedCount)
                                }
                            },
                            onLongClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onToggleMixGenre(genre.id)
                            }
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(accent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(genre.name, style = PetalText.rowTitle)
                            Text(
                                genre.subtitle,
                                style = PetalText.rowSubtitle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        PetalBottomSheet(
            onDismissRequest = { showCreateSheet = false },
            title = "Create Collection"
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Collection Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = desc,
                onValueChange = { desc = it },
                label = { Text("Description (optional)") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            PetalButton(
                onClick = {
                    onCreateList(name, desc)
                    showCreateSheet = false
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Collection")
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    selectedListId?.let { listId ->
        val list = payload.lists.find { it.id == listId }
        if (list != null) {
            PetalBottomSheet(
                onDismissRequest = { selectedListId = null },
                title = list.name
            ) {
                val listItems = list.itemIds.mapNotNull { itemMap[it] }
                if (listItems.isEmpty()) {
                    Text(
                        "No titles in this shelf yet. Add titles from any detail page.",
                        style = PetalText.rowSubtitle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    PetalGroup(rowCount = listItems.size) { idx, pos ->
                        val item = listItems[idx]
                        PetalSwipeActionRow(
                            position = pos,
                            isFavorite = false,
                            onToggleFavorite = {
                                selectedListId = null
                                onOpenDetail(item.id)
                            },
                            onHide = { onToggleList(list.id, item.id) }
                        ) {
                            PetalGroupNavigationRow(
                                title = item.title,
                                subtitle = "${item.type.label} • ${item.year} (Swipe to remove)",
                                icon = Icons.Rounded.Layers,
                                position = pos,
                                onClick = {
                                    selectedListId = null
                                    onOpenDetail(item.id)
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (genreTopTitle != null) {
        PetalBottomSheet(
            onDismissRequest = onDismissGenreTop,
            title = genreTopTitle
        ) {
            if (genreTopLoading) {
                PetalSkeletonGroup(rowCount = 5)
            } else {
                genreTopNotice?.let { notice ->
                    Text(
                        text = notice,
                        style = PetalText.rowSubtitle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                }
                PetalButton(
                    onClick = {
                        onSaveGenreAsList(genreTopTitle, genreTopItems)
                        onDismissGenreTop()
                    },
                    enabled = genreTopItems.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save All as Custom Shelf")
                }
                Spacer(Modifier.height(12.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(genreTopItems, key = { idx, it -> "g_${it.id}_$idx" }) { idx, item ->
                        PetalGroupNavigationRow(
                            title = "#${idx + 1} ${item.title}",
                            subtitle = "${item.type.label} • ${item.year}",
                            icon = Icons.Rounded.Movie,
                            variant = PetalBadgeVariant.PRIMARY,
                            position = when {
                                genreTopItems.size == 1 -> PetalGroupPosition.SINGLE
                                idx == 0 -> PetalGroupPosition.TOP
                                idx == genreTopItems.lastIndex -> PetalGroupPosition.BOTTOM
                                else -> PetalGroupPosition.MIDDLE
                            },
                            onClick = {
                                onAddGenreItem(item)
                                onDismissGenreTop()
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
