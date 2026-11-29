package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.entity.HistoryEntryEntity
import com.example.model.CalculatorType
import com.example.model.CampaignPack
import com.example.shadows.ShadowPdfDocument
import com.example.utils.HistoryShareHelper
import com.example.utils.PdfGenerator
import com.example.utils.PdfReportData
import com.example.utils.PdfReportGenerator
import com.example.utils.PdfReportItem
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Runnable

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], shadows = [ShadowPdfDocument::class])
class PdfAsyncAndCopyRemediationTest {

    @Test
    fun `generatePdfAsync executes rendering off the caller thread using supplied ioDispatcher`(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val callerThreadName = Thread.currentThread().name
        val dispatchedToBackground = AtomicBoolean(false)
        val executor = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "pdf-worker-test-thread")
        }
        val delegate = executor.asCoroutineDispatcher()
        val trackingDispatcher = object : CoroutineDispatcher() {
            override fun dispatch(context: CoroutineContext, block: Runnable) {
                delegate.dispatch(context) {
                    dispatchedToBackground.set(Thread.currentThread().name != callerThreadName)
                    block.run()
                }
            }
        }

        try {
            val reportData = PdfReportData(
                calculatorTitle = "SIP Async Verification",
                category = "SIP & Mutual Funds",
                summaryMetrics = listOf(
                    PdfReportItem("Monthly SIP", "₹15,000", isHighlight = true),
                    PdfReportItem("Projected Corpus", "₹1.02 Crore", isHighlight = false)
                )
            )

            val result = PdfReportGenerator.generatePdfOnlyAsync(
                context = context,
                reportData = reportData,
                ioDispatcher = trackingDispatcher
            )

            assertTrue("Async PDF generation should execute on background dispatcher", dispatchedToBackground.get())
            assertTrue("PDF generation should succeed: ${result.exceptionOrNull()}", result.isSuccess)
            val file = result.getOrThrow()
            assertTrue(file.exists() && file.length() > 0L)
            file.delete()
        } finally {
            executor.shutdown()
        }
    }

    @Test
    fun `HistoryShareHelper generateImageCardFile creates valid png on worker thread`(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val entry = HistoryEntryEntity(
            id = "hist_42",
            calculatorId = "sip",
            mode = "SIMULATION",
            title = "SIP Goal Plan",
            inputsJson = "{}",
            resultSummaryJson = """{"projectedCorpus":"₹1.15 Cr","monthlySip":"₹20,000"}""",
            createdAt = 1_700_000_000_000L,
            isSaved = true
        )
        val executor = Executors.newSingleThreadExecutor()
        try {
            val future = executor.submit<Result<java.io.File>> {
                HistoryShareHelper.generateImageCardFile(context, entry)
            }
            val result = future.get()
            assertTrue("Image card file generation failed: ${result.exceptionOrNull()}", result.isSuccess)
            val file = result.getOrThrow()
            assertTrue(file.exists() && file.length() > 0L)
            file.delete()
        } finally {
            executor.shutdown()
        }
    }

    @Test
    fun `tax year and calculator count copy reflect FY 2026-27 and 45 calculators`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(45, CalculatorType.enabledCalculators.size)
        assertEquals("New Regime (FY 2026-27)", context.getString(R.string.label_regime_new))
        assertTrue(context.getString(R.string.sub_cap_gains).contains("LTCG 12.5%"))
        assertTrue(CalculatorType.CAPITAL_GAINS.shortDesc.contains("FY 2026-27"))
        assertFalse(CalculatorType.CAPITAL_GAINS.shortDesc.contains("Budget 2024"))
        assertTrue(CampaignPack.TAX_AND_WEALTH.headline.contains("FY 2026-27"))
    }
}
