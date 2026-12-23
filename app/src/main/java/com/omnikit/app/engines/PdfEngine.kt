package com.omnikit.app.engines

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.util.Matrix
import java.io.ByteArrayOutputStream
import java.io.File

data class PdfSummary(
    val pageCount: Int,
    val title: String,
    val author: String,
    val isEncrypted: Boolean
)

data class LineItemData(
    val description: String,
    val qty: Double,
    val unitPrice: Double
)

data class BusinessDocRequest(
    val docType: String, // INVOICE, RECEIPT, BILL, EXPENSE REPORT, PACKING SLIP
    val docNumber: String,
    val date: String,
    val fromName: String,
    val toName: String,
    val currency: String,
    val taxPercent: Double,
    val discountPercent: Double,
    val brandColorHex: String,
    val notes: String,
    val hidePrices: Boolean = false,
    val items: List<LineItemData>
)

data class ResumeRequest(
    val fullName: String,
    val roleTitle: String,
    val contactLine: String,
    val summary: String,
    val experience: String,
    val education: String,
    val skills: String,
    val accentHex: String = "#673AB7"
)

sealed class PdfStudioPageSource {
    data class FromPdf(val uri: Uri, val pageIndexZeroBased: Int, val docName: String) : PdfStudioPageSource()
    data class FromImage(val uri: Uri, val imageName: String) : PdfStudioPageSource()
    data object Blank : PdfStudioPageSource()
}

data class StudioDocEntry(
    val id: String,
    val name: String,
    val pageCount: Int,
    val sizeBytes: Long
)

data class PdfStudioPage(
    val uid: String,
    val source: PdfStudioPageSource,
    val rotationDeltaDeg: Int = 0,
    val watermarkText: String = "",
    val signatureBitmap: Bitmap? = null,
    val previewBitmap: Bitmap
)

/**
 * Pure, selection-scoped page operations for PDF Studio.
 * Every operation affects ONLY the selected page(s) and never mutates unselected pages.
 */
object PdfStudioOps {

    fun <T> rotateSelected(
        pages: List<T>,
        selectedIds: Set<String>,
        idOf: (T) -> String,
        rotateBy: (T, Int) -> T,
        deltaDeg: Int
    ): List<T> {
        if (selectedIds.isEmpty()) return pages
        return pages.map { page ->
            if (idOf(page) in selectedIds) rotateBy(page, deltaDeg) else page
        }
    }

    fun <T> duplicateSelected(
        pages: List<T>,
        selectedIds: Set<String>,
        idOf: (T) -> String,
        clone: (T) -> T
    ): List<T> {
        if (selectedIds.isEmpty()) return pages
        val out = mutableListOf<T>()
        for (page in pages) {
            out += page
            if (idOf(page) in selectedIds) {
                out += clone(page)
            }
        }
        return out
    }

    fun <T> deleteSelected(
        pages: List<T>,
        selectedIds: Set<String>,
        idOf: (T) -> String
    ): List<T> {
        if (selectedIds.isEmpty()) return pages
        return pages.filterNot { idOf(it) in selectedIds }
    }

    fun <T> moveSelectedToStart(
        pages: List<T>,
        selectedIds: Set<String>,
        idOf: (T) -> String
    ): List<T> {
        if (selectedIds.isEmpty()) return pages
        val (selected, others) = pages.partition { idOf(it) in selectedIds }
        return selected + others
    }

    fun <T> moveSelectedToEnd(
        pages: List<T>,
        selectedIds: Set<String>,
        idOf: (T) -> String
    ): List<T> {
        if (selectedIds.isEmpty()) return pages
        val (selected, others) = pages.partition { idOf(it) in selectedIds }
        return others + selected
    }

    /**
     * Reverses ONLY the selected pages inside their own occupied slots,
     * leaving every unselected page untouched in its original index.
     */
    fun <T> reverseSelected(
        pages: List<T>,
        selectedIds: Set<String>,
        idOf: (T) -> String
    ): List<T> {
        if (selectedIds.size < 2) return pages
        val selectedIndices = pages.indices.filter { idOf(pages[it]) in selectedIds }
        if (selectedIndices.size < 2) return pages
        val reversedSelected = selectedIndices.map { pages[it] }.reversed()
        val mutable = pages.toMutableList()
        selectedIndices.forEachIndexed { pos, originalIdx ->
            mutable[originalIdx] = reversedSelected[pos]
        }
        return mutable
    }

    /**
     * Inserts a new blank page immediately after the last selected page.
     * Does nothing if no page is selected.
     */
    fun <T> insertBlankAfterSelected(
        pages: List<T>,
        selectedIds: Set<String>,
        idOf: (T) -> String,
        createBlank: () -> T
    ): List<T> {
        if (selectedIds.isEmpty()) return pages
        val anchorIdx = pages.indexOfLast { idOf(it) in selectedIds }
        if (anchorIdx < 0) return pages
        val mutable = pages.toMutableList()
        mutable.add(anchorIdx + 1, createBlank())
        return mutable
    }

    fun <T> applyWatermarkToSelected(
        pages: List<T>,
        selectedIds: Set<String>,
        idOf: (T) -> String,
        applyWatermark: (T) -> T
    ): List<T> {
        if (selectedIds.isEmpty()) return pages
        return pages.map { page ->
            if (idOf(page) in selectedIds) applyWatermark(page) else page
        }
    }
}

object PdfEngine {

    fun inspectPdf(context: Context, uri: Uri): Result<PdfSummary> = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            PDDocument.load(stream).use { doc ->
                val info = doc.documentInformation
                PdfSummary(
                    pageCount = doc.numberOfPages,
                    title = info?.title ?: "",
                    author = info?.author ?: "",
                    isEncrypted = doc.isEncrypted
                )
            }
        } ?: throw IllegalStateException("Cannot open PDF")
    }

    fun renderPageThumbnails(context: Context, uri: Uri, maxPages: Int = 60, thumbWidth: Int = 360): Result<List<Bitmap>> = runCatching {
        val temp = File(context.cacheDir, "pdf_preview_${System.currentTimeMillis()}.pdf")
        context.contentResolver.openInputStream(uri)?.use { input ->
            temp.outputStream().use { input.copyTo(it) }
        }
        val out = mutableListOf<Bitmap>()
        try {
            ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val count = minOf(renderer.pageCount, maxPages)
                    for (i in 0 until count) {
                        renderer.openPage(i).use { page ->
                            val h = (thumbWidth.toFloat() / page.width * page.height).toInt().coerceAtLeast(100)
                            val bmp = Bitmap.createBitmap(thumbWidth, h, Bitmap.Config.ARGB_8888)
                            bmp.eraseColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            out += bmp
                        }
                    }
                }
            }
        } finally {
            temp.delete()
        }
        out
    }

    /**
     * Renders a single PDF page at crisp high resolution for full-screen inspection and zooming.
     */
    fun renderSinglePageHighRes(
        context: Context,
        uri: Uri,
        pageIndex: Int,
        targetWidth: Int = 1600
    ): Result<Bitmap> = runCatching {
        val temp = File(context.cacheDir, "pdf_hires_${System.currentTimeMillis()}.pdf")
        context.contentResolver.openInputStream(uri)?.use { input ->
            temp.outputStream().use { input.copyTo(it) }
        }
        try {
            ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    require(pageIndex in 0 until renderer.pageCount) { "Page out of bounds" }
                    renderer.openPage(pageIndex).use { page ->
                        val w = targetWidth.coerceIn(720, 2200)
                        val h = (w.toFloat() / page.width * page.height).toInt().coerceAtLeast(200)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp
                    }
                }
            }
        } finally {
            temp.delete()
        }
    }

    fun mergePdfs(context: Context, uris: List<Uri>): Result<ByteArray> = runCatching {
        require(uris.size >= 2) { "Select at least 2 PDF files to merge" }
        val merger = PDFMergerUtility()
        val baos = ByteArrayOutputStream()
        merger.destinationStream = baos
        val streams = uris.mapNotNull { context.contentResolver.openInputStream(it) }
        try {
            streams.forEach { merger.addSource(it) }
            merger.mergeDocuments(null)
        } finally {
            streams.forEach { runCatching { it.close() } }
        }
        baos.toByteArray()
    }

    fun exportSelectedPages(context: Context, uri: Uri, keptPagesOneBased: List<Int>): Result<ByteArray> = runCatching {
        require(keptPagesOneBased.isNotEmpty()) { "Keep at least one page to export" }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            PDDocument.load(stream).use { src ->
                val validPages = keptPagesOneBased.filter { it in 1..src.numberOfPages }
                require(validPages.isNotEmpty()) { "No valid pages selected" }
                PDDocument().use { outDoc ->
                    validPages.forEach { pageNum ->
                        outDoc.importPage(src.getPage(pageNum - 1))
                    }
                    val baos = ByteArrayOutputStream()
                    outDoc.save(baos)
                    baos.toByteArray()
                }
            }
        } ?: throw IllegalStateException("Cannot open PDF")
    }

    fun extractOrDeletePages(context: Context, uri: Uri, rangeSpec: String, deleteMode: Boolean): Result<ByteArray> = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            PDDocument.load(stream).use { src ->
                val total = src.numberOfPages
                val selected = parsePageRange(rangeSpec, total)
                val keepIndices = if (deleteMode) {
                    (1..total).filter { it !in selected }
                } else {
                    selected.sorted()
                }
                require(keepIndices.isNotEmpty()) { "No pages remaining after operation" }
                PDDocument().use { outDoc ->
                    keepIndices.forEach { pageNum ->
                        outDoc.importPage(src.getPage(pageNum - 1))
                    }
                    val baos = ByteArrayOutputStream()
                    outDoc.save(baos)
                    baos.toByteArray()
                }
            }
        } ?: throw IllegalStateException("Cannot open PDF")
    }

    fun normalizePageRotations(rotations: Map<Int, Int>, totalPages: Int): Map<Int, Int> {
        if (totalPages <= 0) return emptyMap()
        val out = linkedMapOf<Int, Int>()
        for ((pageNum, deg) in rotations) {
            if (pageNum in 1..totalPages) {
                val norm = deg.mod(360)
                if (norm != 0) out[pageNum] = norm
            }
        }
        return out
    }

    /**
     * Rotates ONLY the specified individual PDF pages (1-based page number -> delta degrees),
     * leaving all other pages untouched.
     */
    fun rotatePagesIndividually(
        context: Context,
        uri: Uri,
        pageRotationsOneBased: Map<Int, Int>
    ): Result<ByteArray> = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            PDDocument.load(stream).use { doc ->
                val valid = normalizePageRotations(pageRotationsOneBased, doc.numberOfPages)
                require(valid.isNotEmpty()) { "Rotate at least one page before exporting" }
                for ((pageNum, deltaDeg) in valid) {
                    val page = doc.getPage(pageNum - 1)
                    page.rotation = (page.rotation + deltaDeg).mod(360)
                }
                val baos = ByteArrayOutputStream()
                doc.save(baos)
                baos.toByteArray()
            }
        } ?: throw IllegalStateException("Cannot open PDF")
    }

    fun rotatePages(context: Context, uri: Uri, degrees: Int, rangeSpec: String = ""): Result<ByteArray> = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            PDDocument.load(stream).use { doc ->
                val targets = if (rangeSpec.isBlank()) (1..doc.numberOfPages).toSet()
                else parsePageRange(rangeSpec, doc.numberOfPages)
                for (p in targets) {
                    val page = doc.getPage(p - 1)
                    page.rotation = (page.rotation + degrees).mod(360)
                }
                val baos = ByteArrayOutputStream()
                doc.save(baos)
                baos.toByteArray()
            }
        } ?: throw IllegalStateException("Cannot open PDF")
    }

    fun duplicatePages(context: Context, uri: Uri, rangeSpec: String): Result<ByteArray> = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            PDDocument.load(stream).use { src ->
                val targets = parsePageRange(rangeSpec.ifBlank { "1" }, src.numberOfPages)
                PDDocument().use { outDoc ->
                    for (i in 1..src.numberOfPages) {
                        outDoc.importPage(src.getPage(i - 1))
                        if (i in targets) outDoc.importPage(src.getPage(i - 1))
                    }
                    val baos = ByteArrayOutputStream()
                    outDoc.save(baos)
                    baos.toByteArray()
                }
            }
        } ?: throw IllegalStateException("Cannot open PDF")
    }

    fun compressPdf(context: Context, uri: Uri, jpegQuality: Float = 0.62f): Result<ByteArray> = runCatching {
        val rendered = renderPageThumbnails(context, uri, maxPages = 40, thumbWidth = 1100).getOrThrow()
        PDDocument().use { doc ->
            rendered.forEach { bmp ->
                val page = PDPage(PDRectangle(bmp.width.toFloat(), bmp.height.toFloat()))
                doc.addPage(page)
                val img = JPEGFactory.createFromImage(doc, bmp, jpegQuality.coerceIn(0.25f, 0.92f))
                PDPageContentStream(doc, page).use { cs ->
                    cs.drawImage(img, 0f, 0f, bmp.width.toFloat(), bmp.height.toFloat())
                }
            }
            val baos = ByteArrayOutputStream()
            doc.save(baos)
            baos.toByteArray()
        }
    }

    enum class ImagePdfPageLayout(val label: String, val pageWidthPt: Float, val pageHeightPt: Float) {
        A4_PORTRAIT("A4 Portrait", 595f, 842f),
        LETTER("US Letter", 612f, 792f),
        FIT_IMAGE("Fit Image", 0f, 0f)
    }

    data class ImagePdfPageSpec(
        val uri: Uri,
        val rotationDeg: Int = 0
    )

    data class ImagePlacement(
        val pageWidth: Float,
        val pageHeight: Float,
        val drawX: Float,
        val drawY: Float,
        val drawWidth: Float,
        val drawHeight: Float
    )

    fun rotatedDimensions(imgWidth: Int, imgHeight: Int, rotationDeg: Int): Pair<Int, Int> {
        val norm = rotationDeg.mod(360)
        return if (norm == 90 || norm == 270) imgHeight to imgWidth else imgWidth to imgHeight
    }

    fun computeImagePlacement(
        imgWidth: Int,
        imgHeight: Int,
        layout: ImagePdfPageLayout,
        marginPt: Float = 28f,
        rotationDeg: Int = 0
    ): ImagePlacement {
        val (rotW, rotH) = rotatedDimensions(imgWidth, imgHeight, rotationDeg)
        val iw = rotW.coerceAtLeast(1).toFloat()
        val ih = rotH.coerceAtLeast(1).toFloat()
        if (layout == ImagePdfPageLayout.FIT_IMAGE) {
            return ImagePlacement(iw, ih, 0f, 0f, iw, ih)
        }
        val pw = layout.pageWidthPt
        val ph = layout.pageHeightPt
        val availW = (pw - marginPt * 2f).coerceAtLeast(1f)
        val availH = (ph - marginPt * 2f).coerceAtLeast(1f)
        val scale = minOf(availW / iw, availH / ih)
        val dw = iw * scale
        val dh = ih * scale
        val dx = (pw - dw) / 2f
        val dy = (ph - dh) / 2f
        return ImagePlacement(pw, ph, dx, dy, dw, dh)
    }

    fun imagesToPdf(
        context: Context,
        uris: List<Uri>,
        layout: ImagePdfPageLayout = ImagePdfPageLayout.A4_PORTRAIT,
        marginPt: Float = 28f
    ): Result<ByteArray> = imagesToPdfWithSpecs(
        context = context,
        specs = uris.map { ImagePdfPageSpec(it, 0) },
        layout = layout,
        marginPt = marginPt
    )

    fun imagesToPdfWithSpecs(
        context: Context,
        specs: List<ImagePdfPageSpec>,
        layout: ImagePdfPageLayout = ImagePdfPageLayout.A4_PORTRAIT,
        marginPt: Float = 28f
    ): Result<ByteArray> = runCatching {
        require(specs.isNotEmpty()) { "Pick at least one image" }
        PDDocument().use { doc ->
            for (spec in specs) {
                val rawBmp = ImageEngine.decodeSampledBitmap(context, spec.uri, maxDim = 1800).getOrThrow()
                val rotNorm = spec.rotationDeg.mod(360)
                val bmp = if (rotNorm != 0) {
                    val m = android.graphics.Matrix().apply { postRotate(rotNorm.toFloat()) }
                    Bitmap.createBitmap(rawBmp, 0, 0, rawBmp.width, rawBmp.height, m, true)
                } else {
                    rawBmp
                }
                val placement = computeImagePlacement(bmp.width, bmp.height, layout, marginPt)
                val page = PDPage(PDRectangle(placement.pageWidth, placement.pageHeight))
                doc.addPage(page)
                val img = JPEGFactory.createFromImage(doc, bmp, 0.88f)
                PDPageContentStream(doc, page).use { cs ->
                    cs.drawImage(img, placement.drawX, placement.drawY, placement.drawWidth, placement.drawHeight)
                }
            }
            val baos = ByteArrayOutputStream()
            doc.save(baos)
            baos.toByteArray()
        }
    }

    fun addWatermarkOrPageNumbers(
        context: Context,
        uri: Uri,
        watermarkText: String = "",
        addPageNumbers: Boolean = false
    ): Result<ByteArray> = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            PDDocument.load(stream).use { doc ->
                val total = doc.numberOfPages
                for (i in 0 until total) {
                    val page = doc.getPage(i)
                    val box = page.mediaBox
                    PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                        if (watermarkText.isNotBlank()) {
                            cs.beginText()
                            cs.setFont(PDType1Font.HELVETICA_BOLD, 44f)
                            cs.setNonStrokingColor(180, 180, 180)
                            cs.setTextMatrix(Matrix.getRotateInstance(Math.toRadians(35.0), box.width * 0.22f, box.height * 0.35f))
                            cs.showText(watermarkText.take(40))
                            cs.endText()
                        }
                        if (addPageNumbers) {
                            cs.beginText()
                            cs.setFont(PDType1Font.HELVETICA, 11f)
                            cs.setNonStrokingColor(90, 90, 90)
                            cs.newLineAtOffset(box.width / 2f - 28f, 22f)
                            cs.showText("Page ${i + 1} / $total")
                            cs.endText()
                        }
                    }
                }
                val baos = ByteArrayOutputStream()
                doc.save(baos)
                baos.toByteArray()
            }
        } ?: throw IllegalStateException("Cannot open PDF")
    }

    fun stampSignatureOnPdf(context: Context, uri: Uri, signatureBitmap: Bitmap, pageIndex: Int = 0): Result<ByteArray> = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            PDDocument.load(stream).use { doc ->
                val idx = pageIndex.coerceIn(0, (doc.numberOfPages - 1).coerceAtLeast(0))
                val page = doc.getPage(idx)
                val box = page.mediaBox
                val pdImg = LosslessFactory.createFromImage(doc, signatureBitmap)
                val sigW = box.width * 0.32f
                val sigH = sigW * (signatureBitmap.height.toFloat() / signatureBitmap.width.coerceAtLeast(1))
                PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                    cs.drawImage(pdImg, box.width - sigW - 40f, 52f, sigW, sigH)
                }
                val baos = ByteArrayOutputStream()
                doc.save(baos)
                baos.toByteArray()
            }
        } ?: throw IllegalStateException("Cannot open PDF")
    }

    fun extractText(context: Context, uri: Uri): Result<String> = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            PDDocument.load(stream).use { doc ->
                PDFTextStripper().getText(doc).trim()
            }
        } ?: throw IllegalStateException("Cannot open PDF")
    }

    fun protectPdf(context: Context, uri: Uri, password: String): Result<ByteArray> = runCatching {
        require(password.isNotEmpty()) { "Enter a password to protect this PDF" }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            PDDocument.load(stream).use { doc ->
                val ap = AccessPermission()
                val spp = StandardProtectionPolicy(password, password, ap).apply {
                    encryptionKeyLength = 128
                }
                doc.protect(spp)
                val baos = ByteArrayOutputStream()
                doc.save(baos)
                baos.toByteArray()
            }
        } ?: throw IllegalStateException("Cannot open PDF")
    }

    fun unlockPdf(context: Context, uri: Uri, password: String): Result<ByteArray> = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            PDDocument.load(stream, password).use { doc ->
                doc.isAllSecurityToBeRemoved = true
                val baos = ByteArrayOutputStream()
                doc.save(baos)
                baos.toByteArray()
            }
        } ?: throw IllegalStateException("Cannot open PDF")
    }

    fun parsePageRange(spec: String, maxPage: Int): Set<Int> {
        val out = linkedSetOf<Int>()
        for (part in spec.split(",", " ").filter { it.isNotBlank() }) {
            if ('-' in part) {
                val a = part.substringBefore('-').toIntOrNull() ?: continue
                val b = part.substringAfter('-').toIntOrNull() ?: continue
                for (p in minOf(a, b)..maxOf(a, b)) {
                    if (p in 1..maxPage) out += p
                }
            } else {
                val p = part.toIntOrNull()
                if (p != null && p in 1..maxPage) out += p
            }
        }
        return out
    }

    fun computeKeptPages(totalPages: Int, removedPages: Set<Int>): List<Int> {
        if (totalPages <= 0) return emptyList()
        return (1..totalPages).filter { it !in removedPages }
    }

    fun formatPageRange(pages: Collection<Int>): String {
        val sorted = pages.filter { it > 0 }.distinct().sorted()
        if (sorted.isEmpty()) return ""
        val parts = mutableListOf<String>()
        var start = sorted.first()
        var prev = start
        for (i in 1 until sorted.size) {
            val cur = sorted[i]
            if (cur == prev + 1) {
                prev = cur
            } else {
                parts += if (start == prev) "$start" else "$start-$prev"
                start = cur
                prev = cur
            }
        }
        parts += if (start == prev) "$start" else "$start-$prev"
        return parts.joinToString(", ")
    }

    /**
     * Creates a crisp blank white A4 preview bitmap for Blank Page insertion in PDF Studio.
     */
    fun createBlankPagePreview(width: Int = 360, height: Int = 508): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.WHITE)
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(222, 226, 236)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        c.drawRect(8f, 8f, width - 8f, height - 8f, border)
        val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(160, 168, 185)
            textSize = 22f
            textAlign = Paint.Align.CENTER
        }
        c.drawText("Blank Page", width / 2f, height / 2f + 8f, txt)
        return bmp
    }

    /**
     * Exports a composed list of PDF Studio pages (from one or more PDFs, images, or blank pages),
     * applying each page's individual rotation, watermark, and signature strictly to that page.
     */
    fun exportStudioPages(context: Context, pages: List<PdfStudioPage>): Result<ByteArray> = runCatching {
        require(pages.isNotEmpty()) { "Select or keep at least one page to export" }
        val openedPdfs = linkedMapOf<Uri, PDDocument>()
        try {
            PDDocument().use { outDoc ->
                var lastMediaBox: PDRectangle = PDRectangle.A4
                for (spec in pages) {
                    val outPage: PDPage = when (val src = spec.source) {
                        is PdfStudioPageSource.FromPdf -> {
                            val srcDoc = openedPdfs.getOrPut(src.uri) {
                                context.contentResolver.openInputStream(src.uri)?.use { stream ->
                                    PDDocument.load(stream)
                                } ?: throw IllegalStateException("Cannot open PDF: ${src.docName}")
                            }
                            require(src.pageIndexZeroBased in 0 until srcDoc.numberOfPages) {
                                "Page ${src.pageIndexZeroBased + 1} out of bounds"
                            }
                            val imported = outDoc.importPage(srcDoc.getPage(src.pageIndexZeroBased))
                            imported.rotation = (imported.rotation + spec.rotationDeltaDeg).mod(360)
                            imported
                        }

                        is PdfStudioPageSource.FromImage -> {
                            val rawBmp = ImageEngine.decodeSampledBitmap(context, src.uri, maxDim = 1800).getOrThrow()
                            val bmp = if (spec.rotationDeltaDeg.mod(360) != 0) {
                                val m = android.graphics.Matrix().apply { postRotate(spec.rotationDeltaDeg.toFloat()) }
                                Bitmap.createBitmap(rawBmp, 0, 0, rawBmp.width, rawBmp.height, m, true)
                            } else rawBmp
                            val imgPage = PDPage(PDRectangle(bmp.width.toFloat(), bmp.height.toFloat()))
                            outDoc.addPage(imgPage)
                            val pdImg = JPEGFactory.createFromImage(outDoc, bmp, 0.88f)
                            PDPageContentStream(outDoc, imgPage).use { cs ->
                                cs.drawImage(pdImg, 0f, 0f, bmp.width.toFloat(), bmp.height.toFloat())
                            }
                            imgPage
                        }

                        is PdfStudioPageSource.Blank -> {
                            val blankPage = PDPage(lastMediaBox)
                            blankPage.rotation = spec.rotationDeltaDeg.mod(360)
                            outDoc.addPage(blankPage)
                            blankPage
                        }
                    }

                    lastMediaBox = outPage.mediaBox ?: PDRectangle.A4

                    if (spec.watermarkText.isNotBlank()) {
                        val box = outPage.mediaBox ?: PDRectangle.A4
                        PDPageContentStream(outDoc, outPage, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                            cs.beginText()
                            cs.setFont(PDType1Font.HELVETICA_BOLD, 44f)
                            @Suppress("DEPRECATION")
                            cs.setNonStrokingColor(180, 180, 180)
                            cs.setTextMatrix(
                                Matrix.getRotateInstance(
                                    Math.toRadians(35.0),
                                    box.width * 0.22f,
                                    box.height * 0.35f
                                )
                            )
                            cs.showText(spec.watermarkText.take(40))
                            cs.endText()
                        }
                    }

                    spec.signatureBitmap?.let { sigBmp ->
                        val box = outPage.mediaBox ?: PDRectangle.A4
                        val pdSig = LosslessFactory.createFromImage(outDoc, sigBmp)
                        val sigW = box.width * 0.32f
                        val sigH = sigW * (sigBmp.height.toFloat() / sigBmp.width.coerceAtLeast(1))
                        PDPageContentStream(outDoc, outPage, PDPageContentStream.AppendMode.APPEND, true, true).use { cs ->
                            cs.drawImage(pdSig, box.width - sigW - 40f, 52f, sigW, sigH)
                        }
                    }
                }

                val baos = ByteArrayOutputStream()
                outDoc.save(baos)
                baos.toByteArray()
            }
        } finally {
            openedPdfs.values.forEach { runCatching { it.close() } }
        }
    }

    // ==================== BUSINESS & CAREER PDF GENERATORS ====================
    fun generateBusinessPdf(req: BusinessDocRequest): ByteArray {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 72dpi
        val page = doc.startPage(pageInfo)
        val c: Canvas = page.canvas

        val accent = runCatching { Color.parseColor(req.brandColorHex) }.getOrDefault(Color.parseColor("#673AB7"))
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        c.drawRoundRect(RectF(36f, 36f, 559f, 128f), 16f, 16f, headerPaint)

        val whiteBold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 24f; isFakeBoldText = true }
        val whiteSmall = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(225, 255, 255, 255); textSize = 12f }
        c.drawText(req.docType.uppercase(), 56f, 82f, whiteBold)
        c.drawText("#${req.docNumber}   ·   Date: ${req.date}", 56f, 108f, whiteSmall)

        val darkBold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1D1827"); textSize = 13f; isFakeBoldText = true }
        val darkBody = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#3B3447"); textSize = 12f }
        val muted = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#6B6378"); textSize = 11f }

        c.drawText("FROM", 40f, 164f, muted)
        c.drawText(req.fromName, 40f, 182f, darkBold)
        c.drawText("TO", 320f, 164f, muted)
        c.drawText(req.toName, 320f, 182f, darkBold)

        // Table Header
        var y = 228f
        val rowBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F3EFFA") }
        c.drawRoundRect(RectF(36f, y - 18f, 559f, y + 10f), 8f, 8f, rowBg)
        c.drawText("ITEM / DESCRIPTION", 46f, y, darkBold)
        c.drawText("QTY", 350f, y, darkBold)
        if (!req.hidePrices) {
            c.drawText("RATE", 415f, y, darkBold)
            c.drawText("AMOUNT", 492f, y, darkBold)
        }
        y += 30f

        var subtotal = 0.0
        val linePaint = Paint().apply { color = Color.parseColor("#E5DFF0"); strokeWidth = 1f }
        for (item in req.items) {
            val lineTotal = item.qty * item.unitPrice
            subtotal += lineTotal
            c.drawText(item.description.take(44), 46f, y, darkBody)
            c.drawText("%.1f".format(item.qty).removeSuffix(".0"), 350f, y, darkBody)
            if (!req.hidePrices) {
                c.drawText("${req.currency}%.2f".format(item.unitPrice), 415f, y, darkBody)
                c.drawText("${req.currency}%.2f".format(lineTotal), 492f, y, darkBold)
            }
            c.drawLine(36f, y + 10f, 559f, y + 10f, linePaint)
            y += 28f
        }

        if (!req.hidePrices) {
            val discountAmt = subtotal * (req.discountPercent / 100.0)
            val taxable = subtotal - discountAmt
            val taxAmt = taxable * (req.taxPercent / 100.0)
            val grandTotal = taxable + taxAmt

            y += 18f
            c.drawText("Subtotal", 380f, y, muted)
            c.drawText("${req.currency}%.2f".format(subtotal), 492f, y, darkBody)
            if (discountAmt > 0) {
                y += 20f
                c.drawText("Discount (${req.discountPercent}%)", 380f, y, muted)
                c.drawText("-${req.currency}%.2f".format(discountAmt), 492f, y, darkBody)
            }
            y += 20f
            c.drawText("Tax (${req.taxPercent}%)", 380f, y, muted)
            c.drawText("${req.currency}%.2f".format(taxAmt), 492f, y, darkBody)
            y += 28f
            c.drawRoundRect(RectF(368f, y - 20f, 559f, y + 12f), 10f, 10f, headerPaint)
            val totalLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 14f; isFakeBoldText = true }
            c.drawText("TOTAL", 382f, y, totalLabel)
            c.drawText("${req.currency}%.2f".format(grandTotal), 468f, y, totalLabel)
        }

        if (req.notes.isNotBlank()) {
            y += 54f
            c.drawText("NOTES", 40f, y, muted)
            req.notes.lines().take(5).forEachIndexed { i, line ->
                c.drawText(line.take(80), 40f, y + 18f + i * 16f, darkBody)
            }
        }

        c.drawText("Generated locally on-device with OmniKit", 40f, 810f, muted)
        doc.finishPage(page)
        val baos = ByteArrayOutputStream()
        doc.writeTo(baos)
        doc.close()
        return baos.toByteArray()
    }

    fun generateResumePdf(req: ResumeRequest): ByteArray {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val c = page.canvas

        val accent = runCatching { Color.parseColor(req.accentHex) }.getOrDefault(Color.parseColor("#673AB7"))
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#181424"); textSize = 26f; isFakeBoldText = true }
        val rolePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; textSize = 14f; isFakeBoldText = true }
        val contactPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#575066"); textSize = 10.5f }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; textSize = 12.5f; isFakeBoldText = true }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2B2635"); textSize = 11f }
        val rulePaint = Paint().apply { color = accent; strokeWidth = 1.5f }

        var y = 62f
        c.drawText(req.fullName, 44f, y, namePaint); y += 22f
        c.drawText(req.roleTitle, 44f, y, rolePaint); y += 18f
        c.drawText(req.contactLine, 44f, y, contactPaint); y += 14f
        c.drawLine(44f, y, 551f, y, rulePaint); y += 26f

        fun drawSection(title: String, content: String) {
            if (content.isBlank() || y > 780f) return
            c.drawText(title.uppercase(), 44f, y, sectionPaint); y += 18f
            for (raw in content.lines()) {
                val words = raw.split(" ")
                var cur = ""
                for (w in words) {
                    val test = if (cur.isEmpty()) w else "$cur $w"
                    if (bodyPaint.measureText(test) > 505f && cur.isNotEmpty()) {
                        c.drawText(cur, 44f, y, bodyPaint); y += 15f; cur = w
                    } else cur = test
                }
                if (cur.isNotEmpty() && y <= 800f) {
                    c.drawText(cur, 44f, y, bodyPaint); y += 15f
                }
            }
            y += 12f
        }

        drawSection("Professional Summary", req.summary)
        drawSection("Experience", req.experience)
        drawSection("Education", req.education)
        drawSection("Skills", req.skills)

        doc.finishPage(page)
        val baos = ByteArrayOutputStream()
        doc.writeTo(baos)
        doc.close()
        return baos.toByteArray()
    }
}
