package com.example.domain.calculator

import com.example.utils.CapitalGainsSpecialRatesConfig
import com.example.utils.NexzyRemoteConfig
import com.example.utils.SurchargeTier
import com.example.utils.TaxConfigLoadResult
import com.example.utils.TaxConfigYear
import com.example.utils.TaxSlabConfig
import com.example.utils.TaxSlabEntry
import java.math.BigDecimal
import java.math.RoundingMode

enum class TaxpayerCategory(val label: String) {
    INDIVIDUAL("Individual"),
    HUF("HUF")
}

enum class ResidentialStatus(val label: String) {
    RESIDENT("Resident"),
    NRI("NRI")
}

enum class AgeBracket(val label: String) {
    BELOW_60("Below 60"),
    SENIOR_60_TO_79("60–79 (Senior)"),
    SUPER_SENIOR_80_PLUS("80+ (Super Senior)")
}

enum class EmploymentType(val label: String) {
    SALARIED("Salaried / Pension"),
    SELF_EMPLOYED("Self-Employed / Business")
}

enum class TaxRegimeChoice(val label: String) {
    NEW("New Regime"),
    OLD("Old Regime")
}

data class IncomeTaxInput(
    val taxpayerCategory: TaxpayerCategory = TaxpayerCategory.INDIVIDUAL,
    val residentialStatus: ResidentialStatus = ResidentialStatus.RESIDENT,
    val ageBracket: AgeBracket = AgeBracket.BELOW_60,
    val employmentType: EmploymentType = EmploymentType.SALARIED,
    val isGovernmentEmployee: Boolean = false,
    val grossSalary: BigDecimal = BigDecimal.ZERO,
    val basicPlusDaAnnual: BigDecimal? = null,
    val otherIncome: BigDecimal = BigDecimal.ZERO,
    val savingsOrDepositInterest: BigDecimal = BigDecimal.ZERO,
    val netLetOutHousePropertyIncome: BigDecimal = BigDecimal.ZERO,
    val selfOccupiedHomeLoanInterest24b: BigDecimal = BigDecimal.ZERO,
    val equityStcg: BigDecimal = BigDecimal.ZERO,
    val equityLtcg: BigDecimal = BigDecimal.ZERO,
    val hraExemption: BigDecimal = BigDecimal.ZERO,
    val deduction80C: BigDecimal = BigDecimal.ZERO,
    val deduction80DSelf: BigDecimal = BigDecimal.ZERO,
    val deduction80DParents: BigDecimal = BigDecimal.ZERO,
    val areParentsSenior: Boolean = false,
    val deduction80CCD1B: BigDecimal = BigDecimal.ZERO,
    val employerNps80CCD2: BigDecimal = BigDecimal.ZERO
)

data class TaxValidationIssue(
    val field: String,
    val message: String
)

data class SlabTaxLine(
    val slabLabel: String,
    val taxableAmount: BigDecimal,
    val ratePercent: BigDecimal,
    val taxAmount: BigDecimal
)

data class RegimeTaxBreakdown(
    val regime: TaxRegimeChoice,
    val grossNormalIncome: BigDecimal,
    val housePropertyNetAdjustment: BigDecimal,
    val housePropertyLossCarriedForward: BigDecimal,
    val standardDeductionApplied: BigDecimal,
    val hraExemptionApplied: BigDecimal,
    val deduction80CApplied: BigDecimal,
    val deduction80DApplied: BigDecimal,
    val deduction80CCD1BApplied: BigDecimal,
    val deduction80CCD2Applied: BigDecimal,
    val deduction80TTAorTTBApplied: BigDecimal,
    val section24bApplied: BigDecimal,
    val totalDeductionsApplied: BigDecimal,
    val normalTaxableIncome: BigDecimal,
    val taxableEquityStcg: BigDecimal,
    val taxableEquityLtcg: BigDecimal,
    val ltcg112AExemptionUsed: BigDecimal,
    val basicExemptionShiftedToCg: BigDecimal,
    val totalTaxableIncome: BigDecimal,
    val slabLines: List<SlabTaxLine>,
    val normalTaxBeforeRebate: BigDecimal,
    val rebate87A: BigDecimal,
    val rebateMarginalRelief87A: BigDecimal,
    val normalTaxAfterRebate: BigDecimal,
    val equityStcgTax: BigDecimal,
    val equityLtcgTax: BigDecimal,
    val totalBasicTaxBeforeSurcharge: BigDecimal,
    val surchargeRateNormalPercent: BigDecimal,
    val surchargeRateSpecialCgPercent: BigDecimal,
    val surchargeBeforeRelief: BigDecimal,
    val surchargeMarginalRelief: BigDecimal,
    val surchargeAfterRelief: BigDecimal,
    val cessAmount: BigDecimal,
    val totalTaxPayable: BigDecimal,
    val totalTaxRoundedToRupee: BigDecimal,
    val effectiveTaxRatePercent: BigDecimal
)

data class BreakEvenDeductionAnalysis(
    val isOldAlreadyOptimalOrEqual: Boolean,
    val isBreakEvenAchievable: Boolean,
    val additionalOldDeductionsNeeded: BigDecimal?,
    val summary: String
)

data class TaxSavingIdeaItem(
    val id: String,
    val sectionCode: String,
    val title: String,
    val eligibilityReason: String,
    val remainingHeadroom: BigDecimal,
    val estimatedTaxSavingOldRegime: BigDecimal,
    val estimatedTaxSavingRecommendedRegime: BigDecimal,
    val applicableRegimeNote: String
)

data class TaxSavingAdvisoryResult(
    val isEligibleForIdeas: Boolean,
    val headline: String,
    val ideas: List<TaxSavingIdeaItem>,
    val layerBStatusNotice: String,
    val disclaimer: String
)

data class IncomeTaxCalculationReport(
    val isValid: Boolean,
    val validationErrors: List<TaxValidationIssue> = emptyList(),
    val config: TaxConfigYear,
    val configSource: String,
    val isFallbackConfigUsed: Boolean,
    val configNotice: String? = null,
    val input: IncomeTaxInput,
    val grossTotalIncomeDeclared: BigDecimal,
    val newRegime: RegimeTaxBreakdown?,
    val oldRegime: RegimeTaxBreakdown?,
    val recommendedRegime: TaxRegimeChoice,
    val taxSavedByRecommended: BigDecimal,
    val recommendationHeadline: String,
    val recommendationExplanation: String,
    val breakEvenAnalysis: BreakEvenDeductionAnalysis?,
    val notes: List<String>
)

/**
 * Dedicated, UI-independent BigDecimal Indian Income Tax computation engine.
 * Supports ONLY the current statutory Indian tax year at launch: FY 2026-27 (AY 2027-28)
 * under the Income-tax Act, 2025 & Finance Act, 2026.
 */
object IncomeTaxEngine {

    private val HUNDRED = BigDecimal("100")
    private val MAX_SINGLE_INPUT = BigDecimal("10000000000.00") // ₹1,000 Crore sanity ceiling
    private val MIN_HP_NET = BigDecimal("-100000000.00") // -₹10 Crore let-out HP floor

    fun validate(input: IncomeTaxInput): List<TaxValidationIssue> {
        val issues = mutableListOf<TaxValidationIssue>()

        fun checkNonNegative(field: String, label: String, value: BigDecimal) {
            if (value < BigDecimal.ZERO) {
                issues.add(TaxValidationIssue(field, "$label cannot be negative."))
            } else if (value > MAX_SINGLE_INPUT) {
                issues.add(TaxValidationIssue(field, "$label exceeds maximum supported limit (₹1,000 Cr)."))
            }
        }

        checkNonNegative("grossSalary", "Gross salary", input.grossSalary)
        if (input.basicPlusDaAnnual != null) {
            checkNonNegative("basicPlusDaAnnual", "Basic + DA", input.basicPlusDaAnnual)
        }
        checkNonNegative("otherIncome", "Other income", input.otherIncome)
        checkNonNegative("savingsOrDepositInterest", "Savings/Deposit interest", input.savingsOrDepositInterest)
        if (input.netLetOutHousePropertyIncome < MIN_HP_NET || input.netLetOutHousePropertyIncome > MAX_SINGLE_INPUT) {
            issues.add(TaxValidationIssue("netLetOutHousePropertyIncome", "Let-out house property income is out of valid range."))
        }
        checkNonNegative("selfOccupiedHomeLoanInterest24b", "Section 24(b) interest", input.selfOccupiedHomeLoanInterest24b)
        checkNonNegative("equityStcg", "Equity STCG", input.equityStcg)
        checkNonNegative("equityLtcg", "Equity LTCG", input.equityLtcg)
        checkNonNegative("hraExemption", "HRA exemption", input.hraExemption)
        checkNonNegative("deduction80C", "Section 80C", input.deduction80C)
        checkNonNegative("deduction80DSelf", "Section 80D (Self)", input.deduction80DSelf)
        checkNonNegative("deduction80DParents", "Section 80D (Parents)", input.deduction80DParents)
        checkNonNegative("deduction80CCD1B", "Section 80CCD(1B)", input.deduction80CCD1B)
        checkNonNegative("employerNps80CCD2", "Employer NPS 80CCD(2)", input.employerNps80CCD2)

        if (input.employmentType == EmploymentType.SALARIED && input.grossSalary >= BigDecimal.ZERO) {
            if (input.hraExemption > input.grossSalary) {
                issues.add(TaxValidationIssue("hraExemption", "HRA exemption cannot exceed gross salary."))
            }
            if (input.basicPlusDaAnnual != null && input.basicPlusDaAnnual > input.grossSalary) {
                issues.add(TaxValidationIssue("basicPlusDaAnnual", "Basic + DA cannot exceed gross salary."))
            }
        }

        return issues
    }

    fun calculate(
        input: IncomeTaxInput,
        configOverride: TaxConfigYear? = null,
        rawRemoteJsonOverride: String? = null
    ): IncomeTaxCalculationReport {
        val configLoad: TaxConfigLoadResult = if (configOverride != null) {
            TaxConfigLoadResult(
                config = configOverride,
                source = "TEST_OR_EXPLICIT_OVERRIDE",
                isFallbackUsed = false
            )
        } else {
            NexzyRemoteConfig.getValidatedCurrentTaxConfig(rawRemoteJsonOverride)
        }
        val config = configLoad.config

        val issues = validate(input)
        val grossTotalDeclared = input.grossSalary
            .add(input.otherIncome)
            .add(input.savingsOrDepositInterest)
            .add(input.netLetOutHousePropertyIncome)
            .add(input.equityStcg)
            .add(input.equityLtcg)
            .setScale(2, RoundingMode.HALF_UP)

        if (issues.isNotEmpty()) {
            return IncomeTaxCalculationReport(
                isValid = false,
                validationErrors = issues,
                config = config,
                configSource = configLoad.source,
                isFallbackConfigUsed = configLoad.isFallbackUsed,
                configNotice = configLoad.validationNotice,
                input = input,
                grossTotalIncomeDeclared = grossTotalDeclared.max(BigDecimal.ZERO),
                newRegime = null,
                oldRegime = null,
                recommendedRegime = TaxRegimeChoice.NEW,
                taxSavedByRecommended = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                recommendationHeadline = "Fix validation issues to compute tax",
                recommendationExplanation = issues.joinToString(" ") { it.message },
                breakEvenAnalysis = null,
                notes = emptyList()
            )
        }

        val newBreakdown = computeRegimeBreakdown(input, TaxRegimeChoice.NEW, config)
        val oldBreakdown = computeRegimeBreakdown(input, TaxRegimeChoice.OLD, config)

        val (recommended, saved) = if (newBreakdown.totalTaxPayable <= oldBreakdown.totalTaxPayable) {
            TaxRegimeChoice.NEW to oldBreakdown.totalTaxPayable.subtract(newBreakdown.totalTaxPayable).setScale(2, RoundingMode.HALF_UP)
        } else {
            TaxRegimeChoice.OLD to newBreakdown.totalTaxPayable.subtract(oldBreakdown.totalTaxPayable).setScale(2, RoundingMode.HALF_UP)
        }

        val breakEven = computeBreakEvenOldDeductions(input, config, newBreakdown, oldBreakdown)

        val headline = when {
            saved.compareTo(BigDecimal.ZERO) == 0 ->
                "Both Regimes Result in Equal Tax (${formatCurrencyBrief(newBreakdown.totalTaxPayable)})"
            recommended == TaxRegimeChoice.NEW ->
                "New Regime Recommended — Saves ${formatCurrencyBrief(saved)}"
            else ->
                "Old Regime Recommended — Saves ${formatCurrencyBrief(saved)}"
        }

        val explanation = buildRecommendationExplanation(
            input = input,
            recommended = recommended,
            saved = saved,
            newBreakdown = newBreakdown,
            oldBreakdown = oldBreakdown,
            breakEven = breakEven
        )

        val notes = buildStatutoryNotes(input, config, newBreakdown, oldBreakdown)

        return IncomeTaxCalculationReport(
            isValid = true,
            validationErrors = emptyList(),
            config = config,
            configSource = configLoad.source,
            isFallbackConfigUsed = configLoad.isFallbackUsed,
            configNotice = configLoad.validationNotice,
            input = input,
            grossTotalIncomeDeclared = grossTotalDeclared,
            newRegime = newBreakdown,
            oldRegime = oldBreakdown,
            recommendedRegime = recommended,
            taxSavedByRecommended = saved,
            recommendationHeadline = headline,
            recommendationExplanation = explanation,
            breakEvenAnalysis = breakEven,
            notes = notes
        )
    }

    internal fun computeRegimeBreakdown(
        input: IncomeTaxInput,
        regime: TaxRegimeChoice,
        config: TaxConfigYear,
        extraOldDeductionTest: BigDecimal = BigDecimal.ZERO
    ): RegimeTaxBreakdown {
        val isSalariedIndividual =
            input.taxpayerCategory == TaxpayerCategory.INDIVIDUAL &&
                input.employmentType == EmploymentType.SALARIED
        val isResidentIndividual =
            input.taxpayerCategory == TaxpayerCategory.INDIVIDUAL &&
                input.residentialStatus == ResidentialStatus.RESIDENT
        val canShiftBasicExemption = input.residentialStatus == ResidentialStatus.RESIDENT

        // 1. Salary + Std Deduction + HRA
        val stdDeduction = if (isSalariedIndividual) {
            val rawCap = if (regime == TaxRegimeChoice.NEW) config.standardDeductionNewRegime else config.standardDeductionOldRegime
            input.grossSalary.min(rawCap).max(BigDecimal.ZERO)
        } else {
            BigDecimal.ZERO
        }

        val hraApplied = if (regime == TaxRegimeChoice.OLD && isSalariedIndividual) {
            input.hraExemption.min((input.grossSalary - stdDeduction).max(BigDecimal.ZERO)).max(BigDecimal.ZERO)
        } else {
            BigDecimal.ZERO
        }

        val netSalary = (input.grossSalary - stdDeduction - hraApplied).max(BigDecimal.ZERO)

        // 2. House Property head
        val limits = config.deductionLimits
        val hp24bApplied: BigDecimal
        val hpNetAdjustment: BigDecimal
        val hpCarryForward: BigDecimal

        if (regime == TaxRegimeChoice.NEW) {
            hp24bApplied = BigDecimal.ZERO
            if (input.netLetOutHousePropertyIncome >= BigDecimal.ZERO) {
                hpNetAdjustment = input.netLetOutHousePropertyIncome
                hpCarryForward = BigDecimal.ZERO
            } else {
                // Under New Regime, House Property loss cannot be set off against other heads
                hpNetAdjustment = BigDecimal.ZERO
                hpCarryForward = input.netLetOutHousePropertyIncome.abs()
            }
        } else {
            hp24bApplied = input.selfOccupiedHomeLoanInterest24b.min(limits.max24bSelfOccupiedInterest).max(BigDecimal.ZERO)
            val combinedHp = input.netLetOutHousePropertyIncome.subtract(hp24bApplied)
            if (combinedHp >= BigDecimal.ZERO) {
                hpNetAdjustment = combinedHp
                hpCarryForward = BigDecimal.ZERO
            } else {
                val totalLoss = combinedHp.abs()
                val allowedSetOff = totalLoss.min(limits.maxHousePropertyLossSetOffOldRegime)
                hpNetAdjustment = allowedSetOff.negate()
                hpCarryForward = (totalLoss - allowedSetOff).max(BigDecimal.ZERO)
            }
        }

        // Gross normal total income before Chapter VI-A (HP loss can reduce salary + other income to 0)
        val grossNormalIncomeDisplay = input.grossSalary
            .add(input.otherIncome)
            .add(input.savingsOrDepositInterest)
            .add(input.netLetOutHousePropertyIncome.max(BigDecimal.ZERO))

        val grossTotalNormalAfterSalaryExemptionsAndHp = (netSalary + input.otherIncome + input.savingsOrDepositInterest + hpNetAdjustment)
            .max(BigDecimal.ZERO)

        // 3. Chapter VI-A Deductions
        val basicPlusDa = if (isSalariedIndividual) {
            (input.basicPlusDaAnnual ?: input.grossSalary.multiply(BigDecimal("0.50"))).min(input.grossSalary).max(BigDecimal.ZERO)
        } else {
            BigDecimal.ZERO
        }

        val nps80CCD2CapRate = when {
            !isSalariedIndividual -> BigDecimal.ZERO
            regime == TaxRegimeChoice.NEW -> limits.employerNps80CCD2RateNewRegimePercent
            input.isGovernmentEmployee -> limits.employerNps80CCD2RateOldRegimeGovtPercent
            else -> limits.employerNps80CCD2RateOldRegimePrivatePercent
        }
        val max80CCD2 = basicPlusDa.multiply(nps80CCD2CapRate).divide(HUNDRED, 2, RoundingMode.HALF_UP)
        val ded80CCD2Requested = if (isSalariedIndividual) input.employerNps80CCD2.min(max80CCD2) else BigDecimal.ZERO

        val ded80CRequested: BigDecimal
        val ded80DRequested: BigDecimal
        val ded80CCD1BRequested: BigDecimal
        val ded80TtaOrTtbRequested: BigDecimal

        if (regime == TaxRegimeChoice.NEW) {
            ded80CRequested = BigDecimal.ZERO
            ded80DRequested = BigDecimal.ZERO
            ded80CCD1BRequested = BigDecimal.ZERO
            ded80TtaOrTtbRequested = BigDecimal.ZERO
        } else {
            ded80CRequested = input.deduction80C.min(limits.max80C).max(BigDecimal.ZERO)

            val selfSeniorEligible = isResidentIndividual &&
                (input.ageBracket == AgeBracket.SENIOR_60_TO_79 || input.ageBracket == AgeBracket.SUPER_SENIOR_80_PLUS)
            val maxSelf80D = if (selfSeniorEligible) limits.max80DSelfSenior else limits.max80DSelfGeneral
            val maxParents80D = if (input.areParentsSenior) limits.max80DParentsSenior else limits.max80DParentsGeneral
            val appliedSelf80D = input.deduction80DSelf.min(maxSelf80D).max(BigDecimal.ZERO)
            val appliedParents80D = if (input.taxpayerCategory == TaxpayerCategory.INDIVIDUAL) {
                input.deduction80DParents.min(maxParents80D).max(BigDecimal.ZERO)
            } else {
                BigDecimal.ZERO
            }
            ded80DRequested = appliedSelf80D + appliedParents80D

            ded80CCD1BRequested = if (input.taxpayerCategory == TaxpayerCategory.INDIVIDUAL) {
                input.deduction80CCD1B.min(limits.max80CCD1B).max(BigDecimal.ZERO)
            } else {
                BigDecimal.ZERO
            }

            // 80TTB (₹50,000) for Resident Senior/Super-Senior Individuals; otherwise 80TTA (₹10,000)
            ded80TtaOrTtbRequested = if (selfSeniorEligible) {
                input.savingsOrDepositInterest.min(limits.max80TTBSeniorInterest).max(BigDecimal.ZERO)
            } else {
                input.savingsOrDepositInterest.min(limits.max80TTAGeneralInterest).max(BigDecimal.ZERO)
            }
        }

        // Chapter VI-A deductions cannot reduce Special Capital Gains, only Normal Gross Total Income
        val requestedChapter6ATotal = ded80CRequested + ded80DRequested + ded80CCD1BRequested + ded80CCD2Requested + ded80TtaOrTtbRequested +
            (if (regime == TaxRegimeChoice.OLD) extraOldDeductionTest.max(BigDecimal.ZERO) else BigDecimal.ZERO)
        val allowedChapter6ATotal = requestedChapter6ATotal.min(grossTotalNormalAfterSalaryExemptionsAndHp)
        val normalTaxableIncome = (grossTotalNormalAfterSalaryExemptionsAndHp - allowedChapter6ATotal)
            .max(BigDecimal.ZERO)
            .setScale(2, RoundingMode.HALF_UP)

        // Pro-rate tracking only if Chapter VI-A exceeded normal income; otherwise exact
        val capFactor = if (requestedChapter6ATotal > BigDecimal.ZERO && allowedChapter6ATotal < requestedChapter6ATotal) {
            allowedChapter6ATotal.divide(requestedChapter6ATotal, 8, RoundingMode.HALF_UP)
        } else {
            BigDecimal.ONE
        }
        val ded80CApplied = ded80CRequested.multiply(capFactor).setScale(2, RoundingMode.HALF_UP)
        val ded80DApplied = ded80DRequested.multiply(capFactor).setScale(2, RoundingMode.HALF_UP)
        val ded80CCD1BApplied = ded80CCD1BRequested.multiply(capFactor).setScale(2, RoundingMode.HALF_UP)
        val ded80CCD2Applied = ded80CCD2Requested.multiply(capFactor).setScale(2, RoundingMode.HALF_UP)
        val ded80TTAorTTBApplied = ded80TtaOrTtbRequested.multiply(capFactor).setScale(2, RoundingMode.HALF_UP)

        // 4. Select Slab Schedule & Surcharge Tiers
        val slabs = selectSlabs(regime, input, config)
        val surchargeTiers = if (regime == TaxRegimeChoice.NEW) config.surchargeTiers else config.oldRegimeSurchargeTiers

        // 5. Normal Slab Tax + Section 87A Rebate & Marginal Relief
        val slabResult = computeSlabTax(normalTaxableIncome, slabs)
        val normalTaxBeforeRebate = slabResult.totalTax
        val (rebate87A, rebateMarginalRelief87A) = compute87ARebateAndMarginalRelief(
            normalTaxableIncome = normalTaxableIncome,
            normalTaxBeforeRebate = normalTaxBeforeRebate,
            regime = regime,
            isResidentIndividual = isResidentIndividual,
            config = config
        )
        val normalTaxAfterRebate = (normalTaxBeforeRebate - rebate87A - rebateMarginalRelief87A).max(BigDecimal.ZERO)

        // 6. Special Equity Capital Gains (111A STCG 20% & 112A LTCG 12.5% above 1.25L)
        val cgConfig = config.capitalGainsRates
        val ltcg112AExemptionUsed = input.equityLtcg.min(cgConfig.equityLtcgAnnualExemption).max(BigDecimal.ZERO)
        val ltcgAfter112A = (input.equityLtcg - ltcg112AExemptionUsed).max(BigDecimal.ZERO)

        val basicExemptionLimit = slabs.firstOrNull()?.cap ?: BigDecimal.ZERO
        val unexhaustedBel = if (canShiftBasicExemption) {
            (basicExemptionLimit - normalTaxableIncome).max(BigDecimal.ZERO)
        } else {
            BigDecimal.ZERO
        }

        // Shift unexhausted basic exemption to STCG (20%) first, then LTCG (12.5%) for optimal resident relief
        val belUsedForStcg = input.equityStcg.min(unexhaustedBel)
        val taxableStcg = (input.equityStcg - belUsedForStcg).max(BigDecimal.ZERO)
        val remainingBel = (unexhaustedBel - belUsedForStcg).max(BigDecimal.ZERO)
        val belUsedForLtcg = ltcgAfter112A.min(remainingBel)
        val taxableLtcg = (ltcgAfter112A - belUsedForLtcg).max(BigDecimal.ZERO)
        val basicExemptionShiftedTotal = belUsedForStcg + belUsedForLtcg

        val equityStcgTax = taxableStcg.multiply(cgConfig.equityStcgRatePercent).divide(HUNDRED, 2, RoundingMode.HALF_UP)
        val equityLtcgTax = taxableLtcg.multiply(cgConfig.equityLtcgRatePercent).divide(HUNDRED, 2, RoundingMode.HALF_UP)
        val totalBasicTax = normalTaxAfterRebate + equityStcgTax + equityLtcgTax

        // 7. Total Taxable Income & Surcharge with Marginal Relief
        val totalTaxableIncome = (normalTaxableIncome + input.equityStcg + input.equityLtcg).setScale(2, RoundingMode.HALF_UP)
        val surchargeComputation = computeSurchargeWithMarginalRelief(
            totalTaxableIncome = totalTaxableIncome,
            normalTaxableIncome = normalTaxableIncome,
            equityStcg = input.equityStcg,
            equityLtcg = input.equityLtcg,
            normalTaxAfterRebate = normalTaxAfterRebate,
            equityStcgTax = equityStcgTax,
            equityLtcgTax = equityLtcgTax,
            slabs = slabs,
            surchargeTiers = surchargeTiers,
            regime = regime,
            isResidentIndividual = isResidentIndividual,
            canShiftBasicExemption = canShiftBasicExemption,
            config = config,
            cgConfig = cgConfig
        )

        // 8. 4% Health & Education Cess
        val taxPlusSurcharge = totalBasicTax + surchargeComputation.surchargeAfterRelief
        val cessAmount = taxPlusSurcharge.multiply(config.cessRatePercent).divide(HUNDRED, 2, RoundingMode.HALF_UP)
        val totalTaxPayable = (taxPlusSurcharge + cessAmount).setScale(2, RoundingMode.HALF_UP)
        val totalTaxRounded = totalTaxPayable.setScale(0, RoundingMode.HALF_UP)

        val totalPositiveIncomeForEffectiveRate = (grossNormalIncomeDisplay + input.equityStcg + input.equityLtcg)
        val effectiveRate = if (totalPositiveIncomeForEffectiveRate > BigDecimal.ZERO) {
            totalTaxPayable.multiply(HUNDRED).divide(totalPositiveIncomeForEffectiveRate, 2, RoundingMode.HALF_UP)
        } else {
            BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        }

        val totalDeductionsForSummary = (stdDeduction + hraApplied + allowedChapter6ATotal + hp24bApplied)
            .setScale(2, RoundingMode.HALF_UP)

        return RegimeTaxBreakdown(
            regime = regime,
            grossNormalIncome = grossNormalIncomeDisplay.setScale(2, RoundingMode.HALF_UP),
            housePropertyNetAdjustment = hpNetAdjustment.setScale(2, RoundingMode.HALF_UP),
            housePropertyLossCarriedForward = hpCarryForward.setScale(2, RoundingMode.HALF_UP),
            standardDeductionApplied = stdDeduction.setScale(2, RoundingMode.HALF_UP),
            hraExemptionApplied = hraApplied.setScale(2, RoundingMode.HALF_UP),
            deduction80CApplied = ded80CApplied,
            deduction80DApplied = ded80DApplied,
            deduction80CCD1BApplied = ded80CCD1BApplied,
            deduction80CCD2Applied = ded80CCD2Applied,
            deduction80TTAorTTBApplied = ded80TTAorTTBApplied,
            section24bApplied = hp24bApplied.setScale(2, RoundingMode.HALF_UP),
            totalDeductionsApplied = totalDeductionsForSummary,
            normalTaxableIncome = normalTaxableIncome,
            taxableEquityStcg = taxableStcg.setScale(2, RoundingMode.HALF_UP),
            taxableEquityLtcg = taxableLtcg.setScale(2, RoundingMode.HALF_UP),
            ltcg112AExemptionUsed = ltcg112AExemptionUsed.setScale(2, RoundingMode.HALF_UP),
            basicExemptionShiftedToCg = basicExemptionShiftedTotal.setScale(2, RoundingMode.HALF_UP),
            totalTaxableIncome = totalTaxableIncome,
            slabLines = slabResult.lines,
            normalTaxBeforeRebate = normalTaxBeforeRebate.setScale(2, RoundingMode.HALF_UP),
            rebate87A = rebate87A.setScale(2, RoundingMode.HALF_UP),
            rebateMarginalRelief87A = rebateMarginalRelief87A.setScale(2, RoundingMode.HALF_UP),
            normalTaxAfterRebate = normalTaxAfterRebate.setScale(2, RoundingMode.HALF_UP),
            equityStcgTax = equityStcgTax,
            equityLtcgTax = equityLtcgTax,
            totalBasicTaxBeforeSurcharge = totalBasicTax.setScale(2, RoundingMode.HALF_UP),
            surchargeRateNormalPercent = surchargeComputation.rateNormalPercent,
            surchargeRateSpecialCgPercent = surchargeComputation.rateSpecialCgPercent,
            surchargeBeforeRelief = surchargeComputation.surchargeBeforeRelief,
            surchargeMarginalRelief = surchargeComputation.surchargeMarginalRelief,
            surchargeAfterRelief = surchargeComputation.surchargeAfterRelief,
            cessAmount = cessAmount,
            totalTaxPayable = totalTaxPayable,
            totalTaxRoundedToRupee = totalTaxRounded,
            effectiveTaxRatePercent = effectiveRate
        )
    }

    private fun selectSlabs(
        regime: TaxRegimeChoice,
        input: IncomeTaxInput,
        config: TaxConfigYear
    ): List<TaxSlabEntry> {
        if (regime == TaxRegimeChoice.NEW) return config.newRegimeSlabs
        val isResidentIndividual =
            input.taxpayerCategory == TaxpayerCategory.INDIVIDUAL &&
                input.residentialStatus == ResidentialStatus.RESIDENT
        if (!isResidentIndividual) return config.oldRegimeSlabs
        return when (input.ageBracket) {
            AgeBracket.BELOW_60 -> config.oldRegimeSlabs
            AgeBracket.SENIOR_60_TO_79 -> config.oldRegimeSeniorSlabs
            AgeBracket.SUPER_SENIOR_80_PLUS -> config.oldRegimeSuperSeniorSlabs
        }
    }

    private data class SlabComputationResult(
        val totalTax: BigDecimal,
        val lines: List<SlabTaxLine>
    )

    private fun computeSlabTax(taxableIncome: BigDecimal, slabs: List<TaxSlabEntry>): SlabComputationResult {
        if (taxableIncome <= BigDecimal.ZERO) {
            return SlabComputationResult(BigDecimal.ZERO, emptyList())
        }
        var total = BigDecimal.ZERO
        var prevCap = BigDecimal.ZERO
        val lines = mutableListOf<SlabTaxLine>()

        for (slab in slabs) {
            if (taxableIncome <= prevCap) break
            val upper = slab.cap ?: taxableIncome
            val amountInSlab = (taxableIncome.min(upper) - prevCap).max(BigDecimal.ZERO)
            val slabTax = amountInSlab.multiply(slab.ratePercent).divide(HUNDRED, 2, RoundingMode.HALF_UP)
            total = total.add(slabTax)
            lines.add(
                SlabTaxLine(
                    slabLabel = slab.slabLabel,
                    taxableAmount = amountInSlab.setScale(2, RoundingMode.HALF_UP),
                    ratePercent = slab.ratePercent,
                    taxAmount = slabTax
                )
            )
            if (slab.cap == null) break
            prevCap = slab.cap
        }
        return SlabComputationResult(total.setScale(2, RoundingMode.HALF_UP), lines)
    }

    private fun compute87ARebateAndMarginalRelief(
        normalTaxableIncome: BigDecimal,
        normalTaxBeforeRebate: BigDecimal,
        regime: TaxRegimeChoice,
        isResidentIndividual: Boolean,
        config: TaxConfigYear
    ): Pair<BigDecimal, BigDecimal> {
        if (!isResidentIndividual || normalTaxBeforeRebate <= BigDecimal.ZERO) {
            return BigDecimal.ZERO to BigDecimal.ZERO
        }
        return if (regime == TaxRegimeChoice.NEW) {
            val limit = config.rebateLimitNewRegime87A
            if (normalTaxableIncome <= limit) {
                normalTaxBeforeRebate.min(config.rebateMaxAmountNewRegime87A) to BigDecimal.ZERO
            } else if (config.rebateMarginalReliefNewRegime) {
                val excessOverLimit = (normalTaxableIncome - limit).max(BigDecimal.ZERO)
                val marginalRelief = if (normalTaxBeforeRebate > excessOverLimit) {
                    (normalTaxBeforeRebate - excessOverLimit).setScale(2, RoundingMode.HALF_UP)
                } else {
                    BigDecimal.ZERO
                }
                BigDecimal.ZERO to marginalRelief
            } else {
                BigDecimal.ZERO to BigDecimal.ZERO
            }
        } else {
            val limit = config.rebateLimitOldRegime87A
            if (normalTaxableIncome <= limit) {
                normalTaxBeforeRebate.min(config.rebateMaxAmountOldRegime87A) to BigDecimal.ZERO
            } else {
                BigDecimal.ZERO to BigDecimal.ZERO
            }
        }
    }

    private data class SurchargeComputationResult(
        val rateNormalPercent: BigDecimal,
        val rateSpecialCgPercent: BigDecimal,
        val surchargeBeforeRelief: BigDecimal,
        val surchargeMarginalRelief: BigDecimal,
        val surchargeAfterRelief: BigDecimal
    )

    private fun computeSurchargeWithMarginalRelief(
        totalTaxableIncome: BigDecimal,
        normalTaxableIncome: BigDecimal,
        equityStcg: BigDecimal,
        equityLtcg: BigDecimal,
        normalTaxAfterRebate: BigDecimal,
        equityStcgTax: BigDecimal,
        equityLtcgTax: BigDecimal,
        slabs: List<TaxSlabEntry>,
        surchargeTiers: List<SurchargeTier>,
        regime: TaxRegimeChoice,
        isResidentIndividual: Boolean,
        canShiftBasicExemption: Boolean,
        config: TaxConfigYear,
        cgConfig: CapitalGainsSpecialRatesConfig
    ): SurchargeComputationResult {
        val activeTier = surchargeTiers.lastOrNull { totalTaxableIncome > it.threshold }
            ?: return SurchargeComputationResult(
                rateNormalPercent = BigDecimal.ZERO,
                rateSpecialCgPercent = BigDecimal.ZERO,
                surchargeBeforeRelief = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                surchargeMarginalRelief = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                surchargeAfterRelief = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
            )

        val rateNormal = activeTier.ratePercent
        val rateSpecialCg = rateNormal.min(cgConfig.specialCapitalGainsSurchargeCapPercent)

        val surchargeOnNormal = normalTaxAfterRebate.multiply(rateNormal).divide(HUNDRED, 2, RoundingMode.HALF_UP)
        val surchargeOnCg = (equityStcgTax + equityLtcgTax).multiply(rateSpecialCg).divide(HUNDRED, 2, RoundingMode.HALF_UP)
        val grossSurcharge = (surchargeOnNormal + surchargeOnCg).setScale(2, RoundingMode.HALF_UP)
        val currentTotalBasicTax = normalTaxAfterRebate + equityStcgTax + equityLtcgTax

        // Compute tax + surcharge exactly at the crossed threshold for Surcharge Marginal Relief
        val threshold = activeTier.threshold
        val allocNormalAtThreshold = normalTaxableIncome.min(threshold)
        val remAfterNormal = (threshold - allocNormalAtThreshold).max(BigDecimal.ZERO)
        val allocStcgAtThreshold = equityStcg.min(remAfterNormal)
        val remAfterStcg = (remAfterNormal - allocStcgAtThreshold).max(BigDecimal.ZERO)
        val allocLtcgAtThreshold = equityLtcg.min(remAfterStcg)

        val slabTaxAtThreshold = computeSlabTax(allocNormalAtThreshold, slabs).totalTax
        val (rebAtT, mrAtT) = compute87ARebateAndMarginalRelief(
            normalTaxableIncome = allocNormalAtThreshold,
            normalTaxBeforeRebate = slabTaxAtThreshold,
            regime = regime,
            isResidentIndividual = isResidentIndividual,
            config = config
        )
        val normalAfterRebAtT = (slabTaxAtThreshold - rebAtT - mrAtT).max(BigDecimal.ZERO)

        val basicExemptionLimit = slabs.firstOrNull()?.cap ?: BigDecimal.ZERO
        val unexhaustedBelAtT = if (canShiftBasicExemption) {
            (basicExemptionLimit - allocNormalAtThreshold).max(BigDecimal.ZERO)
        } else {
            BigDecimal.ZERO
        }
        val ltcgExUsedAtT = allocLtcgAtThreshold.min(cgConfig.equityLtcgAnnualExemption)
        val ltcgAfter112AtT = (allocLtcgAtThreshold - ltcgExUsedAtT).max(BigDecimal.ZERO)
        val belStcgAtT = allocStcgAtThreshold.min(unexhaustedBelAtT)
        val taxStcgAtT = (allocStcgAtThreshold - belStcgAtT).max(BigDecimal.ZERO)
            .multiply(cgConfig.equityStcgRatePercent).divide(HUNDRED, 2, RoundingMode.HALF_UP)
        val belLtcgAtT = ltcgAfter112AtT.min((unexhaustedBelAtT - belStcgAtT).max(BigDecimal.ZERO))
        val taxLtcgAtT = (ltcgAfter112AtT - belLtcgAtT).max(BigDecimal.ZERO)
            .multiply(cgConfig.equityLtcgRatePercent).divide(HUNDRED, 2, RoundingMode.HALF_UP)

        val prevTier = surchargeTiers.lastOrNull { threshold > it.threshold }
        val prevRateNormal = prevTier?.ratePercent ?: BigDecimal.ZERO
        val prevRateCg = prevRateNormal.min(cgConfig.specialCapitalGainsSurchargeCapPercent)

        val prevSurcharge = normalAfterRebAtT.multiply(prevRateNormal).divide(HUNDRED, 2, RoundingMode.HALF_UP) +
            (taxStcgAtT + taxLtcgAtT).multiply(prevRateCg).divide(HUNDRED, 2, RoundingMode.HALF_UP)
        val taxPlusSurchargeAtThreshold = normalAfterRebAtT + taxStcgAtT + taxLtcgAtT + prevSurcharge

        val excessIncomeOverThreshold = (totalTaxableIncome - threshold).max(BigDecimal.ZERO)
        val maxPayableBeforeCess = taxPlusSurchargeAtThreshold + excessIncomeOverThreshold
        val actualBeforeCess = currentTotalBasicTax + grossSurcharge

        val (surchargeAfterRelief, marginalRelief) = if (actualBeforeCess > maxPayableBeforeCess) {
            val cappedSurcharge = (maxPayableBeforeCess - currentTotalBasicTax).max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP)
            val relief = (grossSurcharge - cappedSurcharge).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
            cappedSurcharge to relief
        } else {
            grossSurcharge to BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        }

        return SurchargeComputationResult(
            rateNormalPercent = rateNormal,
            rateSpecialCgPercent = if (equityStcgTax + equityLtcgTax > BigDecimal.ZERO) rateSpecialCg else BigDecimal.ZERO,
            surchargeBeforeRelief = grossSurcharge,
            surchargeMarginalRelief = marginalRelief,
            surchargeAfterRelief = surchargeAfterRelief
        )
    }

    private fun computeBreakEvenOldDeductions(
        input: IncomeTaxInput,
        config: TaxConfigYear,
        newBreakdown: RegimeTaxBreakdown,
        oldBreakdown: RegimeTaxBreakdown
    ): BreakEvenDeductionAnalysis {
        if (oldBreakdown.totalTaxPayable <= newBreakdown.totalTaxPayable) {
            return BreakEvenDeductionAnalysis(
                isOldAlreadyOptimalOrEqual = true,
                isBreakEvenAchievable = true,
                additionalOldDeductionsNeeded = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                summary = if (oldBreakdown.totalTaxPayable < newBreakdown.totalTaxPayable) {
                    "Old Regime already yields lower tax than New Regime with your current deductions."
                } else {
                    "Both regimes currently produce the same total tax."
                }
            )
        }

        val maxSearchUpper = oldBreakdown.normalTaxableIncome.max(BigDecimal.ZERO)
        if (maxSearchUpper.compareTo(BigDecimal.ZERO) == 0) {
            return BreakEvenDeductionAnalysis(
                isOldAlreadyOptimalOrEqual = false,
                isBreakEvenAchievable = false,
                additionalOldDeductionsNeeded = null,
                summary = "Old Regime normal taxable income is already ₹0; remaining tax comes from special Capital Gains or New Regime already equals ₹0."
            )
        }

        val atZeroNormalIncome = computeRegimeBreakdown(input, TaxRegimeChoice.OLD, config, maxSearchUpper)
        if (atZeroNormalIncome.totalTaxPayable > newBreakdown.totalTaxPayable) {
            return BreakEvenDeductionAnalysis(
                isOldAlreadyOptimalOrEqual = false,
                isBreakEvenAchievable = false,
                additionalOldDeductionsNeeded = null,
                summary = "Even if all normal income deductions reduce normal Old Regime income to ₹0, New Regime still beats Old Regime for this income mix."
            )
        }

        // Binary search exact additional Old Regime deduction (precision: ₹1)
        var low = BigDecimal.ZERO
        var high = maxSearchUpper
        repeat(42) {
            val mid = low.add(high).divide(BigDecimal("2"), 2, RoundingMode.HALF_UP)
            val testOld = computeRegimeBreakdown(input, TaxRegimeChoice.OLD, config, mid)
            if (testOld.totalTaxPayable <= newBreakdown.totalTaxPayable) {
                high = mid
            } else {
                low = mid
            }
        }
        val required = high.setScale(0, RoundingMode.CEILING).setScale(2, RoundingMode.HALF_UP)
        return BreakEvenDeductionAnalysis(
            isOldAlreadyOptimalOrEqual = false,
            isBreakEvenAchievable = true,
            additionalOldDeductionsNeeded = required,
            summary = "You would need ${formatCurrencyBrief(required)} in additional eligible Old Regime deductions for Old Regime tax to match or beat New Regime."
        )
    }

    private fun buildRecommendationExplanation(
        input: IncomeTaxInput,
        recommended: TaxRegimeChoice,
        saved: BigDecimal,
        newBreakdown: RegimeTaxBreakdown,
        oldBreakdown: RegimeTaxBreakdown,
        breakEven: BreakEvenDeductionAnalysis
    ): String {
        return when {
            newBreakdown.totalTaxPayable.compareTo(BigDecimal.ZERO) == 0 &&
                oldBreakdown.totalTaxPayable.compareTo(BigDecimal.ZERO) == 0 ->
                "Zero tax under both regimes for FY 2026-27 (AY 2027-28). New Regime is the default statutory regime with simpler compliance."
            recommended == TaxRegimeChoice.NEW -> {
                val reliefNote = if (newBreakdown.rebate87A > BigDecimal.ZERO || newBreakdown.rebateMarginalRelief87A > BigDecimal.ZERO) {
                    " Section 87A rebate/marginal relief on normal income keeps New Regime lower."
                } else ""
                "New Regime saves ${formatCurrencyBrief(saved)} over Old Regime.${reliefNote} ${breakEven.summary}"
            }
            else -> {
                "Old Regime saves ${formatCurrencyBrief(saved)} over New Regime because your eligible Chapter VI-A, HRA, or Section 24(b) deductions (${formatCurrencyBrief(oldBreakdown.totalDeductionsApplied)}) reduce taxable income below the New Regime break-even point."
            }
        }
    }

    private fun buildStatutoryNotes(
        input: IncomeTaxInput,
        config: TaxConfigYear,
        newBreakdown: RegimeTaxBreakdown,
        oldBreakdown: RegimeTaxBreakdown
    ): List<String> {
        val list = mutableListOf(
            "Statutory Basis: ${config.taxYearLabel} — ${config.actCitation}.",
            "Section 87A rebate & marginal relief apply ONLY to Resident Individuals on normal slab income (never to NRI/HUF or special-rate Equity STCG/LTCG)."
        )
        if (newBreakdown.housePropertyLossCarriedForward > BigDecimal.ZERO) {
            list.add("Under the New Regime, ₹${newBreakdown.housePropertyLossCarriedForward.toPlainString()} of House Property loss cannot be set off against Salary/Other income.")
        }
        if (oldBreakdown.housePropertyLossCarriedForward > BigDecimal.ZERO) {
            list.add("Under the Old Regime, House Property loss set-off is capped at ₹2,00,000; remaining loss (₹${oldBreakdown.housePropertyLossCarriedForward.toPlainString()}) is carried forward up to 8 years.")
        }
        if (input.equityStcg > BigDecimal.ZERO || input.equityLtcg > BigDecimal.ZERO) {
            list.add("Equity STCG (20% u/s 111A) and LTCG above ₹1.25L (12.5% u/s 112A) surcharge is strictly capped at 15% even above ₹2 Cr.")
        }
        if (newBreakdown.surchargeMarginalRelief > BigDecimal.ZERO || oldBreakdown.surchargeMarginalRelief > BigDecimal.ZERO) {
            list.add("Surcharge Marginal Relief applied at crossed surcharge threshold so incremental tax never exceeds incremental income.")
        }
        return list
    }

    /**
     * Layer A (Deterministic, Free, Zero-AI, Eligibility-Safe) Tax-Saving Advisor.
     * Layer B (Optional AI Explanation) remains safely disabled until a server-side
     * credit authorization gateway exists.
     */
    fun generateDeterministicTaxSavingIdeas(
        report: IncomeTaxCalculationReport
    ): TaxSavingAdvisoryResult {
        val disclaimer = "Educational tax optimization summary for ${report.config.taxYearLabel}. Not formal Chartered Accountant (CA) or tax filing advice."
        val layerBNotice = "AI Personalized Explanation is safely disabled in this release until server-side credit authorization is active. All ideas above are 100% deterministic, free, and computed locally."

        if (!report.isValid || report.newRegime == null || report.oldRegime == null) {
            return TaxSavingAdvisoryResult(
                isEligibleForIdeas = false,
                headline = "Enter valid income details to view tax-saving ideas",
                ideas = emptyList(),
                layerBStatusNotice = layerBNotice,
                disclaimer = disclaimer
            )
        }

        val input = report.input
        val config = report.config
        val limits = config.deductionLimits
        val baseRecTax = if (report.recommendedRegime == TaxRegimeChoice.NEW) {
            report.newRegime.totalTaxPayable
        } else {
            report.oldRegime.totalTaxPayable
        }

        if (baseRecTax.compareTo(BigDecimal.ZERO) == 0) {
            return TaxSavingAdvisoryResult(
                isEligibleForIdeas = true,
                headline = "Your tax payable is already ₹0",
                ideas = listOf(
                    TaxSavingIdeaItem(
                        id = "zero_tax_wealth_focus",
                        sectionCode = "Zero Tax",
                        title = "Prioritize Liquidity & Compounding Over Tax Lock-In",
                        eligibilityReason = "Your recommended FY 2026-27 tax liability is already ₹0 under statutory slab & Section 87A rules.",
                        remainingHeadroom = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                        estimatedTaxSavingOldRegime = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                        estimatedTaxSavingRecommendedRegime = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                        applicableRegimeNote = "Avoid locking funds into 5-year tax savers purely for tax reduction when tax is already ₹0."
                    )
                ),
                layerBStatusNotice = layerBNotice,
                disclaimer = disclaimer
            )
        }

        val ideas = mutableListOf<TaxSavingIdeaItem>()
        val isSalariedIndividual =
            input.taxpayerCategory == TaxpayerCategory.INDIVIDUAL &&
                input.employmentType == EmploymentType.SALARIED
        val isResidentIndividual =
            input.taxpayerCategory == TaxpayerCategory.INDIVIDUAL &&
                input.residentialStatus == ResidentialStatus.RESIDENT

        // Helper to measure exact delta across Old Regime and Recommended Regime
        fun measureDelta(modifiedInput: IncomeTaxInput): Pair<BigDecimal, BigDecimal> {
            val updated = calculate(modifiedInput, configOverride = config)
            val newRecTax = if (updated.recommendedRegime == TaxRegimeChoice.NEW) {
                updated.newRegime?.totalTaxPayable ?: baseRecTax
            } else {
                updated.oldRegime?.totalTaxPayable ?: baseRecTax
            }
            val oldDelta = ((report.oldRegime.totalTaxPayable) - (updated.oldRegime?.totalTaxPayable ?: report.oldRegime.totalTaxPayable))
                .max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
            val recDelta = (baseRecTax - newRecTax).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
            return oldDelta to recDelta
        }

        // 1. Employer NPS u/s 80CCD(2) — ONLY Salaried Individuals; works in BOTH New & Old regimes!
        if (isSalariedIndividual && input.grossSalary > BigDecimal.ZERO) {
            val basicPlusDa = (input.basicPlusDaAnnual ?: input.grossSalary.multiply(BigDecimal("0.50"))).min(input.grossSalary)
            val max80CCD2New = basicPlusDa.multiply(limits.employerNps80CCD2RateNewRegimePercent).divide(HUNDRED, 2, RoundingMode.HALF_UP)
            val headroom = (max80CCD2New - input.employerNps80CCD2).max(BigDecimal.ZERO)
            if (headroom > BigDecimal.ZERO) {
                val (oldDelta, recDelta) = measureDelta(input.copy(employerNps80CCD2 = max80CCD2New))
                if (recDelta > BigDecimal.ZERO || oldDelta > BigDecimal.ZERO) {
                    ideas.add(
                        TaxSavingIdeaItem(
                            id = "80ccd2_employer_nps",
                            sectionCode = "Sec 80CCD(2)",
                            title = "Employer Corporate NPS Contribution (Up to 14% Basic+DA)",
                            eligibilityReason = "Available to salaried employees in BOTH New & Old regimes.",
                            remainingHeadroom = headroom.setScale(2, RoundingMode.HALF_UP),
                            estimatedTaxSavingOldRegime = oldDelta,
                            estimatedTaxSavingRecommendedRegime = recDelta,
                            applicableRegimeNote = "Valid in New Regime (14% cap) & Old Regime (${if (input.isGovernmentEmployee) "14%" else "10%"} cap)."
                        )
                    )
                }
            }
        }

        // 2. Section 80C (Old Regime Only)
        val headroom80C = (limits.max80C - input.deduction80C).max(BigDecimal.ZERO)
        if (headroom80C > BigDecimal.ZERO) {
            val (oldDelta, recDelta) = measureDelta(input.copy(deduction80C = limits.max80C))
            if (oldDelta > BigDecimal.ZERO) {
                ideas.add(
                    TaxSavingIdeaItem(
                        id = "80c_investment_headroom",
                        sectionCode = "Sec 80C",
                        title = "Maximize PPF, EPF, ELSS, or Term Insurance",
                        eligibilityReason = "Eligible for Individuals & HUFs under Old Regime up to ₹1,50,000.",
                        remainingHeadroom = headroom80C.setScale(2, RoundingMode.HALF_UP),
                        estimatedTaxSavingOldRegime = oldDelta,
                        estimatedTaxSavingRecommendedRegime = recDelta,
                        applicableRegimeNote = "Old Regime only.${if (recDelta == BigDecimal.ZERO) " New Regime remains lower even after full 80C." else " Helps flip or widen Old Regime savings."}"
                    )
                )
            }
        }

        // 3. Section 80CCD(1B) (Individual Only, Old Regime Only)
        if (input.taxpayerCategory == TaxpayerCategory.INDIVIDUAL) {
            val headroom1B = (limits.max80CCD1B - input.deduction80CCD1B).max(BigDecimal.ZERO)
            if (headroom1B > BigDecimal.ZERO) {
                val (oldDelta, recDelta) = measureDelta(input.copy(deduction80CCD1B = limits.max80CCD1B))
                if (oldDelta > BigDecimal.ZERO) {
                    ideas.add(
                        TaxSavingIdeaItem(
                            id = "80ccd1b_nps_tier1",
                            sectionCode = "Sec 80CCD(1B)",
                            title = "Additional Voluntary NPS Tier-1 Contribution",
                            eligibilityReason = "Exclusive ₹50,000 Old Regime deduction for Individuals over & above ₹1.5L 80C limit.",
                            remainingHeadroom = headroom1B.setScale(2, RoundingMode.HALF_UP),
                            estimatedTaxSavingOldRegime = oldDelta,
                            estimatedTaxSavingRecommendedRegime = recDelta,
                            applicableRegimeNote = "Old Regime only."
                        )
                    )
                }
            }
        }

        // 4. Section 80D Health Insurance (Old Regime Only)
        val selfSenior = isResidentIndividual &&
            (input.ageBracket == AgeBracket.SENIOR_60_TO_79 || input.ageBracket == AgeBracket.SUPER_SENIOR_80_PLUS)
        val maxSelf80D = if (selfSenior) limits.max80DSelfSenior else limits.max80DSelfGeneral
        val maxParents80D = if (input.taxpayerCategory == TaxpayerCategory.INDIVIDUAL) {
            if (input.areParentsSenior) limits.max80DParentsSenior else limits.max80DParentsGeneral
        } else {
            BigDecimal.ZERO
        }
        val headroomSelf80D = (maxSelf80D - input.deduction80DSelf).max(BigDecimal.ZERO)
        val headroomParents80D = if (input.taxpayerCategory == TaxpayerCategory.INDIVIDUAL) {
            (maxParents80D - input.deduction80DParents).max(BigDecimal.ZERO)
        } else {
            BigDecimal.ZERO
        }
        val total80DHeadroom = headroomSelf80D + headroomParents80D
        if (total80DHeadroom > BigDecimal.ZERO) {
            val (oldDelta, recDelta) = measureDelta(
                input.copy(
                    deduction80DSelf = maxSelf80D,
                    deduction80DParents = maxParents80D
                )
            )
            if (oldDelta > BigDecimal.ZERO) {
                val ageNote = if (selfSenior) "Senior limit ₹50,000 for self" else "₹25,000 limit for self"
                val parentNote = if (input.taxpayerCategory == TaxpayerCategory.INDIVIDUAL) {
                    if (input.areParentsSenior) " + ₹50,000 for senior parents" else " + ₹25,000 for parents"
                } else ""
                ideas.add(
                    TaxSavingIdeaItem(
                        id = "80d_health_insurance",
                        sectionCode = "Sec 80D",
                        title = "Health Insurance & Preventive Check-Up Deduction",
                        eligibilityReason = "Eligible under Old Regime ($ageNote$parentNote).",
                        remainingHeadroom = total80DHeadroom.setScale(2, RoundingMode.HALF_UP),
                        estimatedTaxSavingOldRegime = oldDelta,
                        estimatedTaxSavingRecommendedRegime = recDelta,
                        applicableRegimeNote = "Old Regime only."
                    )
                )
            }
        }

        // 5. Section 24(b) Self-Occupied Home Loan Interest (Old Regime Only)
        val headroom24b = (limits.max24bSelfOccupiedInterest - input.selfOccupiedHomeLoanInterest24b).max(BigDecimal.ZERO)
        if (headroom24b > BigDecimal.ZERO && input.selfOccupiedHomeLoanInterest24b > BigDecimal.ZERO) {
            val (oldDelta, recDelta) = measureDelta(input.copy(selfOccupiedHomeLoanInterest24b = limits.max24bSelfOccupiedInterest))
            if (oldDelta > BigDecimal.ZERO) {
                ideas.add(
                    TaxSavingIdeaItem(
                        id = "24b_home_loan",
                        sectionCode = "Sec 24(b)",
                        title = "Self-Occupied Home Loan Interest Claim",
                        eligibilityReason = "You declared partial self-occupied interest; Old Regime allows up to ₹2,00,000.",
                        remainingHeadroom = headroom24b.setScale(2, RoundingMode.HALF_UP),
                        estimatedTaxSavingOldRegime = oldDelta,
                        estimatedTaxSavingRecommendedRegime = recDelta,
                        applicableRegimeNote = "Old Regime only (self-occupied 24(b) deduction is not available in New Regime)."
                    )
                )
            }
        }

        // 6. HRA Exemption Check — ONLY Salaried Individuals who currently entered ₹0 HRA
        if (isSalariedIndividual && input.hraExemption.compareTo(BigDecimal.ZERO) == 0 && input.grossSalary > BigDecimal("400000")) {
            val sampleHra = input.grossSalary.multiply(BigDecimal("0.20")).min(BigDecimal("240000.00"))
            val (oldDelta, recDelta) = measureDelta(input.copy(hraExemption = sampleHra))
            if (oldDelta > BigDecimal.ZERO) {
                ideas.add(
                    TaxSavingIdeaItem(
                        id = "10_13a_hra_rent",
                        sectionCode = "Sec 10(13A)",
                        title = "Claim HRA Exemption If Paying Rent",
                        eligibilityReason = "Available only to salaried employees receiving HRA and paying residential rent.",
                        remainingHeadroom = sampleHra.setScale(2, RoundingMode.HALF_UP),
                        estimatedTaxSavingOldRegime = oldDelta,
                        estimatedTaxSavingRecommendedRegime = recDelta,
                        applicableRegimeNote = "Old Regime only (use NexzyMoney's HRA Calculator to compute your exact Section 10(13A) exempt amount)."
                    )
                )
            }
        }

        // 7. Section 80TTA / 80TTB Check (only if user has unused headroom vs interest income)
        if (input.savingsOrDepositInterest > BigDecimal.ZERO) {
            val maxCap = if (selfSenior) limits.max80TTBSeniorInterest else limits.max80TTAGeneralInterest
            val secCode = if (selfSenior) "Sec 80TTB" else "Sec 80TTA"
            val applied = report.oldRegime.deduction80TTAorTTBApplied
            val note = if (selfSenior) {
                "Resident Senior Citizens claim up to ₹50,000 on Savings + FD/RD interest under Old Regime."
            } else {
                "Non-senior Individuals/HUFs claim up to ₹10,000 on Savings Bank interest (excluding FD) under Old Regime."
            }
            if (applied > BigDecimal.ZERO) {
                ideas.add(
                    TaxSavingIdeaItem(
                        id = "interest_deduction_info",
                        sectionCode = secCode,
                        title = "$secCode Interest Deduction Already Applied",
                        eligibilityReason = note,
                        remainingHeadroom = (maxCap - applied).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP),
                        estimatedTaxSavingOldRegime = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                        estimatedTaxSavingRecommendedRegime = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                        applicableRegimeNote = "Applied in Old Regime: ${formatCurrencyBrief(applied)}."
                    )
                )
            }
        }

        // 8. Equity LTCG ₹1.25L Annual Exemption Harvesting (when equity LTCG is below ₹1,25,000 or positive)
        if (input.equityLtcg > BigDecimal.ZERO && input.equityLtcg < config.capitalGainsRates.equityLtcgAnnualExemption) {
            val ltcgHeadroom = (config.capitalGainsRates.equityLtcgAnnualExemption - input.equityLtcg)
                .setScale(2, RoundingMode.HALF_UP)
            ideas.add(
                TaxSavingIdeaItem(
                    id = "112a_ltcg_harvest",
                    sectionCode = "Sec 112A",
                    title = "Unused ₹1.25L Annual Equity LTCG Tax-Free Limit",
                    eligibilityReason = "Long-term listed equity/equity MF gains up to ₹1,25,000/year are exempt in both regimes.",
                    remainingHeadroom = ltcgHeadroom,
                    estimatedTaxSavingOldRegime = ltcgHeadroom.multiply(BigDecimal("0.13")).setScale(2, RoundingMode.HALF_UP),
                    estimatedTaxSavingRecommendedRegime = ltcgHeadroom.multiply(BigDecimal("0.13")).setScale(2, RoundingMode.HALF_UP),
                    applicableRegimeNote = "Applies in both New & Old regimes; avoid triggering exit loads/STCG (<12 months)."
                )
            )
        }

        val sortedIdeas = ideas.sortedByDescending { it.estimatedTaxSavingRecommendedRegime.max(it.estimatedTaxSavingOldRegime) }
        val advisoryHeadline = if (sortedIdeas.isEmpty()) {
            "Deductions Already Maximized for Your Profile"
        } else {
            "${sortedIdeas.size} Eligibility-Verified Tax Ideas for FY 2026-27"
        }

        return TaxSavingAdvisoryResult(
            isEligibleForIdeas = true,
            headline = advisoryHeadline,
            ideas = sortedIdeas,
            layerBStatusNotice = layerBNotice,
            disclaimer = disclaimer
        )
    }

    private fun formatCurrencyBrief(amount: BigDecimal): String {
        val rounded = amount.setScale(0, RoundingMode.HALF_UP).toLong()
        val neg = rounded < 0
        val absVal = if (neg) -rounded else rounded
        val str = absVal.toString()
        val formatted = if (str.length <= 3) {
            str
        } else {
            val lastThree = str.takeLast(3)
            val rest = str.dropLast(3)
            val groupedRest = rest.reversed().chunked(2).joinToString(",").reversed()
            "$groupedRest,$lastThree"
        }
        return if (neg) "-₹$formatted" else "₹$formatted"
    }
}
