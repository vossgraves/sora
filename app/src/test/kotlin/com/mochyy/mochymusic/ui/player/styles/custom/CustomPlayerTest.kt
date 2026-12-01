package com.mochyy.mochymusic.ui.player.styles.custom

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomPlayerTest {

    private fun JsonObject.str(key: String) = (this[key] as JsonPrimitive).content

    @Test
    fun roundTripsAndToleratesGarbage() {
        val custom = CustomPlayer().add(CustomKind.Visualizer).update(0) { it.copy(size = 1.1f, variant = 2) }
        assertEquals(custom, CustomPlayer.decode(custom.encode()))
        assertEquals(CustomPlayer(), CustomPlayer.decode("not json"))
        assertEquals(CustomPlayer(), CustomPlayer.decode(null))
        assertEquals(CustomBackground.Tones, CustomPlayer.decode("""{"background":"Tones","extra":1}""").background)
    }

    @Test
    fun mapsOntoTheSkinFormatInOrder() {
        val custom = CustomPlayer(blocks = listOf(
            CustomBlock(CustomKind.Cover, variant = 2, size = 1f),
            CustomBlock(CustomKind.Visualizer, variant = 1, height = 40f),
            CustomBlock(CustomKind.Space, flag = true),
            CustomBlock(CustomKind.Controls, variant = 1, size = 1.5f),
        ))
        val json = custom.toSkinJson()
        val blocks = json["blocks"] as JsonArray
        assertEquals(listOf("cover", "visualizer", "space", "controls"), blocks.map { (it as JsonObject).str("type") })
        val cover = blocks[0] as JsonObject
        assertEquals("circle", cover.str("shape"))
        assertEquals("mirror", (blocks[1] as JsonObject).str("style"))
        assertEquals("true", (blocks[2] as JsonObject).str("grow"))
        assertEquals("plain", (blocks[3] as JsonObject).str("style"))
        assertEquals(72f, (blocks[3] as JsonObject).str("size").toFloat())
        assertEquals("blurredcover", (json["background"] as JsonObject).str("type"))
    }

    @Test
    fun editsStayInBounds() {
        val c = CustomPlayer()
        assertEquals(c, c.move(99, 0))
        assertEquals(c.blocks.last(), c.move(c.blocks.lastIndex, 0).blocks.first())
        assertEquals(c.blocks.size - 1, c.remove(0).blocks.size)
        assertEquals(c, c.update(-1) { it.copy(size = 2f) })
        assertTrue(CustomPlayer.decode(c.update(0) { it.copy(variant = 99) }.encode()).toSkinJson().toString().contains("circle"))
    }

    @Test
    fun filledControlsGetAnIconThatStandsOffTheFill() {
        val filled = CustomBlock(CustomKind.Controls).toJson()
        assertEquals("ink", filled.str("color"))
        assertEquals(CustomColor.Black.key, filled.str("icon"))
        val plain = CustomBlock(CustomKind.Controls, variant = 1, color = CustomColor.Accent).toJson()
        assertEquals("accent", plain.str("icon"))
        val picked = CustomBlock(CustomKind.Controls, iconColor = CustomColor.Accent).toJson()
        assertEquals("accent", picked.str("icon"))
        assertEquals("inksoft", CustomColor.Muted.key)
    }
}
