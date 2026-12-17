package com.omnikit.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.omnikit.app.data.ToolCatalog
import com.omnikit.app.data.UserPrefs
import com.omnikit.app.model.DroppedPayload
import com.omnikit.app.ui.components.DockDestination
import com.omnikit.app.ui.components.TapPillGlideDock
import com.omnikit.app.ui.screens.DropScreen
import com.omnikit.app.ui.screens.HomeScreen
import com.omnikit.app.ui.screens.SettingsScreen
import com.omnikit.app.ui.screens.ToolsCatalogScreen
import com.omnikit.app.ui.theme.ElasticMotionMode
import com.omnikit.app.ui.theme.OmniKitTheme
import com.omnikit.app.ui.theme.ThemeMode
import com.omnikit.app.ui.tools.ToolWorkspaceScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xhdpi")
class OmniKitScreenshotCaptureTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val outDir = File(System.getProperty("omnikit.screenshotDir") ?: "build/screenshots").apply {
        mkdirs()
    }

    private val dockItems = listOf(
        DockDestination("home", "Home", Icons.Rounded.Home),
        DockDestination("tools", "Tools", Icons.Rounded.Apps),
        DockDestination("drop", "Drop", Icons.Rounded.UploadFile),
        DockDestination("favorites", "Saved", Icons.Rounded.Star),
        DockDestination("settings", "Settings", Icons.Rounded.Settings)
    )

    private val samplePrefs = UserPrefs(
        favorites = setOf("photo_editor", "merge_pdf", "password_generator", "qr_generator"),
        recentToolIds = listOf("photo_editor", "csv_studio", "regex_tester", "invoice_generator"),
        themeMode = ThemeMode.LIGHT,
        dynamicColor = false,
        motionMode = ElasticMotionMode.EXPRESSIVE
    )

    private fun renderAndSave(
        fileName: String,
        themeMode: ThemeMode = ThemeMode.LIGHT,
        activeDockRoute: String? = null,
        content: @Composable () -> Unit
    ) {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            OmniKitTheme(
                themeMode = themeMode,
                dynamicColor = false,
                motionMode = ElasticMotionMode.EXPRESSIVE
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        content()
                        if (activeDockRoute != null) {
                            TapPillGlideDock(
                                destinations = dockItems,
                                currentRoute = activeDockRoute,
                                onNavigate = {},
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }
                }
            }
        }
        // Step Compose clock forward so entrance & liquid-heart animations settle cleanly
        repeat(6) {
            composeRule.mainClock.advanceTimeBy(120L)
            Shadows.shadowOf(Looper.getMainLooper()).idle()
        }

        val decor = composeRule.activity.window.decorView
        val w = decor.width.coerceAtLeast(824)
        val h = decor.height.coerceAtLeast(1830)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        composeRule.runOnUiThread {
            decor.draw(Canvas(bmp))
        }
        val file = File(outDir, fileName)
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        assert(file.exists() && file.length() > 5_000L) { "Screenshot $fileName failed to write" }
    }

    @Test
    fun captureHomeLight() {
        renderAndSave("01_home_light.png", ThemeMode.LIGHT, activeDockRoute = "home") {
            HomeScreen(
                prefs = samplePrefs,
                onOpenTool = {},
                onOpenCategory = {},
                onOpenSearch = {},
                onOpenSettings = {},
                onPickUniversalFile = {},
                onPasteClipboard = {},
                onToggleFavorite = {},
                onOpenRecentFile = {}
            )
        }
    }

    @Test
    fun captureHomeDark() {
        renderAndSave("02_home_dark.png", ThemeMode.DARK, activeDockRoute = "home") {
            HomeScreen(
                prefs = samplePrefs,
                onOpenTool = {},
                onOpenCategory = {},
                onOpenSearch = {},
                onOpenSettings = {},
                onPickUniversalFile = {},
                onPasteClipboard = {},
                onToggleFavorite = {},
                onOpenRecentFile = {}
            )
        }
    }

    @Test
    fun captureToolsCatalog() {
        renderAndSave("03_tools_catalog.png", ThemeMode.LIGHT, activeDockRoute = "tools") {
            ToolsCatalogScreen(
                query = "",
                selectedCategory = null,
                favorites = samplePrefs.favorites,
                onQueryChange = {},
                onCategoryChange = {},
                onOpenTool = {},
                onToggleFavorite = {}
            )
        }
    }

    @Test
    fun captureUniversalDropDetected() {
        renderAndSave("04_universal_drop.png", ThemeMode.LIGHT, activeDockRoute = "drop") {
            DropScreen(
                payload = DroppedPayload(
                    uriString = null,
                    fileName = "quarterly_sales.csv",
                    mimeType = "text/csv",
                    sizeBytes = 48_320L,
                    textContent = "id,city,revenue\n1,Paris,4200\n2,Tokyo,7800",
                    detectedLabel = "CSV Spreadsheet"
                ),
                favorites = samplePrefs.favorites,
                onPickFile = {},
                onPasteClipboard = {},
                onClearPayload = {},
                onOpenTool = {},
                onToggleFavorite = {}
            )
        }
    }

    @Test
    fun captureSettingsAndElasticLab() {
        renderAndSave("05_settings_elastic_lab.png", ThemeMode.LIGHT, activeDockRoute = "settings") {
            SettingsScreen(
                prefs = samplePrefs,
                onThemeChange = {},
                onDynamicColorChange = {},
                onMotionModeChange = {},
                onKeepRecentChange = {},
                onClearRecentFiles = {}
            )
        }
    }

    @Test
    fun captureDesignGradientStudio() {
        val tool = ToolCatalog.byId.getValue("gradient_generator")
        renderAndSave("06_design_gradient.png", ThemeMode.DARK) {
            ToolWorkspaceScreen(
                tool = tool,
                isFavorite = true,
                droppedPayload = null,
                onBack = {},
                onToggleFavorite = {}
            )
        }
    }

    @Test
    fun captureUtilityQrAndCalc() {
        val tool = ToolCatalog.byId.getValue("qr_generator")
        renderAndSave("07_utility_qr_code.png", ThemeMode.LIGHT) {
            ToolWorkspaceScreen(
                tool = tool,
                isFavorite = true,
                droppedPayload = null,
                onBack = {},
                onToggleFavorite = {}
            )
        }
    }

    @Test
    fun captureDataCsvCharts() {
        val tool = ToolCatalog.byId.getValue("csv_charts")
        renderAndSave("08_data_csv_charts.png", ThemeMode.DARK) {
            ToolWorkspaceScreen(
                tool = tool,
                isFavorite = false,
                droppedPayload = null,
                onBack = {},
                onToggleFavorite = {}
            )
        }
    }

    @Test
    fun captureSecurityTotp() {
        val tool = ToolCatalog.byId.getValue("totp_generator")
        renderAndSave("09_security_totp.png", ThemeMode.DARK) {
            ToolWorkspaceScreen(
                tool = tool,
                isFavorite = true,
                droppedPayload = null,
                onBack = {},
                onToggleFavorite = {}
            )
        }
    }

    @Test
    fun captureDevDiffChecker() {
        val tool = ToolCatalog.byId.getValue("diff_checker")
        renderAndSave("10_dev_diff_checker.png", ThemeMode.LIGHT) {
            ToolWorkspaceScreen(
                tool = tool,
                isFavorite = false,
                droppedPayload = null,
                onBack = {},
                onToggleFavorite = {}
            )
        }
    }

    @Test
    fun verifyChartPdfAndPngExport() {
        val csv = "id,city,revenue,orders\n1,Paris,4200,32\n2,Oslo,3100,21\n3,Rome,5400,45\n4,Tokyo,7800,64\n5,Austin,4950,39"
        val table = com.omnikit.app.engines.DataEngine.parseCsv(csv)
        val req = com.omnikit.app.engines.ChartExportRequest(
            title = "City Revenue Snapshot",
            chartKind = com.omnikit.app.engines.ChartKind.BAR,
            table = table,
            labelCol = 1,
            valueCol = 2,
            includeDataSnapshot = true
        )
        val pdfBytes = com.omnikit.app.engines.ChartExportEngine.exportPdf(req)
        assert(pdfBytes.size > 1_000 && String(pdfBytes, 0, 4) == "%PDF") { "Valid PDF header expected" }

        val pngBytes = com.omnikit.app.engines.ChartExportEngine.exportPng(req)
        assert(pngBytes.size > 10_000) { "PNG chart snapshot must be non-empty" }
        File(outDir, "11_exported_chart_report_png.png").writeBytes(pngBytes)
    }
}
