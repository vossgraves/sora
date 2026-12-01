package com.mochyy.mochymusic.ported.together

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ListenTogetherServersTest {

    private val dead = "wss://vivimusic-listen-together.onrender.com"

    @Test
    fun deadServerIsGone() {
        assertTrue(ListenTogetherServers.servers.none { "onrender" in it.url })
        assertEquals(listOf("Hugging Face Sync", "The Meowery"), ListenTogetherServers.servers.map { it.name })
    }

    @Test
    fun inviteHostFallsBackToHuggingFace() {
        assertEquals("devilmi-vivi-music-listen-together.hf.space", ListenTogetherServers.inviteHost(dead))
        assertEquals("devilmi-vivi-music-listen-together.hf.space", ListenTogetherServers.inviteHost("wss://metroserverx.meowery.eu/ws"))
    }

    @Test
    fun savedDeadUrlMigratesToDefault() {
        assertEquals(ListenTogetherServers.defaultServerUrl, ListenTogetherServers.migrateSavedUrl(dead))
        assertEquals(ListenTogetherServers.defaultServerUrl, ListenTogetherServers.migrateSavedUrl("$dead/"))
        assertEquals("wss://my.lan/ws", ListenTogetherServers.migrateSavedUrl("wss://my.lan/ws"))
        assertEquals("", ListenTogetherServers.migrateSavedUrl(""))
    }

    @Test
    fun oldInviteLinksStillOpen() {
        assertTrue(ListenTogetherServers.isInviteHost("vivimusic-listen-together.onrender.com"))
        assertTrue(ListenTogetherServers.isInviteHost("devilmi-vivi-music-listen-together.hf.space"))
        assertFalse(ListenTogetherServers.isInviteHost("metroserverx.meowery.eu"))
    }
}
