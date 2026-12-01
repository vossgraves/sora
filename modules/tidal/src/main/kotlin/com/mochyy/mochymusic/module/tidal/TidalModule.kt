/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * The Tidal source, ported from ArchiveTune's account path (tidal/TidalAccountManager.kt:
 * searchTrack and resolvePlaybackInfoOnce, plus the manifest half of TidalAudioProvider.kt).
 * Tokens come from your own field or are leased from ArchivePool; each is tried in turn,
 * a 401 moves on to the next. BTS manifests play directly; DASH-only tracks are reported.
 */

package com.mochyy.mochymusic.module.tidal

import com.mochyy.mochymusic.module.CatalogTrack
import com.mochyy.mochymusic.module.DiagnosticStep
import com.mochyy.mochymusic.module.FieldKind
import com.mochyy.mochymusic.module.HttpRequest
import com.mochyy.mochymusic.module.MatchedTrack
import com.mochyy.mochymusic.module.ModuleChoice
import com.mochyy.mochymusic.module.ModuleField
import com.mochyy.mochymusic.module.ModuleFields
import com.mochyy.mochymusic.module.ModuleHost
import com.mochyy.mochymusic.module.ModuleInfo
import com.mochyy.mochymusic.module.ResolveResult
import com.mochyy.mochymusic.module.SourceModule
import com.mochyy.mochymusic.module.SourceStream
import com.mochyy.mochymusic.module.StreamFormat
import com.mochyy.mochymusic.module.StreamOption
import com.mochyy.mochymusic.module.TrackMatcher
import com.mochyy.mochymusic.module.TrackQuery
import com.mochyy.mochymusic.module.pool.ArchivePoolClient
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull
import java.net.URLEncoder

internal data class TidalToken(val token: String, val countryCode: String, val label: String)

class TidalModule : SourceModule, ModuleFields {

    override val info = ModuleInfo(
        id = Id,
        name = "Tidal",
        version = "1.0",
        description = "Tidal's catalog in FLAC or AAC, through your own access token or an account leased from ArchivePool",
    )

    private lateinit var host: ModuleHost
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private var personalToken = ""
    private var poolKey = ""
    private var poolTokens: List<TidalToken>? = null
    private var poolTokensKey = ""
    private var poolRetryAt = 0L

    override val choices = listOf(
        ModuleChoice(
            id = ChoiceQuality,
            label = "Stream",
            options = listOf(
                StreamOption(QualityLossless, "Lossless", "FLAC 16-bit/44.1 kHz"),
                StreamOption(QualityHigh, "High", "AAC 320 kbps"),
            ),
        ),
    )

    override val fields = listOf(
        ModuleField(
            id = FieldToken,
            label = "Access token",
            kind = FieldKind.Text,
            hint = "eyJ…",
            description = "Your own Tidal access token. Leave empty to borrow an account from ArchivePool",
        ),
        ModuleField(
            id = FieldPoolKey,
            label = "ArchivePool key",
            kind = FieldKind.Text,
            hint = "atp_…",
            description = "Overrides the app's ArchivePool key for Tidal",
        ),
    )

    override fun attach(host: ModuleHost) {
        this.host = host
        personalToken = host.storage.get(FieldToken).orEmpty()
        poolKey = host.storage.get(FieldPoolKey).orEmpty()
    }

    override fun onFields(values: Map<String, String>) {
        personalToken = values[FieldToken].orEmpty().trim()
        poolKey = values[FieldPoolKey].orEmpty().trim()
        host.storage.set(FieldToken, personalToken)
        host.storage.set(FieldPoolKey, poolKey)
    }

    private fun effectivePoolKey(): String = poolKey.ifBlank { defaultPoolKey }.trim()

    private fun leasedTokens(): List<TidalToken> {
        val key = effectivePoolKey()
        if (key.isEmpty()) return emptyList()
        val now = System.currentTimeMillis()
        if (key == poolTokensKey) poolTokens?.let { cached -> if (cached.isNotEmpty() || now < poolRetryAt) return cached }
        val feed = ArchivePoolClient(http = host::http, apiKey = { key }).accounts()
        val leased = feed.tidal.map { TidalToken(it.token, it.countryCode?.takeIf(String::isNotBlank) ?: DefaultCountry, "ArchivePool") }
        poolTokens = leased
        poolTokensKey = key
        poolRetryAt = now + PoolRetryMs
        return leased
    }

    private fun tokens(): List<TidalToken> =
        listOfNotNull(personalToken.takeIf { it.isNotBlank() }?.let { TidalToken(it, DefaultCountry, "your token") }) + leasedTokens()

    private class Unauthorized : Exception()

    private fun get(url: String, token: TidalToken): com.mochyy.mochymusic.module.HttpResponse {
        val response = host.http(HttpRequest(url, headers = mapOf("Authorization" to "Bearer ${token.token}", "Accept" to "application/json")))
        if (response.code == 401) throw Unauthorized()
        return response
    }

    private fun search(query: TrackQuery, token: TidalToken): List<CatalogTrack> {
        val term = URLEncoder.encode("${query.title} ${query.artists.firstOrNull().orEmpty()}".trim(), "UTF-8")
        val response = get("$ApiBase/search/tracks?query=$term&limit=15&countryCode=${token.countryCode}", token)
        if (!response.ok) return emptyList()
        val items = runCatching { (json.parseToJsonElement(response.text) as JsonObject)["items"] as? JsonArray }.getOrNull() ?: return emptyList()
        return items.mapNotNull { element ->
            val item = element as? JsonObject ?: return@mapNotNull null
            val id = (item["id"] as? JsonPrimitive)?.longOrNull?.takeIf { it > 0 } ?: return@mapNotNull null
            val artists = (item["artists"] as? JsonArray)?.mapNotNull { ((it as? JsonObject)?.get("name") as? JsonPrimitive)?.contentOrNull }.orEmpty()
            CatalogTrack(
                id = id.toString(),
                title = (item["title"] as? JsonPrimitive)?.contentOrNull.orEmpty(),
                artist = artists.joinToString(", "),
                album = ((item["album"] as? JsonObject)?.get("title") as? JsonPrimitive)?.contentOrNull,
                durationMs = (item["duration"] as? JsonPrimitive)?.longOrNull?.times(1000),
                isrc = (item["isrc"] as? JsonPrimitive)?.contentOrNull,
            )
        }
    }

    private fun playback(trackId: String, quality: String, token: TidalToken): TidalPlayback? {
        val response = get("$ApiBase/tracks/$trackId/playbackinfopostpaywall?audioquality=$quality&playbackmode=STREAM&assetpresentation=FULL", token)
        if (!response.ok) return null
        return TidalManifests.parsePlaybackInfo(response.text)
    }

    private fun qualities(picks: Map<String, String>): List<String> =
        if (picks[ChoiceQuality] == QualityHigh) listOf(QualityHigh) else listOf(QualityLossless, QualityHigh)

    override suspend fun resolve(track: TrackQuery, picks: Map<String, String>): ResolveResult =
        diagnose(track, picks) {}

    override suspend fun diagnose(track: TrackQuery, picks: Map<String, String>, report: (DiagnosticStep) -> Unit): ResolveResult {
        val leased = runCatching { leasedTokens() }.getOrDefault(emptyList())
        when {
            personalToken.isNotBlank() -> report(DiagnosticStep("Account", true, "Your own token" + if (leased.isNotEmpty()) " + ${leased.size} from ArchivePool" else ""))
            effectivePoolKey().isEmpty() -> report(DiagnosticStep("Pool lease", false, "No token and no ArchivePool key"))
            leased.isEmpty() -> report(DiagnosticStep("Pool lease", false, "No live Tidal account in the pool"))
            else -> report(DiagnosticStep("Pool lease", true, "${leased.size} account(s) leased"))
        }
        val tokens = tokens()
        if (tokens.isEmpty()) return ResolveResult.Unavailable("No Tidal account: add a token or an ArchivePool key")
        var lastReason = "No account could stream this song"
        var sawDash = false
        for (token in tokens) {
            try {
                val candidates = search(track, token)
                report(DiagnosticStep("Token valid", true, "${token.label}: search answered (${candidates.size} results)"))
                val best = TrackMatcher.best(track, candidates)
                if (best == null || best.score < MinConfidence) {
                    report(DiagnosticStep("Track match", false, "No confident match for \"${track.title}\""))
                    return ResolveResult.NotFound("Tidal has no confident match")
                }
                report(DiagnosticStep("Track match", true, "${best.track.title} · ${best.track.artist} (${(best.score * 100).toInt()}%)"))
                for (quality in qualities(picks)) {
                    val info = playback(best.track.id, quality, token)
                    if (info == null) { lastReason = "playbackinfo failed at $quality"; continue }
                    if (info.preview) { lastReason = "Account only gets previews at $quality"; continue }
                    when (val manifest = info.manifest) {
                        is TidalManifest.Dash -> { sawDash = true; lastReason = "DASH-only track at $quality"; continue }
                        is TidalManifest.Unknown -> { lastReason = manifest.reason; continue }
                        is TidalManifest.Direct -> {
                            report(DiagnosticStep("Manifest type", true, "BTS ${manifest.mimeType} (${info.audioQuality ?: quality})"))
                            report(DiagnosticStep("Stream URL", true, manifest.url.substringBefore('?').takeLast(60)))
                            val probe = runCatching { host.http(HttpRequest(manifest.url, headers = mapOf("Range" to "bytes=0-15"))) }.getOrNull()
                            report(DiagnosticStep("First bytes", probe?.ok == true, probe?.let { "HTTP ${it.code}, ${it.body.size} bytes" } ?: "No answer"))
                            val matched = MatchedTrack(best.track.id, best.track.title, best.track.artist, best.track.album, best.track.durationMs, best.score)
                            return ResolveResult.Found(
                                SourceStream(
                                    url = manifest.url,
                                    format = StreamFormat.Progressive,
                                    sourceLabel = "Tidal",
                                    qualityLabel = info.audioQuality ?: quality,
                                    matched = matched,
                                    codec = TidalManifests.codecLabel(manifest),
                                    sampleRateHz = info.sampleRate,
                                ),
                            )
                        }
                    }
                }
            } catch (_: Unauthorized) {
                report(DiagnosticStep("Token valid", false, "${token.label}: rejected (401)"))
                lastReason = "Tidal rejected the token"
            } catch (e: Exception) {
                lastReason = e.message ?: e.javaClass.simpleName
            }
        }
        report(DiagnosticStep("Manifest type", false, if (sawDash) "DASH-only track (not played yet)" else lastReason))
        return ResolveResult.Unavailable(lastReason)
    }

    companion object {
        const val Id = "tidal"
        const val FieldToken = "token"
        const val FieldPoolKey = "pool_key"
        const val ChoiceQuality = "quality"
        const val QualityLossless = "LOSSLESS"
        const val QualityHigh = "HIGH"
        private const val ApiBase = "https://api.tidal.com/v1"
        private const val DefaultCountry = "US"
        private const val MinConfidence = 0.6f
        private const val PoolRetryMs = 5 * 60_000L

        @Volatile
        var defaultPoolKey: String = ""
    }
}
