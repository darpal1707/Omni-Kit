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
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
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
import com.omnikit.app.ui.components.SkeletonHandoffContainer
import com.omnikit.app.ui.components.VelocityTiltScrubber
import com.omnikit.app.util.FileExportHelper
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PdfToolWorkspace(
    tool: ToolDefinition,
    droppedPayload: DroppedPayload?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedPdfs by remember {
        mutableStateOf(
            droppedPayload?.uriString?.takeIf { droppedPayload.mimeType == "application/pdf" }
                ?.let { listOf(Uri.parse(it)) } ?: emptyList()
        )
    }
    var selectedImages by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var summary by remember { mutableStateOf<PdfSummary?>(null) }
    var thumbnails by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var extractedText by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    var activeAction by remember { mutableStateOf(tool.mode) }
    var pageRange by remember { mutableStateOf("1") }
    var rotateDeg by remember { mutableIntStateOf(90) }
    var compressQuality by remember { mutableFloatStateOf(0.6f) }
    var watermarkText by remember { mutableStateOf("CONFIDENTIAL") }
    var password by remember { mutableStateOf("") }
    var signPage by remember { mutableStateOf("1") }

    // Finger-draw signature strokes
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var activeStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }

    val pickPdf = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) selectedPdfs = uris
    }
    val pickImages = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) selectedImages = uris
    }

    LaunchedEffect(selectedPdfs) {
        val first = selectedPdfs.firstOrNull() ?: return@LaunchedEffect
        busy = true
        withContext(Dispatchers.IO) {
            PdfEngine.inspectPdf(context, first).onSuccess { summary = it }
            PdfEngine.renderPageThumbnails(context, first, maxPages = 10, thumbWidth = 340)
                .onSuccess { thumbnails = it }
        }
        busy = false
    }

    fun exportPdfBytes(bytes: ByteArray, fileName: String) {
        val file = FileExportHelper.exportFile(context, fileName, bytes)
        FileExportHelper.shareFile(context, file, "application/pdf")
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val modes = listOf(
                    "studio" to "Overview",
                    "merge" to "Merge",
                    "compress" to "Compress",
                    "split" to "Extract",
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
                itemsIndexed(modes) { _, (id, label) ->
                    ElasticPill(label = label, selected = activeAction == id, onClick = { activeAction = id })
                }
            }
        }

        item {
            if (activeAction == "images_to_pdf") {
                ElasticButton(
                    text = "Pick Images (${selectedImages.size} selected)",
                    icon = Icons.Rounded.AddPhotoAlternate,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { pickImages.launch("image/*") }
                )
            } else {
                ElasticButton(
                    text = if (activeAction == "merge") "Pick 2+ PDFs (${selectedPdfs.size} selected)"
                    else "Pick PDF Document (${selectedPdfs.size})",
                    icon = Icons.Rounded.PictureAsPdf,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { pickPdf.launch("application/pdf") }
                )
            }
        }

        if (busy) {
            item { ExpressiveProcessingBanner("Processing PDF on-device…") }
        }

        summary?.let { info ->
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    MetricPill("Pages", "${info.pageCount}", Modifier.weight(1f))
                    MetricPill(
                        "Security",
                        if (info.isEncrypted) "Protected" else "Open",
                        Modifier.weight(1f),
                        accent = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        if (thumbnails.isNotEmpty() || busy) {
            item {
                Text("Page Previews (rendered locally)", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                SkeletonHandoffContainer(
                    isLoading = busy && thumbnails.isEmpty(),
                    skeletonHeight = 188.dp,
                    cornerRadius = 18.dp
                ) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(thumbnails) { idx, bmp ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "Page ${idx + 1}",
                                        modifier = Modifier
                                            .width(120.dp)
                                            .height(160.dp)
                                            .clip(RoundedCornerShape(10.dp)),
                                        contentScale = ContentScale.Fit
                                    )
                                    Text("Page ${idx + 1}", style = MaterialTheme.typography.labelSmall)
                                }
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
                                        res.onSuccess { exportPdfBytes(it, "omnikit_merged.pdf") }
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
                                        res.onSuccess { exportPdfBytes(it, "omnikit_images.pdf") }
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
                                        val res = withContext(Dispatchers.IO) {
                                            PdfEngine.compressPdf(context, selectedPdfs.first(), compressQuality)
                                        }
                                        busy = false
                                        res.onSuccess { exportPdfBytes(it, "omnikit_compressed.pdf") }
                                            .onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() }
                                    }
                                }
                            )
                        }

                        "split", "extract", "delete", "duplicate" -> {
                            OutlinedTextField(
                                value = pageRange,
                                onValueChange = { pageRange = it },
                                label = { Text("Page ranges (e.g. 1-3, 5)") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            if (activeAction == "delete") {
                                HoldToConfirmButton(
                                    text = "Hold to Delete Pages & Export",
                                    holdingText = "Deleting pages…",
                                    confirmedText = "Exporting…",
                                    icon = Icons.Rounded.Clear,
                                    modifier = Modifier.fillMaxWidth(),
                                    onConfirmed = {
                                        if (selectedPdfs.isNotEmpty()) {
                                            scope.launch {
                                                busy = true
                                                val res = withContext(Dispatchers.IO) {
                                                    PdfEngine.extractOrDeletePages(context, selectedPdfs.first(), pageRange, deleteMode = true)
                                                }
                                                busy = false
                                                res.onSuccess { exportPdfBytes(it, "omnikit_deleted.pdf") }
                                                    .onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() }
                                            }
                                        }
                                    }
                                )
                            } else {
                                val label = if (activeAction == "duplicate") "Duplicate Pages & Export" else "Extract Pages & Export"
                                ElasticButton(
                                    text = label,
                                    icon = Icons.Rounded.Share,
                                    enabled = selectedPdfs.isNotEmpty(),
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = {
                                        scope.launch {
                                            busy = true
                                            val res = withContext(Dispatchers.IO) {
                                                when (activeAction) {
                                                    "duplicate" -> PdfEngine.duplicatePages(context, selectedPdfs.first(), pageRange)
                                                    else -> PdfEngine.extractOrDeletePages(
                                                        context, selectedPdfs.first(), pageRange, deleteMode = false
                                                    )
                                                }
                                            }
                                            busy = false
                                            res.onSuccess { exportPdfBytes(it, "omnikit_${activeAction}.pdf") }
                                                .onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() }
                                        }
                                    }
                                )
                            }
                        }

                        "rotate" -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(90, 180, 270).forEach { d ->
                                    ElasticPill(label = "${d}°", selected = rotateDeg == d, onClick = { rotateDeg = d })
                                }
                            }
                            OutlinedTextField(
                                value = pageRange,
                                onValueChange = { pageRange = it },
                                label = { Text("Pages (blank = all pages)") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            ElasticButton(
                                text = "Rotate & Export PDF",
                                icon = Icons.Rounded.Share,
                                enabled = selectedPdfs.isNotEmpty(),
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    scope.launch {
                                        busy = true
                                        val res = withContext(Dispatchers.IO) {
                                            PdfEngine.rotatePages(context, selectedPdfs.first(), rotateDeg, pageRange)
                                        }
                                        busy = false
                                        res.onSuccess { exportPdfBytes(it, "omnikit_rotated.pdf") }
                                            .onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() }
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
                                        val sigBmp = renderSignatureBitmap(strokes.toList())
                                        val pIdx = (signPage.toIntOrNull() ?: 1) - 1
                                        val res = withContext(Dispatchers.IO) {
                                            PdfEngine.stampSignatureOnPdf(context, selectedPdfs.first(), sigBmp, pIdx)
                                        }
                                        busy = false
                                        res.onSuccess { exportPdfBytes(it, "omnikit_signed.pdf") }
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
                                        val res = withContext(Dispatchers.IO) {
                                            PdfEngine.addWatermarkOrPageNumbers(
                                                context,
                                                selectedPdfs.first(),
                                                watermarkText = if (activeAction == "watermark") watermarkText else "",
                                                addPageNumbers = activeAction == "page_numbers"
                                            )
                                        }
                                        busy = false
                                        res.onSuccess { exportPdfBytes(it, "omnikit_${activeAction}.pdf") }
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
                                        val res = withContext(Dispatchers.IO) {
                                            PdfEngine.renderPageThumbnails(context, selectedPdfs.first(), maxPages = 30, thumbWidth = 1240)
                                        }
                                        res.onSuccess { pages ->
                                            val entries = pages.mapIndexed { idx, bmp ->
                                                "page_${idx + 1}.png" to ImageEngine.compressBitmap(bmp, "PNG", 100).first
                                            }
                                            val zip = FileEngine.createZip(entries)
                                            val file = FileExportHelper.exportFile(context, "omnikit_pdf_pages.zip", zip)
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
                                        val res = withContext(Dispatchers.IO) {
                                            if (activeAction == "protect") PdfEngine.protectPdf(context, selectedPdfs.first(), password)
                                            else PdfEngine.unlockPdf(context, selectedPdfs.first(), password)
                                        }
                                        busy = false
                                        res.onSuccess { exportPdfBytes(it, "omnikit_${activeAction}.pdf") }
                                            .onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() }
                                    }
                                }
                            )
                        }

                        else -> {
                            Text(
                                "Pick a PDF above to inspect pages, or switch tabs above to Merge, Compress, Split, Sign, Watermark, Extract Text, Protect, or Unlock.",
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
