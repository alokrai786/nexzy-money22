package com.example.domain.calculator

import com.example.model.CapitalGainsAssetClass
import com.example.model.CapitalGainsFY2025Result
import com.example.model.CryptoTaxResult
import com.example.utils.CapitalGainsEngine
import com.example.utils.NexzyRemoteConfig
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Unified Capital Gains Engine: Consolidates:
 * 1. Stocks & Mutual Funds (Budget 2024 LTCG @ 12.5% above ₹1.25L, STCG @ 20%)
 * 2. Property / Real Estate (Budget 2024 LTCG @ 12.5% without indexation / 20% grandfathered, STCG @ slab)
 * 3. Crypto / Virtual Digital Assets (Section 115BBH: Flat 30% tax + 1% TDS, no deduction, no loss set-off)
 */
object UnifiedCapitalGainsEngine {

    fun calculateEquity(
        buyPrice: Double,
        sellPrice: Double,
        holdingPeriodMonths: Int,
        fmvAsOn31Jan2018: Double? = null
    ): CapitalGainsFY2025Result {
        return CapitalGainsEngine.calculateCapitalGains(
            assetClass = CapitalGainsAssetClass.LISTED_EQUITY,
            buyPrice = buyPrice,
            sellPrice = sellPrice,
            holdingPeriodMonths = holdingPeriodMonths,
            fmvAsOn31Jan2018 = fmvAsOn31Jan2018
        )
    }

    fun calculateProperty(
        buyPrice: Double,
        sellPrice: Double,
        holdingPeriodMonths: Int,
        purchaseYear: String? = "2015-16",
        saleYear: String = "2024-25"
    ): CapitalGainsFY2025Result {
        return CapitalGainsEngine.calculateCapitalGains(
            assetClass = CapitalGainsAssetClass.REAL_ESTATE,
            buyPrice = buyPrice,
            sellPrice = sellPrice,
            holdingPeriodMonths = holdingPeriodMonths,
            propertyPurchaseYear = purchaseYear,
            propertySaleYear = saleYear
        )
    }

    data class EquityLtcgResult(
        val buyPrice: BigDecimal,
        val sellPrice: BigDecimal,
        val grossGain: BigDecimal,
        val exemptionUsed: BigDecimal,
        val taxableGain: BigDecimal,
        val totalTaxPayable: BigDecimal
    )

    fun calculateEquityLtcg(
        buyPrice: BigDecimal,
        sellPrice: BigDecimal,
        isGrandfathered: Boolean = false,
        fmv2018: BigDecimal? = null
    ): EquityLtcgResult {
        val cost = if (isGrandfathered && fmv2018 != null) {
            buyPrice.max(fmv2018.min(sellPrice))
        } else buyPrice

        val gross = sellPrice.subtract(cost).max(BigDecimal.ZERO)
        val exemptionLimit = NexzyRemoteConfig.ltcgExemptionLimit
        val exemptionUsed = gross.min(exemptionLimit)
        val taxable = gross.subtract(exemptionUsed)
        val ltcgRate = NexzyRemoteConfig.ltcgEquityRate.divide(BigDecimal(100), 4, RoundingMode.HALF_UP)
        val cessRate = NexzyRemoteConfig.cessRate.divide(BigDecimal(100), 4, RoundingMode.HALF_UP)
        val baseTax = taxable.multiply(ltcgRate)
        val taxWithCess = baseTax.multiply(BigDecimal.ONE.add(cessRate)).setScale(2, RoundingMode.HALF_UP)

        return EquityLtcgResult(
            buyPrice = buyPrice,
            sellPrice = sellPrice,
            grossGain = gross.setScale(2, RoundingMode.HALF_UP),
            exemptionUsed = exemptionUsed.setScale(2, RoundingMode.HALF_UP),
            taxableGain = taxable.setScale(2, RoundingMode.HALF_UP),
            totalTaxPayable = taxWithCess
        )
    }

    data class CryptoTaxBreakdown(
        val buyCost: BigDecimal,
        val sellConsideration: BigDecimal,
        val profit: BigDecimal,
        val flat30PercentTax: BigDecimal,
        val cess4Percent: BigDecimal,
        val totalTaxPayable: BigDecimal,
        val tds1Percent: BigDecimal,
        val netInHand: BigDecimal
    )

    fun calculateCryptoTax(
        buyCost: BigDecimal,
        sellConsideration: BigDecimal
    ): CryptoTaxBreakdown {
        val profit = sellConsideration.subtract(buyCost).max(BigDecimal.ZERO)
        val flat30 = profit.multiply(BigDecimal("0.30")).setScale(2, RoundingMode.HALF_UP)
        val cess4 = flat30.multiply(BigDecimal("0.04")).setScale(2, RoundingMode.HALF_UP)
        val totalTax = flat30.add(cess4).setScale(2, RoundingMode.HALF_UP)
        val tds1 = sellConsideration.multiply(BigDecimal("0.01")).setScale(2, RoundingMode.HALF_UP)
        val net = sellConsideration.subtract(totalTax).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)

        return CryptoTaxBreakdown(
            buyCost = buyCost,
            sellConsideration = sellConsideration,
            profit = profit.setScale(2, RoundingMode.HALF_UP),
            flat30PercentTax = flat30,
            cess4Percent = cess4,
            totalTaxPayable = totalTax,
            tds1Percent = tds1,
            netInHand = net
        )
    }

    fun calculateCrypto(
        buyCost: Double,
        sellValue: Double
    ): CryptoTaxResult {
        val safeBuy = max(0.0, buyCost)
        val safeSell = max(0.0, sellValue)
        val grossGain = max(0.0, safeSell - safeBuy)

        val baseTax = grossGain * 0.30
        val cess4 = baseTax * 0.04
        val totalTaxPayable = baseTax + cess4
        val tds1Percent = safeSell * 0.01
        val netInHand = max(0.0, safeSell - totalTaxPayable)

        return CryptoTaxResult(
            buyCost = roundTo2(safeBuy),
            sellValue = roundTo2(safeSell),
            profit = roundTo2(grossGain),
            flatTax30 = roundTo2(baseTax),
            cess4 = roundTo2(cess4),
            tds1Percent = roundTo2(tds1Percent),
            totalTaxPayable = roundTo2(totalTaxPayable),
            netInHand = roundTo2(netInHand)
        )
    }

    private fun roundTo2(value: Double): Double {
        return (value * 100.0).roundToInt() / 100.0
    }
}
