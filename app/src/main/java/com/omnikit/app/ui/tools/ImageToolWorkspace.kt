package com.omnikit.app.ui.tools

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Flip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.omnikit.app.engines.FileEngine
import com.omnikit.app.engines.ImageEditParams
import com.omnikit.app.engines.ImageEngine
import com.omnikit.app.model.DroppedPayload
import com.omnikit.app.model.ToolDefinition
import com.omnikit.app.ui.components.CopyShareRow
import com.omnikit.app.ui.components.ElasticButton
import com.omnikit.app.ui.components.ElasticPill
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
fun ImageToolWorkspace(
    tool: ToolDefinition,
    droppedPayload: DroppedPayload?
) {
    if (tool.mode in IMAGE_EXTENDED_MODES) {
        ImageExtendedWorkspace(tool, droppedPayload)
        return
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isBatchMode = tool.mode.startsWith("batch")

    var sourceUri by remember {
        mutableStateOf(
            droppedPayload?.uriString?.takeIf { droppedPayload.mimeType.startsWith("image/") }
                ?.let { Uri.parse(it) }
        )
    }
    var batchUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var originalBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var exifMap by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var paletteHexes by remember { mutableStateOf<List<String>>(emptyList()) }
    var base64Output by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var exportState by remember { mutableStateOf(MorphButtonState.IDLE) }
    var exportProgress by remember { mutableFloatStateOf(0f) }

    // Initial mode-specific presets
    val initialFormat = when (tool.mode) {
        "convert_png", "remove_bg", "avatar", "screenshot" -> "PNG"
        "convert_jpg" -> "JPEG"
        "compress", "compress_webp", "convert_webp" -> "WEBP"
        else -> "JPEG"
    }
    val socialPresetDim = when (tool.mode) {
        "social_ig_post" -> 1080 to 1080
        "social_ig_story" -> 1080 to 1920
        "social_x_post" -> 1600 to 900
        "social_x_header" -> 1500 to 500
        "social_li_post" -> 1200 to 627
        else -> null
    }

    var format by remember { mutableStateOf(initialFormat) }
    var quality by remember { mutableIntStateOf(if (tool.mode in setOf("compress", "compress_webp", "batch_compress")) 72 else 90) }
    var brightness by remember { mutableFloatStateOf(0f) }
    var contrast by remember { mutableFloatStateOf(1f) }
    var saturation by remember { mutableFloatStateOf(1f) }
    var filterPreset by remember { mutableStateOf("None") }
    var rotation by remember { mutableFloatStateOf(0f) }
    var flipH by remember { mutableStateOf(false) }
    var flipV by remember { mutableStateOf(false) }
    var cropRatio by remember { mutableStateOf("Original") }
    var targetW by remember { mutableStateOf(socialPresetDim?.first?.toString() ?: "") }
    var targetH by remember { mutableStateOf(socialPresetDim?.second?.toString() ?: "") }
    var resizeDirty by remember { mutableStateOf(socialPresetDim != null) }
    val isResizeTool = tool.mode in setOf("editor", "batch", "resize", "batch_resize") || socialPresetDim != null
    var watermark by remember { mutableStateOf(if (tool.mode == "watermark") "OmniKit" else "") }
    var screenshotPad by remember { mutableIntStateOf(if (tool.mode == "screenshot") 72 else 0) }
    var removeBgTol by remember { mutableIntStateOf(if (tool.mode == "remove_bg") 32 else 0) }
    var circularAvatar by remember { mutableStateOf(tool.mode == "avatar") }
    var estimatedSize by remember { mutableStateOf<Long?>(null) }

    val singlePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) sourceUri = uri
    }
    val multiPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) {
            batchUris = uris
            sourceUri = uris.first()
        }
    }

    LaunchedEffect(sourceUri) {
        val u = sourceUri ?: return@LaunchedEffect
        busy = true
        rotation = 0f
        flipH = false
        flipV = false
        resizeDirty = socialPresetDim != null
        withContext(Dispatchers.IO) {
            ImageEngine.decodeSampledBitmap(context, u).onSuccess { bmp ->
                originalBitmap = bmp
                if (socialPresetDim == null) {
                    targetW = bmp.width.toString()
                    targetH = bmp.height.toString()
                }
                exifMap = ImageEngine.readExifMetadata(context, u)
                paletteHexes = ImageEngine.extractDominantPalette(bmp)
            }
        }
        busy = false
    }

    // Live reactive re-render whenever parameters change
    LaunchedEffect(
        originalBitmap, brightness, contrast, saturation, filterPreset, rotation,
        flipH, flipV, cropRatio, targetW, targetH, resizeDirty, watermark, screenshotPad,
        removeBgTol, circularAvatar, format, quality
    ) {
        val src = originalBitmap ?: return@LaunchedEffect
        val applyResize = isResizeTool && resizeDirty
        val params = ImageEditParams(
            brightness = brightness,
            contrast = contrast,
            saturation = saturation,
            filterPreset = filterPreset,
            rotationDeg = rotation,
            flipH = flipH,
            flipV = flipV,
            watermarkText = watermark,
            targetWidth = if (applyResize) targetW.toIntOrNull()?.coerceIn(32, 4096) else null,
            targetHeight = if (applyResize) targetH.toIntOrNull()?.coerceIn(32, 4096) else null,
            cropRatio = cropRatio,
            screenshotPadding = screenshotPad,
            removeSolidBgTolerance = removeBgTol,
            circularAvatar = circularAvatar
        )
        withContext(Dispatchers.Default) {
            val edited = ImageEngine.applyEdits(src, params)
            val (bytes, _) = ImageEngine.compressBitmap(edited, format, quality)
            previewBitmap = edited
            estimatedSize = bytes.size.toLong()
            if (tool.mode == "to_base64") {
                base64Output = ImageEngine.bitmapToBase64DataUrl(edited, format, quality)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ElasticButton(
                    text = if (isBatchMode) "Pick Multiple Images${if (batchUris.isNotEmpty()) " (${batchUris.size})" else ""}" else "Pick Image",
                    icon = Icons.Rounded.AddPhotoAlternate,
                    onClick = {
                        if (isBatchMode) multiPicker.launch("image/*")
                        else singlePicker.launch("image/*")
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        val preview = previewBitmap
        if (preview != null || busy) {
            item {
                SkeletonHandoffContainer(
                    isLoading = busy || preview == null,
                    skeletonHeight = 290.dp,
                    cornerRadius = 26.dp
                ) {
                    if (preview != null) {
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Image(
                                    bitmap = preview.asImageBitmap(),
                                    contentDescription = "Edited preview",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(250.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                    contentScale = ContentScale.Fit
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MetricPill(
                                        label = "Dimensions",
                                        value = "${preview.width}×${preview.height}",
                                        modifier = Modifier.weight(1f)
                                    )
                                    MetricPill(
                                        label = "Output ($format)",
                                        value = estimatedSize?.let { FileExportHelper.formatBytes(it) } ?: "—",
                                        modifier = Modifier.weight(1f),
                                        accent = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (preview != null) {
            val isFullEditor = tool.mode == "editor" || tool.mode == "batch"
            val showFormatCard = isFullEditor || tool.mode in setOf(
                "compress", "compress_webp", "convert", "convert_png", "convert_jpg", "convert_webp",
                "to_base64", "exif_strip", "batch_convert", "batch_compress"
            )
            val showFilters = isFullEditor || tool.mode == "filters"
            val showRotateFlip = isFullEditor || tool.mode in setOf("rotate", "flip", "batch_rotate", "batch_transform")
            val showCrop = isFullEditor || tool.mode in setOf("crop", "batch_crop", "batch_transform")
            val showResize = isFullEditor || tool.mode in setOf("resize", "batch_resize") || tool.mode.startsWith("social_")
            val showWatermark = isFullEditor || tool.mode == "watermark"
            val showScreenshotPad = isFullEditor || tool.mode == "screenshot"
            val showRemoveBg = isFullEditor || tool.mode == "remove_bg"
            val showAvatar = isFullEditor || tool.mode == "avatar"
            val showPalette = isFullEditor || tool.mode == "palette"
            val showExif = isFullEditor || tool.mode == "exif_inspect" || tool.mode == "exif_strip"

            // Format & Compression Quality (Velocity Tilt Scrubber)
            if (showFormatCard) {
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Export Format & Quality", style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("JPEG", "PNG", "WEBP").forEach { f ->
                                    ElasticPill(label = f, selected = format == f, onClick = { format = f })
                                }
                            }
                            if (format != "PNG") {
                                VelocityTiltScrubber(
                                    value = quality.toFloat(),
                                    valueRange = 10f..100f,
                                    onValueChange = { quality = it.roundToInt() },
                                    labelFormatter = { "${it.roundToInt()}%" }
                                )
                            }
                        }
                    }
                }
            }

            // Filters, Adjustments, Transform & Studio controls (scoped to relevant tool)
            if (showFilters || showRotateFlip || showCrop) {
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            val heading = when {
                                isFullEditor -> "Filters & Transform"
                                showFilters -> "Filters & Adjustments"
                                showRotateFlip -> "Rotate & Flip"
                                else -> "Crop Aspect Ratio"
                            }
                            Text(heading, style = MaterialTheme.typography.titleMedium)
                            if (showFilters) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf("None", "Grayscale", "Sepia", "Warm", "Cool", "Vintage", "Invert")) { f ->
                                        ElasticPill(label = f, selected = filterPreset == f, onClick = { filterPreset = f })
                                    }
                                }
                            }
                            if (showRotateFlip) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item {
                                        ElasticPill(
                                            label = "Rotate -90°",
                                            icon = Icons.AutoMirrored.Rounded.RotateLeft,
                                            selected = rotation != 0f,
                                            onClick = {
                                                rotation = (rotation + 270f) % 360f
                                                val prevW = targetW; targetW = targetH; targetH = prevW
                                            }
                                        )
                                    }
                                    item {
                                        ElasticPill(
                                            label = if (rotation != 0f) "Rotate +90° (${rotation.roundToInt()}°)" else "Rotate +90°",
                                            icon = Icons.AutoMirrored.Rounded.RotateRight,
                                            selected = rotation != 0f,
                                            onClick = {
                                                rotation = (rotation + 90f) % 360f
                                                val prevW = targetW; targetW = targetH; targetH = prevW
                                            }
                                        )
                                    }
                                    item {
                                        ElasticPill(
                                            label = "Flip H",
                                            icon = Icons.Rounded.Flip,
                                            selected = flipH,
                                            onClick = { flipH = !flipH }
                                        )
                                    }
                                    item {
                                        ElasticPill(
                                            label = "Flip V",
                                            selected = flipV,
                                            onClick = { flipV = !flipV }
                                        )
                                    }
                                }
                            }
                            if (showCrop) {
                                if (isFullEditor) {
                                    Text("Crop Aspect Ratio", style = MaterialTheme.typography.labelMedium)
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf("Original", "1:1", "4:3", "16:9", "9:16", "3:2")) { r ->
                                        ElasticPill(label = r, selected = cropRatio == r, onClick = { cropRatio = r })
                                    }
                                }
                            }
                            if (showFilters) {
                                Text("Brightness (${brightness.roundToInt()})", style = MaterialTheme.typography.labelMedium)
                                Slider(value = brightness, onValueChange = { brightness = it }, valueRange = -80f..80f)
                                Text("Contrast (%.2f×)".format(contrast), style = MaterialTheme.typography.labelMedium)
                                Slider(value = contrast, onValueChange = { contrast = it }, valueRange = 0.5f..1.8f)
                                Text("Saturation (%.2f×)".format(saturation), style = MaterialTheme.typography.labelMedium)
                                Slider(value = saturation, onValueChange = { saturation = it }, valueRange = 0f..2f)
                            }
                        }
                    }
                }
            }

            // Resize, Watermark, Screenshot Studio & Background Cutout (scoped to relevant tool)
            if (showResize || showWatermark || showScreenshotPad || showRemoveBg || showAvatar) {
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            val sectionHeading = when {
                                isFullEditor -> "Resize, Frame & Cutout"
                                showResize -> "Resize Dimensions"
                                showWatermark -> "Image Watermark"
                                showScreenshotPad -> "Screenshot Studio Frame"
                                showRemoveBg -> "Solid Background Cutout"
                                else -> "Avatar Ring"
                            }
                            Text(sectionHeading, style = MaterialTheme.typography.titleMedium)
                            if (showResize) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = targetW,
                                        onValueChange = { targetW = it.filter(Char::isDigit); resizeDirty = true },
                                        label = { Text("Width (px)") },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = targetH,
                                        onValueChange = { targetH = it.filter(Char::isDigit); resizeDirty = true },
                                        label = { Text("Height (px)") },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                }
                            }
                            if (showWatermark) {
                                OutlinedTextField(
                                    value = watermark,
                                    onValueChange = { watermark = it },
                                    label = { Text("Watermark text (optional)") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                            }
                            if (showScreenshotPad) {
                                Text("Screenshot Studio Frame Padding: ${screenshotPad}px", style = MaterialTheme.typography.labelMedium)
                                Slider(
                                    value = screenshotPad.toFloat(),
                                    onValueChange = { screenshotPad = it.roundToInt() },
                                    valueRange = 0f..160f
                                )
                            }
                            if (showRemoveBg) {
                                Text("Solid Background Key-Out Tolerance: $removeBgTol", style = MaterialTheme.typography.labelMedium)
                                Slider(
                                    value = removeBgTol.toFloat(),
                                    onValueChange = { removeBgTol = it.roundToInt(); if (it > 0) format = "PNG" },
                                    valueRange = 0f..90f
                                )
                            }
                            if (showAvatar) {
                                ElasticPill(
                                    label = if (circularAvatar) "Circular Avatar Ring: ON" else "Circular Avatar Ring: OFF",
                                    selected = circularAvatar,
                                    onClick = { circularAvatar = !circularAvatar; if (circularAvatar) format = "PNG" }
                                )
                            }
                        }
                    }
                }
            }

            // Palette Swatches
            if (showPalette && paletteHexes.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Extracted Dominant Colors (tap to copy)", style = MaterialTheme.typography.titleMedium)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(paletteHexes) { hex ->
                                    val c = runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(Color.Gray)
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.clickable {
                                            FileExportHelper.copyToClipboard(context, "HEX Color", hex)
                                        }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(c)
                                                .border(2.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(hex, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // EXIF Inspector
            if (showExif) {
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("EXIF Metadata Inspector", style = MaterialTheme.typography.titleMedium)
                            if (exifMap.isEmpty()) {
                                Text("No EXIF / GPS metadata found (clean image).", style = MaterialTheme.typography.bodySmall)
                            } else {
                                exifMap.forEach { (k, v) ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(k, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(v, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                            Text(
                                "Note: Re-exporting below automatically strips all EXIF & GPS tags privately.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Base64 Output
            if (tool.mode == "to_base64" && base64Output.isNotEmpty()) {
                item {
                    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Base64 Data URL (${base64Output.length} chars)", style = MaterialTheme.typography.titleMedium)
                            Text(base64Output.take(220) + "…", style = MaterialTheme.typography.bodySmall)
                            CopyShareRow(
                                onCopy = { FileExportHelper.copyToClipboard(context, "Base64 Image", base64Output) },
                                onShare = { FileExportHelper.shareText(context, base64Output) }
                            )
                        }
                    }
                }
            }

            // Export / Batch Export (Button to Progress morph!)
            item {
                MorphingProgressButton(
                    text = if (isBatchMode && batchUris.size > 1) "Export ${batchUris.size} Images as ZIP" else "Export & Share $format",
                    icon = Icons.Rounded.Share,
                    state = exportState,
                    progress = exportProgress,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        scope.launch {
                            exportState = MorphButtonState.RUNNING
                            exportProgress = 0.25f
                            val ext = format.lowercase().replace("jpeg", "jpg")
                            if (isBatchMode && batchUris.size > 1) {
                                val entries = withContext(Dispatchers.IO) {
                                    batchUris.mapIndexedNotNull { idx, u ->
                                        exportProgress = 0.25f + 0.65f * ((idx + 1f) / batchUris.size)
                                        ImageEngine.decodeSampledBitmap(context, u).getOrNull()?.let { b ->
                                            val applyResize = isResizeTool && resizeDirty
                                            val edited = ImageEngine.applyEdits(
                                                b,
                                                ImageEditParams(
                                                    brightness = brightness, contrast = contrast, saturation = saturation,
                                                    filterPreset = filterPreset, rotationDeg = rotation,
                                                    flipH = flipH, flipV = flipV,
                                                    watermarkText = watermark,
                                                    targetWidth = if (applyResize) targetW.toIntOrNull()?.coerceIn(32, 4096) else null,
                                                    targetHeight = if (applyResize) targetH.toIntOrNull()?.coerceIn(32, 4096) else null,
                                                    cropRatio = cropRatio,
                                                    screenshotPadding = screenshotPad,
                                                    removeSolidBgTolerance = removeBgTol,
                                                    circularAvatar = circularAvatar
                                                )
                                            )
                                            val (bytes, _) = ImageEngine.compressBitmap(edited, format, quality)
                                            "image_${idx + 1}.$ext" to bytes
                                        }
                                    }
                                }
                                val zip = FileEngine.createZip(entries)
                                val file = FileExportHelper.exportFile(context, "omnikit_${tool.id}.zip", zip)
                                exportProgress = 1f
                                exportState = MorphButtonState.DONE
                                FileExportHelper.shareFile(context, file, "application/zip")
                            } else {
                                exportProgress = 0.65f
                                val (bytes, mime) = withContext(Dispatchers.Default) {
                                    ImageEngine.compressBitmap(preview, format, quality)
                                }
                                exportProgress = 1f
                                val file = FileExportHelper.exportFile(context, "omnikit_${tool.id}.$ext", bytes)
                                exportState = MorphButtonState.DONE
                                FileExportHelper.shareFile(context, file, mime)
                            }
                            delay(750)
                            exportState = MorphButtonState.IDLE
                            exportProgress = 0f
                            Toast.makeText(context, "Exported locally!", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }
        } else {
            item {
                Surface(shape = RoundedCornerShape(26.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Pick a photo to start", style = MaterialTheme.typography.titleLarge)
                        Text(
                            tool.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
