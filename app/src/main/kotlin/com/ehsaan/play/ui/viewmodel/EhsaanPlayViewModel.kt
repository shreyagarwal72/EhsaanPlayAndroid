package com.ehsaan.play.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ehsaan.play.data.local.LibraryRepository
import com.ehsaan.play.data.model.CustomList
import com.ehsaan.play.data.model.EhsaanBackupPayload
import com.ehsaan.play.data.model.HomeSectionId
import com.ehsaan.play.data.model.MediaItem
import com.ehsaan.play.data.model.MediaType
import com.ehsaan.play.data.model.PersonDetails
import com.ehsaan.play.data.model.PersonalMediaState
import com.ehsaan.play.data.model.RatingTag
import com.ehsaan.play.data.model.SortOption
import com.ehsaan.play.data.model.UserSettings
import com.ehsaan.play.data.model.WatchStatus
import com.ehsaan.play.data.remote.ImdbParser
import com.ehsaan.play.data.remote.MetadataClient
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.UUID

class EhsaanPlayViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = LibraryRepository(app.applicationContext)
    private val metadataClient = MetadataClient()

    val payload: StateFlow<EhsaanBackupPayload> = repo.payloadFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LibraryRepository.seedDefaultPayload()
    )

    val searchHistory: StateFlow<List<String>> = repo.searchHistoryFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val _selectedGenresForMix = MutableStateFlow<Set<String>>(emptySet())
    val selectedGenresForMix: StateFlow<Set<String>> = _selectedGenresForMix.asStateFlow()

    private val _watchlistFilter = MutableStateFlow<WatchStatus?>(null)
    val watchlistFilter: StateFlow<WatchStatus?> = _watchlistFilter.asStateFlow()

    private val _watchlistTypeFilter = MutableStateFlow<MediaType?>(null)
    val watchlistTypeFilter: StateFlow<MediaType?> = _watchlistTypeFilter.asStateFlow()

    private val _watchlistTagFilter = MutableStateFlow<RatingTag?>(null)
    val watchlistTagFilter: StateFlow<RatingTag?> = _watchlistTagFilter.asStateFlow()

    private val _favoritesOnly = MutableStateFlow(false)
    val favoritesOnly: StateFlow<Boolean> = _favoritesOnly.asStateFlow()

    private val _sortOption = MutableStateFlow(SortOption.RECENT)
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

    private val _remoteSearchResults = MutableStateFlow<List<MediaItem>>(emptyList())
    val remoteSearchResults: StateFlow<List<MediaItem>> = _remoteSearchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _searchError = MutableStateFlow<String?>(null)
    val searchError: StateFlow<String?> = _searchError.asStateFlow()

    private val _imdbPreviewItem = MutableStateFlow<MediaItem?>(null)
    val imdbPreviewItem: StateFlow<MediaItem?> = _imdbPreviewItem.asStateFlow()

    private val _imdbLoading = MutableStateFlow(false)
    val imdbLoading: StateFlow<Boolean> = _imdbLoading.asStateFlow()

    private val _imdbError = MutableStateFlow<String?>(null)
    val imdbError: StateFlow<String?> = _imdbError.asStateFlow()

    private val _topMovies = MutableStateFlow(
        (LibraryRepository.seedDefaultPayload().items + LibraryRepository.CURATED_EXPLORE_CATALOG)
            .filter { it.type == MediaType.MOVIE }
            .distinctBy { it.id }
            .take(10)
    )
    val topMovies: StateFlow<List<MediaItem>> = _topMovies.asStateFlow()

    private val _topSeries = MutableStateFlow(
        (LibraryRepository.seedDefaultPayload().items + LibraryRepository.CURATED_EXPLORE_CATALOG)
            .filter { it.type == MediaType.TV }
            .distinctBy { it.id }
            .take(10)
    )
    val topSeries: StateFlow<List<MediaItem>> = _topSeries.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _genreTopItems = MutableStateFlow<List<MediaItem>>(emptyList())
    val genreTopItems: StateFlow<List<MediaItem>> = _genreTopItems.asStateFlow()

    private val _genreTopTitle = MutableStateFlow<String?>(null)
    val genreTopTitle: StateFlow<String?> = _genreTopTitle.asStateFlow()

    private val _genreTopLoading = MutableStateFlow(false)
    val genreTopLoading: StateFlow<Boolean> = _genreTopLoading.asStateFlow()

    private val _genreTopNotice = MutableStateFlow<String?>(null)
    val genreTopNotice: StateFlow<String?> = _genreTopNotice.asStateFlow()

    private val _personDetails = MutableStateFlow<PersonDetails?>(null)
    val personDetails: StateFlow<PersonDetails?> = _personDetails.asStateFlow()

    private val _personLoading = MutableStateFlow(false)
    val personLoading: StateFlow<Boolean> = _personLoading.asStateFlow()

    fun setWatchlistFilter(status: WatchStatus?) { _watchlistFilter.value = status }
    fun setWatchlistTypeFilter(type: MediaType?) { _watchlistTypeFilter.value = type }
    fun setWatchlistTagFilter(tag: RatingTag?) { _watchlistTagFilter.value = tag }
    fun setFavoritesOnly(only: Boolean) { _favoritesOnly.value = only }
    fun setSortOption(option: SortOption) { _sortOption.value = option }

    fun toggleGenreForMix(genreId: String) {
        val current = _selectedGenresForMix.value
        _selectedGenresForMix.value = if (genreId in current) current - genreId else current + genreId
    }

    fun clearGenreMix() { _selectedGenresForMix.value = emptySet() }

    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        viewModelScope.launch {
            repo.updatePayload { current -> current.copy(settings = transform(current.settings)) }
        }
    }

    fun toggleHomeSectionVisibility(section: HomeSectionId) {
        updateSettings { s ->
            val hidden = if (section in s.hiddenHomeSections) s.hiddenHomeSections - section else s.hiddenHomeSections + section
            s.copy(hiddenHomeSections = hidden)
        }
    }

    fun moveHomeSection(section: HomeSectionId, delta: Int) {
        updateSettings { s ->
            val order = s.homeSectionOrder.toMutableList()
            val idx = order.indexOf(section)
            val target = (idx + delta).coerceIn(0, order.lastIndex)
            if (idx >= 0 && idx != target) {
                order.removeAt(idx)
                order.add(target, section)
            }
            s.copy(homeSectionOrder = order)
        }
    }

    fun refreshTrendingIfConfigured() {
        val key = payload.value.settings.tmdbApiKey
        if (key.isBlank()) {
            _isRefreshing.value = false
            return
        }
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                metadataClient.fetchTmdbTrending(MediaType.MOVIE, key).onSuccess { if (it.isNotEmpty()) _topMovies.value = it }
                metadataClient.fetchTmdbTrending(MediaType.TV, key).onSuccess { if (it.isNotEmpty()) _topSeries.value = it }
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun clearSearchState() {
        _remoteSearchResults.value = emptyList()
        _searchError.value = null
    }

    fun enrichMediaDetails(mediaId: String) {
        val key = payload.value.settings.tmdbApiKey
        val item = payload.value.items.find { it.id == mediaId } ?: return
        if (key.isBlank() || item.tmdbId == null) return
        if (item.cast.isNotEmpty() && item.providers.isNotEmpty() && item.trailerKey != null) return
        viewModelScope.launch {
            metadataClient.enrichTmdbDetails(item, key).onSuccess { enriched ->
                repo.updatePayload { current ->
                    current.copy(items = current.items.map { if (it.id == mediaId) enriched else it })
                }
            }
        }
    }

    fun loadPersonDetails(personId: Int, fallbackName: String) {
        val key = payload.value.settings.tmdbApiKey
        _personDetails.value = null
        if (key.isBlank() || personId <= 0) {
            _personDetails.value = PersonDetails(
                id = personId,
                name = fallbackName,
                biography = if (key.isBlank()) "Add a TMDB API key in Settings to view full biography & filmography." else ""
            )
            return
        }
        viewModelScope.launch {
            _personLoading.value = true
            metadataClient.fetchTmdbPersonDetails(personId, key)
                .onSuccess { _personDetails.value = it }
                .onFailure {
                    _personDetails.value = PersonDetails(
                        id = personId,
                        name = fallbackName,
                        biography = it.message ?: "Could not load person details"
                    )
                }
            _personLoading.value = false
        }
    }

    fun clearPersonDetails() {
        _personDetails.value = null
        _personLoading.value = false
    }

    fun recordDailySwipe(mediaId: String) {
        val today = LocalDate.now().toString()
        updateSettings { s ->
            val currentIds = if (s.lastSwipeDate == today) s.swipedIdsToday else emptySet()
            s.copy(lastSwipeDate = today, swipedIdsToday = currentIds + mediaId)
        }
    }

    fun generateGenreTop(genreIds: Set<String>, count: Int = 15) {
        val genres = LibraryRepository.CURATED_GENRES.filter { it.id in genreIds }
        val names = genres.map { it.name }.ifEmpty { listOf("Acclaimed Cinema") }
        _genreTopTitle.value = if (names.size == 1) "${names.first()} Top $count" else "Mix: ${names.joinToString(" + ")}"
        val key = payload.value.settings.geminiApiKey
        viewModelScope.launch {
            _genreTopLoading.value = true
            _genreTopNotice.value = null
            val result = if (key.isNotBlank()) {
                metadataClient.generateGenreTopN(names, count, key)
            } else {
                Result.failure(IllegalStateException("Gemini API key not configured — showing curated offline catalog"))
            }
            _genreTopItems.value = result.getOrElse { err ->
                _genreTopNotice.value = err.message ?: "Showing curated offline fallback"
                (payload.value.items + LibraryRepository.CURATED_EXPLORE_CATALOG)
                    .distinctBy { it.id }
                    .take(count)
            }
            _genreTopLoading.value = false
        }
    }

    fun dismissGenreTop() {
        _genreTopTitle.value = null
        _genreTopItems.value = emptyList()
        _genreTopNotice.value = null
    }

    fun upsertMediaAndState(item: MediaItem, status: WatchStatus = WatchStatus.WATCHLIST, isFavorite: Boolean = false) {
        viewModelScope.launch {
            repo.updatePayload { current ->
                val items = current.items.filterNot { it.id == item.id } + item
                val existingState = current.states.find { it.mediaId == item.id }
                val newState = (existingState ?: PersonalMediaState(mediaId = item.id)).copy(
                    status = status,
                    isFavorite = existingState?.isFavorite == true || isFavorite,
                    progressPercent = if (status == WatchStatus.WATCHED) 1f else existingState?.progressPercent ?: 0f,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
                val states = current.states.filterNot { it.mediaId == item.id } + newState
                current.copy(items = items, states = states)
            }
        }
    }

    fun batchSetStatus(mediaIds: Set<String>, status: WatchStatus) {
        viewModelScope.launch {
            repo.updatePayload { current ->
                val updatedStates = current.states.map { st ->
                    if (st.mediaId in mediaIds) st.copy(
                        status = status,
                        progressPercent = if (status == WatchStatus.WATCHED) 1f else st.progressPercent,
                        updatedAtEpochMs = System.currentTimeMillis()
                    ) else st
                }
                current.copy(states = updatedStates)
            }
        }
    }

    fun batchRemove(mediaIds: Set<String>) {
        viewModelScope.launch {
            repo.updatePayload { current ->
                current.copy(
                    items = current.items.filterNot { it.id in mediaIds },
                    states = current.states.filterNot { it.mediaId in mediaIds },
                    lists = current.lists.map { it.copy(itemIds = it.itemIds.filterNot { id -> id in mediaIds }) }
                )
            }
        }
    }

    fun batchAddToList(listId: String, mediaIds: Set<String>) {
        viewModelScope.launch {
            repo.updatePayload { current ->
                current.copy(
                    lists = current.lists.map { list ->
                        if (list.id != listId) list
                        else list.copy(itemIds = (list.itemIds + mediaIds).distinct())
                    }
                )
            }
        }
    }

    fun updateState(mediaId: String, transform: (PersonalMediaState) -> PersonalMediaState) {
        viewModelScope.launch {
            repo.updatePayload { current ->
                val existing = current.states.find { it.mediaId == mediaId }
                    ?: PersonalMediaState(mediaId = mediaId)
                val updated = transform(existing).copy(updatedAtEpochMs = System.currentTimeMillis())
                current.copy(states = current.states.filterNot { it.mediaId == mediaId } + updated)
            }
        }
    }

    fun toggleFavorite(mediaId: String) = updateState(mediaId) { it.copy(isFavorite = !it.isFavorite) }

    fun setWatchStatus(mediaId: String, status: WatchStatus) {
        updateState(mediaId) {
            it.copy(
                status = status,
                progressPercent = if (status == WatchStatus.WATCHED) 1f else it.progressPercent
            )
        }
    }

    fun setRatingTag(mediaId: String, tag: RatingTag?) {
        updateState(mediaId) { it.copy(ratingTag = if (it.ratingTag == tag) null else tag) }
    }

    fun toggleEpisodeWatched(mediaId: String, epKey: String) {
        updateState(mediaId) { st ->
            val next = if (epKey in st.watchedEpisodes) st.watchedEpisodes - epKey else st.watchedEpisodes + epKey
            st.copy(watchedEpisodes = next)
        }
    }

    fun removeMedia(mediaId: String) {
        viewModelScope.launch {
            repo.updatePayload { current ->
                current.copy(
                    items = current.items.filterNot { it.id == mediaId },
                    states = current.states.filterNot { it.mediaId == mediaId },
                    lists = current.lists.map { list -> list.copy(itemIds = list.itemIds.filterNot { it == mediaId }) }
                )
            }
        }
    }

    fun createList(name: String, description: String, initialIds: List<String> = emptyList()) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repo.updatePayload { current ->
                val newList = CustomList(
                    id = UUID.randomUUID().toString(),
                    name = name.trim(),
                    description = description.trim(),
                    itemIds = initialIds
                )
                current.copy(lists = current.lists + newList)
            }
        }
    }

    fun toggleItemInList(listId: String, mediaId: String) {
        viewModelScope.launch {
            repo.updatePayload { current ->
                val updated = current.lists.map { list ->
                    if (list.id != listId) list
                    else {
                        val nextIds = if (mediaId in list.itemIds) list.itemIds - mediaId else list.itemIds + mediaId
                        list.copy(itemIds = nextIds)
                    }
                }
                current.copy(lists = updated)
            }
        }
    }

    private var searchJob: Job? = null

    fun performRemoteSearch(query: String) {
        val clean = query.trim()
        searchJob?.cancel()
        if (clean.length < 2) {
            _remoteSearchResults.value = emptyList()
            _searchError.value = null
            _isSearching.value = false
            return
        }
        searchJob = viewModelScope.launch {
            repo.addSearchQuery(clean)
            val s = payload.value.settings
            if (s.tmdbApiKey.isBlank() && s.omdbApiKey.isBlank()) {
                _remoteSearchResults.value = emptyList()
                _searchError.value = "Add a TMDB or OMDb API key in Settings for live online search."
                return@launch
            }
            _isSearching.value = true
            _searchError.value = null
            val res = if (s.tmdbApiKey.isNotBlank()) {
                val tmdbRes = metadataClient.searchTmdb(clean, s.tmdbApiKey)
                if (tmdbRes.isSuccess) tmdbRes
                else if (s.omdbApiKey.isNotBlank()) metadataClient.searchOmdb(clean, s.omdbApiKey)
                else tmdbRes
            } else {
                metadataClient.searchOmdb(clean, s.omdbApiKey)
            }
            res.onSuccess { _remoteSearchResults.value = it }
                .onFailure { _searchError.value = it.message ?: "Search failed" }
            _isSearching.value = false
        }
    }

    fun lookupImdb(input: String) {
        val imdbId = ImdbParser.extractImdbId(input)
        if (imdbId == null) {
            _imdbError.value = "Enter a valid IMDb URL or ID (e.g. tt0816692)"
            return
        }
        val apiKey = payload.value.settings.omdbApiKey
        if (apiKey.isBlank()) {
            _imdbError.value = "Add an OMDb API key in Settings to fetch IMDb titles."
            return
        }
        viewModelScope.launch {
            _imdbLoading.value = true
            _imdbError.value = null
            _imdbPreviewItem.value = null
            metadataClient.fetchOmdbById(imdbId, apiKey)
                .onSuccess { _imdbPreviewItem.value = it }
                .onFailure { _imdbError.value = it.message ?: "IMDb lookup failed" }
            _imdbLoading.value = false
        }
    }

    fun clearImdbPreview() {
        _imdbPreviewItem.value = null
        _imdbError.value = null
    }

    suspend fun exportBackup(): String = repo.exportBackupJson()

    suspend fun exportTransferCode(): String = repo.exportCompressedTransferCode()

    fun importBackup(rawJson: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            repo.importBackupJson(rawJson)
                .onSuccess { onResult(true, "Imported ${it.items.size} titles") }
                .onFailure { onResult(false, it.message ?: "Invalid backup JSON or transfer code") }
        }
    }

    fun syncToSupabase(onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val s = payload.value.settings
            val raw = repo.exportBackupJson()
            metadataClient.pushToSupabase(s.supabaseUrl, s.supabaseAnonKey, raw)
                .onSuccess { onResult(true, "Pushed library to Supabase") }
                .onFailure { onResult(false, it.message ?: "Supabase sync failed") }
        }
    }

    fun pullFromSupabase(onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val s = payload.value.settings
            metadataClient.pullFromSupabase(s.supabaseUrl, s.supabaseAnonKey)
                .onSuccess { rawJson ->
                    repo.importBackupJson(rawJson)
                        .onSuccess { onResult(true, "Restored ${it.items.size} titles from Supabase") }
                        .onFailure { onResult(false, it.message ?: "Invalid cloud payload") }
                }
                .onFailure { onResult(false, it.message ?: "Supabase pull failed") }
        }
    }

    suspend fun generateQrBitmap(content: String, sizePx: Int = 512): Bitmap? = withContext(Dispatchers.Default) {
        if (content.length > 2600) return@withContext null
        runCatching {
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.RGB_565)
            for (x in 0 until sizePx) {
                for (y in 0 until sizePx) {
                    bmp.setPixel(x, y, if (matrix[x, y]) AndroidColor.BLACK else AndroidColor.WHITE)
                }
            }
            bmp
        }.getOrNull()
    }
}
