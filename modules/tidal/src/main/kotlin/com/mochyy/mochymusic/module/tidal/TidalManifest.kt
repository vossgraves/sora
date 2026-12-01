/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * The manifest half of ArchiveTune's tidal/TidalAudioProvider.kt (parseManifestText): a
 * playbackinfo answer carries a base64 manifest that is either Tidal's BTS JSON (direct URLs)
 * or a DASH MPD. sora plays the BTS kind straight; DASH tracks are reported, not guessed at.
 */

package com.mochyy.mochymusic.module.tidal

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import java.util.Base64

sealed interface TidalManifest {
    data class Direct(val url: String, val mimeType: String, val codecs: String) : TidalManifest
    data object Dash : TidalManifest
    data class Unknown(val reason: String) : TidalManifest
}

data class TidalPlayback(
    val manifest: TidalManifest,
    val audioQuality: String?,
    val preview: Boolean,
    val sampleRate: Int?,
    val bitDepth: Int?,
)

object TidalManifests {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun decode(manifestB64: String): String =
        runCatching { String(Base64.getMimeDecoder().decode(manifestB64.trim()), Charsets.UTF_8).trim() }.getOrDefault("")

    fun parseText(text: String, declaredMimeType: String? = null): TidalManifest {
        val clean = text.trim()
        if (clean.isEmpty()) return TidalManifest.Unknown("empty manifest")
        if (clean.startsWith("{")) {
            val root = runCatching { json.parseToJsonElement(clean) as? JsonObject }.getOrNull()
                ?: return TidalManifest.Unknown("manifest JSON did not parse")
            val url = (root["urls"] as? JsonArray)?.firstOrNull()?.let { (it as? JsonPrimitive)?.contentOrNull }
                ?.takeIf { it.isNotBlank() }
                ?: return TidalManifest.Unknown("manifest had no URLs")
            val mime = (root["mimeType"] as? JsonPrimitive)?.contentOrNull ?: declaredMimeType ?: "audio/flac"
            val codecs = (root["codecs"] as? JsonPrimitive)?.contentOrNull
                ?: if (mime.contains("flac", ignoreCase = true)) "flac" else "mp4a.40.2"
            return TidalManifest.Direct(url, mime, codecs)
        }
        if (clean.contains("<MPD", ignoreCase = true)) return TidalManifest.Dash
        return TidalManifest.Unknown("manifest format not recognised")
    }

    fun parsePlaybackInfo(body: String): TidalPlayback? {
        val root = runCatching { json.parseToJsonElement(body) as? JsonObject }.getOrNull() ?: return null
        fun str(key: String) = (root[key] as? JsonPrimitive)?.contentOrNull
        val manifestB64 = str("manifest") ?: return null
        val preview = str("assetPresentation").equals("PREVIEW", ignoreCase = true)
        return TidalPlayback(
            manifest = parseText(decode(manifestB64), str("manifestMimeType")),
            audioQuality = str("audioQuality"),
            preview = preview,
            sampleRate = (root["sampleRate"] as? JsonPrimitive)?.intOrNull,
            bitDepth = (root["bitDepth"] as? JsonPrimitive)?.intOrNull,
        )
    }

    fun codecLabel(manifest: TidalManifest.Direct): String =
        if (manifest.codecs.contains("flac", ignoreCase = true) || manifest.mimeType.contains("flac", ignoreCase = true)) "FLAC" else "AAC"
}
