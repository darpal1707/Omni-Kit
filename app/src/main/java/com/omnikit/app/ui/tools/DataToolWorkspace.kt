package com.omnikit.app.ui.tools

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.omnikit.app.engines.ChartExportEngine
import com.omnikit.app.engines.ChartExportFormat
import com.omnikit.app.engines.ChartExportRequest
import com.omnikit.app.engines.ChartKind
import com.omnikit.app.engines.DataEngine
import com.omnikit.app.model.DroppedPayload
import com.omnikit.app.model.ToolDefinition
import com.omnikit.app.ui.components.CopyShareRow
import com.omnikit.app.ui.components.ElasticButton
import com.omnikit.app.ui.components.ElasticPill
import com.omnikit.app.ui.components.ElasticSquashSwitch
import com.omnikit.app.ui.components.MetricPill
import com.omnikit.app.ui.components.MorphButtonState
import com.omnikit.app.ui.components.MorphingProgressButton
import com.omnikit.app.ui.components.TapPillGlideSegmentBar
import com.omnikit.app.util.FileExportHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DataToolWorkspace(
    tool: ToolDefinition,
    droppedPayload: DroppedPayload?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isJsonDefault = tool.mode.startsWith("json") || tool.mode == "yaml_json" || tool.mode == "xml_json"
    var activeTab by remember { mutableStateOf(tool.mode) }

    val defaultCsv = """id,city,revenue,orders
1,Paris,4200,32
2,Oslo,3100,21
3,Rome,5400,45
4,Tokyo,7800,64
5,Austin,4950,39"""

    val defaultJson = """{
  "app": "OmniKit",
  "local": true,
  "version": 1,
  "features": ["Images", "PDF", "Data", "Developer"]
}"""

    var inputText by remember {
        mutableStateOf(
            droppedPayload?.textContent?.takeIf { it.isNotBlank() }
                ?: if (isJsonDefault) defaultJson else defaultCsv
        )
    }
    var outputText by remember { mutableStateOf("") }
    var chartKind by remember { mutableStateOf(ChartKind.BAR) }
    var splitDelim by remember { mutableStateOf(" ") }
    var splitColIdx by remember { mutableIntStateOf(1) }

    // Chart & Data Snapshot Export state
    val csvTable = remember(inputText) { DataEngine.parseCsv(inputText) }
    val profiles = remember(csvTable) { DataEngine.profileCsv(csvTable) }
    val duplicates = remember(csvTable) { DataEngine.countDuplicates(csvTable) }
    val defaultCols = remember(csvTable.headers) { ChartExportEngine.pickDefaultColumns(csvTable) }

    var labelCol by remember { mutableIntStateOf(defaultCols.first) }
    var valueCol by remember { mutableIntStateOf(defaultCols.second) }
    var chartTitle by remember { mutableStateOf("") }
    var exportFormat by remember { mutableStateOf(ChartExportFormat.XLSX) }
    var includeDataSnapshot by remember { mutableStateOf(true) }
    var exportState by remember { mutableStateOf(MorphButtonState.IDLE) }
    var exportProgress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(csvTable.headers) {
        if (labelCol !in csvTable.headers.indices || valueCol !in csvTable.headers.indices) {
            labelCol = defaultCols.first
            valueCol = defaultCols.second
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val tabs = listOf(
                    "csv_studio" to "CSV Table",
                    "csv_charts" to "Charts & Export",
                    "csv_analyzer" to "Profiler",
                    "csv_cleaner" to "Clean / Dedupe",
                    "csv_to_json" to "CSV→JSON",
                    "json_studio" to "JSON Studio",
                    "json_to_csv" to "JSON→CSV",
                    "json_flatten" to "Flatten",
                    "yaml_json" to "YAML⇄JSON",
                    "xml_json" to "JSON→XML",
                    "csv_to_sql" to "CSV→SQL"
                )
                items(tabs) { (id, label) ->
                    ElasticPill(label = label, selected = activeTab == id, onClick = { activeTab = id })
                }
            }
        }

        item {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                label = { Text("Input Data (CSV / JSON / YAML)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(155.dp),
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
            )
        }

        // CSV Studio / Profiler / Missing / Dedupe / Charts + Multi-Format Export
        if (activeTab.startsWith("csv") && activeTab != "csv_to_json" && activeTab != "csv_to_sql") {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    MetricPill("Rows", "${csvTable.rows.size}", Modifier.weight(1f))
                    MetricPill("Columns", "${csvTable.headers.size}", Modifier.weight(1f))
                    MetricPill("Duplicates", "$duplicates", Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                }
            }

            if (activeTab == "csv_cleaner" || activeTab == "csv_dedupe" || activeTab == "csv_split_col") {
                item {
                    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("CSV Cleaning & Transform", style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ElasticButton(
                                    text = "Clean & Dedupe",
                                    onClick = {
                                        val cleaned = DataEngine.cleanCsv(csvTable)
                                        outputText = DataEngine.toCsvString(cleaned)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                ElasticButton(
                                    text = "Split Col #${splitColIdx + 1}",
                                    tonal = true,
                                    onClick = {
                                        val split = DataEngine.splitColumn(csvTable, splitColIdx, splitDelim)
                                        outputText = DataEngine.toCsvString(split)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            OutlinedTextField(
                                value = splitDelim,
                                onValueChange = { splitDelim = it },
                                label = { Text("Column split delimiter") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                        }
                    }
                }
            }

            if (activeTab == "csv_charts" || activeTab == "csv_studio") {
                val safeLabelCol = labelCol.coerceIn(0, (csvTable.headers.lastIndex).coerceAtLeast(0))
                val safeValueCol = valueCol.coerceIn(0, (csvTable.headers.lastIndex).coerceAtLeast(0))
                val series = DataEngine.extractChartSeries(csvTable, safeLabelCol, safeValueCol)
                val labelHeader = csvTable.headers.getOrElse(safeLabelCol) { "Label" }
                val valueHeader = csvTable.headers.getOrElse(safeValueCol) { "Value" }

                item {
                    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Tap Pill Glide Bar/Line Chart Selector
                            TapPillGlideSegmentBar(
                                options = ChartKind.entries.map { it.label },
                                selectedIndex = ChartKind.entries.indexOf(chartKind),
                                onSelect = { chartKind = ChartKind.entries[it] }
                            )

                            // X-Axis Label & Y-Axis Value Column Pickers
                            if (csvTable.headers.size > 1) {
                                Text("Label (X-Axis): $labelHeader", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    itemsIndexed(csvTable.headers) { idx, h ->
                                        ElasticPill(h, selected = safeLabelCol == idx, onClick = { labelCol = idx })
                                    }
                                }
                                Text("Value (Y-Axis): $valueHeader", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    itemsIndexed(csvTable.headers) { idx, h ->
                                        ElasticPill(h, selected = safeValueCol == idx, onClick = { valueCol = idx })
                                    }
                                }
                            }

                            // Live Native Canvas Bar / Line Chart
                            val primary = MaterialTheme.colorScheme.primary
                            val secondary = MaterialTheme.colorScheme.secondary
                            if (series.isNotEmpty()) {
                                val maxVal = (series.maxOfOrNull { it.second } ?: 1.0).coerceAtLeast(1.0)
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(195.dp)
                                        .padding(top = 6.dp)
                                ) {
                                    val count = series.size
                                    val slotW = size.width / count.coerceAtLeast(1)
                                    if (chartKind == ChartKind.BAR) {
                                        series.forEachIndexed { i, (_, v) ->
                                            val h = ((v / maxVal) * (size.height - 16f)).toFloat()
                                            drawRoundRect(
                                                color = if (i % 2 == 0) primary else secondary,
                                                topLeft = Offset(i * slotW + slotW * 0.16f, size.height - h),
                                                size = Size(slotW * 0.68f, h),
                                                cornerRadius = CornerRadius(12f, 12f)
                                            )
                                        }
                                    } else {
                                        val path = Path()
                                        series.forEachIndexed { i, (_, v) ->
                                            val x = i * slotW + slotW / 2f
                                            val y = size.height - ((v / maxVal) * (size.height - 24f)).toFloat() - 8f
                                            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                            drawCircle(secondary, radius = 8f, center = Offset(x, y))
                                        }
                                        drawPath(path, color = primary, style = Stroke(width = 6f, cap = StrokeCap.Round))
                                    }
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    series.take(5).forEach { (lbl, v) ->
                                        Text("${lbl.take(7)}: ${v.toInt()}", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            } else {
                                Text("Select a numeric Y-axis column to plot charts.", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                // Multi-Format Export Card (Excel .xlsx with native chart, PDF, PNG, SVG, HTML, CSV, JSON)
                item {
                    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Export Chart & Data Snapshot", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Save or share your ${chartKind.label.lowercase()} alongside a formatted snapshot of the input CSV table.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedTextField(
                                value = chartTitle,
                                onValueChange = { chartTitle = it },
                                label = { Text("Report / Chart Title (optional)") },
                                placeholder = { Text("$valueHeader by $labelHeader") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(ChartExportFormat.entries) { fmt ->
                                    ElasticPill(
                                        label = fmt.label,
                                        selected = exportFormat == fmt,
                                        onClick = { exportFormat = fmt }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text("Include input data snapshot", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Bundles the full CSV table with your ${chartKind.label.lowercase()}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                ElasticSquashSwitch(
                                    checked = includeDataSnapshot,
                                    onCheckedChange = { includeDataSnapshot = it }
                                )
                            }

                            MorphingProgressButton(
                                text = "Export & Share ${exportFormat.label}",
                                icon = Icons.Rounded.IosShare,
                                state = exportState,
                                progress = exportProgress,
                                enabled = csvTable.headers.isNotEmpty(),
                                onClick = {
                                    scope.launch {
                                        exportState = MorphButtonState.RUNNING
                                        exportProgress = 0.3f
                                        val req = ChartExportRequest(
                                            title = chartTitle.ifBlank { "$valueHeader by $labelHeader" },
                                            chartKind = chartKind,
                                            table = csvTable,
                                            labelCol = safeLabelCol,
                                            valueCol = safeValueCol,
                                            includeDataSnapshot = includeDataSnapshot
                                        )
                                        val res = withContext(Dispatchers.IO) {
                                            runCatching { ChartExportEngine.export(req, exportFormat) }
                                        }
                                        exportProgress = 0.9f
                                        res.onSuccess { bytes ->
                                            val slug = req.title.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifEmpty { "chart" }
                                            val fileName = "omnikit_${slug}.${exportFormat.extension}"
                                            val file = FileExportHelper.exportFile(context, fileName, bytes)
                                            exportProgress = 1f
                                            exportState = MorphButtonState.DONE
                                            FileExportHelper.shareFile(context, file, exportFormat.mimeType)
                                            Toast.makeText(context, "Exported $fileName (${FileExportHelper.formatBytes(bytes.size.toLong())})", Toast.LENGTH_SHORT).show()
                                        }.onFailure { err ->
                                            exportState = MorphButtonState.IDLE
                                            Toast.makeText(context, "Export failed: ${err.message}", Toast.LENGTH_LONG).show()
                                        }
                                        delay(750)
                                        exportState = MorphButtonState.IDLE
                                        exportProgress = 0f
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Column Profiler Cards
            if (activeTab == "csv_analyzer" || activeTab == "csv_missing") {
                items(profiles) { col ->
                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(col.name, style = MaterialTheme.typography.titleMedium)
                                Text(col.inferredType, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            Text(
                                "Non-empty: ${col.nonEmptyCount} · Missing: ${col.missingCount} · Unique: ${col.uniqueCount}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (col.meanVal != null) {
                                Text(
                                    "Min: %.2f · Mean: %.2f · Max: %.2f".format(col.minVal, col.meanVal, col.maxVal),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }

            // Interactive Table Preview
            if (csvTable.headers.isNotEmpty()) {
                item {
                    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                csvTable.headers.forEach { h ->
                                    Text(h, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(96.dp))
                                }
                            }
                            csvTable.rows.take(15).forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    row.forEach { cell ->
                                        Text(cell, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(96.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // JSON / YAML / XML / SQL Conversions
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    when (activeTab) {
                        "json_studio" -> {
                            ElasticButton("Format JSON", onClick = {
                                outputText = DataEngine.formatJson(inputText).fold({ it }, { "Error: ${it.message}" })
                            }, modifier = Modifier.weight(1f))
                            ElasticButton("Minify", tonal = true, onClick = {
                                outputText = DataEngine.minifyJson(inputText).fold({ it }, { "Error: ${it.message}" })
                            }, modifier = Modifier.weight(1f))
                        }
                        "csv_to_json" -> ElasticButton("Convert CSV → JSON", onClick = {
                            outputText = DataEngine.csvToJson(inputText).fold({ it }, { "Error: ${it.message}" })
                        }, modifier = Modifier.fillMaxWidth())
                        "json_to_csv" -> ElasticButton("Convert JSON → CSV", onClick = {
                            outputText = DataEngine.jsonToCsv(inputText).fold({ it }, { "Error: ${it.message}" })
                        }, modifier = Modifier.fillMaxWidth())
                        "json_flatten" -> ElasticButton("Flatten JSON Keys", onClick = {
                            outputText = DataEngine.flattenJson(inputText).fold(
                                { map -> map.entries.joinToString("\n") { "${it.key} = ${it.value}" } },
                                { "Error: ${it.message}" }
                            )
                        }, modifier = Modifier.fillMaxWidth())
                        "yaml_json" -> {
                            ElasticButton("JSON → YAML", onClick = {
                                outputText = DataEngine.jsonToYaml(inputText).fold({ it }, { "Error: ${it.message}" })
                            }, modifier = Modifier.weight(1f))
                            ElasticButton("YAML → JSON", tonal = true, onClick = {
                                outputText = DataEngine.yamlToJson(inputText).fold({ it }, { "Error: ${it.message}" })
                            }, modifier = Modifier.weight(1f))
                        }
                        "xml_json" -> ElasticButton("Convert JSON → XML", onClick = {
                            outputText = DataEngine.jsonToXml(inputText).fold({ it }, { "Error: ${it.message}" })
                        }, modifier = Modifier.fillMaxWidth())
                        "csv_to_sql" -> ElasticButton("Generate SQL Table & Inserts", onClick = {
                            outputText = DataEngine.csvToSql(inputText)
                        }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }

        if (outputText.isNotEmpty()) {
            item {
                Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Output", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = outputText.take(4000),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                        )
                        CopyShareRow(
                            onCopy = { FileExportHelper.copyToClipboard(context, "Data Output", outputText) },
                            onShare = { FileExportHelper.shareText(context, outputText) }
                        )
                    }
                }
            }
        }
    }
}
