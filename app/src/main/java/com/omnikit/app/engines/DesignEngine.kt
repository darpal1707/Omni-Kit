package com.omnikit.app.engines

import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class ColorFormats(
    val hex: String,
    val rgb: String,
    val hsl: String,
    val hsv: String,
    val oklch: String,
    val cmyk: String
)

data class ContrastResult(
    val ratio: Double,
    val aaNormal: Boolean,
    val aaLarge: Boolean,
    val aaaNormal: Boolean,
    val aaaLarge: Boolean
)

object DesignEngine {

    fun parseHex(hex: String): Triple<Int, Int, Int>? {
        val clean = hex.trim().removePrefix("#")
        return when (clean.length) {
            3 -> {
                val r = "${clean[0]}${clean[0]}".toIntOrNull(16) ?: return null
                val g = "${clean[1]}${clean[1]}".toIntOrNull(16) ?: return null
                val b = "${clean[2]}${clean[2]}".toIntOrNull(16) ?: return null
                Triple(r, g, b)
            }
            6 -> {
                val r = clean.substring(0, 2).toIntOrNull(16) ?: return null
                val g = clean.substring(2, 4).toIntOrNull(16) ?: return null
                val b = clean.substring(4, 6).toIntOrNull(16) ?: return null
                Triple(r, g, b)
            }
            else -> null
        }
    }

    fun toHex(r: Int, g: Int, b: Int): String =
        "#%02X%02X%02X".format(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))

    fun rgbToHsl(r: Int, g: Int, b: Int): Triple<Float, Float, Float> {
        val rf = r / 255f
        val gf = g / 255f
        val bf = b / 255f
        val max = maxOf(rf, gf, bf)
        val min = minOf(rf, gf, bf)
        val l = (max + min) / 2f
        val d = max - min
        if (d == 0f) return Triple(0f, 0f, l * 100f)
        val s = if (l > 0.5f) d / (2f - max - min) else d / (max + min)
        val h = when (max) {
            rf -> ((gf - bf) / d + (if (gf < bf) 6f else 0f)) * 60f
            gf -> ((bf - rf) / d + 2f) * 60f
            else -> ((rf - gf) / d + 4f) * 60f
        }
        return Triple(h, s * 100f, l * 100f)
    }

    fun hslToRgb(h: Float, sPct: Float, lPct: Float): Triple<Int, Int, Int> {
        val hNorm = ((h % 360f) + 360f) % 360f
        val s = (sPct / 100f).coerceIn(0f, 1f)
        val l = (lPct / 100f).coerceIn(0f, 1f)
        val c = (1f - kotlin.math.abs(2f * l - 1f)) * s
        val x = c * (1f - kotlin.math.abs((hNorm / 60f) % 2f - 1f))
        val m = l - c / 2f
        val (r1, g1, b1) = when {
            hNorm < 60f -> Triple(c, x, 0f)
            hNorm < 120f -> Triple(x, c, 0f)
            hNorm < 180f -> Triple(0f, c, x)
            hNorm < 240f -> Triple(0f, x, c)
            hNorm < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        return Triple(
            ((r1 + m) * 255f).roundToInt().coerceIn(0, 255),
            ((g1 + m) * 255f).roundToInt().coerceIn(0, 255),
            ((b1 + m) * 255f).roundToInt().coerceIn(0, 255)
        )
    }

    fun rgbToHsv(r: Int, g: Int, b: Int): Triple<Float, Float, Float> {
        val rf = r / 255f; val gf = g / 255f; val bf = b / 255f
        val max = maxOf(rf, gf, bf)
        val min = minOf(rf, gf, bf)
        val d = max - min
        val h = when {
            d == 0f -> 0f
            max == rf -> 60f * (((gf - bf) / d) % 6f)
            max == gf -> 60f * (((bf - rf) / d) + 2f)
            else -> 60f * (((rf - gf) / d) + 4f)
        }.let { if (it < 0f) it + 360f else it }
        val s = if (max == 0f) 0f else (d / max) * 100f
        return Triple(h, s, max * 100f)
    }

    fun rgbToOklch(r: Int, g: Int, b: Int): Triple<Double, Double, Double> {
        fun lin(c: Int): Double {
            val v = c / 255.0
            return if (v <= 0.04045) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        val lr = lin(r); val lg = lin(g); val lb = lin(b)
        val l = cbrt(0.4122214708 * lr + 0.5363325363 * lg + 0.0514459929 * lb)
        val m = cbrt(0.2119034982 * lr + 0.6806995451 * lg + 0.1073969566 * lb)
        val s = cbrt(0.0883024619 * lr + 0.2817188376 * lg + 0.6299787005 * lb)
        val okL = 0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s
        val okA = 1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s
        val okB = 0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s
        val chroma = sqrt(okA * okA + okB * okB)
        var hue = Math.toDegrees(atan2(okB, okA))
        if (hue < 0) hue += 360.0
        return Triple(okL * 100.0, chroma, hue)
    }

    fun describeColor(r: Int, g: Int, b: Int): ColorFormats {
        val (h, s, l) = rgbToHsl(r, g, b)
        val (hv, sv, vv) = rgbToHsv(r, g, b)
        val (ol, oc, oh) = rgbToOklch(r, g, b)
        val rf = r / 255.0; val gf = g / 255.0; val bf = b / 255.0
        val k = 1.0 - maxOf(rf, gf, bf)
        val c = if (k == 1.0) 0.0 else (1.0 - rf - k) / (1.0 - k)
        val m = if (k == 1.0) 0.0 else (1.0 - gf - k) / (1.0 - k)
        val y = if (k == 1.0) 0.0 else (1.0 - bf - k) / (1.0 - k)
        return ColorFormats(
            hex = toHex(r, g, b),
            rgb = "rgb($r, $g, $b)",
            hsl = "hsl(${h.roundToInt()}deg, ${s.roundToInt()}%, ${l.roundToInt()}%)",
            hsv = "hsv(${hv.roundToInt()}°, ${sv.roundToInt()}%, ${vv.roundToInt()}%)",
            oklch = "oklch(%.1f%% %.3f %.1f)".format(ol, oc, oh),
            cmyk = "cmyk(${(c * 100).roundToInt()}%, ${(m * 100).roundToInt()}%, ${(y * 100).roundToInt()}%, ${(k * 100).roundToInt()}%)"
        )
    }

    fun relativeLuminance(r: Int, g: Int, b: Int): Double {
        fun ch(v: Int): Double {
            val s = v / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * ch(r) + 0.7152 * ch(g) + 0.0722 * ch(b)
    }

    fun contrastRatio(fg: Triple<Int, Int, Int>, bg: Triple<Int, Int, Int>): ContrastResult {
        val l1 = relativeLuminance(fg.first, fg.second, fg.third)
        val l2 = relativeLuminance(bg.first, bg.second, bg.third)
        val ratio = (maxOf(l1, l2) + 0.05) / (minOf(l1, l2) + 0.05)
        return ContrastResult(
            ratio = (ratio * 100).roundToInt() / 100.0,
            aaNormal = ratio >= 4.5,
            aaLarge = ratio >= 3.0,
            aaaNormal = ratio >= 7.0,
            aaaLarge = ratio >= 4.5
        )
    }

    fun generateHarmony(r: Int, g: Int, b: Int, type: String): List<Triple<Int, Int, Int>> {
        val (h, s, l) = rgbToHsl(r, g, b)
        return when (type) {
            "Complementary" -> listOf(hslToRgb(h, s, l), hslToRgb(h + 180f, s, l))
            "Analogous" -> listOf(-30f, -15f, 0f, 15f, 30f).map { hslToRgb(h + it, s, l) }
            "Triadic" -> listOf(0f, 120f, 240f).map { hslToRgb(h + it, s, l) }
            "Split-Comp" -> listOf(0f, 150f, 210f).map { hslToRgb(h + it, s, l) }
            "Shades & Tints" -> listOf(90f, 75f, 60f, 45f, 30f, 18f).map { hslToRgb(h, s, it) }
            else -> listOf(0f, 72f, 144f, 216f, 288f).map { hslToRgb(h + it, s, l) }
        }
    }

    fun simulateColorBlindness(r: Int, g: Int, b: Int, mode: String): Triple<Int, Int, Int> {
        val m = when (mode) {
            "Protanopia" -> doubleArrayOf(0.567, 0.433, 0.0, 0.558, 0.442, 0.0, 0.0, 0.242, 0.758)
            "Deuteranopia" -> doubleArrayOf(0.625, 0.375, 0.0, 0.70, 0.30, 0.0, 0.0, 0.30, 0.70)
            "Tritanopia" -> doubleArrayOf(0.95, 0.05, 0.0, 0.0, 0.433, 0.567, 0.0, 0.475, 0.525)
            "Achromatopsia" -> doubleArrayOf(0.299, 0.587, 0.114, 0.299, 0.587, 0.114, 0.299, 0.587, 0.114)
            else -> return Triple(r, g, b)
        }
        val nr = (m[0] * r + m[1] * g + m[2] * b).roundToInt().coerceIn(0, 255)
        val ng = (m[3] * r + m[4] * g + m[5] * b).roundToInt().coerceIn(0, 255)
        val nb = (m[6] * r + m[7] * g + m[8] * b).roundToInt().coerceIn(0, 255)
        return Triple(nr, ng, nb)
    }

    fun cssClamp(minPx: Double, maxPx: Double, minVw: Double = 360.0, maxVw: Double = 1440.0): String {
        val slope = (maxPx - minPx) / (maxVw - minVw)
        val yInterceptRem = (minPx - slope * minVw) / 16.0
        val slopeVw = slope * 100.0
        val minRem = minPx / 16.0
        val maxRem = maxPx / 16.0
        return "clamp(%.3frem, %.3frem + %.3fvw, %.3frem)".format(minRem, yInterceptRem, slopeVw, maxRem)
    }

    fun modularTypeScale(basePx: Double, ratio: Double): List<Pair<String, Double>> {
        val steps = listOf("xs" to -1, "sm" to 0, "base" to 0, "lg" to 1, "xl" to 2, "2xl" to 3, "3xl" to 4, "4xl" to 5)
        return steps.map { (name, exp) ->
            val size = if (name == "sm") basePx / sqrt(ratio) else basePx * ratio.pow(exp)
            name to ((size * 100).roundToInt() / 100.0)
        }
    }
}
