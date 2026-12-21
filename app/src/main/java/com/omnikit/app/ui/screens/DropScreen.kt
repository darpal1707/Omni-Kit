package com.omnikit.app.ui.screens

import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.omnikit.app.data.ToolCatalog
import com.omnikit.app.model.DroppedPayload
import com.omnikit.app.model.ToolDefinition
import com.omnikit.app.ui.components.HoldToConfirmButton
import com.omnikit.app.ui.components.SectionHeader
import com.omnikit.app.ui.components.StaggeredEntrance
import com.omnikit.app.ui.components.UniversalDropZoneCard
import com.omnikit.app.util.FileExportHelper

@Composable
fun DropScreen(
    payload: DroppedPayload?,
    favorites: Set<String>,
    onPickFile: () -> Unit,
    onPasteClipboard: () -> Unit,
    onClearPayload: () -> Unit,
    onOpenTool: (ToolDefinition) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    val suggestions = remember(payload) {
        if (payload == null) emptyList()
        else ToolCatalog.suggestForInput(payload.mimeType, payload.fileName, payload.textContent).second
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(text = "Universal Drop", style = MaterialTheme.typography.headlineLarge)
            Text(
                text = "Pick a file, paste clipboard text, or share from any Android app — OmniKit detects it locally and opens the right tools.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            UniversalDropZoneCard(
                title = if (payload == null) "Drop anything here" else "Drop another file",
                subtitle = "Zero uploads. Files stay strictly in local memory.",
                onPickFile = onPickFile,
                onPasteClipboard = onPasteClipboard
            )
        }

        if (payload != null) {
            item(key = "detected_${payload.fileName}_${payload.sizeBytes}") {
                StaggeredEntrance(index = 0) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoFixHigh,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = "Detected: ${payload.detectedLabel}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                            Text(
                                text = "${payload.fileName} · ${FileExportHelper.formatBytes(payload.sizeBytes)} · ${payload.mimeType}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                            )
                            HoldToConfirmButton(
                                text = "Hold to Remove File",
                                holdingText = "Removing…",
                                confirmedText = "Removed",
                                icon = Icons.Rounded.Close,
                                holdDurationMs = 700,
                                onConfirmed = onClearPayload,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Recommended tools",
                    subtitle = "Tap any tool to launch with your file preloaded"
                )
            }

            itemsIndexed(suggestions, key = { _, t -> t.id }) { idx, tool ->
                StaggeredEntrance(index = idx + 1) {
                    ToolListRow(
                        tool = tool,
                        isFavorite = tool.id in favorites,
                        onOpen = { onOpenTool(tool) },
                        onToggleFavorite = { onToggleFavorite(tool.id) },
                        modifier = Modifier.animateItem(
                            fadeInSpec = tween(200),
                            placementSpec = spring(dampingRatio = 0.8f, stiffness = 380f),
                            fadeOutSpec = tween(150)
                        )
                    )
                }
            }
        } else {
            item {
                Spacer(Modifier.height(4.dp))
                SectionHeader(
                    title = "Popular drop workflows",
                    subtitle = "Or jump straight into a studio"
                )
            }
            items(ToolCatalog.quickActions.take(6), key = { it.id }) { tool ->
                ToolListRow(
                    tool = tool,
                    isFavorite = tool.id in favorites,
                    onOpen = { onOpenTool(tool) },
                    onToggleFavorite = { onToggleFavorite(tool.id) },
                    modifier = Modifier.animateItem()
                )
            }
        }
    }
}
