package com.omnikit.app

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.omnikit.app.data.ToolCatalog
import com.omnikit.app.model.ToolDefinition
import com.omnikit.app.ui.OmniKitViewModel
import com.omnikit.app.ui.components.DockDestination
import com.omnikit.app.ui.components.TapPillGlideDock
import com.omnikit.app.ui.screens.DropScreen
import com.omnikit.app.ui.screens.FavoritesScreen
import com.omnikit.app.ui.screens.HomeScreen
import com.omnikit.app.ui.screens.SettingsScreen
import com.omnikit.app.ui.screens.ToolsCatalogScreen
import com.omnikit.app.ui.theme.OmniKitTheme
import com.omnikit.app.ui.tools.ToolWorkspaceScreen
import com.omnikit.app.util.FileExportHelper

class MainActivity : ComponentActivity() {

    private val viewModel: OmniKitViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            val prefs by viewModel.prefs.collectAsStateWithLifecycle()
            OmniKitTheme(
                themeMode = prefs.themeMode,
                dynamicColor = prefs.dynamicColor,
                motionMode = prefs.motionMode
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    OmniKitRootApp(viewModel = viewModel)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            Intent.ACTION_SEND -> {
                val streamUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                when {
                    streamUri != null -> viewModel.handleDroppedUri(streamUri)
                    !sharedText.isNullOrBlank() -> viewModel.handleDroppedText(sharedText)
                }
            }
            Intent.ACTION_VIEW -> {
                intent.data?.let { viewModel.handleDroppedUri(it) }
            }
        }
    }
}

private val MainDockDestinations = listOf(
    DockDestination("home", "Home", Icons.Rounded.Home),
    DockDestination("tools", "Tools", Icons.Rounded.Apps),
    DockDestination("drop", "Drop", Icons.Rounded.UploadFile),
    DockDestination("favorites", "Saved", Icons.Rounded.Star),
    DockDestination("settings", "Settings", Icons.Rounded.Settings)
)

@Composable
private fun OmniKitRootApp(viewModel: OmniKitViewModel) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val droppedPayload by viewModel.droppedPayload.collectAsStateWithLifecycle()

    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: "home"
    val showDock = currentRoute in MainDockDestinations.map { it.route }

    val universalPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            viewModel.handleDroppedUri(uri)
            navController.navigate("drop") { launchSingleTop = true }
        }
    }

    // If an external Android Share intent dropped content, jump straight to Universal Drop
    LaunchedEffect(droppedPayload) {
        if (droppedPayload != null && currentRoute == "home") {
            navController.navigate("drop") { launchSingleTop = true }
        }
    }

    fun openTool(tool: ToolDefinition) {
        viewModel.onToolOpened(tool.id)
        navController.navigate("tool/${tool.id}")
    }

    fun pasteClipboard() {
        val text = FileExportHelper.readClipboardText(context)
        if (text.isNullOrBlank()) {
            Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
        } else {
            viewModel.handleDroppedText(text)
            navController.navigate("drop") { launchSingleTop = true }
        }
    }

    val dockRouteOrder = remember { MainDockDestinations.map { it.route } }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = "home",
            enterTransition = {
                val fromIdx = dockRouteOrder.indexOf(initialState.destination.route)
                val toIdx = dockRouteOrder.indexOf(targetState.destination.route)
                if (fromIdx >= 0 && toIdx >= 0 && fromIdx != toIdx) {
                    val dir = if (toIdx > fromIdx) {
                        AnimatedContentTransitionScope.SlideDirection.Start
                    } else {
                        AnimatedContentTransitionScope.SlideDirection.End
                    }
                    slideIntoContainer(
                        towards = dir,
                        animationSpec = androidx.compose.animation.core.tween(
                            durationMillis = 280,
                            easing = androidx.compose.animation.core.FastOutSlowInEasing
                        ),
                        initialOffset = { (it * 0.14f).toInt() }
                    ) + fadeIn(tween(220))
                } else {
                    fadeIn(tween(220)) + androidx.compose.animation.scaleIn(
                        initialScale = 0.96f,
                        animationSpec = tween(240, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                    )
                }
            },
            exitTransition = {
                val fromIdx = dockRouteOrder.indexOf(initialState.destination.route)
                val toIdx = dockRouteOrder.indexOf(targetState.destination.route)
                if (fromIdx >= 0 && toIdx >= 0 && fromIdx != toIdx) {
                    val dir = if (toIdx > fromIdx) {
                        AnimatedContentTransitionScope.SlideDirection.Start
                    } else {
                        AnimatedContentTransitionScope.SlideDirection.End
                    }
                    slideOutOfContainer(
                        towards = dir,
                        animationSpec = tween(240, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                        targetOffset = { (it * 0.12f).toInt() }
                    ) + fadeOut(tween(180))
                } else {
                    fadeOut(tween(200)) + androidx.compose.animation.scaleOut(
                        targetScale = 0.95f,
                        animationSpec = tween(260, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                    )
                }
            },
            popEnterTransition = {
                fadeIn(tween(220)) + androidx.compose.animation.scaleIn(
                    initialScale = 0.95f,
                    animationSpec = tween(260, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                )
            }
        ) {
            composable("home") {
                HomeScreen(
                    prefs = prefs,
                    onOpenTool = ::openTool,
                    onOpenCategory = { cat ->
                        viewModel.selectCategory(cat)
                        navController.navigate("tools") { launchSingleTop = true }
                    },
                    onOpenSearch = {
                        viewModel.selectCategory(null)
                        navController.navigate("tools") { launchSingleTop = true }
                    },
                    onOpenSettings = {
                        navController.navigate("settings") { launchSingleTop = true }
                    },
                    onPickUniversalFile = { universalPicker.launch("*/*") },
                    onPasteClipboard = ::pasteClipboard,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onOpenRecentFile = { uriStr ->
                        runCatching { viewModel.handleDroppedUri(Uri.parse(uriStr)) }
                        navController.navigate("drop") { launchSingleTop = true }
                    }
                )
            }

            composable("tools") {
                ToolsCatalogScreen(
                    query = searchQuery,
                    selectedCategory = selectedCategory,
                    favorites = prefs.favorites,
                    onQueryChange = viewModel::updateSearchQuery,
                    onCategoryChange = viewModel::selectCategory,
                    onOpenTool = ::openTool,
                    onToggleFavorite = viewModel::toggleFavorite
                )
            }

            composable("drop") {
                DropScreen(
                    payload = droppedPayload,
                    favorites = prefs.favorites,
                    onPickFile = { universalPicker.launch("*/*") },
                    onPasteClipboard = ::pasteClipboard,
                    onClearPayload = viewModel::clearDroppedPayload,
                    onOpenTool = ::openTool,
                    onToggleFavorite = viewModel::toggleFavorite
                )
            }

            composable("favorites") {
                FavoritesScreen(
                    prefs = prefs,
                    onOpenTool = ::openTool,
                    onToggleFavorite = viewModel::toggleFavorite
                )
            }

            composable("settings") {
                SettingsScreen(
                    prefs = prefs,
                    onThemeChange = viewModel::setThemeMode,
                    onDynamicColorChange = viewModel::setDynamicColor,
                    onMotionModeChange = viewModel::setMotionMode,
                    onKeepRecentChange = viewModel::setKeepRecentFiles,
                    onClearRecentFiles = viewModel::clearRecentFiles
                )
            }

            composable(
                route = "tool/{toolId}",
                enterTransition = {
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = tween(300, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                    ) + fadeIn(tween(220))
                },
                popExitTransition = {
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = tween(260, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                    ) + fadeOut(tween(180))
                }
            ) { entry ->
                val toolId = entry.arguments?.getString("toolId").orEmpty()
                val tool = ToolCatalog.byId[toolId] ?: ToolCatalog.allTools.first()
                ToolWorkspaceScreen(
                    tool = tool,
                    isFavorite = tool.id in prefs.favorites,
                    droppedPayload = droppedPayload,
                    onBack = { navController.popBackStack() },
                    onToggleFavorite = { viewModel.toggleFavorite(tool.id) }
                )
            }
        }

        if (showDock) {
            TapPillGlideDock(
                destinations = MainDockDestinations,
                currentRoute = currentRoute,
                onNavigate = { route ->
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}
