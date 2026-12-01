package com.mochyy.mochymusic.ui.screens.muzo

import com.mochyy.mochymusic.muzo.MuzoMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class MuzoSocialRowsTest {

    private val utc: ZoneId = ZoneOffset.UTC

    private fun msg(id: String, at: Long) = MuzoMessage(id, false, id, null, null, at)

    @Test
    fun groupsMessagesUnderOneSeparatorPerDay() {
        val nov24 = LocalDate.of(2026, 11, 24).atStartOfDay(utc).toInstant().toEpochMilli()
        val rows = chatRows(
            listOf(msg("c", nov24 + 86_400_000L), msg("a", nov24 + 1_000), msg("b", nov24 + 2_000)),
            utc,
        )
        assertEquals(5, rows.size)
        assertEquals(ChatRow.Day(LocalDate.of(2026, 11, 24)), rows[0])
        assertEquals(listOf("a", "b"), rows.subList(1, 3).map { (it as ChatRow.Bubble).message.id })
        assertEquals(ChatRow.Day(LocalDate.of(2026, 11, 25)), rows[3])
    }

    @Test
    fun undatedMessagesGetNoSeparator() {
        val rows = chatRows(listOf(msg("x", 0)), utc)
        assertEquals(1, rows.size)
        assertTrue(rows[0] is ChatRow.Bubble)
    }

    @Test
    fun relationshipIsClassified() {
        assertEquals(MuzoRelationship.None, muzoRelationship("none"))
        assertEquals(MuzoRelationship.Friends, muzoRelationship("Friends"))
        assertEquals(MuzoRelationship.Friends, muzoRelationship("friend"))
        assertEquals(MuzoRelationship.Pending, muzoRelationship("pending_outgoing"))
        assertEquals(MuzoRelationship.Pending, muzoRelationship("request_sent"))
        assertEquals(MuzoRelationship.None, muzoRelationship(""))
    }

    @Test
    fun durationIsMinutesAndSeconds() {
        assertEquals("3:05", formatDuration(185))
        assertEquals("0:00", formatDuration(-4))
    }
}
