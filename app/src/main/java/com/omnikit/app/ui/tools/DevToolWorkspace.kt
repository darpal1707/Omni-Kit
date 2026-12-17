package com.omnikit.app.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.omnikit.app.engines.DataEngine
import com.omnikit.app.engines.DevEngine
import com.omnikit.app.engines.DiffType
import com.omnikit.app.model.DroppedPayload
import com.omnikit.app.model.ToolDefinition
import com.omnikit.app.ui.components.CopyShareRow
import com.omnikit.app.ui.components.ElasticButton
import com.omnikit.app.ui.components.ElasticPill
import com.omnikit.app.util.FileExportHelper

@Composable
fun DevToolWorkspace(
    tool: ToolDefinition,
    droppedPayload: DroppedPayload?
) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf(tool.mode) }

    // Shared inputs initialized thoughtfully per mode
    var inputA by remember {
        mutableStateOf(
            droppedPayload?.textContent?.takeIf { it.isNotBlank() } ?: when (tool.mode) {
                "regex" -> "Order #1024 due 2026-12-17 or 2027-01-05 — contact hello@omnikit.app"
                "diff" -> "function greet(name) {\n  return 'Hello ' + name;\n}"
                "jwt" -> "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjM0NTY3ODkwIiwibmFtZSI6IkplbGx5S2l0IFVzZXIiLCJhZG1pbiI6dHJ1ZSwiaWF0IjoxNzAwMDAwMDAwfQ.SflKxwRJSMeKKF2QT4fwpMeJf36POk6yJV_adQssw5c"
                "sql" -> "select u.id, u.name, count(o.id) from users u left join orders o on o.user_id = u.id where u.active = 1 group by u.id order by u.name limit 20"
                "xml" -> "<omnikit><tool local=\"true\">XML Formatter</tool><privacy>100%</privacy></omnikit>"
                "css" -> ".card { border-radius: 24px; padding: 16px; background: #673AB7; color: #fff; }"
                "cron" -> "*/15 9-17 * * 1-5"
                "cidr" -> "192.168.1.42/24"
                "base" -> "255"
                "timestamp" -> (System.currentTimeMillis() / 1000L).toString()
                "url" -> "https://omnikit.app/tools?category=developer&local=true&q=regex%20tester"
                else -> "OmniKit runs 100% locally on your Android device!"
            }
        )
    }
    var inputB by remember {
        mutableStateOf(
            when (tool.mode) {
                "regex" -> """\d{4}-\d{2}-\d{2}"""
                "diff" -> "function greet(name) {\n  const msg = `Hello, ${'$'}{name}!`;\n  return msg;\n}"
                else -> ""
            }
        )
    }
    var inputC by remember { mutableStateOf("") }
    var ignoreCase by remember { mutableStateOf(false) }
    var fromRadix by remember { mutableIntStateOf(10) }
    var chmodBits by remember { mutableIntStateOf(755) }
    var generatedIds by remember { mutableStateOf((1..5).map { DevEngine.generateUuidV4() }) }
    var resultText by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val modes = listOf(
                    "regex" to "Regex",
                    "diff" to "Diff",
                    "jwt" to "JWT",
                    "base64" to "Base64",
                    "url" to "URL",
                    "html" to "HTML",
                    "hash" to "Hashes",
                    "uuid" to "UUID/NanoID",
                    "timestamp" to "Timestamp",
                    "sql" to "SQL",
                    "xml" to "XML",
                    "css" to "CSS",
                    "cron" to "Cron",
                    "base" to "Bases",
                    "chmod" to "Chmod",
                    "cidr" to "IP/CIDR",
                    "encoding" to "Bin/Morse",
                    "http" to "HTTP Codes"
                )
                items(modes) { (id, lbl) ->
                    ElasticPill(label = lbl, selected = mode == id, onClick = { mode = id; resultText = "" })
                }
            }
        }

        when (mode) {
            "regex" -> {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(DevEngine.regexPresets) { (name, pat) ->
                            ElasticPill(label = name, selected = inputB == pat, onClick = { inputB = pat })
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = inputB,
                        onValueChange = { inputB = it },
                        label = { Text("Regex Pattern") },
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
                    )
                }
                item {
                    OutlinedTextField(
                        value = inputA,
                        onValueChange = { inputA = it },
                        label = { Text("Test String") },
                        modifier = Modifier.fillMaxWidth().height(120.dp)
                    )
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ElasticPill("Ignore Case", selected = ignoreCase, onClick = { ignoreCase = !ignoreCase })
                        OutlinedTextField(
                            value = inputC,
                            onValueChange = { inputC = it },
                            label = { Text("Replace with (optional)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                }
                val matchRes = DevEngine.testRegex(inputB, inputA, ignoreCase)
                item {
                    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            matchRes.onSuccess { list ->
                                Text("${list.size} match(es) found", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                list.take(25).forEachIndexed { idx, m ->
                                    Text(
                                        "#${idx + 1}: \"${m.fullMatch}\" [${m.start}..${m.end}]" +
                                            if (m.groups.isNotEmpty()) " groups=${m.groups}" else "",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                                    )
                                }
                                if (inputC.isNotEmpty()) {
                                    val replaced = DevEngine.regexReplace(inputB, inputA, inputC, ignoreCase).getOrDefault("")
                                    Text("Replaced:", style = MaterialTheme.typography.labelLarge)
                                    Text(replaced, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                                }
                            }.onFailure {
                                Text("Pattern Error: ${it.message}", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            "diff" -> {
                item {
                    OutlinedTextField(
                        value = inputA,
                        onValueChange = { inputA = it },
                        label = { Text("Original (Left)") },
                        modifier = Modifier.fillMaxWidth().height(115.dp),
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                    )
                }
                item {
                    OutlinedTextField(
                        value = inputB,
                        onValueChange = { inputB = it },
                        label = { Text("Modified (Right)") },
                        modifier = Modifier.fillMaxWidth().height(115.dp),
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                    )
                }
                val diff = DevEngine.diffLines(inputA, inputB)
                item {
                    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Line Diff (${diff.count { it.type == DiffType.ADDED }} added, ${diff.count { it.type == DiffType.REMOVED }} removed)", style = MaterialTheme.typography.titleMedium)
                            diff.forEach { d ->
                                val bg = when (d.type) {
                                    DiffType.ADDED -> Color(0xFF2E7D32).copy(alpha = 0.18f)
                                    DiffType.REMOVED -> Color(0xFFC62828).copy(alpha = 0.18f)
                                    DiffType.SAME -> Color.Transparent
                                }
                                val prefix = when (d.type) {
                                    DiffType.ADDED -> "+ "
                                    DiffType.REMOVED -> "- "
                                    DiffType.SAME -> "  "
                                }
                                Text(
                                    text = prefix + d.text,
                                    modifier = Modifier.fillMaxWidth().background(bg, RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                                )
                            }
                        }
                    }
                }
            }

            "jwt" -> {
                item {
                    OutlinedTextField(
                        value = inputA,
                        onValueChange = { inputA = it },
                        label = { Text("JWT Token") },
                        modifier = Modifier.fillMaxWidth().height(120.dp),
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                    )
                }
                item {
                    OutlinedTextField(
                        value = inputC,
                        onValueChange = { inputC = it },
                        label = { Text("Optional HMAC Secret (verify HS256/384/512)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
                val decoded = DevEngine.decodeJwt(inputA, inputC)
                item {
                    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            decoded.onSuccess { jwt ->
                                Text("Algorithm: ${jwt.algorithm} · Expired: ${jwt.isExpired ?: "N/A"}", style = MaterialTheme.typography.titleMedium)
                                jwt.signatureValid?.let { valid ->
                                    Text(
                                        if (valid) "Signature VERIFIED" else "Signature INVALID",
                                        color = if (valid) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                                Text("HEADER", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text(jwt.headerJson, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                                Text("PAYLOAD", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                                Text(jwt.payloadJson, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                                CopyShareRow(onCopy = { FileExportHelper.copyToClipboard(context, "JWT Payload", jwt.payloadJson) })
                            }.onFailure {
                                Text("Invalid JWT: ${it.message}", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            "hash" -> {
                item {
                    OutlinedTextField(value = inputA, onValueChange = { inputA = it }, label = { Text("Input Text") }, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = inputC, onValueChange = { inputC = it }, label = { Text("Optional HMAC Key") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                }
                val hashes = DevEngine.computeHashes(inputA, inputC)
                items(hashes.entries.toList()) { (alg, digest) ->
                    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(alg, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Text(digest, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                            ElasticPill("Copy $alg", selected = false, onClick = { FileExportHelper.copyToClipboard(context, alg, digest) })
                        }
                    }
                }
            }

            "uuid" -> {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ElasticButton("UUID v4", onClick = { generatedIds = (1..6).map { DevEngine.generateUuidV4() } }, modifier = Modifier.weight(1f))
                        ElasticButton("UUID v7", tonal = true, onClick = { generatedIds = (1..6).map { DevEngine.generateUuidV7() } }, modifier = Modifier.weight(1f))
                        ElasticButton("NanoID", tonal = true, onClick = { generatedIds = (1..6).map { DevEngine.generateNanoId() } }, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            generatedIds.forEach { id ->
                                Text(id, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace))
                            }
                            CopyShareRow(onCopy = { FileExportHelper.copyToClipboard(context, "IDs", generatedIds.joinToString("\n")) })
                        }
                    }
                }
            }

            "timestamp" -> {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = inputA,
                            onValueChange = { inputA = it.filter { c -> c.isDigit() || c == '-' } },
                            label = { Text("Unix Seconds") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        ElasticButton("Now", onClick = { inputA = (System.currentTimeMillis() / 1000L).toString() })
                    }
                }
                val sec = inputA.toLongOrNull() ?: (System.currentTimeMillis() / 1000L)
                val formatted = DevEngine.formatTimestamp(sec)
                item {
                    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            formatted.forEach { (k, v) ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(k, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(v, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                                }
                            }
                        }
                    }
                }
            }

            "chmod" -> {
                val o = (chmodBits / 100) % 10
                val g = (chmodBits / 10) % 10
                val w = chmodBits % 10
                val (octStr, symStr) = DevEngine.chmodSummary(chmodBits)
                item {
                    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("chmod $octStr", style = MaterialTheme.typography.headlineMedium, fontFamily = FontFamily.Monospace)
                            Text("Symbolic: $symStr", style = MaterialTheme.typography.titleMedium, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
                item {
                    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Owner" to o, "Group" to g, "Public" to w).forEachIndexed { idx, (label, bits) ->
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(label, style = MaterialTheme.typography.titleSmall)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        listOf("R" to 4, "W" to 2, "X" to 1).forEach { (p, bit) ->
                                            Checkbox(checked = (bits and bit) != 0, onCheckedChange = {
                                                val nv = bits xor bit
                                                chmodBits = when (idx) {
                                                    0 -> nv * 100 + g * 10 + w
                                                    1 -> o * 100 + nv * 10 + w
                                                    else -> o * 100 + g * 10 + nv
                                                }
                                            })
                                            Text(p, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "cidr" -> {
                item {
                    OutlinedTextField(value = inputA, onValueChange = { inputA = it }, label = { Text("IPv4 / CIDR (e.g. 192.168.1.42/24)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                }
                val res = DevEngine.calculateSubnet(inputA)
                item {
                    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            res.onSuccess { s ->
                                listOf(
                                    "Network" to "${s.network}/${s.cidr}",
                                    "Broadcast" to s.broadcast,
                                    "Netmask" to s.netmask,
                                    "Wildcard" to s.wildcard,
                                    "Host Range" to "${s.firstHost} – ${s.lastHost}",
                                    "Usable Hosts" to s.usableHosts.toString(),
                                    "Total Addresses" to s.totalHosts.toString()
                                ).forEach { (k, v) ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(k, style = MaterialTheme.typography.labelMedium)
                                        Text(v, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                                    }
                                }
                            }.onFailure { Text(it.message ?: "Invalid CIDR", color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }

            "base" -> {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(2 to "Bin", 8 to "Oct", 10 to "Dec", 16 to "Hex").forEach { (r, l) ->
                            ElasticPill(l, selected = fromRadix == r, onClick = { fromRadix = r })
                        }
                    }
                }
                item {
                    OutlinedTextField(value = inputA, onValueChange = { inputA = it }, label = { Text("Value in Base $fromRadix") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                }
                val conv = DevEngine.convertBase(inputA, fromRadix)
                item {
                    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            conv.onSuccess { map ->
                                map.forEach { (k, v) ->
                                    Text("$k: $v", style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace))
                                }
                            }.onFailure { Text("Invalid base-$fromRadix number", color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }

            "http" -> {
                item {
                    OutlinedTextField(value = inputC, onValueChange = { inputC = it }, label = { Text("Filter HTTP status (e.g. 404, redirect)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                }
                val filtered = DevEngine.httpStatuses.filter { (code, name, desc) ->
                    inputC.isBlank() || "$code $name $desc".contains(inputC, ignoreCase = true)
                }
                items(filtered) { (code, name, desc) ->
                    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(14.dp)) {
                            Text("$code · $name", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            else -> {
                // Base64, URL, HTML, SQL, YAML, XML, CSS, Cron, Binary/Hex/Morse
                item {
                    OutlinedTextField(
                        value = inputA,
                        onValueChange = { inputA = it },
                        label = { Text("Input") },
                        modifier = Modifier.fillMaxWidth().height(130.dp),
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                    )
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        when (mode) {
                            "base64" -> {
                                ElasticButton("Encode", onClick = { resultText = DevEngine.base64Encode(inputA) }, modifier = Modifier.weight(1f))
                                ElasticButton("Decode", tonal = true, onClick = { resultText = DevEngine.base64Decode(inputA).fold({ it }, { "Error: ${it.message}" }) }, modifier = Modifier.weight(1f))
                            }
                            "url" -> {
                                ElasticButton("Encode", onClick = { resultText = DevEngine.urlEncode(inputA) }, modifier = Modifier.weight(1f))
                                ElasticButton("Decode & Parse", tonal = true, onClick = {
                                    val dec = DevEngine.urlDecode(inputA).getOrDefault(inputA)
                                    val params = DevEngine.parseQueryParams(inputA)
                                    resultText = buildString {
                                        appendLine(dec)
                                        if (params.isNotEmpty()) {
                                            appendLine("\nQuery Parameters:")
                                            params.forEach { (k, v) -> appendLine("• $k = $v") }
                                        }
                                    }.trimEnd()
                                }, modifier = Modifier.weight(1f))
                            }
                            "html" -> {
                                ElasticButton("Escape HTML", onClick = { resultText = DevEngine.htmlEncode(inputA) }, modifier = Modifier.weight(1f))
                                ElasticButton("Unescape", tonal = true, onClick = { resultText = DevEngine.htmlDecode(inputA) }, modifier = Modifier.weight(1f))
                            }
                            "sql" -> {
                                ElasticButton("Format SQL", onClick = { resultText = DevEngine.formatSql(inputA) }, modifier = Modifier.weight(1f))
                                ElasticButton("Minify SQL", tonal = true, onClick = { resultText = DevEngine.minifySql(inputA) }, modifier = Modifier.weight(1f))
                            }
                            "yaml" -> {
                                ElasticButton("Validate → JSON", onClick = { resultText = DataEngine.yamlToJson(inputA).fold({ it }, { "Error: ${it.message}" }) }, modifier = Modifier.weight(1f))
                                ElasticButton("JSON → YAML", tonal = true, onClick = { resultText = DataEngine.jsonToYaml(inputA).fold({ it }, { "Error: ${it.message}" }) }, modifier = Modifier.weight(1f))
                            }
                            "xml" -> {
                                ElasticButton("Format XML", onClick = { resultText = DevEngine.formatXml(inputA) }, modifier = Modifier.weight(1f))
                                ElasticButton("Minify XML", tonal = true, onClick = { resultText = DevEngine.minifyXml(inputA) }, modifier = Modifier.weight(1f))
                            }
                            "css" -> {
                                ElasticButton("Format CSS", onClick = { resultText = DevEngine.formatCss(inputA) }, modifier = Modifier.weight(1f))
                                ElasticButton("Minify CSS", tonal = true, onClick = { resultText = DevEngine.minifyCss(inputA) }, modifier = Modifier.weight(1f))
                            }
                            "cron" -> ElasticButton("Explain Cron Schedule", onClick = {
                                resultText = DevEngine.explainCron(inputA).fold({ it }, { "Error: ${it.message}" })
                            }, modifier = Modifier.fillMaxWidth())
                            "encoding" -> {
                                ElasticButton("Binary", onClick = { resultText = DevEngine.textToBinary(inputA) }, modifier = Modifier.weight(1f))
                                ElasticButton("Hex", tonal = true, onClick = { resultText = DevEngine.textToHex(inputA) }, modifier = Modifier.weight(1f))
                                ElasticButton("Morse", tonal = true, onClick = { resultText = DevEngine.textToMorse(inputA) }, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
                if (resultText.isNotEmpty()) {
                    item {
                        Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(resultText, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                                CopyShareRow(
                                    onCopy = { FileExportHelper.copyToClipboard(context, "Dev Output", resultText) },
                                    onShare = { FileExportHelper.shareText(context, resultText) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
