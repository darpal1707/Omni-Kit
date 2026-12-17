package com.omnikit.app.engines

import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Base64
import java.util.UUID
import java.util.zip.CRC32
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

data class RegexMatchItem(
    val fullMatch: String,
    val start: Int,
    val end: Int,
    val groups: List<String>
)

data class DiffLine(
    val type: DiffType,
    val text: String,
    val leftNum: Int? = null,
    val rightNum: Int? = null
)

enum class DiffType { SAME, ADDED, REMOVED }

data class JwtDecoded(
    val headerJson: String,
    val payloadJson: String,
    val signatureB64: String,
    val algorithm: String,
    val isExpired: Boolean?,
    val signatureValid: Boolean? = null
)

data class SubnetResult(
    val network: String,
    val broadcast: String,
    val netmask: String,
    val wildcard: String,
    val firstHost: String,
    val lastHost: String,
    val usableHosts: Long,
    val totalHosts: Long,
    val cidr: Int
)

object DevEngine {

    private val secureRandom = SecureRandom()

    val regexPresets: List<Pair<String, String>> = listOf(
        "Email Address" to """[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}""",
        "URL / Link" to """https?://[^\s/$.?#].[^\s]*""",
        "ISO Date (YYYY-MM-DD)" to """\b\d{4}-\d{2}-\d{2}\b""",
        "IPv4 Address" to """\b(?:\d{1,3}\.){3}\d{1,3}\b""",
        "Hex Color" to """#(?:[0-9a-fA-F]{3}|[0-9a-fA-F]{6}|[0-9a-fA-F]{8})\b""",
        "Phone Number" to """\+?\d{1,3}?[-.\s]?\(?\d{2,4}\)?[-.\s]?\d{3,4}[-.\s]?\d{4}""",
        "Semantic Version" to """\bv?\d+\.\d+\.\d+(?:-[\w.-]+)?\b""",
        "UUID" to """[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"""
    )

    fun testRegex(
        pattern: String,
        input: String,
        ignoreCase: Boolean = false,
        multiline: Boolean = false
    ): Result<List<RegexMatchItem>> = runCatching {
        if (pattern.isEmpty()) return@runCatching emptyList()
        val opts = buildSet {
            if (ignoreCase) add(RegexOption.IGNORE_CASE)
            if (multiline) add(RegexOption.MULTILINE)
        }
        val regex = Regex(pattern, opts)
        regex.findAll(input).map { m ->
            RegexMatchItem(
                fullMatch = m.value,
                start = m.range.first,
                end = m.range.last + 1,
                groups = m.groupValues.drop(1)
            )
        }.toList()
    }

    fun regexReplace(
        pattern: String,
        input: String,
        replacement: String,
        ignoreCase: Boolean = false,
        multiline: Boolean = false
    ): Result<String> = runCatching {
        if (pattern.isEmpty()) return@runCatching input
        val opts = buildSet {
            if (ignoreCase) add(RegexOption.IGNORE_CASE)
            if (multiline) add(RegexOption.MULTILINE)
        }
        Regex(pattern, opts).replace(input, replacement)
    }

    fun diffLines(leftText: String, rightText: String): List<DiffLine> {
        val a = if (leftText.isEmpty()) emptyList() else leftText.split("\n")
        val b = if (rightText.isEmpty()) emptyList() else rightText.split("\n")
        val m = a.size
        val n = b.size
        val dp = Array(m + 1) { IntArray(n + 1) }
        for (i in m - 1 downTo 0) {
            for (j in n - 1 downTo 0) {
                dp[i][j] = if (a[i] == b[j]) dp[i + 1][j + 1] + 1 else maxOf(dp[i + 1][j], dp[i][j + 1])
            }
        }
        val out = mutableListOf<DiffLine>()
        var i = 0
        var j = 0
        while (i < m && j < n) {
            when {
                a[i] == b[j] -> {
                    out += DiffLine(DiffType.SAME, a[i], i + 1, j + 1)
                    i++; j++
                }
                dp[i + 1][j] >= dp[i][j + 1] -> {
                    out += DiffLine(DiffType.REMOVED, a[i], leftNum = i + 1)
                    i++
                }
                else -> {
                    out += DiffLine(DiffType.ADDED, b[j], rightNum = j + 1)
                    j++
                }
            }
        }
        while (i < m) {
            out += DiffLine(DiffType.REMOVED, a[i], leftNum = i + 1)
            i++
        }
        while (j < n) {
            out += DiffLine(DiffType.ADDED, b[j], rightNum = j + 1)
            j++
        }
        return out
    }

    fun decodeJwt(token: String, hmacSecret: String = ""): Result<JwtDecoded> = runCatching {
        val parts = token.trim().split(".")
        require(parts.size == 3) { "JWT must have 3 dot-separated segments (header.payload.signature)" }
        val decoder = Base64.getUrlDecoder()
        val headerRaw = String(decoder.decode(padBase64(parts[0])), StandardCharsets.UTF_8)
        val payloadRaw = String(decoder.decode(padBase64(parts[1])), StandardCharsets.UTF_8)
        val headerPretty = DataEngine.formatJson(headerRaw).getOrDefault(headerRaw)
        val payloadPretty = DataEngine.formatJson(payloadRaw).getOrDefault(payloadRaw)

        val algMatch = Regex("\"alg\"\\s*:\\s*\"([^\"]+)\"").find(headerRaw)
        val alg = algMatch?.groupValues?.get(1) ?: "unknown"
        val expMatch = Regex("\"exp\"\\s*:\\s*(\\d+)").find(payloadRaw)
        val isExpired = expMatch?.groupValues?.get(1)?.toLongOrNull()?.let { exp ->
            Instant.now().epochSecond > exp
        }

        val sigValid = if (hmacSecret.isNotEmpty() && alg in setOf("HS256", "HS384", "HS512")) {
            val jcaAlg = when (alg) {
                "HS256" -> "HmacSHA256"
                "HS384" -> "HmacSHA384"
                else -> "HmacSHA512"
            }
            val mac = Mac.getInstance(jcaAlg)
            mac.init(SecretKeySpec(hmacSecret.toByteArray(StandardCharsets.UTF_8), jcaAlg))
            val computed = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(mac.doFinal("${parts[0]}.${parts[1]}".toByteArray(StandardCharsets.UTF_8)))
            computed == parts[2]
        } else null

        JwtDecoded(
            headerJson = headerPretty,
            payloadJson = payloadPretty,
            signatureB64 = parts[2],
            algorithm = alg,
            isExpired = isExpired,
            signatureValid = sigValid
        )
    }

    private fun padBase64(s: String): String {
        val rem = s.length % 4
        return if (rem == 0) s else s + "=".repeat(4 - rem)
    }

    fun base64Encode(input: String, urlSafe: Boolean = false): String {
        val bytes = input.toByteArray(StandardCharsets.UTF_8)
        return if (urlSafe) Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        else Base64.getEncoder().encodeToString(bytes)
    }

    fun base64Decode(input: String): Result<String> = runCatching {
        val clean = input.trim().replace("\n", "").replace("\r", "")
        val bytes = if (clean.contains('-') || clean.contains('_')) {
            Base64.getUrlDecoder().decode(padBase64(clean))
        } else {
            Base64.getDecoder().decode(padBase64(clean))
        }
        String(bytes, StandardCharsets.UTF_8)
    }

    fun urlEncode(input: String): String = URLEncoder.encode(input, StandardCharsets.UTF_8.name()).replace("+", "%20")

    fun urlDecode(input: String): Result<String> = runCatching {
        URLDecoder.decode(input, StandardCharsets.UTF_8.name())
    }

    fun parseQueryParams(url: String): List<Pair<String, String>> {
        val query = url.substringAfter('?', "").substringBefore('#')
        if (query.isBlank()) return emptyList()
        return query.split('&').filter { it.isNotBlank() }.map { pair ->
            val k = urlDecode(pair.substringBefore('=')).getOrDefault(pair.substringBefore('='))
            val v = if ('=' in pair) urlDecode(pair.substringAfter('=')).getOrDefault(pair.substringAfter('=')) else ""
            k to v
        }
    }

    fun htmlEncode(input: String): String = input
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#x27;")

    fun htmlDecode(input: String): String = input
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#x27;", "'")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")

    fun computeHashes(input: String, hmacKey: String = ""): Map<String, String> {
        val bytes = input.toByteArray(StandardCharsets.UTF_8)
        val crc = CRC32().apply { update(bytes) }.value
        val result = linkedMapOf<String, String>()
        listOf("MD5", "SHA-1", "SHA-256", "SHA-384", "SHA-512").forEach { alg ->
            result[alg] = digestHex(bytes, alg)
        }
        result["CRC32"] = crc.toString(16).padStart(8, '0')
        if (hmacKey.isNotEmpty()) {
            result["HMAC-SHA256"] = hmacHex(bytes, hmacKey, "HmacSHA256")
            result["HMAC-SHA512"] = hmacHex(bytes, hmacKey, "HmacSHA512")
        }
        return result
    }

    fun digestHex(bytes: ByteArray, algorithm: String): String {
        val md = MessageDigest.getInstance(algorithm)
        return md.digest(bytes).joinToString("") { "%02x".format(it) }
    }

    fun hmacHex(bytes: ByteArray, key: String, algorithm: String): String {
        val mac = Mac.getInstance(algorithm)
        mac.init(SecretKeySpec(key.toByteArray(StandardCharsets.UTF_8), algorithm))
        return mac.doFinal(bytes).joinToString("") { "%02x".format(it) }
    }

    fun generateUuidV4(): String = UUID.randomUUID().toString()

    fun generateUuidV7(): String {
        val millis = System.currentTimeMillis()
        val rand = ByteArray(10)
        secureRandom.nextBytes(rand)
        var msb = (millis and 0xFFFFFFFFFFFFL) shl 16
        msb = msb or 0x7000L // version 7
        msb = msb or (((rand[0].toInt() and 0x0F) shl 8) or (rand[1].toInt() and 0xFF)).toLong()
        var lsb = ((rand[2].toInt() and 0x3F) or 0x80).toLong() shl 56
        for (i in 3..9) {
            lsb = lsb or ((rand[i].toLong() and 0xFFL) shl ((9 - i) * 8))
        }
        return UUID(msb, lsb).toString()
    }

    fun generateNanoId(
        length: Int = 21,
        alphabet: String = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz_-"
    ): String {
        val safeAlpha = alphabet.ifEmpty { "0123456789abcdef" }
        return buildString(length) {
            repeat(length.coerceIn(4, 128)) {
                append(safeAlpha[secureRandom.nextInt(safeAlpha.length)])
            }
        }
    }

    fun formatTimestamp(epochSeconds: Long): Map<String, String> {
        val instant = Instant.ofEpochSecond(epochSeconds)
        val utc = instant.atOffset(ZoneOffset.UTC)
        val local = instant.atZone(ZoneId.systemDefault())
        return linkedMapOf(
            "Unix Seconds" to epochSeconds.toString(),
            "Unix Milliseconds" to (epochSeconds * 1000L).toString(),
            "ISO 8601 (UTC)" to DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(utc),
            "Local Time" to DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z").format(local),
            "RFC 1123" to DateTimeFormatter.RFC_1123_DATE_TIME.format(utc)
        )
    }

    fun formatSql(sql: String): String {
        val keywords = listOf(
            "SELECT", "FROM", "WHERE", "INNER JOIN", "LEFT JOIN", "RIGHT JOIN",
            "FULL JOIN", "JOIN", "ON", "GROUP BY", "ORDER BY", "HAVING",
            "LIMIT", "OFFSET", "INSERT INTO", "VALUES", "UPDATE", "SET",
            "DELETE FROM", "CREATE TABLE", "AND", "OR", "UNION ALL", "UNION"
        )
        var s = sql.trim().replace(Regex("\\s+"), " ")
        for (kw in keywords) {
            s = s.replace(Regex("(?i)\\b${Regex.escape(kw)}\\b"), "\n$kw")
        }
        return s.lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n")
    }

    fun minifySql(sql: String): String =
        sql.replace(Regex("--[^\\n]*"), "").replace(Regex("\\s+"), " ").trim()

    fun formatXml(xml: String): String {
        val cleaned = xml.trim().replace(Regex(">\\s+<"), "><")
        val tokens = cleaned.replace("><", ">\n<").split("\n")
        var indent = 0
        return buildString {
            for (token in tokens) {
                val t = token.trim()
                if (t.isEmpty()) continue
                if (t.startsWith("</")) indent = (indent - 1).coerceAtLeast(0)
                append("  ".repeat(indent)).append(t).append('\n')
                if (t.startsWith("<") && !t.startsWith("</") && !t.startsWith("<?") &&
                    !t.startsWith("<!") && !t.endsWith("/>") && !t.contains("</")
                ) {
                    indent++
                }
            }
        }.trimEnd()
    }

    fun minifyXml(xml: String): String = xml.replace(Regex(">\\s+<"), "><").trim()

    fun formatCss(css: String): String {
        var out = css.replace(Regex("\\s+"), " ").trim()
        out = out.replace("{", " {\n  ").replace(";", ";\n  ").replace("}", "\n}\n")
        return out.lines().map { it.trimEnd() }.filter { it.isNotBlank() }.joinToString("\n")
            .replace("\n  \n}", "\n}")
    }

    fun minifyCss(css: String): String = css
        .replace(Regex("/\\*.*?\\*/", RegexOption.DOT_MATCHES_ALL), "")
        .replace(Regex("\\s+"), " ")
        .replace(Regex("\\s*([{:;,}])\\s*"), "$1")
        .trim()

    fun explainCron(expr: String): Result<String> = runCatching {
        val parts = expr.trim().split(Regex("\\s+"))
        require(parts.size == 5) { "Standard cron has 5 fields: minute hour day-of-month month day-of-week" }
        val (min, hr, dom, mon, dow) = parts
        val minDesc = when {
            min == "*" -> "every minute"
            min.startsWith("*/") -> "every ${min.removePrefix("*/")} minutes"
            else -> "at minute $min"
        }
        val hrDesc = when {
            hr == "*" -> "of every hour"
            hr.startsWith("*/") -> "every ${hr.removePrefix("*/")} hours"
            else -> "past hour $hr"
        }
        val domDesc = if (dom == "*") "" else ", on day $dom of the month"
        val monDesc = if (mon == "*") "" else ", in month $mon"
        val dowDesc = if (dow == "*") "" else ", on weekday $dow"
        "Runs $minDesc $hrDesc$domDesc$monDesc$dowDesc."
    }

    fun convertBase(value: String, fromRadix: Int): Result<Map<String, String>> = runCatching {
        val clean = value.trim().removePrefix("0x").removePrefix("0b").removePrefix("0o")
        val big = clean.toBigInteger(fromRadix)
        linkedMapOf(
            "Binary (2)" to big.toString(2),
            "Octal (8)" to big.toString(8),
            "Decimal (10)" to big.toString(10),
            "Hexadecimal (16)" to big.toString(16).uppercase()
        )
    }

    fun chmodSummary(octal: Int): Pair<String, String> {
        val o = (octal / 100).coerceIn(0, 7)
        val g = ((octal / 10) % 10).coerceIn(0, 7)
        val w = (octal % 10).coerceIn(0, 7)
        fun rwx(n: Int) = buildString {
            append(if (n and 4 != 0) 'r' else '-')
            append(if (n and 2 != 0) 'w' else '-')
            append(if (n and 1 != 0) 'x' else '-')
        }
        val sym = rwx(o) + rwx(g) + rwx(w)
        val octStr = "$o$g$w"
        return octStr to sym
    }

    fun calculateSubnet(cidrInput: String): Result<SubnetResult> = runCatching {
        val parts = cidrInput.trim().split("/")
        require(parts.size == 2) { "Use IPv4/CIDR format, e.g. 192.168.1.10/24" }
        val octets = parts[0].split(".").map { it.toInt() }
        require(octets.size == 4 && octets.all { it in 0..255 }) { "Invalid IPv4 address" }
        val cidr = parts[1].toInt()
        require(cidr in 0..32) { "CIDR prefix must be 0..32" }

        val ipInt = (octets[0].toLong() shl 24) or (octets[1].toLong() shl 16) or
            (octets[2].toLong() shl 8) or octets[3].toLong()
        val mask = if (cidr == 0) 0L else (0xFFFFFFFFL shl (32 - cidr)) and 0xFFFFFFFFL
        val wildcard = mask.inv() and 0xFFFFFFFFL
        val network = ipInt and mask
        val broadcast = network or wildcard
        val total = 1L shl (32 - cidr)
        val usable = when {
            cidr >= 31 -> total
            else -> (total - 2).coerceAtLeast(0)
        }
        val firstHost = if (cidr >= 31) network else network + 1
        val lastHost = if (cidr >= 31) broadcast else broadcast - 1

        fun fmt(v: Long) = "${(v shr 24) and 255}.${(v shr 16) and 255}.${(v shr 8) and 255}.${v and 255}"
        SubnetResult(
            network = fmt(network),
            broadcast = fmt(broadcast),
            netmask = fmt(mask),
            wildcard = fmt(wildcard),
            firstHost = fmt(firstHost),
            lastHost = fmt(lastHost),
            usableHosts = usable,
            totalHosts = total,
            cidr = cidr
        )
    }

    private val morseMap = mapOf(
        'A' to ".-", 'B' to "-...", 'C' to "-.-.", 'D' to "-..", 'E' to ".",
        'F' to "..-.", 'G' to "--.", 'H' to "....", 'I' to "..", 'J' to ".---",
        'K' to "-.-", 'L' to ".-..", 'M' to "--", 'N' to "-.", 'O' to "---",
        'P' to ".--.", 'Q' to "--.-", 'R' to ".-.", 'S' to "...", 'T' to "-",
        'U' to "..-", 'V' to "...-", 'W' to ".--", 'X' to "-..-", 'Y' to "-.--",
        'Z' to "--..", '0' to "-----", '1' to ".----", '2' to "..---", '3' to "...--",
        '4' to "....-", '5' to ".....", '6' to "-....", '7' to "--...", '8' to "---..",
        '9' to "----.", ' ' to "/"
    )

    fun textToBinary(text: String): String =
        text.toByteArray(StandardCharsets.UTF_8).joinToString(" ") {
            (it.toInt() and 0xFF).toString(2).padStart(8, '0')
        }

    fun textToHex(text: String): String =
        text.toByteArray(StandardCharsets.UTF_8).joinToString(" ") { "%02X".format(it) }

    fun textToMorse(text: String): String =
        text.uppercase().mapNotNull { morseMap[it] }.joinToString(" ")

    fun textToUnicodeEscapes(text: String): String =
        text.map { "\\u%04x".format(it.code) }.joinToString("")

    val httpStatuses: List<Triple<Int, String, String>> = listOf(
        Triple(100, "Continue", "Server received request headers; client may send body."),
        Triple(101, "Switching Protocols", "Upgrading protocol (e.g. HTTP to WebSocket)."),
        Triple(200, "OK", "Standard response for successful HTTP requests."),
        Triple(201, "Created", "Request succeeded and a new resource was created."),
        Triple(202, "Accepted", "Request accepted for asynchronous processing."),
        Triple(204, "No Content", "Request succeeded with no response body."),
        Triple(301, "Moved Permanently", "Resource permanently moved to new URI."),
        Triple(302, "Found", "Temporary redirect to another URI."),
        Triple(304, "Not Modified", "Cached resource is still valid."),
        Triple(307, "Temporary Redirect", "Redirect preserving original HTTP method."),
        Triple(308, "Permanent Redirect", "Permanent redirect preserving HTTP method."),
        Triple(400, "Bad Request", "Malformed syntax or invalid parameters."),
        Triple(401, "Unauthorized", "Authentication is required or invalid."),
        Triple(403, "Forbidden", "Authenticated, but lacking permission."),
        Triple(404, "Not Found", "Requested resource could not be found."),
        Triple(405, "Method Not Allowed", "HTTP verb not supported for this endpoint."),
        Triple(409, "Conflict", "Request conflicts with current resource state."),
        Triple(413, "Content Too Large", "Request payload exceeds server limits."),
        Triple(418, "I'm a teapot", "RFC 2324 April Fools' HTCPCP status code."),
        Triple(422, "Unprocessable Content", "Semantically invalid request body."),
        Triple(429, "Too Many Requests", "Rate limit exceeded; retry later."),
        Triple(500, "Internal Server Error", "Unexpected server-side exception."),
        Triple(502, "Bad Gateway", "Invalid response from upstream server."),
        Triple(503, "Service Unavailable", "Server temporarily overloaded or in maintenance."),
        Triple(504, "Gateway Timeout", "Upstream server failed to respond in time.")
    )
}
