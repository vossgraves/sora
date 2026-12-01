package com.mochyy.mochymusic.playback

object DownloadThreads {
    const val MIN = 1
    const val MAX = 32
    const val DEFAULT = 8
    val steps: List<Int> = (MIN..MAX).toList()

    fun clamp(value: Int?): Int = (value ?: DEFAULT).coerceIn(MIN, MAX)

    fun thumbnailDecoders(cores: Int): Int = (cores * 2).coerceIn(4, 16)
}
