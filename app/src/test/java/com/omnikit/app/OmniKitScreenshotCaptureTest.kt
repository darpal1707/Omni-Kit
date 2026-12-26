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
    fun captureSecurityPasswordGenerator() {
        renderAndSave("18_security_password_gen.png", ThemeMode.DARK) {
            com.omnikit.app.ui.tools.PasswordGeneratorWorkspace(initialTabOverride = 0)
        }
    }

    @Test
    fun captureSecurityPassphraseGenerator() {
        renderAndSave("19_security_passphrase_gen.png", ThemeMode.DARK) {
            com.omnikit.app.ui.tools.PasswordGeneratorWorkspace(initialTabOverride = 1)
        }
    }

    @Test
    fun captureSecurityUsernameGenerator() {
        renderAndSave("20_security_username_gen.png", ThemeMode.DARK) {
            com.omnikit.app.ui.tools.PasswordGeneratorWorkspace(initialTabOverride = 2)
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

    private fun createSyntheticPdfPageBitmap(
        pageNumber: Int,
        title: String,
        accentColor: Int
    ): Bitmap {
        val w = 360
        val h = 480
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(android.graphics.Color.WHITE)

        val headerPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = android.graphics.Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, w.toFloat(), 88f, headerPaint)

        val titlePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 24f
            isFakeBoldText = true
        }
        canvas.drawText("OmniKit Report • P$pageNumber", 22f, 40f, titlePaint)
        val subPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(230, 255, 255, 255)
            textSize = 18f
        }
        canvas.drawText(title, 22f, 68f, subPaint)

        val linePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(215, 220, 232)
            style = android.graphics.Paint.Style.FILL
        }
        val darkLinePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(160, 170, 190)
            style = android.graphics.Paint.Style.FILL
        }
        for (row in 0 until 7) {
            val y = 116f + row * 30f
            val widthRatio = if (row % 3 == 2) 0.62f else 0.86f
            canvas.drawRoundRect(
                22f,
                y,
                22f + (w - 44f) * widthRatio,
                y + 12f,
                6f,
                6f,
                if (row == 0 || row == 4) darkLinePaint else linePaint
            )
        }

        // Mini visual chart block at bottom of page
        val cardPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(244, 246, 252)
            style = android.graphics.Paint.Style.FILL
        }
        canvas.drawRoundRect(22f, 336f, w - 22f, 434f, 12f, 12f, cardPaint)
        val barHeights = listOf(42f, 66f, 52f, 78f, 60f)
        barHeights.forEachIndexed { idx, bh ->
            val bx = 46f + idx * 54f
            val hScaled = bh * (0.7f + (pageNumber % 3) * 0.14f)
            canvas.drawRoundRect(bx, 420f - hScaled, bx + 30f, 420f, 6f, 6f, headerPaint)
        }

        val footerPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(130, 138, 155)
            textSize = 15f
        }
        canvas.drawText("Page $pageNumber of 4", w - 114f, h - 18f, footerPaint)
        return bmp
    }

    @Test
    fun capturePdfSplitPageSelector() {
        val tool = ToolCatalog.byId.getValue("split_pdf")
        val mockPages = listOf(
            createSyntheticPdfPageBitmap(1, "Executive Summary", android.graphics.Color.rgb(103, 58, 183)),
            createSyntheticPdfPageBitmap(2, "Draft Appendix (Remove)", android.graphics.Color.rgb(198, 40, 40)),
            createSyntheticPdfPageBitmap(3, "Revenue Metrics", android.graphics.Color.rgb(0, 137, 123)),
            createSyntheticPdfPageBitmap(4, "Sign-Off & Notes", android.graphics.Color.rgb(21, 101, 192))
        )
        renderAndSave("12_pdf_split_pages.png", ThemeMode.LIGHT) {
            androidx.compose.foundation.layout.Column(modifier = Modifier.fillMaxSize()) {
                androidx.compose.material3.Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    androidx.compose.foundation.layout.Column(
                        modifier = Modifier
                            .fillMaxSize(0f)
                    ) {}
                }
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier.weight(1f)
                ) {
                    com.omnikit.app.ui.tools.PdfToolWorkspace(
                        tool = tool,
                        droppedPayload = null,
                        previewThumbnailsOverride = mockPages,
                        initialRemovedPages = setOf(2)
                    )
                }
            }
        }
    }

    @Test
    fun capturePdfStudioPageActions() {
        val sampleUri = android.net.Uri.parse("content://omnikit/commander_guide.pdf")
        val mockStudioPages = listOf(
            com.omnikit.app.engines.PdfStudioPage(
                uid = "p1",
                source = com.omnikit.app.engines.PdfStudioPageSource.FromPdf(sampleUri, 0, "Commander Guide to Personal Ops.pdf"),
                previewBitmap = createSyntheticPdfPageBitmap(1, "Executive Summary", android.graphics.Color.rgb(103, 58, 183))
            ),
            com.omnikit.app.engines.PdfStudioPage(
                uid = "p2",
                source = com.omnikit.app.engines.PdfStudioPageSource.FromPdf(sampleUri, 1, "Commander Guide to Personal Ops.pdf"),
                previewBitmap = createSyntheticPdfPageBitmap(2, "Operations Guide", android.graphics.Color.rgb(0, 137, 123))
            ),
            com.omnikit.app.engines.PdfStudioPage(
                uid = "p3",
                source = com.omnikit.app.engines.PdfStudioPageSource.FromPdf(sampleUri, 2, "Commander Guide to Personal Ops.pdf"),
                previewBitmap = createSyntheticPdfPageBitmap(3, "Q4 Benchmarks", android.graphics.Color.rgb(21, 101, 192))
            ),
            com.omnikit.app.engines.PdfStudioPage(
                uid = "p4",
                source = com.omnikit.app.engines.PdfStudioPageSource.FromPdf(sampleUri, 3, "Commander Guide to Personal Ops.pdf"),
                previewBitmap = createSyntheticPdfPageBitmap(4, "Appendix & Sign-Off", android.graphics.Color.rgb(216, 27, 96))
            )
        )
        val mockDocs = listOf(
            com.omnikit.app.engines.StudioDocEntry(
                id = "doc1",
                name = "Commander Guide to Personal Ops.pdf",
                pageCount = 4,
                sizeBytes = 581 * 1024L
            )
        )
        renderAndSave("13_pdf_studio_page_actions.png", ThemeMode.LIGHT) {
            com.omnikit.app.ui.tools.PdfStudioWorkspace(
                droppedPayload = null,
                previewPagesOverride = mockStudioPages,
                previewDocsOverride = mockDocs,
                initialSelectedIds = setOf("p1")
            )
        }
    }

    @Test
    fun captureImagesToPdfPreview() {
        val sampleUri = android.net.Uri.parse("content://omnikit/receipt_01.jpg")
        val mockItems = listOf(
            com.omnikit.app.ui.tools.ImagePdfPreviewItem(
                id = "img1",
                uri = sampleUri,
                displayName = "Receipt_01.jpg",
                bitmap = createSyntheticPdfPageBitmap(1, "Invoice Scan #104", android.graphics.Color.rgb(103, 58, 183))
            ),
            com.omnikit.app.ui.tools.ImagePdfPreviewItem(
                id = "img2",
                uri = sampleUri,
                displayName = "Whiteboard_Notes.png",
                bitmap = createSyntheticPdfPageBitmap(2, "Sprint Architecture", android.graphics.Color.rgb(0, 137, 123)),
                rotationDeg = 90
            ),
            com.omnikit.app.ui.tools.ImagePdfPreviewItem(
                id = "img3",
                uri = sampleUri,
                displayName = "Contract_Page3.jpg",
                bitmap = createSyntheticPdfPageBitmap(3, "Signed Terms", android.graphics.Color.rgb(21, 101, 192))
            )
        )
        renderAndSave("14_images_to_pdf_preview.png", ThemeMode.LIGHT) {
            com.omnikit.app.ui.tools.ImagesToPdfWorkspace(
                droppedPayload = null,
                previewItemsOverride = mockItems,
                initialFileNameOverride = "Receipt_01_pdf.pdf"
            )
        }
    }

    @Test
    fun captureRotatePdfPagesIndividual() {
        val tool = ToolCatalog.byId.getValue("rotate_pdf_pages")
        val mockPages = listOf(
            createSyntheticPdfPageBitmap(1, "Cover Sheet", android.graphics.Color.rgb(103, 58, 183)),
            createSyntheticPdfPageBitmap(2, "Scanned Chart", android.graphics.Color.rgb(0, 137, 123)),
            createSyntheticPdfPageBitmap(3, "Sideways Table", android.graphics.Color.rgb(21, 101, 192)),
            createSyntheticPdfPageBitmap(4, "Sign-Off", android.graphics.Color.rgb(216, 27, 96))
        )
        renderAndSave("15_pdf_rotate_individual.png", ThemeMode.LIGHT) {
            com.omnikit.app.ui.tools.PdfToolWorkspace(
                tool = tool,
                droppedPayload = null,
                previewThumbnailsOverride = mockPages,
                initialPageRotations = mapOf(2 to 90, 3 to 270)
            )
        }
    }

    @Test
    fun captureAtsResumeBuilderEmptyForm() {
        val tool = ToolCatalog.byId.getValue("resume_builder")
        renderAndSave("16_ats_resume_builder.png", ThemeMode.LIGHT) {
            com.omnikit.app.ui.tools.CareerResumeWorkspace(
                tool = tool,
                initialRequestOverride = null,
                initialTabOverride = 0
            )
        }
    }

    @Test
    fun captureAtsResumePdfPreview() {
        val tool = ToolCatalog.byId.getValue("resume_builder")
        val sampleReq = com.omnikit.app.engines.ResumeRequest(
            fullName = "Jordan Taylor",
            roleTitle = "Senior Android Engineer",
            contactLine = "jordan@example.com | (555) 234-5678 | Austin, TX | github.com/jtaylor",
            summary = "Product-focused Android engineer specializing in Jetpack Compose, offline-first media pipelines, and high-reliability mobile architectures.",
            experiences = listOf(
                com.omnikit.app.engines.ResumeExperienceItem(
                    id = "exp_1",
                    title = "Staff Android Engineer",
                    company = "PixelCraft Labs",
                    startMonth = "Mar",
                    startYear = "2022",
                    isPresent = true,
                    description = "- Architected on-device PDF and media processing pipelines serving 2M+ users.\n- Reduced cold startup time by 38% and maintained 99.96% crash-free sessions."
                ),
                com.omnikit.app.engines.ResumeExperienceItem(
                    id = "exp_2",
                    title = "Android Engineer",
                    company = "Nimbus Systems",
                    startMonth = "Jun",
                    startYear = "2019",
                    endMonth = "Feb",
                    endYear = "2022",
                    description = "- Led migration of core checkout and catalog screens to Jetpack Compose.\n- Built automated visual regression testing suite across 40+ UI components."
                )
            ),
            educations = listOf(
                com.omnikit.app.engines.ResumeEducationItem(
                    id = "edu_1",
                    degree = "B.S. Computer Science",
                    institution = "University of Texas at Austin",
                    startMonth = "Sep",
                    startYear = "2015",
                    endMonth = "May",
                    endYear = "2019",
                    details = "GPA 3.88 | Dean's Honors List"
                )
            ),
            skills = "Kotlin, Jetpack Compose, Material 3, Android SDK, Coroutines, Room, SQLite, PDFBox, CI/CD, Git",
            accentHex = "#1E3A8A"
        )
        renderAndSave("17_ats_resume_pdf_preview.png", ThemeMode.LIGHT) {
            com.omnikit.app.ui.tools.CareerResumeWorkspace(
                tool = tool,
                initialRequestOverride = sampleReq,
                initialTabOverride = 1
            )
        }
    }

    @Test
    fun atsResumePdfGenerationProducesSelectableText() {
        com.tom_roush.pdfbox.android.PDFBoxResourceLoader.init(composeRule.activity.applicationContext)
        val req = com.omnikit.app.engines.ResumeRequest(
            fullName = "Jordan Taylor",
            roleTitle = "Senior Android Engineer",
            contactLine = "jordan@example.com | Austin, TX",
            summary = "Offline-first Android engineer focused on Jetpack Compose and performance.",
            experiences = listOf(
                com.omnikit.app.engines.ResumeExperienceItem(
                    id = "e1",
                    title = "Staff Mobile Engineer",
                    company = "Acme Corp",
                    startMonth = "Mar",
                    startYear = "2022",
                    isPresent = true,
                    description = "- Architected local PDF studio serving 2M users.\n- Cut cold start latency by 38%."
                ),
                com.omnikit.app.engines.ResumeExperienceItem(
                    id = "e2",
                    title = "Android Developer",
                    company = "Nimbus Labs",
                    startMonth = "Jun",
                    startYear = "2019",
                    endMonth = "Feb",
                    endYear = "2022",
                    description = "- Migrated legacy views to Jetpack Compose."
                )
            ),
            educations = listOf(
                com.omnikit.app.engines.ResumeEducationItem(
                    id = "ed1",
                    degree = "M.S. Computer Science",
                    institution = "State Tech",
                    startMonth = "Sep",
                    startYear = "2017",
                    endMonth = "May",
                    endYear = "2019",
                    details = "GPA 3.92"
                ),
                com.omnikit.app.engines.ResumeEducationItem(
                    id = "ed2",
                    degree = "B.S. Software Engineering",
                    institution = "Metro University",
                    startMonth = "Sep",
                    startYear = "2013",
                    endMonth = "May",
                    endYear = "2017"
                )
            ),
            skills = "Kotlin, Jetpack Compose, Material 3, PDFBox, CI/CD"
        )

        val previewPages = com.omnikit.app.engines.PdfEngine.renderResumePreviewPages(req)
        org.junit.Assert.assertTrue(previewPages.isNotEmpty())
        org.junit.Assert.assertEquals(794, previewPages.first().width)

        val pdfBytes = com.omnikit.app.engines.PdfEngine.generateResumePdf(req)
        org.junit.Assert.assertEquals("%PDF-", String(pdfBytes.copyOfRange(0, 5)))

        com.tom_roush.pdfbox.pdmodel.PDDocument.load(pdfBytes).use { doc ->
            org.junit.Assert.assertTrue(doc.numberOfPages >= 1)
            val extracted = com.tom_roush.pdfbox.text.PDFTextStripper().getText(doc)
            org.junit.Assert.assertTrue(extracted.contains("Jordan Taylor"))
            org.junit.Assert.assertTrue(extracted.contains("Staff Mobile Engineer"))
            org.junit.Assert.assertTrue(extracted.contains("Mar 2022 - Present"))
            org.junit.Assert.assertTrue(extracted.contains("Nimbus Labs"))
            org.junit.Assert.assertTrue(extracted.contains("Jun 2019 - Feb 2022"))
            org.junit.Assert.assertTrue(extracted.contains("M.S. Computer Science"))
            org.junit.Assert.assertTrue(extracted.contains("Sep 2017 - May 2019"))
            org.junit.Assert.assertTrue(extracted.contains("Metro University"))
            org.junit.Assert.assertTrue(extracted.contains("Jetpack Compose"))
        }
    }

    @Test
    fun captureUtilityStatistics() {
        val tool = ToolCatalog.byId.getValue("util_statistics")
        renderAndSave("21_utility_statistics.png", ThemeMode.LIGHT) {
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
    fun captureUtilityBarcodeEan13() {
        val tool = ToolCatalog.byId.getValue("util_ean13_barcode")
        renderAndSave("22_utility_barcode_ean13.png", ThemeMode.LIGHT) {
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
    fun imageExtendedEnginePixelIcoGifAndMockupWork() {
        val eng = com.omnikit.app.engines.ImageExtendedEngine
        val sample = createSyntheticPdfPageBitmap(1, "OmniKit Image Test", android.graphics.Color.rgb(79, 70, 229))
        val small = Bitmap.createScaledBitmap(sample, 120, 120, true)

        // Effects pipeline
        listOf("Duotone", "Posterize", "Edges", "Halftone", "Sketch", "Emboss", "Solarize", "Protanopia").forEach { fx ->
            val out = eng.applyEffect(small, fx, 0.65f, android.graphics.Color.BLUE, android.graphics.Color.YELLOW)
            org.junit.Assert.assertEquals(120, out.width)
            org.junit.Assert.assertEquals(120, out.height)
        }

        // Region redact & watermark inpaint
        val redacted = eng.applyRegionOp(small, 0.1f, 0.1f, 0.4f, 0.3f, "Pixelate")
        org.junit.Assert.assertEquals(120, redacted.width)
        val inpainted = eng.applyRegionOp(small, 0.2f, 0.2f, 0.3f, 0.2f, "Inpaint")
        org.junit.Assert.assertEquals(120, inpainted.width)

        // Background cutouts & frames & mockups
        org.junit.Assert.assertEquals(120, eng.removeWhiteBackground(small).width)
        org.junit.Assert.assertEquals(120, eng.extractSignature(small).width)
        org.junit.Assert.assertEquals(120, eng.removeChromaKey(small, greenScreen = true).width)
        org.junit.Assert.assertEquals(120, eng.roundCorners(small, 20f).width)
        org.junit.Assert.assertEquals(120, eng.circleCrop(small).width)
        org.junit.Assert.assertTrue(eng.addBorderFrame(small, 16, 12f, android.graphics.Color.WHITE).width > 120)
        org.junit.Assert.assertTrue(eng.applyDeviceMockup(small, "browser", "omnikit.app").height > 120)
        org.junit.Assert.assertTrue(eng.applyDeviceMockup(small, "phone").height > 120)
        org.junit.Assert.assertTrue(eng.applyDeviceMockup(small, "laptop").width > 120)

        // Meme, grid split, stitch, contact sheet, compare, sprite sheet, ASCII
        org.junit.Assert.assertTrue(eng.renderMemeOrText(small, "TOP", "BOTTOM", isCaptionBar = false).width == 120)
        org.junit.Assert.assertEquals(6, eng.splitIntoGrid(small, 2, 3).size)
        org.junit.Assert.assertEquals(240, eng.stitchBitmaps(listOf(small, small), vertical = true).height)
        org.junit.Assert.assertEquals(240, eng.stitchBitmaps(listOf(small, small), vertical = false).width)
        org.junit.Assert.assertTrue(eng.buildContactSheet(listOf("A" to small, "B" to small), cols = 2).width > 200)
        org.junit.Assert.assertEquals(120, eng.buildCompareBitmap(small, redacted, 0.5f, diffMode = true).width)
        val (spriteBmp, spriteCss, spriteJson) = eng.buildSpriteSheet(listOf(small, redacted), tileSize = 64)
        org.junit.Assert.assertEquals(128, spriteBmp.width)
        org.junit.Assert.assertTrue(spriteCss.contains(".sprite-1") && spriteJson.contains("\"frames\""))
        val ascii = eng.imageToAscii(small, cols = 32, unicodeBlocks = true)
        org.junit.Assert.assertTrue(ascii.lines().size >= 8)

        // Multi-size .ICO encoder (header 00 00 01 00, 4 entries)
        val ico = eng.encodeMultiSizeIco(small, listOf(16, 32, 48, 64))
        org.junit.Assert.assertTrue(ico.size > 200)
        org.junit.Assert.assertEquals(0, ico[0].toInt())
        org.junit.Assert.assertEquals(0, ico[1].toInt())
        org.junit.Assert.assertEquals(1, ico[2].toInt())
        org.junit.Assert.assertEquals(0, ico[3].toInt())
        org.junit.Assert.assertEquals(4, ico[4].toInt())

        // Animated GIF89a encoder
        val gif = eng.encodeAnimatedGif(listOf(small, redacted), delayMs = 250, maxDim = 64)
        org.junit.Assert.assertEquals("GIF89a", String(gif.copyOfRange(0, 6)))
        org.junit.Assert.assertEquals(0x3B.toByte(), gif.last())

        // SVG rasterizer & procedural generators
        val svgBmp = eng.rasterizeBasicSvg("<svg viewBox='0 0 100 100'><rect x='10' y='10' width='80' height='80' fill='#4F46E5'/><circle cx='50' cy='50' r='20' fill='#EC4899'/></svg>", 128, 128)
        org.junit.Assert.assertEquals(128, svgBmp.width)
        org.junit.Assert.assertEquals(200, eng.generatePlaceholderBitmap(200, 100, android.graphics.Color.DKGRAY, android.graphics.Color.WHITE, "DEMO").width)
        org.junit.Assert.assertEquals(128, eng.generateTextFaviconBitmap("OK", android.graphics.Color.BLUE, android.graphics.Color.WHITE, sizePx = 128).width)
        org.junit.Assert.assertEquals(160, eng.generateMeshGradient(160, 120, android.graphics.Color.MAGENTA, android.graphics.Color.CYAN, android.graphics.Color.BLUE, android.graphics.Color.YELLOW).width)
        org.junit.Assert.assertEquals(160, eng.generatePatternBitmap(160, 120, "Dots", android.graphics.Color.BLACK, android.graphics.Color.WHITE).width)
        org.junit.Assert.assertEquals(160, eng.generateNoiseTexture(160, 120, android.graphics.Color.DKGRAY, monochrome = true).width)
    }

    @Test
    fun captureImageMeshGradient() {
        val tool = ToolCatalog.byId.getValue("img_mesh_gradient")
        renderAndSave("23_image_mesh_gradient.png", ThemeMode.LIGHT) {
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
    fun captureImagePlaceholderGenerator() {
        val tool = ToolCatalog.byId.getValue("img_placeholder_gen")
        renderAndSave("24_image_placeholder_gen.png", ThemeMode.LIGHT) {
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
    fun pdfExtendedEngineEndToEndPdfBoxOperationsWork() {
        com.tom_roush.pdfbox.android.PDFBoxResourceLoader.init(composeRule.activity.applicationContext)
        val eng = com.omnikit.app.engines.PdfExtendedEngine

        // 1. Authoring converters: Text, Markdown, HTML, LaTeX, CSV, DOCX, PPTX -> real selectable-text PDFs
        val mdPdf = eng.markdownToPdf("# OmniKit Report\n\nSecretToken123 on page one.\n\n## Details\n- Bullet alpha\n- Bullet beta")
        org.junit.Assert.assertEquals("%PDF-", String(mdPdf.copyOfRange(0, 5)))
        val htmlPdf = eng.htmlToPdf("<h1>HTML Title</h1><p>Hello from HTML</p><script>alert(1)</script>")
        org.junit.Assert.assertEquals("%PDF-", String(htmlPdf.copyOfRange(0, 5)))
        val texPdf = eng.latexToPdf("\\title{Euler Notes}\\section{Math}\\begin{equation}\\frac{1}{n^2}\\end{equation}")
        org.junit.Assert.assertEquals("%PDF-", String(texPdf.copyOfRange(0, 5)))
        val csvPdf = eng.excelOrCsvToPdf("Name,Score\nAlice,95\nBob,88".toByteArray(), "scores.csv")
        org.junit.Assert.assertEquals("%PDF-", String(csvPdf.copyOfRange(0, 5)))

        // Synthetic DOCX & PPTX ZIP verification
        val docxBytes = com.omnikit.app.engines.FileEngine.createZip(
            listOf("word/document.xml" to "<w:document><w:body><w:p><w:r><w:t>Hello Word PDF</w:t></w:r></w:p></w:body></w:document>".toByteArray())
        )
        val docxPdf = eng.docxToPdf(docxBytes)
        org.junit.Assert.assertEquals("%PDF-", String(docxPdf.copyOfRange(0, 5)))

        val pptxBytes = com.omnikit.app.engines.FileEngine.createZip(
            listOf("ppt/slides/slide1.xml" to "<p:sld><p:cSld><p:spTree><p:sp><p:txBody><a:p><a:r><a:t>Slide One Title</a:t></a:r></a:p></p:txBody></p:sp></p:spTree></p:cSld></p:sld>".toByteArray())
        )
        val pptxPdf = eng.pptxToPdf(pptxBytes)
        org.junit.Assert.assertEquals("%PDF-", String(pptxPdf.copyOfRange(0, 5)))

        // 2. Build a 3-page PDF for page ops, metadata, stamps, inspectors & redaction
        val multiText = (1..3).joinToString("\n\n") { p -> (1..38).joinToString("\n") { "Page $p line $it SecretToken123" } }
        val multiPdf = eng.textToPdf(multiText)
        val struct = eng.inspectStructure(multiPdf)
        org.junit.Assert.assertTrue(struct.pageCount >= 2)
        org.junit.Assert.assertTrue(struct.fonts.isNotEmpty())

        val wc = eng.countWords(multiPdf)
        org.junit.Assert.assertTrue(wc.totalWords > 100)
        org.junit.Assert.assertTrue(eng.pdfToSemanticHtml(multiPdf, "Demo").contains("<section"))

        // Reorder, Reverse, Odd/Even, Interleave, N-up, Booklet, Crop, Resize, Margins
        val reversed = eng.reversePages(multiPdf)
        org.junit.Assert.assertEquals(struct.pageCount, eng.inspectStructure(reversed).pageCount)
        val oddOnly = eng.extractOddOrEvenPages(multiPdf, keepOdd = true)
        org.junit.Assert.assertTrue(eng.inspectStructure(oddOnly).pageCount >= 1)
        val interleaved = eng.interleaveFrontAndBack(mdPdf, htmlPdf, reverseBack = false)
        org.junit.Assert.assertEquals(2, eng.inspectStructure(interleaved).pageCount)
        val nup = eng.buildNupPdf(interleaved, pagesPerSheet = 2)
        org.junit.Assert.assertEquals(1, eng.inspectStructure(nup).pageCount)
        val booklet = eng.buildBookletPdf(interleaved)
        org.junit.Assert.assertTrue(eng.inspectStructure(booklet).pageCount >= 1)
        val resized = eng.resizePdfPages(mdPdf, "Letter")
        org.junit.Assert.assertEquals("Letter", eng.inspectStructure(resized).pageDimensions.first().paperName)
        val margined = eng.addMarginsToPdf(mdPdf, 24f, 24f, 24f, 24f)
        org.junit.Assert.assertTrue(eng.inspectStructure(margined).pageDimensions.first().widthPt > 620f)
        val cropped = eng.cropPdfPages(mdPdf, 20f, 20f, 20f, 20f, autoTrimWhitespace = false)
        org.junit.Assert.assertTrue(eng.inspectStructure(cropped).pageDimensions.first().widthPt < 560f)

        // Header/Footer, Bates, Annotate, Metadata edit & strip, Size Analyzer
        val batesPdf = eng.addBatesNumbering(mdPdf, "LEGAL-", "", 1, 6, "Bottom Right")
        com.tom_roush.pdfbox.pdmodel.PDDocument.load(batesPdf).use { doc ->
            org.junit.Assert.assertTrue(com.tom_roush.pdfbox.text.PDFTextStripper().getText(doc).contains("LEGAL-000001"))
        }
        val withMeta = eng.updateMetadata(mdPdf, com.omnikit.app.engines.PdfMetadataInfo(title = "Clean Title", author = "OmniKit"))
        org.junit.Assert.assertEquals("Clean Title", eng.readMetadata(withMeta).title)
        val strippedMeta = eng.removeAllMetadata(withMeta)
        org.junit.Assert.assertEquals("", eng.readMetadata(strippedMeta).title)
        org.junit.Assert.assertTrue(eng.analyzeSize(mdPdf).totalFileBytes > 500)

        // Secure Redact truly destroys underlying text layer!
        val (redactedPdf, hits) = eng.redactPdfSecure(mdPdf, listOf("SecretToken123"))
        org.junit.Assert.assertTrue("Expected at least 1 match for SecretToken123", hits >= 1)
        com.tom_roush.pdfbox.pdmodel.PDDocument.load(redactedPdf).use { doc ->
            val remainingText = com.tom_roush.pdfbox.text.PDFTextStripper().getText(doc)
            org.junit.Assert.assertFalse("Redacted token must not remain in text layer", remainingText.contains("SecretToken123"))
        }

        // Restrict permissions (no open password, encrypted permissions)
        val restricted = eng.restrictPdfPermissions(mdPdf, "owner123", allowPrint = false, allowCopy = false, allowModify = false, allowFillForms = true, allowAnnotate = false)
        com.tom_roush.pdfbox.pdmodel.PDDocument.load(restricted).use { doc ->
            org.junit.Assert.assertTrue(doc.isEncrypted)
        }
    }

    @Test
    fun capturePdfLatexEditor() {
        com.tom_roush.pdfbox.android.PDFBoxResourceLoader.init(composeRule.activity.applicationContext)
        val tool = ToolCatalog.byId.getValue("pdf_latex_editor")
        renderAndSave("25_pdf_latex_editor.png", ThemeMode.LIGHT) {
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
    fun capturePdfMarkdownToPdf() {
        com.tom_roush.pdfbox.android.PDFBoxResourceLoader.init(composeRule.activity.applicationContext)
        val tool = ToolCatalog.byId.getValue("markdown_to_pdf")
        renderAndSave("26_pdf_markdown_to_pdf.png", ThemeMode.LIGHT) {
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
    fun imageExifOrientationAndRotateNeverStretchDimensions() {
        // Raw phone portrait photo stored as 400x200 landscape + EXIF ORIENTATION_ROTATE_90
        val rawLandscape = Bitmap.createBitmap(400, 200, Bitmap.Config.ARGB_8888)
        val upright = com.omnikit.app.engines.ImageEngine.applyExifOrientation(
            rawLandscape,
            androidx.exifinterface.media.ExifInterface.ORIENTATION_ROTATE_90
        )
        org.junit.Assert.assertEquals("EXIF 90° portrait photo must become 200w", 200, upright.width)
        org.junit.Assert.assertEquals("EXIF 90° portrait photo must become 400h", 400, upright.height)

        // Rotate +90° with null targetWidth/targetHeight must swap cleanly to 400x200 without stretching
        val rot90 = com.omnikit.app.engines.ImageEngine.applyEdits(
            upright,
            com.omnikit.app.engines.ImageEditParams(rotationDeg = 90f, targetWidth = null, targetHeight = null)
        )
        org.junit.Assert.assertEquals(400, rot90.width)
        org.junit.Assert.assertEquals(200, rot90.height)

        // Rotate 180° stays 200x400
        val rot180 = com.omnikit.app.engines.ImageEngine.applyEdits(
            upright,
            com.omnikit.app.engines.ImageEditParams(rotationDeg = 180f, targetWidth = null, targetHeight = null)
        )
        org.junit.Assert.assertEquals(200, rot180.width)
        org.junit.Assert.assertEquals(400, rot180.height)
    }

    @Test
    fun capturePdfExtractOddEvenPreview() {
        val tool = ToolCatalog.byId.getValue("pdf_extract_odd_even")
        val mockPages = listOf(
            createSyntheticPdfPageBitmap(1, "Cover Summary", android.graphics.Color.rgb(103, 58, 183)),
            createSyntheticPdfPageBitmap(2, "Back Scan Notes", android.graphics.Color.rgb(198, 40, 40)),
            createSyntheticPdfPageBitmap(3, "Q4 Revenue Data", android.graphics.Color.rgb(0, 137, 123)),
            createSyntheticPdfPageBitmap(4, "Appendix Table", android.graphics.Color.rgb(21, 101, 192))
        )
        renderAndSave("27_pdf_extract_odd_even.png", ThemeMode.LIGHT) {
            com.omnikit.app.ui.tools.PdfToolWorkspace(
                tool = tool,
                droppedPayload = null,
                previewThumbnailsOverride = mockPages
            )
        }
    }

    @Test
    fun capturePdfBatesPreview() {
        val tool = ToolCatalog.byId.getValue("pdf_bates")
        val mockPages = listOf(
            createSyntheticPdfPageBitmap(1, "Exhibit A", android.graphics.Color.rgb(79, 70, 229)),
            createSyntheticPdfPageBitmap(2, "Exhibit B", android.graphics.Color.rgb(0, 137, 123)),
            createSyntheticPdfPageBitmap(3, "Exhibit C", android.graphics.Color.rgb(216, 27, 96))
        )
        renderAndSave("28_pdf_bates_preview.png", ThemeMode.LIGHT) {
            com.omnikit.app.ui.tools.PdfToolWorkspace(
                tool = tool,
                droppedPayload = null,
                previewThumbnailsOverride = mockPages
            )
        }
    }
}
