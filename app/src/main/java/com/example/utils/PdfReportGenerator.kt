package com.example.utils

import android.content.Context
import java.io.File

/**
 * Backward-compatible wrapper delegating to [PdfGenerator].
 */
object PdfReportGenerator {

    fun generatePdfOnly(context: Context, reportData: PdfReportData): Result<File> {
        return PdfGenerator.generatePdf(context, reportData)
    }

    fun generateAndShareReport(context: Context, reportData: PdfReportData): Result<File> {
        return PdfGenerator.generateAndShare(context, reportData)
    }
}
