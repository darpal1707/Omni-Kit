package com.omnikit.app.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnikit.app.engines.DesignEngine
import com.omnikit.app.model.DroppedPayload
import com.omnikit.app.model.ToolDefinition
import com.omnikit.app.ui.components.CopyShareRow
import com.omnikit.app.ui.components.ElasticPill
import com.omnikit.app.util.FileExportHelper
import kotlin.math.roundToInt

@Composable
fun DesignToolWorkspace(
    tool: ToolDefinition,
    droppedPayload: DroppedPayload?
) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf(tool.mode) }

    val initRgb = remember {
        droppedPayload?.textContent?.let { DesignEngine.parseHex(it) } ?: Triple(103, 58, 183)
    }
    var r by remember { mutableIntStateOf(initRgb.first) }
    var g by remember { mutableIntStateOf(initRgb.second) }
    var b by remember { mutableIntStateOf(initRgb.third) }

    // Secondary color for Gradient / Contrast
    var r2 by remember { mutableIntStateOf(255) }
    var g2 by remember { mutableIntStateOf(143) }
    var b2 by remember { mutableIntStateOf(199) }
    var gradType by remember { mutableStateOf("linear") }
    var gradAngle by remember { mutableIntStateOf(135) }
    var harmony by remember { mutableStateOf("Analogous") }

    // Shadow / Radius / Type Scale / Glass
    var shadowBlur by remember { mutableIntStateOf(24) }
    var shadowY by remember { mutableIntStateOf(12) }
    var tl by remember { mutableIntStateOf(28) }
    var tr by remember { mutableIntStateOf(12) }
    var br by remember { mutableIntStateOf(28) }
    var bl by remember { mutableIntStateOf(12) }
    var basePx by remember { mutableFloatStateOf(16f) }
    var ratio by remember { mutableFloatStateOf(1.25f) }
    var glassAlpha by remember { mutableFloatStateOf(0.22f) }

    val color1 = Color(r, g, b)
    val color2 = Color(r2, g2, b2)
    val formats = remember(r, g, b) { DesignEngine.describeColor(r, g, b) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(
                    listOf(
                        "picker" to "Color Picker",
                        "gradient" to "Gradient",
                        "palette" to "Harmonies",
                        "contrast" to "WCAG Contrast",
                        "shadow" to "Box Shadow",
                        "radius" to "Border Radius",
                        "type_scale" to "Type & Clamp",
                        "glass" to "Glassmorphism",
                        "blindness" to "Color Blindness"
                    )
                ) { (id, lbl) ->
                    ElasticPill(lbl, selected = mode == id, onClick = { mode = id })
                }
            }
        }

        when (mode) {
            "picker" -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(color1),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(formats.hex, style = MaterialTheme.typography.headlineLarge, color = Color.White)
                    }
                }
                item {
                    RgbSlidersCard("Primary Color", r, g, b, { r = it }, { g = it }, { b = it })
                }
                item {
                    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "HEX" to formats.hex,
                                "RGB" to formats.rgb,
                                "HSL" to formats.hsl,
                                "HSV" to formats.hsv,
                                "OKLCH" to formats.oklch,
                                "CMYK" to formats.cmyk
                            ).forEach { (k, v) ->
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { FileExportHelper.copyToClipboard(context, k, v) }
                                        .padding(vertical = 6.dp, horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(k, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                    Text(v, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                                }
                            }
                        }
                    }
                }
            }

            "gradient" -> {
                val hex1 = DesignEngine.toHex(r, g, b)
                val hex2 = DesignEngine.toHex(r2, g2, b2)
                val css = when (gradType) {
                    "radial" -> "background: radial-gradient(circle, $hex1, $hex2);"
                    "conic" -> "background: conic-gradient(from ${gradAngle}deg, $hex1, $hex2, $hex1);"
                    else -> "background: linear-gradient(${gradAngle}deg, $hex1, $hex2);"
                }
                item {
                    val brush = when (gradType) {
                        "radial" -> Brush.radialGradient(listOf(color1, color2))
                        "conic" -> Brush.sweepGradient(listOf(color1, color2, color1))
                        else -> Brush.linearGradient(listOf(color1, color2))
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(28.dp)).background(brush))
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("linear", "radial", "conic").forEach { t ->
                            ElasticPill(t.replaceFirstChar { it.titlecase() }, selected = gradType == t, onClick = { gradType = t })
                        }
                    }
                    Text("Angle: ${gradAngle}°", style = MaterialTheme.typography.labelMedium)
                    Slider(value = gradAngle.toFloat(), onValueChange = { gradAngle = it.roundToInt() }, valueRange = 0f..360f)
                }
                item { RgbSlidersCard("Start Color ($hex1)", r, g, b, { r = it }, { g = it }, { b = it }) }
                item { RgbSlidersCard("End Color ($hex2)", r2, g2, b2, { r2 = it }, { g2 = it }, { b2 = it }) }
                item {
                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(css, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                            CopyShareRow(onCopy = { FileExportHelper.copyToClipboard(context, "CSS Gradient", css) })
                        }
                    }
                }
            }

            "palette" -> {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("Complementary", "Analogous", "Triadic", "Split-Comp", "Shades & Tints")) { h ->
                            ElasticPill(h, selected = harmony == h, onClick = { harmony = h })
                        }
                    }
                }
                item { RgbSlidersCard("Base Color (${formats.hex})", r, g, b, { r = it }, { g = it }, { b = it }) }
                val swatches = DesignEngine.generateHarmony(r, g, b, harmony)
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        swatches.forEach { (sr, sg, sb) ->
                            val hex = DesignEngine.toHex(sr, sg, sb)
                            Column(
                                modifier = Modifier.weight(1f).clickable { FileExportHelper.copyToClipboard(context, "HEX", hex) },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(84.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Color(sr, sg, sb))
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(hex, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            "contrast" -> {
                val res = DesignEngine.contrastRatio(Triple(r, g, b), Triple(r2, g2, b2))
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(26.dp))
                            .background(color2)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${res.ratio}:1", style = MaterialTheme.typography.displayMedium, color = color1)
                            Text("Sample accessible text preview", style = MaterialTheme.typography.titleMedium, color = color1)
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ElasticPill("AA Normal: ${if (res.aaNormal) "PASS" else "FAIL"}", selected = res.aaNormal, onClick = {})
                        ElasticPill("AAA Normal: ${if (res.aaaNormal) "PASS" else "FAIL"}", selected = res.aaaNormal, onClick = {})
                        ElasticPill("AA Large: ${if (res.aaLarge) "PASS" else "FAIL"}", selected = res.aaLarge, onClick = {})
                    }
                }
                item { RgbSlidersCard("Foreground Text", r, g, b, { r = it }, { g = it }, { b = it }) }
                item { RgbSlidersCard("Background Surface", r2, g2, b2, { r2 = it }, { g2 = it }, { b2 = it }) }
            }

            "shadow" -> {
                val css = "box-shadow: 0px ${shadowY}px ${shadowBlur}px rgba(0, 0, 0, 0.22);"
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(140.dp, 90.dp)
                                .shadow(elevation = (shadowBlur / 2).coerceIn(1, 32).dp, shape = RoundedCornerShape(22.dp))
                                .clip(RoundedCornerShape(22.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                            contentAlignment = Alignment.Center
                        ) { Text("Preview", style = MaterialTheme.typography.titleMedium) }
                    }
                }
                item {
                    Text("Blur: ${shadowBlur}px", style = MaterialTheme.typography.labelMedium)
                    Slider(value = shadowBlur.toFloat(), onValueChange = { shadowBlur = it.roundToInt() }, valueRange = 2f..64f)
                    Text("Offset Y: ${shadowY}px", style = MaterialTheme.typography.labelMedium)
                    Slider(value = shadowY.toFloat(), onValueChange = { shadowY = it.roundToInt() }, valueRange = 0f..40f)
                    CopyShareRow(onCopy = { FileExportHelper.copyToClipboard(context, "Box Shadow", css) })
                }
            }

            "radius" -> {
                val css = "border-radius: ${tl}px ${tr}px ${br}px ${bl}px;"
                item {
                    Box(Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(190.dp, 120.dp)
                                .clip(RoundedCornerShape(tl.dp, tr.dp, br.dp, bl.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) { Text(css, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(12.dp)) }
                    }
                }
                item {
                    Text("Top-Left: ${tl}px"); Slider(tl.toFloat(), { tl = it.roundToInt() }, valueRange = 0f..64f)
                    Text("Top-Right: ${tr}px"); Slider(tr.toFloat(), { tr = it.roundToInt() }, valueRange = 0f..64f)
                    Text("Bottom-Right: ${br}px"); Slider(br.toFloat(), { br = it.roundToInt() }, valueRange = 0f..64f)
                    Text("Bottom-Left: ${bl}px"); Slider(bl.toFloat(), { bl = it.roundToInt() }, valueRange = 0f..64f)
                    CopyShareRow(onCopy = { FileExportHelper.copyToClipboard(context, "Border Radius", css) })
                }
            }

            "type_scale" -> {
                val scale = DesignEngine.modularTypeScale(basePx.toDouble(), ratio.toDouble())
                val clampCss = DesignEngine.cssClamp(basePx.toDouble(), basePx * ratio * 1.5)
                item {
                    Text("Base: ${basePx.roundToInt()}px · Ratio: %.2f".format(ratio), style = MaterialTheme.typography.titleSmall)
                    Slider(basePx, { basePx = it }, valueRange = 12f..24f)
                    Slider(ratio, { ratio = it }, valueRange = 1.1f..1.6f)
                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Fluid CSS Clamp:", style = MaterialTheme.typography.labelMedium)
                            Text(clampCss, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                            CopyShareRow(onCopy = { FileExportHelper.copyToClipboard(context, "CSS Clamp", clampCss) })
                        }
                    }
                }
                items(scale.reversed()) { (name, px) ->
                    Text("$name (${px}px)", fontSize = px.toFloat().coerceIn(11f, 38f).sp)
                }
            }

            "glass" -> {
                val css = "background: rgba(255, 255, 255, %.2f);\nbackdrop-filter: blur(16px);\nborder: 1px solid rgba(255, 255, 255, 0.3);".format(glassAlpha)
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(Brush.linearGradient(listOf(color1, color2))),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.8f)
                                .height(110.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color.White.copy(alpha = glassAlpha))
                                .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(22.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Glass Surface", style = MaterialTheme.typography.titleLarge, color = Color.White)
                        }
                    }
                    Slider(glassAlpha, { glassAlpha = it }, valueRange = 0.08f..0.65f)
                    CopyShareRow(onCopy = { FileExportHelper.copyToClipboard(context, "Glass CSS", css) })
                }
            }

            "blindness" -> {
                item { RgbSlidersCard("Test Color (${formats.hex})", r, g, b, { r = it }, { g = it }, { b = it }) }
                items(listOf("Normal", "Protanopia", "Deuteranopia", "Tritanopia", "Achromatopsia")) { sim ->
                    val (sr, sg, sb) = DesignEngine.simulateColorBlindness(r, g, b, sim)
                    val hex = DesignEngine.toHex(sr, sg, sb)
                    Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(Modifier.size(36.dp).clip(CircleShape).background(Color(sr, sg, sb)))
                                Text(sim, style = MaterialTheme.typography.titleSmall)
                            }
                            Text(hex, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RgbSlidersCard(
    title: String,
    r: Int, g: Int, b: Int,
    onR: (Int) -> Unit, onG: (Int) -> Unit, onB: (Int) -> Unit
) {
    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text("R: $r", style = MaterialTheme.typography.labelSmall)
            Slider(r.toFloat(), { onR(it.roundToInt()) }, valueRange = 0f..255f)
            Text("G: $g", style = MaterialTheme.typography.labelSmall)
            Slider(g.toFloat(), { onG(it.roundToInt()) }, valueRange = 0f..255f)
            Text("B: $b", style = MaterialTheme.typography.labelSmall)
            Slider(b.toFloat(), { onB(it.roundToInt()) }, valueRange = 0f..255f)
        }
    }
}
