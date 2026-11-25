package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.model.CalculatorCategory
import com.example.model.CalculatorType
import com.example.model.CampaignPack
import com.example.ui.screens.HomeCalculatorGroups
import com.example.utils.FavoritesManager
import com.example.utils.FinancialCalculators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Prompt 7 Release Restoration verification tests confirming INCOME_TAX
 * is enabled across discovery, search, favorites, campaign packs, and deep-link navigation
 * with accurate FY 2026-27 (AY 2027-28) statutory computation.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IncomeTaxContainmentTest {

    @Test
    fun `INCOME_TAX is restored and all 45 calculators are release enabled`() {
        assertEquals(45, CalculatorType.entries.size)
        assertTrue(CalculatorType.INCOME_TAX.isReleaseEnabled)
        assertTrue(CalculatorType.isEnabled(CalculatorType.INCOME_TAX))

        val enabled = CalculatorType.enabledCalculators
        assertEquals(45, enabled.size)
        assertTrue(enabled.contains(CalculatorType.INCOME_TAX))

        // Grid calculators now include INCOME_TAX (32 total enabled grid calculators)
        assertEquals(32, CalculatorType.enabledGridCalculators.size)
        assertTrue(CalculatorType.enabledGridCalculators.contains(CalculatorType.INCOME_TAX))
    }

    @Test
    fun `Home screen visible calculator groups include INCOME_TAX across all 45 tools`() {
        val visibleLoansAndTaxes = HomeCalculatorGroups.visibleCalculators(HomeCalculatorGroups.loansAndTaxes)
        assertTrue(visibleLoansAndTaxes.contains(CalculatorType.INCOME_TAX))
        assertEquals(HomeCalculatorGroups.loansAndTaxes.size, visibleLoansAndTaxes.size)

        val allVisible = HomeCalculatorGroups.allVisibleHomeCalculators
        assertEquals(45, allVisible.size)
        assertTrue(allVisible.contains(CalculatorType.INCOME_TAX))
        assertTrue(allVisible.contains(CalculatorType.HRA))
        assertTrue(allVisible.contains(CalculatorType.CAPITAL_GAINS))
        assertTrue(allVisible.contains(CalculatorType.GST))
        assertTrue(allVisible.contains(CalculatorType.SIP))
    }

    @Test
    fun `Search across enabled calculators returns INCOME_TAX`() {
        val queries = listOf("income", "income tax", "income_tax", "tax", "regime", "87A")
        for (query in queries) {
            val matches = CalculatorType.enabledCalculators.filter { calc ->
                calc.title.contains(query, ignoreCase = true) ||
                    calc.shortDesc.contains(query, ignoreCase = true) ||
                    calc.category.title.contains(query, ignoreCase = true) ||
                    calc.id.contains(query, ignoreCase = true)
            }
            assertTrue(
                "Query '$query' should surface enabled INCOME_TAX calculator",
                matches.contains(CalculatorType.INCOME_TAX)
            )
        }

        val taxMatches = CalculatorType.enabledCalculators.filter { calc ->
            calc.title.contains("tax", ignoreCase = true) ||
                calc.shortDesc.contains("tax", ignoreCase = true) ||
                calc.category == CalculatorCategory.LOANS_TAX
        }
        assertTrue(taxMatches.contains(CalculatorType.INCOME_TAX))
        assertTrue(taxMatches.contains(CalculatorType.HRA))
        assertTrue(taxMatches.contains(CalculatorType.CAPITAL_GAINS))
        assertTrue(taxMatches.contains(CalculatorType.CRYPTO_TAX))
        assertTrue(taxMatches.contains(CalculatorType.GST))
    }

    @Test
    fun `CampaignPack Tax and Wealth includes restored INCOME_TAX`() {
        val taxPack = CampaignPack.TAX_AND_WEALTH
        assertTrue(taxPack.activeFeaturedCalculators.contains(CalculatorType.INCOME_TAX))
        assertTrue(taxPack.activeCalculators.contains(CalculatorType.INCOME_TAX))
        assertEquals(taxPack.allCalculators.size, taxPack.activeCalculators.size)
    }

    @Test
    fun `Favorites filtering shows INCOME_TAX for users with default or saved favorite`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val storedFavorites = FavoritesManager.getFavorites(context)

        assertTrue(storedFavorites.contains(CalculatorType.INCOME_TAX.id))

        val visibleFavorites = CalculatorType.enabledCalculators.filter { storedFavorites.contains(it.id) }
        assertTrue(visibleFavorites.contains(CalculatorType.INCOME_TAX))
        assertTrue(visibleFavorites.contains(CalculatorType.SIP))
        assertTrue(visibleFavorites.contains(CalculatorType.HRA))
        assertTrue(visibleFavorites.contains(CalculatorType.HOME_LOAN_EMI))
    }

    @Test
    fun `Direct navigation and deep-link id resolution resolves INCOME_TAX`() {
        assertEquals(CalculatorType.INCOME_TAX, CalculatorType.resolveEnabledById("income_tax"))
        assertEquals(CalculatorType.INCOME_TAX, CalculatorType.resolveEnabledById("INCOME_TAX"))
        assertEquals(CalculatorType.INCOME_TAX, CalculatorType.resolveEnabledById("  income_tax  "))
        assertNull(CalculatorType.resolveEnabledById(null))
        assertNull(CalculatorType.resolveEnabledById(""))

        assertEquals(CalculatorType.SIP, CalculatorType.resolveEnabledById("sip"))
        assertEquals(CalculatorType.EMI_REMINDER, CalculatorType.resolveEnabledById("emi_reminder"))
        assertEquals(CalculatorType.HRA, CalculatorType.resolveEnabledById("hra"))
        assertEquals(CalculatorType.STOCK_PROFIT_LOSS, CalculatorType.resolveEnabledById("stock_profit_loss"))
        assertEquals(CalculatorType.DIVIDEND_INCOME, CalculatorType.resolveEnabledById("DIVIDEND_INCOME"))
    }

    @Test
    fun `Restored Income Tax calculation computes FY 2026-27 tax accurately`() {
        // Zero tax up to ₹12.75L salary under New Regime
        val zeroResult = FinancialCalculators.calculateIncomeTax(grossSalary = 1_275_000.0)
        assertEquals(0.0, zeroResult.newRegimeTax, 0.01)

        val result = FinancialCalculators.calculateIncomeTax(
            grossSalary = 1_500_000.0,
            deduction80C = 150_000.0,
            deduction80D = 25_000.0,
            hraExemption = 100_000.0
        )
        assertNotNull(result)
        // ₹15L - ₹75k std ded = ₹14.25L -> New Regime slab tax ₹93,750 + 4% cess = ₹97,500
        assertEquals(97_500.0, result.newRegimeTax, 0.01)
        assertTrue(result.oldRegimeTax > 0.0)
    }
}
