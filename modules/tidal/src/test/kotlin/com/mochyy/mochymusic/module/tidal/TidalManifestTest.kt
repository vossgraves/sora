package com.mochyy.mochymusic.module.tidal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class TidalManifestTest {

    private fun b64(text: String) = Base64.getEncoder().encodeToString(text.toByteArray())

    @Test
    fun btsJsonIsADirectStream() {
        val m = TidalManifests.parseText("""{"mimeType":"audio/flac","codecs":"flac","urls":["https://sp-pr-cf.audio.tidal.com/a.flac?token=x"]}""")
        assertTrue(m is TidalManifest.Direct)
        m as TidalManifest.Direct
        assertEquals("https://sp-pr-cf.audio.tidal.com/a.flac?token=x", m.url)
        assertEquals("FLAC", TidalManifests.codecLabel(m))
    }

    @Test
    fun aacBtsIsLabelledAac() {
        val m = TidalManifests.parseText("""{"mimeType":"audio/mp4","urls":["https://x/a.m4a"]}""") as TidalManifest.Direct
        assertEquals("mp4a.40.2", m.codecs)
        assertEquals("AAC", TidalManifests.codecLabel(m))
    }

    @Test
    fun mpdIsDash() {
        assertEquals(TidalManifest.Dash, TidalManifests.parseText("<?xml version=\"1.0\"?><MPD xmlns=\"urn:mpeg:dash:schema:mpd:2011\"></MPD>"))
    }

    @Test
    fun brokenManifestsSayWhy() {
        assertTrue(TidalManifests.parseText("") is TidalManifest.Unknown)
        assertTrue(TidalManifests.parseText("""{"mimeType":"audio/flac"}""") is TidalManifest.Unknown)
        assertTrue(TidalManifests.parseText("garbage") is TidalManifest.Unknown)
    }

    @Test
    fun playbackInfoDecodesTheBase64ManifestAndPreviewFlag() {
        val body = """{"trackId":1,"assetPresentation":"FULL","audioQuality":"LOSSLESS","manifestMimeType":"application/vnd.tidal.bts",
            "manifest":"${b64("""{"mimeType":"audio/flac","codecs":"flac","urls":["https://x/a.flac"]}""")}","sampleRate":44100,"bitDepth":16}"""
        val info = TidalManifests.parsePlaybackInfo(body)!!
        assertEquals("LOSSLESS", info.audioQuality)
        assertEquals(false, info.preview)
        assertEquals(44100, info.sampleRate)
        assertTrue(info.manifest is TidalManifest.Direct)

        val preview = TidalManifests.parsePlaybackInfo("""{"assetPresentation":"PREVIEW","manifest":"${b64("<MPD/>")}"}""")!!
        assertTrue(preview.preview)
        assertEquals(TidalManifest.Dash, preview.manifest)
    }
}
