package com.example.utils

import com.example.model.StockAverageCalculationInput
import com.example.model.StockAverageCalculationResult
import com.example.model.StockPurchaseLot
import kotlin.math.max
import kotlin.math.min

object StockAverageCalculator {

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
     * Helper to create standard brokerage estimation for Indian markets (Zerodha/Groww/AngelOne model):
     * Flat ₹20 or 0.05% brokerage + STT 0.1% + Exchange turnover 0.00345% + GST 18% on charges + Stamp Duty 0.015%.
     */
    fun estimateIndianTransactionCharges(
        pricePerShare: Double,
        quantity: Int,
        flatBrokerage: Double = 20.0
    ): Double {
        val turnover = pricePerShare * quantity
        if (turnover <= 0) return 0.0

        val brokerage = min(flatBrokerage, turnover * 0.0005)
        val stt = turnover * 0.001 // 0.1% on delivery
        val exchangeFee = turnover * 0.0000345
        val sebiFee = turnover * 0.000001
        val stampDuty = turnover * 0.00015
        val gst = (brokerage + exchangeFee + sebiFee) * 0.18

        return brokerage + stt + exchangeFee + sebiFee + stampDuty + gst
    }
}
