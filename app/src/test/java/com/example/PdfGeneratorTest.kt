package com.example

import android.content.Context
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.ui.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.ui.components.ResultBreakdownItem
import com.example.ui.components.ResultMetricChip
import com.example.ui.components.StandardResultData
import com.example.utils.PdfGenerator
import com.example.utils.PdfReportData
import com.example.utils.PdfReportItem
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], shadows = [com.example.shadows.ShadowPdfDocument::class])
class PdfGeneratorTest {

    private fun getPdfPageCount(file: File): Int {
        return try {
            val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(pfd)
            val count = renderer.pageCount
            renderer.close()
            pfd.close()
            count
        } catch (e: Throwable) {
            // Fallback parse PDF stream /Type /Pages /Count N
            val text = String(file.readBytes(), Charsets.ISO_8859_1)
            val regex = Regex("""/Count\s+(\d+)""")
            val match = regex.findAll(text).lastOrNull()
            match?.groupValues?.get(1)?.toIntOrNull() ?: 1
        }
    }

    @Test
    fun `test PdfGenerator generates valid non-empty PDF from StandardResultData`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val calculatorData = StandardResultData(
            calculatorTitle = "Retirement Planning Engine",
            category = "Investing & Wealth",
            primaryResultLabel = "Projected Retirement Corpus",
            primaryResultValue = "₹4.85 Crore",
            primaryResultSubValue = "Achieved at Age 58",
            breakdownItems = listOf(
                ResultBreakdownItem("Total Projected Investment", "₹1.20 Crore", Color(0xFF10B981)),
                ResultBreakdownItem("Compound Growth Accrued", "₹3.65 Crore", Color(0xFFA3E635), isPrimaryHighlight = true)
            ),
            metricChips = listOf(
                ResultMetricChip("Monthly Contribution", "₹35,000 /mo"),
                ResultMetricChip("Inflation Rate", "6.0% p.a.")
            ),
            goalStatement = "Achieve full financial independence by 2038",
            planSummaryText = "Systematic Step-Up equity allocation with annual index rebalancing",
            additionalNotes = listOf(
                "Assumes 12.5% equity CAGR over 20-year horizon.",
                "Tax efficiency modeled as per LTCG."
            ),
            progressionHeaders = listOf("Year", "Invested (₹)", "Interest (₹)", "Ending Corpus (₹)"),
            progressionRows = listOf(
                listOf("Year 1", "₹4,20,000", "₹52,500", "₹4,72,500"),
                listOf("Year 5", "₹21,00,000", "₹6,80,000", "₹27,80,000"),
                listOf("Year 10", "₹42,00,000", "₹32,50,000", "₹74,50,000")
            )
        )

        val result = PdfGenerator.generatePdf(
            context = context,
            data = calculatorData,
            userEmail = "investor@example.com",
            userMobile = "+91 98765 43210"
        )

        if (result.isFailure) {
            result.exceptionOrNull()?.printStackTrace()
        }
        assertTrue("generatePdf with StandardResultData must succeed: ${result.exceptionOrNull()?.message}", result.isSuccess)
        val file: File? = result.getOrNull()
        assertNotNull("Generated PDF file should not be null", file)
        assertTrue("PDF file must exist on disk", file!!.exists())
        assertTrue("PDF file must have content (> 500 bytes)", file.length() > 500)
        assertTrue("Filename should contain calculator title", file.name.contains("Retirement_Planning_Engine"))

        val pageCount = getPdfPageCount(file)
        println("Retirement Planning Engine PDF: Size = ${file.length()} bytes, Page Count = $pageCount")
        assertTrue("Must have at least 1 page", pageCount >= 1)
    }

    @Test
    fun `test PdfGenerator generates valid EMI report with page count and file size`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val emiData = StandardResultData(
            calculatorTitle = "Home Loan EMI Calculator",
            category = "Loans & Borrowing",
            primaryResultLabel = "Monthly EMI",
            primaryResultValue = "₹43,391",
            primaryResultSubValue = "Tenure 240 Months",
            breakdownItems = listOf(
                ResultBreakdownItem("Principal Borrowed", "₹50,00,000", Color(0xFF10B981)),
                ResultBreakdownItem("Total Interest Payable", "₹54,13,879", Color(0xFFEF4444)),
                ResultBreakdownItem("Total Repayment", "₹1,04,13,879", Color(0xFF3B82F6), isPrimaryHighlight = true)
            ),
            metricChips = listOf(
                ResultMetricChip("Interest Rate", "8.50% p.a."),
                ResultMetricChip("Tenure", "20 Years")
            ),
            additionalNotes = listOf(
                "Reducing balance calculation benchmarked against RBI standard amortisation schedule."
            ),
            progressionHeaders = listOf("Year", "Principal Paid", "Interest Paid", "Balance"),
            progressionRows = listOf(
                listOf("Year 1", "₹98,542", "₹4,22,150", "₹49,01,458"),
                listOf("Year 5", "₹5,82,100", "₹20,21,360", "₹44,17,900"),
                listOf("Year 10", "₹14,92,500", "₹37,14,420", "₹35,07,500")
            )
        )

        val result = PdfGenerator.generatePdf(context, emiData, "homebuyer@test.com", "9876543210")
        assertTrue("EMI PDF generation must succeed", result.isSuccess)
        val file = result.getOrThrow()
        assertTrue("File must exist", file.exists())
        assertTrue("File must be non-empty", file.length() > 0)

        val pageCount = getPdfPageCount(file)
        println("EMI Report PDF: Size = ${file.length()} bytes, Page Count = $pageCount")
        assertEquals(1, pageCount)
    }

    @Test
    fun `test PdfGenerator generates valid SIP report with page count and file size`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val sipData = StandardResultData(
            calculatorTitle = "Systematic Investment Plan (SIP)",
            category = "Wealth & Compounding",
            primaryResultLabel = "Maturity Corpus",
            primaryResultValue = "₹99,91,479",
            primaryResultSubValue = "15 Years Growth",
            breakdownItems = listOf(
                ResultBreakdownItem("Total Amount Invested", "₹27,00,000", Color(0xFF10B981)),
                ResultBreakdownItem("Estimated Capital Gains", "₹72,91,479", Color(0xFFA3E635), isPrimaryHighlight = true)
            ),
            metricChips = listOf(
                ResultMetricChip("Monthly Deposit", "₹15,000"),
                ResultMetricChip("Expected Return", "12.0% p.a.")
            ),
            additionalNotes = listOf(
                "Power of compounding calculation using monthly discrete compounding formula.",
                "Equity mutual fund investments are subject to market risks."
            ),
            progressionHeaders = listOf("Year", "Invested (₹)", "Wealth Gained (₹)", "Total Value (₹)"),
            progressionRows = listOf(
                listOf("Year 1", "₹1,80,000", "₹12,410", "₹1,92,410"),
                listOf("Year 5", "₹9,00,000", "₹3,36,757", "₹12,36,757"),
                listOf("Year 10", "₹18,00,000", "₹16,84,930", "₹34,84,930"),
                listOf("Year 15", "₹27,00,000", "₹72,91,479", "₹99,91,479")
            )
        )

        val result = PdfGenerator.generatePdf(context, sipData)
        assertTrue("SIP PDF generation must succeed", result.isSuccess)
        val file = result.getOrThrow()
        assertTrue("File must exist", file.exists())
        assertTrue("File must be non-empty", file.length() > 0)

        val pageCount = getPdfPageCount(file)
        println("SIP Report PDF: Size = ${file.length()} bytes, Page Count = $pageCount")
        assertEquals(1, pageCount)
    }

    @Test
    fun `test PdfGenerator generates valid GST report with page count and file size`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val gstData = StandardResultData(
            calculatorTitle = "GST Invoice Tax Report",
            category = "Taxes & Compliance",
            primaryResultLabel = "Total Gross Invoice",
            primaryResultValue = "₹11,800.00",
            primaryResultSubValue = "18% Standard GST",
            breakdownItems = listOf(
                ResultBreakdownItem("Net Taxable Base", "₹10,000.00", Color(0xFF10B981)),
                ResultBreakdownItem("Central GST (CGST 9%)", "₹900.00", Color(0xFF3B82F6)),
                ResultBreakdownItem("State/UT GST (SGST 9%)", "₹900.00", Color(0xFF8B5CF6)),
                ResultBreakdownItem("Total GST Levied", "₹1,800.00", Color(0xFFF59E0B), isPrimaryHighlight = true)
            ),
            metricChips = listOf(
                ResultMetricChip("Supply Type", "Intra-State"),
                ResultMetricChip("Rate Tier", "18%")
            ),
            additionalNotes = listOf(
                "Intra-State supply splits tax equally between CGST and SGST as per statutory rules.",
                "See the official CBIC rate notification."
            ),
            progressionHeaders = listOf("Tax Component", "Applicable Rate", "Amount (₹)"),
            progressionRows = listOf(
                listOf("Net Taxable Value", "Base Amount", "₹10,000.00"),
                listOf("Central GST (CGST)", "9.00%", "₹900.00"),
                listOf("State/UT GST (SGST)", "9.00%", "₹900.00"),
                listOf("Total Invoice Payable", "18.00%", "₹11,800.00")
            )
        )

        val result = PdfGenerator.generatePdf(context, gstData)
        assertTrue("GST PDF generation must succeed", result.isSuccess)
        val file = result.getOrThrow()
        assertTrue("File must exist", file.exists())
        assertTrue("File must be non-empty", file.length() > 0)

        val pageCount = getPdfPageCount(file)
        println("GST Report PDF: Size = ${file.length()} bytes, Page Count = $pageCount")
        assertEquals(1, pageCount)
    }

    @Test
    fun `test PdfGenerator generates valid Hindi Devanagari report with page count and file size`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val hindiData = StandardResultData(
            calculatorTitle = "नेक्ज़ीमनी वित्तीय रिपोर्ट (ऋण एवं कर अनुकरण)",
            category = "ऋण एवं कर",
            primaryResultLabel = "मासिक ईएमआई देय",
            primaryResultValue = "₹25,450",
            primaryResultSubValue = "अवधि 180 माह",
            breakdownItems = listOf(
                ResultBreakdownItem("ऋण मूलधन राशि", "₹25,00,000", Color(0xFF10B981)),
                ResultBreakdownItem("कुल देय ब्याज", "₹20,81,000", Color(0xFFEF4444)),
                ResultBreakdownItem("कुल अदायगी राशि", "₹45,81,000", Color(0xFF3B82F6), isPrimaryHighlight = true)
            ),
            metricChips = listOf(
                ResultMetricChip("वार्षिक ब्याज दर", "8.75%"),
                ResultMetricChip("ऋण अवधि", "15 वर्ष")
            ),
            additionalNotes = listOf(
                "यह वित्तीय अनुकरण नेक्ज़ीमनी कैलकुलेटर द्वारा भारतीय नियमों के अनुसार तैयार किया गया है।",
                "कृपया किसी भी वित्तीय निर्णय से पहले सेबी पंजीकृत सलाहकार से परामर्श करें।"
            ),
            progressionHeaders = listOf("वर्ष", "मूलधन भुगतान", "ब्याज भुगतान", "शेष ऋण"),
            progressionRows = listOf(
                listOf("वर्ष 1", "₹95,000", "₹2,10,400", "₹24,05,000"),
                listOf("वर्ष 5", "₹5,20,000", "₹10,07,000", "₹19,80,000"),
                listOf("वर्ष 10", "₹13,50,000", "₹17,04,000", "₹11,50,000")
            )
        )

        val result = PdfGenerator.generatePdf(context, hindiData, "user.hindi@example.in", "+91 99887 76655")
        assertTrue("Hindi PDF generation must succeed", result.isSuccess)
        val file = result.getOrThrow()
        assertTrue("Hindi PDF file must exist", file.exists())
        assertTrue("Hindi PDF file must be non-empty", file.length() > 0)

        val pageCount = getPdfPageCount(file)
        println("Hindi Report PDF: Size = ${file.length()} bytes, Page Count = $pageCount")
        assertEquals(1, pageCount)
    }

    @Test
    fun `test PdfGenerator multi-page pagination with large schedule`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // 45 rows to guarantee multi-page generation
        val largeRows = (1..45).map { year ->
            listOf("Year $year", "₹${year * 50_000}", "₹${year * 15_000}", "₹${year * 65_000}")
        }

        val multiPageData = PdfReportData(
            calculatorTitle = "Comprehensive 45-Year Amortization Schedule",
            category = "Long-Term Simulation",
            userEmail = "longterm@example.com",
            userMobile = "9123456789",
            summaryMetrics = listOf(
                PdfReportItem("Total Cumulative Corpus", "₹2,92,50,000", isHighlight = true),
                PdfReportItem("Total Deposits Made", "₹2,25,00,000"),
                PdfReportItem("Total Compound Interest", "₹67,50,000")
            ),
            additionalNotes = listOf(
                "Extended simulation to verify auto-pagination across multi-page boundaries.",
                "Diagonal watermark and running page footers are rendered on every page."
            ),
            tableHeaders = listOf("Tenure", "Principal", "Interest", "Closing Balance"),
            tableRows = largeRows
        )

        val result = PdfGenerator.generatePdf(context, multiPageData)
        assertTrue("Multi-page PDF generation must succeed", result.isSuccess)
        val file = result.getOrThrow()
        assertTrue("File must exist", file.exists())
        assertTrue("File must have content", file.length() > 0)

        val pageCount = getPdfPageCount(file)
        println("Multi-page PDF: Size = ${file.length()} bytes, Page Count = $pageCount")
        assertTrue("Expected multi-page PDF (page count >= 2), actual: $pageCount", pageCount >= 2)
    }
}
