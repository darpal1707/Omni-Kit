package com.omnikit.app.ui.tools

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.PictureAsPdf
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.omnikit.app.engines.ImageEngine
import com.omnikit.app.engines.PdfEngine
import com.omnikit.app.engines.PdfEngine.ImagePdfPageLayout
import com.omnikit.app.model.DroppedPayload
import com.omnikit.app.ui.components.ElasticButton
import com.omnikit.app.ui.components.ElasticPill
import com.omnikit.app.ui.components.ExpressiveProcessingBanner
import com.omnikit.app.ui.components.MorphButtonState
import com.omnikit.app.ui.components.MorphingProgressButton
import com.omnikit.app.ui.components.RollingTickerText
import com.omnikit.app.ui.components.SkeletonHandoffContainer
import com.omnikit.app.ui.components.TapPillGlideSegmentBar
import com.omnikit.app.util.FileExportHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class ImagePdfPreviewItem(
    val id: String,
    val uri: Uri?,
    val displayName: String,
    val bitmap: Bitmap,
    val rotationDeg: Int = 0
)

/**
 * Dedicated Images → PDF workspace with live true-to-output PDF sheet previews
 * (A4 Portrait / US Letter / Fit Image), full-screen zoom inspection, page reordering,
 * and a prefilled, user-editable output PDF filename field.
 */
@Composable
fun ImagesToPdfWorkspace(
    droppedPayload: DroppedPayload?,
    previewItemsOverride: List<ImagePdfPreviewItem>? = null,
    initialFileNameOverride: String? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var items by remember { mutableStateOf(previewItemsOverride ?: emptyList()) }
    var pageLayout by remember { mutableStateOf(ImagePdfPageLayout.A4_PORTRAIT) }
    var customFileName by remember {
        mutableStateOf(
            initialFileNameOverride
                ?: previewItemsOverride?.firstOrNull()?.displayName?.let {
                    FileExportHelper.buildSuffixedFileName(it, "pdf", "pdf")
                }
                ?: "scanned_images.pdf"
        )
    }
    var userEditedName by remember { mutableStateOf(initialFileNameOverride != null) }
    var loadingImages by remember { mutableStateOf(false) }
    var fullScreenIdx by remember { mutableStateOf<Int?>(null) }

    var exportState by remember { mutableStateOf(MorphButtonState.IDLE) }
    var exportProgress by remember { mutableFloatStateOf(0f) }

    fun defaultNameFor(firstDisplayName: String?): String =
        FileExportHelper.buildSuffixedFileName(
            originalName = firstDisplayName,
            suffix = "pdf",
            extension = "pdf",
            fallbackBase = "scanned_images"
        )

    fun loadUris(uris: List<Uri>, append: Boolean) {
        if (uris.isEmpty()) return
        scope.launch {
            loadingImages = true
            val decoded = withContext(Dispatchers.IO) {
                uris.mapNotNull { uri ->
                    val bmp = ImageEngine.decodeSampledBitmap(context, uri, maxDim = 900).getOrNull()
                        ?: return@mapNotNull null
                    val name = FileExportHelper.resolveDisplayName(context, uri)
                        ?: droppedPayload?.takeIf { it.uriString == uri.toString() }?.fileName
                        ?: "image"
                    ImagePdfPreviewItem(
                        id = UUID.randomUUID().toString(),
                        uri = uri,
                        displayName = name,
                        bitmap = bmp
                    )
                }
            }
            if (decoded.isNotEmpty()) {
                val updated = if (append) items + decoded else decoded
                items = updated
                if (!userEditedName || !append) {
                    customFileName = defaultNameFor(updated.firstOrNull()?.displayName)
                    if (!append) userEditedName = false
                }
            } else {
                Toast.makeText(context, "Could not decode selected image(s)", Toast.LENGTH_SHORT).show()
            }
            loadingImages = false
        }
    }

    // Auto-preload dropped image from Universal Drop
    LaunchedEffect(droppedPayload?.uriString) {
        if (previewItemsOverride == null && items.isEmpty()) {
            val uriStr = droppedPayload?.uriString
            val mime = droppedPayload?.mimeType ?: ""
            if (uriStr != null && mime.startsWith("image/")) {
                loadUris(listOf(Uri.parse(uriStr)), append = false)
            }
        }
    }

    val pickImagesFresh = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        loadUris(uris, append = false)
    }
    val pickImagesAppend = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        loadUris(uris, append = true)
    }

    val resolvedOutputName = remember(customFileName, items) {
        val fallback = items.firstOrNull()?.displayName
            ?.substringBeforeLast('.')
            ?.takeIf { it.isNotBlank() }
            ?: "scanned_images"
        FileExportHelper.ensurePdfFileName(customFileName, fallback)
    }

    fun rotateItem(itemId: String, deltaDeg: Int) {
        items = items.map { cur ->
            if (cur.id == itemId) cur.copy(rotationDeg = (cur.rotationDeg + deltaDeg).mod(360)) else cur
        }
    }

    // Full-screen zoomable PDF page output preview dialog
    fullScreenIdx?.let { activeIdx ->
        if (activeIdx in items.indices) {
            FullScreenImagePdfPageDialog(
                items = items,
                currentIndex = activeIdx,
                layout = pageLayout,
                onNavigate = { newIdx -> fullScreenIdx = newIdx.coerceIn(0, items.lastIndex) },
                onRotateItem = { id, delta -> rotateItem(id, delta) },
                onDismiss = { fullScreenIdx = null }
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Primary Picker Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ElasticButton(
                    text = if (items.isEmpty()) "Pick Images (0)" else "Add More (${items.size})",
                    icon = Icons.Rounded.AddPhotoAlternate,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (items.isEmpty()) pickImagesFresh.launch("image/*")
                        else pickImagesAppend.launch("image/*")
                    }
                )
                if (items.isNotEmpty()) {
                    ElasticPill(
                        label = "Clear",
                        icon = Icons.Rounded.Clear,
                        selected = false,
                        onClick = {
                            items = emptyList()
                            userEditedName = false
                            customFileName = "scanned_images.pdf"
                        }
                    )
                }
            }
        }

        if (loadingImages) {
            item { ExpressiveProcessingBanner("Preparing PDF page previews on-device…") }
        }

        // Live PDF Output Preview Section
        if (items.isNotEmpty() || loadingImages) {
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "PDF Output Preview",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Tap any sheet to zoom, or rotate & reorder each image individually.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                RollingTickerText(
                                    text = "${items.size} page${if (items.size == 1) "" else "s"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // Page Size / Layout switcher synced 1-to-1 with PdfEngine.imagesToPdfWithSpecs
                        TapPillGlideSegmentBar(
                            options = ImagePdfPageLayout.entries.map { it.label },
                            selectedIndex = ImagePdfPageLayout.entries.indexOf(pageLayout),
                            onSelect = { idx -> pageLayout = ImagePdfPageLayout.entries[idx] }
                        )

                        SkeletonHandoffContainer(
                            isLoading = loadingImages && items.isEmpty(),
                            skeletonHeight = 236.dp,
                            cornerRadius = 18.dp
                        ) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                itemsIndexed(items, key = { _, it -> it.id }) { idx, item ->
                                    ImagePdfPreviewPageCard(
                                        pageNumber = idx + 1,
                                        totalPages = items.size,
                                        item = item,
                                        layout = pageLayout,
                                        onExpandFullScreen = { fullScreenIdx = idx },
                                        onRotateLeft = { rotateItem(item.id, -90) },
                                        onRotateRight = { rotateItem(item.id, 90) },
                                        onMoveLeft = {
                                            if (idx > 0) {
                                                val mutable = items.toMutableList()
                                                val moved = mutable.removeAt(idx)
                                                mutable.add(idx - 1, moved)
                                                items = mutable
                                            }
                                        },
                                        onMoveRight = {
                                            if (idx < items.lastIndex) {
                                                val mutable = items.toMutableList()
                                                val moved = mutable.removeAt(idx)
                                                mutable.add(idx + 1, moved)
                                                items = mutable
                                            }
                                        },
                                        onRemove = {
                                            items = items.filterNot { it.id == item.id }
                                        },
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = tween(220),
                                            placementSpec = spring(dampingRatio = 0.8f, stiffness = 360f),
                                            fadeOutSpec = tween(160)
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Prefilled, Editable Output PDF Filename + Export Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Output PDF Name & Export",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    OutlinedTextField(
                        value = customFileName,
                        onValueChange = {
                            customFileName = it
                            userEditedName = true
                        },
                        label = { Text("PDF file name") },
                        placeholder = { Text("e.g. receipt_scan.pdf") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Description,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            if (customFileName.isNotEmpty()) {
                                IconButton(onClick = {
                                    customFileName = ""
                                    userEditedName = true
                                }) {
                                    Icon(Icons.Rounded.Clear, contentDescription = "Clear filename")
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "Will export as: $resolvedOutputName · ${pageLayout.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (items.isEmpty()) {
                        Text(
                            text = "Pick one or more photos above to preview each PDF page before exporting.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    MorphingProgressButton(
                        text = if (items.isEmpty()) "Create & Share PDF"
                        else "Create & Share PDF (${items.size} page${if (items.size == 1) "" else "s"})",
                        icon = Icons.Rounded.Share,
                        state = exportState,
                        progress = exportProgress,
                        enabled = items.isNotEmpty() && items.all { it.uri != null },
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            val specs = items.mapNotNull { cur ->
                                cur.uri?.let { PdfEngine.ImagePdfPageSpec(it, cur.rotationDeg) }
                            }
                            if (specs.isEmpty()) return@MorphingProgressButton
                            scope.launch {
                                exportState = MorphButtonState.RUNNING
                                exportProgress = 0.3f
                                val res = withContext(Dispatchers.IO) {
                                    PdfEngine.imagesToPdfWithSpecs(context, specs, layout = pageLayout)
                                }
                                exportProgress = 0.92f
                                res.onSuccess { bytes ->
                                    exportProgress = 1f
                                    exportState = MorphButtonState.DONE
                                    val file = FileExportHelper.exportFile(context, resolvedOutputName, bytes)
                                    FileExportHelper.shareFile(context, file, "application/pdf")
                                }.onFailure { err ->
                                    exportState = MorphButtonState.IDLE
                                    Toast.makeText(context, err.message ?: "Failed to create PDF", Toast.LENGTH_LONG).show()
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
    }
}

/**
 * Renders a realistic white PDF paper sheet showing exactly how the image will sit
 * inside the chosen page layout (A4 Portrait, US Letter, or edge-to-edge Fit Image).
 */
@Composable
private fun ImagePdfPreviewPageCard(
    pageNumber: Int,
    totalPages: Int,
    item: ImagePdfPreviewItem,
    layout: ImagePdfPageLayout,
    onExpandFullScreen: () -> Unit,
    onRotateLeft: () -> Unit,
    onRotateRight: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (rotW, rotH) = PdfEngine.rotatedDimensions(item.bitmap.width, item.bitmap.height, item.rotationDeg)
    val sheetAspect = when (layout) {
        ImagePdfPageLayout.A4_PORTRAIT -> layout.pageWidthPt / layout.pageHeightPt
        ImagePdfPageLayout.LETTER -> layout.pageWidthPt / layout.pageHeightPt
        ImagePdfPageLayout.FIT_IMAGE -> (rotW.toFloat() / rotH.coerceAtLeast(1)).coerceIn(0.6f, 1.35f)
    }
    val sheetPadding = if (layout == ImagePdfPageLayout.FIT_IMAGE) 0.dp else 8.dp

    // Smooth shortest-path spring rotation so -90° always spins CCW and +90° spins CW
    val visualRotation = remember(item.id) {
        androidx.compose.animation.core.Animatable(item.rotationDeg.toFloat())
    }
    LaunchedEffect(item.rotationDeg) {
        val current = visualRotation.value
        val targetMod = item.rotationDeg.mod(360).toFloat()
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
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (item.rotationDeg != 0) 1.5.dp else 1.dp,
            color = if (item.rotationDeg != 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        ),
        modifier = modifier.width(168.dp)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Subtle preview mat framing the crisp white PDF sheet
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(178.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f))
                    .clickable(onClick = onExpandFullScreen)
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color.White,
                    shadowElevation = 4.dp,
                    border = BorderStroke(0.5.dp, Color(0xFFD8DCE6)),
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(sheetAspect, matchHeightConstraintsFirst = true)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(sheetPadding),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = item.bitmap.asImageBitmap(),
                            contentDescription = "PDF Page $pageNumber preview",
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { rotationZ = visualRotation.value },
                            contentScale = ContentScale.Fit
                        )
                    }
                }

                // Top-right Full-Screen expand pill
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.62f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(26.dp)
                        .clickable(onClick = onExpandFullScreen)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Fullscreen,
                            contentDescription = "Inspect Page $pageNumber full screen",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Top-left page number + optional rotation badge
                Row(
                    modifier = Modifier.align(Alignment.TopStart),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = "P$pageNumber",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    if (item.rotationDeg != 0) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondary
                        ) {
                            Text(
                                text = "${item.rotationDeg}°",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Source filename caption
            Text(
                text = item.displayName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )

            // Reorder, individual Rotate Left/Right, and Remove micro-bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Reorder arrows
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .clickable(enabled = pageNumber > 1, onClick = onMoveLeft)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Move page left",
                                tint = if (pageNumber > 1) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .clickable(enabled = pageNumber < totalPages, onClick = onMoveRight)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Move page right",
                                tint = if (pageNumber < totalPages) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Individual image Rotate Left / Rotate Right buttons
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onRotateLeft)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.RotateLeft,
                                contentDescription = "Rotate page $pageNumber left",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onRotateRight)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.RotateRight,
                                contentDescription = "Rotate page $pageNumber right",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                // Remove button
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onRemove)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove page $pageNumber",
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FullScreenImagePdfPageDialog(
    items: List<ImagePdfPreviewItem>,
    currentIndex: Int,
    layout: ImagePdfPageLayout,
    onNavigate: (Int) -> Unit,
    onRotateItem: (String, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val item = items[currentIndex]
    val pageNum = currentIndex + 1

    var scale by remember(item.id) { mutableFloatStateOf(1f) }
    var offset by remember(item.id) { mutableStateOf(Offset.Zero) }

    val (rotW, rotH) = PdfEngine.rotatedDimensions(item.bitmap.width, item.bitmap.height, item.rotationDeg)
    val sheetAspect = when (layout) {
        ImagePdfPageLayout.A4_PORTRAIT -> layout.pageWidthPt / layout.pageHeightPt
        ImagePdfPageLayout.LETTER -> layout.pageWidthPt / layout.pageHeightPt
        ImagePdfPageLayout.FIT_IMAGE -> (rotW.toFloat() / rotH.coerceAtLeast(1)).coerceIn(0.45f, 1.8f)
    }
    val sheetPadding = if (layout == ImagePdfPageLayout.FIT_IMAGE) 0.dp else 18.dp

    val visualRotation = remember(item.id) {
        androidx.compose.animation.core.Animatable(item.rotationDeg.toFloat())
    }
    LaunchedEffect(item.rotationDeg) {
        val current = visualRotation.value
        val targetMod = item.rotationDeg.mod(360).toFloat()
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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0E0D12))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(item.id) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val nextScale = (scale * zoom).coerceIn(1f, 4f)
                            scale = nextScale
                            offset = if (nextScale <= 1.01f) {
                                Offset.Zero
                            } else {
                                Offset(
                                    x = (offset.x + pan.x).coerceIn(-1200f, 1200f),
                                    y = (offset.y + pan.y).coerceIn(-1600f, 1600f)
                                )
                            }
                        }
                    }
                    .padding(horizontal = 18.dp, vertical = 92.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.White,
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        }
                        .fillMaxWidth()
                        .aspectRatio(sheetAspect)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(sheetPadding),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = item.bitmap.asImageBitmap(),
                            contentDescription = "Full-screen PDF Page $pageNum",
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { rotationZ = visualRotation.value },
                            contentScale = ContentScale.Fit
                        )
                    }
                }
            }

            // Top bar with Rotate Left / Right + Zoom + Close
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(Color.Black.copy(alpha = 0.72f))
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PDF Page $pageNum of ${items.size}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${layout.label} • ${item.displayName}" +
                            if (item.rotationDeg != 0) " • ${item.rotationDeg}°" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = { onRotateItem(item.id, -90) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.RotateLeft,
                            contentDescription = "Rotate left",
                            tint = Color.White
                        )
                    }
                    IconButton(onClick = { onRotateItem(item.id, 90) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.RotateRight,
                            contentDescription = "Rotate right",
                            tint = Color.White
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                if (scale > 1.05f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    scale = 2.2f
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ZoomIn,
                                contentDescription = "Toggle zoom",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (scale > 1.05f) "1×" else "2×",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close preview",
                            tint = Color.White
                        )
                    }
                }
            }

            // Bottom page navigation bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(Color.Black.copy(alpha = 0.78f))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { onNavigate(currentIndex - 1) }, enabled = currentIndex > 0) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Previous page",
                        tint = if (currentIndex > 0) Color.White else Color.White.copy(alpha = 0.3f),
                        modifier = Modifier.size(32.dp)
                    )
                }
                Text(
                    text = if (scale > 1.05f) "Zoom ${(scale * 100).toInt()}% • Drag to pan"
                    else "Pinch to zoom • Exact PDF output",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
                IconButton(onClick = { onNavigate(currentIndex + 1) }, enabled = currentIndex < items.lastIndex) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Next page",
                        tint = if (currentIndex < items.lastIndex) Color.White else Color.White.copy(alpha = 0.3f),
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }
    }
}
