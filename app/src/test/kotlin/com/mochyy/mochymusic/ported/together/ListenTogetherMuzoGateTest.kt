package com.mochyy.mochymusic.ported.together

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ListenTogetherMuzoGateTest {

    @Test
    fun signedOutIsRefused() = assertFalse(listenTogetherAllowed(null))

    @Test
    fun blankTokenIsRefused() = assertFalse(listenTogetherAllowed(" "))

    @Test
    fun signedInIsAllowed() = assertTrue(listenTogetherAllowed("tok"))
}
