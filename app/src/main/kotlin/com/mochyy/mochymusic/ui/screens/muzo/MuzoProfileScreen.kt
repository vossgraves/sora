package com.mochyy.mochymusic.ui.screens.muzo

import com.mochyy.mochymusic.ui.component.hazeSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.mochyy.mochymusic.LocalPlayerConnection
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.muzo.MuzoAuthService
import com.mochyy.mochymusic.muzo.MuzoProfile
import com.mochyy.mochymusic.muzo.MuzoSocialService
import com.mochyy.mochymusic.muzo.muzoCachedUser
import com.mochyy.mochymusic.playback.queues.YouTubeQueue
import com.mochyy.mochymusic.ui.component.TopToaster
import com.music.innertube.models.WatchEndpoint
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun MuzoProfileScreen(navController: NavController, username: String) {
    val context = LocalContext.current
    var load by remember(username) { mutableStateOf<MuzoLoad<MuzoProfile>>(MuzoLoad.Loading) }
    var me by remember { mutableStateOf<String?>(null) }
    var tab by rememberSaveable(key = "muzoProfileTabNoUploads") { mutableIntStateOf(0) }

    LaunchedEffect(username) {
        me = muzoCachedUser(context)?.username
        load = MuzoSocialService.profile(context, username).orSignIn(navController)
    }

    MuzoPage {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = MuzoGutter, vertical = 8.dp),
        ) {
            MuzoRoundIconButton(
                R.drawable.arrow_back_ios,
                stringResource(R.string.back_content_desc),
                { navController.navigateUp() },
                Modifier.align(Alignment.CenterStart),
            )
            Text(
                "@$username",
                color = MuzoColors.Text,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 64.dp),
            )
        }
        when (val l = load) {
            MuzoLoad.Loading -> MuzoNote(stringResource(R.string.muzo_loading))
            is MuzoLoad.Failed -> MuzoNote(stringResource(R.string.muzo_load_failed, l.error))
            is MuzoLoad.Ready -> {
                val self = me != null && me.equals(l.value.username, ignoreCase = true)
                val profileList = androidx.compose.foundation.lazy.rememberLazyListState()
                val haze = com.mochyy.mochymusic.ui.component.rememberListScrollHaze(profileList)
                Box(Modifier.fillMaxSize()) {
                    LazyColumn(state = profileList, contentPadding = muzoBottomPadding(), modifier = Modifier.hazeSource(haze)) {
                                    item {
                                        ProfileHeader(l.value, self, navController, onChange = { load = MuzoLoad.Ready(it) })
                                    }
                                    item {
                                        MuzoSegmented(
                                            listOf(
                                                stringResource(R.string.muzo_stat_playlists),
                                                stringResource(R.string.muzo_tab_stats),
                                            ),
                                            tab,
                                            { tab = it },
                                            Modifier.padding(horizontal = MuzoGutter).padding(top = 32.dp, bottom = 16.dp),
                                        )
                                    }
                                    when (tab) {
                                        0 -> playlistItems(l.value)
                                        else -> statItems(l.value)
                                    }
                                }
                    com.mochyy.mochymusic.ui.component.ScrollHazeBar(
                        haze,
                        Modifier.align(Alignment.TopCenter).fillMaxWidth().height(
                            WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 24.dp,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileHeader(profile: MuzoProfile, self: Boolean, navController: NavController, onChange: (MuzoProfile) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var menu by remember { mutableStateOf(false) }
    val joined = remember(profile.joinedAt) {
        profile.joinedAt?.atZone(ZoneId.systemDefault())?.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.getDefault()))
    }

    fun toggleFollow() {
        val before = profile
        onChange(profile.copy(isFollowing = !before.isFollowing, followers = (before.followers + if (before.isFollowing) -1 else 1).coerceAtLeast(0)))
        scope.launch {
            val r = if (before.isFollowing) MuzoSocialService.unfollow(context, before.id) else MuzoSocialService.follow(context, before.id)
            val l = r.orSignIn(navController)
            if (l is MuzoLoad.Failed) {
                onChange(before)
                TopToaster.error(l.error)
            }
        }
    }

    fun relationshipAction() {
        menu = false
        val friends = muzoRelationship(profile.relationship) == MuzoRelationship.Friends
        scope.launch {
            val r = if (friends) {
                MuzoSocialService.removeFriend(context, profile.id).also { if (it is MuzoAuthService.Answer.Ok) onChange(profile.copy(relationship = "none", friends = (profile.friends - 1).coerceAtLeast(0))) }
            } else {
                MuzoSocialService.sendFriendRequest(context, profile.id, profile.username).also { if (it is MuzoAuthService.Answer.Ok) onChange(profile.copy(relationship = "pending")) }
            }
            when (val l = r.orSignIn(navController)) {
                is MuzoLoad.Failed -> TopToaster.error(l.error)
                else -> Unit
            }
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(top = 24.dp)) {
        MuzoAvatar(profile.avatarUrl, 128.dp)
        Spacer(Modifier.height(16.dp))
        Text(profile.name, color = MuzoColors.Text, fontSize = 30.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = MuzoGutter))
        Text(
            if (joined != null) stringResource(R.string.muzo_handle_joined, profile.username, joined) else "@${profile.username}",
            color = MuzoColors.Muted,
            fontSize = 16.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = MuzoGutter),
        )
        Spacer(Modifier.height(24.dp))
        BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
            val labelSize = if (maxWidth < 400.dp) 13.sp else 16.sp
            Row(Modifier.fillMaxWidth()) {
                Stat(profile.followers, stringResource(R.string.muzo_stat_followers), labelSize)
                Stat(profile.following, stringResource(R.string.muzo_stat_following), labelSize)
                Stat(profile.playlistCount, stringResource(R.string.muzo_stat_playlists), labelSize)
                Stat(profile.friends, stringResource(R.string.muzo_stat_friends), labelSize)
            }
        }
        if (!self) {
            Spacer(Modifier.height(24.dp))
            MuzoPillButton(
                stringResource(if (profile.isFollowing) R.string.muzo_following_button else R.string.muzo_follow),
                primary = !profile.isFollowing,
                onClick = { toggleFollow() },
            )
            profile.room?.let { code ->
                Spacer(Modifier.height(12.dp))
                MuzoPillButton(stringResource(R.string.muzo_join_room), false, {
                    com.mochyy.mochymusic.ported.together.ListenTogetherInvite.offer(code)
                    navController.navigate("listen_together")
                })
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(48.dp))
                MuzoPillButton(stringResource(R.string.muzo_message), true, {
                    navController.navigate(muzoChatRoute(profile.id, profile.name, profile.username, profile.avatarUrl))
                })
                Box {
                    val more = stringResource(R.string.muzo_more)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(48.dp).clickable(role = Role.Button, onClickLabel = more) { menu = true },
                    ) {
                        Icon(painterResource(R.drawable.more_horiz), contentDescription = more, tint = MuzoColors.Text)
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        when (muzoRelationship(profile.relationship)) {
                            MuzoRelationship.Friends -> DropdownMenuItem(
                                text = { Text(stringResource(R.string.muzo_remove_friend), color = MuzoColors.Danger) },
                                onClick = { relationshipAction() },
                            )
                            MuzoRelationship.Pending -> DropdownMenuItem(
                                text = { Text(stringResource(R.string.muzo_request_pending)) },
                                onClick = { menu = false },
                                enabled = false,
                            )
                            MuzoRelationship.None -> DropdownMenuItem(
                                text = { Text(stringResource(R.string.muzo_add_friend)) },
                                onClick = { relationshipAction() },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.Stat(value: Int, label: String, labelSize: TextUnit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
        Text(value.toString(), color = MuzoColors.Text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text(label, color = MuzoColors.Muted, fontSize = labelSize, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun MediaRow(art: String?, title: String, subtitle: String, divider: Boolean, onClick: (() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().let { if (onClick != null) it.clickable(onClick = onClick) else it }) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = MuzoGutter, vertical = 8.dp)) {
            MuzoArt(art, 76.dp)
            Column(Modifier.weight(1f).padding(start = 16.dp)) {
                Text(title, color = MuzoColors.Text, fontSize = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = MuzoColors.Muted, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (divider) HorizontalDivider(color = MuzoColors.Divider, thickness = 0.5.dp, modifier = Modifier.padding(start = MuzoGutter + 76.dp + 16.dp))
    }
}

private fun LazyListScope.playlistItems(p: MuzoProfile) {
    if (p.playlists.isEmpty()) item { MuzoNote(stringResource(R.string.muzo_no_playlists)) }
    itemsIndexed(p.playlists, key = { _, it -> "p" + it.id }) { i, it ->
        MediaRow(it.cover, it.name, pluralStringResource(R.plurals.muzo_song_count, it.songCount, it.songCount), i < p.playlists.lastIndex)
    }
}

private fun LazyListScope.statItems(p: MuzoProfile) {
    if (p.statsHidden) {
        item { MuzoNote(stringResource(R.string.muzo_stats_hidden)) }
        return
    }
    item {
        Text(
            pluralStringResource(R.plurals.muzo_play_count, p.totalPlays, p.totalPlays),
            color = MuzoColors.Text,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = MuzoGutter, vertical = 8.dp),
        )
    }
    if (p.topSongs.isNotEmpty()) {
        item { StatHeading(stringResource(R.string.muzo_top_songs)) }
        itemsIndexed(p.topSongs, key = { _, it -> "s" + it.videoId }) { i, s ->
            val player = LocalPlayerConnection.current
            MediaRow(
                s.thumbnail,
                s.title,
                "${s.artist} · " + pluralStringResource(R.plurals.muzo_play_count, s.playCount, s.playCount),
                i < p.topSongs.lastIndex,
            ) { player?.playQueue(YouTubeQueue(WatchEndpoint(videoId = s.videoId))) }
        }
    }
    if (p.topArtists.isNotEmpty()) {
        item { StatHeading(stringResource(R.string.muzo_top_artists)) }
        itemsIndexed(p.topArtists, key = { _, it -> "a" + it.name }) { i, a ->
            MediaRow(a.thumbnail, a.name, pluralStringResource(R.plurals.muzo_play_count, a.playCount, a.playCount), i < p.topArtists.lastIndex)
        }
    }
}

@Composable
private fun StatHeading(text: String) {
    Text(text, color = MuzoColors.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = MuzoGutter, end = MuzoGutter, top = 24.dp, bottom = 8.dp))
}

