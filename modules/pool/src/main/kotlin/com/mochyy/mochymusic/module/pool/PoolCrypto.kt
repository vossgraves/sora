/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.mochyy.mochymusic.module.pool

import java.security.MessageDigest
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

object PoolCrypto {
    const val PREFIX = "enc:1:"
    private const val GCM_TAG_BITS = 128
    private const val CLIENT_KEY_DOMAIN = "archivepool-client:"

    fun isEncrypted(value: String?): Boolean = value != null && value.startsWith(PREFIX)

    fun deriveClientKey(readKey: String): SecretKeySpec? {
        val trimmed = readKey.trim()
        if (trimmed.isEmpty()) return null
        val bytes = MessageDigest.getInstance("SHA-256").digest((CLIENT_KEY_DOMAIN + trimmed).toByteArray(Charsets.UTF_8))
        return SecretKeySpec(bytes, "AES")
    }

    fun decryptWith(blob: String, secret: SecretKeySpec?): String? {
        if (secret == null || !blob.startsWith(PREFIX)) return null
        val parts = blob.substring(PREFIX.length).split(":")
        if (parts.size != 2) return null
        return runCatching {
            val iv = Base64.getMimeDecoder().decode(parts[0])
            val data = Base64.getMimeDecoder().decode(parts[1])
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secret, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(data), Charsets.UTF_8)
        }.getOrNull()
    }

    fun maybeDecryptWith(value: String?, secret: SecretKeySpec?): String? {
        if (value == null) return null
        if (!value.startsWith(PREFIX)) return value
        return decryptWith(value, secret)
    }

    internal fun encryptForTest(plain: String, secret: SecretKeySpec, iv: ByteArray): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secret, GCMParameterSpec(GCM_TAG_BITS, iv))
        val enc = Base64.getEncoder()
        return PREFIX + enc.encodeToString(iv) + ":" + enc.encodeToString(cipher.doFinal(plain.toByteArray(Charsets.UTF_8)))
    }
}
