package com.ehsaan.play.data.remote

import com.ehsaan.play.data.model.CastMember
import com.ehsaan.play.data.model.MediaItem
import com.ehsaan.play.data.model.MediaType
import com.ehsaan.play.data.model.PersonDetails
import com.ehsaan.play.data.model.WatchProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

object ImdbParser {
    private val regex = Regex("""(tt\d{6,10})""")
    fun extractImdbId(input: String): String? = regex.find(input.trim())?.groupValues?.getOrNull(1)
}

class MetadataClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun searchTmdb(query: String, apiKey: String): Result<List<MediaItem>> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext Result.failure(IllegalStateException("TMDB API key not configured"))
        runCatching {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val url = "https://api.themoviedb.org/3/search/multi?api_key=$apiKey&query=$encoded&include_adult=false"
            val root = json.parseToJsonElement(executeGet(url)).jsonObject
            val results = root["results"]?.jsonArray ?: return@runCatching emptyList()
            results.mapNotNull { el -> parseTmdbSummary(el.jsonObject) }
        }
    }

    suspend fun searchOmdb(query: String, apiKey: String): Result<List<MediaItem>> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext Result.failure(IllegalStateException("OMDb API key not configured"))
        runCatching {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val url = "https://www.omdbapi.com/?s=$encoded&apikey=$apiKey"
            val root = json.parseToJsonElement(executeGet(url)).jsonObject
            if (root["Response"]?.jsonPrimitive?.contentOrNull != "True") {
                val err = root["Error"]?.jsonPrimitive?.contentOrNull ?: "No results"
                if (err.contains("not found", ignoreCase = true)) return@runCatching emptyList()
                error(err)
            }
            val arr = root["Search"]?.jsonArray ?: return@runCatching emptyList()
            arr.mapNotNull { el ->
                val o = el.jsonObject
                val imdbId = o["imdbID"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val title = o["Title"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val typeStr = o["Type"]?.jsonPrimitive?.contentOrNull ?: "movie"
                val poster = o["Poster"]?.jsonPrimitive?.contentOrNull?.takeIf { it != "N/A" }
                MediaItem(
                    id = "imdb_$imdbId",
                    title = title,
                    type = if (typeStr == "series") MediaType.TV else MediaType.MOVIE,
                    year = o["Year"]?.jsonPrimitive?.contentOrNull?.take(4) ?: "",
                    posterUrl = poster,
                    backdropUrl = poster,
                    imdbId = imdbId
                )
            }
        }
    }

    suspend fun fetchTmdbTrending(type: MediaType, apiKey: String): Result<List<MediaItem>> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext Result.failure(IllegalStateException("TMDB API key not configured"))
        runCatching {
            val path = if (type == MediaType.TV) "tv" else "movie"
            val url = "https://api.themoviedb.org/3/trending/$path/week?api_key=$apiKey"
            val root = json.parseToJsonElement(executeGet(url)).jsonObject
            val results = root["results"]?.jsonArray ?: return@runCatching emptyList()
            results.mapNotNull { parseTmdbSummary(it.jsonObject, forcedType = type) }.take(10)
        }
    }

    suspend fun enrichTmdbDetails(item: MediaItem, apiKey: String): Result<MediaItem> = withContext(Dispatchers.IO) {
        val tmdbId = item.tmdbId ?: return@withContext Result.success(item)
        if (apiKey.isBlank()) return@withContext Result.success(item)
        runCatching {
            val path = if (item.type == MediaType.TV) "tv" else "movie"
            val url = "https://api.themoviedb.org/3/$path/$tmdbId?api_key=$apiKey&append_to_response=credits,watch/providers,videos"
            val obj = json.parseToJsonElement(executeGet(url)).jsonObject
            val genres = obj["genres"]?.jsonArray?.mapNotNull { it.jsonObject["name"]?.jsonPrimitive?.contentOrNull } ?: item.genres
            val cast = obj["credits"]?.jsonObject?.get("cast")?.jsonArray?.take(12)?.mapNotNull { c ->
                val co = c.jsonObject
                val name = co["name"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                CastMember(
                    id = co["id"]?.jsonPrimitive?.intOrNull ?: 0,
                    name = name,
                    character = co["character"]?.jsonPrimitive?.contentOrNull ?: "",
                    profileUrl = co["profile_path"]?.jsonPrimitive?.contentOrNull?.let { "https://image.tmdb.org/t/p/w185$it" }
                )
            } ?: item.cast
            val director = obj["credits"]?.jsonObject?.get("crew")?.jsonArray
                ?.firstOrNull { it.jsonObject["job"]?.jsonPrimitive?.contentOrNull == "Director" }
                ?.jsonObject?.get("name")?.jsonPrimitive?.contentOrNull ?: item.director
            val providerResults = obj["watch/providers"]?.jsonObject?.get("results")?.jsonObject
            val region = providerResults?.get("IN")?.jsonObject ?: providerResults?.get("US")?.jsonObject
            val flatrate = region?.get("flatrate")?.jsonArray?.mapNotNull { p ->
                val po = p.jsonObject
                val name = po["provider_name"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                WatchProvider(
                    name = name,
                    logoUrl = po["logo_path"]?.jsonPrimitive?.contentOrNull?.let { "https://image.tmdb.org/t/p/w92$it" },
                    type = "stream"
                )
            } ?: item.providers
            val trailerKey = obj["videos"]?.jsonObject?.get("results")?.jsonArray
                ?.map { it.jsonObject }
                ?.firstOrNull { v ->
                    v["site"]?.jsonPrimitive?.contentOrNull == "YouTube" &&
                        (v["type"]?.jsonPrimitive?.contentOrNull == "Trailer" || v["type"]?.jsonPrimitive?.contentOrNull == "Teaser")
                }
                ?.get("key")?.jsonPrimitive?.contentOrNull ?: item.trailerKey

            item.copy(
                genres = genres,
                tagline = obj["tagline"]?.jsonPrimitive?.contentOrNull ?: item.tagline,
                runtimeMinutes = obj["runtime"]?.jsonPrimitive?.intOrNull ?: item.runtimeMinutes,
                totalSeasons = obj["number_of_seasons"]?.jsonPrimitive?.intOrNull ?: item.totalSeasons,
                totalEpisodes = obj["number_of_episodes"]?.jsonPrimitive?.intOrNull ?: item.totalEpisodes,
                director = director,
                cast = cast,
                providers = flatrate,
                trailerKey = trailerKey
            )
        }
    }

    suspend fun fetchTmdbPersonDetails(personId: Int, apiKey: String): Result<PersonDetails> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank() || personId <= 0) return@withContext Result.failure(IllegalStateException("TMDB API key required"))
        runCatching {
            val url = "https://api.themoviedb.org/3/person/$personId?api_key=$apiKey&append_to_response=combined_credits"
            val obj = json.parseToJsonElement(executeGet(url)).jsonObject
            val name = obj["name"]?.jsonPrimitive?.contentOrNull ?: "Unknown"
            val bio = obj["biography"]?.jsonPrimitive?.contentOrNull ?: ""
            val dept = obj["known_for_department"]?.jsonPrimitive?.contentOrNull ?: ""
            val profile = obj["profile_path"]?.jsonPrimitive?.contentOrNull?.let { "https://image.tmdb.org/t/p/w300$it" }
            val credits = obj["combined_credits"]?.jsonObject?.get("cast")?.jsonArray
                ?.mapNotNull { parseTmdbSummary(it.jsonObject) }
                ?.distinctBy { it.id }
                ?.sortedByDescending { it.rating }
                ?.take(12) ?: emptyList()
            PersonDetails(
                id = personId,
                name = name,
                biography = bio,
                profileUrl = profile,
                knownForDepartment = dept,
                credits = credits
            )
        }
    }

    suspend fun fetchOmdbById(imdbId: String, apiKey: String): Result<MediaItem> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext Result.failure(IllegalStateException("OMDb API key not configured"))
        runCatching {
            val url = "https://www.omdbapi.com/?i=$imdbId&plot=full&apikey=$apiKey"
            val obj = json.parseToJsonElement(executeGet(url)).jsonObject
            if (obj["Response"]?.jsonPrimitive?.contentOrNull != "True") {
                error(obj["Error"]?.jsonPrimitive?.contentOrNull ?: "OMDb lookup failed")
            }
            val typeStr = obj["Type"]?.jsonPrimitive?.contentOrNull ?: "movie"
            val poster = obj["Poster"]?.jsonPrimitive?.contentOrNull?.takeIf { it != "N/A" }
            val runtimeStr = obj["Runtime"]?.jsonPrimitive?.contentOrNull ?: ""
            val runtimeMin = Regex("""\d+""").find(runtimeStr)?.value?.toIntOrNull() ?: 0
            val seasons = obj["totalSeasons"]?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 1
            val actors = obj["Actors"]?.jsonPrimitive?.contentOrNull
                ?.takeIf { it != "N/A" }
                ?.split(",")
                ?.mapIndexed { idx, n -> CastMember(id = -(idx + 1), name = n.trim()) }
                ?: emptyList()
            val resolvedImdb = obj["imdbID"]?.jsonPrimitive?.contentOrNull ?: imdbId

            MediaItem(
                id = "imdb_$resolvedImdb",
                title = obj["Title"]?.jsonPrimitive?.contentOrNull ?: resolvedImdb,
                type = if (typeStr == "series") MediaType.TV else MediaType.MOVIE,
                year = obj["Year"]?.jsonPrimitive?.contentOrNull?.take(4) ?: "",
                overview = obj["Plot"]?.jsonPrimitive?.contentOrNull?.takeIf { it != "N/A" } ?: "",
                posterUrl = poster,
                backdropUrl = poster,
                genres = obj["Genre"]?.jsonPrimitive?.contentOrNull?.split(",")?.map { it.trim() } ?: emptyList(),
                rating = obj["imdbRating"]?.jsonPrimitive?.contentOrNull?.toDoubleOrNull() ?: 0.0,
                runtimeMinutes = runtimeMin,
                totalSeasons = seasons,
                imdbId = resolvedImdb,
                director = obj["Director"]?.jsonPrimitive?.contentOrNull?.takeIf { it != "N/A" } ?: "",
                cast = actors
            )
        }
    }

    suspend fun generateGenreTopN(
        genreNames: List<String>,
        count: Int,
        geminiApiKey: String
    ): Result<List<MediaItem>> = withContext(Dispatchers.IO) {
        if (geminiApiKey.isBlank()) return@withContext Result.failure(IllegalStateException("Gemini API key not set"))
        val models = listOf("gemini-2.5-flash", "gemini-2.0-flash")
        var lastError: Throwable? = null
        for (model in models) {
            val attempt = runCatching {
                val prompt = "Return ONLY a JSON array of $count acclaimed movies/series matching genres: ${genreNames.joinToString(", ")}. " +
                    "Each object must have: title (string), year (string), type (\"MOVIE\" or \"TV\"), rating (number), overview (short string)."
                val bodyJson = buildJsonObject {
                    putJsonArray("contents") {
                        add(buildJsonObject {
                            putJsonArray("parts") {
                                add(buildJsonObject { put("text", prompt) })
                            }
                        })
                    }
                }.toString()
                val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$geminiApiKey"
                val req = Request.Builder()
                    .url(url)
                    .post(bodyJson.toRequestBody("application/json".toMediaType()))
                    .build()
                val respBody = client.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string() ?: ""
                    if (!resp.isSuccessful) {
                        val msg = runCatching {
                            json.parseToJsonElement(raw).jsonObject["error"]?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull
                        }.getOrNull()
                        error("Gemini ($model) HTTP ${resp.code}${if (!msg.isNullOrBlank()) ": $msg" else ""}")
                    }
                    raw
                }
                val text = json.parseToJsonElement(respBody).jsonObject["candidates"]?.jsonArray
                    ?.firstOrNull()?.jsonObject?.get("content")?.jsonObject?.get("parts")?.jsonArray
                    ?.firstOrNull()?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull ?: "[]"
                val start = text.indexOf('[')
                val end = text.lastIndexOf(']')
                if (start < 0 || end <= start) error("Gemini returned unexpected non-JSON response")
                val arr = json.parseToJsonElement(text.substring(start, end + 1)).jsonArray
                arr.mapIndexedNotNull { idx, el ->
                    val o = el.jsonObject
                    val title = o["title"]?.jsonPrimitive?.contentOrNull ?: return@mapIndexedNotNull null
                    val typeStr = o["type"]?.jsonPrimitive?.contentOrNull ?: "MOVIE"
                    MediaItem(
                        id = "gemini_${title.lowercase().replace(Regex("[^a-z0-9]"), "_")}_$idx",
                        title = title,
                        type = if (typeStr.equals("TV", ignoreCase = true)) MediaType.TV else MediaType.MOVIE,
                        year = o["year"]?.jsonPrimitive?.contentOrNull ?: "",
                        rating = o["rating"]?.jsonPrimitive?.doubleOrNull ?: 8.0,
                        overview = o["overview"]?.jsonPrimitive?.contentOrNull ?: "",
                        genres = genreNames
                    )
                }
            }
            if (attempt.isSuccess) return@withContext attempt
            lastError = attempt.exceptionOrNull()
        }
        Result.failure(lastError ?: IllegalStateException("Gemini generation failed"))
    }

    suspend fun pushToSupabase(
        supabaseUrl: String,
        anonKey: String,
        payloadJson: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (supabaseUrl.isBlank() || anonKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Configure Supabase URL and Anon Key first"))
        }
        runCatching {
            val cleanUrl = supabaseUrl.trimEnd('/')
            val req = Request.Builder()
                .url("$cleanUrl/rest/v1/ehsaan_backups")
                .addHeader("apikey", anonKey)
                .addHeader("Authorization", "Bearer $anonKey")
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "resolution=merge-duplicates")
                .post(buildJsonObject {
                    put("id", "primary_journal")
                    put("payload", payloadJson)
                }.toString().toRequestBody("application/json".toMediaType()))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Supabase push HTTP ${resp.code}")
            }
        }
    }

    suspend fun pullFromSupabase(
        supabaseUrl: String,
        anonKey: String
    ): Result<String> = withContext(Dispatchers.IO) {
        if (supabaseUrl.isBlank() || anonKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Configure Supabase URL and Anon Key first"))
        }
        runCatching {
            val cleanUrl = supabaseUrl.trimEnd('/')
            val req = Request.Builder()
                .url("$cleanUrl/rest/v1/ehsaan_backups?id=eq.primary_journal&select=payload")
                .addHeader("apikey", anonKey)
                .addHeader("Authorization", "Bearer $anonKey")
                .get()
                .build()
            val body = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Supabase pull HTTP ${resp.code}")
                resp.body?.string() ?: "[]"
            }
            val arr = json.parseToJsonElement(body).jsonArray
            val payloadStr = arr.firstOrNull()?.jsonObject?.get("payload")?.jsonPrimitive?.contentOrNull
                ?: error("No cloud backup found for primary_journal")
            payloadStr
        }
    }

    private fun parseTmdbSummary(obj: JsonObject, forcedType: MediaType? = null): MediaItem? {
        val mediaType = when (forcedType) {
            MediaType.MOVIE -> "movie"
            MediaType.TV -> "tv"
            null -> obj["media_type"]?.jsonPrimitive?.contentOrNull ?: return null
        }
        if (mediaType != "movie" && mediaType != "tv") return null
        val tmdbId = obj["id"]?.jsonPrimitive?.intOrNull ?: return null
        val title = obj["title"]?.jsonPrimitive?.contentOrNull
            ?: obj["name"]?.jsonPrimitive?.contentOrNull
            ?: return null
        val date = obj["release_date"]?.jsonPrimitive?.contentOrNull
            ?: obj["first_air_date"]?.jsonPrimitive?.contentOrNull
            ?: ""
        val posterPath = obj["poster_path"]?.jsonPrimitive?.contentOrNull
        val backdropPath = obj["backdrop_path"]?.jsonPrimitive?.contentOrNull
        return MediaItem(
            id = "${mediaType}_$tmdbId",
            title = title,
            type = if (mediaType == "tv") MediaType.TV else MediaType.MOVIE,
            year = date.take(4),
            overview = obj["overview"]?.jsonPrimitive?.contentOrNull ?: "",
            posterUrl = posterPath?.let { "https://image.tmdb.org/t/p/w500$it" },
            backdropUrl = backdropPath?.let { "https://image.tmdb.org/t/p/w1280$it" },
            rating = obj["vote_average"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
            tmdbId = tmdbId
        )
    }

    private fun executeGet(url: String): String {
        val req = Request.Builder().url(url).get().build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            return resp.body?.string() ?: ""
        }
    }
}
