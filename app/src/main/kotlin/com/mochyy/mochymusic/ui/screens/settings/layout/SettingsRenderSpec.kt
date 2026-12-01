package com.mochyy.mochymusic.ui.screens.settings.layout

enum class IconTint { Accent, Plain, Filled }

data class SettingsRenderSpec(
    val searchSlot: SearchBarPlace,
    val glassBehindBars: Boolean,
    val showTitle: Boolean,
    val titleText: String?,
    val titleSp: Int,
    val showGreeting: Boolean,
    val showAvatar: Boolean,
    val avatarShape: ShapeChoice,
    val showSummaries: Boolean,
    val iconTint: IconTint,
    val tileIconColor: Long?,
    val iconShape: ShapeChoice?,
    val iconPosition: IconPosition,
    val chevron: ChevronStyle,
    val cornerDp: Int,
    val pill: Boolean,
    val rowGapDp: Int,
    val borderDp: Int,
    val splitCards: Boolean,
    val compactSearch: Boolean = true,
) {
    val blurBehindSearch: Boolean get() = glassBehindBars && searchSlot != SearchBarPlace.Hidden
    val compactHeader: Boolean get() = titleSp == CompactTitleSp
    val bottomSearch: Boolean get() = searchSlot == SearchBarPlace.Bottom

    companion object {
        const val LargeTitleSp = 56
        const val CompactTitleSp = 34

        fun from(style: PageStyle): SettingsRenderSpec = SettingsRenderSpec(
            searchSlot = style.searchBar,
            glassBehindBars = style.glassBehindBottomBar,
            showTitle = style.showTitle,
            titleText = style.title.trim().ifBlank { null },
            titleSp = if (style.header == HeaderSize.Compact) CompactTitleSp else LargeTitleSp,
            showGreeting = style.showGreeting,
            showAvatar = style.showAvatar,
            avatarShape = style.avatarShape,
            showSummaries = style.showSummaries,
            iconTint = when (style.icons) {
                TileIcons.Accent -> IconTint.Accent
                TileIcons.Plain -> IconTint.Plain
                TileIcons.Filled -> IconTint.Filled
            },
            tileIconColor = style.tileIconColor,
            iconShape = style.iconShape,
            iconPosition = style.iconPosition,
            chevron = style.chevron,
            cornerDp = when (style.corners) {
                Corners.Soft -> 14
                Corners.Rounded -> 24
                Corners.Pill -> 50
            },
            pill = style.corners == Corners.Pill,
            rowGapDp = when (style.dividers) {
                Dividers.None -> 0
                Dividers.Thick -> 4
                Dividers.Gap, Dividers.Inset, Dividers.Full, Dividers.SplitCards -> 16
            },
            borderDp = if (style.dividers == Dividers.Thick) 2 else 0,
            splitCards = style.dividers == Dividers.SplitCards,
            compactSearch = style.compactSearchOnScroll &&
                (style.searchBar == SearchBarPlace.Top || style.searchBar == SearchBarPlace.Bottom),
        )
    }
}
