package com.mochyy.mochymusic.ui.screens.muzo

import com.mochyy.mochymusic.ui.component.hazeSource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.muzo.MuzoAuthService
import com.mochyy.mochymusic.muzo.MuzoFriendRequest
import com.mochyy.mochymusic.muzo.MuzoPerson
import com.mochyy.mochymusic.muzo.MuzoSocialService
import com.mochyy.mochymusic.ui.component.TopToaster
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MuzoFriendsScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by rememberSaveable { mutableStateOf("") }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var reload by remember { mutableIntStateOf(0) }
    var friends by remember { mutableStateOf<MuzoLoad<List<MuzoPerson>>>(MuzoLoad.Loading) }
    var requests by remember { mutableStateOf<MuzoLoad<List<MuzoFriendRequest>>>(MuzoLoad.Loading) }
    var results by remember { mutableStateOf<MuzoLoad<List<MuzoPerson>>?>(null) }
    var sent by remember { mutableStateOf(emptySet<String>()) }

    LaunchedEffect(reload) {
        friends = MuzoSocialService.friends(context).orSignIn(navController)
        requests = MuzoSocialService.friendRequests(context).orSignIn(navController)
    }
    LaunchedEffect(query) {
        val q = query.trim()
        if (q.length < 2) {
            results = null
            return@LaunchedEffect
        }
        delay(350)
        results = MuzoLoad.Loading
        results = MuzoSocialService.searchUsers(context, q).orSignIn(navController)
    }

    val friendIds = (friends as? MuzoLoad.Ready)?.value?.map { it.id }?.toSet().orEmpty()
    val openChat = { p: MuzoPerson -> navController.navigate(muzoChatRoute(p.id, p.name, p.username, p.avatarUrl)) }
    val openProfile = { p: MuzoPerson -> if (p.username.isNotBlank()) navController.navigate(muzoProfileRoute(p.username)) }
    fun act(call: suspend () -> MuzoAuthService.Answer<Unit>, done: () -> Unit) {
        scope.launch {
            when (val r = call().orSignIn(navController)) {
                is MuzoLoad.Failed -> TopToaster.error(r.error)
                else -> done()
            }
        }
    }

    val label = stringResource(R.string.muzo_add_friend_label)
    MuzoPage {
        val friendsList = androidx.compose.foundation.lazy.rememberLazyListState()
        val haze = com.mochyy.mochymusic.ui.component.rememberListScrollHaze(friendsList)
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                    contentPadding = muzoBottomPadding(),
                    state = friendsList,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars).hazeSource(haze),
                ) {
                    item {
                        Column(Modifier.padding(horizontal = MuzoGutter)) {
                            Spacer(Modifier.height(8.dp))
                            MuzoRoundIconButton(R.drawable.arrow_back_ios, stringResource(R.string.back_content_desc), { navController.navigateUp() })
                            Spacer(Modifier.height(16.dp))
                            Text(stringResource(R.string.muzo_friends_title), color = MuzoColors.Text, fontSize = 40.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(16.dp))
                            Text(label, color = MuzoColors.Muted, fontSize = 15.sp, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
                            MuzoSearchField(query, { query = it }, stringResource(R.string.muzo_find_people), label)
                            Spacer(Modifier.height(16.dp))
                            if (results == null) {
                                MuzoSegmented(
                                    listOf(stringResource(R.string.muzo_tab_friends), stringResource(R.string.muzo_tab_requests)),
                                    tab,
                                    { tab = it },
                                )
                                Spacer(Modifier.height(16.dp))
                            }
                        }
                    }
                    val shown = results
                    when {
                        shown != null -> loadItems(shown, R.string.muzo_no_results) { people ->
                            items(people, key = { "s" + it.id }) { p ->
                                PersonRow(p, onClick = { openProfile(p) }) {
                                    when {
                                        p.id in friendIds -> MuzoPillButton(stringResource(R.string.muzo_message), false, { openChat(p) })
                                        p.id in sent -> MuzoPillButton(stringResource(R.string.muzo_request_pending), false, {}, enabled = false)
                                        else -> MuzoPillButton(stringResource(R.string.muzo_add), false, {
                                            act({ MuzoSocialService.sendFriendRequest(context, p.id, p.username) }) {
                                                sent = sent + p.id
                                                TopToaster.show(context.getString(R.string.muzo_request_sent), iconRes = R.drawable.person)
                                            }
                                        })
                                    }
                                }
                            }
                        }
                        tab == 0 -> loadItems(friends, R.string.muzo_no_friends) { people ->
                            items(people, key = { "f" + it.id }) { p ->
                                PersonRow(p, onClick = { openProfile(p) }) {
                                    MuzoPillButton(stringResource(R.string.muzo_message), false, { openChat(p) })
                                }
                            }
                        }
                        else -> loadItems(requests, R.string.muzo_no_requests) { list ->
                            items(list, key = { "r" + it.id }) { r ->
                                PersonRow(r.person, onClick = { openProfile(r.person) }) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        MuzoPillButton(stringResource(R.string.muzo_accept), true, horizontalPadding = 16.dp, onClick = {
                                            act({ MuzoSocialService.acceptRequest(context, r.id) }) { reload++ }
                                        })
                                        MuzoPillButton(stringResource(R.string.muzo_decline), false, horizontalPadding = 16.dp, onClick = {
                                            act({ MuzoSocialService.declineRequest(context, r.id) }) { reload++ }
                                        })
                                    }
                                }
                            }
                        }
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

private fun <T> androidx.compose.foundation.lazy.LazyListScope.loadItems(
    load: MuzoLoad<List<T>>,
    empty: Int,
    content: androidx.compose.foundation.lazy.LazyListScope.(List<T>) -> Unit,
) {
    when (load) {
        MuzoLoad.Loading -> item { MuzoNote(stringResource(R.string.muzo_loading)) }
        is MuzoLoad.Failed -> item { MuzoNote(stringResource(R.string.muzo_load_failed, load.error)) }
        is MuzoLoad.Ready -> if (load.value.isEmpty()) item { MuzoNote(stringResource(empty)) } else content(load.value)
    }
}

@Composable
fun MuzoPresence(online: Boolean?) {
    Text(
        stringResource(if (online == true) R.string.muzo_online else R.string.muzo_offline),
        color = MuzoColors.Muted,
        fontSize = 16.sp,
        maxLines = 1,
    )
}

@Composable
private fun PersonRow(person: MuzoPerson, onClick: () -> Unit, trailing: @Composable () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = MuzoGutter, vertical = 8.dp),
    ) {
        MuzoAvatar(person.avatarUrl, 56.dp)
        Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
            Text(person.name, color = MuzoColors.Text, fontSize = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            MuzoPresence(person.online)
        }
        trailing()
    }
}

@Composable
private fun MuzoSearchField(value: String, onValueChange: (String) -> Unit, placeholder: String, label: String) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TextStyle(color = MuzoColors.Text, fontSize = 17.sp),
        cursorBrush = SolidColor(MuzoColors.Text),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
        decorationBox = { inner ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MuzoColors.Field)
                    .border(1.dp, MuzoColors.Divider, RoundedCornerShape(20.dp))
                    .padding(horizontal = 16.dp),
            ) {
                Icon(painterResource(R.drawable.search_outline), contentDescription = null, tint = MuzoColors.Muted, modifier = Modifier.size(22.dp))
                Box(Modifier.weight(1f).padding(start = 12.dp)) {
                    if (value.isEmpty()) Text(placeholder, color = MuzoColors.Muted, fontSize = 17.sp, maxLines = 1)
                    inner()
                }
            }
        },
    )
}
