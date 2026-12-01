package com.mochyy.mochymusic.playback

import org.junit.Assert.assertEquals
import org.junit.Test

class DownloadThreadsTest {

    @Test
    fun clampKeepsTheSliderRange() {
        assertEquals(8, DownloadThreads.clamp(null))
        assertEquals(1, DownloadThreads.clamp(0))
        assertEquals(1, DownloadThreads.clamp(-5))
        assertEquals(1, DownloadThreads.clamp(1))
        assertEquals(12, DownloadThreads.clamp(12))
        assertEquals(32, DownloadThreads.clamp(32))
        assertEquals(32, DownloadThreads.clamp(99))
    }

    @Test
    fun stepsAreEveryWholeNumberFromOneToThirtyTwo() {
        assertEquals((1..32).toList(), DownloadThreads.steps)
        DownloadThreads.steps.forEach { assertEquals(it, DownloadThreads.clamp(it)) }
    }

    @Test
    fun thumbnailDecodersFollowTheCores() {
        assertEquals(4, DownloadThreads.thumbnailDecoders(1))
        assertEquals(8, DownloadThreads.thumbnailDecoders(4))
        assertEquals(16, DownloadThreads.thumbnailDecoders(8))
        assertEquals(16, DownloadThreads.thumbnailDecoders(64))
    }
}
