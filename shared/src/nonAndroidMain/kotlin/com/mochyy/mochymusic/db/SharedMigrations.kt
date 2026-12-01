package com.mochyy.mochymusic.db

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/** The version desktop and iOS created their first mochy.db at; nothing older exists off Android. */
internal const val FirstNonAndroidVersion = 45

/**
 * Schema upgrades for the desktop and iOS mochy.db, written against SQLiteConnection.
 *
 * Android keeps its own AllMigrations (app/, SupportSQLite, versions 1 to 45). Those never run here:
 * desktop and iOS databases were first created at [FirstNonAndroidVersion], so only steps from there
 * on belong in this list. Without an entry for a bump, Room refuses to open the file at all, and the
 * app stops on start instead of showing the library. SharedMigrationsTest fails CI when
 * [MusicDatabaseVersion] moves past the last step listed here.
 *
 * When a bump lands: add `object : Migration(n, n + 1) { override fun migrate(connection: SQLiteConnection) { ... } }`
 * here with the same SQL as the Android migration for that step.
 */
internal val SharedMigrations: Array<Migration> = arrayOf(
    object : Migration(45, 46) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL("ALTER TABLE `artist` ADD COLUMN `blockedAt` INTEGER DEFAULT NULL")
        }
    },
    // Mix It: the per-playlist switch, its fallback mode, and the user-crafted transitions
    object : Migration(46, 47) {
        override fun migrate(connection: SQLiteConnection) {
            connection.execSQL("ALTER TABLE `playlist` ADD COLUMN `mixItEnabled` INTEGER NOT NULL DEFAULT 0")
            connection.execSQL("ALTER TABLE `playlist` ADD COLUMN `mixItFallback` TEXT")
            connection.execSQL(
                "CREATE TABLE IF NOT EXISTS `playlist_transition` (`playlistId` TEXT NOT NULL, `fromSongId` TEXT NOT NULL, " +
                    "`toSongId` TEXT NOT NULL, `outStartMs` INTEGER NOT NULL, `inStartMs` INTEGER NOT NULL, `durationMs` INTEGER NOT NULL, " +
                    "`outEffect` TEXT NOT NULL, `inEffect` TEXT NOT NULL, `outFadeStart` REAL NOT NULL, `outFadeEnd` REAL NOT NULL, " +
                    "`inFadeStart` REAL NOT NULL, `inFadeEnd` REAL NOT NULL, `beatMatchMode` TEXT NOT NULL, `snapToBeat` INTEGER NOT NULL, " +
                    "`bassSwap` INTEGER NOT NULL, `swapFrac` REAL NOT NULL, `beatNudgeMs` INTEGER NOT NULL, `customSpeedRatio` REAL NOT NULL, " +
                    "`presetName` TEXT, `outVoiceLevel` REAL NOT NULL, `outBassLevel` REAL NOT NULL, `outInstrumentLevel` REAL NOT NULL, " +
                    "`inVoiceLevel` REAL NOT NULL, `inBassLevel` REAL NOT NULL, `inInstrumentLevel` REAL NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`playlistId`, `fromSongId`, `toSongId`), " +
                    "FOREIGN KEY(`playlistId`) REFERENCES `playlist`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)",
            )
            connection.execSQL("CREATE INDEX IF NOT EXISTS `index_playlist_transition_playlistId` ON `playlist_transition` (`playlistId`)")
        }
    },
)
