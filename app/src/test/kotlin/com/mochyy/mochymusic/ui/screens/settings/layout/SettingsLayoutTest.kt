package com.mochyy.mochymusic.ui.screens.settings.layout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsLayoutTest {

    private val catalog = listOf("playback", "equalizer", "player", "appearance")
    private fun ids(l: SettingsLayout) = l.items.map { (it as? SettingsItem.Tile)?.id ?: "|" }

    @Test
    fun defaultListsTheCatalogInOrder() =
        assertEquals(catalog, ids(SettingsLayout.defaultFor(catalog)))

    @Test
    fun moveReordersAndClampsTheTarget() {
        val l = SettingsLayout.defaultFor(catalog)
        assertEquals(listOf("equalizer", "player", "playback", "appearance"), ids(l.move(0, 2)))
        assertEquals(listOf("equalizer", "player", "appearance", "playback"), ids(l.move(0, 99)))
        assertEquals(l, l.move(9, 0))
        assertEquals(listOf("appearance", "playback", "equalizer", "player"), ids(l.move(3, 0)))
    }

    @Test
    fun resizeClampsToOneOrTwoColumns() {
        val l = SettingsLayout.defaultFor(catalog)
        assertEquals(1, (l.resize("player", 0).items[2] as SettingsItem.Tile).span)
        assertEquals(2, (l.resize("player", 5).items[2] as SettingsItem.Tile).span)
        assertEquals(1, (l.resize("player", 1).items[2] as SettingsItem.Tile).span)
    }

    @Test
    fun cardBreaksSplitCardsAndCanBeRemoved() {
        val l = SettingsLayout.defaultFor(catalog).addCardBreak(1, 7L).addCardBreak(3, 8L)
        assertEquals(listOf("playback", "|", "equalizer", "|", "player", "appearance"), ids(l))
        assertEquals(listOf(listOf("playback"), listOf("equalizer"), listOf("player", "appearance")), l.cards().map { c -> c.map { it.id } })
        assertEquals(listOf("playback", "equalizer", "|", "player", "appearance"), ids(l.removeCardBreak(7L)))
    }

    @Test
    fun hiddenTilesLeaveTheirCard() {
        val l = SettingsLayout.defaultFor(catalog).toggleHidden("equalizer")
        assertEquals(listOf("playback", "player", "appearance"), l.cards().single().map { it.id })
        assertEquals(4, l.toggleHidden("equalizer").cards().single().size)
    }

    @Test
    fun jsonRoundTripKeepsStyleAndItems() {
        val l = SettingsLayout.defaultFor(catalog).resize("player", 1).addCardBreak(2, 42L)
            .copy(style = PageStyle(corners = Corners.Pill, dividers = Dividers.SplitCards, title = "Mine"))
        assertEquals(l, SettingsLayout.decode(l.encode(), catalog))
    }

    @Test
    fun mergeDropsRemovedAndAppendsNewCatalogTiles() {
        val saved = SettingsLayout(items = listOf(SettingsItem.Tile("gone"), SettingsItem.Tile("player", 1), SettingsItem.CardBreak(1L), SettingsItem.Tile("player")))
        val merged = saved.merge(catalog)
        assertEquals(listOf("player", "|", "playback", "equalizer", "appearance"), ids(merged))
        assertEquals(1, (merged.items[0] as SettingsItem.Tile).span)
    }

    @Test
    fun badJsonFallsBackToTheDefault() {
        assertEquals(SettingsLayout.defaultFor(catalog), SettingsLayout.decode("{not json", catalog))
        assertEquals(SettingsLayout.defaultFor(catalog), SettingsLayout.decode(null, catalog))
    }

    @Test
    fun resetRestoresTheDefault() {
        val l = SettingsLayout.defaultFor(catalog).move(0, 3).addCardBreak(0, 1L).copy(style = PageStyle(header = HeaderSize.Compact))
        assertEquals(SettingsLayout.defaultFor(catalog), l.reset(catalog))
    }

    @Test
    fun popupEntriesLeaveTheSettingsCatalog() {
        val filtered = settingsCatalogWithoutPopup(catalog + "account", setOf("account", "equalizer"))
        assertEquals(listOf("playback", "player", "appearance"), filtered)
        assertTrue("account" !in filtered)
    }
}
