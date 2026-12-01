package com.mochyy.mochymusic.ported.together.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.mochyy.mochymusic.ui.component.liquid.lightweightGlass
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.ported.together.TrackInfo
import com.mochyy.mochymusic.ported.together.UserInfo
import com.mochyy.mochymusic.ui.screens.muzo.MuzoArt
import com.mochyy.mochymusic.ui.screens.muzo.MuzoColors
import com.mochyy.mochymusic.ui.screens.muzo.MuzoGutter
import com.mochyy.mochymusic.ui.screens.muzo.MuzoRoundIconButton
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun ChatHeader(
    roomCode: String?,
    users: List<UserInfo>,
    motion: Boolean,
    onBack: () -> Unit,
    onMembers: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = MuzoGutter, vertical = 8.dp),
    ) {
        MuzoRoundIconButton(R.drawable.arrow_back_ios, stringResource(R.string.back_content_desc), onBack)
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .lightweightGlass(RoundedCornerShape(percent = 50), MuzoColors.Raised)
                    .padding(horizontal = 24.dp, vertical = 6.dp),
            ) {
                Text(
                    text = roomCode?.let { stringResource(R.string.listen_together_chat_room_title, it) }
                        ?: stringResource(R.string.ported_comments),
                    color = MuzoColors.Text,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val listening = users.count { it.isConnected }
                AnimatedContent(
                    targetState = listening,
                    transitionSpec = {
                        if (motion) {
                            (slideInVertically(tween(200)) { it } + fadeIn(tween(200))) togetherWith
                                (slideOutVertically(tween(200)) { -it } + fadeOut(tween(200)))
                        } else {
                            EnterTransition.None togetherWith ExitTransition.None
                        }
                    },
                    label = "listening",
                ) { n ->
                    Text(
                        text = pluralStringResource(R.plurals.listen_together_chat_listening, n, n),
                        color = MuzoColors.Muted,
                        fontSize = 15.sp,
                        maxLines = 1,
                    )
                }
            }
        }
        MemberStack(users, onMembers)
    }
}

@Composable
private fun MemberStack(users: List<UserInfo>, onClick: () -> Unit) {
    val label = stringResource(R.string.listen_together_chat_members)
    val shown = users.take(3)
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label },
    ) {
        if (shown.isEmpty()) {
            Box(Modifier.size(48.dp).clip(CircleShape).background(MuzoColors.Raised), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.group_outlined), contentDescription = null, tint = MuzoColors.Text, modifier = Modifier.size(24.dp))
            }
        } else {
            val avatar = 28
            val step = 10
            val start = (48 - (avatar + (shown.size - 1) * step)) / 2
            shown.forEachIndexed { i, user ->
                ChatAvatar(
                    userId = user.userId,
                    fallbackName = user.username,
                    size = avatar.dp,
                    outlined = true,
                    modifier = Modifier.align(Alignment.CenterStart).offset(x = (start + i * step).dp),
                )
            }
        }
    }
}

@Composable
internal fun NowPlayingStrip(track: TrackInfo?, motion: Boolean) {
    AnimatedContent(
        targetState = track,
        contentKey = { it?.id },
        transitionSpec = {
            if (motion) fadeIn(tween(200)) togetherWith fadeOut(tween(200)) else EnterTransition.None togetherWith ExitTransition.None
        },
        label = "now-playing",
    ) { current ->
        if (current == null) return@AnimatedContent
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .padding(horizontal = MuzoGutter)
                .padding(bottom = 8.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MuzoColors.Raised)
                .padding(8.dp),
        ) {
            MuzoArt(current.thumbnail, 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(current.title, color = MuzoColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = stringResource(R.string.listen_together_chat_now_playing_by, current.artist),
                    color = MuzoColors.Muted,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
internal fun DaySeparator(date: LocalDate, modifier: Modifier = Modifier) {
    val today = LocalDate.now()
    val label = when (date) {
        today -> stringResource(R.string.listen_together_chat_today)
        today.minusDays(1) -> stringResource(R.string.listen_together_chat_yesterday)
        else -> {
            val pattern = if (date.year == today.year) "EEE, d MMM" else "EEE, d MMM yyyy"
            remember(date, pattern) { date.format(DateTimeFormatter.ofPattern(pattern, Locale.getDefault())) }
        }
    }
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Text(label, color = MuzoColors.Muted, fontSize = 15.sp)
    }
}

@Composable
internal fun JumpToLatestButton(
    visible: Boolean,
    unseen: Int,
    motion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = if (motion) scaleIn(tween(180), initialScale = 0.8f) + fadeIn(tween(180)) else EnterTransition.None,
        exit = if (motion) scaleOut(tween(150), targetScale = 0.8f) + fadeOut(tween(150)) else ExitTransition.None,
        modifier = modifier,
    ) {
        val label = if (unseen > 0) {
            pluralStringResource(R.plurals.listen_together_chat_new_messages, unseen, unseen)
        } else {
            stringResource(R.string.listen_together_chat_jump_latest)
        }
        Box {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MuzoColors.Raised)
                    .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
                    .semantics { contentDescription = label },
            ) {
                Icon(painterResource(R.drawable.arrow_downward), contentDescription = null, tint = MuzoColors.Text, modifier = Modifier.size(22.dp))
            }
            if (unseen > 0) {
                Text(
                    text = if (unseen > 99) "99+" else unseen.toString(),
                    color = MuzoColors.OnPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-4).dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(MuzoColors.Text)
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                )
            }
        }
    }
}

@Composable
internal fun ComposerContextStrip(label: String, text: String, onCancel: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .padding(bottom = 8.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MuzoColors.Raised)
            .padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = MuzoColors.Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text, color = MuzoColors.Text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        val cancel = stringResource(android.R.string.cancel)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClickLabel = cancel, onClick = onCancel),
        ) {
            Icon(painterResource(R.drawable.close), contentDescription = cancel, tint = MuzoColors.Muted, modifier = Modifier.size(18.dp))
        }
    }
}

internal fun Modifier.arrival(animate: Boolean): Modifier = composed {
    val progress = remember { Animatable(if (animate) 0f else 1f) }
    val rise = with(LocalDensity.current) { 12.dp.toPx() }
    if (animate) {
        LaunchedEffect(Unit) { progress.animateTo(1f, tween(220, easing = FastOutSlowInEasing)) }
    }
    graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * rise
    }
}
