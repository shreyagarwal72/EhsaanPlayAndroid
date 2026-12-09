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
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.ehsaan.play.data.model.EhsaanBackupPayload
import com.ehsaan.play.data.model.MediaItem
import com.ehsaan.play.data.model.MediaType
import com.ehsaan.play.data.model.WatchStatus
import com.ehsaan.play.ui.m3e.PetalBadgeVariant
import com.ehsaan.play.ui.m3e.PetalGroup
import com.ehsaan.play.ui.m3e.PetalGroupPosition
import com.ehsaan.play.ui.m3e.PetalGroupStatRow
import com.ehsaan.play.ui.m3e.PetalHeroCard
import com.ehsaan.play.ui.m3e.PetalLinearProgress
import com.ehsaan.play.ui.m3e.PetalMaterialShapes
import com.ehsaan.play.ui.m3e.PetalSectionLabel
import com.ehsaan.play.ui.m3e.PetalSettingsSection
import com.ehsaan.play.ui.m3e.PetalText
import com.ehsaan.play.ui.m3e.PetalTonalButton
import com.ehsaan.play.ui.m3e.spectraNavBarContentPadding

@Composable
fun HomeScreen(
    payload: EhsaanBackupPayload,
    topPadding: PaddingValues,
    onOpenDetail: (String) -> Unit,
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
    var mixSeedOffset by remember { mutableIntStateOf(0) }
    val dailyMix = remember(payload.items, stateMap, mixSeedOffset) {
        val unwatched = payload.items.filter { stateMap[it.id]?.status != WatchStatus.WATCHED }
        if (unwatched.isEmpty()) payload.items.take(6)
        else unwatched.indices.map { i -> unwatched[(i + mixSeedOffset) % unwatched.size] }.distinct().take(6)
    }

    val totalWatched = payload.states.count { it.status == WatchStatus.WATCHED }
    val totalWatchlist = payload.states.count { it.status == WatchStatus.WATCHLIST }
    val totalFavorites = payload.states.count { it.isFavorite }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = topPadding.calculateTopPadding() + 12.dp,
            bottom = spectraNavBarContentPadding().calculateBottomPadding() + 24.dp,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Hero Slideshow
        if (heroItems.isNotEmpty()) {
            item {
                val pagerState = rememberPagerState(pageCount = { heroItems.size })
                HorizontalPager(
                    state = pagerState,
                    pageSpacing = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) { page ->
                    val item = heroItems[page]
                    HeroFeatureCard(
                        item = item,
                        backdropOpacity = payload.settings.heroBackdropOpacity,
                        onClick = { onOpenDetail(item.id) }
                    )
                }
            }
        }

        // 2. Daily Mix Showcase (6 M3E Expressive Shapes)
        if (dailyMix.isNotEmpty()) {
            item {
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
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(dailyMix.size) { index ->
                            val item = dailyMix[index]
                            val shapeHolder = m3eShapes[index % m3eShapes.size]
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(104.dp)
                                    .clickable { onOpenDetail(item.id) }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(96.dp)
                                        .clip(shapeHolder.toShape())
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

        // 3. Continue Watching Rail (with Wavy Linear Progress)
        if (continueWatching.isNotEmpty()) {
            item {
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

        // 4. Cinema Shelf Containment Stats
        item {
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
            }
        }

        // 5. Personal Favorites Rail
        if (favorites.isNotEmpty()) {
            item {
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
                    Surface(
                        shape = CircleShape,
                        color = scheme.primaryContainer
                    ) {
                        Text(
                            text = item.type.label,
                            style = PetalText.badge,
                            color = scheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (item.rating > 0.0) {
                        Surface(
                            shape = CircleShape,
                            color = scheme.secondaryContainer
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = scheme.onSecondaryContainer,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = String.format("%.1f", item.rating),
                                    style = PetalText.badge,
                                    color = scheme.onSecondaryContainer
                                )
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
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = scheme.surfaceContainerHigh,
        modifier = modifier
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
