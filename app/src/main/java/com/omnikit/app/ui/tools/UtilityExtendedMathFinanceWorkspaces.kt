package com.omnikit.app.ui.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.omnikit.app.engines.FractionValue
import com.omnikit.app.engines.UtilityEngine
import com.omnikit.app.engines.UtilityExtendedEngine
import com.omnikit.app.model.ToolDefinition
import com.omnikit.app.ui.components.CopyShareRow
import com.omnikit.app.ui.components.ElasticPill
import com.omnikit.app.ui.components.MetricPill
import com.omnikit.app.ui.components.TapPillGlideSegmentBar
import com.omnikit.app.util.FileExportHelper
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

internal val UTILITY_MATH_FINANCE_MODES = setOf(
    "pct_change", "discount", "tip", "split_bill", "cagr", "emi", "mortgage",
    "simple_interest", "sip", "inflation", "savings_goal", "rule_of_72",
    "unit_price", "vat_tax", "util_salary", "util_roi", "freelance_rate",
    "ratio", "proportion", "average", "weighted_avg", "prime", "gcd_lcm",
    "factorial", "exponent_root", "logarithm", "modulo", "quadratic", "fraction",
    "statistics", "tdee", "fuel_cost", "electricity_cost", "running_pace",
    "dpi_print", "resolution_calc", "px_rem", "viewport_calc", "grid_8px", "golden_ratio"
)

@Composable
fun UtilityMathFinanceWorkspace(tool: ToolDefinition) {
    val context = LocalContext.current
    val mode = tool.mode

    // Shared reactive numeric/text inputs tailored per mode
    var a by remember(tool.id) {
        mutableStateOf(
            when (mode) {
                "pct_change" -> "120"
                "discount" -> "149.99"
                "tip", "split_bill" -> "86.50"
                "cagr", "util_roi" -> "10000"
                "emi" -> "500000"
                "mortgage" -> "450000"
                "simple_interest" -> "10000"
                "sip" -> "500"
                "inflation" -> "1000"
                "savings_goal" -> "50000"
                "rule_of_72" -> "8"
                "unit_price" -> "4.99"
                "vat_tax" -> "100"
                "util_salary" -> "45"
                "freelance_rate" -> "110000"
                "ratio", "proportion" -> "16"
                "prime" -> "997"
                "factorial" -> "25"
                "exponent_root" -> "2"
                "logarithm" -> "1024"
                "modulo" -> "-17"
                "quadratic" -> "1"
                "fraction" -> "3"
                "tdee" -> "72"
                "fuel_cost" -> "320"
                "electricity_cost" -> "750"
                "running_pace" -> "10"
                "dpi_print" -> "3000"
                "resolution_calc" -> "3840"
                "px_rem" -> "24"
                "viewport_calc" -> "1440"
                "grid_8px" -> "37"
                "golden_ratio" -> "1000"
                else -> "100"
            }
        )
    }
    var b by remember(tool.id) {
        mutableStateOf(
            when (mode) {
                "pct_change" -> "156"
                "discount" -> "25"
                "tip", "split_bill" -> "18"
                "cagr", "util_roi" -> "18500"
                "emi" -> "8.5"
                "mortgage" -> "90000"
                "simple_interest" -> "6.5"
                "sip" -> "12"
                "inflation" -> "3.2"
                "savings_goal" -> "5000"
                "unit_price" -> "500"
                "vat_tax" -> "18"
                "util_salary" -> "40"
                "freelance_rate" -> "12000"
                "ratio", "proportion" -> "9"
                "exponent_root" -> "10"
                "logarithm" -> "2"
                "modulo" -> "5"
                "quadratic" -> "-5"
                "fraction" -> "4"
                "tdee" -> "175"
                "fuel_cost" -> "30"
                "electricity_cost" -> "6"
                "running_pace" -> "52"
                "dpi_print" -> "2400"
                "resolution_calc" -> "2160"
                "px_rem" -> "16"
                "viewport_calc" -> "900"
                "grid_8px" -> "8"
                "golden_ratio" -> "16"
                else -> "20"
            }
        )
    }
    var c by remember(tool.id) {
        mutableStateOf(
            when (mode) {
                "discount" -> "10"
                "tip", "split_bill" -> "4"
                "cagr", "util_roi" -> "5"
                "emi" -> "60"
                "mortgage" -> "6.25"
                "simple_interest" -> "4"
                "sip" -> "10"
                "inflation" -> "15"
                "savings_goal" -> "650"
                "unit_price" -> "7.49"
                "freelance_rate" -> "28"
                "ratio", "proportion" -> "1920"
                "quadratic" -> "6"
                "fraction" -> "5"
                "tdee" -> "28"
                "fuel_cost" -> "3.65"
                "electricity_cost" -> "0.16"
                "dpi_print" -> "300"
                "resolution_calc" -> "27"
                "viewport_calc" -> "50"
                else -> "10"
            }
        )
    }
    var d by remember(tool.id) {
        mutableStateOf(
            when (mode) {
                "mortgage" -> "30"
                "savings_goal" -> "5.5"
                "unit_price" -> "850"
                "freelance_rate" -> "30"
                "fraction" -> "6"
                "split_bill" -> "8.25"
                "viewport_calc" -> "25"
                else -> "4"
            }
        )
    }
    var e by remember(tool.id) { mutableStateOf("4") }

    var listInput by remember(tool.id) {
        mutableStateOf(
            when (mode) {
                "average" -> "84, 92, 78, 95, 88, 91"
                "weighted_avg" -> "90:0.3, 82:0.25, 95:0.45"
                "gcd_lcm" -> "24, 36, 60"
                "statistics" -> "12, 15, 14, 10, 18, 15, 16, 14, 15, 42"
                else -> "10, 20, 30"
            }
        )
    }

    var fracOp by remember(tool.id) { mutableStateOf("+") }
    var isMale by remember(tool.id) { mutableStateOf(true) }
    var activityMult by remember(tool.id) { mutableDoubleStateOf(1.55) }
    var isMetricFuel by remember(tool.id) { mutableStateOf(false) }
    var pxDirection by remember(tool.id) { mutableIntStateOf(0) } // 0: px->rem, 1: rem->px

    val na = a.toDoubleOrNull() ?: 0.0
    val nb = b.toDoubleOrNull() ?: 0.0
    val nc = c.toDoubleOrNull() ?: 0.0
    val nd = d.toDoubleOrNull() ?: 0.0
    val ne = e.toDoubleOrNull() ?: 0.0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        when (mode) {
            "pct_change" -> {
                val (diff, pct) = UtilityExtendedEngine.percentageChange(na, nb)
                item {
                    UtilCard("Percentage Change") {
                        NumField("Original Value", a) { a = it }
                        NumField("New Value", b) { b = it }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Change", "%+.2f%%".format(pct), Modifier.weight(1f))
                            MetricPill("Difference", "%+.4g".format(diff), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }

            "discount" -> {
                val (finalP, saved, effPct) = UtilityExtendedEngine.stackedDiscount(na, nb, nc)
                item {
                    UtilCard("Discount & Stacked Savings") {
                        NumField("Original Price ($)", a) { a = it }
                        NumField("Primary Discount (%)", b) { b = it }
                        NumField("Extra / Coupon Discount (%)", c) { c = it }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Sale Price", "$%.2f".format(finalP), Modifier.weight(1f))
                            MetricPill("You Save", "$%.2f".format(saved), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                        MetricPill("Effective Total Discount", "%.2f%% off".format(effPct), Modifier.fillMaxWidth())
                    }
                }
            }

            "tip", "split_bill" -> {
                val taxAmt = if (mode == "split_bill") na * (nd / 100.0) else 0.0
                val tipAmt = na * (nb / 100.0)
                val total = na + taxAmt + tipAmt
                val people = nc.roundToInt().coerceAtLeast(1)
                item {
                    UtilCard(if (mode == "split_bill") "Split Bill & Tip" else "Tip Calculator") {
                        NumField("Bill Subtotal ($)", a) { a = it }
                        NumField("Tip Percentage (%)", b) { b = it }
                        if (mode == "split_bill") {
                            NumField("Sales Tax (%)", d) { d = it }
                        }
                        NumField("People Splitting", c) { c = it }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Tip Amount", "$%.2f".format(tipAmt), Modifier.weight(1f))
                            MetricPill("Grand Total", "$%.2f".format(total), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                        MetricPill("Per Person ($people)", "$%.2f".format(total / people), Modifier.fillMaxWidth())
                    }
                }
            }

            "cagr", "util_roi" -> {
                val years = nc.coerceAtLeast(0.01)
                val roiPct = if (na > 0.0) ((nb - na) / na) * 100.0 else 0.0
                val cagrPct = if (na > 0.0 && nb > 0.0) ((nb / na).pow(1.0 / years) - 1.0) * 100.0 else 0.0
                item {
                    UtilCard(if (mode == "cagr") "Compound Annual Growth Rate (CAGR)" else "Return on Investment (ROI)") {
                        NumField("Starting Value / Investment ($)", a) { a = it }
                        NumField("Ending Value ($)", b) { b = it }
                        NumField("Duration (Years)", c) { c = it }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("CAGR / Year", "%.2f%%".format(cagrPct), Modifier.weight(1f))
                            MetricPill("Total ROI", "%+.2f%%".format(roiPct), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                        MetricPill("Net Profit / Gain", "$%,+.2f".format(nb - na), Modifier.fillMaxWidth())
                    }
                }
            }

            "emi" -> {
                val months = nc.roundToInt().coerceAtLeast(1)
                val (emi, total, interest) = UtilityEngine.loanPayment(na, nb, months)
                item {
                    UtilCard("EMI Calculator") {
                        NumField("Loan Principal", a) { a = it }
                        NumField("Annual Interest Rate (%)", b) { b = it }
                        NumField("Tenure (Months)", c) { c = it }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Monthly EMI", "%,.2f".format(emi), Modifier.weight(1f))
                            MetricPill("Total Interest", "%,.0f".format(interest), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                        MetricPill("Total Payable ($months mos)", "%,.2f".format(total), Modifier.fillMaxWidth())
                    }
                }
            }

            "mortgage" -> {
                val loanAmt = (na - nb).coerceAtLeast(0.0)
                val years = nd.roundToInt().coerceIn(1, 50)
                val (monthly, total, interest) = UtilityEngine.loanPayment(loanAmt, nc, years * 12)
                item {
                    UtilCard("Mortgage Calculator") {
                        NumField("Home Price ($)", a) { a = it }
                        NumField("Down Payment ($)", b) { b = it }
                        NumField("Interest Rate (APR %)", c) { c = it }
                        NumField("Loan Term (Years)", d) { d = it }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Monthly P&I", "$%,.2f".format(monthly), Modifier.weight(1f))
                            MetricPill("Loan Amount", "$%,.0f".format(loanAmt), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Total Interest", "$%,.0f".format(interest), Modifier.weight(1f))
                            MetricPill("Total Paid", "$%,.0f".format(total), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }

            "simple_interest" -> {
                val (interest, total) = UtilityExtendedEngine.simpleInterest(na, nb, nc)
                item {
                    UtilCard("Simple Interest (I = P × r × t)") {
                        NumField("Principal ($)", a) { a = it }
                        NumField("Annual Rate (%)", b) { b = it }
                        NumField("Time (Years)", c) { c = it }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Interest Earned", "$%,.2f".format(interest), Modifier.weight(1f))
                            MetricPill("Total Amount", "$%,.2f".format(total), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }

            "sip" -> {
                val years = nc.roundToInt().coerceIn(1, 50)
                val (fv, invested, gains) = UtilityExtendedEngine.sipFutureValue(na, nb, years)
                item {
                    UtilCard("Systematic Investment Plan (SIP)") {
                        NumField("Monthly Investment ($)", a) { a = it }
                        NumField("Expected Annual Return (%)", b) { b = it }
                        NumField("Duration (Years)", c) { c = it }
                        MetricPill("Projected Value", "$%,.0f".format(fv), Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Total Invested", "$%,.0f".format(invested), Modifier.weight(1f))
                            MetricPill("Est. Returns", "$%,.0f".format(gains), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }

            "inflation" -> {
                val (futureCost, buyingPower) = UtilityExtendedEngine.inflationImpact(na, nb, nc)
                item {
                    UtilCard("Inflation & Purchasing Power") {
                        NumField("Current Amount ($)", a) { a = it }
                        NumField("Annual Inflation Rate (%)", b) { b = it }
                        NumField("Years", c) { c = it }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Future Equivalent Cost", "$%,.2f".format(futureCost), Modifier.weight(1f))
                            MetricPill("Today's Buying Power", "$%,.2f".format(buyingPower), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }

            "savings_goal" -> {
                val months = UtilityExtendedEngine.savingsGoalMonths(na, nb, nc, nd)
                item {
                    UtilCard("Savings Goal Timeline") {
                        NumField("Target Goal ($)", a) { a = it }
                        NumField("Current Savings ($)", b) { b = it }
                        NumField("Monthly Deposit ($)", c) { c = it }
                        NumField("Annual Yield (%)", d) { d = it }
                        val timeline = when {
                            months == null -> "Increase monthly deposit"
                            months == 0 -> "Goal already reached!"
                            else -> "${months / 12}y ${months % 12}m ($months months)"
                        }
                        MetricPill("Time to Reach Goal", timeline, Modifier.fillMaxWidth())
                    }
                }
            }

            "rule_of_72" -> {
                val (approx, exact) = UtilityExtendedEngine.ruleOf72(na)
                item {
                    UtilCard("Rule of 72 — Doubling Time") {
                        NumField("Annual Return / Growth Rate (%)", a) { a = it }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Rule of 72 Estimate", "%.2f years".format(approx), Modifier.weight(1f))
                            MetricPill("Exact Compounding", "%.2f years".format(exact), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }

            "unit_price" -> {
                val unitA = if (nb > 0) na / nb else 0.0
                val unitB = if (nd > 0) nc / nd else 0.0
                val winner = when {
                    unitA <= 0.0 || unitB <= 0.0 -> "Enter positive prices & sizes"
                    abs(unitA - unitB) < 1e-6 -> "Exact same value!"
                    unitA < unitB -> "Pack A is %.1f%% cheaper per unit".format(((unitB - unitA) / unitB) * 100.0)
                    else -> "Pack B is %.1f%% cheaper per unit".format(((unitA - unitB) / unitA) * 100.0)
                }
                item {
                    UtilCard("Unit Price Comparison") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField("Pack A Price ($)", a, Modifier.weight(1f)) { a = it }
                            NumField("Pack A Qty (g/ml)", b, Modifier.weight(1f)) { b = it }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField("Pack B Price ($)", c, Modifier.weight(1f)) { c = it }
                            NumField("Pack B Qty (g/ml)", d, Modifier.weight(1f)) { d = it }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Pack A / Unit", "$%.4f".format(unitA), Modifier.weight(1f))
                            MetricPill("Pack B / Unit", "$%.4f".format(unitB), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                        MetricPill("Best Value", winner, Modifier.fillMaxWidth())
                    }
                }
            }

            "vat_tax" -> {
                val added = na * (1.0 + nb / 100.0)
                val taxOnNet = added - na
                val preTax = na / (1.0 + nb / 100.0)
                val taxInside = na - preTax
                item {
                    UtilCard("VAT / GST / Sales Tax") {
                        NumField("Amount ($)", a) { a = it }
                        NumField("Tax Rate (%)", b) { b = it }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Gross (+Tax)", "$%.2f".format(added), Modifier.weight(1f))
                            MetricPill("Tax Added", "$%.2f".format(taxOnNet), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Net (Excl. Tax)", "$%.2f".format(preTax), Modifier.weight(1f))
                            MetricPill("Included Tax", "$%.2f".format(taxInside), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }

            "util_salary" -> {
                val hrs = nb.coerceAtLeast(1.0)
                val weekly = na * hrs
                val annual = weekly * 52.0
                item {
                    UtilCard("Hourly ↔ Annual Salary") {
                        NumField("Hourly Rate ($)", a) { a = it }
                        NumField("Hours per Week", b) { b = it }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Annual", "$%,.0f".format(annual), Modifier.weight(1f))
                            MetricPill("Monthly", "$%,.0f".format(annual / 12.0), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Bi-Weekly", "$%,.0f".format(weekly * 2.0), Modifier.weight(1f))
                            MetricPill("Weekly", "$%,.0f".format(weekly), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }

            "freelance_rate" -> {
                val res = UtilityExtendedEngine.freelanceRate(na, nb, nc, nd, ne)
                item {
                    UtilCard("Freelance Rate Calculator") {
                        NumField("Target Net Annual Income ($)", a) { a = it }
                        NumField("Annual Business Expenses ($)", b) { b = it }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField("Tax Rate (%)", c, Modifier.weight(1f)) { c = it }
                            NumField("Billable Hrs/Wk", d, Modifier.weight(1f)) { d = it }
                        }
                        NumField("Vacation & Holidays (Weeks/Yr)", e) { e = it }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Minimum Hourly", "$%.2f/hr".format(res.hourlyRate), Modifier.weight(1f))
                            MetricPill("Day Rate (8h)", "$%.0f/day".format(res.dayRate), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                        MetricPill("Gross Revenue Needed (${res.billableHoursYear.roundToInt()}h/yr)", "$%,.0f".format(res.grossRevenueNeeded), Modifier.fillMaxWidth())
                    }
                }
            }

            "ratio", "proportion" -> {
                val (ra, rb) = UtilityExtendedEngine.simplifyRatio(na, nb)
                val solvedX = UtilityExtendedEngine.solveProportion(na, nb, nc)
                item {
                    UtilCard(if (mode == "proportion") "Proportion Solver (a : b = c : x)" else "Ratio Simplifier & Solver") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField("a", a, Modifier.weight(1f)) { a = it }
                            NumField("b", b, Modifier.weight(1f)) { b = it }
                        }
                        NumField("c (solve a : b = c : x)", c) { c = it }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Simplified a : b", "$ra : $rb", Modifier.weight(1f))
                            MetricPill("Solved x", solvedX?.let { "%.4g".format(it) } ?: "—", Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }

            "average" -> {
                val nums = UtilityExtendedEngine.parseNumberList(listInput)
                val sum = nums.sum()
                val mean = if (nums.isEmpty()) 0.0 else sum / nums.size
                item {
                    UtilCard("Average Calculator") {
                        OutlinedTextField(
                            value = listInput,
                            onValueChange = { listInput = it },
                            label = { Text("Numbers (comma, space or newline separated)") },
                            modifier = Modifier.fillMaxWidth().height(110.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Mean (Average)", "%.4g".format(mean), Modifier.weight(1f))
                            MetricPill("Sum", "%.6g".format(sum), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Count", "${nums.size}", Modifier.weight(1f))
                            MetricPill("Min / Max", if (nums.isEmpty()) "—" else "${nums.min()} / ${nums.max()}", Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }

            "weighted_avg" -> {
                val pairs = listInput.split(Regex("[,;\\n]+")).mapNotNull { entry ->
                    val parts = entry.split(":")
                    val v = parts.getOrNull(0)?.trim()?.toDoubleOrNull()
                    val w = parts.getOrNull(1)?.trim()?.toDoubleOrNull()
                    if (v != null && w != null) v to w else null
                }
                val wa = UtilityExtendedEngine.weightedAverage(pairs)
                item {
                    UtilCard("Weighted Average") {
                        OutlinedTextField(
                            value = listInput,
                            onValueChange = { listInput = it },
                            label = { Text("Pairs as value:weight (e.g. 90:0.3, 82:0.25, 95:0.45)") },
                            modifier = Modifier.fillMaxWidth().height(110.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Weighted Avg", wa?.let { "%.4f".format(it) } ?: "—", Modifier.weight(1f))
                            MetricPill("Total Weight", "%.4g".format(pairs.sumOf { it.second }), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }

            "prime" -> {
                val n = a.trim().toLongOrNull() ?: 0L
                val prime = UtilityExtendedEngine.isPrime(n)
                val factors = if (n in 2L..1_000_000_000_000L) UtilityExtendedEngine.primeFactorization(n) else emptyList()
                val next = if (n in 0L..1_000_000_000_000L) UtilityExtendedEngine.nextPrime(n) else 2L
                item {
                    UtilCard("Prime Number Checker") {
                        NumField("Integer to Inspect", a) { a = it }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Result", if (prime) "PRIME" else "COMPOSITE", Modifier.weight(1f))
                            MetricPill("Next Prime", "$next", Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                        val factorText = if (factors.isEmpty()) "Enter integer ≥ 2" else factors.joinToString(" × ")
                        MetricPill("Prime Factorization", factorText, Modifier.fillMaxWidth())
                    }
                }
            }

            "gcd_lcm" -> {
                val nums = listInput.split(Regex("[,;\\s\\n]+")).mapNotNull { it.trim().toLongOrNull() }
                val gcd = UtilityExtendedEngine.gcdMultiple(nums)
                val lcm = UtilityExtendedEngine.lcmMultiple(nums)
                item {
                    UtilCard("GCD & LCM Calculator") {
                        OutlinedTextField(
                            value = listInput,
                            onValueChange = { listInput = it },
                            label = { Text("Integers (e.g. 24, 36, 60)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("GCD", "$gcd", Modifier.weight(1f))
                            MetricPill("LCM", lcm.toString(), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }

            "factorial" -> {
                val n = a.trim().toIntOrNull() ?: 0
                val res = UtilityExtendedEngine.factorialBig(n)
                item {
                    UtilCard("Exact Factorial (BigInteger n!)") {
                        NumField("Integer n (0–2000)", a) { a = it }
                        res.onSuccess { big ->
                            val str = big.toString()
                            MetricPill("Digits", "${str.length} digits", Modifier.fillMaxWidth())
                            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                                Text(
                                    text = if (str.length > 600) str.take(600) + "…" else str,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    modifier = Modifier.fillMaxWidth().padding(12.dp)
                                )
                            }
                            CopyShareRow(onCopy = { FileExportHelper.copyToClipboard(context, "$n!", str) })
                        }.onFailure {
                            Text(it.message ?: "Invalid input", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            "exponent_root" -> {
                val powerVal = na.pow(nb)
                val rootRes = UtilityExtendedEngine.nthRoot(na, nb)
                item {
                    UtilCard("Exponent & nth Root") {
                        NumField("Base / Value (x)", a) { a = it }
                        NumField("Exponent / Root Degree (n)", b) { b = it }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("xⁿ", "%.6g".format(powerVal), Modifier.weight(1f))
                            MetricPill("ⁿ√x", rootRes.fold({ "%.6g".format(it) }, { "Complex" }), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }

            "logarithm" -> {
                val customLog = UtilityExtendedEngine.logBase(na, nb)
                item {
                    UtilCard("Logarithm Calculator") {
                        NumField("Value (x > 0)", a) { a = it }
                        NumField("Custom Base (b > 0, b ≠ 1)", b) { b = it }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("log_b(x)", customLog.fold({ "%.6f".format(it) }, { "Error" }), Modifier.weight(1f))
                            MetricPill("ln(x)", if (na > 0) "%.6f".format(ln(na)) else "—", Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("log₁₀(x)", if (na > 0) "%.6f".format(log10(na)) else "—", Modifier.weight(1f))
                            MetricPill("log₂(x)", if (na > 0) "%.6f".format(ln(na) / ln(2.0)) else "—", Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }

            "modulo" -> {
                val dv = a.trim().toLongOrNull() ?: 0L
                val ds = b.trim().toLongOrNull() ?: 1L
                val res = UtilityExtendedEngine.moduloAndRemainder(dv, ds)
                item {
                    UtilCard("Modulo vs Remainder") {
                        NumField("Dividend (a)", a) { a = it }
                        NumField("Divisor (b ≠ 0)", b) { b = it }
                        res.onSuccess { m ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricPill("Euclidean mod", "${m.euclideanMod}", Modifier.weight(1f))
                                MetricPill("Truncated rem (%)", "${m.truncatedRem}", Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricPill("Floor Quotient", "${m.floorQuotient}", Modifier.weight(1f))
                                MetricPill("Trunc Quotient", "${m.truncatedQuotient}", Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                            }
                        }.onFailure { Text(it.message ?: "Error", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }

            "quadratic" -> {
                val res = UtilityExtendedEngine.solveQuadratic(na, nb, nc)
                item {
                    UtilCard("Quadratic Equation Solver (ax² + bx + c = 0)") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField("a", a, Modifier.weight(1f)) { a = it }
                            NumField("b", b, Modifier.weight(1f)) { b = it }
                            NumField("c", c, Modifier.weight(1f)) { c = it }
                        }
                        res.onSuccess { q ->
                            Text(q.nature, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricPill("Root x₁", q.root1, Modifier.weight(1f))
                                MetricPill("Root x₂", q.root2, Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricPill("Discriminant (Δ)", "%.4g".format(q.discriminant), Modifier.weight(1f))
                                MetricPill("Vertex", q.vertex, Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                            }
                        }.onFailure { Text(it.message ?: "Error", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }

            "fraction" -> {
                val f1 = FractionValue(a.trim().toLongOrNull() ?: 0L, b.trim().toLongOrNull() ?: 1L)
                val f2 = FractionValue(c.trim().toLongOrNull() ?: 0L, d.trim().toLongOrNull() ?: 1L)
                val res = UtilityExtendedEngine.computeFraction(f1, f2, fracOp)
                item {
                    UtilCard("Fraction Calculator") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField("Num 1", a, Modifier.weight(1f)) { a = it }
                            NumField("Den 1", b, Modifier.weight(1f)) { b = it }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("+", "-", "×", "÷").forEach { op ->
                                ElasticPill(op, selected = fracOp == op, onClick = { fracOp = op })
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField("Num 2", c, Modifier.weight(1f)) { c = it }
                            NumField("Den 2", d, Modifier.weight(1f)) { d = it }
                        }
                        res.onSuccess { r ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricPill("Simplified", "${r.num}/${r.den}", Modifier.weight(1f))
                                MetricPill("Mixed", r.formatMixed(), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                            }
                            MetricPill("Decimal", "%.6f".format(r.toDouble()), Modifier.fillMaxWidth())
                        }.onFailure { Text(it.message ?: "Error", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }

            "statistics" -> {
                val vals = UtilityExtendedEngine.parseNumberList(listInput)
                val statsRes = UtilityExtendedEngine.computeStatistics(vals)
                item {
                    UtilCard("Descriptive Statistics") {
                        OutlinedTextField(
                            value = listInput,
                            onValueChange = { listInput = it },
                            label = { Text("Dataset (comma, space or newline separated)") },
                            modifier = Modifier.fillMaxWidth().height(110.dp)
                        )
                        statsRes.onSuccess { s ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricPill("Mean", "%.4f".format(s.mean), Modifier.weight(1f))
                                MetricPill("Median", "%.4f".format(s.median), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricPill("Std Dev (Pop)", "%.4f".format(s.stdDevPop), Modifier.weight(1f))
                                MetricPill("Std Dev (Sample)", "%.4f".format(s.stdDevSample), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricPill("Q1 / Q3", "%.3g / %.3g".format(s.q1, s.q3), Modifier.weight(1f))
                                MetricPill("IQR", "%.4g".format(s.iqr), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MetricPill("P90 / P95", "%.3g / %.3g".format(s.p90, s.p95), Modifier.weight(1f))
                                MetricPill("Mode", s.mode, Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                            }
                            val outlierStr = if (s.outliers.isEmpty()) "None detected" else s.outliers.joinToString(", ") { "%.4g".format(it) }
                            MetricPill("IQR Outliers (${s.outliers.size})", outlierStr, Modifier.fillMaxWidth())
                        }.onFailure { Text(it.message ?: "Enter numbers", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }

            "tdee" -> {
                val res = UtilityExtendedEngine.tdeeCalories(na, nb, nc.roundToInt().coerceIn(10, 110), isMale, activityMult)
                item {
                    UtilCard("Calorie & TDEE Calculator") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ElasticPill("Male", selected = isMale, onClick = { isMale = true })
                            ElasticPill("Female", selected = !isMale, onClick = { isMale = false })
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField("Weight (kg)", a, Modifier.weight(1f)) { a = it }
                            NumField("Height (cm)", b, Modifier.weight(1f)) { b = it }
                            NumField("Age", c, Modifier.weight(1f)) { c = it }
                        }
                        Text("Activity Level", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Sedentary" to 1.2, "Light" to 1.375, "Moderate" to 1.55, "Active" to 1.725).forEach { (lbl, m) ->
                                ElasticPill(lbl, selected = abs(activityMult - m) < 0.01, onClick = { activityMult = m })
                            }
                        }
                        res.forEach { (k, v) ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(k, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("%,.0f kcal/day".format(v), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            "fuel_cost" -> {
                val (fuel, cost) = UtilityExtendedEngine.fuelCost(na, nb, nc, isMetricFuel)
                item {
                    UtilCard("Trip Fuel Cost Calculator") {
                        TapPillGlideSegmentBar(
                            options = listOf("Miles & MPG", "km & L/100km"),
                            selectedIndex = if (isMetricFuel) 1 else 0,
                            onSelect = { isMetricFuel = it == 1 }
                        )
                        NumField(if (isMetricFuel) "Trip Distance (km)" else "Trip Distance (miles)", a) { a = it }
                        NumField(if (isMetricFuel) "Fuel Consumption (L/100km)" else "Fuel Economy (MPG)", b) { b = it }
                        NumField(if (isMetricFuel) "Fuel Price ($/L)" else "Fuel Price ($/gal)", c) { c = it }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Fuel Needed", "%.2f %s".format(fuel, if (isMetricFuel) "L" else "gal"), Modifier.weight(1f))
                            MetricPill("Trip Cost", "$%.2f".format(cost), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }

            "electricity_cost" -> {
                val (dayC, monC, yrC) = UtilityExtendedEngine.electricityCost(na, nb, nc)
                val kwhDay = (na * nb) / 1000.0
                item {
                    UtilCard("Electricity Running Cost") {
                        NumField("Device Power (Watts)", a) { a = it }
                        NumField("Usage (Hours / Day)", b) { b = it }
                        NumField("Electricity Rate ($ / kWh)", c) { c = it }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Per Day", "$%.3f (%.2f kWh)".format(dayC, kwhDay), Modifier.weight(1f))
                            MetricPill("Per Month (30d)", "$%.2f".format(monC), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                        MetricPill("Per Year (365d)", "$%.2f".format(yrC), Modifier.fillMaxWidth())
                    }
                }
            }

            "running_pace" -> {
                val preds = UtilityExtendedEngine.runningPacePredictions(na, nb)
                item {
                    UtilCard("Running Pace & Race Predictions") {
                        NumField("Distance (km)", a) { a = it }
                        NumField("Total Time (minutes)", b) { b = it }
                        preds.forEach { (k, v) ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(k, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(v, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            "dpi_print" -> {
                val dpi = nc.coerceAtLeast(1.0)
                val wIn = na / dpi; val hIn = nb / dpi
                item {
                    UtilCard("DPI & Print Size") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField("Width (px)", a, Modifier.weight(1f)) { a = it }
                            NumField("Height (px)", b, Modifier.weight(1f)) { b = it }
                        }
                        NumField("Print DPI / PPI", c) { c = it }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Print Size (in)", "%.2f × %.2f in".format(wIn, hIn), Modifier.weight(1f))
                            MetricPill("Print Size (cm)", "%.1f × %.1f cm".format(wIn * 2.54, hIn * 2.54), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }

            "resolution_calc" -> {
                val mp = (na * nb) / 1_000_000.0
                val diagPx = sqrt(na * na + nb * nb)
                val ppi = if (nc > 0.0) diagPx / nc else 0.0
                val (rw, rh) = UtilityEngine.aspectRatioGcd(na.roundToInt(), nb.roundToInt())
                item {
                    UtilCard("Resolution & Pixel Density") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField("Width (px)", a, Modifier.weight(1f)) { a = it }
                            NumField("Height (px)", b, Modifier.weight(1f)) { b = it }
                        }
                        NumField("Screen Diagonal (inches)", c) { c = it }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Megapixels", "%.2f MP".format(mp), Modifier.weight(1f))
                            MetricPill("Aspect Ratio", "$rw:$rh", Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                        MetricPill("Pixel Density", "%.1f PPI".format(ppi), Modifier.fillMaxWidth())
                    }
                }
            }

            "px_rem" -> {
                val root = nb.coerceAtLeast(1.0)
                val converted = if (pxDirection == 0) na / root else na * root
                item {
                    UtilCard("px ⇄ rem / em Converter") {
                        TapPillGlideSegmentBar(
                            options = listOf("px → rem/em", "rem/em → px"),
                            selectedIndex = pxDirection,
                            onSelect = { pxDirection = it }
                        )
                        NumField(if (pxDirection == 0) "Pixels (px)" else "rem / em Value", a) { a = it }
                        NumField("Root / Base Font Size (px)", b) { b = it }
                        MetricPill(
                            label = if (pxDirection == 0) "rem / em" else "Pixels",
                            value = if (pxDirection == 0) "%.4f rem".format(converted) else "%.2f px".format(converted),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            "viewport_calc" -> {
                val vwPx = na * (nc / 100.0)
                val vhPx = nb * (nd / 100.0)
                val vminPx = minOf(na, nb) * (nc / 100.0)
                val vmaxPx = maxOf(na, nb) * (nc / 100.0)
                item {
                    UtilCard("CSS Viewport Unit Calculator") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField("Viewport Width (px)", a, Modifier.weight(1f)) { a = it }
                            NumField("Viewport Height (px)", b, Modifier.weight(1f)) { b = it }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField("vw / vmin / vmax", c, Modifier.weight(1f)) { c = it }
                            NumField("vh", d, Modifier.weight(1f)) { d = it }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("${c}vw", "%.1f px".format(vwPx), Modifier.weight(1f))
                            MetricPill("${d}vh", "%.1f px".format(vhPx), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("${c}vmin", "%.1f px".format(vminPx), Modifier.weight(1f))
                            MetricPill("${c}vmax", "%.1f px".format(vmaxPx), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }

            "grid_8px" -> {
                val step = nb.roundToInt().coerceAtLeast(1)
                val (down, nearest, up) = UtilityExtendedEngine.snapToGrid(na, step)
                item {
                    UtilCard("${step}px Design Grid Snap") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField("Size (px)", a, Modifier.weight(1f)) { a = it }
                            NumField("Grid Base (px)", b, Modifier.weight(1f)) { b = it }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Floor", "${down}px", Modifier.weight(1f))
                            MetricPill("Nearest", "${nearest}px", Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                            MetricPill("Ceil", "${up}px", Modifier.weight(1f))
                        }
                    }
                }
            }

            "golden_ratio" -> {
                val phi = 1.61803398875
                val major = na / phi
                val minor = na - major
                val baseType = nb.coerceAtLeast(8.0)
                item {
                    UtilCard("Golden Ratio (φ = 1.618)") {
                        NumField("Total Size to Split", a) { a = it }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Major (a)", "%.2f".format(major), Modifier.weight(1f))
                            MetricPill("Minor (b)", "%.2f".format(minor), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                        Spacer(Modifier.height(6.dp))
                        NumField("Base Type Size (px)", b) { b = it }
                        listOf("Small (-1)" to baseType / phi, "Body (0)" to baseType, "H3 (+1)" to baseType * phi, "H2 (+2)" to baseType * phi * phi, "H1 (+3)" to baseType * phi.pow(3)).forEach { (lbl, sz) ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(lbl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("%.2f px".format(sz), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun UtilCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
internal fun NumField(
    label: String,
    value: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier
    )
}
