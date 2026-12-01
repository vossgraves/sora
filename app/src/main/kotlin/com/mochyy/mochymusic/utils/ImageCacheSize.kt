package com.mochyy.mochymusic.utils

const val ImageDiskCacheDefaultMb = 512

fun imageDiskCacheMb(stored: Int?): Int = stored?.takeIf { it > 0 }?.coerceIn(128, 8192) ?: ImageDiskCacheDefaultMb
