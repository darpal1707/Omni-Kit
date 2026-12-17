package com.omnikit.app.engines

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.time.LocalDate
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.roundToInt

enum class ChartExportFormat(
    val id: String,
    val label: String,
    val extension: String,
    val mimeType: String
) {
    XLSX("xlsx", "Excel (.xlsx)", "xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
    PDF("pdf", "PDF Report", "pdf", "application/pdf"),
    PNG("png", "PNG Image", "png", "image/png"),
    SVG("svg", "SVG Vector", "svg", "image/svg+xml"),
    HTML("html", "HTML Report", "html", "text/html"),
    CSV("csv", "CSV Data", "csv", "text/csv"),
    JSON("json", "JSON Snapshot", "json", "application/json")
}

enum class ChartKind(val label: String) {
    BAR("Bar Chart"),
    LINE("Line Chart")
}

data class ChartExportRequest(
    val title: String,
    val chartKind: ChartKind,
    val table: CsvTable,
    val labelCol: Int,
    val valueCol: Int,
    val includeDataSnapshot: Boolean = true
)

/**
 * 100% on-device exporter for CSV charts + input data snapshots across Excel (.xlsx),
 * PDF, PNG, SVG, standalone HTML, CSV, and JSON.
 */
object ChartExportEngine {

    fun pickDefaultColumns(table: CsvTable): Pair<Int, Int> {
        if (table.headers.isEmpty()) return 0 to 0
        val profiles = DataEngine.profileCsv(table)
        val labelIdx = profiles.indexOfFirst { it.inferredType == "Text" }.let { if (it >= 0) it else 0 }
        // Prefer a meaningful numeric column over an "id" index column if available
        val nonIdNumeric = profiles.indexOfFirst { p ->
            p.inferredType == "Number" && !p.name.equals("id", ignoreCase = true)
        }
        val valueIdx = when {
            nonIdNumeric >= 0 -> nonIdNumeric
            profiles.indexOfFirst { it.inferredType == "Number" } >= 0 ->
                profiles.indexOfFirst { it.inferredType == "Number" }
            else -> (table.headers.lastIndex).coerceAtLeast(0)
        }
        return labelIdx to valueIdx
    }

    fun export(request: ChartExportRequest, format: ChartExportFormat): ByteArray = when (format) {
        ChartExportFormat.XLSX -> exportXlsx(request)
        ChartExportFormat.PDF -> exportPdf(request)
        ChartExportFormat.PNG -> exportPng(request)
        ChartExportFormat.SVG -> exportSvg(request).toByteArray(StandardCharsets.UTF_8)
        ChartExportFormat.HTML -> exportHtml(request).toByteArray(StandardCharsets.UTF_8)
        ChartExportFormat.CSV -> DataEngine.toCsvString(request.table).toByteArray(StandardCharsets.UTF_8)
        ChartExportFormat.JSON -> exportJsonSnapshot(request).toByteArray(StandardCharsets.UTF_8)
    }

    // =========================================================================
    // 1. NATIVE EXCEL WORKBOOK (.xlsx) WITH EMBEDDED OOXML BAR / LINE CHART
    // =========================================================================
    fun exportXlsx(req: ChartExportRequest): ByteArray {
        val table = req.table
        val headers = table.headers.ifEmpty { listOf("Label", "Value") }
        val rows = table.rows
        val lastRow = (rows.size + 1).coerceAtLeast(2)

        val safeLabelCol = req.labelCol.coerceIn(0, headers.lastIndex)
        val safeValueCol = req.valueCol.coerceIn(0, headers.lastIndex)
        val labelColLetter = excelColumnName(safeLabelCol)
        val valueColLetter = excelColumnName(safeValueCol)
        val valueHeader = headers[safeValueCol]

        // Anchor the native Excel chart cleanly to the right of the input data snapshot table
        val chartFromCol = if (req.includeDataSnapshot) (headers.size + 1).coerceAtLeast(3) else 0
        val chartToCol = chartFromCol + 9

        val contentTypes = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
  <Override PartName="/xl/drawings/drawing1.xml" ContentType="application/vnd.openxmlformats-officedocument.drawing+xml"/>
  <Override PartName="/xl/charts/chart1.xml" ContentType="application/vnd.openxmlformats-officedocument.drawingml.chart+xml"/>
</Types>"""

        val rootRels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

        val workbook = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Data &amp; Chart" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""

        val workbookRels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

        val styles = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Calibri"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF673AB7"/><bgColor indexed="64"/></patternFill></fill>
  </fills>
  <borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="2">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
  </cellXfs>
</styleSheet>"""

        // Build sheet1.xml with full inline string + numeric cells for the input data snapshot
        val sheetDataXml = buildString {
            // Header row (Row 1, bold purple header style s="1")
            append("<row r=\"1\">")
            headers.forEachIndexed { colIdx, header ->
                val ref = "${excelColumnName(colIdx)}1"
                append("<c r=\"$ref\" t=\"inlineStr\" s=\"1\"><is><t>${xmlEsc(header)}</t></is></c>")
            }
            append("</row>\n")

            // Data rows (Row 2..N)
            rows.forEachIndexed { rIdx, row ->
                val excelRow = rIdx + 2
                append("<row r=\"$excelRow\">")
                headers.indices.forEach { colIdx ->
                    val ref = "${excelColumnName(colIdx)}$excelRow"
                    val raw = row.getOrElse(colIdx) { "" }.trim()
                    val num = raw.toDoubleOrNull()
                    if (num != null && raw.isNotEmpty()) {
                        append("<c r=\"$ref\"><v>$raw</v></c>")
                    } else {
                        append("<c r=\"$ref\" t=\"inlineStr\"><is><t>${xmlEsc(raw)}</t></is></c>")
                    }
                }
                append("</row>\n")
            }
        }

        val sheet1 = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheetData>
    $sheetDataXml
  </sheetData>
  <drawing r:id="rId1"/>
</worksheet>"""

        val sheet1Rels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/drawing" Target="../drawings/drawing1.xml"/>
</Relationships>"""

        val drawing1 = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<xdr:wsDr xmlns:xdr="http://schemas.openxmlformats.org/drawingml/2006/spreadsheetDrawing"
          xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main"
          xmlns:c="http://schemas.openxmlformats.org/drawingml/2006/chart"
          xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <xdr:twoCellAnchor>
    <xdr:from><xdr:col>$chartFromCol</xdr:col><xdr:colOff>0</xdr:colOff><xdr:row>1</xdr:row><xdr:rowOff>0</xdr:rowOff></xdr:from>
    <xdr:to><xdr:col>$chartToCol</xdr:col><xdr:colOff>0</xdr:colOff><xdr:row>20</xdr:row><xdr:rowOff>0</xdr:rowOff></xdr:to>
    <xdr:graphicFrame macro="">
      <xdr:nvGraphicFramePr>
        <xdr:cNvPr id="2" name="OmniKit Chart"/>
        <xdr:cNvGraphicFramePr/>
      </xdr:nvGraphicFramePr>
      <xdr:xfrm><a:off x="0" y="0"/><a:ext cx="0" cy="0"/></xdr:xfrm>
      <a:graphic>
        <a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/chart">
          <c:chart r:id="rId1"/>
        </a:graphicData>
      </a:graphic>
    </xdr:graphicFrame>
    <xdr:clientData/>
  </xdr:twoCellAnchor>
</xdr:wsDr>"""

        val drawing1Rels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/chart" Target="../charts/chart1.xml"/>
</Relationships>"""

        val catFormula = "'Data &amp; Chart'!\$$labelColLetter\$2:\$$labelColLetter\$$lastRow"
        val valFormula = "'Data &amp; Chart'!\$$valueColLetter\$2:\$$valueColLetter\$$lastRow"
        val seriesTitleFormula = "'Data &amp; Chart'!\$$valueColLetter\$1"

        val chartSeriesXml = """
          <c:ser>
            <c:idx val="0"/>
            <c:order val="0"/>
            <c:tx><c:strRef><c:f>$seriesTitleFormula</c:f></c:strRef></c:tx>
            <c:spPr>
              <a:solidFill><a:srgbClr val="673AB7"/></a:solidFill>
              <a:ln w="28575"><a:solidFill><a:srgbClr val="673AB7"/></a:solidFill></a:ln>
            </c:spPr>
            <c:cat><c:strRef><c:f>$catFormula</c:f></c:strRef></c:cat>
            <c:val><c:numRef><c:f>$valFormula</c:f></c:numRef></c:val>
          </c:ser>"""

        val plotBlock = when (req.chartKind) {
            ChartKind.BAR -> """
        <c:barChart>
          <c:barDir val="col"/>
          <c:grouping val="clustered"/>
          $chartSeriesXml
          <c:axId val="1001"/>
          <c:axId val="1002"/>
        </c:barChart>"""
            ChartKind.LINE -> """
        <c:lineChart>
          <c:grouping val="standard"/>
          $chartSeriesXml
          <c:marker val="1"/>
          <c:smooth val="1"/>
          <c:axId val="1001"/>
          <c:axId val="1002"/>
        </c:lineChart>"""
        }

        val chart1 = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<c:chartSpace xmlns:c="http://schemas.openxmlformats.org/drawingml/2006/chart"
              xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main"
              xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <c:chart>
    <c:title>
      <c:tx>
        <c:rich>
          <a:bodyPr/>
          <a:lstStyle/>
          <a:p><a:r><a:t>${xmlEsc(req.title.ifBlank { "$valueHeader (${req.chartKind.label})" })}</a:t></a:r></a:p>
        </c:rich>
      </c:tx>
      <c:overlay val="0"/>
    </c:title>
    <c:plotArea>
      <c:layout/>
      $plotBlock
      <c:catAx>
        <c:axId val="1001"/>
        <c:scaling><c:orientation val="minMax"/></c:scaling>
        <c:delete val="0"/>
        <c:axPos val="b"/>
        <c:tickLblPos val="nextTo"/>
        <c:crossAx val="1002"/>
        <c:crosses val="autoZero"/>
      </c:catAx>
      <c:valAx>
        <c:axId val="1002"/>
        <c:scaling><c:orientation val="minMax"/></c:scaling>
        <c:delete val="0"/>
        <c:axPos val="l"/>
        <c:majorGridlines/>
        <c:tickLblPos val="nextTo"/>
        <c:crossAx val="1001"/>
        <c:crosses val="autoZero"/>
      </c:valAx>
    </c:plotArea>
    <c:legend><c:legendPos val="b"/><c:overlay val="0"/></c:legend>
    <c:plotVisOnly val="1"/>
  </c:chart>
</c:chartSpace>"""

        val entries = listOf(
            "[Content_Types].xml" to contentTypes,
            "_rels/.rels" to rootRels,
            "xl/workbook.xml" to workbook,
            "xl/_rels/workbook.xml.rels" to workbookRels,
            "xl/styles.xml" to styles,
            "xl/worksheets/sheet1.xml" to sheet1,
            "xl/worksheets/_rels/sheet1.xml.rels" to sheet1Rels,
            "xl/drawings/drawing1.xml" to drawing1,
            "xl/drawings/_rels/drawing1.xml.rels" to drawing1Rels,
            "xl/charts/chart1.xml" to chart1
        )
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            entries.forEach { (path, content) ->
                zos.putNextEntry(ZipEntry(path))
                zos.write(content.toByteArray(StandardCharsets.UTF_8))
                zos.closeEntry()
            }
        }
        return baos.toByteArray()
    }

    // =========================================================================
    // 2. PDF REPORT (.pdf) — RETINA A4 BAR/LINE CHART + INPUT DATA SNAPSHOT TABLE
    // =========================================================================
    fun exportPdf(req: ChartExportRequest): ByteArray {
        val bmpW = 1190
        val bmpH = 1684 // A4 aspect ratio at 144 DPI
        val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.WHITE)
        drawReportOnCanvas(c, bmpW.toFloat(), bmpH.toFloat(), req, scale = 2f)

        val baos = ByteArrayOutputStream()
        PDDocument().use { doc ->
            val page = PDPage(PDRectangle.A4)
            doc.addPage(page)
            val img = JPEGFactory.createFromImage(doc, bmp, 0.94f)
            PDPageContentStream(doc, page).use { cs ->
                cs.drawImage(img, 0f, 0f, PDRectangle.A4.width, PDRectangle.A4.height)
            }
            doc.save(baos)
        }
        return baos.toByteArray()
    }

    // =========================================================================
    // 3. HIGH-RES PNG SNAPSHOT (.png) — CHART + DATA TABLE
    // =========================================================================
    fun exportPng(req: ChartExportRequest): ByteArray {
        val w = 1190
        val h = if (req.includeDataSnapshot) 1520 else 860
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.WHITE)
        drawReportOnCanvas(c, w.toFloat(), h.toFloat(), req, scale = 2f)
        val baos = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, baos)
        return baos.toByteArray()
    }

    private fun drawReportOnCanvas(
        c: Canvas,
        width: Float,
        height: Float,
        req: ChartExportRequest,
        scale: Float
    ) {
        val pad = 36f * scale
        val primary = Color.parseColor("#673AB7")
        val secondary = Color.parseColor("#D81B60")
        val darkText = Color.parseColor("#1D1827")
        val mutedText = Color.parseColor("#5B5368")
        val cardBg = Color.parseColor("#F4EEFD")
        val gridColor = Color.parseColor("#DDD4EC")

        // Header banner
        val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primary }
        val bannerBottom = pad + 72f * scale
        c.drawRoundRect(RectF(pad, pad, width - pad, bannerBottom), 18f * scale, 18f * scale, bannerPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = 19f * scale; isFakeBoldText = true
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(225, 255, 255, 255); textSize = 10.5f * scale
        }
        val headers = req.table.headers
        val labelName = headers.getOrElse(req.labelCol) { "Category" }
        val valueName = headers.getOrElse(req.valueCol) { "Value" }
        val title = req.title.ifBlank { "$valueName by $labelName" }
        c.drawText(title.take(48), pad + 18f * scale, pad + 32f * scale, titlePaint)
        c.drawText(
            "${req.chartKind.label} · ${req.table.rows.size} rows · Exported ${LocalDate.now()} via OmniKit",
            pad + 18f * scale,
            pad + 54f * scale,
            subPaint
        )

        // Chart card box
        val chartTop = bannerBottom + 18f * scale
        val chartH = 265f * scale
        val chartRect = RectF(pad, chartTop, width - pad, chartTop + chartH)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardBg }
        c.drawRoundRect(chartRect, 18f * scale, 18f * scale, cardPaint)

        val series = DataEngine.extractChartSeries(req.table, req.labelCol, req.valueCol).take(16)
        val plotLeft = chartRect.left + 52f * scale
        val plotRight = chartRect.right - 22f * scale
        val plotTop = chartRect.top + 28f * scale
        val plotBottom = chartRect.bottom - 38f * scale
        val plotW = (plotRight - plotLeft).coerceAtLeast(10f)
        val plotH = (plotBottom - plotTop).coerceAtLeast(10f)
        val maxVal = (series.maxOfOrNull { it.second } ?: 1.0).coerceAtLeast(1.0)

        // Horizontal Y-axis gridlines & labels
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gridColor; strokeWidth = 1f * scale }
        val axisLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mutedText; textSize = 9f * scale; textAlign = Paint.Align.RIGHT }
        for (step in 0..4) {
            val frac = step / 4f
            val y = plotBottom - frac * plotH
            c.drawLine(plotLeft, y, plotRight, y, gridPaint)
            c.drawText(formatCompact(maxVal * frac), plotLeft - 8f * scale, y + 3f * scale, axisLabelPaint)
        }

        val xLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = darkText; textSize = 8.5f * scale; textAlign = Paint.Align.CENTER }
        val valLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primary; textSize = 8.5f * scale; isFakeBoldText = true; textAlign = Paint.Align.CENTER }

        if (series.isNotEmpty()) {
            val slotW = plotW / series.size
            if (req.chartKind == ChartKind.BAR) {
                val barPaint1 = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primary }
                val barPaint2 = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = secondary }
                series.forEachIndexed { idx, (lbl, v) ->
                    val bh = ((v / maxVal) * plotH).toFloat()
                    val bx = plotLeft + idx * slotW + slotW * 0.18f
                    val bw = (slotW * 0.64f).coerceAtLeast(6f * scale)
                    val by = plotBottom - bh
                    c.drawRoundRect(RectF(bx, by, bx + bw, plotBottom), 6f * scale, 6f * scale, if (idx % 2 == 0) barPaint1 else barPaint2)
                    c.drawText(formatCompact(v), bx + bw / 2f, by - 5f * scale, valLabelPaint)
                    c.drawText(lbl.take(8), bx + bw / 2f, plotBottom + 15f * scale, xLabelPaint)
                }
            } else {
                val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = primary; strokeWidth = 3f * scale; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND
                }
                val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = secondary }
                val dotRing = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
                val path = Path()
                val pts = series.mapIndexed { idx, (_, v) ->
                    val x = plotLeft + idx * slotW + slotW / 2f
                    val y = plotBottom - ((v / maxVal) * plotH).toFloat()
                    x to y
                }
                pts.forEachIndexed { i, (x, y) -> if (i == 0) path.moveTo(x, y) else path.lineTo(x, y) }
                c.drawPath(path, linePaint)
                pts.forEachIndexed { idx, (x, y) ->
                    c.drawCircle(x, y, 5.5f * scale, dotRing)
                    c.drawCircle(x, y, 3.8f * scale, dotPaint)
                    c.drawText(formatCompact(series[idx].second), x, y - 9f * scale, valLabelPaint)
                    c.drawText(series[idx].first.take(8), x, plotBottom + 15f * scale, xLabelPaint)
                }
            }
        }

        // Input Data Snapshot Table below chart
        if (req.includeDataSnapshot && headers.isNotEmpty()) {
            var y = chartRect.bottom + 26f * scale
            val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = darkText; textSize = 13f * scale; isFakeBoldText = true }
            c.drawText("Input Data Snapshot (${req.table.rows.size} rows × ${headers.size} columns)", pad, y, sectionPaint)
            y += 16f * scale

            val colsShown = headers.take(7)
            val colW = (width - pad * 2f) / colsShown.size.coerceAtLeast(1)
            val headerRowBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primary }
            val headerCellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 9.5f * scale; isFakeBoldText = true }
            val bodyCellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = darkText; textSize = 9.5f * scale }
            val stripeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FAF7FF") }
            val rowH = 22f * scale

            c.drawRoundRect(RectF(pad, y, width - pad, y + rowH), 6f * scale, 6f * scale, headerRowBg)
            colsShown.forEachIndexed { i, h ->
                c.drawText(h.take(14), pad + i * colW + 8f * scale, y + 14.5f * scale, headerCellPaint)
            }
            y += rowH

            val maxRowsOnPage = ((height - y - 34f * scale) / rowH).toInt().coerceAtLeast(1)
            req.table.rows.take(maxRowsOnPage).forEachIndexed { rIdx, row ->
                if (rIdx % 2 == 1) {
                    c.drawRect(RectF(pad, y, width - pad, y + rowH), stripeBg)
                }
                colsShown.indices.forEach { cIdx ->
                    val cell = row.getOrElse(cIdx) { "" }
                    c.drawText(cell.take(15), pad + cIdx * colW + 8f * scale, y + 14.5f * scale, bodyCellPaint)
                }
                y += rowH
            }
            if (req.table.rows.size > maxRowsOnPage) {
                c.drawText("… and ${req.table.rows.size - maxRowsOnPage} more rows", pad, y + 14f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mutedText; textSize = 9f * scale })
            }
        }
    }

    // =========================================================================
    // 4. SCALABLE VECTOR SVG (.svg) — CHART + EMBEDDED DATA SNAPSHOT
    // =========================================================================
    fun exportSvg(req: ChartExportRequest): String {
        val series = DataEngine.extractChartSeries(req.table, req.labelCol, req.valueCol).take(20)
        val headers = req.table.headers
        val labelName = headers.getOrElse(req.labelCol) { "Category" }
        val valueName = headers.getOrElse(req.valueCol) { "Value" }
        val title = req.title.ifBlank { "$valueName by $labelName" }
        val w = 860
        val chartH = 380
        val tableRows = if (req.includeDataSnapshot) req.table.rows.take(15) else emptyList()
        val totalH = if (req.includeDataSnapshot && headers.isNotEmpty()) chartH + 80 + (tableRows.size + 1) * 28 else chartH + 24

        val plotL = 76.0; val plotR = 824.0; val plotT = 92.0; val plotB = 330.0
        val plotW = plotR - plotL; val plotH = plotB - plotT
        val maxVal = (series.maxOfOrNull { it.second } ?: 1.0).coerceAtLeast(1.0)

        return buildString {
            appendLine("""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 $w $totalH" font-family="system-ui, -apple-system, sans-serif">""")
            appendLine("""  <rect width="100%" height="100%" rx="24" fill="#FAF7FF"/>""")
            appendLine("""  <rect x="24" y="20" width="${w - 48}" height="52" rx="14" fill="#673AB7"/>""")
            appendLine("""  <text x="44" y="45" fill="#FFFFFF" font-size="18" font-weight="700">${xmlEsc(title)}</text>""")
            appendLine("""  <text x="44" y="63" fill="#EADDFF" font-size="11">${req.chartKind.label} · ${req.table.rows.size} rows · OmniKit Local Export</text>""")

            // Gridlines
            for (s in 0..4) {
                val frac = s / 4.0
                val y = plotB - frac * plotH
                appendLine("""  <line x1="$plotL" y1="%.1f" x2="$plotR" y2="%.1f" stroke="#DDD4EC" stroke-width="1"/>""".format(y, y))
                appendLine("""  <text x="${plotL - 10}" y="%.1f" text-anchor="end" fill="#5B5368" font-size="11">${formatCompact(maxVal * frac)}</text>""".format(y + 4))
            }

            if (series.isNotEmpty()) {
                val slot = plotW / series.size
                if (req.chartKind == ChartKind.BAR) {
                    series.forEachIndexed { idx, (lbl, v) ->
                        val bh = (v / maxVal) * plotH
                        val bx = plotL + idx * slot + slot * 0.16
                        val bw = (slot * 0.68).coerceAtLeast(10.0)
                        val by = plotB - bh
                        val fill = if (idx % 2 == 0) "#673AB7" else "#D81B60"
                        appendLine("""  <rect x="%.1f" y="%.1f" width="%.1f" height="%.1f" rx="8" fill="$fill"/>""".format(bx, by, bw, bh))
                        appendLine("""  <text x="%.1f" y="%.1f" text-anchor="middle" fill="#673AB7" font-size="11" font-weight="700">${formatCompact(v)}</text>""".format(bx + bw / 2, by - 6))
                        appendLine("""  <text x="%.1f" y="${plotB + 20}" text-anchor="middle" fill="#1D1827" font-size="11">${xmlEsc(lbl.take(10))}</text>""".format(bx + bw / 2))
                    }
                } else {
                    val points = series.mapIndexed { idx, (_, v) ->
                        val x = plotL + idx * slot + slot / 2.0
                        val y = plotB - (v / maxVal) * plotH
                        "%.1f,%.1f".format(x, y)
                    }.joinToString(" ")
                    appendLine("""  <polyline fill="none" stroke="#673AB7" stroke-width="3.5" stroke-linecap="round" stroke-linejoin="round" points="$points"/>""")
                    series.forEachIndexed { idx, (lbl, v) ->
                        val x = plotL + idx * slot + slot / 2.0
                        val y = plotB - (v / maxVal) * plotH
                        appendLine("""  <circle cx="%.1f" cy="%.1f" r="6" fill="#D81B60" stroke="#FFFFFF" stroke-width="2"/>""".format(x, y))
                        appendLine("""  <text x="%.1f" y="%.1f" text-anchor="middle" fill="#673AB7" font-size="11" font-weight="700">${formatCompact(v)}</text>""".format(x, y - 10))
                        appendLine("""  <text x="%.1f" y="${plotB + 20}" text-anchor="middle" fill="#1D1827" font-size="11">${xmlEsc(lbl.take(10))}</text>""".format(x))
                    }
                }
            }

            if (req.includeDataSnapshot && headers.isNotEmpty()) {
                val cols = headers.take(6)
                val colW = (w - 48.0) / cols.size
                var ty = chartH + 20
                appendLine("""  <text x="24" y="$ty" fill="#1D1827" font-size="14" font-weight="700">Input Data Snapshot</text>""")
                ty += 12
                appendLine("""  <rect x="24" y="$ty" width="${w - 48}" height="28" rx="6" fill="#673AB7"/>""")
                cols.forEachIndexed { i, h ->
                    appendLine("""  <text x="%.1f" y="${ty + 18}" fill="#FFFFFF" font-size="11" font-weight="700">${xmlEsc(h.take(18))}</text>""".format(34 + i * colW))
                }
                ty += 28
                tableRows.forEachIndexed { rIdx, row ->
                    if (rIdx % 2 == 1) {
                        appendLine("""  <rect x="24" y="$ty" width="${w - 48}" height="28" fill="#F1EBFB"/>""")
                    }
                    cols.indices.forEach { cIdx ->
                        appendLine("""  <text x="%.1f" y="${ty + 18}" fill="#1D1827" font-size="11">${xmlEsc(row.getOrElse(cIdx) { "" }.take(18))}</text>""".format(34 + cIdx * colW))
                    }
                    ty += 28
                }
            }
            append("</svg>")
        }
    }

    // =========================================================================
    // 5. STANDALONE HTML REPORT (.html) — SVG CHART + FULL RESPONSIVE TABLE
    // =========================================================================
    fun exportHtml(req: ChartExportRequest): String {
        val svgChartOnly = exportSvg(req.copy(includeDataSnapshot = false))
        val headers = req.table.headers
        val title = req.title.ifBlank { "OmniKit Chart & Data Report" }
        val tableHtml = if (req.includeDataSnapshot && headers.isNotEmpty()) {
            buildString {
                appendLine("<h2>Input Data Snapshot (${req.table.rows.size} rows)</h2>")
                appendLine("<table><thead><tr>")
                headers.forEach { append("<th>${DevEngine.htmlEncode(it)}</th>") }
                appendLine("</tr></thead><tbody>")
                req.table.rows.forEach { row ->
                    append("<tr>")
                    headers.indices.forEach { idx ->
                        append("<td>${DevEngine.htmlEncode(row.getOrElse(idx) { "" })}</td>")
                    }
                    appendLine("</tr>")
                }
                appendLine("</tbody></table>")
            }
        } else ""

        return """<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8"/>
<meta name="viewport" content="width=device-width, initial-scale=1.0"/>
<title>${DevEngine.htmlEncode(title)}</title>
<style>
  body { font-family: system-ui, -apple-system, sans-serif; background: #FAF7FF; color: #1D1827; max-width: 960px; margin: 24px auto; padding: 0 16px; }
  .card { background: #fff; border-radius: 20px; padding: 20px; box-shadow: 0 6px 24px rgba(103,58,183,.10); margin-bottom: 24px; }
  table { width: 100%; border-collapse: collapse; border-radius: 12px; overflow: hidden; }
  th { background: #673AB7; color: #fff; text-align: left; padding: 10px 12px; font-size: 13px; }
  td { padding: 9px 12px; border-bottom: 1px solid #EDE6F8; font-size: 13px; }
  tr:nth-child(even) td { background: #FAF7FF; }
  footer { color: #6B6378; font-size: 12px; margin-top: 16px; }
</style>
</head>
<body>
  <div class="card">$svgChartOnly</div>
  ${if (tableHtml.isNotEmpty()) "<div class=\"card\">$tableHtml</div>" else ""}
  <footer>Generated 100% locally on-device with OmniKit · ${LocalDate.now()}</footer>
</body>
</html>"""
    }

    // =========================================================================
    // 6. STRUCTURED JSON SNAPSHOT (.json)
    // =========================================================================
    fun exportJsonSnapshot(req: ChartExportRequest): String {
        val headers = req.table.headers
        val series = DataEngine.extractChartSeries(req.table, req.labelCol, req.valueCol)
        val root = JSONObject().apply {
            put("title", req.title.ifBlank { "OmniKit Chart Snapshot" })
            put("chartType", req.chartKind.name.lowercase())
            put("labelColumn", headers.getOrElse(req.labelCol) { "" })
            put("valueColumn", headers.getOrElse(req.valueCol) { "" })
            put("exportedAt", LocalDate.now().toString())
            put("series", JSONArray().apply {
                series.forEach { (l, v) -> put(JSONObject().put("label", l).put("value", v)) }
            })
            if (req.includeDataSnapshot) {
                put("dataSnapshot", JSONArray().apply {
                    req.table.rows.forEach { row ->
                        val obj = JSONObject()
                        headers.forEachIndexed { idx, h ->
                            val raw = row.getOrElse(idx) { "" }
                            val num = raw.toDoubleOrNull()
                            if (num != null && raw.isNotBlank()) obj.put(h, num) else obj.put(h, raw)
                        }
                        put(obj)
                    }
                })
            }
        }
        return root.toString(2)
    }

    fun excelColumnName(zeroBasedIndex: Int): String {
        var n = zeroBasedIndex + 1
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.insert(0, ('A'.code + rem).toChar())
            n = (n - 1) / 26
        }
        return sb.toString()
    }

    private fun xmlEsc(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun formatCompact(v: Double): String = when {
        v >= 1_000_000 -> "%.1fM".format(v / 1_000_000.0)
        v >= 10_000 -> "%.1fk".format(v / 1_000.0)
        v % 1.0 == 0.0 -> v.roundToInt().toString()
        else -> "%.1f".format(v)
    }
}
