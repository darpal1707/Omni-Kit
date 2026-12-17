package com.omnikit.app.ui.tools

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.omnikit.app.engines.BusinessDocRequest
import com.omnikit.app.engines.LineItemData
import com.omnikit.app.engines.PdfEngine
import com.omnikit.app.engines.ResumeRequest
import com.omnikit.app.model.ToolDefinition
import com.omnikit.app.ui.components.ElasticButton
import com.omnikit.app.ui.components.ElasticPill
import com.omnikit.app.ui.components.MetricPill
import com.omnikit.app.util.FileExportHelper
import java.time.LocalDate
import kotlin.math.pow

@Composable
fun BusinessToolWorkspace(tool: ToolDefinition) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf(tool.mode) }
    val isDocMode = mode in setOf("invoice", "receipt", "bill", "expense", "packing")

    // Document Builder state
    var docNumber by remember { mutableStateOf("INV-001") }
    var fromName by remember { mutableStateOf("OmniKit Studio LLC") }
    var toName by remember { mutableStateOf("Acme Corp") }
    var currency by remember { mutableStateOf("$") }
    var taxPct by remember { mutableStateOf("8.5") }
    var discountPct by remember { mutableStateOf("0") }
    var brandColor by remember { mutableStateOf("#673AB7") }
    var notes by remember { mutableStateOf("Thank you for your business! Payment due within 14 days.") }
    val items = remember {
        mutableStateListOf(
            LineItemData("Mobile UI Design Sprint", 1.0, 2400.0),
            LineItemData("Android Engineering Hours", 12.0, 90.0)
        )
    }

    // Finance Calculator inputs
    var v1 by remember { mutableStateOf("45") }
    var v2 by remember { mutableStateOf("100") }
    var v3 by remember { mutableStateOf("10000") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(
                    listOf(
                        "invoice" to "Invoice PDF",
                        "receipt" to "Receipt PDF",
                        "bill" to "Simple Bill",
                        "expense" to "Expense Report",
                        "packing" to "Packing Slip",
                        "margin" to "Margin/Markup",
                        "breakeven" to "Break-Even",
                        "roi" to "ROI / CAGR",
                        "tax" to "Tax / VAT",
                        "salary" to "Salary⇄Hourly",
                        "fees" to "Stripe/PayPal Fees"
                    )
                ) { (id, lbl) ->
                    ElasticPill(lbl, selected = mode == id, onClick = { mode = id })
                }
            }
        }

        if (isDocMode) {
            val docTitle = when (mode) {
                "receipt" -> "RECEIPT"
                "bill" -> "BILL"
                "expense" -> "EXPENSE REPORT"
                "packing" -> "PACKING SLIP"
                else -> "INVOICE"
            }
            val subtotal = items.sumOf { it.qty * it.unitPrice }
            val disc = subtotal * ((discountPct.toDoubleOrNull() ?: 0.0) / 100.0)
            val tax = (subtotal - disc) * ((taxPct.toDoubleOrNull() ?: 0.0) / 100.0)
            val total = subtotal - disc + tax

            item {
                Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("$docTitle Settings", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("$", "€", "£", "₹", "¥", "CA$").forEach { c ->
                                ElasticPill(c, selected = currency == c, onClick = { currency = c })
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Brand Color:", style = MaterialTheme.typography.labelMedium)
                            listOf("#673AB7", "#D81B60", "#00796B", "#1565C0", "#263238").forEach { hex ->
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color(android.graphics.Color.parseColor(hex)))
                                        .border(if (brandColor == hex) 3.dp else 0.dp, Color.White, CircleShape)
                                        .clickable { brandColor = hex }
                                )
                            }
                        }
                        OutlinedTextField(docNumber, { docNumber = it }, label = { Text("Document #") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(fromName, { fromName = it }, label = { Text("From (Your Business)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(toName, { toName = it }, label = { Text("To (Client / Recipient)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        if (mode != "packing") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(taxPct, { taxPct = it }, label = { Text("Tax %") }, modifier = Modifier.weight(1f), singleLine = true)
                                OutlinedTextField(discountPct, { discountPct = it }, label = { Text("Discount %") }, modifier = Modifier.weight(1f), singleLine = true)
                            }
                        }
                    }
                }
            }

            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Line Items (${items.size})", style = MaterialTheme.typography.titleMedium)
                    ElasticButton("Add Item", icon = Icons.Rounded.Add, tonal = true, onClick = {
                        items.add(LineItemData("Service / Product", 1.0, 100.0))
                    })
                }
            }

            items(items.indices.toList()) { idx ->
                val itm = items[idx]
                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = itm.description,
                            onValueChange = { items[idx] = itm.copy(description = it) },
                            label = { Text("Item #${idx + 1}") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = itm.qty.toString().removeSuffix(".0"),
                                onValueChange = { items[idx] = itm.copy(qty = it.toDoubleOrNull() ?: 1.0) },
                                label = { Text("Qty") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            if (mode != "packing") {
                                OutlinedTextField(
                                    value = itm.unitPrice.toString(),
                                    onValueChange = { items[idx] = itm.copy(unitPrice = it.toDoubleOrNull() ?: 0.0) },
                                    label = { Text("Unit Price ($currency)") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(notes, { notes = it }, label = { Text("Footer Notes") }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                if (mode != "packing") {
                    MetricPill("Grand Total ($docTitle)", "$currency%,.2f".format(total), Modifier.fillMaxWidth())
                    Spacer(Modifier.height(10.dp))
                }
                ElasticButton(
                    text = "Generate & Share $docTitle PDF",
                    icon = Icons.Rounded.PictureAsPdf,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val bytes = PdfEngine.generateBusinessPdf(
                            BusinessDocRequest(
                                docType = docTitle,
                                docNumber = docNumber,
                                date = LocalDate.now().toString(),
                                fromName = fromName,
                                toName = toName,
                                currency = currency,
                                taxPercent = taxPct.toDoubleOrNull() ?: 0.0,
                                discountPercent = discountPct.toDoubleOrNull() ?: 0.0,
                                brandColorHex = brandColor,
                                notes = notes,
                                hidePrices = mode == "packing",
                                items = items.toList()
                            )
                        )
                        val file = FileExportHelper.exportFile(context, "omnikit_${mode}_$docNumber.pdf", bytes)
                        FileExportHelper.shareFile(context, file, "application/pdf")
                        Toast.makeText(context, "PDF generated locally!", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        } else {
            // Business Finance Calculators
            val a = v1.toDoubleOrNull() ?: 0.0
            val b = v2.toDoubleOrNull() ?: 0.0
            val c = v3.toDoubleOrNull() ?: 0.0
            item {
                when (mode) {
                    "margin" -> {
                        OutlinedTextField(v1, { v1 = it }, label = { Text("Unit Cost ($)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(v2, { v2 = it }, label = { Text("Selling Price ($)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        val profit = b - a
                        val margin = if (b != 0.0) (profit / b) * 100.0 else 0.0
                        val markup = if (a != 0.0) (profit / a) * 100.0 else 0.0
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Gross Margin", "%.1f%%".format(margin), Modifier.weight(1f))
                            MetricPill("Markup", "%.1f%%".format(markup), Modifier.weight(1f))
                            MetricPill("Profit", "$%.2f".format(profit), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                    }
                    "breakeven" -> {
                        OutlinedTextField(v3, { v3 = it }, label = { Text("Fixed Costs ($)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(v2, { v2 = it }, label = { Text("Price per Unit ($)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(v1, { v1 = it }, label = { Text("Variable Cost per Unit ($)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        val contrib = (b - a).coerceAtLeast(0.01)
                        val units = c / contrib
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Break-Even Units", "%,.0f".format(units), Modifier.weight(1f))
                            MetricPill("Revenue Needed", "$%,.0f".format(units * b), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                    }
                    "roi" -> {
                        OutlinedTextField(v3, { v3 = it }, label = { Text("Initial Investment ($)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(v2, { v2 = it }, label = { Text("Final Value ($)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(v1, { v1 = it }, label = { Text("Years") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        val roi = if (c > 0) ((b - c) / c) * 100.0 else 0.0
                        val cagr = if (c > 0 && b > 0 && a > 0) ((b / c).pow(1.0 / a) - 1.0) * 100.0 else 0.0
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Total ROI", "%.1f%%".format(roi), Modifier.weight(1f))
                            MetricPill("CAGR / Year", "%.2f%%".format(cagr), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                    }
                    "tax" -> {
                        OutlinedTextField(v2, { v2 = it }, label = { Text("Amount ($)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(v1, { v1 = it }, label = { Text("Tax / VAT Rate (%)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        val added = b * (1 + a / 100.0)
                        val extracted = b / (1 + a / 100.0)
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Tax Added", "$%.2f".format(added), Modifier.weight(1f))
                            MetricPill("Pre-Tax Net", "$%.2f".format(extracted), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                    }
                    "salary" -> {
                        OutlinedTextField(v1, { v1 = it }, label = { Text("Hourly Rate ($)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        val annual = a * 2080.0
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Annual (40h/wk)", "$%,.0f".format(annual), Modifier.weight(1f))
                            MetricPill("Monthly", "$%,.0f".format(annual / 12.0), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                    }
                    else -> {
                        // Stripe / PayPal fees (2.9% + $0.30)
                        OutlinedTextField(v2, { v2 = it }, label = { Text("Charge Amount ($)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        val fee = b * 0.029 + 0.30
                        val askToReceive = (b + 0.30) / (1.0 - 0.029)
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Fee (2.9%+$0.30)", "$%.2f".format(fee), Modifier.weight(1f))
                            MetricPill("You Keep", "$%.2f".format((b - fee).coerceAtLeast(0.0)), Modifier.weight(1f))
                            MetricPill("Bill to Net $%.0f".format(b), "$%.2f".format(askToReceive), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CareerResumeWorkspace(tool: ToolDefinition) {
    val context = LocalContext.current
    var fullName by remember { mutableStateOf("Alex Morgan") }
    var roleTitle by remember { mutableStateOf("Senior Android Engineer") }
    var contact by remember { mutableStateOf("alex@example.com · San Francisco, CA · github.com/alexmorgan") }
    var summary by remember { mutableStateOf("Android engineer specializing in Jetpack Compose, Material 3 Expressive interfaces, and privacy-first offline mobile architectures.") }
    var experience by remember {
        mutableStateOf(
            "Staff Android Developer · PixelCraft (2023 – Present)\n" +
                "- Architected on-device PDF and media processing pipelines serving 2M+ users.\n" +
                "- Cut cold startup time by 38% and achieved 99.95% crash-free sessions.\n\n" +
                "Android Engineer · Nimbus Labs (2020 – 2023)\n" +
                "- Led migration to Kotlin Coroutines, Flow, and Jetpack Compose."
        )
    }
    var education by remember { mutableStateOf("B.S. Computer Science · University of California (2016 – 2020)") }
    var skills by remember { mutableStateOf("Kotlin, Jetpack Compose, Material 3, Android SDK, Coroutines, Room, SQLite, CI/CD, Git") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("ATS-Friendly Resume Builder", style = MaterialTheme.typography.headlineSmall)
            Text("Edit sections below and export a clean single-column recruiter-ready PDF locally.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item { OutlinedTextField(fullName, { fullName = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true) }
        item { OutlinedTextField(roleTitle, { roleTitle = it }, label = { Text("Target Role / Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true) }
        item { OutlinedTextField(contact, { contact = it }, label = { Text("Contact Line") }, modifier = Modifier.fillMaxWidth(), singleLine = true) }
        item { OutlinedTextField(summary, { summary = it }, label = { Text("Professional Summary") }, modifier = Modifier.fillMaxWidth().height(100.dp)) }
        item { OutlinedTextField(experience, { experience = it }, label = { Text("Work Experience") }, modifier = Modifier.fillMaxWidth().height(150.dp)) }
        item { OutlinedTextField(education, { education = it }, label = { Text("Education") }, modifier = Modifier.fillMaxWidth().height(80.dp)) }
        item { OutlinedTextField(skills, { skills = it }, label = { Text("Skills") }, modifier = Modifier.fillMaxWidth().height(85.dp)) }
        item {
            ElasticButton(
                text = "Export ATS Resume as PDF",
                icon = Icons.Rounded.PictureAsPdf,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val bytes = PdfEngine.generateResumePdf(
                        ResumeRequest(fullName, roleTitle, contact, summary, experience, education, skills)
                    )
                    val file = FileExportHelper.exportFile(context, "Resume_${fullName.replace(" ", "_")}.pdf", bytes)
                    FileExportHelper.shareFile(context, file, "application/pdf")
                    Toast.makeText(context, "ATS Resume PDF exported!", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }
}
