package com.example.utils

import com.example.model.CityGoldBenchmark
import com.example.model.GoldJewelleryCalculationInput
import com.example.model.GoldJewelleryCalculationResult
import com.example.model.GoldPurity
import com.example.model.JewellerComparisonResult
import com.example.model.MakingChargeType
import kotlin.math.abs
import kotlin.math.max

object GoldRateAndJewelleryCalculator {

    /**
     * Verified offline reference benchmark rates for major Indian cities.
     * Benchmarked against Indian Bullion and Jewellers Association (IBJA) standard quotations.
     */
    val cityBenchmarks: List<CityGoldBenchmark> = listOf(
        CityGoldBenchmark("Mumbai", "Maharashtra", rate24KPerGram = 7880.0, rate22KPerGram = 7225.0, rate18KPerGram = 5910.0, rate14KPerGram = 4600.0),
        CityGoldBenchmark("Delhi", "National Capital Region", rate24KPerGram = 7895.0, rate22KPerGram = 7240.0, rate18KPerGram = 5925.0, rate14KPerGram = 4610.0),
        CityGoldBenchmark("Chennai", "Tamil Nadu", rate24KPerGram = 7920.0, rate22KPerGram = 7260.0, rate18KPerGram = 5940.0, rate14KPerGram = 4625.0),
        CityGoldBenchmark("Kolkata", "West Bengal", rate24KPerGram = 7880.0, rate22KPerGram = 7225.0, rate18KPerGram = 5910.0, rate14KPerGram = 4600.0),
        CityGoldBenchmark("Bengaluru", "Karnataka", rate24KPerGram = 7885.0, rate22KPerGram = 7230.0, rate18KPerGram = 5915.0, rate14KPerGram = 4605.0),
        CityGoldBenchmark("Hyderabad", "Telangana", rate24KPerGram = 7880.0, rate22KPerGram = 7225.0, rate18KPerGram = 5910.0, rate14KPerGram = 4600.0),
        CityGoldBenchmark("Ahmedabad", "Gujarat", rate24KPerGram = 7885.0, rate22KPerGram = 7230.0, rate18KPerGram = 5915.0, rate14KPerGram = 4605.0),
        CityGoldBenchmark("Pune", "Maharashtra", rate24KPerGram = 7880.0, rate22KPerGram = 7225.0, rate18KPerGram = 5910.0, rate14KPerGram = 4600.0),
        CityGoldBenchmark("Jaipur", "Rajasthan", rate24KPerGram = 7895.0, rate22KPerGram = 7240.0, rate18KPerGram = 5925.0, rate14KPerGram = 4610.0),
        CityGoldBenchmark("Lucknow", "Uttar Pradesh", rate24KPerGram = 7895.0, rate22KPerGram = 7240.0, rate18KPerGram = 5925.0, rate14KPerGram = 4610.0),
        CityGoldBenchmark("Surat", "Gujarat", rate24KPerGram = 7885.0, rate22KPerGram = 7230.0, rate18KPerGram = 5915.0, rate14KPerGram = 4605.0),
        CityGoldBenchmark("Chandigarh", "Punjab / Haryana", rate24KPerGram = 7895.0, rate22KPerGram = 7240.0, rate18KPerGram = 5925.0, rate14KPerGram = 4610.0),
        CityGoldBenchmark("Patna", "Bihar", rate24KPerGram = 7890.0, rate22KPerGram = 7235.0, rate18KPerGram = 5920.0, rate14KPerGram = 4605.0),
        CityGoldBenchmark("Bhubaneswar", "Odisha", rate24KPerGram = 7880.0, rate22KPerGram = 7225.0, rate18KPerGram = 5910.0, rate14KPerGram = 4600.0)
    )

    fun getBenchmarkForCity(cityName: String): CityGoldBenchmark {
        return cityBenchmarks.firstOrNull { it.cityName.equals(cityName, ignoreCase = true) }
            ?: cityBenchmarks.first()
    }

    fun getRateForPurity(benchmark: CityGoldBenchmark, purity: GoldPurity): Double {
        return when (purity) {
            GoldPurity.K24 -> benchmark.rate24KPerGram
            GoldPurity.K22 -> benchmark.rate22KPerGram
            GoldPurity.K18 -> benchmark.rate18KPerGram
            GoldPurity.K14 -> benchmark.rate14KPerGram
        }
    }

    /**
     * Calculates the transparent breakdown of gold jewellery purchasing cost.
     * Order of calculation adheres to Indian All-India Gem & Jewellery Domestic Council guidelines:
     * 1. Pure Gold Base Value = Weight * Rate
     * 2. Making Charges = % of gold value OR per gram charge OR flat amount
     * 3. Wastage (V/A) = % of pure gold value
     * 4. Stones & BIS Hallmarking = Actual stone charges + ₹45 BIS hallmarking fee
     * 5. Discount = Applied to making / total subtotal
     * 6. Taxable Amount = (Gold + Making + Wastage + Stones - Discount)
     * 7. GST = 3% (1.5% CGST + 1.5% SGST)
     * 8. Final Estimated Price = Taxable Amount + GST
     */
    fun calculateJewelleryPrice(input: GoldJewelleryCalculationInput): GoldJewelleryCalculationResult {
        val safeWeight = max(0.0, input.weightGrams)
        val safeRate = max(0.0, input.ratePerGram)

        // 1. Gold Base Value
        val grossGoldValue = safeWeight * safeRate

        // 2. Making Charges
        val makingChargeAmount = when (input.makingChargeType) {
            MakingChargeType.PERCENTAGE -> grossGoldValue * (max(0.0, input.makingChargeValue) / 100.0)
            MakingChargeType.PER_GRAM -> safeWeight * max(0.0, input.makingChargeValue)
            MakingChargeType.FLAT_AMOUNT -> max(0.0, input.makingChargeValue)
        }

        // 3. Wastage Charges (V/A)
        val wastageChargeAmount = grossGoldValue * (max(0.0, input.wastagePercent) / 100.0)

        // 4. Stones & BIS Hallmarking
        val hallmarkingBaseFee = max(0.0, input.hallmarkingFeePerPiece * input.numberOfPieces)
        val otherStonesCharges = max(0.0, input.stonesAndHallmarkingCharge - hallmarkingBaseFee)
        val stonesAndHallmarking = hallmarkingBaseFee + otherStonesCharges

        // 5. Subtotal before discount
        val servicesSubtotal = makingChargeAmount + wastageChargeAmount + stonesAndHallmarking
        val grossSubtotal = if (input.isJobWork) servicesSubtotal else (grossGoldValue + servicesSubtotal)

        // 6. Discount & Net Making
        val discountAmount = max(0.0, minOf(input.discountAmount, grossSubtotal))
        val netMakingAndWastage = max(0.0, makingChargeAmount + wastageChargeAmount - discountAmount)
        val taxableAmount = max(0.0, grossSubtotal - discountAmount)

        // 7. Statutory Indian GST (Remote Config Driven)
        // - Gold Value & Retail Making: 3% GST (1.5% CGST + 1.5% SGST)
        // - BIS Hallmarking Fee: ₹45/pc @ 18% GST (SAC 9983 Services)
        // - Job Work (Customer-supplied Gold): Making charges taxed @ 5% GST
        val hallmarkingGst = hallmarkingBaseFee * (max(0.0, input.hallmarkingGstRatePercent) / 100.0)
        val goldGst: Double
        val makingGst: Double

        if (input.isJobWork) {
            goldGst = 0.0 // Customer supplied their own physical gold (not payable)
            makingGst = netMakingAndWastage * (max(0.0, input.jobWorkGstRatePercent) / 100.0)
        } else {
            goldGst = grossGoldValue * (max(0.0, input.gstRatePercent) / 100.0)
            makingGst = (netMakingAndWastage + otherStonesCharges) * (max(0.0, input.gstRatePercent) / 100.0)
        }

        val totalGstAmount = goldGst + makingGst + hallmarkingGst
        val cgstAmount = Math.round((totalGstAmount / 2.0) * 100.0) / 100.0
        val sgstAmount = Math.round((totalGstAmount - cgstAmount) * 100.0) / 100.0

        // 8. Final Price (Amount Payable by Customer)
        val finalPrice = taxableAmount + totalGstAmount

        // 9. Cost Per Gram & Effective Making %
        val costPerGram = if (safeWeight > 0) finalPrice / safeWeight else 0.0
        val effectiveMakingPercentage = if (grossGoldValue > 0) {
            (netMakingAndWastage / grossGoldValue) * 100.0
        } else 0.0

        // Component percentages for charts
        val goldPct = if (finalPrice > 0) (grossGoldValue / finalPrice) * 100.0 else 0.0
        val makingPct = if (finalPrice > 0) ((makingChargeAmount + wastageChargeAmount) / finalPrice) * 100.0 else 0.0
        val taxPct = if (finalPrice > 0) (totalGstAmount / finalPrice) * 100.0 else 0.0

        return GoldJewelleryCalculationResult(
            grossGoldValue = grossGoldValue,
            makingChargeAmount = makingChargeAmount,
            wastageChargeAmount = wastageChargeAmount,
            stonesAndHallmarkingCharge = stonesAndHallmarking,
            grossSubtotal = grossSubtotal,
            discountAmount = discountAmount,
            taxableAmount = taxableAmount,
            cgstAmount = cgstAmount,
            sgstAmount = sgstAmount,
            totalGstAmount = totalGstAmount,
            finalPrice = finalPrice,
            costPerGram = costPerGram,
            effectiveMakingPercentage = effectiveMakingPercentage,
            goldComponentPercentage = goldPct,
            makingAndWastagePercentage = makingPct,
            taxPercentage = taxPct,
            goldGstAmount = goldGst,
            makingGstAmount = makingGst,
            hallmarkingGstAmount = hallmarkingGst,
            isJobWork = input.isJobWork
        )
    }

    /**
     * Compares quotation between two jewellers (e.g. National Chain vs Local Jeweller).
     */
    fun compareJewellers(
        jewellerAName: String,
        inputA: GoldJewelleryCalculationInput,
        jewellerBName: String,
        inputB: GoldJewelleryCalculationInput
    ): JewellerComparisonResult {
        val resultA = calculateJewelleryPrice(inputA)
        val resultB = calculateJewelleryPrice(inputB)

        val diff = abs(resultA.finalPrice - resultB.finalPrice)
        val cheaperJeweller = when {
            resultA.finalPrice < resultB.finalPrice -> jewellerAName
            resultB.finalPrice < resultA.finalPrice -> jewellerBName
            else -> "Both Identical"
        }

        val higherPrice = max(resultA.finalPrice, resultB.finalPrice)
        val savingsPct = if (higherPrice > 0) (diff / higherPrice) * 100.0 else 0.0

        return JewellerComparisonResult(
            jewellerAName = jewellerAName,
            jewellerBName = jewellerBName,
            jewellerAPrice = resultA.finalPrice,
            jewellerBPrice = resultB.finalPrice,
            priceDifference = diff,
            cheaperJeweller = cheaperJeweller,
            savingsPercentage = savingsPct
        )
    }
}
