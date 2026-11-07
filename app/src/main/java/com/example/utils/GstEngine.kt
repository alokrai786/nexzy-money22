package com.example.utils

import com.example.model.GstResult
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.max

/**
 * Deterministic, offline calculation engine for Goods and Services Tax (GST) in India.
 * Verified against Central Board of Indirect Taxes and Customs (CBIC) statutory guidelines:
 * - CGST Act, 2017 & SGST/UTGST Acts, 2017
 * - IGST Act, 2017
 * - Uses BigDecimal for exact financial calculations and strictly preserves odd-paise integrity.
 */
object GstEngine {

    /**
     * Calculates GST with BigDecimal arithmetic for precision and compliance with Indian GST rules.
     * Odd-paisa rule: CGST is rounded to 2 decimals using HALF_UP, and SGST = Total GST - CGST.
     */
    fun calculateGst(
        amount: BigDecimal,
        ratePercent: BigDecimal,
        isGstInclusive: Boolean,
        isInterState: Boolean = false,
        roundToNearestRupee: Boolean = false,
        reverseChargeApplicable: Boolean = false
    ): GstResult {
        val safeAmount = amount.max(BigDecimal.ZERO)
        val safeRate = ratePercent.max(BigDecimal.ZERO)

        val taxableBd: BigDecimal
        val totalGstBd: BigDecimal
        val finalTotalBd: BigDecimal

        if (safeRate.compareTo(BigDecimal.ZERO) == 0 || safeAmount.compareTo(BigDecimal.ZERO) == 0) {
            taxableBd = safeAmount.setScale(2, RoundingMode.HALF_UP)
            totalGstBd = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
            finalTotalBd = safeAmount.setScale(2, RoundingMode.HALF_UP)
        } else if (isGstInclusive) {
            // Inclusive Mode (Extract/Remove GST):
            // Base = Gross * 100 / (100 + Rate)
            // GST = Gross - Base
            val denominator = BigDecimal(100).add(safeRate)
            taxableBd = safeAmount.multiply(BigDecimal(100))
                .divide(denominator, 2, RoundingMode.HALF_UP)
            val grossRounded = safeAmount.setScale(2, RoundingMode.HALF_UP)
            totalGstBd = grossRounded.subtract(taxableBd)
            finalTotalBd = grossRounded
        } else {
            // Exclusive Mode (Add GST):
            // GST = Base * (Rate / 100)
            // Final Total = Base + GST
            taxableBd = safeAmount.setScale(2, RoundingMode.HALF_UP)
            totalGstBd = taxableBd.multiply(safeRate)
                .divide(BigDecimal(100), 2, RoundingMode.HALF_UP)
            finalTotalBd = taxableBd.add(totalGstBd)
        }

        val cgstBd: BigDecimal
        val sgstBd: BigDecimal
        val igstBd: BigDecimal

        if (isInterState) {
            igstBd = totalGstBd
            cgstBd = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
            sgstBd = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        } else {
            // Dual GST structure: Split equally between Centre (CGST) and State (SGST/UTGST)
            // When the tax has an odd paisa, round CGST and set SGST = total tax - CGST
            cgstBd = totalGstBd.divide(BigDecimal(2), 2, RoundingMode.HALF_UP)
            sgstBd = totalGstBd.subtract(cgstBd)
            igstBd = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        }

        val finalEffectiveTaxable = if (roundToNearestRupee) taxableBd.setScale(0, RoundingMode.HALF_UP).setScale(2, RoundingMode.HALF_UP) else taxableBd
        val finalEffectiveGst = if (roundToNearestRupee) totalGstBd.setScale(0, RoundingMode.HALF_UP).setScale(2, RoundingMode.HALF_UP) else totalGstBd
        val finalEffectiveTotal = if (roundToNearestRupee) finalTotalBd.setScale(0, RoundingMode.HALF_UP).setScale(2, RoundingMode.HALF_UP) else finalTotalBd

        val rateDouble = safeRate.toDouble()
        val effectiveRateString = if (rateDouble % 1.0 == 0.0) {
            "${rateDouble.toInt()}%"
        } else {
            "%.2f%%".format(rateDouble)
        }

        val statutoryNotes = mutableListOf<String>()
        if (isInterState) {
            statutoryNotes.add("Inter-State Supply: IGST of $effectiveRateString levied under Section 5 of the IGST Act, 2017.")
        } else {
            val halfRate = safeRate.divide(BigDecimal(2), 2, RoundingMode.HALF_UP)
            statutoryNotes.add("Intra-State Supply: Dual GST levied with CGST at ${halfRate.stripTrailingZeros().toPlainString()}% and SGST/UTGST at ${halfRate.stripTrailingZeros().toPlainString()}% under Section 9 of CGST/SGST Acts.")
        }

        if (reverseChargeApplicable) {
            statutoryNotes.add("Reverse Charge Mechanism (RCM) flagged: Recipient is liable to pay tax directly to the Government under Section 9(3)/9(4).")
        }

        if (isGstInclusive) {
            statutoryNotes.add("Inclusive Mode: Taxable Base extracted from Gross Invoice using formula: Base = Gross × 100 / (100 + Rate).")
        } else {
            statutoryNotes.add("Exclusive Mode: Tax computed on Base Value using formula: GST = Base × (Rate / 100).")
        }

        if (roundToNearestRupee) {
            statutoryNotes.add("Amounts rounded to nearest whole rupee for invoice settlement.")
        }

        return GstResult(
            amountInput = safeAmount.toDouble(),
            isGstInclusive = isGstInclusive,
            ratePercent = rateDouble,
            taxableAmount = finalEffectiveTaxable.toDouble(),
            totalGstAmount = finalEffectiveGst.toDouble(),
            finalTotalAmount = finalEffectiveTotal.toDouble(),
            isInterState = isInterState,
            cgst = cgstBd.toDouble(),
            sgst = sgstBd.toDouble(),
            igst = igstBd.toDouble(),
            effectiveRateString = effectiveRateString,
            reverseChargeApplicable = reverseChargeApplicable,
            statutoryNotes = statutoryNotes,
            isRoundedToNearestRupee = roundToNearestRupee,
            taxableAmountBd = finalEffectiveTaxable,
            totalGstAmountBd = finalEffectiveGst,
            finalTotalAmountBd = finalEffectiveTotal,
            cgstBd = cgstBd,
            sgstBd = sgstBd,
            igstBd = igstBd
        )
    }

    /**
     * Backward-compatible convenience overload accepting Double arguments.
     */
    fun calculateGst(
        amount: Double,
        ratePercent: Double,
        isGstInclusive: Boolean,
        isInterState: Boolean = false,
        reverseChargeApplicable: Boolean = false
    ): GstResult {
        return calculateGst(
            amount = BigDecimal.valueOf(max(0.0, amount)),
            ratePercent = BigDecimal.valueOf(max(0.0, ratePercent)),
            isGstInclusive = isGstInclusive,
            isInterState = isInterState,
            roundToNearestRupee = false,
            reverseChargeApplicable = reverseChargeApplicable
        )
    }
}

