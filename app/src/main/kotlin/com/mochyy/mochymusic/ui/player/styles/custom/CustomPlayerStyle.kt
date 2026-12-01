package com.mochyy.mochymusic.ui.player.styles.custom

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mochyy.mochymusic.R
import com.mochyy.mochymusic.constants.CustomPlayerKey
import com.mochyy.mochymusic.modules.skin.ModuleStyle
import com.mochyy.mochymusic.modules.skin.SkinParser
import com.mochyy.mochymusic.ui.component.AppSwitch
import com.mochyy.mochymusic.ui.component.rememberSettingsHaptics
import com.mochyy.mochymusic.ui.player.styles.LocalModuleStyle
import com.mochyy.mochymusic.ui.player.styles.ModulePlayerStyle
import com.mochyy.mochymusic.ui.player.styles.StyleActions
import com.mochyy.mochymusic.ui.player.styles.StyleEditor
import com.mochyy.mochymusic.ui.screens.muzo.MuzoColors
import com.mochyy.mochymusic.utils.rememberPreference

@Composable
internal fun CustomPlayerStyle(actions: StyleActions, modifier: Modifier, preview: Boolean) {
    val (stored, store) = rememberPreference(CustomPlayerKey, "")
    val custom = remember(stored) { CustomPlayer.decode(stored) }
    val style = remember(custom) {
        SkinParser.parse(
            moduleId = "custom", moduleName = "Your own", player = custom.toSkinJson(),
            font = null, pages = null, files = null, base = null,
        )?.let { skin -> skin.players.firstOrNull()?.let { ModuleStyle("custom/main", skin, it, "Your own", null, emptyMap()) } }
    }
    Box(modifier.fillMaxSize()) {
        if (style != null) {
            CompositionLocalProvider(LocalModuleStyle provides style) { ModulePlayerStyle(actions, Modifier.fillMaxSize(), preview) }
        }
        AnimatedVisibility(
            visible = StyleEditor.open && !preview,
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            CustomEditorSheet(custom, onChange = { store(it.encode()) }, onDone = { StyleEditor.open = false })
        }
    }
}

@Composable
private fun CustomEditorSheet(custom: CustomPlayer, onChange: (CustomPlayer) -> Unit, onDone: () -> Unit) {
    val haptics = rememberSettingsHaptics()
    var selected by remember { mutableIntStateOf(0) }
    val index = selected.coerceIn(0, (custom.blocks.size - 1).coerceAtLeast(0))
    Column(
        Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .heightIn(max = 520.dp)
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(MuzoColors.Surface)
            .navigationBarsPadding()
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.custom_player_title), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Chip(stringResource(R.string.custom_player_reset), false) { haptics.tick(); onChange(CustomPlayer()); selected = 0 }
            Spacer(Modifier.width(8.dp))
            Chip(stringResource(R.string.player_layout_done), true) { haptics.confirm(); onDone() }
        }
        Spacer(Modifier.size(10.dp))
        ChipRow(CustomBackground.entries.map { it.name }, custom.background.ordinal) { haptics.tick(); onChange(custom.copy(background = CustomBackground.entries[it])) }
        Spacer(Modifier.size(10.dp))
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            custom.blocks.forEachIndexed { i, block ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (i == index) MuzoColors.Raised else Color.Transparent)
                        .clickable { haptics.tick(); selected = i }
                        .padding(horizontal = 12.dp),
                ) {
                    Text(block.kind.name, color = Color.White, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    IconAction(R.drawable.arrow_upward, stringResource(R.string.custom_player_up)) { haptics.tick(); onChange(custom.move(i, i - 1)); selected = (i - 1).coerceAtLeast(0) }
                    IconAction(R.drawable.arrow_downward, stringResource(R.string.custom_player_down)) { haptics.tick(); onChange(custom.move(i, i + 1)); selected = i + 1 }
                    IconAction(R.drawable.delete, stringResource(R.string.custom_player_remove)) { haptics.tick(); onChange(custom.remove(i)) }
                }
            }
            Spacer(Modifier.size(8.dp))
            Text(stringResource(R.string.custom_player_add), color = MuzoColors.Muted, fontSize = 13.sp)
            ChipRow(CustomKind.entries.map { it.name }, -1) { haptics.tick(); onChange(custom.add(CustomKind.entries[it])); selected = custom.blocks.size }
            custom.blocks.getOrNull(index)?.let { block ->
                Spacer(Modifier.size(12.dp))
                BlockPanel(block) { changed -> onChange(custom.update(index) { changed }) }
            }
            Spacer(Modifier.size(8.dp))
            Text(stringResource(R.string.custom_player_padding), color = MuzoColors.Muted, fontSize = 13.sp)
            ValueSlider(custom.padding, 0f..64f) { onChange(custom.copy(padding = it)) }
        }
    }
}

@Composable
private fun BlockPanel(block: CustomBlock, onChange: (CustomBlock) -> Unit) {
    val haptics = rememberSettingsHaptics()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Label(R.string.custom_player_size)
        ValueSlider(block.size, 0.5f..1.6f) { onChange(block.copy(size = it)) }
        Label(R.string.custom_player_align)
        ChipRow(CustomAlign.entries.map { it.name }, block.align.ordinal) { haptics.tick(); onChange(block.copy(align = CustomAlign.entries[it])) }
        Label(R.string.custom_player_colour)
        ChipRow(CustomColor.entries.map { it.name }, block.color.ordinal) { haptics.tick(); onChange(block.copy(color = CustomColor.entries[it])) }
        if (block.kind == com.mochyy.mochymusic.ui.player.styles.custom.CustomKind.Controls) {
            Label(R.string.custom_player_icon_colour)
            ChipRow(CustomColor.entries.map { it.name }, block.controlsIcon().ordinal) { haptics.tick(); onChange(block.copy(iconColor = CustomColor.entries[it])) }
        }
        CustomPlayer.VariantCount[block.kind]?.let { variants ->
            Label(R.string.custom_player_variant)
            ChipRow(variants, block.variant.coerceIn(0, variants.lastIndex)) { haptics.tick(); onChange(block.copy(variant = it)) }
        }
        if (block.kind in setOf(CustomKind.Cover, CustomKind.Shape)) {
            Label(R.string.custom_player_corner)
            ValueSlider(block.corner, 0f..80f) { onChange(block.copy(corner = it)) }
        }
        if (block.kind in setOf(CustomKind.Shape, CustomKind.Space, CustomKind.Visualizer)) {
            Label(R.string.custom_player_height)
            ValueSlider(block.height, 0f..200f) { onChange(block.copy(height = it)) }
        }
        if (block.kind in setOf(CustomKind.Cover, CustomKind.Progress, CustomKind.Space)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    stringResource(when (block.kind) { CustomKind.Cover -> R.string.custom_player_shadow; CustomKind.Progress -> R.string.custom_player_hide_times; else -> R.string.custom_player_grow }),
                    color = Color.White, fontSize = 16.sp, modifier = Modifier.weight(1f),
                )
                AppSwitch(checked = block.flag, onCheckedChange = { onChange(block.copy(flag = it)) })
            }
        }
    }
}

@Composable
private fun Label(text: Int) = Text(stringResource(text), color = MuzoColors.Muted, fontSize = 13.sp)

@Composable
private fun ValueSlider(value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Slider(
        value = value.coerceIn(range.start, range.endInclusive),
        onValueChange = onChange,
        valueRange = range,
        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = MuzoColors.Selected),
    )
}

@Composable
private fun ChipRow(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
        options.forEachIndexed { i, label -> Chip(label, i == selected) { onSelect(i) } }
    }
}

@Composable
private fun Chip(label: String, on: Boolean, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .heightIn(min = 40.dp)
            .clip(CircleShape)
            .background(if (on) Color.White else MuzoColors.Raised)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
    ) {
        Text(label, color = if (on) Color.Black else Color.White, fontSize = 14.sp)
    }
}

@Composable
private fun IconAction(icon: Int, description: String, onClick: () -> Unit) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onClick)) {
        Icon(painterResource(icon), contentDescription = description, tint = Color.White, modifier = Modifier.size(20.dp))
    }
}
