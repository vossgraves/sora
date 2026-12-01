package com.mochyy.mochymusic.module.qobuz

import com.mochyy.mochymusic.module.AccountState
import com.mochyy.mochymusic.module.HttpRequest
import com.mochyy.mochymusic.module.HttpResponse
import com.mochyy.mochymusic.module.ModuleHost
import com.mochyy.mochymusic.module.ModuleStorage
import com.mochyy.mochymusic.module.ResolveResult
import com.mochyy.mochymusic.module.TrackQuery
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

class QobuzPoolGateTest {

    private class FakeHost(private val answer: (HttpRequest) -> HttpResponse) : ModuleHost {
        val asked = mutableListOf<String>()
        private val values = mutableMapOf<String, String>()
        override val storage = object : ModuleStorage {
            override fun get(key: String): String? = values[key]
            override fun set(key: String, value: String?) { if (value == null) values.remove(key) else values[key] = value }
        }
        override fun http(request: HttpRequest): HttpResponse {
            asked += request.url
            return answer(request)
        }
        override fun log(message: String) {}
        override val folder: File get() = File(System.getProperty("java.io.tmpdir"))
    }

    private fun ok(body: String) = HttpResponse(200, body.toByteArray())

    private val emptyPool: (HttpRequest) -> HttpResponse = { r ->
        when {
            "/api/instances/qobuz" in r.url -> ok("""{"streaming":[],"api":[]}""")
            "/api/sources" in r.url -> ok("""{"qobuz":{"apis":[],"accounts":[]}}""")
            "/api/accounts" in r.url -> ok("""{"qobuz":{"accounts":[]}}""")
            else -> HttpResponse(404, ByteArray(0))
        }
    }

    @Before
    fun key() { QobuzModule.defaultPoolKey = "test-read-key" }

    @After
    fun clear() { QobuzModule.defaultPoolKey = "" }

    @Test
    fun aPoolKeyMeansNoSignInIsAsked() {
        val module = QobuzModule().apply { attach(FakeHost(emptyPool)) }
        assertEquals(AccountState.SignedIn("ArchivePool"), module.accountState())
    }

    @Test
    fun withoutAKeyItStillAsks() {
        QobuzModule.defaultPoolKey = ""
        val module = QobuzModule().apply { attach(FakeHost(emptyPool)) }
        assertEquals(AccountState.SignedOut, module.accountState())
    }

    @Test
    fun poolInstancesAreTriedWhenTheyExist() = runBlocking {
        val host = FakeHost { r ->
            when {
                "/api/instances/qobuz" in r.url -> ok("""{"streaming":["https://qobuz.example.org"],"api":[]}""")
                "/api/sources" in r.url -> ok("""{"qobuz":{"apis":[],"accounts":[]}}""")
                "/api/accounts" in r.url -> ok("""{"qobuz":{"accounts":[]}}""")
                else -> HttpResponse(500, ByteArray(0))
            }
        }
        val module = QobuzModule().apply { attach(host) }
        module.diagnose(TrackQuery("Blinding Lights", listOf("The Weeknd")), emptyMap()) {}
        assertTrue(host.asked.toString(), host.asked.any { it.startsWith("https://qobuz.example.org") })
    }

    @Test
    fun anEmptyPoolSaysSoInsteadOfAskingForAnAccount() = runBlocking {
        val steps = mutableListOf<String>()
        val module = QobuzModule().apply { attach(FakeHost(emptyPool)) }
        val result = module.diagnose(TrackQuery("Blinding Lights", listOf("The Weeknd")), emptyMap()) { steps += it.name + ": " + it.detail }
        assertEquals(ResolveResult.Unavailable(QobuzModule.PoolEmpty), result)
        assertFalse(steps.any { "Add a Qobuz account" in it })
        assertTrue(steps.toString(), steps.any { it.startsWith("ArchivePool key: Accepted") })
        assertTrue(steps.any { it.startsWith("Pool accounts:") } && steps.any { it.startsWith("Pool instances:") })
    }
}
