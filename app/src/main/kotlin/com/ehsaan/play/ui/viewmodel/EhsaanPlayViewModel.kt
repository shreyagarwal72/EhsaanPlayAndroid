package com.ehsaan.play.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ehsaan.play.data.local.LibraryRepository
import com.ehsaan.play.data.model.CustomList
import com.ehsaan.play.data.model.EhsaanBackupPayload
import com.ehsaan.play.data.model.MediaItem
import com.ehsaan.play.data.model.PersonalMediaState
import com.ehsaan.play.data.model.RatingTag
import com.ehsaan.play.data.model.SortOption
import com.ehsaan.play.data.model.UserSettings
import com.ehsaan.play.data.model.WatchStatus
import com.ehsaan.play.data.remote.ImdbParser
import com.ehsaan.play.data.remote.MetadataClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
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

    fun setWatchlistFilter(status: WatchStatus?) {
        _watchlistFilter.value = status
    }

    fun setFavoritesOnly(only: Boolean) {
        _favoritesOnly.value = only
    }

    fun setSortOption(option: SortOption) {
        _sortOption.value = option
    }

    fun toggleGenreForMix(genreId: String) {
        val current = _selectedGenresForMix.value
        _selectedGenresForMix.value = if (genreId in current) current - genreId else current + genreId
    }

    fun clearGenreMix() {
        _selectedGenresForMix.value = emptySet()
    }

    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        viewModelScope.launch {
            repo.updatePayload { current -> current.copy(settings = transform(current.settings)) }
        }
    }

    fun upsertMediaAndState(item: MediaItem, status: WatchStatus = WatchStatus.WATCHLIST) {
        viewModelScope.launch {
            repo.updatePayload { current ->
                val items = (current.items.filterNot { it.id == item.id } + item)
                val existingState = current.states.find { it.mediaId == item.id }
                val newState = (existingState ?: PersonalMediaState(mediaId = item.id)).copy(
                    status = status,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
                val states = current.states.filterNot { it.mediaId == item.id } + newState
                current.copy(items = items, states = states)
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

    fun toggleFavorite(mediaId: String) {
        updateState(mediaId) { it.copy(isFavorite = !it.isFavorite) }
    }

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

    fun removeMedia(mediaId: String) {
        viewModelScope.launch {
            repo.updatePayload { current ->
                current.copy(
                    items = current.items.filterNot { it.id == mediaId },
                    states = current.states.filterNot { it.mediaId == mediaId },
                    lists = current.lists.map { list ->
                        list.copy(itemIds = list.itemIds.filterNot { it == mediaId })
                    }
                )
            }
        }
    }

    fun createList(name: String, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repo.updatePayload { current ->
                val newList = CustomList(
                    id = UUID.randomUUID().toString(),
                    name = name.trim(),
                    description = description.trim()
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

    fun performRemoteSearch(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) {
            _remoteSearchResults.value = emptyList()
            _searchError.value = null
            return
        }
        viewModelScope.launch {
            repo.addSearchQuery(clean)
            val apiKey = payload.value.settings.tmdbApiKey
            if (apiKey.isBlank()) {
                _remoteSearchResults.value = emptyList()
                _searchError.value = "Add a TMDB API key in Settings for live online search."
                return@launch
            }
            _isSearching.value = true
            _searchError.value = null
            metadataClient.searchTmdb(clean, apiKey)
                .onSuccess { _remoteSearchResults.value = it }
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

    fun importBackup(rawJson: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            repo.importBackupJson(rawJson)
                .onSuccess { onResult(true, "Imported ${it.items.size} titles") }
                .onFailure { onResult(false, it.message ?: "Invalid backup JSON") }
        }
    }
}
