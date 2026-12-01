package com.mochyy.mochymusic.utils

import coil3.intercept.Interceptor
import coil3.request.ImageResult

object StableImageCache : Interceptor {
    override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
        val request = chain.request
        val url = request.data as? String ?: (request.data as? android.net.Uri)?.toString()
        if (url == null || request.diskCacheKey != null || !url.startsWith("http")) return chain.proceed()
        val key = stableImageKey(url)
        if (key == url) return chain.proceed()
        val stable = request.newBuilder().diskCacheKey(key)
        if (request.memoryCacheKey == null) stable.memoryCacheKey(key)
        return chain.withRequest(stable.build()).proceed()
    }
}
