package com.example.utils

import android.util.Log
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import java.math.BigDecimal

/**
 * Centralized Firebase Remote Config manager for NexzyMoney.
 * Dynamically fetches statutory rules, tax exemptions, interest rates, slabs, and ceilings
 * as Strings and parses to BigDecimal with strict min/max range sanity validation and fallbacks.
 */
object NexzyRemoteConfig {
    private const val TAG = "NexzyRemoteConfig"

    // Original 17 Statutory Keys
    const val KEY_SSY_INTEREST_RATE = "ssy_interest_rate_percent"
    const val KEY_SSY_MIN_DEPOSIT = "ssy_min_deposit"
    const val KEY_SSY_MAX_DEPOSIT = "ssy_max_deposit"
    const val KEY_GRATUITY_TAX_EXEMPT_CEILING = "gratuity_tax_exempt_ceiling"
    const val KEY_GRATUITY_MIN_SERVICE_YEARS = "gratuity_min_service_years"
    const val KEY_GRATUITY_RULE_EXPLANATION = "gratuity_rule_explanation"
    const val KEY_LTCG_EQUITY_RATE = "ltcg_equity_rate_percent"
    const val KEY_LTCG_EXEMPTION_LIMIT = "ltcg_exemption_limit"
    const val KEY_CESS_RATE = "cess_rate_percent"
    const val KEY_SENIOR_CITIZEN_RD_BONUS = "senior_citizen_rd_bonus_percent"
    const val KEY_RD_TDS_THRESHOLD_GENERAL = "rd_tds_threshold_general"
    const val KEY_RD_TDS_THRESHOLD_SENIOR = "rd_tds_threshold_senior"
    const val KEY_PF_CONTRIBUTION_PERCENT = "pf_contribution_percent"
    const val KEY_PF_WAGE_CEILING = "pf_wage_ceiling"
    const val KEY_GRATUITY_FACTOR_PERCENT = "gratuity_factor_percent"
    const val KEY_STD_DEDUCTION_NEW_REGIME = "std_deduction_new_regime"
    const val KEY_STD_DEDUCTION_OLD_REGIME = "std_deduction_old_regime"

    // Extended Keys: Tax Slabs, 87A Rebate, Surcharges & Professional Tax
    const val KEY_NEW_REGIME_REBATE_87A = "new_regime_rebate_limit_87a"
    const val KEY_NEW_REGIME_SLAB_1_CAP = "new_regime_slab_1_cap"
    const val KEY_NEW_REGIME_SLAB_1_RATE = "new_regime_slab_1_rate"
    const val KEY_NEW_REGIME_SLAB_2_CAP = "new_regime_slab_2_cap"
    const val KEY_NEW_REGIME_SLAB_2_RATE = "new_regime_slab_2_rate"
    const val KEY_NEW_REGIME_SLAB_3_CAP = "new_regime_slab_3_cap"
    const val KEY_NEW_REGIME_SLAB_3_RATE = "new_regime_slab_3_rate"
    const val KEY_NEW_REGIME_SLAB_4_CAP = "new_regime_slab_4_cap"
    const val KEY_NEW_REGIME_SLAB_4_RATE = "new_regime_slab_4_rate"
    const val KEY_NEW_REGIME_SLAB_5_CAP = "new_regime_slab_5_cap"
    const val KEY_NEW_REGIME_SLAB_5_RATE = "new_regime_slab_5_rate"
    const val KEY_NEW_REGIME_SLAB_6_RATE = "new_regime_slab_6_rate"

    const val KEY_OLD_REGIME_REBATE_87A = "old_regime_rebate_limit_87a"
    const val KEY_OLD_REGIME_SLAB_1_CAP = "old_regime_slab_1_cap"
    const val KEY_OLD_REGIME_SLAB_1_RATE = "old_regime_slab_1_rate"
    const val KEY_OLD_REGIME_SLAB_2_CAP = "old_regime_slab_2_cap"
    const val KEY_OLD_REGIME_SLAB_2_RATE = "old_regime_slab_2_rate"
    const val KEY_OLD_REGIME_SLAB_3_RATE = "old_regime_slab_3_rate"

    const val KEY_SURCHARGE_THRESHOLD_50L = "surcharge_threshold_50l"
    const val KEY_SURCHARGE_RATE_50L = "surcharge_rate_50l"
    const val KEY_SURCHARGE_THRESHOLD_1CR = "surcharge_threshold_1cr"
    const val KEY_SURCHARGE_RATE_1CR = "surcharge_rate_1cr"

    const val KEY_PT_MAHARASHTRA_ANNUAL = "pt_maharashtra_annual"
    const val KEY_PT_KARNATAKA_ANNUAL = "pt_karnataka_annual"
    const val KEY_PT_WEST_BENGAL_ANNUAL = "pt_west_bengal_annual"
    const val KEY_PT_TELANGANA_ANNUAL = "pt_telangana_annual"
    const val KEY_PT_GUJARAT_ANNUAL = "pt_gujarat_annual"
    const val KEY_PT_TAMIL_NADU_ANNUAL = "pt_tamil_nadu_annual"

    // Per-Tax-Year JSON Configuration Keys (Income-tax Act, 2025)
    const val KEY_TAX_CONFIG_2026_27 = "tax_config_2026_27"
    const val KEY_TAX_CONFIG_2025_26 = "tax_config_2025_26"

    // GST Slabs & Jewellery Configuration Keys
    const val KEY_GST_RATE_SCHEDULE = "gst_rate_schedule"
    const val KEY_GST_GOLD_RATE = "gst_rate_gold"
    const val KEY_GST_JOB_WORK_RATE = "gst_rate_job_work"
    const val KEY_BIS_HALLMARKING_FEE_INR = "bis_hallmarking_fee_inr"
    const val KEY_GST_SERVICES_RATE = "gst_rate_services"

    // Safe In-App String Defaults
    private val DEFAULTS = mapOf<String, Any>(
        KEY_SSY_INTEREST_RATE to "8.2",
        KEY_SSY_MIN_DEPOSIT to "250.0",
        KEY_SSY_MAX_DEPOSIT to "150000.0",
        KEY_GRATUITY_TAX_EXEMPT_CEILING to "2000000.0",
        KEY_GRATUITY_MIN_SERVICE_YEARS to "5.0",
        KEY_GRATUITY_RULE_EXPLANATION to "Under Section 4(2) of the Payment of Gratuity Act 1972, gratuity is mandatory upon completing 5 years of continuous service. Service fractions round up to the next full year only if in excess of six months.",
        KEY_LTCG_EQUITY_RATE to "12.5",
        KEY_LTCG_EXEMPTION_LIMIT to "125000.0",
        KEY_CESS_RATE to "4.0",
        KEY_SENIOR_CITIZEN_RD_BONUS to "0.50",
        KEY_RD_TDS_THRESHOLD_GENERAL to "40000.0",
        KEY_RD_TDS_THRESHOLD_SENIOR to "50000.0",
        KEY_PF_CONTRIBUTION_PERCENT to "12.0",
        KEY_PF_WAGE_CEILING to "15000.0",
        KEY_GRATUITY_FACTOR_PERCENT to "4.81",
        KEY_STD_DEDUCTION_NEW_REGIME to "75000.0",
        KEY_STD_DEDUCTION_OLD_REGIME to "50000.0",

        KEY_NEW_REGIME_REBATE_87A to "1200000.0",
        KEY_NEW_REGIME_SLAB_1_CAP to "400000.0",
        KEY_NEW_REGIME_SLAB_1_RATE to "5.0",
        KEY_NEW_REGIME_SLAB_2_CAP to "800000.0",
        KEY_NEW_REGIME_SLAB_2_RATE to "10.0",
        KEY_NEW_REGIME_SLAB_3_CAP to "1200000.0",
        KEY_NEW_REGIME_SLAB_3_RATE to "15.0",
        KEY_NEW_REGIME_SLAB_4_CAP to "1600000.0",
        KEY_NEW_REGIME_SLAB_4_RATE to "20.0",
        KEY_NEW_REGIME_SLAB_5_CAP to "2000000.0",
        KEY_NEW_REGIME_SLAB_5_RATE to "25.0",
        KEY_NEW_REGIME_SLAB_6_RATE to "30.0",

        KEY_OLD_REGIME_REBATE_87A to "500000.0",
        KEY_OLD_REGIME_SLAB_1_CAP to "250000.0",
        KEY_OLD_REGIME_SLAB_1_RATE to "5.0",
        KEY_OLD_REGIME_SLAB_2_CAP to "500000.0",
        KEY_OLD_REGIME_SLAB_2_RATE to "20.0",
        KEY_OLD_REGIME_SLAB_3_RATE to "30.0",

        KEY_SURCHARGE_THRESHOLD_50L to "5000000.0",
        KEY_SURCHARGE_RATE_50L to "10.0",
        KEY_SURCHARGE_THRESHOLD_1CR to "10000000.0",
        KEY_SURCHARGE_RATE_1CR to "15.0",

        KEY_PT_MAHARASHTRA_ANNUAL to "2500.0",
        KEY_PT_KARNATAKA_ANNUAL to "2400.0",
        KEY_PT_WEST_BENGAL_ANNUAL to "2400.0",
        KEY_PT_TELANGANA_ANNUAL to "2400.0",
        KEY_PT_GUJARAT_ANNUAL to "2400.0",
        KEY_PT_TAMIL_NADU_ANNUAL to "2500.0",

        KEY_TAX_CONFIG_2026_27 to """{"standard_deduction_new":75000.0,"standard_deduction_old":50000.0,"rebate_limit_new":1200000.0,"rebate_limit_old":500000.0,"new_slabs":[{"cap":400000.0,"rate":0.0},{"cap":800000.0,"rate":5.0},{"cap":1200000.0,"rate":10.0},{"cap":1600000.0,"rate":15.0},{"cap":2000000.0,"rate":20.0},{"cap":2400000.0,"rate":25.0},{"cap":null,"rate":30.0}],"old_slabs":[{"cap":250000.0,"rate":0.0},{"cap":500000.0,"rate":5.0},{"cap":1000000.0,"rate":20.0},{"cap":null,"rate":30.0}],"surcharge":[{"threshold":5000000.0,"rate":10.0},{"threshold":10000000.0,"rate":15.0},{"threshold":20000000.0,"rate":25.0}],"cess_rate":4.0}""",
        KEY_TAX_CONFIG_2025_26 to """{"standard_deduction_new":75000.0,"standard_deduction_old":50000.0,"rebate_limit_new":1200000.0,"rebate_limit_old":500000.0,"new_slabs":[{"cap":400000.0,"rate":0.0},{"cap":800000.0,"rate":5.0},{"cap":1200000.0,"rate":10.0},{"cap":1600000.0,"rate":15.0},{"cap":2000000.0,"rate":20.0},{"cap":2400000.0,"rate":25.0},{"cap":null,"rate":30.0}],"old_slabs":[{"cap":250000.0,"rate":0.0},{"cap":500000.0,"rate":5.0},{"cap":1000000.0,"rate":20.0},{"cap":null,"rate":30.0}],"surcharge":[{"threshold":5000000.0,"rate":10.0},{"threshold":10000000.0,"rate":15.0},{"threshold":20000000.0,"rate":25.0}],"cess_rate":4.0}""",
        KEY_GST_RATE_SCHEDULE to """[{"effective_from":"2025-09-22","rates":[0.0,3.0,5.0,18.0,40.0]},{"effective_from":"2017-07-01","effective_to":"2025-09-21","rates":[0.0,3.0,5.0,12.0,18.0,28.0]}]""",
        KEY_GST_GOLD_RATE to "3.0",
        KEY_GST_JOB_WORK_RATE to "5.0",
        KEY_BIS_HALLMARKING_FEE_INR to "45.0",
        KEY_GST_SERVICES_RATE to "18.0"
    )

    private var remoteConfigInstance: FirebaseRemoteConfig? = null

    private fun safeLogW(tag: String, message: String) {
        try {
            Log.w(tag, message)
        } catch (_: Throwable) {
            // Silent fallback in pure JUnit testing where android.util.Log is unmocked
        }
    }

    private fun safeLogD(tag: String, message: String) {
        try {
            Log.d(tag, message)
        } catch (_: Throwable) {
            // Silent fallback in pure JUnit testing where android.util.Log is unmocked
        }
    }

    /**
     * Initializes Firebase Remote Config with safe defaults and triggers asynchronous fetch.
     */
    fun initialize() {
        try {
            val remoteConfig = FirebaseRemoteConfig.getInstance()
            remoteConfigInstance = remoteConfig

            val configSettings = FirebaseRemoteConfigSettings.Builder()
                .setMinimumFetchIntervalInSeconds(3600)
                .build()
            remoteConfig.setConfigSettingsAsync(configSettings)
            remoteConfig.setDefaultsAsync(DEFAULTS)
            remoteConfig.fetchAndActivate()
                .addOnSuccessListener {
                    safeLogD(TAG, "Remote Config fetched and activated successfully")
                }
                .addOnFailureListener { e ->
                    safeLogW(TAG, "Remote Config fetch failed, using in-app defaults: ${e.message}")
                }
        } catch (e: Throwable) {
            safeLogW(TAG, "Firebase Remote Config not available; operating with in-app defaults: ${e.message}")
        }
    }

    /**
     * Reads a value as String from Remote Config, parses to BigDecimal, and validates min/max range.
     * Falls back to default if absent, unparseable, or out of range.
     */
    fun getSanitizedBigDecimal(
        key: String,
        defaultVal: BigDecimal,
        min: BigDecimal = BigDecimal.ZERO,
        max: BigDecimal = BigDecimal("1000000000") // 100 Crore
    ): BigDecimal {
        return try {
            val rc = remoteConfigInstance
            val raw = rc?.getString(key)?.trim()
            val candidate = if (!raw.isNullOrBlank()) {
                BigDecimal(raw)
            } else {
                val fallbackStr = DEFAULTS[key]?.toString() ?: defaultVal.toPlainString()
                BigDecimal(fallbackStr)
            }

            if (candidate in min..max) {
                candidate
            } else {
                safeLogW(TAG, "Remote config key '$key' value $candidate out of sanity range [$min, $max]. Falling back to $defaultVal")
                defaultVal
            }
        } catch (e: Throwable) {
            safeLogW(TAG, "Failed to parse remote config key '$key'. Falling back to $defaultVal. Reason: ${e.message}")
            defaultVal
        }
    }

    fun getString(key: String): String {
        return try {
            val rc = remoteConfigInstance
            val str = rc?.getString(key)?.trim()
            if (!str.isNullOrBlank()) str else (DEFAULTS[key]?.toString() ?: "")
        } catch (_: Exception) {
            DEFAULTS[key]?.toString() ?: ""
        }
    }

    // Direct Accessors for 17 Original Keys
    val ssyInterestRate: BigDecimal
        get() = getSanitizedBigDecimal(KEY_SSY_INTEREST_RATE, BigDecimal("8.2"), BigDecimal("1.0"), BigDecimal("25.0"))

    val ssyMinDeposit: BigDecimal
        get() = getSanitizedBigDecimal(KEY_SSY_MIN_DEPOSIT, BigDecimal("250.0"), BigDecimal("100.0"), BigDecimal("10000.0"))

    val ssyMaxDeposit: BigDecimal
        get() = getSanitizedBigDecimal(KEY_SSY_MAX_DEPOSIT, BigDecimal("150000.0"), BigDecimal("50000.0"), BigDecimal("1000000.0"))

    val gratuityTaxExemptCeiling: BigDecimal
        get() = getSanitizedBigDecimal(KEY_GRATUITY_TAX_EXEMPT_CEILING, BigDecimal("2000000.0"), BigDecimal("500000.0"), BigDecimal("10000000.0"))

    val gratuityMinServiceYears: Int
        get() = getSanitizedBigDecimal(KEY_GRATUITY_MIN_SERVICE_YEARS, BigDecimal("5.0"), BigDecimal("1.0"), BigDecimal("20.0")).toInt()

    val gratuityRuleExplanation: String
        get() = getString(KEY_GRATUITY_RULE_EXPLANATION)

    val ltcgEquityRate: BigDecimal
        get() = getSanitizedBigDecimal(KEY_LTCG_EQUITY_RATE, BigDecimal("12.5"), BigDecimal("0.0"), BigDecimal("50.0"))

    val ltcgExemptionLimit: BigDecimal
        get() = getSanitizedBigDecimal(KEY_LTCG_EXEMPTION_LIMIT, BigDecimal("125000.0"), BigDecimal("0.0"), BigDecimal("1000000.0"))

    val cessRate: BigDecimal
        get() = getSanitizedBigDecimal(KEY_CESS_RATE, BigDecimal("4.0"), BigDecimal("0.0"), BigDecimal("15.0"))

    val seniorCitizenRdBonus: BigDecimal
        get() = getSanitizedBigDecimal(KEY_SENIOR_CITIZEN_RD_BONUS, BigDecimal("0.50"), BigDecimal("0.0"), BigDecimal("5.0"))

    val rdTdsThresholdGeneral: BigDecimal
        get() = getSanitizedBigDecimal(KEY_RD_TDS_THRESHOLD_GENERAL, BigDecimal("40000.0"), BigDecimal("10000.0"), BigDecimal("200000.0"))

    val rdTdsThresholdSenior: BigDecimal
        get() = getSanitizedBigDecimal(KEY_RD_TDS_THRESHOLD_SENIOR, BigDecimal("50000.0"), BigDecimal("10000.0"), BigDecimal("200000.0"))

    val pfContributionPercent: BigDecimal
        get() = getSanitizedBigDecimal(KEY_PF_CONTRIBUTION_PERCENT, BigDecimal("12.0"), BigDecimal("0.0"), BigDecimal("30.0"))

    val pfWageCeiling: BigDecimal
        get() = getSanitizedBigDecimal(KEY_PF_WAGE_CEILING, BigDecimal("15000.0"), BigDecimal("5000.0"), BigDecimal("50000.0"))

    val gratuityFactorPercent: BigDecimal
        get() = getSanitizedBigDecimal(KEY_GRATUITY_FACTOR_PERCENT, BigDecimal("4.81"), BigDecimal("1.0"), BigDecimal("15.0"))

    val stdDeductionNewRegime: BigDecimal
        get() = getSanitizedBigDecimal(KEY_STD_DEDUCTION_NEW_REGIME, BigDecimal("75000.0"), BigDecimal("0.0"), BigDecimal("200000.0"))

    val stdDeductionOldRegime: BigDecimal
        get() = getSanitizedBigDecimal(KEY_STD_DEDUCTION_OLD_REGIME, BigDecimal("50000.0"), BigDecimal("0.0"), BigDecimal("200000.0"))

    // Direct Accessors for New Regime Slabs & Rebate
    val newRegimeRebateLimit87A: BigDecimal
        get() = getSanitizedBigDecimal(KEY_NEW_REGIME_REBATE_87A, BigDecimal("1200000.0"), BigDecimal("0.0"), BigDecimal("2500000.0"))

    val newRegimeSlab1Cap: BigDecimal
        get() = getSanitizedBigDecimal(KEY_NEW_REGIME_SLAB_1_CAP, BigDecimal("400000.0"), BigDecimal("200000.0"), BigDecimal("600000.0"))
    val newRegimeSlab1Rate: BigDecimal
        get() = getSanitizedBigDecimal(KEY_NEW_REGIME_SLAB_1_RATE, BigDecimal("5.0"), BigDecimal("0.0"), BigDecimal("20.0"))

    val newRegimeSlab2Cap: BigDecimal
        get() = getSanitizedBigDecimal(KEY_NEW_REGIME_SLAB_2_CAP, BigDecimal("800000.0"), BigDecimal("400000.0"), BigDecimal("1000000.0"))
    val newRegimeSlab2Rate: BigDecimal
        get() = getSanitizedBigDecimal(KEY_NEW_REGIME_SLAB_2_RATE, BigDecimal("10.0"), BigDecimal("0.0"), BigDecimal("25.0"))

    val newRegimeSlab3Cap: BigDecimal
        get() = getSanitizedBigDecimal(KEY_NEW_REGIME_SLAB_3_CAP, BigDecimal("1200000.0"), BigDecimal("800000.0"), BigDecimal("1500000.0"))
    val newRegimeSlab3Rate: BigDecimal
        get() = getSanitizedBigDecimal(KEY_NEW_REGIME_SLAB_3_RATE, BigDecimal("15.0"), BigDecimal("0.0"), BigDecimal("30.0"))

    val newRegimeSlab4Cap: BigDecimal
        get() = getSanitizedBigDecimal(KEY_NEW_REGIME_SLAB_4_CAP, BigDecimal("1600000.0"), BigDecimal("1200000.0"), BigDecimal("2000000.0"))
    val newRegimeSlab4Rate: BigDecimal
        get() = getSanitizedBigDecimal(KEY_NEW_REGIME_SLAB_4_RATE, BigDecimal("20.0"), BigDecimal("0.0"), BigDecimal("35.0"))

    val newRegimeSlab5Cap: BigDecimal
        get() = getSanitizedBigDecimal(KEY_NEW_REGIME_SLAB_5_CAP, BigDecimal("2000000.0"), BigDecimal("1600000.0"), BigDecimal("2500000.0"))
    val newRegimeSlab5Rate: BigDecimal
        get() = getSanitizedBigDecimal(KEY_NEW_REGIME_SLAB_5_RATE, BigDecimal("25.0"), BigDecimal("0.0"), BigDecimal("40.0"))

    val newRegimeSlab6Rate: BigDecimal
        get() = getSanitizedBigDecimal(KEY_NEW_REGIME_SLAB_6_RATE, BigDecimal("30.0"), BigDecimal("0.0"), BigDecimal("45.0"))

    // Direct Accessors for Old Regime Slabs & Rebate
    val oldRegimeRebateLimit87A: BigDecimal
        get() = getSanitizedBigDecimal(KEY_OLD_REGIME_REBATE_87A, BigDecimal("500000.0"), BigDecimal("0.0"), BigDecimal("1000000.0"))

    val oldRegimeSlab1Cap: BigDecimal
        get() = getSanitizedBigDecimal(KEY_OLD_REGIME_SLAB_1_CAP, BigDecimal("250000.0"), BigDecimal("100000.0"), BigDecimal("400000.0"))
    val oldRegimeSlab1Rate: BigDecimal
        get() = getSanitizedBigDecimal(KEY_OLD_REGIME_SLAB_1_RATE, BigDecimal("5.0"), BigDecimal("0.0"), BigDecimal("20.0"))

    val oldRegimeSlab2Cap: BigDecimal
        get() = getSanitizedBigDecimal(KEY_OLD_REGIME_SLAB_2_CAP, BigDecimal("500000.0"), BigDecimal("300000.0"), BigDecimal("800000.0"))
    val oldRegimeSlab2Rate: BigDecimal
        get() = getSanitizedBigDecimal(KEY_OLD_REGIME_SLAB_2_RATE, BigDecimal("20.0"), BigDecimal("0.0"), BigDecimal("35.0"))

    val oldRegimeSlab3Rate: BigDecimal
        get() = getSanitizedBigDecimal(KEY_OLD_REGIME_SLAB_3_RATE, BigDecimal("30.0"), BigDecimal("0.0"), BigDecimal("45.0"))

    // Direct Accessors for State Professional Tax
    fun getProfessionalTaxAnnual(stateName: String): BigDecimal {
        return when (stateName.uppercase()) {
            "MAHARASHTRA" -> getSanitizedBigDecimal(KEY_PT_MAHARASHTRA_ANNUAL, BigDecimal("2500.0"), BigDecimal.ZERO, BigDecimal("5000.0"))
            "KARNATAKA" -> getSanitizedBigDecimal(KEY_PT_KARNATAKA_ANNUAL, BigDecimal("2400.0"), BigDecimal.ZERO, BigDecimal("5000.0"))
            "WEST_BENGAL", "WEST BENGAL" -> getSanitizedBigDecimal(KEY_PT_WEST_BENGAL_ANNUAL, BigDecimal("2400.0"), BigDecimal.ZERO, BigDecimal("5000.0"))
            "TELANGANA", "ANDHRA_PRADESH", "AP" -> getSanitizedBigDecimal(KEY_PT_TELANGANA_ANNUAL, BigDecimal("2400.0"), BigDecimal.ZERO, BigDecimal("5000.0"))
            "GUJARAT" -> getSanitizedBigDecimal(KEY_PT_GUJARAT_ANNUAL, BigDecimal("2400.0"), BigDecimal.ZERO, BigDecimal("5000.0"))
            "TAMIL_NADU", "TAMIL NADU" -> getSanitizedBigDecimal(KEY_PT_TAMIL_NADU_ANNUAL, BigDecimal("2500.0"), BigDecimal.ZERO, BigDecimal("5000.0"))
            else -> BigDecimal.ZERO
        }
    }

    /**
     * Parses per-tax-year Remote Config JSON keys with strict boundary sanitization
     * and fallback to TaxSlabConfig as mandated by the Income-tax Act, 2025.
     */
    fun getTaxConfig(financialYear: String): TaxConfigYear {
        val fallback = TaxSlabConfig.getFallbackConfig(financialYear)
        val rc = remoteConfigInstance ?: return fallback
        val key = if (financialYear.contains("2026")) KEY_TAX_CONFIG_2026_27 else KEY_TAX_CONFIG_2025_26
        val jsonStr = try {
            rc.getString(key).takeIf { it.isNotBlank() } ?: (DEFAULTS[key] as? String)
        } catch (_: Throwable) {
            null
        }

        if (jsonStr.isNullOrBlank() || jsonStr == DEFAULTS[key]) return fallback

        return try {
            val json = org.json.JSONObject(jsonStr)
            val stdNew = BigDecimal(json.optDouble("standard_deduction_new", 75000.0)).coerceIn(BigDecimal("50000.0"), BigDecimal("150000.0"))
            val stdOld = BigDecimal(json.optDouble("standard_deduction_old", 50000.0)).coerceIn(BigDecimal("40000.0"), BigDecimal("100000.0"))
            val rebateNew = BigDecimal(json.optDouble("rebate_limit_new", 1200000.0)).coerceIn(BigDecimal("700000.0"), BigDecimal("2000000.0"))
            val rebateOld = BigDecimal(json.optDouble("rebate_limit_old", 500000.0)).coerceIn(BigDecimal("300000.0"), BigDecimal("1000000.0"))
            val cess = BigDecimal(json.optDouble("cess_rate", 4.0)).coerceIn(BigDecimal("1.0"), BigDecimal("10.0"))

            val newSlabsJson = json.optJSONArray("new_slabs")
            val newSlabs = if (newSlabsJson != null && newSlabsJson.length() > 0) {
                val list = mutableListOf<TaxSlabEntry>()
                for (i in 0 until newSlabsJson.length()) {
                    val item = newSlabsJson.getJSONObject(i)
                    val cap = if (item.isNull("cap")) null else BigDecimal(item.getDouble("cap"))
                    val rate = BigDecimal(item.getDouble("rate"))
                    list.add(TaxSlabEntry(cap, rate, "Slab ${i + 1} (${rate}%)"))
                }
                list
            } else fallback.newRegimeSlabs

            val oldSlabsJson = json.optJSONArray("old_slabs")
            val oldSlabs = if (oldSlabsJson != null && oldSlabsJson.length() > 0) {
                val list = mutableListOf<TaxSlabEntry>()
                for (i in 0 until oldSlabsJson.length()) {
                    val item = oldSlabsJson.getJSONObject(i)
                    val cap = if (item.isNull("cap")) null else BigDecimal(item.getDouble("cap"))
                    val rate = BigDecimal(item.getDouble("rate"))
                    list.add(TaxSlabEntry(cap, rate, "Old Slab ${i + 1} (${rate}%)"))
                }
                list
            } else fallback.oldRegimeSlabs

            val surchargeJson = json.optJSONArray("surcharge")
            val surchargeTiers = if (surchargeJson != null && surchargeJson.length() > 0) {
                val list = mutableListOf<SurchargeTier>()
                for (i in 0 until surchargeJson.length()) {
                    val item = surchargeJson.getJSONObject(i)
                    val threshold = BigDecimal(item.getDouble("threshold"))
                    val rate = BigDecimal(item.getDouble("rate"))
                    list.add(SurchargeTier(threshold, rate))
                }
                list
            } else fallback.surchargeTiers

            TaxConfigYear(
                taxYearLabel = fallback.taxYearLabel,
                financialYear = fallback.financialYear,
                actCitation = fallback.actCitation,
                standardDeductionNewRegime = stdNew,
                standardDeductionOldRegime = stdOld,
                rebateLimitNewRegime87A = rebateNew,
                rebateLimitOldRegime87A = rebateOld,
                newRegimeSlabs = newSlabs,
                oldRegimeSlabs = oldSlabs,
                surchargeTiers = surchargeTiers,
                cessRatePercent = cess
            )
        } catch (e: Throwable) {
            safeLogW(TAG, "Failed to parse tax config JSON from Remote Config for $financialYear: ${e.message}")
            fallback
        }
    }

    val defaultGstSchedule: List<GstScheduleEntry> = listOf(
        GstScheduleEntry(effectiveFrom = "2025-09-22", rates = listOf(0.0, 3.0, 5.0, 18.0, 40.0)),
        GstScheduleEntry(effectiveFrom = "2017-07-01", effectiveTo = "2025-09-21", rates = listOf(0.0, 3.0, 5.0, 12.0, 18.0, 28.0))
    )

    fun getGstRateSchedule(): List<GstScheduleEntry> {
        val rc = remoteConfigInstance ?: return defaultGstSchedule
        val jsonStr = try {
            rc.getString(KEY_GST_RATE_SCHEDULE).takeIf { it.isNotBlank() }
                ?: (DEFAULTS[KEY_GST_RATE_SCHEDULE] as? String)
        } catch (_: Throwable) {
            null
        } ?: return defaultGstSchedule

        if (jsonStr == DEFAULTS[KEY_GST_RATE_SCHEDULE]) return defaultGstSchedule

        return try {
            val jsonArray = org.json.JSONArray(jsonStr)
            val list = mutableListOf<GstScheduleEntry>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val from = obj.getString("effective_from")
                val to = if (obj.has("effective_to") && !obj.isNull("effective_to")) obj.getString("effective_to") else null
                val ratesArray = obj.getJSONArray("rates")
                val ratesList = mutableListOf<Double>()
                for (j in 0 until ratesArray.length()) {
                    ratesList.add(ratesArray.getDouble(j))
                }
                list.add(GstScheduleEntry(effectiveFrom = from, effectiveTo = to, rates = ratesList))
            }
            if (list.isNotEmpty()) list else defaultGstSchedule
        } catch (e: Throwable) {
            safeLogW(TAG, "Malformed gst_rate_schedule JSON; using in-app defaults: ${e.message}")
            defaultGstSchedule
        }
    }

    fun getGstRatesForDate(dateStr: String?): List<Double> {
        val schedule = getGstRateSchedule()
        if (dateStr.isNullOrBlank()) {
            return schedule.firstOrNull { it.effectiveTo == null }?.rates
                ?: schedule.firstOrNull()?.rates
                ?: listOf(0.0, 3.0, 5.0, 18.0, 40.0)
        }
        val trimmedDate = dateStr.trim()
        val matched = schedule.firstOrNull { entry ->
            val afterFrom = trimmedDate >= entry.effectiveFrom
            val beforeTo = entry.effectiveTo == null || trimmedDate <= entry.effectiveTo
            afterFrom && beforeTo
        }
        return matched?.rates ?: schedule.firstOrNull()?.rates ?: listOf(0.0, 3.0, 5.0, 18.0, 40.0)
    }

    val gstRateGold: BigDecimal
        get() = getSanitizedBigDecimal(KEY_GST_GOLD_RATE, BigDecimal("3.0"), BigDecimal("0.0"), BigDecimal("28.0"))

    val gstRateJobWork: BigDecimal
        get() = getSanitizedBigDecimal(KEY_GST_JOB_WORK_RATE, BigDecimal("5.0"), BigDecimal("0.0"), BigDecimal("28.0"))

    val bisHallmarkingFeeInr: BigDecimal
        get() = getSanitizedBigDecimal(KEY_BIS_HALLMARKING_FEE_INR, BigDecimal("45.0"), BigDecimal("0.0"), BigDecimal("500.0"))

    val gstRateServices: BigDecimal
        get() = getSanitizedBigDecimal(KEY_GST_SERVICES_RATE, BigDecimal("18.0"), BigDecimal("0.0"), BigDecimal("40.0"))
}

data class GstScheduleEntry(
    val effectiveFrom: String,
    val effectiveTo: String? = null,
    val rates: List<Double>
)
