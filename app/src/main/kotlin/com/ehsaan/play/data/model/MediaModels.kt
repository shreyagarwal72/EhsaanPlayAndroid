package com.ehsaan.play.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class MediaType(val label: String) {
    MOVIE("Movie"),
    TV("Series")
}

@Serializable
enum class WatchStatus(val label: String) {
    WATCHLIST("Watchlist"),
    IN_PROGRESS("In Progress"),
    WATCHED("Watched")
}

@Serializable
enum class RatingTag(val id: String, val label: String) {
    SNOOZEFEST("snoozefest", "Snoozefest"),
    POPCORN_FLICK("popcorn_flick", "Popcorn Flick"),
    WORTH_THE_HYPE("worth_the_hype", "Worth the Hype"),
    ABSOLUTE_CINEMA("absolute_cinema", "Absolute Cinema")
}

@Serializable
enum class HomeSectionId(val label: String) {
    HERO("Hero Slideshow"),
    DAILY_SWIPE("Daily Swipe Deck"),
    DAILY_MIX("Daily Mix"),
    CONTINUE_WATCHING("Continue Watching"),
    CINEMA_SHELF("Your Cinema Shelf"),
    TOP_MOVIES("Top 10 Movies"),
    TOP_SERIES("Top 10 Series"),
    FAVORITES("Personal Favorites"),
    RECENTLY_WATCHED("Recently Watched"),
    EXPLORE("Explore Cinema")
}

@Serializable
data class CastMember(
    val id: Int = 0,
    val name: String,
    val character: String = "",
    val profileUrl: String? = null
)

data class PersonDetails(
    val id: Int,
    val name: String,
    val biography: String,
    val profileUrl: String? = null,
    val knownForDepartment: String = "",
    val credits: List<MediaItem> = emptyList()
)

@Serializable
data class WatchProvider(
    val name: String,
    val logoUrl: String? = null,
    val type: String = "stream"
)

@Serializable
data class MediaItem(
    val id: String,
    val title: String,
    val type: MediaType = MediaType.MOVIE,
    val year: String = "",
    val overview: String = "",
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val genres: List<String> = emptyList(),
    val rating: Double = 0.0,
    val runtimeMinutes: Int = 0,
    val imdbId: String? = null,
    val tmdbId: Int? = null,
    val tagline: String = "",
    val director: String = "",
    val totalSeasons: Int = 1,
    val totalEpisodes: Int = 1,
    val cast: List<CastMember> = emptyList(),
    val providers: List<WatchProvider> = emptyList(),
    val trailerKey: String? = null
)

@Serializable
data class PersonalMediaState(
    val mediaId: String,
    val status: WatchStatus = WatchStatus.WATCHLIST,
    val isFavorite: Boolean = false,
    val personalRating: Float = 0f,
    val ratingTag: RatingTag? = null,
    val notes: String = "",
    val progressPercent: Float = 0f,
    val currentSeason: Int = 1,
    val currentEpisode: Int = 1,
    val watchedEpisodes: List<String> = emptyList(),
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class CustomList(
    val id: String,
    val name: String,
    val description: String = "",
    val itemIds: List<String> = emptyList(),
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class GenreCategory(
    val id: String,
    val name: String,
    val subtitle: String,
    val accentHex: String
)

@Serializable
data class UserSettings(
    val baseThemeId: String = "dark-olive",
    val colorSchemeId: String = "orange",
    val customPrimaryHex: String = "",
    val dynamicColor: Boolean = false,
    val bloomEnabled: Boolean = true,
    val expressiveShapesEnabled: Boolean = true,
    val expressiveHeaderEnabled: Boolean = true,
    val iconStyleSolid: Boolean = true,
    val launchAnimationEnabled: Boolean = true,
    val autoHideHeader: Boolean = true,
    val autoHideNavBar: Boolean = true,
    val swapSearchAndLists: Boolean = false,
    val watchlistColumns: Int = 3,
    val heroBackdropOpacity: Float = 0.85f,
    val appFontId: String = "SPECTRA",
    val fontPresetId: String = "SIGNATURE",
    val posterPaletteStyle: String = "EXPRESSIVE",
    val usePosterThemeOnDetail: Boolean = true,
    val lastSwipeDate: String = "",
    val swipedIdsToday: Set<String> = emptySet(),
    val homeSectionOrder: List<HomeSectionId> = HomeSectionId.entries,
    val hiddenHomeSections: Set<HomeSectionId> = emptySet(),
    val tmdbApiKey: String = "",
    val omdbApiKey: String = "",
    val geminiApiKey: String = "",
    val supabaseUrl: String = "",
    val supabaseAnonKey: String = "",
    val hasCompletedOnboarding: Boolean = false
)

@Serializable
data class EhsaanBackupPayload(
    val version: Int = 2,
    val exportedAtEpochMs: Long = System.currentTimeMillis(),
    val items: List<MediaItem> = emptyList(),
    val states: List<PersonalMediaState> = emptyList(),
    val lists: List<CustomList> = emptyList(),
    val settings: UserSettings = UserSettings()
)

enum class SortOption(val label: String) {
    RECENT("Recently Updated"),
    TITLE_ASC("Title (A to Z)"),
    TITLE_DESC("Title (Z to A)"),
    RATING_DESC("Highest Rated"),
    YEAR_DESC("Newest Release")
}
