package com.example.domain.calculator

import java.math.BigDecimal
import java.math.RoundingMode

enum class StockTradeType { DELIVERY, INTRADAY }

data class StockBrokerageInput(
    val buyTurnover: BigDecimal,
    val sellTurnover: BigDecimal,
    val tradeType: StockTradeType,
    val brokerageRatePercent: BigDecimal,
    val brokerageCapPerOrder: BigDecimal,
    val sttRatePercent: BigDecimal,
    val exchangeRatePercent: BigDecimal,
    val gstRatePercent: BigDecimal,
    val stampDutyRatePercent: BigDecimal,
    val dpCharge: BigDecimal = BigDecimal.ZERO,
    val buyOrderCount: Int = 1,
    val sellOrderCount: Int = 1,
    val ruleVersionLabel: String = "User-configured estimate"
)

data class StockBrokerageResult(
    val brokerage: BigDecimal,
    val stt: BigDecimal,
    val exchangeCharges: BigDecimal,
    val gst: BigDecimal,
    val stampDuty: BigDecimal,
    val dpCharges: BigDecimal,
    val totalCharges: BigDecimal,
    val totalTurnover: BigDecimal,
    val ruleVersionLabel: String
)

object StockBrokerageCalculator {
    private val HUNDRED = BigDecimal("100")
    private fun pct(base: BigDecimal, rate: BigDecimal) =
        base.multiply(rate).divide(HUNDRED, 8, RoundingMode.HALF_UP)

    fun calculate(input: StockBrokerageInput): StockBrokerageResult {
        require(input.buyTurnover >= BigDecimal.ZERO && input.sellTurnover >= BigDecimal.ZERO) { "Turnover cannot be negative" }
        require(input.buyTurnover.add(input.sellTurnover) > BigDecimal.ZERO) { "Enter a buy or sell turnover" }
        require(input.buyOrderCount > 0 && input.sellOrderCount > 0) { "Order counts must be positive" }
        val rates = listOf(input.brokerageRatePercent, input.brokerageCapPerOrder, input.sttRatePercent,
            input.exchangeRatePercent, input.gstRatePercent, input.stampDutyRatePercent, input.dpCharge)
        require(rates.all { it >= BigDecimal.ZERO }) { "Rates and charges cannot be negative" }
        val buyBrokerage = pct(input.buyTurnover, input.brokerageRatePercent)
            .min(input.brokerageCapPerOrder.multiply(BigDecimal(input.buyOrderCount)))
        val sellBrokerage = pct(input.sellTurnover, input.brokerageRatePercent)
            .min(input.brokerageCapPerOrder.multiply(BigDecimal(input.sellOrderCount)))
        val brokerage = buyBrokerage.add(sellBrokerage)
        val totalTurnover = input.buyTurnover.add(input.sellTurnover)
        val sttBase = if (input.tradeType == StockTradeType.DELIVERY) totalTurnover
            else input.sellTurnover
        val stt = pct(sttBase, input.sttRatePercent)
        val exchange = pct(totalTurnover, input.exchangeRatePercent)
        val stamp = pct(input.buyTurnover, input.stampDutyRatePercent)
        val dp = if (input.tradeType == StockTradeType.DELIVERY && input.sellTurnover > BigDecimal.ZERO)
            input.dpCharge else BigDecimal.ZERO
        val gst = pct(brokerage.add(exchange), input.gstRatePercent)
        val total = brokerage.add(stt).add(exchange).add(stamp).add(dp).add(gst)
        fun money(v: BigDecimal) = v.setScale(2, RoundingMode.HALF_UP)
        return StockBrokerageResult(money(brokerage), money(stt), money(exchange), money(gst),
            money(stamp), money(dp), money(total), money(totalTurnover), input.ruleVersionLabel)
    }
}
