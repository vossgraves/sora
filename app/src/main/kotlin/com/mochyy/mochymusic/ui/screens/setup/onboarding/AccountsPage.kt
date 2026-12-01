package com.mochyy.mochymusic.ui.screens.setup.onboarding

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.canvas.SpotifyCanvasProvider
import com.mochyy.mochymusic.constants.AccountNameKey
import com.mochyy.mochymusic.constants.ListenBrainzEnabledKey
import com.mochyy.mochymusic.constants.ListenBrainzTokenKey
import com.mochyy.mochymusic.importer.account.AccountService
import com.mochyy.mochymusic.muzo.MuzoSession
import com.mochyy.mochymusic.muzo.muzoCachedUser
import com.mochyy.mochymusic.scrobble.ScrobbleSite
import com.mochyy.mochymusic.ui.screens.settings.importsync.MuzoLoginPanel
import com.mochyy.mochymusic.ui.screens.settings.importsync.rememberYouTubeSignedIn
import com.mochyy.mochymusic.ui.screens.settings.integrations.ScrobbleSignInContent
import com.mochyy.mochymusic.utils.rememberPreference
import com.mochyy.mochymusic.viewmodels.DiscordViewModel
import com.mochyy.mochymusic.viewmodels.IntegrationsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class OpenPanel { Muzo, LastFm, LibreFm, ListenBrainz }

@Composable
internal fun AccountsPage(
    browserOpen: Boolean,
    onYouTube: () -> Unit,
    onSpotify: () -> Unit,
    onContinue: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var open by rememberSaveable { mutableStateOf<OpenPanel?>(null) }
    fun toggle(panel: OpenPanel) {
        open = if (open == panel) null else panel
    }

    val youTubeSignedIn = rememberYouTubeSignedIn()
    val (accountName) = rememberPreference(AccountNameKey, "")

    val muzoToken by remember { MuzoSession.tokenFlow(context) }.collectAsState(MuzoSession.token(context))
    var muzoUser by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(muzoToken) {
        muzoUser = if (muzoToken == null) null else muzoCachedUser(context)?.username?.takeIf { it.isNotBlank() }
        if (muzoToken != null && open == OpenPanel.Muzo) open = null
    }

    var spotifySignedIn by remember { mutableStateOf(false) }
    LaunchedEffect(browserOpen) {
        if (!browserOpen) spotifySignedIn = withContext(Dispatchers.IO) { SpotifyCanvasProvider.signedInCookie() != null }
    }

    val integrations: IntegrationsViewModel = hiltViewModel()
    val lastFm = rememberScrobbleSignedIn(ScrobbleSite.LASTFM)
    val libreFm = rememberScrobbleSignedIn(ScrobbleSite.LIBREFM)
    val (lbToken, setLbToken) = rememberPreference(ListenBrainzTokenKey, "")
    val (_, setLbEnabled) = rememberPreference(ListenBrainzEnabledKey, false)
    var lbDraft by rememberSaveable { mutableStateOf("") }

    val discord: DiscordViewModel = hiltViewModel()
    val discordSignedIn by discord.signedIn.collectAsState()
    fun openDiscord() {
        scope.launch {
            val uri = discord.loginUri()
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (e: android.content.ActivityNotFoundException) {
                discord.cancelWaiting()
                Toast.makeText(context, context.getString(R.string.discord_no_browser_toast), Toast.LENGTH_LONG).show()
            }
        }
    }

    val signedIn = stringResource(R.string.onb_accounts_signed_in)
    val signIn = stringResource(R.string.onb_accounts_sign_in)

    OnboardingPage(
        badge = { PageBadge(painterResource(R.drawable.person)) },
        title = stringResource(R.string.onb_accounts_title),
        subtitle = stringResource(R.string.onb_accounts_subtitle),
        footer = { OnbButton(stringResource(R.string.onb_continue), onClick = onContinue) },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AccountPill(
                label = AccountService.YOUTUBE_MUSIC.label,
                status = if (youTubeSignedIn) accountName.ifBlank { signedIn } else signIn,
                signedIn = youTubeSignedIn,
                leading = { ProviderSquircle(AccountService.YOUTUBE_MUSIC, size = 40.dp) },
                onClick = onYouTube,
            )
            AccountPill(
                label = stringResource(R.string.muzo_title),
                status = when {
                    muzoToken == null -> signIn
                    muzoUser != null -> stringResource(R.string.onb_accounts_signed_in_as, "@$muzoUser")
                    else -> signedIn
                },
                signedIn = muzoToken != null,
                leading = { PageBadge(painterResource(R.drawable.person)) },
                onClick = { toggle(OpenPanel.Muzo) },
            )
            Expandable(open == OpenPanel.Muzo) { MuzoLoginPanel() }
        }

        Spacer(Modifier.height(8.dp))
        OrDivider()
        Spacer(Modifier.height(8.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AccountRow(
                label = AccountService.SPOTIFY.label,
                description = stringResource(R.string.onb_accounts_spotify_desc),
                signedIn = spotifySignedIn,
                leading = { ProviderSquircle(AccountService.SPOTIFY, size = 40.dp) },
                onClick = onSpotify,
            )
            ScrobbleSite.entries.forEach { site ->
                val panel = if (site == ScrobbleSite.LASTFM) OpenPanel.LastFm else OpenPanel.LibreFm
                AccountRow(
                    label = site.label,
                    description = stringResource(R.string.onb_accounts_scrobble_desc),
                    signedIn = if (site == ScrobbleSite.LASTFM) lastFm else libreFm,
                    leading = { PageBadge(painterResource(R.drawable.music_history)) },
                    onClick = { toggle(panel) },
                )
                Expandable(open == panel) {
                    ScrobbleSignInContent(site, integrations, onSignedIn = { open = null })
                }
            }
            AccountRow(
                label = "ListenBrainz",
                description = stringResource(R.string.onb_accounts_listenbrainz_desc),
                signedIn = lbToken.isNotBlank(),
                leading = { PageBadge(painterResource(R.drawable.music_history)) },
                onClick = { toggle(OpenPanel.ListenBrainz) },
            )
            Expandable(open == OpenPanel.ListenBrainz) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OnbTextField(
                        value = lbDraft,
                        onValueChange = { lbDraft = it },
                        placeholder = stringResource(R.string.listenbrainz_token_placeholder),
                    )
                    OnbButton(
                        text = stringResource(R.string.onb_accounts_listenbrainz_save),
                        enabled = lbDraft.isNotBlank(),
                        onClick = {
                            setLbToken(lbDraft.trim())
                            setLbEnabled(true)
                            lbDraft = ""
                            open = null
                        },
                    )
                }
            }
            if (discord.isConfigured) {
                AccountRow(
                    label = "Discord",
                    description = stringResource(R.string.onb_accounts_discord_desc),
                    signedIn = discordSignedIn,
                    leading = { PageBadge(painterResource(R.drawable.discord)) },
                    onClick = ::openDiscord,
                )
            }
        }
    }
}

@Composable
private fun rememberScrobbleSignedIn(site: ScrobbleSite): Boolean {
    val (enabled) = rememberPreference(site.enabledKey, false)
    val (session) = rememberPreference(site.sessionKey, "")
    return enabled && session.isNotBlank()
}

@Composable
private fun Expandable(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(tween(250)) + fadeIn(tween(250)),
        exit = shrinkVertically(tween(250)) + fadeOut(tween(200)),
    ) { content() }
}

@Composable
private fun AccountPill(
    label: String,
    status: String,
    signedIn: Boolean,
    leading: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    OnbCard(modifier = Modifier.fillMaxWidth(), onClick = onClick, shape = CircleShape) {
        Row(
            modifier = Modifier
                .heightIn(min = 64.dp)
                .padding(start = 12.dp, end = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leading()
            Spacer(Modifier.width(14.dp))
            Text(
                label,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(10.dp))
            StatusMark(signedIn)
            Text(
                status,
                color = Onb.Subtitle,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
    }
}

@Composable
private fun AccountRow(
    label: String,
    description: String,
    signedIn: Boolean,
    leading: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    OnbCard(modifier = Modifier.fillMaxWidth(), onClick = onClick, shape = RoundedCornerShape(20.dp)) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leading()
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(label, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (signedIn) stringResource(R.string.onb_accounts_signed_in) else description,
                    color = Onb.Muted,
                    fontSize = 12.sp,
                    maxLines = 2,
                )
            }
            if (signedIn) StatusMark(true)
        }
    }
}

@Composable
private fun StatusMark(signedIn: Boolean, icon: Painter = painterResource(R.drawable.check)) {
    if (!signedIn) return
    Icon(icon, contentDescription = null, tint = Onb.Subtitle, modifier = Modifier.padding(end = 6.dp).size(16.dp))
}
