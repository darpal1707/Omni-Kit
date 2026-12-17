package com.omnikit.app.ui.tools

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.omnikit.app.engines.ImageEngine
import com.omnikit.app.engines.TextEngine
import com.omnikit.app.model.DroppedPayload
import com.omnikit.app.model.ToolDefinition
import com.omnikit.app.ui.components.CopyShareRow
import com.omnikit.app.ui.components.ElasticButton
import com.omnikit.app.ui.components.ElasticPill
import com.omnikit.app.ui.components.MetricPill
import com.omnikit.app.util.FileExportHelper
import kotlin.math.roundToInt

@Composable
fun TextToolWorkspace(
    tool: ToolDefinition,
    droppedPayload: DroppedPayload?
) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf(tool.mode) }
    var text by remember {
        mutableStateOf(
            droppedPayload?.textContent?.takeIf { it.isNotBlank() } ?: when (tool.mode) {
                "markdown" -> "# OmniKit Android\n\n**Elastic Material 3** utility studio.\n\n- 100% local processing\n- Zero uploads\n- Offline ready\n\n> Tip: Everything stays on your device."
                "latex" -> "\\int_0^{\\infty} e^{-x^2} dx = \\frac{\\sqrt{\\pi}}{2}\n\\sum_{i=1}^{n} i^2 = \\frac{n(n+1)(2n+1)}{6}"
                else -> "OmniKit runs 100% locally on your device.\nContact hello@omnikit.app or visit https://omnikit.app #android #material3"
            }
        )
    }
    var output by remember { mutableStateOf("") }
    var findStr by remember { mutableStateOf("") }
    var replaceStr by remember { mutableStateOf("") }
    var shift by remember { mutableIntStateOf(13) }
    var loremCount by remember { mutableIntStateOf(3) }

    val stats = remember(text) { TextEngine.analyze(text) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val modes = listOf(
                    "markdown" to "Markdown",
                    "latex" to "LaTeX",
                    "analyzer" to "Analyzer",
                    "cleaner" to "Cleaner",
                    "case" to "Case",
                    "lines" to "Line Ops",
                    "extract" to "Extract",
                    "replace" to "Find/Replace",
                    "slug" to "Slug",
                    "lorem" to "Lorem",
                    "frequency" to "Frequency",
                    "cipher" to "Cipher"
                )
                items(modes) { (id, label) ->
                    ElasticPill(label = label, selected = mode == id, onClick = { mode = id; output = "" })
                }
            }
        }

        if (mode != "lorem") {
            item {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Text Input") },
                    modifier = Modifier.fillMaxWidth().height(150.dp)
                )
            }
        }

        // Live stats bar
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                MetricPill("Words", "${stats.words}", Modifier.weight(1f))
                MetricPill("Chars", "${stats.characters}", Modifier.weight(1f))
                MetricPill("Read", "${stats.readingMinutes}m", Modifier.weight(1f), accent = MaterialTheme.colorScheme.secondary)
            }
        }

        when (mode) {
            "markdown" -> {
                item {
                    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("LIVE RENDERED PREVIEW", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            text.lines().forEach { line ->
                                when {
                                    line.startsWith("### ") -> Text(line.removePrefix("### "), style = MaterialTheme.typography.titleLarge)
                                    line.startsWith("## ") -> Text(line.removePrefix("## "), style = MaterialTheme.typography.headlineSmall)
                                    line.startsWith("# ") -> Text(line.removePrefix("# "), style = MaterialTheme.typography.headlineMedium)
                                    line.startsWith("> ") -> Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                                            .padding(10.dp)
                                    ) {
                                        Text(line.removePrefix("> "), fontStyle = FontStyle.Italic, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    line.startsWith("- ") || line.startsWith("* ") -> Text("•  " + line.drop(2), style = MaterialTheme.typography.bodyMedium)
                                    line.isBlank() -> Spacer(Modifier.height(4.dp))
                                    else -> Text(
                                        line.replace("**", "").replace("_", ""),
                                        fontWeight = if (line.contains("**")) FontWeight.SemiBold else FontWeight.Normal,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            "latex" -> {
                item {
                    val rendered = remember(text) { TextEngine.renderLatexToUnicode(text) }
                    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("MATH PREVIEW", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(
                                rendered,
                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Serif),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            CopyShareRow(onCopy = { FileExportHelper.copyToClipboard(context, "LaTeX Preview", rendered) })
                        }
                    }
                }
            }

            "analyzer" -> {
                item {
                    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                "Words" to "${stats.words}",
                                "Characters (with spaces)" to "${stats.characters}",
                                "Characters (no spaces)" to "${stats.charactersNoSpaces}",
                                "Lines" to "${stats.lines}",
                                "Sentences" to "${stats.sentences}",
                                "Paragraphs" to "${stats.paragraphs}",
                                "UTF-8 Size" to "${stats.bytesUtf8} bytes",
                                "Reading Time (~225 wpm)" to "${stats.readingMinutes} min",
                                "Speaking Time (~140 wpm)" to "${stats.speakingMinutes} min"
                            ).forEach { (k, v) ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(k, style = MaterialTheme.typography.bodyMedium)
                                    Text(v, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }

            "cleaner" -> {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ElasticButton("Clean All", onClick = { output = TextEngine.cleanText(text, true, true, true, true, true) }, modifier = Modifier.weight(1f))
                        ElasticButton("Strip HTML", tonal = true, onClick = { output = TextEngine.cleanText(text, false, false, false, false, true) }, modifier = Modifier.weight(1f))
                    }
                }
            }

            "case" -> {
                item {
                    val cases = listOf("UPPER", "lower", "Title Case", "Sentence case", "camelCase", "PascalCase", "snake_case", "kebab-case", "CONSTANT_CASE")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(cases) { c ->
                            ElasticPill(c, selected = false, onClick = { output = TextEngine.convertCase(text, c) })
                        }
                    }
                }
            }

            "lines" -> {
                item {
                    val ops = listOf(
                        "sort_az" to "Sort A→Z", "sort_za" to "Sort Z→A", "sort_len" to "By Length",
                        "dedupe" to "Dedupe", "reverse" to "Reverse", "remove_empty" to "No Blanks",
                        "number" to "Number Lines", "shuffle" to "Shuffle"
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ops) { (op, lbl) ->
                            ElasticPill(lbl, selected = false, onClick = { output = TextEngine.transformLines(text, op) })
                        }
                    }
                }
            }

            "extract" -> {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("URLs", "Emails", "Hashtags", "Mentions", "IPv4", "Numbers")) { kind ->
                            ElasticPill(kind, selected = false, onClick = {
                                val items = TextEngine.extract(text, kind)
                                output = if (items.isEmpty()) "No $kind found." else items.joinToString("\n")
                            })
                        }
                    }
                }
            }

            "replace" -> {
                item {
                    OutlinedTextField(value = findStr, onValueChange = { findStr = it }, label = { Text("Find (text or regex)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = replaceStr, onValueChange = { replaceStr = it }, label = { Text("Replace with") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    ElasticButton("Apply Replace", modifier = Modifier.fillMaxWidth(), onClick = {
                        output = runCatching { Regex(findStr).replace(text, replaceStr) }.getOrElse { text.replace(findStr, replaceStr) }
                    })
                }
            }

            "slug" -> {
                item {
                    val slug = remember(text) { TextEngine.slugify(text) }
                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(slug, style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace))
                            CopyShareRow(onCopy = { FileExportHelper.copyToClipboard(context, "Slug", slug) })
                        }
                    }
                }
            }

            "lorem" -> {
                item {
                    Text("Paragraphs: $loremCount", style = MaterialTheme.typography.titleSmall)
                    Slider(value = loremCount.toFloat(), onValueChange = { loremCount = it.roundToInt() }, valueRange = 1f..10f)
                    val lorem = remember(loremCount) { TextEngine.generateLorem(loremCount) }
                    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(lorem, style = MaterialTheme.typography.bodyMedium)
                            CopyShareRow(onCopy = { FileExportHelper.copyToClipboard(context, "Lorem Ipsum", lorem) })
                        }
                    }
                }
            }

            "frequency" -> {
                val freq = TextEngine.wordFrequency(text)
                items(freq) { (word, count) ->
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(word, style = MaterialTheme.typography.titleSmall)
                            Text("${count}×", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            "cipher" -> {
                item {
                    Text("Caesar Shift: $shift (ROT13 = 13)", style = MaterialTheme.typography.titleSmall)
                    Slider(value = shift.toFloat(), onValueChange = { shift = it.roundToInt() }, valueRange = 1f..25f)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ElasticButton("Caesar +$shift", onClick = { output = TextEngine.caesarCipher(text, shift) }, modifier = Modifier.weight(1f))
                        ElasticButton("Atbash", tonal = true, onClick = { output = TextEngine.atbashCipher(text) }, modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        if (output.isNotEmpty()) {
            item {
                Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Result", style = MaterialTheme.typography.titleMedium)
                        Text(output, style = MaterialTheme.typography.bodyMedium)
                        CopyShareRow(
                            onCopy = { FileExportHelper.copyToClipboard(context, "Text Result", output) },
                            onShare = { FileExportHelper.shareText(context, output) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SocialToolWorkspace(
    tool: ToolDefinition,
    droppedPayload: DroppedPayload?
) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf(tool.mode) }

    // Social Image Maker state
    var headline by remember { mutableStateOf("Build faster with 100% local tools") }
    var subtitle by remember { mutableStateOf("Zero uploads · Elastic Material 3 · OmniKit") }
    var badge by remember { mutableStateOf("NEW RELEASE") }
    var preset by remember {
        mutableStateOf(
            when (tool.mode) {
                "yt_thumb" -> "YouTube 1280×720"
                "og_image" -> "Open Graph 1200×630"
                else -> "Square 1080×1080"
            }
        )
    }

    // Counter & Caption state
    var postText by remember { mutableStateOf(droppedPayload?.textContent ?: "Launching OmniKit on Android!\n\nEvery tool runs privately on your phone.") }
    var hashtags by remember { mutableStateOf("android material3 privacy productivity") }

    // UTM state
    var baseUrl by remember { mutableStateOf("https://omnikit.app/") }
    var utmSource by remember { mutableStateOf("twitter") }
    var utmMedium by remember { mutableStateOf("social") }
    var utmCampaign by remember { mutableStateOf("launch_2026") }

    val socialDims = when (preset) {
        "YouTube 1280×720" -> 1280 to 720
        "Open Graph 1200×630" -> 1200 to 630
        "Story 1080×1920" -> 1080 to 1920
        else -> 1080 to 1080
    }
    val socialPreview = remember(headline, subtitle, badge, socialDims) {
        ImageEngine.renderSocialCard(
            socialDims.first / 2, socialDims.second / 2, headline, subtitle, badge,
            android.graphics.Color.parseColor("#673AB7"),
            android.graphics.Color.parseColor("#D81B60")
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("maker" to "Image Maker", "counter" to "Char Limits", "caption" to "Caption Formatter", "utm" to "UTM Builder")) { (id, lbl) ->
                    ElasticPill(lbl, selected = mode == id || (id == "maker" && mode in setOf("yt_thumb", "og_image")), onClick = { mode = id })
                }
            }
        }

        when (mode) {
            "counter" -> {
                item {
                    OutlinedTextField(value = postText, onValueChange = { postText = it }, label = { Text("Draft Post / Caption") }, modifier = Modifier.fillMaxWidth().height(130.dp))
                }
                val limits = TextEngine.socialLimits(postText)
                items(limits) { lim ->
                    val over = lim.remaining < 0
                    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(lim.platform, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${lim.current} / ${lim.limit} (${if (over) "${-lim.remaining} over" else "${lim.remaining} left"})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { lim.fraction.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                color = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            "caption" -> {
                item {
                    OutlinedTextField(value = postText, onValueChange = { postText = it }, label = { Text("Caption (blank lines preserved)") }, modifier = Modifier.fillMaxWidth().height(130.dp))
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = hashtags, onValueChange = { hashtags = it }, label = { Text("Hashtags (space or comma separated)") }, modifier = Modifier.fillMaxWidth())
                }
                val formatted = TextEngine.formatInstagramCaption(postText, hashtags)
                item {
                    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Instagram / LinkedIn Ready Output", style = MaterialTheme.typography.titleMedium)
                            Text(formatted, style = MaterialTheme.typography.bodyMedium)
                            CopyShareRow(
                                onCopy = { FileExportHelper.copyToClipboard(context, "Caption", formatted) },
                                onShare = { FileExportHelper.shareText(context, formatted) }
                            )
                        }
                    }
                }
            }

            "utm" -> {
                item {
                    OutlinedTextField(value = baseUrl, onValueChange = { baseUrl = it }, label = { Text("Destination URL") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = utmSource, onValueChange = { utmSource = it }, label = { Text("utm_source") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = utmMedium, onValueChange = { utmMedium = it }, label = { Text("utm_medium") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = utmCampaign, onValueChange = { utmCampaign = it }, label = { Text("utm_campaign") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                }
                val sep = if (baseUrl.contains("?")) "&" else "?"
                val full = "${baseUrl.trim()}${sep}utm_source=${utmSource.trim()}&utm_medium=${utmMedium.trim()}&utm_campaign=${utmCampaign.trim()}"
                item {
                    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(full, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                            CopyShareRow(onCopy = { FileExportHelper.copyToClipboard(context, "UTM Link", full) })
                        }
                    }
                }
            }

            else -> {
                val dims = socialDims
                val preview = socialPreview
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("Square 1080×1080", "YouTube 1280×720", "Open Graph 1200×630", "Story 1080×1920")) { p ->
                            ElasticPill(p, selected = preset == p, onClick = { preset = p })
                        }
                    }
                }
                item {
                    Image(
                        bitmap = preview.asImageBitmap(),
                        contentDescription = "Social Card Preview",
                        modifier = Modifier.fillMaxWidth().height(230.dp).clip(RoundedCornerShape(22.dp)),
                        contentScale = ContentScale.Fit
                    )
                }
                item {
                    OutlinedTextField(value = badge, onValueChange = { badge = it }, label = { Text("Top Badge") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = headline, onValueChange = { headline = it }, label = { Text("Headline") }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Subtitle") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Spacer(Modifier.height(12.dp))
                    ElasticButton(
                        text = "Export Full-Res PNG (${dims.first}×${dims.second})",
                        icon = Icons.Rounded.Share,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            val hiRes = ImageEngine.renderSocialCard(
                                dims.first, dims.second, headline, subtitle, badge,
                                android.graphics.Color.parseColor("#673AB7"),
                                android.graphics.Color.parseColor("#D81B60")
                            )
                            val (bytes, mime) = ImageEngine.compressBitmap(hiRes, "PNG", 100)
                            val file = FileExportHelper.exportFile(context, "omnikit_social_card.png", bytes)
                            FileExportHelper.shareFile(context, file, mime)
                            Toast.makeText(context, "Rendered ${dims.first}×${dims.second} PNG!", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }
    }
}
