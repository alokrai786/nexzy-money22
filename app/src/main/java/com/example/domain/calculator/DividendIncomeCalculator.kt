package com.example.domain.calculator

import java.math.BigDecimal
import java.math.RoundingMode

data class DividendIncomeInput(
    val sharesHeld: Int,
    val dividendPerShare: BigDecimal,
    val purchasePricePerShare: BigDecimal,
    val currentPricePerShare: BigDecimal,
    val paymentsPerYear: Int = 1
)

data class DividendIncomeResult(
    val annualDividendIncome: BigDecimal,
    val dividendYieldPercent: BigDecimal,
    val yieldOnCostPercent: BigDecimal,
    val currentHoldingValue: BigDecimal,
    val annualIncomePerMonth: BigDecimal
)

object DividendIncomeCalculator {
    fun calculate(input: DividendIncomeInput): DividendIncomeResult {
        require(input.sharesHeld > 0) { "Shares held must be greater than zero" }
        require(input.dividendPerShare >= BigDecimal.ZERO) { "Dividend per share cannot be negative" }
        require(input.purchasePricePerShare > BigDecimal.ZERO) { "Purchase price must be greater than zero" }
        require(input.currentPricePerShare > BigDecimal.ZERO) { "Current price must be greater than zero" }
        require(input.paymentsPerYear in 1..12) { "Payments per year must be between 1 and 12" }
        val shares = BigDecimal(input.sharesHeld)
        val annual = input.dividendPerShare.multiply(shares).multiply(BigDecimal(input.paymentsPerYear))
        val cost = input.purchasePricePerShare.multiply(shares)
        val value = input.currentPricePerShare.multiply(shares)
        fun percent(n: BigDecimal, d: BigDecimal) =
            n.multiply(BigDecimal("100")).divide(d, 8, RoundingMode.HALF_UP).setScale(2, RoundingMode.HALF_UP)
        fun money(v: BigDecimal) = v.setScale(2, RoundingMode.HALF_UP)
        return DividendIncomeResult(
            money(annual),
            percent(annual, value),
            percent(annual, cost),
            money(value),
            money(annual.divide(BigDecimal("12"), 8, RoundingMode.HALF_UP))
        )
    }
}
