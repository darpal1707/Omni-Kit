package com.omnikit.app.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.omnikit.app.ui.theme.CatBusinessColor
import com.omnikit.app.ui.theme.CatCareerColor
import com.omnikit.app.ui.theme.CatDataColor
import com.omnikit.app.ui.theme.CatDesignColor
import com.omnikit.app.ui.theme.CatDevColor
import com.omnikit.app.ui.theme.CatFilesColor
import com.omnikit.app.ui.theme.CatImagesColor
import com.omnikit.app.ui.theme.CatMediaColor
import com.omnikit.app.ui.theme.CatPdfColor
import com.omnikit.app.ui.theme.CatSecurityColor
import com.omnikit.app.ui.theme.CatSocialColor
import com.omnikit.app.ui.theme.CatTextColor
import com.omnikit.app.ui.theme.CatUtilitiesColor

enum class ToolCategory(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color
) {
    IMAGES("images", "Images", "Edit, convert, compress & transform photos locally", Icons.Rounded.Image, CatImagesColor),
    PDF("pdf", "PDF", "Merge, split, sign, compress & organize PDFs privately", Icons.Rounded.PictureAsPdf, CatPdfColor),
    DATA("data", "Data", "Explore, clean, chart & convert CSV, JSON, YAML & XML", Icons.Rounded.TableChart, CatDataColor),
    DEVELOPER("developer", "Developer", "Regex, diff, JWT, encoders, formatters & network tools", Icons.Rounded.Code, CatDevColor),
    TEXT("text", "Text", "Markdown, LaTeX, cleaners, counters & text extractors", Icons.Rounded.TextFields, CatTextColor),
    DESIGN("design", "Design", "Colors, gradients, palettes, shadows, WCAG & CSS", Icons.Rounded.Palette, CatDesignColor),
    CAREER("career", "Career", "Build ATS-friendly resumes exported straight to PDF", Icons.Rounded.WorkOutline, CatCareerColor),
    FILES("files", "Files", "Inspect magic bytes, hex viewer, ZIP archive & checksums", Icons.Rounded.FolderZip, CatFilesColor),
    UTILITIES("utilities", "Utilities", "Scientific calculator, unit converters, QR codes & timers", Icons.Rounded.Build, CatUtilitiesColor),
    BUSINESS("business", "Business", "Invoices, receipts, expenses, margins & finance tools", Icons.Rounded.BusinessCenter, CatBusinessColor),
    SOCIAL("social", "Social", "Social image presets, character limits & caption tools", Icons.Rounded.Share, CatSocialColor),
    SECURITY("security", "Security", "Passwords, passphrases, AES-256 encryption & PII redaction", Icons.Rounded.Lock, CatSecurityColor),
    MEDIA("media", "Media", "Audio waveform, video frame extractor, tone gen & SRT", Icons.Rounded.MusicNote, CatMediaColor)
}

enum class ToolWorkspace {
    IMAGE,
    PDF,
    DATA,
    DEVELOPER,
    TEXT,
    DESIGN,
    CAREER,
    FILES,
    UTILITIES,
    BUSINESS,
    SOCIAL,
    SECURITY,
    MEDIA
}

data class ToolDefinition(
    val id: String,
    val name: String,
    val description: String,
    val category: ToolCategory,
    val workspace: ToolWorkspace,
    val mode: String,
    val keywords: List<String> = emptyList(),
    val featured: Boolean = false,
    val topRank: Int? = null,
    val quickAction: Boolean = false,
    val commonTask: Boolean = false
)

data class RecentFileEntry(
    val uriString: String,
    val name: String,
    val mimeType: String,
    val sizeBytes: Long,
    val timestampMs: Long,
    val lastToolId: String? = null
)

data class DroppedPayload(
    val uriString: String? = null,
    val fileName: String = "",
    val mimeType: String = "",
    val sizeBytes: Long = 0L,
    val textContent: String? = null,
    val detectedLabel: String = "Unknown"
)
