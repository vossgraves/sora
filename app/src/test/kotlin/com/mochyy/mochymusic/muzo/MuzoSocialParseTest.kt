package com.mochyy.mochymusic.muzo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MuzoSocialParseTest {

    private fun fixture(name: String) = javaClass.classLoader!!.getResource("muzo/$name")!!.readText()

    @Test
    fun parsesRealProfile() {
        val p = MuzoSocialParse.profile(fixture("profile_shashwat.json"))!!
        assertEquals("Shashwat", p.username)
        assertEquals(listOf(0, 0, 2, 3), listOf(p.followers, p.following, p.playlistCount, p.friends))
        assertEquals(listOf("FINDS" to 6, "Phonk" to 30), p.playlists.map { it.name to it.songCount })
        assertEquals(1567, p.totalPlays)
        assertEquals("ufCaQrNCUC4", p.topSongs.single().videoId)
        assertEquals("Karan Aujla", p.topArtists.single().name)
        assertEquals("none", p.relationship)
        assertFalse(p.isFollowing)
        assertFalse(p.statsHidden)
        assertNull(p.online)
        assertNotNull(p.joinedAt)
        assertNull(p.room)
    }

    @Test
    fun parsesRoomCodeAsStringOrObject() {
        assertEquals("ABC123", MuzoSocialParse.profile("""{"profile":{"id":1,"username":"a","room":"ABC123"}}""")!!.room)
        assertEquals("XYZ", MuzoSocialParse.profile("""{"profile":{"id":1,"username":"a","room":{"code":"XYZ"}}}""")!!.room)
    }

    @Test
    fun peopleWrappedOrBare() {
        val wrapped = MuzoSocialParse.people("""{"friends":[{"id":7,"username":"a","avatar_url":"x","is_online":true}]}""")
        val bare = MuzoSocialParse.people("""[{"userId":"7","username":"a","avatar":"x"}]""")
        assertEquals("7", wrapped.single().id)
        assertEquals("x", wrapped.single().avatarUrl)
        assertEquals(true, wrapped.single().online)
        assertEquals("7", bare.single().id)
        assertEquals("x", bare.single().avatarUrl)
        assertEquals("a", bare.single().name)
    }

    @Test
    fun nestedUserIsUnwrapped() {
        val p = MuzoSocialParse.people("""{"data":[{"since":"x","user":{"id":9,"username":"b","name":"Bee","avatarUrl":"y"}}]}""").single()
        assertEquals("9", p.id)
        assertEquals("Bee", p.name)
        assertEquals("y", p.avatarUrl)
    }

    @Test
    fun requestsKeepRequestId() {
        val r = MuzoSocialParse.requests("""{"requests":[{"id":55,"from":{"id":9,"username":"b"}}]}""").single()
        assertEquals("55", r.id)
        assertEquals("9", r.person.id)
    }

    @Test
    fun messagesOfEachKind() {
        val body = """{"messages":[
            {"id":3,"senderId":1,"type":"song","song":{"videoId":"v1","title":"Self Aware","artist":"Temper City"},"createdAt":"2026-11-24T17:37:00Z"},
            {"id":1,"senderId":9,"type":"text","content":"Hi","createdAt":"2026-11-24T13:45:00Z"},
            {"id":2,"senderId":9,"type":"gif","url":"https://g/x.gif","createdAt":"2026-11-24T13:45:30Z"}
        ]}"""
        val m = MuzoSocialParse.messages(body, myId = "1")
        assertEquals(listOf("1", "2", "3"), m.map { it.id })
        assertEquals("Hi", m[0].text)
        assertFalse(m[0].fromMe)
        assertEquals("https://g/x.gif", m[1].imageUrl)
        assertNull(m[1].text)
        assertEquals("v1", m[2].song?.videoId)
        assertTrue(m[2].fromMe)
        assertNull(m[2].text)
    }

    @Test
    fun unknownTypeFallsBackToText() {
        val m = MuzoSocialParse.messages("""[{"id":1,"from":{"id":2},"type":"weird","text":"yo"}]""", "1").single()
        assertEquals("yo", m.text)
        assertFalse(m.fromMe)
    }

    @Test
    fun malformedJsonIsEmpty() {
        assertTrue(MuzoSocialParse.people("not json").isEmpty())
        assertTrue(MuzoSocialParse.messages("{", null).isEmpty())
        assertNull(MuzoSocialParse.profile("[]"))
    }
}
