package com.mochyy.mochymusic.ui.screens.settings.layout

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
enum class SearchBarPlace { Top, Bottom, InPage, Hidden }

@Serializable
enum class HeaderSize { Large, Compact }

@Serializable
enum class TileIcons { Accent, Plain, Filled }

@Serializable
enum class IconPosition { Above, Start, End }

@Serializable
enum class ChevronStyle { Plain, Circle, Hidden }

@Serializable
enum class ShapeChoice { Circle, Squircle, Rounded }

@Serializable
enum class Corners { Soft, Rounded, Pill }

@Serializable
enum class Dividers { None, Gap, Inset, Full, Thick, SplitCards }

@Serializable
data class PageStyle(
    val searchBar: SearchBarPlace = SearchBarPlace.Top,
    val glassBehindBottomBar: Boolean = true,
    val title: String = "",
    val header: HeaderSize = HeaderSize.Large,
    val showTitle: Boolean = true,
    val showAvatar: Boolean = true,
    val showGreeting: Boolean = true,
    val showSummaries: Boolean = true,
    val icons: TileIcons = TileIcons.Plain,
    val iconPosition: IconPosition = IconPosition.Above,
    val chevron: ChevronStyle = ChevronStyle.Plain,
    val corners: Corners = Corners.Rounded,
    val dividers: Dividers = Dividers.Inset,
    val avatarShape: ShapeChoice = ShapeChoice.Circle,
    val tileIconColor: Long? = null,
    val iconShape: ShapeChoice? = null,
    val compactSearchOnScroll: Boolean = true,
)

@Serializable
sealed interface SettingsItem {
    @Serializable
    @SerialName("tile")
    data class Tile(val id: String, val span: Int = 2, val hidden: Boolean = false) : SettingsItem

    @Serializable
    @SerialName("break")
    data class CardBreak(val uid: Long) : SettingsItem
}

@Serializable
data class SettingsLayout(
    val style: PageStyle = PageStyle(),
    val items: List<SettingsItem> = emptyList(),
) {
    companion object {
        const val MIN_SPAN = 1
        const val MAX_SPAN = 2

        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }

        fun defaultFor(catalog: List<String>): SettingsLayout =
            SettingsLayout(items = catalog.map { SettingsItem.Tile(it) })

        fun decode(raw: String?, catalog: List<String>): SettingsLayout =
            raw?.takeIf { it.isNotBlank() }
                ?.let { runCatching { json.decodeFromString(serializer(), it) }.getOrNull() }
                ?.merge(catalog)
                ?: defaultFor(catalog)
    }

    fun encode(): String = json.encodeToString(serializer(), this)

    fun move(from: Int, to: Int): SettingsLayout {
        if (from !in items.indices) return this
        val list = items.toMutableList()
        val item = list.removeAt(from)
        list.add(to.coerceIn(0, list.size), item)
        return copy(items = list)
    }

    fun resize(id: String, span: Int): SettingsLayout = mapTile(id) { it.copy(span = span.coerceIn(MIN_SPAN, MAX_SPAN)) }

    fun toggleHidden(id: String): SettingsLayout = mapTile(id) { it.copy(hidden = !it.hidden) }

    fun addCardBreak(at: Int, uid: Long): SettingsLayout {
        val list = items.toMutableList()
        list.add(at.coerceIn(0, list.size), SettingsItem.CardBreak(uid))
        return copy(items = list)
    }

    fun removeCardBreak(uid: Long): SettingsLayout =
        copy(items = items.filterNot { it is SettingsItem.CardBreak && it.uid == uid })

    fun reset(catalog: List<String>): SettingsLayout = defaultFor(catalog)

    fun merge(catalog: List<String>): SettingsLayout {
        val known = catalog.toSet()
        val seen = mutableSetOf<String>()
        val kept = items.filter {
            when (it) {
                is SettingsItem.Tile -> it.id in known && seen.add(it.id)
                is SettingsItem.CardBreak -> true
            }
        }
        val added = catalog.filter { it !in seen }.map { SettingsItem.Tile(it) }
        return copy(items = kept + added)
    }

    fun cards(): List<List<SettingsItem.Tile>> {
        val out = mutableListOf<List<SettingsItem.Tile>>()
        var current = mutableListOf<SettingsItem.Tile>()
        for (item in items) {
            when (item) {
                is SettingsItem.CardBreak -> {
                    if (current.isNotEmpty()) out += current
                    current = mutableListOf()
                }
                is SettingsItem.Tile -> if (!item.hidden) current += item
            }
        }
        if (current.isNotEmpty()) out += current
        return out
    }

    private fun mapTile(id: String, change: (SettingsItem.Tile) -> SettingsItem.Tile): SettingsLayout =
        copy(items = items.map { if (it is SettingsItem.Tile && it.id == id) change(it) else it })
}

fun settingsCatalogWithoutPopup(catalog: List<String>, popupEntries: Set<String>): List<String> =
    catalog.filterNot { it in popupEntries }
