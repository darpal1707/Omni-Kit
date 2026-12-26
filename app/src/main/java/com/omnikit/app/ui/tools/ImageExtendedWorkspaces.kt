package com.omnikit.app.ui.tools

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.omnikit.app.engines.FileEngine
import com.omnikit.app.engines.ImageEngine
import com.omnikit.app.engines.ImageExtendedEngine
import com.omnikit.app.engines.UtilityEngine
import com.omnikit.app.model.DroppedPayload
import com.omnikit.app.model.ToolDefinition
import com.omnikit.app.ui.components.CopyShareRow
import com.omnikit.app.ui.components.ElasticButton
import com.omnikit.app.ui.components.ElasticPill
import com.omnikit.app.ui.components.MetricPill
import com.omnikit.app.ui.components.TapPillGlideSegmentBar
import com.omnikit.app.util.FileExportHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

internal val IMAGE_EXTENDED_MODES = setOf(
    "fx_studio", "fx_grayscale", "fx_sepia", "fx_invert", "fx_duotone", "fx_posterize",
    "fx_threshold", "fx_emboss", "fx_edges", "fx_sketch", "fx_halftone", "fx_pixelate_all",
    "fx_colorize", "fx_vignette", "fx_grain", "fx_blur", "fx_sharpen", "fx_gamma",
    "fx_hue_shift", "fx_solarize", "fx_colorblind",
    "redact_region", "pixelate_region", "watermark_remove", "img_viewer",
    "border_frame", "rounded_corners", "circle_crop",
    "mockup_browser", "mockup_macos", "mockup_windows", "mockup_phone", "mockup_laptop",
    "img_dimensions", "palette_css",
    "img_split", "img_combine", "stitch_vertical", "stitch_horizontal", "contact_sheet",
    "img_compare", "sprite_sheet", "gif_maker", "gif_frames",
    "remove_white_bg", "signature_extract", "green_screen",
    "meme_gen", "add_caption", "add_text", "img_ascii",
    "favicon_gen", "text_favicon", "img_to_ico", "app_icon_gen",
    "extract_pdf_images", "svg_to_png",
    "placeholder_gen", "bg_gen", "mesh_grad", "pattern_gen", "noise_tex", "css_pattern",
    "webcam_photo"
)

private val COLOR_SWATCHES = listOf(
    "#111827", "#4F46E5", "#EC4899", "#0EA5E9", "#10B981", "#F59E0B", "#EF4444", "#F8FAFC"
)

@Composable
fun ImageExtendedWorkspace(
    tool: ToolDefinition,
    droppedPayload: DroppedPayload?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val mode = tool.mode

    // Picked images / PDFs
    var singleUri by remember(tool.id) {
        mutableStateOf(
            droppedPayload?.uriString?.takeIf { droppedPayload.mimeType.startsWith("image/") }?.let { Uri.parse(it) }
        )
    }
    var secondUri by remember(tool.id) { mutableStateOf<Uri?>(null) }
    var multiUris by remember(tool.id) { mutableStateOf<List<Uri>>(emptyList()) }
    var pdfUri by remember(tool.id) {
        mutableStateOf(droppedPayload?.uriString?.takeIf { droppedPayload.mimeType == "application/pdf" }?.let { Uri.parse(it) })
    }

    var srcBmp by remember(tool.id) { mutableStateOf<Bitmap?>(null) }
    var secondBmp by remember(tool.id) { mutableStateOf<Bitmap?>(null) }
    var multiBmps by remember(tool.id) { mutableStateOf<List<Bitmap>>(emptyList()) }
    var previewBmp by remember(tool.id) { mutableStateOf<Bitmap?>(null) }

    val singlePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { if (it != null) singleUri = it }
    val secondPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { if (it != null) secondUri = it }
    val multiPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { if (it.isNotEmpty()) multiUris = it }
    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { if (it != null) pdfUri = it }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
        if (bmp != null) {
            srcBmp = bmp.copy(Bitmap.Config.ARGB_8888, true)
            previewBmp = srcBmp
        }
    }

    // Load bitmaps asynchronously when URIs change
    LaunchedEffect(singleUri) {
        val u = singleUri ?: return@LaunchedEffect
        withContext(Dispatchers.IO) {
            ImageEngine.decodeSampledBitmap(context, u, 1400).onSuccess { srcBmp = it }
        }
    }
    LaunchedEffect(secondUri) {
        val u = secondUri ?: return@LaunchedEffect
        withContext(Dispatchers.IO) {
            ImageEngine.decodeSampledBitmap(context, u, 1200).onSuccess { secondBmp = it }
        }
    }
    LaunchedEffect(multiUris) {
        if (multiUris.isEmpty()) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            multiBmps = multiUris.mapNotNull { u -> ImageEngine.decodeSampledBitmap(context, u, 960).getOrNull() }
        }
    }

    // Mode-specific parameters
    var selectedEffect by remember(tool.id) {
        mutableStateOf(
            when (mode) {
                "fx_grayscale" -> "Grayscale"
                "fx_sepia" -> "Sepia"
                "fx_invert" -> "Invert"
                "fx_duotone" -> "Duotone"
                "fx_posterize" -> "Posterize"
                "fx_threshold" -> "Threshold"
                "fx_emboss" -> "Emboss"
                "fx_edges" -> "Edges"
                "fx_sketch" -> "Sketch"
                "fx_halftone" -> "Halftone"
                "fx_pixelate_all" -> "Pixelate"
                "fx_colorize" -> "Colorize"
                "fx_vignette" -> "Vignette"
                "fx_grain" -> "Film Grain"
                "fx_blur" -> "Blur"
                "fx_sharpen" -> "Sharpen"
                "fx_gamma" -> "Gamma"
                "fx_hue_shift" -> "Hue Shift"
                "fx_solarize" -> "Solarize"
                "fx_colorblind" -> "Deuteranopia"
                else -> "Duotone"
            }
        )
    }
    var intensity by remember(tool.id) { mutableFloatStateOf(0.5f) }
    var colorHex1 by remember(tool.id) { mutableStateOf("#4F46E5") }
    var colorHex2 by remember(tool.id) { mutableStateOf("#EC4899") }

    // Region redact/pixelate/inpaint
    var regLeft by remember(tool.id) { mutableFloatStateOf(0.2f) }
    var regTop by remember(tool.id) { mutableFloatStateOf(0.35f) }
    var regW by remember(tool.id) { mutableFloatStateOf(0.6f) }
    var regH by remember(tool.id) { mutableFloatStateOf(0.25f) }
    var redactOp by remember(tool.id) {
        mutableStateOf(
            when (mode) {
                "pixelate_region" -> "Pixelate"
                "watermark_remove" -> "Inpaint"
                else -> "Blur"
            }
        )
    }

    // Frame / Mockup / Text / Meme / ASCII
    var borderPx by remember(tool.id) { mutableIntStateOf(40) }
    var cornerPx by remember(tool.id) { mutableIntStateOf(48) }
    var mockupTitle by remember(tool.id) { mutableStateOf("omnikit.app") }
    var topText by remember(tool.id) { mutableStateOf("WHEN YOUR TOOLS RUN 100% LOCALLY") }
    var bottomText by remember(tool.id) { mutableStateOf("ZERO UPLOADS") }
    var captionAbove by remember(tool.id) { mutableStateOf(false) }
    var asciiCols by remember(tool.id) { mutableIntStateOf(52) }
    var asciiBlocks by remember(tool.id) { mutableStateOf(false) }
    var asciiOut by remember(tool.id) { mutableStateOf("") }

    // Cutouts
    var cutoutThreshold by remember(tool.id) { mutableIntStateOf(225) }
    var greenKey by remember(tool.id) { mutableStateOf(true) }

    // Split / Stitch / Compare / Sprite / GIF
    var gridRows by remember(tool.id) { mutableIntStateOf(3) }
    var gridCols by remember(tool.id) { mutableIntStateOf(3) }
    var stitchVertical by remember(tool.id) { mutableStateOf(mode != "stitch_horizontal") }
    var stitchGap by remember(tool.id) { mutableIntStateOf(0) }
    var compareSplit by remember(tool.id) { mutableFloatStateOf(0.5f) }
    var compareDiff by remember(tool.id) { mutableStateOf(false) }
    var gifDelayMs by remember(tool.id) { mutableIntStateOf(350) }
    var extractedGifFrames by remember(tool.id) { mutableStateOf<List<Bitmap>>(emptyList()) }
    var extractedPdfImages by remember(tool.id) { mutableStateOf<List<Pair<String, ByteArray>>>(emptyList()) }
    var spriteCss by remember(tool.id) { mutableStateOf("") }
    var spriteJson by remember(tool.id) { mutableStateOf("") }

    // Procedural generators & SVG & Camera countdown
    var genW by remember(tool.id) { mutableStateOf("1080") }
    var genH by remember(tool.id) { mutableStateOf("1080") }
    var genLabel by remember(tool.id) { mutableStateOf("") }
    var faviconText by remember(tool.id) { mutableStateOf("OK") }
    var patternKind by remember(tool.id) { mutableStateOf("Dots") }
    var patternSpacing by remember(tool.id) { mutableIntStateOf(36) }
    var noiseMono by remember(tool.id) { mutableStateOf(true) }
    var svgInput by remember(tool.id) {
        mutableStateOf(
            """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 256 256">
  <rect x="0" y="0" width="256" height="256" rx="48" fill="#4F46E5"/>
  <circle cx="128" cy="112" r="56" fill="#EC4899"/>
  <text x="128" y="218" font-size="36" fill="#FFFFFF">OmniKit</text>
</svg>"""
        )
    }
    var camCountdown by remember(tool.id) { mutableIntStateOf(3) }
    var camTicking by remember(tool.id) { mutableIntStateOf(0) }

    // Viewer zoom
    var viewerScale by remember(tool.id) { mutableFloatStateOf(1f) }
    var viewerOffset by remember(tool.id) { mutableStateOf(Offset.Zero) }
    @Suppress("DEPRECATION")
    val viewerTransform = rememberTransformableState { z, pan, _ ->
        val next = (viewerScale * z).coerceIn(1f, 6f)
        viewerScale = next
        viewerOffset = if (next > 1f) viewerOffset + pan else Offset.Zero
    }

    // Reactive preview recomputation
    LaunchedEffect(
        mode, srcBmp, secondBmp, multiBmps, selectedEffect, intensity, colorHex1, colorHex2,
        regLeft, regTop, regW, regH, redactOp, borderPx, cornerPx, mockupTitle, topText, bottomText,
        captionAbove, asciiCols, asciiBlocks, cutoutThreshold, greenKey, stitchVertical, stitchGap,
        compareSplit, compareDiff, genW, genH, genLabel, faviconText, patternKind, patternSpacing,
        noiseMono, svgInput
    ) {
        val c1 = runCatching { AndroidColor.parseColor(colorHex1) }.getOrDefault(AndroidColor.parseColor("#4F46E5"))
        val c2 = runCatching { AndroidColor.parseColor(colorHex2) }.getOrDefault(AndroidColor.parseColor("#EC4899"))
        withContext(Dispatchers.Default) {
            when {
                mode.startsWith("fx_") -> srcBmp?.let {
                    previewBmp = ImageExtendedEngine.applyEffect(it, selectedEffect, intensity, c1, c2)
                }
                mode in setOf("redact_region", "pixelate_region", "watermark_remove") -> srcBmp?.let {
                    previewBmp = ImageExtendedEngine.applyRegionOp(it, regLeft, regTop, regW, regH, redactOp)
                }
                mode == "border_frame" -> srcBmp?.let { previewBmp = ImageExtendedEngine.addBorderFrame(it, borderPx, cornerPx.toFloat(), c1) }
                mode == "rounded_corners" -> srcBmp?.let { previewBmp = ImageExtendedEngine.roundCorners(it, cornerPx.toFloat()) }
                mode == "circle_crop" -> srcBmp?.let { previewBmp = ImageExtendedEngine.circleCrop(it) }
                mode.startsWith("mockup_") -> srcBmp?.let {
                    val kind = when (mode) {
                        "mockup_browser" -> "Browser"
                        "mockup_macos" -> "macOS"
                        "mockup_windows" -> "Windows"
                        "mockup_phone" -> "Phone"
                        else -> "Laptop"
                    }
                    previewBmp = ImageExtendedEngine.applyDeviceMockup(it, kind, mockupTitle)
                }
                mode == "remove_white_bg" -> srcBmp?.let { previewBmp = ImageExtendedEngine.removeWhiteBackground(it, cutoutThreshold) }
                mode == "signature_extract" -> srcBmp?.let { previewBmp = ImageExtendedEngine.extractSignature(it, cutoutThreshold, c1) }
                mode == "green_screen" -> srcBmp?.let { previewBmp = ImageExtendedEngine.removeChromaKey(it, greenKey, (intensity * 70).roundToInt()) }
                mode in setOf("meme_gen", "add_caption", "add_text") -> srcBmp?.let {
                    previewBmp = ImageExtendedEngine.renderMemeOrText(it, topText, bottomText, isCaptionBar = mode == "add_caption", captionAbove = captionAbove)
                }
                mode == "img_ascii" -> srcBmp?.let { asciiOut = ImageExtendedEngine.imageToAscii(it, asciiCols, asciiBlocks) }
                mode in setOf("img_combine", "stitch_vertical", "stitch_horizontal") -> if (multiBmps.isNotEmpty()) {
                    previewBmp = ImageExtendedEngine.stitchBitmaps(multiBmps, stitchVertical, stitchGap)
                }
                mode == "contact_sheet" -> if (multiBmps.isNotEmpty()) {
                    previewBmp = ImageExtendedEngine.buildContactSheet(multiBmps.mapIndexed { i, b -> "Image ${i + 1}" to b }, gridCols)
                }
                mode == "img_compare" -> if (srcBmp != null && secondBmp != null) {
                    previewBmp = ImageExtendedEngine.buildCompareBitmap(srcBmp!!, secondBmp!!, compareSplit, compareDiff)
                }
                mode == "sprite_sheet" -> if (multiBmps.isNotEmpty()) {
                    val (bmp, css, json) = ImageExtendedEngine.buildSpriteSheet(multiBmps)
                    previewBmp = bmp; spriteCss = css; spriteJson = json
                }
                mode == "placeholder_gen" -> {
                    previewBmp = ImageExtendedEngine.generatePlaceholderBitmap(genW.toIntOrNull() ?: 800, genH.toIntOrNull() ?: 600, c1, c2, genLabel)
                }
                mode == "text_favicon" -> {
                    previewBmp = ImageExtendedEngine.generateTextFaviconBitmap(faviconText, c1, AndroidColor.WHITE, rounded = true)
                }
                mode in setOf("bg_gen", "mesh_grad") -> {
                    previewBmp = ImageExtendedEngine.generateMeshGradient(
                        genW.toIntOrNull() ?: 1080, genH.toIntOrNull() ?: 1080,
                        c1, c2, AndroidColor.parseColor("#0EA5E9"), AndroidColor.parseColor("#F59E0B")
                    )
                }
                mode in setOf("pattern_gen", "css_pattern") -> {
                    previewBmp = ImageExtendedEngine.generatePatternBitmap(720, 480, patternKind, c1, c2, patternSpacing)
                }
                mode == "noise_tex" -> {
                    previewBmp = ImageExtendedEngine.generateNoiseTexture(640, 480, c1, noiseMono, (intensity * 90).roundToInt().coerceAtLeast(10))
                }
                mode == "svg_to_png" -> {
                    previewBmp = ImageExtendedEngine.rasterizeBasicSvg(svgInput, genW.toIntOrNull() ?: 512, genH.toIntOrNull() ?: 512)
                }
                else -> previewBmp = srcBmp
            }
        }
    }

    val isGeneratorNoPick = mode in setOf("placeholder_gen", "text_favicon", "bg_gen", "mesh_grad", "pattern_gen", "noise_tex", "css_pattern", "svg_to_png", "webcam_photo", "extract_pdf_images")
    val isMultiPick = mode in setOf("img_combine", "stitch_vertical", "stitch_horizontal", "contact_sheet", "sprite_sheet", "gif_maker")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Picker Button
        if (!isGeneratorNoPick) {
            item {
                if (mode == "img_compare") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ElasticButton("Pick Image A", icon = Icons.Rounded.AddPhotoAlternate, modifier = Modifier.weight(1f), onClick = { singlePicker.launch("image/*") })
                        ElasticButton("Pick Image B", icon = Icons.Rounded.AddPhotoAlternate, tonal = true, modifier = Modifier.weight(1f), onClick = { secondPicker.launch("image/*") })
                    }
                } else if (isMultiPick) {
                    ElasticButton(
                        text = "Pick Multiple Images (${multiBmps.size} loaded)",
                        icon = Icons.Rounded.AddPhotoAlternate,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { multiPicker.launch("image/*") }
                    )
                } else {
                    ElasticButton(
                        text = if (mode == "gif_frames") "Pick Animated GIF" else "Pick Image",
                        icon = Icons.Rounded.AddPhotoAlternate,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { singlePicker.launch(if (mode == "gif_frames") "image/gif" else "image/*") }
                    )
                }
            }
        }

        // Camera countdown flow
        if (mode == "webcam_photo") {
            item {
                UtilCard("Camera Photo with Countdown") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0, 3, 5, 10).forEach { sec ->
                            ElasticPill("${sec}s", selected = camCountdown == sec, onClick = { camCountdown = sec })
                        }
                    }
                    if (camTicking > 0) {
                        MetricPill("Capturing in…", "$camTicking s", Modifier.fillMaxWidth())
                    }
                    ElasticButton(
                        text = if (camCountdown == 0) "Take Photo Now" else "Start ${camCountdown}s Countdown & Capture",
                        icon = Icons.Rounded.CameraAlt,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            scope.launch {
                                for (t in camCountdown downTo 1) {
                                    camTicking = t
                                    delay(1000)
                                }
                                camTicking = 0
                                cameraLauncher.launch(null)
                            }
                        }
                    )
                }
            }
        }

        // Extract embedded PDF images flow
        if (mode == "extract_pdf_images") {
            item {
                UtilCard("Extract Embedded PDF Images") {
                    ElasticButton("Pick PDF Document", icon = Icons.Rounded.PictureAsPdf, modifier = Modifier.fillMaxWidth(), onClick = { pdfPicker.launch("application/pdf") })
                    LaunchedEffect(pdfUri) {
                        val u = pdfUri ?: return@LaunchedEffect
                        withContext(Dispatchers.IO) {
                            ImageExtendedEngine.extractImagesFromPdf(context, u).onSuccess { extractedPdfImages = it }
                        }
                    }
                    if (extractedPdfImages.isNotEmpty()) {
                        MetricPill("Embedded Images Found", "${extractedPdfImages.size}", Modifier.fillMaxWidth())
                        ElasticButton("Export All as ZIP", icon = Icons.Rounded.Share, modifier = Modifier.fillMaxWidth(), onClick = {
                            val zip = FileEngine.createZip(extractedPdfImages)
                            val f = FileExportHelper.exportFile(context, "pdf_extracted_images.zip", zip)
                            FileExportHelper.shareFile(context, f, "application/zip")
                        })
                    }
                }
            }
        }

        // GIF Frame Extractor trigger
        if (mode == "gif_frames" && singleUri != null) {
            item {
                LaunchedEffect(singleUri) {
                    val u = singleUri ?: return@LaunchedEffect
                    withContext(Dispatchers.IO) {
                        ImageExtendedEngine.extractGifFrames(context, u).onSuccess { extractedGifFrames = it }
                    }
                }
                UtilCard("Extracted GIF Frames (${extractedGifFrames.size})") {
                    if (extractedGifFrames.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(extractedGifFrames) { frame ->
                                Image(frame.asImageBitmap(), contentDescription = "GIF Frame", modifier = Modifier.size(110.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
                            }
                        }
                        ElasticButton("Export ${extractedGifFrames.size} Frames as PNG ZIP", icon = Icons.Rounded.Share, modifier = Modifier.fillMaxWidth(), onClick = {
                            val entries = extractedGifFrames.mapIndexed { idx, b -> "frame_${idx + 1}.png" to ImageEngine.compressBitmap(b, "PNG", 100).first }
                            val f = FileExportHelper.exportFile(context, "gif_frames.zip", FileEngine.createZip(entries))
                            FileExportHelper.shareFile(context, f, "application/zip")
                        })
                    }
                }
            }
        }

        // Preview Canvas
        val activePreview = previewBmp
        if (activePreview != null && mode !in setOf("img_ascii", "extract_pdf_images", "gif_frames")) {
            item {
                Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                .then(if (mode == "img_viewer") Modifier.transformable(viewerTransform) else Modifier),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = activePreview.asImageBitmap(),
                                contentDescription = tool.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        if (mode == "img_viewer") {
                                            scaleX = viewerScale; scaleY = viewerScale
                                            translationX = viewerOffset.x; translationY = viewerOffset.y
                                        }
                                    }
                            )
                        }
                        val (rw, rh) = UtilityEngine.aspectRatioGcd(activePreview.width, activePreview.height)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Dimensions", "${activePreview.width} × ${activePreview.height}", Modifier.weight(1f))
                            MetricPill("Ratio · MP", "$rw:$rh · %.2f MP".format((activePreview.width * activePreview.height) / 1_000_000.0), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
        }

        // Mode-specific interactive controls
        when {
            mode.startsWith("fx_") -> {
                item {
                    UtilCard("Effect Controls ($selectedEffect)") {
                        if (mode == "fx_studio") {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf("Duotone", "Halftone", "Sketch", "Emboss", "Edges", "Posterize", "Threshold", "Pixelate", "Colorize", "Vignette", "Film Grain", "Blur", "Sharpen", "Gamma", "Hue Shift", "Solarize")) { fx ->
                                    ElasticPill(fx, selected = selectedEffect == fx, onClick = { selectedEffect = fx })
                                }
                            }
                        } else if (mode == "fx_colorblind") {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf("Protanopia", "Deuteranopia", "Tritanopia", "Achromatopsia")) { cb ->
                                    ElasticPill(cb, selected = selectedEffect == cb, onClick = { selectedEffect = cb })
                                }
                            }
                        }
                        if (selectedEffect !in setOf("Grayscale", "Sepia", "Invert", "Emboss", "Edges", "Sketch", "Protanopia", "Deuteranopia", "Tritanopia", "Achromatopsia")) {
                            Text("Intensity: ${(intensity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                            Slider(intensity, { intensity = it }, valueRange = 0.05f..1f)
                        }
                        if (selectedEffect in setOf("Duotone", "Colorize")) {
                            Text("Primary Color", style = MaterialTheme.typography.labelMedium)
                            SwatchRow(colorHex1) { colorHex1 = it }
                        }
                        if (selectedEffect == "Duotone") {
                            Text("Highlight Color", style = MaterialTheme.typography.labelMedium)
                            SwatchRow(colorHex2) { colorHex2 = it }
                        }
                    }
                }
            }

            mode in setOf("redact_region", "pixelate_region", "watermark_remove") -> {
                item {
                    UtilCard(if (mode == "watermark_remove") "Watermark Removal Region" else "Redaction Region") {
                        if (mode == "redact_region") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Blur", "Pixelate", "Black Box").forEach { op ->
                                    ElasticPill(op, selected = redactOp == op, onClick = { redactOp = op })
                                }
                            }
                        }
                        Text("Horizontal Position (${(regLeft * 100).roundToInt()}%)", style = MaterialTheme.typography.labelSmall)
                        Slider(regLeft, { regLeft = it }, valueRange = 0f..0.85f)
                        Text("Vertical Position (${(regTop * 100).roundToInt()}%)", style = MaterialTheme.typography.labelSmall)
                        Slider(regTop, { regTop = it }, valueRange = 0f..0.85f)
                        Text("Region Width (${(regW * 100).roundToInt()}%)", style = MaterialTheme.typography.labelSmall)
                        Slider(regW, { regW = it }, valueRange = 0.1f..0.95f)
                        Text("Region Height (${(regH * 100).roundToInt()}%)", style = MaterialTheme.typography.labelSmall)
                        Slider(regH, { regH = it }, valueRange = 0.08f..0.85f)
                    }
                }
            }

            mode in setOf("border_frame", "rounded_corners") -> {
                item {
                    UtilCard(if (mode == "border_frame") "Border & Frame Settings" else "Corner Radius") {
                        if (mode == "border_frame") {
                            Text("Border Padding: ${borderPx}px", style = MaterialTheme.typography.labelMedium)
                            Slider(borderPx.toFloat(), { borderPx = it.roundToInt() }, valueRange = 0f..160f)
                            SwatchRow(colorHex1) { colorHex1 = it }
                        }
                        Text("Corner Radius: ${cornerPx}px", style = MaterialTheme.typography.labelMedium)
                        Slider(cornerPx.toFloat(), { cornerPx = it.roundToInt() }, valueRange = 0f..180f)
                    }
                }
            }

            mode.startsWith("mockup_") -> {
                item {
                    UtilCard("Window / Device Mockup") {
                        if (mode in setOf("mockup_browser", "mockup_macos", "mockup_windows")) {
                            OutlinedTextField(mockupTitle, { mockupTitle = it }, label = { Text("Window Title / URL") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        }
                    }
                }
            }

            mode in setOf("remove_white_bg", "signature_extract", "green_screen") -> {
                item {
                    UtilCard("Background Removal Controls") {
                        if (mode == "green_screen") {
                            TapPillGlideSegmentBar(
                                options = listOf("Green Screen", "Blue Screen"),
                                selectedIndex = if (greenKey) 0 else 1,
                                onSelect = { greenKey = it == 0 }
                            )
                            Text("Key Tolerance: ${(intensity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                            Slider(intensity, { intensity = it }, valueRange = 0.1f..1f)
                        } else {
                            Text("Cutoff Threshold: $cutoutThreshold", style = MaterialTheme.typography.labelMedium)
                            Slider(cutoutThreshold.toFloat(), { cutoutThreshold = it.roundToInt() }, valueRange = 80f..250f)
                            if (mode == "signature_extract") {
                                Text("Signature Ink Color", style = MaterialTheme.typography.labelMedium)
                                SwatchRow(colorHex1) { colorHex1 = it }
                            }
                        }
                    }
                }
            }

            mode in setOf("meme_gen", "add_caption", "add_text") -> {
                item {
                    UtilCard(if (mode == "add_caption") "Caption Bar" else "Text Overlay") {
                        OutlinedTextField(topText, { topText = it }, label = { Text(if (mode == "add_caption") "Caption Text" else "Top Text") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        if (mode != "add_caption") {
                            OutlinedTextField(bottomText, { bottomText = it }, label = { Text("Bottom Text") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = captionAbove, onCheckedChange = { captionAbove = it })
                                Text("Place caption bar above image")
                            }
                        }
                    }
                }
            }

            mode == "img_ascii" -> {
                item {
                    UtilCard("ASCII & Unicode Block Art") {
                        Text("Width: $asciiCols columns", style = MaterialTheme.typography.labelMedium)
                        Slider(asciiCols.toFloat(), { asciiCols = it.roundToInt() }, valueRange = 24f..96f)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = asciiBlocks, onCheckedChange = { asciiBlocks = it })
                            Text("Use Unicode Shade Blocks (░▒▓█)")
                        }
                        if (asciiOut.isNotEmpty()) {
                            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface) {
                                Text(asciiOut, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), modifier = Modifier.fillMaxWidth().padding(10.dp))
                            }
                            CopyShareRow(
                                onCopy = { FileExportHelper.copyToClipboard(context, "ASCII Art", asciiOut) },
                                onShare = { FileExportHelper.shareText(context, asciiOut) }
                            )
                        }
                    }
                }
            }

            mode == "palette_css" && srcBmp != null -> {
                item {
                    val hexes = remember(srcBmp) { ImageEngine.extractDominantPalette(srcBmp!!, 6) }
                    val cssVars = ":root {\n" + hexes.mapIndexed { i, h -> "  --palette-${i + 1}: $h;" }.joinToString("\n") + "\n}"
                    UtilCard("CSS Palette Variables") {
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface) {
                            Text(cssVars, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), modifier = Modifier.fillMaxWidth().padding(12.dp))
                        }
                        CopyShareRow(onCopy = { FileExportHelper.copyToClipboard(context, "CSS Palette", cssVars) })
                    }
                }
            }

            mode == "img_split" && srcBmp != null -> {
                item {
                    UtilCard("Grid Tile Splitter (${gridRows} × ${gridCols} = ${gridRows * gridCols} tiles)") {
                        Text("Rows: $gridRows", style = MaterialTheme.typography.labelMedium)
                        Slider(gridRows.toFloat(), { gridRows = it.roundToInt() }, valueRange = 1f..6f)
                        Text("Columns: $gridCols", style = MaterialTheme.typography.labelMedium)
                        Slider(gridCols.toFloat(), { gridCols = it.roundToInt() }, valueRange = 1f..6f)
                        ElasticButton("Split & Export Tiles ZIP", icon = Icons.Rounded.Share, modifier = Modifier.fillMaxWidth(), onClick = {
                            val tiles = ImageExtendedEngine.splitIntoGrid(srcBmp!!, gridRows, gridCols)
                            val zip = FileEngine.createZip(tiles.map { (name, b) -> name to ImageEngine.compressBitmap(b, "PNG", 100).first })
                            val f = FileExportHelper.exportFile(context, "split_tiles.zip", zip)
                            FileExportHelper.shareFile(context, f, "application/zip")
                        })
                    }
                }
            }

            mode in setOf("img_combine", "stitch_vertical", "stitch_horizontal") -> {
                item {
                    UtilCard("Stitch Options") {
                        if (mode == "img_combine") {
                            TapPillGlideSegmentBar(
                                options = listOf("Vertical Stack", "Side by Side"),
                                selectedIndex = if (stitchVertical) 0 else 1,
                                onSelect = { stitchVertical = it == 0 }
                            )
                        }
                        Text("Gap: ${stitchGap}px", style = MaterialTheme.typography.labelMedium)
                        Slider(stitchGap.toFloat(), { stitchGap = it.roundToInt() }, valueRange = 0f..48f)
                    }
                }
            }

            mode == "contact_sheet" -> {
                item {
                    UtilCard("Contact Sheet Layout") {
                        Text("Columns: $gridCols", style = MaterialTheme.typography.labelMedium)
                        Slider(gridCols.toFloat(), { gridCols = it.roundToInt() }, valueRange = 1f..5f)
                    }
                }
            }

            mode == "img_compare" -> {
                item {
                    UtilCard("Image Comparison") {
                        TapPillGlideSegmentBar(
                            options = listOf("Split Slider", "Difference Heatmap"),
                            selectedIndex = if (compareDiff) 1 else 0,
                            onSelect = { compareDiff = it == 1 }
                        )
                        if (!compareDiff) {
                            Text("Split Position: ${(compareSplit * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                            Slider(compareSplit, { compareSplit = it }, valueRange = 0.05f..0.95f)
                        }
                    }
                }
            }

            mode == "sprite_sheet" && spriteCss.isNotEmpty() -> {
                item {
                    UtilCard("Sprite Sheet CSS & JSON") {
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface) {
                            Text(spriteCss, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), modifier = Modifier.fillMaxWidth().padding(10.dp))
                        }
                        CopyShareRow(onCopy = { FileExportHelper.copyToClipboard(context, "Sprite CSS", "$spriteCss\n\n$spriteJson") })
                    }
                }
            }

            mode == "gif_maker" -> {
                item {
                    UtilCard("Animated GIF89a Maker") {
                        Text("Frame Delay: ${gifDelayMs} ms", style = MaterialTheme.typography.labelMedium)
                        Slider(gifDelayMs.toFloat(), { gifDelayMs = it.roundToInt() }, valueRange = 100f..1500f)
                        ElasticButton("Build & Share Animated GIF", icon = Icons.Rounded.Share, modifier = Modifier.fillMaxWidth(), onClick = {
                            if (multiBmps.isEmpty()) {
                                Toast.makeText(context, "Pick 2+ images first", Toast.LENGTH_SHORT).show()
                                return@ElasticButton
                            }
                            scope.launch(Dispatchers.Default) {
                                val gif = ImageExtendedEngine.encodeAnimatedGif(multiBmps, gifDelayMs)
                                val f = FileExportHelper.exportFile(context, "omnikit_animated.gif", gif)
                                withContext(Dispatchers.Main) { FileExportHelper.shareFile(context, f, "image/gif") }
                            }
                        })
                    }
                }
            }

            mode in setOf("favicon_gen", "img_to_ico", "app_icon_gen", "text_favicon") -> {
                item {
                    UtilCard(
                        when (mode) {
                            "text_favicon" -> "Letter / Emoji Favicon"
                            "img_to_ico" -> "Multi-Size .ICO Converter"
                            "app_icon_gen" -> "Android & iOS App Icon Pack"
                            else -> "Complete Favicon Bundle"
                        }
                    ) {
                        if (mode == "text_favicon") {
                            OutlinedTextField(faviconText, { faviconText = it.take(3) }, label = { Text("Letter, Initials or Emoji") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            SwatchRow(colorHex1) { colorHex1 = it }
                        }
                        val targetBmp = if (mode == "text_favicon") previewBmp else srcBmp
                        if (targetBmp != null) {
                            ElasticButton(
                                text = when (mode) {
                                    "img_to_ico" -> "Export Multi-Size favicon.ico"
                                    "app_icon_gen" -> "Export Android + iOS Icon Pack ZIP"
                                    else -> "Export Favicon Bundle (.ico + PNGs ZIP)"
                                },
                                icon = Icons.Rounded.Share,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    scope.launch(Dispatchers.Default) {
                                        if (mode == "img_to_ico") {
                                            val ico = ImageExtendedEngine.encodeMultiSizeIco(targetBmp)
                                            val f = FileExportHelper.exportFile(context, "favicon.ico", ico)
                                            withContext(Dispatchers.Main) { FileExportHelper.shareFile(context, f, "image/x-icon") }
                                        } else {
                                            val sizes = if (mode == "app_icon_gen") listOf(48, 72, 96, 144, 180, 192, 512, 1024) else listOf(16, 32, 48, 180, 192, 512)
                                            val entries = mutableListOf<Pair<String, ByteArray>>()
                                            entries += "favicon.ico" to ImageExtendedEngine.encodeMultiSizeIco(targetBmp)
                                            sizes.forEach { sz ->
                                                val b = Bitmap.createScaledBitmap(targetBmp, sz, sz, true)
                                                entries += "icon_${sz}x${sz}.png" to ImageEngine.compressBitmap(b, "PNG", 100).first
                                            }
                                            val f = FileExportHelper.exportFile(context, "${mode}_pack.zip", FileEngine.createZip(entries))
                                            withContext(Dispatchers.Main) { FileExportHelper.shareFile(context, f, "application/zip") }
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }

            mode == "svg_to_png" -> {
                item {
                    UtilCard("SVG to PNG Rasterizer") {
                        OutlinedTextField(svgInput, { svgInput = it }, label = { Text("SVG Markup") }, modifier = Modifier.fillMaxWidth().height(150.dp), textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField("Width (px)", genW, Modifier.weight(1f)) { genW = it }
                            NumField("Height (px)", genH, Modifier.weight(1f)) { genH = it }
                        }
                    }
                }
            }

            mode in setOf("placeholder_gen", "bg_gen", "mesh_grad", "pattern_gen", "noise_tex", "css_pattern") -> {
                item {
                    UtilCard("Generator Settings") {
                        if (mode in setOf("placeholder_gen", "bg_gen", "mesh_grad")) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NumField("Width (px)", genW, Modifier.weight(1f)) { genW = it }
                                NumField("Height (px)", genH, Modifier.weight(1f)) { genH = it }
                            }
                        }
                        if (mode == "placeholder_gen") {
                            OutlinedTextField(genLabel, { genLabel = it }, label = { Text("Custom Label (optional)") }, placeholder = { Text("Defaults to W × H") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        }
                        if (mode in setOf("pattern_gen", "css_pattern")) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf("Dots", "Grid", "Stripes", "Checkerboard", "Waves")) { p ->
                                    ElasticPill(p, selected = patternKind == p, onClick = { patternKind = p })
                                }
                            }
                            Text("Tile Size: ${patternSpacing}px", style = MaterialTheme.typography.labelMedium)
                            Slider(patternSpacing.toFloat(), { patternSpacing = it.roundToInt() }, valueRange = 16f..96f)
                        }
                        if (mode == "noise_tex") {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = noiseMono, onCheckedChange = { noiseMono = it })
                                Text("Monochrome grain")
                            }
                            Text("Grain Intensity: ${(intensity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                            Slider(intensity, { intensity = it }, valueRange = 0.1f..1f)
                        }
                        Text("Primary / Background Color", style = MaterialTheme.typography.labelMedium)
                        SwatchRow(colorHex1) { colorHex1 = it }
                        if (mode != "noise_tex") {
                            Text("Secondary / Accent Color", style = MaterialTheme.typography.labelMedium)
                            SwatchRow(colorHex2) { colorHex2 = it }
                        }
                        if (mode == "css_pattern") {
                            val css = ImageExtendedEngine.buildCssPatternSnippet(patternKind, colorHex1, colorHex2, patternSpacing)
                            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface) {
                                Text(css, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), modifier = Modifier.fillMaxWidth().padding(12.dp))
                            }
                            CopyShareRow(onCopy = { FileExportHelper.copyToClipboard(context, "CSS Pattern", css) })
                        }
                    }
                }
            }
        }

        // Standard PNG export button for all preview-producing extended image tools
        if (activePreview != null && mode !in setOf("img_ascii", "img_split", "gif_maker", "gif_frames", "extract_pdf_images", "favicon_gen", "img_to_ico", "app_icon_gen", "img_dimensions", "palette_css")) {
            item {
                ElasticButton(
                    text = "Export & Share PNG",
                    icon = Icons.Rounded.Share,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val (bytes, mime) = ImageEngine.compressBitmap(activePreview, "PNG", 100)
                        val file = FileExportHelper.exportFile(context, "omnikit_${tool.id}.png", bytes)
                        FileExportHelper.shareFile(context, file, mime)
                        Toast.makeText(context, "Exported locally!", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }
}

@Composable
private fun SwatchRow(selectedHex: String, onSelect: (String) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(COLOR_SWATCHES) { hex ->
            val selected = selectedHex.equals(hex, ignoreCase = true)
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(AndroidColor.parseColor(hex)))
                    .border(
                        width = if (selected) 3.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape
                    )
                    .clickable { onSelect(hex) }
            )
        }
    }
}
