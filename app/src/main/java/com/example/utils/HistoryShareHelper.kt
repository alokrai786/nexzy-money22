package com.example.utils

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.example.data.local.entity.HistoryEntryEntity
import com.example.ui.components.StandardResultData
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Helper to share calculation history records via Android share sheet and FileProvider:
 * 1. PDF report generated on-demand (not permanently stored).
 * 2. WhatsApp formatted text summary with NexzyMoney branding & Play Store link.
 * 3. High-resolution branded image card.
 */
object HistoryShareHelper {

    private const val PLAY_STORE_URL = "https://play.google.com/store/apps/details?id=com.aistudio.nexzymoney.vpxqra"
    private const val BRAND_TAGLINE = "Calculated with NexzyMoney • Smart Wealth Simulator"

    /**
     * Builds a WhatsApp-friendly formatted plain text summary.
     */
    fun buildWhatsAppSummary(entry: HistoryEntryEntity): String {
        val dateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH)
        val dateStr = dateFormat.format(Date(entry.createdAt))

        val summarySb = StringBuilder()
        summarySb.append("📊 *${entry.title}*\n")
        summarySb.append("🕒 Calculated on: $dateStr\n")

        // Parse summary items from resultSummaryJson if available
        try {
            val json = JSONObject(entry.resultSummaryJson)
            val keys = json.keys()
            var count = 0
            while (keys.hasNext() && count < 6) {
                val key = keys.next()
                val value = json.opt(key)
                if (value != null && value.toString().isNotBlank()) {
                    val humanKey = formatKey(key)
                    summarySb.append("• *$humanKey*: $value\n")
                    count++
                }
            }
        } catch (e: Exception) {
            // fallback plain string representation
            if (entry.resultSummaryJson.isNotBlank() && entry.resultSummaryJson != "{}") {
                summarySb.append("• *Summary*: ${entry.resultSummaryJson.take(150)}\n")
            }
        }

        summarySb.append("\n⚡ *$BRAND_TAGLINE*\n")
        summarySb.append("📲 Download on Google Play: $PLAY_STORE_URL\n")
        return summarySb.toString()
    }

    /**
     * Triggers WhatsApp or general text sharing via Android share sheet.
     */
    fun shareWhatsAppText(context: Context, entry: HistoryEntryEntity, isWhatsAppOnly: Boolean = false) {
        val message = buildWhatsAppSummary(entry)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "NexzyMoney Calculation: ${entry.title}")
            putExtra(Intent.EXTRA_TEXT, message)
            if (isWhatsAppOnly) {
                setPackage("com.whatsapp")
            }
        }

        try {
            if (isWhatsAppOnly) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            } else {
                val chooser = Intent.createChooser(intent, "Share via WhatsApp / Text").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
            }
        } catch (e: Exception) {
            // If WhatsApp package is not installed, fallback to standard chooser
            val fallbackChooser = Intent.createChooser(intent.apply { `package` = null }, "Share via").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallbackChooser)
        }
    }

    /**
     * Generates a high-resolution branded shareable image card on-demand and triggers share sheet.
     */
    fun generateAndShareImageCard(context: Context, entry: HistoryEntryEntity): Result<File> {
        val fileResult = generateImageCardFile(context, entry)
        if (fileResult.isSuccess) {
            val imageFile = fileResult.getOrThrow()
            shareImageCardFile(context, entry, imageFile)
        }
        return fileResult
    }

    internal fun generateImageCardFile(context: Context, entry: HistoryEntryEntity): Result<File> {
        return try {
            val width = 1080
            val height = 1350 // 4:5 portrait social format
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            // Background: Dark Fintech gradient / deep slate
            canvas.drawColor(Color.rgb(15, 23, 42)) // #0F172A

            val paint = Paint(Paint.ANTI_ALIAS_FLAG)

            // Accent Emerald Top Bar
            paint.color = Color.rgb(16, 185, 129) // #10B981
            canvas.drawRect(0f, 0f, width.toFloat(), 24f, paint)

            // NexzyMoney Logo & Brand Name
            paint.color = Color.rgb(0, 242, 254) // Cyan / Firozi
            paint.textSize = 42f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("NEXZYMONEY", 72f, 100f, paint)

            paint.color = Color.rgb(148, 163, 184) // Slate 400
            paint.textSize = 28f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            canvas.drawText("Official Financial Simulation Report", 72f, 142f, paint)

            // Divider
            paint.color = Color.rgb(51, 65, 85) // Slate 700
            paint.strokeWidth = 2f
            canvas.drawLine(72f, 180f, (width - 72).toFloat(), 180f, paint)

            // Calculation Title Badge
            paint.color = Color.rgb(30, 41, 59) // Slate 800
            paint.style = Paint.Style.FILL
            canvas.drawRoundRect(72f, 220f, (width - 72).toFloat(), 340f, 24f, 24f, paint)

            paint.color = Color.WHITE
            paint.textSize = 46f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            val titleText = if (entry.title.length > 34) entry.title.take(31) + "..." else entry.title
            canvas.drawText(titleText, 104f, 295f, paint)

            // Results Card Box
            paint.color = Color.rgb(24, 33, 47)
            canvas.drawRoundRect(72f, 380f, (width - 72).toFloat(), 1080f, 24f, 24f, paint)

            var yOffset = 450f
            val itemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(203, 213, 225) // Slate 300
                textSize = 32f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
            val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(52, 211, 153) // Emerald 400
                textSize = 34f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }

            try {
                val json = JSONObject(entry.resultSummaryJson)
                val keys = json.keys()
                var rowsDrawn = 0
                while (keys.hasNext() && rowsDrawn < 8) {
                    val key = keys.next()
                    val value = json.optString(key, "")
                    if (value.isNotBlank()) {
                        val humanLabel = formatKey(key)
                        canvas.drawText(humanLabel, 104f, yOffset, itemPaint)
                        canvas.drawText(value, (width - 104).toFloat(), yOffset, valPaint)

                        // Sub divider
                        paint.color = Color.rgb(39, 51, 69)
                        paint.strokeWidth = 1.5f
                        canvas.drawLine(104f, yOffset + 30f, (width - 104).toFloat(), yOffset + 30f, paint)

                        yOffset += 78f
                        rowsDrawn++
                    }
                }
            } catch (e: Exception) {
                canvas.drawText("Summary: ${entry.resultSummaryJson.take(60)}", 104f, yOffset, itemPaint)
            }

            // Footer / Attribution
            paint.color = Color.rgb(100, 116, 139)
            paint.textSize = 28f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText(BRAND_TAGLINE, width / 2f, 1170f, paint)

            paint.color = Color.rgb(56, 189, 248) // Light blue
            paint.textSize = 26f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            canvas.drawText("Verified Mathematical Model • nexzymoney.app", width / 2f, 1220f, paint)

            paint.color = Color.rgb(71, 85, 105)
            paint.textSize = 22f
            canvas.drawText("Simulated financial projection. Not binding financial advice.", width / 2f, 1270f, paint)

            // Save to cache/share_cards
            val dir = File(context.cacheDir, "share_cards").apply { mkdirs() }
            val imageFile = File(dir, "NexzyMoney_Card_${entry.id}_${System.currentTimeMillis()}.png")
            FileOutputStream(imageFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            Result.success(imageFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun shareImageCardFile(context: Context, entry: HistoryEntryEntity, imageFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            imageFile
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "NexzyMoney Calculation: ${entry.title}")
            putExtra(
                Intent.EXTRA_TEXT,
                "Check out my calculation for *${entry.title}* on NexzyMoney!\n$PLAY_STORE_URL"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(shareIntent, "Share Image Card").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    /**
     * Generates a high-resolution shareable image card on [ioDispatcher] and shares it on Main thread.
     */
    suspend fun generateAndShareImageCardAsync(
        context: Context,
        entry: HistoryEntryEntity,
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO
    ): Result<File> {
        val fileResult = withContext(ioDispatcher) {
            generateImageCardFile(context, entry)
        }
        if (fileResult.isSuccess) {
            val imageFile = fileResult.getOrThrow()
            withContext(Dispatchers.Main.immediate) {
                runCatching {
                    shareImageCardFile(context, entry, imageFile)
                }
            }
        }
        return fileResult
    }

    /**
     * Generates a PDF on-demand from the stored history item and shares it via Android share sheet.
     */
    fun generateAndSharePdfOnDemand(context: Context, entry: HistoryEntryEntity): Result<File> {
        return try {
            val reportData = buildHistoryPdfReportData(entry)
            PdfGenerator.generateAndShare(context, reportData)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Generates a PDF on-demand on [ioDispatcher] and opens the Android share sheet on Main thread.
     */
    suspend fun generateAndSharePdfOnDemandAsync(
        context: Context,
        entry: HistoryEntryEntity,
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO
    ): Result<File> {
        val reportData = buildHistoryPdfReportData(entry)
        return PdfGenerator.generateAndShareAsync(context, reportData, ioDispatcher)
    }

    private fun buildHistoryPdfReportData(entry: HistoryEntryEntity): PdfReportData {
        val reportItems = mutableListOf<PdfReportItem>()
        try {
            val json = JSONObject(entry.resultSummaryJson)
            val keys = json.keys()
            var first = true
            while (keys.hasNext()) {
                val key = keys.next()
                val value = json.optString(key, "")
                if (value.isNotBlank()) {
                    reportItems.add(
                        PdfReportItem(
                            label = formatKey(key),
                            value = value,
                            isHighlight = first
                        )
                    )
                    first = false
                }
            }
        } catch (_: Exception) {
            reportItems.add(PdfReportItem("Details", entry.resultSummaryJson, true))
        }

        return PdfReportData(
            calculatorTitle = entry.title,
            category = "NexzyMoney Simulation History",
            summaryMetrics = reportItems,
            additionalNotes = listOf(
                "This report was reconstructed on-demand from your saved NexzyMoney history.",
                "Date Created: ${SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH).format(Date(entry.createdAt))}",
                "Store link: $PLAY_STORE_URL"
            )
        )
    }

    private fun formatKey(key: String): String {
        return key.replace(Regex("([a-z])([A-Z])"), "$1 $2")
            .replace("_", " ")
            .split(" ")
            .joinToString(" ") { it.replaceFirstChar { char -> char.uppercase() } }
    }
}
