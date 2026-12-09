package com.ehsaan.play.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ehsaan.play.data.model.CastMember
import com.ehsaan.play.data.model.CustomList
import com.ehsaan.play.data.model.EhsaanBackupPayload
import com.ehsaan.play.data.model.GenreCategory
import com.ehsaan.play.data.model.MediaItem
import com.ehsaan.play.data.model.MediaType
import com.ehsaan.play.data.model.PersonalMediaState
import com.ehsaan.play.data.model.UserSettings
import com.ehsaan.play.data.model.WatchProvider
import com.ehsaan.play.data.model.WatchStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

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

    suspend fun exportCompressedTransferCode(): String {
        val compactJson = Json { ignoreUnknownKeys = true; encodeDefaults = false }
            .encodeToString(payloadFlow.first().copy(exportedAtEpochMs = System.currentTimeMillis()))
        val bos = ByteArrayOutputStream()
        GZIPOutputStream(bos).use { it.write(compactJson.toByteArray(Charsets.UTF_8)) }
        return "EP1:" + Base64.getEncoder().encodeToString(bos.toByteArray())
    }

    suspend fun importBackupJson(rawInput: String): Result<EhsaanBackupPayload> = runCatching {
        val trimmed = rawInput.trim()
        val rawJson = if (trimmed.startsWith("EP1:")) {
            val bytes = Base64.getDecoder().decode(trimmed.removePrefix("EP1:"))
            GZIPInputStream(ByteArrayInputStream(bytes)).bufferedReader(Charsets.UTF_8).use { it.readText() }
        } else {
            trimmed
        }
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

        val CURATED_EXPLORE_CATALOG = listOf(
            MediaItem(
                id = "movie_27205",
                title = "Inception",
                type = MediaType.MOVIE,
                year = "2010",
                overview = "A thief who steals corporate secrets through dream-sharing technology is given the inverse task of planting an idea.",
                genres = listOf("Sci-Fi", "Action", "Thriller"),
                rating = 8.8,
                runtimeMinutes = 148,
                imdbId = "tt1375666",
                tmdbId = 27205,
                director = "Christopher Nolan",
                cast = listOf(
                    CastMember(1, "Leonardo DiCaprio", "Dom Cobb"),
                    CastMember(2, "Joseph Gordon-Levitt", "Arthur"),
                    CastMember(3, "Elliot Page", "Ariadne")
                ),
                providers = listOf(WatchProvider("Netflix"), WatchProvider("Prime Video"))
            ),
            MediaItem(
                id = "tv_66732",
                title = "Stranger Things",
                type = MediaType.TV,
                year = "2016",
                overview = "When a young boy vanishes, a small town uncovers a mystery involving secret experiments and supernatural forces.",
                genres = listOf("Sci-Fi", "Mystery", "Drama"),
                rating = 8.6,
                totalSeasons = 4,
                totalEpisodes = 34,
                imdbId = "tt4574334",
                tmdbId = 66732,
                providers = listOf(WatchProvider("Netflix"))
            ),
            MediaItem(
                id = "movie_129",
                title = "Spirited Away",
                type = MediaType.MOVIE,
                year = "2001",
                overview = "A young girl enters a world ruled by gods, witches, and spirits where humans are changed into beasts.",
                genres = listOf("Animation", "Fantasy"),
                rating = 8.6,
                runtimeMinutes = 125,
                imdbId = "tt0245429",
                tmdbId = 129,
                director = "Hayao Miyazaki",
                providers = listOf(WatchProvider("Max"), WatchProvider("Netflix"))
            ),
            MediaItem(
                id = "tv_136315",
                title = "The Bear",
                type = MediaType.TV,
                year = "2022",
                overview = "A young chef from the fine dining world returns to Chicago to run his family sandwich shop.",
                genres = listOf("Drama", "Comedy"),
                rating = 8.6,
                totalSeasons = 3,
                totalEpisodes = 28,
                imdbId = "tt14452776",
                tmdbId = 136315,
                providers = listOf(WatchProvider("Hulu"), WatchProvider("Disney+"))
            ),
            MediaItem(
                id = "movie_545611",
                title = "Everything Everywhere All at Once",
                type = MediaType.MOVIE,
                year = "2022",
                overview = "An exhausted Chinese American woman is swept up in an insane adventure across the multiverse.",
                genres = listOf("Sci-Fi", "Action", "Comedy"),
                rating = 7.8,
                runtimeMinutes = 139,
                imdbId = "tt6710474",
                tmdbId = 545611,
                director = "Daniel Kwan & Daniel Scheinert"
            ),
            MediaItem(
                id = "tv_94997",
                title = "House of the Dragon",
                type = MediaType.TV,
                year = "2022",
                overview = "The reign of House Targaryen begins with this prequel to Game of Thrones.",
                genres = listOf("Drama", "Action", "Fantasy"),
                rating = 8.4,
                totalSeasons = 2,
                totalEpisodes = 18,
                imdbId = "tt11198330",
                tmdbId = 94997,
                providers = listOf(WatchProvider("Max"), WatchProvider("JioCinema"))
            )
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
                    director = "Christopher Nolan",
                    cast = listOf(
                        CastMember(1, "Matthew McConaughey", "Cooper"),
                        CastMember(2, "Anne Hathaway", "Dr. Amelia Brand"),
                        CastMember(3, "Jessica Chastain", "Murphy Cooper")
                    ),
                    providers = listOf(WatchProvider("Prime Video"), WatchProvider("Apple TV"))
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
                    director = "Vince Gilligan",
                    cast = listOf(
                        CastMember(1, "Bryan Cranston", "Walter White"),
                        CastMember(2, "Aaron Paul", "Jesse Pinkman"),
                        CastMember(3, "Anna Gunn", "Skyler White")
                    ),
                    providers = listOf(WatchProvider("Netflix"))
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
                    director = "Bong Joon-ho",
                    providers = listOf(WatchProvider("Hulu"), WatchProvider("Max"))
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
                    director = "Ben Stiller",
                    providers = listOf(WatchProvider("Apple TV+"))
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
                    director = "Denis Villeneuve",
                    providers = listOf(WatchProvider("Max"))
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
