package com.example.model

/**
 * Models and enums for Indian Goods and Services Tax (GST) Calculator.
 * Compliant with Central Goods and Services Tax Act, 2017 & CBIC rate schedules.
 * Reference: https://cbic-gst.gov.in/hindi/gst-goods-services-rates.html
 */
enum class GstCalculationMode(val displayName: String, val description: String) {
    ADD_GST("Add GST (Exclusive)", "Calculate tax to be added on top of the taxable base amount"),
    REMOVE_GST("Remove GST (Inclusive)", "Extract base taxable value and tax from a GST-inclusive gross amount")
}

enum class GstSupplyType(val displayName: String, val description: String) {
    INTRA_STATE("Intra-State Supply (Within State)", "Subject to CGST (50%) + SGST/UTGST (50%)"),
    INTER_STATE("Inter-State Supply (Across States)", "Subject to Integrated GST / IGST (100%)")
}

enum class GstRateOption(val ratePercent: Double, val label: String, val exampleDescription: String) {
    ZERO(0.0, "0%", "Exempt essentials: fresh milk, unbranded grains, salt, fresh fruits & vegetables"),
    POINT_ONE(0.1, "0.1%", "Rough industrial diamonds, unworked precious stones"),
    POINT_TWO_FIVE(0.25, "0.25%", "Rough diamonds and specific semi-precious stones"),
    ONE_POINT_FIVE(1.5, "1.5%", "Polished / cut diamonds and specific gemstones"),
    THREE(3.0, "3%", "Gold, silver, platinum jewellery & precious metals"),
    FIVE(5.0, "5%", "Packaged staples, sugar, tea, edible oil, domestic LPG, medicines, economy transport"),
    SIX(6.0, "6%", "Special composite scheme items, specific non-notified brick manufacturing"),
    TWELVE(12.0, "12%", "Pre-22 Sep 2025: Processed foods, mobile phones, computers, apparel > ₹1,000"),
    EIGHTEEN(18.0, "18%", "Standard goods & IT/Banking/SaaS services, capital goods, hair oil, toothpaste"),
    TWENTY_EIGHT(28.0, "28%", "Pre-22 Sep 2025: Luxury goods, automobiles, air conditioners, cement"),
    FORTY(40.0, "Luxury & sin goods", "Luxury & sin goods — e.g. tobacco, pan masala, sugary/aerated drinks, large luxury cars and bikes above 350 cc. See the official CBIC rate notification."),
    CUSTOM(-1.0, "Custom %", "Enter custom notified rate or concession rate")
}

/**
 * Reference items for HSN/SAC classifications to assist users in selecting rates.
 */
data class GstHsnReference(
    val hsnOrSacCode: String,
    val categoryName: String,
    val standardRatePercent: Double,
    val notes: String
)

object GstHsnDirectory {
    val COMMON_SCHEDULE: List<GstHsnReference> = listOf(
        GstHsnReference("7113", "Gold & Silver Jewellery", 3.0, "Rate applies on value of gold + making charges under Notification No. 1/2017-CT(R)"),
        GstHsnReference("8517", "Smartphones & Mobile Devices", 12.0, "Standard rate revised from 18% to 12% in earlier council meetings"),
        GstHsnReference("9983", "IT Software, Consulting & Tech Services", 18.0, "SAC 9983: Standard services rate, eligible for input tax credit"),
        GstHsnReference("9972", "Commercial Real Estate Lease / Rent", 18.0, "SAC 9972: Intra-state rent attracts 9% CGST + 9% SGST"),
        GstHsnReference("8703", "Motor Cars & Passenger Automobiles", 28.0, "28% GST + applicable GST compensation cess (1% to 22%) depending on engine/length"),
        GstHsnReference("1905", "Bread, Biscuits & Pastries", 5.0, "Ordinary bread 0%, branded biscuits 18%, ordinary rusk 5%"),
        GstHsnReference("6109", "Apparel & Clothing Articles", 12.0, "Apparel of sale value exceeding ₹1,000 per piece attracts 12% GST")
    )
}

/**
 * Result of GST computation.
 * High precision calculations internally; rounded to 2 decimal places for invoice presentation.
 */
data class GstCalculationResult(
    val baseInputAmount: Double,
    val quantity: Int,
    val discountPercent: Double,
    val discountAmount: Double,
    val taxableAmount: Double,
    val effectiveGstRate: Double,
    val totalGstAmount: Double,
    val cgstAmount: Double?, // Populated only for INTRA_STATE
    val sgstAmount: Double?, // Populated only for INTRA_STATE
    val igstAmount: Double?, // Populated only for INTER_STATE
    val finalInvoiceAmount: Double,
    val mode: GstCalculationMode,
    val supplyType: GstSupplyType
)

data class GstResult(
    val amountInput: Double,
    val isGstInclusive: Boolean,
    val ratePercent: Double,
    val taxableAmount: Double,
    val totalGstAmount: Double,
    val finalTotalAmount: Double,
    val isInterState: Boolean,
    val cgst: Double,
    val sgst: Double,
    val igst: Double,
    val effectiveRateString: String,
    val reverseChargeApplicable: Boolean = false,
    val statutoryNotes: List<String> = emptyList(),
    val isRoundedToNearestRupee: Boolean = false,
    val taxableAmountBd: java.math.BigDecimal = java.math.BigDecimal.valueOf(taxableAmount).setScale(2, java.math.RoundingMode.HALF_UP),
    val totalGstAmountBd: java.math.BigDecimal = java.math.BigDecimal.valueOf(totalGstAmount).setScale(2, java.math.RoundingMode.HALF_UP),
    val finalTotalAmountBd: java.math.BigDecimal = java.math.BigDecimal.valueOf(finalTotalAmount).setScale(2, java.math.RoundingMode.HALF_UP),
    val cgstBd: java.math.BigDecimal = java.math.BigDecimal.valueOf(cgst).setScale(2, java.math.RoundingMode.HALF_UP),
    val sgstBd: java.math.BigDecimal = java.math.BigDecimal.valueOf(sgst).setScale(2, java.math.RoundingMode.HALF_UP),
    val igstBd: java.math.BigDecimal = java.math.BigDecimal.valueOf(igst).setScale(2, java.math.RoundingMode.HALF_UP)
)
