package com.mochyy.mochymusic.ported.together.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatInsetsTest {

    @Test
    fun keyboardClosedSitsAboveTheMiniPlayerAndBar() = assertEquals(240, chatBottomInset(imePx = 0, playerAwarePx = 240))

    @Test
    fun keyboardTallerThanTheBarsWins() = assertEquals(900, chatBottomInset(imePx = 900, playerAwarePx = 240))

    @Test
    fun theTwoNeverAddUp() = assertEquals(240, chatBottomInset(imePx = 120, playerAwarePx = 240))

    @Test
    fun negativeInsetsClampToZero() = assertEquals(0, chatBottomInset(imePx = -5, playerAwarePx = -1))

    @Test
    fun navBarHidesOnlyOnTheChatWithThePreferenceOnAPhone() {
        assertTrue(chatHidesNavBar("listen_together_chat", hidePreference = true, wideLayout = false))
        assertFalse(chatHidesNavBar("listen_together_chat", hidePreference = false, wideLayout = false))
        assertFalse(chatHidesNavBar("listen_together", hidePreference = true, wideLayout = false))
        assertFalse(chatHidesNavBar("listen_together_chat", hidePreference = true, wideLayout = true))
        assertFalse(chatHidesNavBar(null, hidePreference = true, wideLayout = false))
        assertTrue(chatHidesNavBar("muzo_chat/{userId}?name={name}", hidePreference = false, wideLayout = false))
        assertFalse(chatHidesNavBar("muzo_chat/{userId}?name={name}", hidePreference = false, wideLayout = true))
        assertFalse(chatHidesNavBar("muzo_friends", hidePreference = true, wideLayout = false))
    }
}
