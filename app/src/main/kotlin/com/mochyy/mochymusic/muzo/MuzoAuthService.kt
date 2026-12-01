// The Muzo back end's account routes (the auth reference: signup, login, me, password reset and
// the three-step deletion), all under one bearer token the app keeps in the data store. The
// reference gives no host on purpose — DEFAULT_BACKEND is the deployment this build ships with,
// and the login panel can point the app at another one.

package com.mochyy.mochymusic.muzo

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mochyy.mochymusic.utils.dataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

object MuzoAuthService {

    /** the deployment the account routes live under; the login panel can point the app at another one */
    const val DEFAULT_BACKEND = "https://muzo-api.kouzu.in"

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val JsonType = "application/json; charset=utf-8".toMediaType()

    // like MuzoService's client: these calls sit under a finger waiting on an answer
    internal val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .build()

    /** every route's two shapes: the data a 2xx carries, or the one sentence a failure is */
    sealed interface Answer<out T> {
        data class Ok<T>(val value: T) : Answer<T>
        data class Fail(val error: String, val code: Int = 0) : Answer<Nothing>
    }

    /** the account object the reference's User carries; premium is worded 1 on signup and false
     *  on the account object, so it stays a JsonElement until asked a yes/no question */
    @Serializable
    data class MuzoUser(
        val id: Long = 0,
        val username: String = "",
        val name: String? = null,
        val email: String? = null,
        val avatar: String? = null,
        val avatar_url: String? = null,
        val has_password: Boolean = true,
        val has_google: Boolean = false,
        val premium: JsonElement? = null,
        val premium_until: String? = null,
        val is_lifetime: Boolean = false,
        val referral_code: String? = null,
    ) {
        val isPremium: Boolean
            get() = (premium as? JsonPrimitive)?.content?.let { it.equals("true", ignoreCase = true) || it == "1" } == true
    }

    /** what login and signup answer: the session token plus the account it opens */
    @Serializable
    private data class AuthAnswer(val message: String? = null, val token: String? = null, val user: MuzoUser? = null)

    /** what /api/auth/me answers */
    @Serializable
    private data class MeAnswer(val user: MuzoUser? = null)

    /** what the delete-verify step answers: what the last step is about to throw away */
    @Serializable
    private data class DeleteVerifyAnswer(val dataSummary: DataSummary? = null) {
        @Serializable
        data class DataSummary(
            val username: String? = null,
            val email: String? = null,
            val playlistsCount: Int = 0,
            val historyCount: Int = 0,
            val favoritesCount: Int = 0,
            val followedCount: Int = 0,
        )
    }

    /** delete-verify's summary, for the confirmation the reference asks the client to show */
    data class MuzoDeleteSummary(
        val username: String,
        val playlistsCount: Int,
        val historyCount: Int,
        val favoritesCount: Int,
        val followedCount: Int,
    )

    @Serializable
    private data class ErrorAnswer(val error: String? = null)

    @Serializable
    private data class MessageAnswer(val message: String? = null)

    @Serializable
    private data class ValidAnswer(val valid: Boolean? = null, val email: String? = null, val error: String? = null)

    // ---- the routes ----

    /** POST /api/auth/login — email or username plus password, answered with a session */
    suspend fun login(backend: String, emailOrUsername: String, password: String): Answer<Pair<String, MuzoUser>> =
        call(backend, "POST", "/api/auth/login", buildJsonObject {
            put("email", emailOrUsername)
            put("password", password)
        }) { body ->
            val answer = json.decodeFromString<AuthAnswer>(body)
            val token = answer.token?.takeIf { it.isNotBlank() } ?: error("token missing")
            val user = answer.user ?: error("user missing")
            token to user
        }

    /** POST /api/auth/signup — a new email + password account, answered with its first session */
    suspend fun signup(
        backend: String,
        username: String,
        email: String,
        password: String,
        name: String?,
        referralCode: String?,
    ): Answer<Pair<String, MuzoUser>> = call(backend, "POST", "/api/auth/signup", buildJsonObject {
        put("username", username)
        put("email", email)
        put("password", password)
        name?.takeIf { it.isNotBlank() }?.let { put("name", it) }
        referralCode?.takeIf { it.isNotBlank() }?.let { put("referral_code", it) }
    }) { body ->
        val answer = json.decodeFromString<AuthAnswer>(body)
        val token = answer.token?.takeIf { it.isNotBlank() } ?: error("token missing")
        val user = answer.user ?: error("user missing")
        token to user
    }

    /** GET /api/auth/me — the signed-in account; 404 means the account is gone, the session should be dropped */
    suspend fun me(backend: String, token: String): Answer<MuzoUser> =
        call(backend, "GET", "/api/auth/me", token = token) { body ->
            json.decodeFromString<MeAnswer>(body).user ?: error("user missing")
        }

    /** POST /api/auth/forgot-password — emails a reset link; only the newest token per email counts */
    suspend fun forgotPassword(backend: String, email: String): Answer<String> =
        call(backend, "POST", "/api/auth/forgot-password", buildJsonObject { put("email", email) }) { body ->
            json.decodeFromString<MessageAnswer>(body).message ?: ""
        }

    /** GET /api/auth/verify-reset-token — asks a token before the new-password form */
    suspend fun verifyResetToken(backend: String, resetToken: String): Answer<String> =
        call(backend, "GET", "/api/auth/verify-reset-token?token=${MuzoService.encode(resetToken)}") { body ->
            json.decodeFromString<ValidAnswer>(body).email ?: ""
        }

    /** POST /api/auth/reset-password — sets the new password with the emailed token, single use */
    suspend fun resetPassword(backend: String, resetToken: String, password: String): Answer<String> =
        call(backend, "POST", "/api/auth/reset-password", buildJsonObject {
            put("token", resetToken)
            put("password", password)
        }) { body -> json.decodeFromString<MessageAnswer>(body).message ?: "" }

    /** POST /api/user/change-password — newPassword needs 6 characters; currentPassword only when the account has one */
    suspend fun changePassword(
        backend: String,
        token: String,
        currentPassword: String?,
        newPassword: String,
    ): Answer<String> = call(backend, "POST", "/api/user/change-password", buildJsonObject {
        currentPassword?.takeIf { it.isNotBlank() }?.let { put("currentPassword", it) }
        put("newPassword", newPassword)
    }, token = token) { body -> json.decodeFromString<MessageAnswer>(body).message ?: "" }

    /** POST /api/auth/delete-request — checks the credentials and emails a 6-digit code (10 minutes) */
    suspend fun deleteRequest(backend: String, email: String, password: String): Answer<String> =
        call(backend, "POST", "/api/auth/delete-request", buildJsonObject {
            put("email", email)
            put("password", password)
        }) { body -> json.decodeFromString<MessageAnswer>(body).message ?: "" }

    /** POST /api/auth/delete-verify — checks the code and answers what the last step would delete */
    suspend fun deleteVerify(backend: String, email: String, password: String, otp: String): Answer<MuzoDeleteSummary> =
        call(backend, "POST", "/api/auth/delete-verify", buildJsonObject {
            put("email", email)
            put("password", password)
            put("otp", otp)
        }) { body ->
            val summary = json.decodeFromString<DeleteVerifyAnswer>(body).dataSummary ?: error("summary missing")
            MuzoDeleteSummary(
                username = summary.username.orEmpty(),
                playlistsCount = summary.playlistsCount,
                historyCount = summary.historyCount,
                favoritesCount = summary.favoritesCount,
                followedCount = summary.followedCount,
            )
        }

    /** POST /api/auth/delete-confirm — deletes the account and everything it owns, for good */
    suspend fun deleteConfirm(backend: String, email: String, otp: String): Answer<String> =
        call(backend, "POST", "/api/auth/delete-confirm", buildJsonObject {
            put("email", email)
            put("otp", otp)
        }) { body -> json.decodeFromString<MessageAnswer>(body).message ?: "" }

    // ---- the wire ----

    private class Raw(val code: Int, val body: String?)

    private fun url(backend: String, path: String): String {
        val base = backend.trim().trimEnd('/').ifBlank { DEFAULT_BACKEND }
        return "$base$path"
    }

    private suspend fun request(
        backend: String,
        method: String,
        path: String,
        body: JsonObject? = null,
        token: String? = null,
    ): Raw = withContext(Dispatchers.IO) {
        runCatching {
            val builder = Request.Builder()
                .url(url(backend, path))
                .header("Accept", "application/json")
            token?.takeIf { it.isNotBlank() }?.let { builder.header("Authorization", "Bearer $it") }
            body?.let { builder.method(method, it.toString().toRequestBody(JsonType)) }
                ?: builder.method(method, null)
            client.newCall(builder.build()).execute().use { r ->
                Raw(r.code, r.body?.string()?.takeIf { it.isNotBlank() })
            }
        }.getOrElse { Raw(0, null) }
    }

    /** the one error sentence a refused answer carries, when it says nothing better */
    private fun errorOf(raw: Raw): String =
        raw.body?.let { runCatching { json.decodeFromString<ErrorAnswer>(it).error }.getOrNull() }
            ?.takeIf { it.isNotBlank() }
            ?: when (raw.code) {
                0 -> "Unreachable"
                503 -> "Service is starting, please try again in a moment"
                else -> "HTTP ${raw.code}"
            }

    private suspend fun <T> call(
        backend: String,
        method: String,
        path: String,
        body: JsonObject? = null,
        token: String? = null,
        ok: (String) -> T,
    ): Answer<T> {
        val raw = request(backend, method, path, body, token)
        if (raw.code !in 200..299) return Answer.Fail(errorOf(raw), raw.code)
        val parsed = runCatching { ok(raw.body.orEmpty()) }
            .getOrElse { return Answer.Fail("Unexpected answer", raw.code) }
        return Answer.Ok(parsed)
    }
}

// ---- where the session lives; sora's data store seals its secrets on disk ----

val MuzoAuthToken = stringPreferencesKey("muzoAuthToken")
val MuzoAuthUser = stringPreferencesKey("muzoAuthUser")
val MuzoBackendUrl = stringPreferencesKey("muzoBackendUrl")

/** the deployment the account routes are asked of, defaulting to the one this build ships with */
suspend fun muzoBackendUrl(context: Context): String = withContext(Dispatchers.IO) {
    runCatching { context.dataStore.data.first()[MuzoBackendUrl] }
        .getOrNull()?.trim()?.takeIf { it.isNotBlank() }
        ?: MuzoAuthService.DEFAULT_BACKEND
}

/** saves (or, blank/default, forgets) the deployment override */
suspend fun setMuzoBackendUrl(context: Context, url: String) = withContext(Dispatchers.IO) {
    context.dataStore.edit { prefs ->
        val v = url.trim().trimEnd('/')
        if (v.isBlank() || v == MuzoAuthService.DEFAULT_BACKEND) prefs.remove(MuzoBackendUrl) else prefs[MuzoBackendUrl] = v
    }
}

/** the stored session token, or null while the Muzo account is signed out */
suspend fun muzoSessionToken(context: Context): String? = withContext(Dispatchers.IO) {
    runCatching { context.dataStore.data.first()[MuzoAuthToken] }.getOrNull()?.takeIf { it.isNotBlank() }
}

/** the account as it was last seen, so the panel can open without waiting on the network */
suspend fun muzoCachedUser(context: Context): MuzoAuthService.MuzoUser? = withContext(Dispatchers.IO) {
    runCatching {
        context.dataStore.data.first()[MuzoAuthUser]?.let { Json { ignoreUnknownKeys = true }.decodeFromString<MuzoAuthService.MuzoUser>(it) }
    }.getOrNull()
}

/** keeps the session together with the account it opens */
suspend fun saveMuzoSession(context: Context, token: String, user: MuzoAuthService.MuzoUser) = withContext(Dispatchers.IO) {
    context.dataStore.edit { prefs ->
        prefs[MuzoAuthToken] = token
        prefs[MuzoAuthUser] = Json { ignoreUnknownKeys = true }.encodeToString(MuzoAuthService.MuzoUser.serializer(), user)
    }
}

/** refreshes the cached account after a /me round trip */
suspend fun saveMuzoUser(context: Context, user: MuzoAuthService.MuzoUser) = withContext(Dispatchers.IO) {
    context.dataStore.edit { prefs ->
        prefs[MuzoAuthUser] = Json { ignoreUnknownKeys = true }.encodeToString(MuzoAuthService.MuzoUser.serializer(), user)
    }
}

/** signs out: the token and the cached account go, nothing else is touched */
suspend fun clearMuzoSession(context: Context) = withContext(Dispatchers.IO) {
    context.dataStore.edit { prefs ->
        prefs.remove(MuzoAuthToken)
        prefs.remove(MuzoAuthUser)
    }
}
