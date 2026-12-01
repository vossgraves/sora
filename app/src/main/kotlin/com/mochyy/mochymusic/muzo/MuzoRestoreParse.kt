package com.mochyy.mochymusic.muzo

import com.mochyy.mochymusic.importer.ImportSource
import com.mochyy.mochymusic.importer.ImportedTrack
import com.mochyy.mochymusic.importer.ParsedImport
import com.mochyy.mochymusic.importer.PlaylistOrigin
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

data class MuzoPlaylist(
    val id: String,
    val name: String,
    val cover: String?,
    val shareCode: String?,
    val songs: List<ImportedTrack>?,
)

data class MuzoFollowedArtist(val id: String, val name: String, val thumbnailUrl: String?)

internal object MuzoRestoreParse {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val VideoId = Regex("^[A-Za-z0-9_-]{11}$")

    fun isFreshSignIn(prev: String?, next: String?, firstEmission: Boolean): Boolean =
        !firstEmission && next != null && next != prev

    private fun JsonObject.str(vararg keys: String): String? =
        keys.firstNotNullOfOrNull { (this[it] as? JsonPrimitive)?.contentOrNull?.takeIf(String::isNotBlank) }

    private fun list(body: String, vararg keys: String): List<JsonObject>? {
        var element: JsonElement = runCatching { json.parseToJsonElement(body) }.getOrNull() ?: return null
        repeat(2) {
            if (element is JsonArray) return (element as JsonArray).filterIsInstance<JsonObject>()
            val o = element as? JsonObject ?: return null
            keys.firstNotNullOfOrNull { o[it] as? JsonArray }?.let { return it.filterIsInstance<JsonObject>() }
            element = (o["data"] as? JsonObject) ?: (o["result"] as? JsonObject) ?: return null
        }
        return null
    }

    fun song(o: JsonObject): ImportedTrack? {
        val s = (o["song"] as? JsonObject) ?: (o["track"] as? JsonObject) ?: o
        val videoId = s.str("videoId", "video_id", "id")?.takeIf { VideoId.matches(it) } ?: return null
        return ImportedTrack(
            title = s.str("title", "name") ?: return null,
            artist = s.str("channelName", "artist", "artistName", "author") ?: "Unknown Artist",
            album = s.str("albumName", "album"),
            durationMs = s.str("duration", "durationSec")?.toDoubleOrNull()?.takeIf { it > 0 }?.let { (it * 1000).toLong() },
            videoId = videoId,
            thumbnailUrl = s.str("thumbnail", "thumbnailUrl", "artworkUrl"),
            addedAtMs = MuzoSocialParse.instant(o.str("added_at", "addedAt", "createdAt", "created_at"))?.toEpochMilli(),
        )
    }

    private fun songs(items: List<JsonObject>): List<ImportedTrack> = items.mapNotNull(::song).distinctBy { it.videoId }

    private fun playlist(o: JsonObject): MuzoPlaylist? {
        val name = o.str("name", "title") ?: return null
        return MuzoPlaylist(
            id = o.str("id", "playlistId", "playlist_id") ?: name,
            name = name,
            cover = o.str("cover", "coverUrl", "thumbnail"),
            shareCode = o.str("share_code", "shareCode"),
            songs = (o["songs"] as? JsonArray)?.let { songs(it.filterIsInstance<JsonObject>()) },
        )
    }

    fun playlists(body: String): List<MuzoPlaylist> = list(body, "playlists", "items", "data").orEmpty().mapNotNull(::playlist)

    fun publicPlaylist(body: String): MuzoPlaylist? =
        runCatching { json.parseToJsonElement(body) as? JsonObject }.getOrNull()
            ?.let { (it["playlist"] as? JsonObject) ?: it }
            ?.let(::playlist)

    fun favorites(body: String): List<ImportedTrack> = songs(list(body, "favorites", "songs", "items", "data").orEmpty())

    fun followedArtists(body: String): List<MuzoFollowedArtist> =
        list(body, "artists", "followed", "items", "data").orEmpty().mapNotNull { o ->
            val a = (o["artist"] as? JsonObject) ?: o
            val id = a.str("artistId", "artist_id", "browseId", "channelId", "id")?.takeIf { it.startsWith("UC") } ?: return@mapNotNull null
            MuzoFollowedArtist(id, a.str("name", "artistName", "title") ?: return@mapNotNull null, a.str("thumbnail", "thumbnailUrl", "avatar"))
        }.distinctBy { it.id }

    fun toParsedImport(playlists: List<MuzoPlaylist>, favorites: List<ImportedTrack>): ParsedImport {
        val byName = LinkedHashMap<String, List<ImportedTrack>>()
        val covers = HashMap<String, String>()
        val origins = HashMap<String, PlaylistOrigin>()
        playlists.forEach { p ->
            var name = p.name
            var n = 2
            while (name in byName) name = "${p.name} (${n++})"
            byName[name] = p.songs.orEmpty()
            p.cover?.let { covers[name] = it }
            origins[name] = PlaylistOrigin(remoteId = p.id)
        }
        return ParsedImport(
            likedSongs = favorites,
            playlists = byName,
            provider = ImportSource.MUZO,
            playlistCovers = covers,
            playlistOrigins = origins,
        )
    }
}
