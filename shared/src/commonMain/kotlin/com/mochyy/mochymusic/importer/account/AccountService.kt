package com.mochyy.mochymusic.importer.account

enum class AccountService(
    val route: String,
    val label: String,
    // where sign-in starts, null for youtube music which uses the app's own account
    val loginUrl: String?,
    // sites whose cookies and storage belong to this service, cleared when switching accounts
    val webOrigins: List<String>,
    // web player page origins where hooks and session capture are allowed to run
    val playerOrigins: Set<String> = emptySet(),
    // parent domains that the web player sends api requests to while signed in
    val apiHosts: Set<String> = emptySet(),
    // tidal's web player turns phones away so it opens as a desktop site from the start
    val desktopSite: Boolean = false,
) {
    SPOTIFY(
        route = "spotify",
        label = "Spotify",
        loginUrl = "https://accounts.spotify.com/login?continue=https%3A%2F%2Fopen.spotify.com%2F",
        webOrigins = listOf(
            "https://accounts.spotify.com",
            "https://open.spotify.com",
            "https://www.spotify.com",
            "https://spotify.com",
            "https://challenge.spotify.com",
            "https://api.spotify.com",
            "https://api-partner.spotify.com",
        ),
        playerOrigins = setOf("https://open.spotify.com"),
        apiHosts = setOf("spotify.com"),
    ),
    APPLE_MUSIC(
        route = "apple_music",
        label = "Apple Music",
        loginUrl = "https://music.apple.com/us/library/playlists",
        webOrigins = listOf("https://music.apple.com", "https://idmsa.apple.com", "https://authorize.music.apple.com", "https://www.apple.com"),
        playerOrigins = setOf("https://music.apple.com"),
        apiHosts = setOf("apple.com"),
    ),
    TIDAL(
        route = "tidal",
        label = "Tidal",
        loginUrl = "https://listen.tidal.com/login",
        webOrigins = listOf("https://listen.tidal.com", "https://login.tidal.com", "https://tidal.com"),
        playerOrigins = setOf("https://listen.tidal.com"),
        apiHosts = setOf("tidal.com"),
        desktopSite = true,
    ),
    YOUTUBE_MUSIC(
        route = "youtube_music",
        label = "YouTube Music",
        loginUrl = null,
        webOrigins = emptyList(),
    );

    companion object {
        fun fromRoute(route: String?): AccountService? = entries.firstOrNull { it.route == route }
    }
}
data class RemotePlaylist(
    val id: String,
    val name: String,
    val trackCount: Int?,
    val subtitle: String? = null,
    /** Goes into Liked songs instead of becoming a playlist. */
    val isLiked: Boolean = false,
    /**
     * The account's whole song library rather than a playlist: goes into the Library's Songs (and
     * Artists, Albums) as songs, not into a playlist named after the service.
     */
    val isLibrary: Boolean = false,
    val coverUrl: String? = null,
)
