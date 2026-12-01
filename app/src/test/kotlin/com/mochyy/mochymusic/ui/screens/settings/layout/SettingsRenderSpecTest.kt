package com.mochyy.mochymusic.ui.screens.settings.layout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsRenderSpecTest {

    private fun spec(style: PageStyle = PageStyle()) = SettingsRenderSpec.from(style)

    @Test
    fun everySearchBarPlaceLandsInItsSlot() {
        SearchBarPlace.entries.forEach { assertEquals(it, spec(PageStyle(searchBar = it)).searchSlot) }
        assertTrue(spec(PageStyle(searchBar = SearchBarPlace.Bottom)).bottomSearch)
        assertFalse(spec(PageStyle(searchBar = SearchBarPlace.Top)).bottomSearch)
    }

    @Test
    fun glassTitleGreetingAvatarAndSummariesFollowTheirSwitches() {
        assertFalse(spec(PageStyle(glassBehindBottomBar = false)).glassBehindBars)
        assertTrue(spec(PageStyle(glassBehindBottomBar = true)).glassBehindBars)
        assertFalse(spec(PageStyle(showTitle = false)).showTitle)
        assertFalse(spec(PageStyle(showGreeting = false)).showGreeting)
        assertFalse(spec(PageStyle(showAvatar = false)).showAvatar)
        assertFalse(spec(PageStyle(showSummaries = false)).showSummaries)
    }

    @Test
    fun titleTextOverridesOnlyWhenSet() {
        assertNull(spec(PageStyle(title = "  ")).titleText)
        assertEquals("My sora", spec(PageStyle(title = " My sora ")).titleText)
    }

    @Test
    fun headerSizeSetsTheTitleSize() {
        assertEquals(56, spec(PageStyle(header = HeaderSize.Large)).titleSp)
        assertEquals(34, spec(PageStyle(header = HeaderSize.Compact)).titleSp)
        assertTrue(spec(PageStyle(header = HeaderSize.Compact)).compactHeader)
    }

    @Test
    fun iconsShapesAndColourPassThrough() {
        assertEquals(IconTint.Accent, spec(PageStyle(icons = TileIcons.Accent)).iconTint)
        assertEquals(IconTint.Plain, spec(PageStyle(icons = TileIcons.Plain)).iconTint)
        assertEquals(IconTint.Filled, spec(PageStyle(icons = TileIcons.Filled)).iconTint)
        assertNull(spec().tileIconColor)
        assertEquals(0xFFFF8A80, spec(PageStyle(tileIconColor = 0xFFFF8A80)).tileIconColor)
        assertNull(spec().iconShape)
        ShapeChoice.entries.forEach {
            assertEquals(it, spec(PageStyle(iconShape = it)).iconShape)
            assertEquals(it, spec(PageStyle(avatarShape = it)).avatarShape)
        }
        IconPosition.entries.forEach { assertEquals(it, spec(PageStyle(iconPosition = it)).iconPosition) }
        ChevronStyle.entries.forEach { assertEquals(it, spec(PageStyle(chevron = it)).chevron) }
    }

    @Test
    fun cornersMapToRadii() {
        assertEquals(14, spec(PageStyle(corners = Corners.Soft)).cornerDp)
        assertEquals(24, spec(PageStyle(corners = Corners.Rounded)).cornerDp)
        assertTrue(spec(PageStyle(corners = Corners.Pill)).pill)
        assertFalse(spec(PageStyle(corners = Corners.Rounded)).pill)
    }

    @Test
    fun everyDividerChoiceLooksDifferent() {
        val offered = listOf(Dividers.None, Dividers.Gap, Dividers.Thick, Dividers.SplitCards)
        val looks = offered.map { d -> spec(PageStyle(dividers = d)).let { listOf(it.rowGapDp, it.borderDp, it.splitCards) } }
        assertEquals(offered.size, looks.toSet().size)
        assertEquals(spec(PageStyle(dividers = Dividers.Gap)), spec(PageStyle(dividers = Dividers.Inset)))
        assertEquals(spec(PageStyle(dividers = Dividers.Gap)), spec(PageStyle(dividers = Dividers.Full)))
        assertEquals(2, spec(PageStyle(dividers = Dividers.Thick)).borderDp)
        assertTrue(spec(PageStyle(dividers = Dividers.SplitCards)).splitCards)
        assertEquals(16, spec(PageStyle(dividers = Dividers.Gap)).rowGapDp)
    }

    @Test
    fun oldLayoutsWithoutTheNewFieldsStillDecode() {
        val old = """{"style":{"searchBar":"Bottom","iconPosition":"Above","dividers":"Full"},"items":[{"type":"tile","id":"playback"}]}"""
        val layout = SettingsLayout.decode(old, listOf("playback", "storage"))
        assertEquals(SearchBarPlace.Bottom, layout.style.searchBar)
        assertEquals(ShapeChoice.Circle, layout.style.avatarShape)
        assertNull(layout.style.iconShape)
        assertEquals(16, SettingsRenderSpec.from(layout.style).rowGapDp)
    }

    @Test
    fun searchCompactionFollowsTheToggleAndOnlyWhereTheBarFloats() {
        assertTrue(SettingsRenderSpec.from(PageStyle(searchBar = SearchBarPlace.Top)).compactSearch)
        assertTrue(SettingsRenderSpec.from(PageStyle(searchBar = SearchBarPlace.Bottom)).compactSearch)
        assertFalse(SettingsRenderSpec.from(PageStyle(searchBar = SearchBarPlace.Top, compactSearchOnScroll = false)).compactSearch)
        assertFalse(SettingsRenderSpec.from(PageStyle(searchBar = SearchBarPlace.Bottom, compactSearchOnScroll = false)).compactSearch)
        assertFalse(SettingsRenderSpec.from(PageStyle(searchBar = SearchBarPlace.InPage)).compactSearch)
        assertFalse(SettingsRenderSpec.from(PageStyle(searchBar = SearchBarPlace.Hidden)).compactSearch)
    }

    @Test
    fun blurBehindSearchFollowsTheGlassToggle() {
        assertTrue(SettingsRenderSpec.from(PageStyle(searchBar = SearchBarPlace.Top, glassBehindBottomBar = true)).blurBehindSearch)
        assertFalse(SettingsRenderSpec.from(PageStyle(searchBar = SearchBarPlace.Top, glassBehindBottomBar = false)).blurBehindSearch)
        assertFalse(SettingsRenderSpec.from(PageStyle(searchBar = SearchBarPlace.Hidden)).blurBehindSearch)
    }

    @Test
    fun oldLayoutsWithoutTheToggleStillCompact() {
        val layout = SettingsLayout.decode("""{"style":{"searchBar":"Bottom"},"items":[]}""", SettingsCatalog.tiles)
        assertTrue(layout.style.compactSearchOnScroll)
    }
}
