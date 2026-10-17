package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.entity.FinancialRuleEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for versioned Indian financial rules, tax slabs,
 * interest rates, and regulations. Provides atomic updates preserving history.
 */
@Dao
interface FinancialRuleDao {

    @Query("SELECT * FROM financial_rules WHERE isActive = 1 ORDER BY category, title ASC")
    fun getAllActiveRules(): Flow<List<FinancialRuleEntity>>

    @Query("SELECT * FROM financial_rules WHERE isActive = 1 ORDER BY category, title ASC")
    suspend fun getAllActiveRulesSync(): List<FinancialRuleEntity>

    @Query("SELECT * FROM financial_rules WHERE category = :category AND isActive = 1 ORDER BY title ASC")
    fun getActiveRulesByCategory(category: String): Flow<List<FinancialRuleEntity>>

    @Query("SELECT * FROM financial_rules WHERE ruleKey = :ruleKey AND isActive = 1 LIMIT 1")
    fun getActiveRule(ruleKey: String): Flow<FinancialRuleEntity?>

    @Query("SELECT * FROM financial_rules WHERE ruleKey = :ruleKey AND isActive = 1 LIMIT 1")
    suspend fun getActiveRuleSync(ruleKey: String): FinancialRuleEntity?

    @Query("SELECT * FROM financial_rules WHERE ruleKey = :ruleKey ORDER BY version DESC")
    fun getAllVersionsForRule(ruleKey: String): Flow<List<FinancialRuleEntity>>

    @Query("SELECT * FROM financial_rules WHERE ruleKey = :ruleKey ORDER BY version DESC")
    suspend fun getAllVersionsForRuleSync(ruleKey: String): List<FinancialRuleEntity>

    @Query("SELECT * FROM financial_rules WHERE ruleKey = :ruleKey AND version = :version LIMIT 1")
    suspend fun getRuleByVersion(ruleKey: String, version: Int): FinancialRuleEntity?

    @Query("SELECT * FROM financial_rules WHERE financialYear = :financialYear AND isActive = 1")
    suspend fun getRulesByFinancialYear(financialYear: String): List<FinancialRuleEntity>

    @Query("SELECT MAX(lastVerifiedEpochMs) FROM financial_rules WHERE isActive = 1 AND isStale = 0")
    fun getLastVerifiedTimestamp(): Flow<Long?>

    @Query("SELECT MAX(lastVerifiedEpochMs) FROM financial_rules WHERE isActive = 1 AND isStale = 0")
    suspend fun getLastVerifiedTimestampSync(): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRule(rule: FinancialRuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRules(rules: List<FinancialRuleEntity>)

    @Update
    suspend fun updateRule(rule: FinancialRuleEntity)

    @Query("UPDATE financial_rules SET isActive = 0 WHERE ruleKey = :ruleKey AND isActive = 1")
    suspend fun archiveActiveRuleKey(ruleKey: String)

    @Query("UPDATE financial_rules SET isStale = 1, verificationStatus = 'STALE' WHERE ruleKey = :ruleKey AND isActive = 1")
    suspend fun markRuleAsStale(ruleKey: String)

    @Query("UPDATE financial_rules SET isStale = 1, verificationStatus = 'STALE' WHERE effectiveUntil IS NOT NULL AND effectiveUntil < :currentDateStr AND isActive = 1")
    suspend fun markExpiredRulesAsStale(currentDateStr: String)

    /**
     * Atomically updates a financial rule while preserving historical versions.
     * Looks up the currently active rule for the given ruleKey, archives it (isActive = 0),
     * computes the next version number, and inserts the new rule as active.
     *
     * IMPORTANT: Preserves authentic incoming lastVerifiedEpochMs instead of overwriting with device clock.
     */
    @Transaction
    suspend fun updateRulePreservingHistory(newRule: FinancialRuleEntity) {
        val existingActive = getActiveRuleSync(newRule.ruleKey)
        val nextVersion = if (existingActive != null) {
            archiveActiveRuleKey(newRule.ruleKey)
            maxOf(existingActive.version + 1, newRule.version)
        } else {
            maxOf(newRule.version, 1)
        }
        val ruleToInsert = newRule.copy(
            version = nextVersion,
            isActive = true
            // Preserves newRule.lastVerifiedEpochMs from the verified manifest!
        )
        insertRule(ruleToInsert)
    }

    /**
     * Atomically batch-updates multiple rules while preserving historical versions.
     */
    @Transaction
    suspend fun batchUpdateRulesPreservingHistory(newRules: List<FinancialRuleEntity>) {
        for (rule in newRules) {
            updateRulePreservingHistory(rule)
        }
    }

    @Query("SELECT COUNT(*) FROM financial_rules")
    suspend fun getRuleCount(): Int

    @Query("DELETE FROM financial_rules WHERE id = :id")
    suspend fun deleteRuleById(id: String)
}
