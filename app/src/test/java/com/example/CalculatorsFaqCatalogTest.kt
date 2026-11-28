package com.example

import com.example.model.ExploreCategory
import com.example.ui.components.CalculatorFaqCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculatorsFaqCatalogTest {

    @Test
    fun catalogHasUniqueIdsAndValidFields() {
        val items = CalculatorFaqCatalog.items
        assertEquals(8, items.size)
        assertEquals(items.size, items.map { it.id }.distinct().size)

        items.forEach { item ->
            assertTrue("Question blank for ${item.id}", item.question.isNotBlank())
            assertTrue("Answer blank for ${item.id}", item.answer.isNotBlank())
            assertTrue("Action label blank for ${item.id}", item.actionLabel.isNotBlank())
            assertTrue(
                "Related calculator ${item.relatedCalculator.id} must be release-enabled",
                item.relatedCalculator.isReleaseEnabled
            )
            assertEquals(
                "FAQ ${item.id} category must match related calculator exploreCategory",
                item.relatedCalculator.exploreCategory,
                item.category
            )
        }
    }

    @Test
    fun catalogCoversAllSixExploreCategories() {
        val coveredCategories = CalculatorFaqCatalog.items.map { it.category }.toSet()
        assertEquals(ExploreCategory.entries.toSet(), coveredCategories)
    }

    @Test
    fun categoryFilteringReturnsExpectedItems() {
        assertEquals(CalculatorFaqCatalog.items, CalculatorFaqCatalog.itemsForCategory(null))
        ExploreCategory.entries.forEach { category ->
            val filtered = CalculatorFaqCatalog.itemsForCategory(category)
            assertTrue("Expected at least 1 FAQ for ${category.title}", filtered.isNotEmpty())
            assertTrue(filtered.all { it.category == category })
        }
    }
}
