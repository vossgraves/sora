package com.mochyy.mochymusic.muzo

import com.mochyy.mochymusic.importer.ImportSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MuzoRestoreParseTest {

    private val fixture = javaClass.getResource("/muzo/playlist_public.json")!!.readText()

    private val song = """{"videoId":"6KjVYeQ9SRw","title":"Dracula (feat. JENNIE)","channelName":"Tame Impala","thumbnail":"t","duration":203,"albumName":"Dracula (Remix)","added_at":"2026-11-20T06:48:33.009Z"}"""

    @Test
    fun publicPlaylistMapsSongsAndDropsBadIds() {
        val p = MuzoRestoreParse.publicPlaylist(fixture)!!
        assertEquals("FINDS", p.name)
        assertEquals("QtJ93NGZ", p.shareCode)
        assertEquals(2, p.songs!!.size)
        val first = p.songs!!.first()
        assertEquals("-X_adObg5-E", first.videoId)
        assertEquals("Dhahab Aswad", first.artist)
        assertEquals(118_000L, first.durationMs)
    }

    @Test
    fun playlistsBareArrayAndWrapped() {
        val bare = MuzoRestoreParse.playlists("""[{"id":7,"name":"A","cover":"c","songs":[$song]}]""")
        val wrapped = MuzoRestoreParse.playlists("""{"playlists":[{"id":7,"name":"A","share_code":"x"}]}""")
        assertEquals(1, bare.single().songs!!.size)
        assertEquals("7", bare.single().id)
        assertNull(wrapped.single().songs)
        assertEquals("x", wrapped.single().shareCode)
    }

    @Test
    fun songFields() {
        val t = MuzoRestoreParse.favorites("[$song]").single()
        assertEquals("Tame Impala", t.artist)
        assertEquals("Dracula (Remix)", t.album)
        assertEquals(203_000L, t.durationMs)
        assertEquals("t", t.thumbnailUrl)
        assertTrue(t.addedAtMs!! > 0)
    }

    @Test
    fun favoritesEitherWrapper() {
        assertEquals(1, MuzoRestoreParse.favorites("""{"favorites":[$song]}""").size)
        assertEquals(1, MuzoRestoreParse.favorites("""{"songs":[$song, {"videoId":"short","title":"x"}]}""").size)
    }

    @Test
    fun followedArtistsKeepOnlyYouTubeIds() {
        val a = MuzoRestoreParse.followedArtists("""[{"artistId":"UCabc","name":"Tame Impala"},{"id":"42","name":"Local"},{"artist":{"browseId":"UCdef","artistName":"Oliver Tree"}}]""")
        assertEquals(listOf("UCabc", "UCdef"), a.map { it.id })
        assertEquals("Oliver Tree", a[1].name)
    }

    @Test
    fun toParsedImportSetsProviderCoversOriginsAndSuffix() {
        val list = MuzoRestoreParse.playlists("""[{"id":1,"name":"Mix","cover":"c1","songs":[$song]},{"id":2,"name":"Mix","songs":[$song]}]""")
        val parsed = MuzoRestoreParse.toParsedImport(list, MuzoRestoreParse.favorites("[$song]"))
        assertEquals(ImportSource.MUZO, parsed.provider)
        assertEquals(setOf("Mix", "Mix (2)"), parsed.playlists.keys)
        assertEquals("c1", parsed.playlistCovers["Mix"])
        assertEquals("2", parsed.playlistOrigins["Mix (2)"]!!.remoteId)
        assertEquals(1, parsed.likedSongs.size)
        assertEquals(3, parsed.totalSongs)
    }

    @Test
    fun freshSignIn() {
        assertFalse(MuzoRestoreParse.isFreshSignIn(null, "tok", firstEmission = true))
        assertTrue(MuzoRestoreParse.isFreshSignIn(null, "tok", firstEmission = false))
        assertFalse(MuzoRestoreParse.isFreshSignIn("tok", "tok", firstEmission = false))
        assertFalse(MuzoRestoreParse.isFreshSignIn("tok", null, firstEmission = false))
        assertTrue(MuzoRestoreParse.isFreshSignIn("a", "b", firstEmission = false))
    }

    @Test
    fun malformedIsEmpty() {
        assertTrue(MuzoRestoreParse.playlists("nope{").isEmpty())
        assertTrue(MuzoRestoreParse.favorites("").isEmpty())
        assertTrue(MuzoRestoreParse.followedArtists("{\"x\":1}").isEmpty())
        assertNull(MuzoRestoreParse.publicPlaylist("[]"))
    }
}
