package com.omnikit.app.engines

import java.nio.charset.StandardCharsets
import java.text.Normalizer
import kotlin.math.ceil

data class TextStats(
    val words: Int,
    val characters: Int,
    val charactersNoSpaces: Int,
    val lines: Int,
    val sentences: Int,
    val paragraphs: Int,
    val bytesUtf8: Int,
    val readingMinutes: Int,
    val speakingMinutes: Int
)

data class SocialLimit(
    val platform: String,
    val limit: Int,
    val current: Int
) {
    val remaining: Int get() = limit - current
    val fraction: Float get() = (current.toFloat() / limit.coerceAtLeast(1)).coerceIn(0f, 1.5f)
}

object TextEngine {

    fun analyze(text: String): TextStats {
        val trimmed = text.trim()
        val words = if (trimmed.isEmpty()) 0 else trimmed.split(Regex("\\s+")).size
        val chars = text.length
        val charsNoSpace = text.count { !it.isWhitespace() }
        val lines = if (text.isEmpty()) 0 else text.lines().size
        val sentences = if (trimmed.isEmpty()) 0 else trimmed.split(Regex("[.!?]+")).count { it.isNotBlank() }
        val paragraphs = if (trimmed.isEmpty()) 0 else trimmed.split(Regex("\\n\\s*\\n")).count { it.isNotBlank() }
        val bytes = text.toByteArray(StandardCharsets.UTF_8).size
        val readMin = if (words == 0) 0 else ceil(words / 225.0).toInt()
        val speakMin = if (words == 0) 0 else ceil(words / 140.0).toInt()
        return TextStats(words, chars, charsNoSpace, lines, sentences, paragraphs, bytes, readMin, speakMin)
    }

    fun cleanText(
        text: String,
        trimLines: Boolean = true,
        collapseSpaces: Boolean = true,
        removeEmptyLines: Boolean = true,
        dedupeLines: Boolean = false,
        stripHtml: Boolean = false
    ): String {
        var out = text
        if (stripHtml) {
            out = out.replace(Regex("<[^>]*>"), "")
        }
        var lines = out.lines()
        if (trimLines) lines = lines.map { it.trim() }
        if (collapseSpaces) lines = lines.map { it.replace(Regex("[ \\t]+"), " ") }
        if (removeEmptyLines) lines = lines.filter { it.isNotBlank() }
        if (dedupeLines) lines = lines.distinct()
        return lines.joinToString("\n")
    }

    fun convertCase(text: String, mode: String): String {
        val words = text
            .replace(Regex("([a-z])([A-Z])"), "$1 $2")
            .replace(Regex("[_\\-]+"), " ")
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }

        return when (mode) {
            "UPPER" -> text.uppercase()
            "lower" -> text.lowercase()
            "Title Case" -> text.split(" ").joinToString(" ") { w ->
                w.lowercase().replaceFirstChar { it.titlecase() }
            }
            "Sentence case" -> text.lowercase().replace(Regex("(^|[.!?]\\s+)([a-z])")) { m ->
                m.groupValues[1] + m.groupValues[2].uppercase()
            }
            "camelCase" -> words.mapIndexed { idx, w ->
                val l = w.lowercase()
                if (idx == 0) l else l.replaceFirstChar { it.titlecase() }
            }.joinToString("")
            "PascalCase" -> words.joinToString("") { it.lowercase().replaceFirstChar { c -> c.titlecase() } }
            "snake_case" -> words.joinToString("_") { it.lowercase() }
            "kebab-case" -> words.joinToString("-") { it.lowercase() }
            "CONSTANT_CASE" -> words.joinToString("_") { it.uppercase() }
            else -> text
        }
    }

    fun transformLines(text: String, op: String, prefix: String = "", suffix: String = ""): String {
        val lines = text.lines()
        return when (op) {
            "sort_az" -> lines.sortedBy { it.lowercase() }.joinToString("\n")
            "sort_za" -> lines.sortedByDescending { it.lowercase() }.joinToString("\n")
            "sort_len" -> lines.sortedBy { it.length }.joinToString("\n")
            "reverse" -> lines.reversed().joinToString("\n")
            "dedupe" -> lines.distinct().joinToString("\n")
            "remove_empty" -> lines.filter { it.isNotBlank() }.joinToString("\n")
            "shuffle" -> lines.shuffled().joinToString("\n")
            "number" -> lines.mapIndexed { idx, l -> "${idx + 1}. $l" }.joinToString("\n")
            "wrap" -> lines.joinToString("\n") { "$prefix$it$suffix" }
            else -> text
        }
    }

    fun extract(text: String, kind: String): List<String> {
        val regex = when (kind) {
            "URLs" -> Regex("""https?://[^\s<>"'()]+""")
            "Emails" -> Regex("""[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}""")
            "Hashtags" -> Regex("""#[A-Za-z0-9_]+""")
            "Mentions" -> Regex("""@[A-Za-z0-9_]+""")
            "IPv4" -> Regex("""\b(?:\d{1,3}\.){3}\d{1,3}\b""")
            "Numbers" -> Regex("""-?\d+(?:\.\d+)?""")
            else -> return emptyList()
        }
        return regex.findAll(text).map { it.value }.distinct().toList()
    }

    fun slugify(input: String): String {
        val normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        return normalized.lowercase()
            .replace(Regex("[^a-z0-9\\s-]"), "")
            .trim()
            .replace(Regex("[\\s-]+"), "-")
    }

    fun wordFrequency(text: String, limit: Int = 25): List<Pair<String, Int>> {
        val words = Regex("[A-Za-z0-9']+").findAll(text.lowercase()).map { it.value }.toList()
        return words.groupingBy { it }.eachCount()
            .entries.sortedByDescending { it.value }
            .take(limit)
            .map { it.key to it.value }
    }

    fun caesarCipher(text: String, shift: Int): String {
        val s = ((shift % 26) + 26) % 26
        return text.map { c ->
            when (c) {
                in 'a'..'z' -> ('a'.code + (c.code - 'a'.code + s) % 26).toChar()
                in 'A'..'Z' -> ('A'.code + (c.code - 'A'.code + s) % 26).toChar()
                else -> c
            }
        }.joinToString("")
    }

    fun atbashCipher(text: String): String = text.map { c ->
        when (c) {
            in 'a'..'z' -> ('z'.code - (c.code - 'a'.code)).toChar()
            in 'A'..'Z' -> ('Z'.code - (c.code - 'A'.code)).toChar()
            else -> c
        }
    }.joinToString("")

    private val loremSentences = listOf(
        "OmniKit processes every document, image, and dataset right on your device with zero cloud uploads.",
        "Expressive spring physics and morphing shapes make everyday productivity feel tactile and fluid.",
        "Offline-first privacy ensures your contracts, photos, and credentials never leave local memory.",
        "Convert spreadsheets, inspect magic bytes, and sign PDFs instantaneously without an account.",
        "Designed with adaptive Material 3 color roles for effortless legibility in light and dark themes.",
        "Fast local algorithms keep latency near zero even when working completely offline on the go."
    )

    fun generateLorem(paragraphs: Int = 3): String =
        (1..paragraphs.coerceIn(1, 15)).joinToString("\n\n") { p ->
            (0..3).joinToString(" ") { idx -> loremSentences[(p + idx) % loremSentences.size] }
        }

    fun socialLimits(text: String): List<SocialLimit> {
        val len = text.length
        return listOf(
            SocialLimit("X / Twitter Post", 280, len),
            SocialLimit("SMS Segment", 160, len),
            SocialLimit("SEO Meta Title", 60, len),
            SocialLimit("SEO Meta Description", 160, len),
            SocialLimit("YouTube Title", 100, len),
            SocialLimit("Instagram Caption", 2200, len),
            SocialLimit("TikTok Caption", 2200, len),
            SocialLimit("LinkedIn Post", 3000, len),
            SocialLimit("YouTube Description", 5000, len)
        )
    }

    fun formatInstagramCaption(caption: String, hashtags: String): String {
        val invisibleSpace = "\u2800"
        val cleaned = caption.lines().joinToString("\n") { line ->
            if (line.isBlank()) invisibleSpace else line.trimEnd()
        }
        val tags = hashtags.trim()
            .split(Regex("[\\s,]+"))
            .filter { it.isNotBlank() }
            .map { if (it.startsWith("#")) it else "#$it" }
            .distinct()
            .joinToString(" ")
        return if (tags.isEmpty()) cleaned else "$cleaned\n$invisibleSpace\n$tags"
    }

    /**
     * Converts common LaTeX math expressions into clean Unicode math rendering for instant native preview.
     */
    fun renderLatexToUnicode(latex: String): String {
        var s = latex
        val replacements = listOf(
            "\\alpha" to "α", "\\beta" to "β", "\\gamma" to "γ", "\\delta" to "δ",
            "\\epsilon" to "ε", "\\theta" to "θ", "\\lambda" to "λ", "\\mu" to "μ",
            "\\pi" to "π", "\\sigma" to "σ", "\\phi" to "φ", "\\omega" to "ω",
            "\\Delta" to "Δ", "\\Sigma" to "Σ", "\\Omega" to "Ω", "\\Pi" to "Π",
            "\\infty" to "∞", "\\pm" to "±", "\\mp" to "∓", "\\times" to "×",
            "\\div" to "÷", "\\cdot" to "·", "\\leq" to "≤", "\\geq" to "≥",
            "\\neq" to "≠", "\\approx" to "≈", "\\equiv" to "≡", "\\in" to "∈",
            "\\notin" to "∉", "\\subset" to "⊂", "\\cup" to "∪", "\\cap" to "∩",
            "\\forall" to "∀", "\\exists" to "∃", "\\nabla" to "∇", "\\partial" to "∂",
            "\\int" to "∫", "\\sum" to "∑", "\\prod" to "∏", "\\sqrt" to "√",
            "\\rightarrow" to "→", "\\leftarrow" to "←", "\\Rightarrow" to "⇒",
            "\\Leftrightarrow" to "⇔", "\\ldots" to "…", "\\degree" to "°"
        )
        for ((k, v) in replacements) s = s.replace(k, v)
        // Simplify \frac{a}{b} -> (a)/(b)
        s = Regex("""\\frac\{([^{}]+)\}\{([^{}]+)\}""").replace(s) { m ->
            "(${m.groupValues[1]}) / (${m.groupValues[2]})"
        }
        val supMap = mapOf('0' to '⁰', '1' to '¹', '2' to '²', '3' to '³', '4' to '⁴', '5' to '⁵', '6' to '⁶', '7' to '⁷', '8' to '⁸', '9' to '⁹', 'n' to 'ⁿ', '+' to '⁺', '-' to '⁻')
        s = Regex("""\^\{([0-9n+-]+)\}""").replace(s) { m ->
            m.groupValues[1].map { supMap[it] ?: it }.joinToString("")
        }
        s = Regex("""\^([0-9n])""").replace(s) { m ->
            (supMap[m.groupValues[1][0]] ?: m.groupValues[1][0]).toString()
        }
        return s.replace("\\left", "").replace("\\right", "").replace("$$", "").replace("$", "")
    }
}
