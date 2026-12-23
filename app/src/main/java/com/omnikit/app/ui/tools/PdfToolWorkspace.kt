package com.omnikit.app.ui.tools

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.omnikit.app.engines.FileEngine
import com.omnikit.app.engines.ImageEngine
import com.omnikit.app.engines.PdfEngine
import com.omnikit.app.engines.PdfSummary
import com.omnikit.app.model.DroppedPayload
import com.omnikit.app.model.ToolDefinition
import com.omnikit.app.ui.components.CopyShareRow
import com.omnikit.app.ui.components.ElasticButton
import com.omnikit.app.ui.components.ElasticPill
import com.omnikit.app.ui.components.ExpressiveProcessingBanner
import com.omnikit.app.ui.components.HoldToConfirmButton
import com.omnikit.app.ui.components.MetricPill
import com.omnikit.app.ui.components.MorphButtonState
import com.omnikit.app.ui.components.MorphingProgressButton
import com.omnikit.app.ui.components.SkeletonHandoffContainer
import com.omnikit.app.ui.components.VelocityTiltScrubber
import com.omnikit.app.util.FileExportHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun PdfToolWorkspace(
    tool: ToolDefinition,
    droppedPayload: DroppedPayload?,
    previewThumbnailsOverride: List<Bitmap>? = null,
    initialRemovedPages: Set<Int> = emptySet(),
    initialPageRotations: Map<Int, Int> = emptyMap()
) {
    if (tool.mode == "studio" && previewThumbnailsOverride == null) {
        PdfStudioWorkspace(droppedPayload = droppedPayload)
        return
    }
    if (tool.mode == "images_to_pdf" && previewThumbnailsOverride == null) {
        ImagesToPdfWorkspace(droppedPayload = droppedPayload)
        return
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedPdfs by remember {
        mutableStateOf(
            droppedPayload?.uriString?.takeIf { droppedPayload.mimeType == "application/pdf" }
                ?.let { listOf(Uri.parse(it)) } ?: emptyList()
        )
    }
    var selectedImages by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var summary by remember {
        mutableStateOf(
            previewThumbnailsOverride?.let {
                PdfSummary(pageCount = it.size, title = "Sample Document", author = "OmniKit", isEncrypted = false)
            }
        )
    }
    var thumbnails by remember { mutableStateOf(previewThumbnailsOverride ?: emptyList()) }
    var extractedText by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    var activeAction by remember { mutableStateOf(tool.mode) }
    var pageRange by remember {
        mutableStateOf(
            previewThumbnailsOverride?.let {
                PdfEngine.formatPageRange(PdfEngine.computeKeptPages(it.size, initialRemovedPages))
            } ?: "1"
        )
    }
    var removedPages by remember { mutableStateOf(initialRemovedPages) }
    var pageRotations by remember { mutableStateOf(initialPageRotations) }
    var fullScreenPageIdx by remember { mutableStateOf<Int?>(null) }

    var exportState by remember { mutableStateOf(MorphButtonState.IDLE) }
    var exportProgress by remember { mutableFloatStateOf(0f) }

    var compressQuality by remember { mutableFloatStateOf(0.6f) }
    var watermarkText by remember { mutableStateOf("CONFIDENTIAL") }
    var password by remember { mutableStateOf("") }
    var signPage by remember { mutableStateOf("1") }

    // Finger-draw signature strokes
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var activeStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }

    val pickPdf = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) {
            selectedPdfs = uris
            removedPages = emptySet()
            pageRotations = emptyMap()
        }
    }
    val pickImages = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) selectedImages = uris
    }

    LaunchedEffect(selectedPdfs) {
        val first = selectedPdfs.firstOrNull() ?: return@LaunchedEffect
        busy = true
        withContext(Dispatchers.IO) {
            PdfEngine.inspectPdf(context, first).onSuccess { info ->
                summary = info
                pageRange = if (info.pageCount > 1) "1-${info.pageCount}" else "1"
            }
            PdfEngine.renderPageThumbnails(context, first, maxPages = 60, thumbWidth = 360)
                .onSuccess { thumbnails = it }
        }
        busy = false
    }

    val totalPages = summary?.pageCount ?: thumbnails.size
    val keptPages = remember(totalPages, removedPages) {
        PdfEngine.computeKeptPages(totalPages, removedPages)
    }
    val keptRangeFormatted = remember(keptPages) { PdfEngine.formatPageRange(keptPages) }

    fun togglePageRemoved(pageOneBased: Int) {
        removedPages = if (pageOneBased in removedPages) {
            removedPages - pageOneBased
        } else {
            removedPages + pageOneBased
        }
    }

    fun rotateIndividualPage(pageOneBased: Int, deltaDeg: Int) {
        val next = ((pageRotations[pageOneBased] ?: 0) + deltaDeg).mod(360)
        pageRotations = if (next == 0) pageRotations - pageOneBased else pageRotations + (pageOneBased to next)
    }

    fun outputNameFor(sourceUri: Uri?, suffix: String, extension: String = "pdf"): String {
        val originalName = sourceUri?.let { uri ->
            FileExportHelper.resolveDisplayName(context, uri)
                ?: droppedPayload?.takeIf { it.uriString == uri.toString() }?.fileName
        }
        return FileExportHelper.buildSuffixedFileName(
            originalName = originalName,
            suffix = suffix,
            extension = extension
        )
    }

    fun exportPdfBytes(bytes: ByteArray, fileName: String) {
        val file = FileExportHelper.exportFile(context, fileName, bytes)
        FileExportHelper.shareFile(context, file, "application/pdf")
    }

    // Full-screen high-res zoomable page inspector modal
    fullScreenPageIdx?.let { activeIdx ->
        if (activeIdx in thumbnails.indices) {
            FullScreenPdfPageDialog(
                pdfUri = selectedPdfs.firstOrNull(),
                thumbnails = thumbnails,
                currentIndex = activeIdx,
                removedPages = removedPages,
                pageRotations = pageRotations,
                rotateMode = activeAction == "rotate",
                onNavigatePage = { newIdx -> fullScreenPageIdx = newIdx.coerceIn(0, thumbnails.lastIndex) },
                onToggleRemovePage = { pageNum -> togglePageRemoved(pageNum) },
                onRotatePage = { pageNum, delta -> rotateIndividualPage(pageNum, delta) },
                onDismiss = { fullScreenPageIdx = null }
            )
        }
    }

    val pdfModes = remember {
        listOf(
            "studio" to "Overview",
            "split" to "Split / Remove",
            "merge" to "Merge",
            "compress" to "Compress",
            "delete" to "Delete",
            "rotate" to "Rotate",
            "duplicate" to "Duplicate",
            "sign" to "Sign",
            "watermark" to "Watermark",
            "page_numbers" to "Page #",
            "pdf_to_images" to "To PNGs",
            "images_to_pdf" to "Imgs→PDF",
            "to_text" to "To Text",
            "protect" to "Protect",
            "unlock" to "Unlock"
        )
    }

    if (activeAction == "images_to_pdf") {
        Column(modifier = Modifier.fillMaxSize()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(pdfModes) { _, (id, label) ->
                    ElasticPill(label = label, selected = activeAction == id, onClick = { activeAction = id })
                }
            }
            Box(modifier = Modifier.weight(1f)) {
                ImagesToPdfWorkspace(droppedPayload = droppedPayload)
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(pdfModes) { _, (id, label) ->
                    ElasticPill(label = label, selected = activeAction == id, onClick = { activeAction = id })
                }
            }
        }

        item {
            ElasticButton(
                text = if (activeAction == "merge") "Pick 2+ PDFs (${selectedPdfs.size} selected)"
                else "Pick PDF Document (${selectedPdfs.size})",
                icon = Icons.Rounded.PictureAsPdf,
                modifier = Modifier.fillMaxWidth(),
                onClick = { pickPdf.launch("application/pdf") }
            )
        }

        if (busy) {
            item { ExpressiveProcessingBanner("Processing PDF on-device…") }
        }

        summary?.let { info ->
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    if (activeAction == "rotate") {
                        MetricPill("Total Pages", "${info.pageCount}", Modifier.weight(1f))
                        MetricPill(
                            "Rotated",
                            "${pageRotations.size} page(s)",
                            Modifier.weight(1f),
                            accent = if (pageRotations.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                        )
                    } else {
                        MetricPill("Keeping", "${keptPages.size} / ${info.pageCount}", Modifier.weight(1f))
                        MetricPill(
                            "Removed",
                            "${removedPages.size} page(s)",
                            Modifier.weight(1f),
                            accent = if (removedPages.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }

        // Interactive Page Previews (Per-page Rotate in Rotate mode; Per-page Remove/Restore in Split/other modes)
        if (thumbnails.isNotEmpty() || busy) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (activeAction == "rotate") "Rotate Individual Pages" else "Page Previews",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (activeAction == "rotate") {
                                "Tap ↺ or ↻ on any page to rotate it individually, or tap a page to zoom."
                            } else {
                                "Tap any page to inspect full screen, or remove individual pages below."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (activeAction == "rotate" && pageRotations.isNotEmpty()) {
                        ElasticPill(
                            label = "Reset All",
                            icon = Icons.Rounded.RestartAlt,
                            selected = false,
                            onClick = { pageRotations = emptyMap() }
                        )
                    } else if (activeAction != "rotate" && removedPages.isNotEmpty()) {
                        ElasticPill(
                            label = "Keep All",
                            icon = Icons.Rounded.RestartAlt,
                            selected = false,
                            onClick = { removedPages = emptySet() }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                SkeletonHandoffContainer(
                    isLoading = busy && thumbnails.isEmpty(),
                    skeletonHeight = 230.dp,
                    cornerRadius = 18.dp
                ) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(thumbnails) { idx, bmp ->
                            val pageNum = idx + 1
                            if (activeAction == "rotate") {
                                val rotDeg = pageRotations[pageNum] ?: 0
                                PdfRotatablePageCard(
                                    pageNum = pageNum,
                                    bitmap = bmp,
                                    rotationDeg = rotDeg,
                                    onExpandFullScreen = { fullScreenPageIdx = idx },
                                    onRotateLeft = { rotateIndividualPage(pageNum, -90) },
                                    onRotateRight = { rotateIndividualPage(pageNum, 90) }
                                )
                            } else {
                                val isRemoved = pageNum in removedPages
                                PdfSelectablePageCard(
                                    pageNum = pageNum,
                                    bitmap = bmp,
                                    isRemoved = isRemoved,
                                    onExpandFullScreen = { fullScreenPageIdx = idx },
                                    onToggleRemove = { togglePageRemoved(pageNum) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Action Controls Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    when (activeAction) {
                        "merge" -> {
                            Text("Merge ${selectedPdfs.size} PDFs in picked order.", style = MaterialTheme.typography.bodyMedium)
                            ElasticButton(
                                text = "Merge & Share PDF",
                                icon = Icons.Rounded.Share,
                                enabled = selectedPdfs.size >= 2,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    scope.launch {
                                        busy = true
                                        val res = withContext(Dispatchers.IO) { PdfEngine.mergePdfs(context, selectedPdfs) }
                                        busy = false
                                        res.onSuccess { exportPdfBytes(it, outputNameFor(selectedPdfs.firstOrNull(), "merged")) }
                                            .onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() }
                                    }
                                }
                            )
                        }

                        "images_to_pdf" -> {
                            Text("Combine ${selectedImages.size} photos into a multi-page PDF.", style = MaterialTheme.typography.bodyMedium)
                            ElasticButton(
                                text = "Create & Share PDF",
                                icon = Icons.Rounded.Share,
                                enabled = selectedImages.isNotEmpty(),
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    scope.launch {
                                        busy = true
                                        val res = withContext(Dispatchers.IO) { PdfEngine.imagesToPdf(context, selectedImages) }
                                        busy = false
                                        res.onSuccess { exportPdfBytes(it, outputNameFor(selectedImages.firstOrNull(), "images")) }
                                            .onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() }
                                    }
                                }
                            )
                        }

                        "compress" -> {
                            Text("Compression Quality", style = MaterialTheme.typography.titleSmall)
                            VelocityTiltScrubber(
                                value = compressQuality * 100f,
                                valueRange = 30f..90f,
                                onValueChange = { compressQuality = it / 100f },
                                labelFormatter = { "${it.roundToInt()}%" }
                            )
                            ElasticButton(
                                text = "Compress & Share PDF",
                                icon = Icons.Rounded.Share,
                                enabled = selectedPdfs.isNotEmpty(),
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    scope.launch {
                                        busy = true
                                        val sourceUri = selectedPdfs.first()
                                        val outputName = outputNameFor(sourceUri, "compressed")
                                        val res = withContext(Dispatchers.IO) {
                                            PdfEngine.compressPdf(context, sourceUri, compressQuality)
                                        }
                                        busy = false
                                        res.onSuccess { exportPdfBytes(it, outputName) }
                                            .onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() }
                                    }
                                }
                            )
                        }

                        "split", "extract", "delete", "duplicate" -> {
                            Text(
                                text = if (activeAction == "duplicate") "Duplicate Specific Pages"
                                else "Split & Individual Page Selection",
                                style = MaterialTheme.typography.titleMedium
                            )

                            if (activeAction != "duplicate" && totalPages > 0) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = if (keptPages.isEmpty()) "All pages removed — restore at least 1 page to export"
                                            else "Output will keep ${keptPages.size} of $totalPages page(s): $keptRangeFormatted",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        if (removedPages.isNotEmpty()) {
                                            Text(
                                                text = "Removed pages: ${PdfEngine.formatPageRange(removedPages)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = pageRange,
                                onValueChange = { pageRange = it },
                                label = { Text("Quick range helper (e.g. 1-3, 5)") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            if (activeAction != "duplicate" && totalPages > 0) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    ElasticButton(
                                        text = "Keep Only Range",
                                        tonal = true,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            val keep = PdfEngine.parsePageRange(pageRange, totalPages)
                                            if (keep.isEmpty()) {
                                                Toast.makeText(context, "Enter a valid range (1-$totalPages)", Toast.LENGTH_SHORT).show()
                                            } else {
                                                removedPages = (1..totalPages).filter { it !in keep }.toSet()
                                            }
                                        }
                                    )
                                    ElasticButton(
                                        text = "Remove Range",
                                        tonal = true,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            val rem = PdfEngine.parsePageRange(pageRange, totalPages)
                                            if (rem.isEmpty()) {
                                                Toast.makeText(context, "Enter a valid range (1-$totalPages)", Toast.LENGTH_SHORT).show()
                                            } else {
                                                removedPages = removedPages + rem
                                            }
                                        }
                                    )
                                }
                            }

                            when (activeAction) {
                                "duplicate" -> {
                                    ElasticButton(
                                        text = "Duplicate Pages & Export",
                                        icon = Icons.Rounded.Share,
                                        enabled = selectedPdfs.isNotEmpty(),
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = {
                                            scope.launch {
                                                busy = true
                                                val sourceUri = selectedPdfs.first()
                                                val res = withContext(Dispatchers.IO) {
                                                    PdfEngine.duplicatePages(context, sourceUri, pageRange)
                                                }
                                                busy = false
                                                res.onSuccess { exportPdfBytes(it, outputNameFor(sourceUri, "duplicated")) }
                                                    .onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() }
                                            }
                                        }
                                    )
                                }

                                "delete" -> {
                                    HoldToConfirmButton(
                                        text = if (removedPages.isNotEmpty()) "Hold to Export Without ${removedPages.size} Page(s)"
                                        else "Hold to Delete Range & Export",
                                        holdingText = "Building PDF…",
                                        confirmedText = "Exporting…",
                                        icon = Icons.Rounded.DeleteOutline,
                                        modifier = Modifier.fillMaxWidth(),
                                        onConfirmed = {
                                            if (selectedPdfs.isNotEmpty()) {
                                                scope.launch {
                                                    busy = true
                                                    val sourceUri = selectedPdfs.first()
                                                    val res = withContext(Dispatchers.IO) {
                                                        if (removedPages.isNotEmpty()) {
                                                            PdfEngine.exportSelectedPages(context, sourceUri, keptPages)
                                                        } else {
                                                            PdfEngine.extractOrDeletePages(context, sourceUri, pageRange, deleteMode = true)
                                                        }
                                                    }
                                                    busy = false
                                                    res.onSuccess { exportPdfBytes(it, outputNameFor(sourceUri, "trimmed")) }
                                                        .onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() }
                                                }
                                            }
                                        }
                                    )
                                }

                                else -> {
                                    MorphingProgressButton(
                                        text = if (keptPages.isNotEmpty()) "Export ${keptPages.size} Kept Page(s) as PDF"
                                        else "Export Split PDF",
                                        icon = Icons.Rounded.Share,
                                        state = exportState,
                                        progress = exportProgress,
                                        enabled = selectedPdfs.isNotEmpty() && keptPages.isNotEmpty(),
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = {
                                            scope.launch {
                                                exportState = MorphButtonState.RUNNING
                                                exportProgress = 0.35f
                                                val sourceUri = selectedPdfs.first()
                                                val suffix = if (activeAction == "extract") "extracted" else "split"
                                                val res = withContext(Dispatchers.IO) {
                                                    PdfEngine.exportSelectedPages(context, sourceUri, keptPages)
                                                }
                                                exportProgress = 0.95f
                                                res.onSuccess { bytes ->
                                                    exportProgress = 1f
                                                    exportState = MorphButtonState.DONE
                                                    exportPdfBytes(bytes, outputNameFor(sourceUri, suffix))
                                                }.onFailure {
                                                    exportState = MorphButtonState.IDLE
                                                    Toast.makeText(context, it.message, Toast.LENGTH_LONG).show()
                                                }
                                                delay(700)
                                                exportState = MorphButtonState.IDLE
                                                exportProgress = 0f
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        "rotate" -> {
                            Text("Individual Page Rotation", style = MaterialTheme.typography.titleMedium)
                            val rotatedSummary = remember(pageRotations) {
                                pageRotations.entries
                                    .sortedBy { it.key }
                                    .joinToString(", ") { (p, deg) -> "P$p (${deg}°)" }
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = if (pageRotations.isEmpty()) {
                                            "No pages rotated yet"
                                        } else {
                                            "Rotated ${pageRotations.size} page(s): $rotatedSummary"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "Use ↺ or ↻ on any page card above to rotate only that page — other pages stay unchanged.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                            }
                            MorphingProgressButton(
                                text = if (pageRotations.isEmpty()) "Rotate a Page to Export"
                                else "Export Rotated PDF (${pageRotations.size} page${if (pageRotations.size == 1) "" else "s"})",
                                icon = Icons.Rounded.Share,
                                state = exportState,
                                progress = exportProgress,
                                enabled = selectedPdfs.isNotEmpty() && pageRotations.isNotEmpty(),
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    scope.launch {
                                        exportState = MorphButtonState.RUNNING
                                        exportProgress = 0.35f
                                        val sourceUri = selectedPdfs.first()
                                        val res = withContext(Dispatchers.IO) {
                                            PdfEngine.rotatePagesIndividually(context, sourceUri, pageRotations)
                                        }
                                        exportProgress = 0.95f
                                        res.onSuccess { bytes ->
                                            exportProgress = 1f
                                            exportState = MorphButtonState.DONE
                                            exportPdfBytes(bytes, outputNameFor(sourceUri, "rotated"))
                                        }.onFailure {
                                            exportState = MorphButtonState.IDLE
                                            Toast.makeText(context, it.message, Toast.LENGTH_LONG).show()
                                        }
                                        delay(700)
                                        exportState = MorphButtonState.IDLE
                                        exportProgress = 0f
                                    }
                                }
                            )
                        }

                        "sign" -> {
                            Text("Draw your signature below:", style = MaterialTheme.typography.titleSmall)
                            ComposeCanvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(androidx.compose.ui.graphics.Color.White)
                                    .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                                    .pointerInput(Unit) {
                                        detectDragGestures(
                                            onDragStart = { offset -> activeStroke = listOf(offset) },
                                            onDrag = { change, _ ->
                                                change.consume()
                                                activeStroke = activeStroke + change.position
                                            },
                                            onDragEnd = {
                                                if (activeStroke.size > 1) strokes.add(activeStroke)
                                                activeStroke = emptyList()
                                            }
                                        )
                                    }
                            ) {
                                val allPaths = strokes + listOf(activeStroke)
                                allPaths.forEach { pts ->
                                    for (i in 0 until pts.size - 1) {
                                        drawLine(
                                            color = androidx.compose.ui.graphics.Color(0xFF1A237E),
                                            start = pts[i],
                                            end = pts[i + 1],
                                            strokeWidth = 7f,
                                            cap = StrokeCap.Round
                                        )
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = signPage,
                                    onValueChange = { signPage = it.filter(Char::isDigit) },
                                    label = { Text("Target Page") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                                ElasticButton(
                                    text = "Clear",
                                    icon = Icons.Rounded.Clear,
                                    tonal = true,
                                    onClick = { strokes.clear(); activeStroke = emptyList() }
                                )
                            }
                            ElasticButton(
                                text = "Stamp Signature & Export PDF",
                                icon = Icons.Rounded.Share,
                                enabled = selectedPdfs.isNotEmpty() && strokes.isNotEmpty(),
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    scope.launch {
                                        busy = true
                                        val sourceUri = selectedPdfs.first()
                                        val sigBmp = renderSignatureBitmap(strokes.toList())
                                        val pIdx = (signPage.toIntOrNull() ?: 1) - 1
                                        val res = withContext(Dispatchers.IO) {
                                            PdfEngine.stampSignatureOnPdf(context, sourceUri, sigBmp, pIdx)
                                        }
                                        busy = false
                                        res.onSuccess { exportPdfBytes(it, outputNameFor(sourceUri, "signed")) }
                                            .onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() }
                                    }
                                }
                            )
                        }

                        "watermark", "page_numbers" -> {
                            if (activeAction == "watermark") {
                                OutlinedTextField(
                                    value = watermarkText,
                                    onValueChange = { watermarkText = it },
                                    label = { Text("Watermark text") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                            } else {
                                Text("Adds clean centered 'Page X / N' footers to every page.", style = MaterialTheme.typography.bodyMedium)
                            }
                            ElasticButton(
                                text = "Apply & Share PDF",
                                icon = Icons.Rounded.Share,
                                enabled = selectedPdfs.isNotEmpty(),
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    scope.launch {
                                        busy = true
                                        val sourceUri = selectedPdfs.first()
                                        val suffix = if (activeAction == "watermark") "watermarked" else "numbered"
                                        val res = withContext(Dispatchers.IO) {
                                            PdfEngine.addWatermarkOrPageNumbers(
                                                context,
                                                sourceUri,
                                                watermarkText = if (activeAction == "watermark") watermarkText else "",
                                                addPageNumbers = activeAction == "page_numbers"
                                            )
                                        }
                                        busy = false
                                        res.onSuccess { exportPdfBytes(it, outputNameFor(sourceUri, suffix)) }
                                            .onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() }
                                    }
                                }
                            )
                        }

                        "pdf_to_images" -> {
                            Text("Render every page of your PDF to crisp PNGs bundled in a ZIP.", style = MaterialTheme.typography.bodyMedium)
                            ElasticButton(
                                text = "Export Pages as PNG ZIP",
                                icon = Icons.Rounded.Share,
                                enabled = selectedPdfs.isNotEmpty(),
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    scope.launch {
                                        busy = true
                                        val sourceUri = selectedPdfs.first()
                                        val res = withContext(Dispatchers.IO) {
                                            PdfEngine.renderPageThumbnails(context, sourceUri, maxPages = 30, thumbWidth = 1240)
                                        }
                                        res.onSuccess { pages ->
                                            val entries = pages.mapIndexed { idx, bmp ->
                                                "page_${idx + 1}.png" to ImageEngine.compressBitmap(bmp, "PNG", 100).first
                                            }
                                            val zip = FileEngine.createZip(entries)
                                            val file = FileExportHelper.exportFile(
                                                context,
                                                outputNameFor(sourceUri, "pages", "zip"),
                                                zip
                                            )
                                            FileExportHelper.shareFile(context, file, "application/zip")
                                        }.onFailure {
                                            Toast.makeText(context, it.message, Toast.LENGTH_LONG).show()
                                        }
                                        busy = false
                                    }
                                }
                            )
                        }

                        "to_text" -> {
                            ElasticButton(
                                text = "Extract Text from PDF",
                                enabled = selectedPdfs.isNotEmpty(),
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    scope.launch {
                                        busy = true
                                        val res = withContext(Dispatchers.IO) { PdfEngine.extractText(context, selectedPdfs.first()) }
                                        busy = false
                                        res.onSuccess { extractedText = it.ifEmpty { "(No selectable text found)" } }
                                            .onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() }
                                    }
                                }
                            )
                            if (extractedText.isNotEmpty()) {
                                Text(extractedText.take(2500), style = MaterialTheme.typography.bodySmall)
                                CopyShareRow(
                                    onCopy = { FileExportHelper.copyToClipboard(context, "PDF Text", extractedText) },
                                    onShare = { FileExportHelper.shareText(context, extractedText) }
                                )
                            }
                        }

                        "protect", "unlock" -> {
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                label = { Text(if (activeAction == "protect") "New PDF Password" else "Current PDF Password") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            ElasticButton(
                                text = if (activeAction == "protect") "Encrypt & Share PDF" else "Unlock & Share PDF",
                                icon = Icons.Rounded.Share,
                                enabled = selectedPdfs.isNotEmpty() && password.isNotEmpty(),
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    scope.launch {
                                        busy = true
                                        val sourceUri = selectedPdfs.first()
                                        val suffix = if (activeAction == "protect") "protected" else "unlocked"
                                        val res = withContext(Dispatchers.IO) {
                                            if (activeAction == "protect") PdfEngine.protectPdf(context, sourceUri, password)
                                            else PdfEngine.unlockPdf(context, sourceUri, password)
                                        }
                                        busy = false
                                        res.onSuccess { exportPdfBytes(it, outputNameFor(sourceUri, suffix)) }
                                            .onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() }
                                    }
                                }
                            )
                        }

                        else -> {
                            Text(
                                "Pick a PDF above to inspect any page full screen, remove individual pages, or switch tabs to Merge, Compress, Split, Sign, Watermark, Extract Text, Protect, or Unlock.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interactive PDF Page Card with one-tap Full-Screen Expand and individual Remove / Restore toggle.
 */
@Composable
private fun PdfSelectablePageCard(
    pageNum: Int,
    bitmap: Bitmap,
    isRemoved: Boolean,
    onExpandFullScreen: () -> Unit,
    onToggleRemove: () -> Unit
) {
    val cardAlpha by animateFloatAsState(
        targetValue = if (isRemoved) 0.42f else 1f,
        animationSpec = spring(stiffness = 380f),
        label = "pdfPageAlpha"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isRemoved) MaterialTheme.colorScheme.error
        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        label = "pdfPageBorder"
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isRemoved) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
        else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(if (isRemoved) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier.width(142.dp)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(androidx.compose.ui.graphics.Color.White)
                    .clickable(onClick = onExpandFullScreen)
            ) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Page $pageNum — tap to expand full screen",
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(cardAlpha),
                    contentScale = ContentScale.Fit
                )

                // Top-right Full-Screen Expand icon pill
                Surface(
                    shape = CircleShape,
                    color = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.62f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(28.dp)
                        .clickable(onClick = onExpandFullScreen)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Fullscreen,
                            contentDescription = "Expand page $pageNum full screen",
                            tint = androidx.compose.ui.graphics.Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Centered REMOVED pill badge when page is excluded
                if (isRemoved) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Text(
                            text = "REMOVED",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onError,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Page $pageNum",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isRemoved) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = CircleShape,
                    color = if (isRemoved) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onToggleRemove)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = if (isRemoved) Icons.AutoMirrored.Rounded.Undo else Icons.Rounded.DeleteOutline,
                            contentDescription = if (isRemoved) "Restore page $pageNum" else "Remove page $pageNum",
                            tint = if (isRemoved) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (isRemoved) "Undo" else "Remove",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isRemoved) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }
    }
}

/**
 * Interactive PDF Page Card for Rotate PDF mode with smooth shortest-path spring rotation,
 * full-screen expand, angle badge, and per-page Rotate Left / Rotate Right controls.
 */
@Composable
private fun PdfRotatablePageCard(
    pageNum: Int,
    bitmap: Bitmap,
    rotationDeg: Int,
    onExpandFullScreen: () -> Unit,
    onRotateLeft: () -> Unit,
    onRotateRight: () -> Unit
) {
    val isRotated = rotationDeg != 0
    val borderColor by animateColorAsState(
        targetValue = if (isRotated) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        label = "rotPageBorder"
    )
    val visualRotation = remember(pageNum) {
        androidx.compose.animation.core.Animatable(rotationDeg.toFloat())
    }
    LaunchedEffect(rotationDeg) {
        val current = visualRotation.value
        val targetMod = rotationDeg.mod(360).toFloat()
        val currentMod = ((current % 360f) + 360f) % 360f
        var shortestDelta = targetMod - currentMod
        if (shortestDelta > 180f) shortestDelta -= 360f
        if (shortestDelta < -180f) shortestDelta += 360f
        if (kotlin.math.abs(shortestDelta) > 0.1f) {
            visualRotation.animateTo(
                targetValue = current + shortestDelta,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 280f)
            )
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isRotated) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
        else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(if (isRotated) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier.width(146.dp)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(androidx.compose.ui.graphics.Color.White)
                    .clickable(onClick = onExpandFullScreen)
            ) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Page $pageNum — tap to expand full screen",
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = visualRotation.value },
                    contentScale = ContentScale.Fit
                )

                // Top-left rotation angle badge when rotated
                if (isRotated) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = "${rotationDeg}°",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }

                // Top-right Full-Screen Expand icon pill
                Surface(
                    shape = CircleShape,
                    color = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.62f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(28.dp)
                        .clickable(onClick = onExpandFullScreen)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Fullscreen,
                            contentDescription = "Expand page $pageNum full screen",
                            tint = androidx.compose.ui.graphics.Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Page $pageNum",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isRotated) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    fontWeight = if (isRotated) FontWeight.Bold else FontWeight.Medium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onRotateLeft)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.RotateLeft,
                                contentDescription = "Rotate page $pageNum left",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onRotateRight)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.RotateRight,
                                contentDescription = "Rotate page $pageNum right",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-Screen Pinch-to-Zoom & Pan PDF Page Inspector with Previous/Next navigation and in-viewer Rotate or Remove/Restore.
 */
@Composable
private fun FullScreenPdfPageDialog(
    pdfUri: Uri?,
    thumbnails: List<Bitmap>,
    currentIndex: Int,
    removedPages: Set<Int>,
    pageRotations: Map<Int, Int> = emptyMap(),
    rotateMode: Boolean = false,
    onNavigatePage: (Int) -> Unit,
    onToggleRemovePage: (Int) -> Unit,
    onRotatePage: ((Int, Int) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val pageNum = currentIndex + 1
    val isRemoved = pageNum in removedPages
    val pageRotation = pageRotations[pageNum] ?: 0
    val fallbackThumb = thumbnails.getOrNull(currentIndex)

    var hiResBitmap by remember(currentIndex, pdfUri) { mutableStateOf<Bitmap?>(null) }
    var loadingHiRes by remember(currentIndex, pdfUri) { mutableStateOf(pdfUri != null) }
    var zoom by remember(currentIndex) { mutableFloatStateOf(1f) }
    var pan by remember(currentIndex) { mutableStateOf(Offset.Zero) }

    val visualRotation = remember(currentIndex) {
        androidx.compose.animation.core.Animatable(pageRotation.toFloat())
    }
    LaunchedEffect(pageRotation, currentIndex) {
        val current = visualRotation.value
        val targetMod = pageRotation.mod(360).toFloat()
        val currentMod = ((current % 360f) + 360f) % 360f
        var shortestDelta = targetMod - currentMod
        if (shortestDelta > 180f) shortestDelta -= 360f
        if (shortestDelta < -180f) shortestDelta += 360f
        if (kotlin.math.abs(shortestDelta) > 0.1f) {
            visualRotation.animateTo(
                targetValue = current + shortestDelta,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 280f)
            )
        }
    }

    LaunchedEffect(currentIndex, pdfUri) {
        if (pdfUri == null) {
            hiResBitmap = fallbackThumb
            loadingHiRes = false
            return@LaunchedEffect
        }
        loadingHiRes = true
        hiResBitmap = withContext(Dispatchers.IO) {
            PdfEngine.renderSinglePageHighRes(context, pdfUri, currentIndex, targetWidth = 1600)
                .getOrDefault(fallbackThumb)
        }
        loadingHiRes = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(androidx.compose.ui.graphics.Color(0xF2100D16))
                .statusBarsPadding()
        ) {
            // Top bar: Page title, Zoom presets, Close
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Page $pageNum of ${thumbnails.size}",
                        style = MaterialTheme.typography.titleLarge,
                        color = androidx.compose.ui.graphics.Color.White
                    )
                    Text(
                        text = if (loadingHiRes) "Sharpening high-res render…"
                        else "Pinch to zoom (${"%.1f".format(zoom)}×)" +
                            if (pageRotation != 0) " • ${pageRotation}°" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.72f)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ElasticPill(
                        label = if (zoom > 1.1f) "Reset 1×" else "Zoom 2×",
                        icon = Icons.Rounded.ZoomIn,
                        selected = zoom > 1.1f,
                        onClick = {
                            if (zoom > 1.1f) {
                                zoom = 1f; pan = Offset.Zero
                            } else {
                                zoom = 2.2f
                            }
                        }
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close full screen",
                            tint = androidx.compose.ui.graphics.Color.White
                        )
                    }
                }
            }

            // Zoomable & Pannable Full-Screen Page Canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .pointerInput(currentIndex) {
                        detectTransformGestures { _, panChange, zoomChange, _ ->
                            val newZoom = (zoom * zoomChange).coerceIn(1f, 4f)
                            zoom = newZoom
                            pan = if (newZoom <= 1.02f) Offset.Zero
                            else Offset(
                                (pan.x + panChange.x).coerceIn(-600f * newZoom, 600f * newZoom),
                                (pan.y + panChange.y).coerceIn(-800f * newZoom, 800f * newZoom)
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                val activeBmp = hiResBitmap ?: fallbackThumb
                if (activeBmp != null) {
                    Image(
                        bitmap = activeBmp.asImageBitmap(),
                        contentDescription = "Full screen PDF page $pageNum",
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                rotationZ = visualRotation.value
                                scaleX = zoom
                                scaleY = zoom
                                translationX = pan.x
                                translationY = pan.y
                            },
                        contentScale = ContentScale.Fit
                    )
                }
                if (!rotateMode && isRemoved) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp)
                    ) {
                        Text(
                            text = "MARKED FOR REMOVAL",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onError,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Bottom bar: Prev | Rotate Left/Right OR Remove/Restore Page | Next
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { onNavigatePage(currentIndex - 1) },
                    enabled = currentIndex > 0
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Previous page",
                        tint = if (currentIndex > 0) androidx.compose.ui.graphics.Color.White
                        else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.3f),
                        modifier = Modifier.size(32.dp)
                    )
                }

                if (rotateMode && onRotatePage != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ElasticButton(
                            text = "Left",
                            icon = Icons.AutoMirrored.Rounded.RotateLeft,
                            tonal = true,
                            onClick = { onRotatePage(pageNum, -90) }
                        )
                        ElasticButton(
                            text = "Right",
                            icon = Icons.AutoMirrored.Rounded.RotateRight,
                            onClick = { onRotatePage(pageNum, 90) }
                        )
                    }
                } else {
                    ElasticButton(
                        text = if (isRemoved) "Restore Page $pageNum" else "Remove Page $pageNum",
                        icon = if (isRemoved) Icons.AutoMirrored.Rounded.Undo else Icons.Rounded.DeleteOutline,
                        tonal = isRemoved,
                        onClick = { onToggleRemovePage(pageNum) }
                    )
                }

                IconButton(
                    onClick = { onNavigatePage(currentIndex + 1) },
                    enabled = currentIndex < thumbnails.lastIndex
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Next page",
                        tint = if (currentIndex < thumbnails.lastIndex) androidx.compose.ui.graphics.Color.White
                        else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.3f),
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }
    }
}

private fun renderSignatureBitmap(strokes: List<List<Offset>>): Bitmap {
    val w = 720
    val h = 260
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1A237E")
        strokeWidth = 7f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    strokes.forEach { pts ->
        if (pts.size > 1) {
            val path = Path()
            path.moveTo(pts.first().x * 0.7f, pts.first().y * 0.6f)
            pts.drop(1).forEach { p -> path.lineTo(p.x * 0.7f, p.y * 0.6f) }
            c.drawPath(path, paint)
        }
    }
    return bmp
}
