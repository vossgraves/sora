package com.mochyy.mochymusic.round9

import com.mochyy.mochymusic.sources.check.CheckResult
import com.mochyy.mochymusic.sources.check.CheckStatus
import com.mochyy.mochymusic.sources.check.maskKey
import com.mochyy.mochymusic.sources.check.poolAccountsCheck
import com.mochyy.mochymusic.sources.check.poolKeyCheck
import com.mochyy.mochymusic.sources.check.summarize
import com.mochyy.mochymusic.ui.motion.MornyeMotion
import com.mochyy.mochymusic.ui.motion.isSettingsRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Round9PureTest {

    @Test
    fun settingsRoutesGetTheMornyeSwitch() {
        assertTrue(isSettingsRoute("mochy_settings"))
        assertTrue(isSettingsRoute("playback_settings"))
        assertTrue(isSettingsRoute("integrations"))
        assertFalse(isSettingsRoute("home"))
        assertFalse(isSettingsRoute("album/{id}"))
        assertFalse(isSettingsRoute(null))
        assertFalse(isSettingsRoute("listen_together_chat"))
        assertFalse(isSettingsRoute("muzo_chat/1"))
        assertTrue(isSettingsRoute("integrations_settings"))
        assertTrue(isSettingsRoute("mochy_settings"))
    }

    @Test
    fun mornyeShiftsMatchTheSource() {
        assertEquals(360, MornyeMotion.shift(1080, MornyeMotion.EnterShift))
        assertEquals(270, MornyeMotion.shift(1080, MornyeMotion.CoveredShift))
        assertEquals(0.88f, MornyeMotion.CardScale)
    }

    @Test
    fun mornyeRunIsMornyesSpeedAndCurve() {
        assertEquals(350, MornyeMotion.durationMs(1f))
        assertEquals(175, MornyeMotion.durationMs(2f))
        assertEquals(0f, MornyeMotion.standard(0f), 0f)
        assertEquals(1f, MornyeMotion.standard(1f), 0f)
        assertTrue(MornyeMotion.standard(0.5f) > 0.75f)
        assertTrue(MornyeMotion.easeInCubic(0.5f) < 0.25f)
        val (startShift, startAlpha) = MornyeMotion.arriving(0f)
        assertEquals(1f / 3f, startShift, 1e-4f)
        assertEquals(0f, startAlpha, 0f)
        assertEquals(1f, MornyeMotion.arriving(0.6f).second, 0f)
        val (endShift, endScale, endCorner) = MornyeMotion.leaving(1f)
        assertEquals(1f, endShift, 1e-4f)
        assertEquals(0.88f, endScale, 1e-4f)
        assertEquals(28f, endCorner, 1e-3f)
        assertEquals(1f, MornyeMotion.leaving(0f).second, 0f)
    }

    @Test
    fun deadPoolShowsAsAFailingRowNotACrash() {
        val r = poolAccountsCheck("tidal", alive = 0, total = 4, healthy = false)
        assertEquals(CheckStatus.FAIL, r.status)
        assertEquals("0 alive of 4 (pool reports down)", r.detail)
        assertEquals(CheckStatus.WARN, poolAccountsCheck("qobuz", 0, null, null).status)
        assertEquals(CheckStatus.PASS, poolAccountsCheck("qobuz", 2, 3, true).status)
        assertEquals(CheckStatus.FAIL, poolKeyCheck(401).status)
        assertEquals(CheckStatus.SKIP, poolKeyCheck(null).status)
    }

    @Test
    fun summaryTakesTheWorstStatus() {
        val rows = listOf(
            CheckResult("a", "a", CheckStatus.PASS, ""),
            CheckResult("b", "b", CheckStatus.WARN, ""),
        )
        assertEquals(CheckStatus.WARN, summarize(rows).overall)
        assertEquals(CheckStatus.SKIP, summarize(emptyList()).overall)
    }

    @Test
    fun keysAreMasked() {
        assertEquals("abcdef…****", maskKey("abcdefghijklmnop"))
        assertEquals("****", maskKey("short"))
    }
}

class SettingsRouteCoverageTest {
    private val routeConst = Regex("""const val \w+Route\w* = "([a-z_/{}?=]+)"""")

    @Test
    fun everySettingsPageRouteGetsTheMornyeSwitchAndBounce() {
        val base = listOf("src/main/kotlin", "app/src/main/kotlin").map { java.io.File(it) }.first { it.isDirectory }
        val dirs = listOf("ui/screens/settings", "ui/screens/audiolab").map { java.io.File(base, "com/mochyy/mochymusic/$it") }
        val routes = dirs.filter { it.isDirectory }.flatMap { d -> d.walk().filter { it.extension == "kt" }.toList() }
            .flatMap { f -> routeConst.findAll(f.readText()).map { it.groupValues[1] }.toList() }
        assertTrue(routes.isNotEmpty())
        val missed = routes.filterNot { isSettingsRoute(it) }
        assertTrue("not covered: $missed", missed.isEmpty())
    }

    @Test
    fun audioLabAndDiagnosticsPagesAreCovered() {
        listOf("equalizer", "audio_fx", "audio_quality", "audio_stage", "audio_pass", "playback_diagnostics", "stats", "customisation_settings/font")
            .forEach { assertTrue(it, isSettingsRoute(it)) }
    }
}

class PoolChecksTest {
    @Test
    fun currentOutageReadsAsFailWithThePoolsReason() {
        val cats = listOf(
            com.mochyy.mochymusic.sources.check.PoolCategoryView("tidal", "account", 9, 0, "down"),
            com.mochyy.mochymusic.sources.check.PoolCategoryView("tidal", "api", 0, 0, "unknown"),
            com.mochyy.mochymusic.sources.check.PoolCategoryView("qobuz", "account", 1, 0, "down"),
        )
        val rows = com.mochyy.mochymusic.sources.check.poolStatusChecks(cats)
        val tidal = rows.first { it.id == "pool.tidal.accounts" }
        assertEquals(com.mochyy.mochymusic.sources.check.CheckStatus.FAIL, tidal.status)
        assertEquals("0 alive of 9 (pool reports down)", tidal.detail)
        assertEquals(com.mochyy.mochymusic.sources.check.CheckStatus.SKIP, rows.first { it.id == "pool.tidal.api" }.status)
        assertEquals(com.mochyy.mochymusic.sources.check.CheckStatus.FAIL, com.mochyy.mochymusic.sources.check.poolStatusChecks(null).single().status)
    }

    @Test
    fun decryptCheckCases() {
        val d = { code: Int, accounts: Int, bad: Int -> com.mochyy.mochymusic.sources.check.poolDecryptCheck(code, accounts, bad) }
        assertEquals(com.mochyy.mochymusic.sources.check.CheckStatus.SKIP, d(401, 0, 0).status)
        assertEquals(com.mochyy.mochymusic.sources.check.CheckStatus.WARN, d(200, 1, 2).status)
        assertEquals(com.mochyy.mochymusic.sources.check.CheckStatus.PASS, d(200, 3, 0).status)
    }
}
