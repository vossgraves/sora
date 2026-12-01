package com.mochyy.mochymusic.muzo

import android.content.Context
import com.mochyy.mochymusic.db.MusicDatabase
import com.mochyy.mochymusic.db.entities.ArtistEntity
import com.mochyy.mochymusic.importer.MusicImportService
import com.mochyy.mochymusic.muzo.MuzoAuthService.Answer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.time.LocalDateTime

object MuzoRestore {

    fun isFreshSignIn(prev: String?, next: String?, firstEmission: Boolean): Boolean =
        MuzoRestoreParse.isFreshSignIn(prev, next, firstEmission)

    private suspend fun read(context: Context, path: String): String? =
        when (val a = MuzoSocialService.get(context, path)) {
            is Answer.Ok -> a.value
            is Answer.Fail -> null.also { Timber.w("Muzo restore: $path failed (${a.code} ${a.error})") }
        }

    suspend fun run(context: Context, importService: MusicImportService, database: MusicDatabase) = withContext(Dispatchers.IO) {
        if (MuzoSession.token(context) == null) return@withContext
        val playlists = read(context, "/api/playlists")?.let(MuzoRestoreParse::playlists).orEmpty().map { p ->
            if (p.songs != null || p.shareCode == null) p
            else read(context, "/api/playlists/public/${MuzoService.encode(p.shareCode)}")
                ?.let(MuzoRestoreParse::publicPlaylist)?.songs?.let { p.copy(songs = it) } ?: p
        }.filter { !it.songs.isNullOrEmpty() }
        val favorites = read(context, "/api/favorites")?.let(MuzoRestoreParse::favorites).orEmpty()
        val artists = read(context, "/api/artists/followed")?.let(MuzoRestoreParse::followedArtists).orEmpty()

        if (artists.isNotEmpty()) runCatching {
            database.transaction {
                artists.forEach { a ->
                    val existing = getArtistById(a.id)
                    if (existing == null) insert(ArtistEntity(a.id, a.name, a.thumbnailUrl, bookmarkedAt = LocalDateTime.now()))
                    else if (existing.bookmarkedAt == null) update(existing.copy(bookmarkedAt = LocalDateTime.now()))
                }
            }
        }.onFailure { Timber.w(it, "Muzo restore: artists") }

        val parsed = MuzoRestoreParse.toParsedImport(playlists, favorites)
        if (parsed.totalSongs == 0) return@withContext
        if (importService.isRunning) importService.progress.first { !it.isRunning }
        if (!importService.startImport(parsed)) Timber.w("Muzo restore: importer busy, skipped")
    }
}
