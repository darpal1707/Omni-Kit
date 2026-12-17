package com.omnikit.app.engines

import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import kotlin.math.roundToInt

data class CsvTable(
    val headers: List<String>,
    val rows: List<List<String>>
)

data class ColumnProfile(
    val name: String,
    val inferredType: String,
    val nonEmptyCount: Int,
    val missingCount: Int,
    val uniqueCount: Int,
    val minVal: Double? = null,
    val maxVal: Double? = null,
    val meanVal: Double? = null
)

object DataEngine {

    fun parseCsv(raw: String, delimiter: Char = ','): CsvTable {
        val lines = raw.trim().lines().filter { it.isNotEmpty() }
        if (lines.isEmpty()) return CsvTable(emptyList(), emptyList())
        val parsed = lines.map { parseCsvLine(it, delimiter) }
        val headers = parsed.first()
        val width = headers.size
        val rows = parsed.drop(1).map { row ->
            if (row.size >= width) row.take(width)
            else row + List(width - row.size) { "" }
        }
        return CsvTable(headers, rows)
    }

    private fun parseCsvLine(line: String, delimiter: Char): List<String> {
        val cells = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        sb.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                c == delimiter && !inQuotes -> {
                    cells += sb.toString()
                    sb.clear()
                }
                else -> sb.append(c)
            }
            i++
        }
        cells += sb.toString()
        return cells
    }

    fun toCsvString(table: CsvTable, delimiter: Char = ','): String {
        fun esc(cell: String): String {
            return if (cell.contains(delimiter) || cell.contains('"') || cell.contains('\n')) {
                "\"${cell.replace("\"", "\"\"")}\""
            } else cell
        }
        return buildString {
            appendLine(table.headers.joinToString(delimiter.toString()) { esc(it) })
            table.rows.forEach { row ->
                appendLine(row.joinToString(delimiter.toString()) { esc(it) })
            }
        }.trimEnd()
    }

    fun profileCsv(table: CsvTable): List<ColumnProfile> {
        return table.headers.mapIndexed { colIdx, name ->
            val values = table.rows.map { it.getOrElse(colIdx) { "" }.trim() }
            val nonEmpty = values.filter { it.isNotEmpty() }
            val missing = values.size - nonEmpty.size
            val nums = nonEmpty.mapNotNull { it.toDoubleOrNull() }
            val isNumeric = nonEmpty.isNotEmpty() && nums.size == nonEmpty.size
            val isBool = nonEmpty.isNotEmpty() && nonEmpty.all { it.lowercase() in setOf("true", "false", "0", "1", "yes", "no") }
            val type = when {
                nonEmpty.isEmpty() -> "Empty"
                isNumeric -> "Number"
                isBool -> "Boolean"
                else -> "Text"
            }
            ColumnProfile(
                name = name,
                inferredType = type,
                nonEmptyCount = nonEmpty.size,
                missingCount = missing,
                uniqueCount = nonEmpty.distinct().size,
                minVal = if (isNumeric) nums.minOrNull() else null,
                maxVal = if (isNumeric) nums.maxOrNull() else null,
                meanVal = if (isNumeric && nums.isNotEmpty()) nums.average() else null
            )
        }
    }

    fun cleanCsv(
        table: CsvTable,
        trimCells: Boolean = true,
        dedupeRows: Boolean = true,
        dropEmptyRows: Boolean = true
    ): CsvTable {
        var rows = table.rows
        if (trimCells) rows = rows.map { r -> r.map { it.trim() } }
        if (dropEmptyRows) rows = rows.filter { r -> r.any { it.isNotBlank() } }
        if (dedupeRows) rows = rows.distinct()
        return CsvTable(table.headers.map { if (trimCells) it.trim() else it }, rows)
    }

    fun countDuplicates(table: CsvTable): Int = table.rows.size - table.rows.distinct().size

    fun splitColumn(table: CsvTable, columnIndex: Int, delimiter: String): CsvTable {
        if (columnIndex !in table.headers.indices || delimiter.isEmpty()) return table
        val baseName = table.headers[columnIndex]
        val newHeaders = table.headers.toMutableList().apply {
            removeAt(columnIndex)
            add(columnIndex, "${baseName}_1")
            add(columnIndex + 1, "${baseName}_2")
        }
        val newRows = table.rows.map { row ->
            val v = row.getOrElse(columnIndex) { "" }
            val p1 = v.substringBefore(delimiter)
            val p2 = if (v.contains(delimiter)) v.substringAfter(delimiter) else ""
            row.toMutableList().apply {
                removeAt(columnIndex)
                add(columnIndex, p1)
                add(columnIndex + 1, p2)
            }
        }
        return CsvTable(newHeaders, newRows)
    }

    fun csvToJson(csv: String): Result<String> = runCatching {
        val table = parseCsv(csv)
        val arr = JSONArray()
        for (row in table.rows) {
            val obj = JSONObject()
            table.headers.forEachIndexed { i, h ->
                val v = row.getOrElse(i) { "" }
                val num = v.toDoubleOrNull()
                when {
                    v.equals("true", true) -> obj.put(h, true)
                    v.equals("false", true) -> obj.put(h, false)
                    num != null && !v.startsWith("0") -> {
                        if (num % 1.0 == 0.0) obj.put(h, num.toLong()) else obj.put(h, num)
                    }
                    else -> obj.put(h, v)
                }
            }
            arr.put(obj)
        }
        arr.toString(2)
    }

    fun jsonToCsv(jsonStr: String): Result<String> = runCatching {
        val arr = JSONArray(jsonStr.trim())
        if (arr.length() == 0) return@runCatching ""
        val headerSet = LinkedHashSet<String>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val keys = obj.keys()
            while (keys.hasNext()) headerSet.add(keys.next())
        }
        val headers = headerSet.toList()
        val rows = (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            headers.map { k -> if (obj.isNull(k)) "" else obj.opt(k)?.toString().orEmpty() }
        }
        toCsvString(CsvTable(headers, rows))
    }

    fun csvToSql(csv: String, tableName: String = "imported_data"): String {
        val table = parseCsv(csv)
        if (table.headers.isEmpty()) return ""
        val safeTable = tableName.replace(Regex("[^A-Za-z0-9_]"), "_").ifEmpty { "data_table" }
        val cols = table.headers.map { it.replace(Regex("[^A-Za-z0-9_]"), "_").ifEmpty { "col" } }
        return buildString {
            appendLine("CREATE TABLE $safeTable (")
            appendLine(cols.joinToString(",\n") { "  $it TEXT" })
            appendLine(");\n")
            table.rows.forEach { row ->
                val vals = row.joinToString(", ") { cell ->
                    val num = cell.toDoubleOrNull()
                    if (num != null && cell.isNotBlank()) cell else "'${cell.replace("'", "''")}'"
                }
                appendLine("INSERT INTO $safeTable (${cols.joinToString(", ")}) VALUES ($vals);")
            }
        }.trimEnd()
    }

    fun formatJson(raw: String, indent: Int = 2): Result<String> = runCatching {
        val parsed = JSONTokener(raw.trim()).nextValue()
        when (parsed) {
            is JSONObject -> parsed.toString(indent)
            is JSONArray -> parsed.toString(indent)
            else -> throw IllegalArgumentException("Input is not a JSON object or array")
        }
    }

    fun minifyJson(raw: String): Result<String> = runCatching {
        val parsed = JSONTokener(raw.trim()).nextValue()
        when (parsed) {
            is JSONObject -> parsed.toString()
            is JSONArray -> parsed.toString()
            else -> throw IllegalArgumentException("Input is not a JSON object or array")
        }
    }

    fun flattenJson(raw: String): Result<Map<String, String>> = runCatching {
        val out = linkedMapOf<String, String>()
        fun walk(prefix: String, value: Any?) {
            when (value) {
                is JSONObject -> {
                    val keys = value.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val next = if (prefix.isEmpty()) k else "$prefix.$k"
                        walk(next, value.opt(k))
                    }
                }
                is JSONArray -> {
                    for (i in 0 until value.length()) {
                        walk("$prefix[$i]", value.opt(i))
                    }
                }
                else -> out[prefix] = value?.toString() ?: "null"
            }
        }
        walk("", JSONTokener(raw.trim()).nextValue())
        out
    }

    fun jsonToYaml(raw: String): Result<String> = runCatching {
        val parsed = JSONTokener(raw.trim()).nextValue()
        buildString { writeYaml(this, parsed, 0) }.trimEnd()
    }

    private fun writeYaml(sb: StringBuilder, value: Any?, indent: Int) {
        val pad = "  ".repeat(indent)
        when (value) {
            is JSONObject -> {
                val keys = value.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = value.opt(k)
                    if (v is JSONObject || v is JSONArray) {
                        sb.append("$pad$k:\n")
                        writeYaml(sb, v, indent + 1)
                    } else {
                        sb.append("$pad$k: ${formatYamlScalar(v)}\n")
                    }
                }
            }
            is JSONArray -> {
                for (i in 0 until value.length()) {
                    val v = value.opt(i)
                    if (v is JSONObject || v is JSONArray) {
                        sb.append("$pad-\n")
                        writeYaml(sb, v, indent + 1)
                    } else {
                        sb.append("$pad- ${formatYamlScalar(v)}\n")
                    }
                }
            }
            else -> sb.append("$pad${formatYamlScalar(value)}\n")
        }
    }

    private fun formatYamlScalar(v: Any?): String = when (v) {
        null, JSONObject.NULL -> "null"
        is Boolean, is Number -> v.toString()
        else -> {
            val s = v.toString()
            if (s.contains(':') || s.contains('#') || s.contains('\n') || s.isEmpty()) "\"${s.replace("\"", "\\\"")}\"" else s
        }
    }

    fun yamlToJson(yaml: String): Result<String> = runCatching {
        val root = JSONObject()
        val stack = mutableListOf(Pair(-1, root))
        for (rawLine in yaml.lines()) {
            val line = rawLine.substringBefore(" #").trimEnd()
            if (line.isBlank() || line.trimStart().startsWith("#")) continue
            val indent = line.indexOfFirst { !it.isWhitespace() }.coerceAtLeast(0)
            val content = line.trim()
            while (stack.size > 1 && stack.last().first >= indent) {
                stack.removeAt(stack.lastIndex)
            }
            val current = stack.last().second
            if (content.contains(':')) {
                val key = content.substringBefore(':').trim().trim('"', '\'')
                val valStr = content.substringAfter(':').trim()
                if (valStr.isEmpty()) {
                    val child = JSONObject()
                    current.put(key, child)
                    stack.add(indent to child)
                } else {
                    current.put(key, parseScalar(valStr))
                }
            }
        }
        root.toString(2)
    }

    private fun parseScalar(s: String): Any {
        val unquoted = s.trim('"', '\'')
        return when {
            s.equals("true", true) -> true
            s.equals("false", true) -> false
            s.equals("null", true) -> JSONObject.NULL
            s.toLongOrNull() != null -> s.toLong()
            s.toDoubleOrNull() != null -> s.toDouble()
            else -> unquoted
        }
    }

    fun jsonToXml(raw: String, rootTag: String = "root"): Result<String> = runCatching {
        val parsed = JSONTokener(raw.trim()).nextValue()
        val body = buildXmlNode(rootTag, parsed, 0)
        "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n$body".trimEnd()
    }

    private fun buildXmlNode(tag: String, value: Any?, indent: Int): String {
        val pad = "  ".repeat(indent)
        val safeTag = tag.replace(Regex("[^A-Za-z0-9_-]"), "_").ifEmpty { "item" }
        return when (value) {
            is JSONObject -> buildString {
                append("$pad<$safeTag>\n")
                val keys = value.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    append(buildXmlNode(k, value.opt(k), indent + 1))
                }
                append("$pad</$safeTag>\n")
            }
            is JSONArray -> buildString {
                for (i in 0 until value.length()) {
                    append(buildXmlNode(safeTag, value.opt(i), indent))
                }
            }
            else -> "$pad<$safeTag>${DevEngine.htmlEncode(value?.toString() ?: "")}</$safeTag>\n"
        }
    }

    fun extractChartSeries(table: CsvTable, labelCol: Int, valueCol: Int): List<Pair<String, Double>> {
        if (labelCol !in table.headers.indices || valueCol !in table.headers.indices) return emptyList()
        return table.rows.mapNotNull { row ->
            val label = row.getOrElse(labelCol) { "" }.ifBlank { "?" }
            val v = row.getOrElse(valueCol) { "" }.toDoubleOrNull() ?: return@mapNotNull null
            label to (v * 100.0).roundToInt() / 100.0
        }.take(24)
    }
}
