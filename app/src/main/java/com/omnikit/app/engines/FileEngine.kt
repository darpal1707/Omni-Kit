package com.omnikit.app.engines

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class FileInspection(
    val detectedFormat: String,
    val detectedMime: String,
    val sizeBytes: Long,
    val sha256: String,
    val md5: String,
    val hexPreview: String
)

data class ZipItemInfo(
    val name: String,
    val sizeBytes: Long,
    val compressedBytes: Long,
    val isDirectory: Boolean
)

object FileEngine {

    private data class MagicRule(
        val format: String,
        val mime: String,
        val prefix: IntArray,
        val offset: Int = 0
    )

    private val magicRules = listOf(
        MagicRule("PNG Image", "image/png", intArrayOf(0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)),
        MagicRule("JPEG Image", "image/jpeg", intArrayOf(0xFF, 0xD8, 0xFF)),
        MagicRule("GIF Image", "image/gif", intArrayOf(0x47, 0x49, 0x46, 0x38)),
        MagicRule("WebP Image", "image/webp", intArrayOf(0x57, 0x45, 0x42, 0x50), offset = 8),
        MagicRule("BMP Image", "image/bmp", intArrayOf(0x42, 0x4D)),
        MagicRule("PDF Document", "application/pdf", intArrayOf(0x25, 0x50, 0x44, 0x46, 0x2D)),
        MagicRule("ZIP / APK / Office Archive", "application/zip", intArrayOf(0x50, 0x4B, 0x03, 0x04)),
        MagicRule("GZIP Archive", "application/gzip", intArrayOf(0x1F, 0x8B)),
        MagicRule("7-Zip Archive", "application/x-7z-compressed", intArrayOf(0x37, 0x7A, 0xBC, 0xAF, 0x27, 0x1C)),
        MagicRule("RAR Archive", "application/vnd.rar", intArrayOf(0x52, 0x61, 0x72, 0x21)),
        MagicRule("MP3 Audio (ID3)", "audio/mpeg", intArrayOf(0x49, 0x44, 0x33)),
        MagicRule("FLAC Audio", "audio/flac", intArrayOf(0x66, 0x4C, 0x61, 0x43)),
        MagicRule("OGG Media", "audio/ogg", intArrayOf(0x4F, 0x67, 0x67, 0x53)),
        MagicRule("WAV / AVI RIFF", "audio/wav", intArrayOf(0x52, 0x49, 0x46, 0x46)),
        MagicRule("MP4 / QuickTime Video", "video/mp4", intArrayOf(0x66, 0x74, 0x79, 0x70), offset = 4),
        MagicRule("Matroska / WebM Video", "video/webm", intArrayOf(0x1A, 0x45, 0xDF, 0xA3)),
        MagicRule("SQLite 3 Database", "application/vnd.sqlite3", intArrayOf(0x53, 0x51, 0x4C, 0x69, 0x74, 0x65)),
        MagicRule("ELF Executable", "application/x-elf", intArrayOf(0x7F, 0x45, 0x4C, 0x46)),
        MagicRule("WebAssembly (WASM)", "application/wasm", intArrayOf(0x00, 0x61, 0x73, 0x6D)),
        MagicRule("TrueType Font (TTF)", "font/ttf", intArrayOf(0x00, 0x01, 0x00, 0x00)),
        MagicRule("WOFF2 Font", "font/woff2", intArrayOf(0x77, 0x4F, 0x46, 0x32))
    )

    fun detectMagicBytes(bytes: ByteArray): Pair<String, String> {
        for (rule in magicRules) {
            if (bytes.size >= rule.offset + rule.prefix.size) {
                var ok = true
                for (i in rule.prefix.indices) {
                    if ((bytes[rule.offset + i].toInt() and 0xFF) != rule.prefix[i]) {
                        ok = false; break
                    }
                }
                if (ok) return rule.format to rule.mime
            }
        }
        val sampleLen = minOf(bytes.size, 512)
        if (sampleLen > 0) {
            val printable = (0 until sampleLen).count { idx ->
                val b = bytes[idx].toInt() and 0xFF
                b == 9 || b == 10 || b == 13 || b in 32..126
            }
            if (printable.toDouble() / sampleLen > 0.92) {
                val head = String(bytes, 0, sampleLen).trimStart()
                return when {
                    head.startsWith("<svg") -> "SVG Vector Image" to "image/svg+xml"
                    head.startsWith("<?xml") -> "XML Document" to "application/xml"
                    head.startsWith("{") || head.startsWith("[") -> "JSON Document" to "application/json"
                    head.startsWith("<!DOCTYPE html", true) || head.startsWith("<html", true) -> "HTML Document" to "text/html"
                    else -> "Plain Text / UTF-8" to "text/plain"
                }
            }
        }
        return "Binary / Unknown" to "application/octet-stream"
    }

    fun formatHexDump(bytes: ByteArray, maxBytes: Int = 512): String {
        val len = minOf(bytes.size, maxBytes)
        return buildString {
            var offset = 0
            while (offset < len) {
                append("%04X  ".format(offset))
                val ascii = StringBuilder()
                for (i in 0 until 16) {
                    if (offset + i < len) {
                        val b = bytes[offset + i].toInt() and 0xFF
                        append("%02X ".format(b))
                        ascii.append(if (b in 32..126) b.toChar() else '.')
                    } else {
                        append("   ")
                    }
                    if (i == 7) append(' ')
                }
                append(" |").append(ascii).append("|\n")
                offset += 16
            }
        }.trimEnd()
    }

    fun inspectBytes(bytes: ByteArray): FileInspection {
        val (fmt, mime) = detectMagicBytes(bytes)
        return FileInspection(
            detectedFormat = fmt,
            detectedMime = mime,
            sizeBytes = bytes.size.toLong(),
            sha256 = DevEngine.digestHex(bytes, "SHA-256"),
            md5 = DevEngine.digestHex(bytes, "MD5"),
            hexPreview = formatHexDump(bytes, 384)
        )
    }

    fun createZip(entries: List<Pair<String, ByteArray>>): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            val used = mutableSetOf<String>()
            for ((rawName, data) in entries) {
                var name = rawName.ifBlank { "file.bin" }
                var counter = 1
                while (!used.add(name)) {
                    name = "${counter++}_$rawName"
                }
                zos.putNextEntry(ZipEntry(name))
                zos.write(data)
                zos.closeEntry()
            }
        }
        return baos.toByteArray()
    }

    fun listZipEntries(zipBytes: ByteArray): Result<List<ZipItemInfo>> = runCatching {
        val out = mutableListOf<ZipItemInfo>()
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val buf = ByteArrayOutputStream()
                if (!entry.isDirectory) {
                    zis.copyTo(buf)
                }
                out += ZipItemInfo(
                    name = entry.name,
                    sizeBytes = if (entry.size >= 0) entry.size else buf.size().toLong(),
                    compressedBytes = entry.compressedSize.coerceAtLeast(0L),
                    isDirectory = entry.isDirectory
                )
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        out
    }

    fun extractZipEntry(zipBytes: ByteArray, entryName: String): Result<ByteArray> = runCatching {
        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name == entryName) {
                    return@runCatching zis.readBytes()
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        throw NoSuchElementException("Entry '$entryName' not found in ZIP")
    }

    fun estimateTransferSeconds(sizeBytes: Long, mbps: Double): Double {
        if (mbps <= 0.0) return 0.0
        val bits = sizeBytes * 8.0
        return bits / (mbps * 1_000_000.0)
    }
}
