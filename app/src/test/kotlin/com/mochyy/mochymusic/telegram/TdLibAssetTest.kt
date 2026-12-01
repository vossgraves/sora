package com.mochyy.mochymusic.telegram

import org.junit.Assert.assertEquals
import org.junit.Test

class TdLibAssetTest {

    @Test
    fun eachAbiAsksForItsOwnNative() {
        assertEquals("libtdjni-arm64-v8a.so.gz", TdLibNativeLibrary.assetName("arm64-v8a"))
        assertEquals("libtdjni-armeabi-v7a.so.gz", TdLibNativeLibrary.assetName("armeabi-v7a"))
        assertEquals("libtdjni-x86_64.so.gz", TdLibNativeLibrary.assetName("x86_64"))
        assertEquals("libtdjni-x86.so.gz", TdLibNativeLibrary.assetName("x86"))
    }
}
