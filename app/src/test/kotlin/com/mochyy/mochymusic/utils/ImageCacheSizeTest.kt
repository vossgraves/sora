package com.mochyy.mochymusic.utils

import org.junit.Assert.assertEquals
import org.junit.Test

class ImageCacheSizeTest {

    @Test
    fun aMissingZeroOrNegativeSizeStillGetsADiskCache() {
        assertEquals(512, imageDiskCacheMb(null))
        assertEquals(512, imageDiskCacheMb(0))
        assertEquals(512, imageDiskCacheMb(-5))
    }

    @Test
    fun storedSizesAreClampedToASaneRange() {
        assertEquals(128, imageDiskCacheMb(64))
        assertEquals(1024, imageDiskCacheMb(1024))
        assertEquals(8192, imageDiskCacheMb(99999))
    }
}
