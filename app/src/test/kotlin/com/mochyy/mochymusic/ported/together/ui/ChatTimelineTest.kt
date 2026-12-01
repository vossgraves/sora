package com.mochyy.mochymusic.ported.together.ui

import com.mochyy.mochymusic.ported.together.ChatMessagePayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class ChatTimelineTest {

    private val zone = ZoneOffset.UTC
    private val base = LocalDate.of(2026, 11, 24).atTime(13, 45).toInstant(ZoneOffset.UTC).toEpochMilli()
    private val minute = 60_000L

    private fun msg(user: String, at: Long, text: String = "hi") =
        ChatMessagePayload(userId = user, username = user, message = text, timestamp = at)

    private fun List<ChatEntry>.msgs() = filterIsInstance<ChatEntry.Msg>()

    @Test
    fun emptyListIsEmpty() = assertEquals(emptyList<ChatEntry>(), chatTimeline(emptyList(), zone, -1))

    @Test
    fun sameSenderWithinFiveMinutesIsOneGroup() {
        val t = chatTimeline(listOf(msg("a", base), msg("a", base + 2 * minute), msg("a", base + 5 * minute)), zone, -1)
        assertTrue(t.first() is ChatEntry.Day)
        val m = t.msgs()
        assertEquals(listOf(true, false, false), m.map { it.firstInGroup })
        assertEquals(listOf(false, false, true), m.map { it.lastInGroup })
    }

    @Test
    fun sixMinuteGapSplitsTheGroup() {
        val m = chatTimeline(listOf(msg("a", base), msg("a", base + 6 * minute)), zone, -1).msgs()
        assertEquals(listOf(true, true), m.map { it.firstInGroup })
        assertEquals(listOf(true, true), m.map { it.lastInGroup })
    }

    @Test
    fun differentSenderSplitsTheGroup() {
        val m = chatTimeline(listOf(msg("a", base), msg("b", base + minute), msg("a", base + 2 * minute)), zone, -1).msgs()
        assertEquals(listOf(true, true, true), m.map { it.firstInGroup })
    }

    @Test
    fun dateChangeAddsADayAndSplitsTheGroup() {
        val lateNight = LocalDate.of(2026, 11, 24).atTime(23, 58).toInstant(ZoneOffset.UTC).toEpochMilli()
        val t = chatTimeline(listOf(msg("a", lateNight), msg("a", lateNight + 3 * minute)), zone, -1)
        assertEquals(
            listOf(ChatEntry.Day(LocalDate.of(2026, 11, 24), 0), t[1], ChatEntry.Day(LocalDate.of(2026, 11, 25), 1), t[3]),
            t,
        )
        assertEquals(listOf(true, true), t.msgs().map { it.firstInGroup })
    }

    @Test
    fun olderDividerSitsAfterTheLastRestoredMessageAndSplits() {
        val t = chatTimeline(listOf(msg("a", base), msg("a", base + minute), msg("a", base + 2 * minute)), zone, lastRestoredIndex = 1)
        assertEquals(ChatEntry.OlderDivider, t[3])
        assertEquals(listOf(true, false, true), t.msgs().map { it.firstInGroup })
        assertEquals(listOf(false, true, true), t.msgs().map { it.lastInGroup })
    }

    @Test
    fun inputOrderIsKept() {
        val input = listOf(msg("a", base, "1"), msg("b", base - minute, "2"), msg("a", base + minute, "3"))
        assertEquals(listOf("1", "2", "3"), chatTimeline(input, zone, -1).msgs().map { it.message.message })
        assertEquals(listOf(0, 1, 2), chatTimeline(input, zone, -1).msgs().map { it.index })
    }

    @Test
    fun indexOfMessageFindsTheTimelineRow() {
        val input = listOf(msg("a", base), msg("b", base + minute), msg("a", base + 2 * minute))
        val t = chatTimeline(input, zone, lastRestoredIndex = 0)
        assertEquals(3, t.indexOfMessage(input[1]))
        assertEquals(-1, t.indexOfMessage(msg("z", 1)))
    }

    @Test
    fun keysAreUnique() {
        val t = chatTimeline(listOf(msg("a", base), msg("b", base + minute)), zone, lastRestoredIndex = 0)
        assertEquals(t.size, t.map { it.key }.toSet().size)
    }

    @Test
    fun aDateSeenTwiceStillGetsUniqueKeys() {
        val nextDay = base + 24 * 60 * minute
        val t = chatTimeline(listOf(msg("a", base), msg("b", nextDay), msg("c", base + minute)), zone, -1)
        assertEquals(3, t.count { it is ChatEntry.Day })
        assertEquals(t.size, t.map { it.key }.toSet().size)
    }
}
