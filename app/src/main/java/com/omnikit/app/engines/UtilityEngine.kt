package com.omnikit.app.engines

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

data class UnitSpec(val id: String, val label: String, val toBase: Double)

data class CompoundPoint(val year: Int, val total: Double, val contributions: Double, val interest: Double)

object UtilityEngine {

    /**
     * Full recursive-descent scientific expression evaluator supporting
     * + - * / ^ ! ( ) sin cos tan asin acos atan log ln sqrt abs pi e
     */
    fun evaluateExpression(expr: String, degrees: Boolean = true): Result<Double> = runCatching {
        val cleaned = expr.replace("×", "*").replace("÷", "/").replace("−", "-").replace("π", "pi")
        val parser = ExprParser(cleaned, degrees)
        val result = parser.parseExpression()
        if (parser.hasMore()) throw IllegalArgumentException("Unexpected token near '${parser.rest()}'")
        if (result.isNaN() || result.isInfinite()) throw ArithmeticException("Math error")
        result
    }

    private class ExprParser(private val s: String, private val deg: Boolean) {
        private var pos = 0
        private fun skipWs() { while (pos < s.length && s[pos].isWhitespace()) pos++ }
        fun hasMore(): Boolean { skipWs(); return pos < s.length }
        fun rest(): String = s.substring(pos.coerceAtMost(s.length))

        fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                skipWs()
                x = when {
                    match('+') -> x + parseTerm()
                    match('-') -> x - parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parsePower()
            while (true) {
                skipWs()
                x = when {
                    match('*') -> x * parsePower()
                    match('/') -> {
                        val d = parsePower()
                        if (d == 0.0) throw ArithmeticException("Division by zero")
                        x / d
                    }
                    match('%') -> x % parsePower()
                    else -> return x
                }
            }
        }

        private fun parsePower(): Double {
            var x = parseUnary()
            skipWs()
            if (match('^')) {
                x = x.pow(parsePower())
            }
            return x
        }

        private fun parseUnary(): Double {
            skipWs()
            if (match('+')) return parseUnary()
            if (match('-')) return -parseUnary()
            var x = parsePrimary()
            skipWs()
            while (match('!')) {
                x = factorial(x)
                skipWs()
            }
            return x
        }

        private fun parsePrimary(): Double {
            skipWs()
            if (match('(')) {
                val x = parseExpression()
                skipWs()
                require(match(')')) { "Missing closing parenthesis" }
                return x
            }
            val start = pos
            if (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) {
                while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
                return s.substring(start, pos).toDouble()
            }
            if (pos < s.length && s[pos].isLetter()) {
                while (pos < s.length && (s[pos].isLetterOrDigit() || s[pos] == '_')) pos++
                val name = s.substring(start, pos).lowercase()
                if (name == "pi") return PI
                if (name == "e") return kotlin.math.E
                skipWs()
                require(match('(')) { "Expected '(' after $name" }
                val arg = parseExpression()
                skipWs()
                require(match(')')) { "Missing ')' for $name" }
                val rad = if (deg) Math.toRadians(arg) else arg
                return when (name) {
                    "sin" -> sin(rad)
                    "cos" -> cos(rad)
                    "tan" -> tan(rad)
                    "asin" -> if (deg) Math.toDegrees(asin(arg)) else asin(arg)
                    "acos" -> if (deg) Math.toDegrees(acos(arg)) else acos(arg)
                    "atan" -> if (deg) Math.toDegrees(atan(arg)) else atan(arg)
                    "sqrt" -> sqrt(arg)
                    "abs" -> abs(arg)
                    "ln" -> ln(arg)
                    "log" -> log10(arg)
                    "exp" -> exp(arg)
                    else -> throw IllegalArgumentException("Unknown function: $name")
                }
            }
            throw IllegalArgumentException("Unexpected character at position $pos")
        }

        private fun match(c: Char): Boolean {
            if (pos < s.length && s[pos] == c) { pos++; return true }
            return false
        }

        private fun factorial(v: Double): Double {
            val n = v.roundToInt()
            require(n in 0..170 && abs(v - n) < 1e-9) { "Factorial requires integer 0..170" }
            var acc = 1.0
            for (i in 2..n) acc *= i
            return acc
        }
    }

    fun nCr(n: Int, r: Int): Long {
        if (r < 0 || r > n || n > 60) return 0L
        val k = minOf(r, n - r)
        var res = 1L
        for (i in 1..k) res = res * (n - k + i) / i
        return res
    }

    // ==================== UNIT CONVERTER ====================
    val unitGroups: Map<String, List<UnitSpec>> = linkedMapOf(
        "Length" to listOf(
            UnitSpec("m", "Meter (m)", 1.0),
            UnitSpec("km", "Kilometer (km)", 1000.0),
            UnitSpec("cm", "Centimeter (cm)", 0.01),
            UnitSpec("mm", "Millimeter (mm)", 0.001),
            UnitSpec("mi", "Mile (mi)", 1609.344),
            UnitSpec("yd", "Yard (yd)", 0.9144),
            UnitSpec("ft", "Foot (ft)", 0.3048),
            UnitSpec("in", "Inch (in)", 0.0254),
            UnitSpec("nmi", "Nautical Mile", 1852.0)
        ),
        "Weight" to listOf(
            UnitSpec("kg", "Kilogram (kg)", 1.0),
            UnitSpec("g", "Gram (g)", 0.001),
            UnitSpec("mg", "Milligram (mg)", 1e-6),
            UnitSpec("lb", "Pound (lb)", 0.45359237),
            UnitSpec("oz", "Ounce (oz)", 0.0283495231),
            UnitSpec("st", "Stone (st)", 6.35029318),
            UnitSpec("t", "Metric Ton (t)", 1000.0)
        ),
        "Temperature" to listOf(
            UnitSpec("c", "Celsius (°C)", 1.0),
            UnitSpec("f", "Fahrenheit (°F)", 1.0),
            UnitSpec("k", "Kelvin (K)", 1.0)
        ),
        "Speed" to listOf(
            UnitSpec("mps", "m/s", 1.0),
            UnitSpec("kmh", "km/h", 1.0 / 3.6),
            UnitSpec("mph", "mph", 0.44704),
            UnitSpec("kn", "Knots (kn)", 0.514444),
            UnitSpec("mach", "Mach", 343.0)
        ),
        "Area" to listOf(
            UnitSpec("sqm", "Square Meter (m²)", 1.0),
            UnitSpec("sqkm", "Square km (km²)", 1_000_000.0),
            UnitSpec("sqft", "Square Foot (ft²)", 0.09290304),
            UnitSpec("acre", "Acre", 4046.8564224),
            UnitSpec("ha", "Hectare (ha)", 10_000.0)
        ),
        "Volume" to listOf(
            UnitSpec("l", "Liter (L)", 1.0),
            UnitSpec("ml", "Milliliter (mL)", 0.001),
            UnitSpec("gal", "US Gallon", 3.785411784),
            UnitSpec("qt", "US Quart", 0.946352946),
            UnitSpec("cup", "US Cup", 0.2365882365),
            UnitSpec("floz", "US fl oz", 0.0295735296)
        ),
        "Data" to listOf(
            UnitSpec("b", "Byte (B)", 1.0),
            UnitSpec("kb", "Kilobyte (KB)", 1_000.0),
            UnitSpec("mb", "Megabyte (MB)", 1_000_000.0),
            UnitSpec("gb", "Gigabyte (GB)", 1_000_000_000.0),
            UnitSpec("tb", "Terabyte (TB)", 1_000_000_000_000.0),
            UnitSpec("kib", "Kibibyte (KiB)", 1024.0),
            UnitSpec("mib", "Mebibyte (MiB)", 1048576.0),
            UnitSpec("gib", "Gibibyte (GiB)", 1073741824.0)
        ),
        "Time" to listOf(
            UnitSpec("s", "Second", 1.0),
            UnitSpec("ms", "Millisecond", 0.001),
            UnitSpec("min", "Minute", 60.0),
            UnitSpec("hr", "Hour", 3600.0),
            UnitSpec("day", "Day", 86400.0),
            UnitSpec("wk", "Week", 604800.0),
            UnitSpec("yr", "Year (365d)", 31536000.0)
        )
    )

    fun convertUnit(group: String, value: Double, fromId: String, toId: String): Double {
        if (group == "Temperature") {
            val c = when (fromId) {
                "f" -> (value - 32.0) * 5.0 / 9.0
                "k" -> value - 273.15
                else -> value
            }
            return when (toId) {
                "f" -> c * 9.0 / 5.0 + 32.0
                "k" -> c + 273.15
                else -> c
            }
        }
        val list = unitGroups[group] ?: return value
        val from = list.firstOrNull { it.id == fromId } ?: return value
        val to = list.firstOrNull { it.id == toId } ?: return value
        return value * from.toBase / to.toBase
    }

    // ==================== FINANCIAL / HEALTH / ASPECT ====================
    fun compoundInterest(
        principal: Double,
        monthlyContribution: Double,
        annualRatePercent: Double,
        years: Int
    ): List<CompoundPoint> {
        val r = annualRatePercent / 100.0 / 12.0
        var balance = principal
        var contrib = principal
        val series = mutableListOf(CompoundPoint(0, balance, contrib, 0.0))
        for (y in 1..years.coerceIn(1, 50)) {
            repeat(12) {
                balance = balance * (1.0 + r) + monthlyContribution
                contrib += monthlyContribution
            }
            series += CompoundPoint(y, balance, contrib, balance - contrib)
        }
        return series
    }

    fun loanPayment(principal: Double, annualRatePercent: Double, months: Int): Triple<Double, Double, Double> {
        val n = months.coerceAtLeast(1)
        val r = annualRatePercent / 100.0 / 12.0
        val monthly = if (r == 0.0) principal / n else principal * (r * (1 + r).pow(n)) / ((1 + r).pow(n) - 1)
        val total = monthly * n
        val interest = total - principal
        return Triple(monthly, total, interest)
    }

    fun aspectRatioGcd(w: Int, h: Int): Pair<Int, Int> {
        if (w <= 0 || h <= 0) return 0 to 0
        fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)
        val g = gcd(w, h)
        return (w / g) to (h / g)
    }

    fun dateDiff(startIso: String, endIso: String): Result<Map<String, String>> = runCatching {
        val d1 = LocalDate.parse(startIso.trim())
        val d2 = LocalDate.parse(endIso.trim())
        val (from, to) = if (d1.isAfter(d2)) d2 to d1 else d1 to d2
        val period = Period.between(from, to)
        val totalDays = ChronoUnit.DAYS.between(from, to)
        val weeks = totalDays / 7
        linkedMapOf(
            "Breakdown" to "${period.years}y ${period.months}m ${period.days}d",
            "Total Days" to totalDays.toString(),
            "Total Weeks" to "$weeks weeks, ${totalDays % 7} days",
            "Total Hours" to (totalDays * 24).toString()
        )
    }

    fun bmiAndBmr(weightKg: Double, heightCm: Double, age: Int, isMale: Boolean): Map<String, String> {
        val hm = (heightCm / 100.0).coerceAtLeast(0.5)
        val bmi = weightKg / (hm * hm)
        val cat = when {
            bmi < 18.5 -> "Underweight"
            bmi < 25.0 -> "Normal weight"
            bmi < 30.0 -> "Overweight"
            else -> "Obese"
        }
        val bmr = 10 * weightKg + 6.25 * heightCm - 5 * age + if (isMale) 5 else -161
        return linkedMapOf(
            "BMI" to "%.1f (%s)".format(bmi, cat),
            "BMR (Basal)" to "%.0f kcal/day".format(bmr),
            "Moderate Activity" to "%.0f kcal/day".format(bmr * 1.55)
        )
    }

    // ==================== QR CODE GENERATOR ====================
    fun generateQrBitmap(content: String, sizePx: Int = 512, fgColor: Int = Color.BLACK, bgColor: Int = Color.WHITE): Result<Bitmap> = runCatching {
        require(content.isNotBlank()) { "Enter content to encode into a QR code" }
        val hints = mapOf(EncodeHintType.MARGIN to 2, EncodeHintType.CHARACTER_SET to "UTF-8")
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            for (x in 0 until sizePx) {
                pixels[y * sizePx + x] = if (matrix.get(x, y)) fgColor else bgColor
            }
        }
        bmp.setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        bmp
    }

    fun generateQrSvg(content: String, fgHex: String = "#000000", bgHex: String = "#FFFFFF"): Result<String> = runCatching {
        require(content.isNotBlank()) { "Enter content to encode" }
        val hints = mapOf(EncodeHintType.MARGIN to 2, EncodeHintType.CHARACTER_SET to "UTF-8")
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 0, 0, hints)
        val w = matrix.width
        val h = matrix.height
        buildString {
            append("""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 $w $h" shape-rendering="crispEdges">""")
            append("""<rect width="100%" height="100%" fill="$bgHex"/>""")
            append("""<path fill="$fgHex" d="""")
            for (y in 0 until h) {
                for (x in 0 until w) {
                    if (matrix.get(x, y)) append("M$x,${y}h1v1h-1z")
                }
            }
            append(""""/></svg>""")
        }
    }
}
