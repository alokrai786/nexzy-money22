package com.example

import com.example.domain.calculator.*
import com.example.model.CalculatorCategory
import com.example.model.CalculatorType
import com.example.ui.screens.HomeCalculatorGroups
import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal

class StockTradingCalculatorsTest {

    // =========================================================================
    // REGISTRY VERIFICATION (TARGET: 45 CALCULATORS)
    // =========================================================================

    @Test
    fun registry_containsExactly45DistinctCalculatorsAnd32ActiveGrid() {
        val entries = CalculatorType.entries
        assertEquals(45, entries.size)
        assertEquals(45, entries.map { it.id }.toSet().size)

        assertEquals(1, entries.count { it == CalculatorType.STOCK_AVERAGE })
        assertEquals(1, entries.count { it == CalculatorType.BONUS })
        assertEquals(1, entries.count { it == CalculatorType.STOCK_PROFIT_LOSS })
        assertEquals(1, entries.count { it == CalculatorType.STOCK_BROKERAGE })
        assertEquals(1, entries.count { it == CalculatorType.DIVIDEND_INCOME })

        assertEquals(CalculatorCategory.INVESTING, CalculatorType.STOCK_PROFIT_LOSS.category)
        assertEquals(CalculatorCategory.INVESTING, CalculatorType.STOCK_BROKERAGE.category)
        assertEquals(CalculatorCategory.INVESTING, CalculatorType.DIVIDEND_INCOME.category)
        assertTrue(CalculatorType.STOCK_PROFIT_LOSS.isGridCalculator)
        assertTrue(CalculatorType.STOCK_BROKERAGE.isGridCalculator)
        assertTrue(CalculatorType.DIVIDEND_INCOME.isGridCalculator)

        assertEquals(32, CalculatorType.activeGridCalculators.size)
    }

    @Test
    fun homeGroups_coverAll45CalculatorsWithoutDuplicatesAndPreserveOriginalCategories() {
        val grouped = HomeCalculatorGroups.allHomeGroupedCalculators
        assertEquals(45, grouped.size)
        assertEquals(45, grouped.toSet().size)
        assertEquals(CalculatorType.entries.toSet(), grouped.toSet())

        // Stock and Gold appear visually together on Home while original categories remain unchanged
        assertTrue(HomeCalculatorGroups.investingStocksAndGold.contains(CalculatorType.STOCK_PROFIT_LOSS))
        assertTrue(HomeCalculatorGroups.investingStocksAndGold.contains(CalculatorType.GOLD_JEWELLERY))
        assertTrue(HomeCalculatorGroups.investingStocksAndGold.contains(CalculatorType.GOLD_LOAN))
        assertEquals(CalculatorCategory.GOLD, CalculatorType.GOLD_JEWELLERY.category)
        assertEquals(CalculatorCategory.GOLD, CalculatorType.GOLD_LOAN.category)
        assertEquals(CalculatorCategory.INVESTING, CalculatorType.STOCK_PROFIT_LOSS.category)

        // FIRE_ENGINE & DEBT_AVALANCHE_SNOWBALL remain accessible in their original categories & flags
        assertFalse(CalculatorType.FIRE_ENGINE.isGridCalculator)
        assertEquals(CalculatorCategory.CAREER_GOALS, CalculatorType.FIRE_ENGINE.category)
        assertTrue(HomeCalculatorGroups.fireAndIndependence.contains(CalculatorType.FIRE_ENGINE))
        assertEquals(CalculatorCategory.LOANS_TAX, CalculatorType.DEBT_AVALANCHE_SNOWBALL.category)
        assertTrue(HomeCalculatorGroups.loansAndTaxes.contains(CalculatorType.DEBT_AVALANCHE_SNOWBALL))
    }

    // =========================================================================
    // CALCULATOR #43: STOCK PROFIT / LOSS TESTS
    // =========================================================================

    @Test
    fun stockPnl_profitableTransaction_exactBigDecimalMetricsAndBreakEven() {
        val result = StockProfitLossCalculator.calculate(
            StockProfitLossInputs(
                buyPricePerShare = BigDecimal("500"),
                sellOrCurrentPricePerShare = BigDecimal("620"),
                quantity = 100L,
                buySideCharges = BigDecimal("50"),
                sellSideCharges = BigDecimal("80"),
                mode = StockProfitLossMode.REALIZED
            )
        )

        // Purchase = 50,000; Buy charges = 50; Acquisition cost = 50,050
        assertEquals(0, BigDecimal("50000.00").compareTo(result.totalPurchaseValue))
        assertEquals(0, BigDecimal("50.00").compareTo(result.totalBuyCharges))
        assertEquals(0, BigDecimal("50050.00").compareTo(result.totalAcquisitionCost))
        // Gross P&L = (620 - 500) * 100 = 12,000
        assertEquals(0, BigDecimal("12000.00").compareTo(result.grossProfitLoss))
        // Net proceeds = 62,000 - 80 = 61,920; Net P&L = 61,920 - 50,050 = 11,870
        assertEquals(0, BigDecimal("61920.00").compareTo(result.totalSellingProceedsAfterCharges))
        assertEquals(0, BigDecimal("11870.00").compareTo(result.netProfitLoss))
        // Net Return (%) = 11,870 / 50,050 * 100 = 23.71628... -> 23.72%
        assertEquals(0, BigDecimal("23.72").compareTo(result.netReturnPercent))
        // Break-even = (50,050 + 80) / 100 = 501.30
        assertEquals(0, BigDecimal("501.30").compareTo(result.breakEvenSellingPrice))
        assertEquals(StockProfitLossStatus.PROFIT, result.status)
        assertEquals("Realized Net Profit", result.statusLabel)
    }

    @Test
    fun stockPnl_lossMakingTransaction_andBreakEvenIncludesBothBuyAndSellCharges() {
        val result = StockProfitLossCalculator.calculate(
            StockProfitLossInputs(
                buyPricePerShare = BigDecimal("250.50"),
                sellOrCurrentPricePerShare = BigDecimal("210.00"),
                quantity = 40L,
                buySideCharges = BigDecimal("35.00"),
                sellSideCharges = BigDecimal("45.00"),
                mode = StockProfitLossMode.REALIZED
            )
        )

        // Purchase = 10,020.00; Acquisition = 10,055.00
        // Proceeds after charges = 8,400 - 45 = 8,355.00
        // Gross P&L = (210 - 250.50) * 40 = -1,620.00
        // Net P&L = 8,355 - 10,055 = -1,700.00
        // Return = -1,700 / 10,055 * 100 = -16.9070... -> -16.91%
        // Break-even = (10,055 + 45) / 40 = 10,100 / 40 = 252.50
        assertEquals(0, BigDecimal("-1620.00").compareTo(result.grossProfitLoss))
        assertEquals(0, BigDecimal("-1700.00").compareTo(result.netProfitLoss))
        assertEquals(0, BigDecimal("-16.91").compareTo(result.netReturnPercent))
        assertEquals(0, BigDecimal("252.50").compareTo(result.breakEvenSellingPrice))
        assertEquals(StockProfitLossStatus.LOSS, result.status)
        assertTrue(result.isLoss)
    }

    @Test
    fun stockPnl_realizedVsUnrealizedModes_distinguishLabels() {
        val base = StockProfitLossInputs(
            buyPricePerShare = BigDecimal("100"),
            sellOrCurrentPricePerShare = BigDecimal("125"),
            quantity = 10L,
            buySideCharges = BigDecimal("10"),
            sellSideCharges = BigDecimal("10")
        )
        val realized = StockProfitLossCalculator.calculate(base.copy(mode = StockProfitLossMode.REALIZED))
        val unrealized = StockProfitLossCalculator.calculate(base.copy(mode = StockProfitLossMode.UNREALIZED))

        assertEquals("Realized Net Profit", realized.statusLabel)
        assertEquals("Unrealized Paper Gain", unrealized.statusLabel)

        val realizedLoss = StockProfitLossCalculator.calculate(
            base.copy(sellOrCurrentPricePerShare = BigDecimal("90"), mode = StockProfitLossMode.REALIZED)
        )
        val unrealizedLoss = StockProfitLossCalculator.calculate(
            base.copy(sellOrCurrentPricePerShare = BigDecimal("90"), mode = StockProfitLossMode.UNREALIZED)
        )
        assertEquals("Realized Net Loss", realizedLoss.statusLabel)
        assertEquals("Unrealized Paper Loss", unrealizedLoss.statusLabel)
    }

    @Test
    fun stockPnl_largeTransactionValues_preservesExactBigDecimalPrecision() {
        // 1,000,000 shares @ 2,500.75 -> Purchase = 2,500,750,000.00
        // Sell @ 2,610.25 -> Gross Sell = 2,610,250,000.00
        val result = StockProfitLossCalculator.calculate(
            StockProfitLossInputs(
                buyPricePerShare = BigDecimal("2500.75"),
                sellOrCurrentPricePerShare = BigDecimal("2610.25"),
                quantity = 1_000_000L,
                buySideCharges = BigDecimal("125000.50"),
                sellSideCharges = BigDecimal("250000.75"),
                mode = StockProfitLossMode.REALIZED
            )
        )

        assertEquals(0, BigDecimal("2500750000.00").compareTo(result.totalPurchaseValue))
        assertEquals(0, BigDecimal("2500875000.50").compareTo(result.totalAcquisitionCost))
        assertEquals(0, BigDecimal("109500000.00").compareTo(result.grossProfitLoss))
        assertEquals(0, BigDecimal("109124998.75").compareTo(result.netProfitLoss))
        // Break-even = (2,500,875,000.50 + 250,000.75) / 1,000,000 = 2501.12500125 -> 2501.13
        assertEquals(0, BigDecimal("2501.13").compareTo(result.breakEvenSellingPrice))
    }

    @Test
    fun stockPnl_invalidInputs_rejectsZeroQuantityNegativeChargesAndNegativePrices() {
        val zeroQty = StockProfitLossCalculator.calculateValidated(
            StockProfitLossInputs(quantity = 0L)
        )
        assertTrue(zeroQty is StockProfitLossValidationResult.Invalid)

        val negQty = StockProfitLossCalculator.calculateValidated(
            StockProfitLossInputs(quantity = -10L)
        )
        assertTrue(negQty is StockProfitLossValidationResult.Invalid)

        val negBuyCharge = StockProfitLossCalculator.calculateValidated(
            StockProfitLossInputs(buySideCharges = BigDecimal("-1"))
        )
        assertTrue(negBuyCharge is StockProfitLossValidationResult.Invalid)

        val negSellCharge = StockProfitLossCalculator.calculateValidated(
            StockProfitLossInputs(sellSideCharges = BigDecimal("-0.01"))
        )
        assertTrue(negSellCharge is StockProfitLossValidationResult.Invalid)

        val negBuyPrice = StockProfitLossCalculator.calculateValidated(
            StockProfitLossInputs(buyPricePerShare = BigDecimal("-100"))
        )
        assertTrue(negBuyPrice is StockProfitLossValidationResult.Invalid)

        val negSellPrice = StockProfitLossCalculator.calculateValidated(
            StockProfitLossInputs(sellOrCurrentPricePerShare = BigDecimal("-1"))
        )
        assertTrue(negSellPrice is StockProfitLossValidationResult.Invalid)
    }

    // =========================================================================
    // CALCULATOR #44: STOCK BROKERAGE & CHARGES TESTS
    // =========================================================================

    @Test
    fun brokerage_deliveryTransaction_appliesSttOnBothLegsStampOnBuyAndDpOnSell() {
        // Buy = 50,000 (1 order), Sell = 55,000 (1 order), Total = 105,000
        // Brokerage: 0.05% capped at ₹20/order -> Buy = min(25, 20) = 20.00; Sell = min(27.5, 20) = 20.00 => 40.00
        // STT (Delivery 0.1% on Buy+Sell): 105,000 * 0.1% = 105.00
        // Exchange Txn (0.00297% on Total): 105,000 * 0.0000297 = 3.1185 -> 3.12
        // Stamp Duty (0.015% on Buy): 50,000 * 0.00015 = 7.50
        // DP Charge (Delivery & Sell > 0): 15.93
        // GST (18% on Brokerage 40.00 + Exchange 3.12 = 43.12): 43.12 * 0.18 = 7.7616 -> 7.76
        // Total Charges = 40.00 + 105.00 + 3.12 + 7.50 + 15.93 + 7.76 = 179.31
        val result = StockBrokerageCalculator.calculate(
            StockBrokerageInputs(
                tradingMode = EquityTradingMode.EQUITY_DELIVERY,
                buyTurnover = BigDecimal("50000"),
                sellTurnover = BigDecimal("55000"),
                brokeragePercent = BigDecimal("0.05"),
                brokerageCapPerOrder = BigDecimal("20"),
                buyOrderCount = 1,
                sellOrderCount = 1,
                sttRatePercent = BigDecimal("0.1"),
                exchangeTransactionChargeRatePercent = BigDecimal("0.00297"),
                sebiTurnoverFeeRatePercent = BigDecimal.ZERO,
                gstRatePercent = BigDecimal("18"),
                stampDutyRatePercent = BigDecimal("0.015"),
                dpCharge = BigDecimal("15.93")
            )
        )

        assertEquals(0, BigDecimal("105000.00").compareTo(result.totalTurnover))
        assertEquals(0, BigDecimal("40.00").compareTo(result.brokerage))
        assertEquals(0, BigDecimal("105.00").compareTo(result.stt))
        assertEquals(0, BigDecimal("3.12").compareTo(result.exchangeTransactionCharges))
        assertEquals(0, BigDecimal("7.50").compareTo(result.stampDuty))
        assertEquals(0, BigDecimal("15.93").compareTo(result.dpCharges))
        assertEquals(0, BigDecimal("43.12").compareTo(result.gstTaxableBase))
        assertEquals(0, BigDecimal("7.76").compareTo(result.gst))
        assertEquals(0, BigDecimal("179.31").compareTo(result.totalEstimatedTransactionCharges))
    }

    @Test
    fun brokerage_intradayTransaction_appliesSttOnSellOnlyAndExcludesDpCharges() {
        // Buy = 200,000 (1 order), Sell = 202,000 (1 order), Total = 402,000
        // Brokerage: 0.03% capped at ₹20/order -> Buy = min(60, 20) = 20; Sell = min(60.6, 20) = 20 => 40.00
        // STT (Intraday 0.025% on Sell ONLY): 202,000 * 0.00025 = 50.50
        // Exchange (0.00297% on Total 402,000): 11.9394 -> 11.94
        // Stamp Duty (0.003% on Buy 200,000): 6.00
        // DP Charge: 0.00 (MUST be excluded in Intraday even when dpCharge = 15.93!)
        // GST (18% on 40.00 + 11.94 = 51.94): 9.3492 -> 9.35
        // Total = 40.00 + 50.50 + 11.94 + 6.00 + 0.00 + 9.35 = 117.79
        val result = StockBrokerageCalculator.calculate(
            StockBrokerageInputs(
                tradingMode = EquityTradingMode.EQUITY_INTRADAY,
                buyTurnover = BigDecimal("200000"),
                sellTurnover = BigDecimal("202000"),
                brokeragePercent = BigDecimal("0.03"),
                brokerageCapPerOrder = BigDecimal("20"),
                buyOrderCount = 1,
                sellOrderCount = 1,
                sttRatePercent = BigDecimal("0.025"),
                exchangeTransactionChargeRatePercent = BigDecimal("0.00297"),
                gstRatePercent = BigDecimal("18"),
                stampDutyRatePercent = BigDecimal("0.003"),
                dpCharge = BigDecimal("15.93")
            )
        )

        assertEquals(0, BigDecimal("40.00").compareTo(result.brokerage))
        assertEquals(0, BigDecimal("50.50").compareTo(result.stt))
        assertEquals(0, BigDecimal("11.94").compareTo(result.exchangeTransactionCharges))
        assertEquals(0, BigDecimal("6.00").compareTo(result.stampDuty))
        assertEquals(0, BigDecimal.ZERO.compareTo(result.dpCharges))
        assertEquals(0, BigDecimal("9.35").compareTo(result.gst))
        assertEquals(0, BigDecimal("117.79").compareTo(result.totalEstimatedTransactionCharges))
    }

    @Test
    fun brokerage_percentageUncappedVsPerOrderCapAndMultipleOrders() {
        // Small turnover: 10,000 buy + 10,000 sell at 0.05% cap ₹20 -> 0.05% * 10k = ₹5 (below ₹20 cap)
        val belowCap = StockBrokerageCalculator.calculate(
            StockBrokerageInputs(
                tradingMode = EquityTradingMode.EQUITY_DELIVERY,
                buyTurnover = BigDecimal("10000"),
                sellTurnover = BigDecimal("10000"),
                brokeragePercent = BigDecimal("0.05"),
                brokerageCapPerOrder = BigDecimal("20"),
                buyOrderCount = 1,
                sellOrderCount = 1
            )
        )
        assertEquals(0, BigDecimal("5.00").compareTo(belowCap.buyBrokerage))
        assertEquals(0, BigDecimal("5.00").compareTo(belowCap.sellBrokerage))
        assertEquals(0, BigDecimal("10.00").compareTo(belowCap.brokerage))

        // Multiple orders hitting per-order cap:
        // Buy = 500,000 across 4 orders; 0.05% = 250 vs 4 * ₹20 cap = ₹80 -> Buy = ₹80
        // Sell = 300,000 across 3 orders; 0.05% = 150 vs 3 * ₹20 cap = ₹60 -> Sell = ₹60
        // Total Brokerage = ₹140.00
        val multiOrder = StockBrokerageCalculator.calculate(
            StockBrokerageInputs(
                tradingMode = EquityTradingMode.EQUITY_INTRADAY,
                buyTurnover = BigDecimal("500000"),
                sellTurnover = BigDecimal("300000"),
                brokeragePercent = BigDecimal("0.05"),
                brokerageCapPerOrder = BigDecimal("20"),
                buyOrderCount = 4,
                sellOrderCount = 3
            )
        )
        assertEquals(0, BigDecimal("80.00").compareTo(multiOrder.buyBrokerage))
        assertEquals(0, BigDecimal("60.00").compareTo(multiOrder.sellBrokerage))
        assertEquals(0, BigDecimal("140.00").compareTo(multiOrder.brokerage))

        // Uncapped brokerage (cap = null): 0.30% on 100,000 Buy = 300.00
        val uncapped = StockBrokerageCalculator.calculate(
            StockBrokerageInputs(
                tradingMode = EquityTradingMode.EQUITY_DELIVERY,
                buyTurnover = BigDecimal("100000"),
                sellTurnover = BigDecimal.ZERO,
                brokeragePercent = BigDecimal("0.30"),
                brokerageCapPerOrder = null,
                buyOrderCount = 1,
                sellOrderCount = 0
            )
        )
        assertEquals(0, BigDecimal("300.00").compareTo(uncapped.brokerage))
        // Delivery buy-only (sellTurnover == 0): DP charges MUST be 0!
        assertEquals(0, BigDecimal.ZERO.compareTo(uncapped.dpCharges))
    }

    @Test
    fun brokerage_gstBaseOptions_excludesOrIncludesDpChargeOnlyWhenConfigured() {
        val baseInputs = StockBrokerageInputs(
            tradingMode = EquityTradingMode.EQUITY_DELIVERY,
            buyTurnover = BigDecimal.ZERO,
            sellTurnover = BigDecimal("100000"),
            brokeragePercent = BigDecimal("0.05"),
            brokerageCapPerOrder = BigDecimal("20"),
            buyOrderCount = 0,
            sellOrderCount = 1,
            sttRatePercent = BigDecimal("0.1"),
            exchangeTransactionChargeRatePercent = BigDecimal("0.003"),
            sebiTurnoverFeeRatePercent = BigDecimal("0.001"),
            gstRatePercent = BigDecimal("18"),
            stampDutyRatePercent = BigDecimal("0.015"),
            dpCharge = BigDecimal("15.00"),
            includeDpChargeInGstBase = false
        )
        // Brokerage=20.00, Exch=3.00, SEBI=1.00 -> Base=24.00 -> GST=4.32
        val exclDp = StockBrokerageCalculator.calculate(baseInputs)
        assertEquals(0, BigDecimal("24.00").compareTo(exclDp.gstTaxableBase))
        assertEquals(0, BigDecimal("4.32").compareTo(exclDp.gst))

        // With DP included in GST base: Base = 24.00 + 15.00 = 39.00 -> GST = 7.02
        val inclDp = StockBrokerageCalculator.calculate(baseInputs.copy(includeDpChargeInGstBase = true))
        assertEquals(0, BigDecimal("39.00").compareTo(inclDp.gstTaxableBase))
        assertEquals(0, BigDecimal("7.02").compareTo(inclDp.gst))
    }

    @Test
    fun brokerage_invalidInputs_rejectsNegativeRatesAndZeroTurnover() {
        val zeroTurnover = StockBrokerageCalculator.calculateValidated(
            StockBrokerageInputs(buyTurnover = BigDecimal.ZERO, sellTurnover = BigDecimal.ZERO)
        )
        assertTrue(zeroTurnover is StockBrokerageValidationResult.Invalid)

        val negBrokerage = StockBrokerageCalculator.calculateValidated(
            StockBrokerageInputs(brokeragePercent = BigDecimal("-0.01"))
        )
        assertTrue(negBrokerage is StockBrokerageValidationResult.Invalid)

        val negStt = StockBrokerageCalculator.calculateValidated(
            StockBrokerageInputs(sttRatePercent = BigDecimal("-0.1"))
        )
        assertTrue(negStt is StockBrokerageValidationResult.Invalid)

        val negGst = StockBrokerageCalculator.calculateValidated(
            StockBrokerageInputs(gstRatePercent = BigDecimal("-18"))
        )
        assertTrue(negGst is StockBrokerageValidationResult.Invalid)

        val zeroOrdersPositiveTurnover = StockBrokerageCalculator.calculateValidated(
            StockBrokerageInputs(buyTurnover = BigDecimal("10000"), buyOrderCount = 0)
        )
        assertTrue(zeroOrdersPositiveTurnover is StockBrokerageValidationResult.Invalid)
    }

    // =========================================================================
    // CALCULATOR #45: DIVIDEND INCOME & YIELD TESTS
    // =========================================================================

    @Test
    fun dividend_annualMonthlyCurrentYieldAndYieldOnCost_exactCalculations() {
        val result = DividendIncomeCalculator.calculate(
            DividendIncomeInputs(
                sharesHeld = 200L,
                dividendPerSharePerPayment = BigDecimal("12.50"),
                paymentsPerYear = 2,
                originalPurchasePricePerShare = BigDecimal("400"),
                currentMarketPricePerShare = BigDecimal("500")
            )
        )

        // Income/payment = 200 * 12.50 = 2,500.00
        // Annual = 2,500 * 2 = 5,000.00
        // Monthly eq = 5,000 / 12 = 416.6666... -> 416.67
        // Current holding = 200 * 500 = 100,000.00 -> Current Yield = 5.00%
        // Original cost = 200 * 400 = 80,000.00 -> Yield on Cost = 6.25%
        assertEquals(0, BigDecimal("2500.00").compareTo(result.dividendIncomePerPayment))
        assertEquals(0, BigDecimal("5000.00").compareTo(result.annualDividendIncome))
        assertEquals(0, BigDecimal("416.67").compareTo(result.monthlyEquivalentDividendIncome))
        assertEquals(0, BigDecimal("100000.00").compareTo(result.currentHoldingValue))
        assertEquals(0, BigDecimal("80000.00").compareTo(result.originalInvestmentCost))
        assertEquals(0, BigDecimal("5.00").compareTo(result.currentDividendYieldPercent))
        assertEquals(0, BigDecimal("6.25").compareTo(result.yieldOnCostPercent))
        // Default 0% growth scenario: 1Y = 5,000; 3Y = 15,000; 5Y = 25,000
        assertEquals(0, BigDecimal("5000.00").compareTo(result.projected1YearIncome))
        assertEquals(0, BigDecimal("15000.00").compareTo(result.projected3YearCumulativeIncome))
        assertEquals(0, BigDecimal("25000.00").compareTo(result.projected5YearCumulativeIncome))
    }

    @Test
    fun dividend_differentFrequenciesAndOptionalGrowthProjection() {
        val quarterly = DividendIncomeCalculator.calculate(
            DividendIncomeInputs(
                sharesHeld = 100L,
                dividendPerSharePerPayment = BigDecimal("5.00"),
                paymentsPerYear = 4,
                originalPurchasePricePerShare = BigDecimal("200"),
                currentMarketPricePerShare = BigDecimal("250")
            )
        )
        // Per payment = 500; Annual = 2,000; Monthly = 166.67; Curr Yield = 8.00%; YoC = 10.00%
        assertEquals(0, BigDecimal("500.00").compareTo(quarterly.dividendIncomePerPayment))
        assertEquals(0, BigDecimal("2000.00").compareTo(quarterly.annualDividendIncome))
        assertEquals(0, BigDecimal("166.67").compareTo(quarterly.monthlyEquivalentDividendIncome))
        assertEquals(0, BigDecimal("8.00").compareTo(quarterly.currentDividendYieldPercent))
        assertEquals(0, BigDecimal("10.00").compareTo(quarterly.yieldOnCostPercent))

        // Monthly payout with 10% annual dividend growth scenario
        // Base annual = 100 * 1 * 12 = 1,200
        // Y1 = 1200; Y2 = 1320; Y3 = 1452 -> 3Y cumulative = 3972.00
        val monthlyGrowing = DividendIncomeCalculator.calculate(
            DividendIncomeInputs(
                sharesHeld = 100L,
                dividendPerSharePerPayment = BigDecimal("1.00"),
                paymentsPerYear = 12,
                originalPurchasePricePerShare = BigDecimal("100"),
                currentMarketPricePerShare = BigDecimal("100"),
                optionalAnnualDividendGrowthPercent = BigDecimal("10")
            )
        )
        assertEquals(0, BigDecimal("1200.00").compareTo(monthlyGrowing.projected1YearIncome))
        assertEquals(0, BigDecimal("3972.00").compareTo(monthlyGrowing.projected3YearCumulativeIncome))
    }

    @Test
    fun dividend_invalidInputs_rejectsZeroSharesNegativeDividendAndInvalidPrices() {
        val zeroShares = DividendIncomeCalculator.calculateValidated(
            DividendIncomeInputs(sharesHeld = 0L)
        )
        assertTrue(zeroShares is DividendIncomeValidationResult.Invalid)

        val negDividend = DividendIncomeCalculator.calculateValidated(
            DividendIncomeInputs(dividendPerSharePerPayment = BigDecimal("-1.50"))
        )
        assertTrue(negDividend is DividendIncomeValidationResult.Invalid)

        val zeroPurchasePrice = DividendIncomeCalculator.calculateValidated(
            DividendIncomeInputs(originalPurchasePricePerShare = BigDecimal.ZERO)
        )
        assertTrue(zeroPurchasePrice is DividendIncomeValidationResult.Invalid)

        val negCurrentPrice = DividendIncomeCalculator.calculateValidated(
            DividendIncomeInputs(currentMarketPricePerShare = BigDecimal("-50"))
        )
        assertTrue(negCurrentPrice is DividendIncomeValidationResult.Invalid)

        val zeroPayments = DividendIncomeCalculator.calculateValidated(
            DividendIncomeInputs(paymentsPerYear = 0)
        )
        assertTrue(zeroPayments is DividendIncomeValidationResult.Invalid)
    }
}
