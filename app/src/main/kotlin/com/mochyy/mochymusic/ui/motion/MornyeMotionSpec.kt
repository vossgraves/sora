package com.mochyy.mochymusic.ui.motion

// Mornye's phone page switch (lib/theme/page_transitions.dart, lib/theme/app_motion.dart, LGPL-3.0):
// one 350 ms run on the standard curve, the new page arriving from a third of the width and solid
// by three quarters of the way, the page underneath shifting a quarter under a 0.32 scrim, and on
// the way back the page leaving as a 0.88 card with 28 dp corners on easeInCubic
object MornyeMotion {
    const val DurationMs = 350
    const val EnterShift = 1f / 3f
    const val CoveredShift = 0.25f
    const val CardScale = 0.88f
    const val CardRadiusDp = 28f
    const val Scrim = 0.32f
    const val SolidAt = 0.75f

    fun shift(width: Int, fraction: Float): Int = (width * fraction).toInt()

    /** the run's length at the app's animation speed (2 = twice as fast) */
    fun durationMs(speed: Float): Int = (DurationMs / speed.coerceIn(0.25f, 4f)).toInt()

    /** Material's standard curve, cubic(0.2, 0, 0, 1) */
    fun standard(t: Float): Float = cubic(0.2f, 0f, 0f, 1f, t.coerceIn(0f, 1f))

    /** easeInCubic, cubic(0.32, 0, 0.67, 0) */
    fun easeInCubic(t: Float): Float = cubic(0.32f, 0f, 0.67f, 0f, t.coerceIn(0f, 1f))

    /** the arriving page: offset as a fraction of the width, and its opacity */
    fun arriving(t: Float): Pair<Float, Float> {
        val e = standard(t)
        return (1f - e) * EnterShift to (e / SolidAt).coerceIn(0f, 1f)
    }

    /** the leaving card on the way back: offset fraction, scale and corner radius in dp */
    fun leaving(u: Float): Triple<Float, Float, Float> {
        val e = standard(u)
        return Triple(easeInCubic(u), 1f - (1f - CardScale) * e, CardRadiusDp * e)
    }

    private fun cubic(x1: Float, y1: Float, x2: Float, y2: Float, x: Float): Float {
        if (x <= 0f) return 0f
        if (x >= 1f) return 1f
        var lo = 0f
        var hi = 1f
        var t = x
        repeat(24) {
            val cx = bezier(x1, x2, t)
            if (kotlin.math.abs(cx - x) < 1e-5f) return bezier(y1, y2, t)
            if (cx < x) lo = t else hi = t
            t = (lo + hi) / 2f
        }
        return bezier(y1, y2, t)
    }

    private fun bezier(a: Float, b: Float, t: Float): Float {
        val u = 1f - t
        return 3f * u * u * t * a + 3f * u * t * t * b + t * t * t
    }
}

val SettingsRoutes: Set<String> = setOf(
    "settings", "mochy_settings", "integrations", "integrations_settings", "sources_settings",
    "playback_settings", "general_settings", "customisation_settings", "gesture_settings", "storage_settings",
    "now_playing_settings", "internet_settings", "proxy_settings", "cipher_settings", "crossmix_settings",
    "experimental_settings", "listen_together_settings", "aod_settings",
    "font_settings", "navigation_bar_settings", "app_behaviour_settings",
    "audio_lab", "audio_fx", "audio_quality", "audio_stage", "audio_pass", "equalizer",
    "playback_diagnostics", "stats", "import_sync", "import_providers", "import_progress", "import_tunemymusic",
    "youtube_sync", "youtube_login", "modules", "telegram_settings", "module_browser", "module_store", "module", "module_page", "developer_playground",
)

fun isSettingsRoute(route: String?): Boolean =
    route != null && route.substringBefore('/').substringBefore('?') in SettingsRoutes
