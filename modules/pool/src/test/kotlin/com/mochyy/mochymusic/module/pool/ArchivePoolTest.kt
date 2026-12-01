package com.mochyy.mochymusic.module.pool

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArchivePoolTest {
    private val readKey = "test-read-key-not-real"
    private val secret = PoolCrypto.deriveClientKey(readKey)!!
    private val iv = ByteArray(12) { it.toByte() }

    @Test
    fun roundTripsWithTheDerivedKey() {
        val blob = PoolCrypto.encryptForTest("hello", secret, iv)
        assertTrue(PoolCrypto.isEncrypted(blob))
        assertEquals("hello", PoolCrypto.decryptWith(blob, secret))
        assertNull(PoolCrypto.decryptWith(blob, PoolCrypto.deriveClientKey("other")))
        assertEquals("plain", PoolCrypto.maybeDecryptWith("plain", secret))
    }

    @Test
    fun parsesStatusCategories() {
        val body = """{"categories":[{"service":"tidal","kind":"account","total":9,"alive":0,"health":"down"},{"service":"qobuz","kind":"api","total":0,"alive":0,"health":"unknown"}]}"""
        val c = ArchivePoolClient.parseStatus(body)!!
        assertEquals(2, c.size)
        assertEquals(PoolCategory("tidal", "account", 9, 0, "down"), c[0])
        assertNull(ArchivePoolClient.parseStatus("not json"))
    }

    @Test
    fun feedDecryptsAndCountsWhatItCannot() {
        fun enc(s: String) = PoolCrypto.encryptForTest(s, secret, iv)
        val body = """{"encryption":"read-key","qobuz":{"accounts":[{"id":"1","token":"${enc("tok")}","appId":"${enc("app")}","appSecret":"${enc("sec")}"}]},
            "tidal":[{"id":"2","token":"enc:1:AAAA:BBBB"}]}"""
        val feed = ArchivePoolClient.parseFeed(body, readKey)
        assertEquals(listOf(QobuzPoolAccount("1", "tok", "app", "sec")), feed.qobuz)
        assertTrue(feed.tidal.isEmpty())
        assertEquals(1, feed.undecryptable)
    }

    @Test
    fun noKeyMeansNoRequest() {
        var called = false
        val client = ArchivePoolClient(http = { called = true; error("no") }, apiKey = { "" })
        assertEquals(0, client.accounts().code)
        assertTrue(!called)
    }
}
