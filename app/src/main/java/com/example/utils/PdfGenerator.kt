package com.example.utils

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.ui.components.StandardResultData
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Item in the summary breakdown table.
 */
data class PdfReportItem(
    val label: String,
    val value: String,
    val isHighlight: Boolean = false
)

/**
 * Complete data contract for generating standardized NexzyMoney PDF reports.
 */
data class PdfReportData(
    val calculatorTitle: String,
    val category: String,
    val userEmail: String = "",
    val userMobile: String = "",
    val summaryMetrics: List<PdfReportItem> = emptyList(),
    val additionalNotes: List<String> = emptyList(),
    val tableHeaders: List<String> = emptyList(),
    val tableRows: List<List<String>> = emptyList()
)

/**
 * Shared PDF Generator service powered by Android native [PdfDocument].
 *
 * Produces clean, institutional-grade, multi-page PDF reports with:
 * - Emerald top bar & NexzyMoney corporate branding
 * - Calculation title badge and user attribution
 * - Key metrics table with alternating row fills & highlights
 * - Amortization & progression schedule table with auto-pagination
 * - Strategic notes & legal simulation disclaimers
 * - Diagonal light watermark on every page ("NEXZYMONEY OFFICIAL REPORT")
 * - Running page numbering & footer on every page
 * - Native Devanagari (Hindi) shaping & Rupee symbol (₹) support via StaticLayout & Canvas
 */
object PdfGenerator {

    // A4 Dimensions in points (72 points/inch)
    const val PAGE_WIDTH = 595
    const val PAGE_HEIGHT = 842

    private const val MARGIN_LEFT = 36f
    private const val MARGIN_RIGHT = 559f
    private const val MARGIN_TOP = 36f
    private const val MARGIN_BOTTOM_CONTENT = 770f
    private const val USABLE_WIDTH = MARGIN_RIGHT - MARGIN_LEFT // 523f

    // Brand Palette
    private val COLOR_EMERALD = Color.rgb(16, 185, 129)       // #10B981 Emerald Primary
    private val COLOR_EMERALD_LIGHT = Color.rgb(236, 253, 245) // Emerald 50
    private val COLOR_DARK_NAVY = Color.rgb(15, 23, 42)        // Slate 900
    private val COLOR_TEXT_PRIMARY = Color.rgb(15, 23, 42)     // Slate 900
    private val COLOR_TEXT_MUTED = Color.rgb(100, 116, 139)    // Slate 500
    private val COLOR_BORDER = Color.rgb(226, 232, 240)        // Slate 200
    private val COLOR_ROW_ALT = Color.rgb(248, 250, 252)       // Slate 50
    private val COLOR_WATERMARK = Color.argb(16, 100, 116, 139) // Slate 500 with ~6% opacity

    /**
     * Converts a calculator's [StandardResultData] object into [PdfReportData].
     */
    fun mapCalculatorDataToReport(
        data: StandardResultData,
        userEmail: String = "",
        userMobile: String = ""
    ): PdfReportData {
        val summaryMetrics = mutableListOf<PdfReportItem>()

        // Primary calculated result at the top
        summaryMetrics.add(
            PdfReportItem(
                label = data.primaryResultLabel,
                value = if (data.primaryResultSubValue != null) "${data.primaryResultValue} (${data.primaryResultSubValue})" else data.primaryResultValue,
                isHighlight = true
            )
        )

        // Itemized breakdown rows
        data.breakdownItems.forEach { item ->
            summaryMetrics.add(
                PdfReportItem(
                    label = item.label,
                    value = item.value,
                    isHighlight = item.isPrimaryHighlight
                )
            )
        }

        // Secondary metric chips
        data.metricChips.forEach { chip ->
            summaryMetrics.add(
                PdfReportItem(
                    label = chip.label,
                    value = chip.value,
                    isHighlight = false
                )
            )
        }

        // Actionable notes & goals
        val combinedNotes = mutableListOf<String>()
        if (data.goalStatement.isNotBlank()) {
            combinedNotes.add("Goal Statement: ${data.goalStatement}")
        }
        if (data.planSummaryText.isNotBlank()) {
            combinedNotes.add("Strategy: ${data.planSummaryText}")
        }
        combinedNotes.addAll(data.additionalNotes)

        return PdfReportData(
            calculatorTitle = data.calculatorTitle,
            category = data.calculatorCategory ?: data.category,
            userEmail = userEmail,
            userMobile = userMobile,
            summaryMetrics = summaryMetrics,
            additionalNotes = combinedNotes,
            tableHeaders = data.progressionHeaders,
            tableRows = data.progressionRows
        )
    }

    /**
     * Generates a PDF file from a calculator's [StandardResultData] object.
     */
    fun generatePdf(
        context: Context,
        data: StandardResultData,
        userEmail: String = "",
        userMobile: String = ""
    ): Result<File> {
        val reportData = mapCalculatorDataToReport(data, userEmail, userMobile)
        return generatePdf(context, reportData)
    }

    /**
     * Generates a PDF file from [PdfReportData] using Android's native [PdfDocument].
     */
    fun generatePdf(context: Context, reportData: PdfReportData): Result<File> {
        return try {
            val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
            val sanitizedTitle = reportData.calculatorTitle.replace("[^a-zA-Z0-9]".toRegex(), "_")
            val pdfFile = File(reportsDir, "NexzyMoney_${sanitizedTitle}_${System.currentTimeMillis()}.pdf")

            // Font typefaces
            val baseTypeface = try {
                ResourcesCompat.getFont(context, R.font.noto_sans) ?: Typeface.SANS_SERIF
            } catch (e: Throwable) {
                Typeface.SANS_SERIF
            }
            val devanagariTypeface = try {
                ResourcesCompat.getFont(context, R.font.noto_sans_devanagari) ?: baseTypeface
            } catch (e: Throwable) {
                baseTypeface
            }

            fun getTypeface(isBold: Boolean, isHindi: Boolean = false): Typeface {
                val family = if (isHindi) devanagariTypeface else baseTypeface
                val style = if (isBold) Typeface.BOLD else Typeface.NORMAL
                return Typeface.create(family, style)
            }

            fun isContainsDevanagari(text: String): Boolean {
                return text.any { it.code in 0x0900..0x097F }
            }

            val pdfDocument = PdfDocument()
            try {
                var pageNumber = 1
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                var currentPage = pdfDocument.startPage(pageInfo)
                var canvas = currentPage.canvas
                var currentY = MARGIN_TOP

            // Paints
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1f
                color = COLOR_BORDER
            }

            fun drawWatermark(c: Canvas) {
                c.save()
                c.rotate(-32f, PAGE_WIDTH / 2f, PAGE_HEIGHT / 2f)
                val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = COLOR_WATERMARK
                    textSize = 28f
                    typeface = Typeface.create(baseTypeface, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                c.drawText("NEXZYMONEY OFFICIAL REPORT", PAGE_WIDTH / 2f, (PAGE_HEIGHT / 2f) - 16f, wmPaint)
                c.drawText("FINANCIAL INTELLIGENCE SIMULATION", PAGE_WIDTH / 2f, (PAGE_HEIGHT / 2f) + 24f, wmPaint)
                c.restore()
            }

            fun drawFooter(c: Canvas, pageNum: Int) {
                // Divider line above footer
                c.drawLine(MARGIN_LEFT, 800f, MARGIN_RIGHT, 800f, strokePaint)

                val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = COLOR_TEXT_MUTED
                    textSize = 8.5f
                    typeface = getTypeface(false)
                }
                c.drawText("NexzyMoney • Financial Intelligence Platform  |  Official Simulation", MARGIN_LEFT, 816f, footerPaint)

                val rightText = "Page $pageNum  •  nexzymoney.app"
                val rightWidth = footerPaint.measureText(rightText)
                c.drawText(rightText, MARGIN_RIGHT - rightWidth, 816f, footerPaint)
            }

            fun finishAndStartNextPage() {
                drawWatermark(canvas)
                drawFooter(canvas, pageNumber)
                pdfDocument.finishPage(currentPage)

                pageNumber++
                val nextInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                currentPage = pdfDocument.startPage(nextInfo)
                canvas = currentPage.canvas
                currentY = MARGIN_TOP
            }

            fun ensureSpace(neededHeight: Float) {
                if (currentY + neededHeight > MARGIN_BOTTOM_CONTENT) {
                    finishAndStartNextPage()
                }
            }

            // 1. Top Decorative Emerald Bar
            fillPaint.color = COLOR_EMERALD
            canvas.drawRect(MARGIN_LEFT, currentY, MARGIN_RIGHT, currentY + 4f, fillPaint)
            currentY += 16f

            // 2. Header: Logo, Tagline, Generation Timestamp
            val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_EMERALD
                textSize = 20f
                typeface = getTypeface(true)
            }
            val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_TEXT_MUTED
                textSize = 8.5f
                typeface = getTypeface(false)
            }
            canvas.drawText("NexzyMoney", MARGIN_LEFT, currentY + 16f, brandPaint)
            canvas.drawText("FINANCIAL INTELLIGENCE SIMULATION REPORT", MARGIN_LEFT, currentY + 28f, subtitlePaint)

            val dateFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US)
            val currentDateStr = dateFormat.format(Date())
            val dateText = "Generated: $currentDateStr"
            val statusText = "Status: Verified Simulation"

            val dateWidth = subtitlePaint.measureText(dateText)
            val statusWidth = subtitlePaint.measureText(statusText)
            canvas.drawText(dateText, MARGIN_RIGHT - dateWidth, currentY + 14f, subtitlePaint)
            canvas.drawText(statusText, MARGIN_RIGHT - statusWidth, currentY + 28f, subtitlePaint)

            currentY += 44f

            // 3. Calculator Title Banner Card
            val titleText = reportData.calculatorTitle
            val isTitleHindi = isContainsDevanagari(titleText)
            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_DARK_NAVY
                textSize = 15f
                typeface = getTypeface(true, isTitleHindi)
            }
            val catPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_EMERALD
                textSize = 9f
                typeface = getTypeface(true)
            }

            fillPaint.color = COLOR_ROW_ALT
            val bannerRect = RectF(MARGIN_LEFT, currentY, MARGIN_RIGHT, currentY + 46f)
            canvas.drawRoundRect(bannerRect, 6f, 6f, fillPaint)
            canvas.drawRoundRect(bannerRect, 6f, 6f, strokePaint)

            canvas.drawText(titleText, MARGIN_LEFT + 12f, currentY + 20f, titlePaint)
            val catText = "Category: ${reportData.category.uppercase(Locale.US)}  •  Standard Financial Calculation"
            canvas.drawText(catText, MARGIN_LEFT + 12f, currentY + 36f, catPaint)

            currentY += 56f

            // 4. User Details Card (if provided)
            if (reportData.userEmail.isNotBlank() || reportData.userMobile.isNotBlank()) {
                ensureSpace(32f)
                val userRect = RectF(MARGIN_LEFT, currentY, MARGIN_RIGHT, currentY + 26f)
                fillPaint.color = Color.WHITE
                canvas.drawRoundRect(userRect, 4f, 4f, fillPaint)
                canvas.drawRoundRect(userRect, 4f, 4f, strokePaint)

                val userText = buildString {
                    append("Prepared For: ")
                    if (reportData.userEmail.isNotBlank()) append(reportData.userEmail)
                    if (reportData.userMobile.isNotBlank()) {
                        if (reportData.userEmail.isNotBlank()) append("  |  ")
                        append("Mob: ${reportData.userMobile}")
                    }
                }
                canvas.drawText(userText, MARGIN_LEFT + 10f, currentY + 16f, subtitlePaint)
                currentY += 34f
            }

            // 5. Summary Metrics Table (Itemized Breakdown)
            if (reportData.summaryMetrics.isNotEmpty()) {
                ensureSpace(30f)
                val sectionTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = COLOR_DARK_NAVY
                    textSize = 11.5f
                    typeface = getTypeface(true)
                }
                canvas.drawText("Calculation Breakdown & Key Metrics", MARGIN_LEFT, currentY + 12f, sectionTitlePaint)
                currentY += 20f

                val cellLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = COLOR_TEXT_PRIMARY
                    textSize = 9.5f
                    typeface = getTypeface(false)
                }
                val cellValPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = COLOR_TEXT_PRIMARY
                    textSize = 10f
                    typeface = getTypeface(true)
                }
                val highlightLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = COLOR_EMERALD
                    textSize = 10f
                    typeface = getTypeface(true)
                }
                val highlightValPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = COLOR_EMERALD
                    textSize = 11.5f
                    typeface = getTypeface(true)
                }

                reportData.summaryMetrics.forEachIndexed { index, item ->
                    ensureSpace(24f)
                    val rowHeight = 24f
                    val rowRect = RectF(MARGIN_LEFT, currentY, MARGIN_RIGHT, currentY + rowHeight)

                    val isAlt = index % 2 == 1
                    fillPaint.color = when {
                        item.isHighlight -> COLOR_EMERALD_LIGHT
                        isAlt -> COLOR_ROW_ALT
                        else -> Color.WHITE
                    }
                    canvas.drawRect(rowRect, fillPaint)
                    canvas.drawRect(rowRect, strokePaint)

                    val isHindiLabel = isContainsDevanagari(item.label)
                    val lp = if (item.isHighlight) highlightLabelPaint else cellLabelPaint
                    lp.typeface = getTypeface(item.isHighlight, isHindiLabel)

                    val isHindiVal = isContainsDevanagari(item.value)
                    val vp = if (item.isHighlight) highlightValPaint else cellValPaint
                    vp.typeface = getTypeface(true, isHindiVal)

                    canvas.drawText(item.label, MARGIN_LEFT + 10f, currentY + 16f, lp)

                    val valWidth = vp.measureText(item.value)
                    canvas.drawText(item.value, MARGIN_RIGHT - 10f - valWidth, currentY + 16f, vp)

                    currentY += rowHeight
                }
                currentY += 16f
            }

            // 6. Progression Schedule / Amortization Table (if available)
            if (reportData.tableHeaders.isNotEmpty() && reportData.tableRows.isNotEmpty()) {
                ensureSpace(40f)
                val sectionTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = COLOR_DARK_NAVY
                    textSize = 11.5f
                    typeface = getTypeface(true)
                }
                canvas.drawText("Amortization & Progression Schedule", MARGIN_LEFT, currentY + 12f, sectionTitlePaint)
                currentY += 20f

                val colCount = reportData.tableHeaders.size
                val colWidth = USABLE_WIDTH / colCount.toFloat()

                val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 8.5f
                    typeface = getTypeface(true)
                }
                val tableCellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = COLOR_TEXT_PRIMARY
                    textSize = 8f
                    typeface = getTypeface(false)
                }

                // Table Header Row
                val headerHeight = 22f
                fillPaint.color = COLOR_DARK_NAVY
                val headerRect = RectF(MARGIN_LEFT, currentY, MARGIN_RIGHT, currentY + headerHeight)
                canvas.drawRect(headerRect, fillPaint)
                canvas.drawRect(headerRect, strokePaint)

                reportData.tableHeaders.forEachIndexed { colIndex, header ->
                    val isHindi = isContainsDevanagari(header)
                    headerPaint.typeface = getTypeface(true, isHindi)
                    val cellLeft = MARGIN_LEFT + (colIndex * colWidth)
                    val textWidth = headerPaint.measureText(header)
                    val textX = cellLeft + (colWidth - textWidth) / 2f
                    canvas.drawText(header, textX, currentY + 15f, headerPaint)
                }
                currentY += headerHeight

                // Table Data Rows
                reportData.tableRows.forEachIndexed { rowIndex, row ->
                    ensureSpace(20f)
                    val rowHeight = 20f
                    val rowRect = RectF(MARGIN_LEFT, currentY, MARGIN_RIGHT, currentY + rowHeight)
                    val isAlt = rowIndex % 2 == 1
                    fillPaint.color = if (isAlt) COLOR_ROW_ALT else Color.WHITE
                    canvas.drawRect(rowRect, fillPaint)
                    canvas.drawRect(rowRect, strokePaint)

                    row.forEachIndexed { colIndex, cellValue ->
                        val isHindi = isContainsDevanagari(cellValue)
                        tableCellPaint.typeface = getTypeface(false, isHindi)
                        val cellLeft = MARGIN_LEFT + (colIndex * colWidth)
                        val textWidth = tableCellPaint.measureText(cellValue)
                        val textX = if (colIndex == 0) {
                            cellLeft + (colWidth - textWidth) / 2f
                        } else {
                            cellLeft + colWidth - textWidth - 6f
                        }
                        canvas.drawText(cellValue, textX, currentY + 14f, tableCellPaint)
                    }
                    currentY += rowHeight
                }
                currentY += 16f
            }

            // 7. Additional Strategic Notes / Key Assumptions
            if (reportData.additionalNotes.isNotEmpty()) {
                ensureSpace(30f)
                val sectionTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = COLOR_DARK_NAVY
                    textSize = 11.5f
                    typeface = getTypeface(true)
                }
                canvas.drawText("Key Assumptions & Actionable Insights", MARGIN_LEFT, currentY + 12f, sectionTitlePaint)
                currentY += 20f

                val notePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = COLOR_TEXT_MUTED
                    textSize = 8.5f
                    typeface = getTypeface(false)
                }

                reportData.additionalNotes.forEach { note ->
                    val noteText = "•  $note"
                    val isHindi = isContainsDevanagari(noteText)
                    notePaint.typeface = getTypeface(false, isHindi)

                    val staticLayout = StaticLayout.Builder.obtain(
                        noteText,
                        0,
                        noteText.length,
                        notePaint,
                        USABLE_WIDTH.toInt()
                    ).setAlignment(Layout.Alignment.ALIGN_NORMAL)
                        .setLineSpacing(2f, 1f)
                        .setIncludePad(false)
                        .build()

                    val noteHeight = staticLayout.height.toFloat() + 4f
                    ensureSpace(noteHeight)

                    canvas.save()
                    canvas.translate(MARGIN_LEFT, currentY)
                    staticLayout.draw(canvas)
                    canvas.restore()

                    currentY += noteHeight
                }
                currentY += 12f
            }

            // 8. Disclaimer & Legal Notice
            val disclaimerText = "Disclaimer: This calculation is for educational simulation purposes only and does not constitute formal financial, tax, or investment advice. Market-linked projections depend on macroeconomic factors. Consult a SEBI-registered advisor before executing financial decisions."
            val disclaimerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_TEXT_MUTED
                textSize = 7.5f
                typeface = Typeface.create(baseTypeface, Typeface.ITALIC)
            }
            val disclaimerLayout = StaticLayout.Builder.obtain(
                disclaimerText,
                0,
                disclaimerText.length,
                disclaimerPaint,
                (USABLE_WIDTH - 16f).toInt()
            ).setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(2f, 1f)
                .setIncludePad(false)
                .build()

            val disclaimerBoxHeight = disclaimerLayout.height.toFloat() + 16f
            ensureSpace(disclaimerBoxHeight + 10f)

            fillPaint.color = COLOR_ROW_ALT
            val disclaimerRect = RectF(MARGIN_LEFT, currentY, MARGIN_RIGHT, currentY + disclaimerBoxHeight)
            canvas.drawRoundRect(disclaimerRect, 4f, 4f, fillPaint)
            canvas.drawRoundRect(disclaimerRect, 4f, 4f, strokePaint)

            canvas.save()
            canvas.translate(MARGIN_LEFT + 8f, currentY + 8f)
            disclaimerLayout.draw(canvas)
            canvas.restore()

            // Finish the final page
            drawWatermark(canvas)
            drawFooter(canvas, pageNumber)
            pdfDocument.finishPage(currentPage)

                // Write to disk
                FileOutputStream(pdfFile).use { outputStream ->
                    pdfDocument.writeTo(outputStream)
                    outputStream.flush()
                }
                Result.success(pdfFile)
            } finally {
                runCatching { pdfDocument.close() }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Triggers the Android system share sheet for a generated PDF file using FileProvider.
     */
    fun sharePdf(context: Context, pdfFile: File, calculatorTitle: String = "NexzyMoney Report") {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "NexzyMoney Report: $calculatorTitle")
            putExtra(
                Intent.EXTRA_TEXT,
                "Here is your official NexzyMoney financial simulation report for $calculatorTitle.\n\nPlan and optimize your wealth with NexzyMoney: https://nexzymoney.app"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(shareIntent, "Share NexzyMoney Report").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    /**
     * Generates the report PDF from a calculator's data object and triggers the Android system share sheet.
     */
    fun generateAndShare(
        context: Context,
        data: StandardResultData,
        userEmail: String = "",
        userMobile: String = ""
    ): Result<File> {
        val result = generatePdf(context, data, userEmail, userMobile)
        if (result.isSuccess) {
            val file = result.getOrThrow()
            try {
                sharePdf(context, file, data.calculatorTitle)
            } catch (e: Exception) {
                return Result.success(file)
            }
        }
        return result
    }

    /**
     * Generates a PDF file asynchronously on [ioDispatcher] without blocking the main UI thread.
     */
    suspend fun generatePdfAsync(
        context: Context,
        reportData: PdfReportData,
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO
    ): Result<File> = withContext(ioDispatcher) {
        generatePdf(context, reportData)
    }

    /**
     * Generates the report PDF on [ioDispatcher] and launches the share sheet on the Main thread.
     */
    suspend fun generateAndShareAsync(
        context: Context,
        reportData: PdfReportData,
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO
    ): Result<File> {
        val result = withContext(ioDispatcher) {
            generatePdf(context, reportData)
        }
        if (result.isSuccess) {
            val file = result.getOrThrow()
            withContext(Dispatchers.Main.immediate) {
                runCatching {
                    sharePdf(context, file, reportData.calculatorTitle)
                }
            }
        }
        return result
    }

    /**
     * Generates the report PDF from [PdfReportData] and triggers the Android system share sheet.
     */
    fun generateAndShare(context: Context, reportData: PdfReportData): Result<File> {
        val result = generatePdf(context, reportData)
        if (result.isSuccess) {
            val file = result.getOrThrow()
            try {
                sharePdf(context, file, reportData.calculatorTitle)
            } catch (e: Exception) {
                return Result.success(file)
            }
        }
        return result
    }
}
