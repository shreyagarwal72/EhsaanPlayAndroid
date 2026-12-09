package com.ehsaan.play.data.remote

import com.ehsaan.play.data.model.MediaItem
import com.ehsaan.play.data.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

object ImdbParser {
    private val regex = Regex("""(tt\d{6,10})""")
    fun extractImdbId(input: String): String? = regex.find(input.trim())?.groupValues?.getOrNull(1)
}

class MetadataClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun searchTmdb(query: String, apiKey: String): Result<List<MediaItem>> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext Result.failure(IllegalStateException("TMDB API key not configured"))
        runCatching {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val url = "https://api.themoviedb.org/3/search/multi?api_key=$apiKey&query=$encoded&include_adult=false"
            val body = executeGet(url)
            val root = json.parseToJsonElement(body).jsonObject
            val results = root["results"]?.jsonArray ?: return@runCatching emptyList()
            results.mapNotNull { el ->
                val obj = el.jsonObject
                val mediaType = obj["media_type"]?.jsonPrimitive?.content ?: return@mapNotNull null
                if (mediaType != "movie" && mediaType != "tv") return@mapNotNull null
                val tmdbId = obj["id"]?.jsonPrimitive?.intOrNull ?: return@mapNotNull null
                val title = obj["title"]?.jsonPrimitive?.content
                    ?: obj["name"]?.jsonPrimitive?.content
                    ?: return@mapNotNull null
                val date = obj["release_date"]?.jsonPrimitive?.content
                    ?: obj["first_air_date"]?.jsonPrimitive?.content
                    ?: ""
                val posterPath = obj["poster_path"]?.jsonPrimitive?.content
                val backdropPath = obj["backdrop_path"]?.jsonPrimitive?.content
                MediaItem(
                    id = "${mediaType}_$tmdbId",
                    title = title,
                    type = if (mediaType == "tv") MediaType.TV else MediaType.MOVIE,
                    year = date.take(4),
                    overview = obj["overview"]?.jsonPrimitive?.content ?: "",
                    posterUrl = posterPath?.let { "https://image.tmdb.org/t/p/w500$it" },
                    backdropUrl = backdropPath?.let { "https://image.tmdb.org/t/p/w1280$it" },
                    rating = obj["vote_average"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                    tmdbId = tmdbId
                )
            }
        }
    }

    suspend fun fetchOmdbById(imdbId: String, apiKey: String): Result<MediaItem> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext Result.failure(IllegalStateException("OMDb API key not configured"))
        runCatching {
            val url = "https://www.omdbapi.com/?i=$imdbId&plot=full&apikey=$apiKey"
            val body = executeGet(url)
            val obj = json.parseToJsonElement(body).jsonObject
            if (obj["Response"]?.jsonPrimitive?.content != "True") {
                error(obj["Error"]?.jsonPrimitive?.content ?: "OMDb lookup failed")
            }
            val typeStr = obj["Type"]?.jsonPrimitive?.content ?: "movie"
            val poster = obj["Poster"]?.jsonPrimitive?.content?.takeIf { it != "N/A" }
            val runtimeStr = obj["Runtime"]?.jsonPrimitive?.content ?: ""
            val runtimeMin = Regex("""\d+""").find(runtimeStr)?.value?.toIntOrNull() ?: 0
            MediaItem(
                id = "imdb_$imdbId",
                title = obj["Title"]?.jsonPrimitive?.content ?: imdbId,
                type = if (typeStr == "series") MediaType.TV else MediaType.MOVIE,
                year = obj["Year"]?.jsonPrimitive?.content?.take(4) ?: "",
                overview = obj["Plot"]?.jsonPrimitive?.content?.takeIf { it != "N/A" } ?: "",
                posterUrl = poster,
                backdropUrl = poster,
                genres = obj["Genre"]?.jsonPrimitive?.content?.split(",")?.map { it.trim() } ?: emptyList(),
                rating = obj["imdbRating"]?.jsonPrimitive?.content?.toDoubleOrNull() ?: 0.0,
                runtimeMinutes = runtimeMin,
                imdbId = imdbId,
                director = obj["Director"]?.jsonPrimitive?.content?.takeIf { it != "N/A" } ?: ""
            )
        }
    }

    private fun executeGet(url: String): String {
        val req = Request.Builder().url(url).get().build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            return resp.body?.string() ?: ""
        }
    }
}
