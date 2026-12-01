/*
 * Telegram for sora, on the TDLib port from ArchiveTune (github.com/4nx3b/ArchiveTune, GPL-3.0).
 * The native library is fetched for this device's ABI the first time the page opens; nothing ships in the APK.
 */

package com.mochyy.mochymusic.ui.screens.settings.telegram

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.mochyy.mochymusic.LocalDatabase
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.telegram.TelegramAuthState
import com.mochyy.mochymusic.telegram.TelegramChannel
import com.mochyy.mochymusic.telegram.TelegramChannelSync
import com.mochyy.mochymusic.telegram.TelegramClient
import com.mochyy.mochymusic.ui.component.SettingsGroup
import com.mochyy.mochymusic.ui.component.SettingsGroupStyle
import com.mochyy.mochymusic.ui.component.SettingsItem
import com.mochyy.mochymusic.ui.component.SubSettingsScaffold
import com.mochyy.mochymusic.ui.component.rememberSettingsHaptics
import com.mochyy.mochymusic.ui.screens.muzo.MuzoColors
import com.mochyy.mochymusic.ui.screens.muzo.MuzoPillButton
import kotlinx.coroutines.launch

const val TelegramSettingsRoute = "telegram_settings"

@Composable
fun TelegramSettingsScreen(navController: NavController) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val scope = rememberCoroutineScope()
    val haptics = rememberSettingsHaptics()
    val auth by TelegramClient.authState.collectAsState()
    val download by TelegramClient.nativeDownloadProgress.collectAsState()
    var starting by remember { mutableStateOf(true) }
    var problem by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableStateOf(0) }

    LaunchedEffect(attempt) {
        starting = true
        problem = null
        val ok = runCatching { TelegramClient.ensureStartedAwait(context.applicationContext) }
            .onFailure { problem = it.message }
            .getOrDefault(false)
        if (!ok && problem == null) problem = context.getString(R.string.telegram_engine_failed)
        starting = false
    }

    DisposableEffect(Unit) {
        onDispose { TelegramClient.releaseIfSignedOut() }
    }

    SubSettingsScaffold(
        title = stringResource(R.string.telegram_title),
        onBack = { navController.navigateUp() },
    ) {
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val progress = download
            when {
                progress != null -> {
                    Text(stringResource(R.string.telegram_downloading), color = MuzoColors.Text)
                    LinearProgressIndicator(progress = { progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                }
                starting -> Text(stringResource(R.string.telegram_starting), color = MuzoColors.Muted)
                problem != null -> {
                    Text(problem.orEmpty(), color = MuzoColors.Muted)
                    MuzoPillButton(stringResource(R.string.telegram_retry), primary = true, onClick = { haptics.confirm(); attempt++ })
                }
            }
            if (!starting && problem == null && progress == null) {
                when (val state = auth) {
                    is TelegramAuthState.WaitPhoneNumber -> Entry(R.string.telegram_phone, KeyboardType.Phone, secret = false) { value ->
                        scope.launch { runCatching { TelegramClient.submitPhoneNumber(value) }.onFailure { problem = it.message } }
                    }
                    is TelegramAuthState.WaitCode -> {
                        Text(stringResource(R.string.telegram_code_sent, state.phoneNumber), color = MuzoColors.Muted)
                        Entry(R.string.telegram_code, KeyboardType.Number, secret = false) { value ->
                            scope.launch { runCatching { TelegramClient.submitCode(value) }.onFailure { problem = it.message } }
                        }
                    }
                    is TelegramAuthState.WaitPassword -> {
                        state.passwordHint?.takeIf { it.isNotBlank() }?.let { Text(stringResource(R.string.telegram_password_hint, it), color = MuzoColors.Muted) }
                        Entry(R.string.telegram_password, KeyboardType.Password, secret = true) { value ->
                            scope.launch { runCatching { TelegramClient.submitPassword(value) }.onFailure { problem = it.message } }
                        }
                    }
                    is TelegramAuthState.Ready -> Signed(onLogOut = { haptics.confirm(); scope.launch { TelegramClient.logOut() } }, onSync = { channel ->
                        haptics.confirm()
                        TelegramChannelSync.syncAsync(database, channel.chatId, channel.title, losslessOnly = false)
                    })
                    is TelegramAuthState.RuntimeFailed -> Text(state.detail ?: stringResource(R.string.telegram_engine_failed), color = MuzoColors.Muted)
                    is TelegramAuthState.Unsupported -> Text(stringResource(R.string.telegram_engine_failed), color = MuzoColors.Muted)
                    else -> Text(stringResource(R.string.telegram_starting), color = MuzoColors.Muted)
                }
            }
        }
    }
}

@Composable
private fun Entry(label: Int, keyboard: KeyboardType, secret: Boolean, onSubmit: (String) -> Unit) {
    var value by remember(label) { mutableStateOf("") }
    OutlinedTextField(
        value = value,
        onValueChange = { value = it },
        label = { Text(stringResource(label)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        visualTransformation = if (secret) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        modifier = Modifier.fillMaxWidth(),
    )
    MuzoPillButton(stringResource(R.string.telegram_continue), primary = true, onClick = { if (value.isNotBlank()) onSubmit(value.trim()) })
}

@Composable
private fun Signed(onLogOut: () -> Unit, onSync: (TelegramChannel) -> Unit) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<TelegramChannel>>(emptyList()) }
    OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        label = { Text(stringResource(R.string.telegram_find_channel)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    MuzoPillButton(stringResource(R.string.telegram_search), primary = false, onClick = {
        scope.launch { results = runCatching { TelegramClient.searchChannels(query.trim()) }.getOrDefault(emptyList()) }
    })
    if (results.isNotEmpty()) {
        SettingsGroup(
            title = stringResource(R.string.telegram_channels),
            style = SettingsGroupStyle.Grouped,
            items = results.map { channel ->
                SettingsItem(
                    title = { Text(channel.title) },
                    descriptionText = stringResource(R.string.telegram_sync_hint),
                    icon = painterResource(R.drawable.provider_telegram),
                    iconShape = CircleShape,
                    onClick = { onSync(channel) },
                )
            },
        )
    }
    MuzoPillButton(stringResource(R.string.telegram_log_out), primary = false, onClick = onLogOut)
}
