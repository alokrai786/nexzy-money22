package com.example.utils

import android.content.Context
import java.io.File
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

/**
 * Backward-compatible wrapper delegating to [PdfGenerator].
 */
object PdfReportGenerator {

    fun generatePdfOnly(context: Context, reportData: PdfReportData): Result<File> {
        return PdfGenerator.generatePdf(context, reportData)
    }

    suspend fun generatePdfOnlyAsync(
        context: Context,
        reportData: PdfReportData,
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO
    ): Result<File> {
        return PdfGenerator.generatePdfAsync(context, reportData, ioDispatcher)
    }

    fun generateAndShareReport(context: Context, reportData: PdfReportData): Result<File> {
        return PdfGenerator.generateAndShare(context, reportData)
    }

    suspend fun generateAndShareReportAsync(
        context: Context,
        reportData: PdfReportData,
        ioDispatcher: CoroutineDispatcher = Dispatchers.IO
    ): Result<File> {
        return PdfGenerator.generateAndShareAsync(context, reportData, ioDispatcher)
    }
}
