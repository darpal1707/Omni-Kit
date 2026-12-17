package com.omnikit.app.ui.tools

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.omnikit.app.engines.ImageEngine
import com.omnikit.app.engines.UtilityEngine
import com.omnikit.app.model.DroppedPayload
import com.omnikit.app.model.ToolDefinition
import com.omnikit.app.ui.components.CopyShareRow
import com.omnikit.app.ui.components.ElasticButton
import com.omnikit.app.ui.components.ElasticCard
import com.omnikit.app.ui.components.ElasticPill
import com.omnikit.app.ui.components.MetricPill
import com.omnikit.app.util.FileExportHelper
import kotlinx.coroutines.delay
import java.security.SecureRandom
import java.time.LocalDate

@Composable
fun UtilityToolWorkspace(
    tool: ToolDefinition,
    droppedPayload: DroppedPayload?
) {
    val context = LocalContext.current
    val initialMode = if (tool.mode.startsWith("unit_")) "unit" else tool.mode
    val initialUnitGroup = when (tool.mode) {
        "unit_weight" -> "Weight"
        "unit_temp" -> "Temperature"
        "unit_speed" -> "Speed"
        "unit_area" -> "Area"
        "unit_volume" -> "Volume"
        "unit_data" -> "Data"
        else -> "Length"
    }

    var mode by remember { mutableStateOf(initialMode) }

    // Scientific Calculator state
    var expr by remember { mutableStateOf("sin(45)^2 + cos(45)^2") }
    var degrees by remember { mutableStateOf(true) }
    val calcHistory = remember { mutableStateListOf<String>() }

    // Unit Converter state
    var unitGroup by remember { mutableStateOf(initialUnitGroup) }
    var unitVal by remember { mutableStateOf("100") }
    var fromUnitIdx by remember { mutableIntStateOf(0) }
    var toUnitIdx by remember { mutableIntStateOf(1) }

    // QR Code state
    var qrContent by remember { mutableStateOf(droppedPayload?.textContent ?: "https://omnikit.app/") }
    var qrMode by remember { mutableStateOf("URL/Text") }
    var wifiSsid by remember { mutableStateOf("MyWiFi") }
    var wifiPass by remember { mutableStateOf("password123") }

    // Financial / Aspect / Percentage / Date / BMI state
    var numA by remember { mutableStateOf("10000") }
    var numB by remember { mutableStateOf("250") }
    var numC by remember { mutableStateOf("7.5") }
    var numD by remember { mutableStateOf("15") }
    var date1 by remember { mutableStateOf("2020-01-01") }
    var date2 by remember { mutableStateOf(LocalDate.now().toString()) }
    var isMale by remember { mutableStateOf(true) }

    // Pomodoro / Timer state
    var timerRunning by remember { mutableStateOf(false) }
    var secondsLeft by remember { mutableIntStateOf(25 * 60) }
    LaunchedEffect(timerRunning) {
        while (timerRunning && secondsLeft > 0) {
            delay(1000)
            secondsLeft--
        }
        if (secondsLeft == 0) timerRunning = false
    }

    // Random state
    var randomResult by remember { mutableStateOf("Tap Roll / Flip") }
    val rng = remember { SecureRandom() }

    val qrPayload = if (qrMode == "Wi-Fi") "WIFI:T:WPA;S:$wifiSsid;P:$wifiPass;;" else qrContent
    val qrBmpMemo = remember(qrPayload) { UtilityEngine.generateQrBitmap(qrPayload, 540).getOrNull() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(
                    listOf(
                        "calculator" to "Scientific Calc",
                        "unit" to "Unit Converter",
                        "qr" to "QR Generator",
                        "compound" to "Compound Interest",
                        "loan" to "Loan / EMI",
                        "aspect" to "Aspect Ratio",
                        "percentage" to "Tip / %",
                        "date_diff" to "Date / Age",
                        "bmi" to "BMI / BMR",
                        "timer" to "Pomodoro",
                        "random" to "Dice / Coin"
                    )
                ) { (id, lbl) ->
                    ElasticPill(lbl, selected = mode == id, onClick = { mode = id })
                }
            }
        }

        when (mode) {
            "calculator" -> {
                val eval = UtilityEngine.evaluateExpression(expr, degrees)
                item {
                    Surface(shape = RoundedCornerShape(26.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                ElasticPill(if (degrees) "DEG" else "RAD", selected = true, onClick = { degrees = !degrees })
                                Text("Scientific Pro", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedTextField(
                                value = expr,
                                onValueChange = { expr = it },
                                modifier = Modifier.fillMaxWidth(),
                                textStyle = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Monospace)
                            )
                            Text(
                                text = eval.fold({ "= %.10g".format(it) }, { "Error: ${it.message}" }),
                                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                val rows = listOf(
                    listOf("sin(", "cos(", "tan(", "sqrt(", "pi"),
                    listOf("ln(", "log(", "^", "!", "C"),
                    listOf("7", "8", "9", "/", "("),
                    listOf("4", "5", "6", "*", ")"),
                    listOf("1", "2", "3", "-", "⌫"),
                    listOf("0", ".", "%", "+", "=")
                )
                items(rows) { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { key ->
                            ElasticCard(
                                onClick = {
                                    when (key) {
                                        "C" -> expr = ""
                                        "⌫" -> if (expr.isNotEmpty()) expr = expr.dropLast(1)
                                        "=" -> eval.onSuccess { v ->
                                            val formatted = "%.10g".format(v)
                                            calcHistory.add(0, "$expr = $formatted")
                                            expr = formatted
                                        }
                                        else -> expr += key
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                containerColor = if (key == "=") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                restingCorner = 18.dp,
                                contentPadding = PaddingValues(vertical = 14.dp)
                            ) {
                                Text(
                                    key,
                                    modifier = Modifier.align(Alignment.CenterHorizontally),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (key == "=") Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
                if (calcHistory.isNotEmpty()) {
                    item {
                        Text("History", style = MaterialTheme.typography.titleSmall)
                        calcHistory.take(6).forEach { h ->
                            Text(h, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                        }
                    }
                }
            }

            "unit" -> {
                val units = UtilityEngine.unitGroups[unitGroup] ?: emptyList()
                val fIdx = fromUnitIdx.coerceIn(0, (units.size - 1).coerceAtLeast(0))
                val tIdx = toUnitIdx.coerceIn(0, (units.size - 1).coerceAtLeast(0))
                val inputDouble = unitVal.toDoubleOrNull() ?: 0.0
                val converted = if (units.isNotEmpty()) UtilityEngine.convertUnit(unitGroup, inputDouble, units[fIdx].id, units[tIdx].id) else 0.0

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(UtilityEngine.unitGroups.keys.toList()) { grp ->
                            ElasticPill(grp, selected = unitGroup == grp, onClick = { unitGroup = grp; fromUnitIdx = 0; toUnitIdx = 1 })
                        }
                    }
                }
                item {
                    OutlinedTextField(value = unitVal, onValueChange = { unitVal = it }, label = { Text("Value") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                }
                item {
                    Text("From:", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(units.indices.toList()) { i ->
                            ElasticPill(units[i].label, selected = fIdx == i, onClick = { fromUnitIdx = i })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("To:", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(units.indices.toList()) { i ->
                            ElasticPill(units[i].label, selected = tIdx == i, onClick = { toUnitIdx = i })
                        }
                    }
                }
                item {
                    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${units.getOrNull(fIdx)?.label ?: ""} → ${units.getOrNull(tIdx)?.label ?: ""}", style = MaterialTheme.typography.labelMedium)
                            Text("%.8g".format(converted), style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            "qr" -> {
                val payload = qrPayload
                val qrBmp = qrBmpMemo
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("URL/Text", "Wi-Fi").forEach { m ->
                            ElasticPill(m, selected = qrMode == m, onClick = { qrMode = m })
                        }
                    }
                }
                item {
                    if (qrMode == "Wi-Fi") {
                        OutlinedTextField(value = wifiSsid, onValueChange = { wifiSsid = it }, label = { Text("Wi-Fi SSID") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(value = wifiPass, onValueChange = { wifiPass = it }, label = { Text("Wi-Fi Password") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    } else {
                        OutlinedTextField(value = qrContent, onValueChange = { qrContent = it }, label = { Text("URL, Text, Email or vCard") }, modifier = Modifier.fillMaxWidth())
                    }
                }
                if (qrBmp != null) {
                    item {
                        Surface(shape = RoundedCornerShape(26.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Image(bitmap = qrBmp.asImageBitmap(), contentDescription = "QR Code", modifier = Modifier.size(220.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    ElasticButton("Share PNG", icon = Icons.Rounded.Share, modifier = Modifier.weight(1f), onClick = {
                                        val (bytes, mime) = ImageEngine.compressBitmap(qrBmp, "PNG", 100)
                                        val file = FileExportHelper.exportFile(context, "omnikit_qr.png", bytes)
                                        FileExportHelper.shareFile(context, file, mime)
                                    })
                                    ElasticButton("Copy SVG", tonal = true, modifier = Modifier.weight(1f), onClick = {
                                        UtilityEngine.generateQrSvg(payload).onSuccess {
                                            FileExportHelper.copyToClipboard(context, "QR SVG", it)
                                        }
                                    })
                                }
                            }
                        }
                    }
                }
            }

            "compound" -> {
                val p = numA.toDoubleOrNull() ?: 10000.0
                val m = numB.toDoubleOrNull() ?: 250.0
                val r = numC.toDoubleOrNull() ?: 7.5
                val y = numD.toIntOrNull() ?: 15
                val series = UtilityEngine.compoundInterest(p, m, r, y)
                val end = series.last()
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(numA, { numA = it }, label = { Text("Initial ($)") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(numB, { numB = it }, label = { Text("Monthly ($)") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(numC, { numC = it }, label = { Text("Annual %") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(numD, { numD = it }, label = { Text("Years") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        MetricPill("Final Balance", "$%,.0f".format(end.total), Modifier.weight(1f))
                        MetricPill("Total Interest", "$%,.0f".format(end.interest), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                    }
                }
                item {
                    val primary = MaterialTheme.colorScheme.primary
                    val secondary = MaterialTheme.colorScheme.secondary
                    val maxV = end.total.coerceAtLeast(1.0)
                    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Canvas(modifier = Modifier.fillMaxWidth().height(170.dp).padding(16.dp)) {
                            val w = size.width / series.size.coerceAtLeast(1)
                            series.forEachIndexed { idx, pt ->
                                val totalH = ((pt.total / maxV) * size.height).toFloat()
                                val contribH = ((pt.contributions / maxV) * size.height).toFloat()
                                drawRoundRect(secondary, Offset(idx * w + 2f, size.height - totalH), Size((w - 4f).coerceAtLeast(3f), totalH), CornerRadius(6f, 6f))
                                drawRoundRect(primary, Offset(idx * w + 2f, size.height - contribH), Size((w - 4f).coerceAtLeast(3f), contribH), CornerRadius(6f, 6f))
                            }
                        }
                    }
                }
            }

            "loan" -> {
                val p = numA.toDoubleOrNull() ?: 250000.0
                val rate = numC.toDoubleOrNull() ?: 6.5
                val months = (numD.toIntOrNull() ?: 30) * 12
                val (monthly, total, interest) = UtilityEngine.loanPayment(p, rate, months)
                item {
                    OutlinedTextField(numA, { numA = it }, label = { Text("Loan Principal") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(numC, { numC = it }, label = { Text("APR %") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(numD, { numD = it }, label = { Text("Term (Years)") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        MetricPill("Monthly Payment", "$%,.2f".format(monthly), Modifier.weight(1f))
                        MetricPill("Total Interest", "$%,.0f".format(interest), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Total Paid over $months months: $%,.2f".format(total), style = MaterialTheme.typography.bodyMedium)
                }
            }

            "aspect" -> {
                val w = numA.toIntOrNull() ?: 1920
                val h = numB.toIntOrNull() ?: 1080
                val (rw, rh) = UtilityEngine.aspectRatioGcd(w, h)
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(numA, { numA = it.filter(Char::isDigit) }, label = { Text("Width") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(numB, { numB = it.filter(Char::isDigit) }, label = { Text("Height") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Spacer(Modifier.height(10.dp))
                    MetricPill("Simplified Aspect Ratio", "$rw : $rh", Modifier.fillMaxWidth())
                }
            }

            "percentage" -> {
                val bill = numA.toDoubleOrNull() ?: 85.0
                val pct = numC.toDoubleOrNull() ?: 18.0
                val split = (numD.toIntOrNull() ?: 2).coerceAtLeast(1)
                val tip = bill * pct / 100.0
                val total = bill + tip
                item {
                    OutlinedTextField(numA, { numA = it }, label = { Text("Amount / Bill") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(numC, { numC = it }, label = { Text("Tip / Discount %") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(numD, { numD = it.filter(Char::isDigit) }, label = { Text("Split People") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        MetricPill("+$pct% Total", "%.2f".format(total), Modifier.weight(1f))
                        MetricPill("Per Person", "%.2f".format(total / split), Modifier.weight(1f))
                        MetricPill("-$pct% Sale", "%.2f".format(bill - tip), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                    }
                }
            }

            "date_diff" -> {
                val res = UtilityEngine.dateDiff(date1, date2)
                item {
                    OutlinedTextField(date1, { date1 = it }, label = { Text("Start Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(date2, { date2 = it }, label = { Text("End Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(Modifier.height(10.dp))
                    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            res.onSuccess { map ->
                                map.forEach { (k, v) ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(k, style = MaterialTheme.typography.labelMedium)
                                        Text(v, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }.onFailure { Text("Use YYYY-MM-DD format", color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }

            "bmi" -> {
                val w = numA.toDoubleOrNull() ?: 70.0
                val h = numB.toDoubleOrNull() ?: 175.0
                val age = numD.toIntOrNull() ?: 28
                val res = UtilityEngine.bmiAndBmr(w, h, age, isMale)
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ElasticPill("Male", selected = isMale, onClick = { isMale = true })
                        ElasticPill("Female", selected = !isMale, onClick = { isMale = false })
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(numA, { numA = it }, label = { Text("Weight (kg)") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(numB, { numB = it }, label = { Text("Height (cm)") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(numD, { numD = it }, label = { Text("Age") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Spacer(Modifier.height(10.dp))
                    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            res.forEach { (k, v) ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(k, style = MaterialTheme.typography.labelMedium)
                                    Text(v, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }

            "timer" -> {
                item {
                    Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text(
                                "%02d:%02d".format(secondsLeft / 60, secondsLeft % 60),
                                style = MaterialTheme.typography.displayLarge.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                ElasticButton(if (timerRunning) "Pause" else "Start", onClick = { timerRunning = !timerRunning })
                                ElasticButton("25m Focus", tonal = true, onClick = { timerRunning = false; secondsLeft = 25 * 60 })
                                ElasticButton("5m Break", tonal = true, onClick = { timerRunning = false; secondsLeft = 5 * 60 })
                            }
                        }
                    }
                }
            }

            "random" -> {
                item {
                    Surface(shape = RoundedCornerShape(26.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text(randomResult, style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.primary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ElasticButton("Roll d6", onClick = { randomResult = "d6 → ${rng.nextInt(6) + 1}" })
                                ElasticButton("Roll d20", tonal = true, onClick = { randomResult = "d20 → ${rng.nextInt(20) + 1}" })
                                ElasticButton("Flip Coin", tonal = true, onClick = { randomResult = if (rng.nextBoolean()) "HEADS" else "TAILS" })
                            }
                            ElasticButton("Random 1–100", tonal = true, onClick = { randomResult = "${rng.nextInt(100) + 1}" })
                        }
                    }
                }
            }
        }
    }
}
