package com.example

import com.example.domain.calculator.*
import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal

class StockTradingCalculatorsTest {
    @Test fun profitLoss_includesBothSideCharges() {
        val r = StockProfitLossCalculator.calculate(
            StockProfitLossInput(BigDecimal("100"), BigDecimal("120"), 10, BigDecimal("5"), BigDecimal("5"))
        )
        assertEquals(BigDecimal("200.00"), r.grossProfitLoss)
        assertEquals(BigDecimal("190.00"), r.netProfitLoss)
        assertEquals(BigDecimal("10.00"), r.breakEvenSellPrice)
        assertTrue(r.isProfit)
    }

    @Test fun profitLoss_reportsLossAndNegativeReturn() {
        val r = StockProfitLossCalculator.calculate(
            StockProfitLossInput(BigDecimal("100"), BigDecimal("90"), 2)
        )
        assertEquals(BigDecimal("-20.00"), r.netProfitLoss)
        assertFalse(r.isProfit)
    }

    @Test(expected = IllegalArgumentException::class)
    fun profitLoss_rejectsZeroQuantity() {
        StockProfitLossCalculator.calculate(StockProfitLossInput(BigDecimal("10"), BigDecimal("11"), 0))
    }

    @Test fun brokerage_appliesPerOrderCapAndDeliveryDp() {
        val r = StockBrokerageCalculator.calculate(
            StockBrokerageInput(
                buyTurnover = BigDecimal("100000"), sellTurnover = BigDecimal("100000"),
                tradeType = StockTradeType.DELIVERY, brokerageRatePercent = BigDecimal("0.5"),
                brokerageCapPerOrder = BigDecimal("20"), sttRatePercent = BigDecimal("0.1"),
                exchangeRatePercent = BigDecimal("0.003"), gstRatePercent = BigDecimal("18"),
                stampDutyRatePercent = BigDecimal("0.015"), dpCharge = BigDecimal("15")
            )
        )
        assertEquals(BigDecimal("40.00"), r.brokerage)
        assertEquals(BigDecimal("200.00"), r.stt)
        assertEquals(BigDecimal("15.00"), r.dpCharges)
        assertTrue(r.totalCharges > BigDecimal.ZERO)
    }

    @Test fun brokerage_omitsDpForIntraday() {
        val r = StockBrokerageCalculator.calculate(
            StockBrokerageInput(
                BigDecimal("10000"), BigDecimal("11000"), StockTradeType.INTRADAY,
                BigDecimal("0"), BigDecimal("20"), BigDecimal("0.025"),
                BigDecimal("0.003"), BigDecimal("18"), BigDecimal("0.003"), BigDecimal("15")
            )
        )
        assertEquals(BigDecimal("0.00"), r.dpCharges)
    }

    @Test(expected = IllegalArgumentException::class)
    fun brokerage_rejectsNegativeRate() {
        StockBrokerageCalculator.calculate(
            StockBrokerageInput(
                BigDecimal("100"), BigDecimal("100"), StockTradeType.DELIVERY,
                BigDecimal("-1"), BigDecimal("20"), BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal("18"), BigDecimal.ZERO
            )
        )
    }

    @Test fun dividend_yieldAndYieldOnCostAreDistinct() {
        val r = DividendIncomeCalculator.calculate(
            DividendIncomeInput(100, BigDecimal("5"), BigDecimal("80"), BigDecimal("100"), 2)
        )
        assertEquals(BigDecimal("1000.00"), r.annualDividendIncome)
        assertEquals(BigDecimal("10.00"), r.dividendYieldPercent)
        assertEquals(BigDecimal("12.50"), r.yieldOnCostPercent)
        assertEquals(BigDecimal("83.33"), r.annualIncomePerMonth)
    }

    @Test(expected = IllegalArgumentException::class)
    fun dividend_rejectsZeroShares() {
        DividendIncomeCalculator.calculate(
            DividendIncomeInput(0, BigDecimal("5"), BigDecimal("80"), BigDecimal("100"))
        )
    }
}
