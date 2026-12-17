package com.omnikit.app.engines

import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlin.math.log2
import kotlin.math.pow

data class PasswordAudit(
    val entropyBits: Double,
    val label: String,
    val score01: Float,
    val crackEstimate: String,
    val tips: List<String>
)

data class TotpResult(
    val code: String,
    val secondsRemaining: Int
)

object SecurityEngine {

    private val random = SecureRandom()

    private val wordlist = listOf(
        "amber", "anchor", "apple", "aurora", "bamboo", "beacon", "berry", "breeze",
        "cactus", "canyon", "cedar", "cipher", "cobalt", "comet", "coral", "cosmos",
        "crystal", "delta", "dolphin", "eclipse", "ember", "falcon", "fjord", "forest",
        "galaxy", "glacier", "harbor", "horizon", "indigo", "island", "jasper", "jelly",
        "kestrel", "lagoon", "lantern", "lotus", "magnet", "mango", "marble", "meadow",
        "meteor", "nebula", "nectar", "obsidian", "olive", "onyx", "orchid", "osprey",
        "pebble", "phoenix", "plasma", "prism", "quartz", "quiver", "raven", "ripple",
        "saffron", "saturn", "sequoia", "silver", "solstice", "spruce", "summit", "timber",
        "topaz", "tundra", "velvet", "vertex", "violet", "voyager", "willow", "zephyr"
    )

    fun generatePassword(
        length: Int = 20,
        upper: Boolean = true,
        lower: Boolean = true,
        digits: Boolean = true,
        symbols: Boolean = true,
        excludeAmbiguous: Boolean = false
    ): String {
        val u = if (excludeAmbiguous) "ABCDEFGHJKLMNPQRSTUVWXYZ" else "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        val l = if (excludeAmbiguous) "abcdefghijkmnopqrstuvwxyz" else "abcdefghijklmnopqrstuvwxyz"
        val d = if (excludeAmbiguous) "23456789" else "0123456789"
        val s = "!@#\$%^&*()-_=+[]{}?"
        val pools = buildList {
            if (upper) add(u)
            if (lower) add(l)
            if (digits) add(d)
            if (symbols) add(s)
        }.ifEmpty { listOf(l, d) }

        val all = pools.joinToString("")
        val chars = mutableListOf<Char>()
        pools.forEach { pool -> chars += pool[random.nextInt(pool.length)] }
        val target = length.coerceIn(4, 128)
        while (chars.size < target) {
            chars += all[random.nextInt(all.length)]
        }
        chars.shuffle(random)
        return chars.take(target).joinToString("")
    }

    fun generatePassphrase(wordCount: Int = 5, separator: String = "-", capitalize: Boolean = true): String {
        val count = wordCount.coerceIn(3, 10)
        return (1..count).joinToString(separator) {
            val w = wordlist[random.nextInt(wordlist.size)]
            if (capitalize) w.replaceFirstChar { it.titlecase() } else w
        }
    }

    fun auditPassword(password: String): PasswordAudit {
        if (password.isEmpty()) {
            return PasswordAudit(0.0, "Empty", 0f, "Instant", listOf("Enter a password to evaluate"))
        }
        var pool = 0
        if (password.any { it in 'a'..'z' }) pool += 26
        if (password.any { it in 'A'..'Z' }) pool += 26
        if (password.any { it in '0'..'9' }) pool += 10
        if (password.any { !it.isLetterOrDigit() }) pool += 32
        val entropy = password.length * log2(pool.coerceAtLeast(1).toDouble())
        val tips = mutableListOf<String>()
        if (password.length < 12) tips += "Use at least 12–16 characters"
        if (!password.any { it.isUpperCase() }) tips += "Add uppercase letters"
        if (!password.any { it.isDigit() }) tips += "Add numbers"
        if (!password.any { !it.isLetterOrDigit() }) tips += "Add symbols or use a 5-word passphrase"
        if (password.toSet().size < password.length / 2) tips += "Avoid repeating characters"

        val guessesPerSec = 1e10
        val seconds = 2.0.pow(entropy.coerceAtMost(120.0)) / guessesPerSec
        val crack = when {
            seconds < 1 -> "Instant"
            seconds < 60 -> "%.0f seconds".format(seconds)
            seconds < 3600 -> "%.0f minutes".format(seconds / 60)
            seconds < 86400 -> "%.1f hours".format(seconds / 3600)
            seconds < 31536000 -> "%.0f days".format(seconds / 86400)
            seconds < 31536000.0 * 1000 -> "%.0f years".format(seconds / 31536000)
            else -> "Centuries+"
        }
        val (label, score) = when {
            entropy < 35 -> "Weak" to 0.25f
            entropy < 55 -> "Fair" to 0.5f
            entropy < 75 -> "Strong" to 0.78f
            else -> "Very Strong" to 1.0f
        }
        return PasswordAudit(entropy, label, score, crack, tips)
    }

    fun encryptAesGcm(plaintext: String, passphrase: String): Result<String> = runCatching {
        require(passphrase.isNotEmpty()) { "Passphrase cannot be empty" }
        val salt = ByteArray(16).also { random.nextBytes(it) }
        val iv = ByteArray(12).also { random.nextBytes(it) }
        val key = deriveAesKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val ciphertext = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
        val packed = ByteArray(salt.size + iv.size + ciphertext.size)
        System.arraycopy(salt, 0, packed, 0, salt.size)
        System.arraycopy(iv, 0, packed, salt.size, iv.size)
        System.arraycopy(ciphertext, 0, packed, salt.size + iv.size, ciphertext.size)
        "OKAES1:" + Base64.getEncoder().encodeToString(packed)
    }

    fun decryptAesGcm(payload: String, passphrase: String): Result<String> = runCatching {
        require(passphrase.isNotEmpty()) { "Passphrase cannot be empty" }
        val clean = payload.trim().removePrefix("OKAES1:")
        val packed = Base64.getDecoder().decode(clean)
        require(packed.size > 28) { "Invalid encrypted payload" }
        val salt = packed.copyOfRange(0, 16)
        val iv = packed.copyOfRange(16, 28)
        val ct = packed.copyOfRange(28, packed.size)
        val key = deriveAesKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        String(cipher.doFinal(ct), StandardCharsets.UTF_8)
    }

    private fun deriveAesKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, 65_536, 256)
        return SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
    }

    fun generateTotp(base32Secret: String, epochSeconds: Long = System.currentTimeMillis() / 1000L, stepSec: Int = 30): Result<TotpResult> = runCatching {
        val keyBytes = decodeBase32(base32Secret)
        require(keyBytes.isNotEmpty()) { "Enter a valid Base32 secret (A-Z, 2-7)" }
        val counter = epochSeconds / stepSec
        val msg = ByteBuffer.allocate(8).putLong(counter).array()
        val mac = Mac.getInstance("HmacSHA1")
        mac.init(SecretKeySpec(keyBytes, "HmacSHA1"))
        val hash = mac.doFinal(msg)
        val offset = hash[hash.size - 1].toInt() and 0x0F
        val binary = ((hash[offset].toInt() and 0x7F) shl 24) or
            ((hash[offset + 1].toInt() and 0xFF) shl 16) or
            ((hash[offset + 2].toInt() and 0xFF) shl 8) or
            (hash[offset + 3].toInt() and 0xFF)
        val otp = (binary % 1_000_000).toString().padStart(6, '0')
        val rem = stepSec - (epochSeconds % stepSec).toInt()
        TotpResult(otp, rem)
    }

    fun decodeBase32(input: String): ByteArray {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
        val clean = input.uppercase().replace(Regex("[^A-Z2-7]"), "")
        val out = mutableListOf<Byte>()
        var buffer = 0
        var bitsLeft = 0
        for (c in clean) {
            val v = alphabet.indexOf(c)
            if (v < 0) continue
            buffer = (buffer shl 5) or v
            bitsLeft += 5
            if (bitsLeft >= 8) {
                bitsLeft -= 8
                out += ((buffer shr bitsLeft) and 0xFF).toByte()
            }
        }
        return out.toByteArray()
    }

    fun sriHashes(content: String): Map<String, String> {
        val bytes = content.toByteArray(StandardCharsets.UTF_8)
        return linkedMapOf(
            "sha256" to "sha256-" + Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-256").digest(bytes)),
            "sha384" to "sha384-" + Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-384").digest(bytes)),
            "sha512" to "sha512-" + Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-512").digest(bytes))
        )
    }

    fun generateApiKey(prefix: String = "ok_live_", byteLength: Int = 24): String {
        val bytes = ByteArray(byteLength.coerceIn(12, 64)).also { random.nextBytes(it) }
        val encoded = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        return "$prefix$encoded"
    }

    fun redactPii(text: String): String {
        var out = text
        out = out.replace(Regex("""[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}"""), "[REDACTED_EMAIL]")
        out = out.replace(Regex("""\b\d{3}-\d{2}-\d{4}\b"""), "[REDACTED_SSN]")
        out = out.replace(Regex("""\b(?:\d[ -]*?){13,16}\b"""), "[REDACTED_CARD]")
        out = out.replace(Regex("""\+?\d{1,3}[-.\s]?\(?\d{3}\)?[-.\s]?\d{3}[-.\s]?\d{4}"""), "[REDACTED_PHONE]")
        out = out.replace(Regex("""\b(?:sk_live_|sk_test_|ghp_|AKIA)[A-Za-z0-9_-]{12,}\b"""), "[REDACTED_SECRET]")
        out = out.replace(Regex("""\b(?:\d{1,3}\.){3}\d{1,3}\b"""), "[REDACTED_IP]")
        return out
    }
}
