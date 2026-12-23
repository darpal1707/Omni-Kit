package com.omnikit.app.ui.tools

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.omnikit.app.engines.PdfEngine
import com.omnikit.app.engines.ResumeEducationItem
import com.omnikit.app.engines.ResumeExperienceItem
import com.omnikit.app.engines.ResumeRequest
import com.omnikit.app.model.ToolDefinition
import com.omnikit.app.ui.components.ElasticPill
import com.omnikit.app.ui.components.ExportSuccessBurst
import com.omnikit.app.ui.components.MorphButtonState
import com.omnikit.app.ui.components.MorphingProgressButton
import com.omnikit.app.ui.components.RollingTickerText
import com.omnikit.app.ui.components.TapPillGlideSegmentBar
import com.omnikit.app.util.FileExportHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class ResumeAccentOption(
    val label: String,
    val hex: String,
    val color: Color
)

private val RESUME_ACCENT_OPTIONS = listOf(
    ResumeAccentOption("Charcoal", "#1F2937", Color(0xFF1F2937)),
    ResumeAccentOption("Navy", "#1E3A8A", Color(0xFF1E3A8A)),
    ResumeAccentOption("Purple", "#5B21B6", Color(0xFF5B21B6)),
    ResumeAccentOption("Teal", "#0F766E", Color(0xFF0F766E)),
    ResumeAccentOption("Burgundy", "#881337", Color(0xFF881337))
)

@Composable
fun CareerResumeWorkspace(
    tool: ToolDefinition,
    initialRequestOverride: ResumeRequest? = null,
    initialTabOverride: Int = 0
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // All inputs start empty ("") with visible placeholder hints unless overridden in screenshot tests.
    var fullName by remember { mutableStateOf(initialRequestOverride?.fullName ?: "") }
    var roleTitle by remember { mutableStateOf(initialRequestOverride?.roleTitle ?: "") }
    var contactLine by remember { mutableStateOf(initialRequestOverride?.contactLine ?: "") }
    var summary by remember { mutableStateOf(initialRequestOverride?.summary ?: "") }
    var skills by remember { mutableStateOf(initialRequestOverride?.skills ?: "") }
    var accentHex by remember { mutableStateOf(initialRequestOverride?.accentHex ?: "#1F2937") }

    var nextExpId by remember { mutableIntStateOf((initialRequestOverride?.experiences?.size ?: 1) + 1) }
    var experiences by remember {
        mutableStateOf(
            initialRequestOverride?.experiences?.ifEmpty { listOf(ResumeExperienceItem(id = "exp_1")) }
                ?: listOf(ResumeExperienceItem(id = "exp_1"))
        )
    }

    var nextEduId by remember { mutableIntStateOf((initialRequestOverride?.educations?.size ?: 1) + 1) }
    var educations by remember {
        mutableStateOf(
            initialRequestOverride?.educations?.ifEmpty { listOf(ResumeEducationItem(id = "edu_1")) }
                ?: listOf(ResumeEducationItem(id = "edu_1"))
        )
    }

    var customFileName by remember { mutableStateOf("") }
    var selectedTab by remember { mutableIntStateOf(initialTabOverride.coerceIn(0, 1)) }
    var fullScreenPageIndex by remember { mutableStateOf<Int?>(null) }

    var exportState by remember { mutableStateOf(MorphButtonState.IDLE) }
    var exportProgress by remember { mutableFloatStateOf(0f) }
    var exportBurstTrigger by remember { mutableStateOf(false) }

    val resumeRequest = remember(
        fullName, roleTitle, contactLine, summary, experiences, educations, skills, accentHex
    ) {
        ResumeRequest(
            fullName = fullName,
            roleTitle = roleTitle,
            contactLine = contactLine,
            summary = summary,
            experiences = experiences,
            educations = educations,
            skills = skills,
            accentHex = accentHex
        )
    }

    val previewPages: List<Bitmap> = remember(resumeRequest) {
        PdfEngine.renderResumePreviewPages(
            req = resumeRequest,
            widthPx = 595,
            heightPx = 842,
            useBlueprintWhenEmpty = true
        )
    }

    val suggestedFileName = remember(fullName) {
        val clean = fullName.trim().replace(Regex("\\s+"), "_")
        if (clean.isNotEmpty()) "${clean}_Resume.pdf" else "ATS_Resume.pdf"
    }

    fun triggerExport() {
        if (exportState == MorphButtonState.RUNNING) return
        if (!resumeRequest.hasAnyContent()) {
            Toast.makeText(context, "Enter your details above before exporting", Toast.LENGTH_SHORT).show()
            return
        }
        scope.launch {
            exportState = MorphButtonState.RUNNING
            exportProgress = 0.25f
            exportBurstTrigger = false
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = PdfEngine.generateResumePdf(resumeRequest)
                    val targetName = FileExportHelper.ensurePdfFileName(
                        userInput = customFileName.ifBlank { suggestedFileName },
                        fallbackBase = "ATS_Resume"
                    )
                    val file = FileExportHelper.exportFile(context, targetName, bytes)
                    targetName to file
                }
            }
            exportProgress = 1f
            result.onSuccess { (fileName, file) ->
                exportState = MorphButtonState.DONE
                exportBurstTrigger = true
                FileExportHelper.shareFile(context, file, "application/pdf")
                Toast.makeText(context, "Exported $fileName", Toast.LENGTH_SHORT).show()
                delay(1600)
                exportState = MorphButtonState.IDLE
                exportProgress = 0f
            }.onFailure { err ->
                exportState = MorphButtonState.IDLE
                exportProgress = 0f
                Toast.makeText(context, "Export failed: ${err.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Mode Switcher
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "ATS Resume Builder",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Build a clean, recruiter-ready single-column PDF locally. Preview updates live as you type.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                TapPillGlideSegmentBar(
                    options = listOf(
                        "Edit Resume",
                        "PDF Preview (${previewPages.size})"
                    ),
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (selectedTab == 0) {
            // 1. Personal Details & Header Card
            item(key = "personal_details") {
                ResumeFormSectionCard(
                    title = "Personal Details",
                    subtitle = "All fields start blank — hints show suggested format",
                    icon = Icons.Rounded.Description
                ) {
                    HintedTextField(
                        title = "Full Name",
                        value = fullName,
                        onValueChange = { fullName = it },
                        hint = "e.g. Jordan Taylor"
                    )
                    HintedTextField(
                        title = "Target Role / Headline",
                        value = roleTitle,
                        onValueChange = { roleTitle = it },
                        hint = "e.g. Senior Android Engineer"
                    )
                    HintedTextField(
                        title = "Contact Info",
                        value = contactLine,
                        onValueChange = { contactLine = it },
                        hint = "e.g. jordan@email.com | (555) 123-4567 | Austin, TX"
                    )
                    HintedTextField(
                        title = "Professional Summary",
                        value = summary,
                        onValueChange = { summary = it },
                        hint = "e.g. Product-focused engineer with 6+ years building reliable mobile apps...",
                        singleLine = false,
                        minLines = 3,
                        maxLines = 6
                    )

                    // Subtle ATS Accent Color selector
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Heading Accent Color",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RESUME_ACCENT_OPTIONS.forEach { opt ->
                                val selected = accentHex.equals(opt.hex, ignoreCase = true)
                                Surface(
                                    shape = CircleShape,
                                    color = opt.color,
                                    border = if (selected) {
                                        BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary)
                                    } else {
                                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    },
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .clickable { accentHex = opt.hex }
                                ) {
                                    if (selected) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "${opt.label} selected",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Work Experience Header
            item(key = "work_experience_header") {
                ResumeRepeatableSectionHeader(
                    title = "Work Experience",
                    icon = Icons.Rounded.WorkOutline,
                    count = experiences.size,
                    addLabel = "Add Role",
                    onAdd = {
                        val id = "exp_${nextExpId++}"
                        experiences = experiences + ResumeExperienceItem(id = id)
                    }
                )
            }

            if (experiences.isEmpty()) {
                item(key = "work_experience_empty") {
                    EmptySectionPlaceholderCard(
                        message = "No work experience entries added yet.",
                        buttonLabel = "Add Work Experience",
                        onAdd = {
                            val id = "exp_${nextExpId++}"
                            experiences = listOf(ResumeExperienceItem(id = id))
                        }
                    )
                }
            } else {
                itemsIndexed(experiences, key = { _, item -> item.id }) { index, exp ->
                    WorkExperienceEditorCard(
                        index = index,
                        totalCount = experiences.size,
                        item = exp,
                        onUpdate = { updated ->
                            experiences = experiences.toMutableList().apply { set(index, updated) }
                        },
                        onMoveUp = {
                            if (index > 0) {
                                experiences = experiences.toMutableList().apply {
                                    val moved = removeAt(index)
                                    add(index - 1, moved)
                                }
                            }
                        },
                        onMoveDown = {
                            if (index < experiences.lastIndex) {
                                experiences = experiences.toMutableList().apply {
                                    val moved = removeAt(index)
                                    add(index + 1, moved)
                                }
                            }
                        },
                        onRemove = {
                            experiences = experiences.filterNot { it.id == exp.id }
                        }
                    )
                }
            }

            // 3. Education Header
            item(key = "education_header") {
                ResumeRepeatableSectionHeader(
                    title = "Education",
                    icon = Icons.Rounded.School,
                    count = educations.size,
                    addLabel = "Add Education",
                    onAdd = {
                        val id = "edu_${nextEduId++}"
                        educations = educations + ResumeEducationItem(id = id)
                    }
                )
            }

            if (educations.isEmpty()) {
                item(key = "education_empty") {
                    EmptySectionPlaceholderCard(
                        message = "No education entries added yet.",
                        buttonLabel = "Add Education",
                        onAdd = {
                            val id = "edu_${nextEduId++}"
                            educations = listOf(ResumeEducationItem(id = id))
                        }
                    )
                }
            } else {
                itemsIndexed(educations, key = { _, item -> item.id }) { index, edu ->
                    EducationEditorCard(
                        index = index,
                        totalCount = educations.size,
                        item = edu,
                        onUpdate = { updated ->
                            educations = educations.toMutableList().apply { set(index, updated) }
                        },
                        onMoveUp = {
                            if (index > 0) {
                                educations = educations.toMutableList().apply {
                                    val moved = removeAt(index)
                                    add(index - 1, moved)
                                }
                            }
                        },
                        onMoveDown = {
                            if (index < educations.lastIndex) {
                                educations = educations.toMutableList().apply {
                                    val moved = removeAt(index)
                                    add(index + 1, moved)
                                }
                            }
                        },
                        onRemove = {
                            educations = educations.filterNot { it.id == edu.id }
                        }
                    )
                }
            }

            // 4. Skills Card
            item(key = "skills_card") {
                ResumeFormSectionCard(
                    title = "Skills",
                    subtitle = "Comma-separated keywords help ATS match job descriptions",
                    icon = Icons.Rounded.Check
                ) {
                    HintedTextField(
                        title = "Skills",
                        value = skills,
                        onValueChange = { skills = it },
                        hint = "e.g. Kotlin, Jetpack Compose, SQL, Git, System Design, CI/CD",
                        singleLine = false,
                        minLines = 2,
                        maxLines = 5
                    )
                }
            }

            // 5. Inline Live PDF Preview Card at the bottom of the form
            item(key = "inline_pdf_preview") {
                LiveResumePdfPreviewSection(
                    pages = previewPages,
                    isBlueprint = !resumeRequest.hasAnyContent(),
                    compact = true,
                    onInspectPage = { pageIdx -> fullScreenPageIndex = pageIdx },
                    onSwitchToPreviewTab = { selectedTab = 1 }
                )
            }
        } else {
            // Dedicated Full-Width Live PDF Preview Tab
            item(key = "full_pdf_preview") {
                LiveResumePdfPreviewSection(
                    pages = previewPages,
                    isBlueprint = !resumeRequest.hasAnyContent(),
                    compact = false,
                    onInspectPage = { pageIdx -> fullScreenPageIndex = pageIdx },
                    onSwitchToPreviewTab = null
                )
            }
        }

        // 6. Export Card (always accessible at the bottom of both Edit & Preview tabs)
        item(key = "export_section") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Export ATS PDF",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "A4 · ${previewPages.size} ${if (previewPages.size == 1) "page" else "pages"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    HintedTextField(
                        title = "PDF File Name (Optional)",
                        value = customFileName,
                        onValueChange = { customFileName = it },
                        hint = suggestedFileName
                    )

                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        MorphingProgressButton(
                            text = "Export & Share ATS Resume PDF",
                            icon = Icons.Rounded.PictureAsPdf,
                            state = exportState,
                            progress = exportProgress,
                            onClick = { triggerExport() },
                            modifier = Modifier.fillMaxWidth()
                        )
                        ExportSuccessBurst(
                            trigger = exportBurstTrigger,
                            modifier = Modifier.matchParentSize()
                        )
                    }
                }
            }
        }

        item(key = "bottom_spacer") {
            Spacer(Modifier.height(16.dp))
        }
    }

    // Full-Screen Pinch-to-Zoom Resume PDF Preview Dialog
    val inspectIdx = fullScreenPageIndex
    if (inspectIdx != null && previewPages.isNotEmpty()) {
        FullScreenResumePdfDialog(
            pages = previewPages,
            initialPageIndex = inspectIdx.coerceIn(0, previewPages.lastIndex),
            isBlueprint = !resumeRequest.hasAnyContent(),
            onDismiss = { fullScreenPageIndex = null }
        )
    }
}

/**
 * Input field with a clear label above and an always-visible placeholder hint inside the empty field
 * (zero pre-filled text).
 */
@Composable
private fun HintedTextField(
    title: String,
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            placeholder = {
                Text(
                    text = hint,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.58f),
                    maxLines = if (singleLine) 1 else maxLines,
                    overflow = TextOverflow.Ellipsis
                )
            },
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines,
            keyboardOptions = keyboardOptions,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .then(if (!singleLine) Modifier.heightIn(min = 84.dp) else Modifier)
        )
    }
}

@Composable
private fun ResumeFormSectionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun ResumeRepeatableSectionHeader(
    title: String,
    icon: ImageVector,
    count: Int,
    addLabel: String,
    onAdd: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                RollingTickerText(
                    text = "$count",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        ElasticPill(
            label = "+ $addLabel",
            selected = true,
            onClick = onAdd
        )
    }
}

@Composable
private fun EmptySectionPlaceholderCard(
    message: String,
    buttonLabel: String,
    onAdd: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(onClick = onAdd, shape = CircleShape) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(buttonLabel)
            }
        }
    }
}

@Composable
private fun WorkExperienceEditorCard(
    index: Int,
    totalCount: Int,
    item: ResumeExperienceItem,
    onUpdate: (ResumeExperienceItem) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            EntryCardHeaderRow(
                badgeText = "Experience #${index + 1}",
                canMoveUp = index > 0,
                canMoveDown = index < totalCount - 1,
                onMoveUp = onMoveUp,
                onMoveDown = onMoveDown,
                onRemove = onRemove
            )

            HintedTextField(
                title = "Work Title",
                value = item.title,
                onValueChange = { onUpdate(item.copy(title = it)) },
                hint = "e.g. Senior Software Engineer"
            )

            HintedTextField(
                title = "Company / Organization (Optional)",
                value = item.company,
                onValueChange = { onUpdate(item.copy(company = it)) },
                hint = "e.g. Acme Technologies"
            )

            MonthYearRangeSelector(
                startMonth = item.startMonth,
                startYear = item.startYear,
                endMonth = item.endMonth,
                endYear = item.endYear,
                isPresent = item.isPresent,
                presentLabel = "Present",
                onStartMonthChange = { onUpdate(item.copy(startMonth = it)) },
                onStartYearChange = { onUpdate(item.copy(startYear = it)) },
                onEndMonthChange = { onUpdate(item.copy(endMonth = it)) },
                onEndYearChange = { onUpdate(item.copy(endYear = it)) },
                onPresentChange = { checked ->
                    onUpdate(
                        item.copy(
                            isPresent = checked,
                            endMonth = if (checked) "" else item.endMonth,
                            endYear = if (checked) "" else item.endYear
                        )
                    )
                }
            )

            HintedTextField(
                title = "Work Description",
                value = item.description,
                onValueChange = { onUpdate(item.copy(description = it)) },
                hint = "e.g.\n- Architected offline-first features for 2M+ users\n- Reduced build times by 40% across core modules",
                singleLine = false,
                minLines = 3,
                maxLines = 8
            )
        }
    }
}

@Composable
private fun EducationEditorCard(
    index: Int,
    totalCount: Int,
    item: ResumeEducationItem,
    onUpdate: (ResumeEducationItem) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            EntryCardHeaderRow(
                badgeText = "Education #${index + 1}",
                canMoveUp = index > 0,
                canMoveDown = index < totalCount - 1,
                onMoveUp = onMoveUp,
                onMoveDown = onMoveDown,
                onRemove = onRemove
            )

            HintedTextField(
                title = "Degree / Program",
                value = item.degree,
                onValueChange = { onUpdate(item.copy(degree = it)) },
                hint = "e.g. B.S. Computer Science"
            )

            HintedTextField(
                title = "School / University",
                value = item.institution,
                onValueChange = { onUpdate(item.copy(institution = it)) },
                hint = "e.g. State University"
            )

            MonthYearRangeSelector(
                startMonth = item.startMonth,
                startYear = item.startYear,
                endMonth = item.endMonth,
                endYear = item.endYear,
                isPresent = item.isPresent,
                presentLabel = "Present",
                onStartMonthChange = { onUpdate(item.copy(startMonth = it)) },
                onStartYearChange = { onUpdate(item.copy(startYear = it)) },
                onEndMonthChange = { onUpdate(item.copy(endMonth = it)) },
                onEndYearChange = { onUpdate(item.copy(endYear = it)) },
                onPresentChange = { checked ->
                    onUpdate(
                        item.copy(
                            isPresent = checked,
                            endMonth = if (checked) "" else item.endMonth,
                            endYear = if (checked) "" else item.endYear
                        )
                    )
                }
            )

            HintedTextField(
                title = "Highlights / GPA (Optional)",
                value = item.details,
                onValueChange = { onUpdate(item.copy(details = it)) },
                hint = "e.g. GPA 3.85 | Dean's List | Relevant Coursework"
            )
        }
    }
}

@Composable
private fun EntryCardHeaderRow(
    badgeText: String,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer
        ) {
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (canMoveUp || canMoveDown) {
                IconButton(
                    onClick = onMoveUp,
                    enabled = canMoveUp,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowUpward,
                        contentDescription = "Move up",
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(
                    onClick = onMoveDown,
                    enabled = canMoveDown,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowDownward,
                        contentDescription = "Move down",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Remove entry",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun MonthYearRangeSelector(
    startMonth: String,
    startYear: String,
    endMonth: String,
    endYear: String,
    isPresent: Boolean,
    presentLabel: String,
    onStartMonthChange: (String) -> Unit,
    onStartYearChange: (String) -> Unit,
    onEndMonthChange: (String) -> Unit,
    onEndYearChange: (String) -> Unit,
    onPresentChange: (Boolean) -> Unit
) {
    val formattedPreview = PdfEngine.formatMonthYearRange(
        startMonth, startYear, endMonth, endYear, isPresent
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Time Frame (Month & Year)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    AnimatedVisibility(visible = formattedPreview.isNotEmpty()) {
                        Text(
                            text = formattedPreview,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                FilterChip(
                    selected = isPresent,
                    onClick = { onPresentChange(!isPresent) },
                    label = { Text(presentLabel, style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = if (isPresent) {
                        { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                    } else null
                )
            }

            // Start Month + Start Year
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                MonthDropdownField(
                    label = "Start Month",
                    selectedMonth = startMonth,
                    enabled = true,
                    onSelect = onStartMonthChange,
                    modifier = Modifier.weight(1.1f)
                )
                HintedTextField(
                    title = "Start Year",
                    value = startYear,
                    onValueChange = { raw ->
                        onStartYearChange(raw.filter { it.isDigit() }.take(4))
                    },
                    hint = "e.g. 2022",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.9f)
                )
            }

            // End Month + End Year (disabled when Present is selected)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                MonthDropdownField(
                    label = "End Month",
                    selectedMonth = if (isPresent) "Present" else endMonth,
                    enabled = !isPresent,
                    onSelect = onEndMonthChange,
                    modifier = Modifier.weight(1.1f)
                )
                HintedTextField(
                    title = "End Year",
                    value = if (isPresent) "" else endYear,
                    onValueChange = { raw ->
                        onEndYearChange(raw.filter { it.isDigit() }.take(4))
                    },
                    enabled = !isPresent,
                    hint = if (isPresent) "Present" else "e.g. 2025",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.9f)
                )
            }
        }
    }
}

@Composable
private fun MonthDropdownField(
    label: String,
    selectedMonth: String,
    enabled: Boolean,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (enabled) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f),
                border = BorderStroke(
                    1.dp,
                    if (expanded) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outline.copy(alpha = if (enabled) 0.7f else 0.3f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = enabled) { expanded = true }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedMonth.ifBlank { "e.g. Mar" },
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (selectedMonth.isBlank() || !enabled) {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.58f)
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = Icons.Rounded.ArrowDropDown,
                        contentDescription = "Select $label",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.4f)
                    )
                }
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text("None", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    onClick = {
                        onSelect("")
                        expanded = false
                    }
                )
                PdfEngine.RESUME_MONTHS.forEach { month ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = month,
                                fontWeight = if (month == selectedMonth) FontWeight.Bold else FontWeight.Normal,
                                color = if (month == selectedMonth) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        },
                        onClick = {
                            onSelect(month)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveResumePdfPreviewSection(
    pages: List<Bitmap>,
    isBlueprint: Boolean,
    compact: Boolean,
    onInspectPage: (Int) -> Unit,
    onSwitchToPreviewTab: (() -> Unit)?
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBlueprint) "Live PDF Layout Preview" else "Live PDF Output Preview",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isBlueprint) {
                            "Sample layout blueprint — start typing above to populate your PDF"
                        } else {
                            "Exact A4 output (${pages.size} ${if (pages.size == 1) "page" else "pages"}) · Tap page to zoom"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (onSwitchToPreviewTab != null) {
                    ElasticPill(
                        label = "Full View",
                        selected = false,
                        onClick = onSwitchToPreviewTab
                    )
                }
            }

            val pagesToShow = if (compact) pages.take(1) else pages
            pagesToShow.forEachIndexed { idx, bmp ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f))
                        .clickable { onInspectPage(idx) }
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Clean bar above the white PDF sheet so badges never overlap resume text
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isBlueprint) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        ) {
                            Text(
                                text = if (isBlueprint) "Blueprint · A4" else "Page ${idx + 1} of ${pages.size} · A4",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isBlueprint) {
                                    MaterialTheme.colorScheme.onSecondary
                                } else {
                                    MaterialTheme.colorScheme.onPrimary
                                },
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onInspectPage(idx) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Fullscreen,
                                    contentDescription = "Expand Page ${idx + 1} full screen",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Zoom",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color.White,
                        shadowElevation = 6.dp,
                        border = BorderStroke(0.75.dp, Color(0xFFD5DAE5)),
                        modifier = Modifier
                            .fillMaxWidth(if (compact) 0.94f else 1f)
                            .aspectRatio(595f / 842f)
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "ATS Resume PDF Page ${idx + 1} preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            if (compact && pages.size > 1 && onSwitchToPreviewTab != null) {
                OutlinedButton(
                    onClick = onSwitchToPreviewTab,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("View All ${pages.size} Pages in PDF Preview")
                }
            }
        }
    }
}

@Composable
private fun FullScreenResumePdfDialog(
    pages: List<Bitmap>,
    initialPageIndex: Int,
    isBlueprint: Boolean,
    onDismiss: () -> Unit
) {
    var currentIndex by remember { mutableIntStateOf(initialPageIndex) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    @Suppress("DEPRECATION")
    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val nextScale = (scale * zoomChange).coerceIn(1f, 4f)
        scale = nextScale
        offset = if (nextScale > 1f) {
            Offset(
                x = (offset.x + panChange.x).coerceIn(-600f * nextScale, 600f * nextScale),
                y = (offset.y + panChange.y).coerceIn(-800f * nextScale, 800f * nextScale)
            )
        } else {
            Offset.Zero
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color(0xFF0E1016),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (isBlueprint) "ATS Resume Blueprint" else "ATS Resume PDF Preview",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Page ${currentIndex + 1} of ${pages.size} · Pinch or double-tap to zoom (${(scale * 100).toInt()}%)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFB6BDCC)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (scale > 1.05f) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        scale = 1f
                                        offset = Offset.Zero
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.ZoomOutMap,
                                        contentDescription = "Reset zoom",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onDismiss)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close preview",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Zoomable White A4 Sheet
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(14.dp)
                        .pointerInput(currentIndex) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (scale > 1.2f) {
                                        scale = 1f
                                        offset = Offset.Zero
                                    } else {
                                        scale = 2.2f
                                    }
                                }
                            )
                        }
                        .transformable(state = transformState),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = pages[currentIndex.coerceIn(0, pages.lastIndex)]
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color.White,
                        shadowElevation = 12.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(595f / 842f)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y
                            }
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Full screen PDF page ${currentIndex + 1}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                // Multi-page switcher bar
                if (pages.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        pages.indices.forEach { idx ->
                            val selected = idx == currentIndex
                            Surface(
                                shape = CircleShape,
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        currentIndex = idx
                                        scale = 1f
                                        offset = Offset.Zero
                                    }
                            ) {
                                Text(
                                    text = "Page ${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
