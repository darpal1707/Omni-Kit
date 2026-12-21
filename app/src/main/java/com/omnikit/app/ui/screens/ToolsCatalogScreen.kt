package com.omnikit.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.omnikit.app.data.ToolCatalog
import com.omnikit.app.model.ToolCategory
import com.omnikit.app.model.ToolDefinition
import com.omnikit.app.ui.components.ElasticCard
import com.omnikit.app.ui.components.ElasticPill
import com.omnikit.app.ui.components.ExpandableSearchPill
import com.omnikit.app.ui.components.FavoriteStarButton
import com.omnikit.app.ui.components.RollingTickerText

@Composable
fun ToolsCatalogScreen(
    query: String,
    selectedCategory: ToolCategory?,
    favorites: Set<String>,
    onQueryChange: (String) -> Unit,
    onCategoryChange: (ToolCategory?) -> Unit,
    onOpenTool: (ToolDefinition) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    var searchExpanded by remember { mutableStateOf(query.isNotEmpty()) }
    val results = remember(query, selectedCategory) {
        ToolCatalog.search(query, selectedCategory)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (!searchExpanded) {
                    AnimatedContent(
                        targetState = selectedCategory?.title ?: "All Tools",
                        transitionSpec = {
                            (slideInVertically(tween(220)) { it / 3 } + fadeIn(tween(200))) togetherWith
                                (slideOutVertically(tween(160)) { -it / 3 } + fadeOut(tween(140)))
                        },
                        label = "catalogTitle"
                    ) { heading ->
                        Text(
                            text = heading,
                            style = MaterialTheme.typography.headlineLarge
                        )
                    }
                }
                ExpandableSearchPill(
                    query = query,
                    onQueryChange = onQueryChange,
                    expanded = searchExpanded,
                    onExpandedChange = { searchExpanded = it },
                    placeholder = "Search ${ToolCatalog.allTools.size} local tools…",
                    modifier = Modifier.weight(1f)
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    ElasticPill(
                        label = "All",
                        badge = "${ToolCatalog.allTools.size}",
                        selected = selectedCategory == null,
                        onClick = { onCategoryChange(null) }
                    )
                }
                items(ToolCategory.entries, key = { it.id }) { cat ->
                    ElasticPill(
                        label = cat.title,
                        badge = "${ToolCatalog.countByCategory(cat)}",
                        icon = cat.icon,
                        selected = selectedCategory == cat,
                        accentColor = cat.accent,
                        onClick = { onCategoryChange(if (selectedCategory == cat) null else cat) }
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                RollingTickerText(
                    text = "${results.size} tools available offline",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }

            items(results, key = { it.id }) { tool ->
                ToolListRow(
                    tool = tool,
                    isFavorite = tool.id in favorites,
                    onOpen = { onOpenTool(tool) },
                    onToggleFavorite = { onToggleFavorite(tool.id) },
                    modifier = Modifier.animateItem(
                        fadeInSpec = tween(200),
                        placementSpec = spring(dampingRatio = 0.82f, stiffness = 380f),
                        fadeOutSpec = tween(160)
                    )
                )
            }
        }
    }
}

@Composable
fun ToolListRow(
    tool: ToolDefinition,
    isFavorite: Boolean,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    ElasticCard(
        onClick = onOpen,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        borderColor = tool.category.accent.copy(alpha = 0.18f),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(tool.category.accent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tool.category.icon,
                    contentDescription = null,
                    tint = tool.category.accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tool.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = tool.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            FavoriteStarButton(
                isFavorite = isFavorite,
                onToggle = onToggleFavorite
            )
        }
    }
}
