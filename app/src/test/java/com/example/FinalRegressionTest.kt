package com.example

import com.example.data.FinanceCalculators
import com.example.data.local.entity.SavedCalculationPlanEntity
import com.example.domain.calculator.*
import com.example.model.*
import com.example.utils.*
import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

/**
 * Stage 7 Final Regression Test Suite aggregating functional, boundary, and registry checks
 * across all 45 registered [CalculatorType] entries in NexzyMoney.
 */
class FinalRegressionTest {

    // =========================================================================
    // 1. REGISTRY, CATEGORY MAPPING & LEGACY ROUTING (ALL 45 CALCULATORS)
    // =========================================================================

    @Test
    fun registryAndCategoryMapping_coversAll45Calculators() {
        val allTypes = CalculatorType.entries
        assertEquals("Expected exactly 45 registered CalculatorType entries", 45, allTypes.size)

        val uniqueIds = allTypes.map { it.id }.toSet()
        assertEquals("Every calculator ID must be unique", 45, uniqueIds.size)

        val allowedCategories = setOf(
            CalculatorCategory.INVESTING,
            CalculatorCategory.LOANS_TAX,
            CalculatorCategory.GOLD,
            CalculatorCategory.CAREER_GOALS
        )

        allTypes.forEach { type ->
            assertTrue("Calculator ${type.name} id must not be blank", type.id.isNotBlank())
            assertTrue("Calculator ${type.name} title must not be blank", type.title.isNotBlank())
            assertTrue("Calculator ${type.name} shortDesc must not be blank", type.shortDesc.isNotBlank())
            assertTrue(
                "Calculator ${type.name} must belong to one of the 4 core categories",
                type.category in allowedCategories
            )
            assertEquals(
                "fromLegacyId roundtrip must resolve ${type.name}",
                type,
                CalculatorType.fromLegacyId(type.id)
            )
        }

        // Verify original grid flag count & category breakdown (19 + 12 + 2 + 12 = 45)
        assertEquals(32, CalculatorType.activeGridCalculators.size)
        assertEquals(19, allTypes.count { it.category == CalculatorCategory.INVESTING })
        assertEquals(12, allTypes.count { it.category == CalculatorCategory.LOANS_TAX })
        assertEquals(2, allTypes.count { it.category == CalculatorCategory.GOLD })
        assertEquals(12, allTypes.count { it.category == CalculatorCategory.CAREER_GOALS })

        // Verify consolidated legacy mappings
        assertEquals(CalculatorType.SIP, CalculatorType.mapToConsolidated(CalculatorType.CROREPATI_SIP).first)
        assertEquals(CalculatorType.SIP, CalculatorType.mapToConsolidated(CalculatorType.STEP_UP_SIP).first)
        assertEquals(CalculatorType.SIP, CalculatorType.mapToConsolidated(CalculatorType.ONE_CRORE_GOAL).first)
        assertEquals(CalculatorType.HOME_LOAN_EMI, CalculatorType.mapToConsolidated(CalculatorType.PERSONAL_LOAN).first)
        assertEquals(CalculatorType.HOME_LOAN_EMI, CalculatorType.mapToConsolidated(CalculatorType.CAR_LOAN).first)
        assertEquals(CalculatorType.HOME_LOAN_EMI, CalculatorType.mapToConsolidated(CalculatorType.LOAN_PREPAYMENT).first)
        assertEquals(CalculatorType.RETIREMENT, CalculatorType.mapToConsolidated(CalculatorType.FIRE_ENGINE).first)
        assertEquals(CalculatorType.CTC_INHAND, CalculatorType.mapToConsolidated(CalculatorType.SALARY_HIKE).first)
        assertEquals(CalculatorType.FD, CalculatorType.mapToConsolidated(CalculatorType.RD).first)
        assertEquals(CalculatorType.CAPITAL_GAINS, CalculatorType.mapToConsolidated(CalculatorType.CRYPTO_TAX).first)
        assertEquals(CalculatorType.LUMPSUM, CalculatorType.mapToConsolidated(CalculatorType.RULE_OF_72_114).first)
    }

    // =========================================================================
    // 2. EXHAUSTIVE 45-CALCULATOR FUNCTIONAL SWEEP
    // =========================================================================

    @Test
    fun exhaustiveSweep_executesFunctionalVerificationForAll45Types() {
        val verified = mutableSetOf<CalculatorType>()
        CalculatorType.entries.forEach { type ->
            assertCalculatorFunctional(type)
            verified.add(type)
        }
        assertEquals("All 45 CalculatorType entries must be verified", 45, verified.size)
    }

    @Test
    fun investingAndStocksCalculators_all19PassFunctionalChecks() {
        CalculatorType.entries
            .filter { it.category == CalculatorCategory.INVESTING }
            .also { assertEquals(19, it.size) }
            .forEach { assertCalculatorFunctional(it) }
    }

    @Test
    fun loansAndTaxesCalculators_all12PassFunctionalChecks() {
        CalculatorType.entries
            .filter { it.category == CalculatorCategory.LOANS_TAX }
            .also { assertEquals(12, it.size) }
            .forEach { assertCalculatorFunctional(it) }
    }

    @Test
    fun goldCalculators_all2PassFunctionalChecks() {
        CalculatorType.entries
            .filter { it.category == CalculatorCategory.GOLD }
            .also { assertEquals(2, it.size) }
            .forEach { assertCalculatorFunctional(it) }
    }

    @Test
    fun careerAndPlanningCalculators_all12PassFunctionalChecks() {
        CalculatorType.entries
            .filter { it.category == CalculatorCategory.CAREER_GOALS }
            .also { assertEquals(12, it.size) }
            .forEach { assertCalculatorFunctional(it) }
    }

    // =========================================================================
    // 3. EDGE-CASE & VALIDATION REGRESSION ACROSS DOMAIN ENGINES
    // =========================================================================

    @Test
    fun edgeCasesAndInvalidInputs_areHandledSafelyWithoutCrashesOrNaN() {
        // #42 Bonus indeterminate / invalid cases
        val bonusOver21k = BonusDomainCalculator.calculateStatutoryBonus(
            StatutoryBonusInputs(
                accountingYear = BonusAccountingYear.FY_2026_27,
                wageInputMode = BonusWageInputMode.DIRECT_MONTHLY_WAGE,
                directMonthlyStatutoryWage = BigDecimal("25000")
            )
        )
        assertEquals(BonusEligibilityStatus.INELIGIBLE, bonusOver21k.eligibilityStatus)

        // #43 Stock P&L invalid inputs
        val pnlInvalid = StockProfitLossCalculator.calculateValidated(
            StockProfitLossInputs(
                buyPricePerShare = BigDecimal.ZERO,
                sellOrCurrentPricePerShare = BigDecimal("-10"),
                quantity = 0L
            )
        )
        assertTrue(pnlInvalid is StockProfitLossValidationResult.Invalid)
        assertTrue((pnlInvalid as StockProfitLossValidationResult.Invalid).errors.size >= 3)

        // #44 Stock Brokerage zero turnover & missing order count
        val brokerageInvalid = StockBrokerageCalculator.calculateValidated(
            StockBrokerageInputs(
                buyTurnover = BigDecimal.ZERO,
                sellTurnover = BigDecimal.ZERO,
                buyOrderCount = 0,
                sellOrderCount = 0
            )
        )
        assertTrue(brokerageInvalid is StockBrokerageValidationResult.Invalid)

        // #45 Dividend Income invalid share count & excessive growth rate
        val dividendInvalid = DividendIncomeCalculator.calculateValidated(
            DividendIncomeInputs(
                sharesHeld = 0L,
                dividendPerSharePerPayment = BigDecimal("-5"),
                paymentsPerYear = 400,
                originalPurchasePricePerShare = BigDecimal.ZERO,
                currentMarketPricePerShare = BigDecimal.ZERO,
                optionalAnnualDividendGrowthPercent = BigDecimal("75")
            )
        )
        assertTrue(dividendInvalid is DividendIncomeValidationResult.Invalid)
        assertTrue((dividendInvalid as DividendIncomeValidationResult.Invalid).errors.size >= 5)

        // Compound Interest zero/negative boundary
        val zeroCi = FinancialCalculators.calculateCompoundInterest(0.0, 0.0, 0.0, 1)
        assertEquals(0.0, zeroCi.futureValue, 0.001)
        assertEquals(0.0, zeroCi.totalInterestEarned, 0.001)

        // Financial Health Score zero income boundary
        val zeroIncomeHealth = FinancialCalculators.calculateFinancialHealthScore(
            monthlyIncome = 0.0,
            monthlyExpenses = 10000.0,
            monthlyEmi = 0.0,
            emergencyFund = 0.0,
            monthlyInvestment = 0.0,
            hasHealthInsurance = false,
            hasTermInsurance = false
        )
        assertEquals(50, zeroIncomeHealth.overallScore)

        // Gold Loan RBI 75% LTV clamp when requested LTV > 75%
        val overLtvGoldLoan = GoldLoanCalculator.calculateGoldLoan(
            GoldLoanCalculationInput(
                grossWeightGrams = 50.0,
                stoneDeductionGrams = 0.0,
                referenceGoldRatePerGram = 8000.0,
                purity = GoldPurity.K24,
                ltvPercent = 90.0,
                desiredLoanAmount = 0.0
            )
        )
        assertFalse(overLtvGoldLoan.isRbiLtvCompliant)
        assertEquals(75.0, overLtvGoldLoan.effectiveLtvPercent, 0.001)
        assertEquals(300000.0, overLtvGoldLoan.maxEligibleLoanAmount, 0.01)
    }

    // =========================================================================
    // EXHAUSTIVE PER-TYPE FUNCTIONAL VERIFIER (COMPILER-ENFORCED `when`)
    // =========================================================================

    private fun assertCalculatorFunctional(type: CalculatorType) {
        when (type) {
            CalculatorType.SIP -> {
                val res = FinancialCalculators.calculateSip(10_000.0, 12.0, 10)
                assertEquals(1_200_000.0, res.investedAmount, 0.01)
                assertEquals(2_323_390.79, res.totalValue, 1.0)
            }

            CalculatorType.CROREPATI_SIP -> {
                val res = FinancialCalculators.calculateCrorepatiSip(
                    targetCorpus = 10_000_000.0,
                    targetYears = 15,
                    expectedReturnRate = 12.0
                )
                assertEquals(19_818.62, res.requiredMonthlySip, 0.5)
                assertTrue(res.wealthMultiplier > 1.0)
            }

            CalculatorType.SWP -> {
                val res = FinancialCalculators.calculateSwp(
                    initialCorpus = 5_000_000.0,
                    monthlyWithdrawal = 30_000.0,
                    annualReturnRate = 9.0,
                    tenureYears = 10
                )
                assertFalse(res.isDepleted)
                assertEquals(3_600_000.0, res.totalWithdrawn, 0.01)
                assertTrue(res.finalRemainingCorpus > 0.0)
            }

            CalculatorType.STEP_UP_SIP -> {
                val res = FinancialCalculators.calculateStepUpSip(10_000.0, 10.0, 12.0, 10)
                assertTrue(res.maturityValue > res.totalInvested)
                assertEquals(3_374_326.26, res.maturityValue, 1.0)
            }

            CalculatorType.INCOME_TAX -> {
                val res = FinancialCalculators.calculateIncomeTax(grossSalary = 1_500_000.0)
                assertEquals(1_425_000.0, res.taxableIncome, 0.01)
                assertTrue(res.newRegimeTax > 0.0)
                assertTrue(res.oldRegimeTax > 0.0)
            }

            CalculatorType.HRA -> {
                val res = FinancialCalculators.calculateHra(
                    basicSalaryAnnual = 600_000.0,
                    daAnnual = 0.0,
                    hraReceivedAnnual = 240_000.0,
                    rentPaidAnnual = 300_000.0,
                    isMetro = true
                )
                assertEquals(240_000.0, res.exemptHra, 0.01)
                assertEquals(0.0, res.taxableHra, 0.01)
            }

            CalculatorType.CAPITAL_GAINS -> {
                val res = FinancialCalculators.calculateCapitalGains(
                    assetType = "Equity",
                    buyPrice = 500_000.0,
                    sellPrice = 850_000.0,
                    holdingPeriodMonths = 18
                )
                assertEquals(350_000.0, res.totalGain, 0.01)
                assertEquals(125_000.0, res.exemptionUsed, 0.01)
                assertEquals(29_250.0, res.taxPayable, 0.05)
            }

            CalculatorType.CRYPTO_TAX -> {
                val res = FinancialCalculators.calculateCryptoTax(
                    buyCost = 100_000.0,
                    sellValue = 250_000.0
                )
                assertEquals(150_000.0, res.profit, 0.01)
                assertEquals(46_800.0, res.totalTaxPayable, 0.05)
                assertEquals(2_500.0, res.tds1Percent, 0.05)
            }

            CalculatorType.PERSONAL_LOAN -> {
                val res = FinancialCalculators.calculatePersonalLoan(500_000.0, 14.0, 3)
                assertTrue(res.emi > 15_000.0)
                assertTrue(res.totalPayment > 500_000.0)
            }

            CalculatorType.CAR_LOAN -> {
                val res = FinancialCalculators.calculateCarLoan(1_200_000.0, 200_000.0, 9.5, 5)
                assertEquals(1_000_000.0, res.loanAmount, 0.01)
                assertTrue(res.emi > 20_000.0)
            }

            CalculatorType.HOME_LOAN_EMI -> {
                val res = FinancialCalculators.calculateHomeLoanEmi(5_000_000.0, 8.5, 20)
                assertTrue(res.monthlyEmi in 43_000.0..44_000.0)
                assertTrue(res.totalInterest > 0.0)
            }

            CalculatorType.LOAN_PREPAYMENT -> {
                val res = FinancialCalculators.calculatePrepayment(
                    loanAmount = 1_000_000.0,
                    annualRate = 10.0,
                    tenureYears = 5,
                    extraMonthlyPrepayment = 20_000.0
                )
                assertEquals(28, res.newTenureMonths)
                assertEquals(32, res.monthsSaved)
                assertTrue(res.totalInterestSaved > 150_000.0)
            }

            CalculatorType.RENT_VS_BUY -> {
                val res = FinancialCalculators.calculateRentVsBuy(propertyPrice = 8_000_000.0)
                assertTrue(res.buyingWealth > 0.0)
                assertTrue(res.rentingWealth > 0.0)
                assertTrue(res.betterOption.isNotBlank())
            }

            CalculatorType.RULE_OF_72_114 -> {
                val res = FinancialCalculators.calculateRule72(12.0)
                assertEquals(6.0, res.yearsToDouble, 0.01)
                assertEquals(9.5, res.yearsToTriple, 0.01)
                assertEquals(12.0, res.yearsToQuadruple, 0.01)
            }

            CalculatorType.NPS -> {
                val res = FinancialCalculators.calculateNps(monthlyContribution = 10_000.0, currentAge = 30)
                assertTrue(res.totalCorpusAt60 > res.totalInvested)
                assertEquals(res.totalCorpusAt60, res.lumpSumWithdrawal + res.annuityInvested, 0.05)
            }

            CalculatorType.EPF -> {
                val res = FinancialCalculators.calculateEpf(monthlyBasicAndDa = 40_000.0, currentAge = 30)
                assertTrue(res.finalMaturityCorpus > res.employeeContribution + res.employerContribution)
            }

            CalculatorType.CAGR -> {
                val res = FinancialCalculators.calculateCagr(100_000.0, 200_000.0, 5.0)
                assertEquals(14.87, res.cagrPercent, 0.05)
                assertEquals(2.0, res.wealthMultiplier, 0.01)
            }

            CalculatorType.FD -> {
                val res = FinancialCalculators.calculateFd(100_000.0, 7.25, 3)
                assertEquals(124_054.70, res.maturityAmount, 0.5)
            }

            CalculatorType.PPF -> {
                val res = FinancialCalculators.calculatePpf(150_000.0, 15, 7.1)
                assertEquals(2_250_000.0, res.totalDeposited, 0.01)
                assertTrue(res.maturityAmount > 4_000_000.0)
            }

            CalculatorType.RETIREMENT -> {
                val res = FinancialCalculators.calculateRetirement(
                    currentAge = 30,
                    retirementAge = 60,
                    monthlyExpense = 50_000.0
                )
                assertEquals(30, res.yearsToRetire)
                assertTrue(res.requiredCorpus > 0.0)
                assertEquals(30, res.schedule.size)
            }

            CalculatorType.ONE_CRORE_GOAL -> {
                val res = FinancialCalculators.calculateOneCroreGoal(targetYears = 15, expectedReturnRate = 12.0)
                assertEquals(19_818.62, res.requiredMonthlySip, 0.5)
            }

            CalculatorType.SALARY_HIKE -> {
                val res = FinancialCalculators.calculateSalaryHike(currentCtc = 1_000_000.0, hikePercentage = 20.0)
                assertEquals(1_200_000.0, res.newCtc, 0.01)
                assertEquals(200_000.0, res.annualIncrement, 0.01)
            }

            CalculatorType.JOB_OFFER_COMPARE -> {
                val res = FinancialCalculators.calculateJobOfferComparison(
                    nameA = "Offer A", ctcA = 1_500_000.0, varA = 10.0,
                    nameB = "Offer B", ctcB = 1_800_000.0, varB = 10.0
                )
                assertEquals("Offer B", res.betterOffer)
                assertTrue(res.monthlyDiff > 0.0)
            }

            CalculatorType.HEALTH_SCORE -> {
                val res = FinancialCalculators.calculateFinancialHealthScore(
                    monthlyIncome = 100_000.0,
                    monthlyExpenses = 40_000.0,
                    monthlyEmi = 15_000.0,
                    emergencyFund = 400_000.0,
                    monthlyInvestment = 30_000.0,
                    hasHealthInsurance = true,
                    hasTermInsurance = true
                )
                assertTrue(res.overallScore in 70..100)
                assertEquals(4, res.breakdowns.size)
            }

            CalculatorType.SAVINGS_GOAL_TRACKER -> {
                val goal = SavingsGoal(
                    id = "reg_goal_1",
                    name = "Emergency Reserve",
                    category = GoalCategory.EMERGENCY,
                    targetAmount = 600_000.0,
                    currentSaved = 150_000.0,
                    monthlySavingsRate = 25_000.0
                )
                assertEquals(25, goal.progressPercent)
                assertEquals(450_000.0, goal.remainingAmount, 0.01)
                assertEquals(18, goal.monthsToReachGoal)
            }

            CalculatorType.CURRENCY_CONVERTER -> {
                val forex = FinancialCalculators.calculateGlobalInvestment(
                    currency = GlobalCurrency.USD,
                    exchangeRate = GlobalCurrency.USD.defaultInrRate,
                    monthlyForeignInvestment = 500.0,
                    tenureYears = 5
                )
                assertTrue(forex.projectedInrCorpusWithFxDepreciation > forex.projectedInrCorpusConstantFx)
                val trip = FinancialCalculators.calculateTripBudget(
                    destinationName = "USA",
                    currency = GlobalCurrency.USD,
                    exchangeRate = GlobalCurrency.USD.defaultInrRate,
                    tripDays = 7,
                    numberOfTravelers = 2,
                    flightCostInrPerPerson = 65_000.0,
                    stayDailyForeign = 200.0,
                    foodDailyForeignPerPerson = 60.0,
                    activitiesDailyForeignPerPerson = 40.0,
                    transportDailyForeign = 30.0,
                    shoppingForeignTotal = 500.0
                )
                assertTrue(trip.grandTotalTripCostInr > trip.flightsCostInr)
            }

            CalculatorType.EMI_REMINDER -> {
                val nextDue = ReminderDateCalculator.getNextMonthlyDueDate(
                    LocalDate.of(2025, 1, 31),
                    preferredDueDay = 31
                )
                assertEquals(LocalDate.of(2025, 2, 28), nextDue)
            }

            CalculatorType.FIRE_ENGINE -> {
                val res = FinancialCalculators.calculateFireEngine(
                    currentAge = 30,
                    targetFireAge = 45,
                    monthlyExpense = 60_000.0,
                    currentInvestedCorpus = 2_000_000.0,
                    monthlySavings = 80_000.0
                )
                assertTrue(res.standardFireCorpus > res.leanFireCorpus)
                assertTrue(res.fatFireCorpus > res.standardFireCorpus)
            }

            CalculatorType.LOAN_SWITCH -> {
                val res = FinancialCalculators.calculateLoanSwitch(
                    outstandingPrincipal = 4_000_000.0,
                    remainingTenureMonths = 180,
                    currentRatePercent = 9.5,
                    newRatePercent = 8.4
                )
                assertTrue(res.isSwitchRecommended)
                assertTrue(res.netLifetimeSavings > 0.0)
            }

            CalculatorType.GST -> {
                val exclusive = FinancialCalculators.calculateGst(
                    amount = 10_000.0,
                    ratePercent = 18.0,
                    isGstInclusive = false,
                    isInterState = false
                )
                assertEquals(11_800.0, exclusive.finalTotalAmount, 0.01)
                assertEquals(900.0, exclusive.cgst, 0.01)
                assertEquals(900.0, exclusive.sgst, 0.01)
            }

            CalculatorType.DEBT_AVALANCHE_SNOWBALL -> {
                val comparison = DebtPayoffEngine.compareStrategies(
                    debts = DebtPayoffEngine.getDefaultDebts(),
                    extraMonthlyPayment = 5_000.0
                )
                assertTrue(comparison.avalanche.isFeasible)
                assertTrue(comparison.snowball.isFeasible)
                assertTrue(comparison.avalanche.totalInterestPaid <= comparison.snowball.totalInterestPaid + 0.01)
            }

            CalculatorType.SAVED_PLANS -> {
                val plan = SavedCalculationPlanEntity(
                    planType = "FIRE_ENGINE",
                    title = "Early FIRE 45",
                    currentAge = 30,
                    targetFireAge = 45,
                    monthlyExpense = 60_000.0,
                    requiredCorpus = 20_571_428.0
                )
                assertEquals("FIRE_ENGINE", plan.planType)
                assertEquals(CalculatorType.SAVED_PLANS, CalculatorType.fromLegacyId("saved_plans"))
            }

            CalculatorType.GOLD_JEWELLERY -> {
                val res = GoldRateAndJewelleryCalculator.calculateJewelleryPrice(
                    GoldJewelleryCalculationInput(
                        city = "Mumbai",
                        purity = GoldPurity.K22,
                        weightGrams = 10.0,
                        ratePerGram = 7_225.0,
                        makingChargeType = MakingChargeType.PERCENTAGE,
                        makingChargeValue = 12.0
                    )
                )
                assertTrue(res.finalPrice > res.grossGoldValue)
                assertTrue(res.totalGstAmount > 0.0)
            }

            CalculatorType.STOCK_AVERAGE -> {
                val res = StockAverageCalculator.calculateStockAverage(
                    StockAverageCalculationInput(
                        lots = listOf(
                            StockPurchaseLot("lot1", 1, pricePerShare = 500.0, quantity = 10),
                            StockPurchaseLot("lot2", 2, pricePerShare = 400.0, quantity = 10)
                        ),
                        currentMarketPrice = 480.0
                    )
                )
                assertEquals(20, res.totalShares)
                assertEquals(450.0, res.weightedAveragePurchasePrice, 0.01)
                assertTrue(res.isProfitable)
            }

            CalculatorType.GOLD_LOAN -> {
                val res = GoldLoanCalculator.calculateGoldLoan(
                    GoldLoanCalculationInput(
                        purity = GoldPurity.K22,
                        grossWeightGrams = 50.0,
                        stoneDeductionGrams = 2.0,
                        referenceGoldRatePerGram = 7_600.0,
                        ltvPercent = 75.0,
                        desiredLoanAmount = 200_000.0
                    )
                )
                assertTrue(res.isRbiLtvCompliant)
                assertTrue(res.approvedLoanAmount > 0.0)
            }

            CalculatorType.LUMPSUM -> {
                val res = LumpsumDomainCalculator.calculate(
                    LumpsumInputs(
                        investmentAmount = BigDecimal("500000"),
                        expectedReturnRatePercent = BigDecimal("12.0"),
                        tenureYears = 10
                    )
                )
                assertTrue(res.finalMaturityValue > res.investedAmount)
                assertEquals(10, res.yearlyBreakdown.size)
            }

            CalculatorType.CTC_INHAND -> {
                val res = CtcInHandDomainCalculator.calculate(
                    CtcInHandInputs(annualCtc = BigDecimal("1200000"), isNewTaxRegime = true)
                )
                assertEquals(BigDecimal("0.00"), res.annualTds)
                assertEquals(BigDecimal("78267.67"), res.monthlyInHand)
            }

            CalculatorType.RD -> {
                val res = RdDomainCalculator.calculate(
                    RdInputs(
                        monthlyDeposit = BigDecimal("1000"),
                        annualRatePercent = BigDecimal("6.0"),
                        tenureMonths = 12
                    )
                )
                assertEquals(BigDecimal("12000.00"), res.totalDeposited)
                assertEquals(BigDecimal("12395.23"), res.maturityValue)
            }

            CalculatorType.SSY -> {
                val res = SsyDomainCalculator.calculate(
                    SsyInputs(
                        girlCurrentAge = 0,
                        yearlyDeposit = BigDecimal("150000"),
                        startYear = 2024,
                        interestRatePercent = BigDecimal("8.2")
                    )
                )
                assertEquals(BigDecimal("7182119.22"), res.maturityAmount)
            }

            CalculatorType.GRATUITY -> {
                val res = GratuityDomainCalculator.calculate(
                    GratuityInputs(
                        monthlyBasicPlusDa = BigDecimal("50000"),
                        completedYears = 9,
                        additionalMonths = 7,
                        additionalDays = 0,
                        isCoveredUnderAct = true
                    )
                )
                assertEquals(10, res.roundedYearsOfService)
                assertEquals(BigDecimal("288461.54"), res.calculatedGratuity)
            }

            CalculatorType.NPS_VATSALYA -> {
                val res = NpsVatsalyaDomainCalculator.calculate(
                    NpsVatsalyaInputs(
                        childAge = 5,
                        initialDeposit = 1000.0,
                        regularContribution = 1000.0,
                        frequency = VatsalyaContributionFrequency.MONTHLY,
                        expectedReturnPercent = 10.0
                    )
                )
                assertEquals(13, res.yearsTo18)
                assertTrue(res.totalCorpusAt18 > res.totalInvested)
            }

            CalculatorType.BONUS -> {
                val statutory = BonusDomainCalculator.calculateStatutoryBonus(
                    StatutoryBonusInputs(
                        accountingYear = BonusAccountingYear.FY_2026_27,
                        wageInputMode = BonusWageInputMode.DIRECT_MONTHLY_WAGE,
                        directMonthlyStatutoryWage = BigDecimal("15000"),
                        centralMinWageSelection = CentralMinWageSelection.USER_ENTERED,
                        centralMinWageMonthly = BigDecimal("7000"),
                        workedAllWorkingDays = true,
                        selectedBonusRatePercent = BigDecimal("20")
                    )
                )
                assertEquals(BonusEligibilityStatus.ELIGIBLE, statutory.eligibilityStatus)
                assertEquals(0, BigDecimal("7000.00").compareTo(statutory.confirmedMinimumBonus!!))

                val company = BonusDomainCalculator.calculateCompanyBonus(
                    CompanyBonusInputs(
                        structure = CompanyBonusStructure.PERCENTAGE_ONLY,
                        monthlyBasic = BigDecimal("50000"),
                        bonusPercent = BigDecimal("10"),
                        eligibleMonths = 12
                    )
                )
                assertEquals(0, BigDecimal("60000.00").compareTo(company.estimatedTotalBonus))
            }

            CalculatorType.STOCK_PROFIT_LOSS -> {
                val validation = StockProfitLossCalculator.calculateValidated(
                    StockProfitLossInputs(
                        buyPricePerShare = BigDecimal("500"),
                        sellOrCurrentPricePerShare = BigDecimal("620"),
                        quantity = 100L,
                        buySideCharges = BigDecimal("50"),
                        sellSideCharges = BigDecimal("80"),
                        mode = StockProfitLossMode.REALIZED
                    )
                )
                assertTrue(validation is StockProfitLossValidationResult.Valid)
                val res = (validation as StockProfitLossValidationResult.Valid).result
                assertEquals(BigDecimal("11870.00"), res.netProfitLoss)
                assertTrue(res.isProfit)
            }

            CalculatorType.STOCK_BROKERAGE -> {
                val validation = StockBrokerageCalculator.calculateValidated(
                    StockBrokerageInputs(
                        tradingMode = EquityTradingMode.EQUITY_DELIVERY,
                        buyTurnover = BigDecimal("50000"),
                        sellTurnover = BigDecimal("55000")
                    )
                )
                assertTrue(validation is StockBrokerageValidationResult.Valid)
                val res = (validation as StockBrokerageValidationResult.Valid).result
                assertTrue(res.totalEstimatedTransactionCharges > BigDecimal.ZERO)
                assertEquals(BigDecimal("15.93"), res.dpCharges)
            }

            CalculatorType.DIVIDEND_INCOME -> {
                val validation = DividendIncomeCalculator.calculateValidated(
                    DividendIncomeInputs(
                        sharesHeld = 200L,
                        dividendPerSharePerPayment = BigDecimal("12.50"),
                        paymentsPerYear = 2,
                        originalPurchasePricePerShare = BigDecimal("400"),
                        currentMarketPricePerShare = BigDecimal("500")
                    )
                )
                assertTrue(validation is DividendIncomeValidationResult.Valid)
                val res = (validation as DividendIncomeValidationResult.Valid).result
                assertEquals(BigDecimal("5000.00"), res.annualDividendIncome)
                assertEquals(BigDecimal("5.00"), res.currentDividendYieldPercent)
                assertEquals(BigDecimal("6.25"), res.yieldOnCostPercent)
            }
        }
    }
}
