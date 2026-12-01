package com.mochyy.mochymusic.muzo

import android.content.Context
import com.mochyy.mochymusic.utils.dataStore
import com.mochyy.mochymusic.utils.get
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

enum class MuzoAccess { SignedIn, SignedOut }

object MuzoSession {

    fun accessFor(token: String?): MuzoAccess =
        if (token.isNullOrBlank()) MuzoAccess.SignedOut else MuzoAccess.SignedIn

    fun token(context: Context): String? =
        context.applicationContext.dataStore[MuzoAuthToken]?.takeIf { it.isNotBlank() }

    fun tokenFlow(context: Context): Flow<String?> =
        context.applicationContext.dataStore.data
            .map { it[MuzoAuthToken]?.takeIf(String::isNotBlank) }
            .distinctUntilChanged()

    private const val SignInRequestTtlMs = 5_000L

    @Volatile
    private var signInRequestedAt = 0L

    fun requestSignIn(now: Long = System.currentTimeMillis()) {
        signInRequestedAt = now
    }

    fun takeSignInRequest(now: Long = System.currentTimeMillis()): Boolean {
        val at = signInRequestedAt
        signInRequestedAt = 0L
        return at != 0L && now - at in 0..SignInRequestTtlMs
    }
}
