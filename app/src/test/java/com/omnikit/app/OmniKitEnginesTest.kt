package com.omnikit.app

import com.omnikit.app.data.ToolCatalog
import com.omnikit.app.engines.DataEngine
import com.omnikit.app.engines.DesignEngine
import com.omnikit.app.engines.DevEngine
import com.omnikit.app.engines.DiffType
import com.omnikit.app.engines.FileEngine
import com.omnikit.app.engines.MediaEngine
import com.omnikit.app.engines.PdfEngine
import com.omnikit.app.engines.SecurityEngine
import com.omnikit.app.engines.TextEngine
import com.omnikit.app.engines.UtilityEngine
import com.omnikit.app.model.ToolCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OmniKitEnginesTest {

    @Test
    fun catalogCoversAll13CategoriesAndUniqueIds() {
        val ids = ToolCatalog.allTools.map { it.id }
        assertEquals("Tool IDs must be unique", ids.size, ids.toSet().size)
        for (cat in ToolCategory.entries) {
            assertTrue("Category $cat must have tools", ToolCatalog.countByCategory(cat) > 0)
        }
        assertEquals(20, ToolCatalog.top20.size)
        assertTrue(ToolCatalog.search("pdf merge").any { it.id == "merge_pdf" })
        assertTrue(ToolCatalog.suggestForInput("image/png", "photo.png").second.any { it.id == "photo_editor" })
        assertTrue(ToolCatalog.suggestForInput("text/plain", "clip.txt", "#673AB7").first.contains("Hex Color"))
        assertTrue(ToolCatalog.suggestForInput("text/plain", "clip.txt", "eyJhbGciOiJIUzI1NiJ9.eyJhIjoxfQ.abc").first.contains("JWT"))
    }

    @Test
    fun devEngineWorksEndToEnd() {
        val matches = DevEngine.testRegex("""\d{4}-\d{2}-\d{2}""", "Dates: 2026-12-17 and 2027-01-01").getOrThrow()
        assertEquals(2, matches.size)
        assertEquals("2026-12-17", matches[0].fullMatch)

        val diff = DevEngine.diffLines("a\nb\nc", "a\nx\nc")
        assertTrue(diff.any { it.type == DiffType.REMOVED && it.text == "b" })
        assertTrue(diff.any { it.type == DiffType.ADDED && it.text == "x" })

        val b64 = DevEngine.base64Encode("OmniKit Local!")
        assertEquals("OmniKit Local!", DevEngine.base64Decode(b64).getOrThrow())

        val hashes = DevEngine.computeHashes("hello", "secret")
        assertEquals("2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824", hashes["SHA-256"])
        assertTrue(hashes.containsKey("HMAC-SHA256"))

        val subnet = DevEngine.calculateSubnet("192.168.1.42/24").getOrThrow()
        assertEquals("192.168.1.0", subnet.network)
        assertEquals("192.168.1.255", subnet.broadcast)
        assertEquals(254L, subnet.usableHosts)

        assertEquals("755" to "rwxr-xr-x", DevEngine.chmodSummary(755))
        assertEquals("FF", DevEngine.convertBase("255", 10).getOrThrow()["Hexadecimal (16)"])
        assertTrue(DevEngine.explainCron("*/15 9-17 * * 1-5").getOrThrow().contains("every 15 minutes"))
    }

    @Test
    fun dataEngineParsesProfilesAndConverts() {
        val csv = "name,score\nAda,95\nLin,85\nAda,95"
        val table = DataEngine.parseCsv(csv)
        assertEquals(3, table.rows.size)
        assertEquals(1, DataEngine.countDuplicates(table))

        val cleaned = DataEngine.cleanCsv(table)
        assertEquals(2, cleaned.rows.size)

        val profiles = DataEngine.profileCsv(cleaned)
        assertEquals("Text", profiles[0].inferredType)
        assertEquals("Number", profiles[1].inferredType)
        assertEquals(90.0, profiles[1].meanVal!!, 0.001)

        val json = DataEngine.csvToJson(DataEngine.toCsvString(cleaned)).getOrThrow()
        assertTrue(json.contains("\"Ada\""))
        val roundTripCsv = DataEngine.jsonToCsv(json).getOrThrow()
        val rtTable = DataEngine.parseCsv(roundTripCsv)
        assertEquals(setOf("name", "score"), rtTable.headers.toSet())
        assertEquals(2, rtTable.rows.size)
        val nameIdx = rtTable.headers.indexOf("name")
        val scoreIdx = rtTable.headers.indexOf("score")
        assertTrue(rtTable.rows.any { it[nameIdx] == "Ada" && it[scoreIdx] == "95" })

        val flat = DataEngine.flattenJson("""{"a":{"b":[10,20]}}""").getOrThrow()
        assertEquals("10", flat["a.b[0]"])
        assertEquals("20", flat["a.b[1]"])

        val yaml = DataEngine.jsonToYaml("""{"app":"OmniKit","local":true}""").getOrThrow()
        assertTrue(yaml.contains("app: OmniKit"))
        val backJson = DataEngine.yamlToJson(yaml).getOrThrow()
        assertTrue(backJson.contains("\"local\": true"))
    }

    @Test
    fun textEngineTransformsAndExtracts() {
        val stats = TextEngine.analyze("Hello world!\nSecond sentence here.")
        assertEquals(5, stats.words)
        assertEquals(2, stats.lines)
        assertEquals(2, stats.sentences)

        assertEquals("helloWorld", TextEngine.convertCase("Hello World", "camelCase"))
        assertEquals("hello_world", TextEngine.convertCase("HelloWorld", "snake_case"))
        assertEquals("omnikit-android-app", TextEngine.slugify("OmniKit Android App!"))
        assertEquals("Uryyb", TextEngine.caesarCipher("Hello", 13))
        assertEquals("Hello", TextEngine.caesarCipher(TextEngine.caesarCipher("Hello", 13), 13))

        val emails = TextEngine.extract("Mail a@b.com and c@d.org", "Emails")
        assertEquals(listOf("a@b.com", "c@d.org"), emails)

        val latex = TextEngine.renderLatexToUnicode("\\frac{\\pi}{2} + \\infty")
        assertTrue(latex.contains("π") && latex.contains("∞"))
    }

    @Test
    fun designEngineColorAndContrastMath() {
        assertEquals(Triple(103, 58, 183), DesignEngine.parseHex("#673AB7"))
        val contrast = DesignEngine.contrastRatio(Triple(0, 0, 0), Triple(255, 255, 255))
        assertEquals(21.0, contrast.ratio, 0.05)
        assertTrue(contrast.aaaNormal)

        val formats = DesignEngine.describeColor(255, 143, 199)
        assertEquals("#FF8FC7", formats.hex)
        assertTrue(formats.oklch.startsWith("oklch("))

        assertEquals(5, DesignEngine.generateHarmony(103, 58, 183, "Analogous").size)
        assertTrue(DesignEngine.cssClamp(16.0, 32.0).startsWith("clamp("))
    }

    @Test
    fun securityEngineAesPasswordPassphraseUsernameAndRedaction() {
        // Confirm TOTP 2FA Code Generator has been removed from the tool catalog
        assertEquals(null, com.omnikit.app.data.ToolCatalog.byId["totp_generator"])

        // Password generator respects length, minNumbers, minSpecial, and avoidAmbiguous
        val pw = SecurityEngine.generatePassword(
            length = 18,
            upper = true,
            lower = true,
            digits = true,
            symbols = true,
            minNumbers = 2,
            minSpecial = 3,
            excludeAmbiguous = true
        )
        assertEquals(18, pw.length)
        assertTrue("Expected at least 2 digits", pw.count { it.isDigit() } >= 2)
        assertTrue("Expected at least 3 special chars", pw.count { it in "!@#\$%^&*" } >= 3)
        assertTrue("Must exclude ambiguous chars", pw.none { it in "Il1O0" })
        val audit = SecurityEngine.auditPassword(pw)
        assertTrue(audit.entropyBits > 90.0)

        // Passphrase generator respects word count, separator, capitalize, and includeNumber
        val pp = SecurityEngine.generatePassphrase(wordCount = 6, separator = "-", capitalize = true, includeNumber = true)
        val parts = pp.split("-")
        assertEquals(6, parts.size)
        assertTrue(parts.all { it.first().isUpperCase() })
        assertTrue(pp.any { it.isDigit() })

        // Username generator supports Random word, Two words, Plus-addressed email, and Catch-all email
        val u1 = SecurityEngine.generateUsername(com.omnikit.app.engines.UsernameType.RANDOM_WORD, capitalize = true, includeNumber = true)
        assertTrue(u1.first().isUpperCase() && u1.takeLast(4).all { it.isDigit() })
        val uPlus = SecurityEngine.generateUsername(com.omnikit.app.engines.UsernameType.PLUS_ADDRESSED_EMAIL, emailOrDomain = "alex@demo.io")
        assertTrue(uPlus.startsWith("alex+") && uPlus.endsWith("@demo.io"))
        val uCatch = SecurityEngine.generateUsername(com.omnikit.app.engines.UsernameType.CATCH_ALL_EMAIL, emailOrDomain = "demo.io")
        assertTrue(uCatch.endsWith("@demo.io"))

        val encrypted = SecurityEngine.encryptAesGcm("Secret Payload 42", "correct-horse").getOrThrow()
        assertTrue(encrypted.startsWith("OKAES1:"))
        assertEquals("Secret Payload 42", SecurityEngine.decryptAesGcm(encrypted, "correct-horse").getOrThrow())
        assertTrue(SecurityEngine.decryptAesGcm(encrypted, "wrong-password").isFailure)

        val redacted = SecurityEngine.redactPii("Email bob@test.com key sk_live_1234567890abcdef")
        assertFalse(redacted.contains("bob@test.com"))
        assertTrue(redacted.contains("[REDACTED_EMAIL]"))
        assertTrue(redacted.contains("[REDACTED_SECRET]"))
    }

    @Test
    fun utilityFilePdfAndMediaEngines() {
        assertEquals(1.0, UtilityEngine.evaluateExpression("sin(45)^2 + cos(45)^2", degrees = true).getOrThrow(), 1e-9)
        assertEquals(120.0, UtilityEngine.evaluateExpression("5!").getOrThrow(), 1e-9)
        assertEquals(32.0, UtilityEngine.convertUnit("Temperature", 0.0, "c", "f"), 1e-6)
        assertEquals(16 to 9, UtilityEngine.aspectRatioGcd(1920, 1080))
        assertTrue(UtilityEngine.generateQrSvg("https://omnikit.app/").getOrThrow().startsWith("<svg"))

        val pngHeader = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        assertEquals("image/png", FileEngine.detectMagicBytes(pngHeader).second)

        val zip = FileEngine.createZip(listOf("hello.txt" to "OmniKit".toByteArray()))
        val entries = FileEngine.listZipEntries(zip).getOrThrow()
        assertEquals(1, entries.size)
        assertEquals("OmniKit", String(FileEngine.extractZipEntry(zip, "hello.txt").getOrThrow()))

        assertEquals(setOf(1, 2, 3, 5), PdfEngine.parsePageRange("1-3, 5", 10))
        assertEquals(listOf(1, 3, 5), PdfEngine.computeKeptPages(5, setOf(2, 4)))
        assertEquals(emptyList<Int>(), PdfEngine.computeKeptPages(0, emptySet()))
        assertEquals(listOf(1, 2, 3), PdfEngine.computeKeptPages(3, setOf(99)))
        assertEquals("1-3, 5, 7-8", PdfEngine.formatPageRange(listOf(1, 2, 3, 5, 7, 8)))
        assertEquals("4", PdfEngine.formatPageRange(listOf(4)))
        assertEquals("", PdfEngine.formatPageRange(emptyList()))

        val srt = "1\n00:00:01,000 --> 00:00:02,500\nHi"
        val vtt = MediaEngine.srtToVtt(srt)
        assertTrue(vtt.startsWith("WEBVTT") && vtt.contains("00:00:01.000"))
        val shifted = MediaEngine.shiftSubtitleTimestamps(srt, 1500)
        assertTrue(shifted.contains("00:00:02,500 --> 00:00:04,000"))
    }

    @Test
    fun elasticPhysicsMathBehavesCorrectly() {
        // Toggle squash: round at endpoints (0 and 1), stretched horizontally & squashed vertically mid-slide (0.5)
        val (wStart, hStart) = com.omnikit.app.ui.components.ElasticPhysicsMath.toggleSquashFactors(0f)
        val (wMid, hMid) = com.omnikit.app.ui.components.ElasticPhysicsMath.toggleSquashFactors(0.5f)
        val (wEnd, hEnd) = com.omnikit.app.ui.components.ElasticPhysicsMath.toggleSquashFactors(1f)
        assertEquals(1f, wStart, 1e-4f)
        assertEquals(1f, hStart, 1e-4f)
        assertTrue("Knob must stretch wider mid-slide", wMid > 1.5f)
        assertTrue("Knob must squash slightly shorter mid-slide", hMid < 0.9f)
        assertEquals(1f, wEnd, 1e-4f)
        assertEquals(1f, hEnd, 1e-4f)

        // Magnetic button: inner label must lean further than the outer container
        val (containerOff, labelOff) = com.omnikit.app.ui.components.ElasticPhysicsMath.magneticOffsets(30f, -15f, 20f)
        assertTrue("Label leans further horizontally than container", kotlin.math.abs(labelOff.x) > kotlin.math.abs(containerOff.x))
        assertTrue("Label leans further vertically than container", kotlin.math.abs(labelOff.y) > kotlin.math.abs(containerOff.y))

        // Velocity tilt: proportional to velocity and clamped cleanly within maxAngleDeg
        assertEquals(0f, com.omnikit.app.ui.components.ElasticPhysicsMath.velocityToTiltDegrees(0f), 1e-4f)
        assertTrue(com.omnikit.app.ui.components.ElasticPhysicsMath.velocityToTiltDegrees(700f) > 0f)
        assertEquals(18f, com.omnikit.app.ui.components.ElasticPhysicsMath.velocityToTiltDegrees(99999f, 18f), 1e-4f)
        assertEquals(-18f, com.omnikit.app.ui.components.ElasticPhysicsMath.velocityToTiltDegrees(-99999f, 18f), 1e-4f)
    }

    @Test
    fun chartExportEngineProducesValidXlsxSvgHtmlAndJson() {
        val csv = "id,city,revenue,orders\n1,Paris,4200,32\n2,Oslo,3100,21\n3,Tokyo,7800,64"
        val table = DataEngine.parseCsv(csv)

        // Smart default column picker prefers "city" (1) and "revenue" (2) over "id" (0)
        val (defLabel, defVal) = com.omnikit.app.engines.ChartExportEngine.pickDefaultColumns(table)
        assertEquals(1, defLabel)
        assertEquals(2, defVal)

        val barReq = com.omnikit.app.engines.ChartExportRequest(
            title = "Q4 Revenue",
            chartKind = com.omnikit.app.engines.ChartKind.BAR,
            table = table,
            labelCol = defLabel,
            valueCol = defVal,
            includeDataSnapshot = true
        )

        // 1. Excel .xlsx with embedded OOXML Bar Chart + data cells
        val xlsxBar = com.omnikit.app.engines.ChartExportEngine.exportXlsx(barReq)
        val zipEntries = FileEngine.listZipEntries(xlsxBar).getOrThrow().map { it.name }.toSet()
        assertTrue("[Content_Types].xml" in zipEntries)
        assertTrue("xl/worksheets/sheet1.xml" in zipEntries)
        assertTrue("xl/charts/chart1.xml" in zipEntries)
        assertTrue("xl/drawings/drawing1.xml" in zipEntries)
        val sheetXml = String(FileEngine.extractZipEntry(xlsxBar, "xl/worksheets/sheet1.xml").getOrThrow())
        assertTrue(sheetXml.contains("Paris") && sheetXml.contains("7800"))
        val barChartXml = String(FileEngine.extractZipEntry(xlsxBar, "xl/charts/chart1.xml").getOrThrow())
        assertTrue(barChartXml.contains("<c:barChart>"))
        assertTrue(barChartXml.contains("\$B\$2:\$B\$4"))
        assertTrue(barChartXml.contains("\$C\$2:\$C\$4"))

        // 2. Excel .xlsx with embedded OOXML Line Chart
        val lineReq = barReq.copy(chartKind = com.omnikit.app.engines.ChartKind.LINE)
        val xlsxLine = com.omnikit.app.engines.ChartExportEngine.exportXlsx(lineReq)
        val lineChartXml = String(FileEngine.extractZipEntry(xlsxLine, "xl/charts/chart1.xml").getOrThrow())
        assertTrue(lineChartXml.contains("<c:lineChart>"))

        // 3. SVG Vector with Bar/Line chart + data snapshot
        val svgBar = com.omnikit.app.engines.ChartExportEngine.exportSvg(barReq)
        assertTrue(svgBar.startsWith("<svg") && svgBar.contains("Q4 Revenue") && svgBar.contains("Input Data Snapshot"))
        val svgLine = com.omnikit.app.engines.ChartExportEngine.exportSvg(lineReq)
        assertTrue(svgLine.contains("<polyline"))

        // 4. Standalone HTML report with SVG chart + full HTML table
        val html = com.omnikit.app.engines.ChartExportEngine.exportHtml(barReq)
        assertTrue(html.contains("<!DOCTYPE html>") && html.contains("<table>") && html.contains("Tokyo"))

        // 5. Structured JSON snapshot with chart series + dataSnapshot
        val json = com.omnikit.app.engines.ChartExportEngine.exportJsonSnapshot(barReq)
        assertTrue(json.contains("\"chartType\": \"bar\"") && json.contains("\"dataSnapshot\"") && json.contains("Paris"))

        // Excel column letters (A..Z, AA)
        assertEquals("A", com.omnikit.app.engines.ChartExportEngine.excelColumnName(0))
        assertEquals("Z", com.omnikit.app.engines.ChartExportEngine.excelColumnName(25))
        assertEquals("AA", com.omnikit.app.engines.ChartExportEngine.excelColumnName(26))
    }

    @Test
    fun pdfStudioOpsAffectOnlySelectedPages() {
        data class MockPage(val id: String, val label: String, val rot: Int = 0, val wm: String = "")
        val initial = listOf(
            MockPage("p1", "Page 1"),
            MockPage("p2", "Page 2"),
            MockPage("p3", "Page 3"),
            MockPage("p4", "Page 4")
        )

        // Empty selection must be a strict no-op across all operations
        assertEquals(
            initial,
            com.omnikit.app.engines.PdfStudioOps.rotateSelected(initial, emptySet(), { it.id }, { p, d -> p.copy(rot = (p.rot + d).mod(360)) }, 90)
        )
        assertEquals(
            initial,
            com.omnikit.app.engines.PdfStudioOps.deleteSelected(initial, emptySet()) { it.id }
        )

        // Rotate right (+90°) on p2 ONLY — p1, p3, p4 stay at 0°
        val rotated = com.omnikit.app.engines.PdfStudioOps.rotateSelected(
            initial, setOf("p2"), { it.id }, { p, d -> p.copy(rot = (p.rot + d).mod(360)) }, 90
        )
        assertEquals(listOf(0, 90, 0, 0), rotated.map { it.rot })

        // Rotate left (-90°) on p1 ONLY -> 270°, others stay untouched
        val rotatedLeft = com.omnikit.app.engines.PdfStudioOps.rotateSelected(
            rotated, setOf("p1"), { it.id }, { p, d -> p.copy(rot = (p.rot + d).mod(360)) }, -90
        )
        assertEquals(listOf(270, 90, 0, 0), rotatedLeft.map { it.rot })

        // Duplicate p2 ONLY
        val duped = com.omnikit.app.engines.PdfStudioOps.duplicateSelected(
            initial, setOf("p2"), { it.id }, { it.copy(id = "${it.id}_copy") }
        )
        assertEquals(listOf("p1", "p2", "p2_copy", "p3", "p4"), duped.map { it.id })

        // Delete p3 ONLY
        val deleted = com.omnikit.app.engines.PdfStudioOps.deleteSelected(initial, setOf("p3")) { it.id }
        assertEquals(listOf("p1", "p2", "p4"), deleted.map { it.id })

        // Move p3 to start / Move p1 to end
        val movedStart = com.omnikit.app.engines.PdfStudioOps.moveSelectedToStart(initial, setOf("p3")) { it.id }
        assertEquals(listOf("p3", "p1", "p2", "p4"), movedStart.map { it.id })
        val movedEnd = com.omnikit.app.engines.PdfStudioOps.moveSelectedToEnd(initial, setOf("p1")) { it.id }
        assertEquals(listOf("p2", "p3", "p4", "p1"), movedEnd.map { it.id })

        // Reverse selected (p1, p4) leaves unselected p2 and p3 untouched in their exact slots
        val reversed = com.omnikit.app.engines.PdfStudioOps.reverseSelected(initial, setOf("p1", "p4")) { it.id }
        assertEquals(listOf("p4", "p2", "p3", "p1"), reversed.map { it.id })
        // Reverse with single selection is a safe no-op
        assertEquals(initial, com.omnikit.app.engines.PdfStudioOps.reverseSelected(initial, setOf("p2")) { it.id })

        // Blank page inserts right after selected p2
        val withBlank = com.omnikit.app.engines.PdfStudioOps.insertBlankAfterSelected(
            initial, setOf("p2"), { it.id }, { MockPage("blank1", "Blank") }
        )
        assertEquals(listOf("p1", "p2", "blank1", "p3", "p4"), withBlank.map { it.id })

        // Watermark applies strictly to selected page p4
        val watermarked = com.omnikit.app.engines.PdfStudioOps.applyWatermarkToSelected(
            initial, setOf("p4"), { it.id }, { it.copy(wm = "DRAFT") }
        )
        assertEquals(listOf("", "", "", "DRAFT"), watermarked.map { it.wm })
    }

    @Test
    fun pdfExportsPreserveOriginalNameWithActionSuffix() {
        assertEquals(
            "Quarterly Report_compressed.pdf",
            com.omnikit.app.util.FileExportHelper.buildSuffixedFileName("Quarterly Report.pdf", "compressed", "pdf")
        )
        assertEquals(
            "INVOICE-2026_compressed.pdf",
            com.omnikit.app.util.FileExportHelper.buildSuffixedFileName("INVOICE-2026.PDF", "compressed", "pdf")
        )
        assertEquals(
            "archive.v2_split.pdf",
            com.omnikit.app.util.FileExportHelper.buildSuffixedFileName("archive.v2.pdf", "split", "pdf")
        )
        assertEquals(
            "Contract Final_signed.pdf",
            com.omnikit.app.util.FileExportHelper.buildSuffixedFileName("primary:Download/Contract Final.pdf", "signed", "pdf")
        )
        assertEquals(
            "Slides_rotated.pdf",
            com.omnikit.app.util.FileExportHelper.buildSuffixedFileName("Slides.pdf", "rotated", "pdf")
        )
        assertEquals(
            "Slides_watermarked.pdf",
            com.omnikit.app.util.FileExportHelper.buildSuffixedFileName("Slides.pdf", "watermarked", "pdf")
        )
        assertEquals(
            "Slides_pages.zip",
            com.omnikit.app.util.FileExportHelper.buildSuffixedFileName("Slides.pdf", "pages", "zip")
        )
        assertEquals(
            "document_compressed.pdf",
            com.omnikit.app.util.FileExportHelper.buildSuffixedFileName(null, "compressed", "pdf")
        )
    }

    @Test
    fun imagesToPdfPlacementAndCustomFilenameWorkCorrectly() {
        // FIT_IMAGE preserves exact image dimensions with zero margin
        val fit = PdfEngine.computeImagePlacement(1200, 800, PdfEngine.ImagePdfPageLayout.FIT_IMAGE)
        assertEquals(1200f, fit.pageWidth, 0.01f)
        assertEquals(800f, fit.pageHeight, 0.01f)
        assertEquals(0f, fit.drawX, 0.01f)
        assertEquals(0f, fit.drawY, 0.01f)

        // A4_PORTRAIT centers a landscape image cleanly within margins
        val a4 = PdfEngine.computeImagePlacement(1600, 800, PdfEngine.ImagePdfPageLayout.A4_PORTRAIT, marginPt = 28f)
        assertEquals(595f, a4.pageWidth, 0.01f)
        assertEquals(842f, a4.pageHeight, 0.01f)
        assertEquals(28f, a4.drawX, 0.05f)
        assertEquals(539f, a4.drawWidth, 0.05f)
        assertEquals(269.5f, a4.drawHeight, 0.05f)
        assertEquals((842f - 269.5f) / 2f, a4.drawY, 0.05f)

        // Custom PDF filename normalization prevents double .pdf and handles blanks cleanly
        assertEquals("Receipt Scan.pdf", com.omnikit.app.util.FileExportHelper.ensurePdfFileName("Receipt Scan"))
        assertEquals("Receipt Scan.pdf", com.omnikit.app.util.FileExportHelper.ensurePdfFileName("Receipt Scan.pdf"))
        assertEquals("Receipt Scan.pdf", com.omnikit.app.util.FileExportHelper.ensurePdfFileName("Receipt Scan.PDF"))
        assertEquals("fallback_scan.pdf", com.omnikit.app.util.FileExportHelper.ensurePdfFileName("   ", "fallback_scan"))

        // Individual image rotation flips dimensions on 90°/270° and preserves them on 0°/180°
        assertEquals(800 to 1200, PdfEngine.rotatedDimensions(1200, 800, 90))
        assertEquals(800 to 1200, PdfEngine.rotatedDimensions(1200, 800, -90))
        assertEquals(1200 to 800, PdfEngine.rotatedDimensions(1200, 800, 180))
        val fitRot = PdfEngine.computeImagePlacement(1200, 800, PdfEngine.ImagePdfPageLayout.FIT_IMAGE, rotationDeg = 90)
        assertEquals(800f, fitRot.pageWidth, 0.01f)
        assertEquals(1200f, fitRot.pageHeight, 0.01f)

        // Individual PDF page rotation normalization strips 0°/360° and out-of-bounds pages
        val normRot = PdfEngine.normalizePageRotations(
            mapOf(1 to 90, 2 to 360, 3 to -90, 99 to 180, 0 to 90),
            totalPages = 4
        )
        assertEquals(mapOf(1 to 90, 3 to 270), normRot)
    }

    @Test
    fun atsResumeFormattingAndDefaultsWorkCorrectly() {
        // Default request starts completely empty (no pre-filled sample data)
        val empty = com.omnikit.app.engines.ResumeRequest()
        assertFalse(empty.hasAnyContent())
        assertFalse(com.omnikit.app.engines.ResumeExperienceItem(id = "e1").hasContent())
        assertFalse(com.omnikit.app.engines.ResumeEducationItem(id = "ed1").hasContent())

        // Month & year range formatting covers Present, full ranges, year-only, and blank
        assertEquals("Mar 2022 - Present", PdfEngine.formatMonthYearRange("Mar", "2022", "", "", isPresent = true))
        assertEquals("Sep 2018 - May 2022", PdfEngine.formatMonthYearRange("Sep", "2018", "May", "2022", isPresent = false))
        assertEquals("2020 - 2023", PdfEngine.formatMonthYearRange("", "2020", "", "2023", isPresent = false))
        assertEquals("Present", PdfEngine.formatMonthYearRange("", "", "", "", isPresent = true))
        assertEquals("", PdfEngine.formatMonthYearRange("", "", "", "", isPresent = false))
        assertEquals(12, PdfEngine.RESUME_MONTHS.size)

        // WinAnsi sanitization cleanly normalizes smart dashes, quotes, and bullets
        assertEquals("- Built 'fast' PDF - 2x", PdfEngine.sanitizePdfText("• Built \u2018fast\u2019 PDF \u2013 2x"))

        // Request with multiple experiences & educations reports hasAnyContent = true
        val populated = com.omnikit.app.engines.ResumeRequest(
            experiences = listOf(
                com.omnikit.app.engines.ResumeExperienceItem(id = "e1", title = "Engineer", startMonth = "Mar", startYear = "2022", isPresent = true)
            ),
            educations = listOf(
                com.omnikit.app.engines.ResumeEducationItem(id = "ed1", degree = "B.S. CS", startMonth = "Sep", startYear = "2018", endMonth = "May", endYear = "2022")
            )
        )
        assertTrue(populated.hasAnyContent())
    }

    @Test
    fun allNinetyOneUtilitiesAndExtendedEngineWorkCorrectly() {
        val utilTools = com.omnikit.app.data.ToolCatalog.allTools.filter {
            it.category == com.omnikit.app.model.ToolCategory.UTILITIES
        }
        assertEquals("Expected all 91 jellykit.site utilities", 91, utilTools.size)
        assertEquals(
            "Every tool ID in catalog must be unique",
            com.omnikit.app.data.ToolCatalog.allTools.size,
            com.omnikit.app.data.ToolCatalog.byId.size
        )

        val eng = com.omnikit.app.engines.UtilityExtendedEngine
        assertEquals(16L to 9L, eng.simplifyRatio(1920.0, 1080.0))
        assertEquals(1080.0, eng.solveProportion(16.0, 9.0, 1920.0)!!, 1e-6)
        assertTrue(eng.isPrime(997L))
        assertFalse(eng.isPrime(999L))
        assertEquals(listOf(2L, 2L, 3L, 5L), eng.primeFactorization(60L))
        assertEquals(1009L, eng.nextPrime(997L))
        assertEquals(12L, eng.gcdMultiple(listOf(24L, 36L, 60L)))
        assertEquals("360", eng.lcmMultiple(listOf(24L, 36L, 60L)).toString())
        assertEquals("2432902008176640000", eng.factorialBig(20).getOrThrow().toString())
        assertEquals(3.0, eng.nthRoot(27.0, 3.0).getOrThrow(), 1e-9)
        assertEquals(10.0, eng.logBase(1024.0, 2.0).getOrThrow(), 1e-9)

        val modRes = eng.moduloAndRemainder(-17L, 5L).getOrThrow()
        assertEquals(3L, modRes.euclideanMod)
        assertEquals(-2L, modRes.truncatedRem)

        val quadReal = eng.solveQuadratic(1.0, -5.0, 6.0).getOrThrow()
        assertTrue(quadReal.discriminant > 0.0 && quadReal.root1.startsWith("3") && quadReal.root2.startsWith("2"))
        val quadComplex = eng.solveQuadratic(1.0, 0.0, 4.0).getOrThrow()
        assertTrue(quadComplex.root1.contains("i"))

        val fracSum = eng.computeFraction(
            com.omnikit.app.engines.FractionValue(1, 2),
            com.omnikit.app.engines.FractionValue(1, 3),
            "+"
        ).getOrThrow()
        assertEquals(5L, fracSum.num)
        assertEquals(6L, fracSum.den)

        val stats = eng.computeStatistics(listOf(10.0, 12.0, 14.0, 15.0, 15.0, 16.0, 18.0, 50.0)).getOrThrow()
        assertEquals(8, stats.count)
        assertEquals(15.0, stats.median, 1e-6)
        assertTrue(stats.outliers.contains(50.0))

        // Finance
        val (discPrice, saved, _) = eng.stackedDiscount(100.0, 20.0, 10.0)
        assertEquals(72.0, discPrice, 1e-6)
        assertEquals(28.0, saved, 1e-6)
        assertEquals(9.0, eng.ruleOf72(8.0).first, 1e-6)

        // Dates & Durations
        assertEquals(13800L, eng.parseDurationToSeconds("1h 30m + 2:20:00"))
        assertEquals("PT3H50M", eng.toIso8601Duration(13800L))
        assertEquals("5", eng.workingDaysBetween("2026-01-05", "2026-01-11").getOrThrow()["Working Days"])

        // Numbers, Roman & Cheque Words
        assertEquals("FF", eng.convertArbitraryBase("255", 10, 16).getOrThrow())
        assertEquals("MMXXVI", eng.toRoman(2026).getOrThrow())
        assertEquals(2026, eng.fromRoman("MMXXVI").getOrThrow())
        assertEquals("One Hundred Twenty-Three", eng.integerToWords(123L))
        assertEquals("One Thousand Two Hundred Thirty-Four Dollars and Fifty-Six Cents Only", eng.amountInWordsCheque(1234.56, "USD"))

        // Barcodes & Noise PCM
        assertEquals("5901234123457", eng.computeEan13CheckDigit("590123412345").getOrThrow())
        assertEquals("036000291452", eng.computeUpcaCheckDigit("03600029145").getOrThrow())
        assertEquals(Triple(32, 40, 40), eng.snapToGrid(37.0, 8))
        assertEquals(4410, eng.generateNoisePcm("Pink", 0.1, 44100).size)
    }

    @Test
    fun allOneHundredOneImageToolsAndExtendedEngineWorkCorrectly() {
        val imageTools = com.omnikit.app.data.ToolCatalog.allTools.filter {
            it.category == com.omnikit.app.model.ToolCategory.IMAGES
        }
        assertEquals("Expected all 101 jellykit.site image tools", 101, imageTools.size)
        assertEquals(
            "Every tool ID in catalog must be unique",
            com.omnikit.app.data.ToolCatalog.allTools.size,
            com.omnikit.app.data.ToolCatalog.byId.size
        )

        val coreImageModes = setOf(
            "editor", "screenshot", "compress", "compress_webp", "convert", "convert_png",
            "convert_jpg", "convert_webp", "resize", "crop", "rotate", "flip",
            "exif_inspect", "exif_strip", "batch", "batch_resize", "batch_convert",
            "batch_compress", "batch_rotate", "batch_crop", "batch_transform",
            "filters", "watermark", "remove_bg", "palette", "to_base64"
        )
        val pdfBridgeModes = setOf("images_to_pdf", "pdf_to_images")
        imageTools.forEach { t ->
            val handled = t.mode in coreImageModes ||
                t.mode in pdfBridgeModes ||
                t.mode in com.omnikit.app.ui.tools.IMAGE_EXTENDED_MODES
            assertTrue("Unhandled image tool mode: ${t.id} (${t.mode})", handled)
        }

        val dotsCss = com.omnikit.app.engines.ImageExtendedEngine.buildCssPatternSnippet("Dots", "#111827", "#4F46E5", 24)
        assertTrue(dotsCss.contains("radial-gradient") && dotsCss.contains("24px"))
        val gridCss = com.omnikit.app.engines.ImageExtendedEngine.buildCssPatternSnippet("Grid", "#111827", "#4F46E5", 32)
        assertTrue(gridCss.contains("linear-gradient") && gridCss.contains("32px"))
        val stripesCss = com.omnikit.app.engines.ImageExtendedEngine.buildCssPatternSnippet("Stripes", "#111827", "#4F46E5", 20)
        assertTrue(stripesCss.contains("repeating-linear-gradient"))
        val checkerCss = com.omnikit.app.engines.ImageExtendedEngine.buildCssPatternSnippet("Checkerboard", "#111827", "#4F46E5", 28)
        assertTrue(checkerCss.contains("conic-gradient"))
    }

    @Test
    fun allSixtyFourPdfToolsAndPureHelpersWorkCorrectly() {
        val pdfTools = com.omnikit.app.data.ToolCatalog.allTools.filter {
            it.category == com.omnikit.app.model.ToolCategory.PDF
        }
        assertEquals("Expected all 64 jellykit.site PDF tools", 64, pdfTools.size)
        assertEquals(
            "Every tool ID in catalog must be unique",
            com.omnikit.app.data.ToolCatalog.allTools.size,
            com.omnikit.app.data.ToolCatalog.byId.size
        )

        val corePdfModes = setOf(
            "sign", "studio", "merge", "compress", "split", "images_to_pdf", "pdf_to_images",
            "viewer", "extract", "delete", "rotate", "duplicate", "watermark",
            "page_numbers", "to_text", "protect", "unlock"
        )
        pdfTools.forEach { t ->
            val handled = t.mode in corePdfModes || t.mode in com.omnikit.app.ui.tools.PDF_EXTENDED_MODES
            assertTrue("Unhandled PDF tool mode: ${t.id} (${t.mode})", handled)
        }

        val eng = com.omnikit.app.engines.PdfExtendedEngine
        assertEquals("A4", eng.detectPaperName(595.28f, 841.89f))
        assertEquals("Letter", eng.detectPaperName(612f, 792f))
        assertEquals("Legal", eng.detectPaperName(612f, 1008f))
        assertEquals("A3", eng.detectPaperName(841.89f, 1190.55f))
        assertEquals("A5", eng.detectPaperName(419.53f, 595.28f))

        assertEquals(listOf(4 to 1, 2 to 3), eng.computeBookletImpositionPairs(4))
        assertEquals(listOf(null to 1, 2 to null, 6 to 3, 4 to 5), eng.computeBookletImpositionPairs(6))
        assertEquals("ACME-000042-CONF", eng.formatBatesNumber("ACME-", 42, 6, "-CONF"))

        val mdBlocks = eng.parseMarkdownBlocks("# Title\n- Item 1\n> Quote\n```\ncode()\n```")
        assertTrue(mdBlocks.any { it is com.omnikit.app.engines.DocBlock.Heading })
        assertTrue(mdBlocks.any { it is com.omnikit.app.engines.DocBlock.Bullet })
        assertTrue(mdBlocks.any { it is com.omnikit.app.engines.DocBlock.Quote })
        assertTrue(mdBlocks.any { it is com.omnikit.app.engines.DocBlock.Code })

        val texBlocks = eng.parseLatexToBlocks("\\title{Paper}\n\\section{Intro}\n\\begin{equation}\\frac{1}{2}\\end{equation}")
        assertTrue(texBlocks.any { it is com.omnikit.app.engines.DocBlock.Title })
        assertTrue(texBlocks.any { it is com.omnikit.app.engines.DocBlock.Heading })
        assertTrue(texBlocks.any { it is com.omnikit.app.engines.DocBlock.Equation && it.text.contains("(1)/(2)") })
    }
}
