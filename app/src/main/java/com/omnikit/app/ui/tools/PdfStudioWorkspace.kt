package com.omnikit.app.ui.tools

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.VerticalAlignBottom
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.omnikit.app.engines.ImageEngine
import com.omnikit.app.engines.PdfEngine
import com.omnikit.app.engines.PdfStudioOps
import com.omnikit.app.engines.PdfStudioPage
import com.omnikit.app.engines.PdfStudioPageSource
import com.omnikit.app.engines.StudioDocEntry
import com.omnikit.app.model.DroppedPayload
import com.omnikit.app.ui.components.ElasticButton
import com.omnikit.app.ui.components.ExpressiveProcessingBanner
import com.omnikit.app.ui.components.MorphButtonState
import com.omnikit.app.ui.components.MorphingProgressButton
import com.omnikit.app.ui.components.SkeletonHandoffContainer
import com.omnikit.app.util.FileExportHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Dedicated PDF Studio workspace with a selection-scoped 2-column action button grid
 * (no feature chips). Every page action applies strictly to the selected individual page(s)
 * and never mutates unselected pages.
 */
@Composable
fun PdfStudioWorkspace(
    droppedPayload: DroppedPayload?,
    previewPagesOverride: List<PdfStudioPage>? = null,
    previewDocsOverride: List<StudioDocEntry>? = null,
    initialSelectedIds: Set<String> = emptySet()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    var pages by remember { mutableStateOf(previewPagesOverride ?: emptyList()) }
    var documents by remember { mutableStateOf(previewDocsOverride ?: emptyList()) }
    var selectedIds by remember { mutableStateOf(initialSelectedIds) }
    var busy by remember { mutableStateOf(false) }

    var watermarkExpanded by remember { mutableStateOf(false) }
    var watermarkDraft by remember { mutableStateOf("CONFIDENTIAL") }

    var fullScreenPageUid by remember { mutableStateOf<String?>(null) }
    var signingPageUid by remember { mutableStateOf<String?>(null) }

    var exportState by remember { mutableStateOf(MorphButtonState.IDLE) }
    var exportProgress by remember { mutableFloatStateOf(0f) }

    fun loadAndAppendUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        scope.launch {
            busy = true
            val appendedPages = mutableListOf<PdfStudioPage>()
            val appendedDocs = mutableListOf<StudioDocEntry>()
            withContext(Dispatchers.IO) {
                for (uri in uris) {
                    val mime = context.contentResolver.getType(uri) ?: ""
                    val (displayName, sizeBytes) = queryUriMeta(context, uri)
                    val isPdf = mime.contains("pdf", ignoreCase = true) ||
                        displayName.endsWith(".pdf", ignoreCase = true)
                    if (isPdf) {
                        val rendered = PdfEngine.renderPageThumbnails(context, uri, maxPages = 60, thumbWidth = 360)
                        rendered.onSuccess { bitmaps ->
                            bitmaps.forEachIndexed { idx, bmp ->
                                appendedPages += PdfStudioPage(
                                    uid = UUID.randomUUID().toString(),
                                    source = PdfStudioPageSource.FromPdf(uri, idx, displayName),
                                    previewBitmap = bmp
                                )
                            }
                            appendedDocs += StudioDocEntry(
                                id = UUID.randomUUID().toString(),
                                name = displayName,
                                pageCount = bitmaps.size,
                                sizeBytes = sizeBytes
                            )
                        }
                    } else {
                        val imgRes = ImageEngine.decodeSampledBitmap(context, uri, maxDim = 480)
                        imgRes.onSuccess { bmp ->
                            appendedPages += PdfStudioPage(
                                uid = UUID.randomUUID().toString(),
                                source = PdfStudioPageSource.FromImage(uri, displayName),
                                previewBitmap = bmp
                            )
                            appendedDocs += StudioDocEntry(
                                id = UUID.randomUUID().toString(),
                                name = displayName,
                                pageCount = 1,
                                sizeBytes = sizeBytes
                            )
                        }
                    }
                }
            }
            if (appendedPages.isNotEmpty()) {
                val wasEmpty = pages.isEmpty()
                pages = pages + appendedPages
                documents = documents + appendedDocs
                if (wasEmpty) {
                    // Auto-select first page so user can act immediately on an individual page
                    selectedIds = setOf(appendedPages.first().uid)
                }
            } else {
                Toast.makeText(context, "Could not load selected file(s)", Toast.LENGTH_SHORT).show()
            }
            busy = false
        }
    }

    // Load initial dropped PDF/image if launched from Universal Drop
    LaunchedEffect(droppedPayload?.uriString) {
        if (previewPagesOverride == null && pages.isEmpty()) {
            val uriStr = droppedPayload?.uriString
            val mime = droppedPayload?.mimeType ?: ""
            if (uriStr != null && (mime == "application/pdf" || mime.startsWith("image/"))) {
                loadAndAppendUris(listOf(Uri.parse(uriStr)))
            }
        }
    }

    val addDocsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        loadAndAppendUris(uris)
    }

    // Keep selectedIds synced with existing pages
    val validSelectedIds = remember(pages, selectedIds) {
        val existing = pages.map { it.uid }.toSet()
        selectedIds.filterTo(linkedSetOf()) { it in existing }
    }
    val hasSelection = validSelectedIds.isNotEmpty()
    val selectionCount = validSelectedIds.size

    fun toggleSelect(uid: String) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        selectedIds = if (uid in validSelectedIds) validSelectedIds - uid else validSelectedIds + uid
    }

    fun studioOutputName(targetPages: List<PdfStudioPage>, suffix: String): String {
        val firstSourceName = targetPages.firstNotNullOfOrNull { page ->
            when (val src = page.source) {
                is PdfStudioPageSource.FromPdf -> src.docName
                is PdfStudioPageSource.FromImage -> src.imageName
                PdfStudioPageSource.Blank -> null
            }
        } ?: documents.firstOrNull()?.name
        return FileExportHelper.buildSuffixedFileName(
            originalName = firstSourceName,
            suffix = suffix,
            extension = "pdf"
        )
    }

    fun exportPagesList(targetPages: List<PdfStudioPage>, fileName: String, animateButton: Boolean = false) {
        if (targetPages.isEmpty()) return
        scope.launch {
            if (animateButton) {
                exportState = MorphButtonState.RUNNING
                exportProgress = 0.35f
            } else {
                busy = true
            }
            val res = withContext(Dispatchers.IO) {
                PdfEngine.exportStudioPages(context, targetPages)
            }
            if (animateButton) {
                exportProgress = 0.95f
            } else {
                busy = false
            }
            res.onSuccess { bytes ->
                if (animateButton) {
                    exportProgress = 1f
                    exportState = MorphButtonState.DONE
                }
                val file = FileExportHelper.exportFile(context, fileName, bytes)
                FileExportHelper.shareFile(context, file, "application/pdf")
            }.onFailure { err ->
                if (animateButton) exportState = MorphButtonState.IDLE
                Toast.makeText(context, err.message ?: "Export failed", Toast.LENGTH_LONG).show()
            }
            if (animateButton) {
                delay(700)
                exportState = MorphButtonState.IDLE
                exportProgress = 0f
            }
        }
    }

    // Full-screen zoomable high-res inspector for any studio page
    fullScreenPageUid?.let { uid ->
        val idx = pages.indexOfFirst { it.uid == uid }
        if (idx >= 0) {
            StudioFullScreenPageDialog(
                pages = pages,
                currentIndex = idx,
                selectedIds = validSelectedIds,
                onNavigate = { newIdx ->
                    fullScreenPageUid = pages[newIdx.coerceIn(0, pages.lastIndex)].uid
                },
                onToggleSelect = { targetUid -> toggleSelect(targetUid) },
                onRotatePage = { targetUid, delta ->
                    pages = PdfStudioOps.rotateSelected(
                        pages = pages,
                        selectedIds = setOf(targetUid),
                        idOf = { it.uid },
                        rotateBy = { p, d -> p.copy(rotationDeltaDeg = (p.rotationDeltaDeg + d).mod(360)) },
                        deltaDeg = delta
                    )
                },
                onDismiss = { fullScreenPageUid = null }
            )
        }
    }

    // Double-tap individual page signature dialog
    signingPageUid?.let { uid ->
        val idx = pages.indexOfFirst { it.uid == uid }
        if (idx >= 0) {
            StudioPageSignDialog(
                pageNumber = idx + 1,
                onApplySignature = { sigBmp ->
                    pages = pages.map { p ->
                        if (p.uid == uid) p.copy(signatureBitmap = sigBmp) else p
                    }
                    signingPageUid = null
                    Toast.makeText(context, "Signature stamped on Page ${idx + 1}", Toast.LENGTH_SHORT).show()
                },
                onClearSignature = {
                    pages = pages.map { p ->
                        if (p.uid == uid) p.copy(signatureBitmap = null) else p
                    }
                    signingPageUid = null
                },
                onDismiss = { signingPageUid = null }
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ElasticButton(
                text = "Pick PDF Document (${documents.size})",
                icon = Icons.Rounded.PictureAsPdf,
                modifier = Modifier.fillMaxWidth(),
                onClick = { addDocsLauncher.launch(arrayOf("application/pdf", "image/*")) }
            )
        }

        if (busy) {
            item { ExpressiveProcessingBanner("Loading PDF Studio pages on-device…") }
        }

        // Interactive page strip — tap to select individual page, tap expand for full screen, double-tap to sign
        if (pages.isNotEmpty() || busy) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    com.omnikit.app.ui.components.RollingTickerText(
                        text = "Pages (${pages.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    com.omnikit.app.ui.components.RollingTickerText(
                        text = if (hasSelection) "$selectionCount selected" else "Tap a page to select",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (hasSelection) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(8.dp))
                SkeletonHandoffContainer(
                    isLoading = busy && pages.isEmpty(),
                    skeletonHeight = 200.dp,
                    cornerRadius = 18.dp
                ) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(pages, key = { _, p -> p.uid }) { idx, page ->
                            val isSelected = page.uid in validSelectedIds
                            PdfStudioPageCard(
                                pageNumber = idx + 1,
                                page = page,
                                isSelected = isSelected,
                                onToggleSelect = { toggleSelect(page.uid) },
                                onDoubleTapSign = { signingPageUid = page.uid },
                                onExpandFullScreen = { fullScreenPageUid = page.uid },
                                modifier = Modifier.animateItem(
                                    fadeInSpec = androidx.compose.animation.core.tween(220),
                                    placementSpec = spring(dampingRatio = 0.78f, stiffness = 340f),
                                    fadeOutSpec = androidx.compose.animation.core.tween(160)
                                )
                            )
                        }
                    }
                }
            }
        }

        // Selection-scoped Button Grid Panel (modeled directly on the user's reference layout)
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                tonalElevation = 1.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Selection header + 2-column button grid
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        com.omnikit.app.ui.components.RollingTickerText(
                            text = when (selectionCount) {
                                0 -> if (pages.isEmpty()) "Pick a PDF document above to begin"
                                else "No page selected — tap a page above"
                                1 -> "1 page selected"
                                else -> "$selectionCount pages selected"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Row 1: Rotate left | Rotate right
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            StudioOutlineActionButton(
                                text = "Rotate left",
                                icon = Icons.AutoMirrored.Rounded.RotateLeft,
                                enabled = hasSelection,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    pages = PdfStudioOps.rotateSelected(
                                        pages = pages,
                                        selectedIds = validSelectedIds,
                                        idOf = { it.uid },
                                        rotateBy = { p, d -> p.copy(rotationDeltaDeg = (p.rotationDeltaDeg + d).mod(360)) },
                                        deltaDeg = -90
                                    )
                                }
                            )
                            StudioOutlineActionButton(
                                text = "Rotate right",
                                icon = Icons.AutoMirrored.Rounded.RotateRight,
                                enabled = hasSelection,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    pages = PdfStudioOps.rotateSelected(
                                        pages = pages,
                                        selectedIds = validSelectedIds,
                                        idOf = { it.uid },
                                        rotateBy = { p, d -> p.copy(rotationDeltaDeg = (p.rotationDeltaDeg + d).mod(360)) },
                                        deltaDeg = 90
                                    )
                                }
                            )
                        }

                        // Row 2: Duplicate | Delete
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            StudioOutlineActionButton(
                                text = "Duplicate",
                                icon = Icons.Rounded.ContentCopy,
                                enabled = hasSelection,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    pages = PdfStudioOps.duplicateSelected(
                                        pages = pages,
                                        selectedIds = validSelectedIds,
                                        idOf = { it.uid },
                                        clone = { it.copy(uid = UUID.randomUUID().toString()) }
                                    )
                                }
                            )
                            StudioOutlineActionButton(
                                text = "Delete",
                                icon = Icons.Rounded.DeleteOutline,
                                enabled = hasSelection,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    val remaining = PdfStudioOps.deleteSelected(
                                        pages = pages,
                                        selectedIds = validSelectedIds,
                                        idOf = { it.uid }
                                    )
                                    pages = remaining
                                    selectedIds = emptySet()
                                }
                            )
                        }

                        // Row 3: Move to start | Move to end
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            StudioOutlineActionButton(
                                text = "Move to start",
                                icon = Icons.Rounded.VerticalAlignTop,
                                enabled = hasSelection,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    pages = PdfStudioOps.moveSelectedToStart(
                                        pages = pages,
                                        selectedIds = validSelectedIds,
                                        idOf = { it.uid }
                                    )
                                }
                            )
                            StudioOutlineActionButton(
                                text = "Move to end",
                                icon = Icons.Rounded.VerticalAlignBottom,
                                enabled = hasSelection,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    pages = PdfStudioOps.moveSelectedToEnd(
                                        pages = pages,
                                        selectedIds = validSelectedIds,
                                        idOf = { it.uid }
                                    )
                                }
                            )
                        }

                        // Row 4: Reverse | Blank page
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            StudioOutlineActionButton(
                                text = "Reverse",
                                icon = Icons.Rounded.SwapVert,
                                enabled = selectionCount >= 2,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    pages = PdfStudioOps.reverseSelected(
                                        pages = pages,
                                        selectedIds = validSelectedIds,
                                        idOf = { it.uid }
                                    )
                                }
                            )
                            StudioOutlineActionButton(
                                text = "Blank page",
                                icon = Icons.Rounded.CropFree,
                                enabled = hasSelection,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    val blankBmp = PdfEngine.createBlankPagePreview()
                                    pages = PdfStudioOps.insertBlankAfterSelected(
                                        pages = pages,
                                        selectedIds = validSelectedIds,
                                        idOf = { it.uid },
                                        createBlank = {
                                            PdfStudioPage(
                                                uid = UUID.randomUUID().toString(),
                                                source = PdfStudioPageSource.Blank,
                                                previewBitmap = blankBmp
                                            )
                                        }
                                    )
                                }
                            )
                        }

                        // Full-width Extract selected to new PDF button
                        StudioOutlineActionButton(
                            text = "Extract selected to new PDF",
                            icon = Icons.Rounded.ContentCut,
                            enabled = hasSelection,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                val selectedOnly = pages.filter { it.uid in validSelectedIds }
                                exportPagesList(selectedOnly, studioOutputName(selectedOnly, "extracted"))
                            }
                        )

                        Spacer(Modifier.height(2.dp))

                        // Select all · Select none links
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Select all",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (pages.isNotEmpty()) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable(enabled = pages.isNotEmpty()) {
                                        selectedIds = pages.map { it.uid }.toSet()
                                    }
                                    .padding(vertical = 2.dp, horizontal = 2.dp)
                            )
                            Text(
                                text = "·",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Select none",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (hasSelection) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable(enabled = hasSelection) {
                                        selectedIds = emptySet()
                                    }
                                    .padding(vertical = 2.dp, horizontal = 2.dp)
                            )
                        }

                        Text(
                            text = "Tap a page to select it. Actions apply only to selected page(s). Double-tap a page to sign it, or tap expand to inspect full screen.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // Collapsible > Watermark section (applies strictly to selected page(s))
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { watermarkExpanded = !watermarkExpanded }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (watermarkExpanded) Icons.Rounded.ExpandMore else Icons.Rounded.ChevronRight,
                                contentDescription = "Toggle Watermark",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Watermark",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        AnimatedVisibility(visible = watermarkExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = watermarkDraft,
                                    onValueChange = { watermarkDraft = it },
                                    label = { Text("Watermark text (selected page(s) only)") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    StudioOutlineActionButton(
                                        text = "Apply to selected",
                                        icon = Icons.Rounded.CheckCircle,
                                        enabled = hasSelection && watermarkDraft.isNotBlank(),
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            pages = PdfStudioOps.applyWatermarkToSelected(
                                                pages = pages,
                                                selectedIds = validSelectedIds,
                                                idOf = { it.uid },
                                                applyWatermark = { it.copy(watermarkText = watermarkDraft.trim()) }
                                            )
                                            Toast.makeText(
                                                context,
                                                "Watermark applied to $selectionCount selected page(s)",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    )
                                    StudioOutlineActionButton(
                                        text = "Clear",
                                        icon = Icons.Rounded.Clear,
                                        enabled = hasSelection,
                                        modifier = Modifier.weight(0.6f),
                                        onClick = {
                                            pages = PdfStudioOps.applyWatermarkToSelected(
                                                pages = pages,
                                                selectedIds = validSelectedIds,
                                                idOf = { it.uid },
                                                applyWatermark = { it.copy(watermarkText = "") }
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (documents.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                        // Loaded Documents summary
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Documents",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )

                            documents.forEach { doc ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = doc.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = "${doc.pageCount} p · ${formatCompactBytes(doc.sizeBytes)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Export complete edited PDF Studio document
        if (pages.isNotEmpty()) {
            item {
                MorphingProgressButton(
                    text = "Export Studio PDF (${pages.size} page${if (pages.size == 1) "" else "s"})",
                    icon = Icons.Rounded.Share,
                    state = exportState,
                    progress = exportProgress,
                    enabled = pages.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        exportPagesList(pages, studioOutputName(pages, "edited"), animateButton = true)
                    }
                )
            }
        }
    }
}

/**
 * Clean outlined action button matching the PDF Studio 2-column grid style.
 * Clearly dims when disabled (no individual page selected).
 */
@Composable
private fun StudioOutlineActionButton(
    text: String,
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.945f else 1f,
        animationSpec = spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
            stiffness = 460f
        ),
        label = "studioBtnPress"
    )
    Surface(
        modifier = modifier
            .height(44.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .alpha(if (enabled) 1f else 0.40f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (enabled) 0.85f else 0.45f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PdfStudioPageCard(
    pageNumber: Int,
    page: PdfStudioPage,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
    onDoubleTapSign: () -> Unit,
    onExpandFullScreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
        animationSpec = spring(stiffness = 380f),
        label = "studioPageBorder"
    )
    val cardScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isSelected) 1.025f else 1f,
        animationSpec = spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
            stiffness = 360f
        ),
        label = "studioPageLift"
    )
    val badgeScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isSelected) 1f else 0.86f,
        animationSpec = spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
            stiffness = 440f
        ),
        label = "studioBadgePop"
    )

    // Smooth shortest-path spring rotation so Rotate Left (-90°) always spins CCW and Rotate Right (+90°) spins CW
    val visualRotation = remember(page.uid) {
        androidx.compose.animation.core.Animatable(page.rotationDeltaDeg.toFloat())
    }
    LaunchedEffect(page.rotationDeltaDeg) {
        val current = visualRotation.value
        val targetMod = page.rotationDeltaDeg.mod(360).toFloat()
        val currentMod = ((current % 360f) + 360f) % 360f
        var shortestDelta = targetMod - currentMod
        if (shortestDelta > 180f) shortestDelta -= 360f
        if (shortestDelta < -180f) shortestDelta += 360f
        if (kotlin.math.abs(shortestDelta) > 0.1f) {
            visualRotation.animateTo(
                targetValue = current + shortestDelta,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = 280f
                )
            )
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
        shadowElevation = if (isSelected) 4.dp else 0.dp,
        modifier = modifier
            .width(126.dp)
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onToggleSelect,
                onDoubleClick = onDoubleTapSign
            )
    ) {
        Column(
            modifier = Modifier.padding(7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(androidx.compose.ui.graphics.Color.White)
            ) {
                Image(
                    bitmap = page.previewBitmap.asImageBitmap(),
                    contentDescription = "Page $pageNumber",
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            rotationZ = visualRotation.value
                        },
                    contentScale = ContentScale.Fit
                )

                // Selection checkmark badge (top-left) with spring pop
                Surface(
                    shape = CircleShape,
                    color = if (isSelected) MaterialTheme.colorScheme.primary
                    else androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.45f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(5.dp)
                        .size(24.dp)
                        .graphicsLayer {
                            scaleX = badgeScale
                            scaleY = badgeScale
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = if (isSelected) "Selected" else "Not selected",
                            tint = androidx.compose.ui.graphics.Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Full-screen expand badge (top-right)
                Surface(
                    shape = CircleShape,
                    color = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.62f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(26.dp)
                        .clickable(onClick = onExpandFullScreen)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Fullscreen,
                            contentDescription = "Expand page $pageNumber full screen",
                            tint = androidx.compose.ui.graphics.Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Per-page watermark indicator
                if (page.watermarkText.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.9f),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(4.dp)
                    ) {
                        Text(
                            text = "WM",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }

                // Per-page signature indicator
                if (page.signatureBitmap != null) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(4.dp)
                            .size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Draw,
                                contentDescription = "Signed page",
                                tint = MaterialTheme.colorScheme.onTertiary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Page $pageNumber",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
                if (page.rotationDeltaDeg != 0) {
                    Text(
                        text = "${page.rotationDeltaDeg}°",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold
                    )
                } else if (page.source is PdfStudioPageSource.Blank) {
                    Text(
                        text = "Blank",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioFullScreenPageDialog(
    pages: List<PdfStudioPage>,
    currentIndex: Int,
    selectedIds: Set<String>,
    onNavigate: (Int) -> Unit,
    onToggleSelect: (String) -> Unit,
    onRotatePage: (String, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val page = pages[currentIndex]
    val pageNum = currentIndex + 1
    val isSelected = page.uid in selectedIds

    var scale by remember(page.uid) { mutableFloatStateOf(1f) }
    var offset by remember(page.uid) { mutableStateOf(Offset.Zero) }
    var highResBitmap by remember(page.uid) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(page.uid) {
        highResBitmap = null
        val src = page.source
        if (src is PdfStudioPageSource.FromPdf) {
            withContext(Dispatchers.IO) {
                PdfEngine.renderSinglePageHighRes(context, src.uri, src.pageIndexZeroBased, targetWidth = 1600)
            }.onSuccess { highResBitmap = it }
        } else if (src is PdfStudioPageSource.FromImage) {
            withContext(Dispatchers.IO) {
                ImageEngine.decodeSampledBitmap(context, src.uri, maxDim = 1800)
            }.onSuccess { highResBitmap = it }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(androidx.compose.ui.graphics.Color(0xFF0E0D12))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(page.uid) {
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
                    },
                contentAlignment = Alignment.Center
            ) {
                val bmp = highResBitmap ?: page.previewBitmap
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Full-screen Page $pageNum",
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 84.dp, horizontal = 12.dp)
                        .graphicsLayer {
                            rotationZ = page.rotationDeltaDeg.toFloat()
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        },
                    contentScale = ContentScale.Fit
                )
            }

            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.72f))
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Page $pageNum of ${pages.size}",
                        style = MaterialTheme.typography.titleMedium,
                        color = androidx.compose.ui.graphics.Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (scale > 1.05f) "Zoom ${(scale * 100).toInt()}% • Drag to pan"
                        else "Pinch to zoom • Individual page view",
                        style = MaterialTheme.typography.labelSmall,
                        color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.78f)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = { onRotatePage(page.uid, -90) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.RotateLeft,
                            contentDescription = "Rotate page left",
                            tint = androidx.compose.ui.graphics.Color.White
                        )
                    }
                    IconButton(onClick = { onRotatePage(page.uid, 90) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.RotateRight,
                            contentDescription = "Rotate page right",
                            tint = androidx.compose.ui.graphics.Color.White
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.16f),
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
                                tint = androidx.compose.ui.graphics.Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (scale > 1.05f) "1×" else "2×",
                                style = MaterialTheme.typography.labelMedium,
                                color = androidx.compose.ui.graphics.Color.White
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close full-screen preview",
                            tint = androidx.compose.ui.graphics.Color.White
                        )
                    }
                }
            }

            // Bottom bar: Prev / Select toggle / Next
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.78f))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { onNavigate(currentIndex - 1) }, enabled = currentIndex > 0) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Previous page",
                        tint = if (currentIndex > 0) androidx.compose.ui.graphics.Color.White
                        else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.3f),
                        modifier = Modifier.size(32.dp)
                    )
                }

                ElasticButton(
                    text = if (isSelected) "Page $pageNum Selected" else "Select Page $pageNum",
                    icon = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    tonal = !isSelected,
                    onClick = { onToggleSelect(page.uid) }
                )

                IconButton(onClick = { onNavigate(currentIndex + 1) }, enabled = currentIndex < pages.lastIndex) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Next page",
                        tint = if (currentIndex < pages.lastIndex) androidx.compose.ui.graphics.Color.White
                        else androidx.compose.ui.graphics.Color.White.copy(alpha = 0.3f),
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioPageSignDialog(
    pageNumber: Int,
    onApplySignature: (Bitmap) -> Unit,
    onClearSignature: () -> Unit,
    onDismiss: () -> Unit
) {
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var activeStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Sign Page $pageNumber",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Draw your signature below. It will only be stamped onto Page $pageNumber.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ComposeCanvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(androidx.compose.ui.graphics.Color.White)
                        .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ElasticButton(
                        text = "Clear",
                        tonal = true,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            strokes.clear()
                            activeStroke = emptyList()
                            onClearSignature()
                        }
                    )
                    ElasticButton(
                        text = "Stamp Page $pageNumber",
                        enabled = strokes.isNotEmpty(),
                        modifier = Modifier.weight(1.4f),
                        onClick = {
                            onApplySignature(renderStudioSignatureBitmap(strokes.toList()))
                        }
                    )
                }
            }
        }
    }
}

private fun renderStudioSignatureBitmap(strokes: List<List<Offset>>): Bitmap {
    val bmp = Bitmap.createBitmap(640, 240, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    c.drawColor(Color.TRANSPARENT)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1A237E")
        strokeWidth = 8f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    strokes.forEach { pts ->
        if (pts.size > 1) {
            val path = Path()
            path.moveTo(pts.first().x * 0.75f, pts.first().y * 0.75f)
            for (i in 1 until pts.size) path.lineTo(pts[i].x * 0.75f, pts[i].y * 0.75f)
            c.drawPath(path, paint)
        }
    }
    return bmp
}

private fun queryUriMeta(context: Context, uri: Uri): Pair<String, Long> {
    var name = uri.lastPathSegment?.substringAfterLast('/') ?: "document.pdf"
    var size = 0L
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val nIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sIdx = c.getColumnIndex(OpenableColumns.SIZE)
                if (nIdx >= 0) c.getString(nIdx)?.let { name = it }
                if (sIdx >= 0) size = c.getLong(sIdx)
            }
        }
    }
    return name to size
}

private fun formatCompactBytes(bytes: Long): String {
    if (bytes <= 0L) return "Local"
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
        else -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
    }
}
