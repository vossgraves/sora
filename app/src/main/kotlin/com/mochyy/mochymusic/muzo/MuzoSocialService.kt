package com.mochyy.mochymusic.muzo

import android.content.Context
import com.mochyy.mochymusic.muzo.MuzoAuthService.Answer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

object MuzoSocialService {

    private val JsonType = "application/json; charset=utf-8".toMediaType()
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private class Raw(val code: Int, val body: String?)

    private suspend fun request(context: Context, method: String, path: String, body: JsonObject?): Raw =
        withContext(Dispatchers.IO) {
            runCatching {
                val base = muzoBackendUrl(context).trim().trimEnd('/')
                val builder = Request.Builder().url("$base$path").header("Accept", "application/json")
                MuzoSession.token(context)?.let { builder.header("Authorization", "Bearer $it") }
                val requestBody = body?.toString()?.toRequestBody(JsonType)
                    ?: if (method == "POST") "{}".toRequestBody(JsonType) else null
                builder.method(method, requestBody)
                MuzoAuthService.client.newCall(builder.build()).execute().use { r ->
                    Raw(r.code, r.body.string().takeIf { it.isNotBlank() })
                }
            }.getOrElse { Raw(0, null) }
        }

    private suspend fun <T> call(
        context: Context,
        method: String,
        path: String,
        body: JsonObject? = null,
        ok: (String) -> T,
    ): Answer<T> {
        val raw = request(context, method, path, body)
        if (raw.code !in 200..299) {
            val error = raw.body?.let { runCatching { (json.parseToJsonElement(it) as? JsonObject)?.get("error") as? JsonPrimitive }.getOrNull()?.contentOrNull }
                ?: if (raw.code == 0) "Unreachable" else "HTTP ${raw.code}"
            return Answer.Fail(error, raw.code)
        }
        return runCatching { Answer.Ok(ok(raw.body.orEmpty())) }.getOrElse { Answer.Fail("Unexpected answer", raw.code) }
    }

    private fun enc(value: String) = MuzoService.encode(value)

    internal suspend fun get(context: Context, path: String): Answer<String> = call(context, "GET", path) { it }

    suspend fun profile(context: Context, username: String): Answer<MuzoProfile> =
        call(context, "GET", "/api/users/${enc(username)}/profile") { MuzoSocialParse.profile(it) ?: error("no profile") }

    suspend fun searchUsers(context: Context, query: String): Answer<List<MuzoPerson>> =
        call(context, "GET", "/api/users/search?q=${enc(query)}") { MuzoSocialParse.people(it) }

    suspend fun friends(context: Context): Answer<List<MuzoPerson>> =
        call(context, "GET", "/api/friends") { MuzoSocialParse.people(it) }

    suspend fun friendRequests(context: Context): Answer<List<MuzoFriendRequest>> =
        call(context, "GET", "/api/friends/requests") { MuzoSocialParse.requests(it) }

    suspend fun sendFriendRequest(context: Context, userId: String, username: String): Answer<Unit> =
        call(context, "POST", "/api/friends/requests", buildJsonObject {
            userId.toLongOrNull()?.let { put("userId", it) } ?: put("userId", userId)
            put("username", username)
        }) {}

    suspend fun acceptRequest(context: Context, requestId: String): Answer<Unit> =
        call(context, "POST", "/api/friends/requests/${enc(requestId)}/accept") {}

    suspend fun declineRequest(context: Context, requestId: String): Answer<Unit> =
        call(context, "POST", "/api/friends/requests/${enc(requestId)}/decline") {}

    suspend fun removeFriend(context: Context, userId: String): Answer<Unit> =
        call(context, "DELETE", "/api/friends/${enc(userId)}") {}

    suspend fun follow(context: Context, userId: String): Answer<Unit> =
        call(context, "POST", "/api/users/${enc(userId)}/follow") {}

    suspend fun unfollow(context: Context, userId: String): Answer<Unit> =
        call(context, "DELETE", "/api/users/${enc(userId)}/follow") {}

    suspend fun thread(context: Context, userId: String): Answer<List<MuzoMessage>> {
        val me = muzoCachedUser(context)?.id?.takeIf { it != 0L }?.toString()
        return call(context, "GET", "/api/messages/${enc(userId)}") { MuzoSocialParse.messages(it, me) }
    }

    suspend fun sendText(context: Context, userId: String, text: String): Answer<Unit> =
        call(context, "POST", "/api/messages/${enc(userId)}", buildJsonObject {
            put("content", text)
            put("text", text)
            put("type", "text")
        }) {}

    suspend fun sendSong(context: Context, userId: String, song: MuzoSharedSong): Answer<Unit> =
        call(context, "POST", "/api/messages/${enc(userId)}", buildJsonObject {
            put("content", song.title)
            put("type", "song")
            putJsonObject("song") {
                put("videoId", song.videoId)
                put("title", song.title)
                put("artist", song.artist)
                song.thumbnail?.let { put("thumbnail", it) }
            }
        }) {}

    suspend fun markRead(context: Context, userId: String): Answer<Unit> =
        call(context, "POST", "/api/messages/${enc(userId)}/read") {}
}
