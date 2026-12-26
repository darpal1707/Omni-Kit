package com.omnikit.app.engines

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDDocumentInformation
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationFileAttachment
import com.tom_roush.pdfbox.rendering.PDFRenderer
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.StringReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipInputStream
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class PdfMetadataInfo(
    val title: String = "",
    val author: String = "",
    val subject: String = "",
    val keywords: String = "",
    val creator: String = "",
    val producer: String = ""
)

data class PdfPageDimensionInfo(
    val pageNumber: Int,
    val widthPt: Float,
    val heightPt: Float,
    val paperName: String,
    val orientation: String,
    val rotationDeg: Int,
    val mediaBox: String,
    val cropBox: String
)

data class PdfFontInfo(
    val name: String,
    val subtype: String,
    val embedded: Boolean,
    val pages: List<Int>
)

data class PdfSizeBreakdown(
    val totalFileBytes: Long,
    val pageCount: Int,
    val imageCount: Int,
    val imageBytes: Long,
    val fontCount: Int,
    val fontBytes: Long,
    val contentStreamBytes: Long,
    val attachmentCount: Int,
    val attachmentBytes: Long,
    val perPageBytes: List<Pair<Int, Long>>
)

data class PdfStructureReport(
    val version: String,
    val pageCount: Int,
    val encrypted: Boolean,
    val keyLengthBits: Int,
    val tagged: Boolean,
    val fastWebView: Boolean,
    val acroFormFields: Int,
    val annotationCounts: Map<String, Int>,
    val colorSpaces: Map<String, Int>,
    val fonts: List<PdfFontInfo>,
    val attachmentNames: List<String>,
    val pageDimensions: List<PdfPageDimensionInfo>
)

data class PdfWordCountReport(
    val totalWords: Int,
    val totalChars: Int,
    val totalCharsNoSpaces: Int,
    val estimatedMinutes: Int,
    val perPageWords: List<Pair<Int, Int>>
)

data class PdfComparePageResult(
    val pageNumber: Int,
    val diffPercent: Float,
    val bitmapA: Bitmap,
    val bitmapB: Bitmap
)

sealed class DocBlock {
    data class Title(val text: String) : DocBlock()
    data class Heading(val level: Int, val text: String) : DocBlock()
    data class Paragraph(val text: String, val bold: Boolean = false, val italic: Boolean = false) : DocBlock()
    data class Bullet(val text: String, val prefix: String = "-") : DocBlock()
    data class Code(val lines: List<String>) : DocBlock()
    data class Equation(val text: String) : DocBlock()
    data class Quote(val text: String) : DocBlock()
    data class Table(val headers: List<String>, val rows: List<List<String>>) : DocBlock()
    object Rule : DocBlock()
}

object PdfExtendedEngine {

    // ==================== IO Helper ====================
    fun readUriBytes(context: Context, uri: Uri): ByteArray =
        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Unable to read selected file")

    // ==================== Paper Size Detection & Helpers ====================
    fun detectPaperName(widthPt: Float, heightPt: Float): String {
        val w = min(widthPt, heightPt)
        val h = max(widthPt, heightPt)
        fun near(a: Float, b: Float) = abs(a - b) <= 10f
        return when {
            near(w, 595.28f) && near(h, 841.89f) -> "A4"
            near(w, 612f) && near(h, 792f) -> "Letter"
            near(w, 612f) && near(h, 1008f) -> "Legal"
            near(w, 841.89f) && near(h, 1190.55f) -> "A3"
            near(w, 419.53f) && near(h, 595.28f) -> "A5"
            near(w, 720f) && near(h, 540f) || near(w, 540f) && near(h, 960f) -> "Slide 16:9"
            else -> "Custom (%.0f×%.0f pt)".format(widthPt, heightPt)
        }
    }

    fun paperRect(name: String): PDRectangle = when (name.uppercase()) {
        "LETTER" -> PDRectangle.LETTER
        "LEGAL" -> PDRectangle.LEGAL
        "A3" -> PDRectangle.A3
        "A5" -> PDRectangle.A5
        else -> PDRectangle.A4
    }

    // ==================== Page Ordering, Reverse, Odd/Even, Interleave ====================
    fun reorderPages(pdfBytes: ByteArray, newOrderOneBased: List<Int>): ByteArray {
        PDDocument.load(pdfBytes).use { src ->
            PDDocument().use { dst ->
                newOrderOneBased.forEach { p ->
                    val idx = p - 1
                    if (idx in 0 until src.numberOfPages) {
                        dst.importPage(src.getPage(idx))
                    }
                }
                return ByteArrayOutputStream().apply { dst.save(this) }.toByteArray()
            }
        }
    }

    fun reversePages(pdfBytes: ByteArray): ByteArray {
        PDDocument.load(pdfBytes).use { src ->
            val order = (src.numberOfPages downTo 1).toList()
            PDDocument().use { dst ->
                order.forEach { dst.importPage(src.getPage(it - 1)) }
                return ByteArrayOutputStream().apply { dst.save(this) }.toByteArray()
            }
        }
    }

    fun extractOddOrEvenPages(pdfBytes: ByteArray, keepOdd: Boolean): ByteArray {
        PDDocument.load(pdfBytes).use { src ->
            PDDocument().use { dst ->
                for (i in 0 until src.numberOfPages) {
                    val pageNum = i + 1
                    if ((keepOdd && pageNum % 2 == 1) || (!keepOdd && pageNum % 2 == 0)) {
                        dst.importPage(src.getPage(i))
                    }
                }
                if (dst.numberOfPages == 0) {
                    throw IllegalArgumentException(if (keepOdd) "No odd pages found" else "No even pages found")
                }
                return ByteArrayOutputStream().apply { dst.save(this) }.toByteArray()
            }
        }
    }

    fun interleaveFrontAndBack(frontBytes: ByteArray, backBytes: ByteArray, reverseBack: Boolean): ByteArray {
        PDDocument.load(frontBytes).use { front ->
            PDDocument.load(backBytes).use { back ->
                PDDocument().use { dst ->
                    val backIndices = if (reverseBack) {
                        (back.numberOfPages - 1 downTo 0).toList()
                    } else {
                        (0 until back.numberOfPages).toList()
                    }
                    val total = max(front.numberOfPages, backIndices.size)
                    for (i in 0 until total) {
                        if (i < front.numberOfPages) dst.importPage(front.getPage(i))
                        if (i < backIndices.size) dst.importPage(back.getPage(backIndices[i]))
                    }
                    return ByteArrayOutputStream().apply { dst.save(this) }.toByteArray()
                }
            }
        }
    }

    // ==================== N-up, Booklet, Resize, Crop, Margins ====================
    fun computeBookletImpositionPairs(pageCount: Int): List<Pair<Int?, Int?>> {
        if (pageCount <= 0) return emptyList()
        val padded = ((pageCount + 3) / 4) * 4
        val pairs = mutableListOf<Pair<Int?, Int?>>()
        var low = 1
        var high = padded
        var front = true
        while (low < high) {
            val left = if (front) high else low
            val right = if (front) low else high
            pairs += (left.takeIf { it <= pageCount } to right.takeIf { it <= pageCount })
            low++
            high--
            front = !front
        }
        return pairs
    }

    fun buildNupPdf(pdfBytes: ByteArray, pagesPerSheet: Int, sheetPaper: String = "A4"): ByteArray {
        val (cols, rows) = when (pagesPerSheet) {
            2 -> 2 to 1
            4 -> 2 to 2
            6 -> 3 to 2
            9 -> 3 to 3
            16 -> 4 to 4
            else -> 2 to 2
        }
        val baseRect = paperRect(sheetPaper)
        val sheetRect = if (pagesPerSheet == 2 || pagesPerSheet == 6) {
            PDRectangle(baseRect.height, baseRect.width) // Landscape for 2-up / 6-up
        } else {
            baseRect
        }
        val margin = 20f
        val gap = 10f
        val cellW = (sheetRect.width - margin * 2 - gap * (cols - 1)) / cols
        val cellH = (sheetRect.height - margin * 2 - gap * (rows - 1)) / rows

        PDDocument.load(pdfBytes).use { src ->
            val renderer = PDFRenderer(src)
            PDDocument().use { dst ->
                val dpi = if (pagesPerSheet >= 9) 110f else 150f
                val total = src.numberOfPages
                var idx = 0
                while (idx < total) {
                    val outPage = PDPage(sheetRect)
                    dst.addPage(outPage)
                    PDPageContentStream(dst, outPage).use { cs ->
                        for (slot in 0 until (cols * rows)) {
                            if (idx >= total) break
                            val bmp = renderer.renderImageWithDPI(idx, dpi)
                            val img = JPEGFactory.createFromImage(dst, bmp, 0.85f)
                            val col = slot % cols
                            val row = slot / cols
                            val slotX = margin + col * (cellW + gap)
                            val slotY = sheetRect.height - margin - (row + 1) * cellH - row * gap
                            val scale = min(cellW / bmp.width.toFloat(), cellH / bmp.height.toFloat())
                            val drawW = bmp.width * scale
                            val drawH = bmp.height * scale
                            cs.drawImage(img, slotX + (cellW - drawW) / 2f, slotY + (cellH - drawH) / 2f, drawW, drawH)
                            idx++
                        }
                    }
                }
                return ByteArrayOutputStream().apply { dst.save(this) }.toByteArray()
            }
        }
    }

    fun buildBookletPdf(pdfBytes: ByteArray, sheetPaper: String = "A4"): ByteArray {
        val base = paperRect(sheetPaper)
        val landscape = PDRectangle(base.height, base.width)
        val margin = 16f
        val halfW = (landscape.width - margin * 2) / 2f
        val availH = landscape.height - margin * 2

        PDDocument.load(pdfBytes).use { src ->
            val renderer = PDFRenderer(src)
            val pairs = computeBookletImpositionPairs(src.numberOfPages)
            PDDocument().use { dst ->
                pairs.forEach { (leftP, rightP) ->
                    val page = PDPage(landscape)
                    dst.addPage(page)
                    PDPageContentStream(dst, page).use { cs ->
                        listOf(leftP to margin, rightP to (margin + halfW)).forEach { (pNum, startX) ->
                            if (pNum != null) {
                                val bmp = renderer.renderImageWithDPI(pNum - 1, 140f)
                                val img = JPEGFactory.createFromImage(dst, bmp, 0.86f)
                                val sc = min(halfW / bmp.width.toFloat(), availH / bmp.height.toFloat())
                                val dw = bmp.width * sc
                                val dh = bmp.height * sc
                                cs.drawImage(img, startX + (halfW - dw) / 2f, margin + (availH - dh) / 2f, dw, dh)
                            }
                        }
                    }
                }
                return ByteArrayOutputStream().apply { dst.save(this) }.toByteArray()
            }
        }
    }

    fun cropPdfPages(
        pdfBytes: ByteArray,
        topPt: Float,
        rightPt: Float,
        bottomPt: Float,
        leftPt: Float,
        autoTrimWhitespace: Boolean = false
    ): ByteArray {
        PDDocument.load(pdfBytes).use { doc ->
            val renderer = if (autoTrimWhitespace) PDFRenderer(doc) else null
            for (i in 0 until doc.numberOfPages) {
                val page = doc.getPage(i)
                val mb = page.mediaBox
                val newBox = if (autoTrimWhitespace && renderer != null) {
                    val bmp = renderer.renderImageWithDPI(i, 72f)
                    val trim = detectContentBoundsNormalized(bmp)
                    val x0 = mb.lowerLeftX + trim.left * mb.width
                    val x1 = mb.lowerLeftX + trim.right * mb.width
                    val y1 = mb.upperRightY - trim.top * mb.height
                    val y0 = mb.upperRightY - trim.bottom * mb.height
                    PDRectangle(x0, y0, (x1 - x0).coerceAtLeast(36f), (y1 - y0).coerceAtLeast(36f))
                } else {
                    val x0 = (mb.lowerLeftX + leftPt).coerceAtMost(mb.upperRightX - 36f)
                    val y0 = (mb.lowerLeftY + bottomPt).coerceAtMost(mb.upperRightY - 36f)
                    val w = (mb.width - leftPt - rightPt).coerceAtLeast(36f)
                    val h = (mb.height - topPt - bottomPt).coerceAtLeast(36f)
                    PDRectangle(x0, y0, w, h)
                }
                page.cropBox = newBox
                page.mediaBox = newBox
            }
            return ByteArrayOutputStream().apply { doc.save(this) }.toByteArray()
        }
    }

    fun detectContentBoundsNormalized(bmp: Bitmap, padFraction: Float = 0.02f): RectF {
        val w = bmp.width
        val h = bmp.height
        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)
        var minX = w; var minY = h; var maxX = 0; var maxY = 0
        for (y in 0 until h step 2) {
            for (x in 0 until w step 2) {
                val c = px[y * w + x]
                val lum = (Color.red(c) + Color.green(c) + Color.blue(c)) / 3
                if (lum < 245) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        if (maxX <= minX || maxY <= minY) return RectF(0f, 0f, 1f, 1f)
        return RectF(
            ((minX.toFloat() / w) - padFraction).coerceIn(0f, 0.45f),
            ((minY.toFloat() / h) - padFraction).coerceIn(0f, 0.45f),
            ((maxX.toFloat() / w) + padFraction).coerceIn(0.55f, 1f),
            ((maxY.toFloat() / h) + padFraction).coerceIn(0.55f, 1f)
        )
    }

    fun resizePdfPages(pdfBytes: ByteArray, targetPaper: String = "A4"): ByteArray {
        val targetRect = paperRect(targetPaper)
        PDDocument.load(pdfBytes).use { src ->
            val renderer = PDFRenderer(src)
            PDDocument().use { dst ->
                for (i in 0 until src.numberOfPages) {
                    val srcBox = src.getPage(i).mediaBox
                    val isLand = srcBox.width > srcBox.height
                    val outRect = if (isLand) PDRectangle(targetRect.height, targetRect.width) else targetRect
                    val bmp = renderer.renderImageWithDPI(i, 150f)
                    val img = JPEGFactory.createFromImage(dst, bmp, 0.88f)
                    val outPage = PDPage(outRect)
                    dst.addPage(outPage)
                    val sc = min(outRect.width / bmp.width.toFloat(), outRect.height / bmp.height.toFloat())
                    val dw = bmp.width * sc
                    val dh = bmp.height * sc
                    PDPageContentStream(dst, outPage).use { cs ->
                        cs.drawImage(img, (outRect.width - dw) / 2f, (outRect.height - dh) / 2f, dw, dh)
                    }
                }
                return ByteArrayOutputStream().apply { dst.save(this) }.toByteArray()
            }
        }
    }

    fun addMarginsToPdf(
        pdfBytes: ByteArray,
        topPt: Float,
        rightPt: Float,
        bottomPt: Float,
        leftPt: Float
    ): ByteArray {
        PDDocument.load(pdfBytes).use { src ->
            val renderer = PDFRenderer(src)
            PDDocument().use { dst ->
                for (i in 0 until src.numberOfPages) {
                    val orig = src.getPage(i).mediaBox
                    val newW = orig.width + leftPt + rightPt
                    val newH = orig.height + topPt + bottomPt
                    val outPage = PDPage(PDRectangle(newW, newH))
                    dst.addPage(outPage)
                    val bmp = renderer.renderImageWithDPI(i, 150f)
                    val img = JPEGFactory.createFromImage(dst, bmp, 0.88f)
                    PDPageContentStream(dst, outPage).use { cs ->
                        cs.drawImage(img, leftPt, bottomPt, orig.width, orig.height)
                    }
                }
                return ByteArrayOutputStream().apply { dst.save(this) }.toByteArray()
            }
        }
    }

    // ==================== Header/Footer, Date, Bates, Annotate, Redact, Flatten, Watermark Removal ====================
    fun addHeaderFooter(
        pdfBytes: ByteArray,
        topLeft: String,
        topCenter: String,
        topRight: String,
        bottomLeft: String,
        bottomCenter: String,
        bottomRight: String,
        fileName: String = "document.pdf",
        fontSize: Float = 9.5f
    ): ByteArray {
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        PDDocument.load(pdfBytes).use { doc ->
            val total = doc.numberOfPages
            val font = PDType1Font.HELVETICA
            fun expand(tpl: String, pageNum: Int): String = PdfEngine.sanitizePdfText(
                tpl.replace("{page}", pageNum.toString())
                    .replace("{total}", total.toString())
                    .replace("{date}", dateStr)
                    .replace("{filename}", fileName)
            )
            for (i in 0 until total) {
                val page = doc.getPage(i)
                val mb = page.mediaBox
                val pNum = i + 1
                PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                    cs.setNonStrokingColor(65, 72, 86)
                    fun drawSlot(text: String, xAlign: Int, y: Float) {
                        if (text.isBlank()) return
                        val tw = font.getStringWidth(text) / 1000f * fontSize
                        val x = when (xAlign) {
                            0 -> mb.lowerLeftX + 28f
                            1 -> mb.lowerLeftX + (mb.width - tw) / 2f
                            else -> mb.upperRightX - 28f - tw
                        }
                        cs.beginText()
                        cs.setFont(font, fontSize)
                        cs.newLineAtOffset(x, y)
                        cs.showText(text)
                        cs.endText()
                    }
                    val topY = mb.upperRightY - 22f
                    val botY = mb.lowerLeftY + 16f
                    drawSlot(expand(topLeft, pNum), 0, topY)
                    drawSlot(expand(topCenter, pNum), 1, topY)
                    drawSlot(expand(topRight, pNum), 2, topY)
                    drawSlot(expand(bottomLeft, pNum), 0, botY)
                    drawSlot(expand(bottomCenter, pNum), 1, botY)
                    drawSlot(expand(bottomRight, pNum), 2, botY)
                }
            }
            return ByteArrayOutputStream().apply { doc.save(this) }.toByteArray()
        }
    }

    fun formatBatesNumber(prefix: String, number: Int, digits: Int, suffix: String): String {
        val padded = number.toString().padStart(digits.coerceIn(1, 12), '0')
        return "$prefix$padded$suffix"
    }

    fun addBatesNumbering(
        pdfBytes: ByteArray,
        prefix: String = "DOC-",
        suffix: String = "",
        startNumber: Int = 1,
        digits: Int = 6,
        corner: String = "Bottom Right"
    ): ByteArray {
        PDDocument.load(pdfBytes).use { doc ->
            val font = PDType1Font.COURIER_BOLD
            val fontSize = 10f
            for (i in 0 until doc.numberOfPages) {
                val page = doc.getPage(i)
                val mb = page.mediaBox
                val label = PdfEngine.sanitizePdfText(formatBatesNumber(prefix, startNumber + i, digits, suffix))
                val tw = font.getStringWidth(label) / 1000f * fontSize
                val x = when (corner) {
                    "Top Left", "Bottom Left" -> mb.lowerLeftX + 26f
                    "Top Center", "Bottom Center" -> mb.lowerLeftX + (mb.width - tw) / 2f
                    else -> mb.upperRightX - 26f - tw
                }
                val y = if (corner.startsWith("Top")) mb.upperRightY - 24f else mb.lowerLeftY + 18f
                PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                    cs.setNonStrokingColor(24, 24, 34)
                    cs.beginText()
                    cs.setFont(font, fontSize)
                    cs.newLineAtOffset(x, y)
                    cs.showText(label)
                    cs.endText()
                }
            }
            return ByteArrayOutputStream().apply { doc.save(this) }.toByteArray()
        }
    }

    fun addDateStamp(
        pdfBytes: ByteArray,
        dateText: String,
        corner: String = "Top Right"
    ): ByteArray = addHeaderFooter(
        pdfBytes = pdfBytes,
        topLeft = if (corner == "Top Left") dateText else "",
        topCenter = if (corner == "Top Center") dateText else "",
        topRight = if (corner == "Top Right") dateText else "",
        bottomLeft = if (corner == "Bottom Left") dateText else "",
        bottomCenter = if (corner == "Bottom Center") dateText else "",
        bottomRight = if (corner == "Bottom Right") dateText else ""
    )

    fun annotatePdfPage(
        pdfBytes: ByteArray,
        pageIndex: Int,
        kind: String, // "Highlight" | "Underline" | "Comment"
        textNote: String,
        normLeft: Float,
        normTop: Float,
        normWidth: Float,
        normHeight: Float
    ): ByteArray {
        PDDocument.load(pdfBytes).use { doc ->
            val idx = pageIndex.coerceIn(0, (doc.numberOfPages - 1).coerceAtLeast(0))
            val page = doc.getPage(idx)
            val mb = page.mediaBox
            val x = mb.lowerLeftX + normLeft * mb.width
            val w = (normWidth * mb.width).coerceAtLeast(24f)
            val h = (normHeight * mb.height).coerceAtLeast(14f)
            val y = mb.upperRightY - normTop * mb.height - h
            PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                when (kind) {
                    "Highlight" -> {
                        cs.setNonStrokingColor(255, 240, 120)
                        cs.addRect(x, y, w, h)
                        cs.fill()
                    }
                    "Underline" -> {
                        cs.setStrokingColor(220, 38, 38)
                        cs.setLineWidth(2.4f)
                        cs.moveTo(x, y)
                        cs.lineTo(x + w, y)
                        cs.stroke()
                    }
                    else -> {
                        cs.setNonStrokingColor(254, 243, 199)
                        cs.addRect(x, y, w, h.coerceAtLeast(36f))
                        cs.fill()
                        cs.setStrokingColor(217, 119, 6)
                        cs.setLineWidth(1.2f)
                        cs.addRect(x, y, w, h.coerceAtLeast(36f))
                        cs.stroke()
                        val safe = PdfEngine.sanitizePdfText(textNote.ifBlank { "Comment" }).take(70)
                        cs.setNonStrokingColor(120, 53, 15)
                        cs.beginText()
                        cs.setFont(PDType1Font.HELVETICA_BOLD, 9.5f)
                        cs.newLineAtOffset(x + 6f, y + h.coerceAtLeast(36f) - 14f)
                        cs.showText(safe)
                        cs.endText()
                    }
                }
            }
            return ByteArrayOutputStream().apply { doc.save(this) }.toByteArray()
        }
    }

    /**
     * Securely redacts matching terms and/or a manual normalized rectangle, then rasterizes
     * every page into a clean image-backed PDF so the redacted underlying text layer is permanently destroyed.
     */
    fun redactPdfSecure(
        pdfBytes: ByteArray,
        searchTerms: List<String>,
        manualRect: RectF? = null,
        manualPageIndex: Int = -1
    ): Pair<ByteArray, Int> {
        val cleanTerms = searchTerms.map { it.trim() }.filter { it.isNotEmpty() }
        var matchCount = 0
        PDDocument.load(pdfBytes).use { src ->
            val boxesPerPage = mutableMapOf<Int, MutableList<RectF>>()
            if (cleanTerms.isNotEmpty()) {
                for (p in 0 until src.numberOfPages) {
                    val pageBoxes = mutableListOf<RectF>()
                    val mb = src.getPage(p).mediaBox
                    val stripper = object : PDFTextStripper() {
                        override fun writeString(text: String?, textPositions: MutableList<TextPosition>?) {
                            if (text.isNullOrEmpty() || textPositions.isNullOrEmpty()) return
                            val lower = text.lowercase()
                            cleanTerms.forEach { term ->
                                val needle = term.lowercase()
                                var start = lower.indexOf(needle)
                                while (start >= 0) {
                                    val end = min(start + needle.length, textPositions.size)
                                    if (start < end) {
                                        var minX = Float.MAX_VALUE; var minY = Float.MAX_VALUE
                                        var maxX = 0f; var maxY = 0f
                                        for (k in start until end) {
                                            val tp = textPositions[k]
                                            minX = min(minX, tp.xDirAdj)
                                            maxX = max(maxX, tp.xDirAdj + tp.widthDirAdj)
                                            minY = min(minY, tp.yDirAdj - tp.heightDir * 1.2f)
                                            maxY = max(maxY, tp.yDirAdj + tp.heightDir * 0.35f)
                                        }
                                        pageBoxes += RectF(
                                            (minX / mb.width).coerceIn(0f, 1f),
                                            (minY / mb.height).coerceIn(0f, 1f),
                                            (maxX / mb.width).coerceIn(0f, 1f),
                                            (maxY / mb.height).coerceIn(0f, 1f)
                                        )
                                        matchCount++
                                    }
                                    start = lower.indexOf(needle, start + needle.length)
                                }
                            }
                        }
                    }
                    stripper.startPage = p + 1
                    stripper.endPage = p + 1
                    stripper.getText(src)
                    if (pageBoxes.isNotEmpty()) boxesPerPage[p] = pageBoxes
                }
            }
            if (manualRect != null) {
                val pagesToMark = if (manualPageIndex in 0 until src.numberOfPages) listOf(manualPageIndex) else (0 until src.numberOfPages).toList()
                pagesToMark.forEach { p ->
                    boxesPerPage.getOrPut(p) { mutableListOf() }.add(manualRect)
                    matchCount++
                }
            }

            // Flatten every page via high-DPI render + opaque black boxes so underlying text is 100% gone
            val renderer = PDFRenderer(src)
            PDDocument().use { dst ->
                val blackPaint = Paint().apply { color = Color.BLACK; style = Paint.Style.FILL }
                for (p in 0 until src.numberOfPages) {
                    val mb = src.getPage(p).mediaBox
                    val bmp = renderer.renderImageWithDPI(p, 150f).copy(Bitmap.Config.ARGB_8888, true)
                    val canvas = Canvas(bmp)
                    boxesPerPage[p]?.forEach { r ->
                        canvas.drawRect(r.left * bmp.width, r.top * bmp.height, r.right * bmp.width, r.bottom * bmp.height, blackPaint)
                    }
                    val outPage = PDPage(mb)
                    dst.addPage(outPage)
                    val img = JPEGFactory.createFromImage(dst, bmp, 0.88f)
                    PDPageContentStream(dst, outPage).use { cs ->
                        cs.drawImage(img, 0f, 0f, mb.width, mb.height)
                    }
                }
                return ByteArrayOutputStream().apply { dst.save(this) }.toByteArray() to matchCount
            }
        }
    }

    fun removePdfWatermarks(pdfBytes: ByteArray, watermarkKeyword: String = ""): Pair<ByteArray, Int> {
        var removedCount = 0
        PDDocument.load(pdfBytes).use { doc ->
            val needle = watermarkKeyword.trim()
            for (i in 0 until doc.numberOfPages) {
                val page = doc.getPage(i)
                // 1. Strip Watermark / Stamp annotations
                val annots = page.annotations
                if (annots != null && annots.isNotEmpty()) {
                    val kept = annots.filter { a ->
                        val st = a.subtype?.lowercase() ?: ""
                        val isWm = st == "watermark" || st == "stamp"
                        if (isWm) removedCount++
                        !isWm
                    }
                    page.annotations = kept
                }
                // 2. Strip matching text-drawing operators from content streams
                if (needle.isNotEmpty()) {
                    val raw = page.contents?.use { it.readBytes() }
                    if (raw != null) {
                        val contentStr = String(raw, Charsets.ISO_8859_1)
                        val escaped = Regex.escape(needle)
                        val updated = contentStr.replace(Regex("""\([^)]*$escaped[^)]*\)\s*Tj""", RegexOption.IGNORE_CASE)) {
                            removedCount++
                            "() Tj"
                        }
                        if (updated != contentStr) {
                            val stream = page.cosObject.getCOSObject(COSName.CONTENTS)
                            if (stream is com.tom_roush.pdfbox.cos.COSStream) {
                                stream.createOutputStream().use { it.write(updated.toByteArray(Charsets.ISO_8859_1)) }
                            }
                        }
                    }
                }
            }
            return ByteArrayOutputStream().apply { doc.save(this) }.toByteArray() to removedCount
        }
    }

    fun flattenPdfForms(pdfBytes: ByteArray): Pair<ByteArray, Int> {
        PDDocument.load(pdfBytes).use { doc ->
            val acro = doc.documentCatalog.acroForm
            val fieldCount = acro?.fields?.size ?: 0
            if (acro != null && fieldCount > 0) {
                runCatching { acro.flatten() }
                return ByteArrayOutputStream().apply { doc.save(this) }.toByteArray() to fieldCount
            }
            // Fallback: raster-flatten visual content so all annotations/widgets are permanently baked in
            val renderer = PDFRenderer(doc)
            PDDocument().use { dst ->
                for (i in 0 until doc.numberOfPages) {
                    val mb = doc.getPage(i).mediaBox
                    val bmp = renderer.renderImageWithDPI(i, 150f)
                    val outPage = PDPage(mb)
                    dst.addPage(outPage)
                    val img = JPEGFactory.createFromImage(dst, bmp, 0.88f)
                    PDPageContentStream(dst, outPage).use { cs -> cs.drawImage(img, 0f, 0f, mb.width, mb.height) }
                }
                return ByteArrayOutputStream().apply { dst.save(this) }.toByteArray() to 0
            }
        }
    }

    // ==================== Metadata, Security & Permissions ====================
    fun readMetadata(pdfBytes: ByteArray): PdfMetadataInfo {
        PDDocument.load(pdfBytes).use { doc ->
            val info = doc.documentInformation
            return PdfMetadataInfo(
                title = info?.title.orEmpty(),
                author = info?.author.orEmpty(),
                subject = info?.subject.orEmpty(),
                keywords = info?.keywords.orEmpty(),
                creator = info?.creator.orEmpty(),
                producer = info?.producer.orEmpty()
            )
        }
    }

    fun updateMetadata(pdfBytes: ByteArray, meta: PdfMetadataInfo): ByteArray {
        PDDocument.load(pdfBytes).use { doc ->
            val info = doc.documentInformation ?: PDDocumentInformation()
            info.title = meta.title
            info.author = meta.author
            info.subject = meta.subject
            info.keywords = meta.keywords
            info.creator = meta.creator
            info.producer = meta.producer
            doc.documentInformation = info
            return ByteArrayOutputStream().apply { doc.save(this) }.toByteArray()
        }
    }

    fun removeAllMetadata(pdfBytes: ByteArray): ByteArray {
        PDDocument.load(pdfBytes).use { doc ->
            doc.documentInformation = PDDocumentInformation()
            doc.documentCatalog.metadata = null
            return ByteArrayOutputStream().apply { doc.save(this) }.toByteArray()
        }
    }

    fun changePdfPassword(
        pdfBytes: ByteArray,
        currentPassword: String,
        newUserPassword: String,
        newOwnerPassword: String
    ): ByteArray {
        PDDocument.load(pdfBytes, currentPassword).use { doc ->
            doc.isAllSecurityToBeRemoved = true
            val ap = AccessPermission()
            val owner = newOwnerPassword.ifBlank { newUserPassword.ifBlank { "omnikit-owner" } }
            val policy = StandardProtectionPolicy(owner, newUserPassword, ap).apply {
                encryptionKeyLength = 256
            }
            doc.protect(policy)
            return ByteArrayOutputStream().apply { doc.save(this) }.toByteArray()
        }
    }

    fun restrictPdfPermissions(
        pdfBytes: ByteArray,
        ownerPassword: String,
        allowPrint: Boolean,
        allowCopy: Boolean,
        allowModify: Boolean,
        allowFillForms: Boolean,
        allowAnnotate: Boolean
    ): ByteArray {
        PDDocument.load(pdfBytes).use { doc ->
            val ap = AccessPermission().apply {
                setCanPrint(allowPrint)
                setCanPrintDegraded(allowPrint)
                setCanExtractContent(allowCopy)
                setCanExtractForAccessibility(allowCopy)
                setCanModify(allowModify)
                setCanAssembleDocument(allowModify)
                setCanFillInForm(allowFillForms)
                setCanModifyAnnotations(allowAnnotate)
            }
            val owner = ownerPassword.ifBlank { "omnikit-owner-${System.currentTimeMillis()}" }
            // Empty user password = opens freely, while enforcing owner permission flags!
            val policy = StandardProtectionPolicy(owner, "", ap).apply {
                encryptionKeyLength = 256
            }
            doc.protect(policy)
            return ByteArrayOutputStream().apply { doc.save(this) }.toByteArray()
        }
    }

    // ==================== Deep Inspectors (Structure, Size, Fonts, Color Spaces, Attachments, Words) ====================
    fun inspectStructure(pdfBytes: ByteArray): PdfStructureReport {
        val headerSnippet = String(pdfBytes.copyOfRange(0, min(pdfBytes.size, 2048)), Charsets.ISO_8859_1)
        val fastWebView = headerSnippet.contains("/Linearized")
        PDDocument.load(pdfBytes).use { doc ->
            val annotCounts = linkedMapOf<String, Int>()
            val colorSpaces = linkedMapOf<String, Int>()
            val fontMap = linkedMapOf<String, Triple<String, Boolean, MutableList<Int>>>()
            val dims = mutableListOf<PdfPageDimensionInfo>()

            for (i in 0 until doc.numberOfPages) {
                val pNum = i + 1
                val page = doc.getPage(i)
                val mb = page.mediaBox
                val cb = page.cropBox ?: mb
                val rot = page.rotation
                val effW = if (rot == 90 || rot == 270) mb.height else mb.width
                val effH = if (rot == 90 || rot == 270) mb.width else mb.height
                dims += PdfPageDimensionInfo(
                    pageNumber = pNum,
                    widthPt = effW,
                    heightPt = effH,
                    paperName = detectPaperName(effW, effH),
                    orientation = if (effW > effH) "Landscape" else "Portrait",
                    rotationDeg = rot,
                    mediaBox = "%.0f×%.0f pt".format(mb.width, mb.height),
                    cropBox = "%.0f×%.0f pt".format(cb.width, cb.height)
                )

                page.annotations?.forEach { a ->
                    val st = a.subtype ?: "Unknown"
                    annotCounts[st] = (annotCounts[st] ?: 0) + 1
                }

                val res = page.resources
                res?.fontNames?.forEach { fn ->
                    runCatching {
                        val f = res.getFont(fn)
                        if (f != null) {
                            val key = f.name ?: fn.name
                            val entry = fontMap.getOrPut(key) {
                                Triple(f.subType ?: "Type1", f.isEmbedded, mutableListOf())
                            }
                            if (pNum !in entry.third) entry.third.add(pNum)
                        }
                    }
                }

                res?.xObjectNames?.forEach { xn ->
                    runCatching {
                        val xo = res.getXObject(xn)
                        if (xo is PDImageXObject) {
                            val cs = xo.colorSpace?.name ?: "Unknown"
                            colorSpaces[cs] = (colorSpaces[cs] ?: 0) + 1
                        }
                    }
                }
            }

            val attachments = extractAttachments(pdfBytes).map { it.first }
            val tagged = doc.documentCatalog.markInfo?.isMarked == true || doc.documentCatalog.structureTreeRoot != null
            val enc = doc.isEncrypted
            val keyLen = if (enc) (doc.encryption?.length ?: 128) else 0

            return PdfStructureReport(
                version = "%.1f".format(Locale.US, doc.version),
                pageCount = doc.numberOfPages,
                encrypted = enc,
                keyLengthBits = keyLen,
                tagged = tagged,
                fastWebView = fastWebView,
                acroFormFields = doc.documentCatalog.acroForm?.fields?.size ?: 0,
                annotationCounts = annotCounts,
                colorSpaces = colorSpaces,
                fonts = fontMap.map { (name, triple) -> PdfFontInfo(name, triple.first, triple.second, triple.third) },
                attachmentNames = attachments,
                pageDimensions = dims
            )
        }
    }

    fun analyzeSize(pdfBytes: ByteArray): PdfSizeBreakdown {
        PDDocument.load(pdfBytes).use { doc ->
            var imgCount = 0
            var imgBytes = 0L
            val seenFonts = hashSetOf<String>()
            var fontBytes = 0L
            var contentBytes = 0L
            val perPage = mutableListOf<Pair<Int, Long>>()

            for (i in 0 until doc.numberOfPages) {
                val page = doc.getPage(i)
                var pageSum = 0L
                val cLen = runCatching { page.contents?.use { it.readBytes().size.toLong() } ?: 0L }.getOrDefault(0L)
                contentBytes += cLen
                pageSum += cLen

                val res = page.resources
                res?.xObjectNames?.forEach { xn ->
                    runCatching {
                        val xo = res.getXObject(xn)
                        if (xo is PDImageXObject) {
                            imgCount++
                            val len = xo.stream.length
                            imgBytes += len
                            pageSum += len
                        }
                    }
                }
                res?.fontNames?.forEach { fn ->
                    runCatching {
                        val f = res.getFont(fn)
                        val key = f?.name ?: fn.name
                        if (seenFonts.add(key)) {
                            val desc = f?.fontDescriptor
                            val fl = (desc?.fontFile?.length?.toLong() ?: 0L) +
                                (desc?.fontFile2?.length?.toLong() ?: 0L) +
                                (desc?.fontFile3?.length?.toLong() ?: 0L)
                            fontBytes += fl
                        }
                    }
                }
                perPage += (i + 1) to pageSum
            }
            val attachments = extractAttachments(pdfBytes)
            return PdfSizeBreakdown(
                totalFileBytes = pdfBytes.size.toLong(),
                pageCount = doc.numberOfPages,
                imageCount = imgCount,
                imageBytes = imgBytes,
                fontCount = seenFonts.size,
                fontBytes = fontBytes,
                contentStreamBytes = contentBytes,
                attachmentCount = attachments.size,
                attachmentBytes = attachments.sumOf { it.second.size.toLong() },
                perPageBytes = perPage
            )
        }
    }

    fun extractAttachments(pdfBytes: ByteArray): List<Pair<String, ByteArray>> {
        val out = mutableListOf<Pair<String, ByteArray>>()
        PDDocument.load(pdfBytes).use { doc ->
            runCatching {
                val efTree = doc.documentCatalog.names?.embeddedFiles
                efTree?.names?.forEach { (name, spec) ->
                    val ef = spec.embeddedFile ?: spec.embeddedFileUnicode
                    if (ef != null) out += (spec.filename ?: name) to ef.toByteArray()
                }
            }
            for (i in 0 until doc.numberOfPages) {
                doc.getPage(i).annotations?.forEach { a ->
                    if (a is PDAnnotationFileAttachment) {
                        val spec = a.file as? com.tom_roush.pdfbox.pdmodel.common.filespecification.PDComplexFileSpecification
                        val ef = spec?.embeddedFile ?: spec?.embeddedFileUnicode
                        if (ef != null) out += (spec?.filename ?: "attachment_${out.size + 1}") to ef.toByteArray()
                    }
                }
            }
        }
        return out
    }

    fun countWords(pdfBytes: ByteArray): PdfWordCountReport {
        PDDocument.load(pdfBytes).use { doc ->
            val stripper = PDFTextStripper()
            var totalWords = 0
            var totalChars = 0
            var totalNoSpace = 0
            val perPage = mutableListOf<Pair<Int, Int>>()
            for (p in 1..doc.numberOfPages) {
                stripper.startPage = p
                stripper.endPage = p
                val text = stripper.getText(doc)
                val words = text.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
                totalWords += words
                totalChars += text.length
                totalNoSpace += text.count { !it.isWhitespace() }
                perPage += p to words
            }
            return PdfWordCountReport(
                totalWords = totalWords,
                totalChars = totalChars,
                totalCharsNoSpaces = totalNoSpace,
                estimatedMinutes = max(1, ceil(totalWords / 220.0).toInt()),
                perPageWords = perPage
            )
        }
    }

    fun pdfToSemanticHtml(pdfBytes: ByteArray, docTitle: String = "PDF Document"): String {
        PDDocument.load(pdfBytes).use { doc ->
            val stripper = PDFTextStripper()
            val sb = StringBuilder()
            fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
            sb.appendLine("<!DOCTYPE html>")
            sb.appendLine("<html lang=\"en\"><head><meta charset=\"UTF-8\"><title>${esc(docTitle)}</title>")
            sb.appendLine("<style>body{font-family:system-ui,sans-serif;max-width:780px;margin:2rem auto;padding:0 1rem;line-height:1.6}section{margin-bottom:2rem;border-bottom:1px solid #e5e7eb;padding-bottom:1.5rem}h2{color:#4f46e5}</style></head><body>")
            sb.appendLine("<article><h1>${esc(docTitle)}</h1>")
            for (p in 1..doc.numberOfPages) {
                stripper.startPage = p
                stripper.endPage = p
                val raw = stripper.getText(doc)
                sb.appendLine("  <section data-page=\"$p\">")
                sb.appendLine("    <h2>Page $p</h2>")
                raw.split(Regex("\\n\\s*\\n")).map { it.trim() }.filter { it.isNotEmpty() }.forEach { para ->
                    sb.appendLine("    <p>${esc(para).replace("\n", "<br>")}</p>")
                }
                sb.appendLine("  </section>")
            }
            sb.appendLine("</article></body></html>")
            return sb.toString()
        }
    }

    fun comparePdfs(bytesA: ByteArray, bytesB: ByteArray, maxPages: Int = 12): List<PdfComparePageResult> {
        val results = mutableListOf<PdfComparePageResult>()
        PDDocument.load(bytesA).use { docA ->
            PDDocument.load(bytesB).use { docB ->
                val rendA = PDFRenderer(docA)
                val rendB = PDFRenderer(docB)
                val count = min(max(docA.numberOfPages, docB.numberOfPages), maxPages)
                for (i in 0 until count) {
                    val bmpA = if (i < docA.numberOfPages) rendA.renderImageWithDPI(i, 96f)
                    else Bitmap.createBitmap(420, 594, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }
                    val bmpB = if (i < docB.numberOfPages) rendB.renderImageWithDPI(i, 96f)
                    else Bitmap.createBitmap(bmpA.width, bmpA.height, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }
                    val scaledB = if (bmpB.width != bmpA.width || bmpB.height != bmpA.height) {
                        Bitmap.createScaledBitmap(bmpB, bmpA.width, bmpA.height, true)
                    } else bmpB

                    val w = bmpA.width; val h = bmpA.height
                    val pA = IntArray(w * h); val pB = IntArray(w * h)
                    bmpA.getPixels(pA, 0, w, 0, 0, w, h)
                    scaledB.getPixels(pB, 0, w, 0, 0, w, h)
                    var diffPixels = 0
                    for (k in pA.indices step 2) {
                        val dr = abs(Color.red(pA[k]) - Color.red(pB[k]))
                        val dg = abs(Color.green(pA[k]) - Color.green(pB[k]))
                        val db = abs(Color.blue(pA[k]) - Color.blue(pB[k]))
                        if (dr + dg + db > 36) diffPixels++
                    }
                    val pct = (diffPixels.toFloat() / max(1, pA.size / 2)) * 100f
                    results += PdfComparePageResult(i + 1, pct, bmpA, scaledB)
                }
            }
        }
        return results
    }

    fun renderPdfPagesToImages(pdfBytes: ByteArray, format: String, dpi: Float = 150f, quality: Int = 88): List<Pair<String, ByteArray>> {
        val ext = when (format.uppercase()) {
            "PNG" -> "png"
            "WEBP" -> "webp"
            else -> "jpg"
        }
        val out = mutableListOf<Pair<String, ByteArray>>()
        PDDocument.load(pdfBytes).use { doc ->
            val renderer = PDFRenderer(doc)
            for (i in 0 until doc.numberOfPages) {
                val bmp = renderer.renderImageWithDPI(i, dpi.coerceIn(72f, 300f))
                val (bytes, _) = ImageEngine.compressBitmap(bmp, format, quality)
                out += "page_${i + 1}.$ext" to bytes
            }
        }
        return out
    }

    // ==================== Converters TO PDF (Text, Markdown, HTML, LaTeX, DOCX, PPTX, XLSX) ====================
    fun textToPdf(text: String, paper: String = "A4", fontSize: Float = 11f): ByteArray {
        val blocks = text.replace("\r\n", "\n").split("\n").map { DocBlock.Paragraph(it) }
        return renderBlocksToPdf(blocks, paperRect(paper), baseFontSize = fontSize)
    }

    fun markdownToPdf(markdown: String, paper: String = "A4"): ByteArray {
        val blocks = parseMarkdownBlocks(markdown)
        return renderBlocksToPdf(blocks, paperRect(paper))
    }

    fun parseMarkdownBlocks(markdown: String): List<DocBlock> {
        val lines = markdown.replace("\r\n", "\n").lines()
        val blocks = mutableListOf<DocBlock>()
        var i = 0
        while (i < lines.size) {
            val raw = lines[i]
            val trimmed = raw.trim()
            when {
                trimmed.startsWith("```") -> {
                    val codeLines = mutableListOf<String>()
                    i++
                    while (i < lines.size && !lines[i].trim().startsWith("```")) {
                        codeLines += lines[i]
                        i++
                    }
                    blocks += DocBlock.Code(codeLines)
                }
                trimmed == "---" || trimmed == "***" || trimmed == "___" -> blocks += DocBlock.Rule
                trimmed.startsWith("### ") -> blocks += DocBlock.Heading(3, stripInlineMarkdown(trimmed.drop(4)))
                trimmed.startsWith("## ") -> blocks += DocBlock.Heading(2, stripInlineMarkdown(trimmed.drop(3)))
                trimmed.startsWith("# ") -> blocks += DocBlock.Heading(1, stripInlineMarkdown(trimmed.drop(2)))
                trimmed.startsWith("> ") -> blocks += DocBlock.Quote(stripInlineMarkdown(trimmed.drop(2)))
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> blocks += DocBlock.Bullet(stripInlineMarkdown(trimmed.drop(2)), "-")
                Regex("^\\d+\\.\\s+").containsMatchIn(trimmed) -> {
                    val m = Regex("^(\\d+\\.)\\s+(.*)").find(trimmed)!!
                    blocks += DocBlock.Bullet(stripInlineMarkdown(m.groupValues[2]), m.groupValues[1])
                }
                trimmed.isNotEmpty() -> {
                    val isBold = trimmed.startsWith("**") && trimmed.endsWith("**") && trimmed.length > 4
                    blocks += DocBlock.Paragraph(stripInlineMarkdown(trimmed), bold = isBold)
                }
            }
            i++
        }
        return blocks
    }

    private fun stripInlineMarkdown(s: String): String = s
        .replace(Regex("""\[([^\]]+)]\([^)]+\)"""), "$1")
        .replace("**", "").replace("__", "").replace("`", "")

    fun htmlToPdf(html: String, paper: String = "A4"): ByteArray {
        val sanitized = html
            .replace(Regex("""<script\b[^>]*>[\s\S]*?</script>""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""<style\b[^>]*>[\s\S]*?</style>""", RegexOption.IGNORE_CASE), "")
        val blocks = mutableListOf<DocBlock>()
        val tokenRegex = Regex("""<(h1|h2|h3|p|li|blockquote|pre|hr|tr)\b[^>]*>([\s\S]*?)</\1>|<hr\s*/?>""", RegexOption.IGNORE_CASE)
        fun cleanText(raw: String): String = raw
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<[^>]+>"), "")
            .replace("&nbsp;", " ").replace("&amp;", "&")
            .replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
            .replace("&#39;", "'").trim()

        val matches = tokenRegex.findAll(sanitized).toList()
        if (matches.isEmpty()) {
            val plain = cleanText(sanitized)
            if (plain.isNotEmpty()) blocks += DocBlock.Paragraph(plain)
        } else {
            matches.forEach { m ->
                val tag = m.groupValues[1].lowercase()
                val inner = cleanText(m.groupValues[2])
                when {
                    m.value.lowercase().startsWith("<hr") -> blocks += DocBlock.Rule
                    tag == "h1" -> blocks += DocBlock.Heading(1, inner)
                    tag == "h2" -> blocks += DocBlock.Heading(2, inner)
                    tag == "h3" -> blocks += DocBlock.Heading(3, inner)
                    tag == "li" -> blocks += DocBlock.Bullet(inner)
                    tag == "blockquote" -> blocks += DocBlock.Quote(inner)
                    tag == "pre" -> blocks += DocBlock.Code(inner.lines())
                    tag == "tr" -> {
                        val cells = Regex("""<t[hd]\b[^>]*>([\s\S]*?)</t[hd]>""", RegexOption.IGNORE_CASE)
                            .findAll(m.groupValues[2]).map { cleanText(it.groupValues[1]) }.toList()
                        if (cells.isNotEmpty()) blocks += DocBlock.Paragraph(cells.joinToString("  |  "))
                    }
                    inner.isNotEmpty() -> blocks += DocBlock.Paragraph(inner)
                }
            }
        }
        return renderBlocksToPdf(blocks, paperRect(paper))
    }

    fun parseLatexToBlocks(latex: String): List<DocBlock> {
        val blocks = mutableListOf<DocBlock>()
        fun cleanTex(raw: String): String {
            var s = raw
            s = s.replace(Regex("""\\frac\{([^}]+)\}\{([^}]+)\}"""), "($1)/($2)")
            s = s.replace(Regex("""\\sqrt\{([^}]+)\}"""), "sqrt($1)")
            s = s.replace(Regex("""\\textbf\{([^}]+)\}"""), "$1")
            s = s.replace(Regex("""\\textit\{([^}]+)\}"""), "$1")
            s = s.replace(Regex("""\\emph\{([^}]+)\}"""), "$1")
            s = s.replace(Regex("""\\texttt\{([^}]+)\}"""), "$1")
            s = s.replace(Regex("""\\underline\{([^}]+)\}"""), "$1")
            val symMap = mapOf(
                "\\alpha" to "alpha", "\\beta" to "beta", "\\gamma" to "gamma", "\\delta" to "delta",
                "\\theta" to "theta", "\\lambda" to "lambda", "\\mu" to "mu", "\\pi" to "pi",
                "\\sigma" to "sigma", "\\omega" to "omega", "\\Sigma" to "SUM", "\\sum" to "SUM",
                "\\int" to "INT", "\\infty" to "inf", "\\pm" to "+/-", "\\times" to "x",
                "\\cdot" to "*", "\\le" to "<=", "\\ge" to ">=", "\\ne" to "!=",
                "\\approx" to "~=", "\\rightarrow" to "->", "\\Rightarrow" to "=>",
                "\\quad" to "   ", "\\\\" to "\n", "\\%" to "%", "\\$" to "$", "\\&" to "&", "\\_" to "_"
            )
            symMap.forEach { (k, v) -> s = s.replace(k, v) }
            s = s.replace("$", "").replace(Regex("""\\[a-zA-Z]+\*?"""), "")
            return s.replace("{", "").replace("}", "").trim()
        }

        Regex("""\\title\{([^}]+)\}""").find(latex)?.let { blocks += DocBlock.Title(cleanTex(it.groupValues[1])) }
        val author = Regex("""\\author\{([^}]+)\}""").find(latex)?.groupValues?.get(1)?.let { cleanTex(it) }
        val date = Regex("""\\date\{([^}]+)\}""").find(latex)?.groupValues?.get(1)?.let { cleanTex(it) }
        if (!author.isNullOrBlank() || !date.isNullOrBlank()) {
            blocks += DocBlock.Paragraph(listOfNotNull(author, date).joinToString("  |  "), italic = true)
            blocks += DocBlock.Rule
        }

        val body = Regex("""\\begin\{document\}([\s\S]*?)\\end\{document\}""").find(latex)?.groupValues?.get(1) ?: latex
        val lines = body.replace("\r\n", "\n").lines()
        var inEq = false
        val eqBuf = mutableListOf<String>()
        var itemIdx = 0
        var inEnum = false

        lines.forEach { line ->
            val t = line.substringBefore("%").trim()
            val singleEq = Regex("""\\begin\{equation\*?\}(.*?)\\end\{equation\*?\}""").find(t)
            when {
                t.isEmpty() || t == "\\maketitle" -> Unit
                singleEq != null -> {
                    val eq = cleanTex(singleEq.groupValues[1])
                    if (eq.isNotEmpty()) blocks += DocBlock.Equation(eq)
                }
                t.startsWith("\\begin{equation") || t == "\\[" || t == "$$" -> { inEq = true; eqBuf.clear() }
                t.startsWith("\\end{equation") || t == "\\]" || (t == "$$" && inEq) -> {
                    inEq = false
                    if (eqBuf.isNotEmpty()) blocks += DocBlock.Equation(cleanTex(eqBuf.joinToString(" ")))
                }
                inEq -> eqBuf += t
                t.startsWith("\\begin{enumerate}") -> { inEnum = true; itemIdx = 0 }
                t.startsWith("\\end{enumerate}") -> { inEnum = false; itemIdx = 0 }
                t.startsWith("\\begin{itemize}") || t.startsWith("\\end{itemize}") -> Unit
                t.startsWith("\\section") -> {
                    val arg = Regex("""\\section\*?\{([^}]+)\}""").find(t)?.groupValues?.get(1) ?: t
                    blocks += DocBlock.Heading(1, cleanTex(arg))
                }
                t.startsWith("\\subsection") -> {
                    val arg = Regex("""\\subsection\*?\{([^}]+)\}""").find(t)?.groupValues?.get(1) ?: t
                    blocks += DocBlock.Heading(2, cleanTex(arg))
                }
                t.startsWith("\\subsubsection") -> {
                    val arg = Regex("""\\subsubsection\*?\{([^}]+)\}""").find(t)?.groupValues?.get(1) ?: t
                    blocks += DocBlock.Heading(3, cleanTex(arg))
                }
                t.startsWith("\\item") -> {
                    val prefix = if (inEnum) "${++itemIdx}." else "-"
                    blocks += DocBlock.Bullet(cleanTex(t.removePrefix("\\item").trim()), prefix)
                }
                t.startsWith("$$") && t.endsWith("$$") && t.length > 4 -> {
                    blocks += DocBlock.Equation(cleanTex(t.removeSurrounding("$$")))
                }
                !t.startsWith("\\documentclass") && !t.startsWith("\\usepackage") -> {
                    val cleaned = cleanTex(t)
                    if (cleaned.isNotEmpty()) blocks += DocBlock.Paragraph(cleaned)
                }
            }
        }
        return blocks
    }

    fun latexToPdf(latex: String, paper: String = "A4"): ByteArray =
        renderBlocksToPdf(parseLatexToBlocks(latex), paperRect(paper), serif = true)

    // ==================== OOXML Converters (DOCX, PPTX, XLSX/CSV) ====================
    fun docxToPdf(docxBytes: ByteArray): ByteArray {
        val docXml = extractZipEntryAsString(docxBytes, "word/document.xml")
            ?: throw IllegalArgumentException("Invalid DOCX: word/document.xml not found")
        val blocks = mutableListOf<DocBlock>()
        val parser = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }.newPullParser()
        parser.setInput(StringReader(docXml))
        var inParagraph = false
        var paraStyle = ""
        val paraBuf = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "w:p" -> { inParagraph = true; paraStyle = ""; paraBuf.clear() }
                    "w:pStyle" -> if (inParagraph) {
                        paraStyle = parser.getAttributeValue(null, "w:val").orEmpty()
                    }
                    "w:tab" -> if (inParagraph) paraBuf.append("    ")
                    "w:br" -> if (inParagraph) paraBuf.append("\n")
                    "w:t" -> if (inParagraph) paraBuf.append(parser.nextText())
                }
                XmlPullParser.END_TAG -> if (parser.name == "w:p" && inParagraph) {
                    val text = paraBuf.toString().trim()
                    if (text.isNotEmpty()) {
                        blocks += when {
                            paraStyle.contains("Title", true) -> DocBlock.Title(text)
                            paraStyle.contains("Heading1", true) -> DocBlock.Heading(1, text)
                            paraStyle.contains("Heading2", true) -> DocBlock.Heading(2, text)
                            paraStyle.contains("Heading", true) -> DocBlock.Heading(3, text)
                            paraStyle.contains("List", true) -> DocBlock.Bullet(text)
                            else -> DocBlock.Paragraph(text)
                        }
                    }
                    inParagraph = false
                }
            }
            event = parser.next()
        }
        if (blocks.isEmpty()) blocks += DocBlock.Paragraph("(Empty Word document)")
        return renderBlocksToPdf(blocks, PDRectangle.A4)
    }

    fun pptxToPdf(pptxBytes: ByteArray): ByteArray {
        val slides = mutableListOf<Pair<Int, String>>()
        ZipInputStream(ByteArrayInputStream(pptxBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val m = Regex("""^ppt/slides/slide(\d+)\.xml$""").find(entry.name)
                if (m != null) {
                    slides += m.groupValues[1].toInt() to String(zis.readBytes(), Charsets.UTF_8)
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        if (slides.isEmpty()) throw IllegalArgumentException("Invalid PPTX: no slides found")
        slides.sortBy { it.first }

        val slideRect = PDRectangle(960f, 540f) // Crisp 16:9 widescreen slide
        PDDocument().use { doc ->
            val titleFont = PDType1Font.HELVETICA_BOLD
            val bodyFont = PDType1Font.HELVETICA
            slides.forEach { (slideNum, xml) ->
                val paragraphs = extractXmlTagTexts(xml, "a:p", "a:t")
                val page = PDPage(slideRect)
                doc.addPage(page)
                PDPageContentStream(doc, page).use { cs ->
                    // Top accent bar
                    cs.setNonStrokingColor(79, 70, 229)
                    cs.addRect(0f, slideRect.height - 14f, slideRect.width, 14f)
                    cs.fill()

                    var y = slideRect.height - 64f
                    paragraphs.forEachIndexed { idx, line ->
                        val isTitle = idx == 0
                        val font = if (isTitle) titleFont else bodyFont
                        val fSize = if (isTitle) 26f else 16f
                        val wrapped = wrapPdfText(PdfEngine.sanitizePdfText(line), font, fSize, slideRect.width - 108f)
                        cs.setNonStrokingColor(if (isTitle) 17 else 45, if (isTitle) 24 else 55, if (isTitle) 39 else 72)
                        wrapped.forEach { wLine ->
                            if (y > 42f) {
                                cs.beginText()
                                cs.setFont(font, fSize)
                                cs.newLineAtOffset(54f, y)
                                cs.showText(wLine)
                                cs.endText()
                                y -= fSize * 1.42f
                            }
                        }
                        y -= if (isTitle) 14f else 6f
                    }
                    // Slide footer number
                    cs.setNonStrokingColor(130, 140, 158)
                    cs.beginText()
                    cs.setFont(bodyFont, 10f)
                    cs.newLineAtOffset(slideRect.width - 90f, 20f)
                    cs.showText("Slide $slideNum / ${slides.size}")
                    cs.endText()
                }
            }
            return ByteArrayOutputStream().apply { doc.save(this) }.toByteArray()
        }
    }

    fun excelOrCsvToPdf(bytes: ByteArray, fileName: String = "sheet.xlsx"): ByteArray {
        val isZip = bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()
        val rows: List<List<String>> = if (isZip) {
            parseXlsxFirstSheet(bytes)
        } else {
            val tbl = DataEngine.parseCsv(String(bytes, Charsets.UTF_8))
            if (tbl.headers.isEmpty()) emptyList() else listOf(tbl.headers) + tbl.rows
        }
        if (rows.isEmpty()) throw IllegalArgumentException("No spreadsheet rows found")
        val headers = rows.first()
        val body = rows.drop(1)
        val landscape = headers.size > 5
        val rect = if (landscape) PDRectangle(PDRectangle.A4.height, PDRectangle.A4.width) else PDRectangle.A4
        return renderBlocksToPdf(
            listOf(
                DocBlock.Title(fileName.substringBeforeLast('.')),
                DocBlock.Table(headers, body)
            ),
            rect
        )
    }

    private fun parseXlsxFirstSheet(xlsxBytes: ByteArray): List<List<String>> {
        val shared = mutableListOf<String>()
        extractZipEntryAsString(xlsxBytes, "xl/sharedStrings.xml")?.let { xml ->
            val p = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }.newPullParser()
            p.setInput(StringReader(xml))
            var inSi = false
            val buf = StringBuilder()
            var ev = p.eventType
            while (ev != XmlPullParser.END_DOCUMENT) {
                when (ev) {
                    XmlPullParser.START_TAG -> when (p.name) {
                        "si" -> { inSi = true; buf.clear() }
                        "t" -> if (inSi) buf.append(p.nextText())
                    }
                    XmlPullParser.END_TAG -> if (p.name == "si") { shared += buf.toString(); inSi = false }
                }
                ev = p.next()
            }
        }

        val sheetXml = extractZipEntryAsString(xlsxBytes, "xl/worksheets/sheet1.xml")
            ?: throw IllegalArgumentException("No worksheet found inside XLSX")
        val p = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }.newPullParser()
        p.setInput(StringReader(sheetXml))
        val rows = mutableListOf<List<String>>()
        var curRow = mutableListOf<String>()
        var cellType = ""
        var cellVal = ""
        var ev = p.eventType
        while (ev != XmlPullParser.END_DOCUMENT) {
            when (ev) {
                XmlPullParser.START_TAG -> when (p.name) {
                    "row" -> curRow = mutableListOf()
                    "c" -> { cellType = p.getAttributeValue(null, "t").orEmpty(); cellVal = "" }
                    "v", "t" -> cellVal += p.nextText()
                }
                XmlPullParser.END_TAG -> when (p.name) {
                    "c" -> {
                        val resolved = if (cellType == "s") {
                            cellVal.toIntOrNull()?.let { shared.getOrNull(it) }.orEmpty()
                        } else cellVal
                        curRow += resolved
                    }
                    "row" -> if (curRow.any { it.isNotBlank() }) rows += curRow.toList()
                }
            }
            ev = p.next()
        }
        return rows
    }

    private fun extractZipEntryAsString(zipBytes: ByteArray, entryPath: String): String? {
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var e = zis.nextEntry
            while (e != null) {
                if (e.name.equals(entryPath, ignoreCase = true)) {
                    return String(zis.readBytes(), Charsets.UTF_8)
                }
                zis.closeEntry()
                e = zis.nextEntry
            }
        }
        return null
    }

    private fun extractXmlTagTexts(xml: String, containerTag: String, textTag: String): List<String> {
        val out = mutableListOf<String>()
        val p = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }.newPullParser()
        p.setInput(StringReader(xml))
        var inContainer = false
        val buf = StringBuilder()
        var ev = p.eventType
        while (ev != XmlPullParser.END_DOCUMENT) {
            when (ev) {
                XmlPullParser.START_TAG -> when (p.name) {
                    containerTag -> { inContainer = true; buf.clear() }
                    textTag -> if (inContainer) buf.append(p.nextText())
                }
                XmlPullParser.END_TAG -> if (p.name == containerTag && inContainer) {
                    val s = buf.toString().trim()
                    if (s.isNotEmpty()) out += s
                    inContainer = false
                }
            }
            ev = p.next()
        }
        return out
    }

    // ==================== Shared Selectable-Text Document Block PDF Renderer ====================
    fun renderBlocksToPdf(
        blocks: List<DocBlock>,
        pageRect: PDRectangle = PDRectangle.A4,
        baseFontSize: Float = 10.5f,
        serif: Boolean = false
    ): ByteArray {
        val marginX = 48f
        val marginTop = 50f
        val marginBottom = 46f
        val contentW = pageRect.width - marginX * 2f

        val regFont = if (serif) PDType1Font.TIMES_ROMAN else PDType1Font.HELVETICA
        val boldFont = if (serif) PDType1Font.TIMES_BOLD else PDType1Font.HELVETICA_BOLD
        val italicFont = if (serif) PDType1Font.TIMES_ITALIC else PDType1Font.HELVETICA_OBLIQUE
        val monoFont = PDType1Font.COURIER

        PDDocument().use { doc ->
            var page = PDPage(pageRect).also { doc.addPage(it) }
            var cs = PDPageContentStream(doc, page)
            var cursorY = pageRect.height - marginTop

            fun ensureSpace(needed: Float) {
                if (cursorY - needed < marginBottom) {
                    cs.close()
                    page = PDPage(pageRect).also { doc.addPage(it) }
                    cs = PDPageContentStream(doc, page)
                    cursorY = pageRect.height - marginTop
                }
            }

            fun drawLines(
                lines: List<String>,
                font: PDType1Font,
                size: Float,
                x: Float,
                r: Int = 24, g: Int = 28, b: Int = 38,
                lineMult: Float = 1.42f
            ) {
                val step = size * lineMult
                lines.forEach { line ->
                    ensureSpace(step)
                    cs.setNonStrokingColor(r, g, b)
                    cs.beginText()
                    cs.setFont(font, size)
                    cs.newLineAtOffset(x, cursorY)
                    cs.showText(line)
                    cs.endText()
                    cursorY -= step
                }
            }

            blocks.forEach { block ->
                when (block) {
                    is DocBlock.Title -> {
                        val lines = wrapPdfText(PdfEngine.sanitizePdfText(block.text), boldFont, baseFontSize + 9f, contentW)
                        drawLines(lines, boldFont, baseFontSize + 9f, marginX, 20, 24, 58, 1.3f)
                        cursorY -= 6f
                    }
                    is DocBlock.Heading -> {
                        val sz = when (block.level) {
                            1 -> baseFontSize + 6f
                            2 -> baseFontSize + 3.5f
                            else -> baseFontSize + 1.5f
                        }
                        cursorY -= 6f
                        val lines = wrapPdfText(PdfEngine.sanitizePdfText(block.text), boldFont, sz, contentW)
                        drawLines(lines, boldFont, sz, marginX, 55, 48, 163, 1.35f)
                        cursorY -= 3f
                    }
                    is DocBlock.Paragraph -> {
                        if (block.text.isBlank()) {
                            cursorY -= baseFontSize * 0.8f
                        } else {
                            val font = when {
                                block.bold -> boldFont
                                block.italic -> italicFont
                                else -> regFont
                            }
                            val lines = wrapPdfText(PdfEngine.sanitizePdfText(block.text), font, baseFontSize, contentW)
                            drawLines(lines, font, baseFontSize, marginX)
                            cursorY -= 4f
                        }
                    }
                    is DocBlock.Bullet -> {
                        val lines = wrapPdfText(PdfEngine.sanitizePdfText("${block.prefix} ${block.text}"), regFont, baseFontSize, contentW - 14f)
                        drawLines(lines, regFont, baseFontSize, marginX + 12f)
                        cursorY -= 2f
                    }
                    is DocBlock.Quote -> {
                        val lines = wrapPdfText(PdfEngine.sanitizePdfText(block.text), italicFont, baseFontSize, contentW - 20f)
                        val totalH = lines.size * baseFontSize * 1.42f + 6f
                        ensureSpace(totalH)
                        cs.setNonStrokingColor(99, 102, 241)
                        cs.addRect(marginX + 2f, cursorY - totalH + baseFontSize, 3f, totalH)
                        cs.fill()
                        drawLines(lines, italicFont, baseFontSize, marginX + 14f, 75, 85, 99)
                        cursorY -= 4f
                    }
                    is DocBlock.Code -> {
                        val safeLines = block.lines.flatMap { wrapPdfText(PdfEngine.sanitizePdfText(it), monoFont, 9f, contentW - 16f).ifEmpty { listOf(" ") } }
                        val boxH = safeLines.size * 12.8f + 10f
                        ensureSpace(min(boxH, 160f))
                        cs.setNonStrokingColor(243, 244, 246)
                        cs.addRect(marginX, cursorY - min(boxH, cursorY - marginBottom) + 10f, contentW, min(boxH, cursorY - marginBottom))
                        cs.fill()
                        cursorY -= 4f
                        drawLines(safeLines, monoFont, 9f, marginX + 8f, 31, 41, 55, 1.4f)
                        cursorY -= 8f
                    }
                    is DocBlock.Equation -> {
                        val lines = wrapPdfText(PdfEngine.sanitizePdfText(block.text), monoFont, baseFontSize + 0.5f, contentW - 24f)
                        cursorY -= 4f
                        lines.forEach { l ->
                            ensureSpace(18f)
                            val tw = monoFont.getStringWidth(l) / 1000f * (baseFontSize + 0.5f)
                            cs.setNonStrokingColor(30, 58, 138)
                            cs.beginText()
                            cs.setFont(monoFont, baseFontSize + 0.5f)
                            cs.newLineAtOffset(marginX + ((contentW - tw) / 2f).coerceAtLeast(0f), cursorY)
                            cs.showText(l)
                            cs.endText()
                            cursorY -= 16f
                        }
                        cursorY -= 6f
                    }
                    is DocBlock.Rule -> {
                        ensureSpace(14f)
                        cs.setStrokingColor(203, 213, 225)
                        cs.setLineWidth(0.9f)
                        cs.moveTo(marginX, cursorY)
                        cs.lineTo(marginX + contentW, cursorY)
                        cs.stroke()
                        cursorY -= 12f
                    }
                    is DocBlock.Table -> {
                        val cols = max(1, block.headers.size)
                        val colW = contentW / cols
                        val rowH = 19f
                        val cellFontSize = (9.5f - (cols - 4).coerceAtLeast(0) * 0.45f).coerceAtLeast(6.5f)

                        fun drawTableRow(cells: List<String>, isHeader: Boolean, rowIndex: Int) {
                            ensureSpace(rowH + 2f)
                            val rectY = cursorY - rowH + 5f
                            if (isHeader) {
                                cs.setNonStrokingColor(79, 70, 229)
                                cs.addRect(marginX, rectY, contentW, rowH)
                                cs.fill()
                            } else if (rowIndex % 2 == 1) {
                                cs.setNonStrokingColor(248, 250, 252)
                                cs.addRect(marginX, rectY, contentW, rowH)
                                cs.fill()
                            }
                            cs.setStrokingColor(226, 232, 240)
                            cs.setLineWidth(0.5f)
                            cs.addRect(marginX, rectY, contentW, rowH)
                            cs.stroke()

                            val font = if (isHeader) boldFont else regFont
                            for (c in 0 until cols) {
                                val raw = PdfEngine.sanitizePdfText(cells.getOrNull(c).orEmpty())
                                val clipped = truncateToWidth(raw, font, cellFontSize, colW - 8f)
                                if (isHeader) cs.setNonStrokingColor(255, 255, 255)
                                else cs.setNonStrokingColor(30, 41, 59)
                                cs.beginText()
                                cs.setFont(font, cellFontSize)
                                cs.newLineAtOffset(marginX + c * colW + 4f, rectY + 6f)
                                cs.showText(clipped)
                                cs.endText()
                            }
                            cursorY -= rowH
                        }

                        drawTableRow(block.headers, isHeader = true, rowIndex = 0)
                        block.rows.forEachIndexed { rIdx, rCells ->
                            drawTableRow(rCells, isHeader = false, rowIndex = rIdx)
                        }
                        cursorY -= 8f
                    }
                }
            }
            cs.close()
            return ByteArrayOutputStream().apply { doc.save(this) }.toByteArray()
        }
    }

    private fun wrapPdfText(text: String, font: PDType1Font, fontSize: Float, maxWidth: Float): List<String> {
        val result = mutableListOf<String>()
        text.split("\n").forEach { para ->
            val words = para.split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (words.isEmpty()) {
                result += ""
            } else {
                var current = words.first()
                for (w in words.drop(1)) {
                    val candidate = "$current $w"
                    val width = runCatching { font.getStringWidth(candidate) / 1000f * fontSize }.getOrDefault(candidate.length * fontSize * 0.55f)
                    if (width <= maxWidth) {
                        current = candidate
                    } else {
                        result += current
                        current = w
                    }
                }
                result += current
            }
        }
        return result
    }

    private fun truncateToWidth(text: String, font: PDType1Font, fontSize: Float, maxWidth: Float): String {
        var s = text
        while (s.length > 1) {
            val w = runCatching { font.getStringWidth(s) / 1000f * fontSize }.getOrDefault(s.length * fontSize * 0.55f)
            if (w <= maxWidth) return s
            s = s.dropLast(1)
        }
        return s
    }
}
