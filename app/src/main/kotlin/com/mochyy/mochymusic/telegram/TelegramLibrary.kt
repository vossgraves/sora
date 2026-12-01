package com.mochyy.mochymusic.telegram

const val TelegramAutoSyncIntervalMs: Long = 6L * 60 * 60 * 1000

fun shouldSync(lastMs: Long?, nowMs: Long, intervalMs: Long = TelegramAutoSyncIntervalMs): Boolean =
    lastMs == null || lastMs <= 0L || nowMs < lastMs || nowMs - lastMs >= intervalMs

private fun String.folded(): String = lowercase().trim()

fun matchesQuery(query: String, vararg fields: String?): Boolean {
    val q = query.folded()
    if (q.isEmpty()) return true
    val words = q.split(Regex("\\s+")).filter { it.isNotEmpty() }
    val haystack = fields.filterNotNull().joinToString(" ") { it.folded() }
    return words.all { it in haystack }
}

fun filterChannels(channels: List<TelegramChannel>, query: String): List<TelegramChannel> =
    channels.filter { matchesQuery(query, it.title, it.username) }

fun filterTracks(tracks: List<TelegramTrack>, query: String): List<TelegramTrack> =
    tracks.filter { matchesQuery(query, it.title, it.performer, it.fileName) }

fun pinnedFirst(channels: List<TelegramChannel>, pinned: Set<Long>): List<TelegramChannel> =
    channels.sortedByDescending { it.chatId in pinned }

fun encodeSyncTimes(times: Map<Long, Long>): String =
    times.entries.joinToString(",") { "${it.key}:${it.value}" }

fun decodeSyncTimes(raw: String?): Map<Long, Long> =
    raw.orEmpty().split(',').mapNotNull { part ->
        val (id, at) = part.split(':').takeIf { it.size == 2 } ?: return@mapNotNull null
        val chat = id.trim().toLongOrNull() ?: return@mapNotNull null
        val time = at.trim().toLongOrNull() ?: return@mapNotNull null
        chat to time
    }.toMap()
