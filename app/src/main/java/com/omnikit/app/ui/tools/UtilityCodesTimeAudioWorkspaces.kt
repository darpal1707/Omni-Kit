package com.omnikit.app.ui.tools

import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.omnikit.app.engines.DesignEngine
import com.omnikit.app.engines.ImageEngine
import com.omnikit.app.engines.UtilityEngine
import com.omnikit.app.engines.UtilityExtendedEngine
import com.omnikit.app.model.ToolDefinition
import com.omnikit.app.ui.components.CopyShareRow
import com.omnikit.app.ui.components.ElasticButton
import com.omnikit.app.ui.components.ElasticPill
import com.omnikit.app.ui.components.MetricPill
import com.omnikit.app.ui.components.RollingTickerText
import com.omnikit.app.ui.components.TapPillGlideSegmentBar
import com.omnikit.app.util.FileExportHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.SecureRandom
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

internal val UTILITY_CODES_TIME_AUDIO_MODES = setOf(
    "timestamp", "unix_timestamp", "time_calc", "timezone", "world_clock",
    "week_number", "iso8601", "relative_time", "date_countdown", "duration_calc",
    "working_days", "add_days", "age_calc", "stopwatch", "countdown_timer",
    "wifi_qr", "vcard_qr", "qr_scanner", "barcode", "ean13", "upca",
    "random_number", "random_color", "random_name", "random_picker", "dice_coin",
    "util_number_base", "roman", "number_words", "cheque_words",
    "util_tone", "noise_gen", "util_metronome"
)

@Composable
fun UtilityCodesTimeAudioWorkspace(tool: ToolDefinition) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val mode = tool.mode
    val rng = remember { SecureRandom() }

    // Live ticking clock for timestamp / world clock / countdown
    var nowEpochSec by remember { mutableLongStateOf(Instant.now().epochSecond) }
    LaunchedEffect(mode) {
        if (mode in setOf("timestamp", "unix_timestamp", "world_clock", "date_countdown", "relative_time")) {
            while (true) {
                nowEpochSec = Instant.now().epochSecond
                delay(1000)
            }
        }
    }

    // Time & date state
    var epochInput by remember(tool.id) { mutableStateOf(Instant.now().epochSecond.toString()) }
    var dateA by remember(tool.id) { mutableStateOf(LocalDate.now().toString()) }
    var dateB by remember(tool.id) { mutableStateOf(LocalDate.now().plusDays(30).toString()) }
    var holidaysInput by remember(tool.id) { mutableStateOf("") }
    var daysDelta by remember(tool.id) { mutableStateOf("90") }
    var birthDate by remember(tool.id) { mutableStateOf("1998-06-15") }
    var localDtInput by remember(tool.id) {
        mutableStateOf(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").format(LocalDateTime.now()))
    }
    var fromZone by remember(tool.id) { mutableStateOf("America/New_York") }
    var toZone by remember(tool.id) { mutableStateOf("Asia/Kolkata") }
    var h1 by remember(tool.id) { mutableStateOf("1") }; var m1 by remember(tool.id) { mutableStateOf("45") }; var s1 by remember(tool.id) { mutableStateOf("30") }
    var h2 by remember(tool.id) { mutableStateOf("0") }; var m2 by remember(tool.id) { mutableStateOf("50") }; var s2 by remember(tool.id) { mutableStateOf("45") }
    var timeOpAdd by remember(tool.id) { mutableStateOf(true) }
    var durationExpr by remember(tool.id) { mutableStateOf("1h 30m + 2:20:00 + 45m") }

    // Stopwatch & Countdown Timer state
    var swRunning by remember(tool.id) { mutableStateOf(false) }
    var swElapsedMs by remember(tool.id) { mutableLongStateOf(0L) }
    val swLaps = remember(tool.id) { mutableStateListOf<Long>() }
    LaunchedEffect(swRunning) {
        var last = System.currentTimeMillis()
        while (swRunning) {
            delay(50)
            val cur = System.currentTimeMillis()
            swElapsedMs += (cur - last)
            last = cur
        }
    }

    var cdMin by remember(tool.id) { mutableStateOf("5") }
    var cdSec by remember(tool.id) { mutableStateOf("0") }
    var cdRemaining by remember(tool.id) { mutableIntStateOf(300) }
    var cdRunning by remember(tool.id) { mutableStateOf(false) }
    LaunchedEffect(cdRunning) {
        while (cdRunning && cdRemaining > 0) {
            delay(1000)
            cdRemaining--
        }
        if (cdRunning && cdRemaining == 0) {
            cdRunning = false
            Toast.makeText(context, "Timer finished!", Toast.LENGTH_LONG).show()
            withContext(Dispatchers.Default) { playShortTone(880.0, "Sine", 0.7) }
        }
    }

    // QR & Barcode state
    var wifiSsid by remember(tool.id) { mutableStateOf("MyWiFiNetwork") }
    var wifiPass by remember(tool.id) { mutableStateOf("") }
    var wifiAuth by remember(tool.id) { mutableStateOf("WPA") }
    var vName by remember(tool.id) { mutableStateOf("") }
    var vPhone by remember(tool.id) { mutableStateOf("") }
    var vEmail by remember(tool.id) { mutableStateOf("") }
    var vOrg by remember(tool.id) { mutableStateOf("") }
    var vUrl by remember(tool.id) { mutableStateOf("") }
    var scannedResult by remember(tool.id) { mutableStateOf<Pair<String, String>?>(null) }
    var scanError by remember(tool.id) { mutableStateOf<String?>(null) }
    var barcodeFormatIdx by remember(tool.id) { mutableIntStateOf(0) }
    var barcodeInput by remember(tool.id) {
        mutableStateOf(
            when (mode) {
                "ean13" -> "590123412345"
                "upca" -> "03600029145"
                else -> "OMNIKIT-2026"
            }
        )
    }

    val qrScanPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val decoded = ImageEngine.decodeSampledBitmap(context, uri, 1400).mapCatching { bmp ->
                    UtilityExtendedEngine.decodeCodeFromBitmap(bmp).getOrThrow()
                }
                withContext(Dispatchers.Main) {
                    decoded.onSuccess {
                        scannedResult = it
                        scanError = null
                    }.onFailure {
                        scannedResult = null
                        scanError = "No QR code or barcode detected in image."
                    }
                }
            }
        }
    }

    // Random, Number & Words state
    var rMin by remember(tool.id) { mutableStateOf("1") }
    var rMax by remember(tool.id) { mutableStateOf("100") }
    var rCount by remember(tool.id) { mutableStateOf("5") }
    var rUnique by remember(tool.id) { mutableStateOf(true) }
    var rSorted by remember(tool.id) { mutableStateOf(false) }
    var randomNums by remember(tool.id) { mutableStateOf(UtilityExtendedEngine.generateRandomNumbers(1, 100, 5, true, false)) }
    var randomColors by remember(tool.id) {
        mutableStateOf(List(5) { Triple(rng.nextInt(256), rng.nextInt(256), rng.nextInt(256)) })
    }
    var randomNames by remember(tool.id) { mutableStateOf(UtilityExtendedEngine.generateRandomNames(6)) }
    var pickerList by remember(tool.id) { mutableStateOf("Alice\nBob\nCharlie\nDiana\nEthan") }
    var pickedWinner by remember(tool.id) { mutableStateOf("Tap Pick Winner or Shuffle") }
    var diceSides by remember(tool.id) { mutableIntStateOf(6) }
    var diceCount by remember(tool.id) { mutableIntStateOf(2) }
    var diceOutcome by remember(tool.id) { mutableStateOf("Tap Roll Dice or Flip Coin") }

    var baseVal by remember(tool.id) { mutableStateOf("255") }
    var fromBase by remember(tool.id) { mutableStateOf("10") }
    var toBase by remember(tool.id) { mutableStateOf("16") }
    var romanDir by remember(tool.id) { mutableIntStateOf(0) }
    var romanInput by remember(tool.id) { mutableStateOf("2026") }
    var wordsInput by remember(tool.id) { mutableStateOf("123456") }
    var chequeAmt by remember(tool.id) { mutableStateOf("1234.56") }
    var chequeCurrency by remember(tool.id) { mutableStateOf("USD") }

    // Audio utilities state
    var toneHz by remember(tool.id) { mutableDoubleStateOf(440.0) }
    var toneWave by remember(tool.id) { mutableStateOf("Sine") }
    var noiseKind by remember(tool.id) { mutableStateOf("White") }
    var metBpm by remember(tool.id) { mutableIntStateOf(120) }
    var metBeats by remember(tool.id) { mutableIntStateOf(4) }
    var metRunning by remember(tool.id) { mutableStateOf(false) }
    var metCurrentBeat by remember(tool.id) { mutableIntStateOf(0) }

    LaunchedEffect(metRunning, metBpm, metBeats) {
        if (!metRunning) {
            metCurrentBeat = 0
            return@LaunchedEffect
        }
        var beat = 0
        while (metRunning) {
            metCurrentBeat = (beat % metBeats) + 1
            val accent = metCurrentBeat == 1
            launch(Dispatchers.Default) {
                playShortTone(if (accent) 1200.0 else 780.0, "Sine", 0.045)
            }
            beat++
            delay((60_000L / metBpm.coerceIn(30, 260)).coerceAtLeast(100L))
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        when (mode) {
            "timestamp", "unix_timestamp", "iso8601" -> {
                val parsed = epochInput.trim().toLongOrNull() ?: nowEpochSec
                val sec = if (abs(parsed) > 100_000_000_000L) parsed / 1000L else parsed
                val formats = UtilityExtendedEngine.formatDateStandards(sec)
                item {
                    UtilCard(if (mode == "iso8601") "ISO 8601 & Standard Formats" else "Unix Timestamp & Epoch Converter") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Live Epoch (s)", "$nowEpochSec", Modifier.weight(1f))
                            ElasticButton("Use Now", tonal = true, onClick = { epochInput = nowEpochSec.toString() })
                        }
                        NumField("Unix Timestamp (seconds or ms)", epochInput) { epochInput = it }
                        formats.forEach { (k, v) ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { FileExportHelper.copyToClipboard(context, k, v) }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(k, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(v, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                            }
                        }
                    }
                }
            }

            "time_calc" -> {
                val t1 = (h1.toLongOrNull() ?: 0L) * 3600 + (m1.toLongOrNull() ?: 0L) * 60 + (s1.toLongOrNull() ?: 0L)
                val t2 = (h2.toLongOrNull() ?: 0L) * 3600 + (m2.toLongOrNull() ?: 0L) * 60 + (s2.toLongOrNull() ?: 0L)
                val total = if (timeOpAdd) t1 + t2 else t1 - t2
                item {
                    UtilCard("Time Calculator (Add / Subtract H:M:S)") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField("H₁", h1, Modifier.weight(1f)) { h1 = it }
                            NumField("M₁", m1, Modifier.weight(1f)) { m1 = it }
                            NumField("S₁", s1, Modifier.weight(1f)) { s1 = it }
                        }
                        TapPillGlideSegmentBar(
                            options = listOf("Add (+)", "Subtract (−)"),
                            selectedIndex = if (timeOpAdd) 0 else 1,
                            onSelect = { timeOpAdd = it == 0 }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField("H₂", h2, Modifier.weight(1f)) { h2 = it }
                            NumField("M₂", m2, Modifier.weight(1f)) { m2 = it }
                            NumField("S₂", s2, Modifier.weight(1f)) { s2 = it }
                        }
                        MetricPill("Result", UtilityExtendedEngine.formatHms(total), Modifier.fillMaxWidth())
                        MetricPill("Total Seconds", "%,d sec (%.2f hrs)".format(total, total / 3600.0), Modifier.fillMaxWidth(), accent = MaterialTheme.colorScheme.secondary)
                    }
                }
            }

            "timezone" -> {
                val conv = UtilityExtendedEngine.convertTimeZone(localDtInput, fromZone, toZone)
                item {
                    UtilCard("Time Zone Converter") {
                        OutlinedTextField(localDtInput, { localDtInput = it }, label = { Text("Date & Time (YYYY-MM-DD HH:mm:ss)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Text("From Zone", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            UtilityExtendedEngine.popularTimeZones.take(5).forEach { (id, lbl) ->
                                ElasticPill(lbl, selected = fromZone == id, onClick = { fromZone = id })
                            }
                        }
                        Text("To Zone", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            UtilityExtendedEngine.popularTimeZones.drop(5).forEach { (id, lbl) ->
                                ElasticPill(lbl, selected = toZone == id, onClick = { toZone = id })
                            }
                        }
                        conv.onSuccess { out ->
                            MetricPill("Converted Time ($toZone)", out, Modifier.fillMaxWidth())
                        }.onFailure { Text(it.message ?: "Use YYYY-MM-DD HH:mm:ss", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }

            "world_clock" -> {
                val instant = Instant.ofEpochSecond(nowEpochSec)
                val fmt = DateTimeFormatter.ofPattern("HH:mm:ss · EEE, MMM d")
                item {
                    UtilCard("Live World Clock") {
                        UtilityExtendedEngine.popularTimeZones.forEach { (zoneId, city) ->
                            val zdt = instant.atZone(ZoneId.of(zoneId))
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(city, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(zoneId, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(fmt.format(zdt), style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace))
                            }
                        }
                    }
                }
            }

            "week_number" -> {
                val info = UtilityExtendedEngine.weekNumberInfo(dateA)
                item {
                    UtilCard("ISO Week Number & Calendar Info") {
                        OutlinedTextField(dateA, { dateA = it }, label = { Text("Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        info.onSuccess { map ->
                            map.forEach { (k, v) ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(k, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(v, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }.onFailure { Text("Use YYYY-MM-DD format", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }

            "relative_time" -> {
                val targetSec = runCatching {
                    LocalDateTime.parse(localDtInput.trim().replace(" ", "T")).atZone(ZoneId.systemDefault()).toEpochSecond()
                }.getOrElse { nowEpochSec }
                val rel = UtilityExtendedEngine.relativeTime(targetSec, nowEpochSec)
                item {
                    UtilCard("Relative Time") {
                        OutlinedTextField(localDtInput, { localDtInput = it }, label = { Text("Date & Time (YYYY-MM-DD HH:mm:ss)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        MetricPill("Relative", rel, Modifier.fillMaxWidth())
                    }
                }
            }

            "date_countdown" -> {
                val targetSec = runCatching {
                    LocalDate.parse(dateB.trim()).atStartOfDay(ZoneId.systemDefault()).toEpochSecond()
                }.getOrElse { nowEpochSec }
                val diff = targetSec - nowEpochSec
                val absD = abs(diff)
                val days = absD / 86400
                val hrs = (absD % 86400) / 3600
                val mins = (absD % 3600) / 60
                val secs = absD % 60
                item {
                    UtilCard("Live Event Countdown") {
                        OutlinedTextField(dateB, { dateB = it }, label = { Text("Target Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        MetricPill(
                            label = if (diff >= 0) "Time Remaining" else "Time Elapsed Since",
                            value = "${days}d %02dh %02dm %02ds".format(hrs, mins, secs),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            "duration_calc" -> {
                val totalSec = UtilityExtendedEngine.parseDurationToSeconds(durationExpr)
                val iso = UtilityExtendedEngine.toIso8601Duration(totalSec)
                item {
                    UtilCard("Duration Sum & ISO 8601 Converter") {
                        OutlinedTextField(durationExpr, { durationExpr = it }, label = { Text("Durations (e.g. 1h 30m + 2:20:00 + 45m)") }, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Total (H:M:S)", UtilityExtendedEngine.formatHms(totalSec), Modifier.weight(1f))
                            MetricPill("ISO 8601", iso, Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
                        }
                        MetricPill("Total Minutes / Seconds", "%.2f min · %,d sec".format(totalSec / 60.0, totalSec), Modifier.fillMaxWidth())
                    }
                }
            }

            "working_days" -> {
                val holidays = holidaysInput.split(Regex("[,;\\s\\n]+")).filter { it.isNotBlank() }.toSet()
                val res = UtilityExtendedEngine.workingDaysBetween(dateA, dateB, holidays)
                item {
                    UtilCard("Working Days Calculator") {
                        OutlinedTextField(dateA, { dateA = it }, label = { Text("Start Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(dateB, { dateB = it }, label = { Text("End Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(holidaysInput, { holidaysInput = it }, label = { Text("Optional Holidays (YYYY-MM-DD, comma separated)") }, modifier = Modifier.fillMaxWidth())
                        res.onSuccess { map ->
                            map.forEach { (k, v) ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(k, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(v, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }.onFailure { Text("Use YYYY-MM-DD dates", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }

            "add_days" -> {
                val delta = daysDelta.trim().toLongOrNull() ?: 0L
                val res = UtilityExtendedEngine.addSubtractDays(dateA, delta)
                item {
                    UtilCard("Add / Subtract Days") {
                        OutlinedTextField(dateA, { dateA = it }, label = { Text("Base Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        NumField("Days (+ to add, − to subtract)", daysDelta) { daysDelta = it }
                        res.onSuccess { map ->
                            map.forEach { (k, v) ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(k, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(v, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }.onFailure { Text("Use YYYY-MM-DD date", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }

            "age_calc" -> {
                val res = UtilityExtendedEngine.ageDetails(birthDate)
                item {
                    UtilCard("Age & Next Birthday Calculator") {
                        OutlinedTextField(birthDate, { birthDate = it }, label = { Text("Date of Birth (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        res.onSuccess { map ->
                            map.forEach { (k, v) ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(k, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(v, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }.onFailure { Text(it.message ?: "Use YYYY-MM-DD", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }

            "stopwatch" -> {
                val mins = (swElapsedMs / 60_000L)
                val secs = (swElapsedMs % 60_000L) / 1000L
                val cs = (swElapsedMs % 1000L) / 10L
                item {
                    UtilCard("Precision Stopwatch") {
                        Text(
                            text = "%02d:%02d.%02d".format(mins, secs, cs),
                            style = MaterialTheme.typography.displayMedium.copy(fontFamily = FontFamily.Monospace),
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ElasticButton(
                                text = if (swRunning) "Pause" else "Start",
                                icon = if (swRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                modifier = Modifier.weight(1f),
                                onClick = { swRunning = !swRunning }
                            )
                            ElasticButton(
                                text = "Lap",
                                icon = Icons.Rounded.Flag,
                                tonal = true,
                                modifier = Modifier.weight(1f),
                                onClick = { if (swElapsedMs > 0) swLaps.add(0, swElapsedMs) }
                            )
                            ElasticButton(
                                text = "Reset",
                                tonal = true,
                                onClick = { swRunning = false; swElapsedMs = 0L; swLaps.clear() }
                            )
                        }
                        swLaps.forEachIndexed { idx, lapMs ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Lap ${swLaps.size - idx}", style = MaterialTheme.typography.labelMedium)
                                Text(
                                    "%02d:%02d.%02d".format(lapMs / 60_000L, (lapMs % 60_000L) / 1000L, (lapMs % 1000L) / 10L),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
                                )
                            }
                        }
                    }
                }
            }

            "countdown_timer" -> {
                item {
                    UtilCard("Countdown Timer with Alarm") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField("Minutes", cdMin, Modifier.weight(1f)) {
                                cdMin = it
                                if (!cdRunning) cdRemaining = (it.toIntOrNull() ?: 0) * 60 + (cdSec.toIntOrNull() ?: 0)
                            }
                            NumField("Seconds", cdSec, Modifier.weight(1f)) {
                                cdSec = it
                                if (!cdRunning) cdRemaining = (cdMin.toIntOrNull() ?: 0) * 60 + (it.toIntOrNull() ?: 0)
                            }
                        }
                        RollingTickerText(
                            text = "%02d:%02d".format(cdRemaining / 60, cdRemaining % 60),
                            style = MaterialTheme.typography.displayLarge.copy(fontFamily = FontFamily.Monospace),
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ElasticButton(
                                text = if (cdRunning) "Pause" else "Start Timer",
                                icon = if (cdRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                modifier = Modifier.weight(1f),
                                onClick = { cdRunning = !cdRunning }
                            )
                            ElasticButton(
                                text = "Reset",
                                tonal = true,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    cdRunning = false
                                    cdRemaining = (cdMin.toIntOrNull() ?: 0) * 60 + (cdSec.toIntOrNull() ?: 0)
                                }
                            )
                        }
                    }
                }
            }

            "wifi_qr" -> {
                item {
                    val payload = "WIFI:T:$wifiAuth;S:$wifiSsid;P:$wifiPass;;"
                    val qrBmp = remember(payload) { UtilityEngine.generateQrBitmap(payload, 560).getOrNull() }
                    UtilCard("Wi-Fi QR Code") {
                        OutlinedTextField(wifiSsid, { wifiSsid = it }, label = { Text("Wi-Fi Network Name (SSID)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(wifiPass, { wifiPass = it }, label = { Text("Password") }, placeholder = { Text("Leave blank for open network") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("WPA", "WEP", "nopass").forEach { auth ->
                                ElasticPill(auth, selected = wifiAuth == auth, onClick = { wifiAuth = auth })
                            }
                        }
                        QrPreviewAndExport(qrBmp, "omnikit_wifi_qr.png")
                    }
                }
            }

            "vcard_qr" -> {
                item {
                    val payload = UtilityExtendedEngine.buildVCard(vName.ifBlank { "Your Name" }, vPhone, vEmail, vOrg, vUrl)
                    val qrBmp = remember(payload) { UtilityEngine.generateQrBitmap(payload, 560).getOrNull() }
                    UtilCard("Contact QR Code (vCard 3.0)") {
                        OutlinedTextField(vName, { vName = it }, label = { Text("Full Name") }, placeholder = { Text("e.g. Jordan Taylor") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(vPhone, { vPhone = it }, label = { Text("Phone") }, placeholder = { Text("e.g. +1 555-123-4567") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(vEmail, { vEmail = it }, label = { Text("Email") }, placeholder = { Text("e.g. jordan@company.com") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(vOrg, { vOrg = it }, label = { Text("Organization (Optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(vUrl, { vUrl = it }, label = { Text("Website (Optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        QrPreviewAndExport(qrBmp, "omnikit_vcard_qr.png")
                    }
                }
            }

            "qr_scanner" -> {
                item {
                    UtilCard("QR Code & Barcode Image Scanner") {
                        ElasticButton(
                            text = "Pick Image or Screenshot to Scan",
                            icon = Icons.Rounded.AddPhotoAlternate,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { qrScanPicker.launch("image/*") }
                        )
                        scannedResult?.let { (fmt, decoded) ->
                            MetricPill("Format Detected", fmt, Modifier.fillMaxWidth())
                            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface) {
                                Text(decoded, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.fillMaxWidth().padding(12.dp))
                            }
                            CopyShareRow(
                                onCopy = { FileExportHelper.copyToClipboard(context, "Scanned QR", decoded) },
                                onShare = { FileExportHelper.shareText(context, decoded) }
                            )
                        }
                        scanError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }

            "barcode", "ean13", "upca" -> {
                item {
                    val formats = listOf(
                        "Code 128" to BarcodeFormat.CODE_128,
                        "EAN-13" to BarcodeFormat.EAN_13,
                        "UPC-A" to BarcodeFormat.UPC_A,
                        "EAN-8" to BarcodeFormat.EAN_8,
                        "Code 39" to BarcodeFormat.CODE_39
                    )
                    val activeFormat = when (mode) {
                        "ean13" -> BarcodeFormat.EAN_13
                        "upca" -> BarcodeFormat.UPC_A
                        else -> formats[barcodeFormatIdx].second
                    }
                    val normalizedCode = when (activeFormat) {
                        BarcodeFormat.EAN_13 -> UtilityExtendedEngine.computeEan13CheckDigit(barcodeInput).getOrElse { barcodeInput }
                        BarcodeFormat.UPC_A -> UtilityExtendedEngine.computeUpcaCheckDigit(barcodeInput).getOrElse { barcodeInput }
                        else -> barcodeInput
                    }
                    val barcodeRes = remember(normalizedCode, activeFormat) {
                        UtilityExtendedEngine.generateBarcodeBitmap(normalizedCode, activeFormat)
                    }
                    UtilCard(
                        when (mode) {
                            "ean13" -> "EAN-13 Barcode (Auto Check Digit)"
                            "upca" -> "UPC-A Barcode (Auto Check Digit)"
                            else -> "Multi-Format Barcode Generator"
                        }
                    ) {
                        if (mode == "barcode") {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                formats.forEachIndexed { idx, (lbl, _) ->
                                    ElasticPill(lbl, selected = barcodeFormatIdx == idx, onClick = { barcodeFormatIdx = idx })
                                }
                            }
                        }
                        OutlinedTextField(
                            value = barcodeInput,
                            onValueChange = { barcodeInput = it },
                            label = {
                                Text(
                                    when (activeFormat) {
                                        BarcodeFormat.EAN_13 -> "12 digits (13th check digit auto-computed)"
                                        BarcodeFormat.UPC_A -> "11 digits (12th check digit auto-computed)"
                                        else -> "Barcode Content"
                                    }
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        barcodeRes.onSuccess { bmp ->
                            Surface(shape = RoundedCornerShape(14.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Image(bmp.asImageBitmap(), contentDescription = "Barcode", modifier = Modifier.fillMaxWidth().height(120.dp), contentScale = ContentScale.Fit)
                                    Text(normalizedCode, style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace), color = Color.Black)
                                }
                            }
                            ElasticButton("Share Barcode PNG", icon = Icons.Rounded.Share, modifier = Modifier.fillMaxWidth(), onClick = {
                                val (bytes, mime) = ImageEngine.compressBitmap(bmp, "PNG", 100)
                                val file = FileExportHelper.exportFile(context, "omnikit_barcode.png", bytes)
                                FileExportHelper.shareFile(context, file, mime)
                            })
                        }.onFailure {
                            Text(it.message ?: "Invalid content for selected barcode format", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            "random_number" -> {
                item {
                    UtilCard("CSPRNG Random Number Generator") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField("Min", rMin, Modifier.weight(1f)) { rMin = it }
                            NumField("Max", rMax, Modifier.weight(1f)) { rMax = it }
                            NumField("Count", rCount, Modifier.weight(1f)) { rCount = it }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = rUnique, onCheckedChange = { rUnique = it })
                            Text("Unique")
                            Spacer(Modifier.size(16.dp))
                            Checkbox(checked = rSorted, onCheckedChange = { rSorted = it })
                            Text("Sorted")
                        }
                        ElasticButton("Generate Numbers", icon = Icons.Rounded.Refresh, modifier = Modifier.fillMaxWidth(), onClick = {
                            randomNums = UtilityExtendedEngine.generateRandomNumbers(
                                rMin.toIntOrNull() ?: 1,
                                rMax.toIntOrNull() ?: 100,
                                rCount.toIntOrNull() ?: 5,
                                rUnique,
                                rSorted
                            )
                        })
                        MetricPill("Result", randomNums.joinToString(", "), Modifier.fillMaxWidth())
                        CopyShareRow(onCopy = { FileExportHelper.copyToClipboard(context, "Random Numbers", randomNums.joinToString(", ")) })
                    }
                }
            }

            "random_color" -> {
                item {
                    UtilCard("Random Color Palette Generator") {
                        ElasticButton("Generate Fresh Colors", icon = Icons.Rounded.Refresh, modifier = Modifier.fillMaxWidth(), onClick = {
                            randomColors = List(5) { Triple(rng.nextInt(256), rng.nextInt(256), rng.nextInt(256)) }
                        })
                        randomColors.forEach { (r, g, b) ->
                            val desc = DesignEngine.describeColor(r, g, b)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth().clickable {
                                    FileExportHelper.copyToClipboard(context, "Color", desc.hex)
                                    Toast.makeText(context, "Copied ${desc.hex}", Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Box(Modifier.size(40.dp).clip(CircleShape).background(Color(r, g, b)))
                                    Column {
                                        Text(desc.hex, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${desc.rgb} · ${desc.hsl}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "random_name" -> {
                item {
                    UtilCard("Random Name & Handle Generator") {
                        ElasticButton("Generate Names", icon = Icons.Rounded.Refresh, modifier = Modifier.fillMaxWidth(), onClick = {
                            randomNames = UtilityExtendedEngine.generateRandomNames(6)
                        })
                        randomNames.forEach { (name, handle) ->
                            Row(
                                Modifier.fillMaxWidth().clickable { FileExportHelper.copyToClipboard(context, "Name", name) }.padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(name, style = MaterialTheme.typography.titleSmall)
                                Text(handle, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        CopyShareRow(onCopy = { FileExportHelper.copyToClipboard(context, "Names", randomNames.joinToString("\n") { "${it.first} (${it.second})" }) })
                    }
                }
            }

            "random_picker" -> {
                item {
                    UtilCard("Random Winner Picker & List Shuffler") {
                        OutlinedTextField(pickerList, { pickerList = it }, label = { Text("Items / Names (one per line)") }, modifier = Modifier.fillMaxWidth().height(130.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ElasticButton("Pick Winner", icon = Icons.Rounded.Casino, modifier = Modifier.weight(1f), onClick = {
                                val items = pickerList.lines().map { it.trim() }.filter { it.isNotEmpty() }
                                pickedWinner = if (items.isEmpty()) "Add items first" else "Winner: ${items[rng.nextInt(items.size)]}"
                            })
                            ElasticButton("Shuffle List", tonal = true, modifier = Modifier.weight(1f), onClick = {
                                val items = pickerList.lines().map { it.trim() }.filter { it.isNotEmpty() }.toMutableList()
                                items.shuffle(rng)
                                pickerList = items.joinToString("\n")
                                pickedWinner = "Shuffled ${items.size} items!"
                            })
                        }
                        MetricPill("Result", pickedWinner, Modifier.fillMaxWidth())
                    }
                }
            }

            "dice_coin" -> {
                item {
                    UtilCard("Dice Roller (d4–d100) & Coin Flip") {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(4, 6, 8, 10, 12, 20, 100).forEach { s ->
                                ElasticPill("d$s", selected = diceSides == s, onClick = { diceSides = s })
                            }
                        }
                        Text("Dice Count: $diceCount", style = MaterialTheme.typography.labelMedium)
                        Slider(diceCount.toFloat(), { diceCount = it.roundToInt().coerceIn(1, 10) }, valueRange = 1f..10f)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ElasticButton("Roll ${diceCount}d$diceSides", icon = Icons.Rounded.Casino, modifier = Modifier.weight(1f), onClick = {
                                val rolls = List(diceCount) { 1 + rng.nextInt(diceSides) }
                                diceOutcome = "${rolls.joinToString(" + ")} = ${rolls.sum()}"
                            })
                            ElasticButton("Flip Coin", tonal = true, modifier = Modifier.weight(1f), onClick = {
                                diceOutcome = if (rng.nextBoolean()) "HEADS" else "TAILS"
                            })
                        }
                        MetricPill("Outcome", diceOutcome, Modifier.fillMaxWidth())
                    }
                }
            }

            "util_number_base" -> {
                val fb = fromBase.toIntOrNull() ?: 10
                val tb = toBase.toIntOrNull() ?: 16
                val res = UtilityExtendedEngine.convertArbitraryBase(baseVal, fb, tb)
                item {
                    UtilCard("Arbitrary Number Base Converter (2–36)") {
                        OutlinedTextField(baseVal, { baseVal = it }, label = { Text("Input Value") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NumField("From Base (2–36)", fromBase, Modifier.weight(1f)) { fromBase = it }
                            NumField("To Base (2–36)", toBase, Modifier.weight(1f)) { toBase = it }
                        }
                        res.onSuccess { out ->
                            MetricPill("Base $tb Result", out, Modifier.fillMaxWidth())
                            CopyShareRow(onCopy = { FileExportHelper.copyToClipboard(context, "Base $tb", out) })
                        }.onFailure { Text(it.message ?: "Invalid base/input", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }

            "roman" -> {
                val res = if (romanDir == 0) {
                    UtilityExtendedEngine.toRoman(romanInput.trim().toIntOrNull() ?: 0)
                } else {
                    UtilityExtendedEngine.fromRoman(romanInput).map { it.toString() }
                }
                item {
                    UtilCard("Roman Numeral Converter (1–3999)") {
                        TapPillGlideSegmentBar(
                            options = listOf("Number → Roman", "Roman → Number"),
                            selectedIndex = romanDir,
                            onSelect = { romanDir = it; romanInput = if (it == 0) "2026" else "MMXXVI" }
                        )
                        OutlinedTextField(romanInput, { romanInput = it }, label = { Text(if (romanDir == 0) "Integer (1–3999)" else "Roman Numeral (e.g. MMXXVI)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        res.onSuccess { out ->
                            MetricPill("Converted", out, Modifier.fillMaxWidth())
                            CopyShareRow(onCopy = { FileExportHelper.copyToClipboard(context, "Roman", out) })
                        }.onFailure { Text(it.message ?: "Invalid input", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }

            "number_words" -> {
                val n = wordsInput.trim().toLongOrNull()
                val out = n?.let { UtilityExtendedEngine.integerToWords(it) } ?: "Enter a valid integer"
                item {
                    UtilCard("Number to English Words") {
                        NumField("Integer", wordsInput) { wordsInput = it }
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface) {
                            Text(out, style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth().padding(14.dp))
                        }
                        CopyShareRow(onCopy = { FileExportHelper.copyToClipboard(context, "Number in Words", out) })
                    }
                }
            }

            "cheque_words" -> {
                val amt = chequeAmt.trim().toDoubleOrNull() ?: 0.0
                val words = UtilityExtendedEngine.amountInWordsCheque(amt, chequeCurrency)
                item {
                    UtilCard("Amount in Words (Cheque Writer)") {
                        NumField("Amount", chequeAmt) { chequeAmt = it }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("USD", "INR", "EUR", "GBP").forEach { cur ->
                                ElasticPill(cur, selected = chequeCurrency == cur, onClick = { chequeCurrency = cur })
                            }
                        }
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface) {
                            Text(words, style = MaterialTheme.typography.titleSmall, modifier = Modifier.fillMaxWidth().padding(14.dp))
                        }
                        CopyShareRow(onCopy = { FileExportHelper.copyToClipboard(context, "Cheque Amount", words) })
                    }
                }
            }

            "util_tone" -> {
                item {
                    UtilCard("Tone Generator (${toneHz.roundToInt()} Hz)") {
                        Slider(toneHz.toFloat(), { toneHz = it.toDouble() }, valueRange = 80f..2000f)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Sine", "Square", "Triangle", "Sawtooth").forEach { w ->
                                ElasticPill(w, selected = toneWave == w, onClick = { toneWave = w })
                            }
                        }
                        ElasticButton("Play 1.2s Tone", icon = Icons.Rounded.GraphicEq, modifier = Modifier.fillMaxWidth(), onClick = {
                            scope.launch(Dispatchers.Default) { playShortTone(toneHz, toneWave, 1.2) }
                        })
                    }
                }
            }

            "noise_gen" -> {
                item {
                    UtilCard("White / Pink / Brown Noise Generator") {
                        TapPillGlideSegmentBar(
                            options = listOf("White", "Pink", "Brown"),
                            selectedIndex = listOf("White", "Pink", "Brown").indexOf(noiseKind).coerceAtLeast(0),
                            onSelect = { noiseKind = listOf("White", "Pink", "Brown")[it] }
                        )
                        Text(
                            text = when (noiseKind) {
                                "Pink" -> "Balanced 1/f spectrum — ideal for focus & masking ambient chatter."
                                "Brown" -> "Deep, warm 1/f² rumble — soothing waterfall-like sleep & study noise."
                                else -> "Equal energy across all frequencies — crisp acoustic test & masking noise."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        ElasticButton("Play 3s $noiseKind Noise", icon = Icons.Rounded.PlayArrow, modifier = Modifier.fillMaxWidth(), onClick = {
                            scope.launch(Dispatchers.Default) {
                                val pcm = UtilityExtendedEngine.generateNoisePcm(noiseKind, 3.0)
                                playPcmArray(pcm)
                            }
                        })
                    }
                }
            }

            "util_metronome" -> {
                item {
                    UtilCard("Precision Metronome (30–260 BPM)") {
                        Text("$metBpm BPM", style = MaterialTheme.typography.displayMedium, modifier = Modifier.align(Alignment.CenterHorizontally))
                        Slider(metBpm.toFloat(), { metBpm = it.roundToInt().coerceIn(30, 260) }, valueRange = 30f..260f)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Beats/bar:", style = MaterialTheme.typography.labelMedium)
                            listOf(2, 3, 4, 6).forEach { b ->
                                ElasticPill("$b/4", selected = metBeats == b, onClick = { metBeats = b })
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            for (i in 1..metBeats) {
                                val lit = metRunning && metCurrentBeat == i
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                lit && i == 1 -> MaterialTheme.colorScheme.error
                                                lit -> MaterialTheme.colorScheme.primary
                                                else -> MaterialTheme.colorScheme.surfaceContainerHighest
                                            }
                                        )
                                )
                            }
                        }
                        ElasticButton(
                            text = if (metRunning) "Stop Metronome" else "Start Metronome",
                            icon = if (metRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { metRunning = !metRunning }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QrPreviewAndExport(qrBmp: Bitmap?, fileName: String) {
    val context = LocalContext.current
    if (qrBmp != null) {
        Surface(shape = RoundedCornerShape(16.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                Image(qrBmp.asImageBitmap(), contentDescription = "QR Code", modifier = Modifier.size(210.dp), contentScale = ContentScale.Fit)
            }
        }
        ElasticButton("Share QR PNG", icon = Icons.Rounded.Share, modifier = Modifier.fillMaxWidth(), onClick = {
            val (bytes, mime) = ImageEngine.compressBitmap(qrBmp, "PNG", 100)
            val file = FileExportHelper.exportFile(context, fileName, bytes)
            FileExportHelper.shareFile(context, file, mime)
        })
    }
}

private fun playShortTone(freqHz: Double, waveform: String, durationSec: Double) {
    val sr = 44100
    val count = (sr * durationSec).toInt().coerceAtLeast(1)
    val pcm = ShortArray(count)
    for (i in 0 until count) {
        val phase = 2.0 * PI * freqHz * i / sr
        val s = when (waveform) {
            "Square" -> if (sin(phase) >= 0) 0.5 else -0.5
            "Triangle" -> (2.0 / PI) * kotlin.math.asin(sin(phase)) * 0.65
            "Sawtooth" -> (2.0 * ((freqHz * i / sr) % 1.0) - 1.0) * 0.45
            else -> sin(phase) * 0.65
        }
        pcm[i] = (s * Short.MAX_VALUE).toInt().toShort()
    }
    playPcmArray(pcm, sr)
}

private fun playPcmArray(pcm: ShortArray, sampleRate: Int = 44100) {
    runCatching {
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(pcm.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(pcm, 0, pcm.size)
        track.play()
        Thread.sleep(((pcm.size * 1000L) / sampleRate) + 60L)
        track.release()
    }
}
