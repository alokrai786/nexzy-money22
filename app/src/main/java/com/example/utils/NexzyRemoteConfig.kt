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

        KEY_TAX_CONFIG_2026_27 to """{"schema_version":2,"config_version":"2026.27.1","financial_year":"2026-27","assessment_year":"2027-28","effective_from":"2026-04-01","effective_until":"2027-03-31","source_url":"https://incometaxindia.gov.in/","standard_deduction_new":"75000.00","standard_deduction_old":"50000.00","rebate_limit_new":"1200000.00","rebate_max_amount_new":"60000.00","rebate_marginal_relief_new":true,"rebate_limit_old":"500000.00","rebate_max_amount_old":"12500.00","rebate_marginal_relief_old":false,"cess_rate":"4.0","new_slabs":[{"cap":"400000.00","rate":"0.0"},{"cap":"800000.00","rate":"5.0"},{"cap":"1200000.00","rate":"10.0"},{"cap":"1600000.00","rate":"15.0"},{"cap":"2000000.00","rate":"20.0"},{"cap":"2400000.00","rate":"25.0"},{"cap":null,"rate":"30.0"}],"old_slabs":[{"cap":"250000.00","rate":"0.0"},{"cap":"500000.00","rate":"5.0"},{"cap":"1000000.00","rate":"20.0"},{"cap":null,"rate":"30.0"}],"old_senior_slabs":[{"cap":"300000.00","rate":"0.0"},{"cap":"500000.00","rate":"5.0"},{"cap":"1000000.00","rate":"20.0"},{"cap":null,"rate":"30.0"}],"old_super_senior_slabs":[{"cap":"500000.00","rate":"0.0"},{"cap":"1000000.00","rate":"20.0"},{"cap":null,"rate":"30.0"}],"surcharge":[{"threshold":"5000000.00","rate":"10.0"},{"threshold":"10000000.00","rate":"15.0"},{"threshold":"20000000.00","rate":"25.0"}],"old_surcharge":[{"threshold":"5000000.00","rate":"10.0"},{"threshold":"10000000.00","rate":"15.0"},{"threshold":"20000000.00","rate":"25.0"},{"threshold":"50000000.00","rate":"37.0"}],"deduction_limits":{"max_80c":"150000.00","max_80d_self_general":"25000.00","max_80d_self_senior":"50000.00","max_80d_parents_general":"25000.00","max_80d_parents_senior":"50000.00","max_80ccd1b":"50000.00","employer_nps_80ccd2_new_pct":"14.0","employer_nps_80ccd2_old_pvt_pct":"10.0","employer_nps_80ccd2_old_govt_pct":"14.0","max_24b_self_occupied":"200000.00","max_hp_loss_old":"200000.00","max_80tta":"10000.00","max_80ttb":"50000.00"},"capital_gains_rates":{"equity_stcg_pct":"20.0","equity_ltcg_pct":"12.5","equity_ltcg_exemption":"125000.00","special_cg_surcharge_cap_pct":"15.0"}}""",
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
        return if (financialYear.contains("2026")) {
            getValidatedCurrentTaxConfig().config
        } else {
            val fallback = TaxSlabConfig.getFallbackConfig(financialYear)
            val rc = remoteConfigInstance ?: return fallback
            val jsonStr = try {
                rc.getString(KEY_TAX_CONFIG_2025_26).takeIf { it.isNotBlank() } ?: (DEFAULTS[KEY_TAX_CONFIG_2025_26] as? String)
            } catch (_: Throwable) {
                null
            }
            if (jsonStr.isNullOrBlank() || jsonStr == DEFAULTS[KEY_TAX_CONFIG_2025_26]) return fallback
            parseAndValidateTaxConfigJson(jsonStr, fallback, expectedFinancialYear = fallback.financialYear).config
        }
    }

    /**
     * Authoritative loader for the currently supported Indian tax year (FY 2026-27 / AY 2027-28).
     * Always enforces schema version, financial year alignment, monotonic slabs/surcharges,
     * BigDecimal parsing, and safe fallback to TaxSlabConfig.CONFIG_2026_27 on any error.
     */
    fun getValidatedCurrentTaxConfig(rawJsonOverride: String? = null): TaxConfigLoadResult {
        val fallback = TaxSlabConfig.getCurrentYearConfig()
        val rawJson = when {
            rawJsonOverride != null -> rawJsonOverride.trim()
            else -> {
                val rc = remoteConfigInstance
                val fetched = try {
                    rc?.getString(KEY_TAX_CONFIG_2026_27)?.trim()
                } catch (_: Throwable) {
                    null
                }
                if (fetched.isNullOrBlank() || fetched == DEFAULTS[KEY_TAX_CONFIG_2026_27]) {
                    return TaxConfigLoadResult(
                        config = fallback,
                        source = "BUNDLED_STATUTORY_FALLBACK",
                        isFallbackUsed = true,
                        validationNotice = null
                    )
                }
                fetched
            }
        }

        if (rawJson.isBlank()) {
            return TaxConfigLoadResult(
                config = fallback,
                source = "BUNDLED_STATUTORY_FALLBACK",
                isFallbackUsed = true,
                validationNotice = "Remote tax config was empty; using bundled FY 2026-27 statutory rules."
            )
        }

        return parseAndValidateTaxConfigJson(
            jsonStr = rawJson,
            fallback = fallback,
            expectedFinancialYear = TaxSlabConfig.CURRENT_FINANCIAL_YEAR
        )
    }

    private fun parseAndValidateTaxConfigJson(
        jsonStr: String,
        fallback: TaxConfigYear,
        expectedFinancialYear: String
    ): TaxConfigLoadResult {
        return try {
            val root = SimpleJsonParser(jsonStr).parseObject()

            if (root.containsKey("schema_version") && root["schema_version"] != null) {
                val schemaVersion = parseJsonInt(root["schema_version"]) ?: -1
                if (schemaVersion != TaxSlabConfig.SUPPORTED_SCHEMA_VERSION) {
                    val msg = "Tax config schema_version=$schemaVersion != supported ${TaxSlabConfig.SUPPORTED_SCHEMA_VERSION}; reverted to statutory fallback."
                    safeLogW(TAG, msg)
                    return TaxConfigLoadResult(fallback, "BUNDLED_STATUTORY_FALLBACK", true, msg)
                }
            }

            if (root.containsKey("financial_year") && root["financial_year"] != null) {
                val fy = (root["financial_year"] as? String)?.trim() ?: root["financial_year"].toString().trim()
                if (fy != expectedFinancialYear) {
                    val msg = "Tax config financial_year='$fy' does not match active '$expectedFinancialYear'; reverted to statutory fallback."
                    safeLogW(TAG, msg)
                    return TaxConfigLoadResult(fallback, "BUNDLED_STATUTORY_FALLBACK", true, msg)
                }
            }

            val configVersion = optJsonString(root, "config_version", fallback.configVersion)
            val assessmentYear = optJsonString(root, "assessment_year", fallback.assessmentYear)
            val effectiveFrom = optJsonString(root, "effective_from", fallback.effectiveFrom)
            val effectiveUntil = optJsonString(root, "effective_until", fallback.effectiveUntil)
            val sourceUrl = optJsonString(root, "source_url", fallback.sourceUrl)

            val stdNew = parseJsonBigDecimal(root, "standard_deduction_new", fallback.standardDeductionNewRegime, BigDecimal.ZERO, BigDecimal("200000.00"))
                ?: return fallbackResult(fallback, "Invalid standard_deduction_new in remote config.")
            val stdOld = parseJsonBigDecimal(root, "standard_deduction_old", fallback.standardDeductionOldRegime, BigDecimal.ZERO, BigDecimal("200000.00"))
                ?: return fallbackResult(fallback, "Invalid standard_deduction_old in remote config.")

            val rebateNew = parseJsonBigDecimal(root, "rebate_limit_new", fallback.rebateLimitNewRegime87A, BigDecimal.ZERO, BigDecimal("3000000.00"))
                ?: return fallbackResult(fallback, "Invalid rebate_limit_new in remote config.")
            val rebateMaxNew = parseJsonBigDecimal(root, "rebate_max_amount_new", fallback.rebateMaxAmountNewRegime87A, BigDecimal.ZERO, BigDecimal("200000.00"))
                ?: return fallbackResult(fallback, "Invalid rebate_max_amount_new in remote config.")
            val rebateMrNew = optJsonBoolean(root, "rebate_marginal_relief_new", fallback.rebateMarginalReliefNewRegime)

            val rebateOld = parseJsonBigDecimal(root, "rebate_limit_old", fallback.rebateLimitOldRegime87A, BigDecimal.ZERO, BigDecimal("1500000.00"))
                ?: return fallbackResult(fallback, "Invalid rebate_limit_old in remote config.")
            val rebateMaxOld = parseJsonBigDecimal(root, "rebate_max_amount_old", fallback.rebateMaxAmountOldRegime87A, BigDecimal.ZERO, BigDecimal("100000.00"))
                ?: return fallbackResult(fallback, "Invalid rebate_max_amount_old in remote config.")
            val rebateMrOld = optJsonBoolean(root, "rebate_marginal_relief_old", fallback.rebateMarginalReliefOldRegime)

            val cess = parseJsonBigDecimal(root, "cess_rate", fallback.cessRatePercent, BigDecimal.ZERO, BigDecimal("15.0"))
                ?: return fallbackResult(fallback, "Invalid cess_rate in remote config.")

            val newSlabs = if (root.containsKey("new_slabs")) {
                parseValidatedSlabs(root["new_slabs"] as? List<*>, "New Slab")
                    ?: return fallbackResult(fallback, "Malformed or non-monotonic new_slabs in remote config.")
            } else fallback.newRegimeSlabs

            val oldSlabs = if (root.containsKey("old_slabs")) {
                parseValidatedSlabs(root["old_slabs"] as? List<*>, "Old Slab")
                    ?: return fallbackResult(fallback, "Malformed or non-monotonic old_slabs in remote config.")
            } else fallback.oldRegimeSlabs

            val oldSeniorSlabs = if (root.containsKey("old_senior_slabs")) {
                parseValidatedSlabs(root["old_senior_slabs"] as? List<*>, "Old Senior Slab")
                    ?: return fallbackResult(fallback, "Malformed or non-monotonic old_senior_slabs in remote config.")
            } else fallback.oldRegimeSeniorSlabs

            val oldSuperSeniorSlabs = if (root.containsKey("old_super_senior_slabs")) {
                parseValidatedSlabs(root["old_super_senior_slabs"] as? List<*>, "Old Super Senior Slab")
                    ?: return fallbackResult(fallback, "Malformed or non-monotonic old_super_senior_slabs in remote config.")
            } else fallback.oldRegimeSuperSeniorSlabs

            val surchargeTiers = if (root.containsKey("surcharge")) {
                parseValidatedSurcharges(root["surcharge"] as? List<*>)
                    ?: return fallbackResult(fallback, "Malformed or non-monotonic surcharge tiers in remote config.")
            } else fallback.surchargeTiers

            val oldSurchargeTiers = if (root.containsKey("old_surcharge")) {
                parseValidatedSurcharges(root["old_surcharge"] as? List<*>)
                    ?: return fallbackResult(fallback, "Malformed or non-monotonic old_surcharge tiers in remote config.")
            } else fallback.oldRegimeSurchargeTiers

            val deductionLimitsObj = root["deduction_limits"]
            if (root.containsKey("deduction_limits") && deductionLimitsObj != null && deductionLimitsObj !is Map<*, *>) {
                return fallbackResult(fallback, "Invalid deduction_limits in remote config.")
            }
            val deductionLimits = parseDeductionLimits(deductionLimitsObj as? Map<*, *>, fallback.deductionLimits)
                ?: return fallbackResult(fallback, "Invalid deduction_limits in remote config.")

            val cgRatesObj = root["capital_gains_rates"]
            if (root.containsKey("capital_gains_rates") && cgRatesObj != null && cgRatesObj !is Map<*, *>) {
                return fallbackResult(fallback, "Invalid capital_gains_rates in remote config.")
            }
            val capitalGainsRates = parseCapitalGainsRates(cgRatesObj as? Map<*, *>, fallback.capitalGainsRates)
                ?: return fallbackResult(fallback, "Invalid capital_gains_rates in remote config.")

            val parsed = fallback.copy(
                schemaVersion = TaxSlabConfig.SUPPORTED_SCHEMA_VERSION,
                configVersion = configVersion,
                financialYear = expectedFinancialYear,
                assessmentYear = assessmentYear,
                effectiveFrom = effectiveFrom,
                effectiveUntil = effectiveUntil,
                sourceUrl = sourceUrl,
                standardDeductionNewRegime = stdNew,
                standardDeductionOldRegime = stdOld,
                rebateLimitNewRegime87A = rebateNew,
                rebateMaxAmountNewRegime87A = rebateMaxNew,
                rebateMarginalReliefNewRegime = rebateMrNew,
                rebateLimitOldRegime87A = rebateOld,
                rebateMaxAmountOldRegime87A = rebateMaxOld,
                rebateMarginalReliefOldRegime = rebateMrOld,
                newRegimeSlabs = newSlabs,
                oldRegimeSlabs = oldSlabs,
                oldRegimeSeniorSlabs = oldSeniorSlabs,
                oldRegimeSuperSeniorSlabs = oldSuperSeniorSlabs,
                surchargeTiers = surchargeTiers,
                oldRegimeSurchargeTiers = oldSurchargeTiers,
                cessRatePercent = cess,
                deductionLimits = deductionLimits,
                capitalGainsRates = capitalGainsRates
            )

            TaxConfigLoadResult(
                config = parsed,
                source = "REMOTE_CONFIG_VALIDATED",
                isFallbackUsed = false,
                validationNotice = null
            )
        } catch (e: Throwable) {
            val msg = "Failed to parse tax config JSON ($expectedFinancialYear): ${e.message}"
            safeLogW(TAG, msg)
            fallbackResult(fallback, msg)
        }
    }

    private fun fallbackResult(fallback: TaxConfigYear, reason: String): TaxConfigLoadResult {
        safeLogW(TAG, reason)
        return TaxConfigLoadResult(
            config = fallback,
            source = "BUNDLED_STATUTORY_FALLBACK",
            isFallbackUsed = true,
            validationNotice = reason
        )
    }

    private fun optJsonString(obj: Map<*, *>, key: String, defaultVal: String): String {
        val value = obj[key] ?: return defaultVal
        val str = value.toString().trim()
        return str.ifBlank { defaultVal }
    }

    private fun optJsonBoolean(obj: Map<*, *>, key: String, defaultVal: Boolean): Boolean {
        val value = obj[key] ?: return defaultVal
        return when (value) {
            is Boolean -> value
            is String -> value.trim().lowercase().let {
                when (it) {
                    "true" -> true
                    "false" -> false
                    else -> defaultVal
                }
            }
            else -> defaultVal
        }
    }

    private fun parseJsonInt(value: Any?): Int? {
        return when (value) {
            is JsonNumber -> value.raw.toBigDecimalOrNull()?.takeIf { it.stripTrailingZeros().scale() <= 0 }?.toInt()
            is Number -> value.toInt()
            is String -> value.trim().toIntOrNull()
            else -> null
        }
    }

    private fun valueToBigDecimalOrNull(value: Any?): BigDecimal? {
        return when (value) {
            null -> null
            is JsonNumber -> value.raw.toBigDecimalOrNull()
            is BigDecimal -> value
            is Number -> value.toString().toBigDecimalOrNull()
            is String -> value.trim().toBigDecimalOrNull()
            else -> null
        }
    }

    private fun parseJsonBigDecimal(
        obj: Map<*, *>,
        key: String,
        defaultVal: BigDecimal,
        min: BigDecimal,
        max: BigDecimal
    ): BigDecimal? {
        if (!obj.containsKey(key) || obj[key] == null) return defaultVal
        val bd = valueToBigDecimalOrNull(obj[key]) ?: return null
        return if (bd in min..max) bd else null
    }

    private fun parseValidatedSlabs(arr: List<*>?, labelPrefix: String): List<TaxSlabEntry>? {
        if (arr == null || arr.size < 2) return null
        val list = mutableListOf<TaxSlabEntry>()
        var previousCap = BigDecimal.ZERO
        for (i in arr.indices) {
            val item = arr[i] as? Map<*, *> ?: return null
            val isLast = i == arr.size - 1
            val rawCapVal = item["cap"]
            val cap: BigDecimal? = if (rawCapVal == null) {
                null
            } else {
                valueToBigDecimalOrNull(rawCapVal) ?: return null
            }
            if (!isLast && (cap == null || cap <= previousCap)) return null
            if (isLast && cap != null) return null // Final slab must be unbounded
            if (cap != null) previousCap = cap

            val rate = valueToBigDecimalOrNull(item["rate"]) ?: return null
            if (rate < BigDecimal.ZERO || rate > BigDecimal("60.0")) return null

            list.add(TaxSlabEntry(cap, rate, "$labelPrefix ${i + 1} (${rate.stripTrailingZeros().toPlainString()}%)"))
        }
        return list
    }

    private fun parseValidatedSurcharges(arr: List<*>?): List<SurchargeTier>? {
        if (arr == null || arr.isEmpty()) return null
        val list = mutableListOf<SurchargeTier>()
        var previousThreshold = BigDecimal.ZERO
        for (i in arr.indices) {
            val item = arr[i] as? Map<*, *> ?: return null
            val threshold = valueToBigDecimalOrNull(item["threshold"]) ?: return null
            val rate = valueToBigDecimalOrNull(item["rate"]) ?: return null
            if (threshold <= previousThreshold) return null
            if (rate < BigDecimal.ZERO || rate > BigDecimal("50.0")) return null
            previousThreshold = threshold
            list.add(SurchargeTier(threshold, rate))
        }
        return list
    }

    private fun parseDeductionLimits(obj: Map<*, *>?, fallback: DeductionLimitsConfig): DeductionLimitsConfig? {
        if (obj == null) return fallback
        val maxCap = BigDecimal("10000000.00")
        val max80C = parseJsonBigDecimal(obj, "max_80c", fallback.max80C, BigDecimal.ZERO, maxCap) ?: return null
        val max80DSelfGen = parseJsonBigDecimal(obj, "max_80d_self_general", fallback.max80DSelfGeneral, BigDecimal.ZERO, maxCap) ?: return null
        val max80DSelfSen = parseJsonBigDecimal(obj, "max_80d_self_senior", fallback.max80DSelfSenior, BigDecimal.ZERO, maxCap) ?: return null
        val max80DParGen = parseJsonBigDecimal(obj, "max_80d_parents_general", fallback.max80DParentsGeneral, BigDecimal.ZERO, maxCap) ?: return null
        val max80DParSen = parseJsonBigDecimal(obj, "max_80d_parents_senior", fallback.max80DParentsSenior, BigDecimal.ZERO, maxCap) ?: return null
        val max80CCD1B = parseJsonBigDecimal(obj, "max_80ccd1b", fallback.max80CCD1B, BigDecimal.ZERO, maxCap) ?: return null
        val pctNew = parseJsonBigDecimal(obj, "employer_nps_80ccd2_new_pct", fallback.employerNps80CCD2RateNewRegimePercent, BigDecimal.ZERO, BigDecimal("30.0")) ?: return null
        val pctOldPvt = parseJsonBigDecimal(obj, "employer_nps_80ccd2_old_pvt_pct", fallback.employerNps80CCD2RateOldRegimePrivatePercent, BigDecimal.ZERO, BigDecimal("30.0")) ?: return null
        val pctOldGovt = parseJsonBigDecimal(obj, "employer_nps_80ccd2_old_govt_pct", fallback.employerNps80CCD2RateOldRegimeGovtPercent, BigDecimal.ZERO, BigDecimal("30.0")) ?: return null
        val max24b = parseJsonBigDecimal(obj, "max_24b_self_occupied", fallback.max24bSelfOccupiedInterest, BigDecimal.ZERO, maxCap) ?: return null
        val maxHpLoss = parseJsonBigDecimal(obj, "max_hp_loss_old", fallback.maxHousePropertyLossSetOffOldRegime, BigDecimal.ZERO, maxCap) ?: return null
        val max80TTA = parseJsonBigDecimal(obj, "max_80tta", fallback.max80TTAGeneralInterest, BigDecimal.ZERO, maxCap) ?: return null
        val max80TTB = parseJsonBigDecimal(obj, "max_80ttb", fallback.max80TTBSeniorInterest, BigDecimal.ZERO, maxCap) ?: return null
        return DeductionLimitsConfig(
            max80C = max80C,
            max80DSelfGeneral = max80DSelfGen,
            max80DSelfSenior = max80DSelfSen,
            max80DParentsGeneral = max80DParGen,
            max80DParentsSenior = max80DParSen,
            max80CCD1B = max80CCD1B,
            employerNps80CCD2RateNewRegimePercent = pctNew,
            employerNps80CCD2RateOldRegimePrivatePercent = pctOldPvt,
            employerNps80CCD2RateOldRegimeGovtPercent = pctOldGovt,
            max24bSelfOccupiedInterest = max24b,
            maxHousePropertyLossSetOffOldRegime = maxHpLoss,
            max80TTAGeneralInterest = max80TTA,
            max80TTBSeniorInterest = max80TTB
        )
    }

    private fun parseCapitalGainsRates(obj: Map<*, *>?, fallback: CapitalGainsSpecialRatesConfig): CapitalGainsSpecialRatesConfig? {
        if (obj == null) return fallback
        val stcg = parseJsonBigDecimal(obj, "equity_stcg_pct", fallback.equityStcgRatePercent, BigDecimal.ZERO, BigDecimal("50.0")) ?: return null
        val ltcg = parseJsonBigDecimal(obj, "equity_ltcg_pct", fallback.equityLtcgRatePercent, BigDecimal.ZERO, BigDecimal("50.0")) ?: return null
        val exempt = parseJsonBigDecimal(obj, "equity_ltcg_exemption", fallback.equityLtcgAnnualExemption, BigDecimal.ZERO, BigDecimal("1000000.00")) ?: return null
        val surchargeCap = parseJsonBigDecimal(obj, "special_cg_surcharge_cap_pct", fallback.specialCapitalGainsSurchargeCapPercent, BigDecimal.ZERO, BigDecimal("37.0")) ?: return null
        return CapitalGainsSpecialRatesConfig(
            equityStcgRatePercent = stcg,
            equityLtcgRatePercent = ltcg,
            equityLtcgAnnualExemption = exempt,
            specialCapitalGainsSurchargeCapPercent = surchargeCap
        )
    }

    private data class JsonNumber(val raw: String) {
        override fun toString(): String = raw
    }

    private class SimpleJsonParser(private val src: String) {
        private var pos = 0

        fun parseObject(): Map<String, Any?> {
            skipWhitespace()
            val obj = readObject()
            skipWhitespace()
            if (pos != src.length) {
                throw IllegalArgumentException("Unexpected trailing JSON content at index $pos")
            }
            return obj
        }

        fun parseArray(): List<Any?> {
            skipWhitespace()
            val arr = readArray()
            skipWhitespace()
            if (pos != src.length) {
                throw IllegalArgumentException("Unexpected trailing JSON content at index $pos")
            }
            return arr
        }

        private fun readValue(): Any? {
            skipWhitespace()
            if (pos >= src.length) throw IllegalArgumentException("Unexpected end of JSON")
            return when (val c = src[pos]) {
                '{' -> readObject()
                '[' -> readArray()
                '"' -> readString()
                't' -> readLiteral("true", true)
                'f' -> readLiteral("false", false)
                'n' -> readLiteral("null", null)
                '-', in '0'..'9' -> readNumber()
                else -> throw IllegalArgumentException("Unexpected character '$c' at index $pos")
            }
        }

        private fun readObject(): Map<String, Any?> {
            expect('{')
            val map = linkedMapOf<String, Any?>()
            skipWhitespace()
            if (peek('}')) {
                pos++
                return map
            }
            while (true) {
                skipWhitespace()
                if (pos >= src.length || src[pos] != '"') {
                    throw IllegalArgumentException("Expected JSON object key string at index $pos")
                }
                val key = readString()
                skipWhitespace()
                expect(':')
                val value = readValue()
                map[key] = value
                skipWhitespace()
                if (peek('}')) {
                    pos++
                    return map
                }
                expect(',')
            }
        }

        private fun readArray(): List<Any?> {
            expect('[')
            val list = mutableListOf<Any?>()
            skipWhitespace()
            if (peek(']')) {
                pos++
                return list
            }
            while (true) {
                list.add(readValue())
                skipWhitespace()
                if (peek(']')) {
                    pos++
                    return list
                }
                expect(',')
            }
        }

        private fun readString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= src.length) throw IllegalArgumentException("Unterminated escape sequence")
                        when (val esc = src[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > src.length) throw IllegalArgumentException("Invalid unicode escape")
                                val hex = src.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> throw IllegalArgumentException("Invalid JSON escape '\\$esc'")
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            throw IllegalArgumentException("Unterminated JSON string")
        }

        private fun readNumber(): JsonNumber {
            val start = pos
            if (src[pos] == '-') pos++
            if (pos >= src.length || !src[pos].isDigit()) {
                throw IllegalArgumentException("Invalid JSON number at index $start")
            }
            while (pos < src.length && src[pos].isDigit()) pos++
            if (pos < src.length && src[pos] == '.') {
                pos++
                if (pos >= src.length || !src[pos].isDigit()) {
                    throw IllegalArgumentException("Invalid JSON fractional number at index $start")
                }
                while (pos < src.length && src[pos].isDigit()) pos++
            }
            if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
                pos++
                if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
                if (pos >= src.length || !src[pos].isDigit()) {
                    throw IllegalArgumentException("Invalid JSON exponent at index $start")
                }
                while (pos < src.length && src[pos].isDigit()) pos++
            }
            return JsonNumber(src.substring(start, pos))
        }

        private fun readLiteral(expected: String, result: Any?): Any? {
            if (!src.startsWith(expected, pos)) {
                throw IllegalArgumentException("Invalid JSON literal at index $pos")
            }
            pos += expected.length
            return result
        }

        private fun skipWhitespace() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }

        private fun peek(expected: Char): Boolean = pos < src.length && src[pos] == expected

        private fun expect(expected: Char) {
            if (pos >= src.length || src[pos] != expected) {
                throw IllegalArgumentException("Expected '$expected' at index $pos")
            }
            pos++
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
            val jsonArray = SimpleJsonParser(jsonStr).parseArray()
            val list = mutableListOf<GstScheduleEntry>()
            for (entry in jsonArray) {
                val obj = entry as? Map<*, *> ?: continue
                val from = obj["effective_from"]?.toString()?.takeIf { it.isNotBlank() } ?: continue
                val to = obj["effective_to"]?.toString()?.takeIf { it.isNotBlank() }
                val ratesArray = obj["rates"] as? List<*> ?: continue
                val ratesList = ratesArray.mapNotNull { valueToBigDecimalOrNull(it)?.toDouble() }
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

data class TaxConfigLoadResult(
    val config: TaxConfigYear,
    val source: String,
    val isFallbackUsed: Boolean,
    val validationNotice: String? = null
)
