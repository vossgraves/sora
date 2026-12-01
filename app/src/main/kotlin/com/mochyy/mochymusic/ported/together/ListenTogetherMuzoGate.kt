package com.mochyy.mochymusic.ported.together

import com.mochyy.mochymusic.muzo.MuzoAccess
import com.mochyy.mochymusic.muzo.MuzoSession

fun listenTogetherAllowed(token: String?): Boolean = MuzoSession.accessFor(token) == MuzoAccess.SignedIn
