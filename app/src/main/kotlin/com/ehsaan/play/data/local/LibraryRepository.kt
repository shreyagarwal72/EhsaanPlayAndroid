package com.ehsaan.play.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ehsaan.play.data.model.CustomList
import com.ehsaan.play.data.model.EhsaanBackupPayload
import com.ehsaan.play.data.model.GenreCategory
import com.ehsaan.play.data.model.MediaItem
import com.ehsaan.play.data.model.MediaType
import com.ehsaan.play.data.model.PersonalMediaState
import com.ehsaan.play.data.model.UserSettings
import com.ehsaan.play.data.model.WatchStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.ehsaanStore by preferencesDataStore(name = "ehsaan_play_store")

class LibraryRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    private val KEY_BACKUP_PAYLOAD = stringPreferencesKey("ehsaan_backup_payload_v2")
    private val KEY_SEARCH_HISTORY = stringPreferencesKey("ehsaan_search_history_v1")

    val payloadFlow: Flow<EhsaanBackupPayload> = context.ehsaanStore.data.map { prefs ->
        val raw = prefs[KEY_BACKUP_PAYLOAD]
        if (raw.isNullOrBlank()) {
            seedDefaultPayload()
        } else {
            runCatching { json.decodeFromString<EhsaanBackupPayload>(raw) }.getOrElse { seedDefaultPayload() }
        }
    }

    val searchHistoryFlow: Flow<List<String>> = context.ehsaanStore.data.map { prefs ->
        val raw = prefs[KEY_SEARCH_HISTORY] ?: return@map emptyList()
        runCatching { json.decodeFromString<List<String>>(raw) }.getOrElse { emptyList() }
    }

    suspend fun updatePayload(transform: (EhsaanBackupPayload) -> EhsaanBackupPayload) {
        context.ehsaanStore.edit { prefs ->
            val current = prefs[KEY_BACKUP_PAYLOAD]?.let {
                runCatching { json.decodeFromString<EhsaanBackupPayload>(it) }.getOrNull()
            } ?: seedDefaultPayload()
            prefs[KEY_BACKUP_PAYLOAD] = json.encodeToString(transform(current))
        }
    }

    suspend fun addSearchQuery(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) return
        context.ehsaanStore.edit { prefs ->
            val current = prefs[KEY_SEARCH_HISTORY]?.let {
                runCatching { json.decodeFromString<List<String>>(it) }.getOrNull()
            } ?: emptyList()
            val updated = (listOf(clean) + current.filterNot { it.equals(clean, ignoreCase = true) }).take(15)
            prefs[KEY_SEARCH_HISTORY] = json.encodeToString(updated)
        }
    }

    suspend fun exportBackupJson(): String {
        val current = payloadFlow.first()
        return json.encodeToString(current.copy(exportedAtEpochMs = System.currentTimeMillis()))
    }

    suspend fun importBackupJson(rawJson: String): Result<EhsaanBackupPayload> = runCatching {
        val decoded = json.decodeFromString<EhsaanBackupPayload>(rawJson)
        context.ehsaanStore.edit { prefs ->
            prefs[KEY_BACKUP_PAYLOAD] = json.encodeToString(decoded)
        }
        decoded
    }

    companion object {
        val CURATED_GENRES = listOf(
            GenreCategory("scifi", "Sci-Fi & Cyberpunk", "Mind-bending futures & space odysseys", "#2563EB"),
            GenreCategory("thriller", "Psychological Thrillers", "High-tension mysteries & twists", "#DC2626"),
            GenreCategory("anime", "Animated Cinema", "Hand-crafted worlds & acclaim", "#DB2777"),
            GenreCategory("drama", "Prestige Drama", "Character studies & award winners", "#EA580C"),
            GenreCategory("noir", "Neo-Noir & Crime", "Shadows, detectives & moral gray", "#52525B"),
            GenreCategory("comedy", "Sharp Comedy", "Clever writing & comfort classics", "#059669")
        )

        fun seedDefaultPayload(): EhsaanBackupPayload {
            val sampleItems = listOf(
                MediaItem(
                    id = "movie_157336",
                    title = "Interstellar",
                    type = MediaType.MOVIE,
                    year = "2014",
                    overview = "A team of explorers travel through a wormhole in space in an attempt to ensure humanity's survival.",
                    genres = listOf("Sci-Fi", "Drama", "Adventure"),
                    rating = 8.7,
                    runtimeMinutes = 169,
                    imdbId = "tt0816692",
                    tmdbId = 157336,
                    tagline = "Mankind was born on Earth. It was never meant to die here.",
                    director = "Christopher Nolan"
                ),
                MediaItem(
                    id = "tv_1396",
                    title = "Breaking Bad",
                    type = MediaType.TV,
                    year = "2008",
                    overview = "A chemistry teacher diagnosed with inoperable lung cancer turns to manufacturing and selling methamphetamine with a former student.",
                    genres = listOf("Crime", "Drama", "Thriller"),
                    rating = 9.5,
                    runtimeMinutes = 47,
                    imdbId = "tt0903747",
                    tmdbId = 1396,
                    totalSeasons = 5,
                    totalEpisodes = 62,
                    director = "Vince Gilligan"
                ),
                MediaItem(
                    id = "movie_496243",
                    title = "Parasite",
                    type = MediaType.MOVIE,
                    year = "2019",
                    overview = "Greed and class discrimination threaten the newly formed symbiotic relationship between the wealthy Park family and the destitute Kim clan.",
                    genres = listOf("Thriller", "Drama", "Comedy"),
                    rating = 8.5,
                    runtimeMinutes = 132,
                    imdbId = "tt6751668",
                    tmdbId = 496243,
                    director = "Bong Joon-ho"
                ),
                MediaItem(
                    id = "tv_95396",
                    title = "Severance",
                    type = MediaType.TV,
                    year = "2022",
                    overview = "Mark leads a team of office workers whose memories have been surgically divided between their work and personal lives.",
                    genres = listOf("Sci-Fi", "Mystery", "Drama"),
                    rating = 8.7,
                    runtimeMinutes = 50,
                    imdbId = "tt11280740",
                    tmdbId = 95396,
                    totalSeasons = 2,
                    totalEpisodes = 19,
                    director = "Ben Stiller"
                ),
                MediaItem(
                    id = "movie_324857",
                    title = "Spider-Man: Into the Spider-Verse",
                    type = MediaType.MOVIE,
                    year = "2018",
                    overview = "Teen Miles Morales becomes the Spider-Man of his universe and must join with five spider-powered individuals from other dimensions.",
                    genres = listOf("Animation", "Action", "Sci-Fi"),
                    rating = 8.4,
                    runtimeMinutes = 117,
                    imdbId = "tt4633694",
                    tmdbId = 324857,
                    director = "Bob Persichetti"
                ),
                MediaItem(
                    id = "movie_693134",
                    title = "Dune: Part Two",
                    type = MediaType.MOVIE,
                    year = "2024",
                    overview = "Paul Atreides unites with Chani and the Fremen while seeking revenge against the conspirators who destroyed his family.",
                    genres = listOf("Sci-Fi", "Adventure"),
                    rating = 8.5,
                    runtimeMinutes = 166,
                    imdbId = "tt15239678",
                    tmdbId = 693134,
                    director = "Denis Villeneuve"
                )
            )
            val states = listOf(
                PersonalMediaState("movie_157336", WatchStatus.WATCHED, isFavorite = true, personalRating = 9.5f),
                PersonalMediaState("tv_1396", WatchStatus.IN_PROGRESS, isFavorite = true, progressPercent = 0.65f, currentSeason = 4, currentEpisode = 5),
                PersonalMediaState("movie_496243", WatchStatus.WATCHLIST),
                PersonalMediaState("tv_95396", WatchStatus.IN_PROGRESS, progressPercent = 0.42f, currentSeason = 1, currentEpisode = 6),
                PersonalMediaState("movie_324857", WatchStatus.WATCHLIST),
                PersonalMediaState("movie_693134", WatchStatus.WATCHLIST)
            )
            val lists = listOf(
                CustomList("weekend", "Weekend Cinema", "High-impact films for late night viewing", listOf("movie_157336", "movie_496243", "movie_693134")),
                CustomList("series_binge", "Prestige Series", "Must-finish television", listOf("tv_1396", "tv_95396"))
            )
            return EhsaanBackupPayload(
                items = sampleItems,
                states = states,
                lists = lists,
                settings = UserSettings()
            )
        }
    }
}
