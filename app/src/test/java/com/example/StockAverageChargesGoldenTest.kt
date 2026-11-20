package com.example

import com.example.utils.StockAverageCalculator
import com.example.utils.StockBrokerageMode
import com.example.utils.StockChargeBreakdown
import com.example.utils.StockChargeConfig
import com.example.utils.StockTradeSegment
import com.example.utils.StockTradeSide
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Golden tests for Stock Average statutory & configurable Indian cash-equity charges.
 * Prints full itemized charge breakdowns to stdout for release audit verification.
 */
class StockAverageChargesGoldenTest {

    private fun printGolden(label: String, b: StockChargeBreakdown) {
        println(
            "GOLDEN[$label] segment=${b.segment} side=${b.side} turnover=%.2f | brokerage=%.4f | stt=%.4f | stampDuty=%.4f | sebiFee=%.4f | exchangeCharge=%.4f | dpCharge=%.4f | gstTaxableBase=%.4f | gst18=%.4f | total=%.4f"
                .format(
                    b.turnover,
                    b.brokerage,
                    b.stt,
                    b.stampDuty,
                    b.sebiFee,
                    b.exchangeCharge,
                    b.dpCharge,
                    b.gstTaxableBase,
                    b.gst,
                    b.totalCharges
                )
        )
    }

    @Test
    fun `golden delivery buy 100 shares at 1000 with editable zero brokerage and NSE default exchange charge`() {
        val config = StockChargeConfig(
            segment = StockTradeSegment.DELIVERY,
            brokerageMode = StockBrokerageMode.FLAT_PER_ORDER,
            brokerageFlatPerOrder = 0.0,
            exchangeChargePercent = 0.00297,
            dpChargePerSellScrip = 15.93
        )
        val b = StockAverageCalculator.calculateTransactionCharges(
            pricePerShare = 1000.0,
            quantity = 100,
            side = StockTradeSide.BUY,
            config = config
        )
        printGolden("DELIVERY_BUY_ZERO_BROKERAGE", b)

        // Turnover = 1,00,000.00
        assertEquals(100_000.0, b.turnover, 1e-6)
        // Brokerage = 0.00
        assertEquals(0.0, b.brokerage, 1e-6)
        // STT = 0.1% of 1,00,000 = 100.00
        assertEquals(100.0, b.stt, 1e-6)
        // Stamp duty = 0.015% of 1,00,000 = 15.00
        assertEquals(15.0, b.stampDuty, 1e-6)
        // SEBI fee = ₹10 / crore = 0.10
        assertEquals(0.10, b.sebiFee, 1e-6)
        // Exchange charge = 0.00297% of 1,00,000 = 2.97
        assertEquals(2.97, b.exchangeCharge, 1e-6)
        // DP charge = 0 on BUY
        assertEquals(0.0, b.dpCharge, 1e-6)
        // GST base = brokerage (0) + exchange (2.97) + SEBI (0.10) = 3.07 (excludes STT & stamp duty)
        assertEquals(3.07, b.gstTaxableBase, 1e-6)
        // 18% GST = 3.07 * 0.18 = 0.5526
        assertEquals(0.5526, b.gst, 1e-6)
        // Total = 0 + 100 + 15 + 0.10 + 2.97 + 0 + 0.5526 = 118.6226
        assertEquals(118.6226, b.totalCharges, 1e-6)
    }

    @Test
    fun `golden delivery sell 100 shares at 1000 includes 0_1 pct STT zero stamp duty and DP charge per sell scrip`() {
        val config = StockChargeConfig(
            segment = StockTradeSegment.DELIVERY,
            brokerageMode = StockBrokerageMode.FLAT_PER_ORDER,
            brokerageFlatPerOrder = 20.0,
            exchangeChargePercent = 0.00297,
            dpChargePerSellScrip = 15.93
        )
        val b = StockAverageCalculator.calculateTransactionCharges(
            pricePerShare = 1000.0,
            quantity = 100,
            side = StockTradeSide.SELL,
            config = config,
            sellScripCount = 2
        )
        printGolden("DELIVERY_SELL_2_SCRIPS", b)

        assertEquals(100_000.0, b.turnover, 1e-6)
        assertEquals(20.0, b.brokerage, 1e-6)
        // STT = 0.1% on delivery sell = 100.00
        assertEquals(100.0, b.stt, 1e-6)
        // Stamp duty = 0 on sell
        assertEquals(0.0, b.stampDuty, 1e-6)
        assertEquals(0.10, b.sebiFee, 1e-6)
        assertEquals(2.97, b.exchangeCharge, 1e-6)
        // DP charge = 15.93 * 2 sell scrips = 31.86
        assertEquals(31.86, b.dpCharge, 1e-6)
        // GST base = brokerage (20.0) + exchange (2.97) + SEBI (0.10) = 23.07 (NOT STT, NOT DP)
        assertEquals(23.07, b.gstTaxableBase, 1e-6)
        // 18% GST = 23.07 * 0.18 = 4.1526
        assertEquals(4.1526, b.gst, 1e-6)
        // Total = 20 + 100 + 0 + 0.10 + 2.97 + 31.86 + 4.1526 = 159.0826
        assertEquals(159.0826, b.totalCharges, 1e-6)
    }

    @Test
    fun `golden intraday buy 500 shares at 200 has zero STT 0_003 pct stamp duty and zero DP charge`() {
        val config = StockChargeConfig(
            segment = StockTradeSegment.INTRADAY,
            brokerageMode = StockBrokerageMode.PERCENT_CAPPED_AT_FLAT,
            brokerageFlatPerOrder = 20.0,
            brokeragePercent = 0.03,
            exchangeChargePercent = 0.00297,
            dpChargePerSellScrip = 15.93
        )
        val b = StockAverageCalculator.calculateTransactionCharges(
            pricePerShare = 200.0,
            quantity = 500,
            side = StockTradeSide.BUY,
            config = config
        )
        printGolden("INTRADAY_BUY", b)

        // Turnover = 1,00,000
        assertEquals(100_000.0, b.turnover, 1e-6)
        // Brokerage = min(20, 1,00,000 * 0.03% = 30) = 20.0
        assertEquals(20.0, b.brokerage, 1e-6)
        // STT = 0 on intraday buy
        assertEquals(0.0, b.stt, 1e-6)
        // Stamp duty = 0.003% on intraday buy = 3.00
        assertEquals(3.0, b.stampDuty, 1e-6)
        assertEquals(0.10, b.sebiFee, 1e-6)
        assertEquals(2.97, b.exchangeCharge, 1e-6)
        assertEquals(0.0, b.dpCharge, 1e-6)
        assertEquals(23.07, b.gstTaxableBase, 1e-6)
        assertEquals(4.1526, b.gst, 1e-6)
        // Total = 20 + 0 + 3 + 0.10 + 2.97 + 0 + 4.1526 = 30.2226
        assertEquals(30.2226, b.totalCharges, 1e-6)
    }

    @Test
    fun `golden intraday sell 500 shares at 200 has 0_025 pct STT zero stamp duty zero DP and custom exchange charge`() {
        val config = StockChargeConfig(
            segment = StockTradeSegment.INTRADAY,
            brokerageMode = StockBrokerageMode.PERCENT_OF_TURNOVER,
            brokeragePercent = 0.01,
            exchangeChargePercent = 0.00375, // Custom BSE cash rate
            dpChargePerSellScrip = 15.93
        )
        val b = StockAverageCalculator.calculateTransactionCharges(
            pricePerShare = 200.0,
            quantity = 500,
            side = StockTradeSide.SELL,
            config = config
        )
        printGolden("INTRADAY_SELL_CUSTOM_EXCHANGE", b)

        // Turnover = 1,00,000
        assertEquals(100_000.0, b.turnover, 1e-6)
        // Editable brokerage = 0.01% of 1,00,000 = 10.00
        assertEquals(10.0, b.brokerage, 1e-6)
        // STT = 0.025% on intraday sell = 25.00
        assertEquals(25.0, b.stt, 1e-6)
        // Stamp duty = 0 on sell
        assertEquals(0.0, b.stampDuty, 1e-6)
        // SEBI fee = ₹10 / crore = 0.10
        assertEquals(0.10, b.sebiFee, 1e-6)
        // Custom exchange charge = 0.00375% of 1,00,000 = 3.75
        assertEquals(3.75, b.exchangeCharge, 1e-6)
        // DP charge = 0 on intraday sell
        assertEquals(0.0, b.dpCharge, 1e-6)
        // GST base = 10.0 + 3.75 + 0.10 = 13.85 (excludes STT 25.00)
        assertEquals(13.85, b.gstTaxableBase, 1e-6)
        // 18% GST = 13.85 * 0.18 = 2.493
        assertEquals(2.493, b.gst, 1e-6)
        // Total = 10 + 25 + 0 + 0.10 + 3.75 + 0 + 2.493 = 41.343
        assertEquals(41.343, b.totalCharges, 1e-6)
    }

    @Test
    fun `golden gst strictly excludes STT and stamp duty on high-turnover 1 crore delivery buy`() {
        val config = StockChargeConfig(
            segment = StockTradeSegment.DELIVERY,
            brokerageMode = StockBrokerageMode.FLAT_PER_ORDER,
            brokerageFlatPerOrder = 20.0,
            exchangeChargePercent = 0.00297,
            dpChargePerSellScrip = 15.93
        )
        val b = StockAverageCalculator.calculateTransactionCharges(
            pricePerShare = 1000.0,
            quantity = 10_000, // Turnover = ₹1,00,00,000 (1 Crore)
            side = StockTradeSide.BUY,
            config = config
        )
        printGolden("ONE_CRORE_DELIVERY_BUY", b)

        assertEquals(10_000_000.0, b.turnover, 1e-6)
        assertEquals(20.0, b.brokerage, 1e-6)
        assertEquals(10_000.0, b.stt, 1e-6)       // 0.1%
        assertEquals(1_500.0, b.stampDuty, 1e-6)  // 0.015%
        assertEquals(10.0, b.sebiFee, 1e-6)       // ₹10 per crore
        assertEquals(297.0, b.exchangeCharge, 1e-6) // 0.00297%
        assertEquals(0.0, b.dpCharge, 1e-6)
        // GST taxable base MUST be 20 + 297 + 10 = 327.00 (NOT 327 + 10000 + 1500)
        assertEquals(327.0, b.gstTaxableBase, 1e-6)
        assertEquals(58.86, b.gst, 1e-6)          // 327 * 0.18
        // Total = 20 + 10000 + 1500 + 10 + 297 + 0 + 58.86 = 11885.86
        assertEquals(11_885.86, b.totalCharges, 1e-6)
    }
}
