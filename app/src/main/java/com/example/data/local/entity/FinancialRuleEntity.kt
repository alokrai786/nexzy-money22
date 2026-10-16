package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * Room database entity storing verified, versioned Indian financial rules,
 * tax slabs, interest rates, government notifications, and regulatory data.
 *
 * Indexed by ruleKey and isActive for fast querying of current active rules
 * while preserving complete historical versions for auditing and reproducible calculations.
 */
@Entity(
    tableName = "financial_rules",
    indices = [
        Index(value = ["ruleKey", "isActive"]),
        Index(value = ["category", "isActive"]),
        Index(value = ["ruleKey", "version"], unique = true)
    ]
)
data class FinancialRuleEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val ruleKey: String, // e.g. "INCOME_TAX_NEW_REGIME", "RBI_REPO_RATE", "PPF_INTEREST"
    val category: String, // "TAX_SLAB", "INTEREST_RATE", "REGULATION", "MARKET_DATA"
    val title: String,
    val version: Int = 1,
    val effectiveDate: String, // e.g. "2024-04-01"
    val effectiveUntil: String? = null, // e.g. "2025-03-31" or null for indefinite
    val financialYear: String? = null, // e.g. "FY 2024-25"
    val assessmentYear: String? = null, // e.g. "AY 2025-26"
    val sourceUrl: String,
    val sourceAuthority: String, // e.g. "CBDT / Ministry of Finance", "RBI", "EPFO"
    val contentPayload: String, // JSON payload containing detailed structured parameters, rates, slabs
    val verificationStatus: String = "VERIFIED", // "ENACTED", "OFFICIALLY_NOTIFIED", "VERIFIED", "PROPOSAL"
    val lastVerifiedEpochMs: Long = System.currentTimeMillis(),
    val publishedDate: String? = null,
    val isActive: Boolean = true,
    val changeNotes: String? = null
)
