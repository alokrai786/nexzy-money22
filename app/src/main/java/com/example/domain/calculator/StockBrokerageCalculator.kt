package com.example.domain.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Domain calculation engine for Calculator #44: Stock Brokerage & Charges Estimator.
 *
 * Supports separate rules for Equity Delivery vs Equity Intraday, configurable order counts,
 * optional per-order brokerage caps, editable statutory/exchange rates, delivery-only DP charges,
 * and BigDecimal (DECIMAL128) precision.
 *
 * Does NOT assume a single broker or exchange schedule is universal; presets carry explicit
 * market/exchange benchmark labels and effective-date assumptions.
 */

enum class EquityTradingMode(val label: String) {
    EQUITY_DELIVERY("Equity Delivery"),
    EQUITY_INTRADAY("Equity Intraday")
}

data class BrokerageRatePreset(
    val id: String,
    val label: String,
    val assumptionDisclosure: String,
    val deliveryBrokeragePercent: BigDecimal,
    val deliveryBrokerageCapPerOrder: BigDecimal?,
    val deliverySttRatePercent: BigDecimal,
    val intradayBrokeragePercent: BigDecimal,
    val intradayBrokerageCapPerOrder: BigDecimal?,
    val intradaySttRatePercent: BigDecimal,
    val exchangeTransactionChargeRatePercent: BigDecimal,
    val sebiTurnoverFeeRatePercent: BigDecimal,
    val gstRatePercent: BigDecimal,
    val deliveryStampDutyRatePercent: BigDecimal,
    val intradayStampDutyRatePercent: BigDecimal,
    val deliveryDpCharge: BigDecimal
)

object StockBrokeragePresets {
    val NSE_DISCOUNT_ZERO_DELIVERY = BrokerageRatePreset(
        id = "nse_discount_zero_del",
        label = "Discount (₹0 Delivery) • NSE",
        assumptionDisclosure = "Illustrative benchmark: ₹0 Delivery brokerage, 0.03% (max ₹20/order) Intraday, NSE cash txn 0.00297% (SEBI True-to-Label eff. Oct 2024), DP ₹15.93 on delivery sell. Editable.",
        deliveryBrokeragePercent = BigDecimal.ZERO,
        deliveryBrokerageCapPerOrder = BigDecimal.ZERO,
        deliverySttRatePercent = BigDecimal("0.1"),
        intradayBrokeragePercent = BigDecimal("0.03"),
        intradayBrokerageCapPerOrder = BigDecimal("20"),
        intradaySttRatePercent = BigDecimal("0.025"),
        exchangeTransactionChargeRatePercent = BigDecimal("0.00297"),
        sebiTurnoverFeeRatePercent = BigDecimal("0.0001"),
        gstRatePercent = BigDecimal("18"),
        deliveryStampDutyRatePercent = BigDecimal("0.015"),
        intradayStampDutyRatePercent = BigDecimal("0.003"),
        deliveryDpCharge = BigDecimal("15.93")
    )

    val NSE_DISCOUNT_CAPPED_20 = BrokerageRatePreset(
        id = "nse_discount_20_cap",
        label = "Discount (₹20 Cap) • NSE",
        assumptionDisclosure = "Illustrative benchmark: 0.05% (max ₹20/order) Delivery & 0.03% (max ₹20/order) Intraday, NSE cash txn 0.00297% (eff. Oct 2024). Actual broker charges may vary.",
        deliveryBrokeragePercent = BigDecimal("0.05"),
        deliveryBrokerageCapPerOrder = BigDecimal("20"),
        deliverySttRatePercent = BigDecimal("0.1"),
        intradayBrokeragePercent = BigDecimal("0.03"),
        intradayBrokerageCapPerOrder = BigDecimal("20"),
        intradaySttRatePercent = BigDecimal("0.025"),
        exchangeTransactionChargeRatePercent = BigDecimal("0.00297"),
        sebiTurnoverFeeRatePercent = BigDecimal("0.0001"),
        gstRatePercent = BigDecimal("18"),
        deliveryStampDutyRatePercent = BigDecimal("0.015"),
        intradayStampDutyRatePercent = BigDecimal("0.003"),
        deliveryDpCharge = BigDecimal("15.93")
    )

    val BSE_FULL_SERVICE_UNCAPPED = BrokerageRatePreset(
        id = "bse_full_service",
        label = "Full-Service % • BSE",
        assumptionDisclosure = "Illustrative benchmark: 0.30% uncapped Delivery / 0.05% uncapped Intraday, BSE cash txn 0.00375% (eff. Oct 2024). Edit fields to match your contract note.",
        deliveryBrokeragePercent = BigDecimal("0.30"),
        deliveryBrokerageCapPerOrder = null,
        deliverySttRatePercent = BigDecimal("0.1"),
        intradayBrokeragePercent = BigDecimal("0.05"),
        intradayBrokerageCapPerOrder = null,
        intradaySttRatePercent = BigDecimal("0.025"),
        exchangeTransactionChargeRatePercent = BigDecimal("0.00375"),
        sebiTurnoverFeeRatePercent = BigDecimal("0.0001"),
        gstRatePercent = BigDecimal("18"),
        deliveryStampDutyRatePercent = BigDecimal("0.015"),
        intradayStampDutyRatePercent = BigDecimal("0.003"),
        deliveryDpCharge = BigDecimal("20.00")
    )

    val ALL_PRESETS = listOf(
        NSE_DISCOUNT_ZERO_DELIVERY,
        NSE_DISCOUNT_CAPPED_20,
        BSE_FULL_SERVICE_UNCAPPED
    )
}

data class StockBrokerageInputs(
    val tradingMode: EquityTradingMode = EquityTradingMode.EQUITY_DELIVERY,
    val buyTurnover: BigDecimal = BigDecimal("50000"),
    val sellTurnover: BigDecimal = BigDecimal("55000"),
    val brokeragePercent: BigDecimal = BigDecimal("0.05"),
    val brokerageCapPerOrder: BigDecimal? = BigDecimal("20"),
    val buyOrderCount: Int = 1,
    val sellOrderCount: Int = 1,
    val sttRatePercent: BigDecimal = BigDecimal("0.1"),
    val exchangeTransactionChargeRatePercent: BigDecimal = BigDecimal("0.00297"),
    val sebiTurnoverFeeRatePercent: BigDecimal = BigDecimal.ZERO,
    val gstRatePercent: BigDecimal = BigDecimal("18"),
    val stampDutyRatePercent: BigDecimal = BigDecimal("0.015"),
    val dpCharge: BigDecimal = BigDecimal("15.93"),
    val includeDpChargeInGstBase: Boolean = false
)

data class StockBrokerageResult(
    val tradingMode: EquityTradingMode,
    val buyTurnover: BigDecimal,
    val sellTurnover: BigDecimal,
    val totalTurnover: BigDecimal,
    val buyBrokerage: BigDecimal,
    val sellBrokerage: BigDecimal,
    val brokerage: BigDecimal,
    val stt: BigDecimal,
    val exchangeTransactionCharges: BigDecimal,
    val sebiTurnoverFee: BigDecimal,
    val stampDuty: BigDecimal,
    val dpCharges: BigDecimal,
    val gstTaxableBase: BigDecimal,
    val gst: BigDecimal,
    val totalEstimatedTransactionCharges: BigDecimal,
    val effectiveChargePercentOfTurnover: BigDecimal,
    val breakEvenPointsPercent: BigDecimal
)

sealed class StockBrokerageValidationResult {
    data class Valid(val result: StockBrokerageResult) : StockBrokerageValidationResult()
    data class Invalid(val errors: List<String>) : StockBrokerageValidationResult()
}

object StockBrokerageCalculator {

    private val MC = MathContext.DECIMAL128
    private val HUNDRED = BigDecimal("100")

    fun validate(inputs: StockBrokerageInputs): List<String> {
        val errors = mutableListOf<String>()
        if (inputs.buyTurnover < BigDecimal.ZERO) {
            errors.add("Buy turnover cannot be negative.")
        }
        if (inputs.sellTurnover < BigDecimal.ZERO) {
            errors.add("Sell turnover cannot be negative.")
        }
        if (inputs.buyTurnover >= BigDecimal.ZERO && inputs.sellTurnover >= BigDecimal.ZERO &&
            inputs.buyTurnover.add(inputs.sellTurnover) <= BigDecimal.ZERO
        ) {
            errors.add("Total turnover (Buy + Sell) must be greater than ₹0.")
        }
        if (inputs.brokeragePercent < BigDecimal.ZERO) {
            errors.add("Brokerage percentage cannot be negative.")
        }
        if (inputs.brokerageCapPerOrder != null && inputs.brokerageCapPerOrder < BigDecimal.ZERO) {
            errors.add("Per-order brokerage cap cannot be negative.")
        }
        if (inputs.buyOrderCount < 0 || inputs.sellOrderCount < 0) {
            errors.add("Order counts cannot be negative.")
        }
        if (inputs.buyTurnover > BigDecimal.ZERO && inputs.buyOrderCount <= 0) {
            errors.add("Buy order count must be at least 1 when buy turnover > ₹0.")
        }
        if (inputs.sellTurnover > BigDecimal.ZERO && inputs.sellOrderCount <= 0) {
            errors.add("Sell order count must be at least 1 when sell turnover > ₹0.")
        }
        if (inputs.sttRatePercent < BigDecimal.ZERO) {
            errors.add("STT rate cannot be negative.")
        }
        if (inputs.exchangeTransactionChargeRatePercent < BigDecimal.ZERO) {
            errors.add("Exchange transaction charge rate cannot be negative.")
        }
        if (inputs.sebiTurnoverFeeRatePercent < BigDecimal.ZERO) {
            errors.add("SEBI turnover fee rate cannot be negative.")
        }
        if (inputs.gstRatePercent < BigDecimal.ZERO) {
            errors.add("GST rate cannot be negative.")
        }
        if (inputs.stampDutyRatePercent < BigDecimal.ZERO) {
            errors.add("Stamp duty rate cannot be negative.")
        }
        if (inputs.dpCharge < BigDecimal.ZERO) {
            errors.add("DP charge cannot be negative.")
        }
        return errors
    }

    fun calculateValidated(inputs: StockBrokerageInputs): StockBrokerageValidationResult {
        val errors = validate(inputs)
        if (errors.isNotEmpty()) {
            return StockBrokerageValidationResult.Invalid(errors)
        }
        return StockBrokerageValidationResult.Valid(computeInternal(inputs))
    }

    fun calculate(inputs: StockBrokerageInputs): StockBrokerageResult {
        val errors = validate(inputs)
        require(errors.isEmpty()) { errors.joinToString(" ") }
        return computeInternal(inputs)
    }

    private fun computeInternal(inputs: StockBrokerageInputs): StockBrokerageResult {
        val totalTurnoverExact = inputs.buyTurnover.add(inputs.sellTurnover, MC)

        // Brokerage per leg with configurable order counts & optional per-order cap
        val buyBrokerageExact = computeLegBrokerage(
            legTurnover = inputs.buyTurnover,
            orderCount = inputs.buyOrderCount,
            brokeragePercent = inputs.brokeragePercent,
            capPerOrder = inputs.brokerageCapPerOrder
        )
        val sellBrokerageExact = computeLegBrokerage(
            legTurnover = inputs.sellTurnover,
            orderCount = inputs.sellOrderCount,
            brokeragePercent = inputs.brokeragePercent,
            capPerOrder = inputs.brokerageCapPerOrder
        )
        val buyBrokerageRounded = buyBrokerageExact.roundScale2()
        val sellBrokerageRounded = sellBrokerageExact.roundScale2()
        val totalBrokerageExact = buyBrokerageExact.add(sellBrokerageExact, MC)
        val totalBrokerageRounded = buyBrokerageRounded.add(sellBrokerageRounded, MC).roundScale2()

        // STT: Delivery applies to Buy + Sell turnover; Intraday applies to Sell turnover only
        val sttBaseExact = when (inputs.tradingMode) {
            EquityTradingMode.EQUITY_DELIVERY -> totalTurnoverExact
            EquityTradingMode.EQUITY_INTRADAY -> inputs.sellTurnover
        }
        val sttRounded = sttBaseExact
            .multiply(inputs.sttRatePercent, MC)
            .divide(HUNDRED, MC)
            .roundScale2()

        // Exchange transaction charges: applies to total turnover (Buy + Sell)
        val exchangeRounded = totalTurnoverExact
            .multiply(inputs.exchangeTransactionChargeRatePercent, MC)
            .divide(HUNDRED, MC)
            .roundScale2()

        // Optional SEBI turnover fee: applies to total turnover
        val sebiRounded = totalTurnoverExact
            .multiply(inputs.sebiTurnoverFeeRatePercent, MC)
            .divide(HUNDRED, MC)
            .roundScale2()

        // Stamp duty: applies to Buy turnover only (Indian Stamp Act, 2019)
        val stampDutyRounded = inputs.buyTurnover
            .multiply(inputs.stampDutyRatePercent, MC)
            .divide(HUNDRED, MC)
            .roundScale2()

        // DP charges: ONLY applicable for Equity Delivery when Sell turnover > 0
        val dpChargesRounded = if (inputs.tradingMode == EquityTradingMode.EQUITY_DELIVERY &&
            inputs.sellTurnover > BigDecimal.ZERO
        ) {
            inputs.dpCharge.roundScale2()
        } else {
            BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        }

        // GST taxable base: Brokerage + Exchange Txn Charges + SEBI Fee (+ DP Charge only if flagged pre-GST)
        val gstBaseExact = totalBrokerageRounded
            .add(exchangeRounded, MC)
            .add(sebiRounded, MC)
            .let { base -> if (inputs.includeDpChargeInGstBase) base.add(dpChargesRounded, MC) else base }

        val gstRounded = gstBaseExact
            .multiply(inputs.gstRatePercent, MC)
            .divide(HUNDRED, MC)
            .roundScale2()

        val totalChargesRounded = totalBrokerageRounded
            .add(sttRounded, MC)
            .add(exchangeRounded, MC)
            .add(sebiRounded, MC)
            .add(stampDutyRounded, MC)
            .add(dpChargesRounded, MC)
            .add(gstRounded, MC)
            .roundScale2()

        val effectivePct = if (totalTurnoverExact > BigDecimal.ZERO) {
            totalChargesRounded.divide(totalTurnoverExact, MC).multiply(HUNDRED, MC).roundScale2()
        } else {
            BigDecimal.ZERO.roundScale2()
        }

        // Points / % move on buy turnover needed to recover total transaction charges
        val breakEvenMovePct = when {
            inputs.buyTurnover > BigDecimal.ZERO ->
                totalChargesRounded.divide(inputs.buyTurnover, MC).multiply(HUNDRED, MC).roundScale2()
            totalTurnoverExact > BigDecimal.ZERO ->
                totalChargesRounded.divide(totalTurnoverExact, MC).multiply(HUNDRED, MC).roundScale2()
            else -> BigDecimal.ZERO.roundScale2()
        }

        return StockBrokerageResult(
            tradingMode = inputs.tradingMode,
            buyTurnover = inputs.buyTurnover.roundScale2(),
            sellTurnover = inputs.sellTurnover.roundScale2(),
            totalTurnover = totalTurnoverExact.roundScale2(),
            buyBrokerage = buyBrokerageRounded,
            sellBrokerage = sellBrokerageRounded,
            brokerage = totalBrokerageRounded,
            stt = sttRounded,
            exchangeTransactionCharges = exchangeRounded,
            sebiTurnoverFee = sebiRounded,
            stampDuty = stampDutyRounded,
            dpCharges = dpChargesRounded,
            gstTaxableBase = gstBaseExact.roundScale2(),
            gst = gstRounded,
            totalEstimatedTransactionCharges = totalChargesRounded,
            effectiveChargePercentOfTurnover = effectivePct,
            breakEvenPointsPercent = breakEvenMovePct
        )
    }

    private fun computeLegBrokerage(
        legTurnover: BigDecimal,
        orderCount: Int,
        brokeragePercent: BigDecimal,
        capPerOrder: BigDecimal?
    ): BigDecimal {
        if (legTurnover <= BigDecimal.ZERO || orderCount <= 0) return BigDecimal.ZERO
        val rawPercentFee = legTurnover.multiply(brokeragePercent, MC).divide(HUNDRED, MC)
        if (capPerOrder == null) return rawPercentFee
        val maxCappedFee = capPerOrder.multiply(BigDecimal.valueOf(orderCount.toLong()), MC)
        return rawPercentFee.min(maxCappedFee)
    }

    private fun BigDecimal.roundScale2(): BigDecimal = this.setScale(2, RoundingMode.HALF_UP)
}
