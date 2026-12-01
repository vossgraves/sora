package com.mochyy.mochymusic.ported.together.ui

import com.mochyy.mochymusic.ported.together.ChatMessagePayload
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal sealed interface ChatEntry {
    val key: String

    data class Day(val date: LocalDate, val firstIndex: Int) : ChatEntry {
        override val key: String get() = "d$date@$firstIndex"
    }

    data class Msg(
        val message: ChatMessagePayload,
        val index: Int,
        val firstInGroup: Boolean,
        val lastInGroup: Boolean,
    ) : ChatEntry {
        override val key: String get() = chatMessageKey(message)
    }

    data object OlderDivider : ChatEntry {
        override val key: String get() = "older_messages_divider"
    }
}

internal fun chatMessageKey(message: ChatMessagePayload): String = message.timestamp.toString() + message.userId

private fun ChatMessagePayload.sender(): String = userId.ifBlank { username }

internal fun chatTimeline(
    messages: List<ChatMessagePayload>,
    zone: ZoneId,
    lastRestoredIndex: Int,
    groupGapMs: Long = 5 * 60_000L,
): List<ChatEntry> {
    val out = ArrayList<ChatEntry>(messages.size + 8)
    var day: LocalDate? = null
    var prev: ChatMessagePayload? = null
    messages.forEachIndexed { index, message ->
        val date = Instant.ofEpochMilli(message.timestamp).atZone(zone).toLocalDate()
        val newDay = date != day
        if (newDay) {
            out += ChatEntry.Day(date, index)
            day = date
        }
        val p = prev
        val joins = p != null && !newDay && index - 1 != lastRestoredIndex &&
            (p.sender() == message.sender() || p.username == message.username) &&
            message.timestamp - p.timestamp in 0..groupGapMs
        if (joins) {
            out[out.lastIndex] = (out.last() as ChatEntry.Msg).copy(lastInGroup = false)
        }
        out += ChatEntry.Msg(message, index, firstInGroup = !joins, lastInGroup = true)
        if (index == lastRestoredIndex) out += ChatEntry.OlderDivider
        prev = message
    }
    return out
}

internal fun List<ChatEntry>.indexOfMessage(message: ChatMessagePayload): Int {
    val key = chatMessageKey(message)
    return indexOfFirst { it is ChatEntry.Msg && it.key == key }
}
