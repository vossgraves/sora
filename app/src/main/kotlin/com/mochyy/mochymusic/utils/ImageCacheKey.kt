package com.mochyy.mochymusic.utils

private val YtImgHost = Regex("^https?://i\\d?\\.ytimg\\.com/", RegexOption.IGNORE_CASE)
private val GoogleUserContentHost = Regex("^https?://(lh\\d|yt\\d)\\.(googleusercontent|ggpht)\\.com/", RegexOption.IGNORE_CASE)

fun stableImageKey(url: String): String {
    if (YtImgHost.containsMatchIn(url)) {
        return "ytimg:" + url.replaceFirst(YtImgHost, "").substringBefore('?').substringBefore('#')
    }
    if (GoogleUserContentHost.containsMatchIn(url)) {
        return "guc:" + url.replaceFirst(GoogleUserContentHost, "").substringBefore('?').substringBefore('#')
    }
    return url
}
