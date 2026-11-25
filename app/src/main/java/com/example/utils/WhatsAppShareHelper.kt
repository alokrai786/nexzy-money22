package com.example.utils

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File

/**
 * Helper for sharing financial PDF reports, milestone image cards, and AI summaries
 * to WhatsApp with fallback to the standard Android Sharesheet.
 */
object WhatsAppShareHelper {

    private const val WHATSAPP_PACKAGE = "com.whatsapp"

    fun isWhatsAppInstalled(context: Context): Boolean {
        return try {
            val packageManager = context.packageManager
            packageManager.getPackageInfo(WHATSAPP_PACKAGE, PackageManager.GET_ACTIVITIES)
            true
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Shares a PDF report file via WhatsApp if available, or system Sharesheet.
     */
    fun sharePdf(
        context: Context,
        pdfFile: File,
        title: String,
        targetWhatsApp: Boolean = false
    ) {
        try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Calculated using NexzyMoney. Download now to plan your finances.\nAttached: $title"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (targetWhatsApp && isWhatsAppInstalled(context)) {
                    setPackage(WHATSAPP_PACKAGE)
                }
            }

            val chooser = if (targetWhatsApp && isWhatsAppInstalled(context)) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            } else {
                Intent.createChooser(intent, "Share Report via...").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, "Could not open share menu: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Shares a financial milestone image card via WhatsApp or Android Sharesheet.
     */
    fun shareImage(
        context: Context,
        imageFile: File,
        caption: String,
        targetWhatsApp: Boolean = false
    ) {
        try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                imageFile
            )

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (targetWhatsApp && isWhatsAppInstalled(context)) {
                    setPackage(WHATSAPP_PACKAGE)
                }
            }

            val chooser = if (targetWhatsApp && isWhatsAppInstalled(context)) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            } else {
                Intent.createChooser(intent, "Share Milestone Card via...").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, "Could not open share menu: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    const val OFFICIAL_APP_LINK = "https://nexzymoney.app"

    /**
     * Generates a concise, calculator-specific WhatsApp message with primary results,
     * key supporting metrics, and the official NexzyMoney link.
     */
    fun shareCalculationToWhatsApp(
        context: Context,
        calculatorTitle: String,
        primaryResultText: String,
        supportingMetrics: List<Pair<String, String>> = emptyList(),
        appLink: String = OFFICIAL_APP_LINK
    ) {
        val metricsFormatted = if (supportingMetrics.isNotEmpty()) {
            "\n" + supportingMetrics.take(3).joinToString("\n") { "• ${it.first}: ${it.second}" }
        } else ""
        val message = "Calculated with NexzyMoney: My $calculatorTitle is $primaryResultText.$metricsFormatted\n\nTry the NexzyMoney financial calculators: $appLink"
        shareText(context, message, targetWhatsApp = true)
    }

    /**
     * Generates a concise, calculator-specific Email with primary results,
     * key supporting metrics, and the official NexzyMoney link.
     */
    fun shareCalculationToEmail(
        context: Context,
        calculatorTitle: String,
        primaryResultText: String,
        supportingMetrics: List<Pair<String, String>> = emptyList(),
        appLink: String = OFFICIAL_APP_LINK
    ) {
        val metricsFormatted = if (supportingMetrics.isNotEmpty()) {
            "\n\nKey Breakdown:\n" + supportingMetrics.take(8).joinToString("\n") { "• ${it.first}: ${it.second}" }
        } else ""
        val subject = "NexzyMoney Report: $calculatorTitle"
        val body = "NexzyMoney Calculation Summary\n\n$calculatorTitle: $primaryResultText$metricsFormatted\n\nPlan your finances with NexzyMoney: $appLink"
        shareTextViaEmail(context, subject, body)
    }

    /**
     * Opens the user's Email client with pre-filled subject and body, falling back to Sharesheet if needed.
     */
    fun shareTextViaEmail(
        context: Context,
        subject: String,
        body: String
    ) {
        try {
            val mailtoIntent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:")
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = if (mailtoIntent.resolveActivity(context.packageManager) != null) {
                Intent.createChooser(mailtoIntent, "Send via Email...").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } else {
                val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, subject)
                    putExtra(Intent.EXTRA_TEXT, body)
                }
                Intent.createChooser(fallbackIntent, "Send via Email...").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, "Could not open email app: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Generates a concise, calculator-specific Email with primary results,
     * key supporting metrics, and the official NexzyMoney link.
     */
    fun shareCalculationToEmail(
        context: Context,
        calculatorTitle: String,
        primaryResultText: String,
        supportingMetrics: List<Pair<String, String>> = emptyList(),
        appLink: String = OFFICIAL_APP_LINK
    ) {
        val metricsFormatted = if (supportingMetrics.isNotEmpty()) {
            "\n\nKey Breakdown:\n" + supportingMetrics.take(8).joinToString("\n") { "• ${it.first}: ${it.second}" }
        } else ""
        val subject = "NexzyMoney Report: $calculatorTitle"
        val body = "NexzyMoney Calculation Summary\n\n$calculatorTitle: $primaryResultText$metricsFormatted\n\nPlan your finances with NexzyMoney: $appLink"
        shareTextViaEmail(context, subject, body)
    }

    /**
     * Opens the user's Email client with pre-filled subject and body, falling back to Sharesheet if needed.
     */
    fun shareTextViaEmail(
        context: Context,
        subject: String,
        body: String
    ) {
        try {
            val mailtoIntent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:")
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = if (mailtoIntent.resolveActivity(context.packageManager) != null) {
                Intent.createChooser(mailtoIntent, "Send via Email...").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } else {
                val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, subject)
                    putExtra(Intent.EXTRA_TEXT, body)
                }
                Intent.createChooser(fallbackIntent, "Send via Email...").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, "Could not open email app: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Generates a concise, calculator-specific Email with primary results,
     * key supporting metrics, and the official NexzyMoney link.
     */
    fun shareCalculationToEmail(
        context: Context,
        calculatorTitle: String,
        primaryResultText: String,
        supportingMetrics: List<Pair<String, String>> = emptyList(),
        appLink: String = OFFICIAL_APP_LINK
    ) {
        val metricsFormatted = if (supportingMetrics.isNotEmpty()) {
            "\n\nKey Breakdown:\n" + supportingMetrics.take(8).joinToString("\n") { "• ${it.first}: ${it.second}" }
        } else ""
        val subject = "NexzyMoney Report: $calculatorTitle"
        val body = "NexzyMoney Calculation Summary\n\n$calculatorTitle: $primaryResultText$metricsFormatted\n\nPlan your finances with NexzyMoney: $appLink"
        shareTextViaEmail(context, subject, body)
    }

    /**
     * Opens the user's Email client with pre-filled subject and body, falling back to Sharesheet if needed.
     */
    fun shareTextViaEmail(
        context: Context,
        subject: String,
        body: String
    ) {
        try {
            val mailtoIntent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:")
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = if (mailtoIntent.resolveActivity(context.packageManager) != null) {
                Intent.createChooser(mailtoIntent, "Send via Email...").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } else {
                val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, subject)
                    putExtra(Intent.EXTRA_TEXT, body)
                }
                Intent.createChooser(fallbackIntent, "Send via Email...").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, "Could not open email app: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Generates a concise, calculator-specific Email with primary results,
     * key supporting metrics, and the official NexzyMoney link.
     */
    fun shareCalculationToEmail(
        context: Context,
        calculatorTitle: String,
        primaryResultText: String,
        supportingMetrics: List<Pair<String, String>> = emptyList(),
        appLink: String = OFFICIAL_APP_LINK
    ) {
        val metricsFormatted = if (supportingMetrics.isNotEmpty()) {
            "\n\nKey Breakdown:\n" + supportingMetrics.take(8).joinToString("\n") { "• ${it.first}: ${it.second}" }
        } else ""
        val subject = "NexzyMoney Report: $calculatorTitle"
        val body = "NexzyMoney Calculation Summary\n\n$calculatorTitle: $primaryResultText$metricsFormatted\n\nPlan your finances with NexzyMoney: $appLink"
        shareTextViaEmail(context, subject, body)
    }

    /**
     * Opens the user's Email client with pre-filled subject and body, falling back to Sharesheet if needed.
     */
    fun shareTextViaEmail(
        context: Context,
        subject: String,
        body: String
    ) {
        try {
            val mailtoIntent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:")
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = if (mailtoIntent.resolveActivity(context.packageManager) != null) {
                Intent.createChooser(mailtoIntent, "Send via Email...").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } else {
                val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, subject)
                    putExtra(Intent.EXTRA_TEXT, body)
                }
                Intent.createChooser(fallbackIntent, "Send via Email...").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, "Could not open email app: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Shares text via WhatsApp or Android Sharesheet.
     */
    fun shareText(
        context: Context,
        text: String,
        targetWhatsApp: Boolean = false
    ) {
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
                if (targetWhatsApp && isWhatsAppInstalled(context)) {
                    setPackage(WHATSAPP_PACKAGE)
                }
            }

            val chooser = if (targetWhatsApp && isWhatsAppInstalled(context)) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            } else {
                Intent.createChooser(intent, "Share via...").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, "Could not open share menu: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }
}
