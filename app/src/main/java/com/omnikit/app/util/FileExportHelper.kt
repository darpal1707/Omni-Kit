package com.omnikit.app.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File

object FileExportHelper {

    fun copyToClipboard(context: Context, label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
    }

    fun readClipboardText(context: Context): String? {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = cm.primaryClip ?: return null
        if (clip.itemCount == 0) return null
        return clip.getItemAt(0).coerceToText(context)?.toString()
    }

    fun exportFile(context: Context, fileName: String, bytes: ByteArray): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = sanitizeFileName(fileName)
        val out = File(dir, safeName)
        out.writeBytes(bytes)
        return out
    }

    fun sanitizeFileName(fileName: String, fallback: String = "export"): String {
        val cleaned = fileName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .substringAfterLast(':')
            .replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_")
            .trim()
            .trimStart('.')
        return cleaned.ifBlank { fallback }
    }

    /**
     * Builds `[originalname]_[suffix].[extension]`, preserving the original filename stem.
     */
    fun buildSuffixedFileName(
        originalName: String?,
        suffix: String,
        extension: String,
        fallbackBase: String = "document"
    ): String {
        val ext = extension.trimStart('.').ifBlank { "pdf" }
        val raw = originalName
            ?.substringAfterLast('/')
            ?.substringAfterLast('\\')
            ?.substringAfterLast(':')
            ?.trim()
            .orEmpty()
        val stem = if (raw.isBlank()) {
            fallbackBase
        } else {
            val dotIdx = raw.lastIndexOf('.')
            val withoutExt = if (dotIdx > 0) raw.substring(0, dotIdx) else raw
            sanitizeFileName(withoutExt, fallbackBase)
        }
        return "${stem}_${suffix}.$ext"
    }

    /**
     * Normalizes a user-edited PDF filename, preserving readable names and ensuring a single `.pdf` extension.
     */
    fun ensurePdfFileName(userInput: String, fallbackBase: String = "images_to_pdf"): String {
        val trimmed = userInput.trim()
        if (trimmed.isBlank()) return "${sanitizeFileName(fallbackBase, "document")}.pdf"
        val withoutPdf = if (trimmed.endsWith(".pdf", ignoreCase = true)) {
            trimmed.dropLast(4)
        } else {
            trimmed
        }
        val safeStem = sanitizeFileName(withoutPdf, fallbackBase)
        return "$safeStem.pdf"
    }

    fun resolveDisplayName(context: Context, uri: Uri): String? {
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIdx >= 0) {
                        val value = cursor.getString(nameIdx)?.trim()
                        if (!value.isNullOrBlank()) return value
                    }
                }
            }
        }
        return uri.lastPathSegment
            ?.substringAfterLast('/')
            ?.substringAfterLast(':')
            ?.trim()
            ?.takeIf { it.isNotBlank() }
    }

    fun shareFile(context: Context, file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share ${file.name}"))
    }

    fun shareText(context: Context, text: String, title: String = "Share from OmniKit") {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    fun queryFileMeta(context: Context, uri: Uri): Triple<String, String, Long> {
        var name = "file"
        var size = 0L
        val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
            }
        }
        return Triple(name, mime, size)
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return "%.1f KB".format(kb)
        val mb = kb / 1024.0
        if (mb < 1024) return "%.2f MB".format(mb)
        val gb = mb / 1024.0
        return "%.2f GB".format(gb)
    }
}
