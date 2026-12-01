package com.mochyy.mochymusic.ui.screens.settings.sora

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.SettingsLayoutKey
import com.mochyy.mochymusic.ui.component.liquid.lightweightGlass
import com.mochyy.mochymusic.ui.motion.SoraMotion
import com.mochyy.mochymusic.ui.motion.pressDepth
import com.mochyy.mochymusic.ui.screens.muzo.MuzoColors
import com.mochyy.mochymusic.ui.screens.muzo.MuzoMaxWidth
import com.mochyy.mochymusic.ui.screens.muzo.MuzoPillButton
import com.mochyy.mochymusic.ui.screens.settings.integrations.IntegrationsRoute
import com.mochyy.mochymusic.ui.screens.settings.PlaybackSettingsRoute
import com.mochyy.mochymusic.ui.screens.settings.layout.ChevronStyle
import com.mochyy.mochymusic.ui.screens.settings.layout.Corners
import com.mochyy.mochymusic.ui.screens.settings.layout.Dividers
import com.mochyy.mochymusic.ui.screens.settings.layout.HeaderSize
import com.mochyy.mochymusic.ui.screens.settings.layout.IconPosition
import com.mochyy.mochymusic.ui.screens.settings.layout.PageStyle
import com.mochyy.mochymusic.ui.screens.settings.layout.SearchBarPlace
import com.mochyy.mochymusic.ui.screens.settings.layout.SettingsCatalog
import com.mochyy.mochymusic.ui.screens.settings.layout.SettingsItem
import com.mochyy.mochymusic.ui.screens.settings.layout.SettingsLayout
import com.mochyy.mochymusic.ui.screens.settings.layout.TileIcons
import com.mochyy.mochymusic.ui.screens.settings.layout.SettingsRenderSpec
import com.mochyy.mochymusic.ui.screens.settings.layout.ShapeChoice
import com.mochyy.mochymusic.ui.screens.settings.previews.AppBehaviourCategoryPreview
import com.mochyy.mochymusic.ui.screens.settings.previews.AudioLabCategoryPreview
import com.mochyy.mochymusic.ui.screens.settings.previews.CustomisationCategoryPreview
import com.mochyy.mochymusic.ui.screens.settings.previews.IntegrationsCategoryPreview
import com.mochyy.mochymusic.ui.screens.settings.previews.PlaybackCategoryPreview
import com.mochyy.mochymusic.ui.screens.settings.previews.StorageCategoryPreview
import com.mochyy.mochymusic.utils.rememberPreference

internal class SettingsTileSpec(
    val id: String,
    val title: Int,
    val summary: Int,
    val route: String,
    val art: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
)

internal val SettingsTileSpecs: Map<String, SettingsTileSpec> = listOf(
    SettingsTileSpec(SettingsCatalog.AudioLab, R.string.settings_audio_lab_category, R.string.sora_tile_audio_lab, "audio_lab") { AudioLabCategoryPreview() },
    SettingsTileSpec(SettingsCatalog.Playback, R.string.settings_playback_category, R.string.sora_tile_playback, PlaybackSettingsRoute) { PlaybackCategoryPreview() },
    SettingsTileSpec(SettingsCatalog.Behaviour, R.string.settings_app_behaviour, R.string.sora_tile_behaviour, "general_settings") { AppBehaviourCategoryPreview() },
    SettingsTileSpec(SettingsCatalog.Customisation, R.string.settings_customisation_category, R.string.sora_tile_customisation, "customisation_settings") { CustomisationCategoryPreview() },
    SettingsTileSpec(SettingsCatalog.Storage, R.string.storage, R.string.sora_tile_storage, "storage_settings") { StorageCategoryPreview() },
    SettingsTileSpec(SettingsCatalog.Integrations, R.string.integrations, R.string.sora_tile_integrations, IntegrationsRoute) { IntegrationsCategoryPreview() },
).associateBy { it.id }

private val TileGap = 12.dp
private val MinHalfTile = 160.dp

private fun Corners.shape(): Shape = when (this) {
    Corners.Soft -> RoundedCornerShape(14.dp)
    Corners.Rounded -> RoundedCornerShape(24.dp)
    Corners.Pill -> RoundedCornerShape(percent = 50)
}

internal fun ShapeChoice.shape(): Shape = when (this) {
    ShapeChoice.Circle -> CircleShape
    ShapeChoice.Squircle -> RoundedCornerShape(percent = 30)
    ShapeChoice.Rounded -> RoundedCornerShape(10.dp)
}

private fun PageStyle.iconShapeOrCorners(): Shape = iconShape?.shape() ?: corners.artShape()

private fun Corners.artShape(): Shape = when (this) {
    Corners.Soft -> RoundedCornerShape(10.dp)
    Corners.Rounded -> RoundedCornerShape(14.dp)
    Corners.Pill -> CircleShape
}

@Composable
internal fun rememberSettingsLayout(): Pair<SettingsLayout, (SettingsLayout) -> Unit> {
    val (raw, setRaw) = rememberPreference(SettingsLayoutKey, "")
    val layout = remember(raw) { SettingsLayout.decode(raw.ifBlank { null }, SettingsCatalog.tiles) }
    return layout to { next: SettingsLayout -> setRaw(next.encode()) }
}

@Composable
internal fun SoraSettingsHome(
    selected: String?,
    open: (String) -> Unit,
    editing: Boolean,
    onEditingChange: (Boolean) -> Unit,
    draft: SettingsLayout?,
    onDraftChange: (SettingsLayout) -> Unit,
    saved: SettingsLayout,
    modifier: Modifier = Modifier,
) {
    val sHaptics = com.mochyy.mochymusic.ui.component.rememberSettingsHaptics()
    val layout = draft ?: saved
    val style = layout.style
    Column(
        modifier = modifier.fillMaxWidth().widthIn(max = MuzoMaxWidth).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(TileGap),
    ) {
        AnimatedVisibility(
            visible = editing,
            enter = expandVertically(SoraMotion.move()) + fadeIn(SoraMotion.fade()),
            exit = shrinkVertically(SoraMotion.move()) + fadeOut(SoraMotion.fade()),
        ) {
            PageStyleCard(layout = layout, onChange = onDraftChange)
        }

        TileList(
            layout = layout,
            selected = selected,
            editing = editing,
            open = open,
            onLongPress = { if (!editing) { sHaptics.longPress(); onEditingChange(true) } },
            onChange = onDraftChange,
        )

        AnimatedVisibility(visible = !editing, enter = fadeIn(SoraMotion.fade()), exit = fadeOut(SoraMotion.fade())) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                MuzoPillButton(stringResource(R.string.sora_customise_page), false, { onEditingChange(true) })
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TileList(
    layout: SettingsLayout,
    selected: String?,
    editing: Boolean,
    open: (String) -> Unit,
    onLongPress: () -> Unit,
    onChange: (SettingsLayout) -> Unit,
) {
    val sHaptics = com.mochyy.mochymusic.ui.component.rememberSettingsHaptics()
    val style = layout.style
    val haptics = LocalHapticFeedback.current
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val halves = (maxWidth - TileGap) / 2 >= MinHalfTile
        val rows = remember(layout.items, halves, editing) { tileRows(layout.items, halves, editing) }
        val render = remember(style) { SettingsRenderSpec.from(style) }
        val gapPx = with(androidx.compose.ui.platform.LocalDensity.current) { render.rowGapDp.dp.toPx() }
        Column(verticalArrangement = Arrangement.spacedBy(render.rowGapDp.dp)) {
            rows.forEachIndexed { rowIndex, row ->
                androidx.compose.runtime.key(row.key) {
                    var dragY by remember { mutableFloatStateOf(0f) }
                    val latest by androidx.compose.runtime.rememberUpdatedState(layout)
                    val latestRows by androidx.compose.runtime.rememberUpdatedState(rows)
                    val firstItem = row.items.first()
                    var rowHeight by remember { mutableFloatStateOf(1f) }
                    val lift by animateFloatAsState(if (dragY != 0f) 1.03f else 1f, SoraMotion.move(), label = "tile-lift")
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(TileGap),
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (dragY != 0f) 1f else 0f)
                            .onSizeChanged { rowHeight = it.height.toFloat().coerceAtLeast(1f) }
                            .graphicsLayer {
                                translationY = dragY
                                scaleX = lift
                                scaleY = lift
                            }
                            .animateContentSize(SoraMotion.move())
                            .then(
                                if (editing) Modifier.pointerInput(row.key) {
                                    // the row follows the finger and lands once, when it's let go: moving it while
                                    // dragging re-pairs the rows, which tore the gesture down before
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { haptics.performHapticFeedback(HapticFeedbackType.LongPress) },
                                        onDragEnd = {
                                            val items = latest.items
                                            val from = items.indexOf(firstItem)
                                            val stride = rowHeight + gapPx
                                            val steps = kotlin.math.round(dragY / stride).toInt()
                                            val allRows = latestRows
                                            val here = allRows.indexOfFirst { firstItem in it.items }
                                            val target = allRows.getOrNull((here + steps).coerceIn(0, allRows.lastIndex))
                                            val to = when {
                                                target == null || steps == 0 -> from
                                                steps > 0 -> (target.firstIndex + target.items.size - 1).coerceAtMost(items.lastIndex)
                                                else -> target.firstIndex
                                            }
                                            dragY = 0f
                                            if (from >= 0 && to != from) {
                                                sHaptics.tick()
                                                onChange(latest.move(from, to))
                                            }
                                        },
                                        onDragCancel = { dragY = 0f },
                                    ) { change, amount ->
                                        change.consume()
                                        val before = kotlin.math.round(dragY / (rowHeight + gapPx))
                                        dragY += amount.y
                                        if (kotlin.math.round(dragY / (rowHeight + gapPx)) != before) sHaptics.tick()
                                    }
                                } else Modifier,
                            ),
                    ) {
                        row.items.forEach { item ->
                            when (item) {
                                is SettingsItem.CardBreak -> CardBreakRow(
                                    editing = editing,
                                    onRemove = { onChange(layout.removeCardBreak(item.uid)) },
                                    modifier = Modifier.weight(1f),
                                )
                                is SettingsItem.Tile -> {
                                    val spec = SettingsTileSpecs[item.id] ?: return@forEach
                                    SettingsTile(
                                        spec = spec,
                                        tile = item,
                                        style = style,
                                        half = item.span == 1 && halves,
                                        selected = selected == spec.route,
                                        editing = editing,
                                        onClick = { if (!editing) open(spec.route) },
                                        onLongPress = onLongPress,
                                        onResize = { sHaptics.tick(); onChange(layout.resize(item.id, if (item.span == 1) 2 else 1)) },
                                        onHide = { onChange(layout.toggleHidden(item.id)) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                        if (row.items.size == 1 && (row.items[0] as? SettingsItem.Tile)?.span == 1 && halves) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

private class TileRow(val key: String, val firstIndex: Int, val items: List<SettingsItem>)

private fun tileRows(items: List<SettingsItem>, halves: Boolean, editing: Boolean): List<TileRow> {
    val rows = mutableListOf<TileRow>()
    var i = 0
    while (i < items.size) {
        val item = items[i]
        if (item is SettingsItem.Tile && item.hidden && !editing) { i++; continue }
        val next = items.getOrNull(i + 1)
        if (halves && item is SettingsItem.Tile && item.span == 1 && next is SettingsItem.Tile && next.span == 1 && (!next.hidden || editing)) {
            rows += TileRow("${item.id}+${next.id}", i, listOf(item, next))
            i += 2
        } else {
            rows += TileRow(if (item is SettingsItem.Tile) item.id else "b${(item as SettingsItem.CardBreak).uid}", i, listOf(item))
            i++
        }
    }
    return rows
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SettingsTile(
    spec: SettingsTileSpec,
    tile: SettingsItem.Tile,
    style: PageStyle,
    half: Boolean,
    selected: Boolean,
    editing: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    onResize: () -> Unit,
    onHide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = style.corners.shape()
    val accent = style.tileIconColor?.let { androidx.compose.ui.graphics.Color(it) } ?: androidx.compose.material3.MaterialTheme.colorScheme.primary
    val fill by animateColorAsState(
        when {
            selected -> MuzoColors.Raised
            style.icons == TileIcons.Filled -> MuzoColors.Raised
            else -> MuzoColors.Surface
        },
        SoraMotion.fade(),
        label = "tile-fill",
    )
    val alpha by animateFloatAsState(if (tile.hidden) 0.4f else 1f, SoraMotion.fade(), label = "tile-hidden")
    Box(
        modifier = modifier
            .heightIn(min = if (half) 96.dp else 84.dp)
            .graphicsLayer { this.alpha = alpha }
            .pressDepth()
            .clip(shape)
            .background(fill)
            .then(if (style.dividers == Dividers.Thick) Modifier.border(BorderStroke(2.dp, MuzoColors.Divider), shape) else Modifier)
            .then(if (style.icons == TileIcons.Accent) Modifier.border(1.dp, accent.copy(alpha = 0.45f), shape) else Modifier)
            .then(if (editing) Modifier.clickable(onClick = onClick) else Modifier.combinedClickable(onClick = onClick, onLongClick = onLongPress)),
    ) {
        if (style.iconPosition == IconPosition.Above) {
            // the artwork sits above the tile's name, module-store style, instead of
            // squeezed into the row to the left of the text
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TileArtBanner(spec, style, if (half) 72.dp else 104.dp, accent)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(spec.title),
                            color = MuzoColors.Text,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (style.showSummaries) {
                            Text(
                                stringResource(spec.summary),
                                color = MuzoColors.Muted,
                                fontSize = 15.sp,
                                maxLines = if (half) 1 else 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (!editing) Chevron(style.chevron)
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                if (style.iconPosition == IconPosition.Start) TileArtSquare(spec, style, half, accent)
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text(
                        stringResource(spec.title),
                        color = MuzoColors.Text,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (style.showSummaries) {
                        Text(
                            stringResource(spec.summary),
                            color = MuzoColors.Muted,
                            fontSize = 15.sp,
                            maxLines = if (half) 1 else 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (style.iconPosition == IconPosition.End) TileArtSquare(spec, style, half, accent)
                if (!editing) Chevron(style.chevron)
            }
        }
        AnimatedVisibility(
            visible = editing,
            enter = scaleIn(SoraMotion.move(), initialScale = 0.6f) + fadeIn(SoraMotion.fade()),
            exit = scaleOut(SoraMotion.move(), targetScale = 0.6f) + fadeOut(SoraMotion.fade()),
            modifier = Modifier.align(Alignment.TopEnd),
        ) {
            Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                EditHandle(if (tile.hidden) R.drawable.add else R.drawable.more_vert, stringResource(if (tile.hidden) R.string.sora_tile_show else R.string.sora_tile_hide), onHide)
                EditHandle(R.drawable.fullscreen, stringResource(R.string.sora_tile_resize), onResize)
            }
        }
    }
}

@Composable
private fun TileArtSquare(spec: SettingsTileSpec, style: PageStyle, half: Boolean, accent: Color) {
    val size: Dp = if (half) 52.dp else 60.dp
    val washed = style.icons == TileIcons.Accent
    Box(
        modifier = Modifier
            .size(size)
            .clip(style.iconShapeOrCorners())
            .background(if (washed) accent.copy(alpha = 0.24f) else MuzoColors.Raised)
            .then(if (washed) Modifier.border(1.dp, accent.copy(alpha = 0.5f), style.iconShapeOrCorners()) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .requiredSize(150.dp)
                .graphicsLayer {
                    val s = size.toPx() / 150.dp.toPx()
                    scaleX = s
                    scaleY = s
                },
            contentAlignment = Alignment.Center,
        ) { spec.art(this) }
    }
}

@Composable
private fun TileArtBanner(spec: SettingsTileSpec, style: PageStyle, height: Dp, accent: Color) {
    val washed = style.icons == TileIcons.Accent
    val artShape = style.iconShapeOrCorners()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(artShape)
            .background(if (washed) accent.copy(alpha = 0.22f) else MuzoColors.Raised)
            .then(if (washed) Modifier.border(1.dp, accent.copy(alpha = 0.5f), artShape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .requiredSize(150.dp)
                .graphicsLayer {
                    val s = height.toPx() / 150.dp.toPx()
                    scaleX = s
                    scaleY = s
                },
            contentAlignment = Alignment.Center,
        ) { spec.art(this) }
    }
}

@Composable
private fun Chevron(chevron: ChevronStyle) {
    if (chevron == ChevronStyle.Hidden) return
    Box(
        modifier = Modifier
            .size(32.dp)
            .then(if (chevron == ChevronStyle.Circle) Modifier.clip(CircleShape).background(MuzoColors.Raised) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(R.drawable.navigate_next), null, tint = MuzoColors.Muted, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun EditHandle(icon: Int, description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(MuzoColors.Raised)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), description, tint = MuzoColors.Text, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun CardBreakRow(editing: Boolean, onRemove: () -> Unit, modifier: Modifier = Modifier) {
    if (!editing) {
        Spacer(modifier.height(8.dp))
        return
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(percent = 50))
            .background(MuzoColors.Field)
            .padding(start = 20.dp, end = 4.dp),
    ) {
        Text(stringResource(R.string.sora_card_break), color = MuzoColors.Muted, fontSize = 16.sp, modifier = Modifier.weight(1f))
        EditHandle(R.drawable.delete, stringResource(R.string.sora_card_break_remove), onRemove)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PageStyleCard(layout: SettingsLayout, onChange: (SettingsLayout) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(true) }
    val style = layout.style
    fun set(next: PageStyle) = onChange(layout.copy(style = next))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(MuzoColors.Field)
            .animateContentSize(SoraMotion.move())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.sora_page_style), color = MuzoColors.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Text(stringResource(R.string.sora_page_style_hint), color = MuzoColors.Muted, fontSize = 14.sp)
            }
            val turn by animateFloatAsState(if (expanded) 180f else 0f, SoraMotion.move(), label = "page-style-chevron")
            Icon(
                painterResource(R.drawable.expand_more),
                stringResource(if (expanded) R.string.sora_collapse else R.string.sora_expand),
                tint = MuzoColors.Text,
                modifier = Modifier.graphicsLayer { rotationZ = turn },
            )
        }
        if (!expanded) return@Column

        ChipGroup(R.string.sora_search_bar, SearchBarPlace.entries, style.searchBar, {
            when (it) {
                SearchBarPlace.Top -> R.string.sora_top
                SearchBarPlace.Bottom -> R.string.sora_bottom
                SearchBarPlace.InPage -> R.string.sora_in_page
                SearchBarPlace.Hidden -> R.string.sora_hidden
            }
        }) { set(style.copy(searchBar = it)) }
        ToggleRow(R.string.sora_glass_behind_bar, style.glassBehindBottomBar) { set(style.copy(glassBehindBottomBar = it)) }
        ToggleRow(
            R.string.sora_compact_search,
            style.compactSearchOnScroll,
            enabled = style.searchBar == SearchBarPlace.Top || style.searchBar == SearchBarPlace.Bottom,
        ) { set(style.copy(compactSearchOnScroll = it)) }

        Text(stringResource(R.string.sora_header), color = MuzoColors.Text, fontSize = 17.sp, fontWeight = FontWeight.Medium)
        androidx.compose.material3.OutlinedTextField(
            value = style.title,
            onValueChange = { set(style.copy(title = it.take(40))) },
            label = { Text(stringResource(R.string.sora_header_title)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        ChipGroup(null, HeaderSize.entries, style.header, { if (it == HeaderSize.Large) R.string.sora_large_header else R.string.sora_compact_header }) {
            set(style.copy(header = it))
        }
        ToggleRow(R.string.sora_show_title, style.showTitle) { set(style.copy(showTitle = it)) }
        ToggleRow(R.string.sora_show_avatar, style.showAvatar) { set(style.copy(showAvatar = it)) }
        if (style.showAvatar) ChipGroup(R.string.sora_avatar_shape, ShapeChoice.entries, style.avatarShape, {
            when (it) {
                ShapeChoice.Circle -> R.string.sora_shape_circle
                ShapeChoice.Squircle -> R.string.sora_shape_squircle
                ShapeChoice.Rounded -> R.string.sora_shape_rounded
            }
        }) { set(style.copy(avatarShape = it)) }
        ToggleRow(R.string.sora_show_greeting, style.showGreeting) { set(style.copy(showGreeting = it)) }

        Text(stringResource(R.string.sora_tiles), color = MuzoColors.Text, fontSize = 17.sp, fontWeight = FontWeight.Medium)
        ToggleRow(R.string.sora_show_summaries, style.showSummaries) { set(style.copy(showSummaries = it)) }
        ChipGroup(R.string.sora_icons, TileIcons.entries, style.icons, {
            when (it) {
                TileIcons.Accent -> R.string.sora_accent
                TileIcons.Plain -> R.string.sora_plain
                TileIcons.Filled -> R.string.sora_filled
            }
        }) { set(style.copy(icons = it)) }
        ChipGroup(R.string.sora_icon_position, IconPosition.entries, style.iconPosition, {
            when (it) {
                IconPosition.Above -> R.string.sora_icon_above
                IconPosition.Start -> R.string.sora_icon_start
                IconPosition.End -> R.string.sora_icon_end
            }
        }) { set(style.copy(iconPosition = it)) }
        ChipGroup(R.string.sora_icon_shape, listOf<ShapeChoice?>(null) + ShapeChoice.entries, style.iconShape, {
            when (it) {
                null -> R.string.sora_follow_corners
                ShapeChoice.Circle -> R.string.sora_shape_circle
                ShapeChoice.Squircle -> R.string.sora_shape_squircle
                ShapeChoice.Rounded -> R.string.sora_shape_rounded
            }
        }) { set(style.copy(iconShape = it)) }
        ChipGroup(R.string.sora_tile_icon_colour, TileIconColours, style.tileIconColor, {
            when (it) {
                null -> R.string.sora_follow_accent
                TileIconWhite -> R.string.sora_colour_white
                TileIconGrey -> R.string.sora_colour_grey
                else -> R.string.sora_colour_coral
            }
        }) { set(style.copy(tileIconColor = it)) }
        ChipGroup(R.string.sora_chevron, ChevronStyle.entries, style.chevron, {
            when (it) {
                ChevronStyle.Plain -> R.string.sora_plain
                ChevronStyle.Circle -> R.string.sora_on_a_circle
                ChevronStyle.Hidden -> R.string.sora_hidden
            }
        }) { set(style.copy(chevron = it)) }
        ChipGroup(R.string.sora_corners, Corners.entries, style.corners, {
            when (it) {
                Corners.Soft -> R.string.sora_soft
                Corners.Rounded -> R.string.sora_rounded
                Corners.Pill -> R.string.sora_pill
            }
        }) { set(style.copy(corners = it)) }
        ChipGroup(R.string.sora_dividers, listOf(Dividers.None, Dividers.Gap, Dividers.Thick, Dividers.SplitCards), style.dividers.let { if (it == Dividers.Inset || it == Dividers.Full) Dividers.Gap else it }, {
            when (it) {
                Dividers.None -> R.string.sora_none
                Dividers.Gap -> R.string.sora_gap
                Dividers.Inset -> R.string.sora_inset
                Dividers.Full -> R.string.sora_full
                Dividers.Thick -> R.string.sora_thick
                Dividers.SplitCards -> R.string.sora_split_cards
            }
        }) { set(style.copy(dividers = it)) }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinePill(R.drawable.add, R.string.sora_add_card_break) {
                onChange(layout.addCardBreak(layout.items.size, System.currentTimeMillis()))
            }
            OutlinePill(R.drawable.refresh, R.string.sora_reset_all) { onChange(layout.reset(SettingsCatalog.tiles)) }
        }
    }
}

private const val TileIconWhite = 0xFFFFFFFFL
private const val TileIconGrey = 0xFFA1A1A6L
private const val TileIconCoral = 0xFFFF8A80L
private val TileIconColours = listOf<Long?>(null, TileIconWhite, TileIconGrey, TileIconCoral)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChipGroup(label: Int?, options: List<T>, selected: T, labelOf: (T) -> Int, onSelect: (T) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (label != null) Text(stringResource(label), color = MuzoColors.Text, fontSize = 17.sp, fontWeight = FontWeight.Medium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            options.forEach { option -> SoraChip(stringResource(labelOf(option)), option == selected) { onSelect(option) } }
        }
    }
}

@Composable
internal fun SoraChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val sHaptics = com.mochyy.mochymusic.ui.component.rememberSettingsHaptics()
    val fill by animateColorAsState(if (selected) MuzoColors.Raised else Color.Transparent, SoraMotion.fade(), label = "chip-fill")
    val edge by animateColorAsState(if (selected) MuzoColors.Raised else MuzoColors.Selected, SoraMotion.fade(), label = "chip-edge")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(fill)
            .border(1.dp, edge, RoundedCornerShape(14.dp))
            .clickable { sHaptics.tick(); onClick() }
            .animateContentSize(SoraMotion.move())
            .padding(horizontal = 18.dp),
    ) {
        AnimatedVisibility(
            visible = selected,
            enter = scaleIn(SoraMotion.move(), initialScale = 0.6f) + fadeIn(SoraMotion.fade()),
            exit = scaleOut(SoraMotion.move(), targetScale = 0.6f) + fadeOut(SoraMotion.fade()),
        ) {
            Row {
                Icon(painterResource(R.drawable.check), null, tint = MuzoColors.Text, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
            }
        }
        Text(text, color = MuzoColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
private fun ToggleRow(label: Int, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(enabled = enabled) { onChange(!checked) }
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f },
    ) {
        Text(stringResource(label), color = MuzoColors.Text, fontSize = 17.sp, modifier = Modifier.weight(1f))
        com.mochyy.mochymusic.ui.component.AppSwitch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}

@Composable
private fun OutlinePill(icon: Int, label: Int, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(percent = 50))
            .border(1.dp, MuzoColors.Selected, RoundedCornerShape(percent = 50))
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp),
    ) {
        Icon(painterResource(icon), null, tint = MuzoColors.Text, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(stringResource(label), color = MuzoColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
internal fun SoraEditorBar(
    visible: Boolean,
    onDiscard: () -> Unit,
    onReset: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sHaptics = com.mochyy.mochymusic.ui.component.rememberSettingsHaptics()
    AnimatedVisibility(
        visible = visible,
        enter = scaleIn(SoraMotion.move(), initialScale = 0.92f) + fadeIn(SoraMotion.fade()),
        exit = scaleOut(SoraMotion.move(), targetScale = 0.92f) + fadeOut(SoraMotion.fade()),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .widthIn(max = MuzoMaxWidth)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .lightweightGlass(RoundedCornerShape(percent = 50), MuzoColors.Field)
                .padding(horizontal = 6.dp, vertical = 6.dp),
        ) {
            BarAction(R.drawable.close, R.string.sora_discard) { sHaptics.tick(); onDiscard() }
            BarAction(R.drawable.refresh, R.string.sora_reset) { sHaptics.tick(); onReset() }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(MuzoColors.Text)
                    .pressDepth()
                    .clickable { sHaptics.confirm(); onDone() }
                    .padding(horizontal = 16.dp),
            ) {
                Icon(painterResource(R.drawable.check), null, tint = MuzoColors.OnPrimary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.sora_done), color = MuzoColors.OnPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun BarAction(icon: Int, label: Int, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(percent = 50))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
    ) {
        Icon(painterResource(icon), null, tint = MuzoColors.Text, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(label), color = MuzoColors.Text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun SoraSettingsTitle(style: PageStyle) {
    val (accountName) = rememberPreference(com.mochyy.mochymusic.constants.AccountNameKey, "")
    // the greeting used to go blank for anyone whose Muzo name was the only one set;
    // the account in the header is whichever of the two is actually signed in
    val context = androidx.compose.ui.platform.LocalContext.current
    var muzoName by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    androidx.compose.runtime.LaunchedEffect(context) {
        muzoName = com.mochyy.mochymusic.muzo.muzoCachedUser(context)?.name
    }
    val shownName = accountName.ifBlank { muzoName.orEmpty() }
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.animateContentSize(SoraMotion.move()),
    ) {
        if (style.showGreeting && shownName.isNotBlank()) {
            Text(stringResource(R.string.sora_greeting, shownName), color = MuzoColors.Text, fontSize = 17.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (style.showTitle) {
            val large = style.header == HeaderSize.Large
            Text(
                style.title.ifBlank { stringResource(R.string.settings) },
                color = MuzoColors.Text,
                fontSize = if (large) 40.sp else 28.sp,
                lineHeight = if (large) 46.sp else 34.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

object ShapeChoiceShapes {
    fun ShapeChoice.toShape(): Shape = shape()
}
