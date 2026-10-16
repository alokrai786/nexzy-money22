package com.example.data.local

import com.example.data.local.entity.FinancialRuleEntity

object FinancialRuleSeedData {

    fun getInitialVerifiedRules(): List<FinancialRuleEntity> {
        val now = System.currentTimeMillis()
        return listOf(
            // 1. Income Tax New Regime
            FinancialRuleEntity(
                id = "rule_tax_new_regime_fy24_25",
                ruleKey = "TAX_INCOME_NEW_REGIME",
                category = "TAX_SLAB",
                title = "Income Tax Slabs — New Tax Regime",
                version = 1,
                effectiveDate = "2024-04-01",
                effectiveUntil = "2025-03-31",
                financialYear = "FY 2024-25",
                assessmentYear = "AY 2025-26",
                sourceUrl = "https://incometaxindia.gov.in/Pages/budget-and-bills.aspx",
                sourceAuthority = "Income Tax Dept / Finance Act 2024 (Budget 2024)",
                verificationStatus = "ENACTED",
                lastVerifiedEpochMs = now,
                publishedDate = "2024-07-23",
                isActive = true,
                changeNotes = "Standard deduction increased to ₹75,000 for salaried individuals; Section 87A rebate threshold effectively ₹7.75 Lakhs.",
                contentPayload = """
                {
                  "regime": "NEW",
                  "standardDeduction": 75000,
                  "section87aThreshold": 700000,
                  "section87aMaxRebate": 25000,
                  "cessPercent": 4.0,
                  "slabs": [
                    {"from": 0, "to": 300000, "ratePercent": 0.0},
                    {"from": 300001, "to": 700000, "ratePercent": 5.0},
                    {"from": 700001, "to": 1000000, "ratePercent": 10.0},
                    {"from": 1000001, "to": 1200000, "ratePercent": 15.0},
                    {"from": 1200001, "to": 1500000, "ratePercent": 20.0},
                    {"from": 1500001, "to": null, "ratePercent": 30.0}
                  ]
                }
                """.trimIndent()
            ),

            // 2. Income Tax Old Regime
            FinancialRuleEntity(
                id = "rule_tax_old_regime_fy24_25",
                ruleKey = "TAX_INCOME_OLD_REGIME",
                category = "TAX_SLAB",
                title = "Income Tax Slabs — Old Tax Regime",
                version = 1,
                effectiveDate = "2024-04-01",
                effectiveUntil = "2025-03-31",
                financialYear = "FY 2024-25",
                assessmentYear = "AY 2025-26",
                sourceUrl = "https://incometaxindia.gov.in",
                sourceAuthority = "CBDT / Income Tax Act 1961",
                verificationStatus = "ENACTED",
                lastVerifiedEpochMs = now,
                publishedDate = "2024-04-01",
                isActive = true,
                changeNotes = "Retains 80C, 80D, 24(b) Home loan interest deduction up to ₹2 Lakhs, and HRA exemption under Section 10(13A).",
                contentPayload = """
                {
                  "regime": "OLD",
                  "standardDeduction": 50000,
                  "section80cLimit": 150000,
                  "section80dLimit": 25000,
                  "section80dSeniorLimit": 50000,
                  "section24bHomeLoanInterestLimit": 200000,
                  "cessPercent": 4.0,
                  "slabs": [
                    {"from": 0, "to": 250000, "ratePercent": 0.0},
                    {"from": 250001, "to": 500000, "ratePercent": 5.0},
                    {"from": 500001, "to": 1000000, "ratePercent": 20.0},
                    {"from": 1000001, "to": null, "ratePercent": 30.0}
                  ]
                }
                """.trimIndent()
            ),

            // 3. Capital Gains Taxation
            FinancialRuleEntity(
                id = "rule_capital_gains_2024",
                ruleKey = "TAX_CAPITAL_GAINS_RATES",
                category = "TAX_SLAB",
                title = "Capital Gains Tax Rates (Budget 2024 Revised)",
                version = 1,
                effectiveDate = "2024-07-23",
                effectiveUntil = null,
                financialYear = "FY 2024-25",
                assessmentYear = "AY 2025-26",
                sourceUrl = "https://incometaxindia.gov.in/news/budget-2024-capital-gains.pdf",
                sourceAuthority = "Finance Act 2024 / Ministry of Finance",
                verificationStatus = "ENACTED",
                lastVerifiedEpochMs = now,
                publishedDate = "2024-07-23",
                isActive = true,
                changeNotes = "Equity LTCG increased from 10% to 12.5% with exemption limit raised to ₹1.25 Lakhs; Equity STCG increased from 15% to 20%.",
                contentPayload = """
                {
                  "equityStcgPercent": 20.0,
                  "equityLtcgPercent": 12.5,
                  "equityLtcgAnnualExemption": 125000,
                  "unlistedAssetsLtcgPercent": 12.5,
                  "debtMutualFundsTaxation": "Taxed at individual slab rate regardless of holding period"
                }
                """.trimIndent()
            ),

            // 4. RBI Policy Repo Rate
            FinancialRuleEntity(
                id = "rule_rbi_repo_rate",
                ruleKey = "INTEREST_RBI_POLICY_REPO",
                category = "INTEREST_RATE",
                title = "RBI Policy Repo Rate",
                version = 1,
                effectiveDate = "2024-10-09",
                effectiveUntil = null,
                financialYear = "FY 2024-25",
                assessmentYear = null,
                sourceUrl = "https://www.rbi.org.in/Scripts/BS_PressReleaseDisplay.aspx",
                sourceAuthority = "Reserve Bank of India Monetary Policy Committee",
                verificationStatus = "OFFICIALLY_NOTIFIED",
                lastVerifiedEpochMs = now,
                publishedDate = "2024-10-09",
                isActive = true,
                changeNotes = "RBI MPC voted unanimously to keep policy repo rate unchanged at 6.50% with stance shifted to 'Neutral'.",
                contentPayload = """
                {
                  "repoRatePercent": 6.50,
                  "standingDepositFacilitySdfPercent": 6.25,
                  "marginalStandingFacilityMsfPercent": 6.75,
                  "bankRatePercent": 6.75,
                  "reverseRepoRatePercent": 3.35,
                  "monetaryPolicyStance": "Neutral"
                }
                """.trimIndent()
            ),

            // 5. PPF and Small Savings Rates
            FinancialRuleEntity(
                id = "rule_gov_small_savings",
                ruleKey = "INTEREST_GOVT_SMALL_SAVINGS",
                category = "INTEREST_RATE",
                title = "Government Small Savings Schemes Rates",
                version = 1,
                effectiveDate = "2024-10-01",
                effectiveUntil = "2024-12-31",
                financialYear = "FY 2024-25",
                assessmentYear = null,
                sourceUrl = "https://dea.gov.in/notification/small-savings-interest-rates",
                sourceAuthority = "Department of Economic Affairs, Ministry of Finance",
                verificationStatus = "OFFICIALLY_NOTIFIED",
                lastVerifiedEpochMs = now,
                publishedDate = "2024-09-30",
                isActive = true,
                changeNotes = "Rates notified for Q3 FY 2024-25 maintained unchanged across PPF, Sukanya Samriddhi, and SCSS.",
                contentPayload = """
                {
                  "publicProvidentFundPpfPercent": 7.10,
                  "sukanyaSamriddhiYojanaSsyPercent": 8.20,
                  "seniorCitizensSavingsSchemeScssPercent": 8.20,
                  "nationalSavingsCertificateNscPercent": 7.70,
                  "kisanVikasPatraKvpPercent": 7.50,
                  "monthlyIncomeSchemeMisPercent": 7.40,
                  "postOfficeSavingsDepositPercent": 4.00,
                  "postOfficeTimeDeposit1YrPercent": 6.90,
                  "postOfficeTimeDeposit5YrPercent": 7.50
                }
                """.trimIndent()
            ),

            // 6. EPFO Provident Fund Rate & Rules
            FinancialRuleEntity(
                id = "rule_epfo_regulatory_rates",
                ruleKey = "REGULATION_EPFO_RULES",
                category = "REGULATION",
                title = "EPFO Statutory Rates & Wage Ceilings",
                version = 1,
                effectiveDate = "2024-03-01",
                effectiveUntil = null,
                financialYear = "FY 2024-25",
                assessmentYear = null,
                sourceUrl = "https://www.epfindia.gov.in",
                sourceAuthority = "Employees' Provident Fund Organisation (EPFO)",
                verificationStatus = "OFFICIALLY_NOTIFIED",
                lastVerifiedEpochMs = now,
                publishedDate = "2024-03-05",
                isActive = true,
                changeNotes = "Central Board of Trustees ratified 8.25% interest rate for EPF accumulations.",
                contentPayload = """
                {
                  "epfInterestRatePercent": 8.25,
                  "employeeContributionPercent": 12.0,
                  "employerTotalContributionPercent": 12.0,
                  "employerEpfPortionPercent": 3.67,
                  "employerEpsPensionPortionPercent": 8.33,
                  "statutoryWageCeilingInr": 15000,
                  "edliInsuranceCoverMaxInr": 700000,
                  "taxFreeInterestCeilingNonGovtInr": 250000
                }
                """.trimIndent()
            ),

            // 7. Benchmark Retail Bank FD Rates
            FinancialRuleEntity(
                id = "rule_bank_fd_benchmarks",
                ruleKey = "INTEREST_BENCHMARK_BANK_FD",
                category = "INTEREST_RATE",
                title = "Benchmark Major Bank Fixed Deposit Rates",
                version = 1,
                effectiveDate = "2024-10-01",
                effectiveUntil = null,
                financialYear = "FY 2024-25",
                assessmentYear = null,
                sourceUrl = "https://sbi.co.in/web/interest-rates/deposit-rates/retail-domestic-term-deposits",
                sourceAuthority = "Major Indian Commercial Banks (SBI, HDFC, ICICI benchmark)",
                verificationStatus = "VERIFIED",
                lastVerifiedEpochMs = now,
                publishedDate = "2024-10-01",
                isActive = true,
                changeNotes = "Top commercial banks 1-3 year retail term deposits ranging 6.80% - 7.25% p.a.",
                contentPayload = """
                {
                  "sbi1YearTo3YearPercent": 6.80,
                  "sbiSeniorCitizenBonusBps": 50,
                  "hdfc1YearTo3YearPercent": 7.00,
                  "icici1YearTo3YearPercent": 7.00,
                  "specialTenurePeakRatePercent": 7.25,
                  "tdsThresholdNonSeniorInr": 40000,
                  "tdsThresholdSeniorInr": 50000
                }
                """.trimIndent()
            ),

            // 8. Benchmark Floating Home Loan Rates
            FinancialRuleEntity(
                id = "rule_home_loan_benchmark",
                ruleKey = "INTEREST_BENCHMARK_HOME_LOAN",
                category = "INTEREST_RATE",
                title = "Benchmark External Benchmark Linked Home Loan Rates (EBLR)",
                version = 1,
                effectiveDate = "2024-10-01",
                effectiveUntil = null,
                financialYear = "FY 2024-25",
                assessmentYear = null,
                sourceUrl = "https://rbi.org.in/Scripts/NotificationUser.aspx?Id=11685",
                sourceAuthority = "RBI Master Direction on External Benchmark Lending Rates",
                verificationStatus = "VERIFIED",
                lastVerifiedEpochMs = now,
                publishedDate = "2024-10-01",
                isActive = true,
                changeNotes = "Floating home loans pegged directly to RBI Repo Rate plus bank credit spread (8.40% - 9.15%). Prepayment penalty is 0%.",
                contentPayload = """
                {
                  "primeBorrowerMinRatePercent": 8.40,
                  "averageMarketRatePercent": 8.75,
                  "upperBandRatePercent": 9.25,
                  "prepaymentPenaltyFloatingLoans": "0% (Prohibited by RBI)",
                  "resetPeriodicity": "3 Months"
                }
                """.trimIndent()
            ),

            // 9. Crypto & Virtual Digital Assets Taxation
            FinancialRuleEntity(
                id = "rule_vda_crypto_tax",
                ruleKey = "TAX_CRYPTO_VDA_SECTION_115BBH",
                category = "TAX_SLAB",
                title = "Virtual Digital Assets & Crypto Tax Rules (Sec 115BBH & 194S)",
                version = 1,
                effectiveDate = "2022-04-01",
                effectiveUntil = null,
                financialYear = "FY 2024-25",
                assessmentYear = "AY 2025-26",
                sourceUrl = "https://incometaxindia.gov.in/Pages/acts/income-tax-act.aspx",
                sourceAuthority = "Income Tax Department / Section 115BBH & Section 194S",
                verificationStatus = "ENACTED",
                lastVerifiedEpochMs = now,
                publishedDate = "2022-04-01",
                isActive = true,
                changeNotes = "Flat 30% tax on gains from transfer of VDAs; no deduction permitted other than cost of acquisition; 1% TDS on transfer.",
                contentPayload = """
                {
                  "flatTaxRatePercent": 30.0,
                  "cessPercent": 4.0,
                  "effectiveTaxRatePercent": 31.2,
                  "tdsSection194sPercent": 1.0,
                  "lossSetOffPermitted": false,
                  "costOfAcquisitionOnlyDeduction": true
                }
                """.trimIndent()
            )
        )
    }
}
