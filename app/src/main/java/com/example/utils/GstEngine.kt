package com.example.utils

import com.example.model.GstResult
import kotlin.math.max
import kotlin.math.roundToLong

/**
 * Deterministic, offline calculation engine for Goods and Services Tax (GST) in India.
 * Verified against Central Board of Indirect Taxes and Customs (CBIC) statutory guidelines:
 * - CGST Act, 2017
 * - SGST/UTGST Act, 2017
 * - IGST Act, 2017
 */
object GstEngine {

    /**
     * Calculates GST for both Exclusive (Add GST) and Inclusive (Remove/Extract GST) modes.
     * Handles Intra-State supplies (CGST 50% + SGST/UTGST 50%) and Inter-State supplies (IGST 100%).
     *
     * @param amount The input monetary amount (Taxable value if Exclusive; Gross invoice amount if Inclusive).
     * @param ratePercent The statutory GST rate percentage (e.g. 0.0, 5.0, 12.0, 18.0, 28.0, or custom).
     * @param isGstInclusive True if input amount already includes GST (Remove GST mode), false if Exclusive (Add GST mode).
     * @param isInterState True if transaction is Inter-State (IGST applies), false if Intra-State (CGST + SGST apply).
     * @param reverseChargeApplicable True if Reverse Charge Mechanism (RCM) applies under Section 9(3)/9(4).
     */
    fun calculateGst(
        amount: Double,
        ratePercent: Double,
        isGstInclusive: Boolean,
        isInterState: Boolean = false,
        reverseChargeApplicable: Boolean = false
    ): GstResult {
        val safeAmount = max(0.0, amount)
        val safeRate = max(0.0, ratePercent)

        val taxableAmount: Double
        val totalGstAmount: Double
        val finalTotalAmount: Double

        if (safeRate == 0.0 || safeAmount == 0.0) {
            taxableAmount = safeAmount
            totalGstAmount = 0.0
            finalTotalAmount = safeAmount
        } else if (isGstInclusive) {
            // Inclusive Mode (Remove GST):
            // Formula: Taxable Value = Gross Amount / (1 + Rate / 100)
            // GST Amount = Gross Amount - Taxable Value = (Gross Amount * Rate) / (100 + Rate)
            taxableAmount = roundTo2Decimals(safeAmount / (1.0 + (safeRate / 100.0)))
            totalGstAmount = roundTo2Decimals(safeAmount - taxableAmount)
            finalTotalAmount = safeAmount
        } else {
            // Exclusive Mode (Add GST):
            // Formula: GST Amount = Taxable Value * (Rate / 100)
            // Final Total = Taxable Value + GST Amount
            taxableAmount = safeAmount
            totalGstAmount = roundTo2Decimals(safeAmount * (safeRate / 100.0))
            finalTotalAmount = roundTo2Decimals(taxableAmount + totalGstAmount)
        }

        val cgst: Double
        val sgst: Double
        val igst: Double

        if (isInterState) {
            igst = totalGstAmount
            cgst = 0.0
            sgst = 0.0
        } else {
            // Dual GST structure: Split equally between Centre (CGST) and State (SGST/UTGST)
            cgst = roundTo2Decimals(totalGstAmount / 2.0)
            sgst = roundTo2Decimals(totalGstAmount - cgst) // Guarantees cgst + sgst == totalGstAmount without rounding leak
            igst = 0.0
        }

        val effectiveRateString = if (safeRate % 1.0 == 0.0) {
            "${safeRate.toInt()}%"
        } else {
            "%.2f%%".format(safeRate)
        }

        val statutoryNotes = mutableListOf<String>()
        if (isInterState) {
            statutoryNotes.add("Inter-State Supply: IGST of $effectiveRateString levied under Section 5 of the IGST Act, 2017.")
        } else {
            val halfRate = safeRate / 2.0
            val halfRateStr = if (halfRate % 1.0 == 0.0) "${halfRate.toInt()}%" else "%.2f%%".format(halfRate)
            statutoryNotes.add("Intra-State Supply: Dual GST levied with CGST at $halfRateStr and SGST/UTGST at $halfRateStr under Section 9 of CGST/SGST Acts.")
        }

        if (reverseChargeApplicable) {
            statutoryNotes.add("Reverse Charge Mechanism (RCM) flagged: Recipient is liable to pay tax directly to the Government under Section 9(3)/9(4).")
        }

        if (isGstInclusive) {
            statutoryNotes.add("Inclusive Mode: Taxable Base extracted from Gross Invoice using formula: Base = Gross × 100 / (100 + Rate).")
        } else {
            statutoryNotes.add("Exclusive Mode: Tax computed on Base Value using formula: GST = Base × (Rate / 100).")
        }

        return GstResult(
            amountInput = safeAmount,
            isGstInclusive = isGstInclusive,
            ratePercent = safeRate,
            taxableAmount = taxableAmount,
            totalGstAmount = totalGstAmount,
            finalTotalAmount = finalTotalAmount,
            isInterState = isInterState,
            cgst = cgst,
            sgst = sgst,
            igst = igst,
            effectiveRateString = effectiveRateString,
            reverseChargeApplicable = reverseChargeApplicable,
            statutoryNotes = statutoryNotes
        )
    }

    private fun roundTo2Decimals(value: Double): Double {
        return (value * 100.0).roundToLong() / 100.0
    }
}
