package com.mochyy.mochymusic.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ImageCacheKeyTest {

    @Test
    fun ytimgDropsTheRotatingQuery() {
        val a = stableImageKey("https://i.ytimg.com/vi/6KjVYeQ9SRw/hqdefault.jpg?sqp=-oaymwEj&rs=AOn4CLAx")
        val b = stableImageKey("https://i.ytimg.com/vi/6KjVYeQ9SRw/hqdefault.jpg?sqp=other&rs=ZZZ")
        assertEquals(a, b)
        assertEquals("ytimg:vi/6KjVYeQ9SRw/hqdefault.jpg", a)
    }

    @Test
    fun ytimgMirrorsShareOneKey() {
        assertEquals(
            stableImageKey("https://i.ytimg.com/vi/abc/mqdefault.jpg"),
            stableImageKey("https://i9.ytimg.com/vi/abc/mqdefault.jpg"),
        )
    }

    @Test
    fun differentYtimgQualitiesStayApart() {
        assertNotEquals(
            stableImageKey("https://i.ytimg.com/vi/abc/mqdefault.jpg"),
            stableImageKey("https://i.ytimg.com/vi/abc/maxresdefault.jpg"),
        )
    }

    @Test
    fun googleusercontentKeepsItsSize() {
        val small = stableImageKey("https://lh3.googleusercontent.com/AbC=w226-h226-l90-rj")
        val big = stableImageKey("https://lh3.googleusercontent.com/AbC=w544-h544-l90-rj")
        assertNotEquals(small, big)
        assertEquals("guc:AbC=w226-h226-l90-rj", small)
        assertEquals(stableImageKey("https://yt3.googleusercontent.com/x=s120"), stableImageKey("https://yt3.ggpht.com/x=s120"))
    }

    @Test
    fun otherUrlsAreUntouched() {
        val url = "https://i.ibb.co/4RLqZPPp/avatar.jpg?x=1"
        assertEquals(url, stableImageKey(url))
    }
}
