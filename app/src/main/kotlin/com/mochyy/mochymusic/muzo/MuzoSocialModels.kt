package com.mochyy.mochymusic.muzo

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.time.Instant

data class MuzoPerson(
    val id: String,
    val username: String,
    val name: String,
    val avatarUrl: String?,
    val online: Boolean?,
)

data class MuzoFriendRequest(val id: String, val person: MuzoPerson)

data class MuzoPlaylistRef(val id: String, val name: String, val cover: String?, val songCount: Int)


data class MuzoTopSong(val videoId: String, val title: String, val artist: String, val thumbnail: String?, val playCount: Int)

data class MuzoTopArtist(val name: String, val thumbnail: String?, val playCount: Int)

data class MuzoProfile(
    val id: String,
    val username: String,
    val name: String,
    val avatarUrl: String?,
    val joinedAt: Instant?,
    val followers: Int,
    val following: Int,
    val playlistCount: Int,
    val friends: Int,
    val isFollowing: Boolean,
    val relationship: String,
    val online: Boolean?,
    val playlists: List<MuzoPlaylistRef>,
    val statsHidden: Boolean,
    val totalPlays: Int,
    val topSongs: List<MuzoTopSong>,
    val topArtists: List<MuzoTopArtist>,
    val room: String? = null,
)

data class MuzoSharedSong(val videoId: String, val title: String, val artist: String, val thumbnail: String?)

data class MuzoMessage(
    val id: String,
    val fromMe: Boolean,
    val text: String?,
    val imageUrl: String?,
    val song: MuzoSharedSong?,
    val sentAt: Long,
)

internal object MuzoSocialParse {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private val ListKeys = arrayOf("users", "friends", "requests", "messages", "conversations", "results", "items", "data")

    private fun parse(body: String): JsonElement? = runCatching { json.parseToJsonElement(body) }.getOrNull()

    private fun JsonObject.str(vararg keys: String): String? =
        keys.firstNotNullOfOrNull { (this[it] as? JsonPrimitive)?.contentOrNull?.takeIf(String::isNotBlank) }

    private fun JsonObject.int(vararg keys: String): Int = str(*keys)?.toDoubleOrNull()?.toInt() ?: 0

    private fun JsonObject.bool(vararg keys: String): Boolean? =
        str(*keys)?.lowercase()?.let { it == "true" || it == "1" }

    private fun JsonObject.obj(vararg keys: String): JsonObject? = keys.firstNotNullOfOrNull { this[it] as? JsonObject }

    private fun JsonObject.arr(key: String): List<JsonObject> = (this[key] as? JsonArray)?.filterIsInstance<JsonObject>().orEmpty()

    private fun items(body: String): List<JsonObject> {
        var element = parse(body) ?: return emptyList()
        repeat(2) {
            if (element is JsonArray) return element.filterIsInstance<JsonObject>()
            val o = element as? JsonObject ?: return emptyList()
            ListKeys.firstNotNullOfOrNull { o[it] as? JsonArray }?.let { return it.filterIsInstance<JsonObject>() }
            element = o.obj("data", "result") ?: return emptyList()
        }
        return emptyList()
    }

    fun person(o: JsonObject): MuzoPerson? {
        val u = o.obj("user", "friend", "otherUser", "other_user") ?: o
        val id = u.str("id", "userId", "user_id") ?: o.str("userId", "user_id", "friendId", "friend_id") ?: return null
        val username = u.str("username", "handle").orEmpty()
        return MuzoPerson(
            id = id,
            username = username,
            name = u.str("name", "displayName", "display_name") ?: username,
            avatarUrl = u.str("avatarUrl", "avatar_url", "avatar"),
            online = u.bool("online", "isOnline", "is_online") ?: o.bool("online", "isOnline", "is_online"),
        )
    }

    fun people(body: String): List<MuzoPerson> = items(body).mapNotNull(::person)

    fun requests(body: String): List<MuzoFriendRequest> = items(body).mapNotNull { o ->
        val nested = o.obj("from", "sender", "requester", "user", "fromUser", "from_user")
        val person = if (nested != null) person(nested) else {
            val id = o.str("fromId", "from_id", "senderId", "sender_id", "userId", "user_id") ?: return@mapNotNull null
            person(JsonObject(o + ("id" to JsonPrimitive(id))))
        } ?: return@mapNotNull null
        MuzoFriendRequest(o.str("id", "requestId", "request_id") ?: person.id, person)
    }

    fun profile(body: String): MuzoProfile? {
        val root = parse(body) as? JsonObject ?: return null
        val p = root.obj("profile", "user") ?: root
        val username = p.str("username") ?: return null
        val counts = p.obj("counts") ?: JsonObject(emptyMap())
        val stats = p.obj("stats") ?: JsonObject(emptyMap())
        return MuzoProfile(
            id = p.str("id").orEmpty(),
            username = username,
            name = p.str("name") ?: username,
            avatarUrl = p.str("avatarUrl", "avatar_url", "avatar"),
            joinedAt = instant(p.str("joinedAt", "joined_at", "createdAt", "created_at")),
            followers = counts.int("followers"),
            following = counts.int("following"),
            playlistCount = counts.int("publicPlaylists", "playlists"),
            friends = counts.int("friends"),
            isFollowing = p.bool("isFollowing") == true,
            relationship = p.str("relationship") ?: "none",
            online = p.bool("online"),
            room = p.str("room", "roomCode", "room_code") ?: p.obj("room")?.str("code", "roomCode", "room_code", "id"),
            playlists = p.arr("playlists").mapNotNull { o ->
                MuzoPlaylistRef(o.str("id") ?: return@mapNotNull null, o.str("name").orEmpty(), o.str("cover"), o.int("song_count", "songCount"))
            },
            statsHidden = p.bool("statsHidden") == true,
            totalPlays = stats.int("totalPlays"),
            topSongs = stats.arr("topSongs").mapNotNull { o ->
                MuzoTopSong(o.str("videoId") ?: return@mapNotNull null, o.str("title").orEmpty(), o.str("artist").orEmpty(), o.str("thumbnail"), o.int("playCount"))
            },
            topArtists = stats.arr("topArtists").mapNotNull { o ->
                MuzoTopArtist(o.str("name") ?: return@mapNotNull null, o.str("thumbnail"), o.int("playCount"))
            },
        )
    }

    fun messages(body: String, myId: String?): List<MuzoMessage> =
        items(body).mapNotNull { message(it, myId) }.sortedBy { it.sentAt }

    fun message(o: JsonObject, myId: String?): MuzoMessage? {
        val type = o.str("type", "kind")?.lowercase().orEmpty()
        val sender = o.str("senderId", "sender_id", "fromId", "from_id", "userId", "user_id")
            ?: o.obj("sender", "from", "user")?.str("id")
            ?: o.str("from")
        val fromMe = o.bool("fromMe", "isMine", "mine") ?: (myId != null && sender == myId)
        val text = o.str("content", "text", "message", "body")
        val image = o.str("gif", "gifUrl", "gif_url", "imageUrl", "image_url", "image", "mediaUrl", "media_url")
            ?: if (type == "gif" || type == "image") o.str("url") ?: text else null
        val songObj = o.obj("song", "track", "metadata")
            ?: if (type == "song" || type == "track") text?.let { parse(it) as? JsonObject } else null
        val song = songObj?.let { s ->
            val videoId = s.str("videoId", "video_id", "id") ?: return@let null
            MuzoSharedSong(videoId, s.str("title", "name").orEmpty(), s.str("artist", "artists", "author").orEmpty(), s.str("thumbnail", "thumbnailUrl", "cover", "coverUrl"))
        }
        val shownText = text?.takeIf { song == null && it != image }
        if (shownText == null && image == null && song == null) return null
        return MuzoMessage(
            id = o.str("id", "_id", "messageId") ?: "${sender}-${o.str("createdAt", "created_at")}",
            fromMe = fromMe,
            text = shownText,
            imageUrl = image,
            song = song,
            sentAt = time(o.str("createdAt", "created_at", "sentAt", "sent_at", "timestamp", "time")),
        )
    }

    fun instant(value: String?): Instant? = value?.let { v ->
        v.toLongOrNull()?.let { n -> Instant.ofEpochMilli(if (n < 100_000_000_000L) n * 1000 else n) }
            ?: runCatching { Instant.parse(v) }.getOrNull()
            ?: runCatching { Instant.parse(v.replace(' ', 'T') + "Z") }.getOrNull()
    }

    private fun time(value: String?): Long = instant(value)?.toEpochMilli() ?: 0L
}

