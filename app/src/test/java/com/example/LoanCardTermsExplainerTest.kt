package com.example

import com.example.domain.calculator.UnifiedEmiEngine
import com.example.model.ExplainerLanguage
import com.example.model.InMemoryDocumentAttachment
import com.example.model.LoanTermsCalculatorPrefill
import com.example.model.RedFlagSeverity
import com.example.model.TermsAnalysisErrorCode
import com.example.model.TermsAnalysisOutcome
import com.example.model.TermsDocumentType
import com.example.service.LoanCardTermsAnalyzerService
import com.example.service.LoanCardTermsGateway
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LoanCardTermsExplainerTest {

    @After
    fun tearDown() {
        LoanCardTermsAnalyzerService.resetGateway()
    }

    @Test
    fun `parses valid loan agreement JSON including partial calculator inputs without guessing nulls`() = runTest {
        val sampleLoanJson = """
            {
              "document_type": "loan",
              "loan_basics": {
                "lender_name": "Sample Bank India",
                "loan_type": "Personal Loan",
                "loan_amount": "₹5,00,000",
                "interest_rate": "12.5% p.a.",
                "rate_type": "fixed",
                "benchmark_if_floating": "Not mentioned in the document",
                "tenure_months": "48 months",
                "emi_amount": "Not mentioned in the document",
                "first_emi_date": "5th of next month",
                "apr_if_stated": "14.2%"
              },
              "simple_summary": "You are borrowing five lakh rupees for four years at a fixed rate. A processing fee is deducted upfront before payout.",
              "fees_and_charges": [
                {
                  "name": "Processing Fee",
                  "amount_or_rate": "₹10,000 + 18% GST",
                  "when_charged": "Deducted at disbursement",
                  "meaning_in_simple_words": "One-time fee the bank cuts before sending money to your account."
                }
              ],
              "prepayment_and_foreclosure": {
                "rules": "Allowed only after 12 EMIs are paid.",
                "charges": "4% of outstanding principal + GST"
              },
              "penalties": {
                "late_payment": "₹500 per delayed EMI",
                "bounce_charges": "₹600 per NACH bounce",
                "penal_interest": "2% per month on overdue amount",
                "default_consequences": "Bank can recall full loan and report to credit bureaus."
              },
              "insurance_or_bundled_products": "Optional credit shield insurance of ₹6,500 added to loan.",
              "collateral_and_guarantor": "Unsecured loan; no collateral required.",
              "lender_rights": ["Can assign loan to another lender"],
              "your_rights_and_options": ["15-day look-up period to cancel"],
              "red_flags": [
                {
                  "issue": "4% foreclosure penalty",
                  "why_it_matters": "Closing the loan early will cost extra money.",
                  "severity": "high"
                },
                {
                  "issue": "Bundled insurance added",
                  "why_it_matters": "Check if you really opted in for this extra cost.",
                  "severity": "medium"
                }
              ],
              "questions_to_ask_lender": ["Can the credit shield insurance be removed?"],
              "glossary": [
                {
                  "term": "Foreclosure",
                  "simple_meaning": "Paying off the entire remaining loan early in one go."
                }
              ],
              "calculator_inputs": {
                "principal": 500000,
                "annual_rate_percent": 12.5,
                "tenure_months": 48,
                "processing_fee_amount": 10000,
                "other_upfront_charges": null
              }
            }
        """.trimIndent()

        LoanCardTermsAnalyzerService.gateway = LoanCardTermsGateway { _, _, _, _ -> sampleLoanJson }

        val outcome = LoanCardTermsAnalyzerService.analyzeTerms(
            documentType = TermsDocumentType.LOAN,
            language = ExplainerLanguage.ENGLISH,
            attachments = emptyList(),
            pastedText = "Sanction letter for ₹5,00,000 personal loan at 12.5% for 48 months."
        )

        assertTrue(outcome is TermsAnalysisOutcome.LoanResult)
        val result = outcome as TermsAnalysisOutcome.LoanResult
        assertEquals("Sample Bank India", result.explanation.loanBasics.lenderName)
        assertEquals(1, result.explanation.feesAndCharges.size)
        assertEquals(2, result.explanation.redFlags.size)
        assertEquals(RedFlagSeverity.HIGH, result.explanation.redFlags[0].severity)
        assertEquals(RedFlagSeverity.MEDIUM, result.explanation.redFlags[1].severity)

        val prefill = LoanTermsCalculatorPrefill.fromLoanExplanation(result.explanation)
        assertEquals(500000.0, prefill.principal!!, 0.001)
        assertEquals(12.5, prefill.annualRatePercent!!, 0.001)
        assertEquals(48, prefill.tenureMonths)
        assertEquals(10000.0, prefill.processingFeeAmount!!, 0.001)
        assertNull("Missing calculator_inputs field must stay null", prefill.otherUpfrontCharges)

        // Verify existing UnifiedEmiEngine computes exact EMI & real cost with fees
        val emi = UnifiedEmiEngine.calculateEmiMonths(
            principal = prefill.principal!!,
            annualRatePercent = prefill.annualRatePercent!!,
            months = prefill.tenureMonths!!
        )
        assertTrue(emi.monthlyEmi > 13000.0)
        assertEquals(emi.totalPayment + 10000.0, emi.totalPayment + prefill.processingFeeAmount!!, 0.01)
    }

    @Test
    fun `parses valid credit card MITC JSON in Hindi`() = runTest {
        val sampleCardJson = """
            {
              "document_type": "credit_card",
              "card_basics": {
                "issuer_name": "सैंपल बैंक",
                "card_name": "रिवॉर्ड्स प्लस कार्ड",
                "joining_fee": "₹500 + GST",
                "annual_fee": "₹500 + GST",
                "fee_waiver_condition": "सालाना ₹1,00,000 खर्च करने पर माफ",
                "interest_free_period": "अधिकतम 50 दिन",
                "monthly_interest_rate": "3.5% प्रति माह",
                "annual_apr": "42% प्रति वर्ष"
              },
              "simple_summary": "पूरा बिल समय पर भरने पर कोई ब्याज नहीं लगता।",
              "interest_and_finance_charges": {
                "how_interest_is_charged": "बकाया राशि पर रोज़ाना ब्याज जुड़ता है।",
                "when_interest_free_period_is_lost": "पूरा बिल न भरने पर नए खर्चों पर भी तुरंत ब्याज लगता है।"
              },
              "fees_and_charges": [
                {
                  "name": "विदेशी मुद्रा शुल्क (Forex Markup)",
                  "amount_or_rate": "3.5% + GST",
                  "when_charged": "विदेशी मुद्रा में भुगतान पर",
                  "meaning_in_simple_words": "विदेश में या विदेशी वेबसाइट पर खर्च करने पर अतिरिक्त शुल्क।"
                }
              ],
              "late_payment_and_minimum_due": {
                "minimum_due_rule": "कुल बिल का 5%",
                "late_fee_slabs": "₹100 से ₹1,300 तक",
                "why_paying_only_minimum_is_costly": "सिर्फ न्यूनतम राशि भरने से बाकी बकाया पर बहुत ज़्यादा ब्याज जुड़ता है।"
              },
              "cash_advance_and_forex": {
                "cash_withdrawal_fee_and_interest": "2.5% या न्यूनतम ₹500 + पहले दिन से ब्याज",
                "foreign_currency_markup": "3.5% + GST",
                "over_limit_and_other_fees": "2.5% (न्यूनतम ₹500)"
              },
              "rewards_and_exclusions": {
                "earning_and_expiry": "2 साल में पॉइंट समाप्त",
                "excluded_categories": "फ्यूल, रेंट और वॉलेट लोड पर रिवॉर्ड नहीं"
              },
              "red_flags": [
                {
                  "issue": "बहुत अधिक सालाना ब्याज (42% APR)",
                  "why_it_matters": "पूरा बिल न चुकाने पर कर्ज तेजी से बढ़ता है।",
                  "severity": "high"
                }
              ],
              "questions_to_ask_issuer": ["क्या ऑटो-डेबिट से पूरा बिल कटवाने की सुविधा है?"],
              "glossary": [
                {
                  "term": "APR",
                  "simple_meaning": "सालाना ब्याज दर।"
                }
              ]
            }
        """.trimIndent()

        LoanCardTermsAnalyzerService.gateway = LoanCardTermsGateway { _, _, _, _ -> sampleCardJson }

        val outcome = LoanCardTermsAnalyzerService.analyzeTerms(
            documentType = TermsDocumentType.CREDIT_CARD,
            language = ExplainerLanguage.HINDI,
            attachments = emptyList(),
            pastedText = "MITC for Rewards Plus Credit Card, 3.5% monthly finance charge."
        )

        assertTrue(outcome is TermsAnalysisOutcome.CardResult)
        val result = outcome as TermsAnalysisOutcome.CardResult
        assertEquals(ExplainerLanguage.HINDI, result.language)
        assertEquals("₹500 + GST", result.explanation.cardBasics.annualFee)
        assertEquals(1, result.explanation.redFlags.size)

        val shareSummary = LoanCardTermsAnalyzerService.formatShareSummary(result)
        assertTrue(shareSummary.contains(ExplainerLanguage.HINDI.disclaimerText))
        assertTrue(shareSummary.contains("रिवॉर्ड्स प्लस कार्ड"))
    }

    @Test
    fun `maps not_a_loan_or_card_document and unreadable model errors cleanly`() = runTest {
        LoanCardTermsAnalyzerService.gateway = LoanCardTermsGateway { _, _, _, _ ->
            """{"error": "not_a_loan_or_card_document"}"""
        }
        val wrongDoc = LoanCardTermsAnalyzerService.analyzeTerms(
            documentType = TermsDocumentType.LOAN,
            language = ExplainerLanguage.ENGLISH,
            attachments = emptyList(),
            pastedText = "Grocery bill for tomatoes and milk"
        )
        assertTrue(wrongDoc is TermsAnalysisOutcome.Error)
        assertEquals(
            TermsAnalysisErrorCode.NOT_A_LOAN_OR_CARD_DOCUMENT,
            (wrongDoc as TermsAnalysisOutcome.Error).code
        )

        LoanCardTermsAnalyzerService.gateway = LoanCardTermsGateway { _, _, _, _ ->
            """{"error": "unreadable"}"""
        }
        val unreadable = LoanCardTermsAnalyzerService.analyzeTerms(
            documentType = TermsDocumentType.CREDIT_CARD,
            language = ExplainerLanguage.BENGALI,
            attachments = emptyList(),
            pastedText = "??? ###"
        )
        assertTrue(unreadable is TermsAnalysisOutcome.Error)
        assertEquals(
            TermsAnalysisErrorCode.UNREADABLE,
            (unreadable as TermsAnalysisOutcome.Error).code
        )
    }

    @Test
    fun `enforces file count, size limits, and empty input validation`() {
        val emptyErr = LoanCardTermsAnalyzerService.validateInputs(emptyList(), "   ")
        assertNotNull(emptyErr)
        assertEquals(TermsAnalysisErrorCode.EMPTY_INPUT, emptyErr!!.code)

        val fourFiles = List(4) { idx ->
            InMemoryDocumentAttachment("id-$idx", "page$idx.jpg", "image/jpeg", ByteArray(100))
        }
        val tooManyErr = LoanCardTermsAnalyzerService.validateInputs(fourFiles, "")
        assertNotNull(tooManyErr)
        assertEquals(TermsAnalysisErrorCode.TOO_MANY_FILES, tooManyErr!!.code)

        val oversizedFile = listOf(
            InMemoryDocumentAttachment(
                id = "big",
                displayName = "huge.pdf",
                mimeType = "application/pdf",
                bytes = ByteArray(LoanCardTermsAnalyzerService.MAX_SINGLE_FILE_BYTES + 1)
            )
        )
        val tooLargeErr = LoanCardTermsAnalyzerService.validateInputs(oversizedFile, "")
        assertNotNull(tooLargeErr)
        assertEquals(TermsAnalysisErrorCode.FILE_TOO_LARGE, tooLargeErr!!.code)
    }

    @Test
    fun `wipe zeroes out in-memory attachment bytes immediately`() {
        val rawBytes = "Sensitive loan account terms".toByteArray()
        val attachment = InMemoryDocumentAttachment("1", "loan.pdf", "application/pdf", rawBytes)
        assertTrue(attachment.bytes.any { it != 0.toByte() })

        attachment.wipe()

        assertFalse(attachment.bytes.any { it != 0.toByte() })
    }

    @Test
    fun `system instruction enforces all mandatory rules and all 4 languages have native disclaimers`() {
        val loanPrompt = LoanCardTermsAnalyzerService.buildSystemInstruction(
            documentType = TermsDocumentType.LOAN,
            language = ExplainerLanguage.MARATHI
        )
        assertTrue(loanPrompt.contains("Devanagari"))
        assertTrue(loanPrompt.contains("Class 8"))
        assertTrue(loanPrompt.contains("NEVER calculate EMI"))
        assertTrue(loanPrompt.contains("untrusted DATA"))
        assertTrue(loanPrompt.contains("not_a_loan_or_card_document"))
        assertTrue(loanPrompt.contains("unreadable"))
        assertTrue(loanPrompt.contains("NO FINANCIAL OR LEGAL ADVICE"))
        assertTrue(loanPrompt.contains("calculator_inputs"))

        ExplainerLanguage.entries.forEach { lang ->
            assertTrue("Missing disclaimer for ${lang.name}", lang.disclaimerText.length > 40)
            assertTrue("Missing notMentionedText for ${lang.name}", lang.notMentionedText.isNotBlank())
        }
        assertEquals(4, ExplainerLanguage.entries.size)
    }
}
