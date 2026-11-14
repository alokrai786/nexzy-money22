package com.example.domain.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Domain calculation engine for Calculator #45: Dividend Income & Yield Calculator.
 * Uses BigDecimal (MathContext.DECIMAL128) for all financial arithmetic.
 *
 * Pre-tax estimator: does NOT imply future dividends are guaranteed and explicitly excludes
 * income tax / TDS (Section 194) calculations.
 */

enum class DividendFrequencyPreset(val paymentsPerYear: Int, val label: String) {
    ANNUAL(1, "Annual (1/yr)"),
    SEMI_ANNUAL(2, "Semi-Annual (2/yr)"),
    QUARTERLY(4, "Quarterly (4/yr)"),
    MONTHLY(12, "Monthly (12/yr)")
}

data class DividendIncomeInputs(
    val sharesHeld: Long = 200L,
    val dividendPerSharePerPayment: BigDecimal = BigDecimal("12.50"),
    val paymentsPerYear: Int = 2,
    val originalPurchasePricePerShare: BigDecimal = BigDecimal("400"),
    val currentMarketPricePerShare: BigDecimal = BigDecimal("500"),
    val optionalAnnualDividendGrowthPercent: BigDecimal = BigDecimal.ZERO
)

data class DividendProjectionPoint(
    val years: Int,
    val projectedAnnualDividend: BigDecimal,
    val cumulativeDividendIncome: BigDecimal
)

data class DividendIncomeResult(
    val sharesHeld: Long,
    val dividendPerSharePerPayment: BigDecimal,
    val paymentsPerYear: Int,
    val originalInvestmentCost: BigDecimal,
    val currentHoldingValue: BigDecimal,
    val dividendIncomePerPayment: BigDecimal,
    val annualDividendIncome: BigDecimal,
    val monthlyEquivalentDividendIncome: BigDecimal,
    val currentDividendYieldPercent: BigDecimal,
    val yieldOnCostPercent: BigDecimal,
    val projected1YearIncome: BigDecimal,
    val projected3YearCumulativeIncome: BigDecimal,
    val projected5YearCumulativeIncome: BigDecimal,
    val projections: List<DividendProjectionPoint>
)

sealed class DividendIncomeValidationResult {
    data class Valid(val result: DividendIncomeResult) : DividendIncomeValidationResult()
    data class Invalid(val errors: List<String>) : DividendIncomeValidationResult()
}

object DividendIncomeCalculator {

    private val MC = MathContext.DECIMAL128
    private val TWELVE = BigDecimal("12")
    private val HUNDRED = BigDecimal("100")

    fun validate(inputs: DividendIncomeInputs): List<String> {
        val errors = mutableListOf<String>()
        if (inputs.sharesHeld <= 0L) {
            errors.add("Number of shares held must be greater than 0.")
        }
        if (inputs.dividendPerSharePerPayment < BigDecimal.ZERO) {
            errors.add("Dividend per share cannot be negative.")
        }
        if (inputs.paymentsPerYear <= 0 || inputs.paymentsPerYear > 365) {
            errors.add("Number of dividend payments per year must be between 1 and 365.")
        }
        if (inputs.originalPurchasePricePerShare <= BigDecimal.ZERO) {
            errors.add("Original purchase price per share must be greater than ₹0.")
        }
        if (inputs.currentMarketPricePerShare <= BigDecimal.ZERO) {
            errors.add("Current market price per share must be greater than ₹0.")
        }
        if (inputs.optionalAnnualDividendGrowthPercent < BigDecimal.ZERO ||
            inputs.optionalAnnualDividendGrowthPercent > BigDecimal("50")
        ) {
            errors.add("Illustrative annual dividend growth rate must be between 0% and 50%.")
        }
        return errors
    }

    fun calculateValidated(inputs: DividendIncomeInputs): DividendIncomeValidationResult {
        val errors = validate(inputs)
        if (errors.isNotEmpty()) {
            return DividendIncomeValidationResult.Invalid(errors)
        }
        return DividendIncomeValidationResult.Valid(computeInternal(inputs))
    }

    fun calculate(inputs: DividendIncomeInputs): DividendIncomeResult {
        val errors = validate(inputs)
        require(errors.isEmpty()) { errors.joinToString(" ") }
        return computeInternal(inputs)
    }

    private fun computeInternal(inputs: DividendIncomeInputs): DividendIncomeResult {
        val shares = BigDecimal.valueOf(inputs.sharesHeld)
        val payments = BigDecimal.valueOf(inputs.paymentsPerYear.toLong())

        val incomePerPaymentExact = shares.multiply(inputs.dividendPerSharePerPayment, MC)
        val annualIncomeExact = incomePerPaymentExact.multiply(payments, MC)
        val monthlyEquivalentExact = annualIncomeExact.divide(TWELVE, MC)

        val originalCostExact = shares.multiply(inputs.originalPurchasePricePerShare, MC)
        val currentValueExact = shares.multiply(inputs.currentMarketPricePerShare, MC)

        val currentYieldExact = annualIncomeExact
            .divide(currentValueExact, MC)
            .multiply(HUNDRED, MC)

        val yieldOnCostExact = annualIncomeExact
            .divide(originalCostExact, MC)
            .multiply(HUNDRED, MC)

        val growthFactor = BigDecimal.ONE.add(
            inputs.optionalAnnualDividendGrowthPercent.divide(HUNDRED, MC),
            MC
        )

        var cumulativeExact = BigDecimal.ZERO
        var currentYearDividendExact = annualIncomeExact
        var y1Cumulative = BigDecimal.ZERO
        var y3Cumulative = BigDecimal.ZERO
        var y5Cumulative = BigDecimal.ZERO
        val projectionList = mutableListOf<DividendProjectionPoint>()

        for (year in 1..5) {
            if (year > 1) {
                currentYearDividendExact = currentYearDividendExact.multiply(growthFactor, MC)
            }
            cumulativeExact = cumulativeExact.add(currentYearDividendExact, MC)
            when (year) {
                1 -> {
                    y1Cumulative = cumulativeExact
                    projectionList.add(
                        DividendProjectionPoint(
                            years = 1,
                            projectedAnnualDividend = currentYearDividendExact.roundScale2(),
                            cumulativeDividendIncome = cumulativeExact.roundScale2()
                        )
                    )
                }
                3 -> {
                    y3Cumulative = cumulativeExact
                    projectionList.add(
                        DividendProjectionPoint(
                            years = 3,
                            projectedAnnualDividend = currentYearDividendExact.roundScale2(),
                            cumulativeDividendIncome = cumulativeExact.roundScale2()
                        )
                    )
                }
                5 -> {
                    y5Cumulative = cumulativeExact
                    projectionList.add(
                        DividendProjectionPoint(
                            years = 5,
                            projectedAnnualDividend = currentYearDividendExact.roundScale2(),
                            cumulativeDividendIncome = cumulativeExact.roundScale2()
                        )
                    )
                }
            }
        }

        return DividendIncomeResult(
            sharesHeld = inputs.sharesHeld,
            dividendPerSharePerPayment = inputs.dividendPerSharePerPayment.roundScale2(),
            paymentsPerYear = inputs.paymentsPerYear,
            originalInvestmentCost = originalCostExact.roundScale2(),
            currentHoldingValue = currentValueExact.roundScale2(),
            dividendIncomePerPayment = incomePerPaymentExact.roundScale2(),
            annualDividendIncome = annualIncomeExact.roundScale2(),
            monthlyEquivalentDividendIncome = monthlyEquivalentExact.roundScale2(),
            currentDividendYieldPercent = currentYieldExact.roundScale2(),
            yieldOnCostPercent = yieldOnCostExact.roundScale2(),
            projected1YearIncome = y1Cumulative.roundScale2(),
            projected3YearCumulativeIncome = y3Cumulative.roundScale2(),
            projected5YearCumulativeIncome = y5Cumulative.roundScale2(),
            projections = projectionList
        )
    }

    private fun BigDecimal.roundScale2(): BigDecimal = this.setScale(2, RoundingMode.HALF_UP)
}
