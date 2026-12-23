package com.example.core

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID

object SecurityUtils {
    private val secureRandom = SecureRandom()

    fun generateSalt(): String {
        val bytes = ByteArray(16)
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashSecret(secret: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$salt:$secret".toByteArray(Charsets.UTF_8)
        var hash = digest.digest(input)
        // Key stretching (2,000 iterations) for strong offline secret hashing
        repeat(2000) {
            hash = digest.digest(hash)
        }
        return hash.joinToString("") { "%02x".format(it) }
    }

    fun verifySecret(secret: String, salt: String, expectedHash: String): Boolean {
        if (secret.isEmpty() || salt.isEmpty() || expectedHash.isEmpty()) return false
        val actual = hashSecret(secret, salt)
        return MessageDigest.isEqual(
            actual.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }

    fun sha256(content: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        return digest.digest(content.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    fun newId(prefix: String = ""): String {
        val raw = UUID.randomUUID().toString().replace("-", "").take(16)
        return if (prefix.isBlank()) raw else "${prefix}_$raw"
    }
}
