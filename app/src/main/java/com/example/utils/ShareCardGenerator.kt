package com.example.utils

import android.content.Context
import android.graphics.*
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.ceil

data class ShareCardData(
    val title: String, // "MY FINANCIAL MILESTONE" or "MY AI WEALTH ANALYSIS"
    val goalStatement: String, // "My goal: Work towards buying my home by age 35."
    val metrics: List<Pair<String, String>>, // Label to Value
    val isAiGenerated: Boolean = false,
    val summaryNote: String? = null
)

object ShareCardGenerator {

    /**
     * Generates a 1080x1440 portrait financial milestone card optimized for WhatsApp Status,
     * Instagram Stories, and messaging preview.
     */
    fun generateCardBitmap(data: ShareCardData): Bitmap {
        val width = 1080
        val height = 1440
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Palette
        val bgDark = Color.parseColor("#080C11")
        val cardBg = Color.parseColor("#0F172A")
        val emeraldPrimary = Color.parseColor("#10B981")
        val sageGreen = Color.parseColor("#34D399")
        val limeAccent = Color.parseColor("#A3E635")
        val pinkAccent = Color.parseColor("#EC4899")
        val textPrimary = Color.parseColor("#F8FAFC")
        val textSecondary = Color.parseColor("#94A3B8")
        val textMuted = Color.parseColor("#64748B")
        val borderEmerald = Color.parseColor("#3310B981")
        val cardBorder = Color.parseColor("#1E293B")

        // 1. Full Background
        canvas.drawColor(bgDark)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Decorative background subtle gradient glow
        val radialPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                width / 2f,
                300f,
                600f,
                Color.parseColor("#1A10B981"),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), radialPaint)

        // 2. Central Glass Card
        val cardMargin = 60f
        val cardRect = RectF(cardMargin, 80f, width - cardMargin, height - 80f)
        fillPaint.color = cardBg
        canvas.drawRoundRect(cardRect, 32f, 32f, fillPaint)

        strokePaint.color = if (data.isAiGenerated) borderEmerald else borderEmerald
        strokePaint.strokeWidth = 3f
        canvas.drawRoundRect(cardRect, 32f, 32f, strokePaint)

        // Top Accent Strip
        fillPaint.color = if (data.isAiGenerated) pinkAccent else emeraldPrimary
        canvas.drawRoundRect(RectF(cardMargin + 40f, 80f, width - cardMargin - 40f, 90f), 5f, 5f, fillPaint)

        var currentY = 160f

        // 3. Header Branding
        textPaint.apply {
            color = emeraldPrimary
            textSize = 34f
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("NEXZYMONEY", width / 2f, currentY, textPaint)

        currentY += 40f
        textPaint.apply {
            color = textMuted
            textSize = 18f
            isFakeBoldText = false
            letterSpacing = 0.2f
        }
        canvas.drawText("FINANCIAL INTELLIGENCE • WEALTH MILESTONE", width / 2f, currentY, textPaint)
        textPaint.letterSpacing = 0f

        currentY += 60f
        strokePaint.color = cardBorder
        strokePaint.strokeWidth = 2f
        canvas.drawLine(cardMargin + 50f, currentY, width - cardMargin - 50f, currentY, strokePaint)

        currentY += 65f

        // 4. Card Title
        textPaint.apply {
            color = if (data.isAiGenerated) pinkAccent else limeAccent
            textSize = 36f
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(data.title.uppercase(), width / 2f, currentY, textPaint)

        currentY += 70f

        // 5. Goal Statement / Quote Card
        val quoteRect = RectF(cardMargin + 40f, currentY, width - cardMargin - 40f, currentY + 160f)
        fillPaint.color = Color.parseColor("#151E32")
        canvas.drawRoundRect(quoteRect, 20f, 20f, fillPaint)

        strokePaint.color = Color.parseColor("#25324B")
        strokePaint.strokeWidth = 1.5f
        canvas.drawRoundRect(quoteRect, 20f, 20f, strokePaint)

        textPaint.apply {
            color = textPrimary
            textSize = 28f
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("“${data.goalStatement}”", width / 2f, currentY + 70f, textPaint)

        textPaint.apply {
            color = textSecondary
            textSize = 20f
            isFakeBoldText = false
        }
        val subtext = if (data.isAiGenerated) "Plan generated by NexzyMoney AI" else "Personal wealth milestone projection"
        canvas.drawText(subtext, width / 2f, currentY + 115f, textPaint)

        currentY += 210f

        // 6. Metrics Grid (2x2)
        val metrics = data.metrics.take(4)
        val metricBoxWidth = (width - (cardMargin * 2) - 100f) / 2f
        val metricBoxHeight = 150f

        for (i in metrics.indices) {
            val col = i % 2
            val row = i / 2

            val left = cardMargin + 40f + (col * (metricBoxWidth + 20f))
            val top = currentY + (row * (metricBoxHeight + 20f))
            val rect = RectF(left, top, left + metricBoxWidth, top + metricBoxHeight)

            fillPaint.color = Color.parseColor("#131D2D")
            canvas.drawRoundRect(rect, 16f, 16f, fillPaint)

            strokePaint.color = borderEmerald
            strokePaint.strokeWidth = 1.5f
            canvas.drawRoundRect(rect, 16f, 16f, strokePaint)

            // Label
            textPaint.apply {
                color = textSecondary
                textSize = 20f
                isFakeBoldText = false
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(metrics[i].first, rect.centerX(), rect.top + 50f, textPaint)

            // Value
            textPaint.apply {
                color = if (i == 0 || i == 3) emeraldPrimary else textPrimary
                textSize = 30f
                isFakeBoldText = true
            }
            canvas.drawText(metrics[i].second, rect.centerX(), rect.top + 105f, textPaint)
        }

        currentY += (ceil(metrics.size / 2.0) * (metricBoxHeight + 20f)).toFloat() + 30f

        // 7. Optional Summary / AI Note
        if (!data.summaryNote.isNullOrBlank()) {
            textPaint.apply {
                color = textSecondary
                textSize = 20f
                isFakeBoldText = false
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(data.summaryNote.take(70), width / 2f, currentY, textPaint)
            currentY += 45f
        }

        // 8. AI Disclaimer if applicable
        if (data.isAiGenerated) {
            textPaint.apply {
                color = Color.parseColor("#F59E0B") // Amber
                textSize = 18f
                isFakeBoldText = true
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("AI-generated analysis — actual results may differ.", width / 2f, currentY, textPaint)
            currentY += 40f
        }

        // 9. Mandatory Footer Watermark
        val footerLineY = height - 160f
        strokePaint.color = cardBorder
        canvas.drawLine(cardMargin + 50f, footerLineY, width - cardMargin - 50f, footerLineY, strokePaint)

        textPaint.apply {
            color = sageGreen
            textSize = 22f
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "Calculated using NexzyMoney. Download now to plan your finances.",
            width / 2f,
            height - 115f,
            textPaint
        )

        val dateStr = SimpleDateFormat("dd MMMM yyyy", Locale.US).format(Date())
        textPaint.apply {
            color = textMuted
            textSize = 16f
            isFakeBoldText = false
        }
        canvas.drawText("Generated on $dateStr", width / 2f, height - 90f, textPaint)

        return bitmap
    }

    /**
     * Saves generated share card to cache directory as PNG.
     */
    fun saveCardToFile(context: Context, bitmap: Bitmap, title: String): Result<File> {
        return try {
            val dir = File(context.cacheDir, "share_cards").apply { mkdirs() }
            val cleanTitle = title.replace("[^a-zA-Z0-9]".toRegex(), "_")
            val file = File(dir, "NexzyMoney_Card_${cleanTitle}_${System.currentTimeMillis()}.png")

            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
