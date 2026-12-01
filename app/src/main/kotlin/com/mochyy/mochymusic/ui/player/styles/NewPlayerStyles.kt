package com.mochyy.mochymusic.ui.player.styles

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.mochyy.mochymusic.LocalPlayerConnection
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.PlayerStyle
import com.mochyy.mochymusic.constants.PlayerPaperModulesKey
import com.mochyy.mochymusic.constants.PlayerStackModulesKey
import com.mochyy.mochymusic.ui.utils.AppMotion
import com.mochyy.mochymusic.utils.makeTimeString
import com.mochyy.mochymusic.utils.rememberPreference
import kotlinx.coroutines.flow.collectLatest

private val StyleEase = FastOutSlowInEasing
private const val SwapMs = 340

private fun motionOff(): Boolean = AppMotion.durationScale.scaleFactor == 0f

/**
 * 0..1 and back, about every four seconds, only while [running]: the player open, the song
 * playing and motion allowed. Read inside graphicsLayer/draw, so nothing recomposes per frame,
 * and the loop ends the moment the player folds or pauses.
 */
@Composable
private fun rememberBreath(running: Boolean): () -> Float {
    val value = remember { mutableFloatStateOf(0f) }
    val showing = rememberStyleShowing()
    LaunchedEffect(running, showing) {
        if (!running) {
            value.floatValue = 0f
            return@LaunchedEffect
        }
        snapshotFlow { showing() && !motionOff() }.collectLatest { on ->
            if (!on) return@collectLatest
            while (true) {
                androidx.compose.runtime.withFrameNanos { t ->
                    val phase = ((t / 1_000_000L) % 4000L) / 4000f
                    value.floatValue = (1f - kotlin.math.cos(phase * 2f * Math.PI.toFloat())) / 2f
                }
            }
        }
    }
    return remember { { value.floatValue } }
}

@Composable
private fun rememberIsPlaying(): Boolean {
    val connection = LocalPlayerConnection.current ?: return false
    val transport by connection.uiState.transportState.collectAsState()
    return transport.isPlaying
}

/** a thin seek line: tap or drag to seek; the played part is drawn from the live position, never recomposed */
@Composable
private fun SeekLine(tones: StyleTones, position: LivePosition, duration: Long, preview: Boolean, modifier: Modifier = Modifier) {
    val connection = LocalPlayerConnection.current
    var drag by remember { mutableStateOf<Float?>(null) }
    val currentDuration by rememberUpdatedState(duration)
    Column(modifier) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(28.dp)
                .then(
                    if (preview || connection == null) Modifier else Modifier
                        .pointerInput(Unit) {
                            detectTapGestures { o -> connection.seekTo((o.x / size.width * currentDuration).toLong()) }
                        }
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onDragEnd = { drag?.let { connection.seekTo((it * currentDuration).toLong()) }; drag = null },
                                onDragCancel = { drag = null },
                            ) { change, _ -> drag = (change.position.x / size.width).coerceIn(0f, 1f) }
                        },
                ),
        ) {
            val f = drag ?: if (duration > 0) (position.positionMs().toFloat() / duration).coerceIn(0f, 1f) else 0f
            val h = if (drag != null) 6.dp.toPx() else 4.dp.toPx()
            val top = (size.height - h) / 2
            drawRoundRect(tones.inkSoft.copy(alpha = 0.25f), Offset(0f, top), Size(size.width, h), CornerRadius(h / 2))
            drawRoundRect(tones.ink, Offset(0f, top), Size(size.width * f, h), CornerRadius(h / 2))
        }
        Row(Modifier.fillMaxWidth()) {
            val played = rememberPlayedSeconds(position)
            Text(makeTimeString(played * 1000), color = tones.inkSoft, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Text(makeTimeString(duration), color = tones.inkSoft, fontSize = 12.sp)
        }
    }
}

@Composable
private fun TitleBlock(track: StyleTrack, tones: StyleTones, center: Boolean, big: Boolean) {
    val align = if (center) TextAlign.Center else TextAlign.Start
    Column(Modifier.fillMaxWidth(), horizontalAlignment = if (center) Alignment.CenterHorizontally else Alignment.Start) {
        Text(
            track.title,
            color = tones.ink,
            fontSize = if (big) 26.sp else 22.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = align,
        )
        Text(track.artist, color = tones.inkSoft, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = align)
    }
}

@Composable
private fun LyricLine(tones: StyleTones, position: LivePosition, preview: Boolean, center: Boolean) {
    val lyrics = rememberStyleLyrics(readings = !preview)
    val lines = lyrics.lines
    val offset = position.withLyricsOffset()
    val index by remember(lines, offset) {
        derivedStateOf { if (lines.isEmpty()) -1 else lines.indexOfLast { it.time <= offset.positionMs() } }
    }
    val text = lines.getOrNull(index)?.text?.takeIf { it.isNotBlank() } ?: "♪"
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            (fadeIn(tween(SwapMs, easing = StyleEase)) + slideInVertically(tween(SwapMs, easing = StyleEase)) { it / 3 }) togetherWith
                fadeOut(tween(SwapMs / 2))
        },
        label = "lyric-line",
        modifier = Modifier.fillMaxWidth(),
    ) { line ->
        Text(
            line,
            color = tones.ink,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = if (center) TextAlign.Center else TextAlign.Start,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun QueuePeek(tones: StyleTones, center: Boolean) {
    val connection = LocalPlayerConnection.current ?: return
    val queue by connection.queueSnapshot.collectAsState()
    val next = queue.items.getOrNull(queue.currentIndex + 1) ?: return
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (center) Arrangement.Center else Arrangement.Start,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(stringResource(R.string.player_up_next), color = tones.inkSoft, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.size(8.dp))
        Text("${next.title} · ${next.artist}", color = tones.ink, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Cover(url: String?, corner: Dp, modifier: Modifier = Modifier) {
    AsyncImage(
        model = url,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier.clip(RoundedCornerShape(corner)),
    )
}

// ---- Halo: the modern one ----------------------------------------------------------------

/**
 * A big rounded cover floating in a glow of its own colour that breathes while the song plays,
 * the title under it and the transport in one glass bar. Sideways, the cover takes the left half.
 */
object StyleEditor {
    var open by androidx.compose.runtime.mutableStateOf(false)
}

val EditableStyles = setOf(PlayerStyle.HALO, PlayerStyle.AURORA, PlayerStyle.PULSE, PlayerStyle.PAPER, PlayerStyle.STACK, PlayerStyle.CUSTOM)

@Composable
private fun rememberStyleModules(style: PlayerStyle, fallback: List<ModuleSlot>): Pair<List<ModuleSlot>, (List<ModuleSlot>) -> Unit> {
    val key = remember(style) { androidx.datastore.preferences.core.stringPreferencesKey("playerModules_${style.name}") }
    val (stored, store) = rememberPreference(key, "")
    val slots = remember(stored) { PlayerModules.parse(stored, fallback) }
    return slots to { next: List<ModuleSlot> -> store(PlayerModules.serialize(next)) }
}

@Composable
private fun ColumnScope.ModuleDetails(
    shown: List<PlayerModule>,
    track: StyleTrack,
    tones: StyleTones,
    position: LivePosition,
    duration: Long,
    preview: Boolean,
    center: Boolean,
    big: Boolean,
    slots: List<ModuleSlot> = emptyList(),
    transport: @Composable () -> Unit,
) {
    var first = true
    for (module in shown) {
        if (module == PlayerModule.COVER || module == PlayerModule.VISUAL) continue
        if (!first) Spacer(Modifier.height(16.dp))
        first = false
        val slot = PlayerModules.slotOf(slots, module)
        val here = when (slot.align) {
            ModuleAlign.Start -> false
            ModuleAlign.Center -> true
            ModuleAlign.End -> center
            ModuleAlign.Default -> center
        }
        SlotBox(slot, center) {
            when (module) {
                PlayerModule.TITLE -> TitleBlock(track, tones, center = here, big = big)
                PlayerModule.SEEK -> SeekLine(tones, position, duration, preview)
                PlayerModule.CONTROLS -> transport()
                PlayerModule.LYRICS -> LyricLine(tones, position, preview, center = here)
                PlayerModule.QUEUE -> QueuePeek(tones, center = here)
            }
        }
    }
}

/** one part in its row: held to the listener's side and grown or shrunk around that side, without moving the parts around it */
@Composable
private fun SlotBox(slot: ModuleSlot, center: Boolean, content: @Composable () -> Unit) {
    val alignment = when (slot.align) {
        ModuleAlign.Start -> Alignment.CenterStart
        ModuleAlign.Center -> Alignment.Center
        ModuleAlign.End -> Alignment.CenterEnd
        ModuleAlign.Default -> if (center) Alignment.Center else Alignment.CenterStart
    }
    val origin = when (alignment) {
        Alignment.CenterStart -> androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
        Alignment.CenterEnd -> androidx.compose.ui.graphics.TransformOrigin(1f, 0.5f)
        else -> androidx.compose.ui.graphics.TransformOrigin.Center
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = alignment) {
        Box(
            Modifier.graphicsLayer {
                scaleX = slot.size
                scaleY = slot.size
                transformOrigin = origin
            },
        ) { content() }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.StyleModuleEditor(
    slots: List<ModuleSlot>,
    tones: StyleTones,
    bottom: Dp,
    preview: Boolean,
    onChange: (List<ModuleSlot>) -> Unit,
) {
    AnimatedVisibility(
        visible = StyleEditor.open && !preview,
        enter = fadeIn(tween(SwapMs, easing = StyleEase)) + slideInVertically(tween(SwapMs, easing = StyleEase)) { it / 4 },
        exit = fadeOut(tween(SwapMs / 2)) + slideOutVertically(tween(SwapMs, easing = StyleEase)) { it / 4 },
        modifier = Modifier.align(Alignment.BottomCenter),
    ) {
        ModuleSheet(slots = slots, tones = tones, bottom = bottom, onChange = onChange, onDone = { StyleEditor.open = false })
    }
}

@Composable
internal fun HaloPlayerStyle(actions: StyleActions, modifier: Modifier, preview: Boolean) {
    val tones = rememberStyleTones()
    val track = rememberStyleTrack()
    val position = rememberLivePosition(animated = !preview)
    val duration = rememberDurationMs()
    val breath = rememberBreath(running = !preview && rememberIsPlaying())
    val (slots, setSlots) = rememberStyleModules(PlayerStyle.HALO, PlayerModules.HaloDefault)
    val shown = remember(slots) { PlayerModules.shown(slots) }
    val editLabel = stringResource(R.string.player_edit_layout)
    StyleFrame(
        preview = preview,
        modifier = modifier,
        tones = tones,
        background = { Box(Modifier.fillMaxSize().background(tones.remaining)) },
    ) { landscape, menuOpen, setMenuOpen ->
        val insets = styleInsets(landscape)
        val cover: @Composable (Modifier) -> Unit = { m ->
            Box(m, contentAlignment = Alignment.Center) {
                if (PlayerModule.VISUAL in shown) Box(
                    Modifier
                        .fillMaxSize(0.92f)
                        .graphicsLayer {
                            val s = 1f + 0.06f * breath()
                            scaleX = s
                            scaleY = s
                            alpha = 0.55f + 0.25f * breath()
                        }
                        .blur(48.dp)
                        .background(Brush.radialGradient(listOf(tones.played, Color.Transparent)), CircleShape),
                )
                Cover(
                    track.artwork,
                    28.dp,
                    Modifier
                        .fillMaxSize(0.82f)
                        .aspectRatio(1f)
                        .graphicsLayer {
                            val s = 1f + 0.015f * breath()
                            scaleX = s
                            scaleY = s
                        },
                )
            }
        }
        val details: @Composable ColumnScope.() -> Unit = {
            ModuleDetails(shown, track, tones, position, duration, preview, center = !landscape, big = true, slots = slots) {
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(tones.chip)
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                ) {
                    TransportCircles(tones = tones, size = 52.dp, spacing = 18.dp)
                }
            }
        }
        if (landscape) {
            Row(
                Modifier.fillMaxSize().padding(start = insets.start + 24.dp, end = insets.end + 24.dp, top = 24.dp, bottom = insets.bottom + 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (PlayerModule.COVER in shown) {
                    cover(Modifier.fillMaxHeight(PlayerModules.slotOf(slots, PlayerModule.COVER).size.coerceIn(0.4f, 1f)).aspectRatio(1f))
                    Spacer(Modifier.size(24.dp))
                }
                Column(Modifier.weight(1f), content = details)
            }
        } else {
            Column(
                Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = insets.top + 64.dp, bottom = insets.bottom + 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (PlayerModule.COVER in shown) cover(Modifier.fillMaxWidth(PlayerModules.slotOf(slots, PlayerModule.COVER).size.coerceIn(0.4f, 1f)).weight(1f).widthIn(max = 560.dp)) else Spacer(Modifier.weight(1f))
                Spacer(Modifier.height(20.dp))
                Column(Modifier.widthIn(max = 560.dp), content = details)
            }
        }
        StyleMenu(
            open = menuOpen, onOpenChange = setMenuOpen, tones = tones, actions = actions,
            atBottom = false, end = 20.dp + insets.end, edge = if (landscape) 16.dp else insets.top + 16.dp,
            buttonSize = 40.dp, queue = true,
            extras = if (preview) emptyList() else listOf(StyleMenuExtra(label = editLabel, icon = R.drawable.tune) { StyleEditor.open = true }),
        )
        StyleModuleEditor(slots, tones, insets.bottom, preview, setSlots)
    }
}

// ---- Paper and Stack: the minimal, modular ones -------------------------------------------

/**
 * The two minimal styles, built from [PlayerModule]s the listener switches on, off and orders
 * from the style's own menu ("Edit layout"). Paper: plain black, everything centred. Stack: the
 * cover's quiet tone, everything flush left in one column. The layout is kept as one string
 * preference per style and swaps in with a short fade when it changes.
 */
@Composable
internal fun ModularPlayerStyle(style: PlayerStyle, actions: StyleActions, modifier: Modifier, preview: Boolean) {
    val paper = style == PlayerStyle.PAPER
    val base = rememberStyleTones()
    val tones = if (paper) {
        remember { StyleTones(played = Color.White, remaining = Color.Black, ink = Color.White, inkSoft = Color.White.copy(alpha = 0.62f), chip = Color.White.copy(alpha = 0.12f)) }
    } else base
    val track = rememberStyleTrack()
    val position = rememberLivePosition(animated = !preview)
    val duration = rememberDurationMs()
    val (stored, store) = rememberPreference(if (paper) PlayerPaperModulesKey else PlayerStackModulesKey, "")
    val fallback = if (paper) PlayerModules.PaperDefault else PlayerModules.StackDefault
    val slots = remember(stored) { PlayerModules.parse(stored, fallback) }
    val shown = remember(slots) { PlayerModules.shown(slots) }
    val editLabel = stringResource(R.string.player_edit_layout)
    StyleFrame(
        preview = preview,
        modifier = modifier,
        tones = tones,
        background = { Box(Modifier.fillMaxSize().background(tones.remaining)) },
    ) { landscape, menuOpen, setMenuOpen ->
        val insets = styleInsets(landscape)
        AnimatedContent(
            targetState = shown,
            transitionSpec = { fadeIn(tween(SwapMs, easing = StyleEase)) togetherWith fadeOut(tween(SwapMs / 2, easing = StyleEase)) },
            label = "modules",
            modifier = Modifier.fillMaxSize(),
        ) { modules ->
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(
                        start = insets.start + 28.dp,
                        end = insets.end + 28.dp,
                        top = (if (landscape) 16.dp else insets.top + 64.dp),
                        bottom = insets.bottom + 24.dp,
                    ),
                horizontalAlignment = if (paper) Alignment.CenterHorizontally else Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(if (paper) 18.dp else 22.dp, if (PlayerModule.COVER in modules) Alignment.Top else Alignment.CenterVertically),
            ) {
                for (module in modules) {
                    when (module) {
                        PlayerModule.COVER -> BoxWithConstraints(
                            Modifier.fillMaxWidth().weight(1f),
                            contentAlignment = if (paper) Alignment.Center else Alignment.CenterStart,
                        ) {
                            val side = minOf(maxWidth, maxHeight, 520.dp) * PlayerModules.slotOf(slots, PlayerModule.COVER).size.coerceAtMost(1f)
                            Cover(track.artwork, if (paper) 6.dp else 18.dp, Modifier.size(side))
                        }
                        PlayerModule.TITLE -> SlotBox(PlayerModules.slotOf(slots, module), paper) { TitleBlock(track, tones, center = paper, big = !paper) }
                        PlayerModule.SEEK -> SlotBox(PlayerModules.slotOf(slots, module), paper) { SeekLine(tones, position, duration, preview, Modifier.widthIn(max = 560.dp)) }
                        PlayerModule.CONTROLS -> SlotBox(PlayerModules.slotOf(slots, module), paper) { TransportCircles(tones = tones, size = if (paper) 44.dp else 50.dp, spacing = if (paper) 24.dp else 14.dp) }
                        PlayerModule.LYRICS -> SlotBox(PlayerModules.slotOf(slots, module), paper) { LyricLine(tones, position, preview, center = paper) }
                        PlayerModule.QUEUE -> SlotBox(PlayerModules.slotOf(slots, module), paper) { QueuePeek(tones, center = paper) }
                        PlayerModule.VISUAL -> Unit
                    }
                }
            }
        }
        StyleMenu(
            open = menuOpen, onOpenChange = setMenuOpen, tones = tones, actions = actions,
            atBottom = false, end = 20.dp + insets.end, edge = if (landscape) 16.dp else insets.top + 16.dp,
            buttonSize = 36.dp, queue = true,
            extras = if (preview) emptyList() else listOf(StyleMenuExtra(label = editLabel, icon = R.drawable.tune) { StyleEditor.open = true }),
        )
        AnimatedVisibility(
            visible = StyleEditor.open && !preview,
            enter = fadeIn(tween(SwapMs, easing = StyleEase)) + slideInVertically(tween(SwapMs, easing = StyleEase)) { it / 4 },
            exit = fadeOut(tween(SwapMs / 2)) + slideOutVertically(tween(SwapMs, easing = StyleEase)) { it / 4 },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            ModuleSheet(
                slots = slots,
                tones = tones,
                bottom = insets.bottom,
                onChange = { store(PlayerModules.serialize(it)) },
                onDone = { StyleEditor.open = false },
            )
        }
    }
}

@Composable
private fun ModuleSheet(slots: List<ModuleSlot>, tones: StyleTones, bottom: Dp, onChange: (List<ModuleSlot>) -> Unit, onDone: () -> Unit) {
    val current by rememberUpdatedState(slots)
    Column(
        Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(com.mochyy.mochymusic.ui.screens.muzo.MuzoColors.Surface)
            .padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = bottom + 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.player_edit_layout), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            SheetIcon(R.drawable.check, stringResource(R.string.player_layout_done), onDone)
        }
        Spacer(Modifier.height(8.dp))
        var openOptions by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<PlayerModule?>(null) }
        LazyColumn(Modifier.heightIn(max = 420.dp)) {
            items(slots, key = { it.module.key }) { slot ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .animateItem(placementSpec = tween(SwapMs, easing = StyleEase))
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                ) {
                    Text(
                        stringResource(slot.module.label()),
                        color = Color.White,
                        fontSize = 17.sp,
                        modifier = Modifier.weight(1f).clickable { openOptions = if (openOptions == slot.module) null else slot.module },
                    )
                    SheetIcon(R.drawable.arrow_upward, stringResource(R.string.player_layout_move_up)) { onChange(PlayerModules.move(current, slot.module, -1)) }
                    SheetIcon(R.drawable.arrow_downward, stringResource(R.string.player_layout_move_down)) { onChange(PlayerModules.move(current, slot.module, 1)) }
                    Switch(
                        checked = slot.on,
                        onCheckedChange = { onChange(PlayerModules.toggle(current, slot.module)) },
                        colors = SwitchDefaults.colors(checkedTrackColor = com.mochyy.mochymusic.ui.screens.muzo.MuzoColors.Selected),
                    )
                }
                if (openOptions == slot.module && slot.module != PlayerModule.VISUAL) {
                    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                        androidx.compose.material3.Slider(
                            value = slot.size,
                            onValueChange = { onChange(PlayerModules.resize(current, slot.module, it)) },
                            valueRange = PlayerModules.MinSize..PlayerModules.MaxSize,
                            colors = androidx.compose.material3.SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (a in ModuleAlign.entries) {
                                val on = slot.align == a
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .heightIn(min = 40.dp)
                                        .clip(CircleShape)
                                        .background(if (on) Color.White else com.mochyy.mochymusic.ui.screens.muzo.MuzoColors.Raised)
                                        .clickable { onChange(PlayerModules.realign(current, slot.module, a)) }
                                        .padding(horizontal = 14.dp),
                                ) {
                                    Text(stringResource(a.label()), color = if (on) Color.Black else Color.White, fontSize = 14.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetIcon(icon: Int, description: String, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onClick),
    ) {
        Icon(painterResource(icon), contentDescription = description, tint = Color.White, modifier = Modifier.size(22.dp))
    }
}

private fun PlayerModule.label(): Int = when (this) {
    PlayerModule.COVER -> R.string.player_module_cover
    PlayerModule.TITLE -> R.string.player_module_title
    PlayerModule.SEEK -> R.string.player_module_seek
    PlayerModule.CONTROLS -> R.string.player_module_controls
    PlayerModule.LYRICS -> R.string.player_module_lyrics
    PlayerModule.QUEUE -> R.string.player_module_queue
    PlayerModule.VISUAL -> R.string.player_module_visual
}

// ---- Aurora and Pulse: the modern ones, drawn with Phosphor icons (MIT) ---------------------

@Composable
private fun rememberDrift(running: Boolean, periodMs: Long): () -> Float {
    val value = remember { mutableFloatStateOf(0f) }
    val showing = rememberStyleShowing()
    LaunchedEffect(running, showing) {
        if (!running) return@LaunchedEffect
        snapshotFlow { showing() && !motionOff() }.collectLatest { on ->
            if (!on) return@collectLatest
            while (true) {
                androidx.compose.runtime.withFrameNanos { t ->
                    value.floatValue = ((t / 1_000_000L) % periodMs) / periodMs.toFloat()
                }
            }
        }
    }
    return remember { { value.floatValue } }
}

@Composable
private fun PhosphorTransport(tones: StyleTones, size: Dp, preview: Boolean) {
    val connection = LocalPlayerConnection.current
    val playing = rememberIsPlaying()
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(size / 2)) {
        PhosphorButton(R.drawable.ph_skip_back_fill, tones, size * 0.8f, preview) { connection?.seekToPrevious() }
        PhosphorButton(
            if (playing) R.drawable.ph_pause_fill else R.drawable.ph_play_fill,
            tones, size, preview, filled = true,
        ) { connection?.togglePlayPause() }
        PhosphorButton(R.drawable.ph_skip_forward_fill, tones, size * 0.8f, preview) { connection?.seekToNext() }
    }
}

@Composable
private fun PhosphorButton(icon: Int, tones: StyleTones, size: Dp, preview: Boolean, filled: Boolean = false, onClick: () -> Unit) {
    val press = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        if (pressed && !motionOff()) 0.88f else 1f,
        androidx.compose.animation.core.spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "ph-press",
    )
    Box(
        Modifier
            .size(size)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(if (filled) tones.ink else Color.Transparent)
            .clickable(interactionSource = press, indication = null, enabled = !preview, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.animation.Crossfade(icon, label = "ph-icon") { res ->
            Icon(painterResource(res), null, tint = if (filled) tones.remaining else tones.ink, modifier = Modifier.size(size * 0.46f))
        }
    }
}

@Composable
private fun ModernLayout(
    landscape: Boolean,
    insets: StyleInsets,
    coverMax: Dp,
    cover: @Composable (Modifier) -> Unit,
    coverScale: Float = 1f,
    details: @Composable ColumnScope.() -> Unit,
) {
    if (landscape) {
        Row(
            Modifier.fillMaxSize().padding(start = insets.start + 24.dp, end = insets.end + 24.dp, top = 24.dp, bottom = insets.bottom + 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            cover(Modifier.fillMaxHeight(coverScale.coerceIn(0.4f, 1f)))
            Spacer(Modifier.size(28.dp))
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, content = details)
        }
    } else {
        Column(
            Modifier.fillMaxSize().padding(start = 28.dp, end = 28.dp, top = insets.top + 72.dp, bottom = insets.bottom + 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.fillMaxWidth().weight(1f).widthIn(max = coverMax), contentAlignment = Alignment.Center) { cover(Modifier.fillMaxWidth(coverScale.coerceIn(0.4f, 1f))) }
            Spacer(Modifier.height(24.dp))
            Column(Modifier.widthIn(max = 560.dp), horizontalAlignment = Alignment.CenterHorizontally, content = details)
        }
    }
}

@Composable
internal fun AuroraPlayerStyle(actions: StyleActions, modifier: Modifier, preview: Boolean) {
    val tones = rememberStyleTones()
    val track = rememberStyleTrack()
    val position = rememberLivePosition(animated = !preview)
    val duration = rememberDurationMs()
    val (slots, setSlots) = rememberStyleModules(PlayerStyle.AURORA, PlayerModules.AuroraDefault)
    val shown = remember(slots) { PlayerModules.shown(slots) }
    val editLabel = stringResource(R.string.player_edit_layout)
    val drift = rememberDrift(running = !preview && rememberIsPlaying() && PlayerModule.VISUAL in shown, periodMs = 12_000L)
    StyleFrame(
        preview = preview,
        modifier = modifier,
        tones = tones,
        background = {
            if (PlayerModule.VISUAL !in shown) Box(Modifier.fillMaxSize().background(tones.remaining)) else Canvas(Modifier.fillMaxSize().background(tones.remaining).blur(64.dp)) {
                val t = drift() * 2f * Math.PI.toFloat()
                val r = size.maxDimension * 0.55f
                listOf(tones.played to 0f, tones.ink.copy(alpha = 0.35f) to 2.1f, tones.chip to 4.2f).forEach { (c, p) ->
                    val center = Offset(
                        size.width * (0.5f + 0.32f * kotlin.math.cos(t + p)),
                        size.height * (0.45f + 0.28f * kotlin.math.sin(t * 0.8f + p)),
                    )
                    drawCircle(Brush.radialGradient(listOf(c, Color.Transparent), center, r), r, center)
                }
            }
        },
    ) { landscape, menuOpen, setMenuOpen ->
        val insets = styleInsets(landscape)
        var tilt by remember { mutableStateOf(Offset.Zero) }
        ModernLayout(
            landscape, insets, 560.dp,
            coverScale = PlayerModules.slotOf(slots, PlayerModule.COVER).size,
            cover = { m ->
                if (PlayerModule.COVER in shown) Cover(
                    track.artwork,
                    32.dp,
                    m.aspectRatio(1f)
                        .pointerInput(preview) {
                            if (preview) return@pointerInput
                            detectDragGestures(
                                onDragEnd = { tilt = Offset.Zero },
                                onDragCancel = { tilt = Offset.Zero },
                            ) { _, d -> tilt = Offset((tilt.x + d.x / 20f).coerceIn(-12f, 12f), (tilt.y + d.y / 20f).coerceIn(-12f, 12f)) }
                        }
                        .graphicsLayer {
                            rotationY = if (motionOff()) 0f else tilt.x
                            rotationX = if (motionOff()) 0f else -tilt.y
                            cameraDistance = 12f * density
                        },
                )
            },
        ) {
            ModuleDetails(shown, track, tones, position, duration, preview, center = !landscape, big = true, slots = slots) {
                PhosphorTransport(tones, 64.dp, preview)
            }
        }
        StyleMenu(
            open = menuOpen, onOpenChange = setMenuOpen, tones = tones, actions = actions,
            atBottom = false, end = 20.dp + insets.end, edge = if (landscape) 16.dp else insets.top + 16.dp,
            buttonSize = 40.dp, queue = true,
            extras = if (preview) emptyList() else listOf(StyleMenuExtra(label = editLabel, icon = R.drawable.tune) { StyleEditor.open = true }),
        )
        StyleModuleEditor(slots, tones, insets.bottom, preview, setSlots)
    }
}

@Composable
internal fun PulsePlayerStyle(actions: StyleActions, modifier: Modifier, preview: Boolean) {
    val tones = rememberStyleTones()
    val track = rememberStyleTrack()
    val position = rememberLivePosition(animated = !preview)
    val duration = rememberDurationMs()
    val (slots, setSlots) = rememberStyleModules(PlayerStyle.PULSE, PlayerModules.PulseDefault)
    val shown = remember(slots) { PlayerModules.shown(slots) }
    val editLabel = stringResource(R.string.player_edit_layout)
    val breath = rememberBreath(running = !preview && rememberIsPlaying() && PlayerModule.VISUAL in shown)
    StyleFrame(
        preview = preview,
        modifier = modifier,
        tones = tones,
        background = { Box(Modifier.fillMaxSize().background(Color.Black)) },
    ) { landscape, menuOpen, setMenuOpen ->
        val insets = styleInsets(landscape)
        ModernLayout(
            landscape, insets, 480.dp,
            coverScale = PlayerModules.slotOf(slots, PlayerModule.COVER).size,
            cover = { m ->
                if (PlayerModule.COVER in shown || PlayerModule.VISUAL in shown) Box(m.aspectRatio(1f), contentAlignment = Alignment.Center) {
                    if (PlayerModule.VISUAL in shown) Box(
                        Modifier
                            .fillMaxSize(0.9f)
                            .graphicsLayer {
                                val s = 1f + 0.04f * breath()
                                scaleX = s
                                scaleY = s
                                alpha = 0.35f + 0.4f * breath()
                            }
                            .border(3.dp, tones.played, RoundedCornerShape(28.dp)),
                    )
                    if (PlayerModule.COVER in shown) Cover(track.artwork, 24.dp, Modifier.fillMaxSize(0.82f))
                }
            },
        ) {
            ModuleDetails(shown, track, tones, position, duration, preview, center = true, big = false, slots = slots) {
                PhosphorTransport(tones, 56.dp, preview)
            }
        }
        StyleMenu(
            open = menuOpen, onOpenChange = setMenuOpen, tones = tones, actions = actions,
            atBottom = false, end = 20.dp + insets.end, edge = if (landscape) 16.dp else insets.top + 16.dp,
            buttonSize = 40.dp, queue = true,
            extras = if (preview) emptyList() else listOf(StyleMenuExtra(label = editLabel, icon = R.drawable.tune) { StyleEditor.open = true }),
        )
        StyleModuleEditor(slots, tones, insets.bottom, preview, setSlots)
    }
}

private fun ModuleAlign.label(): Int = when (this) {
    ModuleAlign.Default -> R.string.player_align_default
    ModuleAlign.Start -> R.string.player_align_start
    ModuleAlign.Center -> R.string.player_align_center
    ModuleAlign.End -> R.string.player_align_end
}
