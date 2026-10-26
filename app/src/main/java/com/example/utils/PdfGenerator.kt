package com.example.utils

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.ui.components.StandardResultData
import com.itextpdf.text.BaseColor
import com.itextpdf.text.Document
import com.itextpdf.text.Element
import com.itextpdf.text.Font
import com.itextpdf.text.FontFactory
import com.itextpdf.text.PageSize
import com.itextpdf.text.Paragraph
import com.itextpdf.text.Phrase
import com.itextpdf.text.Rectangle
import com.itextpdf.text.pdf.ColumnText
import com.itextpdf.text.pdf.PdfContentByte
import com.itextpdf.text.pdf.PdfGState
import com.itextpdf.text.pdf.PdfPCell
import com.itextpdf.text.pdf.PdfPTable
import com.itextpdf.text.pdf.PdfPageEventHelper
import com.itextpdf.text.pdf.PdfWriter
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
 * Shared PDF Generator service powered by iTextG.
 *
 * Takes a calculator's data object (such as [StandardResultData] or [PdfReportData]),
 * generates a multi-page document with NexzyMoney fintech branding, applies diagonal
 * watermarks and running page numbers to every page, and triggers the Android system
 * share sheet.
 */
object PdfGenerator {

    // NexzyMoney Fintech Brand Colors
    private val COLOR_EMERALD = BaseColor(16, 185, 129)       // #10B981 Emerald Primary
    private val COLOR_EMERALD_LIGHT = BaseColor(236, 253, 245) // Emerald 50 tint for highlights
    private val COLOR_DARK_NAVY = BaseColor(13, 24, 34)        // #0D1822 NexzyMoney Dark
    private val COLOR_SLATE_HEADER = BaseColor(15, 23, 42)     // Slate 900
    private val COLOR_TEXT_PRIMARY = BaseColor(15, 23, 42)
    private val COLOR_TEXT_MUTED = BaseColor(100, 116, 139)     // Slate 500
    private val COLOR_BORDER = BaseColor(226, 232, 240)         // Slate 200
    private val COLOR_ROW_ALT = BaseColor(248, 250, 252)       // Slate 50

    // Typography
    private val FONT_BRAND = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 22f, COLOR_EMERALD)
    private val FONT_TITLE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16f, COLOR_SLATE_HEADER)
    private val FONT_SUBTITLE = FontFactory.getFont(FontFactory.HELVETICA, 9.5f, COLOR_TEXT_MUTED)
    private val FONT_SECTION_TITLE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12f, COLOR_DARK_NAVY)
    private val FONT_CELL_LABEL = FontFactory.getFont(FontFactory.HELVETICA, 10f, COLOR_TEXT_PRIMARY)
    private val FONT_CELL_VALUE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10.5f, COLOR_TEXT_PRIMARY)
    private val FONT_HIGHLIGHT_LABEL = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10.5f, COLOR_EMERALD)
    private val FONT_HIGHLIGHT_VALUE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12f, COLOR_EMERALD)
    private val FONT_TABLE_HEADER = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9f, BaseColor.WHITE)
    private val FONT_TABLE_CELL = FontFactory.getFont(FontFactory.HELVETICA, 8.5f, COLOR_TEXT_PRIMARY)
    private val FONT_NOTES = FontFactory.getFont(FontFactory.HELVETICA, 9f, COLOR_TEXT_MUTED)
    private val FONT_FOOTER = FontFactory.getFont(FontFactory.HELVETICA, 8.5f, COLOR_TEXT_MUTED)

    /**
     * Page event listener that applies NexzyMoney diagonal watermarks and running
     * page numbers to every page of the document.
     */
    private class NexzyMoneyWatermarkPageEvents : PdfPageEventHelper() {
        override fun onEndPage(writer: PdfWriter, document: Document) {
            val pageSize = document.pageSize
            val centerX = (pageSize.left + pageSize.right) / 2f
            val centerY = (pageSize.top + pageSize.bottom) / 2f

            // 1. Watermark in Background (directContentUnder)
            val cbUnder: PdfContentByte = writer.directContentUnder
            cbUnder.saveState()
            val gState = PdfGState()
            gState.setFillOpacity(0.07f)
            gState.setStrokeOpacity(0.07f)
            cbUnder.setGState(gState)
            cbUnder.beginText()

            val watermarkBaseFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD).baseFont
            cbUnder.setFontAndSize(watermarkBaseFont, 34f)
            cbUnder.setColorFill(BaseColor.GRAY)

            // Diagonal dual-line watermark across page center (35 degrees)
            cbUnder.showTextAligned(
                Element.ALIGN_CENTER,
                "NEXZYMONEY OFFICIAL REPORT",
                centerX,
                centerY + 24f,
                35f
            )
            cbUnder.showTextAligned(
                Element.ALIGN_CENTER,
                "FINANCIAL INTELLIGENCE SIMULATION",
                centerX,
                centerY - 24f,
                35f
            )
            cbUnder.endText()
            cbUnder.restoreState()

            // 2. Running Page Numbers & Branding in Footer (directContent)
            val cbOver: PdfContentByte = writer.directContent
            cbOver.saveState()

            // Thin divider line above footer
            cbOver.setColorStroke(COLOR_BORDER)
            cbOver.setLineWidth(0.8f)
            cbOver.moveTo(document.leftMargin(), document.bottom() - 8f)
            cbOver.lineTo(document.right(), document.bottom() - 8f)
            cbOver.stroke()

            val pageNumber = writer.pageNumber
            val footerLeft = "NexzyMoney • Financial Intelligence Platform  |  Official Simulation"
            val footerRight = "Page $pageNumber  •  nexzymoney.app"

            ColumnText.showTextAligned(
                cbOver,
                Element.ALIGN_LEFT,
                Phrase(footerLeft, FONT_FOOTER),
                document.leftMargin(),
                document.bottom() - 20f,
                0f
            )
            ColumnText.showTextAligned(
                cbOver,
                Element.ALIGN_RIGHT,
                Phrase(footerRight, FONT_FOOTER),
                document.right(),
                document.bottom() - 20f,
                0f
            )
            cbOver.restoreState()
        }
    }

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
     * Generates a PDF file from a calculator's [StandardResultData] object with watermarking and branding.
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
     * Generates a PDF file from [PdfReportData] with watermarking and branding on every page.
     */
    fun generatePdf(context: Context, reportData: PdfReportData): Result<File> {
        return try {
            val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
            val sanitizedTitle = reportData.calculatorTitle.replace("[^a-zA-Z0-9]".toRegex(), "_")
            val pdfFile = File(reportsDir, "NexzyMoney_${sanitizedTitle}_${System.currentTimeMillis()}.pdf")

            // Create A4 document with 36pt margins
            val document = Document(PageSize.A4, 36f, 36f, 36f, 36f)
            val outputStream = FileOutputStream(pdfFile)
            val writer = PdfWriter.getInstance(document, outputStream)

            // Register watermarking and page footer events
            writer.pageEvent = NexzyMoneyWatermarkPageEvents()

            document.open()

            // 1. Top Decorative Emerald Bar
            val topBarTable = PdfPTable(1).apply {
                widthPercentage = 100f
                spacingAfter = 12f
            }
            val barCell = PdfPCell().apply {
                backgroundColor = COLOR_EMERALD
                fixedHeight = 4f
                border = Rectangle.NO_BORDER
            }
            topBarTable.addCell(barCell)
            document.add(topBarTable)

            // 2. Header: Logo, Tagline, Generation Timestamp
            val headerTable = PdfPTable(2).apply {
                widthPercentage = 100f
                setWidths(floatArrayOf(65f, 35f))
                spacingAfter = 14f
            }

            val brandCell = PdfPCell().apply {
                border = Rectangle.NO_BORDER
                addElement(Paragraph("NexzyMoney", FONT_BRAND))
                addElement(Paragraph("FINANCIAL INTELLIGENCE SIMULATION REPORT", FONT_SUBTITLE))
            }
            headerTable.addCell(brandCell)

            val dateFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US)
            val currentDateStr = dateFormat.format(Date())
            val dateCell = PdfPCell().apply {
                border = Rectangle.NO_BORDER
                val p = Paragraph("Generated: $currentDateStr", FONT_SUBTITLE).apply {
                    alignment = Element.ALIGN_RIGHT
                }
                addElement(p)
                val statusP = Paragraph("Status: Verified Simulation", FONT_SUBTITLE).apply {
                    alignment = Element.ALIGN_RIGHT
                }
                addElement(statusP)
            }
            headerTable.addCell(dateCell)
            document.add(headerTable)

            // 3. Calculator Title Banner Card
            val titleCard = PdfPTable(1).apply {
                widthPercentage = 100f
                spacingAfter = 12f
            }
            val titleCell = PdfPCell().apply {
                backgroundColor = COLOR_ROW_ALT
                borderColor = COLOR_BORDER
                borderWidth = 1f
                setPaddingTop(10f)
                setPaddingBottom(10f)
                setPaddingLeft(14f)
                setPaddingRight(14f)
                addElement(Paragraph(reportData.calculatorTitle, FONT_TITLE))
                val catText = "Category: ${reportData.category.uppercase(Locale.US)}  •  Standard Financial Calculation"
                addElement(Paragraph(catText, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9f, COLOR_EMERALD)))
            }
            titleCard.addCell(titleCell)
            document.add(titleCard)

            // 4. User Details Card (if provided)
            if (reportData.userEmail.isNotBlank() || reportData.userMobile.isNotBlank()) {
                val userTable = PdfPTable(1).apply {
                    widthPercentage = 100f
                    spacingAfter = 14f
                }
                val userCell = PdfPCell().apply {
                    backgroundColor = BaseColor.WHITE
                    borderColor = COLOR_BORDER
                    borderWidth = 1f
                    setPadding(8f)
                    val userText = buildString {
                        append("Prepared For: ")
                        if (reportData.userEmail.isNotBlank()) append(reportData.userEmail)
                        if (reportData.userMobile.isNotBlank()) {
                            if (reportData.userEmail.isNotBlank()) append("  |  ")
                            append("Mob: ${reportData.userMobile}")
                        }
                    }
                    addElement(Paragraph(userText, FONT_SUBTITLE))
                }
                userTable.addCell(userCell)
                document.add(userTable)
            }

            // 5. Summary Metrics Table (Itemized Breakdown)
            if (reportData.summaryMetrics.isNotEmpty()) {
                document.add(Paragraph("Calculation Breakdown & Key Metrics", FONT_SECTION_TITLE).apply {
                    spacingAfter = 8f
                })

                val metricsTable = PdfPTable(2).apply {
                    widthPercentage = 100f
                    setWidths(floatArrayOf(55f, 45f))
                    spacingAfter = 16f
                }

                reportData.summaryMetrics.forEachIndexed { index, item ->
                    val isAlt = index % 2 == 1
                    val cellBg = when {
                        item.isHighlight -> COLOR_EMERALD_LIGHT
                        isAlt -> COLOR_ROW_ALT
                        else -> BaseColor.WHITE
                    }

                    val labelCell = PdfPCell(Phrase(item.label, if (item.isHighlight) FONT_HIGHLIGHT_LABEL else FONT_CELL_LABEL)).apply {
                        backgroundColor = cellBg
                        borderColor = COLOR_BORDER
                        setPaddingTop(7f)
                        setPaddingBottom(7f)
                        setPaddingLeft(10f)
                    }

                    val valueCell = PdfPCell(Phrase(item.value, if (item.isHighlight) FONT_HIGHLIGHT_VALUE else FONT_CELL_VALUE)).apply {
                        backgroundColor = cellBg
                        borderColor = COLOR_BORDER
                        horizontalAlignment = Element.ALIGN_RIGHT
                        setPaddingTop(7f)
                        setPaddingBottom(7f)
                        setPaddingRight(10f)
                    }

                    metricsTable.addCell(labelCell)
                    metricsTable.addCell(valueCell)
                }

                document.add(metricsTable)
            }

            // 6. Progression Schedule / Amortization Table (if available)
            if (reportData.tableHeaders.isNotEmpty() && reportData.tableRows.isNotEmpty()) {
                document.add(Paragraph("Amortization & Progression Schedule", FONT_SECTION_TITLE).apply {
                    spacingAfter = 8f
                })

                val colCount = reportData.tableHeaders.size
                val progressionTable = PdfPTable(colCount).apply {
                    widthPercentage = 100f
                    spacingAfter = 16f
                }

                // Table Headers
                reportData.tableHeaders.forEach { header ->
                    val headerCell = PdfPCell(Phrase(header, FONT_TABLE_HEADER)).apply {
                        backgroundColor = COLOR_SLATE_HEADER
                        borderColor = COLOR_BORDER
                        setPadding(6f)
                        horizontalAlignment = Element.ALIGN_CENTER
                    }
                    progressionTable.addCell(headerCell)
                }

                // Table Rows
                reportData.tableRows.forEachIndexed { rowIndex, row ->
                    val isAlt = rowIndex % 2 == 1
                    val rowBg = if (isAlt) COLOR_ROW_ALT else BaseColor.WHITE
                    row.forEachIndexed { colIndex, cellValue ->
                        val cell = PdfPCell(Phrase(cellValue, FONT_TABLE_CELL)).apply {
                            backgroundColor = rowBg
                            borderColor = COLOR_BORDER
                            setPadding(5f)
                            horizontalAlignment = if (colIndex == 0) Element.ALIGN_CENTER else Element.ALIGN_RIGHT
                        }
                        progressionTable.addCell(cell)
                    }
                }

                document.add(progressionTable)
            }

            // 7. Additional Strategic Notes / Key Assumptions
            if (reportData.additionalNotes.isNotEmpty()) {
                document.add(Paragraph("Key Assumptions & Actionable Insights", FONT_SECTION_TITLE).apply {
                    spacingAfter = 6f
                })

                reportData.additionalNotes.forEach { note ->
                    val notePara = Paragraph("•  $note", FONT_NOTES).apply {
                        spacingAfter = 4f
                        indentationLeft = 8f
                    }
                    document.add(notePara)
                }

                val spacer = Paragraph(" ").apply { spacingAfter = 8f }
                document.add(spacer)
            }

            // 8. Disclaimer & Legal Notice
            val disclaimerTable = PdfPTable(1).apply {
                widthPercentage = 100f
                spacingBefore = 10f
            }
            val disclaimerCell = PdfPCell().apply {
                backgroundColor = COLOR_ROW_ALT
                borderColor = COLOR_BORDER
                borderWidth = 0.5f
                setPadding(8f)
                val disclaimerText = "Disclaimer: This calculation is for educational simulation purposes only and does not constitute formal financial, tax, or investment advice. Market-linked projections depend on macroeconomic factors. Consult a SEBI-registered advisor before executing financial decisions."
                addElement(Paragraph(disclaimerText, FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 7.5f, COLOR_TEXT_MUTED)))
            }
            disclaimerTable.addCell(disclaimerCell)
            document.add(disclaimerTable)

            document.close()
            outputStream.close()

            Result.success(pdfFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Triggers the Android system share sheet for a generated PDF file using FileProvider.
     *
     * @param context Android context
     * @param pdfFile The generated PDF file
     * @param calculatorTitle Title of the calculator for email subject and text snippet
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
                // Return success if file was created even if share intent threw
                return Result.success(file)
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
