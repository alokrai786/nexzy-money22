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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Stage 7.4 Release Containment regression tests for temporarily disabling
 * the Income Tax calculator across all discovery, search, favorites, campaign,
 * and direct navigation entry points while preserving formulas and user data.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IncomeTaxContainmentTest {

    @Test
    fun `INCOME_TAX is disabled while all other 44 calculators remain release enabled`() {
        assertEquals(45, CalculatorType.entries.size)
        assertFalse(CalculatorType.INCOME_TAX.isReleaseEnabled)
        assertFalse(CalculatorType.isEnabled(CalculatorType.INCOME_TAX))

        val enabled = CalculatorType.enabledCalculators
        assertEquals(44, enabled.size)
        assertFalse(enabled.contains(CalculatorType.INCOME_TAX))

        val other44 = CalculatorType.entries.filter { it != CalculatorType.INCOME_TAX }
        assertEquals(44, other44.size)
        assertTrue(other44.all { it.isReleaseEnabled })

        // Grid calculators exclude INCOME_TAX (32 total registered -> 31 enabled)
        assertEquals(31, CalculatorType.enabledGridCalculators.size)
        assertFalse(CalculatorType.enabledGridCalculators.contains(CalculatorType.INCOME_TAX))
    }

    @Test
    fun `Home screen visible calculator groups exclude INCOME_TAX and keep all other 44`() {
        val visibleLoansAndTaxes = HomeCalculatorGroups.visibleCalculators(HomeCalculatorGroups.loansAndTaxes)
        assertFalse(visibleLoansAndTaxes.contains(CalculatorType.INCOME_TAX))
        assertEquals(HomeCalculatorGroups.loansAndTaxes.size - 1, visibleLoansAndTaxes.size)

        val allVisible = HomeCalculatorGroups.allVisibleHomeCalculators
        assertEquals(44, allVisible.size)
        assertFalse(allVisible.contains(CalculatorType.INCOME_TAX))
        assertTrue(allVisible.contains(CalculatorType.HRA))
        assertTrue(allVisible.contains(CalculatorType.CAPITAL_GAINS))
        assertTrue(allVisible.contains(CalculatorType.GST))
        assertTrue(allVisible.contains(CalculatorType.SIP))
    }

    @Test
    fun `Search across enabled calculators never returns INCOME_TAX`() {
        val queries = listOf("income", "income tax", "income_tax", "tax", "regime", "slab", "87A")
        for (query in queries) {
            val matches = CalculatorType.enabledCalculators.filter { calc ->
                calc.title.contains(query, ignoreCase = true) ||
                    calc.shortDesc.contains(query, ignoreCase = true) ||
                    calc.category.title.contains(query, ignoreCase = true) ||
                    calc.id.contains(query, ignoreCase = true)
            }
            assertFalse(
                "Query '$query' must not surface disabled INCOME_TAX calculator",
                matches.contains(CalculatorType.INCOME_TAX)
            )
        }

        // Other tax-related calculators remain searchable
        val taxMatches = CalculatorType.enabledCalculators.filter { calc ->
            calc.title.contains("tax", ignoreCase = true) ||
                calc.shortDesc.contains("tax", ignoreCase = true) ||
                calc.category == CalculatorCategory.LOANS_TAX
        }
        assertTrue(taxMatches.contains(CalculatorType.HRA))
        assertTrue(taxMatches.contains(CalculatorType.CAPITAL_GAINS))
        assertTrue(taxMatches.contains(CalculatorType.CRYPTO_TAX))
        assertTrue(taxMatches.contains(CalculatorType.GST))
    }

    @Test
    fun `CampaignPack active featured and full lists exclude INCOME_TAX`() {
        CampaignPack.entries.forEach { pack ->
            assertFalse(
                "Pack ${pack.id} activeFeaturedCalculators must exclude INCOME_TAX",
                pack.activeFeaturedCalculators.contains(CalculatorType.INCOME_TAX)
            )
            assertFalse(
                "Pack ${pack.id} activeCalculators must exclude INCOME_TAX",
                pack.activeCalculators.contains(CalculatorType.INCOME_TAX)
            )
        }

        val taxPack = CampaignPack.TAX_AND_WEALTH
        assertTrue(taxPack.activeFeaturedCalculators.contains(CalculatorType.CAPITAL_GAINS))
        assertTrue(taxPack.activeFeaturedCalculators.contains(CalculatorType.SIP))
        assertEquals(taxPack.allCalculators.size - 1, taxPack.activeCalculators.size)
    }

    @Test
    fun `Favorites filtering hides INCOME_TAX without deleting persisted user favorite preferences`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val storedFavorites = FavoritesManager.getFavorites(context)

        // Persisted/default favorite ID remains untouched so user preferences are never erased
        assertTrue(storedFavorites.contains(CalculatorType.INCOME_TAX.id))

        // UI visible favorites filter strictly by enabledCalculators
        val visibleFavorites = CalculatorType.enabledCalculators.filter { storedFavorites.contains(it.id) }
        assertFalse(visibleFavorites.contains(CalculatorType.INCOME_TAX))
        assertTrue(visibleFavorites.contains(CalculatorType.SIP))
        assertTrue(visibleFavorites.contains(CalculatorType.HRA))
        assertTrue(visibleFavorites.contains(CalculatorType.HOME_LOAN_EMI))
    }

    @Test
    fun `Direct navigation and deep-link id resolution blocks INCOME_TAX and resolves enabled calculators`() {
        assertNull(CalculatorType.resolveEnabledById("income_tax"))
        assertNull(CalculatorType.resolveEnabledById("INCOME_TAX"))
        assertNull(CalculatorType.resolveEnabledById("  income_tax  "))
        assertNull(CalculatorType.resolveEnabledById(null))
        assertNull(CalculatorType.resolveEnabledById(""))

        assertEquals(CalculatorType.SIP, CalculatorType.resolveEnabledById("sip"))
        assertEquals(CalculatorType.EMI_REMINDER, CalculatorType.resolveEnabledById("emi_reminder"))
        assertEquals(CalculatorType.HRA, CalculatorType.resolveEnabledById("hra"))
        assertEquals(CalculatorType.STOCK_PROFIT_LOSS, CalculatorType.resolveEnabledById("stock_profit_loss"))
        assertEquals(CalculatorType.DIVIDEND_INCOME, CalculatorType.resolveEnabledById("DIVIDEND_INCOME"))

        val notice = CalculatorType.unavailableMessage(CalculatorType.INCOME_TAX)
        assertTrue(notice.contains("Income Tax"))
        assertTrue(notice.contains("temporarily unavailable", ignoreCase = true))
    }

    @Test
    fun `Existing Income Tax calculation formula remains preserved in source for future re-enablement`() {
        val result = FinancialCalculators.calculateIncomeTax(
            grossSalary = 1_500_000.0,
            deduction80C = 150_000.0,
            deduction80D = 25_000.0,
            hraExemption = 100_000.0
        )
        assertNotNull(result)
        assertTrue(result.newRegimeTax > 0.0)
        assertTrue(result.oldRegimeTax > 0.0)
    }
}
