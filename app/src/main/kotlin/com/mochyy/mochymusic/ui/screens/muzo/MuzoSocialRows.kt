package com.mochyy.mochymusic.ui.screens.muzo

import com.mochyy.mochymusic.muzo.MuzoMessage
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal sealed interface ChatRow {
    data class Day(val date: LocalDate) : ChatRow
    data class Bubble(val message: MuzoMessage) : ChatRow
}

internal fun chatRows(messages: List<MuzoMessage>, zone: ZoneId): List<ChatRow> {
    val rows = mutableListOf<ChatRow>()
    var day: LocalDate? = null
    for (m in messages.sortedBy { it.sentAt }) {
        if (m.sentAt > 0) {
            val d = Instant.ofEpochMilli(m.sentAt).atZone(zone).toLocalDate()
            if (d != day) rows += ChatRow.Day(d).also { day = d }
        }
        rows += ChatRow.Bubble(m)
    }
    return rows
}

enum class MuzoRelationship { None, Pending, Friends }

internal fun muzoRelationship(value: String): MuzoRelationship {
    val v = value.lowercase()
    return when {
        v == "friends" || v == "friend" -> MuzoRelationship.Friends
        "pending" in v || "sent" in v || "requested" in v -> MuzoRelationship.Pending
        else -> MuzoRelationship.None
    }
}

internal fun formatDuration(seconds: Int): String = "%d:%02d".format(seconds.coerceAtLeast(0) / 60, seconds.coerceAtLeast(0) % 60)
