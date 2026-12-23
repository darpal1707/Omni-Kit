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

data class ResumeExperienceItem(
    val id: String,
    val title: String = "",
    val company: String = "",
    val startMonth: String = "",
    val startYear: String = "",
    val endMonth: String = "",
    val endYear: String = "",
    val isPresent: Boolean = false,
    val description: String = ""
) {
    fun hasContent(): Boolean =
        title.isNotBlank() ||
            company.isNotBlank() ||
            startMonth.isNotBlank() ||
            startYear.isNotBlank() ||
            endMonth.isNotBlank() ||
            endYear.isNotBlank() ||
            isPresent ||
            description.isNotBlank()
}

data class ResumeEducationItem(
    val id: String,
    val degree: String = "",
    val institution: String = "",
    val startMonth: String = "",
    val startYear: String = "",
    val endMonth: String = "",
    val endYear: String = "",
    val isPresent: Boolean = false,
    val details: String = ""
) {
    fun hasContent(): Boolean =
        degree.isNotBlank() ||
            institution.isNotBlank() ||
            startMonth.isNotBlank() ||
            startYear.isNotBlank() ||
            endMonth.isNotBlank() ||
            endYear.isNotBlank() ||
            isPresent ||
            details.isNotBlank()
}

data class ResumeRequest(
    val fullName: String = "",
    val roleTitle: String = "",
    val contactLine: String = "",
    val summary: String = "",
    val experiences: List<ResumeExperienceItem> = emptyList(),
    val educations: List<ResumeEducationItem> = emptyList(),
    val skills: String = "",
    val accentHex: String = "#1F2937"
) {
    fun hasAnyContent(): Boolean =
        fullName.isNotBlank() ||
            roleTitle.isNotBlank() ||
            contactLine.isNotBlank() ||
            summary.isNotBlank() ||
            experiences.any { it.hasContent() } ||
            educations.any { it.hasContent() } ||
            skills.isNotBlank()
}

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

    val RESUME_MONTHS: List<String> = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    fun formatMonthYearRange(
        startMonth: String,
        startYear: String,
        endMonth: String,
        endYear: String,
        isPresent: Boolean
    ): String {
        val start = listOf(startMonth.trim(), startYear.trim()).filter { it.isNotEmpty() }.joinToString(" ")
        val end = if (isPresent) {
            "Present"
        } else {
            listOf(endMonth.trim(), endYear.trim()).filter { it.isNotEmpty() }.joinToString(" ")
        }
        return when {
            start.isNotEmpty() && end.isNotEmpty() -> "$start - $end"
            start.isNotEmpty() -> start
            end.isNotEmpty() -> end
            else -> ""
        }
    }

    internal fun sanitizePdfText(text: String): String {
        val normalized = text
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .replace('\t', ' ')
            .replace('\u00A0', ' ')
            .replace('\u2013', '-')
            .replace('\u2014', '-')
            .replace('\u2018', '\'')
            .replace('\u2019', '\'')
            .replace('\u201C', '"')
            .replace('\u201D', '"')
            .replace('\u2022', '-')
            .replace('\u00B7', '|')
        val sb = StringBuilder(normalized.length)
        for (ch in normalized) {
            when {
                ch == '\n' -> sb.append(ch)
                ch.code in 0x20..0x7E -> sb.append(ch)
                ch.code in 0xA0..0xFF -> sb.append(ch)
                else -> sb.append(' ')
            }
        }
        return sb.toString()
    }

    private enum class ResumeTextStyle {
        REGULAR,
        BOLD,
        ITALIC
    }

    private sealed class ResumeDrawOp {
        data class Text(
            val x: Float,
            val y: Float,
            val text: String,
            val sizePt: Float,
            val style: ResumeTextStyle,
            val rgb: Triple<Int, Int, Int>,
            val alignRight: Boolean = false
        ) : ResumeDrawOp()

        data class Line(
            val x1: Float,
            val y1: Float,
            val x2: Float,
            val y2: Float,
            val widthPt: Float,
            val rgb: Triple<Int, Int, Int>
        ) : ResumeDrawOp()
    }

    private fun parseHexRgb(
        hex: String,
        fallback: Triple<Int, Int, Int> = Triple(31, 41, 55)
    ): Triple<Int, Int, Int> {
        val clean = hex.trim().removePrefix("#")
        if (clean.length != 6) return fallback
        val r = clean.substring(0, 2).toIntOrNull(16) ?: return fallback
        val g = clean.substring(2, 4).toIntOrNull(16) ?: return fallback
        val b = clean.substring(4, 6).toIntOrNull(16) ?: return fallback
        return Triple(r, g, b)
    }

    private fun estimateHelveticaWidthPt(text: String, sizePt: Float, style: ResumeTextStyle): Float {
        var units = 0f
        for (ch in text) {
            units += when (ch) {
                ' ', 'i', 'l', 'I', '.', ',', ':', ';', '!', '|', '\'', '`' -> 0.29f
                'f', 'j', 'r', 't', '(', ')', '[', ']', '-', '/' -> 0.36f
                'm', 'w', 'M', 'W', '@', '%' -> 0.84f
                in 'A'..'Z' -> 0.68f
                else -> 0.55f
            }
        }
        val weightFactor = if (style == ResumeTextStyle.BOLD) 1.05f else 1.0f
        return units * sizePt * weightFactor
    }

    private fun wrapTextToWidth(
        rawLine: String,
        maxWidthPt: Float,
        sizePt: Float,
        style: ResumeTextStyle
    ): List<String> {
        val trimmed = rawLine.trim()
        if (trimmed.isEmpty()) return emptyList()
        val words = trimmed.split(Regex("\\s+"))
        val out = mutableListOf<String>()
        var current = ""
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (estimateHelveticaWidthPt(candidate, sizePt, style) <= maxWidthPt || current.isEmpty()) {
                current = candidate
            } else {
                out.add(current)
                current = word
            }
        }
        if (current.isNotEmpty()) out.add(current)
        return out
    }

    private fun buildResumeBlueprint(): ResumeRequest = ResumeRequest(
        fullName = "Your Full Name",
        roleTitle = "Target Role / Professional Title",
        contactLine = "email@example.com | (555) 123-4567 | City, State | linkedin.com/in/yourname",
        summary = "Write a concise 2-3 sentence summary highlighting your core experience, technical strengths, and measurable impact.",
        experiences = listOf(
            ResumeExperienceItem(
                id = "bp_exp_1",
                title = "Work Title",
                company = "Company Name",
                startMonth = "Mar",
                startYear = "2022",
                isPresent = true,
                description = "- Lead key initiatives and deliver measurable business results.\n- Collaborate cross-functionally to ship reliable, scalable solutions."
            )
        ),
        educations = listOf(
            ResumeEducationItem(
                id = "bp_edu_1",
                degree = "Degree / Program",
                institution = "University or Institution",
                startMonth = "Sep",
                startYear = "2018",
                endMonth = "May",
                endYear = "2022",
                details = "GPA, honors, or relevant coursework"
            )
        ),
        skills = "Skill One, Skill Two, Skill Three, Skill Four, Skill Five",
        accentHex = "#64748B"
    )

    private fun layoutResumePages(
        req: ResumeRequest,
        useBlueprintWhenEmpty: Boolean
    ): List<List<ResumeDrawOp>> {
        val isBlueprint = useBlueprintWhenEmpty && !req.hasAnyContent()
        val active = if (isBlueprint) buildResumeBlueprint() else req

        val pageWidth = 595f
        val pageHeight = 842f
        val marginX = 44f
        val rightX = pageWidth - marginX
        val contentWidth = rightX - marginX
        val topMargin = 50f
        val bottomMargin = 48f

        val accentRgb = if (isBlueprint) Triple(148, 163, 184) else parseHexRgb(active.accentHex)
        val inkDark = if (isBlueprint) Triple(148, 163, 184) else Triple(20, 18, 31)
        val inkBody = if (isBlueprint) Triple(160, 174, 192) else Triple(38, 35, 50)
        val inkMuted = if (isBlueprint) Triple(175, 186, 200) else Triple(88, 83, 102)
        val subtleRule = if (isBlueprint) Triple(226, 232, 240) else Triple(216, 220, 230)

        val pages = mutableListOf<MutableList<ResumeDrawOp>>(mutableListOf())
        var curPage = pages.first()
        var y = topMargin

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > pageHeight - bottomMargin) {
                curPage = mutableListOf()
                pages.add(curPage)
                y = topMargin
            }
        }

        fun drawSectionHeader(title: String) {
            ensureSpace(34f)
            curPage.add(
                ResumeDrawOp.Text(
                    x = marginX,
                    y = y,
                    text = title.uppercase(),
                    sizePt = 10.5f,
                    style = ResumeTextStyle.BOLD,
                    rgb = accentRgb
                )
            )
            y += 5f
            curPage.add(
                ResumeDrawOp.Line(
                    x1 = marginX,
                    y1 = y,
                    x2 = rightX,
                    y2 = y,
                    widthPt = 0.75f,
                    rgb = subtleRule
                )
            )
            y += 14f
        }

        fun drawWrappedBody(
            rawText: String,
            sizePt: Float = 10f,
            lineStep: Float = 13.8f,
            color: Triple<Int, Int, Int> = inkBody
        ) {
            for (rawLine in rawText.lines()) {
                val trimmed = rawLine.trim()
                if (trimmed.isEmpty()) {
                    y += 4f
                    continue
                }
                val isBullet = trimmed.startsWith("-") || trimmed.startsWith("*") || trimmed.startsWith("•")
                if (isBullet) {
                    val bulletBody = trimmed.drop(1).trim()
                    val wrapped = wrapTextToWidth(bulletBody, contentWidth - 14f, sizePt, ResumeTextStyle.REGULAR)
                    wrapped.forEachIndexed { idx, line ->
                        ensureSpace(lineStep)
                        if (idx == 0) {
                            curPage.add(
                                ResumeDrawOp.Text(
                                    x = marginX + 2f,
                                    y = y,
                                    text = "-",
                                    sizePt = sizePt,
                                    style = ResumeTextStyle.BOLD,
                                    rgb = accentRgb
                                )
                            )
                        }
                        curPage.add(
                            ResumeDrawOp.Text(
                                x = marginX + 12f,
                                y = y,
                                text = line,
                                sizePt = sizePt,
                                style = ResumeTextStyle.REGULAR,
                                rgb = color
                            )
                        )
                        y += lineStep
                    }
                } else {
                    val wrapped = wrapTextToWidth(trimmed, contentWidth, sizePt, ResumeTextStyle.REGULAR)
                    for (line in wrapped) {
                        ensureSpace(lineStep)
                        curPage.add(
                            ResumeDrawOp.Text(
                                x = marginX,
                                y = y,
                                text = line,
                                sizePt = sizePt,
                                style = ResumeTextStyle.REGULAR,
                                rgb = color
                            )
                        )
                        y += lineStep
                    }
                }
            }
        }

        // Header block
        val hasHeader = active.fullName.isNotBlank() || active.roleTitle.isNotBlank() || active.contactLine.isNotBlank()
        if (hasHeader) {
            if (active.fullName.isNotBlank()) {
                for (line in wrapTextToWidth(active.fullName, contentWidth, 22f, ResumeTextStyle.BOLD)) {
                    ensureSpace(24f)
                    curPage.add(
                        ResumeDrawOp.Text(
                            x = marginX,
                            y = y,
                            text = line,
                            sizePt = 22f,
                            style = ResumeTextStyle.BOLD,
                            rgb = inkDark
                        )
                    )
                    y += 22f
                }
            }
            if (active.roleTitle.isNotBlank()) {
                for (line in wrapTextToWidth(active.roleTitle, contentWidth, 12.5f, ResumeTextStyle.BOLD)) {
                    ensureSpace(16f)
                    curPage.add(
                        ResumeDrawOp.Text(
                            x = marginX,
                            y = y,
                            text = line,
                            sizePt = 12.5f,
                            style = ResumeTextStyle.BOLD,
                            rgb = accentRgb
                        )
                    )
                    y += 16f
                }
            }
            if (active.contactLine.isNotBlank()) {
                for (line in wrapTextToWidth(active.contactLine, contentWidth, 9.5f, ResumeTextStyle.REGULAR)) {
                    ensureSpace(13f)
                    curPage.add(
                        ResumeDrawOp.Text(
                            x = marginX,
                            y = y,
                            text = line,
                            sizePt = 9.5f,
                            style = ResumeTextStyle.REGULAR,
                            rgb = inkMuted
                        )
                    )
                    y += 13f
                }
            }
            y += 2f
            curPage.add(
                ResumeDrawOp.Line(
                    x1 = marginX,
                    y1 = y,
                    x2 = rightX,
                    y2 = y,
                    widthPt = 1.6f,
                    rgb = accentRgb
                )
            )
            y += 20f
        }

        // Professional Summary
        if (active.summary.isNotBlank()) {
            drawSectionHeader("Professional Summary")
            drawWrappedBody(active.summary)
            y += 10f
        }

        // Work Experience
        val filledExperiences = active.experiences.filter { it.hasContent() }
        if (filledExperiences.isNotEmpty()) {
            drawSectionHeader("Work Experience")
            filledExperiences.forEachIndexed { idx, exp ->
                ensureSpace(32f)
                val dateRange = formatMonthYearRange(
                    exp.startMonth, exp.startYear, exp.endMonth, exp.endYear, exp.isPresent
                )
                val dateWidth = if (dateRange.isNotEmpty()) {
                    estimateHelveticaWidthPt(dateRange, 9.5f, ResumeTextStyle.BOLD) + 12f
                } else 0f
                val headingLeft = buildString {
                    append(exp.title.trim())
                    if (exp.company.isNotBlank()) {
                        if (isNotEmpty()) append(" | ")
                        append(exp.company.trim())
                    }
                }.ifBlank { "Role" }
                val availableLeft = (contentWidth - dateWidth).coerceAtLeast(180f)
                val headingLines = wrapTextToWidth(headingLeft, availableLeft, 11f, ResumeTextStyle.BOLD)
                headingLines.forEachIndexed { lineIdx, line ->
                    ensureSpace(15f)
                    curPage.add(
                        ResumeDrawOp.Text(
                            x = marginX,
                            y = y,
                            text = line,
                            sizePt = 11f,
                            style = ResumeTextStyle.BOLD,
                            rgb = inkDark
                        )
                    )
                    if (lineIdx == 0 && dateRange.isNotEmpty()) {
                        curPage.add(
                            ResumeDrawOp.Text(
                                x = rightX,
                                y = y,
                                text = dateRange,
                                sizePt = 9.5f,
                                style = ResumeTextStyle.BOLD,
                                rgb = inkMuted,
                                alignRight = true
                            )
                        )
                    }
                    y += 14.5f
                }
                if (exp.description.isNotBlank()) {
                    drawWrappedBody(exp.description)
                }
                if (idx < filledExperiences.lastIndex) {
                    y += 8f
                }
            }
            y += 10f
        }

        // Education
        val filledEducations = active.educations.filter { it.hasContent() }
        if (filledEducations.isNotEmpty()) {
            drawSectionHeader("Education")
            filledEducations.forEachIndexed { idx, edu ->
                ensureSpace(28f)
                val dateRange = formatMonthYearRange(
                    edu.startMonth, edu.startYear, edu.endMonth, edu.endYear, edu.isPresent
                )
                val dateWidth = if (dateRange.isNotEmpty()) {
                    estimateHelveticaWidthPt(dateRange, 9.5f, ResumeTextStyle.BOLD) + 12f
                } else 0f
                val headingLeft = buildString {
                    append(edu.degree.trim())
                    if (edu.institution.isNotBlank()) {
                        if (isNotEmpty()) append(" | ")
                        append(edu.institution.trim())
                    }
                }.ifBlank { "Education" }
                val availableLeft = (contentWidth - dateWidth).coerceAtLeast(180f)
                val headingLines = wrapTextToWidth(headingLeft, availableLeft, 11f, ResumeTextStyle.BOLD)
                headingLines.forEachIndexed { lineIdx, line ->
                    ensureSpace(15f)
                    curPage.add(
                        ResumeDrawOp.Text(
                            x = marginX,
                            y = y,
                            text = line,
                            sizePt = 11f,
                            style = ResumeTextStyle.BOLD,
                            rgb = inkDark
                        )
                    )
                    if (lineIdx == 0 && dateRange.isNotEmpty()) {
                        curPage.add(
                            ResumeDrawOp.Text(
                                x = rightX,
                                y = y,
                                text = dateRange,
                                sizePt = 9.5f,
                                style = ResumeTextStyle.BOLD,
                                rgb = inkMuted,
                                alignRight = true
                            )
                        )
                    }
                    y += 14.5f
                }
                if (edu.details.isNotBlank()) {
                    drawWrappedBody(edu.details, sizePt = 9.8f, lineStep = 13.5f, color = inkMuted)
                }
                if (idx < filledEducations.lastIndex) {
                    y += 7f
                }
            }
            y += 10f
        }

        // Skills
        if (active.skills.isNotBlank()) {
            drawSectionHeader("Skills")
            drawWrappedBody(active.skills)
        }

        return pages
    }

    /**
     * Renders crisp A4 preview page bitmaps matching the exact layout & page breaks of [generateResumePdf].
     * When all fields are empty and [useBlueprintWhenEmpty] is true, draws a subtle blueprint preview
     * while keeping all user input fields completely blank.
     */
    fun renderResumePreviewPages(
        req: ResumeRequest,
        widthPx: Int = 794,
        heightPx: Int = 1123,
        useBlueprintWhenEmpty: Boolean = true
    ): List<Bitmap> {
        val pages = layoutResumePages(req, useBlueprintWhenEmpty = useBlueprintWhenEmpty)
        val scale = widthPx / 595f
        val sansRegular = android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.NORMAL)
        val sansBold = android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.BOLD)
        val sansItalic = android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.ITALIC)

        return pages.map { ops ->
            val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.drawColor(Color.WHITE)
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG)

            for (op in ops) {
                when (op) {
                    is ResumeDrawOp.Text -> {
                        textPaint.color = Color.rgb(op.rgb.first, op.rgb.second, op.rgb.third)
                        textPaint.textSize = op.sizePt * scale
                        textPaint.typeface = when (op.style) {
                            ResumeTextStyle.REGULAR -> sansRegular
                            ResumeTextStyle.BOLD -> sansBold
                            ResumeTextStyle.ITALIC -> sansItalic
                        }
                        textPaint.textAlign = if (op.alignRight) Paint.Align.RIGHT else Paint.Align.LEFT
                        canvas.drawText(op.text, op.x * scale, op.y * scale, textPaint)
                    }
                    is ResumeDrawOp.Line -> {
                        linePaint.color = Color.rgb(op.rgb.first, op.rgb.second, op.rgb.third)
                        linePaint.strokeWidth = (op.widthPt * scale).coerceAtLeast(1f)
                        canvas.drawLine(op.x1 * scale, op.y1 * scale, op.x2 * scale, op.y2 * scale, linePaint)
                    }
                }
            }
            bmp
        }
    }

    /**
     * Generates a genuine multi-page, selectable-text ATS-friendly A4 PDF using PDFBox.
     */
    fun generateResumePdf(req: ResumeRequest): ByteArray {
        val pageHeight = 842f
        val pages = layoutResumePages(req, useBlueprintWhenEmpty = false)
        return PDDocument().use { doc ->
            doc.documentInformation.title = "${req.fullName.trim().ifBlank { "ATS Resume" }} - Resume"
            doc.documentInformation.creator = "OmniKit"

            for (ops in pages) {
                val page = PDPage(PDRectangle(595f, pageHeight))
                doc.addPage(page)
                PDPageContentStream(doc, page).use { cs ->
                    for (op in ops) {
                        when (op) {
                            is ResumeDrawOp.Text -> {
                                val safe = sanitizePdfText(op.text)
                                if (safe.isEmpty()) continue
                                val font = when (op.style) {
                                    ResumeTextStyle.REGULAR -> PDType1Font.HELVETICA
                                    ResumeTextStyle.BOLD -> PDType1Font.HELVETICA_BOLD
                                    ResumeTextStyle.ITALIC -> PDType1Font.HELVETICA_OBLIQUE
                                }
                                val drawX = if (op.alignRight) {
                                    val w = runCatching { font.getStringWidth(safe) / 1000f * op.sizePt }
                                        .getOrElse { estimateHelveticaWidthPt(safe, op.sizePt, op.style) }
                                    (op.x - w).coerceAtLeast(44f)
                                } else {
                                    op.x
                                }
                                val pdfY = pageHeight - op.y
                                cs.beginText()
                                cs.setFont(font, op.sizePt)
                                cs.setNonStrokingColor(op.rgb.first, op.rgb.second, op.rgb.third)
                                cs.newLineAtOffset(drawX, pdfY)
                                cs.showText(safe)
                                cs.endText()
                            }
                            is ResumeDrawOp.Line -> {
                                cs.setStrokingColor(op.rgb.first, op.rgb.second, op.rgb.third)
                                cs.setLineWidth(op.widthPt)
                                cs.moveTo(op.x1, pageHeight - op.y1)
                                cs.lineTo(op.x2, pageHeight - op.y2)
                                cs.stroke()
                            }
                        }
                    }
                }
            }
            val baos = ByteArrayOutputStream()
            doc.save(baos)
            baos.toByteArray()
        }
    }
}
