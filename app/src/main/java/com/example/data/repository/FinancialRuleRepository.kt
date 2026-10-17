package com.example.data.repository

import com.example.data.local.dao.FinancialRuleDao
import com.example.data.local.entity.FinancialRuleEntity
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FinancialRuleRepository(
    private val dao: FinancialRuleDao
) {
    val allActiveRules: Flow<List<FinancialRuleEntity>> = dao.getAllActiveRules()
    val taxRules: Flow<List<FinancialRuleEntity>> = dao.getActiveRulesByCategory("TAX_SLAB")
    val interestRateRules: Flow<List<FinancialRuleEntity>> = dao.getActiveRulesByCategory("INTEREST_RATE")
    val regulationRules: Flow<List<FinancialRuleEntity>> = dao.getActiveRulesByCategory("REGULATION")
    val lastVerifiedTimestamp: Flow<Long?> = dao.getLastVerifiedTimestamp()

    suspend fun getActiveRule(ruleKey: String): FinancialRuleEntity? {
        return dao.getActiveRuleSync(ruleKey)
    }

    suspend fun getAllActiveRulesSync(): List<FinancialRuleEntity> {
        return dao.getAllActiveRulesSync()
    }

    suspend fun getRuleHistory(ruleKey: String): Flow<List<FinancialRuleEntity>> {
        return dao.getAllVersionsForRule(ruleKey)
    }

    suspend fun getHistoricalVersion(ruleKey: String, version: Int): FinancialRuleEntity? {
        return dao.getRuleByVersion(ruleKey, version)
    }

    suspend fun getRulesByFinancialYear(financialYear: String): List<FinancialRuleEntity> {
        return dao.getRulesByFinancialYear(financialYear)
    }

    suspend fun updateRulePreservingHistory(rule: FinancialRuleEntity) {
        dao.updateRulePreservingHistory(rule)
    }

    suspend fun batchUpdateRulesPreservingHistory(rules: List<FinancialRuleEntity>) {
        dao.batchUpdateRulesPreservingHistory(rules)
    }

    suspend fun markRuleAsStale(ruleKey: String) {
        dao.markRuleAsStale(ruleKey)
    }

    suspend fun markExpiredRulesAsStale(currentDateStr: String) {
        dao.markExpiredRulesAsStale(currentDateStr)
    }

    suspend fun getLastVerifiedEpochMs(): Long? {
        return dao.getLastVerifiedTimestampSync()
    }

    /**
     * Dynamically builds an AI verification context derived strictly from active database records.
     * Includes source authority, source URL, effective financial/assessment year, and applicable dates.
     *
     * If any active record is marked stale or unverified, it explicitly discloses this uncertainty
     * so that the AI assistant never invents or presents outdated data as current.
     */
    suspend fun buildAiVerificationContext(): String {
        val activeRules = dao.getAllActiveRulesSync()
        if (activeRules.isEmpty()) {
            return "[UNVERIFIED KNOWLEDGE BASE]: No active verified financial rules exist in the local database. " +
                    "All financial figures, tax slabs, and interest rates must be explicitly disclosed as unverified estimates."
        }

        val lastVerified = dao.getLastVerifiedTimestampSync()
        val verifiedDateStr = if (lastVerified != null && lastVerified > 0) {
            SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date(lastVerified))
        } else {
            "Verification pending"
        }

        val sb = StringBuilder()
        sb.append("VERIFIED INDIAN FINANCIAL KNOWLEDGE BASE (Source Check: $verifiedDateStr):\n")
        sb.append("MANDATORY CITATION RULES FOR AI ASSISTANT:\n")
        sb.append("1. Always cite the exact source authority, applicable Financial Year (FY), and Assessment Year (AY).\n")
        sb.append("2. If a rule is tagged [STALE] or [UNVERIFIED], or if a rate requested by the user is missing below, you MUST explicitly disclose the uncertainty rather than guessing, assuming, or inventing a figure.\n\n")

        for (rule in activeRules) {
            val isVerified = rule.isEligibleAndActive()
            val ruleVerifiedDate = if (rule.lastVerifiedEpochMs > 0) {
                SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date(rule.lastVerifiedEpochMs))
            } else {
                "Undated"
            }

            if (!isVerified) {
                sb.append("⚠️ [STALE / UNVERIFIED RECORD]: ${rule.title} (v${rule.version})\n")
                sb.append("   - Status: ${rule.verificationStatus} (Marked Stale/Pending Official Notification)\n")
                sb.append("   - Last Verified: $ruleVerifiedDate from ${rule.sourceAuthority}\n")
                sb.append("   - Effective Period: ${rule.effectiveDate} to ${rule.effectiveUntil ?: "Open-ended"}\n")
                sb.append("   - AI Action: Do NOT state this as definitely current. Disclose that rates are subject to upcoming official notifications.\n\n")
            } else {
                sb.append("• ${rule.title} (v${rule.version}) [Status: ${rule.verificationStatus}]\n")
                sb.append("   - Authority: ${rule.sourceAuthority} | Source: ${rule.sourceUrl}\n")
                sb.append("   - Applicable Period: ${rule.financialYear ?: "N/A"} (${rule.assessmentYear ?: "N/A"}) | Effective: ${rule.effectiveDate}${rule.effectiveUntil?.let { " to $it" } ?: ""}\n")
                sb.append("   - Source Published: ${rule.publishedDate ?: "N/A"} | Last Source Check: $ruleVerifiedDate\n")
                sb.append("   - Summary: ${rule.changeNotes ?: "Enacted provisions active."}\n")
                sb.append("   - Parameters: ${formatPayloadSummary(rule.contentPayload)}\n\n")
            }
        }

        return sb.toString().trim()
    }

    /**
     * Extracts concise key-value parameter summaries from JSON content payloads without bloating prompt tokens.
     */
    private fun formatPayloadSummary(payloadJson: String): String {
        return try {
            val json = JSONObject(payloadJson)
            val keys = json.keys()
            val pairs = mutableListOf<String>()
            while (keys.hasNext()) {
                val key = keys.next()
                if (key != "slabs") {
                    val value = json.opt(key)
                    pairs.add("$key: $value")
                } else {
                    val slabs = json.optJSONArray("slabs")
                    if (slabs != null) {
                        pairs.add("slabs: ${slabs.length()} brackets")
                    }
                }
            }
            pairs.joinToString(", ")
        } catch (e: Exception) {
            payloadJson.replace("\n", " ").take(160)
        }
    }
}
