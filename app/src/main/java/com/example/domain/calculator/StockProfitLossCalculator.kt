package com.example.domain.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Domain calculation engine for Calculator #43: Stock Profit/Loss Calculator.
 * Uses BigDecimal (MathContext.DECIMAL128) for all financial arithmetic, rounding only
 * final displayed/monetary outputs to 2 decimal places (RoundingMode.HALF_UP).
 */

enum class StockProfitLossMode(val label: String) {
    REALIZED("Realized P&L (Sold)"),
    UNREALIZED("Unrealized P&L (Holding)")
}

enum class StockProfitLossStatus(val realizedLabel: String, val unrealizedLabel: String) {
    PROFIT("Realized Net Profit", "Unrealized Paper Gain"),
    LOSS("Realized Net Loss", "Unrealized Paper Loss"),
    BREAK_EVEN("Realized Break-Even", "Unrealized Break-Even");

    fun labelFor(mode: StockProfitLossMode): String = when (mode) {
        StockProfitLossMode.REALIZED -> realizedLabel
        StockProfitLossMode.UNREALIZED -> unrealizedLabel
    }
}

data class StockProfitLossInputs(
    val buyPricePerShare: BigDecimal = BigDecimal("500"),
    val sellOrCurrentPricePerShare: BigDecimal = BigDecimal("620"),
    val quantity: Long = 100L,
    val buySideCharges: BigDecimal = BigDecimal("50"),
    val sellSideCharges: BigDecimal = BigDecimal("80"),
    val mode: StockProfitLossMode = StockProfitLossMode.REALIZED
)

data class StockProfitLossResult(
    val mode: StockProfitLossMode,
    val buyPricePerShare: BigDecimal,
    val sellOrCurrentPricePerShare: BigDecimal,
    val quantity: Long,
    val totalPurchaseValue: BigDecimal,
    val totalBuyCharges: BigDecimal,
    val totalAcquisitionCost: BigDecimal,
    val grossSellingValue: BigDecimal,
    val totalSellCharges: BigDecimal,
    val totalSellingProceedsAfterCharges: BigDecimal,
    val grossProfitLoss: BigDecimal,
    val netProfitLoss: BigDecimal,
    val netReturnPercent: BigDecimal,
    val breakEvenSellingPrice: BigDecimal,
    val breakEvenSellingPriceExact: BigDecimal,
    val status: StockProfitLossStatus
) {
    val statusLabel: String get() = status.labelFor(mode)
    val isProfit: Boolean get() = status == StockProfitLossStatus.PROFIT
    val isLoss: Boolean get() = status == StockProfitLossStatus.LOSS
}

sealed class StockProfitLossValidationResult {
    data class Valid(val result: StockProfitLossResult) : StockProfitLossValidationResult()
    data class Invalid(val errors: List<String>) : StockProfitLossValidationResult()
}

object StockProfitLossCalculator {

    private val MC = MathContext.DECIMAL128
    private val HUNDRED = BigDecimal("100")

    fun validate(inputs: StockProfitLossInputs): List<String> {
        val errors = mutableListOf<String>()
        if (inputs.buyPricePerShare <= BigDecimal.ZERO) {
            errors.add("Buy price per share must be greater than ₹0.")
        }
        if (inputs.sellOrCurrentPricePerShare < BigDecimal.ZERO) {
            errors.add("Sell / market price per share cannot be negative.")
        }
        if (inputs.quantity <= 0L) {
            errors.add("Number of shares must be greater than 0.")
        }
        if (inputs.buySideCharges < BigDecimal.ZERO) {
            errors.add("Buy-side charges cannot be negative.")
        }
        if (inputs.sellSideCharges < BigDecimal.ZERO) {
            errors.add("Sell-side charges cannot be negative.")
        }
        return errors
    }

    fun calculateValidated(inputs: StockProfitLossInputs): StockProfitLossValidationResult {
        val errors = validate(inputs)
        if (errors.isNotEmpty()) {
            return StockProfitLossValidationResult.Invalid(errors)
        }
        return StockProfitLossValidationResult.Valid(computeInternal(inputs))
    }

    fun calculate(inputs: StockProfitLossInputs): StockProfitLossResult {
        val errors = validate(inputs)
        require(errors.isEmpty()) { errors.joinToString(" ") }
        return computeInternal(inputs)
    }

    private fun computeInternal(inputs: StockProfitLossInputs): StockProfitLossResult {
        val qty = BigDecimal.valueOf(inputs.quantity)

        val purchaseValueExact = inputs.buyPricePerShare.multiply(qty, MC)
        val totalAcquisitionCostExact = purchaseValueExact.add(inputs.buySideCharges, MC)

        val grossSellingValueExact = inputs.sellOrCurrentPricePerShare.multiply(qty, MC)
        val grossPnlExact = inputs.sellOrCurrentPricePerShare
            .subtract(inputs.buyPricePerShare, MC)
            .multiply(qty, MC)

        val netProceedsAfterChargesExact = grossSellingValueExact.subtract(inputs.sellSideCharges, MC)
        val netPnlExact = netProceedsAfterChargesExact.subtract(totalAcquisitionCostExact, MC)

        val netReturnPctExact = if (totalAcquisitionCostExact.compareTo(BigDecimal.ZERO) > 0) {
            netPnlExact.divide(totalAcquisitionCostExact, MC).multiply(HUNDRED, MC)
        } else {
            BigDecimal.ZERO
        }

        val breakEvenExact = totalAcquisitionCostExact
            .add(inputs.sellSideCharges, MC)
            .divide(qty, MC)

        val netPnlRounded = netPnlExact.roundScale2()
        val status = when {
            netPnlRounded.compareTo(BigDecimal.ZERO) > 0 -> StockProfitLossStatus.PROFIT
            netPnlRounded.compareTo(BigDecimal.ZERO) < 0 -> StockProfitLossStatus.LOSS
            else -> StockProfitLossStatus.BREAK_EVEN
        }

        return StockProfitLossResult(
            mode = inputs.mode,
            buyPricePerShare = inputs.buyPricePerShare.roundScale2(),
            sellOrCurrentPricePerShare = inputs.sellOrCurrentPricePerShare.roundScale2(),
            quantity = inputs.quantity,
            totalPurchaseValue = purchaseValueExact.roundScale2(),
            totalBuyCharges = inputs.buySideCharges.roundScale2(),
            totalAcquisitionCost = totalAcquisitionCostExact.roundScale2(),
            grossSellingValue = grossSellingValueExact.roundScale2(),
            totalSellCharges = inputs.sellSideCharges.roundScale2(),
            totalSellingProceedsAfterCharges = netProceedsAfterChargesExact.roundScale2(),
            grossProfitLoss = grossPnlExact.roundScale2(),
            netProfitLoss = netPnlRounded,
            netReturnPercent = netReturnPctExact.roundScale2(),
            breakEvenSellingPrice = breakEvenExact.roundScale2(),
            breakEvenSellingPriceExact = breakEvenExact,
            status = status
        )
    }

    private fun BigDecimal.roundScale2(): BigDecimal = this.setScale(2, RoundingMode.HALF_UP)
}
