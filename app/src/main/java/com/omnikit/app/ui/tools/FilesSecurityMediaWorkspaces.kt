package com.omnikit.app.ui.tools

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.omnikit.app.engines.DevEngine
import com.omnikit.app.engines.FileEngine
import com.omnikit.app.engines.FileInspection
import com.omnikit.app.engines.ImageEngine
import com.omnikit.app.engines.MediaEngine
import com.omnikit.app.engines.MediaInfo
import com.omnikit.app.engines.SecurityEngine
import com.omnikit.app.engines.ZipItemInfo
import com.omnikit.app.model.DroppedPayload
import com.omnikit.app.model.ToolDefinition
import com.omnikit.app.ui.components.CopyShareRow
import com.omnikit.app.ui.components.ElasticButton
import com.omnikit.app.ui.components.ElasticPill
import com.omnikit.app.ui.components.MetricPill
import com.omnikit.app.util.FileExportHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import kotlin.math.sin

// ==================== FILES WORKSPACE ====================
@Composable
fun FilesToolWorkspace(
    tool: ToolDefinition,
    droppedPayload: DroppedPayload?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(tool.mode) }
    var fileUri by remember { mutableStateOf(droppedPayload?.uriString?.let { Uri.parse(it) }) }
    var multiUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var inspection by remember { mutableStateOf<FileInspection?>(null) }
    var zipEntries by remember { mutableStateOf<List<ZipItemInfo>>(emptyList()) }
    var rawZipBytes by remember { mutableStateOf<ByteArray?>(null) }
    var expectedHash by remember { mutableStateOf("") }
    var fileSizeMb by remember { mutableStateOf("500") }
    var speedMbps by remember { mutableStateOf("100") }

    val singlePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) fileUri = uri
    }
    val multiPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) multiUris = uris
    }

    LaunchedEffect(fileUri) {
        val u = fileUri ?: return@LaunchedEffect
        withContext(Dispatchers.IO) {
            val bytes = context.contentResolver.openInputStream(u)?.use { it.readBytes() } ?: return@withContext
            inspection = FileEngine.inspectBytes(bytes)
            if (inspection?.detectedMime == "application/zip") {
                rawZipBytes = bytes
                FileEngine.listZipEntries(bytes).onSuccess { zipEntries = it }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(
                    listOf(
                        "inspector" to "File Inspector",
                        "zip_create" to "ZIP Creator",
                        "zip_extract" to "ZIP Extractor",
                        "checksum" to "Checksum Verify",
                        "size_calc" to "Transfer Calc"
                    )
                ) { (id, lbl) ->
                    ElasticPill(lbl, selected = mode == id, onClick = { mode = id })
                }
            }
        }

        when (mode) {
            "zip_create" -> {
                item {
                    ElasticButton(
                        text = "Pick Files to Bundle (${multiUris.size} selected)",
                        icon = Icons.Rounded.FolderOpen,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { multiPicker.launch("*/*") }
                    )
                    Spacer(Modifier.height(10.dp))
                    ElasticButton(
                        text = "Create & Share ZIP Archive",
                        icon = Icons.Rounded.Share,
                        enabled = multiUris.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            scope.launch {
                                val entries = withContext(Dispatchers.IO) {
                                    multiUris.mapNotNull { u ->
                                        val (name, _, _) = FileExportHelper.queryFileMeta(context, u)
                                        val bytes = context.contentResolver.openInputStream(u)?.use { it.readBytes() } ?: return@mapNotNull null
                                        name to bytes
                                    }
                                }
                                val zip = FileEngine.createZip(entries)
                                val file = FileExportHelper.exportFile(context, "omnikit_archive.zip", zip)
                                FileExportHelper.shareFile(context, file, "application/zip")
                            }
                        }
                    )
                }
            }

            "size_calc" -> {
                val bytes = ((fileSizeMb.toDoubleOrNull() ?: 0.0) * 1_000_000.0).toLong()
                val sec = FileEngine.estimateTransferSeconds(bytes, speedMbps.toDoubleOrNull() ?: 1.0)
                item {
                    OutlinedTextField(fileSizeMb, { fileSizeMb = it }, label = { Text("File Size (MB)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(speedMbps, { speedMbps = it }, label = { Text("Connection Speed (Mbps)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricPill("Transfer Time", "%.1f sec".format(sec), Modifier.weight(1f))
                        MetricPill("In GiB", "%.3f GiB".format(bytes / 1073741824.0), Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                    }
                }
            }

            else -> {
                item {
                    ElasticButton(
                        text = if (mode == "zip_extract") "Pick ZIP Archive" else "Pick Any File to Inspect",
                        icon = Icons.Rounded.FolderOpen,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { singlePicker.launch(if (mode == "zip_extract") "application/zip" else "*/*") }
                    )
                }

                if (mode == "checksum") {
                    item {
                        OutlinedTextField(expectedHash, { expectedHash = it }, label = { Text("Paste Expected SHA-256 or MD5") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    }
                }

                inspection?.let { info ->
                    item {
                        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Detected: ${info.detectedFormat}", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                                Text("MIME: ${info.detectedMime} · Size: ${FileExportHelper.formatBytes(info.sizeBytes)}", style = MaterialTheme.typography.bodySmall)
                                Text("SHA-256:\n${info.sha256}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace))
                                Text("MD5:\n${info.md5}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace))
                                if (expectedHash.isNotBlank()) {
                                    val clean = expectedHash.trim().lowercase()
                                    val matches = clean == info.sha256 || clean == info.md5
                                    Text(
                                        if (matches) "CHECKSUM MATCHED" else "CHECKSUM MISMATCH",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (matches) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }

                    if (zipEntries.isNotEmpty()) {
                        item { Text("ZIP Contents (${zipEntries.size} entries)", style = MaterialTheme.typography.titleMedium) }
                        items(zipEntries) { entry ->
                            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(Modifier.weight(1f)) {
                                        Text(entry.name, style = MaterialTheme.typography.titleSmall)
                                        Text(FileExportHelper.formatBytes(entry.sizeBytes), style = MaterialTheme.typography.labelSmall)
                                    }
                                    if (!entry.isDirectory) {
                                        ElasticPill("Extract", selected = false, onClick = {
                                            rawZipBytes?.let { zb ->
                                                FileEngine.extractZipEntry(zb, entry.name).onSuccess { data ->
                                                    val outFile = FileExportHelper.exportFile(context, entry.name.substringAfterLast('/'), data)
                                                    FileExportHelper.shareFile(context, outFile, "*/*")
                                                }
                                            }
                                        })
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Hex & ASCII Dump (First 384 bytes)", style = MaterialTheme.typography.titleSmall)
                                Text(info.hexPreview, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace))
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==================== SECURITY WORKSPACE ====================
@Composable
fun SecurityToolWorkspace(
    tool: ToolDefinition,
    droppedPayload: DroppedPayload?
) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf(tool.mode) }

    var pwLen by remember { mutableIntStateOf(20) }
    var useUpper by remember { mutableStateOf(true) }
    var useDigits by remember { mutableStateOf(true) }
    var useSymbols by remember { mutableStateOf(true) }
    var password by remember { mutableStateOf(SecurityEngine.generatePassword(20)) }

    var aesText by remember { mutableStateOf(droppedPayload?.textContent ?: "Top-secret local note encrypted with AES-256-GCM") }
    var aesKey by remember { mutableStateOf("my-strong-passphrase") }
    var aesOut by remember { mutableStateOf("") }

    var totpSecret by remember { mutableStateOf("JBSWY3DPEHPK3PXP") }
    var nowSec by remember { mutableLongStateOf(System.currentTimeMillis() / 1000L) }
    LaunchedEffect(mode) {
        while (mode == "totp") {
            nowSec = System.currentTimeMillis() / 1000L
            delay(1000)
        }
    }

    var piiText by remember { mutableStateOf("Contact jane.doe@company.com or 415-555-0199 from 10.0.0.42 using sk_live_abc123456789xyz") }
    var apiKeys by remember { mutableStateOf((1..4).map { SecurityEngine.generateApiKey() }) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(
                    listOf(
                        "password" to "Password",
                        "strength" to "Strength Audit",
                        "aes" to "AES-256-GCM",
                        "totp" to "TOTP 2FA",
                        "hmac" to "HMAC Sign",
                        "sri" to "SRI Hash",
                        "apikey" to "API Keys",
                        "redact" to "PII Redactor"
                    )
                ) { (id, lbl) ->
                    ElasticPill(lbl, selected = mode == id, onClick = { mode = id })
                }
            }
        }

        when (mode) {
            "password", "strength" -> {
                val audit = SecurityEngine.auditPassword(password)
                item {
                    val animScore by androidx.compose.animation.core.animateFloatAsState(
                        targetValue = audit.score01,
                        animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.78f, stiffness = 320f),
                        label = "pwScoreAnim"
                    )
                    val meterColor by androidx.compose.animation.animateColorAsState(
                        targetValue = when {
                            audit.score01 < 0.35f -> androidx.compose.ui.graphics.Color(0xFFE53935)
                            audit.score01 < 0.65f -> androidx.compose.ui.graphics.Color(0xFFFB8C00)
                            audit.score01 < 0.85f -> androidx.compose.ui.graphics.Color(0xFF00897B)
                            else -> androidx.compose.ui.graphics.Color(0xFF2E7D32)
                        },
                        animationSpec = androidx.compose.animation.core.tween(260),
                        label = "pwMeterColor"
                    )
                    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                label = { Text("Password / Passphrase") },
                                modifier = Modifier.fillMaxWidth(),
                                textStyle = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace)
                            )
                            LinearProgressIndicator(
                                progress = { animScore },
                                color = meterColor,
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                            )
                            com.omnikit.app.ui.components.RollingTickerText(
                                text = "${audit.label} · %.1f bits entropy · Crack time: ${audit.crackEstimate}".format(audit.entropyBits),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            CopyShareRow(onCopy = { FileExportHelper.copyToClipboard(context, "Password", password) })
                        }
                    }
                }
                item {
                    Text("Length: $pwLen", style = MaterialTheme.typography.labelMedium)
                    Slider(pwLen.toFloat(), { pwLen = it.roundToInt() }, valueRange = 8f..64f)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ElasticPill("A-Z", useUpper, { useUpper = !useUpper })
                        ElasticPill("0-9", useDigits, { useDigits = !useDigits })
                        ElasticPill("!@#", useSymbols, { useSymbols = !useSymbols })
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ElasticButton("Generate Password", icon = Icons.Rounded.Refresh, modifier = Modifier.weight(1f), onClick = {
                            password = SecurityEngine.generatePassword(pwLen, useUpper, true, useDigits, useSymbols)
                        })
                        ElasticButton("Passphrase", tonal = true, modifier = Modifier.weight(1f), onClick = {
                            password = SecurityEngine.generatePassphrase(5)
                        })
                    }
                }
            }

            "aes" -> {
                item {
                    OutlinedTextField(aesText, { aesText = it }, label = { Text("Plaintext or OKAES1 Ciphertext") }, modifier = Modifier.fillMaxWidth().height(120.dp))
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(aesKey, { aesKey = it }, label = { Text("Secret Passphrase") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ElasticButton("Encrypt AES-256", modifier = Modifier.weight(1f), onClick = {
                            aesOut = SecurityEngine.encryptAesGcm(aesText, aesKey).fold({ it }, { "Error: ${it.message}" })
                        })
                        ElasticButton("Decrypt", tonal = true, modifier = Modifier.weight(1f), onClick = {
                            aesOut = SecurityEngine.decryptAesGcm(aesText, aesKey).fold({ it }, { "Decrypt failed: check passphrase" })
                        })
                    }
                }
                if (aesOut.isNotEmpty()) {
                    item {
                        Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(aesOut, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                                CopyShareRow(onCopy = { FileExportHelper.copyToClipboard(context, "AES Result", aesOut) })
                            }
                        }
                    }
                }
            }

            "totp" -> {
                val res = SecurityEngine.generateTotp(totpSecret, nowSec)
                item {
                    OutlinedTextField(totpSecret, { totpSecret = it }, label = { Text("Base32 TOTP Secret") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(Modifier.height(12.dp))
                    Surface(shape = RoundedCornerShape(26.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            res.onSuccess { t ->
                                val urgent = t.secondsRemaining <= 5
                                val animProgress by androidx.compose.animation.core.animateFloatAsState(
                                    targetValue = t.secondsRemaining / 30f,
                                    animationSpec = androidx.compose.animation.core.tween(900),
                                    label = "totpProgress"
                                )
                                val codeColor by androidx.compose.animation.animateColorAsState(
                                    targetValue = if (urgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                    animationSpec = androidx.compose.animation.core.tween(240),
                                    label = "totpUrgentColor"
                                )
                                val pulseScale by androidx.compose.animation.core.animateFloatAsState(
                                    targetValue = if (urgent && t.secondsRemaining % 2 == 1) 1.045f else 1f,
                                    animationSpec = androidx.compose.animation.core.spring(
                                        dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                                        stiffness = 380f
                                    ),
                                    label = "totpUrgentScale"
                                )
                                com.omnikit.app.ui.components.RollingTickerText(
                                    text = "${t.code.take(3)} ${t.code.drop(3)}",
                                    style = MaterialTheme.typography.displayLarge.copy(fontFamily = FontFamily.Monospace),
                                    color = codeColor,
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = pulseScale
                                        scaleY = pulseScale
                                    }
                                )
                                LinearProgressIndicator(
                                    progress = { animProgress },
                                    color = codeColor,
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                                )
                                com.omnikit.app.ui.components.RollingTickerText(
                                    text = "Refreshes in ${t.secondsRemaining}s",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (urgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer,
                                    rollUp = false
                                )
                                CopyShareRow(onCopy = { FileExportHelper.copyToClipboard(context, "TOTP Code", t.code) })
                            }.onFailure { Text(it.message ?: "Invalid Base32 secret", color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }

            "hmac" -> {
                item {
                    OutlinedTextField(aesText, { aesText = it }, label = { Text("Payload") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(aesKey, { aesKey = it }, label = { Text("HMAC Secret Key") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    val sig = DevEngine.hmacHex(aesText.toByteArray(), aesKey, "HmacSHA256")
                    Spacer(Modifier.height(10.dp))
                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("HMAC-SHA256", style = MaterialTheme.typography.labelLarge)
                            Text(sig, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                            CopyShareRow(onCopy = { FileExportHelper.copyToClipboard(context, "HMAC", sig) })
                        }
                    }
                }
            }

            "sri" -> {
                val hashes = SecurityEngine.sriHashes(aesText)
                item {
                    OutlinedTextField(aesText, { aesText = it }, label = { Text("Script / CSS Content") }, modifier = Modifier.fillMaxWidth().height(110.dp))
                    Spacer(Modifier.height(10.dp))
                    hashes.forEach { (alg, h) ->
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.padding(vertical = 4.dp)) {
                            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(alg.uppercase(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Text(h, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                            }
                        }
                    }
                }
            }

            "apikey" -> {
                item {
                    ElasticButton("Generate Fresh API Keys", icon = Icons.Rounded.Refresh, modifier = Modifier.fillMaxWidth(), onClick = {
                        apiKeys = (1..4).map { SecurityEngine.generateApiKey() }
                    })
                    Spacer(Modifier.height(10.dp))
                    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            apiKeys.forEach { k -> Text(k, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)) }
                            CopyShareRow(onCopy = { FileExportHelper.copyToClipboard(context, "API Keys", apiKeys.joinToString("\n")) })
                        }
                    }
                }
            }

            "redact" -> {
                val redacted = SecurityEngine.redactPii(piiText)
                item {
                    OutlinedTextField(piiText, { piiText = it }, label = { Text("Text with Sensitive PII / Keys") }, modifier = Modifier.fillMaxWidth().height(120.dp))
                    Spacer(Modifier.height(10.dp))
                    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Redacted Output", style = MaterialTheme.typography.titleMedium)
                            Text(redacted, style = MaterialTheme.typography.bodyMedium)
                            CopyShareRow(onCopy = { FileExportHelper.copyToClipboard(context, "Redacted Text", redacted) })
                        }
                    }
                }
            }
        }
    }
}

// ==================== MEDIA WORKSPACE ====================
@Composable
fun MediaToolWorkspace(
    tool: ToolDefinition,
    droppedPayload: DroppedPayload?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(tool.mode) }
    var mediaUri by remember { mutableStateOf(droppedPayload?.uriString?.let { Uri.parse(it) }) }
    var mediaInfo by remember { mutableStateOf<MediaInfo?>(null) }
    var frameBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var seekFraction by remember { mutableFloatStateOf(0.25f) }

    // Tone synthesizer state
    var freqHz by remember { mutableDoubleStateOf(440.0) }
    var waveform by remember { mutableStateOf("Sine") }

    // BPM Tapper state
    val tapTimes = remember { mutableStateListOf<Long>() }
    var bpm by remember { mutableIntStateOf(120) }

    // Subtitles state
    var subtitleText by remember { mutableStateOf("1\n00:00:01,500 --> 00:00:04,200\nWelcome to OmniKit for Android!\n\n2\n00:00:04,800 --> 00:00:08,000\n100% local media & subtitle tools.") }
    var shiftMs by remember { mutableStateOf("500") }

    // Bitrate calc
    var durSec by remember { mutableStateOf("300") }
    var videoKbps by remember { mutableStateOf("5000") }
    var audioKbps by remember { mutableStateOf("192") }

    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) mediaUri = uri
    }

    LaunchedEffect(mediaUri) {
        val u = mediaUri ?: return@LaunchedEffect
        withContext(Dispatchers.IO) {
            MediaEngine.inspectMedia(context, u).onSuccess { info ->
                mediaInfo = info
                if (info.width > 0) {
                    val ts = (info.durationMs * 1000L * seekFraction).toLong()
                    MediaEngine.extractVideoFrame(context, u, ts).onSuccess { frameBitmap = it }
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(
                    listOf(
                        "audio_inspect" to "Audio Inspector",
                        "video_frames" to "Video Frames",
                        "tone" to "Tone Synth",
                        "bpm" to "BPM / Metronome",
                        "subtitles" to "SRT ⇄ VTT",
                        "bitrate" to "Bitrate Calc"
                    )
                ) { (id, lbl) ->
                    ElasticPill(lbl, selected = mode == id, onClick = { mode = id })
                }
            }
        }

        when (mode) {
            "audio_inspect", "video_frames" -> {
                item {
                    ElasticButton(
                        text = if (mode == "video_frames") "Pick Video File" else "Pick Audio / Video File",
                        icon = Icons.Rounded.FolderOpen,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { mediaPicker.launch(if (mode == "video_frames") "video/*" else "*/*") }
                    )
                }
                mediaInfo?.let { info ->
                    item {
                        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(info.title.ifEmpty { info.mimeType }, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                Text("Duration: %.2f s · Bitrate: %d kbps".format(info.durationMs / 1000.0, info.bitrateBps / 1000), style = MaterialTheme.typography.bodySmall)
                                if (info.sampleRateHz > 0) Text("Sample Rate: ${info.sampleRateHz} Hz", style = MaterialTheme.typography.bodySmall)
                                if (info.width > 0) Text("Resolution: ${info.width}×${info.height}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    if (info.width > 0) {
                        item {
                            Text("Frame Position: %.1f s".format((info.durationMs / 1000.0) * seekFraction), style = MaterialTheme.typography.labelMedium)
                            Slider(seekFraction, { seekFraction = it }, valueRange = 0f..1f)
                            ElasticButton("Grab Frame at Timestamp", modifier = Modifier.fillMaxWidth(), onClick = {
                                scope.launch {
                                    mediaUri?.let { u ->
                                        val ts = (info.durationMs * 1000L * seekFraction).toLong()
                                        withContext(Dispatchers.IO) { MediaEngine.extractVideoFrame(context, u, ts) }
                                            .onSuccess { frameBitmap = it }
                                            .onFailure { Toast.makeText(context, it.message, Toast.LENGTH_SHORT).show() }
                                    }
                                }
                            })
                        }
                    }
                    frameBitmap?.let { bmp ->
                        item {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Extracted Video Frame",
                                modifier = Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(20.dp)),
                                contentScale = ContentScale.Fit
                            )
                            Spacer(Modifier.height(8.dp))
                            ElasticButton("Share Frame as PNG", icon = Icons.Rounded.Share, modifier = Modifier.fillMaxWidth(), onClick = {
                                val (bytes, mime) = ImageEngine.compressBitmap(bmp, "PNG", 100)
                                val f = FileExportHelper.exportFile(context, "omnikit_frame.png", bytes)
                                FileExportHelper.shareFile(context, f, mime)
                            })
                        }
                    }
                }
            }

            "tone" -> {
                item {
                    val primary = MaterialTheme.colorScheme.primary
                    Surface(shape = RoundedCornerShape(26.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("${freqHz.roundToInt()} Hz · $waveform Wave", style = MaterialTheme.typography.headlineSmall, color = primary)
                            Canvas(Modifier.fillMaxWidth().height(110.dp)) {
                                val cy = size.height / 2f
                                val amp = size.height * 0.38f
                                val cycles = 4.0
                                var prev = Offset(0f, cy)
                                for (x in 1..size.width.toInt() step 4) {
                                    val phase = ((x / size.width) * cycles) % 1.0
                                    val yv = when (waveform) {
                                        "Square" -> if (phase < 0.5) -1.0 else 1.0
                                        "Triangle" -> 4.0 * kotlin.math.abs(phase - 0.5) - 1.0
                                        "Sawtooth" -> 2.0 * phase - 1.0
                                        else -> -sin(2.0 * Math.PI * phase)
                                    }
                                    val next = Offset(x.toFloat(), cy + (yv * amp).toFloat())
                                    drawLine(primary, prev, next, strokeWidth = 5f)
                                    prev = next
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Sine", "Square", "Triangle", "Sawtooth").forEach { w ->
                                    ElasticPill(w, selected = waveform == w, onClick = { waveform = w })
                                }
                            }
                            Slider(freqHz.toFloat(), { freqHz = it.toDouble() }, valueRange = 110f..1760f)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ElasticPill("A4 440Hz", selected = false, onClick = { freqHz = 440.0 })
                                ElasticPill("C5 523Hz", selected = false, onClick = { freqHz = 523.25 })
                                ElasticPill("1 kHz Test", selected = false, onClick = { freqHz = 1000.0 })
                            }
                            ElasticButton("Play Tone Burst", icon = Icons.Rounded.PlayArrow, modifier = Modifier.fillMaxWidth(), onClick = {
                                scope.launch(Dispatchers.Default) { MediaEngine.playToneBurst(freqHz, waveform, 750) }
                            })
                        }
                    }
                }
            }

            "bpm" -> {
                item {
                    Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Text("$bpm BPM", style = MaterialTheme.typography.displayLarge, color = MaterialTheme.colorScheme.primary)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                ElasticButton("TAP TEMPO", onClick = {
                                    val now = System.currentTimeMillis()
                                    if (tapTimes.isNotEmpty() && now - tapTimes.last() > 2500) tapTimes.clear()
                                    tapTimes.add(now)
                                    if (tapTimes.size > 8) tapTimes.removeAt(0)
                                    if (tapTimes.size >= 2) {
                                        val avgDelta = (tapTimes.last() - tapTimes.first()).toDouble() / (tapTimes.size - 1)
                                        if (avgDelta > 0) bpm = (60_000.0 / avgDelta).roundToInt().coerceIn(30, 300)
                                    }
                                    scope.launch(Dispatchers.Default) { MediaEngine.playToneBurst(880.0, "Sine", 60, 0.4f) }
                                })
                                ElasticButton("Click", tonal = true, onClick = {
                                    scope.launch(Dispatchers.Default) { MediaEngine.playToneBurst(1000.0, "Sine", 65, 0.5f) }
                                })
                            }
                        }
                    }
                }
            }

            "subtitles" -> {
                item {
                    OutlinedTextField(subtitleText, { subtitleText = it }, label = { Text("SRT / WebVTT Content") }, modifier = Modifier.fillMaxWidth().height(160.dp), textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(shiftMs, { shiftMs = it }, label = { Text("Time Shift (milliseconds, e.g. 500 or -500)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ElasticButton("SRT → VTT", modifier = Modifier.weight(1f), onClick = { subtitleText = MediaEngine.srtToVtt(subtitleText) })
                        ElasticButton("VTT → SRT", tonal = true, modifier = Modifier.weight(1f), onClick = { subtitleText = MediaEngine.vttToSrt(subtitleText) })
                        ElasticButton("Shift Time", tonal = true, modifier = Modifier.weight(1f), onClick = {
                            subtitleText = MediaEngine.shiftSubtitleTimestamps(subtitleText, shiftMs.toLongOrNull() ?: 0L)
                        })
                    }
                    Spacer(Modifier.height(8.dp))
                    CopyShareRow(onCopy = { FileExportHelper.copyToClipboard(context, "Subtitles", subtitleText) })
                }
            }

            "bitrate" -> {
                val est = MediaEngine.estimateMediaSizeBytes(
                    durSec.toDoubleOrNull() ?: 0.0,
                    videoKbps.toDoubleOrNull() ?: 0.0,
                    audioKbps.toDoubleOrNull() ?: 0.0
                )
                item {
                    OutlinedTextField(durSec, { durSec = it }, label = { Text("Duration (seconds)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(videoKbps, { videoKbps = it }, label = { Text("Video kbps") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(audioKbps, { audioKbps = it }, label = { Text("Audio kbps") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Spacer(Modifier.height(12.dp))
                    MetricPill("Estimated Media File Size", FileExportHelper.formatBytes(est), Modifier.fillMaxWidth())
                }
            }
        }
    }
}
