package com.omnikit.app.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.omnikit.app.model.DroppedPayload
import com.omnikit.app.model.ToolDefinition
import com.omnikit.app.model.ToolWorkspace
import com.omnikit.app.ui.components.LiquidHeartButton
import com.omnikit.app.ui.components.OriginAwareMenuButton
import com.omnikit.app.ui.components.OriginMenuItem
import com.omnikit.app.util.FileExportHelper

@Composable
fun ToolWorkspaceScreen(
    tool: ToolDefinition,
    isFavorite: Boolean,
    droppedPayload: DroppedPayload?,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        // Expressive Top Header with Liquid Heart + Origin-Aware Menu
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tool.name,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = tool.category.accent.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = tool.category.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = tool.category.accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = "100% Local",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            LiquidHeartButton(
                isFavorite = isFavorite,
                onToggle = onToggleFavorite
            )
            OriginAwareMenuButton(
                icon = Icons.Rounded.MoreVert,
                contentDescription = "Tool menu",
                items = listOf(
                    OriginMenuItem(
                        label = if (isFavorite) "Unfavorite Tool" else "Favorite Tool",
                        icon = Icons.Rounded.Favorite,
                        onClick = onToggleFavorite
                    ),
                    OriginMenuItem(
                        label = "Copy Tool Summary",
                        icon = Icons.Rounded.ContentCopy,
                        onClick = {
                            FileExportHelper.copyToClipboard(
                                context,
                                tool.name,
                                "${tool.name} (${tool.category.title}) — ${tool.description}"
                            )
                        }
                    ),
                    OriginMenuItem(
                        label = "Share Tool Info",
                        icon = Icons.Rounded.Share,
                        onClick = {
                            FileExportHelper.shareText(
                                context,
                                "Using ${tool.name} locally on OmniKit for Android: ${tool.description}"
                            )
                        }
                    )
                )
            )
        }

        // Dispatch to dedicated native workspace
        when (tool.workspace) {
            ToolWorkspace.IMAGE -> ImageToolWorkspace(tool, droppedPayload)
            ToolWorkspace.PDF -> PdfToolWorkspace(tool, droppedPayload)
            ToolWorkspace.DATA -> DataToolWorkspace(tool, droppedPayload)
            ToolWorkspace.DEVELOPER -> DevToolWorkspace(tool, droppedPayload)
            ToolWorkspace.TEXT -> TextToolWorkspace(tool, droppedPayload)
            ToolWorkspace.DESIGN -> DesignToolWorkspace(tool, droppedPayload)
            ToolWorkspace.CAREER -> CareerResumeWorkspace(tool)
            ToolWorkspace.FILES -> FilesToolWorkspace(tool, droppedPayload)
            ToolWorkspace.UTILITIES -> UtilityToolWorkspace(tool, droppedPayload)
            ToolWorkspace.BUSINESS -> BusinessToolWorkspace(tool)
            ToolWorkspace.SOCIAL -> SocialToolWorkspace(tool, droppedPayload)
            ToolWorkspace.SECURITY -> SecurityToolWorkspace(tool, droppedPayload)
            ToolWorkspace.MEDIA -> MediaToolWorkspace(tool, droppedPayload)
        }
    }
}
