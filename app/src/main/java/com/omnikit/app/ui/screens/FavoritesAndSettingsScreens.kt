package com.omnikit.app.ui.screens

import android.os.Build
import android.widget.Toast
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.omnikit.app.BuildConfig
import com.omnikit.app.data.ToolCatalog
import com.omnikit.app.data.UserPrefs
import com.omnikit.app.model.ToolDefinition
import com.omnikit.app.ui.components.ElasticSquashSwitch
import com.omnikit.app.ui.components.HoldToConfirmButton
import com.omnikit.app.ui.components.SectionHeader
import com.omnikit.app.ui.components.TapPillGlideSegmentBar
import com.omnikit.app.ui.theme.ElasticMotionMode
import com.omnikit.app.ui.theme.ThemeMode

@Composable
fun FavoritesScreen(
    prefs: UserPrefs,
    onOpenTool: (ToolDefinition) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    val favoriteTools = prefs.favorites.mapNotNull { ToolCatalog.byId[it] }
    val recentTools = prefs.recentToolIds.mapNotNull { ToolCatalog.byId[it] }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(text = "Saved & Recent", style = MaterialTheme.typography.headlineLarge)
            Text(
                text = "Tap the liquid glass heart on any tool to keep it pinned here.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (favoriteTools.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FavoriteBorder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text("No pinned tools yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Tap the liquid heart on any tool card to pin it to your personal toolbox.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            item { SectionHeader(title = "Pinned Favorites (${favoriteTools.size})") }
            items(favoriteTools, key = { "fav_${it.id}" }) { tool ->
                ToolListRow(
                    tool = tool,
                    isFavorite = true,
                    onOpen = { onOpenTool(tool) },
                    onToggleFavorite = { onToggleFavorite(tool.id) },
                    modifier = Modifier.animateItem()
                )
            }
        }

        if (recentTools.isNotEmpty()) {
            item {
                Spacer(Modifier.height(6.dp))
                SectionHeader(title = "Recently Opened")
            }
            items(recentTools.take(12), key = { "rec_${it.id}" }) { tool ->
                ToolListRow(
                    tool = tool,
                    isFavorite = tool.id in prefs.favorites,
                    onOpen = { onOpenTool(tool) },
                    onToggleFavorite = { onToggleFavorite(tool.id) },
                    modifier = Modifier.animateItem()
                )
            }
        }
    }
}

@Composable
fun SettingsScreen(
    prefs: UserPrefs,
    onThemeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onMotionModeChange: (ElasticMotionMode) -> Unit,
    onKeepRecentChange: (Boolean) -> Unit,
    onClearRecentFiles: () -> Unit
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(text = "Settings", style = MaterialTheme.typography.headlineLarge)
            Text(
                text = "Customize theme, motion physics & local storage.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Theme Mode (Tap Pill Glide) + Dynamic Color (Toggle Squash)
        item {
            SettingsCard(title = "Theme Mode") {
                TapPillGlideSegmentBar(
                    options = ThemeMode.entries.map { it.name.lowercase().replaceFirstChar { c -> c.titlecase() } },
                    selectedIndex = ThemeMode.entries.indexOf(prefs.themeMode),
                    onSelect = { idx -> onThemeChange(ThemeMode.entries[idx]) }
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Spacer(Modifier.height(10.dp))
                    SettingsToggleRow(
                        title = "Material You Dynamic Color",
                        subtitle = "Match your Android wallpaper palette automatically",
                        checked = prefs.dynamicColor,
                        onCheckedChange = onDynamicColorChange
                    )
                }
            }
        }

        // Elastic Motion Physics (Tap Pill Glide)
        item {
            SettingsCard(title = "Elastic Spring Physics") {
                TapPillGlideSegmentBar(
                    options = listOf("Expressive", "Balanced", "Calm"),
                    selectedIndex = ElasticMotionMode.entries.indexOf(prefs.motionMode),
                    onSelect = { idx -> onMotionModeChange(ElasticMotionMode.entries[idx]) }
                )
            }
        }

        // Local Storage & Safer Hold-to-Confirm Delete
        item {
            SettingsCard(title = "Local Storage & Safer Deletes") {
                SettingsToggleRow(
                    title = "Remember recent files",
                    subtitle = "Store only local file names & sizes on this device",
                    checked = prefs.keepRecentFiles,
                    onCheckedChange = onKeepRecentChange
                )
                Spacer(Modifier.height(8.dp))
                HoldToConfirmButton(
                    text = "Hold to Clear Recent Files (${prefs.recentFiles.size})",
                    holdingText = "Clearing…",
                    confirmedText = "Cleared!",
                    icon = Icons.Rounded.DeleteOutline,
                    modifier = Modifier.fillMaxWidth(),
                    onConfirmed = {
                        onClearRecentFiles()
                        Toast.makeText(context, "Recent file history cleared", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }

        // Privacy Promise Card
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PrivacyTip,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Text(
                            text = "Verifiable 100% On-Device Privacy",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    Text(
                        text = "OmniKit does not declare android.permission.INTERNET in its manifest. Every image edit, PDF signature, password, invoice, and CSV analysis executes strictly inside Android's local sandbox.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.9f)
                    )
                }
            }
        }

        // App Version Footer
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "OmniKit v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "100% Local · Offline Utility Suite",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleLarge)
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        ElasticSquashSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
