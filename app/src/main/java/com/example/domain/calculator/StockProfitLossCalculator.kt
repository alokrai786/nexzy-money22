package com.example.domain.calculator

import java.math.BigDecimal
import java.math.RoundingMode

data class StockProfitLossInput(
    val buyPrice: BigDecimal,
    val sellPrice: BigDecimal,
    val quantity: Int,
    val buyCharges: BigDecimal = BigDecimal.ZERO,
    val sellCharges: BigDecimal = BigDecimal.ZERO,
    val isRealized: Boolean = true
)

data class StockProfitLossResult(
    val grossProfitLoss: BigDecimal,
    val netProfitLoss: BigDecimal,
    val totalBuyCost: BigDecimal,
    val netSellValue: BigDecimal,
    val returnPercent: BigDecimal,
    val breakEvenSellPrice: BigDecimal,
    val isProfit: Boolean,
    val isRealized: Boolean
)

object StockProfitLossCalculator {
    fun calculate(input: StockProfitLossInput): StockProfitLossResult {
        require(input.buyPrice >= BigDecimal.ZERO) { "Buy price cannot be negative" }
        require(input.sellPrice >= BigDecimal.ZERO) { "Sell price cannot be negative" }
        require(input.quantity > 0) { "Quantity must be greater than zero" }
        require(input.buyCharges >= BigDecimal.ZERO && input.sellCharges >= BigDecimal.ZERO) {
            "Transaction charges cannot be negative"
        }
        val qty = BigDecimal(input.quantity)
        val principal = input.buyPrice.multiply(qty)
        val totalBuy = principal.add(input.buyCharges)
        val gross = input.sellPrice.subtract(input.buyPrice).multiply(qty)
        val netSell = input.sellPrice.multiply(qty).subtract(input.sellCharges)
        val net = netSell.subtract(totalBuy)
        val returnPct = if (totalBuy.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO
            else net.multiply(BigDecimal("100")).divide(totalBuy, 8, RoundingMode.HALF_UP)
        val breakEven = totalBuy.add(input.sellCharges)
            .divide(qty, 8, RoundingMode.HALF_UP)
        return StockProfitLossResult(
            gross.setScale(2, RoundingMode.HALF_UP),
            net.setScale(2, RoundingMode.HALF_UP),
            totalBuy.setScale(2, RoundingMode.HALF_UP),
            netSell.setScale(2, RoundingMode.HALF_UP),
            returnPct.setScale(2, RoundingMode.HALF_UP),
            breakEven.setScale(2, RoundingMode.HALF_UP),
            net.signum() >= 0,
            input.isRealized
        )
    }
}
