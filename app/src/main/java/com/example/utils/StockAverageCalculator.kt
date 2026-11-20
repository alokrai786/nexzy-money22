package com.example.utils

import com.example.model.StockAverageCalculationInput
import com.example.model.StockAverageCalculationResult
import kotlin.math.max
import kotlin.math.min

/**
 * Equity cash-market trading segment for statutory Indian transaction charge computation.
 */
enum class StockTradeSegment(val label: String) {
    DELIVERY("Equity Delivery"),
    INTRADAY("Equity Intraday")
}

/**
 * Order side for statutory Indian transaction charge computation.
 */
enum class StockTradeSide(val label: String) {
    BUY("Buy"),
    SELL("Sell")
}

/**
 * Editable brokerage pricing model.
 */
enum class StockBrokerageMode(val label: String) {
    FLAT_PER_ORDER("Flat ₹ / Order"),
    PERCENT_OF_TURNOVER("% of Turnover"),
    PERCENT_CAPPED_AT_FLAT("% Capped at Flat ₹")
}

/**
 * Configurable charge parameters for Indian cash-equity transactions.
 *
 * Defaults reflect NSE cash-market rules:
 * - Exchange transaction charge: 0.00297% (configurable for NSE/BSE/custom)
 * - Brokerage: editable (default ₹20 flat per order; set 0.0 for zero-brokerage delivery)
 * - DP charge: ₹15.93 per sell scrip (applied on delivery sell orders only)
 */
data class StockChargeConfig(
    val segment: StockTradeSegment = StockTradeSegment.DELIVERY,
    val brokerageMode: StockBrokerageMode = StockBrokerageMode.FLAT_PER_ORDER,
    val brokerageFlatPerOrder: Double = 20.0,
    val brokeragePercent: Double = 0.03,
    val exchangeChargePercent: Double = StockAverageCalculator.DEFAULT_NSE_EXCHANGE_CHARGE_PERCENT,
    val dpChargePerSellScrip: Double = StockAverageCalculator.DEFAULT_DP_CHARGE_PER_SELL_SCRIP
)

/**
 * Full itemized breakdown of Indian equity transaction charges.
 */
data class StockChargeBreakdown(
    val segment: StockTradeSegment,
    val side: StockTradeSide,
    val turnover: Double,
    val brokerage: Double,
    val stt: Double,
    val stampDuty: Double,
    val sebiFee: Double,
    val exchangeCharge: Double,
    val dpCharge: Double,
    val gstTaxableBase: Double,
    val gst: Double,
    val totalCharges: Double
)

object StockAverageCalculator {

    // Statutory rates (Indian cash equity)
    const val STT_DELIVERY_RATE = 0.001               // 0.1% on delivery buy and delivery sell
    const val STT_INTRADAY_SELL_RATE = 0.00025        // 0.025% on intraday sell (0% on intraday buy)
    const val STAMP_DUTY_DELIVERY_BUY_RATE = 0.00015  // 0.015% on delivery buy (0% on sell)
    const val STAMP_DUTY_INTRADAY_BUY_RATE = 0.00003  // 0.003% on intraday buy (0% on sell)
    const val SEBI_TURNOVER_FEE_RATE = 0.000001       // ₹10 per crore (0.0001%)
    const val DEFAULT_NSE_EXCHANGE_CHARGE_PERCENT = 0.00297 // 0.00297% NSE cash (configurable)
    const val DEFAULT_DP_CHARGE_PER_SELL_SCRIP = 15.93      // Typical depository + broker DP charge per sell scrip
    const val GST_RATE = 0.18                         // 18% GST ONLY on (brokerage + exchange charge + SEBI fee)

    /**
     * Pure calculation engine for stock averaging and profit/loss computation.
     * Computes weighted average price, total cost basis including statutory brokerage/charges,
     * unrealized P&L against current market price, break-even exit target, and partial sale simulation.
     */
    fun calculateStockAverage(input: StockAverageCalculationInput): StockAverageCalculationResult {
        val validLots = input.lots.filter { it.quantity > 0 && it.pricePerShare > 0 }

        val totalShares = validLots.sumOf { it.quantity }
        val totalCostBeforeCharges = validLots.sumOf { it.pricePerShare * it.quantity }
        val totalCharges = validLots.sumOf { max(0.0, it.transactionCharges) }
        val totalInvestedCapital = totalCostBeforeCharges + totalCharges

        val weightedAveragePurchasePrice = if (totalShares > 0) {
            totalCostBeforeCharges / totalShares.toDouble()
        } else 0.0

        val averageCostWithCharges = if (totalShares > 0) {
            totalInvestedCapital / totalShares.toDouble()
        } else 0.0

        val cmp = max(0.0, input.currentMarketPrice)
        val currentHoldingValue = totalShares * cmp

        val unrealizedPnL = currentHoldingValue - totalInvestedCapital
        val unrealizedPnLPercent = if (totalInvestedCapital > 0) {
            (unrealizedPnL / totalInvestedCapital) * 100.0
        } else 0.0

        val sellingCharges = max(0.0, input.simulatedSellingCharges)
        val breakEvenPrice = if (totalShares > 0) {
            (totalInvestedCapital + sellingCharges) / totalShares.toDouble()
        } else 0.0

        // Realized P&L simulation for partial or full sale
        val saleQty = min(totalShares, max(0, input.simulatedSaleQuantity ?: 0))
        val salePrice = max(0.0, input.simulatedSalePrice ?: 0.0)
        val grossSaleProceeds = saleQty * salePrice
        val netSaleProceeds = if (saleQty > 0) max(0.0, grossSaleProceeds - sellingCharges) else 0.0
        val costBasisForSoldShares = saleQty * averageCostWithCharges
        val realizedPnL = if (saleQty > 0) netSaleProceeds - costBasisForSoldShares else 0.0
        val realizedPnLPercent = if (costBasisForSoldShares > 0) {
            (realizedPnL / costBasisForSoldShares) * 100.0
        } else 0.0

        return StockAverageCalculationResult(
            totalShares = totalShares,
            totalCostBeforeCharges = totalCostBeforeCharges,
            totalCharges = totalCharges,
            totalInvestedCapital = totalInvestedCapital,
            weightedAveragePurchasePrice = weightedAveragePurchasePrice,
            averageCostWithCharges = averageCostWithCharges,
            currentMarketPrice = cmp,
            currentHoldingValue = currentHoldingValue,
            unrealizedProfitLoss = unrealizedPnL,
            unrealizedProfitLossPercent = unrealizedPnLPercent,
            breakEvenSellingPrice = breakEvenPrice,
            isProfitable = unrealizedPnL >= 0,
            simulatedSaleQty = saleQty,
            simulatedSalePrice = salePrice,
            grossSaleProceeds = grossSaleProceeds,
            netSaleProceeds = netSaleProceeds,
            realizedProfitLoss = realizedPnL,
            realizedProfitLossPercent = realizedPnLPercent
        )
    }

    /**
     * Computes itemized statutory and broker transaction charges for an Indian cash-equity order:
     * - STT: 0.1% on delivery buy & sell; 0.025% on intraday sell; 0% on intraday buy.
     * - Stamp Duty: 0.015% on delivery buy; 0.003% on intraday buy; 0% on sell.
     * - SEBI Turnover Fee: ₹10 per crore (0.0001% / 0.000001).
     * - Exchange Transaction Charge: configurable percentage of turnover (default 0.00297% NSE cash).
     * - Brokerage: editable (flat per order, percentage of turnover, or percentage capped at flat amount).
     * - DP Charge: per sell scrip on delivery sell orders only (0 on buy and intraday).
     * - GST: 18% ONLY on (brokerage + exchange charge + SEBI fee) — never on STT or stamp duty.
     */
    fun calculateTransactionCharges(
        pricePerShare: Double,
        quantity: Int,
        side: StockTradeSide,
        config: StockChargeConfig = StockChargeConfig(),
        sellScripCount: Int = 1
    ): StockChargeBreakdown {
        val turnover = max(0.0, pricePerShare) * max(0, quantity)
        if (turnover <= 0.0) {
            return StockChargeBreakdown(
                segment = config.segment,
                side = side,
                turnover = 0.0,
                brokerage = 0.0,
                stt = 0.0,
                stampDuty = 0.0,
                sebiFee = 0.0,
                exchangeCharge = 0.0,
                dpCharge = 0.0,
                gstTaxableBase = 0.0,
                gst = 0.0,
                totalCharges = 0.0
            )
        }

        val flatCap = max(0.0, config.brokerageFlatPerOrder)
        val pctRate = max(0.0, config.brokeragePercent) / 100.0
        val brokerage = when (config.brokerageMode) {
            StockBrokerageMode.FLAT_PER_ORDER -> flatCap
            StockBrokerageMode.PERCENT_OF_TURNOVER -> turnover * pctRate
            StockBrokerageMode.PERCENT_CAPPED_AT_FLAT -> min(flatCap, turnover * pctRate)
        }

        val stt = when (config.segment) {
            StockTradeSegment.DELIVERY -> turnover * STT_DELIVERY_RATE
            StockTradeSegment.INTRADAY -> if (side == StockTradeSide.SELL) turnover * STT_INTRADAY_SELL_RATE else 0.0
        }

        val stampDuty = when {
            side == StockTradeSide.BUY && config.segment == StockTradeSegment.DELIVERY ->
                turnover * STAMP_DUTY_DELIVERY_BUY_RATE
            side == StockTradeSide.BUY && config.segment == StockTradeSegment.INTRADAY ->
                turnover * STAMP_DUTY_INTRADAY_BUY_RATE
            else -> 0.0
        }

        val exchangeRate = max(0.0, config.exchangeChargePercent) / 100.0
        val exchangeCharge = turnover * exchangeRate
        val sebiFee = turnover * SEBI_TURNOVER_FEE_RATE

        val dpCharge = if (config.segment == StockTradeSegment.DELIVERY && side == StockTradeSide.SELL) {
            max(0.0, config.dpChargePerSellScrip) * max(0, sellScripCount)
        } else {
            0.0
        }

        // 18% GST applies strictly on brokerage + exchange charge + SEBI fee (never on STT or stamp duty)
        val gstTaxableBase = brokerage + exchangeCharge + sebiFee
        val gst = gstTaxableBase * GST_RATE

        val totalCharges = brokerage + stt + stampDuty + sebiFee + exchangeCharge + dpCharge + gst

        return StockChargeBreakdown(
            segment = config.segment,
            side = side,
            turnover = turnover,
            brokerage = brokerage,
            stt = stt,
            stampDuty = stampDuty,
            sebiFee = sebiFee,
            exchangeCharge = exchangeCharge,
            dpCharge = dpCharge,
            gstTaxableBase = gstTaxableBase,
            gst = gst,
            totalCharges = totalCharges
        )
    }

    /**
     * Backward-compatible convenience helper for standard delivery buy charge estimation.
     * Uses flat brokerage capped at 0.05% of turnover, 0.1% delivery STT, 0.00297% NSE exchange charge,
     * ₹10/crore SEBI fee, 0.015% delivery buy stamp duty, and 18% GST on (brokerage + exchange + SEBI).
     */
    fun estimateIndianTransactionCharges(
        pricePerShare: Double,
        quantity: Int,
        flatBrokerage: Double = 20.0,
        segment: StockTradeSegment = StockTradeSegment.DELIVERY,
        side: StockTradeSide = StockTradeSide.BUY,
        exchangeChargePercent: Double = DEFAULT_NSE_EXCHANGE_CHARGE_PERCENT,
        dpChargePerSellScrip: Double = DEFAULT_DP_CHARGE_PER_SELL_SCRIP,
        sellScripCount: Int = 1
    ): Double {
        return calculateTransactionCharges(
            pricePerShare = pricePerShare,
            quantity = quantity,
            side = side,
            config = StockChargeConfig(
                segment = segment,
                brokerageMode = StockBrokerageMode.PERCENT_CAPPED_AT_FLAT,
                brokerageFlatPerOrder = flatBrokerage,
                brokeragePercent = 0.05,
                exchangeChargePercent = exchangeChargePercent,
                dpChargePerSellScrip = dpChargePerSellScrip
            ),
            sellScripCount = sellScripCount
        ).totalCharges
    }
}
