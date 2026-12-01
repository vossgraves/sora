package com.mochyy.mochymusic.ui.player.styles

/** the parts the two minimal styles are built from, each one the listener can switch on, off and move */
enum class PlayerModule(val key: String) {
    COVER("cover"),
    TITLE("title"),
    SEEK("seek"),
    CONTROLS("controls"),
    LYRICS("lyrics"),
    QUEUE("queue"),
    VISUAL("visual"),
}

/** one module in a layout, in its place, on or off */
enum class ModuleAlign(val key: String) { Default(""), Start("s"), Center("c"), End("e") }

data class ModuleSlot(val module: PlayerModule, val on: Boolean, val size: Float = 1f, val align: ModuleAlign = ModuleAlign.Default)

/**
 * A layout stored as one string, `cover,title,-lyrics,seek`: the order is the list's, a leading
 * `-` keeps a module in its place but switched off. Unknown names are dropped, repeats keep the
 * first, and any module the string never names is added at the end, off, so a layout saved by an
 * older build still lists every module.
 */
object PlayerModules {

    val PaperDefault = listOf(
        ModuleSlot(PlayerModule.COVER, true),
        ModuleSlot(PlayerModule.TITLE, true),
        ModuleSlot(PlayerModule.SEEK, true),
        ModuleSlot(PlayerModule.CONTROLS, true),
        ModuleSlot(PlayerModule.LYRICS, false),
        ModuleSlot(PlayerModule.QUEUE, false),
    )

    val StackDefault = listOf(
        ModuleSlot(PlayerModule.TITLE, true),
        ModuleSlot(PlayerModule.LYRICS, true),
        ModuleSlot(PlayerModule.COVER, true),
        ModuleSlot(PlayerModule.SEEK, true),
        ModuleSlot(PlayerModule.CONTROLS, true),
        ModuleSlot(PlayerModule.QUEUE, true),
    )

    val HaloDefault = listOf(
        ModuleSlot(PlayerModule.VISUAL, true),
        ModuleSlot(PlayerModule.COVER, true),
        ModuleSlot(PlayerModule.TITLE, true),
        ModuleSlot(PlayerModule.SEEK, true),
        ModuleSlot(PlayerModule.CONTROLS, true),
        ModuleSlot(PlayerModule.LYRICS, false),
        ModuleSlot(PlayerModule.QUEUE, false),
    )

    val AuroraDefault = HaloDefault

    val PulseDefault = listOf(
        ModuleSlot(PlayerModule.VISUAL, true),
        ModuleSlot(PlayerModule.COVER, true),
        ModuleSlot(PlayerModule.TITLE, true),
        ModuleSlot(PlayerModule.LYRICS, true),
        ModuleSlot(PlayerModule.SEEK, true),
        ModuleSlot(PlayerModule.CONTROLS, true),
        ModuleSlot(PlayerModule.QUEUE, false),
    )

    fun parse(stored: String?, fallback: List<ModuleSlot>): List<ModuleSlot> {
        if (stored.isNullOrBlank()) return fallback
        val seen = mutableSetOf<PlayerModule>()
        val slots = stored.split(',').mapNotNull { raw ->
            val full = raw.trim()
            val on = !full.startsWith("-")
            val body = full.removePrefix("-")
            val name = body.substringBefore('@').substringBefore(':')
            val size = body.substringAfter('@', "").substringBefore(':').toFloatOrNull()?.coerceIn(MinSize, MaxSize) ?: 1f
            val align = body.substringAfter(':', "").let { a -> ModuleAlign.entries.firstOrNull { it.key == a && a.isNotEmpty() } } ?: ModuleAlign.Default
            val module = PlayerModule.entries.firstOrNull { it.key == name } ?: return@mapNotNull null
            if (fallback.none { it.module == module }) return@mapNotNull null
            if (seen.add(module)) ModuleSlot(module, on, size, align) else null
        }
        if (slots.isEmpty()) return fallback
        return slots + fallback.map { it.module }.filter { it !in seen }.map { ModuleSlot(it, false) }
    }

    fun serialize(slots: List<ModuleSlot>): String =
        slots.joinToString(",") { slot ->
            buildString {
                if (!slot.on) append('-')
                append(slot.module.key)
                if (slot.size != 1f) append('@').append(((slot.size * 100).toInt() / 100f).toString())
                if (slot.align != ModuleAlign.Default) append(':').append(slot.align.key)
            }
        }

    const val MinSize = 0.6f
    const val MaxSize = 1.4f

    fun resize(slots: List<ModuleSlot>, module: PlayerModule, size: Float): List<ModuleSlot> =
        slots.map { if (it.module == module) it.copy(size = size.coerceIn(MinSize, MaxSize)) else it }

    fun realign(slots: List<ModuleSlot>, module: PlayerModule, align: ModuleAlign): List<ModuleSlot> =
        slots.map { if (it.module == module) it.copy(align = align) else it }

    fun slotOf(slots: List<ModuleSlot>, module: PlayerModule): ModuleSlot =
        slots.firstOrNull { it.module == module } ?: ModuleSlot(module, true)

    fun toggle(slots: List<ModuleSlot>, module: PlayerModule): List<ModuleSlot> =
        slots.map { if (it.module == module) it.copy(on = !it.on) else it }

    /** [module] moved [by] places (negative is up), held inside the list */
    fun move(slots: List<ModuleSlot>, module: PlayerModule, by: Int): List<ModuleSlot> {
        val from = slots.indexOfFirst { it.module == module }
        if (from < 0) return slots
        val to = (from + by).coerceIn(0, slots.lastIndex)
        if (to == from) return slots
        return slots.toMutableList().apply { add(to, removeAt(from)) }
    }

    fun shown(slots: List<ModuleSlot>): List<PlayerModule> = slots.filter { it.on }.map { it.module }
}
