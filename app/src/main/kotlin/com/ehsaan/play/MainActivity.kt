package com.ehsaan.play

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ehsaan.play.data.model.WatchStatus
import com.ehsaan.play.ui.components.EhsaanPlayHeader
import com.ehsaan.play.ui.m3e.AppFont
import com.ehsaan.play.ui.m3e.GSFlexPreset
import com.ehsaan.play.ui.m3e.LocalSpectraAnimatedScope
import com.ehsaan.play.ui.m3e.LocalSpectraSharedScope
import com.ehsaan.play.ui.m3e.PetalBottomSheet
import com.ehsaan.play.ui.m3e.PetalButton
import com.ehsaan.play.ui.m3e.PetalHeroCard
import com.ehsaan.play.ui.m3e.PetalPageBackground
import com.ehsaan.play.ui.m3e.PetalSnackbarHost
import com.ehsaan.play.ui.m3e.PetalText
import com.ehsaan.play.ui.m3e.PredictiveSnapshotStore
import com.ehsaan.play.ui.m3e.SpectraColorPickerDialog
import com.ehsaan.play.ui.m3e.SpectraFloatingNavBar
import com.ehsaan.play.ui.m3e.SpectraQuantumSplashScreen
import com.ehsaan.play.ui.m3e.SpectraSplashState
import com.ehsaan.play.ui.m3e.spectraBottomBlur
import com.ehsaan.play.ui.screens.HomeScreen
import com.ehsaan.play.ui.screens.ImdbImportBottomSheet
import com.ehsaan.play.ui.screens.ListsScreen
import com.ehsaan.play.ui.screens.MediaDetailScreen
import com.ehsaan.play.ui.screens.RandomPickBottomSheet
import com.ehsaan.play.ui.screens.SearchBottomSheet
import com.ehsaan.play.ui.screens.SettingsScreen
import com.ehsaan.play.ui.screens.SwapNavBottomSheet
import com.ehsaan.play.ui.screens.WatchlistScreen
import com.ehsaan.play.ui.theme.EhsaanBaseTheme
import com.ehsaan.play.ui.theme.EhsaanColorScheme
import com.ehsaan.play.ui.theme.EhsaanPlayTheme
import com.ehsaan.play.ui.viewmodel.EhsaanPlayViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: EhsaanPlayViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val payload by viewModel.payload.collectAsStateWithLifecycle()
            val settings = payload.settings

            val baseTheme = remember(settings.baseThemeId) {
                EhsaanBaseTheme.entries.find { it.id == settings.baseThemeId } ?: EhsaanBaseTheme.DARK_OLIVE
            }
            val colorScheme = remember(settings.colorSchemeId) {
                EhsaanColorScheme.entries.find { it.id == settings.colorSchemeId } ?: EhsaanColorScheme.ORANGE
            }
            val appFont = remember(settings.appFontId) {
                runCatching { AppFont.valueOf(settings.appFontId) }.getOrDefault(AppFont.SPECTRA)
            }
            val fontPreset = remember(settings.fontPresetId) {
                runCatching { GSFlexPreset.valueOf(settings.fontPresetId) }.getOrDefault(GSFlexPreset.SIGNATURE)
            }

            EhsaanPlayTheme(
                baseTheme = baseTheme,
                colorScheme = colorScheme,
                dynamicColor = settings.dynamicColor,
                bloomEnabled = settings.bloomEnabled,
                customPrimaryHex = settings.customPrimaryHex,
                appFont = appFont,
                fontPreset = fontPreset,
                expressiveShapesEnabled = settings.expressiveShapesEnabled,
                expressiveHeaderEnabled = settings.expressiveHeaderEnabled,
                iconStyleSolid = settings.iconStyleSolid
            ) {
                EhsaanPlayRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun EhsaanPlayRoot(viewModel: EhsaanPlayViewModel) {
    val payload by viewModel.payload.collectAsStateWithLifecycle()
    val settings = payload.settings
    val mixGenres by viewModel.selectedGenresForMix.collectAsStateWithLifecycle()
    val watchlistFilter by viewModel.watchlistFilter.collectAsStateWithLifecycle()
    val watchlistTypeFilter by viewModel.watchlistTypeFilter.collectAsStateWithLifecycle()
    val watchlistTagFilter by viewModel.watchlistTagFilter.collectAsStateWithLifecycle()
    val favoritesOnly by viewModel.favoritesOnly.collectAsStateWithLifecycle()
    val sortOption by viewModel.sortOption.collectAsStateWithLifecycle()
    val remoteResults by viewModel.remoteSearchResults.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val isSearching by viewModel.isSearching.collectAsStateWithLifecycle()
    val searchError by viewModel.searchError.collectAsStateWithLifecycle()
    val imdbPreview by viewModel.imdbPreviewItem.collectAsStateWithLifecycle()
    val imdbLoading by viewModel.imdbLoading.collectAsStateWithLifecycle()
    val imdbError by viewModel.imdbError.collectAsStateWithLifecycle()
    val topMovies by viewModel.topMovies.collectAsStateWithLifecycle()
    val topSeries by viewModel.topSeries.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val genreTopTitle by viewModel.genreTopTitle.collectAsStateWithLifecycle()
    val genreTopItems by viewModel.genreTopItems.collectAsStateWithLifecycle()
    val genreTopLoading by viewModel.genreTopLoading.collectAsStateWithLifecycle()
    val genreTopNotice by viewModel.genreTopNotice.collectAsStateWithLifecycle()
    val personDetails by viewModel.personDetails.collectAsStateWithLifecycle()
    val personLoading by viewModel.personLoading.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf("home") }
    var detailStack by remember { mutableStateOf<List<String>>(emptyList()) }
    val selectedMediaId = detailStack.lastOrNull()

    var showSearchSheet by remember { mutableStateOf(false) }
    var showImdbSheet by remember { mutableStateOf(false) }
    var showRandomSheet by remember { mutableStateOf(false) }
    var showSwapSheet by remember { mutableStateOf(false) }
    var showMagixPicker by remember { mutableStateOf(false) }
    var showStartGuide by remember { mutableStateOf(false) }

    var chromeVisible by remember { mutableStateOf(true) }
    var scrollAccum by remember { mutableFloatStateOf(0f) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val rootView = LocalView.current

    fun openMediaDetail(id: String) {
        if (detailStack.isEmpty()) {
            PredictiveSnapshotStore.capture("main_feed", rootView)
        }
        if (detailStack.lastOrNull() != id) {
            detailStack = detailStack + id
        }
    }

    fun popMediaDetail() {
        if (detailStack.isNotEmpty()) {
            detailStack = detailStack.dropLast(1)
        }
    }

    BackHandler(enabled = activeTab != "home" && detailStack.isEmpty()) {
        activeTab = "home"
    }

    var showQuantumSplash by remember {
        mutableStateOf(settings.launchAnimationEnabled && !SpectraSplashState.hasShownThisSession)
    }

    val nestedScrollConnection = remember(settings.autoHideHeader) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!settings.autoHideHeader) return Offset.Zero
                val dy = available.y
                if (dy < -12f) chromeVisible = false
                else if (dy > 12f) chromeVisible = true
                scrollAccum = (scrollAccum - dy).coerceAtLeast(0f)
                return Offset.Zero
            }
        }
    }

    LaunchedEffect(activeTab) { chromeVisible = true }
    LaunchedEffect(settings.tmdbApiKey) { viewModel.refreshTrendingIfConfigured() }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val stableContentTop = PaddingValues(top = statusBarTop + 68.dp)

    SharedTransitionLayout {
        CompositionLocalProvider(LocalSpectraSharedScope provides this) {
            Box(modifier = Modifier.fillMaxSize()) {
                PetalPageBackground()

                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(nestedScrollConnection),
                    snackbarHost = { PetalSnackbarHost(hostState = snackbarHostState) }
                ) { _ ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .spectraBottomBlur(enabled = true, height = 96.dp)
                    ) {
                        AnimatedContent(
                            targetState = activeTab,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "tabContent"
                        ) { tab ->
                            CompositionLocalProvider(LocalSpectraAnimatedScope provides this) {
                                when (tab) {
                                    "watchlist" -> WatchlistScreen(
                                        payload = payload,
                                        activeFilter = watchlistFilter,
                                        typeFilter = watchlistTypeFilter,
                                        tagFilter = watchlistTagFilter,
                                        favoritesOnly = favoritesOnly,
                                        sortOption = sortOption,
                                        topPadding = stableContentTop,
                                        onSelectFilter = viewModel::setWatchlistFilter,
                                        onSelectTypeFilter = viewModel::setWatchlistTypeFilter,
                                        onSelectTagFilter = viewModel::setWatchlistTagFilter,
                                        onToggleFavoritesOnly = viewModel::setFavoritesOnly,
                                        onSelectSort = viewModel::setSortOption,
                                        onBatchSetStatus = viewModel::batchSetStatus,
                                        onBatchAddToList = viewModel::batchAddToList,
                                        onBatchRemove = viewModel::batchRemove,
                                        onOpenDetail = ::openMediaDetail
                                    )
                                    "lists" -> ListsScreen(
                                        payload = payload,
                                        selectedMixGenres = mixGenres,
                                        genreTopTitle = genreTopTitle,
                                        genreTopItems = genreTopItems,
                                        genreTopLoading = genreTopLoading,
                                        genreTopNotice = genreTopNotice,
                                        topPadding = stableContentTop,
                                        onToggleMixGenre = viewModel::toggleGenreForMix,
                                        onOpenGenreTop = viewModel::generateGenreTop,
                                        onDismissGenreTop = viewModel::dismissGenreTop,
                                        onAddGenreItem = { item ->
                                            viewModel.upsertMediaAndState(item, WatchStatus.WATCHLIST)
                                            openMediaDetail(item.id)
                                        },
                                        onSaveGenreAsList = { title, listItems ->
                                            listItems.forEach { viewModel.upsertMediaAndState(it, WatchStatus.WATCHLIST) }
                                            viewModel.createList(title, "Generated Top Collection", listItems.map { it.id })
                                            scope.launch { snackbarHostState.showSnackbar("Saved $title to shelves") }
                                        },
                                        onToggleList = viewModel::toggleItemInList,
                                        onCreateList = { n, d -> viewModel.createList(n, d) },
                                        onOpenDetail = ::openMediaDetail
                                    )
                                    "settings" -> SettingsScreen(
                                        settings = settings,
                                        topPadding = stableContentTop,
                                        onUpdateSettings = viewModel::updateSettings,
                                        onExportBackup = viewModel::exportBackup,
                                        onExportTransferCode = viewModel::exportTransferCode,
                                        onImportBackup = viewModel::importBackup,
                                        onSyncSupabase = viewModel::syncToSupabase,
                                        onPullSupabase = viewModel::pullFromSupabase,
                                        onGenerateQr = { viewModel.generateQrBitmap(it) },
                                        onOpenStartGuide = { showStartGuide = true },
                                        onShowMessage = { msg ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        }
                                    )
                                    else -> HomeScreen(
                                        payload = payload,
                                        topMovies = topMovies,
                                        topSeries = topSeries,
                                        isRefreshing = isRefreshing,
                                        topPadding = stableContentTop,
                                        onRefresh = { viewModel.refreshTrendingIfConfigured() },
                                        onOpenDetail = ::openMediaDetail,
                                        onAddExploreItem = { item, st, fav -> viewModel.upsertMediaAndState(item, st, fav) },
                                        onRecordDailySwipe = viewModel::recordDailySwipe,
                                        onToggleSection = viewModel::toggleHomeSectionVisibility,
                                        onMoveSection = viewModel::moveHomeSection,
                                        onRandomPick = { showRandomSheet = true }
                                    )
                                }
                            }
                        }
                    }
                }

                // Floating Header Overlay (auto-hide without shifting Scaffold innerPadding)
                EhsaanPlayHeader(
                    visible = selectedMediaId == null && (!settings.autoHideHeader || chromeVisible),
                    swapSearchAndLists = settings.swapSearchAndLists,
                    onLogoClick = { activeTab = "home" },
                    onLogoLongPress = { showMagixPicker = true },
                    onRandomPick = { showRandomSheet = true },
                    onOpenImdb = {
                        viewModel.clearImdbPreview()
                        showImdbSheet = true
                    },
                    onCornerAction = {
                        if (settings.swapSearchAndLists) activeTab = "lists"
                        else showSearchSheet = true
                    },
                    onCornerLongPress = { showSwapSheet = true },
                    modifier = Modifier.align(Alignment.TopCenter)
                )

                // Spectra Petal Predictive Back + SharedBounds Detail Layer
                val detailItem = remember(selectedMediaId, payload.items) {
                    selectedMediaId?.let { id -> payload.items.find { it.id == id } }
                }
                AnimatedContent(
                    targetState = selectedMediaId,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "detailOverlay"
                ) { mediaId ->
                    if (mediaId != null) {
                        CompositionLocalProvider(LocalSpectraAnimatedScope provides this) {
                            MediaDetailScreen(
                                mediaId = mediaId,
                                payload = payload,
                                personDetails = personDetails,
                                personLoading = personLoading,
                                onEnrich = viewModel::enrichMediaDetails,
                                onLoadPerson = viewModel::loadPersonDetails,
                                onClearPerson = viewModel::clearPersonDetails,
                                onOpenCredit = { credit ->
                                    viewModel.upsertMediaAndState(credit, WatchStatus.WATCHLIST)
                                    openMediaDetail(credit.id)
                                },
                                onBack = ::popMediaDetail,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onSetStatus = viewModel::setWatchStatus,
                                onSetRatingTag = viewModel::setRatingTag,
                                onToggleEpisode = viewModel::toggleEpisodeWatched,
                                onUpdateState = viewModel::updateState,
                                onToggleList = viewModel::toggleItemInList,
                                onOpenSimilar = ::openMediaDetail,
                                onDelete = viewModel::removeMedia
                            )
                        }
                    }
                }

                // Spectra Floating Bottom Nav Bar
                SpectraFloatingNavBar(
                    currentRoute = activeTab,
                    detailTitle = detailItem?.title,
                    searchActive = showSearchSheet,
                    showLabels = true,
                    onNavigateHome = {
                        detailStack = emptyList()
                        activeTab = "home"
                    },
                    onNavigateWatchlist = {
                        detailStack = emptyList()
                        activeTab = "watchlist"
                    },
                    onNavigateLists = {
                        detailStack = emptyList()
                        activeTab = "lists"
                    },
                    onNavigateSettings = {
                        detailStack = emptyList()
                        activeTab = "settings"
                    },
                    onBack = ::popMediaDetail,
                    onSearch = {
                        if (settings.swapSearchAndLists && selectedMediaId == null) {
                            activeTab = "lists"
                        } else {
                            showSearchSheet = !showSearchSheet
                        }
                    },
                    onRandomPick = {
                        if (mixGenres.isNotEmpty()) {
                            viewModel.generateGenreTop(mixGenres, 20)
                            viewModel.clearGenreMix()
                        } else {
                            showRandomSheet = true
                        }
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )

                if (showSearchSheet) {
                    SearchBottomSheet(
                        localItems = payload.items,
                        remoteResults = remoteResults,
                        searchHistory = searchHistory,
                        isSearching = isSearching,
                        searchError = searchError,
                        onQuerySubmit = viewModel::performRemoteSearch,
                        onSelectLocal = ::openMediaDetail,
                        onAddRemote = { item ->
                            viewModel.upsertMediaAndState(item, WatchStatus.WATCHLIST)
                            openMediaDetail(item.id)
                        },
                        onDismiss = {
                            viewModel.clearSearchState()
                            showSearchSheet = false
                        }
                    )
                }

                if (showImdbSheet) {
                    ImdbImportBottomSheet(
                        previewItem = imdbPreview,
                        isLoading = imdbLoading,
                        error = imdbError,
                        onLookup = viewModel::lookupImdb,
                        onAddItem = { item ->
                            viewModel.upsertMediaAndState(item, WatchStatus.WATCHLIST)
                            openMediaDetail(item.id)
                        },
                        onDismiss = { showImdbSheet = false }
                    )
                }

                if (showRandomSheet) {
                    RandomPickBottomSheet(
                        items = payload.items,
                        onOpenDetail = ::openMediaDetail,
                        onDismiss = { showRandomSheet = false }
                    )
                }

                if (showSwapSheet) {
                    SwapNavBottomSheet(
                        swapSearchAndLists = settings.swapSearchAndLists,
                        onConfirmSwap = {
                            viewModel.updateSettings { it.copy(swapSearchAndLists = !it.swapSearchAndLists) }
                        },
                        onDismiss = { showSwapSheet = false }
                    )
                }

                if (showMagixPicker) {
                    SpectraColorPickerDialog(
                        initialHex = settings.customPrimaryHex.ifBlank { "#EA580C" },
                        onDismiss = { showMagixPicker = false },
                        onColorSelected = { hex ->
                            viewModel.updateSettings { it.copy(customPrimaryHex = hex, dynamicColor = false) }
                        }
                    )
                }

                if (showStartGuide) {
                    PetalBottomSheet(
                        onDismissRequest = { showStartGuide = false },
                        title = "EHSAAN PLAY Guide"
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            PetalHeroCard {
                                Text("1. Home & Daily Mix", style = PetalText.rowTitle)
                                Text("Customize your sections, use Daily Swipe Deck, and remix daily picks.", style = PetalText.rowSubtitle)
                            }
                            PetalHeroCard {
                                Text("2. Watchlist & Lists", style = PetalText.rowTitle)
                                Text("Long-press posters for batch actions, or long-press genres for Mix Mode.", style = PetalText.rowSubtitle)
                            }
                            PetalHeroCard {
                                Text("3. Spectra M3E & Sync", style = PetalText.rowTitle)
                                Text("Toggle Material Shapes, long-press logo for Quick Accent, or sync via QR / Supabase.", style = PetalText.rowSubtitle)
                            }
                            PetalButton(
                                onClick = { showStartGuide = false },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Got It")
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }

                // Quantum Launch Animation
                if (showQuantumSplash) {
                    SpectraQuantumSplashScreen(
                        onFinished = { showQuantumSplash = false }
                    )
                }
            }
        }
    }
}
