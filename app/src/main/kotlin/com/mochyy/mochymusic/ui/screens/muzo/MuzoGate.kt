package com.mochyy.mochymusic.ui.screens.muzo

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.muzo.MuzoAccess
import com.mochyy.mochymusic.muzo.MuzoAuthService
import com.mochyy.mochymusic.muzo.MuzoAuthToken
import com.mochyy.mochymusic.muzo.MuzoSession
import com.mochyy.mochymusic.ui.component.TopToaster
import com.mochyy.mochymusic.ui.screens.settings.importsync.YouTubeSyncRoute
import com.mochyy.mochymusic.utils.rememberPreference

const val MuzoFriendsRoute = "muzo_friends"
const val MuzoProfileRoute = "muzo_profile/{username}"
const val MuzoChatRoute = "muzo_chat/{userId}?name={name}&username={username}&avatar={avatar}"

fun muzoProfileRoute(username: String) = "muzo_profile/${Uri.encode(username)}"

fun muzoChatRoute(userId: String, name: String, username: String, avatar: String?) =
    "muzo_chat/${Uri.encode(userId)}?name=${Uri.encode(name)}&username=${Uri.encode(username)}&avatar=${Uri.encode(avatar.orEmpty())}"

fun NavController.toMuzoSignIn() {
    MuzoSession.requestSignIn()
    val here = currentDestination?.id
    navigate(YouTubeSyncRoute) {
        if (here != null) popUpTo(here) { inclusive = true }
        launchSingleTop = true
    }
}

sealed interface MuzoLoad<out T> {
    data object Loading : MuzoLoad<Nothing>
    data class Ready<T>(val value: T) : MuzoLoad<T>
    data class Failed(val error: String) : MuzoLoad<Nothing>
}

fun <T> MuzoAuthService.Answer<T>.orSignIn(navController: NavController): MuzoLoad<T> = when (this) {
    is MuzoAuthService.Answer.Ok -> MuzoLoad.Ready(value)
    is MuzoAuthService.Answer.Fail -> {
        if (code == 401) navController.toMuzoSignIn()
        MuzoLoad.Failed(error)
    }
}

@Composable
fun MuzoGate(navController: NavController, content: @Composable (token: String) -> Unit) {
    val context = LocalContext.current
    val token by rememberPreference(MuzoAuthToken, "")
    if (MuzoSession.accessFor(token) == MuzoAccess.SignedIn) {
        content(token)
    } else {
        LaunchedEffect(Unit) {
            TopToaster.show(context.getString(R.string.muzo_sign_in_required), iconRes = R.drawable.person)
            navController.toMuzoSignIn()
        }
    }
}
