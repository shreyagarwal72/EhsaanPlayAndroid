package com.ehsaan.play.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.ehsaan.play.R
import com.ehsaan.play.data.local.LibraryRepository
import com.ehsaan.play.data.model.EhsaanBackupPayload
import com.ehsaan.play.data.model.HomeSectionId
import com.ehsaan.play.data.model.MediaItem
import com.ehsaan.play.data.model.MediaType
import com.ehsaan.play.data.model.WatchStatus
import com.ehsaan.play.ui.m3e.PetalBadgeVariant
import com.ehsaan.play.ui.m3e.PetalBottomSheet
import com.ehsaan.play.ui.m3e.PetalButton
import com.ehsaan.play.ui.m3e.PetalFilterChip
import com.ehsaan.play.ui.m3e.PetalGroupPosition
import com.ehsaan.play.ui.m3e.PetalGroupStatRow
import com.ehsaan.play.ui.m3e.PetalHeroCard
import com.ehsaan.play.ui.m3e.PetalLinearProgress
import com.ehsaan.play.ui.m3e.PetalMaterialShapes
import com.ehsaan.play.ui.m3e.PetalSectionLabel
import com.ehsaan.play.ui.m3e.PetalSettingsSection
import com.ehsaan.play.ui.m3e.PetalShapeState
import com.ehsaan.play.ui.m3e.PetalText
import com.ehsaan.play.ui.m3e.PetalTonalButton
import com.ehsaan.play.ui.m3e.SpectraPullToRefreshBox
import com.ehsaan.play.ui.m3e.spectraContainer
import com.ehsaan.play.ui.m3e.spectraNavBarContentPadding
import racra.compose.smooth_corner_rect_library.AbsoluteSmoothCornerShape
import androidx.compose.ui.res.painterResource

@Composable
fun HomeScreen(
    payload: EhsaanBackupPayload,
    topMovies: List<MediaItem>,
    topSeries: List<MediaItem>,
    isRefreshing: Boolean,
    topPadding: PaddingValues,
    onRefresh: () -> Unit,
    onOpenDetail: (String) -> Unit,
    onAddExploreItem: (MediaItem, WatchStatus, Boolean) -> Unit,
    onRecordDailySwipe: (String) -> Unit,
    onToggleSection: (HomeSectionId) -> Unit,
    onMoveSection: (HomeSectionId, Int) -> Unit,
    onRandomPick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val stateMap = remember(payload.states) { payload.states.associateBy { it.mediaId } }
    val heroItems = remember(payload.items) { payload.items.take(5) }
    val continueWatching = remember(payload.items, stateMap) {
        payload.items.filter { stateMap[it.id]?.status == WatchStatus.IN_PROGRESS }
    }
    val favorites = remember(payload.items, stateMap) {
        payload.items.filter { stateMap[it.id]?.isFavorite == true }
    }
    val recentlyWatched = remember(payload.items, stateMap) {
        payload.items
            .filter { stateMap[it.id]?.status == WatchStatus.WATCHED }
            .sortedByDescending { stateMap[it.id]?.updatedAtEpochMs ?: 0L }
    }
    var mixSeedOffset by remember { mutableIntStateOf(0) }
    val dailyMix = remember(payload.items, stateMap, mixSeedOffset) {
        val unwatched = payload.items.filter { stateMap[it.id]?.status != WatchStatus.WATCHED }
        if (unwatched.isEmpty()) payload.items.take(6)
        else unwatched.indices.map { i -> unwatched[(i + mixSeedOffset) % unwatched.size] }.distinct().take(6)
    }

    val libraryIds = remember(payload.items) { payload.items.map { it.id }.toSet() }
    var exploreFilter by remember { mutableIntStateOf(0) } // 0=All, 1=Movies, 2=Series, 3=Top Rated
    val exploreItems = remember(libraryIds, exploreFilter) {
        val base = LibraryRepository.CURATED_EXPLORE_CATALOG.filterNot { it.id in libraryIds }
            .ifEmpty { LibraryRepository.CURATED_EXPLORE_CATALOG }
        when (exploreFilter) {
            1 -> base.filter { it.type == MediaType.MOVIE }
            2 -> base.filter { it.type == MediaType.TV }
            3 -> base.sortedByDescending { it.rating }
            else -> base
        }
    }

    var showCustomizeSheet by remember { mutableStateOf(false) }
    var showSwipeDeckSheet by remember { mutableStateOf(false) }

    val totalWatched = payload.states.count { it.status == WatchStatus.WATCHED }
    val totalWatchlist = payload.states.count { it.status == WatchStatus.WATCHLIST }
    val totalFavorites = payload.states.count { it.isFavorite }
    val totalHoursWatched = remember(payload.items, stateMap) {
        val mins = payload.items.sumOf { item ->
            val st = stateMap[item.id]
            if (st?.status == WatchStatus.WATCHED) item.runtimeMinutes.coerceAtLeast(90)
            else if (st?.status == WatchStatus.IN_PROGRESS) (item.runtimeMinutes.coerceAtLeast(60) * st.progressPercent).toInt()
            else 0
        }
        mins / 60
    }
    val completionRatio = remember(totalWatched, payload.items.size) {
        if (payload.items.isEmpty()) 0f else (totalWatched.toFloat() / payload.items.size).coerceIn(0f, 1f)
    }
    val avgRating = remember(payload.states) {
        val rated = payload.states.map { it.personalRating }.filter { it > 0f }
        if (rated.isEmpty()) 0f else rated.average().toFloat()
    }
    val topGenres = remember(payload.items) {
        payload.items.flatMap { it.genres }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(3)
            .map { "${it.key} (${it.value})" }
    }

    val orderedVisibleSections = remember(payload.settings.homeSectionOrder, payload.settings.hiddenHomeSections) {
        payload.settings.homeSectionOrder.filterNot { it in payload.settings.hiddenHomeSections }
    }

    SpectraPullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = topPadding.calculateTopPadding() + 12.dp,
                bottom = spectraNavBarContentPadding().calculateBottomPadding() + 24.dp,
                start = 16.dp,
                end = 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
        // Customize Home Header Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PetalSectionLabel("Cinema Feed")
                PetalTonalButton(
                    onClick = { showCustomizeSheet = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Rounded.Tune, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Customize", style = PetalText.badge)
                }
            }
        }

        if (orderedVisibleSections.isEmpty()) {
            item {
                PetalHeroCard {
                    Text("All Home Sections Hidden", style = PetalText.rowTitle)
                    Spacer(Modifier.height(4.dp))
                    Text("Tap Customize above to re-enable your cinema feed.", style = PetalText.rowSubtitle)
                }
            }
        }

        orderedVisibleSections.forEach { sectionId ->
            when (sectionId) {
                HomeSectionId.HERO -> if (heroItems.isNotEmpty()) {
                    item(key = "sec_hero") {
                        val pagerState = rememberPagerState(pageCount = { heroItems.size })
                        HorizontalPager(
                            state = pagerState,
                            pageSpacing = 12.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) { page ->
                            HeroFeatureCard(
                                item = heroItems[page],
                                backdropOpacity = payload.settings.heroBackdropOpacity,
                                onClick = { onOpenDetail(heroItems[page].id) }
                            )
                        }
                    }
                }

                HomeSectionId.DAILY_SWIPE -> {
                    item(key = "sec_swipe") {
                        PetalHeroCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Daily Swipe Deck", style = PetalText.rowTitle)
                                    Text(
                                        "Quickly triage curated cinema into Watchlist, Watched, or Favorites.",
                                        style = PetalText.rowSubtitle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                PetalButton(onClick = { showSwipeDeckSheet = true }) {
                                    Icon(Icons.Rounded.Swipe, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Start")
                                }
                            }
                        }
                    }
                }

                HomeSectionId.DAILY_MIX -> if (dailyMix.isNotEmpty()) {
                    item(key = "sec_dailymix") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PetalSectionLabel("Daily Mix")
                                PetalTonalButton(
                                    onClick = { mixSeedOffset++ },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Rounded.Shuffle, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Remix", style = PetalText.badge)
                                }
                            }
                            val m3eShapes = remember {
                                listOf(
                                    PetalMaterialShapes.Clover4Leaf,
                                    PetalMaterialShapes.Cookie9Sided,
                                    PetalMaterialShapes.Pill,
                                    PetalMaterialShapes.Gem,
                                    PetalMaterialShapes.Flower,
                                    PetalMaterialShapes.Square
                                )
                            }
                            val shapesEnabled = PetalShapeState.enabled
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(dailyMix.size) { index ->
                                    val item = dailyMix[index]
                                    val clipShape = if (shapesEnabled) {
                                        m3eShapes[index % m3eShapes.size].toShape()
                                    } else {
                                        RoundedCornerShape(20.dp)
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .width(104.dp)
                                            .clickable { onOpenDetail(item.id) }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(96.dp)
                                                .clip(clipShape)
                                                .background(MaterialTheme.colorScheme.primaryContainer),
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
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.size(34.dp)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = item.title,
                                            style = PetalText.badge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HomeSectionId.CONTINUE_WATCHING -> if (continueWatching.isNotEmpty()) {
                    item(key = "sec_continue") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            PetalSectionLabel("Continue Watching")
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(continueWatching, key = { it.id }) { item ->
                                    val st = stateMap[item.id]
                                    val progress = st?.progressPercent ?: 0f
                                    Surface(
                                        onClick = { onOpenDetail(item.id) },
                                        shape = RoundedCornerShape(22.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier.width(220.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = item.title,
                                                    style = PetalText.rowTitle,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Icon(
                                                    imageVector = Icons.Rounded.PlayArrow,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            val badge = if (item.type == MediaType.TV && st != null) {
                                                "S${st.currentSeason} : E${st.currentEpisode}"
                                            } else {
                                                "${(progress * 100).toInt()}% watched"
                                            }
                                            Text(
                                                text = badge,
                                                style = PetalText.rowSubtitle,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            PetalLinearProgress(progress = { progress })
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HomeSectionId.CINEMA_SHELF -> {
                    item(key = "sec_shelf") {
                        PetalSettingsSection(title = "Your Cinema Shelf") {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                PetalGroupStatRow(
                                    icon = Icons.Rounded.Movie,
                                    label = "Total Library",
                                    value = "${payload.items.size}",
                                    variant = PetalBadgeVariant.PRIMARY,
                                    position = PetalGroupPosition.TOP,
                                    subtitle = "${payload.items.count { it.type == MediaType.MOVIE }} movies, ${payload.items.count { it.type == MediaType.TV }} series"
                                )
                                PetalGroupStatRow(
                                    icon = Icons.Rounded.Bookmark,
                                    label = "Watchlist Queue",
                                    value = "$totalWatchlist",
                                    variant = PetalBadgeVariant.SECONDARY,
                                    position = PetalGroupPosition.MIDDLE
                                )
                                PetalGroupStatRow(
                                    icon = Icons.Rounded.CheckCircle,
                                    label = "Completed",
                                    value = "$totalWatched",
                                    subtitle = "~${totalHoursWatched}h watched",
                                    variant = PetalBadgeVariant.TERTIARY,
                                    position = PetalGroupPosition.MIDDLE
                                )
                                PetalGroupStatRow(
                                    icon = Icons.Rounded.Favorite,
                                    label = "Favorites",
                                    value = "$totalFavorites",
                                    variant = PetalBadgeVariant.SURFACE_TONAL,
                                    position = PetalGroupPosition.BOTTOM,
                                    onClick = onRandomPick
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            PetalHeroCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Cinema Insights", style = PetalText.rowTitle)
                                    Text(
                                        if (avgRating > 0f) "Avg ${String.format("%.1f", avgRating)}/10" else "${(completionRatio * 100).toInt()}% done",
                                        style = PetalText.badge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                PetalLinearProgress(progress = { completionRatio })
                                if (topGenres.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        "Top Genres: ${topGenres.joinToString(" • ")}",
                                        style = PetalText.rowSubtitle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                HomeSectionId.TOP_MOVIES -> if (topMovies.isNotEmpty()) {
                    item(key = "sec_top_movies") {
                        RankingMediaRail(
                            title = "Top 10 Movies",
                            items = topMovies,
                            onItemClick = { item ->
                                if (item.id !in libraryIds) {
                                    onAddExploreItem(item, WatchStatus.WATCHLIST, false)
                                }
                                onOpenDetail(item.id)
                            }
                        )
                    }
                }

                HomeSectionId.TOP_SERIES -> if (topSeries.isNotEmpty()) {
                    item(key = "sec_top_series") {
                        RankingMediaRail(
                            title = "Top 10 Series",
                            items = topSeries,
                            onItemClick = { item ->
                                if (item.id !in libraryIds) {
                                    onAddExploreItem(item, WatchStatus.WATCHLIST, false)
                                }
                                onOpenDetail(item.id)
                            }
                        )
                    }
                }

                HomeSectionId.FAVORITES -> if (favorites.isNotEmpty()) {
                    item(key = "sec_favorites") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            PetalSectionLabel("Personal Favorites")
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(favorites, key = { it.id }) { item ->
                                    MediaPosterCard(
                                        item = item,
                                        onClick = { onOpenDetail(item.id) },
                                        modifier = Modifier.width(124.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                HomeSectionId.RECENTLY_WATCHED -> if (recentlyWatched.isNotEmpty()) {
                    item(key = "sec_recent") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            PetalSectionLabel("Recently Watched")
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(recentlyWatched, key = { it.id }) { item ->
                                    MediaPosterCard(
                                        item = item,
                                        onClick = { onOpenDetail(item.id) },
                                        modifier = Modifier.width(124.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                HomeSectionId.EXPLORE -> {
                    item(key = "sec_explore") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            PetalSectionLabel("Explore Cinema")
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val labels = listOf("All", "Movies", "Series", "Top Rated")
                                items(labels.size) { idx ->
                                    PetalFilterChip(
                                        selected = exploreFilter == idx,
                                        onClick = { exploreFilter = idx },
                                        label = { Text(labels[idx]) }
                                    )
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(exploreItems, key = { "exp_${it.id}" }) { item ->
                                    MediaPosterCard(
                                        item = item,
                                        onClick = {
                                            onAddExploreItem(item, WatchStatus.WATCHLIST, false)
                                            onOpenDetail(item.id)
                                        },
                                        modifier = Modifier.width(128.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }

    if (showCustomizeSheet) {
        PetalBottomSheet(
            onDismissRequest = { showCustomizeSheet = false },
            title = "Customize Home Feed"
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(payload.settings.homeSectionOrder, key = { it.name }) { sec ->
                    val hidden = sec in payload.settings.hiddenHomeSections
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(sec.label, style = PetalText.rowTitle, modifier = Modifier.weight(1f))
                            Row {
                                IconButton(onClick = { onMoveSection(sec, -1) }) {
                                    Icon(Icons.Rounded.ArrowUpward, "Move Up")
                                }
                                IconButton(onClick = { onMoveSection(sec, 1) }) {
                                    Icon(Icons.Rounded.ArrowDownward, "Move Down")
                                }
                                IconButton(onClick = { onToggleSection(sec) }) {
                                    Icon(
                                        imageVector = if (hidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (hidden) "Show" else "Hide"
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showSwipeDeckSheet) {
        val today = remember { java.time.LocalDate.now().toString() }
        val swipedToday = remember(payload.settings.lastSwipeDate, payload.settings.swipedIdsToday) {
            if (payload.settings.lastSwipeDate == today) payload.settings.swipedIdsToday else emptySet()
        }
        val deckItems = remember(swipedToday) {
            LibraryRepository.CURATED_EXPLORE_CATALOG.filterNot { it.id in swipedToday }
        }
        PetalBottomSheet(
            onDismissRequest = { showSwipeDeckSheet = false },
            title = "Daily Swipe Deck"
        ) {
            val current = deckItems.firstOrNull()
            if (current == null) {
                PetalHeroCard {
                    Text("All Caught Up", style = PetalText.rowTitle)
                    Spacer(Modifier.height(4.dp))
                    Text("You finished today's cinema triage deck.", style = PetalText.rowSubtitle)
                }
            } else {
                PetalHeroCard {
                    Text("${current.title} (${current.year})", style = PetalText.rowTitle)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${current.type.label} • ${current.genres.joinToString(", ")}",
                        style = PetalText.badge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(current.overview, style = PetalText.rowSubtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PetalTonalButton(
                        onClick = { onRecordDailySwipe(current.id) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Close, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Skip")
                    }
                    PetalTonalButton(
                        onClick = {
                            onAddExploreItem(current, WatchStatus.WATCHLIST, false)
                            onRecordDailySwipe(current.id)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Bookmark, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save")
                    }
                    PetalButton(
                        onClick = {
                            onAddExploreItem(current, WatchStatus.WATCHED, true)
                            onRecordDailySwipe(current.id)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Favorite, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Love")
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun RankingMediaRail(
    title: String,
    items: List<MediaItem>,
    onItemClick: (MediaItem) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PetalSectionLabel(title)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(items.size) { index ->
                val item = items[index]
                Box(modifier = Modifier.width(128.dp)) {
                    MediaPosterCard(
                        item = item,
                        onClick = { onItemClick(item) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("#${index + 1}", style = PetalText.badge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroFeatureCard(
    item: MediaItem,
    backdropOpacity: Float,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(28.dp),
        color = scheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val imageUrl = item.backdropUrl ?: item.posterUrl
            if (!imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    alpha = backdropOpacity,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                scheme.surfaceContainerHighest.copy(alpha = 0.92f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(shape = CircleShape, color = scheme.primaryContainer) {
                        Text(
                            text = item.type.label,
                            style = PetalText.badge,
                            color = scheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (item.rating > 0.0) {
                        Surface(shape = CircleShape, color = scheme.secondaryContainer) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Rounded.Star, null, tint = scheme.onSecondaryContainer, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(3.dp))
                                Text(String.format("%.1f", item.rating), style = PetalText.badge, color = scheme.onSecondaryContainer)
                            }
                        }
                    }
                }
                Text(
                    text = item.title,
                    style = PetalText.pageTitle.copy(fontWeight = FontWeight.ExtraBold),
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.tagline.isNotBlank() || item.overview.isNotBlank()) {
                    Text(
                        text = item.tagline.ifBlank { item.overview },
                        style = PetalText.rowSubtitle,
                        color = scheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun MediaPosterCard(
    item: MediaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val cardShape = remember { AbsoluteSmoothCornerShape(20.dp, 60) }
    Surface(
        onClick = onClick,
        shape = cardShape,
        color = scheme.surfaceContainerHigh,
        modifier = modifier.spectraContainer(key = "media_${item.id}", isPage = false)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.68f)
                    .background(scheme.primaryContainer.copy(alpha = 0.45f)),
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
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = item.title,
                    style = PetalText.rowTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOfNotNull(item.year.takeIf { it.isNotBlank() }, item.type.label).joinToString(" • "),
                    style = PetalText.rowSubtitle,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}
