package com.omnikit.app.engines

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.MultiFormatWriter
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import java.math.BigInteger
import java.security.SecureRandom
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Period
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sqrt

data class StatisticsSummary(
    val count: Int,
    val sum: Double,
    val mean: Double,
    val median: Double,
    val mode: String,
    val min: Double,
    val max: Double,
    val range: Double,
    val variancePop: Double,
    val stdDevPop: Double,
    val stdDevSample: Double,
    val q1: Double,
    val q3: Double,
    val iqr: Double,
    val p90: Double,
    val p95: Double,
    val outliers: List<Double>
)

data class QuadraticSolution(
    val discriminant: Double,
    val root1: String,
    val root2: String,
    val nature: String,
    val vertex: String
)

data class FractionValue(
    val num: Long,
    val den: Long
) {
    fun reduced(): FractionValue {
        if (den == 0L) return FractionValue(0, 1)
        val sign = if (den < 0) -1L else 1L
        val n = num * sign
        val d = abs(den)
        val g = gcdLong(abs(n), d).coerceAtLeast(1L)
        return FractionValue(n / g, d / g)
    }

    fun formatMixed(): String {
        val r = reduced()
        if (r.den == 1L) return "${r.num}"
        val whole = r.num / r.den
        val rem = abs(r.num % r.den)
        return if (whole != 0L && rem != 0L) "$whole $rem/${r.den}" else "${r.num}/${r.den}"
    }

    fun toDouble(): Double = if (den == 0L) 0.0 else num.toDouble() / den.toDouble()
}

private fun gcdLong(a: Long, b: Long): Long {
    var x = abs(a)
    var y = abs(b)
    while (y != 0L) {
        val t = x % y
        x = y
        y = t
    }
    return x
}

object UtilityExtendedEngine {

    private val random = SecureRandom()

    // ==================== MATH, ALGEBRA & STATISTICS ====================

    fun simplifyRatio(a: Double, b: Double): Pair<Long, Long> {
        if (a == 0.0 && b == 0.0) return 0L to 0L
        val scale = 10_000L
        val ia = (a * scale).roundToLong()
        val ib = (b * scale).roundToLong()
        val g = gcdLong(ia, ib).coerceAtLeast(1L)
        return (ia / g) to (ib / g)
    }

    fun solveProportion(a: Double, b: Double, c: Double): Double? {
        if (a == 0.0) return null
        return (b * c) / a
    }

    fun parseNumberList(raw: String): List<Double> =
        raw.split(Regex("[,;\\s\\n]+"))
            .mapNotNull { it.trim().toDoubleOrNull() }

    fun weightedAverage(pairs: List<Pair<Double, Double>>): Double? {
        val totalW = pairs.sumOf { it.second }
        if (totalW == 0.0) return null
        return pairs.sumOf { it.first * it.second } / totalW
    }

    fun isPrime(n: Long): Boolean {
        if (n < 2L) return false
        if (n == 2L || n == 3L) return true
        if (n % 2L == 0L || n % 3L == 0L) return false
        var i = 5L
        while (i <= n / i) {
            if (n % i == 0L || n % (i + 2L) == 0L) return false
            i += 6L
        }
        return true
    }

    fun primeFactorization(n: Long): List<Long> {
        if (n < 2L) return emptyList()
        val out = mutableListOf<Long>()
        var v = n
        while (v % 2L == 0L) {
            out += 2L
            v /= 2L
        }
        var d = 3L
        while (d <= v / d) {
            while (v % d == 0L) {
                out += d
                v /= d
            }
            d += 2L
        }
        if (v > 1L) out += v
        return out
    }

    fun nextPrime(n: Long): Long {
        var c = (n + 1L).coerceAtLeast(2L)
        while (!isPrime(c)) c++
        return c
    }

    fun gcdMultiple(nums: List<Long>): Long {
        val clean = nums.map { abs(it) }.filter { it > 0L }
        if (clean.isEmpty()) return 0L
        return clean.reduce { acc, v -> gcdLong(acc, v) }
    }

    fun lcmMultiple(nums: List<Long>): BigInteger {
        val clean = nums.map { abs(it) }.filter { it > 0L }
        if (clean.isEmpty()) return BigInteger.ZERO
        return clean.fold(BigInteger.ONE) { acc, v ->
            val bv = BigInteger.valueOf(v)
            acc.multiply(bv).divide(acc.gcd(bv))
        }
    }

    fun factorialBig(n: Int): Result<BigInteger> = runCatching {
        require(n in 0..2000) { "Enter an integer between 0 and 2000" }
        var acc = BigInteger.ONE
        for (i in 2..n) acc = acc.multiply(BigInteger.valueOf(i.toLong()))
        acc
    }

    fun nthRoot(value: Double, n: Double): Result<Double> = runCatching {
        require(n != 0.0) { "Root degree cannot be 0" }
        if (value < 0.0) {
            val ni = n.roundToInt()
            require(abs(n - ni) < 1e-9 && ni % 2 != 0) { "Even root of a negative number is complex" }
            -((-value).pow(1.0 / n))
        } else {
            value.pow(1.0 / n)
        }
    }

    fun logBase(value: Double, base: Double): Result<Double> = runCatching {
        require(value > 0.0) { "Value must be > 0" }
        require(base > 0.0 && base != 1.0) { "Base must be > 0 and ≠ 1" }
        ln(value) / ln(base)
    }

    data class ModuloResult(
        val euclideanMod: Long,
        val truncatedRem: Long,
        val truncatedQuotient: Long,
        val floorQuotient: Long
    )

    fun moduloAndRemainder(dividend: Long, divisor: Long): Result<ModuloResult> = runCatching {
        require(divisor != 0L) { "Divisor cannot be 0" }
        val rem = dividend % divisor
        val qTrunc = dividend / divisor
        val euc = ((rem % abs(divisor)) + abs(divisor)) % abs(divisor)
        val qFloor = Math.floorDiv(dividend, divisor)
        ModuloResult(euc, rem, qTrunc, qFloor)
    }

    fun solveQuadratic(a: Double, b: Double, c: Double): Result<QuadraticSolution> = runCatching {
        require(a != 0.0) { "Coefficient 'a' must be non-zero for a quadratic equation" }
        val d = b * b - 4.0 * a * c
        val vx = -b / (2.0 * a)
        val vy = a * vx * vx + b * vx + c
        val vertex = "(%.4f, %.4f)".format(vx, vy)
        when {
            d > 1e-12 -> {
                val r1 = (-b + sqrt(d)) / (2.0 * a)
                val r2 = (-b - sqrt(d)) / (2.0 * a)
                QuadraticSolution(d, "%.6g".format(r1), "%.6g".format(r2), "Two distinct real roots", vertex)
            }
            abs(d) <= 1e-12 -> {
                val r = -b / (2.0 * a)
                QuadraticSolution(0.0, "%.6g".format(r), "%.6g".format(r), "One repeated real root", vertex)
            }
            else -> {
                val real = -b / (2.0 * a)
                val imag = sqrt(-d) / abs(2.0 * a)
                QuadraticSolution(
                    d,
                    "%.4f + %.4fi".format(real, imag),
                    "%.4f - %.4fi".format(real, imag),
                    "Two complex conjugate roots",
                    vertex
                )
            }
        }
    }

    fun computeFraction(f1: FractionValue, f2: FractionValue, op: String): Result<FractionValue> = runCatching {
        require(f1.den != 0L && f2.den != 0L) { "Denominator cannot be 0" }
        val raw = when (op) {
            "+" -> FractionValue(f1.num * f2.den + f2.num * f1.den, f1.den * f2.den)
            "-" -> FractionValue(f1.num * f2.den - f2.num * f1.den, f1.den * f2.den)
            "×", "*" -> FractionValue(f1.num * f2.num, f1.den * f2.den)
            "÷", "/" -> {
                require(f2.num != 0L) { "Cannot divide by zero fraction" }
                FractionValue(f1.num * f2.den, f1.den * f2.num)
            }
            else -> f1
        }
        raw.reduced()
    }

    fun computeStatistics(values: List<Double>): Result<StatisticsSummary> = runCatching {
        require(values.isNotEmpty()) { "Enter at least one number" }
        val sorted = values.sorted()
        val n = sorted.size
        val sum = sorted.sum()
        val mean = sum / n
        val median = percentileSorted(sorted, 50.0)
        val freq = sorted.groupingBy { it }.eachCount()
        val maxFreq = freq.values.maxOrNull() ?: 1
        val mode = if (maxFreq <= 1) "None (all unique)" else {
            freq.filterValues { it == maxFreq }.keys.joinToString(", ") { "%.4g".format(it) }
        }
        val varPop = sorted.sumOf { (it - mean).pow(2) } / n
        val varSample = if (n > 1) sorted.sumOf { (it - mean).pow(2) } / (n - 1) else 0.0
        val q1 = percentileSorted(sorted, 25.0)
        val q3 = percentileSorted(sorted, 75.0)
        val iqr = q3 - q1
        val lowFence = q1 - 1.5 * iqr
        val highFence = q3 + 1.5 * iqr
        val outliers = sorted.filter { it < lowFence || it > highFence }
        StatisticsSummary(
            count = n,
            sum = sum,
            mean = mean,
            median = median,
            mode = mode,
            min = sorted.first(),
            max = sorted.last(),
            range = sorted.last() - sorted.first(),
            variancePop = varPop,
            stdDevPop = sqrt(varPop),
            stdDevSample = sqrt(varSample),
            q1 = q1,
            q3 = q3,
            iqr = iqr,
            p90 = percentileSorted(sorted, 90.0),
            p95 = percentileSorted(sorted, 95.0),
            outliers = outliers
        )
    }

    private fun percentileSorted(sorted: List<Double>, p: Double): Double {
        if (sorted.size == 1) return sorted.first()
        val rank = (p / 100.0) * (sorted.size - 1)
        val lo = floor(rank).toInt().coerceIn(0, sorted.lastIndex)
        val hi = ceil(rank).toInt().coerceIn(0, sorted.lastIndex)
        val frac = rank - lo
        return sorted[lo] + frac * (sorted[hi] - sorted[lo])
    }

    // ==================== FINANCE & EVERYDAY MONEY ====================

    fun percentageChange(oldVal: Double, newVal: Double): Pair<Double, Double> {
        val diff = newVal - oldVal
        val pct = if (oldVal == 0.0) 0.0 else (diff / abs(oldVal)) * 100.0
        return diff to pct
    }

    fun stackedDiscount(price: Double, discount1Pct: Double, discount2Pct: Double): Triple<Double, Double, Double> {
        val after1 = price * (1.0 - discount1Pct.coerceIn(0.0, 100.0) / 100.0)
        val finalPrice = after1 * (1.0 - discount2Pct.coerceIn(0.0, 100.0) / 100.0)
        val saved = (price - finalPrice).coerceAtLeast(0.0)
        val effPct = if (price > 0.0) (saved / price) * 100.0 else 0.0
        return Triple(finalPrice, saved, effPct)
    }

    fun simpleInterest(principal: Double, annualRatePct: Double, years: Double): Pair<Double, Double> {
        val interest = principal * (annualRatePct / 100.0) * years
        return interest to (principal + interest)
    }

    fun sipFutureValue(monthlyInvestment: Double, annualRatePct: Double, years: Int): Triple<Double, Double, Double> {
        val months = (years.coerceIn(1, 50)) * 12
        val i = annualRatePct / 100.0 / 12.0
        val invested = monthlyInvestment * months
        val fv = if (i == 0.0) invested else monthlyInvestment * (((1.0 + i).pow(months) - 1.0) / i) * (1.0 + i)
        return Triple(fv, invested, fv - invested)
    }

    fun inflationImpact(amount: Double, annualInflationPct: Double, years: Double): Pair<Double, Double> {
        val factor = (1.0 + annualInflationPct / 100.0).pow(years)
        val futureCost = amount * factor
        val purchasingPower = if (factor == 0.0) 0.0 else amount / factor
        return futureCost to purchasingPower
    }

    fun savingsGoalMonths(target: Double, current: Double, monthlyDeposit: Double, annualRatePct: Double): Int? {
        if (current >= target) return 0
        if (monthlyDeposit <= 0.0 && annualRatePct <= 0.0) return null
        val r = annualRatePct / 100.0 / 12.0
        var bal = current
        for (m in 1..1200) {
            bal = bal * (1.0 + r) + monthlyDeposit
            if (bal >= target) return m
        }
        return null
    }

    fun ruleOf72(annualRatePct: Double): Pair<Double, Double> {
        val r = annualRatePct.coerceAtLeast(0.01)
        val approx = 72.0 / r
        val exact = ln(2.0) / ln(1.0 + r / 100.0)
        return approx to exact
    }

    data class FreelanceRateResult(
        val billableHoursYear: Double,
        val grossRevenueNeeded: Double,
        val hourlyRate: Double,
        val dayRate: Double
    )

    fun freelanceRate(
        targetNetAnnual: Double,
        annualExpenses: Double,
        taxRatePct: Double,
        billableHoursPerWeek: Double,
        vacationWeeks: Double
    ): FreelanceRateResult {
        val workWeeks = (52.0 - vacationWeeks.coerceIn(0.0, 50.0)).coerceAtLeast(1.0)
        val billableHours = (workWeeks * billableHoursPerWeek.coerceAtLeast(1.0))
        val taxFactor = (1.0 - taxRatePct.coerceIn(0.0, 75.0) / 100.0).coerceAtLeast(0.1)
        val grossNeeded = (targetNetAnnual + annualExpenses) / taxFactor
        val hourly = grossNeeded / billableHours
        return FreelanceRateResult(billableHours, grossNeeded, hourly, hourly * 8.0)
    }

    // ==================== DATE, TIME & CLOCKS ====================

    fun formatHms(totalSecondsSigned: Long): String {
        val neg = totalSecondsSigned < 0
        var rem = abs(totalSecondsSigned)
        val h = rem / 3600
        rem %= 3600
        val m = rem / 60
        val s = rem % 60
        return "${if (neg) "-" else ""}%02d:%02d:%02d".format(h, m, s)
    }

    fun parseDurationToSeconds(expr: String): Long {
        var total = 0L
        val tokens = expr.trim().split(Regex("\\s*\\+\\s*"))
        for (tok in tokens) {
            val t = tok.trim()
            if (t.isEmpty()) continue
            if (t.contains(':')) {
                val parts = t.split(':').mapNotNull { it.trim().toLongOrNull() }
                total += when (parts.size) {
                    2 -> parts[0] * 60 + parts[1]
                    3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
                    else -> 0L
                }
            } else {
                val rx = Regex("""(\d+)\s*(d|h|m|s)""", RegexOption.IGNORE_CASE)
                val matches = rx.findAll(t).toList()
                if (matches.isNotEmpty()) {
                    for (m in matches) {
                        val v = m.groupValues[1].toLongOrNull() ?: 0L
                        total += when (m.groupValues[2].lowercase()) {
                            "d" -> v * 86400L
                            "h" -> v * 3600L
                            "m" -> v * 60L
                            else -> v
                        }
                    }
                } else {
                    total += t.toLongOrNull() ?: 0L
                }
            }
        }
        return total
    }

    fun toIso8601Duration(totalSeconds: Long): String {
        var rem = abs(totalSeconds)
        val d = rem / 86400; rem %= 86400
        val h = rem / 3600; rem %= 3600
        val m = rem / 60; val s = rem % 60
        return buildString {
            if (totalSeconds < 0) append('-')
            append('P')
            if (d > 0) append("${d}D")
            if (h > 0 || m > 0 || s > 0 || d == 0L) {
                append('T')
                if (h > 0) append("${h}H")
                if (m > 0) append("${m}M")
                if (s > 0 || (h == 0L && m == 0L && d == 0L)) append("${s}S")
            }
        }
    }

    fun workingDaysBetween(startIso: String, endIso: String, holidaysIso: Set<String> = emptySet()): Result<Map<String, String>> = runCatching {
        val d1 = LocalDate.parse(startIso.trim())
        val d2 = LocalDate.parse(endIso.trim())
        val (from, to) = if (d1.isAfter(d2)) d2 to d1 else d1 to d2
        val holidays = holidaysIso.mapNotNull { runCatching { LocalDate.parse(it.trim()) }.getOrNull() }.toSet()
        var workDays = 0L
        var weekendDays = 0L
        var holidayHits = 0L
        var cur = from
        while (!cur.isAfter(to)) {
            if (cur.dayOfWeek == DayOfWeek.SATURDAY || cur.dayOfWeek == DayOfWeek.SUNDAY) {
                weekendDays++
            } else if (cur in holidays) {
                holidayHits++
            } else {
                workDays++
            }
            cur = cur.plusDays(1)
        }
        val totalInclusive = ChronoUnit.DAYS.between(from, to) + 1
        linkedMapOf(
            "Working Days" to "$workDays",
            "Total Calendar Days" to "$totalInclusive",
            "Weekend Days" to "$weekendDays",
            "Holidays Excluded" to "$holidayHits"
        )
    }

    fun addSubtractDays(startIso: String, daysDelta: Long): Result<Map<String, String>> = runCatching {
        val base = LocalDate.parse(startIso.trim())
        val target = base.plusDays(daysDelta)
        linkedMapOf(
            "Result Date" to target.toString(),
            "Day of Week" to target.dayOfWeek.name.lowercase().replaceFirstChar { it.titlecase() },
            "ISO Week" to "W%02d".format(target.get(WeekFields.ISO.weekOfWeekBasedYear())),
            "Day of Year" to "${target.dayOfYear} / ${target.lengthOfYear()}"
        )
    }

    fun weekNumberInfo(dateIso: String): Result<Map<String, String>> = runCatching {
        val d = LocalDate.parse(dateIso.trim())
        val wf = WeekFields.ISO
        val week = d.get(wf.weekOfWeekBasedYear())
        val weekYear = d.get(wf.weekBasedYear())
        val startOfWeek = d.with(DayOfWeek.MONDAY)
        val endOfWeek = d.with(DayOfWeek.SUNDAY)
        linkedMapOf(
            "ISO Week Number" to "$weekYear-W%02d".format(week),
            "Week Date Range" to "$startOfWeek to $endOfWeek",
            "Day of Year" to "${d.dayOfYear} of ${d.lengthOfYear()}",
            "Quarter" to "Q${(d.monthValue - 1) / 3 + 1}",
            "Day of Week" to d.dayOfWeek.name.lowercase().replaceFirstChar { it.titlecase() }
        )
    }

    fun formatDateStandards(epochSeconds: Long, zoneIdStr: String = ZoneId.systemDefault().id): Map<String, String> {
        val instant = Instant.ofEpochSecond(epochSeconds)
        val zone = runCatching { ZoneId.of(zoneIdStr) }.getOrDefault(ZoneId.of("UTC"))
        val zdt = instant.atZone(zone)
        val utc = instant.atZone(ZoneId.of("UTC"))
        return linkedMapOf(
            "ISO 8601 (UTC)" to DateTimeFormatter.ISO_INSTANT.format(instant),
            "ISO 8601 (Zone)" to DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(zdt),
            "RFC 2822 / 1123" to DateTimeFormatter.RFC_1123_DATE_TIME.format(utc),
            "Unix Seconds" to "$epochSeconds",
            "Unix Milliseconds" to "${epochSeconds * 1000L}",
            "SQL DateTime" to DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").format(zdt)
        )
    }

    fun relativeTime(targetEpochSec: Long, nowEpochSec: Long = Instant.now().epochSecond): String {
        val diff = targetEpochSec - nowEpochSec
        val absSec = abs(diff)
        val phrase = when {
            absSec < 5 -> return "just now"
            absSec < 60 -> "$absSec seconds"
            absSec < 3600 -> "${absSec / 60} minutes"
            absSec < 86400 -> "${absSec / 3600} hours"
            absSec < 86400L * 30 -> "${absSec / 86400} days"
            absSec < 86400L * 365 -> "${absSec / (86400L * 30)} months"
            else -> "${absSec / (86400L * 365)} years"
        }
        return if (diff >= 0) "in $phrase" else "$phrase ago"
    }

    fun ageDetails(birthIso: String, today: LocalDate = LocalDate.now()): Result<Map<String, String>> = runCatching {
        val dob = LocalDate.parse(birthIso.trim())
        require(!dob.isAfter(today)) { "Birth date cannot be in the future" }
        val p = Period.between(dob, today)
        val totalDays = ChronoUnit.DAYS.between(dob, today)
        var nextBday = dob.withYear(today.year)
        if (!nextBday.isAfter(today)) nextBday = nextBday.plusYears(1)
        val daysUntil = ChronoUnit.DAYS.between(today, nextBday)
        linkedMapOf(
            "Exact Age" to "${p.years} years, ${p.months} months, ${p.days} days",
            "Total Months" to "${p.years * 12 + p.months}",
            "Total Days Lived" to "%,d".format(totalDays),
            "Next Birthday" to "$nextBday (in $daysUntil days)",
            "Born On" to dob.dayOfWeek.name.lowercase().replaceFirstChar { it.titlecase() }
        )
    }

    val popularTimeZones: List<Pair<String, String>> = listOf(
        "UTC" to "UTC",
        "America/New_York" to "New York",
        "America/Los_Angeles" to "Los Angeles",
        "America/Chicago" to "Chicago",
        "Europe/London" to "London",
        "Europe/Paris" to "Paris",
        "Asia/Dubai" to "Dubai",
        "Asia/Kolkata" to "Mumbai / IST",
        "Asia/Singapore" to "Singapore",
        "Asia/Tokyo" to "Tokyo",
        "Australia/Sydney" to "Sydney"
    )

    fun convertTimeZone(localDateTimeIso: String, fromZoneId: String, toZoneId: String): Result<String> = runCatching {
        val ldt = LocalDateTime.parse(localDateTimeIso.trim().replace(" ", "T"))
        val src = ldt.atZone(ZoneId.of(fromZoneId))
        val dst = src.withZoneSameInstant(ZoneId.of(toZoneId))
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z (XXX)").format(dst)
    }

    // ==================== NUMBERS, ROMAN & WORDS ====================

    fun convertArbitraryBase(value: String, fromRadix: Int, toRadix: Int): Result<String> = runCatching {
        require(fromRadix in 2..36 && toRadix in 2..36) { "Base must be between 2 and 36" }
        val clean = value.trim().removePrefix("0x").removePrefix("0X").removePrefix("0b").removePrefix("0B")
        require(clean.isNotEmpty()) { "Enter a number" }
        BigInteger(clean, fromRadix).toString(toRadix).uppercase()
    }

    fun toRoman(n: Int): Result<String> = runCatching {
        require(n in 1..3999) { "Roman numerals support integers from 1 to 3999" }
        val table = listOf(
            1000 to "M", 900 to "CM", 500 to "D", 400 to "CD",
            100 to "C", 90 to "XC", 50 to "L", 40 to "XL",
            10 to "X", 9 to "IX", 5 to "V", 4 to "IV", 1 to "I"
        )
        var rem = n
        buildString {
            for ((v, sym) in table) {
                while (rem >= v) {
                    append(sym)
                    rem -= v
                }
            }
        }
    }

    fun fromRoman(roman: String): Result<Int> = runCatching {
        val s = roman.trim().uppercase()
        require(s.isNotEmpty()) { "Enter a Roman numeral" }
        val vals = mapOf('I' to 1, 'V' to 5, 'X' to 10, 'L' to 50, 'C' to 100, 'D' to 500, 'M' to 1000)
        var total = 0
        var prev = 0
        for (ch in s.reversed()) {
            val v = vals[ch] ?: throw IllegalArgumentException("Invalid Roman character '$ch'")
            if (v < prev) total -= v else total += v
            prev = v
        }
        require(total in 1..3999 && toRoman(total).getOrNull() == s) { "Invalid Roman numeral '$s'" }
        total
    }

    private val onesWords = arrayOf(
        "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
        "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen", "Seventeen", "Eighteen", "Nineteen"
    )
    private val tensWords = arrayOf("", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety")
    private val scaleWords = arrayOf("", "Thousand", "Million", "Billion", "Trillion", "Quadrillion")

    fun integerToWords(n: Long): String {
        if (n == 0L) return "Zero"
        val neg = n < 0
        var rem = abs(n)
        var scaleIdx = 0
        val parts = mutableListOf<String>()
        while (rem > 0 && scaleIdx < scaleWords.size) {
            val chunk = (rem % 1000L).toInt()
            if (chunk > 0) {
                val chunkStr = threeDigitWords(chunk)
                val label = scaleWords[scaleIdx]
                parts.add(0, if (label.isNotEmpty()) "$chunkStr $label" else chunkStr)
            }
            rem /= 1000L
            scaleIdx++
        }
        val body = parts.joinToString(" ")
        return if (neg) "Minus $body" else body
    }

    private fun threeDigitWords(n: Int): String {
        val h = n / 100
        val rest = n % 100
        val sb = mutableListOf<String>()
        if (h > 0) sb += "${onesWords[h]} Hundred"
        if (rest in 1..19) {
            sb += onesWords[rest]
        } else if (rest >= 20) {
            val t = tensWords[rest / 10]
            val o = onesWords[rest % 10]
            sb += if (o.isNotEmpty()) "$t-$o" else t
        }
        return sb.joinToString(" ")
    }

    fun amountInWordsCheque(amount: Double, currencyCode: String = "USD"): String {
        val safe = abs(amount)
        val whole = floor(safe).toLong()
        val cents = ((safe - whole) * 100.0).roundToInt().coerceIn(0, 99)
        val (major, minor) = when (currencyCode) {
            "EUR" -> "Euros" to "Cents"
            "GBP" -> "Pounds" to "Pence"
            "INR" -> "Rupees" to "Paise"
            else -> "Dollars" to "Cents"
        }
        val wholeWords = integerToWords(whole)
        return if (cents > 0) {
            "$wholeWords $major and ${integerToWords(cents.toLong())} $minor Only"
        } else {
            "$wholeWords $major Only"
        }
    }

    // ==================== HEALTH, LIFESTYLE, PRINT & CSS ====================

    fun tdeeCalories(weightKg: Double, heightCm: Double, ageYears: Int, isMale: Boolean, activityMultiplier: Double): Map<String, Double> {
        val bmr = 10.0 * weightKg + 6.25 * heightCm - 5.0 * ageYears + if (isMale) 5.0 else -161.0
        val maintain = bmr * activityMultiplier
        return linkedMapOf(
            "BMR (Basal)" to bmr,
            "Maintain Weight" to maintain,
            "Mild Loss (-250)" to (maintain - 250.0).coerceAtLeast(1200.0),
            "Weight Loss (-500)" to (maintain - 500.0).coerceAtLeast(1200.0),
            "Lean Gain (+300)" to (maintain + 300.0)
        )
    }

    fun fuelCost(distance: Double, economy: Double, pricePerUnit: Double, isLitersPer100Km: Boolean): Pair<Double, Double> {
        if (economy <= 0.0) return 0.0 to 0.0
        val fuelUsed = if (isLitersPer100Km) (distance / 100.0) * economy else distance / economy
        return fuelUsed to (fuelUsed * pricePerUnit)
    }

    fun electricityCost(watts: Double, hoursPerDay: Double, ratePerKwh: Double): Triple<Double, Double, Double> {
        val kwhDay = (watts * hoursPerDay) / 1000.0
        val dayCost = kwhDay * ratePerKwh
        return Triple(dayCost, dayCost * 30.0, dayCost * 365.0)
    }

    fun runningPacePredictions(distanceKm: Double, totalMinutes: Double): Map<String, String> {
        if (distanceKm <= 0.0 || totalMinutes <= 0.0) return emptyMap()
        val paceKm = totalMinutes / distanceKm
        val paceMi = paceKm * 1.609344
        val kmh = distanceKm / (totalMinutes / 60.0)
        fun fmtMin(mins: Double): String {
            val totalSec = (mins * 60.0).roundToLong()
            val h = totalSec / 3600
            val m = (totalSec % 3600) / 60
            val s = totalSec % 60
            return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
        }
        return linkedMapOf(
            "Pace / km" to "${fmtMin(paceKm)} /km",
            "Pace / mile" to "${fmtMin(paceMi)} /mi",
            "Speed" to "%.2f km/h (%.2f mph)".format(kmh, kmh / 1.609344),
            "5K Prediction" to fmtMin(paceKm * 5.0),
            "10K Prediction" to fmtMin(paceKm * 10.0),
            "Half Marathon" to fmtMin(paceKm * 21.0975),
            "Marathon" to fmtMin(paceKm * 42.195)
        )
    }

    fun snapToGrid(valuePx: Double, gridStep: Int): Triple<Int, Int, Int> {
        val step = gridStep.coerceAtLeast(1)
        val down = (floor(valuePx / step).toInt()) * step
        val up = (ceil(valuePx / step).toInt()) * step
        val nearest = ((valuePx / step).roundToInt()) * step
        return Triple(down, nearest, up)
    }

    // ==================== QR, VCARD & BARCODES (ZXING) ====================

    fun computeEan13CheckDigit(first12Digits: String): Result<String> = runCatching {
        val clean = first12Digits.filter { it.isDigit() }
        require(clean.length == 12 || clean.length == 13) { "Enter 12 digits (or 13 with check digit)" }
        val d12 = clean.take(12)
        var sum = 0
        for (i in 0 until 12) {
            val v = d12[i] - '0'
            sum += if (i % 2 == 0) v else v * 3
        }
        val check = (10 - (sum % 10)) % 10
        "$d12$check"
    }

    fun computeUpcaCheckDigit(first11Digits: String): Result<String> = runCatching {
        val clean = first11Digits.filter { it.isDigit() }
        require(clean.length == 11 || clean.length == 12) { "Enter 11 digits (or 12 with check digit)" }
        val d11 = clean.take(11)
        var sum = 0
        for (i in 0 until 11) {
            val v = d11[i] - '0'
            sum += if (i % 2 == 0) v * 3 else v
        }
        val check = (10 - (sum % 10)) % 10
        "$d11$check"
    }

    fun generateBarcodeBitmap(
        content: String,
        format: BarcodeFormat,
        widthPx: Int = 720,
        heightPx: Int = 260
    ): Result<Bitmap> = runCatching {
        require(content.isNotBlank()) { "Enter barcode content" }
        val matrix = MultiFormatWriter().encode(content.trim(), format, widthPx, heightPx)
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(widthPx * heightPx)
        for (y in 0 until heightPx) {
            val off = y * widthPx
            for (x in 0 until widthPx) {
                pixels[off + x] = if (matrix[x, y]) Color.BLACK else Color.WHITE
            }
        }
        bmp.setPixels(pixels, 0, widthPx, 0, 0, widthPx, heightPx)
        bmp
    }

    fun decodeCodeFromBitmap(bitmap: Bitmap): Result<Pair<String, String>> = runCatching {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val source = RGBLuminanceSource(w, h, pixels)
        val binary = BinaryBitmap(HybridBinarizer(source))
        val hints = mapOf(DecodeHintType.TRY_HARDER to true)
        val res = MultiFormatReader().decode(binary, hints)
        res.barcodeFormat.name to res.text
    }

    fun buildVCard(name: String, phone: String, email: String, org: String, url: String): String =
        buildString {
            appendLine("BEGIN:VCARD")
            appendLine("VERSION:3.0")
            appendLine("FN:${name.trim()}")
            if (org.isNotBlank()) appendLine("ORG:${org.trim()}")
            if (phone.isNotBlank()) appendLine("TEL;TYPE=CELL:${phone.trim()}")
            if (email.isNotBlank()) appendLine("EMAIL:${email.trim()}")
            if (url.isNotBlank()) appendLine("URL:${url.trim()}")
            append("END:VCARD")
        }

    // ==================== RANDOM & NOISE AUDIO ====================

    fun generateRandomNumbers(minVal: Int, maxVal: Int, count: Int, unique: Boolean, sorted: Boolean): List<Int> {
        val lo = minOf(minVal, maxVal)
        val hi = maxOf(minVal, maxVal)
        val span = (hi.toLong() - lo.toLong() + 1L).coerceAtLeast(1L)
        val n = count.coerceIn(1, 200)
        val list = if (unique && span <= 10_000L) {
            val pool = (lo..hi).toMutableList()
            pool.shuffle(random)
            pool.take(n)
        } else if (unique) {
            val set = LinkedHashSet<Int>()
            while (set.size < n && set.size.toLong() < span) {
                set += (lo + random.nextInt(span.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()))
            }
            set.toList()
        } else {
            List(n) { lo + random.nextInt(span.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()) }
        }
        return if (sorted) list.sorted() else list
    }

    private val firstNames = listOf(
        "Aarav", "Maya", "Liam", "Sofia", "Noah", "Priya", "Ethan", "Chloe", "Lucas", "Zara",
        "Oliver", "Ananya", "Mateo", "Hannah", "Leo", "Elena", "Julian", "Nadia", "Caleb", "Mina"
    )
    private val lastNames = listOf(
        "Patel", "Chen", "Brooks", "Garcia", "Kim", "Rivera", "Bennett", "Sharma", "Foster", "Nakamura",
        "Reed", "Hayes", "Carter", "Singh", "Morgan", "Alvarez", "Park", "Collins", "Ross", "Diaz"
    )

    fun generateRandomNames(count: Int = 5): List<Pair<String, String>> =
        List(count.coerceIn(1, 25)) {
            val f = firstNames[random.nextInt(firstNames.size)]
            val l = lastNames[random.nextInt(lastNames.size)]
            val handle = "@${f.lowercase()}.${l.lowercase()}${10 + random.nextInt(89)}"
            "$f $l" to handle
        }

    fun generateNoisePcm(kind: String, durationSec: Double = 3.0, sampleRate: Int = 44100): ShortArray {
        val total = (sampleRate * durationSec).toInt()
        val out = ShortArray(total)
        var b0 = 0.0; var b1 = 0.0; var b2 = 0.0; var b3 = 0.0; var b4 = 0.0; var b5 = 0.0; var b6 = 0.0
        var brown = 0.0
        for (i in 0 until total) {
            val white = random.nextDouble() * 2.0 - 1.0
            val sample = when (kind) {
                "Pink" -> {
                    b0 = 0.99886 * b0 + white * 0.0555179
                    b1 = 0.99332 * b1 + white * 0.0750759
                    b2 = 0.96900 * b2 + white * 0.1538520
                    b3 = 0.86650 * b3 + white * 0.3104856
                    b4 = 0.55000 * b4 + white * 0.5329522
                    b5 = -0.7616 * b5 - white * 0.0168980
                    val pink = (b0 + b1 + b2 + b3 + b4 + b5 + b6 + white * 0.5362) * 0.11
                    b6 = white * 0.115926
                    pink
                }
                "Brown" -> {
                    brown = (brown + 0.02 * white) / 1.02
                    (brown * 3.2).coerceIn(-1.0, 1.0)
                }
                else -> white * 0.35
            }
            out[i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}
