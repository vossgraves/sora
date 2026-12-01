package com.mochyy.mochymusic.ui.screens.settings.layout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsCatalogTest {

    @Test
    fun nothingInThePopupIsAlsoATile() {
        SettingsCatalog.popupEntries.forEach { assertFalse(it in SettingsCatalog.tiles) }
        assertEquals(SettingsCatalog.all.size - SettingsCatalog.popupEntries.size, SettingsCatalog.tiles.size)
    }

    @Test
    fun settingsNeverSitsInTheBar() {
        assertFalse(NavTab.Settings in navBarTabs(false))
        assertFalse(NavTab.Settings in navBarTabs(true))
    }

    @Test
    fun listenTogetherTabFollowsTheToggle() {
        assertEquals(listOf(NavTab.Home, NavTab.Search, NavTab.Library), navBarTabs(false))
        assertTrue(NavTab.ListenTogether in navBarTabs(true))
        assertEquals(NavTab.ListenTogether, navBarTabs(true).last())
    }

    @Test
    fun aSavedLayoutDropsTilesThePopupNowHolds() {
        val saved = SettingsLayout.defaultFor(SettingsCatalog.all).encode()
        val merged = SettingsLayout.decode(saved, SettingsCatalog.tiles)
        val ids = merged.items.filterIsInstance<SettingsItem.Tile>().map { it.id }
        assertEquals(SettingsCatalog.tiles, ids)
    }
}
