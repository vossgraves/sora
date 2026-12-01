package com.mochyy.mochymusic.muzo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MuzoSessionTest {

    @Test
    fun nullTokenIsSignedOut() = assertEquals(MuzoAccess.SignedOut, MuzoSession.accessFor(null))

    @Test
    fun blankTokenIsSignedOut() {
        assertEquals(MuzoAccess.SignedOut, MuzoSession.accessFor(""))
        assertEquals(MuzoAccess.SignedOut, MuzoSession.accessFor("   "))
    }

    @Test
    fun tokenIsSignedIn() = assertEquals(MuzoAccess.SignedIn, MuzoSession.accessFor("tok"))

    @Test
    fun signInRequestIsTakenOnce() {
        MuzoSession.requestSignIn()
        assertTrue(MuzoSession.takeSignInRequest())
        assertFalse(MuzoSession.takeSignInRequest())
    }

    @Test
    fun staleSignInRequestIsIgnored() {
        MuzoSession.requestSignIn(now = 1_000L)
        assertFalse(MuzoSession.takeSignInRequest(now = 60_000L))
        assertFalse(MuzoSession.takeSignInRequest(now = 1_500L))
    }
}
