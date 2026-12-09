package com.ehsaan.play

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ehsaan.play.data.model.WatchStatus
import com.ehsaan.play.ui.components.EhsaanPlayHeader
import com.ehsaan.play.ui.m3e.PetalPageBackground
import com.ehsaan.play.ui.m3e.PetalSnackbarHost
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

            EhsaanPlayTheme(
                baseTheme = baseTheme,
                colorScheme = colorScheme,
                dynamicColor = settings.dynamicColor,
                bloomEnabled = settings.bloomEnabled,
                customPrimaryHex = settings.customPrimaryHex,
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
    val favoritesOnly by viewModel.favoritesOnly.collectAsStateWithLifecycle()
    val sortOption by viewModel.sortOption.collectAsStateWithLifecycle()
    val remoteResults by viewModel.remoteSearchResults.collectAsStateWithLifecycle()
    val isSearching by viewModel.isSearching.collectAsStateWithLifecycle()
    val searchError by viewModel.searchError.collectAsStateWithLifecycle()
    val imdbPreview by viewModel.imdbPreviewItem.collectAsStateWithLifecycle()
    val imdbLoading by viewModel.imdbLoading.collectAsStateWithLifecycle()
    val imdbError by viewModel.imdbError.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf("home") }
    var selectedMediaId by remember { mutableStateOf<String?>(null) }

    var showSearchSheet by remember { mutableStateOf(false) }
    var showImdbSheet by remember { mutableStateOf(false) }
    var showRandomSheet by remember { mutableStateOf(false) }
    var showSwapSheet by remember { mutableStateOf(false) }
    var showMagixPicker by remember { mutableStateOf(false) }

    var chromeVisible by remember { mutableStateOf(true) }
    var scrollAccum by remember { mutableFloatStateOf(0f) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showQuantumSplash by remember {
        mutableStateOf(settings.launchAnimationEnabled && !SpectraSplashState.hasShownThisSession)
    }

    val nestedScrollConnection = remember(settings.autoHideHeader, settings.autoHideNavBar) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!settings.autoHideHeader && !settings.autoHideNavBar) return Offset.Zero
                val dy = available.y
                if (dy < -12f) {
                    chromeVisible = false
                } else if (dy > 12f) {
                    chromeVisible = true
                }
                scrollAccum = (scrollAccum - dy).coerceAtLeast(0f)
                return Offset.Zero
            }
        }
    }

    LaunchedEffect(activeTab) {
        chromeVisible = true
    }

    Box(modifier = Modifier.fillMaxSize()) {
        PetalPageBackground()

        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(nestedScrollConnection),
            snackbarHost = { PetalSnackbarHost(hostState = snackbarHostState) },
            topBar = {
                EhsaanPlayHeader(
                    visible = selectedMediaId == null && (!settings.autoHideHeader || chromeVisible),
                    swapSearchAndLists = settings.swapSearchAndLists,
                    onLogoClick = { activeTab = "home" },
                    onRandomPick = { showRandomSheet = true },
                    onOpenImdb = {
                        viewModel.clearImdbPreview()
                        showImdbSheet = true
                    },
                    onCornerAction = {
                        if (settings.swapSearchAndLists) {
                            activeTab = "lists"
                        } else {
                            showSearchSheet = true
                        }
                    },
                    onCornerLongPress = { showSwapSheet = true }
                )
            },
        ) { innerPadding ->
            val contentTop = PaddingValues(top = innerPadding.calculateTopPadding())
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .spectraBottomBlur(enabled = true, height = 96.dp)
            ) {
                Crossfade(targetState = activeTab, label = "tabCrossfade") { tab ->
                    when (tab) {
                        "watchlist" -> WatchlistScreen(
                            payload = payload,
                            activeFilter = watchlistFilter,
                            favoritesOnly = favoritesOnly,
                            sortOption = sortOption,
                            topPadding = contentTop,
                            onSelectFilter = viewModel::setWatchlistFilter,
                            onToggleFavoritesOnly = viewModel::setFavoritesOnly,
                            onSelectSort = viewModel::setSortOption,
                            onOpenDetail = { selectedMediaId = it }
                        )
                        "lists" -> ListsScreen(
                            payload = payload,
                            selectedMixGenres = mixGenres,
                            topPadding = contentTop,
                            onToggleMixGenre = viewModel::toggleGenreForMix,
                            onCreateList = viewModel::createList,
                            onOpenDetail = { selectedMediaId = it }
                        )
                        "settings" -> SettingsScreen(
                            settings = settings,
                            topPadding = contentTop,
                            onUpdateSettings = viewModel::updateSettings,
                            onExportBackup = viewModel::exportBackup,
                            onImportBackup = viewModel::importBackup,
                            onShowMessage = { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            }
                        )
                        else -> HomeScreen(
                            payload = payload,
                            topPadding = contentTop,
                            onOpenDetail = { selectedMediaId = it },
                            onRandomPick = { showRandomSheet = true }
                        )
                    }
                }
            }
        }

        // Spectra Petal Predictive Back Detail Layer
        val detailItem = remember(selectedMediaId, payload.items) {
            selectedMediaId?.let { id -> payload.items.find { it.id == id } }
        }
        selectedMediaId?.let { id ->
            MediaDetailScreen(
                mediaId = id,
                payload = payload,
                onBack = { selectedMediaId = null },
                onToggleFavorite = viewModel::toggleFavorite,
                onSetStatus = viewModel::setWatchStatus,
                onSetRatingTag = viewModel::setRatingTag,
                onUpdateState = viewModel::updateState,
                onToggleList = viewModel::toggleItemInList,
                onDelete = viewModel::removeMedia
            )
        }

        // Spectra Floating Bottom Nav Bar (morphs into Detail Back Mode on MediaDetailScreen)
        SpectraFloatingNavBar(
            currentRoute = activeTab,
            detailTitle = detailItem?.title,
            searchActive = showSearchSheet,
            showLabels = true,
            onNavigateHome = {
                selectedMediaId = null
                activeTab = "home"
            },
            onNavigateWatchlist = {
                selectedMediaId = null
                activeTab = "watchlist"
            },
            onNavigateLists = {
                selectedMediaId = null
                activeTab = "lists"
            },
            onNavigateSettings = {
                selectedMediaId = null
                activeTab = "settings"
            },
            onBack = { selectedMediaId = null },
            onSearch = { showSearchSheet = !showSearchSheet },
            onRandomPick = {
                if (mixGenres.isNotEmpty()) {
                    scope.launch {
                        snackbarHostState.showSnackbar("Generated Mix for ${mixGenres.size} genres")
                    }
                    viewModel.clearGenreMix()
                } else {
                    showRandomSheet = true
                }
            },
            modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter)
        )

        if (showSearchSheet) {
            SearchBottomSheet(
                localItems = payload.items,
                remoteResults = remoteResults,
                isSearching = isSearching,
                searchError = searchError,
                onQuerySubmit = viewModel::performRemoteSearch,
                onSelectLocal = { selectedMediaId = it },
                onAddRemote = { item ->
                    viewModel.upsertMediaAndState(item, WatchStatus.WATCHLIST)
                    selectedMediaId = item.id
                },
                onDismiss = { showSearchSheet = false }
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
                    selectedMediaId = item.id
                },
                onDismiss = { showImdbSheet = false }
            )
        }

        if (showRandomSheet) {
            RandomPickBottomSheet(
                items = payload.items,
                onOpenDetail = { selectedMediaId = it },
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

        // Quantum Launch Animation
        if (showQuantumSplash) {
            SpectraQuantumSplashScreen(
                onFinished = { showQuantumSplash = false }
            )
        }
    }
}
