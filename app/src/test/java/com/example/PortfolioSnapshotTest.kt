package com.example

import com.example.model.FinancialDashboardState
import com.example.ui.components.SnapshotTimeframe
import org.junit.Assert.*
import org.junit.Test

class PortfolioSnapshotTest {

    @Test
    fun testDefaultNetWorthCalculation() {
        val state = FinancialDashboardState(
            totalAssets = 6_890_000.0,
            totalLiabilities = 1_650_000.0
        )

        assertEquals(5_240_000.0, state.totalNetWorth, 0.001)
        assertEquals(23.947, state.debtToAssetRatioPercent, 0.01)
    }

    @Test
    fun testNetWorthNonNegativeWhenLiabilitiesExceedAssets() {
        val state = FinancialDashboardState(
            totalAssets = 1_000_000.0,
            totalLiabilities = 1_500_000.0
        )

        assertEquals(0.0, state.totalNetWorth, 0.001)
        assertEquals(150.0, state.debtToAssetRatioPercent, 0.01)
    }

    @Test
    fun testAssetAllocationsSumToOneHundredPercent() {
        val state = FinancialDashboardState()
        val sum = state.equityAllocation +
                state.debtAllocation +
                state.realEstateAllocation +
                state.goldAllocation +
                state.liquidCashAllocation

        assertEquals(1.0f, sum, 0.001f)
        assertEquals(0.52f, state.equityAllocation, 0.001f)
        assertEquals(0.24f, state.debtAllocation, 0.001f)
        assertEquals(0.14f, state.realEstateAllocation, 0.001f)
        assertEquals(0.06f, state.goldAllocation, 0.001f)
        assertEquals(0.04f, state.liquidCashAllocation, 0.001f)
    }

    @Test
    fun testSnapshotTimeframeDefinitions() {
        assertEquals(5, SnapshotTimeframe.entries.size)
        assertEquals("1M", SnapshotTimeframe.ONE_MONTH.label)
        assertEquals(4, SnapshotTimeframe.ONE_MONTH.pointCount)
        assertEquals("6M", SnapshotTimeframe.SIX_MONTHS.label)
        assertEquals(6, SnapshotTimeframe.SIX_MONTHS.pointCount)
        assertEquals("1Y", SnapshotTimeframe.ONE_YEAR.label)
        assertEquals(12, SnapshotTimeframe.ONE_YEAR.pointCount)
        assertEquals("3Y", SnapshotTimeframe.THREE_YEARS.label)
        assertEquals(6, SnapshotTimeframe.THREE_YEARS.pointCount)
        assertEquals("All", SnapshotTimeframe.ALL.label)
        assertEquals(8, SnapshotTimeframe.ALL.pointCount)
    }

    @Test
    fun testCustomizedStateRecalculatesNetWorth() {
        val initial = FinancialDashboardState()
        val updated = initial.copy(
            totalAssets = 10_000_000.0, // 1 Crore
            totalLiabilities = 2_000_000.0 // 20 Lakhs
        )

        assertEquals(8_000_000.0, updated.totalNetWorth, 0.001) // 80 Lakhs net worth
        assertEquals(20.0, updated.debtToAssetRatioPercent, 0.001)
    }
}
