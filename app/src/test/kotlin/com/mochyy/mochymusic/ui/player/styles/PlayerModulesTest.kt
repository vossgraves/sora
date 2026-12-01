package com.mochyy.mochymusic.ui.player.styles

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerModulesTest {

    private val all = PlayerModules.PaperDefault.size

    @Test
    fun blankFallsBack() {
        assertEquals(PlayerModules.PaperDefault, PlayerModules.parse(null, PlayerModules.PaperDefault))
        assertEquals(PlayerModules.StackDefault, PlayerModules.parse("", PlayerModules.StackDefault))
        assertEquals(PlayerModules.PaperDefault, PlayerModules.parse("nope,,x", PlayerModules.PaperDefault))
    }

    @Test
    fun roundTrips() {
        val stored = PlayerModules.serialize(PlayerModules.PaperDefault)
        assertEquals("cover,title,seek,controls,-lyrics,-queue", stored)
        assertEquals(PlayerModules.PaperDefault, PlayerModules.parse(stored, PlayerModules.StackDefault))
    }

    @Test
    fun keepsOrderDropsUnknownAndRepeatsAndFillsMissingAsOff() {
        val slots = PlayerModules.parse("seek,bogus,-cover,seek,title", PlayerModules.PaperDefault)
        assertEquals(all, slots.size)
        assertEquals(listOf(PlayerModule.SEEK, PlayerModule.COVER, PlayerModule.TITLE), slots.take(3).map { it.module })
        assertEquals(listOf(true, false, true), slots.take(3).map { it.on })
        assertEquals(listOf(PlayerModule.SEEK, PlayerModule.TITLE), PlayerModules.shown(slots))
    }

    @Test
    fun togglesOne() {
        val slots = PlayerModules.toggle(PlayerModules.PaperDefault, PlayerModule.LYRICS)
        assertEquals(true, slots.first { it.module == PlayerModule.LYRICS }.on)
        assertEquals(true, slots.first { it.module == PlayerModule.COVER }.on)
    }

    @Test
    fun movesWithinBounds() {
        val up = PlayerModules.move(PlayerModules.PaperDefault, PlayerModule.SEEK, -2)
        assertEquals(PlayerModule.SEEK, up[0].module)
        assertEquals(PlayerModule.COVER, up[1].module)
        val down = PlayerModules.move(PlayerModules.PaperDefault, PlayerModule.LYRICS, 10)
        assertEquals(PlayerModule.LYRICS, down.last().module)
        assertEquals(PlayerModules.PaperDefault, PlayerModules.move(PlayerModules.PaperDefault, PlayerModule.COVER, -1))
    }

    @Test
    fun newStylesHaveTheirVisualLayerAndKeepToTheirOwnModules() {
        for (d in listOf(PlayerModules.HaloDefault, PlayerModules.AuroraDefault, PlayerModules.PulseDefault)) {
            assertEquals(PlayerModule.VISUAL, d.first().module)
            assertTrue(d.first().on)
            val off = PlayerModules.toggle(d, PlayerModule.VISUAL)
            assertEquals(d, PlayerModules.parse(PlayerModules.serialize(PlayerModules.toggle(off, PlayerModule.VISUAL)), d))
            assertFalse(PlayerModule.VISUAL in PlayerModules.shown(off))
        }
        assertFalse(PlayerModules.parse("visual,cover", PlayerModules.PaperDefault).any { it.module == PlayerModule.VISUAL })
        assertEquals(PlayerModules.PaperDefault.size, PlayerModules.parse("visual,cover", PlayerModules.PaperDefault).size)
    }

    @Test
    fun sizeAndAlignmentRoundTripAndOldStringsStillLoad() {
        val d = PlayerModules.HaloDefault
        val edited = PlayerModules.realign(PlayerModules.resize(d, PlayerModule.COVER, 1.25f), PlayerModule.TITLE, ModuleAlign.End)
        val back = PlayerModules.parse(PlayerModules.serialize(edited), d)
        assertEquals(edited, back)
        assertEquals(1.25f, PlayerModules.slotOf(back, PlayerModule.COVER).size)
        assertEquals(ModuleAlign.End, PlayerModules.slotOf(back, PlayerModule.TITLE).align)
        assertEquals(PlayerModules.MaxSize, PlayerModules.resize(d, PlayerModule.SEEK, 9f).first { it.module == PlayerModule.SEEK }.size)
        val old = PlayerModules.parse("visual,cover,-title,seek,controls,lyrics,queue", d)
        assertTrue(old.all { it.size == 1f && it.align == ModuleAlign.Default })
        assertFalse(PlayerModules.slotOf(old, PlayerModule.TITLE).on)
        assertEquals("cover@0.8:s", PlayerModules.serialize(listOf(ModuleSlot(PlayerModule.COVER, true, 0.8f, ModuleAlign.Start))))
    }
}
