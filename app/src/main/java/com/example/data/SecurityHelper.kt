package com.example.data

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object SecurityHelper {
    private const val LEGACY_SALT = "MughalMart_v1_PK_"
    private const val PBKDF2_PREFIX = "pbkdf2"
    private const val PBKDF2_ITERATIONS = 12_000
    private const val SALT_BYTES = 16
    private const val KEY_BITS = 256

    const val MAX_LOGIN_ATTEMPTS = 5
    const val LOCKOUT_DURATION_MILLIS = 60_000L
    const val PORTAL_AUTO_LOCK_MILLIS = 15L * 60_000L
    const val OWNER_ADMIN_EMAIL = "mughalg36502@gmail.com"

    private val secureRandom = SecureRandom()

    /**
     * Produces a salted PBKDF2-HMAC-SHA256 hash formatted as:
     * pbkdf2$<iterations>$<saltHex>$<derivedKeyHex>
     */
    fun hashSecret(raw: String): String {
        val clean = raw.trim()
        val salt = ByteArray(SALT_BYTES)
        secureRandom.nextBytes(salt)
        val derived = pbkdf2(clean, salt, PBKDF2_ITERATIONS, KEY_BITS)
        return "$PBKDF2_PREFIX$$PBKDF2_ITERATIONS$${salt.toHex()}$${derived.toHex()}"
    }

    /**
     * Constant-time verification supporting both PBKDF2 hashes and legacy SHA-256 hashes.
     */
    fun verifySecret(raw: String, storedHash: String): Boolean {
        val clean = raw.trim()
        if (clean.isEmpty() || storedHash.isBlank()) return false

        if (storedHash.startsWith("$PBKDF2_PREFIX$")) {
            val parts = storedHash.split("$")
            if (parts.size != 4) return false
            val iterations = parts[1].toIntOrNull() ?: return false
            if (iterations < 1000 || iterations > 500_000) return false
            val salt = parts[2].fromHexOrNull() ?: return false
            val expected = parts[3].fromHexOrNull() ?: return false
            val actual = pbkdf2(clean, salt, iterations, expected.size * 8)
            return MessageDigest.isEqual(actual, expected)
        }

        // Legacy fallback for pre-seeded databases; upgraded automatically upon login
        val digest = MessageDigest.getInstance("SHA-256")
        val legacyBytes = digest.digest((LEGACY_SALT + clean).toByteArray(Charsets.UTF_8))
        val expectedBytes = storedHash.fromHexOrNull() ?: return false
        return MessageDigest.isEqual(legacyBytes, expectedBytes)
    }

    fun needsRehash(storedHash: String): Boolean {
        return !storedHash.startsWith("$PBKDF2_PREFIX$$PBKDF2_ITERATIONS$")
    }

    fun isWeakSecret(raw: String): Boolean {
        val t = raw.trim()
        val common = setOf("1234", "123456", "0000", "000000", "1111", "111111", "password", "staff123", "admin123")
        return t.lowercase(Locale.US) in common || t.toSet().size <= 1
    }

    fun isValidOwnerPin(raw: String): Boolean {
        val t = raw.trim()
        return t.length in 6..10 && t.all { it.isDigit() } && !isWeakSecret(t)
    }

    fun isValidPassword(raw: String): Boolean {
        val t = raw.trim()
        return t.length >= 6 && !isWeakSecret(t)
    }

    /** Strips control characters and caps length to match Firestore rule bounds. */
    fun sanitizeText(input: String, maxLen: Int): String {
        return input
            .replace(Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F]"), "")
            .trim()
            .take(maxLen)
    }

    fun normalizePartKey(partNumber: String): String {
        return partNumber
            .lowercase(Locale.US)
            .replace(Regex("[\\s\\-_/\\\\,()]+"), "")
    }

    fun isValidPakistaniMobile(input: String): Boolean {
        val digits = input.filter { it.isDigit() }
        return digits.length == 11 && digits.startsWith("03")
    }

    fun normalizeWhatsAppPkNumber(phone: String): String {
        val digits = phone.filter { it.isDigit() }
        return when {
            digits.startsWith("923") && digits.length == 12 -> digits
            digits.startsWith("03") && digits.length == 11 -> "92${digits.substring(1)}"
            else -> digits
        }
    }

    fun formatMobileDisplay(input: String): String {
        val digits = input.filter { it.isDigit() }.take(11)
        return if (digits.length > 4) {
            "${digits.substring(0, 4)}-${digits.substring(4)}"
        } else {
            digits
        }
    }

    private fun pbkdf2(password: String, salt: ByteArray, iterations: Int, keyBits: Int): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, keyBits)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.fromHexOrNull(): ByteArray? {
        if (length % 2 != 0 || isEmpty()) return null
        return runCatching {
            ByteArray(length / 2) { idx ->
                substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
            }
        }.getOrNull()
    }
}
