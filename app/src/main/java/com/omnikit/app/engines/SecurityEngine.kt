package com.omnikit.app.engines

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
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

enum class UsernameType(val label: String) {
    RANDOM_WORD("Random word"),
    TWO_WORDS("Two words"),
    PLUS_ADDRESSED_EMAIL("Plus addressed email"),
    CATCH_ALL_EMAIL("Catch-all email")
}

object SecurityEngine {

    private val random = SecureRandom()

    private val wordlist = listOf(
        "acorn", "amber", "anchor", "apple", "apricot", "atlas", "aurora", "badge",
        "bamboo", "banjo", "beacon", "berry", "bison", "blossom", "breeze", "bridge",
        "cactus", "canopy", "canyon", "casket", "cedar", "chalk", "chuck", "cipher",
        "citadel", "clover", "cobalt", "comet", "compass", "coral", "corrosive", "cosmos",
        "crater", "cricket", "crystal", "cyclone", "dahlia", "delighted", "delta", "dolphin",
        "drizzle", "eclipse", "ember", "emerald", "falcon", "feather", "fennel", "fjord",
        "flint", "forest", "fossil", "galaxy", "garnet", "geyser", "glacier", "granite",
        "harbor", "harvest", "hazel", "horizon", "indigo", "island", "ivory", "jasper",
        "juniper", "kayak", "kestrel", "kindle", "lagoon", "lantern", "laurel", "lemon",
        "linden", "lotus", "magnet", "mango", "maple", "marble", "meadow", "meteor",
        "mineral", "monarch", "mosaic", "nebula", "nectar", "nutmeg", "oasis", "obsidian",
        "olive", "onscreen", "onyx", "orchid", "origami", "osprey", "otter", "papaya",
        "pebble", "pelican", "pepper", "phoenix", "pioneer", "pistachio", "plasma", "plume",
        "prism", "quartz", "quiver", "radish", "raven", "rebuttal", "redwood", "ripple",
        "river", "saffron", "sake", "sandal", "saturn", "sequoia", "shelter", "silver",
        "solstice", "sparrow", "spruce", "summit", "sundial", "thistle", "timber", "topaz",
        "tundra", "tulip", "velvet", "vertex", "violet", "voyager", "walnut", "willow",
        "wren", "zephyr"
    )

    fun generatePassword(
        length: Int = 18,
        upper: Boolean = true,
        lower: Boolean = true,
        digits: Boolean = true,
        symbols: Boolean = true,
        minNumbers: Int = 2,
        minSpecial: Int = 3,
        excludeAmbiguous: Boolean = false
    ): String {
        val u = if (excludeAmbiguous) "ABCDEFGHJKLMNPQRSTUVWXYZ" else "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        val l = if (excludeAmbiguous) "abcdefghijkmnopqrstuvwxyz" else "abcdefghijklmnopqrstuvwxyz"
        val d = if (excludeAmbiguous) "23456789" else "0123456789"
        val s = "!@#\$%^&*"

        val target = length.coerceIn(7, 128)
        val pools = buildList {
            if (upper) add(u)
            if (lower) add(l)
            if (digits) add(d)
            if (symbols) add(s)
        }.ifEmpty { listOf(l, d) }

        val chars = mutableListOf<Char>()

        // Reserve at least 1 uppercase and 1 lowercase if enabled and space allows
        val minLettersNeeded = (if (upper) 1 else 0) + (if (lower) 1 else 0)
        val remainingForMins = (target - minLettersNeeded).coerceAtLeast(0)

        var reqNums = if (digits) minNumbers.coerceIn(0, remainingForMins) else 0
        var reqSpec = if (symbols) minSpecial.coerceIn(0, remainingForMins) else 0
        if (reqNums + reqSpec > remainingForMins) {
            val scale = remainingForMins.toDouble() / (reqNums + reqSpec).coerceAtLeast(1)
            reqNums = (reqNums * scale).toInt()
            reqSpec = (remainingForMins - reqNums).coerceAtLeast(0)
        }

        if (upper && chars.size < target) chars += u[random.nextInt(u.length)]
        if (lower && chars.size < target) chars += l[random.nextInt(l.length)]
        repeat(reqNums) { if (chars.size < target) chars += d[random.nextInt(d.length)] }
        repeat(reqSpec) { if (chars.size < target) chars += s[random.nextInt(s.length)] }

        // If digits/symbols enabled with min=0, still ensure pools can contribute naturally
        val all = pools.joinToString("")
        while (chars.size < target) {
            chars += all[random.nextInt(all.length)]
        }
        chars.shuffle(random)
        return chars.take(target).joinToString("")
    }

    fun generatePassphrase(
        wordCount: Int = 6,
        separator: String = "-",
        capitalize: Boolean = false,
        includeNumber: Boolean = false
    ): String {
        val count = wordCount.coerceIn(3, 20)
        val chosen = MutableList(count) {
            val w = wordlist[random.nextInt(wordlist.size)]
            if (capitalize) w.replaceFirstChar { it.titlecase() } else w
        }
        if (includeNumber && chosen.isNotEmpty()) {
            val idx = random.nextInt(chosen.size)
            chosen[idx] = chosen[idx] + random.nextInt(10).toString()
        }
        return chosen.joinToString(separator)
    }

    fun generateUsername(
        type: UsernameType = UsernameType.RANDOM_WORD,
        capitalize: Boolean = false,
        includeNumber: Boolean = false,
        emailOrDomain: String = ""
    ): String {
        fun nextWord(): String {
            val w = wordlist[random.nextInt(wordlist.size)]
            return if (capitalize) w.replaceFirstChar { it.titlecase() } else w
        }
        fun randomDigits(n: Int = 4): String = (1..n).joinToString("") { random.nextInt(10).toString() }
        fun randomToken(n: Int = 8): String {
            val chars = "abcdefghijklmnopqrstuvwxyz0123456789"
            return (1..n).map { chars[random.nextInt(chars.length)] }.joinToString("")
        }

        return when (type) {
            UsernameType.RANDOM_WORD -> {
                val base = nextWord()
                if (includeNumber) "$base${randomDigits(4)}" else base
            }
            UsernameType.TWO_WORDS -> {
                val w1 = nextWord()
                val w2 = nextWord()
                val sep = if (capitalize) "" else "_"
                val base = "$w1$sep$w2"
                if (includeNumber) "$base${randomDigits(3)}" else base
            }
            UsernameType.PLUS_ADDRESSED_EMAIL -> {
                val cleaned = emailOrDomain.trim().ifBlank { "user@example.com" }
                val at = cleaned.indexOf('@')
                val local = if (at > 0) cleaned.substring(0, at) else cleaned
                val domain = if (at > 0 && at < cleaned.lastIndex) cleaned.substring(at + 1) else "example.com"
                "$local+${randomToken(8)}@$domain"
            }
            UsernameType.CATCH_ALL_EMAIL -> {
                val domain = emailOrDomain.trim().removePrefix("@").ifBlank { "example.com" }
                val word = wordlist[random.nextInt(wordlist.size)]
                "$word.${randomToken(5)}@$domain"
            }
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
        if (!password.any { !it.isLetterOrDigit() }) tips += "Add symbols or use a 6-word passphrase"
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
        out = out.replace(Regex("""\b\d{3}[-.\s]?\d{2}[-.\s]?\d{4}\b"""), "[REDACTED_SSN]")
        out = out.replace(Regex("""\b(?:\+?\d{1,3}[-.\s]?)?(?:\(?\d{3}\)?[-.\s]?)\d{3}[-.\s]?\d{4}\b"""), "[REDACTED_PHONE]")
        out = out.replace(Regex("""\b(?:\d[ -]*?){13,16}\b"""), "[REDACTED_CARD]")
        out = out.replace(Regex("""\b(?:\d{1,3}\.){3}\d{1,3}\b"""), "[REDACTED_IP]")
        out = out.replace(Regex("""\b(?:sk_live_|pk_live_|ghp_|AKIA)[A-Za-z0-9_\-]{8,}\b"""), "[REDACTED_SECRET]")
        return out
    }
}
