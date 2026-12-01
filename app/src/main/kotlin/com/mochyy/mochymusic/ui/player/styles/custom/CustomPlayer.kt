package com.mochyy.mochymusic.ui.player.styles.custom

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
enum class CustomBackground(val key: String) { Blur("blurredcover"), Gradient("darkgradient"), Tones("tones"), Solid("solid") }

@Serializable
enum class CustomColor(val key: String) { Ink("ink"), Accent("accent"), Muted("inksoft"), White("#FFFFFFFF"), Black("#FF000000") }

@Serializable
enum class CustomAlign(val key: String) { Start("start"), Center("center"), End("end") }

@Serializable
enum class CustomKind(val type: String) {
    Cover("cover"), Title("title"), Artist("artist"), Album("album"), Progress("progress"), Controls("controls"),
    Volume("volume"), Lyrics("lyrics"), Visualizer("visualizer"), Time("time"), Shape("shape"), Space("space"), Queue("queue"),
}

@Serializable
data class CustomBlock(
    val kind: CustomKind,
    val size: Float = 1f,
    val align: CustomAlign = CustomAlign.Center,
    val color: CustomColor = CustomColor.Ink,
    val variant: Int = 0,
    val corner: Float = 18f,
    val height: Float = 24f,
    val flag: Boolean = false,
    val iconColor: CustomColor? = null,
)

@Serializable
data class CustomPlayer(
    val background: CustomBackground = CustomBackground.Blur,
    val padding: Float = 24f,
    val blocks: List<CustomBlock> = Default,
) {
    fun toSkinJson(): JsonObject = buildJsonObject {
        put("name", "Your own")
        put("padding", padding.coerceIn(0f, 64f))
        put("background", buildJsonObject { put("type", background.key) })
        put("blocks", JsonArray(blocks.map { it.toJson() }))
    }

    fun encode(): String = CodecJson.encodeToString(serializer(), this)

    companion object {
        val Default = listOf(
            CustomBlock(CustomKind.Cover, size = 0.86f, corner = 18f, flag = true),
            CustomBlock(CustomKind.Space, height = 20f),
            CustomBlock(CustomKind.Title, align = CustomAlign.Start),
            CustomBlock(CustomKind.Artist, align = CustomAlign.Start, color = CustomColor.Muted),
            CustomBlock(CustomKind.Space, height = 12f),
            CustomBlock(CustomKind.Progress),
            CustomBlock(CustomKind.Controls),
        )

        fun decode(raw: String?): CustomPlayer =
            raw?.takeIf { it.isNotBlank() }?.let { runCatching { CodecJson.decodeFromString(serializer(), it) }.getOrNull() }
                ?: CustomPlayer()

        private val CodecJson = Json { ignoreUnknownKeys = true; coerceInputValues = true }

        val VariantCount: Map<CustomKind, List<String>> = mapOf(
            CustomKind.Cover to listOf("rounded", "square", "circle"),
            CustomKind.Progress to listOf("line", "thick", "pill"),
            CustomKind.Controls to listOf("filled", "plain"),
            CustomKind.Visualizer to listOf("bars", "mirror", "wave", "dots", "ring"),
            CustomKind.Time to listOf("elapsed", "remaining", "length"),
            CustomKind.Shape to listOf("rect", "circle", "pill", "line"),
            CustomKind.Lyrics to listOf("lines", "flow"),
        )
    }
}

private fun CustomBlock.variantName(): String? = CustomPlayer.VariantCount[kind]?.let { it[variant.coerceIn(0, it.lastIndex)] }

fun CustomBlock.controlsIcon(): CustomColor = iconColor ?: when {
    variantName() == "plain" -> color
    color == CustomColor.Black -> CustomColor.White
    else -> CustomColor.Black
}

fun CustomBlock.toJson(): JsonObject = buildJsonObject {
    put("type", kind.type)
    when (kind) {
        CustomKind.Cover -> {
            put("shape", variantName())
            put("size", (0.8f * size).coerceIn(0.1f, 1f))
            put("corner", corner.coerceIn(0f, 80f))
            put("shadow", flag)
        }
        CustomKind.Title, CustomKind.Artist, CustomKind.Album -> {
            put("size", ((if (kind == CustomKind.Title) 24f else 16f) * size).coerceIn(8f, 64f))
            put("align", align.key)
            put("color", color.key)
        }
        CustomKind.Progress -> {
            put("style", variantName())
            put("color", color.key)
            put("times", !flag)
        }
        CustomKind.Controls -> {
            put("size", (48f * size).coerceIn(28f, 96f))
            put("style", variantName())
            put("color", color.key)
            put("icon", controlsIcon().key)
        }
        CustomKind.Volume -> put("color", color.key)
        CustomKind.Lyrics -> {
            put("style", variantName())
            put("align", align.key)
            put("color", color.key)
        }
        CustomKind.Visualizer -> {
            put("style", variantName())
            put("height", height.coerceIn(8f, 200f))
            put("color", color.key)
        }
        CustomKind.Time -> {
            put("show", variantName())
            put("align", align.key)
            put("color", color.key)
        }
        CustomKind.Shape -> {
            put("shape", variantName())
            put("height", height.coerceIn(1f, 400f))
            put("corner", corner.coerceIn(0f, 80f))
            put("color", color.key)
        }
        CustomKind.Space -> if (flag) put("grow", true) else put("size", height.coerceIn(0f, 200f))
        CustomKind.Queue -> put("align", align.key)
    }
}

fun CustomPlayer.move(from: Int, to: Int): CustomPlayer {
    if (from !in blocks.indices) return this
    val list = blocks.toMutableList()
    val item = list.removeAt(from)
    list.add(to.coerceIn(0, list.size), item)
    return copy(blocks = list)
}

fun CustomPlayer.update(index: Int, change: (CustomBlock) -> CustomBlock): CustomPlayer =
    if (index !in blocks.indices) this else copy(blocks = blocks.toMutableList().also { it[index] = change(it[index]) })

fun CustomPlayer.remove(index: Int): CustomPlayer =
    if (index !in blocks.indices) this else copy(blocks = blocks.toMutableList().also { it.removeAt(index) })

fun CustomPlayer.add(kind: CustomKind): CustomPlayer = copy(blocks = blocks + CustomBlock(kind))

