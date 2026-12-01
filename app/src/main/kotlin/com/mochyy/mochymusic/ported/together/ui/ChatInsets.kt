package com.mochyy.mochymusic.ported.together.ui

internal fun chatBottomInset(imePx: Int, playerAwarePx: Int): Int = maxOf(imePx, playerAwarePx, 0)

internal fun chatHidesNavBar(route: String?, hidePreference: Boolean, wideLayout: Boolean): Boolean =
    !wideLayout && (route?.startsWith("muzo_chat/") == true || (hidePreference && route == "listen_together_chat"))
