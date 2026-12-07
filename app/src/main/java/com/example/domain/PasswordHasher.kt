package com.example.domain

import java.security.MessageDigest
import java.security.SecureRandom

object PasswordHasher {
    private val secureRandom = SecureRandom()
    private const val URL_SAFE_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

    fun hashPassword(password: String): String {
        val salt = ByteArray(16)
        secureRandom.nextBytes(salt)
        val digest = sha256(salt, password.toByteArray(Charsets.UTF_8))
        return "${salt.toHex()}:${digest.toHex()}"
    }

    fun verifyPassword(password: String, storedHash: String): Boolean {
        val parts = storedHash.split(":")
        if (parts.size != 2) return false
        return try {
            val salt = parts[0].hexToBytes()
            val expected = parts[1].hexToBytes()
            val actual = sha256(salt, password.toByteArray(Charsets.UTF_8))
            MessageDigest.isEqual(expected, actual)
        } catch (_: Exception) {
            false
        }
    }

    fun generateQrToken(length: Int = 22): String {
        val chars = CharArray(length) {
            URL_SAFE_CHARS[secureRandom.nextInt(URL_SAFE_CHARS.length)]
        }
        return String(chars)
    }

    private fun sha256(salt: ByteArray, passwordBytes: ByteArray): ByteArray {
        val md = MessageDigest.getInstance("SHA-256")
        md.update(salt)
        md.update(passwordBytes)
        return md.digest()
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.hexToBytes(): ByteArray {
        require(length % 2 == 0) { "Invalid hex length" }
        return ByteArray(length / 2) { i ->
            substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }
}
