package com.omnikit.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.omnikit.app.data.ToolCatalog
import com.omnikit.app.data.UserPrefs
import com.omnikit.app.model.ToolCategory
import com.omnikit.app.model.ToolDefinition
import com.omnikit.app.ui.components.ElasticCard
import com.omnikit.app.ui.components.ElasticPill
import com.omnikit.app.ui.components.ExpandableSearchPill
import com.omnikit.app.ui.components.FavoriteStarButton
import com.omnikit.app.ui.components.OriginAwareMenuButton
import com.omnikit.app.ui.components.OriginMenuItem
import com.omnikit.app.ui.components.SectionHeader
import com.omnikit.app.ui.components.StaggeredEntrance
import com.omnikit.app.ui.components.UniversalDropZoneCard
import com.omnikit.app.ui.components.VelocityTiltBadge
import com.omnikit.app.util.FileExportHelper

@Composable
fun HomeScreen(
    prefs: UserPrefs,
    onOpenTool: (ToolDefinition) -> Unit,
    onOpenCategory: (ToolCategory) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onPickUniversalFile: () -> Unit,
    onPasteClipboard: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenRecentFile: (String) -> Unit
) {
    val favoriteTools = prefs.favorites.mapNotNull { ToolCatalog.byId[it] }
    var searchExpanded by remember { mutableStateOf(false) }
    var quickQuery by remember { mutableStateOf("") }
    val quickMatches = remember(quickQuery) {
        if (quickQuery.isBlank()) emptyList() else ToolCatalog.search(quickQuery).take(5)
    }

    val ambientTransition = rememberInfiniteTransition(label = "homeAmbient")
    val iconFloatAngle by ambientTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "brandSparkleAngle"
    )
    val heroGlowShift by ambientTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "heroGlowShift"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Top Brand Bar + Velocity-Tilt Offline Badge + Origin-Aware Menu
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.secondary
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "OmniKit",
                            tint = Color.White,
                            modifier = Modifier
                                .size(24.dp)
                                .graphicsLayer { rotationZ = iconFloatAngle }
                        )
                    }
                    Column {
                        Text(
                            text = "OmniKit",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "100% Local · Zero Uploads",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    VelocityTiltBadge(
                        text = "Offline",
                        icon = Icons.Rounded.WifiOff
                    )
                    OriginAwareMenuButton(
                        icon = Icons.Rounded.MoreVert,
                        contentDescription = "Quick Menu",
                        items = listOf(
                            OriginMenuItem("Browse All Tools", Icons.Rounded.Apps, onClick = onOpenSearch),
                            OriginMenuItem("Universal File Drop", Icons.Rounded.UploadFile, onClick = onPickUniversalFile),
                            OriginMenuItem("Elastic UI Lab & Settings", Icons.Rounded.Settings, onClick = onOpenSettings)
                        )
                    )
                }
            }
        }

        // Search, Expand: icon unrolls into live search field and slides aside
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (!searchExpanded) {
                        Text(
                            text = "Tap icon to unroll search",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    ExpandableSearchPill(
                        query = quickQuery,
                        onQueryChange = { quickQuery = it },
                        expanded = searchExpanded,
                        onExpandedChange = { searchExpanded = it },
                        placeholder = "Search ${ToolCatalog.allTools.size} local tools…",
                        modifier = Modifier.weight(1f)
                    )
                }
                AnimatedVisibility(
                    visible = quickMatches.isNotEmpty(),
                    enter = expandVertically() + fadeIn(tween(180)),
                    exit = shrinkVertically() + fadeOut(tween(140))
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        quickMatches.forEach { tool ->
                            ToolListRow(
                                tool = tool,
                                isFavorite = tool.id in prefs.favorites,
                                onOpen = { onOpenTool(tool) },
                                onToggleFavorite = { onToggleFavorite(tool.id) }
                            )
                        }
                    }
                }
            }
        }

        // Expressive Hero Card with subtle drifting specular glow & staggered entrance
        item {
            StaggeredEntrance(index = 0) {
                val glowPrimary = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                val glowSecondary = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f)
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawBehind {
                                val cx = size.width * (0.25f + 0.55f * heroGlowShift)
                                val cy = size.height * (0.2f + 0.35f * (1f - heroGlowShift))
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(glowPrimary, glowSecondary, Color.Transparent),
                                        center = Offset(cx, cy),
                                        radius = size.maxDimension * 0.65f
                                    ),
                                    center = Offset(cx, cy),
                                    radius = size.maxDimension * 0.65f
                                )
                            }
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "NO ACCOUNT · ZERO INTERNET PERMISSION",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Text(
                            text = "Everything you need.\nRight on your device.",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Images, PDFs, Data, Code, Design, Invoices, Security & Media — all processed locally with elastic Material 3 Expressive UI.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        // Universal Drop Zone
        item {
            StaggeredEntrance(index = 1) {
                UniversalDropZoneCard(
                    title = "Drop anything",
                    subtitle = "We'll figure out what it is and match the right tools.",
                    onPickFile = onPickUniversalFile,
                    onPasteClipboard = onPasteClipboard
                )
            }
        }

        // Quick Actions
        item {
            StaggeredEntrance(index = 2) {
                Column {
                    SectionHeader(title = "Quick actions", subtitle = "Jump straight into everyday workflows")
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ToolCatalog.quickActions, key = { it.id }) { tool ->
                            ElasticPill(
                                label = tool.name,
                                selected = false,
                                icon = tool.category.icon,
                                accentColor = tool.category.accent,
                                onClick = { onOpenTool(tool) }
                            )
                        }
                    }
                }
            }
        }

        // Pinned Favorites (if any)
        if (favoriteTools.isNotEmpty()) {
            item {
                SectionHeader(title = "Your pinned tools", subtitle = "Stored privately on this device")
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(favoriteTools, key = { it.id }) { tool ->
                        CompactToolTile(
                            tool = tool,
                            isFavorite = true,
                            onClick = { onOpenTool(tool) },
                            onToggleFavorite = { onToggleFavorite(tool.id) }
                        )
                    }
                }
            }
        }

        // Recent Files (if any)
        if (prefs.recentFiles.isNotEmpty()) {
            item {
                SectionHeader(title = "Recent files", subtitle = "Only names & local references are kept")
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(prefs.recentFiles.take(8), key = { "${it.uriString}_${it.timestampMs}" }) { file ->
                        ElasticCard(
                            onClick = { onOpenRecentFile(file.uriString) },
                            modifier = Modifier.width(210.dp),
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.InsertDriveFile,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = file.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = FileExportHelper.formatBytes(file.sizeBytes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Top 20 Most Used
        item {
            SectionHeader(
                title = "Top 20 Most Used",
                subtitle = "The tools people reach for most on OmniKit",
                actionLabel = "All tools",
                onAction = onOpenSearch
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(ToolCatalog.top20, key = { it.id }) { tool ->
                    ElasticCard(
                        onClick = { onOpenTool(tool) },
                        modifier = Modifier.width(220.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        borderColor = tool.category.accent.copy(alpha = 0.22f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = tool.category.accent.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "#%02d".format(tool.topRank ?: 0),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tool.category.accent,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                            FavoriteStarButton(
                                isFavorite = tool.id in prefs.favorites,
                                onToggle = { onToggleFavorite(tool.id) },
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = tool.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = tool.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = tool.category.icon,
                                contentDescription = null,
                                tint = tool.category.accent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = tool.category.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = tool.category.accent
                            )
                        }
                    }
                }
            }
        }

        // Common Tasks
        item {
            SectionHeader(title = "Common tasks", subtitle = "One-tap presets for frequent conversions")
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ToolCatalog.commonTasks, key = { it.id }) { tool ->
                    ElasticPill(
                        label = tool.name,
                        selected = false,
                        icon = Icons.Rounded.Bolt,
                        accentColor = tool.category.accent,
                        onClick = { onOpenTool(tool) }
                    )
                }
            }
        }

        // Browse All 13 Categories
        item {
            SectionHeader(
                title = "Browse 13 Categories",
                subtitle = "${ToolCatalog.allTools.size} native on-device tools ready offline"
            )
        }

        val pairs = ToolCategory.entries.chunked(2)
        items(pairs.size) { rowIdx ->
            val pair = pairs[rowIdx]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { cat ->
                    CategoryBentoCard(
                        category = cat,
                        toolCount = ToolCatalog.countByCategory(cat),
                        onClick = { onOpenCategory(cat) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CompactToolTile(
    tool: ToolDefinition,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    ElasticCard(
        onClick = onClick,
        modifier = Modifier.width(196.dp),
        containerColor = tool.category.accent.copy(alpha = 0.1f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = tool.category.icon,
                contentDescription = null,
                tint = tool.category.accent,
                modifier = Modifier.size(20.dp)
            )
            FavoriteStarButton(
                isFavorite = isFavorite,
                onToggle = onToggleFavorite,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = tool.name,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = tool.category.title,
            style = MaterialTheme.typography.labelSmall,
            color = tool.category.accent
        )
    }
}

@Composable
private fun CategoryBentoCard(
    category: ToolCategory,
    toolCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ElasticCard(
        onClick = onClick,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        borderColor = category.accent.copy(alpha = 0.24f),
        restingCorner = 24.dp,
        pressedCorner = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(category.accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = category.icon,
                    contentDescription = category.title,
                    tint = category.accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Surface(
                shape = CircleShape,
                color = category.accent.copy(alpha = 0.14f)
            ) {
                Text(
                    text = "$toolCount",
                    style = MaterialTheme.typography.labelMedium,
                    color = category.accent,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = category.title,
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = category.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
