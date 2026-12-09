package com.ehsaan.play.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.ehsaan.play.data.model.CastMember
import com.ehsaan.play.data.model.EhsaanBackupPayload
import com.ehsaan.play.data.model.MediaItem
import com.ehsaan.play.data.model.MediaType
import com.ehsaan.play.data.model.PersonDetails
import com.ehsaan.play.data.model.PersonalMediaState
import com.ehsaan.play.data.model.RatingTag
import com.ehsaan.play.data.model.WatchStatus
import com.ehsaan.play.ui.m3e.ExpressiveHeader
import com.ehsaan.play.ui.m3e.ExpressiveTopBarContent
import com.ehsaan.play.ui.m3e.HeaderActionIcon
import com.ehsaan.play.ui.m3e.SmoothRoundedShape
import com.ehsaan.play.ui.m3e.PetalBadgeVariant
import com.ehsaan.play.ui.m3e.PetalBottomSheet
import com.ehsaan.play.ui.m3e.PetalButton
import com.ehsaan.play.ui.m3e.PetalFilterChip
import com.ehsaan.play.ui.m3e.PetalGroup
import com.ehsaan.play.ui.m3e.PetalGroupCheckboxRow
import com.ehsaan.play.ui.m3e.PetalGroupNavigationRow
import com.ehsaan.play.ui.m3e.PetalGroupPosition
import com.ehsaan.play.ui.m3e.PetalGroupStatRow
import com.ehsaan.play.ui.m3e.PetalHeroCard
import com.ehsaan.play.ui.m3e.PetalSettingsSection
import com.ehsaan.play.ui.m3e.PetalSliderRow
import com.ehsaan.play.ui.m3e.PetalText
import com.ehsaan.play.ui.m3e.SpectraPredictiveBackContainer
import com.ehsaan.play.ui.m3e.ToggleSegmentButton
import com.ehsaan.play.ui.m3e.sliders.WavyArcSlider
import com.ehsaan.play.ui.m3e.sliders.WavySliderExpressive
import com.ehsaan.play.ui.m3e.spectraContainer
import com.ehsaan.play.util.PosterColorExtractor
import com.ehsaan.play.util.PosterPalette
import com.ehsaan.play.util.PosterPaletteStyle
import racra.compose.smooth_corner_rect_library.AbsoluteSmoothCornerShape

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MediaDetailScreen(
    mediaId: String,
    payload: EhsaanBackupPayload,
    personDetails: PersonDetails? = null,
    personLoading: Boolean = false,
    onEnrich: (String) -> Unit,
    onLoadPerson: (Int, String) -> Unit = { _, _ -> },
    onClearPerson: () -> Unit = {},
    onOpenCredit: (MediaItem) -> Unit = {},
    onBack: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSetStatus: (String, WatchStatus) -> Unit,
    onSetRatingTag: (String, RatingTag?) -> Unit,
    onToggleEpisode: (String, String) -> Unit,
    onUpdateState: (String, (PersonalMediaState) -> PersonalMediaState) -> Unit,
    onToggleList: (String, String) -> Unit,
    onOpenSimilar: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    val item = payload.items.find { it.id == mediaId } ?: return
    val state = payload.states.find { it.mediaId == mediaId } ?: PersonalMediaState(mediaId = mediaId)
    var showListsSheet by remember { mutableStateOf(false) }
    var selectedCastMember by remember { mutableStateOf<CastMember?>(null) }
    var posterPalette by remember { mutableStateOf<PosterPalette?>(null) }
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val similarItems = remember(item, payload.items) {
        payload.items.filter { other ->
            other.id != item.id && other.genres.any { it in item.genres }
        }.take(6)
    }

    LaunchedEffect(mediaId) {
        onEnrich(mediaId)
    }

    val paletteStyle = remember(payload.settings.posterPaletteStyle) {
        runCatching { PosterPaletteStyle.valueOf(payload.settings.posterPaletteStyle) }
            .getOrDefault(PosterPaletteStyle.EXPRESSIVE)
    }

    LaunchedEffect(item.posterUrl, isDark, paletteStyle) {
        val url = item.posterUrl ?: return@LaunchedEffect
        runCatching {
            val req = ImageRequest.Builder(context)
                .data(url)
                .allowHardware(false)
                .build()
            val result = ImageLoader(context).execute(req)
            val bmp = result.image?.toBitmap()
            if (bmp != null) {
                posterPalette = PosterColorExtractor.extractPalette(bmp, isDark, paletteStyle)
            }
        }
    }

    val baseScheme = MaterialTheme.colorScheme
    val detailScheme = remember(baseScheme, posterPalette, payload.settings.usePosterThemeOnDetail) {
        val p = posterPalette
        if (p != null && payload.settings.usePosterThemeOnDetail) {
            baseScheme.copy(
                primary = p.primary,
                primaryContainer = p.primaryContainer,
                secondaryContainer = p.secondaryContainer,
                tertiaryContainer = p.tertiaryContainer
            )
        } else baseScheme
    }

    MaterialTheme(colorScheme = detailScheme) {
    val listState = rememberLazyListState()
    val collapseFraction by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / 160f).coerceIn(0f, 1f)
        }
    }

    SpectraPredictiveBackContainer(
        enabled = true,
        behindRoute = "main_feed",
        modifier = Modifier.spectraContainer(key = "media_${item.id}", isPage = true),
        onBack = {
            onBack()
            true
        }
    ) {
        val scheme = MaterialTheme.colorScheme
        val glow = posterPalette?.primary ?: scheme.primary

        Scaffold(
            topBar = {
                Surface(
                    color = scheme.surfaceContainerHigh.copy(alpha = 0.94f),
                    shape = SmoothRoundedShape(bottomStart = 32.dp, bottomEnd = 32.dp),
                    tonalElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .height(if (collapseFraction > 0.5f) 64.dp else 88.dp)
                    ) {
                        ExpressiveTopBarContent(
                            title = item.title,
                            subtitle = listOfNotNull(
                                item.year.takeIf { it.isNotBlank() },
                                item.type.label,
                                item.director.takeIf { it.isNotBlank() }
                            ).joinToString(" • "),
                            collapseFraction = collapseFraction,
                            collapsedTitleStartPadding = 56.dp,
                            expandedTitleStartPadding = 56.dp,
                            collapsedTitleEndPadding = 104.dp,
                            expandedTitleEndPadding = 104.dp,
                            containerHeightRange = 88.dp to 64.dp
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.Center)
                                .padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                HeaderActionIcon(
                                    icon = if (state.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "Favorite",
                                    emphasized = state.isFavorite,
                                    onClick = { onToggleFavorite(item.id) }
                                )
                                HeaderActionIcon(
                                    icon = Icons.Rounded.Layers,
                                    contentDescription = "Add to List",
                                    onClick = { showListsSheet = true }
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(glow.copy(alpha = 0.22f), scheme.background)
                        )
                    ),
                contentPadding = PaddingValues(
                    top = innerPadding.calculateTopPadding() + 12.dp,
                    bottom = 104.dp,
                    start = 16.dp,
                    end = 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Poster & Quick Badges
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(116.dp)
                                .aspectRatio(0.68f)
                                .clip(AbsoluteSmoothCornerShape(22.dp, 60))
                                .background(posterPalette?.primaryContainer ?: scheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!item.posterUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = item.posterUrl,
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = if (item.type == MediaType.TV) Icons.Rounded.Tv else Icons.Rounded.Movie,
                                    contentDescription = null,
                                    tint = scheme.onPrimaryContainer,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (item.tagline.isNotBlank()) {
                                Text(
                                    text = item.tagline,
                                    style = PetalText.rowSubtitle,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                item.genres.forEach { genre ->
                                    Surface(shape = RoundedCornerShape(50), color = scheme.secondaryContainer) {
                                        Text(
                                            text = genre,
                                            style = PetalText.badge,
                                            color = scheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            item.trailerKey?.let { key ->
                                PetalButton(
                                    onClick = {
                                        runCatching {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=$key"))
                                            context.startActivity(intent)
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Watch Trailer")
                                }
                            }
                        }
                    }
                }

                // Watch Status (PixelMusicApp ToggleSegmentButton)
                item {
                    PetalSettingsSection(title = "Watch Status") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WatchStatus.entries.forEach { status ->
                                ToggleSegmentButton(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp),
                                    active = state.status == status,
                                    activeColor = posterPalette?.primary ?: scheme.primary,
                                    inactiveColor = scheme.surfaceContainerHigh,
                                    onClick = { onSetStatus(item.id, status) },
                                    text = status.label,
                                    imageVector = when (status) {
                                        WatchStatus.WATCHLIST -> Icons.Rounded.Bookmark
                                        WatchStatus.IN_PROGRESS -> Icons.Rounded.PlayArrow
                                        WatchStatus.WATCHED -> Icons.Rounded.CheckCircle
                                    }
                                )
                            }
                        }
                    }
                }

                // Wavy Expressive Progress Slider + TV Episode Checklist
                item {
                    PetalSettingsSection(title = "Progress") {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = scheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Completion", style = PetalText.rowTitle)
                                    Text(
                                        "${(state.progressPercent * 100).toInt()}%",
                                        style = PetalText.badge,
                                        color = scheme.primary
                                    )
                                }
                                WavySliderExpressive(
                                    value = { state.progressPercent },
                                    onValueChange = { pct ->
                                        onUpdateState(item.id) { it.copy(progressPercent = pct) }
                                    },
                                    isPlaying = state.status == WatchStatus.IN_PROGRESS
                                )
                                if (item.type == MediaType.TV) {
                                    val maxSeasons = item.totalSeasons.coerceAtLeast(1)
                                    val epsInSeason = (item.totalEpisodes.coerceAtLeast(1) / maxSeasons).coerceIn(6, 24)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Season ${state.currentSeason} of $maxSeasons", style = PetalText.rowSubtitle)
                                        Row {
                                            IconButton(onClick = {
                                                onUpdateState(item.id) {
                                                    it.copy(currentSeason = (it.currentSeason - 1).coerceAtLeast(1))
                                                }
                                            }) {
                                                Icon(Icons.Rounded.Remove, "Previous Season")
                                            }
                                            IconButton(onClick = {
                                                onUpdateState(item.id) {
                                                    it.copy(currentSeason = (it.currentSeason + 1).coerceAtMost(maxSeasons))
                                                }
                                            }) {
                                                Icon(Icons.Rounded.Add, "Next Season")
                                            }
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "Episode ${state.currentEpisode}",
                                            style = PetalText.rowSubtitle
                                        )
                                        Row {
                                            IconButton(onClick = {
                                                onUpdateState(item.id) {
                                                    it.copy(currentEpisode = (it.currentEpisode - 1).coerceAtLeast(1))
                                                }
                                            }) {
                                                Icon(Icons.Rounded.Remove, "Previous Episode")
                                            }
                                            IconButton(onClick = {
                                                onUpdateState(item.id) {
                                                    it.copy(currentEpisode = it.currentEpisode + 1)
                                                }
                                            }) {
                                                Icon(Icons.Rounded.Add, "Next Episode")
                                            }
                                        }
                                    }
                                    // Episode Checklist Chips for Current Season
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        (1..epsInSeason).forEach { ep ->
                                            val key = "S${state.currentSeason}E$ep"
                                            PetalFilterChip(
                                                selected = key in state.watchedEpisodes,
                                                onClick = { onToggleEpisode(item.id, key) },
                                                label = { Text("E$ep") }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Cinema Journal (WavyArcSlider Dial + FancySlider Rating + RatingTags)
                item {
                    PetalSettingsSection(title = "Cinema Journal") {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Surface(
                                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 6.dp, bottomEnd = 6.dp),
                                color = scheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(88.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        WavyArcSlider(
                                            value = state.personalRating,
                                            onValueChange = { score ->
                                                onUpdateState(item.id) { it.copy(personalRating = score) }
                                            },
                                            valueRange = 0f..10f,
                                            activeTrackColor = posterPalette?.primary ?: scheme.primary,
                                            thumbColor = posterPalette?.primary ?: scheme.primary,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Text(
                                            text = String.format("%.1f", state.personalRating),
                                            style = PetalText.rowTitle
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        PetalSliderRow(
                                            title = "Personal Rating",
                                            subtitle = "Dial or slide 0.0 to 10.0",
                                            value = state.personalRating,
                                            onValueChange = { score ->
                                                onUpdateState(item.id) { it.copy(personalRating = score) }
                                            },
                                            valueRange = 0f..10f,
                                            steps = 19,
                                            valueLabel = String.format("%.1f", state.personalRating)
                                        )
                                    }
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 24.dp, bottomEnd = 24.dp),
                                color = scheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                FlowRow(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RatingTag.entries.forEach { tag ->
                                        PetalFilterChip(
                                            selected = state.ratingTag == tag,
                                            onClick = { onSetRatingTag(item.id, tag) },
                                            label = { Text(tag.label) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Where to Watch
                if (item.providers.isNotEmpty()) {
                    item {
                        PetalSettingsSection(title = "Where to Watch") {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item.providers.forEach { provider ->
                                    Surface(shape = CircleShape, color = scheme.tertiaryContainer) {
                                        Text(
                                            text = provider.name,
                                            style = PetalText.badge,
                                            color = scheme.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Cast & Crew Rail
                if (item.cast.isNotEmpty()) {
                    item {
                        PetalSettingsSection(title = "Cast & Crew") {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(item.cast, key = { "${it.id}_${it.name}" }) { member ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .width(84.dp)
                                            .clickable {
                                                selectedCastMember = member
                                                onLoadPerson(member.id, member.name)
                                            }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(CircleShape)
                                                .background(scheme.secondaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (!member.profileUrl.isNullOrBlank()) {
                                                AsyncImage(
                                                    model = member.profileUrl,
                                                    contentDescription = member.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Icon(Icons.Rounded.Person, null, tint = scheme.onSecondaryContainer)
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(member.name, style = PetalText.badge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (member.character.isNotBlank()) {
                                            Text(
                                                member.character,
                                                style = PetalText.rowSubtitle,
                                                color = scheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Overview
                if (item.overview.isNotBlank()) {
                    item {
                        PetalSettingsSection(title = "Overview") {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = scheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = item.overview,
                                    style = PetalText.rowSubtitle,
                                    color = scheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    }
                }

                // Notes
                item {
                    var notesDraft by remember(mediaId) { mutableStateOf(state.notes) }
                    PetalSettingsSection(title = "Personal Notes") {
                        OutlinedTextField(
                            value = notesDraft,
                            onValueChange = {
                                notesDraft = it
                                onUpdateState(item.id) { st -> st.copy(notes = it) }
                            },
                            placeholder = { Text("Write your thoughts, favorite quotes, or rewatch notes...") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3
                        )
                    }
                }

                // Similar Titles
                if (similarItems.isNotEmpty()) {
                    item {
                        PetalSettingsSection(title = "Similar in Library") {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(similarItems, key = { "sim_${it.id}" }) { sim ->
                                    MediaPosterCard(
                                        item = sim,
                                        onClick = { onOpenSimilar(sim.id) },
                                        modifier = Modifier.width(116.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Metadata & Delete
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        if (item.rating > 0.0) {
                            PetalGroupStatRow(
                                icon = Icons.Rounded.Star,
                                label = "Community Rating",
                                value = String.format("%.1f", item.rating),
                                variant = PetalBadgeVariant.PRIMARY,
                                position = PetalGroupPosition.TOP
                            )
                        }
                        PetalGroupStatRow(
                            icon = Icons.Rounded.Delete,
                            label = "Remove from Library",
                            value = "",
                            variant = PetalBadgeVariant.ERROR,
                            position = if (item.rating > 0.0) PetalGroupPosition.BOTTOM else PetalGroupPosition.SINGLE,
                            onClick = {
                                onDelete(item.id)
                                onBack()
                            }
                        )
                    }
                }
            }
        }
    }

    if (showListsSheet) {
        PetalBottomSheet(
            onDismissRequest = { showListsSheet = false },
            title = "Add to Collection"
        ) {
            if (payload.lists.isEmpty()) {
                Text("No collections yet. Create one in the Lists tab.")
            } else {
                PetalGroup(rowCount = payload.lists.size) { idx, pos ->
                    val list = payload.lists[idx]
                    PetalGroupCheckboxRow(
                        icon = Icons.Rounded.Layers,
                        title = list.name,
                        subtitle = "${list.itemIds.size} titles",
                        checked = item.id in list.itemIds,
                        onCheckedChange = { onToggleList(list.id, item.id) },
                        position = pos
                    )
                }
            }
            Spacer(Modifier.navigationBarsPadding().height(16.dp))
        }
    }

    selectedCastMember?.let { member ->
        PetalBottomSheet(
            onDismissRequest = {
                selectedCastMember = null
                onClearPerson()
            },
            title = personDetails?.name ?: member.name
        ) {
            if (personLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularWavyProgressIndicator()
                }
            } else {
                PetalHeroCard {
                    Text(
                        text = if (member.character.isNotBlank()) "Role: ${member.character}" else (personDetails?.knownForDepartment?.ifBlank { "Cast Member" } ?: "Cast Member"),
                        style = PetalText.rowTitle
                    )
                    val bio = personDetails?.biography?.takeIf { it.isNotBlank() }
                        ?: "Appears in ${item.title} (${item.year})"
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = bio,
                        style = PetalText.rowSubtitle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val credits = personDetails?.credits.orEmpty()
                if (credits.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text("Known For", style = PetalText.badge, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))
                    PetalGroup(rowCount = credits.take(6).size) { idx, pos ->
                        val credit = credits[idx]
                        PetalGroupNavigationRow(
                            title = credit.title,
                            subtitle = "${credit.type.label} • ${credit.year}",
                            icon = Icons.Rounded.Movie,
                            position = pos,
                            onClick = {
                                selectedCastMember = null
                                onClearPerson()
                                onOpenCredit(credit)
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.navigationBarsPadding().height(16.dp))
        }
    }
    }
}
