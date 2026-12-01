/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.mochyy.mochymusic.module.pool

import com.mochyy.mochymusic.module.HttpRequest
import com.mochyy.mochymusic.module.HttpResponse
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull

data class PoolCategory(val service: String, val kind: String, val total: Int, val alive: Int, val health: String)

data class QobuzPoolAccount(val id: String, val token: String, val appId: String, val appSecret: String)

data class TidalPoolAccount(val id: String, val token: String, val countryCode: String?)

data class PoolInstances(val code: Int, val urls: List<String> = emptyList(), val undecryptable: Int = 0)

data class PoolFeed(
    val code: Int,
    val qobuz: List<QobuzPoolAccount> = emptyList(),
    val tidal: List<TidalPoolAccount> = emptyList(),
    val undecryptable: Int = 0,
)

class ArchivePoolClient(
    private val http: (HttpRequest) -> HttpResponse,
    private val apiKey: () -> String,
    val baseUrl: String = DefaultBaseUrl,
) {
    fun status(): List<PoolCategory>? {
        val response = runCatching { http(HttpRequest("$baseUrl/api/status")) }.getOrNull() ?: return null
        return if (response.ok) parseStatus(response.text) else null
    }

    fun accounts(): PoolFeed {
        val key = apiKey().trim()
        if (key.isEmpty()) return PoolFeed(code = 0)
        val headers = mapOf("Authorization" to "Bearer $key", "X-Pool-Client" to "v2")
        var response = runCatching { http(HttpRequest("$baseUrl/api/accounts", headers = headers)) }.getOrNull()
            ?: return PoolFeed(code = -1)
        if (response.code == 404) {
            response = runCatching { http(HttpRequest("$baseUrl/api/sources", headers = headers)) }.getOrNull()
                ?: return PoolFeed(code = 404)
            if (response.code == 404) return PoolFeed(code = 404)
        }
        if (!response.ok) return PoolFeed(code = response.code)
        return parseFeed(response.text, key).copy(code = response.code)
    }

    fun instances(service: String): PoolInstances {
        val key = apiKey().trim()
        if (key.isEmpty()) return PoolInstances(code = 0)
        val headers = mapOf("Authorization" to "Bearer $key", "X-Pool-Client" to "v2")
        val listed = runCatching { http(HttpRequest("$baseUrl/api/instances/$service", headers = headers)) }.getOrNull()
            ?: return PoolInstances(code = -1)
        if (!listed.ok && listed.code != 404) return PoolInstances(code = listed.code)
        val fromInstances = if (listed.ok) parseInstances(listed.text, null, key) else PoolInstances(code = 404)
        val sources = runCatching { http(HttpRequest("$baseUrl/api/sources?service=$service", headers = headers)) }.getOrNull()
        val fromApis = if (sources != null && sources.ok) parseInstances(sources.text, service, key) else PoolInstances(code = sources?.code ?: -1)
        val urls = (fromInstances.urls + fromApis.urls).distinct()
        val code = if (listed.ok || sources?.ok == true) 200 else listed.code
        return PoolInstances(code = code, urls = urls, undecryptable = fromInstances.undecryptable + fromApis.undecryptable)
    }

    companion object {
        const val DefaultBaseUrl = "https://archivepool.natune.workers.dev"
        private val json = Json { ignoreUnknownKeys = true; isLenient = true }

        fun parseStatus(body: String): List<PoolCategory>? = runCatching {
            val root = json.parseToJsonElement(body) as JsonObject
            (root["categories"] as? JsonArray).orEmpty().mapNotNull { e ->
                val o = e as? JsonObject ?: return@mapNotNull null
                PoolCategory(
                    service = o.str("service") ?: return@mapNotNull null,
                    kind = o.str("kind").orEmpty(),
                    total = o.int("total"),
                    alive = o.int("alive"),
                    health = o.str("health") ?: "unknown",
                )
            }
        }.getOrNull()

        fun parseFeed(body: String, readKey: String): PoolFeed = runCatching {
            val root = json.parseToJsonElement(body) as JsonObject
            val secret = PoolCrypto.deriveClientKey(readKey)
            var dropped = 0
            fun field(o: JsonObject, name: String): String? {
                val raw = o.str(name) ?: return null
                val value = PoolCrypto.maybeDecryptWith(raw, secret)
                if (value == null) dropped++
                return value?.takeIf { it.isNotBlank() }
            }
            fun list(service: String): List<JsonObject> {
                val node = root[service]
                val arr = (node as? JsonObject)?.get("accounts") as? JsonArray ?: node as? JsonArray
                return arr.orEmpty().mapNotNull { it as? JsonObject }
            }
            val qobuz = list("qobuz").mapNotNull { o ->
                QobuzPoolAccount(o.str("id").orEmpty(), field(o, "token") ?: return@mapNotNull null,
                    field(o, "appId") ?: return@mapNotNull null, field(o, "appSecret") ?: return@mapNotNull null)
            }
            val tidal = list("tidal").mapNotNull { o ->
                TidalPoolAccount(o.str("id").orEmpty(), field(o, "token") ?: return@mapNotNull null, field(o, "countryCode"))
            }
            PoolFeed(code = 200, qobuz = qobuz, tidal = tidal, undecryptable = dropped)
        }.getOrElse { PoolFeed(code = 200, undecryptable = -1) }

        fun parseInstances(body: String, service: String?, readKey: String): PoolInstances = runCatching {
            val root = json.parseToJsonElement(body) as JsonObject
            val scope = if (service == null) root else root[service] as? JsonObject ?: return PoolInstances(code = 200)
            val secret = PoolCrypto.deriveClientKey(readKey)
            var dropped = 0
            val urls = mutableListOf<String>()
            fun take(raw: String?) {
                if (raw.isNullOrBlank()) return
                val value = PoolCrypto.maybeDecryptWith(raw, secret)
                if (value == null) { dropped++; return }
                normalizeBaseUrl(value)?.let(urls::add)
            }
            for (name in listOf("streaming", "instances", "api", "apis")) {
                (scope[name] as? JsonArray).orEmpty().forEach { item ->
                    when (item) {
                        is JsonPrimitive -> take(item.contentOrNull)
                        is JsonObject -> take(item.str("url") ?: item.str("baseUrl") ?: item.str("host"))
                        else -> Unit
                    }
                }
            }
            PoolInstances(code = 200, urls = urls.distinct(), undecryptable = dropped)
        }.getOrElse { PoolInstances(code = 200, undecryptable = -1) }

        fun normalizeBaseUrl(raw: String): String? {
            val trimmed = raw.trim().trimEnd('/')
            if (trimmed.isEmpty()) return null
            val withScheme = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else "https://$trimmed"
            val host = withScheme.substringAfter("://").substringBefore('/').substringBefore(':')
            return if (host.contains('.') && host.none { it.isWhitespace() }) withScheme else null
        }

        private fun JsonObject.str(name: String): String? = (this[name] as? JsonPrimitive)?.contentOrNull
        private fun JsonObject.int(name: String): Int = (this[name] as? JsonPrimitive)?.intOrNull ?: 0
    }
}
