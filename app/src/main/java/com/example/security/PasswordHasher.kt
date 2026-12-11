package com.example.security

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordHasher {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 65536
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val BASE64_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

    data class HashResult(val hash: String, val salt: String)

    fun hashPassword(password: String): HashResult {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val derived = deriveKey(password, salt)
        return HashResult(
            hash = encodeBase64(derived),
            salt = encodeBase64(salt)
        )
    }

    fun verifyPassword(password: String, storedHash: String, storedSalt: String): Boolean {
        return try {
            val salt = decodeBase64(storedSalt)
            val expected = decodeBase64(storedHash)
            val actual = deriveKey(password, salt)
            MessageDigest.isEqual(expected, actual)
        } catch (_: Exception) {
            false
        }
    }

    private fun deriveKey(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance(ALGORITHM)
        return factory.generateSecret(spec).encoded
    }

    private fun encodeBase64(bytes: ByteArray): String {
        val out = StringBuilder(((bytes.size + 2) / 3) * 4)
        var i = 0
        while (i < bytes.size) {
            val b0 = bytes[i].toInt() and 0xFF
            val hasB1 = i + 1 < bytes.size
            val hasB2 = i + 2 < bytes.size
            val b1 = if (hasB1) bytes[i + 1].toInt() and 0xFF else 0
            val b2 = if (hasB2) bytes[i + 2].toInt() and 0xFF else 0
            out.append(BASE64_ALPHABET[b0 ushr 2])
            out.append(BASE64_ALPHABET[((b0 and 0x03) shl 4) or (b1 ushr 4)])
            out.append(if (hasB1) BASE64_ALPHABET[((b1 and 0x0F) shl 2) or (b2 ushr 6)] else '=')
            out.append(if (hasB2) BASE64_ALPHABET[b2 and 0x3F] else '=')
            i += 3
        }
        return out.toString()
    }

    private fun decodeBase64(input: String): ByteArray {
        val clean = input.trim().filter { !it.isWhitespace() }
        require(clean.isNotEmpty() && clean.length % 4 == 0) { "Invalid Base64 length" }
        val padding = when {
            clean.endsWith("==") -> 2
            clean.endsWith("=") -> 1
            else -> 0
        }
        val out = ByteArray((clean.length / 4) * 3 - padding)
        var outIdx = 0
        var i = 0
        while (i < clean.length) {
            val c0 = decodeChar(clean[i])
            val c1 = decodeChar(clean[i + 1])
            val c2 = if (clean[i + 2] == '=') 0 else decodeChar(clean[i + 2])
            val c3 = if (clean[i + 3] == '=') 0 else decodeChar(clean[i + 3])
            val triplet = (c0 shl 18) or (c1 shl 12) or (c2 shl 6) or c3
            out[outIdx++] = ((triplet ushr 16) and 0xFF).toByte()
            if (clean[i + 2] != '=') out[outIdx++] = ((triplet ushr 8) and 0xFF).toByte()
            if (clean[i + 3] != '=') out[outIdx++] = (triplet and 0xFF).toByte()
            i += 4
        }
        return out
    }

    private fun decodeChar(ch: Char): Int {
        val idx = BASE64_ALPHABET.indexOf(ch)
        require(idx >= 0) { "Invalid Base64 char" }
        return idx
    }

    fun normalizePhone(rawPhone: String): String {
        val digits = rawPhone.filter { it.isDigit() }
        return if (digits.startsWith("880") && digits.length >= 13) {
            "0" + digits.substring(3)
        } else {
            digits
        }
    }
}
