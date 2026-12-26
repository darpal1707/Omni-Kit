package com.omnikit.app.ui.tools

import android.graphics.Bitmap
import android.graphics.RectF
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.omnikit.app.engines.FileEngine
import com.omnikit.app.engines.ImageExtendedEngine
import com.omnikit.app.engines.PdfComparePageResult
import com.omnikit.app.engines.PdfEngine
import com.omnikit.app.engines.PdfExtendedEngine
import com.omnikit.app.engines.PdfMetadataInfo
import com.omnikit.app.engines.PdfSizeBreakdown
import com.omnikit.app.engines.PdfStructureReport
import com.omnikit.app.engines.PdfWordCountReport
import com.omnikit.app.model.DroppedPayload
import com.omnikit.app.model.ToolDefinition
import com.omnikit.app.ui.components.CopyShareRow
import com.omnikit.app.ui.components.ElasticButton
import com.omnikit.app.ui.components.ElasticPill
import com.omnikit.app.ui.components.ExpressiveProcessingBanner
import com.omnikit.app.ui.components.MetricPill
import com.omnikit.app.ui.components.SkeletonHandoffContainer
import com.omnikit.app.ui.components.TapPillGlideSegmentBar
import com.omnikit.app.util.FileExportHelper
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.rendering.PDFRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

internal val PDF_EXTENDED_MODES = setOf(
    "pdf_reorder", "pdf_reverse", "pdf_odd_even", "pdf_interleave",
    "pdf_nup", "pdf_booklet", "pdf_crop", "pdf_resize", "pdf_margins", "pdf_presentation",
    "pdf_annotate", "pdf_redact", "pdf_remove_watermark", "pdf_header_footer",
    "pdf_add_date", "pdf_bates", "pdf_flatten",
    "pdf_metadata", "pdf_remove_metadata", "pdf_size_analyzer", "pdf_extract_images",
    "pdf_screenshot", "pdf_compare", "pdf_structure", "pdf_page_counter",
    "pdf_page_dimensions", "pdf_version", "pdf_fonts", "pdf_attachments",
    "pdf_color_space", "pdf_word_counter",
    "pdf_to_webp", "pdf_to_jpg", "pdf_to_png", "pdf_to_html",
    "text_to_pdf", "markdown_to_pdf", "docx_to_pdf", "pptx_to_pdf", "xlsx_to_pdf",
    "html_to_pdf", "latex_to_pdf",
    "pdf_change_password", "pdf_restrict"
)

private const val DEFAULT_MARKDOWN = """# Project Brief

Welcome to **OmniKit** — 100% offline Markdown to PDF.

## Key Highlights
- Selectable vector PDF text output
- Headings, lists, blockquotes and code blocks
- Zero uploads or cloud servers

> Everything runs privately on your Android device.

```kotlin
fun greet(name: String) = "Hello, ${'$'}name!"
```
"""

private const val DEFAULT_HTML = """<h1>Quarterly Report</h1>
<p>Clean, sanitized HTML converted into a paginated PDF on-device.</p>
<h2>Milestones</h2>
<ul>
  <li>100% local rendering with PDFBox</li>
  <li>Zero tracking or network requests</li>
</ul>
<blockquote>Privacy by architecture, not policy.</blockquote>
"""

private val DEFAULT_LATEX = """\documentclass{article}
\title{Euler's Identity and Series Notes}
\author{OmniKit LaTeX Engine}
\date{2026}
\begin{document}
\maketitle

\section{Introduction}
This document is compiled locally into a selectable-text PDF directly on Android.

\section{Fundamental Equations}
\begin{equation}
e^{i\pi} + 1 = 0 \quad \text{and} \quad \sum_{n=1}^{\infty} \frac{1}{n^2} = \frac{\pi^2}{6}
\end{equation}

\subsection{Key Properties}
\begin{itemize}
\item Relates $\pi$, ${'$'}e$, ${'$'}i$, $1$, and $0$ in a single identity.
\item Supports $\alpha, \beta, \gamma, \int, \sqrt{x}, \le, \ge, \rightarrow$.
\end{itemize}
\end{document}
"""

@Composable
fun PdfExtendedWorkspace(
    tool: ToolDefinition,
    droppedPayload: DroppedPayload?,
    previewThumbnailsOverride: List<Bitmap>? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val mode = tool.mode

    var pdfUri by remember(tool.id) {
        mutableStateOf(
            droppedPayload?.uriString?.takeIf { droppedPayload.mimeType == "application/pdf" }?.let { Uri.parse(it) }
        )
    }
    var secondPdfUri by remember(tool.id) { mutableStateOf<Uri?>(null) }
    var docUri by remember(tool.id) { mutableStateOf<Uri?>(null) }
    var pdfBytes by remember(tool.id) { mutableStateOf<ByteArray?>(null) }
    var secondPdfBytes by remember(tool.id) { mutableStateOf<ByteArray?>(null) }
    var docFileName by remember(tool.id) { mutableStateOf("document.pdf") }
    var thumbnails by remember(tool.id) { mutableStateOf(previewThumbnailsOverride ?: emptyList()) }
    var secondThumbnails by remember(tool.id) { mutableStateOf<List<Bitmap>>(emptyList()) }
    var fullScreenTileIndex by remember(tool.id) { mutableStateOf<Int?>(null) }
    var busy by remember(tool.id) { mutableStateOf(false) }
    var statusText by remember(tool.id) { mutableStateOf("") }

    // Page org state
    var pageOrder by remember(tool.id) {
        mutableStateOf(previewThumbnailsOverride?.let { (1..it.size).toList() } ?: emptyList())
    }
    var keepOdd by remember(tool.id) { mutableStateOf(true) }
    var reverseBack by remember(tool.id) { mutableStateOf(true) }
    var nupCount by remember(tool.id) { mutableIntStateOf(4) }
    var paperSize by remember(tool.id) { mutableStateOf("A4") }
    var autoTrimCrop by remember(tool.id) { mutableStateOf(false) }
    var marginTop by remember(tool.id) { mutableFloatStateOf(36f) }
    var marginRight by remember(tool.id) { mutableFloatStateOf(36f) }
    var marginBottom by remember(tool.id) { mutableFloatStateOf(36f) }
    var marginLeft by remember(tool.id) { mutableFloatStateOf(36f) }

    // Presentation / screenshot / annotate / compare state
    var activePageIdx by remember(tool.id) { mutableIntStateOf(0) }
    var slideScale by remember(tool.id) { mutableFloatStateOf(1f) }
    var slideOffset by remember(tool.id) { mutableStateOf(Offset.Zero) }
    val slideTransform = rememberTransformableState { z, pan, _ ->
        slideScale = (slideScale * z).coerceIn(1f, 4f)
        slideOffset = if (slideScale <= 1.02f) Offset.Zero else slideOffset + pan
    }
    var regLeft by remember(tool.id) { mutableFloatStateOf(0.1f) }
    var regTop by remember(tool.id) { mutableFloatStateOf(0.15f) }
    var regW by remember(tool.id) { mutableFloatStateOf(0.8f) }
    var regH by remember(tool.id) { mutableFloatStateOf(0.25f) }

    // Annotate / Redact / Stamps / Metadata / Security state
    var annotKind by remember(tool.id) { mutableStateOf("Highlight") }
    var annotText by remember(tool.id) { mutableStateOf("Reviewed") }
    var redactTerms by remember(tool.id) { mutableStateOf("") }
    var redactUseBox by remember(tool.id) { mutableStateOf(false) }
    var wmKeyword by remember(tool.id) { mutableStateOf("CONFIDENTIAL") }
    var hfTL by remember(tool.id) { mutableStateOf("{filename}") }
    var hfTC by remember(tool.id) { mutableStateOf("") }
    var hfTR by remember(tool.id) { mutableStateOf("{date}") }
    var hfBL by remember(tool.id) { mutableStateOf("") }
    var hfBC by remember(tool.id) { mutableStateOf("Page {page} of {total}") }
    var hfBR by remember(tool.id) { mutableStateOf("") }
    var dateFormat by remember(tool.id) { mutableStateOf("yyyy-MM-dd") }
    var dateText by remember(tool.id) { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())) }
    var stampCorner by remember(tool.id) { mutableStateOf("Bottom Right") }
    var batesPrefix by remember(tool.id) { mutableStateOf("ACME-") }
    var batesSuffix by remember(tool.id) { mutableStateOf("") }
    var batesStart by remember(tool.id) { mutableStateOf("1") }
    var batesDigits by remember(tool.id) { mutableIntStateOf(6) }
    var metaInfo by remember(tool.id) { mutableStateOf(PdfMetadataInfo()) }

    var curPwd by remember(tool.id) { mutableStateOf("") }
    var newUserPwd by remember(tool.id) { mutableStateOf("") }
    var newOwnerPwd by remember(tool.id) { mutableStateOf("") }
    var allowPrint by remember(tool.id) { mutableStateOf(true) }
    var allowCopy by remember(tool.id) { mutableStateOf(false) }
    var allowModify by remember(tool.id) { mutableStateOf(false) }
    var allowFillForms by remember(tool.id) { mutableStateOf(true) }
    var allowAnnotate by remember(tool.id) { mutableStateOf(false) }

    // Inspection outputs
    var structReport by remember(tool.id) { mutableStateOf<PdfStructureReport?>(null) }
    var sizeReport by remember(tool.id) { mutableStateOf<PdfSizeBreakdown?>(null) }
    var wordReport by remember(tool.id) { mutableStateOf<PdfWordCountReport?>(null) }
    var attachments by remember(tool.id) { mutableStateOf<List<Pair<String, ByteArray>>>(emptyList()) }
    var extractedImages by remember(tool.id) { mutableStateOf<List<Pair<String, ByteArray>>>(emptyList()) }
    var comparePages by remember(tool.id) { mutableStateOf<List<PdfComparePageResult>>(emptyList()) }
    var compareDiffMode by remember(tool.id) { mutableStateOf(false) }
    var compareSplit by remember(tool.id) { mutableFloatStateOf(0.5f) }
    var htmlOutput by remember(tool.id) { mutableStateOf("") }
    var renderDpi by remember(tool.id) { mutableIntStateOf(150) }
    var renderQuality by remember(tool.id) { mutableIntStateOf(88) }

    // Authoring-to-PDF text editors + live preview
    var editorText by remember(tool.id) {
        mutableStateOf(
            when (mode) {
                "markdown_to_pdf" -> DEFAULT_MARKDOWN
                "html_to_pdf" -> DEFAULT_HTML
                "latex_to_pdf" -> DEFAULT_LATEX
                else -> "OmniKit — Plain Text to PDF\n\nType or paste any text here to generate a clean, selectable-text PDF completely offline."
            }
        )
    }
    var editorFontSize by remember(tool.id) { mutableFloatStateOf(11f) }
    var generatedPdfBytes by remember(tool.id) { mutableStateOf<ByteArray?>(null) }
    var generatedPreviewBmp by remember(tool.id) { mutableStateOf<Bitmap?>(null) }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { u ->
        if (u != null) pdfUri = u
    }
    val secondPdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { u ->
        if (u != null) secondPdfUri = u
    }
    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { u ->
        if (u != null) docUri = u
    }

    // Load primary PDF bytes & inspection data whenever pdfUri changes
    LaunchedEffect(pdfUri, mode) {
        val u = pdfUri ?: return@LaunchedEffect
        busy = true
        statusText = ""
        withContext(Dispatchers.IO) {
            runCatching {
                docFileName = FileExportHelper.resolveDisplayName(context, u) ?: "document.pdf"
                val bytes = PdfExtendedEngine.readUriBytes(context, u)
                pdfBytes = bytes
                val thumbs = PdfEngine.renderPageThumbnails(context, u, maxPages = 30, thumbWidth = 360).getOrDefault(emptyList())
                thumbnails = thumbs
                pageOrder = (1..thumbs.size).toList()
                activePageIdx = 0

                when (mode) {
                    "pdf_metadata", "pdf_remove_metadata" -> metaInfo = PdfExtendedEngine.readMetadata(bytes)
                    "pdf_structure", "pdf_page_counter", "pdf_page_dimensions",
                    "pdf_version", "pdf_fonts", "pdf_color_space" -> structReport = PdfExtendedEngine.inspectStructure(bytes)
                    "pdf_size_analyzer" -> sizeReport = PdfExtendedEngine.analyzeSize(bytes)
                    "pdf_attachments" -> attachments = PdfExtendedEngine.extractAttachments(bytes)
                    "pdf_word_counter" -> wordReport = PdfExtendedEngine.countWords(bytes)
                    "pdf_to_html" -> htmlOutput = PdfExtendedEngine.pdfToSemanticHtml(bytes, docFileName.substringBeforeLast('.'))
                    "pdf_extract_images" -> extractedImages = ImageExtendedEngine.extractImagesFromPdf(context, u).getOrDefault(emptyList())
                }
            }.onFailure { err ->
                statusText = err.message ?: "Failed to read PDF"
            }
        }
        busy = false
    }

    // Load second PDF for interleave / compare
    LaunchedEffect(secondPdfUri, pdfBytes, mode) {
        val u2 = secondPdfUri ?: return@LaunchedEffect
        withContext(Dispatchers.IO) {
            runCatching {
                val b2 = PdfExtendedEngine.readUriBytes(context, u2)
                secondPdfBytes = b2
                secondThumbnails = PdfEngine.renderPageThumbnails(context, u2, maxPages = 30, thumbWidth = 320).getOrDefault(emptyList())
                val b1 = pdfBytes
                if (mode == "pdf_compare" && b1 != null) {
                    comparePages = PdfExtendedEngine.comparePdfs(b1, b2)
                    activePageIdx = 0
                }
            }.onFailure { statusText = it.message ?: "Failed to load second PDF" }
        }
    }

    // Live PDF preview for Text / Markdown / HTML / LaTeX editors
    val isTextAuthorMode = mode in setOf("text_to_pdf", "markdown_to_pdf", "html_to_pdf", "latex_to_pdf")
    LaunchedEffect(editorText, paperSize, editorFontSize, mode) {
        if (!isTextAuthorMode) return@LaunchedEffect
        withContext(Dispatchers.Default) {
            runCatching {
                val bytes = when (mode) {
                    "markdown_to_pdf" -> PdfExtendedEngine.markdownToPdf(editorText, paperSize)
                    "html_to_pdf" -> PdfExtendedEngine.htmlToPdf(editorText, paperSize)
                    "latex_to_pdf" -> PdfExtendedEngine.latexToPdf(editorText, paperSize)
                    else -> PdfExtendedEngine.textToPdf(editorText, paperSize, editorFontSize)
                }
                generatedPdfBytes = bytes
                PDDocument.load(bytes).use { doc ->
                    generatedPreviewBmp = PDFRenderer(doc).renderImageWithDPI(0, 110f)
                }
            }
        }
    }

    // Office file conversion (DOCX / PPTX / XLSX / CSV)
    val isOfficeMode = mode in setOf("docx_to_pdf", "pptx_to_pdf", "xlsx_to_pdf")
    LaunchedEffect(docUri, mode) {
        val u = docUri ?: return@LaunchedEffect
        if (!isOfficeMode) return@LaunchedEffect
        busy = true
        statusText = ""
        withContext(Dispatchers.IO) {
            runCatching {
                val name = FileExportHelper.resolveDisplayName(context, u) ?: "document"
                docFileName = name
                val raw = PdfExtendedEngine.readUriBytes(context, u)
                val pdf = when (mode) {
                    "docx_to_pdf" -> PdfExtendedEngine.docxToPdf(raw)
                    "pptx_to_pdf" -> PdfExtendedEngine.pptxToPdf(raw)
                    else -> PdfExtendedEngine.excelOrCsvToPdf(raw, name)
                }
                generatedPdfBytes = pdf
                PDDocument.load(pdf).use { doc ->
                    generatedPreviewBmp = PDFRenderer(doc).renderImageWithDPI(0, 120f)
                    statusText = "Converted ${doc.numberOfPages} page(s) locally!"
                }
            }.onFailure { err ->
                statusText = err.message ?: "Unable to convert file"
            }
        }
        busy = false
    }

    fun exportAndSharePdf(bytes: ByteArray, suffix: String) {
        val outName = FileExportHelper.buildSuffixedFileName(docFileName, suffix, "pdf")
        val f = FileExportHelper.exportFile(context, outName, bytes)
        FileExportHelper.shareFile(context, f, "application/pdf")
        Toast.makeText(context, "Exported $outName locally!", Toast.LENGTH_SHORT).show()
    }

    // Build context-aware live visual preview tiles for EVERY PDF-backed mode
    val previewTiles = remember(
        mode, thumbnails, secondThumbnails, pageOrder, keepOdd, reverseBack,
        nupCount, paperSize, autoTrimCrop, marginTop, marginRight, marginBottom, marginLeft,
        activePageIdx, annotKind, annotText, regLeft, regTop, regW, regH,
        redactTerms, redactUseBox, batesPrefix, batesSuffix, batesStart, batesDigits,
        dateText, stampCorner, hfTL, hfTC, hfTR, hfBL, hfBC, hfBR, docFileName,
        structReport, sizeReport, wordReport
    ) {
        buildExtendedPreviewTiles(
            mode = mode,
            thumbnails = thumbnails,
            secondThumbnails = secondThumbnails,
            pageOrder = pageOrder,
            keepOdd = keepOdd,
            reverseBack = reverseBack,
            nupCount = nupCount,
            paperSize = paperSize,
            autoTrimCrop = autoTrimCrop,
            marginTop = marginTop,
            marginRight = marginRight,
            marginBottom = marginBottom,
            marginLeft = marginLeft,
            activePageIdx = activePageIdx,
            annotKind = annotKind,
            annotText = annotText,
            regLeft = regLeft,
            regTop = regTop,
            regW = regW,
            regH = regH,
            redactUseBox = redactUseBox,
            batesPrefix = batesPrefix,
            batesSuffix = batesSuffix,
            batesStart = batesStart.toIntOrNull() ?: 1,
            batesDigits = batesDigits,
            dateText = dateText,
            stampCorner = stampCorner,
            hfHeader = listOf(hfTL, hfTC, hfTR).filter { it.isNotBlank() }.joinToString("  ·  "),
            hfFooter = listOf(hfBL, hfBC, hfBR).filter { it.isNotBlank() }.joinToString("  ·  "),
            docFileName = docFileName,
            structReport = structReport,
            sizeReport = sizeReport,
            wordReport = wordReport
        )
    }

    fullScreenTileIndex?.let { activeIdx ->
        if (activeIdx in previewTiles.indices) {
            PdfExtendedFullScreenDialog(
                tiles = previewTiles,
                currentIndex = activeIdx,
                onNavigate = { fullScreenTileIndex = it.coerceIn(0, previewTiles.lastIndex) },
                onDismiss = { fullScreenTileIndex = null }
            )
        }
    }

    val showTopPreviewStrip = !isTextAuthorMode && !isOfficeMode &&
        mode != "pdf_presentation" &&
        !(mode == "pdf_compare" && comparePages.isNotEmpty())

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Picker Header
        if (!isTextAuthorMode) {
            item {
                when {
                    mode == "pdf_interleave" -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ElasticButton(
                            text = if (pdfBytes != null) "Front PDF ✓" else "Pick Front PDF",
                            icon = Icons.Rounded.PictureAsPdf,
                            modifier = Modifier.weight(1f),
                            onClick = { pdfPicker.launch("application/pdf") }
                        )
                        ElasticButton(
                            text = if (secondPdfBytes != null) "Back PDF ✓" else "Pick Back PDF",
                            icon = Icons.Rounded.PictureAsPdf,
                            tonal = true,
                            modifier = Modifier.weight(1f),
                            onClick = { secondPdfPicker.launch("application/pdf") }
                        )
                    }
                    mode == "pdf_compare" -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ElasticButton(
                            text = if (pdfBytes != null) "PDF A ✓" else "Pick PDF A",
                            icon = Icons.Rounded.PictureAsPdf,
                            modifier = Modifier.weight(1f),
                            onClick = { pdfPicker.launch("application/pdf") }
                        )
                        ElasticButton(
                            text = if (secondPdfBytes != null) "PDF B ✓" else "Pick PDF B",
                            icon = Icons.Rounded.PictureAsPdf,
                            tonal = true,
                            modifier = Modifier.weight(1f),
                            onClick = { secondPdfPicker.launch("application/pdf") }
                        )
                    }
                    isOfficeMode -> ElasticButton(
                        text = when (mode) {
                            "docx_to_pdf" -> "Pick Word Document (.docx)"
                            "pptx_to_pdf" -> "Pick PowerPoint (.pptx)"
                            else -> "Pick Excel (.xlsx) or CSV"
                        },
                        icon = Icons.Rounded.Description,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { docPicker.launch("*/*") }
                    )
                    else -> ElasticButton(
                        text = if (pdfBytes != null || previewThumbnailsOverride != null) "Change PDF ($docFileName)" else "Pick PDF Document",
                        icon = Icons.Rounded.PictureAsPdf,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { pdfPicker.launch("application/pdf") }
                    )
                }
            }
        }

        if (busy) {
            item { ExpressiveProcessingBanner("Rendering PDF preview on-device…") }
        }

        if (statusText.isNotEmpty()) {
            item {
                MetricPill("Status", statusText, Modifier.fillMaxWidth())
            }
        }

        // Universal Live Visual PDF Page Preview Strip (with per-mode badges, selected/removed status & tap-to-zoom)
        if (showTopPreviewStrip && (previewTiles.isNotEmpty() || busy)) {
            item {
                PdfVisualPreviewStrip(
                    mode = mode,
                    tiles = previewTiles,
                    isLoading = busy && previewTiles.isEmpty(),
                    onTapTile = { idx ->
                        if (mode in setOf("pdf_annotate", "pdf_screenshot")) {
                            activePageIdx = idx
                        }
                        fullScreenTileIndex = idx
                    }
                )
            }
        }

        // ==================== Authoring-to-PDF (Text / Markdown / HTML / LaTeX) ====================
        if (isTextAuthorMode) {
            item {
                UtilCard(
                    when (mode) {
                        "markdown_to_pdf" -> "Markdown Source"
                        "html_to_pdf" -> "HTML Source (Sanitized)"
                        "latex_to_pdf" -> "LaTeX Source"
                        else -> "Plain Text Content"
                    }
                ) {
                    if (mode == "latex_to_pdf") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("\\section{}", "\\frac{a}{b}", "\\sqrt{x}", "\\sum_{i=1}^n", "\\int_0^1", "\\alpha")) { snippet ->
                                ElasticPill(snippet, selected = false, onClick = { editorText += " $snippet" })
                            }
                        }
                    }
                    OutlinedTextField(
                        value = editorText,
                        onValueChange = { editorText = it },
                        modifier = Modifier.fillMaxWidth().height(210.dp),
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("A4", "Letter", "Legal").forEach { ps ->
                            ElasticPill(ps, selected = paperSize == ps, onClick = { paperSize = ps })
                        }
                    }
                    if (mode == "text_to_pdf") {
                        Text("Font Size: ${editorFontSize.roundToInt()} pt", style = MaterialTheme.typography.labelMedium)
                        Slider(editorFontSize, { editorFontSize = it }, valueRange = 8f..18f)
                    }
                }
            }
            generatedPreviewBmp?.let { bmp ->
                item {
                    UtilCard("Live PDF Page 1 Preview") {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "PDF preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(14.dp)).background(Color.White)
                        )
                    }
                }
            }
            item {
                ElasticButton(
                    text = if (mode == "latex_to_pdf") "Compile & Share PDF" else "Export & Share PDF",
                    icon = Icons.Rounded.Share,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        scope.launch(Dispatchers.Default) {
                            val bytes = generatedPdfBytes ?: when (mode) {
                                "markdown_to_pdf" -> PdfExtendedEngine.markdownToPdf(editorText, paperSize)
                                "html_to_pdf" -> PdfExtendedEngine.htmlToPdf(editorText, paperSize)
                                "latex_to_pdf" -> PdfExtendedEngine.latexToPdf(editorText, paperSize)
                                else -> PdfExtendedEngine.textToPdf(editorText, paperSize, editorFontSize)
                            }
                            val f = FileExportHelper.exportFile(context, "omnikit_${tool.id}.pdf", bytes)
                            withContext(Dispatchers.Main) { FileExportHelper.shareFile(context, f, "application/pdf") }
                        }
                    }
                )
            }
        }

        // ==================== Office to PDF Preview ====================
        if (isOfficeMode && generatedPreviewBmp != null) {
            item {
                UtilCard("Converted PDF Preview") {
                    Image(
                        bitmap = generatedPreviewBmp!!.asImageBitmap(),
                        contentDescription = "Converted PDF",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().height(280.dp).clip(RoundedCornerShape(14.dp)).background(Color.White)
                    )
                    ElasticButton(
                        text = "Export & Share PDF",
                        icon = Icons.Rounded.Share,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { generatedPdfBytes?.let { exportAndSharePdf(it, "converted") } }
                    )
                }
            }
        }

        // ==================== PDF-Backed Flows ====================
        val bytes = pdfBytes ?: if (previewThumbnailsOverride != null) ByteArray(0) else null
        if (bytes != null) {
            when (mode) {
                "pdf_reorder" -> {
                    item {
                        UtilCard("Reorder Pages (${pageOrder.size} pages)") {
                            pageOrder.forEachIndexed { idx, pNum ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        thumbnails.getOrNull(pNum - 1)?.let { thumb ->
                                            Image(thumb.asImageBitmap(), contentDescription = null, modifier = Modifier.size(44.dp, 56.dp).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
                                        }
                                        Text("Position ${idx + 1}  ·  Original Page $pNum", style = MaterialTheme.typography.bodyMedium)
                                    }
                                    Row {
                                        IconButton(enabled = idx > 0, onClick = {
                                            val m = pageOrder.toMutableList()
                                            val tmp = m[idx]; m[idx] = m[idx - 1]; m[idx - 1] = tmp
                                            pageOrder = m
                                        }) { Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up") }
                                        IconButton(enabled = idx < pageOrder.lastIndex, onClick = {
                                            val m = pageOrder.toMutableList()
                                            val tmp = m[idx]; m[idx] = m[idx + 1]; m[idx + 1] = tmp
                                            pageOrder = m
                                        }) { Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down") }
                                    }
                                }
                            }
                            ElasticButton("Export Reordered PDF", icon = Icons.Rounded.Share, modifier = Modifier.fillMaxWidth(), onClick = {
                                if (bytes.isEmpty()) return@ElasticButton
                                scope.launch(Dispatchers.Default) {
                                    val out = PdfExtendedEngine.reorderPages(bytes, pageOrder)
                                    withContext(Dispatchers.Main) { exportAndSharePdf(out, "reordered") }
                                }
                            })
                        }
                    }
                }

                "pdf_reverse" -> {
                    item {
                        UtilCard("Reverse Page Order (${thumbnails.size} pages)") {
                            Text("Pages will be saved in reverse order: ${thumbnails.size} down to 1.", style = MaterialTheme.typography.bodyMedium)
                            ElasticButton("Reverse & Export PDF", icon = Icons.Rounded.Share, modifier = Modifier.fillMaxWidth(), onClick = {
                                if (bytes.isEmpty()) return@ElasticButton
                                scope.launch(Dispatchers.Default) {
                                    val out = PdfExtendedEngine.reversePages(bytes)
                                    withContext(Dispatchers.Main) { exportAndSharePdf(out, "reversed") }
                                }
                            })
                        }
                    }
                }

                "pdf_odd_even" -> {
                    item {
                        val totalP = thumbnails.size
                        val selectedPages = (1..totalP).filter { (it % 2 == 1) == keepOdd }
                        val removedPages = (1..totalP).filter { (it % 2 == 1) != keepOdd }
                        UtilCard("Extract Odd or Even Pages") {
                            TapPillGlideSegmentBar(
                                options = listOf("Odd Pages (1, 3, 5…)", "Even Pages (2, 4, 6…)"),
                                selectedIndex = if (keepOdd) 0 else 1,
                                onSelect = { keepOdd = it == 0 }
                            )
                            if (totalP > 0) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MetricPill(
                                        "Selected (${selectedPages.size})",
                                        selectedPages.joinToString(", ").ifBlank { "None" },
                                        Modifier.weight(1f)
                                    )
                                    MetricPill(
                                        "Removed (${removedPages.size})",
                                        removedPages.joinToString(", ").ifBlank { "None" },
                                        Modifier.weight(1f),
                                        accent = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            ElasticButton("Extract ${selectedPages.size} ${if (keepOdd) "Odd" else "Even"} Page(s) to PDF", icon = Icons.Rounded.Share, modifier = Modifier.fillMaxWidth(), onClick = {
                                if (bytes.isEmpty()) return@ElasticButton
                                scope.launch(Dispatchers.Default) {
                                    runCatching { PdfExtendedEngine.extractOddOrEvenPages(bytes, keepOdd) }
                                        .onSuccess { out -> withContext(Dispatchers.Main) { exportAndSharePdf(out, if (keepOdd) "odd" else "even") } }
                                        .onFailure { err -> statusText = err.message ?: "Extraction failed" }
                                }
                            })
                        }
                    }
                }

                "pdf_interleave" -> {
                    item {
                        UtilCard("Interleave Front & Back Scans") {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = reverseBack, onCheckedChange = { reverseBack = it })
                                Text("Reverse back-side scan order (typical duplex ADF)")
                            }
                            ElasticButton("Merge Interleaved PDF", icon = Icons.Rounded.Share, modifier = Modifier.fillMaxWidth(), onClick = {
                                val b2 = secondPdfBytes
                                if (b2 == null) {
                                    Toast.makeText(context, "Pick the Back PDF first", Toast.LENGTH_SHORT).show()
                                    return@ElasticButton
                                }
                                scope.launch(Dispatchers.Default) {
                                    val out = PdfExtendedEngine.interleaveFrontAndBack(bytes, b2, reverseBack)
                                    withContext(Dispatchers.Main) { exportAndSharePdf(out, "interleaved") }
                                }
                            })
                        }
                    }
                }

                "pdf_nup" -> {
                    item {
                        UtilCard("N-up Pages Per Sheet") {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(listOf(2, 4, 6, 9, 16)) { n ->
                                    ElasticPill("$n-up", selected = nupCount == n, onClick = { nupCount = n })
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("A4", "Letter", "A3").forEach { ps ->
                                    ElasticPill(ps, selected = paperSize == ps, onClick = { paperSize = ps })
                                }
                            }
                            ElasticButton("Build $nupCount-up PDF", icon = Icons.Rounded.Share, modifier = Modifier.fillMaxWidth(), onClick = {
                                scope.launch(Dispatchers.Default) {
                                    val out = PdfExtendedEngine.buildNupPdf(bytes, nupCount, paperSize)
                                    withContext(Dispatchers.Main) { exportAndSharePdf(out, "${nupCount}up") }
                                }
                            })
                        }
                    }
                }

                "pdf_booklet" -> {
                    item {
                        UtilCard("Saddle-Stitch PDF Booklet Maker") {
                            val pairs = PdfExtendedEngine.computeBookletImpositionPairs(thumbnails.size)
                            MetricPill("Imposed Landscape Sheets", "${pairs.size} sheet sides (${thumbnails.size} source pages)", Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("A4", "Letter", "A3").forEach { ps ->
                                    ElasticPill(ps, selected = paperSize == ps, onClick = { paperSize = ps })
                                }
                            }
                            ElasticButton("Build Booklet PDF", icon = Icons.Rounded.Share, modifier = Modifier.fillMaxWidth(), onClick = {
                                scope.launch(Dispatchers.Default) {
                                    val out = PdfExtendedEngine.buildBookletPdf(bytes, paperSize)
                                    withContext(Dispatchers.Main) { exportAndSharePdf(out, "booklet") }
                                }
                            })
                        }
                    }
                }

                "pdf_crop" -> {
                    item {
                        UtilCard("Crop PDF Margins") {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = autoTrimCrop, onCheckedChange = { autoTrimCrop = it })
                                Text("Auto-detect & trim white space")
                            }
                            if (!autoTrimCrop) {
                                Text("Top: ${marginTop.roundToInt()} pt", style = MaterialTheme.typography.labelSmall)
                                Slider(marginTop, { marginTop = it }, valueRange = 0f..140f)
                                Text("Bottom: ${marginBottom.roundToInt()} pt", style = MaterialTheme.typography.labelSmall)
                                Slider(marginBottom, { marginBottom = it }, valueRange = 0f..140f)
                                Text("Left: ${marginLeft.roundToInt()} pt", style = MaterialTheme.typography.labelSmall)
                                Slider(marginLeft, { marginLeft = it }, valueRange = 0f..140f)
                                Text("Right: ${marginRight.roundToInt()} pt", style = MaterialTheme.typography.labelSmall)
                                Slider(marginRight, { marginRight = it }, valueRange = 0f..140f)
                            }
                            ElasticButton("Crop & Export PDF", icon = Icons.Rounded.Share, modifier = Modifier.fillMaxWidth(), onClick = {
                                scope.launch(Dispatchers.Default) {
                                    val out = PdfExtendedEngine.cropPdfPages(bytes, marginTop, marginRight, marginBottom, marginLeft, autoTrimCrop)
                                    withContext(Dispatchers.Main) { exportAndSharePdf(out, "cropped") }
                                }
                            })
                        }
                    }
                }

                "pdf_resize" -> {
                    item {
                        UtilCard("Scale PDF Pages to Standard Size") {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(listOf("A4", "Letter", "A3", "A5", "Legal")) { ps ->
                                    ElasticPill(ps, selected = paperSize == ps, onClick = { paperSize = ps })
                                }
                            }
                            ElasticButton("Resize All Pages to $paperSize", icon = Icons.Rounded.Share, modifier = Modifier.fillMaxWidth(), onClick = {
                                scope.launch(Dispatchers.Default) {
                                    val out = PdfExtendedEngine.resizePdfPages(bytes, paperSize)
                                    withContext(Dispatchers.Main) { exportAndSharePdf(out, paperSize.lowercase()) }
                                }
                            })
                        }
                    }
                }

                "pdf_margins" -> {
                    item {
                        UtilCard("Add White Binding / Note Margins") {
                            Text("Top: ${marginTop.roundToInt()} pt", style = MaterialTheme.typography.labelSmall)
                            Slider(marginTop, { marginTop = it }, valueRange = 0f..120f)
                            Text("Bottom: ${marginBottom.roundToInt()} pt", style = MaterialTheme.typography.labelSmall)
                            Slider(marginBottom, { marginBottom = it }, valueRange = 0f..120f)
                            Text("Left (Binding): ${marginLeft.roundToInt()} pt", style = MaterialTheme.typography.labelSmall)
                            Slider(marginLeft, { marginLeft = it }, valueRange = 0f..140f)
                            Text("Right (Notes): ${marginRight.roundToInt()} pt", style = MaterialTheme.typography.labelSmall)
                            Slider(marginRight, { marginRight = it }, valueRange = 0f..140f)
                            ElasticButton("Add Margins & Export PDF", icon = Icons.Rounded.Share, modifier = Modifier.fillMaxWidth(), onClick = {
                                scope.launch(Dispatchers.Default) {
                                    val out = PdfExtendedEngine.addMarginsToPdf(bytes, marginTop, marginRight, marginBottom, marginLeft)
                                    withContext(Dispatchers.Main) { exportAndSharePdf(out, "margins") }
                                }
                            })
                        }
                    }
                }

                "pdf_presentation" -> {
                    if (thumbnails.isNotEmpty()) {
                        item {
                            val idx = activePageIdx.coerceIn(0, thumbnails.lastIndex)
                            Surface(shape = RoundedCornerShape(22.dp), color = Color(0xFF0F172A)) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Box(
                                        modifier = Modifier.fillMaxWidth().height(320.dp).clip(RoundedCornerShape(14.dp))
                                            .background(Color.Black).transformable(slideTransform),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Image(
                                            bitmap = thumbnails[idx].asImageBitmap(),
                                            contentDescription = "Slide ${idx + 1}",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize().graphicsLayer {
                                                scaleX = slideScale; scaleY = slideScale
                                                translationX = slideOffset.x; translationY = slideOffset.y
                                            }
                                        )
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(enabled = idx > 0, onClick = { activePageIdx = idx - 1; slideScale = 1f; slideOffset = Offset.Zero }) {
                                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous", tint = Color.White)
                                        }
                                        Text("Slide ${idx + 1} / ${thumbnails.size}", color = Color.White, fontWeight = FontWeight.SemiBold)
                                        IconButton(enabled = idx < thumbnails.lastIndex, onClick = { activePageIdx = idx + 1; slideScale = 1f; slideOffset = Offset.Zero }) {
                                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next", tint = Color.White)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "pdf_annotate" -> {
                    item {
                        UtilCard("PDF Annotator") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Highlight", "Underline", "Comment").forEach { k ->
                                    ElasticPill(k, selected = annotKind == k, onClick = { annotKind = k })
                                }
                            }
                            if (annotKind == "Comment") {
                                OutlinedTextField(annotText, { annotText = it }, label = { Text("Comment Note") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            }
                            if (thumbnails.size > 1) {
                                Text("Target Page: ${activePageIdx + 1} / ${thumbnails.size}", style = MaterialTheme.typography.labelMedium)
                                Slider(activePageIdx.toFloat(), { activePageIdx = it.roundToInt() }, valueRange = 0f..(thumbnails.lastIndex).toFloat())
                            }
                            Text("X: ${(regLeft * 100).roundToInt()}%  ·  Y: ${(regTop * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall)
                            Slider(regLeft, { regLeft = it }, valueRange = 0f..0.8f)
                            Slider(regTop, { regTop = it }, valueRange = 0f..0.85f)
                            Text("Width: ${(regW * 100).roundToInt()}%  ·  Height: ${(regH * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall)
                            Slider(regW, { regW = it }, valueRange = 0.1f..0.95f)
                            Slider(regH, { regH = it }, valueRange = 0.03f..0.4f)
                            ElasticButton("Apply Annotation & Export PDF", icon = Icons.Rounded.Share, modifier = Modifier.fillMaxWidth(), onClick = {
                                scope.launch(Dispatchers.Default) {
                                    val out = PdfExtendedEngine.annotatePdfPage(bytes, activePageIdx, annotKind, annotText, regLeft, regTop, regW, regH)
                                    withContext(Dispatchers.Main) { exportAndSharePdf(out, "annotated") }
                                }
                            })
                        }
                    }
                }

                "pdf_redact" -> {
                    item {
                        UtilCard("Secure PDF Redaction (True Flattened Removal)") {
                            OutlinedTextField(
                                value = redactTerms,
                                onValueChange = { redactTerms = it },
                                label = { Text("Words / Phrases to Redact (comma-separated)") },
                                placeholder = { Text("e.g. SSN, Confidential, John Doe") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = redactUseBox, onCheckedChange = { redactUseBox = it })
                                Text("Also redact a manual rectangular region")
                            }
                            if (redactUseBox) {
                                Text("Region L:${(regLeft * 100).roundToInt()}% T:${(regTop * 100).roundToInt()}% W:${(regW * 100).roundToInt()}% H:${(regH * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall)
                                Slider(regLeft, { regLeft = it }, valueRange = 0f..0.85f)
                                Slider(regTop, { regTop = it }, valueRange = 0f..0.85f)
                                Slider(regW, { regW = it }, valueRange = 0.1f..0.95f)
                                Slider(regH, { regH = it }, valueRange = 0.05f..0.6f)
                            }
                            ElasticButton("Securely Redact & Flatten PDF", icon = Icons.Rounded.Share, modifier = Modifier.fillMaxWidth(), onClick = {
                                scope.launch(Dispatchers.Default) {
                                    val terms = redactTerms.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                                    val rect = if (redactUseBox) RectF(regLeft, regTop, (regLeft + regW).coerceAtMost(1f), (regTop + regH).coerceAtMost(1f)) else null
                                    val (out, hits) = PdfExtendedEngine.redactPdfSecure(bytes, terms, rect)
                                    statusText = "Redacted $hits region(s) and flattened text layer."
                                    withContext(Dispatchers.Main) { exportAndSharePdf(out, "redacted") }
                                }
                            })
                        }
                    }
                }

                "pdf_remove_watermark" -> {
                    item {
                        UtilCard("Remove PDF Watermarks & Stamp Overlays") {
                            OutlinedTextField(wmKeyword, { wmKeyword = it }, label = { Text("Optional watermark text to strip") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            ElasticButton("Clean Watermarks & Export PDF", icon = Icons.Rounded.Share, modifier = Modifier.fillMaxWidth(), onClick = {
                                scope.launch(Dispatchers.Default) {
                                    val (out, removed) = PdfExtendedEngine.removePdfWatermarks(bytes, wmKeyword)
                                    statusText = "Removed $removed watermark overlay(s)/annotation(s)."
                                    withContext(Dispatchers.Main) { exportAndSharePdf(out, "clean") }
                                }
                            })
                        }
                    }
                }

                "pdf_header_footer" -> {
                    item {
                        UtilCard("PDF Header & Footer (tokens: {page}, {total}, {date}, {filename})") {
                            OutlinedTextField(hfTL, { hfTL = it }, label = { Text("Top Left") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(hfTC, { hfTC = it }, label = { Text("Top Center") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(hfTR, { hfTR = it }, label = { Text("Top Right") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(hfBL, { hfBL = it }, label = { Text("Bottom Left") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(hfBC, { hfBC = it }, label = { Text("Bottom Center") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(hfBR, { hfBR = it }, label = { Text("Bottom Right") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            ElasticButton("Stamp Header & Footer", icon = Icons.Rounded.Share, modifier = Modifier.fillMaxWidth(), onClick = {
                                scope.launch(Dispatchers.Default) {
                                    val out = PdfExtendedEngine.addHeaderFooter(bytes, hfTL, hfTC, hfTR, hfBL, hfBC, hfBR, docFileName)
                                    withContext(Dispatchers.Main) { exportAndSharePdf(out, "header_footer") }
                                }
                            })
                        }
                    }
                }

                "pdf_add_date" -> {
                    item {
                        UtilCard("Stamp Date on Every Page") {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf("yyyy-MM-dd", "MMM d, yyyy", "MM/dd/yyyy", "dd MMM yyyy")) { fmt ->
                                    ElasticPill(fmt, selected = dateFormat == fmt, onClick = {
                                        dateFormat = fmt
                                        dateText = SimpleDateFormat(fmt, Locale.US).format(Date())
                                    })
                                }
                            }
                            OutlinedTextField(dateText, { dateText = it }, label = { Text("Date Text") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf("Top Left", "Top Center", "Top Right", "Bottom Left", "Bottom Center", "Bottom Right")) { c ->
                                    ElasticPill(c, selected = stampCorner == c, onClick = { stampCorner = c })
                                }
                            }
                            ElasticButton("Add Date & Export PDF", icon = Icons.Rounded.Share, modifier = Modifier.fillMaxWidth(), onClick = {
                                scope.launch(Dispatchers.Default) {
                                    val out = PdfExtendedEngine.addDateStamp(bytes, dateText, stampCorner)
                                    withContext(Dispatchers.Main) { exportAndSharePdf(out, "dated") }
                                }
                            })
                        }
                    }
                }

                "pdf_bates" -> {
                    item {
                        val previewCode = PdfExtendedEngine.formatBatesNumber(batesPrefix, batesStart.toIntOrNull() ?: 1, batesDigits, batesSuffix)
                        UtilCard("Legal Bates Numbering") {
                            MetricPill("First Page Stamp", previewCode, Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(batesPrefix, { batesPrefix = it }, label = { Text("Prefix") }, modifier = Modifier.weight(1f), singleLine = true)
                                OutlinedTextField(batesSuffix, { batesSuffix = it }, label = { Text("Suffix") }, modifier = Modifier.weight(1f), singleLine = true)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(batesStart, { batesStart = it.filter(Char::isDigit) }, label = { Text("Start #") }, modifier = Modifier.weight(1f), singleLine = true)
                                OutlinedTextField(batesDigits.toString(), { batesDigits = (it.toIntOrNull() ?: 6).coerceIn(1, 12) }, label = { Text("Digits") }, modifier = Modifier.weight(1f), singleLine = true)
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf("Bottom Right", "Bottom Left", "Bottom Center", "Top Right", "Top Left")) { c ->
                                    ElasticPill(c, selected = stampCorner == c, onClick = { stampCorner = c })
                                }
                            }
                            ElasticButton("Apply Bates Numbering & Export", icon = Icons.Rounded.Share, modifier = Modifier.fillMaxWidth(), onClick = {
                                scope.launch(Dispatchers.Default) {
                                    val out = PdfExtendedEngine.addBatesNumbering(bytes, batesPrefix, batesSuffix, batesStart.toIntOrNull() ?: 1, batesDigits, stampCorner)
                                    withContext(Dispatchers.Main) { exportAndSharePdf(out, "bates") }
                                }
                            })
                        }
                    }
                }

                "pdf_flatten" -> {
                    item {
                        UtilCard("Flatten PDF Form Fields") {
                            Text("Converts interactive AcroForm text boxes, checkboxes and widgets into permanent, uneditable page content.", style = MaterialTheme.typography.bodyMedium)
                            ElasticButton("Flatten Form & Export PDF", icon = Icons.Rounded.Share, modifier = Modifier.fillMaxWidth(), onClick = {
                                scope.launch(Dispatchers.Default) {
                                    val (out, count) = PdfExtendedEngine.flattenPdfForms(bytes)
                                    statusText = if (count > 0) "Flattened $count interactive form field(s)." else "Flattened PDF pages into fixed content."
                                    withContext(Dispatchers.Main) { exportAndSharePdf(out, "flattened") }
                                }
                            })
                        }
                    }
                }

                "pdf_metadata" -> {
                    item {
                        UtilCard("Edit PDF Document Metadata") {
                            OutlinedTextField(metaInfo.title, { metaInfo = metaInfo.copy(title = it) }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(metaInfo.author, { metaInfo = metaInfo.copy(author = it) }, label = { Text("Author") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(metaInfo.subject, { metaInfo = metaInfo.copy(subject = it) }, label = { Text("Subject") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(metaInfo.keywords, { metaInfo = metaInfo.copy(keywords = it) }, label = { Text("Keywords") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(metaInfo.creator, { metaInfo = metaInfo.copy(creator = it) }, label = { Text("Creator") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(metaInfo.producer, { metaInfo = metaInfo.copy(producer = it) }, label = { Text("Producer") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            ElasticButton("Save Metadata & Export PDF", icon = Icons.Rounded.Share, modifier = Modifier.fillMaxWidth(), onClick = {
                                scope.launch(Dispatchers.Default) {
                                    val out = PdfExtendedEngine.updateMetadata(bytes, metaInfo)
                                    withContext(Dispatchers.Main) { exportAndSharePdf(out, "metadata") }
                                }
                            })
                        }
                    }
                }

                "pdf_remove_metadata" -> {
                    item {
                        UtilCard("Strip Document & XMP Metadata") {
                            Text("Title: ${metaInfo.title.ifBlank { "(empty)" }}\nAuthor: ${metaInfo.author.ifBlank { "(empty)" }}\nCreator: ${metaInfo.creator.ifBlank { "(empty)" }}\nProducer: ${metaInfo.producer.ifBlank { "(empty)" }}", style = MaterialTheme.typography.bodySmall)
                            ElasticButton("Remove All Metadata & Export", icon = Icons.Rounded.Share, modifier = Modifier.fillMaxWidth(), onClick = {
                                scope.launch(Dispatchers.Default) {
                                    val out = PdfExtendedEngine.removeAllMetadata(bytes)
                                    withContext(Dispatchers.Main) { exportAndSharePdf(out, "clean_meta") }
                                }
                            })
                        }
                    }
                }

                "pdf_size_analyzer" -> {
                    sizeReport?.let { rep ->
                        item {
                            UtilCard("PDF Size Breakdown") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MetricPill("Total Size", FileExportHelper.formatBytes(rep.totalFileBytes), Modifier.weight(1f))
                                    MetricPill("Images (${rep.imageCount})", FileExportHelper.formatBytes(rep.imageBytes), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MetricPill("Fonts (${rep.fontCount})", FileExportHelper.formatBytes(rep.fontBytes), Modifier.weight(1f))
                                    MetricPill("Streams", FileExportHelper.formatBytes(rep.contentStreamBytes), Modifier.weight(1f))
                                }
                                rep.perPageBytes.forEach { (p, sz) ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Page $p", style = MaterialTheme.typography.labelMedium)
                                        Text(FileExportHelper.formatBytes(sz), style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }

                "pdf_extract_images" -> {
                    item {
                        UtilCard("Embedded PDF Images (${extractedImages.size})") {
                            if (extractedImages.isEmpty()) {
                                Text("No embedded raster images found in this PDF.", style = MaterialTheme.typography.bodyMedium)
                            } else {
                                ElasticButton("Export ${extractedImages.size} Images as ZIP", icon = Icons.Rounded.Share, modifier = Modifier.fillMaxWidth(), onClick = {
                                    val zip = FileEngine.createZip(extractedImages)
                                    val f = FileExportHelper.exportFile(context, "pdf_images.zip", zip)
                                    FileExportHelper.shareFile(context, f, "application/zip")
                                })
                            }
                        }
                    }
                }

                "pdf_screenshot" -> {
                    if (thumbnails.isNotEmpty()) {
                        item {
                            val idx = activePageIdx.coerceIn(0, thumbnails.lastIndex)
                            val pageBmp = thumbnails[idx]
                            val cropX = (regLeft * pageBmp.width).roundToInt().coerceIn(0, pageBmp.width - 2)
                            val cropY = (regTop * pageBmp.height).roundToInt().coerceIn(0, pageBmp.height - 2)
                            val cropW = (regW * pageBmp.width).roundToInt().coerceIn(2, pageBmp.width - cropX)
                            val cropH = (regH * pageBmp.height).roundToInt().coerceIn(2, pageBmp.height - cropY)
                            val cropped = remember(pageBmp, cropX, cropY, cropW, cropH) {
                                Bitmap.createBitmap(pageBmp, cropX, cropY, cropW, cropH)
                            }
                            UtilCard("PDF Region Screenshot (Page ${idx + 1})") {
                                Image(cropped.asImageBitmap(), contentDescription = "Cropped region", modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(14.dp)).background(Color.White), contentScale = ContentScale.Fit)
                                if (thumbnails.size > 1) {
                                    Text("Page: ${idx + 1} / ${thumbnails.size}", style = MaterialTheme.typography.labelMedium)
                                    Slider(activePageIdx.toFloat(), { activePageIdx = it.roundToInt() }, valueRange = 0f..thumbnails.lastIndex.toFloat())
                                }
                                Text("Left ${(regLeft * 100).roundToInt()}% · Top ${(regTop * 100).roundToInt()}% · W ${(regW * 100).roundToInt()}% · H ${(regH * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall)
                                Slider(regLeft, { regLeft = it }, valueRange = 0f..0.85f)
                                Slider(regTop, { regTop = it }, valueRange = 0f..0.85f)
                                Slider(regW, { regW = it }, valueRange = 0.1f..1f)
                                Slider(regH, { regH = it }, valueRange = 0.1f..1f)
                                ElasticButton("Export Crisp Region PNG", icon = Icons.Rounded.Share, modifier = Modifier.fillMaxWidth(), onClick = {
                                    scope.launch(Dispatchers.Default) {
                                        PDDocument.load(bytes).use { doc ->
                                            val hi = PDFRenderer(doc).renderImageWithDPI(idx, 240f)
                                            val hx = (regLeft * hi.width).roundToInt().coerceIn(0, hi.width - 2)
                                            val hy = (regTop * hi.height).roundToInt().coerceIn(0, hi.height - 2)
                                            val hw = (regW * hi.width).roundToInt().coerceIn(2, hi.width - hx)
                                            val hh = (regH * hi.height).roundToInt().coerceIn(2, hi.height - hy)
                                            val hiCrop = Bitmap.createBitmap(hi, hx, hy, hw, hh)
                                            val (png, mime) = com.omnikit.app.engines.ImageEngine.compressBitmap(hiCrop, "PNG", 100)
                                            val f = FileExportHelper.exportFile(context, "pdf_p${idx + 1}_screenshot.png", png)
                                            withContext(Dispatchers.Main) { FileExportHelper.shareFile(context, f, mime) }
                                        }
                                    }
                                })
                            }
                        }
                    }
                }

                "pdf_compare" -> {
                    if (comparePages.isNotEmpty()) {
                        item {
                            val idx = activePageIdx.coerceIn(0, comparePages.lastIndex)
                            val pageRes = comparePages[idx]
                            val composite = remember(pageRes, compareSplit, compareDiffMode) {
                                ImageExtendedEngine.buildCompareBitmap(pageRes.bitmapA, pageRes.bitmapB, compareSplit, compareDiffMode)
                            }
                            UtilCard("Compare PDFs — Page ${pageRes.pageNumber} (${"%.2f".format(pageRes.diffPercent)}% changed)") {
                                Image(composite.asImageBitmap(), contentDescription = "PDF Diff", modifier = Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(14.dp)).background(Color.White), contentScale = ContentScale.Fit)
                                TapPillGlideSegmentBar(
                                    options = listOf("Split Slider", "Difference Heatmap"),
                                    selectedIndex = if (compareDiffMode) 1 else 0,
                                    onSelect = { compareDiffMode = it == 1 }
                                )
                                if (!compareDiffMode) {
                                    Slider(compareSplit, { compareSplit = it }, valueRange = 0.05f..0.95f)
                                }
                                if (comparePages.size > 1) {
                                    Text("Page ${idx + 1} / ${comparePages.size}", style = MaterialTheme.typography.labelMedium)
                                    Slider(activePageIdx.toFloat(), { activePageIdx = it.roundToInt() }, valueRange = 0f..comparePages.lastIndex.toFloat())
                                }
                            }
                        }
                    }
                }

                "pdf_structure", "pdf_version" -> {
                    structReport?.let { rep ->
                        item {
                            UtilCard(if (mode == "pdf_version") "PDF Version & Compatibility" else "PDF Structure Inspector") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MetricPill("PDF Version", "PDF ${rep.version}", Modifier.weight(1f))
                                    MetricPill("Pages", "${rep.pageCount}", Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MetricPill("Encryption", if (rep.encrypted) "AES-${rep.keyLengthBits}" else "None", Modifier.weight(1f))
                                    MetricPill("Fast Web View", if (rep.fastWebView) "Linearized" else "Standard", Modifier.weight(1f))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MetricPill("Tagged (PDF/UA)", if (rep.tagged) "Yes" else "No", Modifier.weight(1f))
                                    MetricPill("Form Fields", "${rep.acroFormFields}", Modifier.weight(1f))
                                }
                                if (mode == "pdf_structure") {
                                    Text("Fonts: ${rep.fonts.size}  ·  Color Spaces: ${rep.colorSpaces.keys.joinToString().ifBlank { "None" }}  ·  Attachments: ${rep.attachmentNames.size}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                "pdf_page_counter" -> {
                    structReport?.let { rep ->
                        item {
                            val portrait = rep.pageDimensions.count { it.orientation == "Portrait" }
                            val landscape = rep.pageDimensions.count { it.orientation == "Landscape" }
                            val sizes = rep.pageDimensions.groupingBy { it.paperName }.eachCount()
                            UtilCard("PDF Page Counter") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MetricPill("Total Pages", "${rep.pageCount}", Modifier.weight(1f))
                                    MetricPill("Portrait / Land", "$portrait / $landscape", Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                                }
                                sizes.forEach { (paper, count) ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(paper, style = MaterialTheme.typography.labelMedium)
                                        Text("$count page(s)", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }

                "pdf_page_dimensions" -> {
                    structReport?.let { rep ->
                        item {
                            UtilCard("Page Sizes, Orientation & Boxes") {
                                rep.pageDimensions.forEach { d ->
                                    val wMm = d.widthPt * 0.352778f
                                    val hMm = d.heightPt * 0.352778f
                                    Text(
                                        "P${d.pageNumber}: ${d.paperName} · ${d.orientation} · ${d.rotationDeg}°\n" +
                                            "  %.1f × %.1f mm  |  Media: ${d.mediaBox}  |  Crop: ${d.cropBox}".format(wMm, hMm),
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                                    )
                                }
                            }
                        }
                    }
                }

                "pdf_fonts" -> {
                    structReport?.let { rep ->
                        item {
                            UtilCard("PDF Fonts (${rep.fonts.size} unique)") {
                                if (rep.fonts.isEmpty()) {
                                    Text("No vector font resources detected (image-only PDF).", style = MaterialTheme.typography.bodyMedium)
                                } else {
                                    rep.fonts.forEach { f ->
                                        Text(
                                            "${f.name} (${f.subtype}) — ${if (f.embedded) "Embedded" else "Substituted"} · Pages: ${f.pages.take(8).joinToString()}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                "pdf_color_space" -> {
                    structReport?.let { rep ->
                        item {
                            UtilCard("Color Spaces & Annotations") {
                                Text("Image Color Spaces:", style = MaterialTheme.typography.labelLarge)
                                if (rep.colorSpaces.isEmpty()) {
                                    Text("No embedded raster images found.", style = MaterialTheme.typography.bodySmall)
                                } else {
                                    rep.colorSpaces.forEach { (cs, cnt) -> Text("• $cs: $cnt image(s)", style = MaterialTheme.typography.bodySmall) }
                                }
                                Text("Annotation Subtypes:", style = MaterialTheme.typography.labelLarge)
                                if (rep.annotationCounts.isEmpty()) {
                                    Text("No annotations found.", style = MaterialTheme.typography.bodySmall)
                                } else {
                                    rep.annotationCounts.forEach { (st, cnt) -> Text("• $st: $cnt", style = MaterialTheme.typography.bodySmall) }
                                }
                            }
                        }
                    }
                }

                "pdf_attachments" -> {
                    item {
                        UtilCard("Embedded PDF Attachments (${attachments.size})") {
                            if (attachments.isEmpty()) {
                                Text("No embedded file attachments found inside this PDF.", style = MaterialTheme.typography.bodyMedium)
                            } else {
                                attachments.forEach { (name, data) ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("$name (${FileExportHelper.formatBytes(data.size.toLong())})", style = MaterialTheme.typography.bodySmall)
                                        ElasticPill("Save", selected = false, onClick = {
                                            val f = FileExportHelper.exportFile(context, name, data)
                                            FileExportHelper.shareFile(context, f, "*/*")
                                        })
                                    }
                                }
                                ElasticButton("Export All Attachments as ZIP", icon = Icons.Rounded.Share, modifier = Modifier.fillMaxWidth(), onClick = {
                                    val f = FileExportHelper.exportFile(context, "pdf_attachments.zip", FileEngine.createZip(attachments))
                                    FileExportHelper.shareFile(context, f, "application/zip")
                                })
                            }
                        }
                    }
                }

                "pdf_word_counter" -> {
                    wordReport?.let { rep ->
                        item {
                            UtilCard("PDF Word & Character Count") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MetricPill("Words", "${rep.totalWords}", Modifier.weight(1f))
                                    MetricPill("Reading Time", "~${rep.estimatedMinutes} min", Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MetricPill("Characters", "${rep.totalChars}", Modifier.weight(1f))
                                    MetricPill("No Spaces", "${rep.totalCharsNoSpaces}", Modifier.weight(1f))
                                }
                                rep.perPageWords.forEach { (p, w) ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Page $p", style = MaterialTheme.typography.labelMedium)
                                        Text("$w words", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }

                "pdf_to_html" -> {
                    item {
                        UtilCard("Semantic HTML Output") {
                            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface) {
                                Text(htmlOutput.take(1500), style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), modifier = Modifier.fillMaxWidth().padding(10.dp))
                            }
                            CopyShareRow(
                                onCopy = { FileExportHelper.copyToClipboard(context, "PDF HTML", htmlOutput) },
                                onShare = {
                                    val f = FileExportHelper.exportFile(context, FileExportHelper.buildSuffixedFileName(docFileName, "web", "html"), htmlOutput.toByteArray())
                                    FileExportHelper.shareFile(context, f, "text/html")
                                }
                            )
                        }
                    }
                }

                "pdf_to_webp", "pdf_to_jpg", "pdf_to_png" -> {
                    val fmt = when (mode) {
                        "pdf_to_webp" -> "WEBP"
                        "pdf_to_png" -> "PNG"
                        else -> "JPEG"
                    }
                    item {
                        UtilCard("Render PDF Pages to $fmt") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(100, 150, 200, 300).forEach { d ->
                                    ElasticPill("$d DPI", selected = renderDpi == d, onClick = { renderDpi = d })
                                }
                            }
                            if (fmt != "PNG") {
                                Text("Quality: $renderQuality%", style = MaterialTheme.typography.labelMedium)
                                Slider(renderQuality.toFloat(), { renderQuality = it.roundToInt() }, valueRange = 40f..100f)
                            }
                            ElasticButton("Export Pages as $fmt", icon = Icons.Rounded.Share, modifier = Modifier.fillMaxWidth(), onClick = {
                                scope.launch(Dispatchers.Default) {
                                    val imgs = PdfExtendedEngine.renderPdfPagesToImages(bytes, fmt, renderDpi.toFloat(), renderQuality)
                                    if (imgs.size == 1) {
                                        val (n, b) = imgs.first()
                                        val mime = when (fmt) { "PNG" -> "image/png"; "WEBP" -> "image/webp"; else -> "image/jpeg" }
                                        val f = FileExportHelper.exportFile(context, n, b)
                                        withContext(Dispatchers.Main) { FileExportHelper.shareFile(context, f, mime) }
                                    } else {
                                        val f = FileExportHelper.exportFile(context, FileExportHelper.buildSuffixedFileName(docFileName, fmt.lowercase(), "zip"), FileEngine.createZip(imgs))
                                        withContext(Dispatchers.Main) { FileExportHelper.shareFile(context, f, "application/zip") }
                                    }
                                }
                            })
                        }
                    }
                }

                "pdf_change_password" -> {
                    item {
                        UtilCard("Change PDF Password (AES-256)") {
                            OutlinedTextField(curPwd, { curPwd = it }, label = { Text("Current Password (blank if unlocked)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(newUserPwd, { newUserPwd = it }, label = { Text("New Open Password") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(newOwnerPwd, { newOwnerPwd = it }, label = { Text("New Owner Password (optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            ElasticButton("Re-Encrypt & Export PDF", icon = Icons.Rounded.Share, modifier = Modifier.fillMaxWidth(), onClick = {
                                scope.launch(Dispatchers.Default) {
                                    runCatching { PdfExtendedEngine.changePdfPassword(bytes, curPwd, newUserPwd, newOwnerPwd) }
                                        .onSuccess { out -> withContext(Dispatchers.Main) { exportAndSharePdf(out, "protected") } }
                                        .onFailure { err -> statusText = err.message ?: "Incorrect current password" }
                                }
                            })
                        }
                    }
                }

                "pdf_restrict" -> {
                    item {
                        UtilCard("Restrict PDF Permissions (No Open Password)") {
                            OutlinedTextField(newOwnerPwd, { newOwnerPwd = it }, label = { Text("Owner Lock Password") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(allowPrint, { allowPrint = it }); Text("Allow Printing") }
                            Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(allowCopy, { allowCopy = it }); Text("Allow Copying Text & Images") }
                            Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(allowModify, { allowModify = it }); Text("Allow Modifying Document") }
                            Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(allowFillForms, { allowFillForms = it }); Text("Allow Filling Form Fields") }
                            Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(allowAnnotate, { allowAnnotate = it }); Text("Allow Adding Annotations") }
                            ElasticButton("Apply Permissions & Export PDF", icon = Icons.Rounded.Share, modifier = Modifier.fillMaxWidth(), onClick = {
                                scope.launch(Dispatchers.Default) {
                                    val out = PdfExtendedEngine.restrictPdfPermissions(bytes, newOwnerPwd, allowPrint, allowCopy, allowModify, allowFillForms, allowAnnotate)
                                    withContext(Dispatchers.Main) { exportAndSharePdf(out, "restricted") }
                                }
                            })
                        }
                    }
                }
            }
        } else if (!isTextAuthorMode && !isOfficeMode) {
            item {
                UtilCard(tool.name) {
                    Text(tool.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Pick a PDF document above to run this tool 100% offline on your device.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

private enum class PdfTileState { NEUTRAL, SELECTED, REMOVED, ACCENT }

private data class PdfPreviewTile(
    val bitmap: Bitmap,
    val title: String,
    val badgeText: String? = null,
    val state: PdfTileState = PdfTileState.NEUTRAL,
    val overlayKind: String? = null,
    val overlayRect: RectF? = null,
    val headerPreview: String? = null,
    val footerPreview: String? = null
)

private fun buildExtendedPreviewTiles(
    mode: String,
    thumbnails: List<Bitmap>,
    secondThumbnails: List<Bitmap>,
    pageOrder: List<Int>,
    keepOdd: Boolean,
    reverseBack: Boolean,
    nupCount: Int,
    paperSize: String,
    autoTrimCrop: Boolean,
    marginTop: Float,
    marginRight: Float,
    marginBottom: Float,
    marginLeft: Float,
    activePageIdx: Int,
    annotKind: String,
    annotText: String,
    regLeft: Float,
    regTop: Float,
    regW: Float,
    regH: Float,
    redactUseBox: Boolean,
    batesPrefix: String,
    batesSuffix: String,
    batesStart: Int,
    batesDigits: Int,
    dateText: String,
    stampCorner: String,
    hfHeader: String,
    hfFooter: String,
    docFileName: String,
    structReport: PdfStructureReport?,
    sizeReport: PdfSizeBreakdown?,
    wordReport: PdfWordCountReport?
): List<PdfPreviewTile> {
    if (thumbnails.isEmpty()) return emptyList()
    val total = thumbnails.size

    return when (mode) {
        "pdf_odd_even" -> thumbnails.mapIndexed { idx, bmp ->
            val pNum = idx + 1
            val selected = (pNum % 2 == 1) == keepOdd
            PdfPreviewTile(
                bitmap = bmp,
                title = "Page $pNum",
                badgeText = if (selected) "Selected ✓" else "Removed ✕",
                state = if (selected) PdfTileState.SELECTED else PdfTileState.REMOVED
            )
        }

        "pdf_reverse" -> thumbnails.indices.reversed().mapIndexed { outIdx, origIdx ->
            PdfPreviewTile(
                bitmap = thumbnails[origIdx],
                title = "New #${outIdx + 1}",
                badgeText = "was P${origIdx + 1}",
                state = PdfTileState.SELECTED
            )
        }

        "pdf_reorder" -> {
            val order = if (pageOrder.size == total) pageOrder else (1..total).toList()
            order.mapIndexedNotNull { pos, pNum ->
                thumbnails.getOrNull(pNum - 1)?.let { bmp ->
                    PdfPreviewTile(
                        bitmap = bmp,
                        title = "Pos ${pos + 1}",
                        badgeText = "Orig P$pNum",
                        state = if (pNum != pos + 1) PdfTileState.SELECTED else PdfTileState.NEUTRAL
                    )
                }
            }
        }

        "pdf_interleave" -> {
            if (secondThumbnails.isEmpty()) {
                thumbnails.mapIndexed { idx, bmp ->
                    PdfPreviewTile(bmp, "Front P${idx + 1}", "Front", PdfTileState.SELECTED)
                }
            } else {
                val backList = if (reverseBack) {
                    secondThumbnails.indices.reversed().map { (it + 1) to secondThumbnails[it] }
                } else {
                    secondThumbnails.indices.map { (it + 1) to secondThumbnails[it] }
                }
                val out = mutableListOf<PdfPreviewTile>()
                val count = maxOf(thumbnails.size, backList.size)
                for (i in 0 until count) {
                    if (i < thumbnails.size) {
                        out += PdfPreviewTile(thumbnails[i], "#${out.size + 1} Front", "Front P${i + 1}", PdfTileState.SELECTED)
                    }
                    if (i < backList.size) {
                        val (origBackNum, bmp) = backList[i]
                        out += PdfPreviewTile(bmp, "#${out.size + 1} Back", "Back P$origBackNum", PdfTileState.ACCENT)
                    }
                }
                out
            }
        }

        "pdf_nup" -> thumbnails.mapIndexed { idx, bmp ->
            PdfPreviewTile(
                bitmap = bmp,
                title = "Page ${idx + 1}",
                badgeText = "Sheet ${(idx / nupCount) + 1} · #${(idx % nupCount) + 1}",
                state = PdfTileState.SELECTED
            )
        }

        "pdf_booklet" -> {
            val pairs = PdfExtendedEngine.computeBookletImpositionPairs(total)
            val pageToSpread = mutableMapOf<Int, String>()
            pairs.forEachIndexed { sIdx, (l, r) ->
                if (l != null) pageToSpread[l] = "Sheet ${sIdx + 1} L"
                if (r != null) pageToSpread[r] = "Sheet ${sIdx + 1} R"
            }
            thumbnails.mapIndexed { idx, bmp ->
                PdfPreviewTile(
                    bitmap = bmp,
                    title = "Page ${idx + 1}",
                    badgeText = pageToSpread[idx + 1] ?: "Booklet",
                    state = PdfTileState.SELECTED
                )
            }
        }

        "pdf_crop" -> thumbnails.mapIndexed { idx, bmp ->
            val cropRect = if (autoTrimCrop) {
                RectF(0.06f, 0.06f, 0.94f, 0.94f)
            } else {
                RectF(
                    (marginLeft / 595f).coerceIn(0f, 0.42f),
                    (marginTop / 842f).coerceIn(0f, 0.42f),
                    (1f - marginRight / 595f).coerceIn(0.58f, 1f),
                    (1f - marginBottom / 842f).coerceIn(0.58f, 1f)
                )
            }
            PdfPreviewTile(
                bitmap = bmp,
                title = "Page ${idx + 1}",
                badgeText = if (autoTrimCrop) "Auto-Trim" else "Crop Preview",
                state = PdfTileState.SELECTED,
                overlayKind = "crop",
                overlayRect = cropRect
            )
        }

        "pdf_margins" -> thumbnails.mapIndexed { idx, bmp ->
            PdfPreviewTile(
                bitmap = bmp,
                title = "Page ${idx + 1}",
                badgeText = "+${marginLeft.roundToInt()}/${marginTop.roundToInt()}pt",
                state = PdfTileState.SELECTED
            )
        }

        "pdf_resize" -> thumbnails.mapIndexed { idx, bmp ->
            PdfPreviewTile(
                bitmap = bmp,
                title = "Page ${idx + 1}",
                badgeText = "→ $paperSize",
                state = PdfTileState.SELECTED
            )
        }

        "pdf_bates" -> thumbnails.mapIndexed { idx, bmp ->
            val code = PdfExtendedEngine.formatBatesNumber(batesPrefix, batesStart + idx, batesDigits, batesSuffix)
            val isTop = stampCorner.startsWith("Top")
            PdfPreviewTile(
                bitmap = bmp,
                title = "Page ${idx + 1}",
                badgeText = code,
                state = PdfTileState.SELECTED,
                headerPreview = if (isTop) code else null,
                footerPreview = if (!isTop) code else null
            )
        }

        "pdf_add_date" -> thumbnails.mapIndexed { idx, bmp ->
            val isTop = stampCorner.startsWith("Top")
            PdfPreviewTile(
                bitmap = bmp,
                title = "Page ${idx + 1}",
                badgeText = dateText,
                state = PdfTileState.SELECTED,
                headerPreview = if (isTop) dateText else null,
                footerPreview = if (!isTop) dateText else null
            )
        }

        "pdf_header_footer" -> thumbnails.mapIndexed { idx, bmp ->
            val pNum = idx + 1
            fun expand(s: String) = s.replace("{page}", "$pNum").replace("{total}", "$total").replace("{filename}", docFileName.take(14)).replace("{date}", dateText)
            PdfPreviewTile(
                bitmap = bmp,
                title = "Page $pNum",
                badgeText = "Header / Footer",
                state = PdfTileState.SELECTED,
                headerPreview = hfHeader.takeIf { it.isNotBlank() }?.let(::expand),
                footerPreview = hfFooter.takeIf { it.isNotBlank() }?.let(::expand)
            )
        }

        "pdf_annotate" -> thumbnails.mapIndexed { idx, bmp ->
            val isTarget = idx == activePageIdx.coerceIn(0, total - 1)
            PdfPreviewTile(
                bitmap = bmp,
                title = "Page ${idx + 1}",
                badgeText = if (isTarget) annotKind else "Tap to target",
                state = if (isTarget) PdfTileState.SELECTED else PdfTileState.NEUTRAL,
                overlayKind = if (isTarget) annotKind.lowercase() else null,
                overlayRect = if (isTarget) RectF(regLeft, regTop, (regLeft + regW).coerceAtMost(1f), (regTop + regH).coerceAtMost(1f)) else null
            )
        }

        "pdf_redact" -> thumbnails.mapIndexed { idx, bmp ->
            PdfPreviewTile(
                bitmap = bmp,
                title = "Page ${idx + 1}",
                badgeText = if (redactUseBox) "Redacted Box" else "Flatten Safe",
                state = PdfTileState.ACCENT,
                overlayKind = if (redactUseBox) "redact" else null,
                overlayRect = if (redactUseBox) RectF(regLeft, regTop, (regLeft + regW).coerceAtMost(1f), (regTop + regH).coerceAtMost(1f)) else null
            )
        }

        "pdf_word_counter" -> thumbnails.mapIndexed { idx, bmp ->
            val words = wordReport?.perPageWords?.getOrNull(idx)?.second
            PdfPreviewTile(
                bitmap = bmp,
                title = "Page ${idx + 1}",
                badgeText = words?.let { "$it words" } ?: "Text",
                state = PdfTileState.NEUTRAL
            )
        }

        "pdf_page_dimensions", "pdf_page_counter" -> thumbnails.mapIndexed { idx, bmp ->
            val dim = structReport?.pageDimensions?.getOrNull(idx)
            PdfPreviewTile(
                bitmap = bmp,
                title = "Page ${idx + 1}",
                badgeText = dim?.let { "${it.paperName} · ${it.orientation.take(4)}" },
                state = PdfTileState.NEUTRAL
            )
        }

        "pdf_size_analyzer" -> thumbnails.mapIndexed { idx, bmp ->
            val sz = sizeReport?.perPageBytes?.getOrNull(idx)?.second
            PdfPreviewTile(
                bitmap = bmp,
                title = "Page ${idx + 1}",
                badgeText = sz?.let { FileExportHelper.formatBytes(it) },
                state = PdfTileState.NEUTRAL
            )
        }

        else -> thumbnails.mapIndexed { idx, bmp ->
            PdfPreviewTile(
                bitmap = bmp,
                title = "Page ${idx + 1}",
                badgeText = null,
                state = PdfTileState.NEUTRAL
            )
        }
    }
}

@Composable
private fun PdfVisualPreviewStrip(
    mode: String,
    tiles: List<PdfPreviewTile>,
    isLoading: Boolean,
    onTapTile: (Int) -> Unit
) {
    val heading = when (mode) {
        "pdf_odd_even" -> "Live Page Selection Preview"
        "pdf_reverse" -> "Reversed Output Order Preview"
        "pdf_reorder" -> "Reordered Output Preview"
        "pdf_interleave" -> "Interleaved Scan Sequence"
        "pdf_nup" -> "N-up Sheet Assignment Preview"
        "pdf_booklet" -> "Booklet Spread Imposition"
        "pdf_crop" -> "Live Crop Margin Preview"
        "pdf_bates" -> "Bates Stamp Preview"
        "pdf_add_date" -> "Date Stamp Preview"
        "pdf_header_footer" -> "Header & Footer Preview"
        "pdf_annotate" -> "Live Annotation Preview"
        "pdf_redact" -> "Live Redaction Preview"
        else -> "PDF Page Previews (${tiles.size})"
    }
    val subtitle = when (mode) {
        "pdf_odd_even" -> "Highlighted pages are selected; dimmed pages will be removed. Tap any page to zoom."
        "pdf_annotate" -> "Tap any page to target & inspect full-screen."
        else -> "Tap any page to inspect full-screen with pinch zoom."
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column {
            Text(heading, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        SkeletonHandoffContainer(
            isLoading = isLoading,
            skeletonHeight = 205.dp,
            cornerRadius = 18.dp
        ) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                itemsIndexed(tiles) { idx, tile ->
                    PdfPreviewTileCard(tile = tile, onClick = { onTapTile(idx) })
                }
            }
        }
    }
}

@Composable
private fun PdfPreviewTileCard(
    tile: PdfPreviewTile,
    onClick: () -> Unit
) {
    val borderColor = when (tile.state) {
        PdfTileState.SELECTED -> MaterialTheme.colorScheme.primary
        PdfTileState.REMOVED -> MaterialTheme.colorScheme.error
        PdfTileState.ACCENT -> MaterialTheme.colorScheme.tertiary
        PdfTileState.NEUTRAL -> MaterialTheme.colorScheme.outlineVariant
    }
    val badgeBg = when (tile.state) {
        PdfTileState.SELECTED -> MaterialTheme.colorScheme.primaryContainer
        PdfTileState.REMOVED -> MaterialTheme.colorScheme.errorContainer
        PdfTileState.ACCENT -> MaterialTheme.colorScheme.tertiaryContainer
        PdfTileState.NEUTRAL -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val badgeFg = when (tile.state) {
        PdfTileState.SELECTED -> MaterialTheme.colorScheme.onPrimaryContainer
        PdfTileState.REMOVED -> MaterialTheme.colorScheme.onErrorContainer
        PdfTileState.ACCENT -> MaterialTheme.colorScheme.onTertiaryContainer
        PdfTileState.NEUTRAL -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(if (tile.state == PdfTileState.NEUTRAL) 1.dp else 2.dp, borderColor),
        modifier = Modifier
            .width(136.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = tile.bitmap.asImageBitmap(),
                    contentDescription = tile.title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(if (tile.state == PdfTileState.REMOVED) 0.36f else 1f)
                )

                // Live visual overlay (crop trim / highlight / underline / comment / redact box)
                if (tile.overlayKind != null && tile.overlayRect != null) {
                    val r = tile.overlayRect
                    ComposeCanvas(modifier = Modifier.fillMaxSize()) {
                        val leftPx = r.left * size.width
                        val topPx = r.top * size.height
                        val rightPx = r.right * size.width
                        val bottomPx = r.bottom * size.height
                        when (tile.overlayKind) {
                            "crop" -> {
                                val dim = Color(0x66EF4444)
                                drawRect(dim, Offset.Zero, Size(size.width, topPx))
                                drawRect(dim, Offset(0f, bottomPx), Size(size.width, (size.height - bottomPx).coerceAtLeast(0f)))
                                drawRect(dim, Offset(0f, topPx), Size(leftPx, (bottomPx - topPx).coerceAtLeast(0f)))
                                drawRect(dim, Offset(rightPx, topPx), Size((size.width - rightPx).coerceAtLeast(0f), (bottomPx - topPx).coerceAtLeast(0f)))
                            }
                            "highlight" -> drawRect(Color(0x99FDE047), Offset(leftPx, topPx), Size((rightPx - leftPx).coerceAtLeast(6f), (bottomPx - topPx).coerceAtLeast(6f)))
                            "underline" -> drawLine(Color(0xFFDC2626), Offset(leftPx, bottomPx), Offset(rightPx, bottomPx), strokeWidth = 5f)
                            "comment" -> drawRect(Color(0xCCF59E0B), Offset(leftPx, topPx), Size((rightPx - leftPx).coerceAtLeast(10f), (bottomPx - topPx).coerceAtLeast(10f)))
                            "redact" -> drawRect(Color.Black, Offset(leftPx, topPx), Size((rightPx - leftPx).coerceAtLeast(8f), (bottomPx - topPx).coerceAtLeast(8f)))
                        }
                    }
                }

                // Header / Footer / Bates / Date live stamp strip preview
                tile.headerPreview?.let { hdr ->
                    Surface(
                        color = Color(0xD91E293B),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.align(Alignment.TopCenter).padding(4.dp)
                    ) {
                        Text(
                            hdr,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
                tile.footerPreview?.let { ftr ->
                    Surface(
                        color = Color(0xD91E293B),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.align(Alignment.BottomCenter).padding(4.dp)
                    ) {
                        Text(
                            ftr,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }

                // Red Removed banner across dimmed pages
                if (tile.state == PdfTileState.REMOVED) {
                    Surface(
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Text(
                            "REMOVED",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onError,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                // Subtle zoom icon indicator
                Surface(
                    color = Color.Black.copy(alpha = 0.48f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.align(Alignment.TopEnd).padding(4.dp)
                ) {
                    Icon(
                        Icons.Rounded.ZoomIn,
                        contentDescription = "Inspect",
                        tint = Color.White,
                        modifier = Modifier.padding(3.dp).size(13.dp)
                    )
                }
            }

            Text(
                tile.title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            tile.badgeText?.let { badge ->
                Surface(shape = RoundedCornerShape(999.dp), color = badgeBg) {
                    Text(
                        badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeFg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PdfExtendedFullScreenDialog(
    tiles: List<PdfPreviewTile>,
    currentIndex: Int,
    onNavigate: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val tile = tiles.getOrNull(currentIndex) ?: return
    var zoom by remember(currentIndex) { mutableFloatStateOf(1f) }
    var pan by remember(currentIndex) { mutableStateOf(Offset.Zero) }
    val transformState = rememberTransformableState { z, offsetChange, _ ->
        zoom = (zoom * z).coerceIn(1f, 5f)
        pan = if (zoom <= 1.02f) Offset.Zero else pan + offsetChange
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xF50B0E14)
        ) {
            Column(
                modifier = Modifier.fillMaxSize().statusBarsPadding().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${tile.title} (${currentIndex + 1} / ${tiles.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        tile.badgeText?.let {
                            Text(it, style = MaterialTheme.typography.labelSmall, color = Color(0xFF93C5FD))
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF141923))
                        .transformable(transformState),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = tile.bitmap.asImageBitmap(),
                        contentDescription = tile.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = zoom; scaleY = zoom
                                translationX = pan.x; translationY = pan.y
                            }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(enabled = currentIndex > 0, onClick = { onNavigate(currentIndex - 1) }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous", tint = Color.White)
                    }
                    Text("Pinch to zoom (${"%.1f".format(zoom)}×)", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.8f))
                    IconButton(enabled = currentIndex < tiles.lastIndex, onClick = { onNavigate(currentIndex + 1) }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next", tint = Color.White)
                    }
                }
            }
        }
    }
}
