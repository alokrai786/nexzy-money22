package com.example.utils

import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PdfReportItem(
    val label: String,
    val value: String,
    val isHighlight: Boolean = false
)

data class PdfReportData(
    val calculatorTitle: String,
    val category: String,
    val userEmail: String,
    val userMobile: String,
    val summaryMetrics: List<PdfReportItem>,
    val additionalNotes: List<String> = emptyList(),
    val tableHeaders: List<String> = emptyList(),
    val tableRows: List<List<String>> = emptyList()
)

object PdfReportGenerator {

    /**
     * Generates a sleek dark-themed PDF summary report matching NexzyMoney's dashboard aesthetic,
     * saves it to app cache storage, and triggers the Android share/open chooser.
     */
    fun generateAndShareReport(context: Context, reportData: PdfReportData): Result<File> {
        return try {
            val document = PdfDocument()

            // Standard A4 dimensions in PostScript points: 595 x 842 pt
            val pageWidth = 595
            val pageHeight = 842
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            // Dark Theme Palette matching NexzyMoney
            val bgDark = AndroidColor.parseColor("#080C11")
            val cardDark = AndroidColor.parseColor("#0F172A")
            val emeraldPrimary = AndroidColor.parseColor("#10B981")
            val sageGreen = AndroidColor.parseColor("#34D399")
            val limeAccent = AndroidColor.parseColor("#A3E635")
            val textPrimary = AndroidColor.parseColor("#F8FAFC")
            val textSecondary = AndroidColor.parseColor("#94A3B8")
            val textMuted = AndroidColor.parseColor("#64748B")
            val borderLine = AndroidColor.parseColor("#1E293B")
            val borderEmerald = AndroidColor.parseColor("#2610B981")

            // 1. Draw Full Screen Background
            val bgPaint = Paint().apply {
                color = bgDark
                style = Paint.Style.FILL
            }
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), bgPaint)
 
            // Watermark (Visible NexzyMoney watermark on page)
            val watermarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.argb(20, 255, 255, 255) // subtle visible white watermark
                textSize = 38f
                isFakeBoldText = true
                textAlign = Paint.Align.CENTER
            }
            canvas.save()
            canvas.rotate(-30f, pageWidth / 2f, pageHeight / 2f)
            canvas.drawText("NEXZYMONEY OFFICIAL REPORT", pageWidth / 2f, (pageHeight / 2f) - 30f, watermarkPaint)
            canvas.drawText("FINANCIAL INTELLIGENCE SIMULATION", pageWidth / 2f, (pageHeight / 2f) + 30f, watermarkPaint)
            canvas.restore()

            // Paints
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

            var currentY = 40f
            val marginX = 40f
            val contentWidth = pageWidth - (marginX * 2)

            // 2. Header Top Bar: NexzyMoney Branding + Emerald Glow
            // Accent gradient bar at very top
            fillPaint.color = emeraldPrimary
            canvas.drawRect(marginX, currentY, marginX + contentWidth, currentY + 4f, fillPaint)
            currentY += 24f

            // Brand Logo & Title
            textPaint.apply {
                color = emeraldPrimary
                textSize = 22f
                isFakeBoldText = true
            }
            canvas.drawText("NexzyMoney", marginX, currentY, textPaint)

            textPaint.apply {
                color = textMuted
                textSize = 10f
                isFakeBoldText = false
            }
            canvas.drawText("FINANCIAL INTELLIGENCE REPORT", marginX + 145f, currentY - 2f, textPaint)

            val dateFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US)
            val currentDateStr = dateFormat.format(Date())
            val dateWidth = textPaint.measureText(currentDateStr)
            canvas.drawText(currentDateStr, pageWidth - marginX - dateWidth, currentY - 2f, textPaint)

            currentY += 12f
            strokePaint.apply {
                color = borderLine
                strokeWidth = 1f
            }
            canvas.drawLine(marginX, currentY, marginX + contentWidth, currentY, strokePaint)
            currentY += 28f

            // 3. Calculator Title Card
            fillPaint.color = cardDark
            canvas.drawRoundRect(marginX, currentY, marginX + contentWidth, currentY + 68f, 12f, 12f, fillPaint)

            strokePaint.apply {
                color = borderEmerald
                strokeWidth = 1.5f
            }
            canvas.drawRoundRect(marginX, currentY, marginX + contentWidth, currentY + 68f, 12f, 12f, strokePaint)

            textPaint.apply {
                color = textPrimary
                textSize = 18f
                isFakeBoldText = true
            }
            canvas.drawText(reportData.calculatorTitle, marginX + 20f, currentY + 30f, textPaint)

            textPaint.apply {
                color = sageGreen
                textSize = 10f
                isFakeBoldText = false
            }
            canvas.drawText("Category: ${reportData.category.uppercase(Locale.US)}  •  Official Calculation Summary", marginX + 20f, currentY + 50f, textPaint)

            currentY += 86f

            // 4. Prepared For (User Details: Email & Mobile) Card
            fillPaint.color = AndroidColor.parseColor("#0C1420")
            canvas.drawRoundRect(marginX, currentY, marginX + contentWidth, currentY + 52f, 8f, 8f, fillPaint)

            strokePaint.apply {
                color = borderLine
                strokeWidth = 1f
            }
            canvas.drawRoundRect(marginX, currentY, marginX + contentWidth, currentY + 52f, 8f, 8f, strokePaint)

            textPaint.apply {
                color = textMuted
                textSize = 9f
                isFakeBoldText = true
            }
            canvas.drawText("PREPARED FOR (CONFIDENTIAL)", marginX + 16f, currentY + 20f, textPaint)

            textPaint.apply {
                color = textPrimary
                textSize = 11f
                isFakeBoldText = false
            }
            canvas.drawText("Email: ${reportData.userEmail}", marginX + 16f, currentY + 38f, textPaint)

            val mobileStr = "Mobile: ${reportData.userMobile}"
            canvas.drawText(mobileStr, marginX + 280f, currentY + 38f, textPaint)

            currentY += 72f

            // 5. Executive Calculation Metrics (2-Column Grid of Cards)
            textPaint.apply {
                color = textPrimary
                textSize = 13f
                isFakeBoldText = true
            }
            canvas.drawText("Executive Financial Summary", marginX, currentY, textPaint)
            currentY += 14f

            val cardSpacing = 12f
            val cardColWidth = (contentWidth - cardSpacing) / 2f
            val cardHeight = 56f

            val items = reportData.summaryMetrics
            for (i in items.indices step 2) {
                // Item 1
                val item1 = items[i]
                val x1 = marginX
                val y1 = currentY

                fillPaint.color = if (item1.isHighlight) AndroidColor.parseColor("#0B2520") else cardDark
                canvas.drawRoundRect(x1, y1, x1 + cardColWidth, y1 + cardHeight, 8f, 8f, fillPaint)

                strokePaint.color = if (item1.isHighlight) emeraldPrimary else borderLine
                strokePaint.strokeWidth = if (item1.isHighlight) 1.5f else 1f
                canvas.drawRoundRect(x1, y1, x1 + cardColWidth, y1 + cardHeight, 8f, 8f, strokePaint)

                textPaint.apply {
                    color = textSecondary
                    textSize = 9.5f
                    isFakeBoldText = false
                }
                canvas.drawText(item1.label, x1 + 14f, y1 + 22f, textPaint)

                textPaint.apply {
                    color = if (item1.isHighlight) limeAccent else textPrimary
                    textSize = 13f
                    isFakeBoldText = true
                }
                canvas.drawText(item1.value, x1 + 14f, y1 + 44f, textPaint)

                // Item 2 (if exists)
                if (i + 1 < items.size) {
                    val item2 = items[i + 1]
                    val x2 = marginX + cardColWidth + cardSpacing
                    val y2 = currentY

                    fillPaint.color = if (item2.isHighlight) AndroidColor.parseColor("#0B2520") else cardDark
                    canvas.drawRoundRect(x2, y2, x2 + cardColWidth, y2 + cardHeight, 8f, 8f, fillPaint)

                    strokePaint.color = if (item2.isHighlight) emeraldPrimary else borderLine
                    strokePaint.strokeWidth = if (item2.isHighlight) 1.5f else 1f
                    canvas.drawRoundRect(x2, y2, x2 + cardColWidth, y2 + cardHeight, 8f, 8f, strokePaint)

                    textPaint.apply {
                        color = textSecondary
                        textSize = 9.5f
                        isFakeBoldText = false
                    }
                    canvas.drawText(item2.label, x2 + 14f, y2 + 22f, textPaint)

                    textPaint.apply {
                        color = if (item2.isHighlight) limeAccent else textPrimary
                        textSize = 13f
                        isFakeBoldText = true
                    }
                    canvas.drawText(item2.value, x2 + 14f, y2 + 44f, textPaint)
                }

                currentY += cardHeight + 10f
            }

            currentY += 14f

            // 6. Detailed Progression Table (if available)
            if (reportData.tableHeaders.isNotEmpty() && reportData.tableRows.isNotEmpty()) {
                textPaint.apply {
                    color = textPrimary
                    textSize = 13f
                    isFakeBoldText = true
                }
                canvas.drawText("Compounding & Amortization Progression", marginX, currentY, textPaint)
                currentY += 12f

                // Table Header row
                val colCount = reportData.tableHeaders.size
                val colWidth = contentWidth / colCount.toFloat()
                val tableHeaderHeight = 24f

                fillPaint.color = AndroidColor.parseColor("#131E2D")
                canvas.drawRoundRect(marginX, currentY, marginX + contentWidth, currentY + tableHeaderHeight, 6f, 6f, fillPaint)

                textPaint.apply {
                    color = sageGreen
                    textSize = 9f
                    isFakeBoldText = true
                }

                reportData.tableHeaders.forEachIndexed { colIdx, header ->
                    val hx = marginX + (colIdx * colWidth) + 10f
                    canvas.drawText(header, hx, currentY + 16f, textPaint)
                }
                currentY += tableHeaderHeight + 4f

                // Table Rows (up to 8 rows fit comfortably on single dark report page)
                val displayRows = reportData.tableRows.take(8)
                displayRows.forEachIndexed { rowIdx, rowCells ->
                    val rowHeight = 22f
                    val rowBg = if (rowIdx % 2 == 0) AndroidColor.parseColor("#0C131D") else AndroidColor.parseColor("#080D14")
                    fillPaint.color = rowBg
                    canvas.drawRect(marginX, currentY, marginX + contentWidth, currentY + rowHeight, fillPaint)

                    rowCells.forEachIndexed { colIdx, cellValue ->
                        textPaint.apply {
                            color = if (colIdx == rowCells.lastIndex) limeAccent else textSecondary
                            textSize = 9f
                            isFakeBoldText = (colIdx == rowCells.lastIndex)
                        }
                        val cx = marginX + (colIdx * colWidth) + 10f
                        canvas.drawText(cellValue, cx, currentY + 15f, textPaint)
                    }
                    currentY += rowHeight
                }
                currentY += 16f
            }

            // 7. Key Notes / Advisory Section
            if (reportData.additionalNotes.isNotEmpty()) {
                fillPaint.color = AndroidColor.parseColor("#0A1916")
                val notesHeight = (reportData.additionalNotes.size * 18f) + 32f
                canvas.drawRoundRect(marginX, currentY, marginX + contentWidth, currentY + notesHeight, 8f, 8f, fillPaint)

                strokePaint.color = borderEmerald
                strokePaint.strokeWidth = 1f
                canvas.drawRoundRect(marginX, currentY, marginX + contentWidth, currentY + notesHeight, 8f, 8f, strokePaint)

                textPaint.apply {
                    color = emeraldPrimary
                    textSize = 10f
                    isFakeBoldText = true
                }
                canvas.drawText("FINANCIAL ADVISORY INSIGHTS", marginX + 14f, currentY + 18f, textPaint)

                textPaint.apply {
                    color = textSecondary
                    textSize = 8.5f
                    isFakeBoldText = false
                }
                var noteY = currentY + 34f
                reportData.additionalNotes.forEach { note ->
                    canvas.drawText("•  $note", marginX + 14f, noteY, textPaint)
                    noteY += 16f
                }
            }

            // 8. Footer Watermark (Mandatory exact phrase)
            val footerY = pageHeight - 35f
            strokePaint.color = borderLine
            strokePaint.strokeWidth = 1f
            canvas.drawLine(marginX, footerY, marginX + contentWidth, footerY, strokePaint)

            textPaint.apply {
                color = textMuted
                textSize = 8.5f
                isFakeBoldText = false
            }
            canvas.drawText("Calculated using NexzyMoney. Download now to plan your finances.", marginX, footerY + 16f, textPaint)

            val disclaimer = "Educational & simulation tool only. Not SEBI registered investment advice."
            val disWidth = textPaint.measureText(disclaimer)
            canvas.drawText(disclaimer, pageWidth - marginX - disWidth, footerY + 16f, textPaint)

            document.finishPage(page)

            // Save File to internal cache
            val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
            val sanitizedTitle = reportData.calculatorTitle.replace("[^a-zA-Z0-9]".toRegex(), "_")
            val pdfFile = File(reportsDir, "NexzyMoney_${sanitizedTitle}_${System.currentTimeMillis()}.pdf")

            FileOutputStream(pdfFile).use { fos ->
                document.writeTo(fos)
            }
            document.close()

            // Open/Share PDF intent if supported by context
            try {
                val contentUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    pdfFile
                )

                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    putExtra(Intent.EXTRA_SUBJECT, "NexzyMoney Financial Report: ${reportData.calculatorTitle}")
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "Calculated using NexzyMoney. Download now to plan your finances.\nAttached is your financial executive report for ${reportData.calculatorTitle}."
                    )
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }

                val chooser = Intent.createChooser(shareIntent, "Download / Share Financial Report PDF").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
            } catch (e: Exception) {
                // In headless tests or stripped environments where FileProvider is not bound,
                // the PDF file is still generated and saved successfully.
            }

            Result.success(pdfFile)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

    /**
     * Generates the PDF file without triggering the system chooser immediately.
     */
    fun generatePdfOnly(context: Context, reportData: PdfReportData): Result<File> {
        return try {
            val document = PdfDocument()
            val pageWidth = 595
            val pageHeight = 842
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            val bgDark = AndroidColor.parseColor("#080C11")
            val emeraldPrimary = AndroidColor.parseColor("#10B981")
            val textPrimary = AndroidColor.parseColor("#F8FAFC")
            val textSecondary = AndroidColor.parseColor("#94A3B8")
            val textMuted = AndroidColor.parseColor("#64748B")
            val borderLine = AndroidColor.parseColor("#1E293B")

            canvas.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), Paint().apply { color = bgDark; style = Paint.Style.FILL })
 
            // Watermark (Visible NexzyMoney watermark on page)
            val watermarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.argb(20, 255, 255, 255) // subtle visible white watermark
                textSize = 38f
                isFakeBoldText = true
                textAlign = Paint.Align.CENTER
            }
            canvas.save()
            canvas.rotate(-30f, pageWidth / 2f, pageHeight / 2f)
            canvas.drawText("NEXZYMONEY OFFICIAL REPORT", pageWidth / 2f, (pageHeight / 2f) - 30f, watermarkPaint)
            canvas.drawText("FINANCIAL INTELLIGENCE SIMULATION", pageWidth / 2f, (pageHeight / 2f) + 30f, watermarkPaint)
            canvas.restore()

            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

            var currentY = 40f
            val marginX = 40f
            val contentWidth = pageWidth - (marginX * 2)

            fillPaint.color = emeraldPrimary
            canvas.drawRect(marginX, currentY, marginX + contentWidth, currentY + 4f, fillPaint)
            currentY += 24f

            textPaint.apply { color = emeraldPrimary; textSize = 22f; isFakeBoldText = true }
            canvas.drawText("NexzyMoney", marginX, currentY, textPaint)

            textPaint.apply { color = textMuted; textSize = 10f; isFakeBoldText = false }
            canvas.drawText("FINANCIAL INTELLIGENCE REPORT", marginX + 145f, currentY - 2f, textPaint)

            val dateFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US)
            val currentDateStr = dateFormat.format(Date())
            val dateWidth = textPaint.measureText(currentDateStr)
            canvas.drawText(currentDateStr, pageWidth - marginX - dateWidth, currentY - 2f, textPaint)

            currentY += 30f
            textPaint.apply { color = textPrimary; textSize = 15f; isFakeBoldText = true }
            canvas.drawText(reportData.calculatorTitle, marginX, currentY, textPaint)

            currentY += 24f
            reportData.summaryMetrics.forEach { item ->
                textPaint.apply { color = if (item.isHighlight) emeraldPrimary else textSecondary; textSize = 11f; isFakeBoldText = item.isHighlight }
                canvas.drawText("${item.label}: ${item.value}", marginX, currentY, textPaint)
                currentY += 18f
            }

            // Footer
            val footerY = pageHeight - 35f
            strokePaint.color = borderLine
            canvas.drawLine(marginX, footerY, marginX + contentWidth, footerY, strokePaint)
            textPaint.apply { color = textMuted; textSize = 8.5f; isFakeBoldText = false }
            canvas.drawText("Calculated using NexzyMoney. Download now to plan your finances.", marginX, footerY + 16f, textPaint)

            document.finishPage(page)

            val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
            val sanitizedTitle = reportData.calculatorTitle.replace("[^a-zA-Z0-9]".toRegex(), "_")
            val pdfFile = File(reportsDir, "NexzyMoney_${sanitizedTitle}_${System.currentTimeMillis()}.pdf")

            FileOutputStream(pdfFile).use { fos -> document.writeTo(fos) }
            document.close()
            Result.success(pdfFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
