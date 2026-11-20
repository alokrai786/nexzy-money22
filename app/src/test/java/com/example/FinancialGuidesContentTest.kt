package com.example

import com.example.ui.screens.FinancialGuidesCatalog
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FinancialGuidesContentTest {

    @Test
    fun `every financial guide article includes an explicit disclaimer`() {
        assertTrue(FinancialGuidesCatalog.articles.isNotEmpty())
        FinancialGuidesCatalog.articles.forEach { article ->
            assertTrue(
                "Article ${article.id} must have non-blank disclaimer",
                article.disclaimer.isNotBlank()
            )
            assertTrue(
                "Article ${article.id} disclaimer must contain 'Disclaimer'",
                article.disclaimer.contains("Disclaimer", ignoreCase = true)
            )
        }
    }

    @Test
    fun `tax guide reflects Tax Year 2026-27 thresholds and marks 80C 80D 80CCD1B Old Regime only`() {
        val taxGuide = FinancialGuidesCatalog.articles.firstOrNull { it.category == "TAXES" }
        assertNotNull("Tax guide must exist", taxGuide)
        val combined = listOf(
            taxGuide!!.title,
            taxGuide.summary,
            taxGuide.detailedBody,
            taxGuide.keyPoints.joinToString("\n"),
            taxGuide.exampleCalculation.orEmpty()
        ).joinToString("\n")

        assertTrue(combined.contains("Tax Year 2026-27"))
        assertTrue(combined.contains("₹12L") || combined.contains("₹12,00,000"))
        assertTrue(combined.contains("₹12.75L") || combined.contains("₹12.75 Lakhs"))
        assertTrue(combined.contains("New Regime", ignoreCase = true))
        assertFalse("Outdated FY 2024-25 label must not remain", combined.contains("FY 2024-25"))
        assertFalse("Outdated ₹7.75 Lakhs threshold must not remain", combined.contains("₹7.75"))

        // 80C, 80D, 80CCD(1B) clearly marked Old Regime ONLY
        assertTrue(taxGuide.keyPoints.any { it.contains("80C") && it.contains("Old Regime ONLY", ignoreCase = true) })
        assertTrue(taxGuide.keyPoints.any { it.contains("80D") && it.contains("Old Regime ONLY", ignoreCase = true) })
        assertTrue(taxGuide.keyPoints.any { it.contains("80CCD(1B)") && it.contains("Old Regime ONLY", ignoreCase = true) })
    }

    @Test
    fun `direct vs regular guide is framed as an illustration with stated assumed expense ratio gap`() {
        val mfGuide = FinancialGuidesCatalog.articles.firstOrNull { it.id == "beginners_mutual_funds" }
        assertNotNull("Mutual funds guide must exist", mfGuide)
        val calc = mfGuide!!.exampleCalculation.orEmpty()
        assertTrue(calc.contains("Illustration", ignoreCase = true))
        assertTrue(calc.contains("Assumed 1.0% Expense-Ratio Gap", ignoreCase = true))
        assertTrue(calc.contains("0.8%"))
        assertTrue(calc.contains("1.8%"))
        assertTrue(calc.contains("₹99.91 Lakhs"))
        assertTrue(calc.contains("₹87.36 Lakhs"))
    }

    @Test
    fun `home loan prepayment guide restricts zero prepayment charges to floating-rate loans for individual borrowers`() {
        val loanGuide = FinancialGuidesCatalog.articles.firstOrNull { it.id == "home_loan_prepayment" }
        assertNotNull("Home loan prepayment guide must exist", loanGuide)
        val combined = loanGuide!!.detailedBody + "\n" + loanGuide.keyPoints.joinToString("\n")
        assertTrue(combined.contains("floating-rate loans", ignoreCase = true))
        assertTrue(combined.contains("individual borrowers", ignoreCase = true))
        assertTrue(combined.contains("non-business", ignoreCase = true))
    }
}
